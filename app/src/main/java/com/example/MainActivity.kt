package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.data.ClinicalFormData
import com.example.ui.RootChartViewModel
import com.example.ui.components.NavTab
import com.example.ui.components.NewCaseBottomSheet
import com.example.ui.components.PatientRxShareDialog
import com.example.ui.components.RootChartBottomBar
import com.example.ui.components.StartCaseProtocolSheet
import com.example.ui.screens.CaseFlowScreen
import com.example.ui.screens.CaseLibraryScreen
import com.example.ui.screens.ClinicalReferenceScreen
import com.example.ui.screens.EntryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuickRepertorizationScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.materiamedica.MateriaMedicaBrowserScreen
import com.example.ui.screens.materiamedica.VisualMateriaMedicaScreen
import com.example.ui.theme.GlassBackgroundScaffold
import com.example.ui.theme.RootChartTheme

class MainActivity : ComponentActivity() {

    private val viewModel: RootChartViewModel by viewModels()

    @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.data.configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val themeOverride by viewModel.themeOverride.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDark = themeOverride ?: systemDark
            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                    }
                )
            }
            val userProfile by viewModel.userProfile.collectAsState()
            val activeCase by viewModel.activeCase.collectAsState()
            val caseList by viewModel.caseList.collectAsState()
            val totalCount by viewModel.totalCaseCount.collectAsState()
            val acuteCount by viewModel.acuteCaseCount.collectAsState()
            val chronicCount by viewModel.chronicCaseCount.collectAsState()
            val rubricCount by viewModel.rubricCount.collectAsState()
            val remedyCount by viewModel.remedyCount.collectAsState()
            val knownClinicians by viewModel.knownClinicians.collectAsState()
            val importProgress by viewModel.importProgress.collectAsState()
            val currentTab by viewModel.currentTab.collectAsState()
            val isQuickRepOpen by viewModel.isQuickRepOpen.collectAsState()
            val isReferenceHubOpen by viewModel.isReferenceHubOpen.collectAsState()
            val activeVisualMmEntry by viewModel.activeVisualMmEntry.collectAsState()
            val selectedMmBook by viewModel.selectedMmBook.collectAsState()
            val mmSummaries by viewModel.mmSummariesForSelectedBook.collectAsState()
            val mmDistinctRemedies by viewModel.mmRemedyCount.collectAsState()
            val mmTotalSections by viewModel.mmSectionCount.collectAsState()
            val quickRepRubrics by viewModel.quickRepRubrics.collectAsState()
            val quickRepRepertoryType by viewModel.quickRepRepertoryType.collectAsState()
            val quickRepClinicalNote by viewModel.quickRepClinicalNote.collectAsState()
            val quickRepSortByCoverage by viewModel.quickRepSortByCoverage.collectAsState()
            val isSaving by viewModel.isSaving.collectAsState()
            val saveError by viewModel.saveError.collectAsState()
            val justCompletedCase by viewModel.justCompletedCase.collectAsState()

            // Auto-trigger repertory import on first launch only if truly empty after database initialized
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(1000)
                if (viewModel.rubricCount.value == 0 && !viewModel.importProgress.value.isImporting) {
                    viewModel.triggerRepertoryImport()
                }
            }

            RootChartTheme(darkTheme = isDark) {
                if (userProfile == null) {
                    // Entry Screen for clinician registration
                    EntryScreen(
                        isDark = isDark,
                        knownClinicians = knownClinicians,
                        onProfileCreated = { name, role ->
                            viewModel.saveUserProfile(name, role)
                        }
                    )
                } else if (activeCase != null) {
                    // Active Step-by-Step Case Taking Flow
                    CaseFlowScreen(
                        initialCase = activeCase!!,
                        repertoryRepository = viewModel.repertoryRepository,
                        materiaMedicaRepository = viewModel.materiaMedicaRepository,
                        rubricCount = rubricCount,
                        remedyCount = remedyCount,
                        onSaveCase = { updated -> viewModel.saveActiveCase(updated) },
                        onFinishCase = { completed -> viewModel.finishActiveCase(completed) },
                        onCancel = { draft -> viewModel.closeActiveCase(draft) },
                        onImportPrompt = { viewModel.triggerRepertoryImport() },
                        isDark = isDark,
                        allCases = caseList,
                        onOpenExistingCase = { id -> viewModel.openExistingCase(id) },
                        isSaving = isSaving,
                        saveError = saveError,
                        onClearSaveError = { viewModel.clearSaveError() }
                    )
                } else if (isQuickRepOpen) {
                    QuickRepertorizationScreen(
                        selectedRubrics = quickRepRubrics,
                        repertoryType = quickRepRepertoryType,
                        clinicalNote = quickRepClinicalNote,
                        sortByCoverage = quickRepSortByCoverage,
                        repertoryRepository = viewModel.repertoryRepository,
                        materiaMedicaRepository = viewModel.materiaMedicaRepository,
                        rubricCount = rubricCount,
                        remedyCount = remedyCount,
                        isDark = isDark,
                        isSaving = isSaving,
                        onAddRubric = { viewModel.addQuickRepRubric(it) },
                        onRemoveRubric = { viewModel.removeQuickRepRubric(it) },
                        onUpdateRubric = { viewModel.updateQuickRepRubric(it) },
                        onRepertoryTypeChanged = { viewModel.setQuickRepRepertoryType(it) },
                        onClinicalNoteChanged = { viewModel.setQuickRepClinicalNote(it) },
                        onToggleSortByCoverage = { viewModel.setQuickRepSortByCoverage(it) },
                        onClearAll = { viewModel.clearQuickRepertorization() },
                        onSaveAsCase = { name, age, type, remedy, onDone ->
                            viewModel.saveQuickRepAsCase(name, age, type, remedy, onDone)
                        },
                        onClose = { viewModel.closeQuickRepertorization() }
                    )
                } else if (activeVisualMmEntry != null) {
                    val visualEntry = activeVisualMmEntry
                    if (visualEntry != null) {
                        VisualMateriaMedicaScreen(
                            isDark = isDark,
                            entry = visualEntry,
                            materiaMedicaRepository = viewModel.materiaMedicaRepository,
                            onStartCaseWithRemedy = { caseType, abbrev, fullName ->
                                viewModel.startNewCaseWithRemedy(caseType, abbrev, fullName)
                            },
                            onClose = { viewModel.closeVisualMm() }
                        )
                    }
                } else if (isReferenceHubOpen) {
                    ClinicalReferenceScreen(
                        referenceBookDao = viewModel.referenceBookDao,
                        isDark = isDark,
                        onClose = { viewModel.closeReferenceHub() }
                    )
                } else {
                    // Android System Back on secondary Dashboard tabs returns cleanly to Home
                    BackHandler(enabled = currentTab != NavTab.HOME) {
                        viewModel.selectTab(NavTab.HOME)
                    }
                    // Main Dashboard Scaffold
                    MainDashboard(
                        viewModel = viewModel,
                        clinicianName = userProfile?.clinicianName?.ifBlank { "Clinician" } ?: "Clinician",
                        clinicianRole = userProfile?.role ?: "Doctor",
                        totalCases = totalCount,
                        acuteCases = acuteCount,
                        chronicCases = chronicCount,
                        caseList = caseList,
                        rubricCount = rubricCount,
                        remedyCount = remedyCount,
                        quickRepRubricCount = quickRepRubrics.size,
                        importProgress = importProgress,
                        currentTab = currentTab,
                        selectedMmBook = selectedMmBook,
                        mmSummaries = mmSummaries,
                        mmDistinctRemedies = mmDistinctRemedies,
                        mmTotalSections = mmTotalSections,
                        onTabSelected = { viewModel.selectTab(it) },
                        isDark = isDark
                    )

                    justCompletedCase?.let { completedCase ->
                        val completedForm = remember(completedCase.id, completedCase.dateModified) {
                            ClinicalFormData.fromCaseEntity(completedCase)
                        }
                        PatientRxShareDialog(
                            caseEntity = completedCase,
                            formData = completedForm,
                            repertoryRepository = viewModel.repertoryRepository,
                            isDark = isDark,
                            isPostCompletion = true,
                            onPhoneUpdated = { newPhone -> viewModel.updateCasePhone(completedCase.id, newPhone) },
                            onDismiss = { viewModel.dismissCompletedCaseShare() }
                        )
                    }
                }
            }
        }
    }
}

