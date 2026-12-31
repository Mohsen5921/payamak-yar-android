package ir.payamakyar.app

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import java.util.Calendar

class SmsAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("automatic", false)) return
        val kind = intent.getStringExtra("kind") ?: return
        val phone = prefs.getString("phone", "") ?: return
        if (phone.isBlank() || ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return
        val turnOn = kind == "sunset" || kind == "on_custom"
        for (relay in 1..4) {
            val key = (if (turnOn) "on" else "off") + relay
            val body = prefs.getString("cmd_$key", "") ?: ""
            if (body.isNotBlank()) {
                try {
                    @Suppress("DEPRECATION")
                    SmsManager.getDefault().sendTextMessage(phone, null, body, null, null)
                } catch (_: Exception) { }
            }
        }
        val next = if (kind == "sunset") {
            val xy = (prefs.getString("coords", "") ?: "").split(",")
            val lat = xy.getOrNull(0)?.trim()?.toDoubleOrNull() ?: return
            val lon = xy.getOrNull(1)?.trim()?.toDoubleOrNull() ?: return
            Sunset.next(lat, lon)
        } else {
            val scheduledTime = if (kind == "on_custom") prefs.getString("onClock", "18:00") ?: "18:00" else prefs.getString("clock", "23:30") ?: "23:30"
            val parts = scheduledTime.split(":")
            if (parts.size != 2) return
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, parts[0].toIntOrNull() ?: return)
                set(Calendar.MINUTE, parts[1].toIntOrNull() ?: return)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
        }
        val id = if (turnOn) 1 else 2
        val pending = PendingIntent.getBroadcast(context, id,
            Intent(context, SmsAlarmReceiver::class.java).putExtra("kind", kind),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (android.os.Build.VERSION.SDK_INT < 31 || alarm.canScheduleExactAlarms())
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
    }
}