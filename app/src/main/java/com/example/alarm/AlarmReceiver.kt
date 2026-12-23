package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import com.example.UygonApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        when (action) {
            ACTION_TRIGGER_ALARM -> {
                val alarmId = intent.getLongExtra(AlarmService.EXTRA_ALARM_ID, -1L)
                val isTestMode = intent.getBooleanExtra(AlarmService.EXTRA_TEST_MODE, false)
                acquireShortWakeLock(context)

                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    this.action = AlarmService.ACTION_START_ALARM
                    putExtra(AlarmService.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmService.EXTRA_TEST_MODE, isTestMode)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            }

            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED" -> {
                val pendingResult = goAsync()
                val app = context.applicationContext as? UygonApplication
                if (app == null) {
                    pendingResult.finish()
                    return
                }
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val enabledAlarms = app.database.alarmDao().getEnabledAlarms()
                        enabledAlarms.forEach { alarm ->
                            app.alarmScheduler.schedule(alarm)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun acquireShortWakeLock(context: Context) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        val lock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "uygon:alarm_receiver_wakelock"
        )
        lock.acquire(10_000L)
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.example.alarm.ACTION_TRIGGER_ALARM"
    }
}
