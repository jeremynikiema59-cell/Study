package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CardType(val labelFr: String) {
    DEFINITION("Définition"),
    SUMMARY("Résumé"),
    QUESTION("Question"),
    MCQ("QCM"),
    FORMULA("Formule"),
    EXERCISE("Exercice"),
    CORRECTION("Correction")
}

enum class MasteryStatus {
    NEW,
    KNOWN,
    REVIEW
}

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val fileName: String,
    val subject: String,
    val localPdfPath: String,
    val extractedText: String,
    val pageCount: Int,
    val usedOcr: Boolean,
    val lastCardIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastStudiedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chapters",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId")]
)
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val orderIndex: Int,
    val title: String,
    val summary: String,
    val keyNotions: String
)

@Entity(
    tableName = "study_cards",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId"), Index("chapterId")]
)
data class StudyCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val chapterId: Long,
    val chapterTitle: String,
    val orderIndex: Int,
    val type: CardType,
    val title: String,
    val frontContent: String,
    val backContent: String,
    val explanation: String,
    val sourceExcerpt: String,
    val mcqOptionsJson: String = "",
    val mcqCorrectIndex: Int = -1,
    val masteryStatus: MasteryStatus = MasteryStatus.NEW,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "quiz_questions",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId")]
)
data class QuizQuestionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val chapterTitle: String,
    val question: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanation: String,
    val notionTag: String
)

@Entity(
    tableName = "quiz_attempts",
    foreignKeys = [
        ForeignKey(
            entity = CourseEntity::class,
            parentColumns = ["id"],
            childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId")]
)
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val courseTitle: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val scorePercent: Int,
    val weakNotions: String,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_activities")
data class StudyActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val courseId: Long,
    val courseTitle: String,
    val actionLabel: String,
    val timestamp: Long = System.currentTimeMillis()
)
