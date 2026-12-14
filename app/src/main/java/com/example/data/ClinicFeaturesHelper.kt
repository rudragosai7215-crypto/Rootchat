package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class CaseAttachment(
    val id: String = UUID.randomUUID().toString(),
    val filePath: String = "",
    val category: String = "Skin / Lesion", // Skin / Lesion, Tongue / Eye, Lab Report, Other
    val stage: String = "Before",            // Before, Follow-up, Lab
    val note: String = "",
    val capturedDate: String = KentObservationsCatalog.todayDateFormatted()
) {
    companion object {
        val CATEGORIES = listOf("Skin / Lesion", "Tongue / Eye", "Lab Report", "Other")
        val STAGES = listOf("Before", "Follow-up", "Lab")

        fun toJsonArray(items: List<CaseAttachment>): JSONArray {
            val arr = JSONArray()
            for (item in items) {
                if (item.filePath.isBlank()) continue
                arr.put(JSONObject().apply {
                    put("id", item.id)
                    put("path", item.filePath)
                    put("cat", item.category)
                    put("stage", item.stage)
                    put("note", item.note)
                    put("date", item.capturedDate)
                })
            }
            return arr
        }

        fun fromJsonArray(arr: JSONArray?): List<CaseAttachment> {
            if (arr == null) return emptyList()
            val list = mutableListOf<CaseAttachment>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val path = obj.optString("path", "").trim()
                if (path.isBlank()) continue
                list.add(
                    CaseAttachment(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        filePath = path,
                        category = obj.optString("cat", "Skin / Lesion"),
                        stage = obj.optString("stage", "Before"),
                        note = obj.optString("note", ""),
                        capturedDate = obj.optString("date", "")
                    )
                )
            }
            return list
        }
    }
}

data class ClinicProfileDetails(
    val qualification: String = "",
    val clinicName: String = "",
    val regNo: String = "",
    val clinicPhone: String = "",
    val clinicAddress: String = ""
)

object ClinicProfileStore {
    private const val PREFS_NAME = "rootchart_clinic_profile"

    fun load(context: Context, workspaceId: String = "default_workspace"): ClinicProfileDetails {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = workspaceId.ifBlank { "default_workspace" }
        return ClinicProfileDetails(
            qualification = prefs.getString("${key}_qual", "") ?: "",
            clinicName = prefs.getString("${key}_clinic", "") ?: "",
            regNo = prefs.getString("${key}_reg", "") ?: "",
            clinicPhone = prefs.getString("${key}_phone", "") ?: "",
            clinicAddress = prefs.getString("${key}_addr", "") ?: ""
        )
    }

    fun save(context: Context, workspaceId: String = "default_workspace", details: ClinicProfileDetails) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val key = workspaceId.ifBlank { "default_workspace" }
        prefs.edit()
            .putString("${key}_qual", details.qualification.trim())
            .putString("${key}_clinic", details.clinicName.trim())
            .putString("${key}_reg", details.regNo.trim())
            .putString("${key}_phone", details.clinicPhone.trim())
            .putString("${key}_addr", details.clinicAddress.trim())
            .apply()
    }
}

