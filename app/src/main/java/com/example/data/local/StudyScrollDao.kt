package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyScrollDao {
    @Query("SELECT * FROM courses ORDER BY lastStudiedAt DESC")
    fun observeAllCourses(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE id = :courseId")
    suspend fun getCourseById(courseId: Long): CourseEntity?

    @Query("SELECT * FROM chapters WHERE courseId = :courseId ORDER BY orderIndex ASC")
    fun observeChaptersForCourse(courseId: Long): Flow<List<ChapterEntity>>

    @Query("SELECT * FROM chapters WHERE courseId = :courseId ORDER BY orderIndex ASC")
    suspend fun getChaptersForCourse(courseId: Long): List<ChapterEntity>

    @Query("SELECT * FROM study_cards ORDER BY courseId ASC, orderIndex ASC")
    fun observeAllCards(): Flow<List<StudyCardEntity>>

    @Query("SELECT * FROM study_cards WHERE courseId = :courseId ORDER BY orderIndex ASC")
    fun observeCardsForCourse(courseId: Long): Flow<List<StudyCardEntity>>

    @Query("SELECT * FROM study_cards WHERE courseId = :courseId ORDER BY orderIndex ASC")
    suspend fun getCardsForCourse(courseId: Long): List<StudyCardEntity>

    @Query("SELECT * FROM quiz_questions WHERE courseId = :courseId ORDER BY id ASC")
    fun observeQuizQuestionsForCourse(courseId: Long): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions")
    fun observeAllQuizQuestions(): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_attempts ORDER BY completedAt DESC")
    fun observeAllQuizAttempts(): Flow<List<QuizAttemptEntity>>

    @Query("SELECT * FROM study_activities ORDER BY timestamp DESC LIMIT 20")
    fun observeRecentActivities(): Flow<List<StudyActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCourse(course: CourseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChapters(chapters: List<ChapterEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyCards(cards: List<StudyCardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizQuestions(questions: List<QuizQuestionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizAttempt(attempt: QuizAttemptEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: StudyActivityEntity)

    @Query("UPDATE study_cards SET masteryStatus = :status, updatedAt = :updatedAt WHERE id = :cardId")
    suspend fun updateCardMastery(cardId: Long, status: MasteryStatus, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE courses SET lastCardIndex = :index, lastStudiedAt = :studiedAt WHERE id = :courseId")
    suspend fun updateCourseProgress(courseId: Long, index: Int, studiedAt: Long = System.currentTimeMillis())

    @Query("UPDATE courses SET subject = :subject WHERE id = :courseId")
    suspend fun updateCourseSubject(courseId: Long, subject: String)

    @Query("DELETE FROM courses WHERE id = :courseId")
    suspend fun deleteCourseById(courseId: Long)

    @Transaction
    suspend fun insertFullCourseBundle(
        course: CourseEntity,
        chaptersWithCards: List<Pair<ChapterEntity, List<StudyCardEntity>>>,
        quizQuestions: List<QuizQuestionEntity>
    ): Long {
        val courseId = insertCourse(course)
        val chapterEntities = chaptersWithCards.mapIndexed { idx, pair ->
            pair.first.copy(courseId = courseId, orderIndex = idx)
        }
        val insertedChapterIds = insertChapters(chapterEntities)

        val allCards = mutableListOf<StudyCardEntity>()
        var globalCardOrder = 0
        chaptersWithCards.forEachIndexed { idx, pair ->
            val chapterId = insertedChapterIds.getOrElse(idx) { 0L }
            val chapterTitle = pair.first.title
            pair.second.forEach { card ->
                allCards.add(
                    card.copy(
                        courseId = courseId,
                        chapterId = chapterId,
                        chapterTitle = chapterTitle,
                        orderIndex = globalCardOrder++
                    )
                )
            }
        }
        if (allCards.isNotEmpty()) {
            insertStudyCards(allCards)
        }
        if (quizQuestions.isNotEmpty()) {
            insertQuizQuestions(quizQuestions.map { it.copy(courseId = courseId) })
        }
        insertActivity(
            StudyActivityEntity(
                courseId = courseId,
                courseTitle = course.title,
                actionLabel = "Cours analysé • ${allCards.size} fiches créées"
            )
        )
        return courseId
    }
}
