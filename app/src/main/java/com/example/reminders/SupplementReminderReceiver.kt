package com.example.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

const val SUPPLEMENT_CHANNEL_ID = "clickfit_supplements_channel"
const val EXTRA_SUPPLEMENT_ID = "extra_supplement_id"
const val EXTRA_SUPPLEMENT_NAME = "extra_supplement_name"
const val EXTRA_SUPPLEMENT_DOSAGE = "extra_supplement_dosage"
const val EXTRA_SUPPLEMENT_TIMING = "extra_supplement_timing"

class SupplementReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val suppId = intent.getStringExtra(EXTRA_SUPPLEMENT_ID).orEmpty()
        val name = intent.getStringExtra(EXTRA_SUPPLEMENT_NAME) ?: "مکمل / قرص روزانه"
        val dosage = intent.getStringExtra(EXTRA_SUPPLEMENT_DOSAGE).orEmpty()
        val timing = intent.getStringExtra(EXTRA_SUPPLEMENT_TIMING).orEmpty()

        ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            suppId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bodyText = buildString {
            append("زمان مصرف «$name»")
            if (dosage.isNotBlank()) append(" — مقدار: $dosage")
            if (timing.isNotBlank()) append(" ($timing)")
        }

        val notification = NotificationCompat.Builder(context, SUPPLEMENT_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("یادآور مکمل کلیک فیت")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(suppId.hashCode(), notification)
    }

    companion object {
        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    SUPPLEMENT_CHANNEL_ID,
                    "یادآور مکمل‌ها و قرص‌ها",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "یادآوری زمان مصرف مکمل‌های ورزشی و ویتامین‌ها در کلیک فیت"
                }
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.createNotificationChannel(channel)
            }
        }
    }
}
