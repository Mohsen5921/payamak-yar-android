package ir.payamakyar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF080609)
private val Gold = Color(0xFFFFC94A)
private val Purple = Color(0xFFB51BFF)
private val White = Color(0xFFFFF8FF)
private val Muted = Color(0xFFB9ADBD)
private val CardTop = Color(0xFF2A1931)
private val CardBottom = Color(0xFF151016)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 6, 9)
        window.navigationBarColor = android.graphics.Color.rgb(8, 6, 9)
        setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    CenterYarHome()
                }
            }
        }
    }
}

@Composable
private fun CenterYarHome() {
    var selected by remember { mutableStateOf("خانه") }
    var notices by remember { mutableIntStateOf(2) }
    var showLatestDeviceSettings by remember { mutableStateOf(false) }
    var showEquipmentControl by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Night)) {
        // Header: notification at the right, logo centered, settings at the left.
        Row(
            Modifier.fillMaxWidth().padding(start = 15.dp, end = 15.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { selected = "تنظیمات" }) {
                Icon(Icons.Filled.Settings, "تنظیمات", tint = Gold, modifier = Modifier.size(29.dp))
            }
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Home, null, tint = Gold, modifier = Modifier.size(29.dp))
                    Icon(Icons.Filled.Lightbulb, null, tint = Gold, modifier = Modifier.size(28.dp))
                    Text("سنتر یار", color = Gold, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                }
                Text("همیشه همراه خانه هوشمند شما", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            Box {
                IconButton(onClick = { notices = (notices + 1) % 4 }) {
                    Icon(Icons.Filled.Notifications, "اعلان‌ها", tint = Gold, modifier = Modifier.size(28.dp))
                }
                if (notices > 0) {
                    Box(
                        Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 1.dp)
                            .size(17.dp).clip(CircleShape).background(Color(0xFFE52D4B)),
                        contentAlignment = Alignment.Center
                    ) { Text("$notices", color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }

        if (showEquipmentControl || selected == "تجهیزات") {
            EquipmentControlScreen(onBack = {
                showEquipmentControl = false
                selected = "خانه"
            })
        } else if (selected != "خانه") {
            NavigationSectionScreen(title = selected, onBack = { selected = "خانه" })
        } else {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp)
            ) {
                HeroBuilding()
                Spacer(Modifier.height(12.dp))

                // Exactly three home controls.
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ShortcutCard(Icons.Filled.SettingsRemote, "کنترل ریموت", true, Modifier.weight(1f)) { selected = "کنترل ریموت" }
                    ShortcutCard(Icons.Filled.ToggleOn, "کنترل تجهیزات", false, Modifier.weight(1f)) { showEquipmentControl = true }
                }
                Spacer(Modifier.height(10.dp))
                ShortcutCard(Icons.Filled.Power, "پریزها", false, Modifier.fillMaxWidth()) { selected = "پریزها" }
                Spacer(Modifier.height(12.dp))

                Row(
                    Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("وضعیت آخرین دستگاه‌ها", color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("〰", color = Purple, fontSize = 25.sp)
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF29152F), Color(0xFF171219))))
                        .border(1.dp, Color(0xFF79508C), RoundedCornerShape(18.dp))
                        .clickable { showLatestDeviceSettings = true }
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Lightbulb, null, tint = Purple, modifier = Modifier.size(33.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("روشنایی سالن", color = White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("حالت کنترل: خودکار", color = Gold, fontSize = 11.sp)
                    }
                    Text("تنظیمات  ›", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        if (showLatestDeviceSettings) {
            AlertDialog(
                onDismissRequest = { showLatestDeviceSettings = false },
                containerColor = CardBottom,
                titleContentColor = Gold,
                textContentColor = White,
                title = { Text("تنظیمات روشنایی سالن", fontWeight = FontWeight.Bold) },
                text = { Text("وضعیت فعلی: خودکار\\nبرای تغییر حالت کنترل، از بخش تنظیمات روشنایی استفاده کنید.") },
                confirmButton = {
                    TextButton(onClick = { showLatestDeviceSettings = false }) {
                        Text("متوجه شدم", color = Gold)
                    }
                }
            )
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF100D14))
                .border(1.dp, Color(0xFF51315C), RoundedCornerShape(20.dp))
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val tabs = listOf(
                Triple("خانه", Icons.Filled.Home, "خانه"),
                Triple("تجهیزات", Icons.Filled.GridView, "تجهیزات"),
                Triple("سناریوها", Icons.Filled.Star, "سناریوها"),
                Triple("حساب", Icons.Filled.Person, "حساب")
            )
            tabs.forEach { (label, glyph, _) ->
                val active = selected == label
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(15.dp))
                        .background(if (active) Brush.verticalGradient(listOf(Color(0xFF7920A9), Color(0xFF351047))) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
                        .then(if (active) Modifier.border(1.dp, Gold, RoundedCornerShape(15.dp)) else Modifier)
                        .clickable { showEquipmentControl = false; selected = label }.padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(glyph, null, tint = if (active) Gold else Muted, modifier = Modifier.size(23.dp))
                    Text(label, color = if (active) Gold else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private data class RelayUi(val id: Int, val name: String, val on: Boolean = false)
private data class ScheduleUi(val id: Int, val relay: String, val start: String, val end: String, val days: String, val enabled: Boolean = true)

@Composable
private fun ColumnScope.EquipmentControlScreen(onBack: () -> Unit) {
    var mode by remember { mutableStateOf("دستی") }
    var relays by remember { mutableStateOf((1..4).map { RelayUi(it, "رله " + it) }) }
    var autoSelected by remember { mutableStateOf(setOf(1)) }
    var autoEnabled by remember { mutableStateOf(false) }
    var condition by remember { mutableStateOf("با طلوع و غروب آفتاب") }
    var schedules by remember { mutableStateOf(listOf(ScheduleUi(1, "رله ۱", "07:00", "23:00", "همه روزها"))) }
    var relayName by remember { mutableStateOf("") }
    var editingId by remember { mutableIntStateOf(-1) }
    var showRelayDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var scheduleRelay by remember { mutableStateOf("رله ۱") }
    var scheduleStart by remember { mutableStateOf("07:00") }
    var scheduleEnd by remember { mutableStateOf("23:00") }
    var scheduleDays by remember { mutableStateOf(setOf("شنبه","یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه")) }
    var scheduleEnabled by remember { mutableStateOf(true) }
    Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.Home, "بازگشت", tint = Gold) }
            Text("کنترل تجهیزات", color = Gold, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text("دستگاه و روش کنترل آن را انتخاب کنید.", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        listOf("دستی", "اتومات", "زمان‌بندی").forEach { name ->
            val active = mode == name
            Row(Modifier.fillMaxWidth().padding(bottom = 9.dp).clip(RoundedCornerShape(18.dp))
                .background(if (active) Brush.horizontalGradient(listOf(Color(0xFF51206C), Color(0xFF211329))) else Brush.horizontalGradient(listOf(CardTop, CardBottom)))
                .border(1.dp, if (active) Gold else Color(0xFF79508C), RoundedCornerShape(18.dp))
                .clickable { mode = name }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                if (active) Text("انتخاب شده", color = Gold, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(10.dp))
        if (mode == "دستی") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("روشن و خاموش کردن رله‌ها", color = Gold, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { relayName = ""; editingId = -1; showRelayDialog = true }) { Text("+ افزودن رله", color = Gold) }
            }
            relays.forEach { relay ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(CardTop).border(1.dp, Color(0xFF79508C), RoundedCornerShape(14.dp)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(relay.name, color = White, fontWeight = FontWeight.Bold); Text(if (relay.on) "روشن" else "خاموش", color = Muted, fontSize = 11.sp) }
                    Switch(checked = relay.on, onCheckedChange = { v -> relays = relays.map { if (it.id == relay.id) it.copy(on = v) else it } })
                    TextButton(onClick = { relayName = relay.name; editingId = relay.id; showRelayDialog = true }) { Text("نام", color = Gold) }
                    IconButton(onClick = { relays = relays.filterNot { it.id == relay.id } }) { Text("×", color = Color(0xFFFF7777), fontSize = 22.sp) }
                }
            }
        } else if (mode == "اتومات") {
            Text("تنظیمات اتومات", color = Gold, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) { Text("فعال‌سازی اتومات", color = White, modifier = Modifier.weight(1f)); Switch(checked = autoEnabled, onCheckedChange = { autoEnabled = it }) }
            Text("رله‌های تحت کنترل اتومات", color = Muted, fontSize = 12.sp)
            relays.forEach { relay -> Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = relay.id in autoSelected, onCheckedChange = { v -> autoSelected = if (v) autoSelected + relay.id else autoSelected - relay.id }); Text(relay.name, color = White) } }
            Spacer(Modifier.height(8.dp)); Text("شرط اجرا", color = Gold, fontWeight = FontWeight.Bold)
            listOf("با طلوع و غروب آفتاب", "بر اساس روشنایی محیط", "بر اساس وضعیت سنسور", "طبق ساعت تعیین‌شده").forEach { c ->
                Row(Modifier.fillMaxWidth().clickable { condition = c }, verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = condition == c, onClick = { condition = c }); Text(c, color = White, fontSize = 13.sp) }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("برنامه‌های زمان‌بندی", color = Gold, fontWeight = FontWeight.Bold); Spacer(Modifier.weight(1f)); TextButton(onClick = { showScheduleDialog = true }) { Text("+ برنامه جدید", color = Gold) } }
            schedules.forEach { item ->
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(CardTop).border(1.dp, Color(0xFF79508C), RoundedCornerShape(14.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(item.relay, color = White, fontWeight = FontWeight.Bold); Text(item.start + " تا " + item.end, color = Gold); Text(item.days, color = Muted, fontSize = 11.sp) }
                    Switch(checked = item.enabled, onCheckedChange = { v -> schedules = schedules.map { if (it.id == item.id) it.copy(enabled = v) else it } })
                    IconButton(onClick = { schedules = schedules.filterNot { it.id == item.id } }) { Text("×", color = Color(0xFFFF7777), fontSize = 22.sp) }
                }
            }
        }
        Text("این نسخه آزمایشی تنظیمات را در حافظه صفحه نگه می‌دارد؛ اجرای واقعی فرمان‌ها نیازمند اتصال کنترلر است.", color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(16.dp))
    }
    if (showRelayDialog) AlertDialog(onDismissRequest = { showRelayDialog = false }, containerColor = CardBottom, title = { Text(if (editingId < 0) "افزودن رله" else "تغییر نام رله", color = Gold) },
        text = { OutlinedTextField(value = relayName, onValueChange = { relayName = it }, label = { Text("نام رله") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { if (relayName.isNotBlank()) { if (editingId < 0) relays = relays + RelayUi((relays.maxOfOrNull { it.id } ?: 0) + 1, relayName.trim()) else relays = relays.map { if (it.id == editingId) it.copy(name = relayName.trim()) else it } }; showRelayDialog = false }) { Text("ذخیره", color = Gold) } },
        dismissButton = { TextButton(onClick = { showRelayDialog = false }) { Text("انصراف", color = Muted) } })
    if (showScheduleDialog) AlertDialog(onDismissRequest = { showScheduleDialog = false }, containerColor = CardBottom, title = { Text("برنامه جدید", color = Gold) },
        text = { Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            Text("انتخاب رله", color = Gold); relays.forEach { r -> Row(verticalAlignment = Alignment.CenterVertically) { RadioButton(selected = scheduleRelay == r.name, onClick = { scheduleRelay = r.name }); Text(r.name, color = White) } }
            OutlinedTextField(value = scheduleStart, onValueChange = { scheduleStart = it }, label = { Text("ساعت روشن شدن") }, singleLine = true)
            OutlinedTextField(value = scheduleEnd, onValueChange = { scheduleEnd = it }, label = { Text("ساعت خاموش شدن") }, singleLine = true)
            Spacer(Modifier.height(6.dp)); Text("روزهای هفته", color = Gold)
            listOf("شنبه","یکشنبه","دوشنبه","سه‌شنبه","چهارشنبه","پنجشنبه","جمعه").forEach { d -> Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(checked = d in scheduleDays, onCheckedChange = { v -> scheduleDays = if (v) scheduleDays + d else scheduleDays - d }); Text(d, color = White) } }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("فعال باشد", color = White, modifier = Modifier.weight(1f)); Switch(checked = scheduleEnabled, onCheckedChange = { scheduleEnabled = it }) }
        } },
        confirmButton = { TextButton(onClick = { schedules = schedules + ScheduleUi((schedules.maxOfOrNull { it.id } ?: 0) + 1, scheduleRelay, scheduleStart, scheduleEnd, scheduleDays.joinToString("، "), scheduleEnabled); showScheduleDialog = false }) { Text("ثبت برنامه", color = Gold) } },
        dismissButton = { TextButton(onClick = { showScheduleDialog = false }) { Text("انصراف", color = Muted) } })
}
@Composable
private fun ColumnScope.NavigationSectionScreen(title: String, onBack: () -> Unit) {
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = Gold, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.Home, contentDescription = "خانه", tint = Gold)
            }
        }
        val items = when (title) {
            "سناریوها" -> listOf(
                Triple(Icons.Filled.Star, "سناریوی ورود", "اجرای تنظیمات دلخواه هنگام ورود"),
                Triple(Icons.Filled.Nightlight, "سناریوی شب", "آماده‌سازی تجهیزات برای شب"),
                Triple(Icons.Filled.Add, "ساخت سناریوی جدید", "تعریف یک سناریوی تازه")
            )
            "حساب" -> listOf(
                Triple(Icons.Filled.Person, "اطلاعات حساب", "مشاهده و ویرایش اطلاعات"),
                Triple(Icons.Filled.Notifications, "اعلان‌ها", "مدیریت پیام‌ها و اعلان‌ها")
            )
            "تنظیمات" -> listOf(
                Triple(Icons.Filled.Settings, "تنظیمات برنامه", "ظاهر و رفتار برنامه"),
                Triple(Icons.Filled.Notifications, "اعلان‌ها", "تنظیم اعلان‌های دستگاه")
            )
            "کنترل ریموت" -> listOf(
                Triple(Icons.Filled.SettingsRemote, "ریموت‌های من", "مدیریت ریموت‌های متصل"),
                Triple(Icons.Filled.Add, "افزودن ریموت", "ثبت ریموت جدید")
            )
            "پریزها" -> listOf(
                Triple(Icons.Filled.Power, "پریزهای هوشمند", "مشاهده و مدیریت پریزها"),
                Triple(Icons.Filled.Add, "افزودن پریز", "ثبت پریز جدید")
            )
            else -> listOf(Triple(Icons.Filled.GridView, title, "مدیریت $title"))
        }
        items.forEach { (glyph, name, subtitle) ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 11.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brush.horizontalGradient(listOf(CardTop, CardBottom)))
                    .border(1.dp, Color(0xFF79508C), RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(glyph, contentDescription = name, tint = Purple, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(name, color = White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(subtitle, color = Muted, fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("برای بازگشت به صفحه اصلی، آیکون خانه را بزنید.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun HeroBuilding() {
    Box(
        Modifier.fillMaxWidth().height(238.dp).clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF452052), Color(0xFF17101D), Color(0xFF09070B))))
            .border(1.dp, Color(0xFF79508C), RoundedCornerShape(24.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Apartment, null, tint = Gold, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(10.dp))
            Text("خانه هوشمند شما", color = White, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold)
            Text("کنترل روشنایی و تجهیزات ساختمان", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ShortcutCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    isPurple: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier.height(103.dp).shadow(5.dp, RoundedCornerShape(19.dp))
            .clip(RoundedCornerShape(19.dp))
            .background(Brush.verticalGradient(listOf(CardTop, CardBottom)))
            .border(1.dp, Brush.linearGradient(listOf(Color(0xFF86518F), Color(0xFF503047), Gold.copy(alpha = .65f))), RoundedCornerShape(19.dp))
            .clickable(onClick = onClick).padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, tint = if (isPurple) Purple else Gold, modifier = Modifier.size(35.dp))
        Spacer(Modifier.height(5.dp))
        Text(title, color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}
