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
 private val bg=Color.rgb(15,14,22)
 private val panel=Color.rgb(30,27,41)
 private val inner=Color.rgb(42,36,54)
 private val gold=Color.rgb(222,183,91)
 private val purple=Color.rgb(133,91,190)
 private val white=Color.rgb(245,242,250)
 private val muted=Color.rgb(170,162,184)

 override fun onResume(){super.onResume();if(::status.isInitialized&&android.os.Build.VERSION.SDK_INT>=31){val am=getSystemService(ALARM_SERVICE) as AlarmManager;if(am.canScheduleExactAlarms()&&prefs.getBoolean("pendingCustomSave",false)){prefs.edit().putBoolean("pendingCustomSave",false).apply();status.text="مجوز هشدار دقیق فعال شد؛ دوباره ذخیره برنامه‌ها را بزن."}}}
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  automatic=prefs.getBoolean("automatic",true)
  window.statusBarColor=bg;window.navigationBarColor=bg
  val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(15),dp(12),dp(15),dp(8));setBackgroundColor(bg);layoutDirection=View.LAYOUT_DIRECTION_RTL}
  val head=card()
  head.addView(txt("پیامک‌یار",gold,25,true));head.addView(txt("کنترل هوشمند روشنایی ساختمان",muted,13))
  root.addView(head,lp(bottom=10))
  body=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;layoutDirection=View.LAYOUT_DIRECTION_RTL}
  root.addView(ScrollView(this).apply{isFillViewport=true;addView(body)},LinearLayout.LayoutParams(-1,0,1f))
  status=txt("آماده به کار",gold,12).apply{gravity=android.view.Gravity.CENTER}
  root.addView(status,lp(top=5,bottom=5))
  val nav=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;background=round(panel,14);setPadding(dp(3),dp(3),dp(3),dp(3))}
  nav.addView(nav("خانه","home"),LinearLayout.LayoutParams(0,dp(44),1f))
  nav.addView(nav("تنظیمات","settings"),LinearLayout.LayoutParams(0,dp(44),1f))
  nav.addView(nav("گزارش‌ها","reports"),LinearLayout.LayoutParams(0,dp(44),1f))
  root.addView(nav);setContentView(root);show("home")
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.SEND_SMS)!=PackageManager.PERMISSION_GRANTED)
   ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.SEND_SMS),11)
  if((prefs.getString("coords","")?: "").isBlank()&&!prefs.getBoolean("locationIntroShown",false)){
   prefs.edit().putBoolean("locationIntroShown",true).apply()
   android.os.Handler(Looper.getMainLooper()).postDelayed({
    if(!isFinishing)AlertDialog.Builder(this).setTitle("انتخاب موقعیت مکانی")
     .setMessage("برای نمایش اوقات شرعی شهر خودت، موقعیت فعلی را مشخص کن.")
     .setPositiveButton("تشخیص موقعیت من"){_,_->gps()}
     .setNegativeButton("بعداً",null).show()
   },500)
  }
 }
 private fun show(p:String){page=p;body.removeAllViews();when(p){"home"->home();"settings"->settings();else->reports()}}
 private fun home(){
  homeLocationCard()
  solarCard()
  body.addView(section("کنترل روشنایی","انتخاب حالت عملکرد"))
  val modes=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;background=round(panel,13,purple);setPadding(dp(4),dp(4),dp(4),dp(4))}
  modes.addView(mode("اتوماتیک",true),LinearLayout.LayoutParams(0,dp(44),1f))
  modes.addView(mode("دستی",false),LinearLayout.LayoutParams(0,dp(44),1f))
  modes.addView(customMode(),LinearLayout.LayoutParams(0,dp(44),1f))
  body.addView(modes,lp(bottom=8))
  val controlMode=prefs.getString("controlMode",if(automatic)"auto" else "manual")?:"auto"
  if(controlMode=="auto") homeScheduleCard()
  if(controlMode=="scheduled") customScheduleCard()
  val c=card()
  if(controlMode=="auto"){c.addView(txt("برنامه خودکار",gold,18,true));c.addView(note("زمان‌بندی پس از ذخیره، هر روز برای چهار رله اجرا می‌شود."));c.addView(note("شماره ماژول و فرمان‌های پیامکی را یک‌بار از تنظیمات وارد کن."))}
  else if(controlMode=="manual"){
   c.addView(txt("کنترل دستی رله‌ها",gold,18,true));c.addView(note("هر رله را جداگانه روشن یا خاموش کن."))
   for(n in 1..4){
    val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=android.view.Gravity.CENTER_VERTICAL}
    row.addView(txt("رله $n",white,16,true),LinearLayout.LayoutParams(0,-2,1f))
    row.addView(btn("روشن",gold,true){sendRelay(n,true)},LinearLayout.LayoutParams(dp(78),dp(42)))
    row.addView(btn("خاموش",purple,false){sendRelay(n,false)},LinearLayout.LayoutParams(dp(78),dp(42)).apply{marginStart=dp(6)})
    c.addView(row);if(n<4)c.addView(line())
   }
  }
  body.addView(c);body.addView(btn("رفتن به تنظیمات",purple,false){show("settings")},lp(top=12))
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
  val c=card();c.addView(txt("اوقات شرعی",gold,17,true));c.addView(txt(place,white,15,true))
  if(lat!=null&&lon!=null)c.addView(txt(String.format(Locale.US,"%.4f, %.4f",lat,lon),muted,11))
  val date=try{android.icu.text.SimpleDateFormat("EEEE، d MMMM yyyy",android.icu.util.ULocale("fa_IR@calendar=persian")).format(Date())}catch(_:Exception){java.text.SimpleDateFormat("yyyy/MM/dd",Locale.getDefault()).format(Date())}
  c.addView(txt(date,muted,12))
  if(lat==null||lon==null){c.addView(note("برای نمایش اوقات شرعی شهر خودت، موقعیت را انتخاب کن."));c.addView(btn("انتخاب موقعیت",purple,false){gps()},lp(top=8))}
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

 private fun settings(){
  body.addView(section("تنظیمات","شماره ماژول، موقعیت و فرمان‌ها"))
  val m=card();m.addView(txt("ماژول و زمان خاموشی",gold,17,true))
  m.addView(caption("شماره سیم‌کارت ماژول"));phone=field("شماره سیم‌کارت");phone.setText(prefs.getString("phone",""));m.addView(phone)
  m.addView(caption("ساعت خاموشی خودکار"));clock=field("مثلاً 23:00");clock.setText(prefs.getString("clock","21:00"));m.addView(clock)
  body.addView(m,lp(bottom=10))
  val l=card();l.addView(txt("موقعیت مکانی",gold,17,true))
  city=txt(prefs.getString("city","مختصات منطقه را وارد کن")?: "",muted,13);l.addView(city)
  coords=field("عرض،طول؛ مثال 35.70,51.40");coords.setText(prefs.getString("coords",""));l.addView(coords)
  l.addView(btn("تشخیص موقعیت با GPS گوشی",purple,false){gps()},lp(top=7))
  body.addView(l,lp(bottom=10))
  val cmds=card();cmds.addView(txt("فرمان‌های پیامکی چهار رله",gold,17,true));cmds.addView(note("فرمان‌ها باید مطابق دفترچه ماژول واقعی باشند."))
  for(n in 1..4){
   cmds.addView(caption("رله $n — فرمان روشن"));val on=field("متن پیامک روشن کردن رله $n");on.tag="on$n";on.setText(prefs.getString("cmd_on$n",""));cmds.addView(on)
   cmds.addView(caption("رله $n — فرمان خاموش"));val off=field("متن پیامک خاموش کردن رله $n");off.tag="off$n";off.setText(prefs.getString("cmd_off$n",""));cmds.addView(off)
   if(n<4)cmds.addView(line())
  }
  body.addView(cmds,lp(bottom=10));body.addView(btn("ذخیره تنظیمات",gold,true){save()})
 }
 private fun reports(){
  body.addView(section("گزارش‌ها","سوابق فرمان‌ها و ذخیره تنظیمات"))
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
  for(i in 1..4)for(id in listOf(100+i,200+i)){
   val pi=PendingIntent.getBroadcast(this,id,Intent(this,SmsAlarmReceiver::class.java),PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
   if(pi!=null)am.cancel(pi)
  }
 }
 private fun customScheduleCard(){
  val c=card();c.addView(txt("زمان‌بندی دلخواه",gold,18,true))
  c.addView(note("تا چهار برنامه روزانه روشن و خاموش؛ هر برنامه را جداگانه فعال کن."))
  for(i in 1..4){
   c.addView(line())
   val enabled=CheckBox(this).apply{text="فعال‌سازی برنامه "+i;setTextColor(white);isChecked=prefs.getBoolean("slot_"+i+"_enabled",false);tag="slot_enabled_"+i;setOnCheckedChangeListener{_,checked->prefs.edit().putBoolean("slot_"+i+"_enabled",checked).apply()}}
   c.addView(enabled)
   val on=prefs.getString("slot_"+i+"_on","18:00")?:"18:00"
   val off=prefs.getString("slot_"+i+"_off","23:00")?:"23:00"
   c.addView(btn("روشن شدن: "+on,inner,false){pickSlotTime(i,true)},lp(top=3,bottom=4))
   c.addView(btn("خاموش شدن: "+off,inner,false){pickSlotTime(i,false)},lp(bottom=5))
  }
  c.addView(btn("ذخیره برنامه‌ها",gold,true){saveCustomSchedules(c)},lp(top=10))
  body.addView(c,lp(bottom=12))
 }
 private fun pickSlotTime(i:Int,on:Boolean){
  val key="slot_"+i+"_"+(if(on)"on" else "off");val value=prefs.getString(key,if(on)"18:00" else "23:00")?:"18:00"
  val p=value.split(":");val h=p.getOrNull(0)?.toIntOrNull()?:18;val m=p.getOrNull(1)?.toIntOrNull()?:0
  TimePickerDialog(this,{_,hour,minute->prefs.edit().putString(key,String.format(Locale.US,"%02d:%02d",hour,minute)).apply();show("home")},h,m,true).show()
 }
 private fun saveCustomSchedules(card:LinearLayout){
  val enabled=mutableListOf<Int>()
  for(i in 1..4){
   val check=checks(card).firstOrNull{it.tag=="slot_enabled_"+i}
   val active=check?.isChecked==true
   val on=prefs.getString("slot_"+i+"_on","18:00")?:"18:00";val off=prefs.getString("slot_"+i+"_off","23:00")?:"23:00"
   if(active){if(!on.matches(Regex("[0-2][0-9]:[0-5][0-9]"))||on.substring(0,2).toInt()>23||!off.matches(Regex("[0-2][0-9]:[0-5][0-9]"))||off.substring(0,2).toInt()>23){status.text="ساعت برنامه "+i+" معتبر نیست.";return};enabled.add(i)}
   prefs.edit().putBoolean("slot_"+i+"_enabled",active).apply()
  }
  if(enabled.isEmpty()){status.text="حداقل یک برنامه را فعال کن.";return}
  if((prefs.getString("phone","")?:"").isBlank()){status.text="ابتدا شماره ماژول را در تنظیمات وارد کن.";show("settings");return}
  if((1..4).none{!(prefs.getString("cmd_on"+it,"")?:"").isBlank()&&!(prefs.getString("cmd_off"+it,"")?:"").isBlank()}){status.text="فرمان‌های روشن و خاموش را در تنظیمات وارد کن.";show("settings");return}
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
 private fun nav(t:String,p:String)=Button(this).apply{text=t;isAllCaps=false;textSize=12f;setTextColor(if(page==p)gold else muted);background=round(if(page==p)inner else panel,10);setOnClickListener{show(p)}}
 private fun save(){
  val number=phone.text.toString().trim();val time=clock.text.toString().trim();val xy=coords.text.toString().split(",")
  val lat=xy.getOrNull(0)?.trim()?.toDoubleOrNull();val lon=xy.getOrNull(1)?.trim()?.toDoubleOrNull()
  if(number.isBlank()){status.text="شماره سیم‌کارت ماژول را وارد کن.";return}
  if(!time.matches(Regex("[0-2][0-9]:[0-5][0-9]"))||time.substring(0,2).toInt()>23){status.text="زمان را مثل 23:30 وارد کن.";return}
  if(automatic&&(lat==null||lon==null||lat !in -90.0..90.0||lon !in -180.0..180.0)){status.text="مختصات معتبر منطقه را وارد کن.";return}
  val e=prefs.edit().putString("phone",number).putString("clock",time).putString("coords",coords.text.toString().trim()).putBoolean("automatic",automatic)
  fields(body).forEach{v->val k=v.tag as? String?:return@forEach;e.putString("cmd_$k",(v as EditText).text.toString().trim())}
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
  override fun onDraw(canvas:Canvas){super.onDraw(canvas);val left=dp(16).toFloat();val right=width-dp(16).toFloat();val y=dp(25).toFloat()
   p.color=inner;p.strokeWidth=dp(7).toFloat();p.strokeCap=Paint.Cap.ROUND;canvas.drawLine(left,y,right,y,p)
   p.color=gold;canvas.drawLine(left,y,right,y,p);val now=System.currentTimeMillis()
   val fraction=((now-rise).toFloat()/(set-rise).toFloat()).coerceIn(0f,1f);p.color=purple;canvas.drawCircle(left+(right-left)*fraction,y,dp(8).toFloat(),p)
   p.color=muted;p.textSize=dp(10).toFloat();canvas.drawText("طلوع",left,dp(53).toFloat(),p);canvas.drawText("غروب",right-p.measureText("غروب"),dp(53).toFloat(),p)
   val current=java.text.SimpleDateFormat("HH:mm",Locale.getDefault()).format(Date());val x=(left+(right-left)*fraction).coerceIn(left,right-p.measureText(current));p.color=white;canvas.drawText(current,x,dp(12).toFloat(),p)
  }
 }

 private fun fields(v:View):List<View>{val a=mutableListOf<View>();if(v is EditText&&v.tag is String)a.add(v);if(v is android.view.ViewGroup)for(i in 0 until v.childCount)a.addAll(fields(v.getChildAt(i)));return a}
 private fun checks(v:View):List<CheckBox>{val a=mutableListOf<CheckBox>();if(v is CheckBox)a.add(v);if(v is android.view.ViewGroup)for(i in 0 until v.childCount)a.addAll(checks(v.getChildAt(i)));return a}
 private fun nextClock(t:String):Long{val p=t.split(":");val c=Calendar.getInstance();c.set(Calendar.HOUR_OF_DAY,p[0].toInt());c.set(Calendar.MINUTE,p[1].toInt());c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);if(c.timeInMillis<=System.currentTimeMillis())c.add(Calendar.DAY_OF_YEAR,1);return c.timeInMillis}
 private fun schedule(id:Int,at:Long,kind:String){val am=getSystemService(ALARM_SERVICE) as AlarmManager;if(android.os.Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms()){status.text="مجوز هشدار دقیق را فعال کن.";return};val i=Intent(this,SmsAlarmReceiver::class.java).putExtra("kind",kind);val pi=PendingIntent.getBroadcast(this,id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)}
 private fun section(t:String,s:String)=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(3),dp(8),dp(3),dp(12));addView(txt(t,gold,21,true));addView(txt(s,muted,12))}
 private fun card()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(15),dp(14),dp(15),dp(14));background=round(panel,17,Color.rgb(67,57,84));layoutDirection=View.LAYOUT_DIRECTION_RTL}
 private fun txt(t:String,c:Int,z:Int,b:Boolean=false)=TextView(this).apply{text=t;textSize=z.toFloat();setTextColor(c);if(b)typeface=Typeface.DEFAULT_BOLD;setPadding(0,dp(3),0,dp(3))}
 private fun note(t:String)=txt(t,muted,13)
 private fun caption(t:String)=txt(t,gold,13,true)
 private fun field(h:String)=EditText(this).apply{hint=h;textSize=14f;setTextColor(white);setHintTextColor(muted);setPadding(dp(11),dp(9),dp(11),dp(9));background=round(inner,10,Color.rgb(77,66,95));layoutDirection=View.LAYOUT_DIRECTION_RTL;isSingleLine=true}
 private fun btn(t:String,c:Int,primary:Boolean,action:()->Unit)=Button(this).apply{text=t;isAllCaps=false;textSize=13f;setTextColor(if(primary)bg else white);background=round(c,10);setOnClickListener{action()}}
 private fun line()=View(this).apply{setBackgroundColor(Color.rgb(65,58,76));layoutParams=LinearLayout.LayoutParams(-1,dp(1)).apply{topMargin=dp(4);bottomMargin=dp(4)}}
 private fun round(c:Int,r:Int,s:Int?=null)=GradientDrawable().apply{setColor(c);cornerRadius=dp(r).toFloat();if(s!=null)setStroke(dp(1),s)}
 private fun lp(top:Int=0,bottom:Int=0)=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(top);bottomMargin=dp(bottom)}
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}