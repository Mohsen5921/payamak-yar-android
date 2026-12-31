package ir.payamakyar.app
import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.LocationManager
import android.os.Bundle
import android.telephony.SmsManager
import android.view.View
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.*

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
  val ask=arrayOf(Manifest.permission.SEND_SMS,Manifest.permission.ACCESS_FINE_LOCATION).filter{ContextCompat.checkSelfPermission(this,it)!=PackageManager.PERMISSION_GRANTED}
  if(ask.isNotEmpty())ActivityCompat.requestPermissions(this,ask.toTypedArray(),11)
 }
 private fun show(p:String){page=p;body.removeAllViews();when(p){"home"->home();"settings"->settings();else->reports()}}
 private fun home(){
  body.addView(section("کنترل روشنایی","انتخاب حالت عملکرد"))
  val modes=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;background=round(panel,13,purple);setPadding(dp(4),dp(4),dp(4),dp(4))}
  modes.addView(mode("اتوماتیک",true),LinearLayout.LayoutParams(0,dp(44),1f))
  modes.addView(mode("دستی",false),LinearLayout.LayoutParams(0,dp(44),1f))
  body.addView(modes,lp(bottom=12))
  val c=card()
  if(automatic){c.addView(txt("برنامه خودکار",gold,18,true));c.addView(note("هر چهار رله هنگام غروب آفتاب منطقه روشن و در ساعت خاموشی تنظیم‌شده خاموش می‌شوند."));c.addView(note("شماره ماژول، موقعیت و فرمان‌ها را از بخش تنظیمات ذخیره کن."))}
  else{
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
 private fun mode(t:String,a:Boolean)=btn(t,if(automatic==a)gold else inner,automatic==a){automatic=a;prefs.edit().putBoolean("automatic",a).apply();show("home")}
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
  if(automatic){schedule(1,Sunset.next(lat!!,lon!!),"sunset");schedule(2,nextClock(time),"custom")}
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
  if(ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){ActivityCompat.requestPermissions(this,arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),10);return}
  val lm=getSystemService(LOCATION_SERVICE) as LocationManager
  val loc=try{lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)?:lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)}catch(_:SecurityException){null}
  if(loc==null){status.text="موقعیت پیدا نشد؛ مکان‌یابی گوشی را روشن کن.";return}
  coords.setText(String.format(Locale.US,"%.6f,%.6f",loc.latitude,loc.longitude));city.text="موقعیت دریافت شد؛ ذخیره تنظیمات را بزن."
 }
 private fun fields(v:View):List<View>{val a=mutableListOf<View>();if(v is EditText&&v.tag is String)a.add(v);if(v is android.view.ViewGroup)for(i in 0 until v.childCount)a.addAll(fields(v.getChildAt(i)));return a}
 private fun nextClock(t:String):Long{val p=t.split(":");val c=Calendar.getInstance();c.set(Calendar.HOUR_OF_DAY,p[0].toInt());c.set(Calendar.MINUTE,p[1].toInt());c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);if(c.timeInMillis<=System.currentTimeMillis())c.add(Calendar.DAY_OF_YEAR,1);return c.timeInMillis}
 private fun schedule(id:Int,at:Long,kind:String){val am=getSystemService(ALARM_SERVICE) as AlarmManager;if(android.os.Build.VERSION.SDK_INT>=31&&!am.canScheduleExactAlarms()){status.text="مجوز هشدار دقیق را فعال کن.";return};val i=Intent(this,SmsAlarmReceiver::class.java).putExtra("kind",kind);val pi=PendingIntent.getBroadcast(this,id,i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE);am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)}
 private fun section(t:String,s:String)=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(3),dp(8),dp(3),dp(12));addView(txt(t,gold,21,true));addView(txt(s,muted,12))}
 private fun card()=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(dp(15),dp(14),dp(15),dp(14));background=round(panel,17,Color.rgb(67,57,84));layoutDirection=View.LAYOUT_DIRECTION_RTL}
 private fun txt(t:String,c:Int,z:Int,b:Boolean=false)=TextView(this).apply{text=t;textSize=z.toFloat();setTextColor(c);if(b)typeface=Typeface.DEFAULT_BOLD;setPadding(0,dp(3),0,dp(3))}
 private fun note(t:String)=txt(t,muted,13f)
 private fun caption(t:String)=txt(t,gold,13f,true)
 private fun field(h:String)=EditText(this).apply{hint=h;textSize=14f;setTextColor(white);setHintTextColor(muted);setPadding(dp(11),dp(9),dp(11),dp(9));background=round(inner,10,Color.rgb(77,66,95));layoutDirection=View.LAYOUT_DIRECTION_RTL;isSingleLine=true}
 private fun btn(t:String,c:Int,primary:Boolean,action:()->Unit)=Button(this).apply{text=t;isAllCaps=false;textSize=13f;setTextColor(if(primary)bg else white);background=round(c,10);setOnClickListener{action()}}
 private fun line()=View(this).apply{setBackgroundColor(Color.rgb(65,58,76));layoutParams=LinearLayout.LayoutParams(-1,dp(1)).apply{topMargin=dp(4);bottomMargin=dp(4)}}
 private fun round(c:Int,r:Int,s:Int?=null)=GradientDrawable().apply{setColor(c);cornerRadius=dp(r).toFloat();if(s!=null)setStroke(dp(1),s)}
 private fun lp(top:Int=0,bottom:Int=0)=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(top);bottomMargin=dp(bottom)}
 private fun dp(v:Int)=(v*resources.displayMetrics.density).toInt()
}