package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.AlarmEntity

class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager?.canScheduleExactAlarms() == true
        } else {
            true
        }
    }

    fun schedule(alarm: AlarmEntity): Long? {
        if (!alarm.isEnabled) {
            cancel(alarm.id)
            return null
        }
        val am = alarmManager ?: return null
        val triggerAt = alarm.nextTriggerMillis()
        val fireIntent = buildAlarmPendingIntent(alarm)

        val showIntent = PendingIntent.getActivity(
            context,
            (alarm.id.toInt() + 10_000),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            val info = AlarmManager.AlarmClockInfo(triggerAt, showIntent)
            am.setAlarmClock(info, fireIntent)
        } catch (_: SecurityException) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, fireIntent)
                } else {
                    am.set(AlarmManager.RTC_WAKEUP, triggerAt, fireIntent)
                }
            } catch (_: Exception) {
                return null
            }
        }
        return triggerAt
    }

    fun scheduleSnooze(alarm: AlarmEntity, snoozeMinutes: Int): Long? {
        val am = alarmManager ?: return null
        val triggerAt = System.currentTimeMillis() + snoozeMinutes.coerceAtLeast(1) * 60_000L
        val fireIntent = buildAlarmPendingIntent(alarm, requestCodeOffset = 20_000)
        try {
            val showIntent = PendingIntent.getActivity(
                context,
                (alarm.id.toInt() + 30_000),
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), fireIntent)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, fireIntent)
        }
        return triggerAt
    }

    fun cancel(alarmId: Long) {
        val am = alarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
        val snoozePi = PendingIntent.getBroadcast(
            context,
            alarmId.toInt() + 20_000,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (snoozePi != null) {
            am.cancel(snoozePi)
            snoozePi.cancel()
        }
    }

    private fun buildAlarmPendingIntent(
        alarm: AlarmEntity,
        requestCodeOffset: Int = 0
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(AlarmService.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmService.EXTRA_TEST_MODE, false)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.id.toInt() + requestCodeOffset,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
