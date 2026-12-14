package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CardType
import com.example.data.local.ChapterEntity
import com.example.data.local.CourseEntity
import com.example.data.local.MasteryStatus
import com.example.data.local.QuizAttemptEntity
import com.example.data.local.QuizQuestionEntity
import com.example.data.local.StudyCardEntity
import com.example.data.local.StudyScrollDatabase
import com.example.data.repository.StudyRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var db: StudyScrollDatabase
    private lateinit var repository: StudyRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, StudyScrollDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = StudyRepository(db.studyScrollDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app name matches Study Scroll`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Study Scroll", appName)
    }

    @Test
    fun `course bundle saves chapters cards quiz and supports mastery updates`() = runTest {
        val course = CourseEntity(
            title = "Thermodynamique",
            fileName = "thermo.pdf",
            subject = "Physique",
            localPdfPath = "",
            extractedText = "Premier principe : dU = dW + dQ",
            pageCount = 12,
            usedOcr = false
        )
        val chapter = ChapterEntity(
            courseId = 0L,
            orderIndex = 0,
            title = "Chapitre 1 : Premier principe",
            summary = "Conservation de l'énergie",
            keyNotions = "Énergie interne\nTravail\nChaleur"
        )
        val cards = listOf(
            StudyCardEntity(
                courseId = 0L,
                chapterId = 0L,
                chapterTitle = chapter.title,
                orderIndex = 0,
                type = CardType.FORMULA,
                title = "Premier principe",
                frontContent = "ΔU = W + Q",
                backContent = "Variation d'énergie interne = travail + transfert thermique",
                explanation = "L'énergie totale d'un système isolé est conservée.",
                sourceExcerpt = "Page 3 : dU = dW + dQ"
            )
        )
        val quiz = listOf(
            QuizQuestionEntity(
                courseId = 0L,
                chapterTitle = chapter.title,
                question = "Que représente ΔU ?",
                optionA = "La variation d'énergie interne",
                optionB = "La pression",
                optionC = "La masse molaire",
                optionD = "Le volume",
                correctIndex = 0,
                explanation = "ΔU désigne la variation d'énergie interne.",
                notionTag = "Énergie interne"
            )
        )

        val courseId = repository.saveGeneratedCourse(course, listOf(chapter to cards), quiz)
        assertTrue(courseId > 0L)

        val savedCards = repository.getCardsForCourse(courseId)
        assertEquals(1, savedCards.size)
        assertEquals(MasteryStatus.NEW, savedCards.first().masteryStatus)

        repository.updateCardMastery(savedCards.first().id, MasteryStatus.KNOWN)
        val updatedCards = repository.getCardsForCourse(courseId)
        assertEquals(MasteryStatus.KNOWN, updatedCards.first().masteryStatus)

        repository.recordQuizAttempt(
            QuizAttemptEntity(
                courseId = courseId,
                courseTitle = "Thermodynamique",
                totalQuestions = 1,
                correctCount = 1,
                scorePercent = 100,
                weakNotions = ""
            )
        )
        val attempts = repository.allQuizAttempts.first()
        assertEquals(1, attempts.size)
        assertEquals(100, attempts.first().scorePercent)
    }
}
