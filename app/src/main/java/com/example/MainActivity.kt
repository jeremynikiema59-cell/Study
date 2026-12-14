package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.GeminiStudyService
import com.example.ai.configureAppCheck
import com.example.data.local.StudyScrollDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.StudyRepository
import com.example.network.NetworkMonitor
import com.example.pdf.PdfProcessor
import com.example.ui.navigation.StudyTab
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.StudyScrollScreen
import com.example.ui.theme.LuminousViolet
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.StudyScrollTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextWhite
import com.example.ui.theme.VioletContainer
import com.example.ui.viewmodel.StudyScrollViewModel
import com.example.ui.viewmodel.StudyScrollViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val db = StudyScrollDatabase.getInstance(applicationContext)
        val repository = StudyRepository(db.studyScrollDao())
        val prefsRepository = UserPreferencesRepository(applicationContext)
        val pdfProcessor = PdfProcessor(applicationContext)
        val geminiService = GeminiStudyService()
        val networkMonitor = NetworkMonitor(applicationContext)

        val factory = StudyScrollViewModelFactory(
            repository = repository,
            preferencesRepository = prefsRepository,
            pdfProcessor = pdfProcessor,
            geminiService = geminiService,
            networkMonitor = networkMonitor
        )
        val viewModel = ViewModelProvider(this, factory)[StudyScrollViewModel::class.java]

        setContent {
            StudyScrollTheme {
                StudyScrollApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun StudyScrollApp(viewModel: StudyScrollViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: StudyTab.HOME.route

    val courses by viewModel.allCourses.collectAsStateWithLifecycle()
    val allCards by viewModel.allCards.collectAsStateWithLifecycle()
    val allQuizQuestions by viewModel.allQuizQuestions.collectAsStateWithLifecycle()
    val quizAttempts by viewModel.quizAttempts.collectAsStateWithLifecycle()
    val recentActivities by viewModel.recentActivities.collectAsStateWithLifecycle()
    val activeCourse by viewModel.activeCourse.collectAsStateWithLifecycle()
    val activeChapters by viewModel.activeChapters.collectAsStateWithLifecycle()
    val activeCourseCards by viewModel.activeCourseCards.collectAsStateWithLifecycle()
    val activeQuizQuestions by viewModel.activeQuizQuestions.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val scrollFilter by viewModel.scrollFilter.collectAsStateWithLifecycle()
    val selectedChapterId by viewModel.selectedChapterId.collectAsStateWithLifecycle()
    val explanationSheet by viewModel.explanationSheet.collectAsStateWithLifecycle()
    val quizSession by viewModel.quizSession.collectAsStateWithLifecycle()
    val isGeneratingExtra by viewModel.isGeneratingExtra.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusMessage()
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPdf(uri)
        }
    }

    val navigateToTab: (StudyTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MidnightNavy,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = MidnightSurface,
                        contentColor = TextWhite
                    ) {
                        StudyTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = LuminousViolet,
                                    selectedTextColor = LuminousViolet,
                                    indicatorColor = VioletContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MidnightSurface,
                        contentColor = TextWhite
                    ) {
                        StudyTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.route}"),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = LuminousViolet,
                                    selectedTextColor = LuminousViolet,
                                    indicatorColor = VioletContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = StudyTab.HOME.route
                    ) {
                        composable(StudyTab.HOME.route) {
                            HomeScreen(
                                courses = courses,
                                allCards = allCards,
                                importState = importState,
                                isOnline = isOnline,
                                onPickPdfClick = {
                                    pdfPickerLauncher.launch(arrayOf("application/pdf"))
                                },
                                onReRunOcrClick = { viewModel.reRunOcrOnCurrentPdf() },
                                onSubjectSelected = { viewModel.updateImportSubject(it) },
                                onGenerateCardsClick = { viewModel.generateStudyPackFromPdf() },
                                onOpenCourseInScroll = { courseId ->
                                    viewModel.selectCourse(courseId)
                                    navigateToTab(StudyTab.SCROLL)
                                },
                                onResetImport = { viewModel.resetImportState() }
                            )
                        }

                        composable(StudyTab.SCROLL.route) {
                            StudyScrollScreen(
                                courses = courses,
                                activeCourse = activeCourse,
                                chapters = activeChapters,
                                allCourseCards = activeCourseCards,
                                scrollFilter = scrollFilter,
                                selectedChapterId = selectedChapterId,
                                autoAdvanceOnKnown = preferences.autoAdvanceOnKnown,
                                isOnline = isOnline,
                                isGeneratingExtra = isGeneratingExtra,
                                explanationSheet = explanationSheet,
                                onSelectCourse = { viewModel.selectCourse(it) },
                                onFilterChanged = { viewModel.setScrollFilter(it) },
                                onChapterSelected = { viewModel.setChapterFilter(it) },
                                onMarkCardMastery = { card, status ->
                                    viewModel.markCardMastery(card, status)
                                },
                                onUpdateProgress = { courseId, idx ->
                                    viewModel.updateCourseScrollPosition(courseId, idx)
                                },
                                onOpenExplanation = { viewModel.openExplanation(it) },
                                onCloseExplanation = { viewModel.closeExplanation() },
                                onRequestDeepExplanation = { viewModel.requestDeepExplanation() },
                                onGenerateMoreCards = { viewModel.generateMoreCardsForCurrentChapter() },
                                onGoToImport = { navigateToTab(StudyTab.HOME) },
                                onLaunchQuizForCourse = {
                                    val course = activeCourse
                                    if (course != null) {
                                        viewModel.startQuiz(course, activeQuizQuestions)
                                        navigateToTab(StudyTab.QUIZ)
                                    }
                                }
                            )
                        }

                        composable(StudyTab.QUIZ.route) {
                            QuizScreen(
                                courses = courses,
                                allQuizQuestions = allQuizQuestions,
                                attempts = quizAttempts,
                                quizSession = quizSession,
                                isOnline = isOnline,
                                isGeneratingExtra = isGeneratingExtra,
                                onStartQuiz = { course, questions ->
                                    viewModel.selectCourse(course.id)
                                    viewModel.startQuiz(course, questions)
                                },
                                onGenerateMoreQuiz = { course ->
                                    viewModel.selectCourse(course.id)
                                    viewModel.generateMoreQuizQuestions(course)
                                },
                                onSelectOption = { viewModel.selectQuizOption(it) },
                                onValidateAnswer = { viewModel.validateQuizAnswer() },
                                onNextQuestion = { viewModel.nextQuizQuestion() },
                                onExitQuiz = { viewModel.exitQuiz() },
                                onOpenCourseToReview = { courseId ->
                                    viewModel.selectCourse(courseId)
                                    navigateToTab(StudyTab.SCROLL)
                                }
                            )
                        }

                        composable(StudyTab.LIBRARY.route) {
                            LibraryScreen(
                                courses = courses,
                                allCards = allCards,
                                allQuizQuestions = allQuizQuestions,
                                selectedSubjectFilter = preferences.selectedSubjectFilter,
                                onSubjectFilterChanged = { viewModel.setSubjectFilter(it) },
                                onResumeCourse = { courseId ->
                                    viewModel.selectCourse(courseId)
                                    navigateToTab(StudyTab.SCROLL)
                                },
                                onStartQuizForCourse = { course, questions ->
                                    viewModel.selectCourse(course.id)
                                    viewModel.startQuiz(course, questions)
                                    navigateToTab(StudyTab.QUIZ)
                                },
                                onUpdateCourseSubject = { id, subject ->
                                    viewModel.updateCourseSubject(id, subject)
                                },
                                onDeleteCourse = { viewModel.deleteCourse(it) },
                                onGoToImport = { navigateToTab(StudyTab.HOME) }
                            )
                        }

                        composable(StudyTab.DASHBOARD.route) {
                            DashboardScreen(
                                courses = courses,
                                allCards = allCards,
                                quizAttempts = quizAttempts,
                                recentActivities = recentActivities,
                                autoAdvanceOnKnown = preferences.autoAdvanceOnKnown,
                                onAutoAdvanceChanged = { viewModel.setAutoAdvanceOnKnown(it) },
                                onOpenCourseToReview = { courseId ->
                                    viewModel.selectCourse(courseId)
                                    navigateToTab(StudyTab.SCROLL)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
