package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "cecyte_portal_prefs")

class SessionPreferences(private val context: Context) {

    private object Keys {
        val ACTIVE_STUDENT_ID = stringPreferencesKey("cecyte_ss_alumno_activo_id")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DAILY_REMINDER_ENABLED = booleanPreferencesKey("daily_reminder_enabled")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        val LAST_MILESTONE_HOURS = intPreferencesKey("last_milestone_hours")
    }

    val activeStudentIdFlow: Flow<String?> = context.dataStore.data.map { it[Keys.ACTIVE_STUDENT_ID] }
    val notificationsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[Keys.NOTIFICATIONS_ENABLED] ?: true }
    val dailyReminderEnabledFlow: Flow<Boolean> = context.dataStore.data.map { it[Keys.DAILY_REMINDER_ENABLED] ?: true }
    val lastSyncTimestampFlow: Flow<Long> = context.dataStore.data.map { it[Keys.LAST_SYNC_TIMESTAMP] ?: 0L }

    suspend fun getActiveStudentId(): String? = context.dataStore.data.first()[Keys.ACTIVE_STUDENT_ID]

    suspend fun setActiveStudentId(studentId: String?) {
        context.dataStore.edit { prefs ->
            if (studentId.isNullOrBlank()) {
                prefs.remove(Keys.ACTIVE_STUDENT_ID)
            } else {
                prefs[Keys.ACTIVE_STUDENT_ID] = studentId
            }
        }
    }

    suspend fun isNotificationsEnabled(): Boolean =
        context.dataStore.data.first()[Keys.NOTIFICATIONS_ENABLED] ?: true

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_REMINDER_ENABLED] = enabled }
    }

    suspend fun updateLastSyncTimestamp(ts: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNC_TIMESTAMP] = ts }
    }

    suspend fun getLastMilestoneHours(): Int =
        context.dataStore.data.first()[Keys.LAST_MILESTONE_HOURS] ?: 0

    suspend fun setLastMilestoneHours(hours: Int) {
        context.dataStore.edit { it[Keys.LAST_MILESTONE_HOURS] = hours }
    }
}
