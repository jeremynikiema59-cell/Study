package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiStudyService
import com.example.data.local.ChapterEntity
import com.example.data.local.CourseEntity
import com.example.data.local.MasteryStatus
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.QuizQuestionEntity
import com.example.data.local.StudyActivityEntity
import com.example.data.local.StudyCardEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.StudyRepository
import com.example.network.NetworkMonitor
import com.example.pdf.PdfExtractionResult
import com.example.pdf.PdfProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "StudyScrollViewModel"

sealed interface ImportUiState {
    data object Idle : ImportUiState
    data class ExtractingPdf(val currentPage: Int, val totalPages: Int, val message: String) : ImportUiState
    data class PdfReady(
        val extraction: PdfExtractionResult,
        val selectedSubject: String = "Auto (IA)"
    ) : ImportUiState
    data class GeneratingAi(val message: String) : ImportUiState
    data class GeneratedSuccess(
        val courseId: Long,
        val courseTitle: String,
        val cardCount: Int,
        val quizCount: Int
    ) : ImportUiState
    data class Error(val message: String, val lastExtraction: PdfExtractionResult? = null) : ImportUiState
}

enum class ScrollFilter {
    ALL,
    TO_REVIEW
}

data class ExplanationSheetState(
    val card: StudyCardEntity,
    val deepExplanation: String? = null,
    val isLoadingDeep: Boolean = false,
    val deepError: String? = null
)

