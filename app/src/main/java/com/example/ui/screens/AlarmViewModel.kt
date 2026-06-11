package com.example.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AlarmDatabase
import com.example.data.model.AlarmReminder
import com.example.data.repository.AlarmRepository
import com.example.receiver.AlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AlarmViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AlarmRepository
    private val scheduler = AlarmScheduler(application)

    val alarms: StateFlow<List<AlarmReminder>>

    // Ringing state for live immersive simulation in UI!
    private val _ringingAlarm = MutableStateFlow<AlarmReminder?>(null)
    val ringingAlarm: StateFlow<AlarmReminder?> = _ringingAlarm.asStateFlow()

    init {
        val alarmDao = AlarmDatabase.getDatabase(application).alarmDao()
        repository = AlarmRepository(alarmDao)
        alarms = repository.allAlarms.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    fun addAlarm(hour: Int, minute: Int, label: String, days: String, isOneTime: Boolean, vibrate: Boolean) {
        viewModelScope.launch {
            val alarm = AlarmReminder(
                hour = hour,
                minute = minute,
                label = label.ifBlank { "알람" },
                days = days,
                isOneTime = isOneTime,
                vibrate = vibrate,
                isEnabled = true
            )
            val id = repository.insert(alarm)
            val savedAlarm = alarm.copy(id = id.toInt())
            scheduler.schedule(savedAlarm)
        }
    }

    fun toggleAlarm(alarm: AlarmReminder) {
        viewModelScope.launch {
            val updated = alarm.copy(isEnabled = !alarm.isEnabled)
            repository.update(updated)
            if (updated.isEnabled) {
                scheduler.schedule(updated)
            } else {
                scheduler.cancel(updated)
            }
        }
    }

    fun updateAlarm(alarm: AlarmReminder) {
        viewModelScope.launch {
            repository.update(alarm)
            if (alarm.isEnabled) {
                scheduler.schedule(alarm)
            } else {
                scheduler.cancel(alarm)
            }
        }
    }

    fun deleteAlarm(alarm: AlarmReminder) {
        viewModelScope.launch {
            scheduler.cancel(alarm)
            repository.delete(alarm)
        }
    }

    // Live simulation triggered from UI
    fun triggerSimulation(alarm: AlarmReminder) {
        _ringingAlarm.value = alarm
    }

    fun dismissSimulation() {
        _ringingAlarm.value = null
    }

    fun snoozeSimulation() {
        val current = _ringingAlarm.value ?: return
        _ringingAlarm.value = null
        // Snooze: schedule a new alarm for 5 minutes later
        viewModelScope.launch {
            var newMin = current.minute + 5
            var newHour = current.hour
            if (newMin >= 60) {
                newMin %= 60
                newHour = (newHour + 1) % 24
            }
            val snoozedAlarm = AlarmReminder(
                hour = newHour,
                minute = newMin,
                label = "${current.label} (Snoozed)",
                isOneTime = true,
                isEnabled = true,
                vibrate = current.vibrate
            )
            val id = repository.insert(snoozedAlarm)
            val saved = snoozedAlarm.copy(id = id.toInt())
            scheduler.schedule(saved)
        }
    }
}
