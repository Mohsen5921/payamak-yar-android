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
        val controls = card()
        modeCard.addView(sectionTitle("حالت عملکرد", "انتخاب کنترل روشنایی"))
        val group = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            addView(RadioButton(this@MainActivity).apply { id = 1; text = "اتوماتیک"; setTextColor(ink) })
            addView(RadioButton(this@MainActivity).apply { id = 2; text = "دستی"; setTextColor(ink) })
            check(if (prefs.getBoolean("automatic", true)) 1 else 2)
            setOnCheckedChangeListener { _, id ->
                automatic = id == 1
                prefs.edit().putBoolean("automatic", automatic).apply()
                status.text = if (automatic) "حالت اتوماتیک انتخاب شد." else "حالت دستی انتخاب شد."
                renderControls(controls, automatic)
            }
        }
        modeCard.addView(group)
        content.addView(modeCard, margin(bottom = 12))
        renderControls(controls, automatic)
        content.addView(controls, margin(bottom = 12))
        val recipientCard = card()
        recipientCard.addView(sectionTitle("تنظیمات ماژول", "شماره سیم‌کارت و زمان خاموشی"))
        phone = field("شماره سیم‌کارت ماژول")
        recipientCard.addView(phone)
        clock = field("زمان خاموشی اتوماتیک، مثل 23:30")
        recipientCard.addView(clock)
        for (n in 1..4) {
            recipientCard.addView(fieldLabel("رله $n — فرمان روشن"))
            val on = field("متن دقیق پیامک روشن کردن رله $n"); on.tag = "on$n"; recipientCard.addView(on)
            recipientCard.addView(fieldLabel("رله $n — فرمان خاموش"))
            val off = field("متن دقیق پیامک خاموش کردن رله $n"); off.tag = "off$n"; recipientCard.addView(off)
        }
        content.addView(recipientCard, margin(bottom = 12))
        val locationCard = card()
        locationCard.addView(sectionTitle("موقعیت مکانی", "برای محاسبه غروب آفتاب منطقه"))
        city = TextView(this).apply { text = "📍 شهر و مختصات"; textSize = 16f; setTextColor(teal) }
        locationCard.addView(city)
        coords = field("عرض و طول جغرافیایی، مثل 31.13,53.27")
        locationCard.addView(coords)
        locationCard.addView(actionButton("⌖ تشخیص شهر از GPS گوشی", false) { useGps() })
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

    private fun renderControls(target: LinearLayout, auto: Boolean) {
        target.removeAllViews()
        if (auto) {
            target.addView(sectionTitle("برنامه خودکار", "روشن شدن هنگام غروب آفتاب منطقه"))
            target.addView(TextView(this).apply { text = "هر چهار رله هنگام غروب روشن و در ساعت تنظیم‌شده خاموش می‌شوند."; setTextColor(ink); textSize = 14f })
        } else {
            target.addView(sectionTitle("کنترل دستی رله‌ها", "هر رله مستقل روشن و خاموش می‌شود"))
            for (n in 1..4) {
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                row.addView(TextView(this).apply { text = "رله $n"; setTextColor(ink); textSize = 16f }, LinearLayout.LayoutParams(0,-2,1f))
                row.addView(actionButton("روشن", true) { sendRelay(n, true) })
                row.addView(actionButton("خاموش", false) { sendRelay(n, false) })
                target.addView(row)
            }
        }
    }
    private fun sendRelay(n: Int, on: Boolean) {
        val key = (if (on) "on" else "off") + n
        val body = prefs.getString("cmd_$key", "") ?: ""
        val number = phone.text.toString().trim()
        if (number.isBlank() || body.isBlank()) { status.text = "شماره ماژول و فرمان پیامکی رله را در تنظیمات وارد کن."; return }
        send(number, body)
    }
    private fun saveSettings() {
        val number = phone.text.toString().trim()
        val time = clock.text.toString().trim()
        if (number.isBlank()) { status.text = "شماره سیم‌کارت ماژول را وارد کن."; return }
        if (!time.matches(Regex("[0-2][0-9]:[0-5][0-9]")) || time.substring(0,2).toInt() > 23) { status.text = "زمان خاموشی را مانند 23:30 وارد کن."; return }
        val edit = prefs.edit().putString("phone", number).putString("clock", time).putBoolean("automatic", automatic).putString("coords", coords.text.toString())
        val xy = coords.text.toString().split(",")
        val lat = xy.getOrNull(0)?.trim()?.toDoubleOrNull(); val lon = xy.getOrNull(1)?.trim()?.toDoubleOrNull()
        if (automatic && (lat == null || lon == null)) { status.text = "برای حالت اتوماتیک مختصات منطقه را وارد کن."; return }
        for (v in (root.getChildAt(0) as ScrollView).getChildAt(0).let { it as LinearLayout }.let { findFields(it) }) {
            val key = v.tag as? String ?: continue
            edit.putString("cmd_$key", (v as EditText).text.toString().trim())
        }
        edit.apply()
        if (automatic) { schedule(1, Sunset.next(lat!!, lon!!), "sunset"); schedule(2, nextClock(time), "custom") }
        status.text = "تنظیمات ذخیره شد."
    }
    private fun findFields(v: View): List<View> {
        val out = mutableListOf<View>()
        if (v is EditText && v.tag is String) out.add(v)
        if (v is android.view.ViewGroup) for (i in 0 until v.childCount) out.addAll(findFields(v.getChildAt(i)))
        return out
    }
    private fun send(number: String, body: String) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) { ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.SEND_SMS), 12); return }
        try {\n            @Suppress("DEPRECATION")\n            SmsManager.getDefault().sendTextMessage(number, null, body, null, null)\n            status.text = "درخواست پیامک ارسال شد."\n        } catch (e: Exception) { status.text = "ارسال ناموفق: ${e.message}" }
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