object CasePhotoStorage {
    fun createTempCameraUri(context: Context): Uri {
        val camDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(camDir, "cap_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun saveUriToCaseStorage(
        context: Context,
        uri: Uri,
        caseId: String,
        maxDim: Int = 1280
    ): String? {
        return try {
            val resolver = context.contentResolver
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, boundsOpts)
            }
            if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxDim * 2 || boundsOpts.outHeight / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = resolver.openInputStream(uri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return null

            val rotationDeg = resolver.openInputStream(uri)?.use { input ->
                try {
                    when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } catch (_: Exception) {
                    0f
                }
            } ?: 0f

            val rotated = if (rotationDeg != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDeg) }
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
                    if (it != rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val finalBitmap = if (rotated.width > maxDim || rotated.height > maxDim) {
                val scale = maxDim.toFloat() / maxOf(rotated.width, rotated.height).toFloat()
                val nw = (rotated.width * scale).toInt().coerceAtLeast(1)
                val nh = (rotated.height * scale).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(rotated, nw, nh, true).also {
                    if (it != rotated) rotated.recycle()
                }
            } else {
                rotated
            }

            val safeCaseId = caseId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "draft" }
            val destDir = File(context.filesDir, "case_attachments/$safeCaseId").apply { mkdirs() }
            val destFile = File(destDir, "att_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
            FileOutputStream(destFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            finalBitmap.recycle()
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun decodeScaledBitmap(filePath: String, maxDim: Int = 900): Bitmap? {
        return try {
            val f = File(filePath)
            if (!f.exists() || !f.canRead()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim * 2 || bounds.outHeight / sampleSize > maxDim * 2) {
                sampleSize *= 2
            }
            BitmapFactory.decodeFile(
                filePath,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            )
        } catch (_: Exception) {
            null
        }
    }

    fun deleteFileQuietly(filePath: String) {
        try {
            if (filePath.isNotBlank()) File(filePath).delete()
        } catch (_: Exception) {}
    }
}

object WhatsAppShareHelper {
    /**
     * Normalizes phone number for wa.me / api.whatsapp.com (digits only, no leading +).
     * - "+91 98765 43210" -> "919876543210"
     * - "09876543210" or "9876543210" -> "919876543210"
     * - "+1 555 234 5678" -> "15552345678"
     */
    fun normalizePhoneForWhatsApp(rawPhone: String): String {
        val trimmed = rawPhone.trim()
        if (trimmed.isBlank()) return ""
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.replace(Regex("[^0-9]"), "")
        if (digits.length < 8) return ""
        if (hasPlus) return digits
        return when {
            digits.length == 10 -> "91$digits"
            digits.length == 11 && digits.startsWith("0") -> "91${digits.drop(1)}"
            else -> digits
        }
    }

    fun extractPhoneCandidate(form: ClinicalFormData, caseEntity: CaseEntity): String {
        if (form.phone.isNotBlank()) return form.phone.trim()
        val match = Regex("(?:\\+?\\d{1,3}[-\\s]?)?(?:0)?[6-9]\\d{9}").find(caseEntity.patientContact)
        return match?.value?.trim().orEmpty()
    }

    fun buildPatientRxWhatsAppText(
        caseEntity: CaseEntity,
        form: ClinicalFormData,
        clinicDetails: ClinicProfileDetails,
        clinicianName: String
    ): String {
        val drName = clinicianName.ifBlank { caseEntity.clinicianName }.ifBlank { "Homoeopathic Physician" }
        val drLine = buildString {
            append(if (drName.startsWith("Dr", ignoreCase = true)) drName else "Dr. $drName")
            if (clinicDetails.qualification.isNotBlank()) append(" (${clinicDetails.qualification})")
        }
        val clinicHeader = clinicDetails.clinicName.ifBlank { "RootChart Homoeopathic Clinic" }
        val patientLine = buildString {
            append(form.name.ifBlank { caseEntity.patientName }.ifBlank { "Patient" })
            val ageSex = listOf(form.age.ifBlank { caseEntity.patientAge }, form.sex.ifBlank { caseEntity.patientGender })
                .filter { it.isNotBlank() }
                .joinToString(" / ")
            if (ageSex.isNotBlank()) append(" ($ageSex)")
        }
        val remName = form.prescribedRemedyFullName.ifBlank { caseEntity.prescribedRemedyFullName }
            .ifBlank { form.prescribedRemedy.ifBlank { caseEntity.prescribedRemedy } }
            .ifBlank { "As prescribed" }
        val pot = form.potency.ifBlank { caseEntity.potency }
        val dose = form.dose.ifBlank { caseEntity.dose }
        val rep = form.repetition.ifBlank { caseEntity.repetition }
        val inst = form.instructions.ifBlank { caseEntity.instructions }
        val advice = form.managementAdvices
        val nextDate = form.followUpDate.ifBlank { caseEntity.followUpDate }
        val diag = form.finalDiagnosis.ifBlank { form.provisionalDiagnosis }.ifBlank { caseEntity.clinicalDiagnosis }

        return buildString {
            appendLine("*$clinicHeader*")
            appendLine(drLine)
            if (clinicDetails.regNo.isNotBlank()) appendLine("Reg No: ${clinicDetails.regNo}")
            appendLine("────────────────────")
            appendLine("*Patient:* $patientLine")
            appendLine("*Date:* ${form.date.ifBlank { caseEntity.caseDate }.ifBlank { KentObservationsCatalog.todayDateFormatted() }}")
            if (diag.isNotBlank()) appendLine("*Diagnosis:* $diag")
            appendLine()
            appendLine("*Rx (Homoeopathic Medicine):*")
            appendLine("• *${remName.trim()} ${pot.trim()}*".trim())
            if (dose.isNotBlank() || rep.isNotBlank()) {
                appendLine("• Dose: ${listOf(dose, rep).filter { it.isNotBlank() }.joinToString(" · ")}")
            }
            if (inst.isNotBlank()) {
                appendLine("• Instructions: $inst")
            }
            appendLine()
            appendLine("*Precautions:* Take 15 min before/after food. Avoid coffee, mint, camphor, raw onion/garlic near doses.")
            if (advice.isNotBlank()) {
                appendLine("*Advice:* $advice")
            }
            if (nextDate.isNotBlank()) {
                appendLine("*Next Follow-Up:* $nextDate")
            }
            if (clinicDetails.clinicPhone.isNotBlank()) {
                appendLine("Clinic Contact: ${clinicDetails.clinicPhone}")
            }
        }.trim()
    }

    fun buildFollowUpReminderText(
        caseEntity: CaseEntity,
        dueDate: String,
        clinicDetails: ClinicProfileDetails,
        clinicianName: String
    ): String {
        val drName = clinicianName.ifBlank { caseEntity.clinicianName }.ifBlank { "Doctor" }
        val drLine = if (drName.startsWith("Dr", ignoreCase = true)) drName else "Dr. $drName"
        val clinic = clinicDetails.clinicName.ifBlank { "RootChart Homoeopathic Clinic" }
        val patient = caseEntity.patientName.ifBlank { "Patient" }
        val rx = listOf(caseEntity.prescribedRemedyFullName.ifBlank { caseEntity.prescribedRemedy }, caseEntity.potency)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        return buildString {
            appendLine("Hello $patient,")
            appendLine("Reminder from *$clinic* ($drLine) regarding your homoeopathic follow-up scheduled for *$dueDate*.")
            if (rx.isNotBlank()) appendLine("Last Rx: $rx")
            append("Please share your symptom progress or visit the clinic.")
        }
    }

    fun openWhatsAppChat(context: Context, rawPhone: String, message: String): Boolean {
        val normalized = normalizePhoneForWhatsApp(rawPhone)
        val encoded = Uri.encode(message)
        if (normalized.isBlank()) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            val waPkg = findInstalledWhatsAppPackage(context)
            if (waPkg != null) fallback.setPackage(waPkg)
            return try {
                context.startActivity(Intent.createChooser(fallback, "Share via WhatsApp"))
                true
            } catch (_: Exception) {
                Toast.makeText(context, "Could not open WhatsApp", Toast.LENGTH_SHORT).show()
                false
            }
        }

        val url = "https://api.whatsapp.com/send?phone=$normalized&text=$encoded"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        val waPkg = findInstalledWhatsAppPackage(context)
        if (waPkg != null) {
            intent.setPackage(waPkg)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            // Retry without package pin (opens chooser / browser)
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                true
            } catch (_: Exception) {
                Toast.makeText(context, "WhatsApp is not installed on this device", Toast.LENGTH_SHORT).show()
                false
            }
        }
    }

    fun findInstalledWhatsAppPackage(context: Context): String? {
        val pm = context.packageManager
        val candidates = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in candidates) {
            try {
                pm.getPackageInfo(pkg, 0)
                return pkg
            } catch (_: Exception) {}
        }
        return null
    }
}

