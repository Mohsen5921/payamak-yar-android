package ir.payamakyar.app
import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.location.Geocoder
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.LocationManager
import android.location.Location
import android.location.LocationListener
import android.os.Looper
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.util.Base64
import android.view.MotionEvent
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import java.security.SecureRandom
import android.net.Uri
import android.telephony.SmsManager
import android.view.View
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.*
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

class MainActivity : Activity() {
 private val prefs by lazy { getSharedPreferences("settings",MODE_PRIVATE) }
 private lateinit var phone:EditText
 private lateinit var clock:EditText
 private lateinit var coords:EditText
 private lateinit var city:TextView
 private lateinit var status:TextView
 private lateinit var body:LinearLayout
 private var automatic=true
 private var page="home"
 private val navButtons=mutableMapOf<String,Button>()
 private val bg=Color.rgb(8,7,13)
 private val panel=Color.rgb(22,17,30)
 private val inner=Color.rgb(35,25,45)
 private val gold=Color.rgb(247,199,82)
 private val purple=Color.rgb(171,54,255)
 private val white=Color.rgb(250,247,255)
 private val muted=Color.rgb(177,165,190)

 override fun onResume(){super.onResume();if(::status.isInitialized&&android.os.Build.VERSION.SDK_INT>=31){val am=getSystemService(ALARM_SERVICE) as AlarmManager;if(am.canScheduleExactAlarms()&&prefs.getBoolean("pendingCustomSave",false)){prefs.edit().putBoolean("pendingCustomSave",false).apply();status.text="مجوز هشدار دقیق فعال شد؛ دوباره ذخیره برنامه‌ها را بزن."}}}
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  automatic=prefs.getBoolean("automatic",true)
  window.statusBarColor=bg;window.navigationBarColor=bg
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(14),dp(16),dp(10));setBackgroundColor(bg);layoutDirection=View.LAYOUT_DIRECTION_RTL}
  val head=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL;setPadding(dp(16),dp(12),dp(16),dp(12));background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(55,24,76),Color.rgb(17,13,24))).apply{cornerRadius=dp(22).toFloat();setStroke(dp(1),Color.rgb(145,91,176))}}
  val logo=ImageView(this).apply{setImageResource(R.drawable.avk_logo);scaleType=ImageView.ScaleType.FIT_CENTER}
  head.addView(logo,LinearLayout.LayoutParams(dp(54),dp(54)))
  val brand=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(10),0,0,0)}
  brand.addView(txt("سنتر یار",gold,23,true));brand.addView(txt("خانه و ساختمان هوشمند",muted,11))
  head.addView(brand,LinearLayout.LayoutParams(0,-2,1f))
  head.addView(txt("✦",gold,23,true))
  root.addView(head,lp(bottom=14))
  body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutDirection=View.LAYOUT_DIRECTION_RTL}
  root.addView(ScrollView(this).apply{isFillViewport=true;addView(body)},LinearLayout.LayoutParams(-1,0,1f))
  status=txt("آماده به کار",gold,12).apply{gravity=android.view.Gravity.CENTER}
  root.addView(status,lp(top=7,bottom=8))
  val nav=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;background=round(Color.rgb(18,14,25),18,Color.rgb(92,59,111));setPadding(dp(5),dp(5),dp(5),dp(5))}
  nav.addView(nav("⌂\nخانه","home"),LinearLayout.LayoutParams(0,dp(54),1f))
  nav.addView(nav("▦\nتجهیزات","devices"),LinearLayout.LayoutParams(0,dp(54),1f))
  nav.addView(nav("★\nسناریوها","scenarios"),LinearLayout.LayoutParams(0,dp(54),1f))
  nav.addView(nav("♙\nحساب","account"),LinearLayout.LayoutParams(0,dp(54),1f))
  root.addView(nav);setContentView(root);show("home")
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.SEND_SMS)!=PackageManager.PERMISSION_GRANTED)
   ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.SEND_SMS),11)
 }
 private fun show(p:String){page=p;updateNav();body.removeAllViews();when(p){"home"->home();"devices"->devicesPage();"remote"->remotePage();"scenarios"->scenariosPage();"account"->accountPage();"settings"->settings();"reports"->reports();else->home()}}
 private fun updateNav(){navButtons.forEach{(key,button)->val active=when(key){"account"->page=="account"||page=="settings"||page=="reports";else->key==page};button.setTextColor(if(active)gold else muted);button.background=if(active)GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(103,28,158),Color.rgb(48,17,72))).apply{cornerRadius=dp(13).toFloat();setStroke(dp(1),gold)} else round(Color.TRANSPARENT,13)}}
 private fun featureTile(symbol:String,title:String,detail:String,action:()->Unit):LinearLayout {
  val tile=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=android.view.Gravity.CENTER;setPadding(dp(12),dp(17),dp(12),dp(17));background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(45,28,55),Color.rgb(18,15,23))).apply{cornerRadius=dp(19).toFloat();setStroke(dp(1),Color.rgb(113,69,133))};isClickable=true;isFocusable=true;setOnClickListener{action()};elevation=dp(2).toFloat()}
  tile.addView(txt(symbol,purple,29,true).apply{gravity=android.view.Gravity.CENTER})
  tile.addView(txt(title,white,15,true).apply{gravity=android.view.Gravity.CENTER})
  tile.addView(txt(detail,muted,10).apply{gravity=android.view.Gravity.CENTER;maxLines=2})
  return tile
 }
 private fun devicesPage(){
  body.addView(section("تجهیزات هوشمند","تمام تجهیزات ساختمان در یک نگاه"))
  val grid=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
  val items=listOf(Triple("◉","ریموت‌ها","مدیریت ریموت‌ها"),Triple("☼","روشنایی","کنترل چراغ‌ها و رله‌ها"),Triple("▣","کلیدها","کلیدهای هوشمند"),Triple("◉","پریزها","پریزهای هوشمند"),Triple("▤","سناریوها","برنامه‌های هوشمند"),Triple("⌂","ساختمان‌ها","فضاها و واحدها"))
  for(i in items.indices step 2){
   val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
   val a=items[i];row.addView(featureTile(a.first,a.second,a.third){when(a.second){"ریموت‌ها"->show("remote");"روشنایی"->{prefs.edit().putString("controlMode","manual").apply();show("home")};"سناریوها"->show("scenarios");else->Toast.makeText(this,"این بخش در نسخه‌های بعدی فعال می‌شود.",Toast.LENGTH_SHORT).show()}},LinearLayout.LayoutParams(0,dp(142),1f))
   if(i+1<items.size){val b=items[i+1];row.addView(featureTile(b.first,b.second,b.third){when(b.second){"ریموت‌ها"->show("remote");"روشنایی"->{prefs.edit().putString("controlMode","manual").apply();show("home")};"سناریوها"->show("scenarios");else->Toast.makeText(this,"این بخش در نسخه‌های بعدی فعال می‌شود.",Toast.LENGTH_SHORT).show()}},LinearLayout.LayoutParams(0,dp(142),1f).apply{marginStart=dp(9)})}
   grid.addView(row,lp(bottom=9))
  }
  val c=card();c.addView(txt("مرکز کنترل رله‌ها",gold,18,true));c.addView(note("برای کنترل دستی خروجی‌ها وارد صفحه خانه شو."),lp(top=3));c.addView(btn("رفتن به کنترل رله‌ها",purple,true){prefs.edit().putString("controlMode","manual").apply();show("home")},lp(top=8));body.addView(grid);body.addView(c,lp(top=5,bottom=12))
 }
 private fun remotePage(){
  body.addView(section("فیلد ریموت","بخش اختصاصی مدیریت ریموت‌های هوشمند"))
  val c=card()
  c.addView(txt("ریموت‌های من",gold,19,true))
  c.addView(note("زیرساخت ظاهری این بخش در نظر گرفته شده است. برای کنترل واقعی، مدل ریموت و روش ارتباط آن باید مشخص شود."))
  c.addView(txt("قابلیت‌های قابل اضافه شدن",white,15,true),lp(top=12))
  listOf("افزودن و نام‌گذاری ریموت","تعریف دکمه‌ها و عملکرد هر دکمه","اتصال به گیرنده یا کنترلر سازگار","مدیریت چند ریموت و چند ساختمان").forEach{c.addView(note("•  "+it),lp(top=5))}
  c.addView(btn("بازگشت به تجهیزات",purple,false){show("devices")},lp(top=12))
  body.addView(c)
 }
 private fun home(){
  val controlMode=prefs.getString("controlMode",if(automatic)"auto" else "manual")?:"auto"
  val place=prefs.getString("city","")?.takeIf{it.isNotBlank()}?: "موقعیت تنظیم نشده"

  // Brand header
  val brand=LinearLayout(this).apply{
   orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL
   setPadding(dp(16),dp(13),dp(16),dp(13))
   background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(48,20,62),Color.rgb(17,13,22))).apply{cornerRadius=dp(22).toFloat();setStroke(dp(1),Color.rgb(153,91,181))}
  }
  val logo=txt("⌂",gold,34,true).apply{gravity=android.view.Gravity.CENTER;background=round(Color.rgb(37,23,48),12,gold)}
  brand.addView(logo,LinearLayout.LayoutParams(dp(54),dp(54)))
  val brandText=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=android.view.Gravity.CENTER_VERTICAL}
  brandText.addView(txt("سنتر یار",gold,24,true))
  brandText.addView(txt("خانه و ساختمان هوشمند",muted,12))
  brand.addView(brandText,LinearLayout.LayoutParams(0,-2,1f).apply{marginStart=dp(12)})
  brand.addView(txt("✦",gold,27,true))
  body.addView(brand,lp(bottom=13))

  // Main dashboard hero
  val hero=LinearLayout(this).apply{
   orientation=LinearLayout.VERTICAL;setPadding(dp(17),dp(17),dp(17),dp(17))
   background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(65,24,83),Color.rgb(27,16,37),Color.rgb(13,11,18))).apply{cornerRadius=dp(23).toFloat();setStroke(dp(1),Color.rgb(158,91,185))}
  }
  val heroTop=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
  heroTop.addView(txt("داشبورد ساختمان",Color.rgb(225,205,235),12,true),LinearLayout.LayoutParams(0,-2,1f))
  heroTop.addView(txt("سنتر یار",gold,11,true).apply{background=round(Color.rgb(55,39,47),18,gold);setPadding(dp(10),dp(4),dp(10),dp(4))})
  hero.addView(heroTop)
  hero.addView(txt("خانه هوشمند،",white,23,true),lp(top=12))
  hero.addView(txt("همیشه در کنترل شما",gold,23,true))
  hero.addView(note("روشنایی، رله‌ها و تجهیزات ساختمان را یکجا مدیریت کن."),lp(top=3))
  val security=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL;setPadding(dp(11),dp(9),dp(11),dp(9));background=round(Color.rgb(28,24,34),14,Color.rgb(119,87,137))}
  security.addView(txt("◆",gold,23,true),LinearLayout.LayoutParams(dp(36),-2))
  val secText=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
  secText.addView(txt("وضعیت ساختمان",muted,10))
  secText.addView(txt("سامانه آماده کنترل است",white,13,true))
  security.addView(secText,LinearLayout.LayoutParams(0,-2,1f))
  security.addView(txt("● آنلاین",Color.rgb(116,224,112),11,true))
  hero.addView(security,lp(top=13))
  val heroBottom=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
  val locationText=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
  locationText.addView(txt("موقعیت فعلی",muted,10))
  locationText.addView(txt(place,white,13,true))
  heroBottom.addView(locationText,LinearLayout.LayoutParams(0,-2,1f))
  heroBottom.addView(btn("تجهیزات  ←",purple,true){show("devices")},LinearLayout.LayoutParams(-2,dp(43)))
  hero.addView(heroBottom,lp(top=12))
  body.addView(hero,lp(bottom=13))

  body.addView(section("دسترسی سریع","بخش موردنظرت را انتخاب کن"))
  val tiles=listOf(
   Triple("☼","روشنایی","کنترل چراغ‌ها و رله‌ها"),
   Triple("◉","ریموت هوشمند","مدیریت ریموت‌ها"),
   Triple("⌂","ساختمان‌ها","فضاها و واحدها"),
   Triple("▣","کلید و پریز","تجهیزات متصل ساختمان")
  )
  for(i in tiles.indices step 2){
   val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
   for(j in i..minOf(i+1,tiles.lastIndex)){
    val item=tiles[j]
    val tile=featureTile(item.first,item.second,item.third){
     when(item.second){
      "روشنایی"->{prefs.edit().putString("controlMode","manual").apply();show("home")}
      "ریموت هوشمند"->show("remote")
      else->show("devices")
     }
    }
    row.addView(tile,LinearLayout.LayoutParams(0,dp(136),1f).apply{if(j>i)marginStart=dp(9)})
   }
   body.addView(row,lp(bottom=9))
  }

  // Live relay snapshot
  val relayCard=card()
  val relayHeader=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
  relayHeader.addView(txt("وضعیت آخرین دستگاه‌ها",gold,17,true),LinearLayout.LayoutParams(0,-2,1f))
  relayHeader.addView(txt("مشاهده همه  ›",purple,11,true).apply{setOnClickListener{show("devices")}})
  relayCard.addView(relayHeader)
  val relayCount=prefs.getInt("relayCount",4).coerceIn(1,20)
  for(n in 1..minOf(relayCount,3)){
   val item=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL;setPadding(dp(10),dp(8),dp(10),dp(8));background=round(Color.rgb(26,21,32),12,Color.rgb(76,53,91))}
   item.addView(txt("☼",if(prefs.getBoolean("relay_state_$n",false))gold else purple,22,true),LinearLayout.LayoutParams(dp(38),-2))
   val labels=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
   labels.addView(txt(relayName(n),white,13,true))
   labels.addView(txt(if(prefs.getBoolean("relay_state_$n",false))"روشن" else "آماده کنترل",muted,10))
   item.addView(labels,LinearLayout.LayoutParams(0,-2,1f))
   item.addView(btn("کنترل",purple,false){show("home");prefs.edit().putString("controlMode","manual").apply()},LinearLayout.LayoutParams(dp(75),dp(37)))
   relayCard.addView(item,lp(top=7))
  }
  body.addView(relayCard,lp(top=7,bottom=12))

  val control=card()
  control.addView(txt("حالت کنترل ساختمان",gold,18,true))
  val modeTitle=when(controlMode){"manual"->"کنترل دستی";"scheduled"->"زمان‌بندی دلخواه";else->"کنترل خودکار"}
  control.addView(txt(modeTitle,white,16,true),lp(top=5))
  control.addView(note("روش مدیریت روشنایی و رله‌ها را انتخاب کن."),lp(top=2,bottom=9))
  val modes=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;background=round(Color.rgb(22,20,30),15);setPadding(dp(4),dp(4),dp(4),dp(4))}
  modes.addView(mode("اتوماتیک",true),LinearLayout.LayoutParams(0,dp(44),1f))
  modes.addView(mode("دستی",false),LinearLayout.LayoutParams(0,dp(44),1f))
  modes.addView(customMode(),LinearLayout.LayoutParams(0,dp(44),1f))
  control.addView(modes)
  body.addView(control,lp(bottom=10))

  if(controlMode=="auto")homeScheduleCard()
  if(controlMode=="scheduled")customScheduleCard()
  if(controlMode=="manual"){
   val relays=card()
   val relayHeader2=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
   relayHeader2.addView(txt("کنترل رله‌ها",gold,18,true),LinearLayout.LayoutParams(0,-2,1f))
   relayHeader2.addView(txt("$relayCount خروجی",muted,11,true))
   relays.addView(relayHeader2)
   relays.addView(note("هر خروجی را مستقل روشن یا خاموش کن."),lp(top=2,bottom=8))
   val relayGrid=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
   for(i in 1..relayCount step 2){
    val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
    for(n in i..minOf(i+1,relayCount)){
     val tile=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(10),dp(11),dp(10),dp(11));background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(45,28,55),Color.rgb(17,14,22))).apply{cornerRadius=dp(17).toFloat();setStroke(dp(1),Color.rgb(125,75,151))}}
     tile.addView(txt("▤  "+relayName(n),gold,14,true))
     tile.addView(btn("کنترل رله",purple,true){sendRelay(n,true)},lp(top=7))
     row.addView(tile,LinearLayout.LayoutParams(0,-2,1f).apply{if(n==i+1)marginStart=dp(8)})
    }
    relayGrid.addView(row,lp(bottom=8))
   }
   relays.addView(relayGrid)
   body.addView(relays,lp(bottom=12))
  }
  body.addView(section("خورشید و زمان","اطلاعات طلوع و غروب بر اساس موقعیت ثبت‌شده"))
  solarCard()
 }
 override fun onRequestPermissionsResult(requestCode:Int,permissions:Array<out String>,grantResults:IntArray){
  super.onRequestPermissionsResult(requestCode,permissions,grantResults)
  if(requestCode==10){
   if(grantResults.isNotEmpty()&&grantResults.any{it==PackageManager.PERMISSION_GRANTED})gps()
   else status.text="برای تشخیص موقعیت، مجوز مکان‌یابی را فعال کن."
  }
 }
 private fun homeLocationCard(){
  val c=card();c.addView(txt("موقعیت من",gold,17,true))
  city=txt(prefs.getString("city","هنوز موقعیت انتخاب نشده")?: "هنوز موقعیت انتخاب نشده",white,14,true);c.addView(city)
  coords=field("مختصات GPS پس از مکان‌یابی نمایش داده می‌شود");coords.setText(prefs.getString("coords","")?: "");c.addView(coords,lp(top=5))
  c.addView(btn("انتخاب موقعیت من",purple,false){gps()},lp(top=7));body.addView(c,lp(bottom=10))
 }
 private fun homeScheduleCard(){
  val c=card();c.addView(txt("زمان‌بندی خودکار",gold,18,true));c.addView(caption("زمان روشن‌شدن"))
  val onMode=prefs.getString("onMode","sunset")?:"sunset"
  val onLabel=if(onMode=="sunset"){
   val xy=(prefs.getString("coords","")?:"").split(",")
   val lat=xy.getOrNull(0)?.trim()?.toDoubleOrNull();val lon=xy.getOrNull(1)?.trim()?.toDoubleOrNull()
   if(lat!=null&&lon!=null)java.text.SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date(Sunset.next(lat,lon))) else "موقعیت را انتخاب کن"
  }else prefs.getString("onClock","18:00")?:"18:00"
  c.addView(btn(if(onMode=="sunset")"روشن شدن: ساعت $onLabel (غروب آفتاب)" else "روشن شدن: ساعت $onLabel",inner,false){
   val p=(prefs.getString("onClock","18:00")?:"18:00").split(":");val h=p.getOrNull(0)?.toIntOrNull()?:18;val m=p.getOrNull(1)?.toIntOrNull()?:0
   TimePickerDialog(this,{_,hour,minute->prefs.edit().putString("onMode","custom").putString("onClock",String.format(Locale.US,"%02d:%02d",hour,minute)).apply();show("home")},h,m,true).show()
  },lp(top=4,bottom=8))
  c.addView(btn("استفاده از غروب آفتاب",purple,false){prefs.edit().putString("onMode","sunset").apply();show("home")},lp(bottom=8))
  c.addView(caption("زمان خاموش‌شدن"));val off=prefs.getString("clock","21:00")?:"21:00"
  c.addView(btn("خاموش شدن: ساعت $off",inner,false){
   val p=off.split(":");val h=p.getOrNull(0)?.toIntOrNull()?:21;val m=p.getOrNull(1)?.toIntOrNull()?:0
   TimePickerDialog(this,{_,hour,minute->prefs.edit().putString("clock",String.format(Locale.US,"%02d:%02d",hour,minute)).apply();show("home")},h,m,true).show()
  },lp(top=4))
  c.addView(btn("ذخیره زمان‌بندی",gold,true){saveHomeSchedule()},lp(top=12));body.addView(c,lp(bottom=12))
 }
 private fun saveHomeSchedule(){
  val xy=(prefs.getString("coords","")?:"").split(",");val lat=xy.getOrNull(0)?.trim()?.toDoubleOrNull();val lon=xy.getOrNull(1)?.trim()?.toDoubleOrNull()
  if(lat==null||lon==null||lat !in -90.0..90.0||lon !in -180.0..180.0){status.text="اول موقعیت فعلی خودت را تشخیص بده.";return}
  if((prefs.getString("phone","")?:"").isBlank()){status.text="ابتدا شماره ماژول را در تنظیمات وارد و ذخیره کن.";show("settings");return}
  val off=prefs.getString("clock","21:00")?:"21:00";val mode=prefs.getString("onMode","sunset")?:"sunset"
  prefs.edit().putBoolean("automatic",true).apply()
  val onAt=if(mode=="sunset")Sunset.next(lat,lon) else nextClock(prefs.getString("onClock","18:00")?:"18:00")
  schedule(1,onAt,if(mode=="sunset")"sunset" else "on_custom");schedule(2,nextClock(off),"custom")
  log("زمان‌بندی خودکار ذخیره شد");status.text="زمان‌بندی ذخیره شد؛ روشن‌شدن "+(if(mode=="sunset")"هنگام غروب آفتاب" else "در ساعت "+(prefs.getString("onClock","18:00")?:"18:00"))+" و خاموش‌شدن ساعت $off"
 }
 private fun solarCard(){
  val xy=prefs.getString("coords","")?:"";val parts=xy.split(",")
  val lat=parts.getOrNull(0)?.trim()?.toDoubleOrNull();val lon=parts.getOrNull(1)?.trim()?.toDoubleOrNull()
  val place=prefs.getString("city","")?.takeIf{it.isNotBlank()}?: "موقعیت هنوز مشخص نشده"
  val c=card();c.addView(txt("اوقات شرعی امروز",gold,17,true))
  val date=try{android.icu.text.SimpleDateFormat("EEEE، d MMMM yyyy",android.icu.util.ULocale("fa_IR@calendar=persian")).format(Date())}catch(_:Exception){java.text.SimpleDateFormat("yyyy/MM/dd",Locale.getDefault()).format(Date())}
  c.addView(txt(date,muted,12))
  if(lat==null||lon==null){c.addView(note("برای تنظیم موقعیت، به بخش تنظیمات برو."));c.addView(btn("رفتن به تنظیمات",purple,false){show("settings")},lp(top=8))}
  else{
   val times=Sunset.today(lat,lon);val fmt=java.text.SimpleDateFormat("HH:mm",Locale.getDefault())
   c.addView(SunScene(this),LinearLayout.LayoutParams(-1,dp(118)).apply{topMargin=dp(8);bottomMargin=dp(8)})
   val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
   val a=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=android.view.Gravity.CENTER;addView(txt("طلوع آفتاب",gold,13,true));addView(txt(fmt.format(Date(times.first)),white,20,true))}
   val b=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;gravity=android.view.Gravity.CENTER;addView(txt("غروب آفتاب",purple,13,true));addView(txt(fmt.format(Date(times.second)),white,20,true))}
   row.addView(a,LinearLayout.LayoutParams(0,-2,1f));row.addView(b,LinearLayout.LayoutParams(0,-2,1f));c.addView(row)
   c.addView(SolarTimeline(this,times.first,times.second),LinearLayout.LayoutParams(-1,dp(62)).apply{topMargin=dp(5)})
   val now=System.currentTimeMillis();val next=if(now<times.first)"تا طلوع: "+duration(times.first-now) else if(now<times.second)"تا غروب: "+duration(times.second-now) else "غروب انجام شده؛ طلوع بعدی فردا"
   c.addView(txt(next,gold,12,true).apply{gravity=android.view.Gravity.CENTER},lp(top=4))
  }
  body.addView(c,lp(bottom=12))
 }
 private fun duration(ms:Long):String{val mins=(ms/60000).coerceAtLeast(0);return "${mins/60} ساعت و ${mins%60} دقیقه"}

 private fun scenariosPage(){
  body.addView(section("سناریوهای هوشمند","برنامه‌های روشنایی و زمان‌بندی ساختمان"))
  val c=card()
  c.addView(txt("زمان‌بندی‌های من",gold,19,true))
  val count=prefs.getInt("scheduleCount",4).coerceIn(1,20)
  var enabled=0
  for(i in 1..count)if(prefs.getBoolean("slot_"+i+"_enabled",false))enabled++
  c.addView(txt("$enabled برنامه فعال",white,16,true),lp(top=7))
  c.addView(note("برنامه‌های زمانی را مدیریت کن یا حالت خودکار را فعال کن."),lp(top=3))
  c.addView(btn("مدیریت زمان‌بندی‌ها",purple,true){prefs.edit().putString("controlMode","scheduled").apply();show("home")},lp(top=12))
  body.addView(c,lp(bottom=10))
  val auto=card();auto.addView(txt("کنترل خودکار",gold,18,true))
  auto.addView(note("روشنایی بر اساس تنظیمات خودکار و زمان‌های ثبت‌شده مدیریت می‌شود."))
  auto.addView(btn("فعال‌سازی حالت خودکار",gold,true){automatic=true;prefs.edit().putBoolean("automatic",true).putString("controlMode","auto").apply();show("home");status.text="حالت خودکار فعال شد."},lp(top=10))
  body.addView(auto)
 }
 private fun accountPage(){
  body.addView(section("حساب و مدیریت","تنظیمات و ابزارهای مدیریت سنتر یار"))
  val options=listOf(Triple("⚙","تنظیمات","مدیریت ماژول، رله‌ها و موقعیت"),Triple("▤","گزارش‌ها","مشاهده سوابق و فرمان‌ها"),Triple("◉","مدیریت ریموت","ریموت‌های هوشمند"),Triple("⌑","قفل برنامه","امنیت ورود به برنامه"))
  options.forEach{(icon,title,desc)->
   val c=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL;setPadding(dp(15),dp(13),dp(15),dp(13));background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(36,23,46),Color.rgb(16,13,20))).apply{cornerRadius=dp(17).toFloat();setStroke(dp(1),Color.rgb(100,65,120))};isClickable=true;isFocusable=true}
   c.addView(txt(icon,gold,25,true),LinearLayout.LayoutParams(dp(42),-2))
   val labels=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL}
   labels.addView(txt(title,white,15,true));labels.addView(txt(desc,muted,11))
   c.addView(labels,LinearLayout.LayoutParams(0,-2,1f))
   c.addView(txt("‹",purple,24,true))
   c.setOnClickListener{when(title){"تنظیمات"->show("settings");"گزارش‌ها"->show("reports");"مدیریت ریموت"->show("remote");else->{show("settings");Toast.makeText(this,"قفل برنامه در تنظیمات قرار دارد.",Toast.LENGTH_SHORT).show()}}}
   body.addView(c,lp(bottom=9))
  }
 }
 private fun settings(){
  body.addView(section("تنظیمات ساختمان","اتصال، موقعیت و پیکربندی تجهیزات"))
  body.addView(note("تنظیمات هر بخش داخل کارت‌های جداگانه قرار گرفته است."),lp(bottom=10))
  val m=card();m.addView(txt("اتصال به ماژول",gold,17,true))
  m.addView(note("شماره سیم‌کارتی که پیامک فرمان‌ها به آن ارسال می‌شود."))
  m.addView(caption("شماره سیم‌کارت ماژول"));phone=field("مثلاً 09xxxxxxxxx");phone.setText(prefs.getString("phone",""));m.addView(phone,lp(top=4))
  body.addView(m,lp(bottom=10))
  homeLocationCard()
  val cmds=card();cmds.addView(txt("فرمان‌های رله‌ها",gold,17,true));cmds.addView(note("متن پیامک‌ها را دقیقاً مطابق دفترچه ماژول وارد کن."))
  val relayCount=prefs.getInt("relayCount",4).coerceIn(1,20)
  for(n in 1..relayCount){
   val relay=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(14),dp(13),dp(14),dp(13));background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(45,27,56),Color.rgb(16,13,21))).apply{cornerRadius=dp(18).toFloat();setStroke(dp(1),Color.rgb(132,78,157))};elevation=dp(1).toFloat()}
   val relayHead=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
   relayHead.addView(txt("▤",gold,23,true),LinearLayout.LayoutParams(dp(38),-2))
   relayHead.addView(txt("رله $n",white,16,true),LinearLayout.LayoutParams(0,-2,1f))
   relayHead.addView(txt("تنظیمات",purple,11,true))
   relay.addView(relayHead)
   relay.addView(line())
   val name=field("مثلاً چراغ سالن");name.tag="relay_name_$n";name.setText(prefs.getString("relay_name_$n","رله $n")?:"رله $n");relay.addView(caption("نام دلخواه رله"));relay.addView(name,lp(top=3))
   val auto=CheckBox(this).apply{text="فعال در حالت اتوماتیک و زمان‌بندی";setTextColor(white);isChecked=prefs.getBoolean("auto_relay_$n",true);tag="auto_relay_$n"}
   relay.addView(auto,lp(top=4))
   relay.addView(caption("فرمان روشن"));val on=field("متن پیامک روشن کردن");on.tag="on$n";on.setText(prefs.getString("cmd_on$n",""));relay.addView(on,lp(top=3))
   relay.addView(caption("فرمان خاموش"));val off=field("متن پیامک خاموش کردن");off.tag="off$n";off.setText(prefs.getString("cmd_off$n",""));relay.addView(off,lp(top=3))
   relay.addView(btn("حذف این رله",purple,false){removeRelay(n)},lp(top=6))
   cmds.addView(relay,lp(top=if(n==1)8 else 7))
  }
  cmds.addView(btn("＋ افزودن رله جدید",purple,false){addRelay()},lp(top=10))
  body.addView(cmds,lp(bottom=10))
  lockSettingsCard()
  body.addView(btn("ذخیره تنظیمات",gold,true){save()},lp(top=4,bottom=12))
 }
 private fun reports(){
  body.addView(section("گزارش فعالیت","سوابق فرمان‌ها و تغییرات برنامه"))
  val c=card();val entries=(prefs.getString("logs","")?:"").split("\n").filter{it.isNotBlank()}
  if(entries.isEmpty())c.addView(note("هنوز گزارشی ثبت نشده است.")) else entries.forEach{c.addView(note(it));c.addView(line())}
  body.addView(c);body.addView(btn("پاک کردن گزارش‌ها",purple,false){prefs.edit().remove("logs").apply();status.text="گزارش‌ها پاک شدند.";reports()},lp(top=10))
 }
 private fun mode(t:String,a:Boolean):Button {
  val selected=(prefs.getString("controlMode",if(automatic)"auto" else "manual")?:"auto")==if(a)"auto" else "manual"
  return btn(t,if(selected)gold else inner,selected){automatic=a;prefs.edit().putBoolean("automatic",a).putString("controlMode",if(a)"auto" else "manual").apply();cancelCustomAlarms();show("home")}
 }
 private fun customMode():Button {
  val selected=(prefs.getString("controlMode",if(automatic)"auto" else "manual")?:"auto")=="scheduled"
  return btn("زمان‌بندی",if(selected)gold else inner,selected){automatic=true;prefs.edit().putBoolean("automatic",true).putString("controlMode","scheduled").apply();show("home")}
 }
 private fun cancelCustomAlarms(){
  val am=getSystemService(ALARM_SERVICE) as AlarmManager
  for(i in 1..20)for(id in listOf(100+i,200+i)){
   val pi=PendingIntent.getBroadcast(this,id,Intent(this,SmsAlarmReceiver::class.java),PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
   if(pi!=null)am.cancel(pi)
  }
 }
 private fun customScheduleCard(){
  val c=card();c.addView(txt("زمان‌بندی دلخواه",gold,18,true))
  c.addView(note("برای هر تعداد برنامه تا سقف ۲۰ مورد، ساعت روشن و خاموش را جداگانه تنظیم کن."))
  val count=prefs.getInt("scheduleCount",4).coerceIn(1,20)
  for(i in 1..count){
   c.addView(line())
   val header=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
   val enabled=CheckBox(this).apply{text="برنامه "+i;setTextColor(white);isChecked=prefs.getBoolean("slot_"+i+"_enabled",false);tag="slot_enabled_"+i;setOnCheckedChangeListener{_,checked->prefs.edit().putBoolean("slot_"+i+"_enabled",checked).apply()}}
   header.addView(enabled,LinearLayout.LayoutParams(0,-2,1f))
   header.addView(btn("حذف",purple,false){removeSchedule(i)},LinearLayout.LayoutParams(dp(76),dp(38)))
   c.addView(header)
   val on=prefs.getString("slot_"+i+"_on","18:00")?:"18:00"
   val off=prefs.getString("slot_"+i+"_off","23:00")?:"23:00"
   c.addView(btn("روشن شدن: "+on,inner,false){pickSlotTime(i,true)},lp(top=3,bottom=4))
   c.addView(btn("خاموش شدن: "+off,inner,false){pickSlotTime(i,false)},lp(bottom=5))
  }
  c.addView(btn("＋ افزودن زمان‌بندی جدید",purple,false){addSchedule()},lp(top=8))
  c.addView(btn("ذخیره برنامه‌ها",gold,true){saveCustomSchedules(c)},lp(top=10))
  body.addView(c,lp(bottom=12))
 }

 private fun relayName(n:Int)=prefs.getString("relay_name_$n","رله $n")?.takeIf{it.isNotBlank()}?: "رله $n"
 private fun addRelay(){
  val count=prefs.getInt("relayCount",4).coerceIn(1,20)
  if(count>=20){status.text="حداکثر ۲۰ رله قابل تعریف است.";return}
  prefs.edit().putInt("relayCount",count+1).putString("relay_name_"+(count+1),"رله "+(count+1)).putBoolean("auto_relay_"+(count+1),true).apply();show("settings");status.text="رله جدید اضافه شد؛ نام و فرمان‌های آن را تنظیم کن."
 }
 private fun removeRelay(index:Int){
  val count=prefs.getInt("relayCount",4).coerceIn(1,20)
  if(count<=1){status.text="حداقل یک رله باید باقی بماند.";return}
  AlertDialog.Builder(this).setTitle("حذف رله $index").setMessage("این رله از تنظیمات و کنترل دستی حذف شود؟")
   .setNegativeButton("انصراف",null).setPositiveButton("حذف"){_,_->
    val e=prefs.edit()
    for(i in index until count){
     for(action in listOf("on","off"))e.putString("cmd_"+action+i,prefs.getString("cmd_"+action+(i+1),"")?:"")
     e.putString("relay_name_"+i,prefs.getString("relay_name_"+(i+1),"رله "+(i+1))?:"رله "+(i+1))
      .putBoolean("auto_relay_"+i,prefs.getBoolean("auto_relay_"+(i+1),true))
    }
    e.remove("cmd_on$count").remove("cmd_off$count").remove("relay_name_$count").remove("auto_relay_$count").putInt("relayCount",count-1).apply()
    show("settings");status.text="رله حذف شد."
   }.show()
 }
 private fun addSchedule(){
  val count=prefs.getInt("scheduleCount",4).coerceIn(1,20)
  if(count>=20){status.text="حداکثر ۲۰ زمان‌بندی قابل تعریف است.";return}
  prefs.edit().putInt("scheduleCount",count+1).putBoolean("slot_"+(count+1)+"_enabled",false).putString("slot_"+(count+1)+"_on","18:00").putString("slot_"+(count+1)+"_off","23:00").apply()
  show("home");status.text="زمان‌بندی جدید اضافه شد."
 }
 private fun removeSchedule(index:Int){
  val count=prefs.getInt("scheduleCount",4).coerceIn(1,20)
  if(count<=1){status.text="حداقل یک ردیف زمان‌بندی باید باقی بماند.";return}
  AlertDialog.Builder(this).setTitle("حذف زمان‌بندی $index").setMessage("این برنامه و هشدارهای آن حذف شوند؟")
   .setNegativeButton("انصراف",null).setPositiveButton("حذف"){_,_->
    val am=getSystemService(Context.ALARM_SERVICE) as AlarmManager
    for(id in listOf(100+index,200+index)){
     val pi=PendingIntent.getBroadcast(this,id,Intent(this,SmsAlarmReceiver::class.java),PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
     if(pi!=null)am.cancel(pi)
    }
    val e=prefs.edit()
    for(i in index until count){
     val next=i+1
     e.putBoolean("slot_"+i+"_enabled",prefs.getBoolean("slot_"+next+"_enabled",false))
      .putString("slot_"+i+"_on",prefs.getString("slot_"+next+"_on","18:00")?:"18:00")
      .putString("slot_"+i+"_off",prefs.getString("slot_"+next+"_off","23:00")?:"23:00")
    }
    e.remove("slot_"+count+"_enabled").remove("slot_"+count+"_on").remove("slot_"+count+"_off").putInt("scheduleCount",count-1).apply()
    cancelCustomAlarms();show("home");status.text="زمان‌بندی حذف شد؛ برنامه‌های باقی‌مانده را دوباره ذخیره کن."
   }.show()
 }

 private fun pickSlotTime(i:Int,on:Boolean){
  val key="slot_"+i+"_"+(if(on)"on" else "off");val value=prefs.getString(key,if(on)"18:00" else "23:00")?:"18:00"
  val p=value.split(":");val h=p.getOrNull(0)?.toIntOrNull()?:18;val m=p.getOrNull(1)?.toIntOrNull()?:0
  TimePickerDialog(this,{_,hour,minute->prefs.edit().putString(key,String.format(Locale.US,"%02d:%02d",hour,minute)).apply();show("home")},h,m,true).show()
 }
 private fun saveCustomSchedules(card:LinearLayout){
  val enabled=mutableListOf<Int>()
  for(i in 1..prefs.getInt("scheduleCount",4).coerceIn(1,20)){
   val check=checks(card).firstOrNull{it.tag=="slot_enabled_"+i}
   val active=check?.isChecked==true
   val on=prefs.getString("slot_"+i+"_on","18:00")?:"18:00";val off=prefs.getString("slot_"+i+"_off","23:00")?:"23:00"
   if(active){if(!on.matches(Regex("[0-2][0-9]:[0-5][0-9]"))||on.substring(0,2).toInt()>23||!off.matches(Regex("[0-2][0-9]:[0-5][0-9]"))||off.substring(0,2).toInt()>23){status.text="ساعت برنامه "+i+" معتبر نیست.";return};enabled.add(i)}
   prefs.edit().putBoolean("slot_"+i+"_enabled",active).apply()
  }
  if(enabled.isEmpty()){status.text="حداقل یک برنامه را فعال کن.";return}
  if((prefs.getString("phone","")?:"").isBlank()){status.text="ابتدا شماره ماژول را در تنظیمات وارد کن.";show("settings");return}
  if((1..prefs.getInt("relayCount",4).coerceIn(1,20)).none{!(prefs.getString("cmd_on"+it,"")?:"").isBlank()&&!(prefs.getString("cmd_off"+it,"")?:"").isBlank()}){status.text="فرمان‌های روشن و خاموش را در تنظیمات وارد کن.";show("settings");return}
  val am=getSystemService(ALARM_SERVICE) as AlarmManager
  if(android.os.Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms()){
   prefs.edit().putBoolean("pendingCustomSave",true).apply()
   try{startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+packageName)));status.text="مجوز هشدار دقیق را فعال کن و به برنامه برگرد؛ سپس ذخیره برنامه‌ها را بزن."}
   catch(e:Exception){status.text="از تنظیمات گوشی، مجوز هشدار دقیق پیامک‌یار را فعال کن."}
   return
  }
  cancelCustomAlarms()
  for(i in enabled){
   schedule(100+i,nextClock(prefs.getString("slot_"+i+"_on","18:00")?:"18:00"),"slot_on_"+i)
   schedule(200+i,nextClock(prefs.getString("slot_"+i+"_off","23:00")?:"23:00"),"slot_off_"+i)
  }
  prefs.edit().putBoolean("automatic",true).putString("controlMode","scheduled").apply()
  log("زمان‌بندی دلخواه ذخیره شد: "+enabled.size+" برنامه")
  status.text=enabled.size.toString()+" برنامه روزانه ذخیره و فعال شد."
 }
 private fun nav(t:String,p:String)=Button(this).apply{text=t;isAllCaps=false;textSize=11f;typeface=Typeface.DEFAULT_BOLD;minHeight=0;minWidth=0;stateListAnimator=null;setPadding(dp(2),dp(7),dp(2),dp(7));navButtons[p]=this;setOnClickListener{show(p)}}.also{updateNav()}
 private fun save(){
  val number=phone.text.toString().trim();val xy=coords.text.toString().split(",")
  val lat=xy.getOrNull(0)?.trim()?.toDoubleOrNull();val lon=xy.getOrNull(1)?.trim()?.toDoubleOrNull()
  if(number.isBlank()){status.text="شماره سیم‌کارت ماژول را وارد کن.";return}
  if(automatic&&(lat==null||lon==null||lat !in -90.0..90.0||lon !in -180.0..180.0)){status.text="مختصات معتبر منطقه را وارد کن.";return}
  val time=prefs.getString("clock","21:00")?:"21:00"
  val e=prefs.edit().putString("phone",number).putString("coords",coords.text.toString().trim()).putBoolean("automatic",automatic)
  fields(body).forEach{v->
   val k=v.tag as? String?:return@forEach
   val value=(v as EditText).text.toString().trim()
   if(k.startsWith("relay_name_"))e.putString(k,value.ifBlank{"رله "+k.substringAfterLast("_")})
   else e.putString("cmd_$k",value)
  }
  checks(body).filter{(it.tag as? String)?.startsWith("auto_relay_")==true}.forEach{v->e.putBoolean(v.tag as String,v.isChecked)}
  e.apply()
  if(automatic){val om=prefs.getString("onMode","sunset")?:"sunset";schedule(1,if(om=="sunset")Sunset.next(lat!!,lon!!) else nextClock(prefs.getString("onClock","18:00")?:"18:00"),if(om=="sunset")"sunset" else "on_custom");schedule(2,nextClock(time),"custom")}
  log("تنظیمات ذخیره شد");status.text="تنظیمات ذخیره شد."
 }
 @Suppress("DEPRECATION")
 private fun sendRelay(n:Int,on:Boolean){
  val key=(if(on)"on" else "off")+n;val number=prefs.getString("phone","")?:"";val msg=prefs.getString("cmd_$key","")?:""
  if(number.isBlank()||msg.isBlank()){status.text="شماره و فرمان رله $n را در تنظیمات ذخیره کن.";return}
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.SEND_SMS)!=PackageManager.PERMISSION_GRANTED){ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.SEND_SMS),12);status.text="مجوز پیامک لازم است.";return}
  try{SmsManager.getDefault().sendTextMessage(number,null,msg,null,null);status.text="درخواست ارسال رله $n ثبت شد.";log("فرمان "+(if(on)"روشن" else "خاموش")+" رله $n به $number")}
  catch(e:Exception){status.text="ارسال ناموفق: "+e.message;log("خطای ارسال رله $n")}
 }
 private fun log(s:String){val stamp=java.text.SimpleDateFormat("yyyy/MM/dd HH:mm",Locale.getDefault()).format(Date());val old=prefs.getString("logs","")?:"";prefs.edit().putString("logs",("$stamp — $s\n$old").lineSequence().filter{it.isNotBlank()}.take(100).joinToString("\n")).apply()}
 private fun gps(){
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
   ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION),10);return
  }
  val lm=getSystemService(LOCATION_SERVICE) as LocationManager
  status.text="در حال دریافت موقعیت تازه از GPS..."
  city.text="در حال مکان‌یابی..."
  coords.setText("")
  prefs.edit().remove("coords").remove("city").apply()
  val listener=object:LocationListener{
   override fun onLocationChanged(loc:Location){
    try{lm.removeUpdates(this)}catch(_:Exception){}
    if(System.currentTimeMillis()-loc.time>60000){status.text="موقعیت دریافتی قدیمی است؛ دوباره تلاش کن.";return}
    showLocation(loc)
   }
  }
  try{
   var requested=false
   for(provider in listOf(LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER)){
    if(lm.isProviderEnabled(provider)){lm.requestLocationUpdates(provider,1000L,0f,listener,Looper.getMainLooper());requested=true}
   }
   if(!requested)status.text="مکان‌یابی گوشی خاموش است؛ GPS و مکان‌یابی را روشن کن."
   else android.os.Handler(Looper.getMainLooper()).postDelayed({try{lm.removeUpdates(listener)}catch(_:Exception){};if(prefs.getString("coords","").isNullOrBlank())status.text="موقعیت تازه دریافت نشد؛ کنار پنجره یا فضای باز دوباره امتحان کن."},30000)
  }catch(e:SecurityException){status.text="مجوز مکان‌یابی لازم است."}
 }
 private fun showLocation(loc:Location){
  val xy=String.format(Locale.US,"%.6f,%.6f",loc.latitude,loc.longitude)
  coords.setText(xy);city.text="در حال تشخیص نام شهر..."
  prefs.edit().putString("coords",xy).putString("city","").apply()
  status.text="موقعیت تازه دریافت شد؛ در حال تشخیص نام شهر..."
  Thread{
   var label:String?=null
   try{
    if(Geocoder.isPresent()){
     @Suppress("DEPRECATION")
     val a=Geocoder(this,Locale.getDefault()).getFromLocation(loc.latitude,loc.longitude,5)?.firstOrNull()
     label=a?.subLocality?.takeIf{it.isNotBlank()}?:a?.locality?.takeIf{it.isNotBlank()}?:a?.subAdminArea?.takeIf{it.isNotBlank()}?:a?.adminArea?.takeIf{it.isNotBlank()}?:a?.countryName?.takeIf{it.isNotBlank()}
    }
   }catch(_:Exception){}
   if(label.isNullOrBlank()){
    var conn:HttpURLConnection?=null
    try{
     val url=URL("https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat="+loc.latitude+"&lon="+loc.longitude+"&zoom=10&addressdetails=1")
     conn=(url.openConnection() as HttpURLConnection).apply{connectTimeout=10000;readTimeout=10000;requestMethod="GET";setRequestProperty("User-Agent","PayamakYarAndroid/1.2");setRequestProperty("Accept-Language",Locale.getDefault().toLanguageTag()+",fa")}
     val json=JSONObject(conn.inputStream.bufferedReader().use{it.readText()})
     val a=json.optJSONObject("address")
     if(a!=null)label=listOf("city","town","village","municipality","county","state","country").firstNotNullOfOrNull{k->a.optString(k).takeIf{it.isNotBlank()&&it!="null"}}
    }catch(_:Exception){}finally{conn?.disconnect()}
   }
   runOnUiThread{
    val name=label?.takeIf{it.isNotBlank()}
    city.text=name?: "نام شهر در دسترس نیست"
    prefs.edit().putString("coords",xy).putString("city",name?:"").apply()
    status.text=if(name!=null)"موقعیت فعلی: $name" else "مختصات تازه ثبت شد؛ سرویس نام‌یابی پاسخ نداد."
    show("home")
   }
  }.start()
 }

 private inner class SunScene(ctx:android.content.Context):View(ctx){
  private val p=Paint(3)
  override fun onDraw(canvas:Canvas){super.onDraw(canvas);val w=width.toFloat();val h=height.toFloat();val split=w/2
   p.shader=android.graphics.LinearGradient(0f,0f,0f,h,Color.rgb(53,48,83),Color.rgb(224,123,83),android.graphics.Shader.TileMode.CLAMP)
   canvas.drawRoundRect(RectF(0f,0f,split-3,h),dp(12).toFloat(),dp(12).toFloat(),p)
   p.shader=android.graphics.LinearGradient(split,0f,split,h,Color.rgb(42,39,76),Color.rgb(117,64,105),android.graphics.Shader.TileMode.CLAMP)
   canvas.drawRoundRect(RectF(split+3,0f,w,h),dp(12).toFloat(),dp(12).toFloat(),p);p.shader=null
   p.color=Color.rgb(255,211,125);canvas.drawCircle(split+(w-split)/2,h*.48f,dp(19).toFloat(),p)
   p.color=Color.rgb(255,177,113);canvas.drawCircle(split/2,h*.48f,dp(19).toFloat(),p)
   p.color=Color.rgb(45,34,57);val a=android.graphics.Path().apply{moveTo(0f,h*.78f);lineTo(split*.35f,h*.63f);lineTo(split*.65f,h*.77f);lineTo(split,h*.67f);lineTo(split,h);lineTo(0f,h);close()};canvas.drawPath(a,p)
   val b=android.graphics.Path().apply{moveTo(split,h*.72f);lineTo(split+(w-split)*.35f,h*.61f);lineTo(split+(w-split)*.7f,h*.78f);lineTo(w,h*.66f);lineTo(w,h);lineTo(split,h);close()};canvas.drawPath(b,p)
   p.color=Color.WHITE;p.textSize=dp(10).toFloat();canvas.drawText("غروب",dp(12).toFloat(),h-dp(9),p);canvas.drawText("طلوع",split+dp(12).toFloat(),h-dp(9),p)
  }
 }
 private inner class SolarTimeline(ctx:android.content.Context,private val rise:Long,private val set:Long):View(ctx){
  private val p=Paint(3)
  private val refresh=android.os.Handler(Looper.getMainLooper())
  private val ticker=object:Runnable{override fun run(){invalidate();refresh.postDelayed(this,60_000L)}}
  override fun onAttachedToWindow(){super.onAttachedToWindow();refresh.removeCallbacks(ticker);refresh.post(ticker)}
  override fun onDetachedFromWindow(){refresh.removeCallbacks(ticker);super.onDetachedFromWindow()}
  override fun onDraw(canvas:Canvas){super.onDraw(canvas);val left=dp(16).toFloat();val right=width-dp(16).toFloat();val y=dp(25).toFloat()
   p.color=inner;p.strokeWidth=dp(7).toFloat();p.strokeCap=Paint.Cap.ROUND;canvas.drawLine(left,y,right,y,p)
   p.color=gold;canvas.drawLine(left,y,right,y,p);val now=System.currentTimeMillis()
   val fraction=if(set>rise)((now-rise).toFloat()/(set-rise).toFloat()).coerceIn(0f,1f) else 0f;p.color=purple;canvas.drawCircle(left+(right-left)*fraction,y,dp(8).toFloat(),p)
   p.color=muted;p.textSize=dp(10).toFloat();canvas.drawText("طلوع",left,dp(53).toFloat(),p);canvas.drawText("غروب",right-p.measureText("غروب"),dp(53).toFloat(),p)
   val current=java.text.SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date());val x=(left+(right-left)*fraction).coerceIn(left,right-p.measureText(current));p.color=white;canvas.drawText(current,x,dp(12).toFloat(),p)
  }
 }


 private var authenticated=false
 private var lockDialog:AlertDialog?=null
 override fun onStart(){super.onStart();if(!authenticated)showAppUnlock()}
 override fun onStop(){lockDialog?.dismiss();lockDialog=null;authenticated=false;super.onStop()}
 private fun lockSettingsCard(){
  val c=card();c.addView(txt("قفل برنامه",gold,17,true))
  val kind=prefs.getString("appLockType","")?:""
  val label=when(kind){"pin"->"رمز عددی فعال است";"pattern"->"قفل الگویی فعال است";else->"قفل برنامه غیرفعال است"}
  c.addView(note(label))
  c.addView(btn("انتخاب یا تغییر قفل",purple,false){showLockChoices()},lp(top=8))
  body.addView(c,lp(bottom=10))
 }
 private fun showLockChoices(){
  val choices=arrayOf("رمز عددی","الگوی قفل","غیرفعال کردن قفل")
  AlertDialog.Builder(this).setTitle("روش قفل سنتر یار").setItems(choices){_,which->
   when(which){0->setPinFlow();1->setPatternFlow();2->AlertDialog.Builder(this).setTitle("غیرفعال کردن قفل").setMessage("قفل برنامه برداشته شود؟").setNegativeButton("انصراف",null).setPositiveButton("غیرفعال کن"){_,_->prefs.edit().remove("appLockType").remove("appLockSalt").remove("appLockHash").apply();status.text="قفل برنامه غیرفعال شد.";show("settings")}.show()}
  }.setNegativeButton("انصراف",null).show()
 }
 private fun setPinFlow(){
  val input=EditText(this).apply{inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD;setTextColor(white);hint="رمز ۴ تا ۸ رقمی";setHintTextColor(muted);textSize=20f}
  val dialog=AlertDialog.Builder(this).setTitle("تعیین رمز عددی").setMessage("یک رمز ۴ تا ۸ رقمی وارد کن.").setView(input).setNegativeButton("انصراف",null).setPositiveButton("ادامه",null).create()
  dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
   val first=input.text.toString()
   if(!first.matches(Regex("[0-9]{4,8}"))){input.error="رمز باید ۴ تا ۸ رقم باشد";return@setOnClickListener}
   dialog.dismiss();confirmPin(first)
  }}
  dialog.show()
 }
 private fun confirmPin(first:String){
  val input=EditText(this).apply{inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD;setTextColor(white);hint="تکرار رمز";setHintTextColor(muted);textSize=20f}
  val dialog=AlertDialog.Builder(this).setTitle("تأیید رمز").setMessage("همان رمز را دوباره وارد کن.").setView(input).setNegativeButton("انصراف",null).setPositiveButton("ثبت رمز",null).create()
  dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
   if(input.text.toString()!=first){input.error="رمزها یکسان نیستند";return@setOnClickListener}
   storeAppCredential("pin",first);dialog.dismiss();status.text="قفل عددی فعال شد.";show("settings")
  }}
  dialog.show()
 }
 private fun setPatternFlow(){
  val view=PatternInputView(this)
  val dialog=AlertDialog.Builder(this).setTitle("ترسیم الگوی قفل").setMessage("حداقل ۴ نقطه را به ترتیب به هم وصل کن.").setView(view).setNegativeButton("انصراف",null).create()
  view.listener={pattern->
   if(pattern.length<4){Toast.makeText(this,"الگو باید حداقل ۴ نقطه داشته باشد.",Toast.LENGTH_SHORT).show();view.clearPattern()}
   else{dialog.dismiss();confirmPattern(pattern)}
  }
  dialog.show()
 }
 private fun confirmPattern(first:String){
  val view=PatternInputView(this)
  val dialog=AlertDialog.Builder(this).setTitle("تأیید الگو").setMessage("همان الگو را دوباره رسم کن.").setView(view).setNegativeButton("انصراف",null).create()
  view.listener={pattern->
   if(pattern==first){storeAppCredential("pattern",first);dialog.dismiss();status.text="قفل الگویی فعال شد.";show("settings")}
   else{Toast.makeText(this,"الگوها یکسان نیستند؛ دوباره تلاش کن.",Toast.LENGTH_SHORT).show();view.clearPattern()}
  }
  dialog.show()
 }
 private fun storeAppCredential(kind:String,value:String){
  val salt=ByteArray(16);SecureRandom().nextBytes(salt)
  val spec=PBEKeySpec(value.toCharArray(),salt,120000,256)
  val hash=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
  prefs.edit().putString("appLockType",kind).putString("appLockSalt",Base64.encodeToString(salt,Base64.NO_WRAP)).putString("appLockHash",Base64.encodeToString(hash,Base64.NO_WRAP)).apply()
 }
 private fun verifyAppCredential(value:String):Boolean{
  return try{
   val salt=Base64.decode(prefs.getString("appLockSalt",""),Base64.NO_WRAP)
   val expected=Base64.decode(prefs.getString("appLockHash",""),Base64.NO_WRAP)
   val spec=PBEKeySpec(value.toCharArray(),salt,120000,256)
   val actual=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
   if(actual.size!=expected.size)return false
   var diff=0;for(i in actual.indices)diff=diff or (actual[i].toInt() xor expected[i].toInt())
   diff==0
  }catch(_:Exception){false}
 }
 private fun showAppUnlock(){
  if(isFinishing||isDestroyed||lockDialog!=null)return
  val kind=prefs.getString("appLockType","")?:""
  if(kind.isBlank()){authenticated=true;return}
  if(kind=="pin"){
   val input=EditText(this).apply{inputType=InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD;setTextColor(white);hint="رمز عددی";setHintTextColor(muted);textSize=22f}
   val dialog=AlertDialog.Builder(this).setTitle("قفل سنتر یار").setMessage("برای ورود، رمز برنامه را وارد کن.").setView(input).setCancelable(false).setPositiveButton("ورود",null).create()
   lockDialog=dialog
   dialog.setOnShowListener{dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener{
    if(verifyAppCredential(input.text.toString())){authenticated=true;lockDialog=null;dialog.dismiss()}
    else{input.setText("");input.error="رمز اشتباه است"}
   }}
   dialog.show()
  }else{
   val view=PatternInputView(this)
   val dialog=AlertDialog.Builder(this).setTitle("قفل سنتر یار").setMessage("برای ورود، الگوی خود را رسم کن.").setView(view).setCancelable(false).create()
   lockDialog=dialog
   view.listener={pattern->if(verifyAppCredential(pattern)){authenticated=true;lockDialog=null;dialog.dismiss()}else{Toast.makeText(this,"الگو اشتباه است.",Toast.LENGTH_SHORT).show();view.clearPattern()}}
   dialog.show()
  }
 }
 private inner class PatternInputView(ctx:android.content.Context):View(ctx){
  override fun onMeasure(widthMeasureSpec:Int,heightMeasureSpec:Int){val size=dp(260);setMeasuredDimension(resolveSize(size,widthMeasureSpec),resolveSize(size,heightMeasureSpec))}
  var listener:((String)->Unit)?=null
  private val points=mutableListOf<Int>()
  private val paint=Paint(3)
  private val path=android.graphics.Path()
  private var currentX=0f
  private var currentY=0f
  private fun center(i:Int):Pair<Float,Float>{val col=i%3;val row=i/3;val side=minOf(width,height).toFloat();val left=(width-side)/2f;val top=(height-side)/2f;val gap=side/4f;return Pair(left+gap*(col+1),top+gap*(row+1))}
  override fun onDraw(canvas:Canvas){super.onDraw(canvas);val side=minOf(width,height).toFloat();val gap=side/4f
   if(points.isNotEmpty()){path.reset();val first=center(points.first());path.moveTo(first.first,first.second);for(i in points.drop(1)){val q=center(i);path.lineTo(q.first,q.second)};if(currentX!=0f||currentY!=0f)path.lineTo(currentX,currentY);paint.color=purple;paint.strokeWidth=dp(3).toFloat();paint.style=Paint.Style.STROKE;canvas.drawPath(path,paint)}
   for(i in 0..8){val q=center(i);paint.style=Paint.Style.FILL;paint.color=if(points.contains(i))gold else muted;canvas.drawCircle(q.first,q.second,dp(if(points.contains(i))9 else 6).toFloat(),paint);if(points.contains(i)){paint.color=purple;paint.style=Paint.Style.STROKE;paint.strokeWidth=dp(2).toFloat();canvas.drawCircle(q.first,q.second,dp(14).toFloat(),paint)}}
  }
  override fun onTouchEvent(event:MotionEvent):Boolean{
   when(event.action){
    MotionEvent.ACTION_DOWN->{points.clear();currentX=event.x;currentY=event.y;addPoint(event.x,event.y);invalidate();return true}
    MotionEvent.ACTION_MOVE->{currentX=event.x;currentY=event.y;addPoint(event.x,event.y);invalidate();return true}
    MotionEvent.ACTION_UP->{currentX=0f;currentY=0f;invalidate();if(points.isNotEmpty())listener?.invoke(points.joinToString(""){it.toString()});return true}
   };return true
  }
  private fun addPoint(x:Float,y:Float){for(i in 0..8){if(points.contains(i))continue;val q=center(i);if(kotlin.math.hypot((x-q.first).toDouble(),(y-q.second).toDouble())<dp(27)){points.add(i);return}}}
  fun clearPattern(){points.clear();currentX=0f;currentY=0f;invalidate()}
 }

 private fun fields(v:View):List<View>{val a=mutableListOf<View>();if(v is EditText&&v.tag is String)a.add(v);if(v is android.view.ViewGroup)for(i in 0 until v.childCount)a.addAll(fields(v.getChildAt(i)));return a}
 private fun checks(v:View):List<CheckBox>{val a=mutableListOf<CheckBox>();if(v is CheckBox)a.add(v);if(v is android.view.ViewGroup)for(i in 0 until v.childCount)a.addAll(checks(v.getChildAt(i)));return a}
 private fun nextClock(t:String):Long{val p=t.split(":");val c=Calendar.getInstance();c.set(Calendar.HOUR_OF_DAY,p[0].toInt());c.set(Calendar.MINUTE,p[1].toInt());c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);if(c.timeInMillis<=System.currentTimeMillis())c.add(Calendar.DAY_OF_YEAR,1);return c.timeInMillis}
 private fun schedule(id:Int,at:Long,kind:String){val am=getSystemService(ALARM_SERVICE) as AlarmManager;if(android.os.Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms()){status.text="مجوز هشدار دقیق را فعال کن.";return};val i=Intent(this,SmsAlarmReceiver::class.java).putExtra("kind",kind);val pi=PendingIntent.getBroadcast(this,id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)}
 private fun section(t:String,s:String)=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(4),dp(12),dp(4),dp(13));addView(txt(t,gold,20,true));addView(txt(s,muted,11))}
 private fun card()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(17),dp(16),dp(17),dp(16));background=GradientDrawable(GradientDrawable.Orientation.TL_BR,intArrayOf(Color.rgb(34,24,43),Color.rgb(15,13,20))).apply{cornerRadius=dp(20).toFloat();setStroke(dp(1),Color.rgb(92,61,111))};layoutDirection=View.LAYOUT_DIRECTION_RTL;elevation=dp(1).toFloat()}
 private fun txt(t:String,c:Int,z:Int,b:Boolean=false)=TextView(this).apply{text=t;textSize=z.toFloat();setTextColor(c);if(b)typeface=Typeface.DEFAULT_BOLD;setPadding(0,dp(3),0,dp(3))}
 private fun note(t:String)=txt(t,muted,13)
 private fun caption(t:String)=txt(t,gold,13,true)
 private fun field(h:String)=EditText(this).apply{hint=h;textSize=14f;setTextColor(white);setHintTextColor(muted);setPadding(dp(11),dp(9),dp(11),dp(9));background=round(inner,10,Color.rgb(77,66,95));layoutDirection=View.LAYOUT_DIRECTION_RTL;isSingleLine=true}
 private fun btn(t:String,c:Int,primary:Boolean,action:()->Unit)=Button(this).apply{text=t;isAllCaps=false;textSize=13f;typeface=Typeface.DEFAULT_BOLD;minHeight=0;minWidth=0;stateListAnimator=null; elevation=0f;setPadding(dp(13),dp(9),dp(13),dp(9));setTextColor(if(primary)bg else white);background=round(c,13);setOnClickListener{action()}}
 private fun line()=View(this).apply{setBackgroundColor(Color.rgb(65,58,76));layoutParams=LinearLayout.LayoutParams(-1,dp(1)).apply{topMargin=dp(4);bottomMargin=dp(4)}}
 private fun round(c:Int,r:Int,s:Int?=null)=GradientDrawable().apply{setColor(c);cornerRadius=dp(r).toFloat();if(s!=null)setStroke(dp(1),s)}
 private fun lp(top:Int=0,bottom:Int=0)=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(top);bottomMargin=dp(bottom)}
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}