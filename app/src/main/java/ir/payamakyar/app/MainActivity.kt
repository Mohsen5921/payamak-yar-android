package ir.payamakyar.app

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.telephony.SmsManager
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.*
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private lateinit var phone: EditText
    private lateinit var sunset: EditText
    private lateinit var custom: EditText
    private lateinit var manualText: EditText
    private lateinit var clock: EditText
    private lateinit var coords: EditText
    private lateinit var city: TextView
    private lateinit var status: TextView
    private var automatic = true
    private val ink = Color.rgb(35, 48, 62)
    private val teal = Color.rgb(0, 137, 123)
    private val muted = Color.rgb(111, 124, 137)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(239, 247, 246)
        window.navigationBarColor = Color.rgb(239, 247, 246)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(20))
            setBackgroundColor(Color.rgb(239, 247, 246))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.rgb(9, 91, 112), Color.rgb(0, 150, 136), Color.rgb(53, 166, 128))).apply { cornerRadius = dp(24).toFloat() }
        }
        hero.addView(TextView(this).apply {
            text = "پیامک‌یار"
            textSize = 27f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
        })
        hero.addView(TextView(this).apply {
            text = "همیشه به‌موقع، با خیال راحت 🌅"
            textSize = 14f
            setTextColor(Color.rgb(222, 247, 243))
            setPadding(0, dp(7), 0, 0)
        })
        content.addView(hero, margin(bottom = 14))

        status = TextView(this).apply {
            text = "آماده‌ایم؛ تنظیماتت را کامل کن."
            textSize = 13f
            setTextColor(ink)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = rounded(Color.rgb(220, 241, 237), 14)
        }
        content.addView(status, margin(bottom = 12))

        val modeCard = card()
        modeCard.addView(sectionTitle("روش ارسال", "یکی از دو حالت را انتخاب کن"))
        val group = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(RadioButton(this@MainActivity).apply { id = 1; text = "اتوماتیک"; buttonTintList = android.content.res.ColorStateList.valueOf(teal); textSize = 16f })
            addView(RadioButton(this@MainActivity).apply { id = 2; text = "دستی"; buttonTintList = android.content.res.ColorStateList.valueOf(teal); textSize = 16f })
            check(if (prefs.getBoolean("automatic", true)) 1 else 2)
            setOnCheckedChangeListener { _, id ->
                automatic = id == 1
                status.text = if (automatic) "حالت اتوماتیک انتخاب شد." else "حالت دستی انتخاب شد."
            }
        }
        automatic = prefs.getBoolean("automatic", true)
        modeCard.addView(group)
        val manualSwitch = Switch(this).apply {
            text = "ارسال فوری یک پیامک"
            textSize = 15f
            setTextColor(ink)
            setOnCheckedChangeListener { _, on ->
                if (on) {
                    if (automatic) {
                        isChecked = false
                        status.text = "برای ارسال فوری، اول حالت دستی را انتخاب کن."
                    } else {
                        send(phone.text.toString(), manualText.text.toString())
                        isChecked = false
                    }
                } else if (!automatic) status.text = "ارسال دستی خاموش است."
            }
        }
        modeCard.addView(manualSwitch)
        content.addView(modeCard, margin(bottom = 12))

        val recipientCard = card()
        recipientCard.addView(sectionTitle("گیرنده پیامک", "شماره‌ای که پیام‌ها برایش ارسال می‌شوند"))
        phone = field("مثلاً 0912… یا ‎+49…")
        recipientCard.addView(phone)
        content.addView(recipientCard, margin(bottom = 12))

        val messages = card()
        messages.addView(sectionTitle("متن پیام‌ها", "برای هر زمان، متن جداگانه بنویس"))
        messages.addView(fieldLabel("🌇 پیام زمان غروب"))
        sunset = field("مثلاً سلام، وقت غروب بخیر", 3); messages.addView(sunset)
        messages.addView(fieldLabel("🕘 پیام ساعت دلخواه"))
        custom = field("متن پیام دوم", 3); messages.addView(custom)
        messages.addView(fieldLabel("✉️ پیام ارسال فوری"))
        manualText = field("متن پیام حالت دستی", 3); messages.addView(manualText)
        content.addView(messages, margin(bottom = 12))

        val timeCard = card()
        timeCard.addView(sectionTitle("زمان ارسال دوم", "ساعت دلخواهت را مشخص کن"))
        clock = field("مثلاً 21:00")
        timeCard.addView(clock)
        content.addView(timeCard, margin(bottom = 12))

        val locationCard = card()
        locationCard.addView(sectionTitle("موقعیت مکانی", "برای محاسبه دقیق‌تر زمان غروب"))
        city = TextView(this).apply {
            text = "📍 هنوز شهری انتخاب نشده"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(teal)
            setPadding(0, dp(6), 0, dp(8))
        }
        locationCard.addView(city)
        coords = field("عرض و طول جغرافیایی، مثل 31.13,53.27")
        locationCard.addView(fieldLabel("مختصات (در صورت نیاز می‌توانی دستی وارد کنی)"))
        locationCard.addView(coords)
        locationCard.addView(actionButton("⌖  تشخیص شهر از GPS گوشی", false) { useGps() })
        locationCard.addView(TextView(this).apply {
            text = "اگر GPS در دسترس نباشد، مختصات را دستی وارد کن؛ نام شهر هم از روی مختصات پیدا می‌شود."
            textSize = 12f
            setTextColor(muted)
            setPadding(0, dp(7), 0, 0)
        })
        content.addView(locationCard, margin(bottom = 12))

        val saveButton = actionButton("▣  ذخیره تنظیمات", true) { saveSettings() }
        saveButton.textSize = 17f
        content.addView(saveButton, margin(bottom = 10))
        content.addView(TextView(this).apply {
            text = "یادآوری: ارسال پیامک ممکن است هزینه اپراتور داشته باشد. برای ارسال خودکار، مجوز پیامک و هشدار دقیق باید فعال باشند."
            textSize = 12f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
        })
        // Match the approved visual hierarchy: location, recipient, message, mode and schedule.
        content.removeAllViews()
        content.addView(hero, margin(bottom = 14))
        content.addView(locationCard, margin(bottom = 12))
        content.addView(recipientCard, margin(bottom = 12))
        content.addView(messages, margin(bottom = 12))
        content.addView(modeCard, margin(bottom = 12))
        content.addView(timeCard, margin(bottom = 12))
        content.addView(saveButton, margin(bottom = 10))
        content.addView(status, margin(bottom = 8))
        scroll.addView(content)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)

        phone.setText(prefs.getString("phone", ""))
        sunset.setText(prefs.getString("sunset", "سلام، وقت غروب بخیر"))
        custom.setText(prefs.getString("custom", "سلام، این پیام یادآوری شماست."))
        manualText.setText(prefs.getString("manual", "سلام"))
        clock.setText(prefs.getString("clock", "21:00"))
        coords.setText(prefs.getString("coords", ""))
        val savedCity = prefs.getString("city", null)
        if (!savedCity.isNullOrBlank()) city.text = "📍 $savedCity"
        else if (coords.text.isNotBlank()) resolveCityFromText()
        val needed = arrayOf(Manifest.permission.SEND_SMS, Manifest.permission.ACCESS_FINE_LOCATION)
            .filter { ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED }
        if (needed.isNotEmpty()) ActivityCompat.requestPermissions(this, needed.toTypedArray(), 11)
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(15), dp(16), dp(15))
        background = rounded(Color.WHITE, 20)
        elevation = dp(2).toFloat()
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }

    private fun sectionTitle(title: String, subtitle: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(TextView(this@MainActivity).apply {
            text = title; textSize = 18f; typeface = Typeface.DEFAULT_BOLD; setTextColor(ink)
        })
        addView(TextView(this@MainActivity).apply {
            text = subtitle; textSize = 12f; setTextColor(muted); setPadding(0, dp(3), 0, dp(8))
        })
    }

    private fun fieldLabel(value: String) = TextView(this).apply {
        text = value; textSize = 14f; typeface = Typeface.DEFAULT_BOLD
        setTextColor(teal); setPadding(0, dp(12), 0, dp(3))
    }

    private fun field(hintText: String, lines: Int = 1) = EditText(this).apply {
        hint = hintText
        minLines = lines
        textSize = 15f
        setTextColor(ink)
        setHintTextColor(muted)
        setPadding(dp(12), dp(9), dp(12), dp(9))
        background = rounded(Color.rgb(246, 249, 249), 12, Color.rgb(224, 232, 232))
        layoutDirection = View.LAYOUT_DIRECTION_RTL
    }

    private fun actionButton(label: String, primary: Boolean, action: () -> Unit) = Button(this).apply {
        text = label
        textSize = 14f
        isAllCaps = false
        setTextColor(if (primary) Color.WHITE else teal)
        background = rounded(if (primary) teal else Color.rgb(224, 242, 239), 14)
        setPadding(dp(12), dp(5), dp(12), dp(5))
        setOnClickListener { action() }
    }

    private fun rounded(color: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun margin(bottom: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply {
        bottomMargin = dp(bottom)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun useGps() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 10)
            return
        }
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        val loc = try {
            lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        } catch (_: SecurityException) { null }
        if (loc == null) {
            status.text = "موقعیت پیدا نشد؛ GPS و مکان‌یابی گوشی را روشن کن و دوباره بزن."
            return
        }
        coords.setText(String.format(Locale.US, "%.6f,%.6f", loc.latitude, loc.longitude))
        city.text = "📍 در حال تشخیص نام شهر…"
        resolveCity(loc.latitude, loc.longitude)
    }

    private fun resolveCityFromText() {
        val parts = coords.text.toString().split(",")
        val lat = parts.getOrNull(0)?.trim()?.toDoubleOrNull() ?: return
        val lon = parts.getOrNull(1)?.trim()?.toDoubleOrNull() ?: return
        resolveCity(lat, lon)
    }

    @Suppress("DEPRECATION")
    private fun resolveCity(lat: Double, lon: Double) {
        city.text = "📍 در حال پیدا کردن نام شهر…"
        Thread {
            val androidName = try {
                if (!Geocoder.isPresent()) null else {
                    val results = Geocoder(this, Locale("fa")).getFromLocation(lat, lon, 1)
                    val a = results?.firstOrNull()
                    a?.locality ?: a?.subAdminArea ?: a?.subLocality ?: a?.adminArea ?: a?.featureName
                }
            } catch (_: Exception) { null }

            val name = androidName ?: reverseGeocodeFallback(lat, lon)
            runOnUiThread {
                if (!name.isNullOrBlank()) {
                    city.text = "📍 شهر شما: $name"
                    prefs.edit().putString("city", name).apply()
                } else {
                    city.text = "📍 نام شهر در دسترس نیست؛ مختصات ذخیره می‌شود"
                }
            }
        }.start()
    }

    private fun reverseGeocodeFallback(lat: Double, lon: Double): String? {
        var connection: HttpURLConnection? = null
        return try {
            val endpoint = "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lon&zoom=10&addressdetails=1"
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "PayamakYar-Android/1.1")
                setRequestProperty("Accept-Language", "fa,en")
            }
            if (connection.responseCode != 200) return null
            val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val address = JSONObject(body).optJSONObject("address") ?: return null
            listOf("city", "town", "village", "municipality", "county", "state")
                .firstNotNullOfOrNull { key -> address.optString(key).takeIf { it.isNotBlank() } }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun saveSettings() {
        val number = phone.text.toString().trim()
        val time = clock.text.toString().trim()
        val xy = coords.text.toString().split(",")
        val lat = xy.getOrNull(0)?.trim()?.toDoubleOrNull()
        val lon = xy.getOrNull(1)?.trim()?.toDoubleOrNull()
        if (number.isBlank()) { status.text = "شماره گیرنده را وارد کن."; return }
        if (!time.matches(Regex("[0-2][0-9]:[0-5][0-9]")) || time.substring(0,2).toInt() > 23) { status.text = "ساعت را مانند 21:00 وارد کن."; return }
        if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) { status.text = "مختصات معتبر وارد کن یا GPS را بزن."; return }
        prefs.edit().putString("phone", number).putString("sunset", sunset.text.toString())
            .putString("custom", custom.text.toString()).putString("manual", manualText.text.toString()).putString("clock", time)
            .putString("coords", coords.text.toString()).putBoolean("automatic", automatic).apply()
        resolveCity(lat, lon)
        if (!automatic) { status.text = "تنظیمات ذخیره شد؛ حالت دستی آماده ارسال است."; return }
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                status.text = "دسترسی هشدار دقیق را فعال کن و دوباره ذخیره را بزن."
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
        status.text = "عالیه! زمان‌بندی پیامک‌ها فعال شد 🌅"
    }

    private fun send(number: String, body: String) {
        if (number.isBlank() || body.isBlank()) { status.text = "شماره و متن پیامک را کامل کن."; return }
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
            status.text = "مجوز Alarms & reminders را در تنظیمات فعال کن."; return
        }
        val i = Intent(this, SmsAlarmReceiver::class.java).putExtra("kind", kind)
        val pi = PendingIntent.getBroadcast(this, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }
}