data class PatientSummaryGroup(
    val key: String,
    val displayName: String,
    val phone: String,
    val age: String,
    val gender: String,
    val latestCase: CaseEntity,
    val visits: List<CaseEntity>
)

object PatientHistoryHelper {
    fun normalizePhoneKey(rawPhone: String): String {
        val digits = rawPhone.replace(Regex("[^0-9]"), "")
        return if (digits.length >= 10) digits.takeLast(10) else digits
    }

    fun patientMatchKey(caseEntity: CaseEntity, form: ClinicalFormData? = null): String {
        val f = form ?: ClinicalFormData.fromCaseEntity(caseEntity)
        val phoneRaw = f.phone.ifBlank { WhatsAppShareHelper.extractPhoneCandidate(f, caseEntity) }
        val phoneKey = normalizePhoneKey(phoneRaw)
        if (phoneKey.length >= 8) return "tel:$phoneKey"
        val cleanName = caseEntity.patientName.trim().lowercase().replace(Regex("\\s+"), " ")
        return if (cleanName.isNotBlank()) "name:$cleanName" else "id:${caseEntity.id}"
    }

    fun findMatchingPatientCases(
        targetPhone: String,
        targetName: String,
        excludeCaseId: String,
        allCases: List<CaseEntity>
    ): List<CaseEntity> {
        val pKey = normalizePhoneKey(targetPhone)
        val nKey = targetName.trim().lowercase().replace(Regex("\\s+"), " ")
        if (pKey.length < 8 && nKey.length < 3) return emptyList()

        return allCases.filter { c ->
            if (c.id == excludeCaseId) return@filter false
            val f = ClinicalFormData.fromCaseEntity(c)
            val cPhone = normalizePhoneKey(f.phone.ifBlank { WhatsAppShareHelper.extractPhoneCandidate(f, c) })
            if (pKey.length >= 8 && cPhone.length >= 8) {
                pKey == cPhone
            } else if (pKey.length < 8 && nKey.length >= 3) {
                c.patientName.trim().lowercase().replace(Regex("\\s+"), " ") == nKey
            } else {
                false
            }
        }.sortedByDescending { it.dateModified }
    }