data class QuizSessionUiState(
    val isActive: Boolean = false,
    val courseId: Long = -1L,
    val courseTitle: String = "",
    val questions: List<QuizQuestionEntity> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: Int? = null,
    val isValidated: Boolean = false,
    val correctCount: Int = 0,
    val missedNotions: List<String> = emptyList(),
    val isCompleted: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudyScrollViewModel(
    private val repository: StudyRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val pdfProcessor: PdfProcessor,
    private val geminiService: GeminiStudyService,
    private val networkMonitor: NetworkMonitor
) : ViewModel() {

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val allCourses: StateFlow<List<CourseEntity>> = repository.allCourses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCards: StateFlow<List<StudyCardEntity>> = repository.allCards
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allQuizQuestions: StateFlow<List<QuizQuestionEntity>> = repository.allQuizQuestions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizAttempts: StateFlow<List<QuizAttemptEntity>> = repository.allQuizAttempts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentActivities: StateFlow<List<StudyActivityEntity>> = repository.recentActivities
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedCourseId = MutableStateFlow<Long?>(null)

    val activeCourse: StateFlow<CourseEntity?> = combine(
        allCourses,
        _selectedCourseId,
        preferences
    ) { courses, explicitId, prefs ->
        val targetId = explicitId ?: prefs.lastCourseId
        courses.firstOrNull { it.id == targetId } ?: courses.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeChapters: StateFlow<List<ChapterEntity>> = activeCourse.flatMapLatest { course ->
        if (course == null) flowOf(emptyList()) else repository.observeChapters(course.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCourseCards: StateFlow<List<StudyCardEntity>> = activeCourse.flatMapLatest { course ->
        if (course == null) flowOf(emptyList()) else repository.observeCards(course.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeQuizQuestions: StateFlow<List<QuizQuestionEntity>> = activeCourse.flatMapLatest { course ->
        if (course == null) flowOf(emptyList()) else repository.observeQuizQuestions(course.id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _importState = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    val importState: StateFlow<ImportUiState> = _importState.asStateFlow()

    private val _lastPickedUri = MutableStateFlow<Uri?>(null)

    private val _scrollFilter = MutableStateFlow(ScrollFilter.ALL)
    val scrollFilter: StateFlow<ScrollFilter> = _scrollFilter.asStateFlow()

    private val _selectedChapterId = MutableStateFlow<Long?>(null)
    val selectedChapterId: StateFlow<Long?> = _selectedChapterId.asStateFlow()

    private val _explanationSheet = MutableStateFlow<ExplanationSheetState?>(null)
    val explanationSheet: StateFlow<ExplanationSheetState?> = _explanationSheet.asStateFlow()

    private val _quizSession = MutableStateFlow(QuizSessionUiState())
    val quizSession: StateFlow<QuizSessionUiState> = _quizSession.asStateFlow()

    private val _isGeneratingExtra = MutableStateFlow(false)
    val isGeneratingExtra: StateFlow<Boolean> = _isGeneratingExtra.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun consumeStatusMessage() {
        _statusMessage.value = null
    }

    fun selectCourse(courseId: Long) {
        _selectedCourseId.value = courseId
        _selectedChapterId.value = null
        _scrollFilter.value = ScrollFilter.ALL
        viewModelScope.launch {
            preferencesRepository.setLastCourseId(courseId)
        }
    }

    fun setScrollFilter(filter: ScrollFilter) {
        _scrollFilter.value = filter
        if (filter == ScrollFilter.TO_REVIEW) {
            _selectedChapterId.value = null
        }
    }

    fun setChapterFilter(chapterId: Long?) {
        _selectedChapterId.value = chapterId
        if (chapterId != null) {
            _scrollFilter.value = ScrollFilter.ALL
        }
    }

    fun importPdf(uri: Uri, forceOcr: Boolean = false) {
        _lastPickedUri.value = uri
        viewModelScope.launch {
            _importState.value = ImportUiState.ExtractingPdf(0, 1, "Préparation du document PDF...")
            try {
                val extraction = pdfProcessor.importAndExtract(uri, forceOcr = forceOcr) { current, total, msg ->
                    _importState.value = ImportUiState.ExtractingPdf(current, total, msg)
                }
                _importState.value = ImportUiState.PdfReady(extraction)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "PDF extraction failed", e)
                _importState.value = ImportUiState.Error(
                    e.localizedMessage ?: "Erreur lors de la lecture du PDF."
                )
            }
        }
    }

    fun reRunOcrOnCurrentPdf() {
        val uri = _lastPickedUri.value ?: return
        importPdf(uri, forceOcr = true)
    }

    fun updateImportSubject(subject: String) {
        val current = _importState.value
        if (current is ImportUiState.PdfReady) {
            _importState.value = current.copy(selectedSubject = subject)
        }
    }

    fun resetImportState() {
        _importState.value = ImportUiState.Idle
    }

    fun generateStudyPackFromPdf() {
        val ready = when (val state = _importState.value) {
            is ImportUiState.PdfReady -> state
            is ImportUiState.Error -> state.lastExtraction?.let { ImportUiState.PdfReady(it) }
            else -> null
        } ?: return

        if (!isOnline.value) {
            _importState.value = ImportUiState.Error(
                "Connexion Internet requise pour générer les fiches et quiz avec l'IA.",
                ready.extraction
            )
            return
        }

        viewModelScope.launch {
            _importState.value = ImportUiState.GeneratingAi("Connexion sécurisée à Gemini...")
            try {
                val bundle = geminiService.generateCourseStudyPack(
                    fileName = ready.extraction.fileName,
                    subjectHint = ready.selectedSubject,
                    extractedText = ready.extraction.fullText,
                    detectedHeadings = ready.extraction.detectedHeadings
                ) { progressText ->
                    _importState.value = ImportUiState.GeneratingAi(progressText)
                }

                val courseEntity = CourseEntity(
                    title = bundle.courseTitle,
                    fileName = ready.extraction.fileName,
                    subject = bundle.suggestedSubject,
                    localPdfPath = ready.extraction.localPdfPath,
                    extractedText = ready.extraction.fullText,
                    pageCount = ready.extraction.pageCount,
                    usedOcr = ready.extraction.usedOcr
                )

                val courseId = repository.saveGeneratedCourse(
                    course = courseEntity,
                    chaptersWithCards = bundle.chaptersWithCards,
                    quizQuestions = bundle.quizQuestions
                )

                val cardCount = bundle.chaptersWithCards.sumOf { it.second.size }
                selectCourse(courseId)

                _importState.value = ImportUiState.GeneratedSuccess(
                    courseId = courseId,
                    courseTitle = bundle.courseTitle,
                    cardCount = cardCount,
                    quizCount = bundle.quizQuestions.size
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini generation timed out", e)
                _importState.value = ImportUiState.Error(
                    "La génération IA a pris trop de temps. Vérifie ta connexion et réessaie.",
                    ready.extraction
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini generation failed", e)
                _importState.value = ImportUiState.Error(
                    e.localizedMessage ?: "Échec de la génération IA. Réessaie.",
                    ready.extraction
                )
            }
        }
    }

    fun markCardMastery(card: StudyCardEntity, status: MasteryStatus) {
        viewModelScope.launch {
            repository.updateCardMastery(card.id, status)
        }
    }

    fun updateCourseScrollPosition(courseId: Long, index: Int) {
        viewModelScope.launch {
            repository.updateCourseProgress(courseId, index)
        }
    }

    fun openExplanation(card: StudyCardEntity) {
        _explanationSheet.value = ExplanationSheetState(card = card)
    }

    fun closeExplanation() {
        _explanationSheet.value = null
    }

    fun requestDeepExplanation() {
        val currentSheet = _explanationSheet.value ?: return
        val course = activeCourse.value ?: return
        if (!isOnline.value) {
            _explanationSheet.value = currentSheet.copy(
                deepError = "Connexion Internet requise pour approfondir avec Gemini."
            )
            return
        }
        viewModelScope.launch {
            _explanationSheet.value = currentSheet.copy(isLoadingDeep = true, deepError = null)
            try {
                val deepText = geminiService.generateDeepExplanation(
                    card = currentSheet.card,
                    extractedText = course.extractedText
                )
                _explanationSheet.value = currentSheet.copy(
                    deepExplanation = deepText,
                    isLoadingDeep = false,
                    deepError = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Deep explanation timed out", e)
                _explanationSheet.value = currentSheet.copy(
                    isLoadingDeep = false,
                    deepError = "Délai dépassé. Réessaie."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Deep explanation failed", e)
                _explanationSheet.value = currentSheet.copy(
                    isLoadingDeep = false,
                    deepError = e.localizedMessage ?: "Erreur lors de l'explication approfondie."
                )
            }
        }
    }

    fun generateMoreCardsForCurrentChapter() {
        val course = activeCourse.value ?: return
        val chapters = activeChapters.value
        val targetChapter = chapters.firstOrNull { it.id == _selectedChapterId.value }
            ?: chapters.firstOrNull()
            ?: return

        if (!isOnline.value) {
            _statusMessage.value = "Connexion Internet requise pour générer plus de fiches."
            return
        }

        viewModelScope.launch {
            _isGeneratingExtra.value = true
            try {
                val newCards = geminiService.generateMoreChapterCards(
                    courseTitle = course.title,
                    chapterTitle = targetChapter.title,
                    extractedText = course.extractedText
                )
                repository.appendStudyCards(
                    courseId = course.id,
                    courseTitle = course.title,
                    chapterId = targetChapter.id,
                    chapterTitle = targetChapter.title,
                    cards = newCards
                )
                _statusMessage.value = "${newCards.size} nouvelles fiches ajoutées à « ${targetChapter.title} » !"
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Generate more cards timeout", e)
                _statusMessage.value = "Délai dépassé lors de la génération."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Generate more cards failed", e)
                _statusMessage.value = e.localizedMessage ?: "Erreur lors de la génération."
            } finally {
                _isGeneratingExtra.value = false
            }
        }
    }

    fun generateMoreQuizQuestions(course: CourseEntity) {
        if (!isOnline.value) {
            _statusMessage.value = "Connexion Internet requise pour générer un nouveau quiz IA."
            return
        }
        viewModelScope.launch {
            _isGeneratingExtra.value = true
            try {
                val existing = activeQuizQuestions.value.map { it.question }
                val added = geminiService.generateMoreQuizQuestions(
                    courseTitle = course.title,
                    extractedText = course.extractedText,
                    existingQuestions = existing
                )
                repository.appendQuizQuestions(course.id, course.title, added)
                _statusMessage.value = "${added.size} nouvelles questions ajoutées au quiz !"
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Generate quiz timeout", e)
                _statusMessage.value = "Délai dépassé lors de la création du quiz."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Generate quiz failed", e)
                _statusMessage.value = e.localizedMessage ?: "Erreur lors de la création du quiz."
            } finally {
                _isGeneratingExtra.value = false
            }
        }
    }

    fun startQuiz(course: CourseEntity, questions: List<QuizQuestionEntity>) {
        if (questions.isEmpty()) {
            _statusMessage.value = "Aucune question disponible pour ce cours."
            return
        }
        val selectedBatch = questions.shuffled().take(10)
        _quizSession.value = QuizSessionUiState(
            isActive = true,
            courseId = course.id,
            courseTitle = course.title,
            questions = selectedBatch,
            currentIndex = 0,
            selectedOption = null,
            isValidated = false,
            correctCount = 0,
            missedNotions = emptyList(),
            isCompleted = false
        )
    }

    fun selectQuizOption(optionIndex: Int) {
        val state = _quizSession.value
        if (!state.isActive || state.isValidated) return
        _quizSession.value = state.copy(selectedOption = optionIndex)
    }

    fun validateQuizAnswer() {
        val state = _quizSession.value
        val selected = state.selectedOption ?: return
        if (state.isValidated) return
        val currentQ = state.questions.getOrNull(state.currentIndex) ?: return
        val isCorrect = selected == currentQ.correctIndex
        val updatedCorrect = if (isCorrect) state.correctCount + 1 else state.correctCount
        val updatedMissed = if (!isCorrect) {
            (state.missedNotions + currentQ.notionTag).distinct()
        } else {
            state.missedNotions
        }
        _quizSession.value = state.copy(
            isValidated = true,
            correctCount = updatedCorrect,
            missedNotions = updatedMissed
        )
    }

    fun nextQuizQuestion() {
        val state = _quizSession.value
        if (!state.isValidated) return
        val nextIndex = state.currentIndex + 1
        if (nextIndex >= state.questions.size) {
            val total = maxOf(1, state.questions.size)
            val percent = ((state.correctCount * 100f) / total).toInt()
            _quizSession.value = state.copy(isCompleted = true)
            viewModelScope.launch {
                repository.recordQuizAttempt(
                    QuizAttemptEntity(
                        courseId = state.courseId,
                        courseTitle = state.courseTitle,
                        totalQuestions = state.questions.size,
                        correctCount = state.correctCount,
                        scorePercent = percent,
                        weakNotions = state.missedNotions.joinToString(", ")
                    )
                )
            }
        } else {
            _quizSession.value = state.copy(
                currentIndex = nextIndex,
                selectedOption = null,
                isValidated = false
            )
        }
    }

    fun exitQuiz() {
        _quizSession.value = QuizSessionUiState()
    }

    fun updateCourseSubject(courseId: Long, subject: String) {
        viewModelScope.launch {
            repository.updateCourseSubject(courseId, subject)
            _statusMessage.value = "Matière mise à jour : $subject"
        }
    }

    fun deleteCourse(course: CourseEntity) {
        viewModelScope.launch {
            repository.deleteCourse(course)
            if (_selectedCourseId.value == course.id) {
                _selectedCourseId.value = null
            }
            _statusMessage.value = "Cours « ${course.title} » supprimé."
        }
    }

    fun setSubjectFilter(subject: String) {
        viewModelScope.launch {
            preferencesRepository.setSelectedSubjectFilter(subject)
        }
    }

    fun setAutoAdvanceOnKnown(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoAdvanceOnKnown(enabled)
        }
    }

    override fun onCleared() {
        super.onCleared()
        networkMonitor.release()
    }
}

class StudyScrollViewModelFactory(
    private val repository: StudyRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val pdfProcessor: PdfProcessor,
    private val geminiService: GeminiStudyService,
    private val networkMonitor: NetworkMonitor
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return StudyScrollViewModel(
            repository = repository,
            preferencesRepository = preferencesRepository,
            pdfProcessor = pdfProcessor,
            geminiService = geminiService,
            networkMonitor = networkMonitor
        ) as T
    }
}
