package com.example.data.repository

import com.example.data.database.AlarmDao
import com.example.data.model.AlarmReminder
import kotlinx.coroutines.flow.Flow

class AlarmRepository(private val alarmDao: AlarmDao) {
    val allAlarms: Flow<List<AlarmReminder>> = alarmDao.getAllAlarms()

    suspend fun getAlarmById(id: Int): AlarmReminder? {
        return alarmDao.getAlarmById(id)
    }

    suspend fun insert(alarm: AlarmReminder): Long {
        return alarmDao.insertAlarm(alarm)
    }

    suspend fun update(alarm: AlarmReminder) {
        alarmDao.updateAlarm(alarm)
    }

    suspend fun delete(alarm: AlarmReminder) {
        alarmDao.deleteAlarm(alarm)
    }

    suspend fun deleteById(id: Int) {
        alarmDao.deleteAlarmById(id)
    }
}