    fun buildPatientGroups(allCases: List<CaseEntity>): List<PatientSummaryGroup> {
        val grouped = linkedMapOf<String, MutableList<CaseEntity>>()
        val sorted = allCases.sortedByDescending { it.dateModified }
        for (c in sorted) {
            val f = ClinicalFormData.fromCaseEntity(c)
            val key = patientMatchKey(c, f)
            grouped.getOrPut(key) { mutableListOf() }.add(c)
        }
        return grouped.entries.map { (key, list) ->
            val latest = list.first()
            val latestForm = ClinicalFormData.fromCaseEntity(latest)
            val phone = list.firstNotNullOfOrNull { item ->
                val itemForm = ClinicalFormData.fromCaseEntity(item)
                itemForm.phone.ifBlank { WhatsAppShareHelper.extractPhoneCandidate(itemForm, item) }.ifBlank { null }
            } ?: ""
            PatientSummaryGroup(
                key = key,
                displayName = latest.patientName.ifBlank { "Unnamed Patient" },
                phone = phone,
                age = latest.patientAge,
                gender = latest.patientGender,
                latestCase = latest,
                visits = list
            )
        }
    }
}

enum class FollowUpBucket {
    OVERDUE, TODAY, UPCOMING
}

data class FollowUpQueueItem(
    val caseEntity: CaseEntity,
    val form: ClinicalFormData,
    val dueDateStr: String,
    val epochDay: Long,
    val bucket: FollowUpBucket,
    val subtitle: String,
    val phone: String
)

object FollowUpQueueHelper {
    private val supportedFormats = listOf("dd/MM/yyyy", "dd MMM yyyy", "dd-MM-yyyy", "yyyy-MM-dd")

    fun parseDateEpochDay(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null
        for (pat in supportedFormats) {
            try {
                val sdf = SimpleDateFormat(pat, Locale.getDefault()).apply { isLenient = false }
                val parsed = sdf.parse(trimmed) ?: continue
                val cal = Calendar.getInstance().apply {
                    time = parsed
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                return cal.timeInMillis / 86_400_000L
            } catch (_: Exception) {}
        }
        return null
    }

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis / 86_400_000L
    }

    fun addDaysFormatted(days: Int): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }
        return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(cal.time)
    }

    fun buildFollowUpQueue(allCases: List<CaseEntity>): List<FollowUpQueueItem> {
        val today = todayEpochDay()
        val items = mutableListOf<FollowUpQueueItem>()
        for (c in allCases) {
            val form = ClinicalFormData.fromCaseEntity(c)
            if (form.followUpCompleted) continue
            val candidateDate = form.followUpDate.ifBlank { c.followUpDate }.trim()
            if (candidateDate.isBlank()) continue
            val epoch = parseDateEpochDay(candidateDate) ?: continue
            val bucket = when {
                epoch < today -> FollowUpBucket.OVERDUE
                epoch == today -> FollowUpBucket.TODAY
                else -> FollowUpBucket.UPCOMING
            }
            val rx = listOf(
                form.prescribedRemedy.ifBlank { c.prescribedRemedy }.uppercase(),
                form.potency.ifBlank { c.potency }
            ).filter { it.isNotBlank() }.joinToString(" ")
            val diag = form.finalDiagnosis.ifBlank { form.provisionalDiagnosis }
                .ifBlank { ClinicalFormData.formatChiefComplaintSummary(c) }
            val sub = listOf(diag, rx).filter { it.isNotBlank() }.joinToString(" · ")
            val phone = WhatsAppShareHelper.extractPhoneCandidate(form, c)

            items.add(
                FollowUpQueueItem(
                    caseEntity = c,
                    form = form,
                    dueDateStr = candidateDate,
                    epochDay = epoch,
                    bucket = bucket,
                    subtitle = sub.ifBlank { if (c.caseType == "ACUTE") "Acute Follow-up" else "Chronic Follow-up" },
                    phone = phone
                )
            )
        }
        return items.sortedWith(compareBy<FollowUpQueueItem> { it.epochDay }.thenByDescending { it.caseEntity.dateModified })
    }
}