@androidx.compose.material3.ExperimentalMaterial3Api
@Composable
fun MainDashboard(
    viewModel: RootChartViewModel,
    clinicianName: String,
    clinicianRole: String,
    totalCases: Int,
    acuteCases: Int,
    chronicCases: Int,
    caseList: List<com.example.data.CaseEntity>,
    rubricCount: Int,
    remedyCount: Int,
    quickRepRubricCount: Int = 0,
    importProgress: com.example.data.ImportProgress,
    currentTab: NavTab,
    selectedMmBook: String,
    mmSummaries: List<com.example.data.MateriaMedicaRemedySummary>,
    mmDistinctRemedies: Int,
    mmTotalSections: Int,
    onTabSelected: (NavTab) -> Unit,
    isDark: Boolean
) {
    var showNewCaseSheet by remember { mutableStateOf(false) }
    var showStartCaseSheet by remember { mutableStateOf(false) }
    val saveableStateHolder = rememberSaveableStateHolder()

    GlassBackgroundScaffold(isDark = isDark) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                RootChartBottomBar(
                    currentTab = currentTab,
                    onTabSelected = onTabSelected,
                    onNewCaseClicked = { showNewCaseSheet = true },
                    isDark = isDark
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            ) {
                Crossfade(targetState = currentTab, label = "TabCrossfade") { tab ->
                    saveableStateHolder.SaveableStateProvider(key = tab.name) {
                        when (tab) {
                            NavTab.HOME -> HomeScreen(
                                clinicianName = clinicianName,
                                clinicianRole = clinicianRole,
                                totalCases = totalCases,
                                acuteCases = acuteCases,
                                chronicCases = chronicCases,
                                caseList = caseList,
                                onStartAcute = { viewModel.startNewCase("ACUTE") },
                                onStartChronic = { viewModel.startNewCase("CHRONIC") },
                                onOpenCase = { id -> viewModel.openExistingCase(id) },
                                onViewAllLibrary = { onTabSelected(NavTab.LIBRARY) },
                                onNavigateToReports = { onTabSelected(NavTab.REPORTS) },
                                onNavigateToProfile = { onTabSelected(NavTab.PROFILE) },
                                onMarkFollowUpDone = { id -> viewModel.markFollowUpDone(id) },
                                onRescheduleFollowUp = { id, newDate -> viewModel.rescheduleFollowUp(id, newDate) },
                                isDark = isDark
                            )

                            NavTab.LIBRARY -> CaseLibraryScreen(
                                caseList = caseList,
                                repertoryRepository = viewModel.repertoryRepository,
                                onOpenCase = { id -> viewModel.openExistingCase(id) },
                                onDuplicateCase = { id -> viewModel.duplicateCase(id) },
                                onDeleteCase = { id -> viewModel.deleteCase(id) },
                                onNewCaseClicked = { showStartCaseSheet = true },
                                isDark = isDark
                            )

                            NavTab.REPORTS -> ReportsScreen(
                                caseList = caseList,
                                totalCases = totalCases,
                                acuteCases = acuteCases,
                                chronicCases = chronicCases,
                                isDark = isDark
                            )

                            NavTab.MATERIA_MEDICA -> MateriaMedicaBrowserScreen(
                                materiaMedicaRepository = viewModel.materiaMedicaRepository,
                                selectedBook = selectedMmBook,
                                preloadedSummaries = mmSummaries,
                                preloadedDistinctRemedies = mmDistinctRemedies,
                                preloadedTotalSections = mmTotalSections,
                                onSelectedBookChanged = { viewModel.setSelectedMmBook(it) },
                                onOpenVisualRemedy = { entry -> viewModel.openVisualMm(entry) },
                                isDark = isDark
                            )

                            NavTab.PROFILE -> ProfileScreen(
                                userProfile = com.example.data.UserProfile(clinicianName = clinicianName, role = clinicianRole),
                                isDark = isDark,
                                onToggleTheme = { viewModel.setDarkTheme(it) },
                                onUpdateProfile = { name, role -> viewModel.updateCurrentProfile(name, role) },
                                onLogout = { viewModel.logout() }
                            )
                        }
                    }
                }
            }
        }

        // Quick Clinical Tools Sheet (from Center Flash Button)
        if (showNewCaseSheet) {
            NewCaseBottomSheet(
                onDismiss = { showNewCaseSheet = false },
                onSelectQuickRepertorization = { viewModel.openQuickRepertorization() },
                onSelectMateriaMedica = { onTabSelected(NavTab.MATERIA_MEDICA) },
                onSelectReferenceHub = { viewModel.openReferenceHub() },
                onSelectAcute = { viewModel.startNewCase("ACUTE") },
                onSelectChronic = { viewModel.startNewCase("CHRONIC") },
                quickRepRubricCount = quickRepRubricCount,
                isDark = isDark
            )
        }

        // Start New Case Protocol Sheet (from Case Library tab)
        if (showStartCaseSheet) {
            StartCaseProtocolSheet(
                onDismiss = { showStartCaseSheet = false },
                onSelectAcute = { viewModel.startNewCase("ACUTE") },
                onSelectChronic = { viewModel.startNewCase("CHRONIC") },
                isDark = isDark
            )
        }
    }
}
