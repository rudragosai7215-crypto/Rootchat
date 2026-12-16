package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.CaseEntity
import com.example.data.CaseRepository
import com.example.data.ClinicalFormData
import com.example.data.ClinicianWorkspaceEntity
import com.example.data.ImportProgress
import com.example.data.KentHierarchyHelper
import com.example.data.KentObservationsCatalog
import com.example.data.MateriaMedicaRemedySummary
import com.example.data.MateriaMedicaRepository
import com.example.data.RepertoryJsonImporter
import com.example.data.RepertoryRepository
import com.example.data.SelectedRubric
import com.example.data.UserProfile
import com.example.data.VisualRemedyEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class RootChartViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val userProfileDao = db.userProfileDao()
    val caseRepository = CaseRepository(db.caseDao())
    val repertoryRepository = RepertoryRepository(db.rubricDao(), db.remedyDao())
    val materiaMedicaRepository = MateriaMedicaRepository(db.materiaMedicaDao(), db.remedyDao())
    val referenceBookDao = db.referenceBookDao()

    val userProfile: StateFlow<UserProfile?> = userProfileDao.getUserProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val caseList: StateFlow<List<CaseEntity>> = userProfile.flatMapLatest { profile ->
        if (profile != null && profile.workspaceId.isNotBlank()) {
            caseRepository.getCasesForWorkspace(profile.workspaceId)
        } else {
            caseRepository.allCases
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalCaseCount: StateFlow<Int> = userProfile.flatMapLatest { profile ->
        if (profile != null && profile.workspaceId.isNotBlank()) {
            caseRepository.getTotalCountForWorkspace(profile.workspaceId)
        } else {
            caseRepository.totalCount
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val acuteCaseCount: StateFlow<Int> = userProfile.flatMapLatest { profile ->
        if (profile != null && profile.workspaceId.isNotBlank()) {
            caseRepository.getAcuteCountForWorkspace(profile.workspaceId)
        } else {
            caseRepository.acuteCount
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val chronicCaseCount: StateFlow<Int> = userProfile.flatMapLatest { profile ->
        if (profile != null && profile.workspaceId.isNotBlank()) {
            caseRepository.getChronicCountForWorkspace(profile.workspaceId)
        } else {
            caseRepository.chronicCount
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val rubricCount: StateFlow<Int> = repertoryRepository.rubricCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val remedyCount: StateFlow<Int> = repertoryRepository.remedyCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val mmRemedyCount: StateFlow<Int> = materiaMedicaRepository.totalRemediesCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(60_000), 0)

    val mmSectionCount: StateFlow<Int> = materiaMedicaRepository.totalSectionsCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(60_000), 0)

    val knownClinicians: StateFlow<List<String>> = kotlinx.coroutines.flow.combine(
        db.workspaceDao().getAllClinicianNames(),
        caseRepository.allClinicians
    ) { wsList, caseList ->
        (wsList + caseList).distinct().filter { it.isNotBlank() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Theme preference: null = follow phone system theme by default; true/false = user manual override
    private val uiPrefs = application.getSharedPreferences("rootchart_ui_prefs", android.content.Context.MODE_PRIVATE)
    private val _themeOverride = MutableStateFlow<Boolean?>(
        if (uiPrefs.contains("dark_override")) uiPrefs.getBoolean("dark_override", false) else null
    )
    val themeOverride: StateFlow<Boolean?> = _themeOverride.asStateFlow()

    init {
        viewModelScope.launch {
            userProfileDao.getUserProfile().collect { profile ->
                if (profile != null && uiPrefs.contains("dark_override")) {
                    _themeOverride.value = profile.isDarkMode
                }
            }
        }
        checkAndImportLocalMateriaMedicaDump()
    }

    fun setDarkTheme(isDark: Boolean) {
        uiPrefs.edit().putBoolean("dark_override", isDark).apply()
        _themeOverride.value = isDark
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val existing = userProfileDao.getUserProfileSync()
                if (existing != null) {
                    userProfileDao.updateDarkMode(isDark)
                } else {
                    userProfileDao.insertProfile(
                        UserProfile(id = 1, clinicianName = "Dr. Clinician", role = "Doctor", isDarkMode = isDark)
                    )
                }
            } catch (e: Exception) {
                Log.e("RootChartVM", "Failed to persist dark theme", e)
            }
        }
    }

    // Save status and error states
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _saveError = MutableStateFlow<String?>(null)
    val saveError: StateFlow<String?> = _saveError.asStateFlow()

    fun clearSaveError() {
        _saveError.value = null
    }

    // Current navigation tab
    private val _currentTab = MutableStateFlow(com.example.ui.components.NavTab.HOME)
    val currentTab: StateFlow<com.example.ui.components.NavTab> = _currentTab.asStateFlow()

    fun selectTab(tab: com.example.ui.components.NavTab) {
        _currentTab.value = tab
    }

    // Active Case in editing / flow
    private val _activeCase = MutableStateFlow<CaseEntity?>(null)
    val activeCase: StateFlow<CaseEntity?> = _activeCase.asStateFlow()

    // Quick Repertorization Scratchpad (NOT auto-saved to Cases until user explicitly clicks Save)
    private val _isQuickRepOpen = MutableStateFlow(false)
    val isQuickRepOpen: StateFlow<Boolean> = _isQuickRepOpen.asStateFlow()

    // RootChart Materia Medica Entry & Selected Book Filter
    private val _activeVisualMmEntry = MutableStateFlow<VisualRemedyEntry?>(null)
    val activeVisualMmEntry: StateFlow<VisualRemedyEntry?> = _activeVisualMmEntry.asStateFlow()

    private val _selectedMmBook = MutableStateFlow(MateriaMedicaRepository.BOOK_ALL)
    val selectedMmBook: StateFlow<String> = _selectedMmBook.asStateFlow()

    val mmSummariesForSelectedBook: StateFlow<List<MateriaMedicaRemedySummary>> =
        _selectedMmBook.flatMapLatest { book ->
            if (book == MateriaMedicaRepository.BOOK_ROOTCHART) {
                kotlinx.coroutines.flow.flowOf(emptyList())
            } else {
                materiaMedicaRepository.getAllRemediesSummary(book)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(60_000), emptyList())

    fun setSelectedMmBook(book: String) {
        _selectedMmBook.value = book
    }

    fun openVisualMm(entry: VisualRemedyEntry) {
        _activeVisualMmEntry.value = entry
    }

    fun closeVisualMm() {
        _activeVisualMmEntry.value = null
    }

    // Dedicated Flash Reference Hub (Organon, Schüssler 12 Tissue Salts, Dewey, Duration Chart)
    private val _isReferenceHubOpen = MutableStateFlow(false)
    val isReferenceHubOpen: StateFlow<Boolean> = _isReferenceHubOpen.asStateFlow()

    fun openReferenceHub() {
        _isReferenceHubOpen.value = true
    }

    fun closeReferenceHub() {
        _isReferenceHubOpen.value = false
    }

    private val _quickRepRubrics = MutableStateFlow<List<SelectedRubric>>(emptyList())
    val quickRepRubrics: StateFlow<List<SelectedRubric>> = _quickRepRubrics.asStateFlow()

    private val _quickRepRepertoryType = MutableStateFlow(RepertoryRepository.REPERTORY_ORIGINAL_KENT)
    val quickRepRepertoryType: StateFlow<String> = _quickRepRepertoryType.asStateFlow()

    private val _quickRepClinicalNote = MutableStateFlow("")
    val quickRepClinicalNote: StateFlow<String> = _quickRepClinicalNote.asStateFlow()

    private val _quickRepSortByCoverage = MutableStateFlow(false)
    val quickRepSortByCoverage: StateFlow<Boolean> = _quickRepSortByCoverage.asStateFlow()

    // Import Progress
    private val _importProgress = MutableStateFlow(ImportProgress())
    val importProgress: StateFlow<ImportProgress> = _importProgress.asStateFlow()

    // Post-completion WhatsApp / 1-Page Rx Share Sheet
    private val _justCompletedCase = MutableStateFlow<CaseEntity?>(null)
    val justCompletedCase: StateFlow<CaseEntity?> = _justCompletedCase.asStateFlow()

    fun dismissCompletedCaseShare() {
        _justCompletedCase.value = null
    }

    fun saveUserProfile(name: String, role: String) {
        val finalName = if (name.isBlank()) "Dr. Clinician" else name.trim()
        val finalRole = if (role.isBlank()) "Doctor" else role
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val workspaceDao = db.workspaceDao()
                val existingWs = workspaceDao.getWorkspaceByName(finalName)
                val workspaceId = if (existingWs != null) {
                    workspaceDao.updateLastLogin(finalName)
                    existingWs.workspaceId
                } else {
                    val newWsId = UUID.randomUUID().toString()
                    workspaceDao.insertWorkspace(
                        ClinicianWorkspaceEntity(
                            clinicianName = finalName,
                            workspaceId = newWsId,
                            role = finalRole
                        )
                    )
                    newWsId
                }

                val currentDark = _themeOverride.value ?: false
                userProfileDao.insertProfile(
                    UserProfile(
                        id = 1,
                        workspaceId = workspaceId,
                        clinicianName = finalName,
                        role = finalRole,
                        isDarkMode = currentDark
                    )
                )
            } catch (e: Exception) {
                Log.e("RootChartVM", "Failed to save user profile", e)
            }
        }
    }

    fun updateCurrentProfile(name: String, role: String) {
        val finalName = if (name.isBlank()) "Clinician" else name.trim()
        val finalRole = if (role.isBlank()) "Doctor" else role
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val existingProfile = userProfileDao.getUserProfileSync()
                val wsId = existingProfile?.workspaceId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                val currentDark = if (uiPrefs.contains("dark_override")) {
                    existingProfile?.isDarkMode ?: (_themeOverride.value ?: false)
                } else {
                    _themeOverride.value ?: false
                }
                val workspaceDao = db.workspaceDao()
                workspaceDao.deleteByWorkspaceId(wsId)
                workspaceDao.insertWorkspace(
                    ClinicianWorkspaceEntity(
                        clinicianName = finalName,
                        workspaceId = wsId,
                        role = finalRole
                    )
                )
                db.caseDao().updateClinicianNameForWorkspace(wsId, finalName)
                userProfileDao.insertProfile(
                    UserProfile(
                        id = 1,
                        workspaceId = wsId,
                        clinicianName = finalName,
                        role = finalRole,
                        isDarkMode = currentDark
                    )
                )
            } catch (e: Exception) {
                Log.e("RootChartVM", "Failed to update current profile", e)
            }
        }
    }

    fun logout() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                userProfileDao.clearProfile()
            } catch (e: Exception) {
                Log.e("RootChartVM", "Failed to clear user profile on logout", e)
            } finally {
                _activeCase.value = null
                _isQuickRepOpen.value = false
                _activeVisualMmEntry.value = null
                _selectedMmBook.value = MateriaMedicaRepository.BOOK_ALL
                _currentTab.value = com.example.ui.components.NavTab.HOME
            }
        }
    }

    fun openQuickRepertorization() {
        _isQuickRepOpen.value = true
    }

    fun closeQuickRepertorization() {
        _isQuickRepOpen.value = false
    }

    fun clearQuickRepertorization() {
        _quickRepRubrics.value = emptyList()
        _quickRepClinicalNote.value = ""
        _quickRepSortByCoverage.value = false
    }

    fun addQuickRepRubric(rubric: SelectedRubric) {
        if (_quickRepRubrics.value.none { it.id == rubric.id }) {
            _quickRepRubrics.value = _quickRepRubrics.value + rubric
        }
    }

    fun removeQuickRepRubric(rubricId: Long) {
        _quickRepRubrics.value = _quickRepRubrics.value.filterNot { it.id == rubricId }
    }

    fun updateQuickRepRubric(updated: SelectedRubric) {
        _quickRepRubrics.value = _quickRepRubrics.value.map {
            if (it.id == updated.id) updated else it
        }
    }

    fun setQuickRepRepertoryType(type: String) {
        _quickRepRepertoryType.value = type
    }

    fun setQuickRepClinicalNote(note: String) {
        _quickRepClinicalNote.value = note
    }

    fun setQuickRepSortByCoverage(sortByCoverage: Boolean) {
        _quickRepSortByCoverage.value = sortByCoverage
    }

    fun saveQuickRepAsCase(
        patientName: String,
        patientAge: String,
        caseType: String,
        prescribedRemedy: String,
        onResult: ((Boolean) -> Unit)? = null
    ) {
        val clinicianName = userProfile.value?.clinicianName?.ifBlank { "Dr. Clinician" } ?: "Dr. Clinician"
        val wsId = userProfile.value?.workspaceId?.takeIf { it.isNotBlank() } ?: "default_workspace"
        val normalizedType = if (caseType.equals("CHRONIC", ignoreCase = true)) "CHRONIC" else "ACUTE"
        val targetStep = if (normalizedType == "ACUTE") 17 else 23
        val cleanName = patientName.trim().ifBlank { "Quick Consult" }
        val cleanNote = _quickRepClinicalNote.value.trim()
        val extractedAnalysis = KentHierarchyHelper.extractQuickNoteSymptoms(cleanNote)
        val extractedEvaluations = extractedAnalysis.map { item ->
            com.example.data.SymptomEvaluationItem(
                symptomText = item.symptomText,
                grade = KentHierarchyHelper.suggestedEvaluationGrade(item.type, item.frequency),
                type = item.type,
                frequency = item.frequency
            )
        }

        val form = ClinicalFormData(
            name = cleanName,
            age = patientAge.trim(),
            chronicChiefComplaint = cleanNote,
            lsmcRows = if (normalizedType == "ACUTE" && cleanNote.isNotBlank()) {
                listOf(com.example.data.LsmcRow(sensation = cleanNote))
            } else {
                listOf(com.example.data.LsmcRow())
            },
            symptomAnalysisList = extractedAnalysis,
            symptomEvaluationList = extractedEvaluations,
            totalityNotes = cleanNote,
            repertoryType = _quickRepRepertoryType.value,
            prescribedRemedy = prescribedRemedy.trim()
        )

        val baseCase = CaseEntity(
            id = UUID.randomUUID().toString(),
            workspaceId = wsId,
            caseType = normalizedType,
            clinicianName = clinicianName,
            dateCreated = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis(),
            isCompleted = prescribedRemedy.isNotBlank(),
            currentStep = targetStep,
            patientName = cleanName,
            patientAge = patientAge.trim(),
            chiefComplaint = cleanNote,
            caseDate = KentObservationsCatalog.todayDateFormatted(),
            selectedRubricsJson = RepertoryRepository.serializeSelectedRubrics(_quickRepRubrics.value),
            prescribedRemedy = prescribedRemedy.trim()
        )
        val finalCase = form.toCaseEntity(baseCase).copy(
            currentStep = targetStep,
            selectedRubricsJson = RepertoryRepository.serializeSelectedRubrics(_quickRepRubrics.value),
            prescribedRemedy = prescribedRemedy.trim(),
            isCompleted = prescribedRemedy.isNotBlank()
        )

        viewModelScope.launch {
            _isSaving.value = true
            _saveError.value = null
            try {
                caseRepository.saveCase(finalCase)
                _isSaving.value = false
                _isQuickRepOpen.value = false
                clearQuickRepertorization()
                _currentTab.value = com.example.ui.components.NavTab.LIBRARY
                onResult?.invoke(true)
            } catch (e: Exception) {
                Log.e("RootChartVM", "Failed to save Quick Repertorization as Case", e)
                _saveError.value = "Failed to save case: ${e.localizedMessage ?: "Storage error"}"
                _isSaving.value = false
                onResult?.invoke(false)
            }
        }
    }

    fun startNewCase(caseType: String) {
        val clinicianName = userProfile.value?.clinicianName?.ifBlank { "Dr. Clinician" } ?: "Dr. Clinician"
        val wsId = userProfile.value?.workspaceId ?: "default_workspace"
        val newCase = CaseEntity(
            id = UUID.randomUUID().toString(),
            workspaceId = wsId,
            caseType = caseType.uppercase(),
            clinicianName = clinicianName,
            caseDate = KentObservationsCatalog.todayDateFormatted(),
            dateCreated = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis()
        )
        _activeCase.value = newCase
    }

    fun startNewCaseWithRemedy(caseType: String, remedyAbbrev: String, remedyFullName: String) {
        val clinicianName = userProfile.value?.clinicianName?.ifBlank { "Dr. Clinician" } ?: "Dr. Clinician"
        val wsId = userProfile.value?.workspaceId ?: "default_workspace"
        val normalizedType = if (caseType.equals("CHRONIC", ignoreCase = true)) "CHRONIC" else "ACUTE"
        val baseCase = CaseEntity(
            id = UUID.randomUUID().toString(),
            workspaceId = wsId,
            caseType = normalizedType,
            clinicianName = clinicianName,
            caseDate = KentObservationsCatalog.todayDateFormatted(),
            dateCreated = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis()
        )
        val prefilledForm = ClinicalFormData(
            prescribedRemedy = remedyAbbrev.trim(),
            prescribedRemedyFullName = remedyFullName.trim()
        )
        _activeVisualMmEntry.value = null
        _activeCase.value = prefilledForm.toCaseEntity(baseCase).copy(currentStep = 0)
    }

    fun openExistingCase(caseId: String) {
        viewModelScope.launch {
            val existing = caseRepository.getCaseByIdSync(caseId)
            _activeCase.value = existing
        }
    }

    fun saveActiveCase(caseEntity: CaseEntity, onResult: ((Boolean) -> Unit)? = null) {
        val currentWs = userProfile.value?.workspaceId ?: "default_workspace"
        val toSave = if (caseEntity.workspaceId.isBlank() || caseEntity.workspaceId == "default_workspace") {
            caseEntity.copy(workspaceId = currentWs)
        } else {
            caseEntity
        }
        _activeCase.value = toSave
        viewModelScope.launch {
            _isSaving.value = true
            _saveError.value = null
            try {
                caseRepository.saveCase(toSave)
                _isSaving.value = false
                onResult?.invoke(true)
            } catch (e: Exception) {
                Log.e("RootChartVM", "Failed to save active case", e)
                _saveError.value = "Failed to save case draft: ${e.localizedMessage ?: "Storage error"}"
                _isSaving.value = false
                onResult?.invoke(false)
            }
        }
    }

    fun finishActiveCase(caseEntity: CaseEntity, onResult: ((Boolean) -> Unit)? = null) {
        val currentWs = userProfile.value?.workspaceId ?: "default_workspace"
        val toSave = if (caseEntity.workspaceId.isBlank() || caseEntity.workspaceId == "default_workspace") {
            caseEntity.copy(workspaceId = currentWs)
        } else {
            caseEntity
        }
        viewModelScope.launch {
            _isSaving.value = true
            _saveError.value = null
            val completed = toSave.copy(
                isCompleted = true,
                dateModified = System.currentTimeMillis()
            )
            try {
                caseRepository.saveCase(completed)
                _isSaving.value = false
                _activeCase.value = null
                _justCompletedCase.value = completed
                _currentTab.value = com.example.ui.components.NavTab.LIBRARY
                onResult?.invoke(true)
            } catch (e: Exception) {
                Log.e("RootChartVM", "Failed to finish and save case", e)
                _saveError.value = "Failed to save completed case: ${e.localizedMessage ?: "Database write failed"}"
                _isSaving.value = false
                // CRITICAL: Keep current case data available! Do NOT set _activeCase.value = null!
                onResult?.invoke(false)
            }
        }
    }

    fun closeActiveCase(saveDraft: CaseEntity? = null) {
        if (saveDraft != null) {
            val currentWs = userProfile.value?.workspaceId ?: "default_workspace"
            val toSave = if (saveDraft.workspaceId.isBlank() || saveDraft.workspaceId == "default_workspace") {
                saveDraft.copy(workspaceId = currentWs)
            } else {
                saveDraft
            }
            viewModelScope.launch {
                try {
                    caseRepository.saveCase(toSave)
                } catch (e: Exception) {
                    Log.e("RootChartVM", "Failed to save draft before closing", e)
                } finally {
                    _activeCase.value = null
                }
            }
        } else {
            _activeCase.value = null
        }
    }

    fun duplicateCase(caseId: String) {
        viewModelScope.launch {
            caseRepository.duplicateCase(caseId)
        }
    }

    fun deleteCase(caseId: String) {
        viewModelScope.launch {
            caseRepository.deleteCase(caseId)
            if (_activeCase.value?.id == caseId) {
                _activeCase.value = null
            }
        }
    }

    fun markFollowUpDone(caseId: String) {
        viewModelScope.launch {
            val existing = caseRepository.getCaseByIdSync(caseId) ?: return@launch
            val form = ClinicalFormData.fromCaseEntity(existing).copy(followUpCompleted = true)
            val updated = form.toCaseEntity(existing).copy(dateModified = System.currentTimeMillis())
            caseRepository.saveCase(updated)
        }
    }

    fun rescheduleFollowUp(caseId: String, newDateStr: String) {
        viewModelScope.launch {
            val existing = caseRepository.getCaseByIdSync(caseId) ?: return@launch
            val form = ClinicalFormData.fromCaseEntity(existing).copy(
                followUpDate = newDateStr.trim(),
                followUpCompleted = false
            )
            val updated = form.toCaseEntity(existing).copy(dateModified = System.currentTimeMillis())
            caseRepository.saveCase(updated)
        }
    }

    fun updateCasePhone(caseId: String, newPhone: String) {
        viewModelScope.launch {
            val existing = caseRepository.getCaseByIdSync(caseId) ?: return@launch
            val form = ClinicalFormData.fromCaseEntity(existing).copy(phone = newPhone.trim())
            val updated = form.toCaseEntity(existing).copy(dateModified = System.currentTimeMillis())
            caseRepository.saveCase(updated)
            if (_justCompletedCase.value?.id == caseId) {
                _justCompletedCase.value = updated
            }
        }
    }

    fun triggerRepertoryImport() {
        viewModelScope.launch {
            RepertoryJsonImporter.importRepertoryDatasets(
                context = getApplication(),
                rubricDao = db.rubricDao(),
                remedyDao = db.remedyDao(),
                onProgress = { progress ->
                    _importProgress.value = progress
                }
            )
        }
    }

    fun importDatasetFromUri(uri: Uri, isKent: Boolean) {
        viewModelScope.launch {
            RepertoryJsonImporter.importFromUri(
                context = getApplication(),
                uri = uri,
                isKent = isKent,
                rubricDao = db.rubricDao(),
                remedyDao = db.remedyDao(),
                onProgress = { progress ->
                    _importProgress.value = progress
                }
            )
        }
    }

    private val _mmImportStatus = MutableStateFlow<String?>(null)
    val mmImportStatus: StateFlow<String?> = _mmImportStatus.asStateFlow()

    private val _viewingMateriaMedicaRemedy = MutableStateFlow<String?>(null)
    val viewingMateriaMedicaRemedy: StateFlow<String?> = _viewingMateriaMedicaRemedy.asStateFlow()

    fun openMateriaMedica(abbreviation: String) {
        _viewingMateriaMedicaRemedy.value = abbreviation
    }

    fun closeMateriaMedica() {
        _viewingMateriaMedicaRemedy.value = null
    }

    fun importMateriaMedicaFromUri(uri: Uri) {
        viewModelScope.launch {
            _mmImportStatus.value = "Starting Boericke Materia Medica import..."
            try {
                val result = com.example.data.OorepMateriaMedicaImporter.importFromUri(
                    context = getApplication(),
                    uri = uri,
                    materiaMedicaDao = db.materiaMedicaDao(),
                    remedyDao = db.remedyDao(),
                    onProgress = { progress: ImportProgress ->
                        _mmImportStatus.value = progress.currentStatus
                    }
                )
                _mmImportStatus.value = if (result.success) {
                    "Import successful: ${result.remediesCount} remedies and ${result.sectionsCount} sections."
                } else {
                    "Import failed: ${result.message}"
                }
            } catch (e: Exception) {
                _mmImportStatus.value = "Error during import: ${e.localizedMessage}"
            }
        }
    }

    fun checkAndImportLocalMateriaMedicaDump() {
        viewModelScope.launch(Dispatchers.IO) {
            if (db.materiaMedicaDao().getTotalSectionCountSync() > 0) return@launch
            com.example.data.OorepMateriaMedicaImporter.autoCheckAndImportWorkspaceFiles(
                context = getApplication(),
                materiaMedicaDao = db.materiaMedicaDao(),
                remedyDao = db.remedyDao(),
                onProgress = { progress: ImportProgress ->
                    _mmImportStatus.value = progress.currentStatus
                }
            )
        }
    }
}
