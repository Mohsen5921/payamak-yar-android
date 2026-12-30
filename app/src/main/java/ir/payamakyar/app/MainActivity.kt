package ir.payamakyar.app

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import android.os.Bundle
import android.telephony.SmsManager
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.*

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private lateinit var phone: EditText
    private lateinit var sunset: EditText
    private lateinit var custom: EditText
    private lateinit var manualText: EditText
    private lateinit var clock: EditText
    private lateinit var coords: EditText
    private lateinit var status: TextView
    private var automatic = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = 1; setPadding(28, 24, 28, 24) }
        val scroller = ScrollView(this)
        val panel = LinearLayout(this).apply { orientation = 1 }
        fun heading(s: String) { panel.addView(TextView(this).apply { text = s; textSize = 16f; setPadding(0, 12, 0, 4) }) }
        fun field(h: String, lines: Int = 1) = EditText(this).apply { hint = h; minLines = lines; textSize = 16f }
        panel.addView(TextView(this).apply { text = "پیامک‌یار"; textSize = 28f })
        heading("حالت عملکرد")
        val group = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            addView(RadioButton(this@MainActivity).apply { id = 1; text = "اتوماتیک" })
            addView(RadioButton(this@MainActivity).apply { id = 2; text = "دستی" })
            check(1)
            setOnCheckedChangeListener { _, id -> automatic = id == 1; status.text = if (automatic) "حالت اتوماتیک" else "حالت دستی" }
        }
        panel.addView(group)
        val manualSwitch = Switch(this).apply {
            text = "کلید ارسال دستی"
            isChecked = false
            setOnCheckedChangeListener { _, on ->
                if (on) {
                    if (automatic) {
                        isChecked = false
                        status.text = "ابتدا حالت دستی را انتخاب کنید."
                    } else {
                        send(phone.text.toString(), manualText.text.toString())
                        isChecked = false
                    }
                } else {
                    status.text = "ارسال دستی خاموش است."
                }
            }
        }
        panel.addView(manualSwitch)
        heading("شماره موبایل ثابت گیرنده")
        phone = field("مثلاً +4915... یا 0912...")
        panel.addView(phone)
        heading("متن پیامک غروب آفتاب")
        sunset = field("متن پیامک غروب", 3); panel.addView(sunset)
        heading("متن پیامک ساعت دلخواه")
        custom = field("متن پیامک دوم", 3); panel.addView(custom)
        heading("متن پیامک حالت دستی")
        manualText = field("متن پیامک فوری", 3); panel.addView(manualText)
        heading("ساعت ارسال پیامک دوم (مثلاً 21:00)")
        clock = field("21:00"); panel.addView(clock)
        heading("موقعیت برای محاسبه غروب (عرض،طول جغرافیایی)")
        coords = field("مثلاً 53.5511,9.9937"); panel.addView(coords)
        panel.addView(Button(this).apply {
            text = "استفاده از GPS گوشی"
            setOnClickListener {
                if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    ActivityCompat.requestPermissions(this@MainActivity, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 10)
                } else {
                    val lm = getSystemService(LOCATION_SERVICE) as LocationManager
                    val loc = try { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) } catch (_: Exception) { null }
                    if (loc != null) coords.setText("${loc.latitude},${loc.longitude}") else status.text = "موقعیت در دسترس نیست؛ GPS را روشن کنید."
                }
            }
        })
        panel.addView(Button(this).apply {
            text = "ذخیره و فعال‌سازی زمان‌بندی"
            setOnClickListener { saveSettings() }
        })
        status = TextView(this).apply { text = "وضعیت: آماده"; textSize = 14f; setPadding(0, 16, 0, 8) }
        panel.addView(status)
        panel.addView(TextView(this).apply {
            text = "ارسال پیامک هزینه اپراتور دارد. برای ارسال خودکار، مجوز SMS و هشدار دقیق لازم است."
            textSize = 12f
        })
        scroller.addView(panel); root.addView(scroller); setContentView(root)
        phone.setText(prefs.getString("phone", ""))
        sunset.setText(prefs.getString("sunset", "سلام، وقت غروب بخیر"))
        custom.setText(prefs.getString("custom", "سلام، این پیام یادآوری شماست."))
        manualText.setText(prefs.getString("manual", "سلام"))
        clock.setText(prefs.getString("clock", "21:00"))
        coords.setText(prefs.getString("coords", ""))
        val needed = arrayOf(Manifest.permission.SEND_SMS, Manifest.permission.ACCESS_FINE_LOCATION)
            .filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (needed.isNotEmpty()) ActivityCompat.requestPermissions(this, needed.toTypedArray(), 11)
    }

    private fun saveSettings() {
        val number = phone.text.toString().trim()
        val time = clock.text.toString().trim()
        val xy = coords.text.toString().split(",")
        val lat = xy.getOrNull(0)?.trim()?.toDoubleOrNull()
        val lon = xy.getOrNull(1)?.trim()?.toDoubleOrNull()
        if (number.isBlank()) { status.text = "شماره گیرنده را وارد کنید."; return }
        if (!time.matches(Regex("[0-2][0-9]:[0-5][0-9]")) || time.substring(0,2).toInt() > 23) { status.text = "ساعت را مانند 21:00 وارد کنید."; return }
        if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) { status.text = "مختصات معتبر وارد کنید یا GPS را بزنید."; return }
        prefs.edit().putString("phone", number).putString("sunset", sunset.text.toString())
            .putString("custom", custom.text.toString()).putString("manual", manualText.text.toString()).putString("clock", time)
            .putString("coords", coords.text.toString()).putBoolean("automatic", automatic).apply()
        if (!automatic) { status.text = "حالت دستی فعال شد. از دکمه ارسال فوری استفاده کنید."; return }
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                status.text = "برای زمان‌بندی دقیق، دسترسی Alarms & reminders را فعال کنید و سپس دوباره ذخیره را بزنید."
                try {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                } catch (_: Exception) {
                    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                }
                return
            }
        }
        schedule(1, Sunset.next(lat, lon), "sunset")
        schedule(2, nextClock(time), "custom")
        status.text = "تنظیمات ذخیره شد و زمان‌بندی فعال شد."
    }

    private fun send(number: String, body: String) {
        if (number.isBlank() || body.isBlank()) { status.text = "شماره و متن پیامک را کامل کنید."; return }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.SEND_SMS), 12); return
        }
        try {
            @Suppress("DEPRECATION")
            SmsManager.getDefault().sendTextMessage(number.trim(), null, body, null, null)
            status.text = "درخواست ارسال به اپراتور تحویل داده شد."
        } catch (e: Exception) { status.text = "ارسال ناموفق: ${e.message}" }
    }

    private fun nextClock(value: String): Long {
        val p = value.split(":"); val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, p[0].toInt()); c.set(Calendar.MINUTE, p[1].toInt())
        c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
        return c.timeInMillis
    }

    private fun schedule(id: Int, at: Long, kind: String) {
        val am = getSystemService(ALARM_SERVICE) as AlarmManager
        if (android.os.Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            status.text = "مجوز Alarms & reminders را در تنظیمات فعال کنید."; return
        }
        val i = Intent(this, SmsAlarmReceiver::class.java).putExtra("kind", kind)
        val pi = PendingIntent.getBroadcast(this, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }
}