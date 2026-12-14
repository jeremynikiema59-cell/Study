package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        CourseEntity::class,
        ChapterEntity::class,
        StudyCardEntity::class,
        QuizQuestionEntity::class,
        QuizAttemptEntity::class,
        StudyActivityEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class StudyScrollDatabase : RoomDatabase() {
    abstract fun studyScrollDao(): StudyScrollDao

    companion object {
        @Volatile
        private var INSTANCE: StudyScrollDatabase? = null

        fun getInstance(context: Context): StudyScrollDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    StudyScrollDatabase::class.java,
                    "study_scroll_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
