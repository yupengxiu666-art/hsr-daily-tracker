package com.example.hsrtracker

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var checkButton: Button
    private lateinit var startServiceButton: Button
    private lateinit var resetButton: Button

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startMonitorService()
        } else {
            statusText.text = "通知权限被拒绝，请手动开启。"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        checkButton = findViewById(R.id.checkButton)
        startServiceButton = findViewById(R.id.startServiceButton)
        resetButton = findViewById(R.id.resetButton)

        refreshStatus()

        checkButton.setOnClickListener {
            refreshStatus()
        }

        startServiceButton.setOnClickListener {
            requestNotificationPermissionThenStart()
        }

        resetButton.setOnClickListener {
            StateManager.resetToday(this)
            refreshStatus()
        }

        requestBatteryOptimizationWhitelist()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val state = StateManager.loadState(this)
        val todayState = state.days[today]

        val text = if (todayState != null) {
            val parts = mutableListOf<String>()
            if (todayState.pc) parts.add("PC")
            if (todayState.mobile) parts.add("手机")
            "[$today] 今天已打开过崩铁：${parts.joinToString("、")}"
        } else {
            "[$today] 今天还没记录到打开崩铁。"
        }
        statusText.text = text
    }

    private fun requestNotificationPermissionThenStart() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        == PackageManager.PERMISSION_GRANTED -> {
                    startMonitorService()
                }
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                    AlertDialog.Builder(this)
                        .setTitle("需要通知权限")
                        .setMessage("用于在晚上提醒你打开崩铁。")
                        .setPositiveButton("好的") { _, _ ->
                            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        .setNegativeButton("取消", null)
                        .show()
                }
                else -> {
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else {
            startMonitorService()
        }
    }

    private fun startMonitorService() {
        val intent = Intent(this, AppMonitorService::class.java)
        ContextCompat.startForegroundService(this, intent)
        statusText.text = "后台监控服务已启动。"
    }

    private fun requestBatteryOptimizationWhitelist() {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
            && !pm.isIgnoringBatteryOptimizations(packageName)
        ) {
            AlertDialog.Builder(this)
                .setTitle("需要关闭电池优化")
                .setMessage("为了让后台监控稳定运行，请将本应用加入电池优化白名单。")
                .setPositiveButton("去设置") { _, _ ->
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                    intent.data = Uri.parse("package:$packageName")
                    startActivity(intent)
                }
                .setNegativeButton("稍后", null)
                .show()
        }
    }
}
