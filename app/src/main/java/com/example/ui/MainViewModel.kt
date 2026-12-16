package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.ActiveAlarmPayload
import com.example.alarm.AlarmRingService
import com.example.alarm.AlarmRuntimeState
import com.example.alarm.AlarmScheduler
import com.example.alarm.RingtoneHelper
import com.example.data.AppPreferencesRepository
import com.example.domain.ScheduleCalculator
import com.example.model.AppPreferencesState
import com.example.model.DropScheduleResult
import com.example.model.MealReminder
import com.example.model.RingtoneOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class DraftInputs(
    val firstDropMinute: Int = 9 * 60,
    val gapMinutes: Int = 5,
    val sleepHour: Int = 23,
    val wakeHour: Int = 7,
    val initialized: Boolean = false
)

data class MainUiState(
    val prefs: AppPreferencesState = AppPreferencesState(),
    val draft: DraftInputs = DraftInputs(),
    val schedule: DropScheduleResult = ScheduleCalculator.calculate(9 * 60, 5, 23, 7),
    val availableRingtones: List<RingtoneOption> = emptyList(),
    val activeAlarm: ActiveAlarmPayload? = null,
    val canScheduleExactAlarms: Boolean = true,
    val hasPendingDraftChanges: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = AppPreferencesRepository(application)
    private val draftFlow = MutableStateFlow(DraftInputs())
    private val ringtonesFlow = MutableStateFlow<List<RingtoneOption>>(emptyList())
    private val exactAlarmAllowedFlow = MutableStateFlow(RingtoneHelper.canScheduleExactAlarms(application))

    val uiState: StateFlow<MainUiState> = combine(
        repo.stateFlow,
        draftFlow,
        ringtonesFlow,
        AlarmRuntimeState.activeAlarm,
        exactAlarmAllowedFlow
    ) { prefs, draft, ringtones, activeAlarm, exactAllowed ->
        val effectiveDraft = if (draft.initialized) {
            draft
        } else {
            DraftInputs(
                firstDropMinute = prefs.firstDropMinute,
                gapMinutes = prefs.gapMinutes,
                sleepHour = prefs.sleepHour,
                wakeHour = prefs.wakeHour,
                initialized = true
            )
        }
        val schedule = ScheduleCalculator.calculate(
            firstDropMinute = prefs.firstDropMinute,
            gapMinutes = prefs.gapMinutes,
            sleepHour = prefs.sleepHour,
            wakeHour = prefs.wakeHour,
            doneEventIds = prefs.doneEventIds,
            mutedEventIds = prefs.mutedEventIds
        )
        val hasPending = effectiveDraft.firstDropMinute != prefs.firstDropMinute ||
            effectiveDraft.gapMinutes != prefs.gapMinutes ||
            effectiveDraft.sleepHour != prefs.sleepHour ||
            effectiveDraft.wakeHour != prefs.wakeHour

        MainUiState(
            prefs = prefs,
            draft = effectiveDraft,
            schedule = schedule,
            availableRingtones = ringtones,
            activeAlarm = activeAlarm,
            canScheduleExactAlarms = exactAllowed,
            hasPendingDraftChanges = hasPending
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            val initial = repo.stateFlow.first()
            draftFlow.value = DraftInputs(
                firstDropMinute = initial.firstDropMinute,
                gapMinutes = initial.gapMinutes,
                sleepHour = initial.sleepHour,
                wakeHour = initial.wakeHour,
                initialized = true
            )
            ringtonesFlow.value = RingtoneHelper.loadAvailableRingtones(getApplication())
            AlarmScheduler.syncAllAlarms(getApplication(), initial)
        }
    }

    fun refreshPermissions() {
        exactAlarmAllowedFlow.value = RingtoneHelper.canScheduleExactAlarms(getApplication())
    }

    fun updateDraftFirstDropMinute(minute: Int) {
        draftFlow.update { it.copy(firstDropMinute = minute, initialized = true) }
    }

    fun updateDraftGapMinutes(gap: Int) {
        draftFlow.update { it.copy(gapMinutes = gap.coerceIn(5, 30), initialized = true) }
    }

    fun updateDraftSleepHour(hour: Int) {
        draftFlow.update { it.copy(sleepHour = ((hour % 24) + 24) % 24, initialized = true) }
    }

    fun updateDraftWakeHour(hour: Int) {
        draftFlow.update { it.copy(wakeHour = ((hour % 24) + 24) % 24, initialized = true) }
    }

    fun applySchedule(resetDone: Boolean = false) {
        val currentDraft = uiState.value.draft
        viewModelScope.launch {
            repo.updateScheduleInputs(
                firstDropMinute = currentDraft.firstDropMinute,
                gapMinutes = currentDraft.gapMinutes,
                sleepHour = currentDraft.sleepHour,
                wakeHour = currentDraft.wakeHour,
                resetDone = resetDone
            )
            val updated = repo.stateFlow.first()
            AlarmScheduler.syncAllAlarms(getApplication(), updated)
        }
    }

    fun toggleEventDone(eventId: String, done: Boolean) {
        viewModelScope.launch {
            repo.setEventDone(eventId, done)
            val updated = repo.stateFlow.first()
            AlarmScheduler.syncAllAlarms(getApplication(), updated)
        }
    }

    fun clearAllDone() {
        viewModelScope.launch {
            repo.clearAllDone()
            val updated = repo.stateFlow.first()
            AlarmScheduler.syncAllAlarms(getApplication(), updated)
        }
    }

    fun toggleEventAlarm(eventId: String, enabled: Boolean) {
        viewModelScope.launch {
            repo.setEventAlarmEnabled(eventId, enabled)
            val updated = repo.stateFlow.first()
            AlarmScheduler.syncAllAlarms(getApplication(), updated)
        }
    }

    fun setDropAlarmsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setDropAlarmsEnabled(enabled)
            val updated = repo.stateFlow.first()
            AlarmScheduler.syncAllAlarms(getApplication(), updated)
        }
    }

    fun selectRingtone(option: RingtoneOption) {
        viewModelScope.launch {
            repo.updateRingtone(option.uriString, option.title)
        }
    }

    fun setVibrateEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setVibrateEnabled(enabled)
        }
    }

    fun setFullScreenRingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setFullScreenRingEnabled(enabled)
        }
    }

    fun startTestRing() {
        val cfg = uiState.value.prefs.alarmConfig
        AlarmRingService.startTestRing(
            context = getApplication(),
            ringtoneUri = cfg.ringtoneUri,
            vibrate = cfg.vibrateEnabled
        )
    }

    fun stopActiveAlarm() {
        AlarmRingService.stopActiveAlarm(getApplication(), markDone = false)
    }

    fun toggleMealEnabled(mealId: String, enabled: Boolean) {
        viewModelScope.launch {
            val updatedMeals = uiState.value.prefs.meals.map {
                if (it.id == mealId) it.copy(enabled = enabled) else it
            }
            repo.saveMeals(updatedMeals)
            val updated = repo.stateFlow.first()
            AlarmScheduler.syncAllAlarms(getApplication(), updated)
        }
    }

    fun updateMealTime(mealId: String, minuteOfDay: Int) {
        viewModelScope.launch {
            val updatedMeals = uiState.value.prefs.meals.map {
                if (it.id == mealId) it.copy(minuteOfDay = minuteOfDay) else it
            }
            repo.saveMeals(updatedMeals)
            val updated = repo.stateFlow.first()
            AlarmScheduler.syncAllAlarms(getApplication(), updated)
        }
    }

    fun addCustomMeal(title: String, minuteOfDay: Int) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val newMeal = MealReminder(
                id = "meal_${UUID.randomUUID().toString().take(8)}",
                title = cleanTitle,
                minuteOfDay = minuteOfDay,
                enabled = true,
                isDefault = false
            )
            val updatedMeals = uiState.value.prefs.meals + newMeal
            repo.saveMeals(updatedMeals)
            val updated = repo.stateFlow.first()
            AlarmScheduler.syncAllAlarms(getApplication(), updated)
        }
    }

    fun deleteMeal(mealId: String) {
        viewModelScope.launch {
            val updatedMeals = uiState.value.prefs.meals.filterNot { it.id == mealId }
            repo.saveMeals(updatedMeals)
            val updated = repo.stateFlow.first()
            AlarmScheduler.syncAllAlarms(getApplication(), updated)
        }
    }
}
