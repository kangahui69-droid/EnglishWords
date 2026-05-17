package com.englishwords.ui.screens
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.englishwords.util.NotificationHelper
import com.englishwords.util.PreferencesManager
import kotlinx.coroutines.delay
/** 设置页面 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    var dailyTarget by remember { mutableIntStateOf(PreferencesManager.getDailyTarget(context)) }
    var darkMode by remember { mutableStateOf(PreferencesManager.getDarkMode(context)) }
    var soundEnabled by remember { mutableStateOf(PreferencesManager.getSoundEnabled(context)) }
    var speechRate by remember { mutableStateOf(PreferencesManager.getSpeechRate(context)) }
    var autoPronounce by remember { mutableStateOf(PreferencesManager.getAutoPronounce(context)) }
    var showDarkModeTip by remember { mutableStateOf(false) }  // 添加：提示状态

    // 学习提醒相关状态
    var reminderEnabled by remember { mutableStateOf(PreferencesManager.getReminderEnabled(context)) }
    var reminderHour by remember { mutableIntStateOf(PreferencesManager.getReminderHour(context)) }
    var reminderMinute by remember { mutableIntStateOf(PreferencesManager.getReminderMinute(context)) }
    var showTimePicker by remember { mutableStateOf(false) }  // 时间选择器对话框
    var reminderTip by remember { mutableStateOf("") }  // 提醒状态提示

    fun saveTarget() { PreferencesManager.setDailyTarget(context, dailyTarget) }

    if (showDarkModeTip) {
        LaunchedEffect(Unit) {
            delay(3000)
            showDarkModeTip = false
        }
    }

    // 时间选择器对话框
    if (showTimePicker) {
        TimePickerDialog(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            onConfirm = { hour, minute ->
                reminderHour = hour
                reminderMinute = minute
                PreferencesManager.setReminderHour(context, hour)
                PreferencesManager.setReminderMinute(context, minute)
                if (reminderEnabled) {
                    val success = NotificationHelper.scheduleDailyReminder(context, hour, minute)
                    if (!success) {
                        reminderTip = "请允许精确闹钟权限"
                        NotificationHelper.openExactAlarmSettings(context)
                    } else {
                        reminderTip = "提醒已设置"
                        // 请求忽略电池优化
                        NotificationHelper.requestIgnoreBatteryOptimization(context)
                    }
                }
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "返回") }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ListItem(
                headlineContent = { Text("每日学习目标") },
                supportingContent = { Text("每天新学单词数量") },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (dailyTarget > 5) { dailyTarget -= 5; saveTarget() } }) { Icon(Icons.Default.Remove, "减少") }
                        Text(text = dailyTarget.toString(), fontSize = 18.sp)
                        IconButton(onClick = { if (dailyTarget < 100) { dailyTarget += 5; saveTarget() } }) { Icon(Icons.Default.Add, "增加") }
                    }
                }
            )
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("深色模式") },
                trailingContent = {
                    Switch(
                        checked = darkMode,
                        onCheckedChange = {
                            darkMode = it
                            PreferencesManager.setDarkMode(context, it)
                            showDarkModeTip = true
                        }
                    )
                }
            )
            HorizontalDivider()
            // 添加提示信息
            if (showDarkModeTip) {
                Text(
                    "深色模式设置将在下次打开APP时生效",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("发音") },
                trailingContent = {
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = {
                            soundEnabled = it
                            PreferencesManager.setSoundEnabled(context, it)
                        }
                    )
                }
            )
            // 语速设置（发音开启时显示）
            if (soundEnabled) {
                ListItem(
                    headlineContent = { Text("语速") },
                    supportingContent = { Text("调整朗读速度") },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (speechRate > 0.5f) { speechRate -= 0.1f; PreferencesManager.setSpeechRate(context, speechRate) } }) { Icon(Icons.Default.Remove, "减慢") }
                            Text(text = String.format("%.1fx", speechRate), fontSize = 18.sp)
                            IconButton(onClick = { if (speechRate < 2.0f) { speechRate += 0.1f; PreferencesManager.setSpeechRate(context, speechRate) } }) { Icon(Icons.Default.Add, "加快") }
                        }
                    },
                    modifier = Modifier.padding(start = 16.dp)
                )
                // 自动发音设置
                ListItem(
                    headlineContent = { Text("自动发音") },
                    supportingContent = { Text("显示释义时自动朗读") },
                    trailingContent = {
                        Switch(
                            checked = autoPronounce,
                            onCheckedChange = {
                                autoPronounce = it
                                PreferencesManager.setAutoPronounce(context, it)
                            }
                        )
                    },
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
            HorizontalDivider()
            ListItem(
                headlineContent = { Text("学习提醒") },
                supportingContent = {
                    if (reminderEnabled) {
                        Text(String.format("%02d:%02d", reminderHour, reminderMinute))
                    } else {
                        Text("关闭")
                    }
                },
                modifier = Modifier.clickable {
                    if (reminderEnabled) {
                        showTimePicker = true
                    }
                },
                trailingContent = {
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = {
                            reminderEnabled = it
                            PreferencesManager.setReminderEnabled(context, it)
                            if (it) {
                                showTimePicker = true
                            } else {
                                NotificationHelper.cancelReminder(context)
                            }
                        }
                    )
                }
            )
            HorizontalDivider()
            // 提醒状态提示
            if (reminderTip.isNotEmpty()) {
                Text(
                    reminderTip,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            HorizontalDivider()
            ListItem(headlineContent = { Text("关于") }, supportingContent = { Text("版本 1.0.0") })
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "基于160课课堂笔记",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onConfirm(timePickerState.hour, timePickerState.minute) }) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(state = timePickerState)
            }
        }
    )
}
