package com.example.hsrtracker

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class AppMonitorService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private val checkIntervalMs = 10_000L // 每 10 秒检查一次前台应用
    private val reminderHour = 20         // 晚上 8 点提醒
    private val reminderMinute = 0

    private var alreadyRemindedToday: String? = null

    private val hsrPackageNames = setOf(
        "com.miHoYo.hkrpg",         // 国服
        "com.HoYoverse.hkrpgoverse", // 国际服
        "com.miHoYo.hkrpg.bilibili"  // B 服
    )

    private val runnable = object : Runnable {
        override fun run() {
            checkAppUsage()
            checkReminder()
            handler.postDelayed(this, checkIntervalMs)
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForeground(
            HSRTrackerApp.NOTIFICATION_ID,
            buildForegroundNotification("崩铁登录追踪运行中")
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        handler.post(runnable)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(runnable)
    }

    private fun checkAppUsage() {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val endTime = System.currentTimeMillis()
        val beginTime = endTime - checkIntervalMs - 5_000L

        val events = usm.queryEvents(beginTime, endTime)
        val event = UsageEvents.Event()
        var opened = false

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                || event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
            ) {
                if (hsrPackageNames.contains(event.packageName)) {
                    opened = true
                    break
                }
            }
        }

        if (opened) {
            StateManager.recordMobileOpen(this)
        }
    }

    private fun checkReminder() {
        val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val now = LocalTime.now()

        if (today == alreadyRemindedToday) return

        val state = StateManager.loadState(this)
        val todayState = state.days[today]
        val opened = todayState?.pc == true || todayState?.mobile == true

        if (!opened
            && now.hour == reminderHour
            && now.minute == reminderMinute
        ) {
            sendReminderNotification()
            alreadyRemindedToday = today
        }
    }

    private fun sendReminderNotification() {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, HSRTrackerApp.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("崩铁每日提醒")
            .setContentText("今天还没打开过崩坏：星穹铁道，快去清体力领奖励吧！")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        manager.notify(HSRTrackerApp.NOTIFICATION_ID + 1, notification)
    }

    private fun buildForegroundNotification(text: String): Notification {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, HSRTrackerApp.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("HSR 每日登录追踪")
            .setContentText(text)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
}
