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
        val p = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        if (!p.getBoolean("automatic", false)) return
        val kind = intent.getStringExtra("kind") ?: return
        val phone = p.getString("phone", "") ?: return
        val body = p.getString(if (kind == "sunset") "sunset" else "custom", "") ?: return
        if (phone.isBlank() || body.isBlank()) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return
        try {
            @Suppress("DEPRECATION")
            SmsManager.getDefault().sendTextMessage(phone, null, body, null, null)
        } catch (_: Exception) { }
        val next = if (kind == "sunset") {
            val xy = (p.getString("coords", "0,0") ?: "0,0").split(",")
            Sunset.next(xy[0].toDoubleOrNull() ?: 0.0, xy[1].toDoubleOrNull() ?: 0.0)
        } else {
            val parts = (p.getString("clock", "21:00") ?: "21:00").split(":")
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, parts[0].toInt()); set(Calendar.MINUTE, parts[1].toInt())
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0); add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
        }
        val id = if (kind == "sunset") 1 else 2
        val pi = PendingIntent.getBroadcast(context, id,
            Intent(context, SmsAlarmReceiver::class.java).putExtra("kind", kind),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (android.os.Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
    }
}