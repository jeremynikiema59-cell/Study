package com.example.data.repository

import com.example.data.local.ChapterEntity
import com.example.data.local.CourseEntity
import com.example.data.local.MasteryStatus
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.QuizQuestionEntity
import com.example.data.local.StudyActivityEntity
import com.example.data.local.StudyCardEntity
import com.example.data.local.StudyScrollDao
import kotlinx.coroutines.flow.Flow
import java.io.File

class StudyRepository(private val dao: StudyScrollDao) {
    val allCourses: Flow<List<CourseEntity>> = dao.observeAllCourses()
    val allCards: Flow<List<StudyCardEntity>> = dao.observeAllCards()
    val allQuizQuestions: Flow<List<QuizQuestionEntity>> = dao.observeAllQuizQuestions()
    val allQuizAttempts: Flow<List<QuizAttemptEntity>> = dao.observeAllQuizAttempts()
    val recentActivities: Flow<List<StudyActivityEntity>> = dao.observeRecentActivities()

    fun observeChapters(courseId: Long): Flow<List<ChapterEntity>> =
        dao.observeChaptersForCourse(courseId)

    fun observeCards(courseId: Long): Flow<List<StudyCardEntity>> =
        dao.observeCardsForCourse(courseId)

    fun observeQuizQuestions(courseId: Long): Flow<List<QuizQuestionEntity>> =
        dao.observeQuizQuestionsForCourse(courseId)

    suspend fun getCourseById(courseId: Long): CourseEntity? = dao.getCourseById(courseId)

    suspend fun getCardsForCourse(courseId: Long): List<StudyCardEntity> =
        dao.getCardsForCourse(courseId)

    suspend fun saveGeneratedCourse(
        course: CourseEntity,
        chaptersWithCards: List<Pair<ChapterEntity, List<StudyCardEntity>>>,
        quizQuestions: List<QuizQuestionEntity>
    ): Long = dao.insertFullCourseBundle(course, chaptersWithCards, quizQuestions)

    suspend fun appendQuizQuestions(
        courseId: Long,
        courseTitle: String,
        questions: List<QuizQuestionEntity>
    ) {
        if (questions.isEmpty()) return
        dao.insertQuizQuestions(questions.map { it.copy(courseId = courseId) })
        dao.insertActivity(
            StudyActivityEntity(
                courseId = courseId,
                courseTitle = courseTitle,
                actionLabel = "Nouveau quiz IA • ${questions.size} questions"
            )
        )
    }

    suspend fun appendStudyCards(
        courseId: Long,
        courseTitle: String,
        chapterId: Long,
        chapterTitle: String,
        cards: List<StudyCardEntity>
    ) {
        if (cards.isEmpty()) return
        val existingCount = dao.getCardsForCourse(courseId).size
        val indexed = cards.mapIndexed { idx, card ->
            card.copy(
                courseId = courseId,
                chapterId = chapterId,
                chapterTitle = chapterTitle,
                orderIndex = existingCount + idx
            )
        }
        dao.insertStudyCards(indexed)
        dao.insertActivity(
            StudyActivityEntity(
                courseId = courseId,
                courseTitle = courseTitle,
                actionLabel = "+${indexed.size} fiches générées ($chapterTitle)"
            )
        )
    }

    suspend fun updateCardMastery(cardId: Long, status: MasteryStatus) {
        dao.updateCardMastery(cardId, status)
    }

    suspend fun updateCourseProgress(courseId: Long, cardIndex: Int) {
        dao.updateCourseProgress(courseId, cardIndex)
    }

    suspend fun updateCourseSubject(courseId: Long, subject: String) {
        dao.updateCourseSubject(courseId, subject)
    }

    suspend fun recordQuizAttempt(attempt: QuizAttemptEntity) {
        dao.insertQuizAttempt(attempt)
        dao.insertActivity(
            StudyActivityEntity(
                courseId = attempt.courseId,
                courseTitle = attempt.courseTitle,
                actionLabel = "Quiz terminé : ${attempt.scorePercent}% (${attempt.correctCount}/${attempt.totalQuestions})"
            )
        )
    }

    suspend fun logStudySession(courseId: Long, courseTitle: String, label: String) {
        dao.insertActivity(
            StudyActivityEntity(
                courseId = courseId,
                courseTitle = courseTitle,
                actionLabel = label
            )
        )
    }

    suspend fun deleteCourse(course: CourseEntity) {
        if (course.localPdfPath.isNotBlank()) {
            runCatching { File(course.localPdfPath).delete() }
        }
        dao.deleteCourseById(course.id)
    }
}
