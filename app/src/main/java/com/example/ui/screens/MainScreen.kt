package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AlarmReminder
import com.example.ui.theme.*
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: AlarmViewModel = viewModel()
) {
    val context = LocalContext.current
    val alarms by viewModel.alarms.collectAsState()
    val ringingAlarm by viewModel.ringingAlarm.collectAsState()

    // Dialog state for adding alarm
    var showAddDialog by remember { mutableStateOf(false) }

    // Check notification permission
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    // Edge-to-edge container
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(MidnightBackground, MidnightSurfaceVariant)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Elegant Clock Header
            HeaderBlock()

            Spacer(modifier = Modifier.height(16.dp))

            // Permission Request Banner (if missing in Android 13+)
            if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionRequestBanner {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Alarms List Section
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (alarms.isEmpty()) {
                    EmptyAlarmsView { showAddDialog = true }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "나의 알람 리스트",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }

                        items(alarms, key = { it.id }) { alarm ->
                            AlarmItemCard(
                                alarm = alarm,
                                onToggle = { viewModel.toggleAlarm(alarm) },
                                onDelete = { viewModel.deleteAlarm(alarm) },
                                onSimulate = { viewModel.triggerSimulation(alarm) }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Add Alarm Trigger Button
            Button(
                onClick = { showAddDialog = true },
                colors = ButtonDefaults.buttonColors(
                    containerColor = GlowOrange,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("add_alarm_trigger_button"),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Icon")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "새로운 알람 생성하기",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        // Alarm Add Modal Dialog
        if (showAddDialog) {
            AddAlarmDialog(
                onDismiss = { showAddDialog = false },
                onSave = { hour, minute, label, days, isOneTime, vibrate ->
                    viewModel.addAlarm(hour, minute, label, days, isOneTime, vibrate)
                    showAddDialog = false
                }
            )
        }

        // Active Full-Screen Ringing Overlay
        AnimatedVisibility(
            visible = ringingAlarm != null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut() + scaleOut(targetScale = 0.9f)
        ) {
            ringingAlarm?.let { alarm ->
                RingingOverlayScreen(
                    alarm = alarm,
                    onDismiss = { viewModel.dismissSimulation() },
                    onSnooze = { viewModel.snoozeSimulation() }
                )
            }
        }
    }
}

@Composable
fun HeaderBlock() {
    var currentTime by remember { mutableStateOf(Calendar.getInstance()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = Calendar.getInstance()
            kotlinx.coroutines.delay(1000)
        }
    }

    val hour = currentTime.get(Calendar.HOUR_OF_DAY)
    val minute = currentTime.get(Calendar.MINUTE)
    val second = currentTime.get(Calendar.SECOND)

    val timeString = String.format("%02d:%02d", hour, minute)
    val secondString = String.format(":%02d", second)
    val amPm = if (hour < 12) "AM" else "PM"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MidnightSurface)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Glowing analog clock preview
        Box(
            modifier = Modifier
                .size(76.dp)
                .background(MidnightSurfaceVariant, shape = CircleShape)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2, size.height / 2)
                val radius = size.width / 2

                // Draw dial border
                drawCircle(
                    color = GlowAmber.copy(alpha = 0.3f),
                    radius = radius,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Hands rotation calculations
                val hourAngle = Math.toRadians((hour % 12 * 30.0 + minute * 0.5) - 90.0)
                val minAngle = Math.toRadians((minute * 6.0) - 90.0)
                val secAngle = Math.toRadians((second * 6.0) - 90.0)

                // Hour Hand
                val hourLen = radius * 0.5f
                drawLine(
                    color = Color.White,
                    start = center,
                    end = Offset(
                        center.x + (hourLen * cos(hourAngle)).toFloat(),
                        center.y + (hourLen * sin(hourAngle)).toFloat()
                    ),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Minute Hand
                val minLen = radius * 0.75f
                drawLine(
                    color = GlowAmber,
                    start = center,
                    end = Offset(
                        center.x + (minLen * cos(minAngle)).toFloat(),
                        center.y + (minLen * sin(minAngle)).toFloat()
                    ),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Second Hand (thin glowing)
                val secLen = radius * 0.85f
                drawLine(
                    color = GlowingCoral,
                    start = center,
                    end = Offset(
                        center.x + (secLen * cos(secAngle)).toFloat(),
                        center.y + (secLen * sin(secAngle)).toFloat()
                    ),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Center pin
                drawCircle(color = Color.White, radius = 3.dp.toPx())
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Digital numeric readout
        Column {
            Text(
                text = "현재 시각",
                color = TextMutedDark,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = timeString,
                    color = Color.White,
                    fontSize = 32.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = secondString,
                    color = GlowingCoral,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = amPm,
                    color = GlowAmber,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }
        }
    }
}

@Composable
fun PermissionRequestBanner(onClick: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = GlowingCoral.copy(alpha = 0.15f)),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Warning icon",
                tint = GlowingCoral
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "경고: 알림 권한이 비활성화됨",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "정확한 실시간 알람과 푸시 메시지를 받기 위해 여기를 눌러 권한을 허용해 주세요.",
                    color = Color.White.copy(alpha = 0.8f),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun EmptyAlarmsView(onAddClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(MidnightSurface, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = "Notification Icon",
                tint = GlowAmber.copy(alpha = 0.5f),
                modifier = Modifier.size(52.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "등록된 알람이 없습니다",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "아래 버튼을 눌러 소리 및 진동 알림을 받을 첫 알람을 추가해 보세요.",
            color = TextMutedDark,
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun AlarmItemCard(
    alarm: AlarmReminder,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    onSimulate: () -> Unit
) {
    val dismissState = remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (alarm.isEnabled) MidnightSurface else MidnightSurface.copy(alpha = 0.5f)
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("alarm_item_${alarm.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Large numeric clock display
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = alarm.formattedHour12,
                            color = if (alarm.isEnabled) Color.White else Color.White.copy(alpha = 0.4f),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(":%02d", alarm.minute),
                            color = if (alarm.isEnabled) Color.White else Color.White.copy(alpha = 0.4f),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = alarm.amPm,
                            color = if (alarm.isEnabled) GlowAmber else GlowAmber.copy(alpha = 0.4f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = alarm.label.ifBlank { "알람" },
                        color = if (alarm.isEnabled) Color.White.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.3f),
                        fontSize = 14.sp
                    )
                }

                // Smooth styled custom switch
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.Black,
                        checkedTrackColor = GlowOrange,
                        uncheckedThumbColor = TextMutedDark,
                        uncheckedTrackColor = MidnightSurfaceVariant
                    ),
                    modifier = Modifier.testTag("alarm_switch_${alarm.id}")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Divider(color = MidnightSurfaceVariant, thickness = 1.dp)

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Alarm Meta (e.g. repetition days or type)
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (alarm.isOneTime) Icons.Default.Check else Icons.Default.Refresh,
                        contentDescription = "Occurrence pattern icon",
                        tint = if (alarm.isEnabled) GlowAmber else TextMutedDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (alarm.isOneTime) "한 번만 울림" else "반복 알람: " + alarm.days,
                        color = if (alarm.isEnabled) TextMutedDark else TextMutedDark.copy(alpha = 0.4f),
                        fontSize = 11.sp
                    )
                }

                // Interactive secondary actions (Simulate & Delete)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Simulates alarm ringing
                    IconButton(
                        onClick = onSimulate,
                        modifier = Modifier
                            .size(36.dp)
                            .background(MidnightSurfaceVariant, shape = CircleShape)
                            .testTag("simulate_alarm_btn_${alarm.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Test alarm ringing simulation now",
                            tint = GlowOrange,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Delete alarm item
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(36.dp)
                            .background(GlowingCoral.copy(alpha = 0.15f), shape = CircleShape)
                            .testTag("delete_alarm_btn_${alarm.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete alarm",
                            tint = GlowingCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddAlarmDialog(
    onDismiss: () -> Unit,
    onSave: (hour: Int, minute: Int, label: String, days: String, isOneTime: Boolean, vibrate: Boolean) -> Unit
) {
    var selectedHour by remember { mutableStateOf(8) }
    var selectedMinute by remember { mutableStateOf(30) }
    var amPmSelection by remember { mutableStateOf("AM") }
    var labelInput by remember { mutableStateOf("") }
    var isOneTimeAlarm by remember { mutableStateOf(true) }
    var selectedVibrate by remember { mutableStateOf(true) }

    // Day multi selection state
    val daysList = listOf("월", "화", "수", "목", "금", "토", "일")
    val selectedDays = remember { mutableStateMapOf<String, Boolean>() }
    daysList.forEach { if (!selectedDays.containsKey(it)) selectedDays[it] = false }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .clip(RoundedCornerShape(28.dp))
                .background(MidnightSurface)
                .testTag("add_alarm_dialog_container"),
            color = MidnightSurface
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "알람 추가",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Time Pickers (Numeric Spinners style with beautiful buttons)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Hour Spinner
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = { selectedHour = if (selectedHour == 12) 1 else selectedHour + 1 }) {
                            Icon(Icons.Default.KeyboardArrowUp, "Increase Hour", tint = GlowAmber)
                        }
                        Text(
                            text = String.format("%02d", selectedHour),
                            color = Color.White,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                        IconButton(onClick = { selectedHour = if (selectedHour == 1) 12 else selectedHour - 1 }) {
                            Icon(Icons.Default.KeyboardArrowDown, "Decrease Hour", tint = GlowAmber)
                        }
                    }

                    Text(
                        text = ":",
                        color = Color.White,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    // Minute Spinner
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        IconButton(onClick = { selectedMinute = (selectedMinute + 5) % 60 }) {
                            Icon(Icons.Default.KeyboardArrowUp, "Increase Minute", tint = GlowAmber)
                        }
                        Text(
                            text = String.format("%02d", selectedMinute),
                            color = Color.White,
                            fontSize = 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                        IconButton(onClick = { selectedMinute = if (selectedMinute == 0) 55 else (selectedMinute - 5) % 60 }) {
                            Icon(Icons.Default.KeyboardArrowDown, "Decrease Minute", tint = GlowAmber)
                        }
                    }

                    Spacer(modifier = Modifier.width(20.dp))

                    // AM / PM Selector
                    Column(
                        modifier = Modifier
                            .width(66.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MidnightSurfaceVariant)
                            .padding(4.dp)
                    ) {
                        listOf("AM", "PM").forEach { item ->
                            val active = amPmSelection == item
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) GlowOrange else Color.Transparent)
                                    .clickable { amPmSelection = item }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = item,
                                    color = if (active) Color.Black else Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Label Entry
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    label = { Text("알람 라벨 설정", color = TextMutedDark) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = GlowOrange,
                        unfocusedBorderColor = MidnightSurfaceVariant,
                        focusedContainerColor = MidnightSurfaceVariant,
                        unfocusedContainerColor = MidnightSurfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alarm_label_input"),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Occurrence Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "한 번만 울리기",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Switch(
                        checked = isOneTimeAlarm,
                        onCheckedChange = { isOneTimeAlarm = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = GlowOrange
                        )
                    )
                }

                // If multi-day trigger repeat list
                AnimatedVisibility(visible = !isOneTimeAlarm) {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = "반복 요일 선택:",
                            color = TextMutedDark,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            daysList.forEach { day ->
                                val active = selectedDays[day] == true
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            if (active) GlowAmber else MidnightSurfaceVariant,
                                            shape = CircleShape
                                        )
                                        .clickable { selectedDays[day] = !active }
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day,
                                        color = if (active) Color.Black else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Vibration Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "알람 발생 시 진동 모드",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                    Switch(
                        checked = selectedVibrate,
                        onCheckedChange = { selectedVibrate = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.Black,
                            checkedTrackColor = GlowOrange
                        )
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("취소", color = GlowingCoral)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            var calculatedHour = selectedHour
                            if (amPmSelection == "PM" && selectedHour < 12) calculatedHour += 12
                            if (amPmSelection == "AM" && selectedHour == 12) calculatedHour = 0

                            val daysSummary = if (isOneTimeAlarm) {
                                ""
                            } else {
                                selectedDays.filter { it.value }.keys.joinToString(",")
                            }

                            onSave(
                                calculatedHour,
                                selectedMinute,
                                labelInput,
                                daysSummary,
                                isOneTimeAlarm,
                                selectedVibrate
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GlowOrange, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("save_alarm_button")
                    ) {
                        Text("알람 저장", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun RingingOverlayScreen(
    alarm: AlarmReminder,
    onDismiss: () -> Unit,
    onSnooze: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition()

    // Pulsing circle scale animation
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    // Pulsing circle opacity trigger animation
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    // Shaking graphics offset animation
    val shakeOffset by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(50, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBackground.copy(alpha = 0.96f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Vibing pulsing clock ring
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .offset(x = shakeOffset.dp),
                contentAlignment = Alignment.Center
            ) {
                // Expanding glowing ripple circles
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(pulseScale)
                        .background(GlowOrange.copy(alpha = pulseAlpha), shape = CircleShape)
                )

                // Outer visible boundary container
                Box(
                    modifier = Modifier
                        .size(170.dp)
                        .background(MidnightSurface, shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Active bell icon ringing",
                            tint = GlowOrange,
                            modifier = Modifier
                                .size(48.dp)
                                .scale(1.05f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = alarm.formattedTime,
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = alarm.amPm,
                            color = GlowAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Label readout card
            Card(
                colors = CardDefaults.cardColors(containerColor = MidnightSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "🗓️ 지정 알람 활성화",
                        color = GlowAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = alarm.label.ifBlank { "알람" },
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (!alarm.isOneTime) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "반복 요일: " + alarm.days,
                            color = TextMutedDark,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Dismiss Alarm Button (Huge and glowing!)
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GlowingCoral,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(56.dp)
                    .testTag("dismiss_simulation_button"),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close button")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "알람 끄기 (Dismiss)",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Snooze representation button
            OutlinedButton(
                onClick = onSnooze,
                border = ButtonDefaults.outlinedButtonBorder.copy(),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(52.dp)
                    .testTag("snooze_simulation_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Snooze icon")
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "5분 뒤 다시 알림 (Snooze)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
