package ir.payamakyar.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.util.Calendar

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("automatic", false)) return
        val controlMode = prefs.getString("controlMode", "auto") ?: "auto"
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (android.os.Build.VERSION.SDK_INT >= 31 && !alarm.canScheduleExactAlarms()) return
        if (controlMode == "scheduled") {
            for (slot in 1..prefs.getInt("scheduleCount", 4).coerceIn(1, 20)) {
                if (!prefs.getBoolean("slot_" + slot + "_enabled", false)) continue
                for (action in listOf("on", "off")) {
                    val parts = (prefs.getString("slot_" + slot + "_" + action, if (action == "on") "18:00" else "23:00") ?: "18:00").split(":")
                    if (parts.size != 2) continue
                    val hour = parts[0].toIntOrNull() ?: continue
                    val minute = parts[1].toIntOrNull() ?: continue
                    if (hour !in 0..23 || minute !in 0..59) continue
                    val at = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                        if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                    }.timeInMillis
                    val isOn = action == "on"
                    schedule(context, alarm, (if (isOn) 100 else 200) + slot, at, "slot_" + action + "_" + slot)
                }
            }
            return
        }
        if (controlMode == "manual") return
        val coords = (prefs.getString("coords", "") ?: "").split(",")
        val lat = coords.getOrNull(0)?.trim()?.toDoubleOrNull() ?: return
        val lon = coords.getOrNull(1)?.trim()?.toDoubleOrNull() ?: return
        val time = (prefs.getString("clock", "21:00") ?: "21:00").split(":")
        if (time.size != 2) return
        val nextClock = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, time[0].toIntOrNull() ?: return)
            set(Calendar.MINUTE, time[1].toIntOrNull() ?: return)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
        val onMode = prefs.getString("onMode", "sunset") ?: "sunset"
        val nextOn = if (onMode == "sunset") Sunset.next(lat, lon) else {
            val onParts = (prefs.getString("onClock", "18:00") ?: "18:00").split(":")
            if (onParts.size != 2) return
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, onParts[0].toIntOrNull() ?: return)
                set(Calendar.MINUTE, onParts[1].toIntOrNull() ?: return)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
        }
        schedule(context, alarm, 1, nextOn, if (onMode == "sunset") "sunset" else "on_custom")
        schedule(context, alarm, 2, nextClock, "custom")
    }

    private fun schedule(context: Context, alarm: AlarmManager, id: Int, at: Long, kind: String) {
        val pending = PendingIntent.getBroadcast(
            context, id,
            Intent(context, SmsAlarmReceiver::class.java).putExtra("kind", kind),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending)
    }
}