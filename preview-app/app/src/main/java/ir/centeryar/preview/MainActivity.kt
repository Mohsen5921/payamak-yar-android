package ir.centeryar.preview

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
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
import androidx.compose.ui.graphics.drawscope.Stroke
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
    var lightOn by remember { mutableStateOf(true) }
    var notices by remember { mutableIntStateOf(2) }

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

        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
        ) {
            HeroBuilding()
            Spacer(Modifier.height(12.dp))

            val shortcuts = listOf(
                Triple(Icons.Filled.SettingsRemote, "فید ریموت", true),
                Triple(Icons.Filled.GridView, "کنترل رله‌ها", false),
                Triple(Icons.Filled.Lightbulb, "روشنایی", false),
                Triple(Icons.Filled.ToggleOn, "کلید هوشمند", false),
                Triple(Icons.Filled.Power, "پریز هوشمند", false),
                Triple(Icons.Filled.CalendarMonth, "زمان‌بندی", false)
            )
            shortcuts.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { item ->
                        ShortcutCard(item.first, item.second, item.third, Modifier.weight(1f)) {
                            selected = item.second
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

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
                    .border(1.dp, Color(0xFF53305D), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Lightbulb, null, tint = Purple, modifier = Modifier.size(33.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("روشنایی سالن", color = White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(if (lightOn) "همین الان" else "خاموش", color = Muted, fontSize = 11.sp)
                }
                Switch(
                    checked = lightOn,
                    onCheckedChange = { lightOn = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = White,
                        checkedTrackColor = Color(0xFF39C747),
                        uncheckedThumbColor = White,
                        uncheckedTrackColor = Color(0xFF55505A)
                    )
                )
            }
            Spacer(Modifier.height(12.dp))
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
                        .clickable { selected = label }.padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(glyph, null, tint = if (active) Gold else Muted, modifier = Modifier.size(23.dp))
                    Text(label, color = if (active) Gold else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HeroBuilding() {
    Box(
        Modifier.fillMaxWidth().height(238.dp).clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF100C1B), Color(0xFF382044), Color(0xFF100B13))))
            .border(1.dp, Color(0xFF79508C), RoundedCornerShape(24.dp))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // Twilight sky and subtle stars.
            val stars = listOf(
                Offset(.10f * size.width, .16f * size.height), Offset(.22f * size.width, .25f * size.height),
                Offset(.76f * size.width, .12f * size.height), Offset(.88f * size.width, .23f * size.height),
                Offset(.63f * size.width, .30f * size.height), Offset(.36f * size.width, .10f * size.height)
            )
            stars.forEach { drawCircle(Gold.copy(alpha = .65f), radius = 1.8.dp.toPx(), center = it) }
            // Distant tree silhouettes.
            val tree = Color(0xFF0A0A10)
            for (i in 0..7) {
                val x = i * size.width / 7f
                val h = size.height * (.20f + (i % 3) * .035f)
                drawLine(tree, Offset(x, size.height), Offset(x, size.height - h), 5.dp.toPx())
                drawLine(tree, Offset(x, size.height - h * .65f), Offset(x - 19.dp.toPx(), size.height - h * .9f), 4.dp.toPx())
                drawLine(tree, Offset(x, size.height - h * .65f), Offset(x + 18.dp.toPx(), size.height - h), 4.dp.toPx())
            }
            // Modern two-storey house silhouette.
            val left = size.width * .20f
            val right = size.width * .82f
            val top = size.height * .43f
            val base = size.height * .91f
            val house = Path().apply {
                moveTo(left, base); lineTo(left, top + 20.dp.toPx())
                lineTo(size.width * .49f, top - 35.dp.toPx())
                lineTo(right, top + 20.dp.toPx()); lineTo(right, base); close()
            }
            drawPath(house, Color(0xFF17131A))
            drawPath(house, Gold.copy(alpha = .8f), style = Stroke(2.dp.toPx()))
            drawRect(Color(0xFF5C3C31), Offset(left + 12.dp.toPx(), top + 22.dp.toPx()), Size(right - left - 24.dp.toPx(), base - top - 22.dp.toPx()))
            for (row in 0..1) for (col in 0..3) {
                val wx = left + 24.dp.toPx() + col * (right - left - 54.dp.toPx()) / 4f
                val wy = top + 34.dp.toPx() + row * 52.dp.toPx()
                drawRect(Color(0xFFFFC96B).copy(alpha = .85f), Offset(wx, wy), Size(25.dp.toPx(), 38.dp.toPx()))
                drawRect(Color(0xFF241622), Offset(wx + 3.dp.toPx(), wy + 3.dp.toPx()), Size(19.dp.toPx(), 32.dp.toPx()))
            }
            drawLine(Gold.copy(alpha = .8f), Offset(left - 8.dp.toPx(), base), Offset(right + 8.dp.toPx(), base), 2.dp.toPx())
        }
        Column(
            Modifier.align(Alignment.TopCenter).padding(top = 15.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("✦", color = Gold, fontSize = 28.sp)
            Text("خانه هوشمند شما", color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Row(
            Modifier.align(Alignment.BottomStart).padding(10.dp)
                .clip(RoundedCornerShape(17.dp))
                .background(Color(0xE91A1420))
                .border(1.dp, Gold.copy(alpha = .75f), RoundedCornerShape(17.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Shield, null, tint = Color(0xFF54E45D), modifier = Modifier.size(35.dp))
            Spacer(Modifier.width(7.dp))
            Text("خانه شما\nدر امنیت است", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp)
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
