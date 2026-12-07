package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.model.SupplementEntry
import java.util.Calendar

object SupplementReminderScheduler {

    fun scheduleReminder(context: Context, supplement: SupplementEntry) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        SupplementReminderReceiver.ensureChannel(context)

        val pendingIntent = buildPendingIntent(context, supplement)
        if (!supplement.reminderEnabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, supplement.reminderHour.coerceIn(0, 23))
            set(Calendar.MINUTE, supplement.reminderMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        // Play-policy compliant daily repeating reminder without SCHEDULE_EXACT_ALARM
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancelReminder(context: Context, supplement: SupplementEntry) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, supplement))
    }

    private fun buildPendingIntent(context: Context, supplement: SupplementEntry): PendingIntent {
        val intent = Intent(context, SupplementReminderReceiver::class.java).apply {
            putExtra(EXTRA_SUPPLEMENT_ID, supplement.id)
            putExtra(EXTRA_SUPPLEMENT_NAME, supplement.nameFa)
            putExtra(EXTRA_SUPPLEMENT_DOSAGE, supplement.dosage)
            putExtra(EXTRA_SUPPLEMENT_TIMING, supplement.timingLabelFa)
        }
        return PendingIntent.getBroadcast(
            context,
            supplement.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
