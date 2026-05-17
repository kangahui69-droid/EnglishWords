package com.englishwords.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.englishwords.MainActivity
import com.englishwords.R

/**
 * 通知助手类 - 用于学习提醒
 */
object NotificationHelper {
    private const val CHANNEL_ID = "study_reminder"
    private const val CHANNEL_NAME = "学习提醒"
    private const val NOTIFICATION_ID = 1001
    private const val REQUEST_CODE = 1001

    /**
     * 检查是否可以设置精确闹钟
     */
    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(AlarmManager::class.java)
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    /**
     * 打开精确闹钟设置页面
     */
    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                intent.data = android.net.Uri.parse("package:${context.packageName}")
                context.startActivity(intent)
            } catch (e: Exception) {
                // 忽略
            }
        }
    }

    /**
     * 检查并请求忽略电池优化（国产手机需要）
     */
    fun requestIgnoreBatteryOptimization(context: Context) {
        try {
            val intent = Intent().apply {
                action = Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                data = android.net.Uri.parse("package:${context.packageName}")
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // 部分手机没有这个选项，跳过
        }
    }

    /**
     * 创建通知渠道 (Android 8+)
     */
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_NAME
            }

            val notificationManager = context.getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * 显示学习提醒通知
     */
    fun showReminderNotification(context: Context) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_agenda)
            .setContentTitle("该学习啦！")
            .setContentText("今天还没有学英语哦，点击开始学习吧！")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    /**
     * 调度每日提醒 - 返回是否成功
     */
    fun scheduleDailyReminder(context: Context, hour: Int, minute: Int): Boolean {
        // 检查权限
        if (!canScheduleExactAlarms(context)) {
            return false
        }

        val alarmManager = context.getSystemService(AlarmManager::class.java)

        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 计算下一次提醒时间
        val calendar = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, hour)
            set(java.util.Calendar.MINUTE, minute)
            set(java.util.Calendar.SECOND, 0)

            // 如果时间已经过了，设置到明天
            if (timeInMillis <= System.currentTimeMillis()) {
                add(java.util.Calendar.DAY_OF_YEAR, 1)
            }
        }

        // 使用 setExactAndAllowWhileIdle 确保闹钟精确触发
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    calendar.timeInMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            return false
        }

        return true
    }

    /**
     * 取消提醒
     */
    fun cancelReminder(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)

        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)
    }

    /**
     * 检查并重新调度提醒（用于APP启动时）
     */
    fun rescheduleReminderIfNeeded(context: Context) {
        if (PreferencesManager.getReminderEnabled(context)) {
            val hour = PreferencesManager.getReminderHour(context)
            val minute = PreferencesManager.getReminderMinute(context)
            scheduleDailyReminder(context, hour, minute)
        }
    }
}

/**
 * 提醒接收器
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // 显示通知
        NotificationHelper.showReminderNotification(context)

        // 重新设置明天的闹钟
        if (PreferencesManager.getReminderEnabled(context)) {
            val hour = PreferencesManager.getReminderHour(context)
            val minute = PreferencesManager.getReminderMinute(context)
            NotificationHelper.scheduleDailyReminder(context, hour, minute)
        }
    }
}