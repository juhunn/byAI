package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class AlarmReminder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String,
    val isEnabled: Boolean = true,
    val days: String = "", // "월,화,수,목,금" etc., or empty for daily/one-time
    val vibrate: Boolean = true,
    val isOneTime: Boolean = true,
    val soundName: String = "Default Ringtone"
) {
    val formattedTime: String
        get() = String.format("%02d:%02d", hour, minute)

    val amPm: String
        get() = if (hour < 12) "AM" else "PM"

    val formattedHour12: String
        get() {
            val h = hour % 12
            return if (h == 0) "12" else h.toString()
        }
}
