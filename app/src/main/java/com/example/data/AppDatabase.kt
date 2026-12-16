package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfile::class,
        RubricEntity::class,
        RemedyNameEntity::class,
        CaseEntity::class,
        MateriaMedicaEntity::class,
        ClinicianWorkspaceEntity::class,
        ReferenceSectionEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun rubricDao(): RubricDao
    abstract fun remedyDao(): RemedyDao
    abstract fun caseDao(): CaseDao
    abstract fun materiaMedicaDao(): MateriaMedicaDao
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun referenceBookDao(): ReferenceBookDao

    companion object {
        private const val TAG = "AppDatabase"
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private fun hasColumn(db: SupportSQLiteDatabase, tableName: String, columnName: String): Boolean {
            return try {
                db.query("PRAGMA table_info($tableName)").use { cursor ->
                    val nameIndex = cursor.getColumnIndex("name")
                    if (nameIndex != -1) {
                        while (cursor.moveToNext()) {
                            if (cursor.getString(nameIndex).equals(columnName, ignoreCase = true)) {
                                return true
                            }
                        }
                    }
                    false
                }
            } catch (e: Exception) {
                false
            }
        }

        private fun ensureColumn(db: SupportSQLiteDatabase, tableName: String, columnName: String, columnDef: String) {
            try {
                if (!hasColumn(db, tableName, columnName)) {
                    db.execSQL("ALTER TABLE $tableName ADD COLUMN $columnName $columnDef")
                }
            } catch (e: Exception) {
                Log.w(TAG, "ensureColumn $tableName.$columnName skipped: ${e.message}")
            }
        }

        private fun ensureRubricsFts4Index(db: SupportSQLiteDatabase) {
            try {
                var ftsExists = false
                var hasSourceCol = false
                db.query("SELECT 1 FROM sqlite_master WHERE type='table' AND name='kent_rubrics_fts' LIMIT 1").use { c ->
                    ftsExists = c.moveToFirst()
                }
                if (ftsExists) {
                    hasSourceCol = hasColumn(db, "kent_rubrics_fts", "source")
                }
                if (!ftsExists || !hasSourceCol) {
                    db.execSQL("DROP TRIGGER IF EXISTS kent_rubrics_fts_ai")
                    db.execSQL("DROP TRIGGER IF EXISTS kent_rubrics_fts_ad")
                    db.execSQL("DROP TRIGGER IF EXISTS kent_rubrics_fts_au")
                    db.execSQL("DROP TABLE IF EXISTS kent_rubrics_fts")
                    db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS kent_rubrics_fts USING fts4(content='kent_rubrics', chapter, rubricText, source)")
                    db.execSQL("""
                        CREATE TRIGGER IF NOT EXISTS kent_rubrics_fts_ai AFTER INSERT ON kent_rubrics BEGIN
                            INSERT INTO kent_rubrics_fts(docid, chapter, rubricText, source) VALUES (new.id, new.chapter, new.rubricText, COALESCE(new.source, 'Kent'));
                        END
                    """.trimIndent())
                    db.execSQL("""
                        CREATE TRIGGER IF NOT EXISTS kent_rubrics_fts_ad AFTER DELETE ON kent_rubrics BEGIN
                            INSERT INTO kent_rubrics_fts(kent_rubrics_fts, docid, chapter, rubricText, source) VALUES ('delete', old.id, old.chapter, old.rubricText, COALESCE(old.source, 'Kent'));
                        END
                    """.trimIndent())
                    db.execSQL("""
                        CREATE TRIGGER IF NOT EXISTS kent_rubrics_fts_au AFTER UPDATE ON kent_rubrics BEGIN
                            INSERT INTO kent_rubrics_fts(kent_rubrics_fts, docid, chapter, rubricText, source) VALUES ('delete', old.id, old.chapter, old.rubricText, COALESCE(old.source, 'Kent'));
                            INSERT INTO kent_rubrics_fts(docid, chapter, rubricText, source) VALUES (new.id, new.chapter, new.rubricText, COALESCE(new.source, 'Kent'));
                        END
                    """.trimIndent())
                    db.execSQL("INSERT INTO kent_rubrics_fts(kent_rubrics_fts) VALUES('rebuild')")
                    Log.d(TAG, "Built FTS4 index on kent_rubrics successfully")
                }
            } catch (e: Exception) {
                Log.w(TAG, "FTS4 setup skipped (LIKE fallback active): ${e.message}")
            }
        }

        private fun ensureMateriaMedicaFts4Index(db: SupportSQLiteDatabase) {
            try {
                var ftsExists = false
                db.query("SELECT 1 FROM sqlite_master WHERE type='table' AND name='materia_medica_fts' LIMIT 1").use { c ->
                    ftsExists = c.moveToFirst()
                }
                if (!ftsExists) {
                    db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS materia_medica_fts USING fts4(content='materia_medica', remedyAbbreviation, remedyFullName, section, symptomText, bookSource)")
                    db.execSQL("""
                        CREATE TRIGGER IF NOT EXISTS materia_medica_fts_ai AFTER INSERT ON materia_medica BEGIN
                            INSERT INTO materia_medica_fts(docid, remedyAbbreviation, remedyFullName, section, symptomText, bookSource)
                            VALUES (new.id, new.remedyAbbreviation, new.remedyFullName, new.section, new.symptomText, COALESCE(new.bookSource, 'Boericke'));
                        END
                    """.trimIndent())
                    db.execSQL("""
                        CREATE TRIGGER IF NOT EXISTS materia_medica_fts_ad AFTER DELETE ON materia_medica BEGIN
                            INSERT INTO materia_medica_fts(materia_medica_fts, docid, remedyAbbreviation, remedyFullName, section, symptomText, bookSource)
                            VALUES ('delete', old.id, old.remedyAbbreviation, old.remedyFullName, old.section, old.symptomText, COALESCE(old.bookSource, 'Boericke'));
                        END
                    """.trimIndent())
                    db.execSQL("""
                        CREATE TRIGGER IF NOT EXISTS materia_medica_fts_au AFTER UPDATE ON materia_medica BEGIN
                            INSERT INTO materia_medica_fts(materia_medica_fts, docid, remedyAbbreviation, remedyFullName, section, symptomText, bookSource)
                            VALUES ('delete', old.id, old.remedyAbbreviation, old.remedyFullName, old.section, old.symptomText, COALESCE(old.bookSource, 'Boericke'));
                            INSERT INTO materia_medica_fts(docid, remedyAbbreviation, remedyFullName, section, symptomText, bookSource)
                            VALUES (new.id, new.remedyAbbreviation, new.remedyFullName, new.section, new.symptomText, COALESCE(new.bookSource, 'Boericke'));
                        END
                    """.trimIndent())
                    db.execSQL("INSERT INTO materia_medica_fts(materia_medica_fts) VALUES('rebuild')")
                    Log.d(TAG, "Built FTS4 index on materia_medica successfully")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Materia Medica FTS4 setup skipped (LIKE fallback active): ${e.message}")
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                ensureColumn(db, "clinical_cases", "workspaceId", "TEXT NOT NULL DEFAULT 'default_workspace'")
                ensureColumn(db, "user_profile", "workspaceId", "TEXT NOT NULL DEFAULT 'default_workspace'")
                ensureColumn(db, "materia_medica", "bookSource", "TEXT NOT NULL DEFAULT 'Boericke'")
                ensureColumn(db, "kent_rubrics", "source", "TEXT DEFAULT 'Kent'")
                try {
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_kent_rubrics_source ON kent_rubrics (source)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_materia_medica_bookSource ON materia_medica (bookSource)")
                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS reference_books (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            bookKey TEXT NOT NULL,
                            bookTitle TEXT NOT NULL,
                            chapterOrSection TEXT NOT NULL,
                            sectionOrder INTEGER NOT NULL,
                            title TEXT NOT NULL,
                            contentText TEXT NOT NULL,
                            notesText TEXT NOT NULL DEFAULT ''
                        )
                    """.trimIndent())
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_reference_books_bookKey ON reference_books (bookKey)")
                } catch (e: Exception) {
                    Log.w(TAG, "MIGRATION_1_2: extended tables/indexes: ${e.message}")
                }
                try {
                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS clinician_workspaces (
                            clinicianName TEXT PRIMARY KEY NOT NULL,
                            workspaceId TEXT NOT NULL,
                            role TEXT NOT NULL DEFAULT 'Doctor',
                            lastLogin INTEGER NOT NULL DEFAULT 0
                        )
                    """.trimIndent())
                } catch (e: Exception) {
                    Log.w(TAG, "MIGRATION_1_2: clinician_workspaces table creation: ${e.message}")
                }
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            val dbName = "rootchart_clinical_v6.db"
            val newDbFile = context.getDatabasePath(dbName)
            val cached = INSTANCE
            if (cached != null && cached.isOpen && newDbFile.exists()) {
                return cached
            }
            return synchronized(this) {
                val recheck = INSTANCE
                if (recheck != null && recheck.isOpen && newDbFile.exists()) {
                    return@synchronized recheck
                }
                val prevDbFiles = listOf(
                    context.getDatabasePath("rootchart_clinical_v5.db"),
                    context.getDatabasePath("rootchart_clinical_v4.db"),
                    context.getDatabasePath("rootchart_clinical_v3.db"),
                    context.getDatabasePath("rootchart_clinical_v2.db"),
                    context.getDatabasePath("rootchart_clinical.db")
                )

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    dbName
                )
                    .createFromAsset("database/rootchart_clinical.db")
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : RoomDatabase.Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            try {
                                // Guarantee required schema columns exist without redundant ALTER TABLE calls
                                ensureColumn(db, "clinical_cases", "workspaceId", "TEXT NOT NULL DEFAULT 'default_workspace'")
                                ensureColumn(db, "user_profile", "workspaceId", "TEXT NOT NULL DEFAULT 'default_workspace'")
                                ensureColumn(db, "materia_medica", "bookSource", "TEXT NOT NULL DEFAULT 'Boericke'")
                                ensureColumn(db, "kent_rubrics", "source", "TEXT DEFAULT 'Kent'")
                                try {
                                    db.execSQL("CREATE INDEX IF NOT EXISTS index_materia_medica_bookSource ON materia_medica (bookSource)")
                                    db.execSQL("CREATE INDEX IF NOT EXISTS index_materia_medica_remedyFullName ON materia_medica (remedyFullName)")
                                    db.execSQL("CREATE INDEX IF NOT EXISTS index_kent_rubrics_source ON kent_rubrics (source)")
                                    db.execSQL("""
                                        CREATE TABLE IF NOT EXISTS reference_books (
                                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                            bookKey TEXT NOT NULL,
                                            bookTitle TEXT NOT NULL,
                                            chapterOrSection TEXT NOT NULL,
                                            sectionOrder INTEGER NOT NULL,
                                            title TEXT NOT NULL,
                                            contentText TEXT NOT NULL,
                                            notesText TEXT NOT NULL DEFAULT ''
                                        )
                                    """.trimIndent())
                                    db.execSQL("CREATE INDEX IF NOT EXISTS index_reference_books_bookKey ON reference_books (bookKey)")
                                } catch (_: Exception) {}
                                try {
                                    db.execSQL("""
                                        CREATE TABLE IF NOT EXISTS clinician_workspaces (
                                            clinicianName TEXT PRIMARY KEY NOT NULL,
                                            workspaceId TEXT NOT NULL,
                                            role TEXT NOT NULL DEFAULT 'Doctor',
                                            lastLogin INTEGER NOT NULL DEFAULT 0
                                        )
                                    """.trimIndent())
                                } catch (_: Exception) {}

                                val migrationPrefs = context.getSharedPreferences("rootchart_db_prefs", Context.MODE_PRIVATE)
                                val legacyMigrated = migrationPrefs.getBoolean("legacy_migration_v6_done", false)

                                if (!legacyMigrated) {
                                    var profileCount = 0
                                    val c = db.query("SELECT COUNT(*) FROM user_profile")
                                    if (c.moveToFirst()) {
                                        profileCount = c.getInt(0)
                                    }
                                    c.close()

                                    for (prevFile in prevDbFiles) {
                                        if (prevFile.exists() && prevFile.length() > 0) {
                                            try {
                                                val oldDb = SQLiteDatabase.openDatabase(prevFile.path, null, SQLiteDatabase.OPEN_READONLY)

                                                // Migrate user profile if not yet migrated
                                                if (profileCount == 0) {
                                                    val hasWsCol = oldDb.rawQuery("PRAGMA table_info(user_profile)", null).use { pInfo ->
                                                        val nIdx = pInfo.getColumnIndex("name")
                                                        var found = false
                                                        while (pInfo.moveToNext()) {
                                                            if (nIdx != -1 && pInfo.getString(nIdx).equals("workspaceId", ignoreCase = true)) {
                                                                found = true
                                                                break
                                                            }
                                                        }
                                                        found
                                                    }
                                                    val profileQuery = if (hasWsCol) {
                                                        "SELECT id, clinicianName, role, isDarkMode, createdAt, workspaceId FROM user_profile LIMIT 1"
                                                    } else {
                                                        "SELECT id, clinicianName, role, isDarkMode, createdAt FROM user_profile LIMIT 1"
                                                    }
                                                    val profileCursor = oldDb.rawQuery(profileQuery, null)
                                                    if (profileCursor.moveToFirst()) {
                                                        val id = profileCursor.getLong(0)
                                                        val name = profileCursor.getString(1)
                                                        val role = profileCursor.getString(2)
                                                        val isDark = profileCursor.getInt(3)
                                                        val createdAt = profileCursor.getLong(4)
                                                        val wsId = if (hasWsCol && profileCursor.columnCount > 5) {
                                                            profileCursor.getString(5)?.takeIf { it.isNotBlank() } ?: "default_workspace"
                                                        } else {
                                                            "default_workspace"
                                                        }
                                                        db.execSQL(
                                                            "INSERT OR IGNORE INTO user_profile (id, workspaceId, clinicianName, role, isDarkMode, createdAt) VALUES (?, ?, ?, ?, ?, ?)",
                                                            arrayOf(id, wsId, name, role, isDark, createdAt)
                                                        )
                                                        profileCount++
                                                    }
                                                    profileCursor.close()
                                                }

                                                // Migrate existing clinical cases if present
                                                val casesCursor = oldDb.rawQuery("SELECT * FROM clinical_cases", null)
                                                val colNames = casesCursor.columnNames
                                                while (casesCursor.moveToNext()) {
                                                    val cols = colNames.joinToString(", ")
                                                    val placeholders = colNames.map { "?" }.joinToString(", ")
                                                    val values = Array<Any?>(colNames.size) { i ->
                                                        when (casesCursor.getType(i)) {
                                                            android.database.Cursor.FIELD_TYPE_INTEGER -> casesCursor.getLong(i)
                                                            android.database.Cursor.FIELD_TYPE_FLOAT -> casesCursor.getDouble(i)
                                                            android.database.Cursor.FIELD_TYPE_STRING -> casesCursor.getString(i)
                                                            android.database.Cursor.FIELD_TYPE_BLOB -> casesCursor.getBlob(i)
                                                            else -> null
                                                        }
                                                    }
                                                    db.execSQL("INSERT OR IGNORE INTO clinical_cases ($cols) VALUES ($placeholders)", values)
                                                }
                                                casesCursor.close()
                                                oldDb.close()
                                                Log.d(TAG, "Migrated profile and cases from ${prevFile.name}")
                                            } catch (e: Exception) {
                                                Log.w(TAG, "Migration from ${prevFile.name} skipped: ${e.message}")
                                            }
                                        }
                                    }
                                    migrationPrefs.edit().putBoolean("legacy_migration_v6_done", true).apply()
                                }

                                if (!migrationPrefs.getBoolean("pruned_invalid_reps_b48", false)) {
                                    try {
                                        db.execSQL("DELETE FROM kent_rubrics WHERE source IN ('Boger', 'Roberts', 'Nash')")
                                        var ftsPresent = false
                                        db.query("SELECT 1 FROM sqlite_master WHERE type='table' AND name='kent_rubrics_fts' LIMIT 1").use { c ->
                                            ftsPresent = c.moveToFirst()
                                        }
                                        if (ftsPresent) {
                                            db.execSQL("INSERT INTO kent_rubrics_fts(kent_rubrics_fts) VALUES('rebuild')")
                                        }
                                    } catch (e: Exception) {
                                        Log.w(TAG, "Prune legacy unverified repertories skipped: ${e.message}")
                                    }
                                    migrationPrefs.edit().putBoolean("pruned_invalid_reps_b48", true).apply()
                                }

                                // Verify and ensure Materia Medica is populated
                                var mmCount = 0
                                val mmCursor = db.query("SELECT COUNT(*) FROM materia_medica")
                                if (mmCursor.moveToFirst()) {
                                    mmCount = mmCursor.getInt(0)
                                }
                                mmCursor.close()

                                if (mmCount == 0) {
                                    try {
                                        val tempAssetDb = java.io.File(context.cacheDir, "temp_asset_bundle.db")
                                        context.assets.open("database/rootchart_clinical.db").use { input ->
                                            tempAssetDb.outputStream().use { output ->
                                                input.copyTo(output)
                                            }
                                        }
                                        val assetDb = SQLiteDatabase.openDatabase(tempAssetDb.path, null, SQLiteDatabase.OPEN_READONLY)
                                        val secCursor = assetDb.rawQuery("SELECT remedyAbbreviation, remedyFullName, section, symptomText, bookSource FROM materia_medica", null)
                                        db.beginTransaction()
                                        try {
                                            while (secCursor.moveToNext()) {
                                                db.execSQL(
                                                    "INSERT OR IGNORE INTO materia_medica (remedyAbbreviation, remedyFullName, section, symptomText, bookSource) VALUES (?, ?, ?, ?, ?)",
                                                    arrayOf(secCursor.getString(0), secCursor.getString(1), secCursor.getString(2), secCursor.getString(3), secCursor.getString(4) ?: "Boericke")
                                                )
                                            }
                                            db.setTransactionSuccessful()
                                        } finally {
                                            db.endTransaction()
                                            secCursor.close()
                                            assetDb.close()
                                            tempAssetDb.delete()
                                        }
                                        Log.d(TAG, "Pre-bundled Materia Medica populated successfully in onOpen")
                                    } catch (e: Exception) {
                                        Log.w(TAG, "Materia medica sync fallback skipped: ${e.message}")
                                    }
                                }

                                // Ensure FTS4 full-text index exists for instant search across rubrics & Materia Medica
                                ensureRubricsFts4Index(db)
                                ensureMateriaMedicaFts4Index(db)
                            } catch (e: Exception) {
                                Log.e(TAG, "Error in onOpen database initialization", e)
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
