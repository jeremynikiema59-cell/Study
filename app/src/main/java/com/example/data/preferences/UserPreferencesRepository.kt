package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studyScrollDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "study_scroll_prefs"
)

data class UserPreferences(
    val lastCourseId: Long = -1L,
    val autoAdvanceOnKnown: Boolean = true,
    val selectedSubjectFilter: String = "Toutes"
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val LAST_COURSE_ID = longPreferencesKey("last_course_id")
        val AUTO_ADVANCE_ON_KNOWN = booleanPreferencesKey("auto_advance_on_known")
        val SELECTED_SUBJECT_FILTER = stringPreferencesKey("selected_subject_filter")
    }

    val preferencesFlow: Flow<UserPreferences> = context.studyScrollDataStore.data.map { prefs ->
        UserPreferences(
            lastCourseId = prefs[Keys.LAST_COURSE_ID] ?: -1L,
            autoAdvanceOnKnown = prefs[Keys.AUTO_ADVANCE_ON_KNOWN] ?: true,
            selectedSubjectFilter = prefs[Keys.SELECTED_SUBJECT_FILTER] ?: "Toutes"
        )
    }

    suspend fun setLastCourseId(courseId: Long) {
        context.studyScrollDataStore.edit { prefs ->
            prefs[Keys.LAST_COURSE_ID] = courseId
        }
    }

    suspend fun setAutoAdvanceOnKnown(enabled: Boolean) {
        context.studyScrollDataStore.edit { prefs ->
            prefs[Keys.AUTO_ADVANCE_ON_KNOWN] = enabled
        }
    }

    suspend fun setSelectedSubjectFilter(subject: String) {
        context.studyScrollDataStore.edit { prefs ->
            prefs[Keys.SELECTED_SUBJECT_FILTER] = subject
        }
    }
}
