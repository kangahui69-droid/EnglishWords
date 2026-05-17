package com.englishwords

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.englishwords.data.database.AppDatabase
import com.englishwords.ui.AppNavigation
import com.englishwords.ui.theme.EnglishWordsTheme
import com.englishwords.util.NotificationHelper
import com.englishwords.util.PreferencesManager
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    // 通知权限请求Launcher
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            // 权限 granted，恢复提醒
            NotificationHelper.rescheduleReminderIfNeeded(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 请求通知权限 (Android 13+)
        requestNotificationPermission()

        // 初始化数据库并预填充词汇
        lifecycleScope.launch {
            AppDatabase.prepopulate(this@MainActivity)
        }

        enableEdgeToEdge()
        setContent {
            // 读取深色模式设置（在APP启动时读取一次）
            val darkMode = PreferencesManager.getDarkMode(this@MainActivity)

            EnglishWordsTheme(darkTheme = darkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }

    // 请求通知权限
    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    // 已有权限，恢复提醒
                    NotificationHelper.rescheduleReminderIfNeeded(this)
                }
                else -> {
                    // 请求权限
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else {
            // Android 13以下不需要请求权限
            NotificationHelper.rescheduleReminderIfNeeded(this)
        }
    }
}