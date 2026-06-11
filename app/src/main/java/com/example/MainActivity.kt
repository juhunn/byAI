package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.data.model.AlarmReminder
import com.example.ui.screens.AlarmViewModel
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AlarmViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Handle intent if launched from notification click
        handleNotificationIntent(intent)

        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    MainScreen(viewModel = viewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: android.content.Intent?) {
        if (intent == null) return
        val alarmId = intent.getIntExtra("TRIGGERED_ALARM_ID", -1)
        val alarmLabel = intent.getStringExtra("TRIGGERED_ALARM_LABEL") ?: "알람"
        val alarmTime = intent.getStringExtra("TRIGGERED_ALARM_TIME") ?: ""

        if (alarmId != -1) {
            // Trigger simulation screen for this alarm so user feels the context
            val hourMin = alarmTime.split(":")
            val hour = hourMin.getOrNull(0)?.toIntOrNull() ?: 12
            val min = hourMin.getOrNull(1)?.toIntOrNull() ?: 0

            viewModel.triggerSimulation(
                AlarmReminder(
                    id = alarmId,
                    hour = hour,
                    minute = min,
                    label = alarmLabel,
                    isEnabled = false,
                    isOneTime = true
                )
            )
        }
    }
}

