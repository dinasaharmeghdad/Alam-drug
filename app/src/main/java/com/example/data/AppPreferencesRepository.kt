package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AlarmConfig
import com.example.model.AppPreferencesState
import com.example.model.MealReminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ghatrehyar_prefs")

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val FIRST_DROP_MINUTE = intPreferencesKey("first_drop_minute")
        val GAP_MINUTES = intPreferencesKey("gap_minutes")
        val SLEEP_HOUR = intPreferencesKey("sleep_hour")
        val WAKE_HOUR = intPreferencesKey("wake_hour")
        val DONE_EVENT_IDS = stringSetPreferencesKey("done_event_ids")
        val MUTED_EVENT_IDS = stringSetPreferencesKey("muted_event_ids")
        val DROP_ALARMS_ENABLED = booleanPreferencesKey("drop_alarms_enabled")
        val RINGTONE_URI = stringPreferencesKey("ringtone_uri")
        val RINGTONE_TITLE = stringPreferencesKey("ringtone_title")
        val VIBRATE_ENABLED = booleanPreferencesKey("vibrate_enabled")
        val FULLSCREEN_RING_ENABLED = booleanPreferencesKey("fullscreen_ring_enabled")
        val MEALS_JSON = stringPreferencesKey("meals_json")
    }

    val stateFlow: Flow<AppPreferencesState> = context.dataStore.data.map { prefs ->
        val mealsJson = prefs[Keys.MEALS_JSON]
        val meals = if (mealsJson.isNullOrBlank()) {
            AppPreferencesState.defaultMeals()
        } else {
            parseMeals(mealsJson)
        }
        AppPreferencesState(
            firstDropMinute = prefs[Keys.FIRST_DROP_MINUTE] ?: (9 * 60),
            gapMinutes = prefs[Keys.GAP_MINUTES] ?: 5,
            sleepHour = prefs[Keys.SLEEP_HOUR] ?: 23,
            wakeHour = prefs[Keys.WAKE_HOUR] ?: 7,
            doneEventIds = prefs[Keys.DONE_EVENT_IDS] ?: emptySet(),
            mutedEventIds = prefs[Keys.MUTED_EVENT_IDS] ?: emptySet(),
            alarmConfig = AlarmConfig(
                dropAlarmsEnabled = prefs[Keys.DROP_ALARMS_ENABLED] ?: false,
                ringtoneUri = prefs[Keys.RINGTONE_URI],
                ringtoneTitle = prefs[Keys.RINGTONE_TITLE] ?: "زنگ پیش‌فرض هشدار",
                vibrateEnabled = prefs[Keys.VIBRATE_ENABLED] ?: true,
                fullScreenRingEnabled = prefs[Keys.FULLSCREEN_RING_ENABLED] ?: true
            ),
            meals = meals
        )
    }

    suspend fun updateScheduleInputs(
        firstDropMinute: Int,
        gapMinutes: Int,
        sleepHour: Int,
        wakeHour: Int,
        resetDone: Boolean = false
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FIRST_DROP_MINUTE] = firstDropMinute
            prefs[Keys.GAP_MINUTES] = gapMinutes.coerceIn(5, 30)
            prefs[Keys.SLEEP_HOUR] = ((sleepHour % 24) + 24) % 24
            prefs[Keys.WAKE_HOUR] = ((wakeHour % 24) + 24) % 24
            if (resetDone) {
                prefs[Keys.DONE_EVENT_IDS] = emptySet()
            }
        }
    }

    suspend fun setEventDone(eventId: String, done: Boolean) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.DONE_EVENT_IDS]?.toMutableSet() ?: mutableSetOf()
            if (done) current.add(eventId) else current.remove(eventId)
            prefs[Keys.DONE_EVENT_IDS] = current
        }
    }

    suspend fun clearAllDone() {
        context.dataStore.edit { prefs ->
            prefs[Keys.DONE_EVENT_IDS] = emptySet()
        }
    }

    suspend fun setEventAlarmEnabled(eventId: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val muted = prefs[Keys.MUTED_EVENT_IDS]?.toMutableSet() ?: mutableSetOf()
            if (enabled) muted.remove(eventId) else muted.add(eventId)
            prefs[Keys.MUTED_EVENT_IDS] = muted
        }
    }

    suspend fun setDropAlarmsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DROP_ALARMS_ENABLED] = enabled
        }
    }

    suspend fun updateRingtone(uri: String?, title: String) {
        context.dataStore.edit { prefs ->
            if (uri == null) {
                prefs.remove(Keys.RINGTONE_URI)
            } else {
                prefs[Keys.RINGTONE_URI] = uri
            }
            prefs[Keys.RINGTONE_TITLE] = title
        }
    }

    suspend fun setVibrateEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.VIBRATE_ENABLED] = enabled
        }
    }

    suspend fun setFullScreenRingEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FULLSCREEN_RING_ENABLED] = enabled
        }
    }

    suspend fun saveMeals(meals: List<MealReminder>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MEALS_JSON] = encodeMeals(meals)
        }
    }

    private fun parseMeals(json: String): List<MealReminder> {
        return try {
            val array = JSONArray(json)
            List(array.length()) { index ->
                val obj = array.getJSONObject(index)
                MealReminder(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    minuteOfDay = obj.getInt("minuteOfDay"),
                    enabled = obj.getBoolean("enabled"),
                    isDefault = obj.optBoolean("isDefault", false)
                )
            }
        } catch (_: Exception) {
            AppPreferencesState.defaultMeals()
        }
    }

    private fun encodeMeals(meals: List<MealReminder>): String {
        val array = JSONArray()
        for (meal in meals) {
            val obj = JSONObject()
            obj.put("id", meal.id)
            obj.put("title", meal.title)
            obj.put("minuteOfDay", meal.minuteOfDay)
            obj.put("enabled", meal.enabled)
            obj.put("isDefault", meal.isDefault)
            array.put(obj)
        }
        return array.toString()
    }
}
