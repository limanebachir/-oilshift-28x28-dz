package com.example.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.WorkAlarmEntity
import com.example.model.ShiftDate
import com.example.model.ShiftEngine
import com.example.model.UserProfile
import java.util.Calendar

object OilShiftNotifications {
    const val CHANNEL_ALERTS = "oilshift_alerts"
    const val CHANNEL_ALARMS = "oilshift_alarms"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val alertChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "Appointment Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "10-day, 2-day, and day-of reminders for OilShift appointments"
            }
            val alarmChannel = NotificationChannel(
                CHANNEL_ALARMS,
                "Work Shift Wake-Up Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily wake-up alarms for Oil & Gas shifts"
            }
            manager.createNotificationChannel(alertChannel)
            manager.createNotificationChannel(alarmChannel)
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String
    ) {
        ensureChannels(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notif)
        } catch (_: SecurityException) {
        }
    }
}

class OilShiftAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "OilShift 28x28"
        val body = intent.getStringExtra(EXTRA_BODY) ?: "Shift Wake-Up Alarm"
        val toneType = intent.getIntExtra(EXTRA_TONE, 0)
        val notifId = intent.getIntExtra(EXTRA_ID, 2800)

        OilShiftNotifications.showNotification(
            context = context,
            notificationId = notifId,
            channelId = OilShiftNotifications.CHANNEL_ALARMS,
            title = title,
            body = body
        )
        AlarmTonePlayer.playTone(context, toneType = toneType, loop = false, durationSeconds = 4.5f)
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_BODY = "extra_body"
        const val EXTRA_TONE = "extra_tone"
        const val EXTRA_ID = "extra_id"
    }
}

object AlarmScheduler {

    fun scheduleNextWorkAlarm(
        context: Context,
        alarm: WorkAlarmEntity,
        profile: UserProfile
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val requestCode = (10000 + alarm.id).toInt()
        val intent = Intent(context, OilShiftAlarmReceiver::class.java).apply {
            putExtra(OilShiftAlarmReceiver.EXTRA_TITLE, alarm.label.ifBlank { "OilShift 28x28" })
            putExtra(
                OilShiftAlarmReceiver.EXTRA_BODY,
                String.format("%02d:%02d — OilShift 28x28", alarm.hour, alarm.minute)
            )
            putExtra(OilShiftAlarmReceiver.EXTRA_TONE, alarm.toneType)
            putExtra(OilShiftAlarmReceiver.EXTRA_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!alarm.isEnabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val triggerMillis = computeNextTriggerMillis(alarm, profile) ?: run {
            alarmManager.cancel(pendingIntent)
            return
        }

        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
        }
    }

    fun cancelAlarm(context: Context, alarmId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val requestCode = (10000 + alarmId).toInt()
        val intent = Intent(context, OilShiftAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    fun computeNextTriggerMillis(alarm: WorkAlarmEntity, profile: UserProfile): Long? {
        val now = Calendar.getInstance()
        val today = ShiftDate.today()
        val mask = if (alarm.repeatDaysMask == 0) 127 else alarm.repeatDaysMask

        for (offset in 0..90) {
            val candidateDate = today.plusDays(offset)
            val bit = 1 shl (candidateDate.dayOfWeekIso() - 1)
            if ((mask and bit) == 0) continue
            if (alarm.workShiftOnly) {
                val status = ShiftEngine.getShiftStatus(profile, candidateDate)
                if (!status.isWork) continue
            }

            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, candidateDate.year)
                set(Calendar.MONTH, candidateDate.month - 1)
                set(Calendar.DAY_OF_MONTH, candidateDate.day)
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis > now.timeInMillis + 1500L) {
                return cal.timeInMillis
            }
        }
        return null
    }
}
