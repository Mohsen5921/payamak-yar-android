package ir.centeryar.preview

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
private val Muted = Color(0xFFB7AEBB)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 6, 9)
        window.navigationBarColor = android.graphics.Color.rgb(8, 6, 9)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                CenterYarHome()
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
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { selected = "تنظیمات" }) {
                Icon(Icons.Outlined.Settings, "تنظیمات", tint = Gold, modifier = Modifier.size(27.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("سنتر یار", color = Gold, fontSize = 27.sp, fontWeight = FontWeight.ExtraBold)
                    Text("⌂💡", color = Gold, fontSize = 25.sp)
                }
                Text("همیشه همراه خانه هوشمند شما", color = Gold, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
            Box {
                IconButton(onClick = { notices = (notices + 1) % 4 }) {
                    Icon(Icons.Outlined.NotificationsNone, "اعلان‌ها", tint = Gold, modifier = Modifier.size(28.dp))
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
            // Hero scene, styled as a night smart-home facade.
            Box(
                Modifier.fillMaxWidth().height(238.dp).clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF171329), Color(0xFF4A2851), Color(0xFF100D14))))
            ) {
                Column(
                    Modifier.align(Alignment.Center).padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("✦", color = Gold, fontSize = 29.sp)
                    Text("⌂", color = Gold, fontSize = 94.sp, lineHeight = 96.sp, fontWeight = FontWeight.Light)
                    Text("خانه هوشمند شما", color = White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    Modifier.align(Alignment.BottomStart).padding(10.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Color(0xE91A1420))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🛡️", fontSize = 32.sp)
                    Spacer(Modifier.width(7.dp))
                    Text("خانه شما\nدر امنیت است", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, lineHeight = 19.sp)
                }
            }
            Spacer(Modifier.height(10.dp))

            val shortcuts = listOf(
                Triple("♧", "ریموت", true),
                Triple("▤", "کنترل رله‌ها", false),
                Triple("💡", "روشنایی", false),
                Triple("▥", "کلید هوشمند", false),
                Triple("◉", "پریز هوشمند", false),
                Triple("▦", "زمان‌بندی", false)
            )
            shortcuts.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    pair.forEach { item ->
                        ShortcutCard(item.first, item.second, item.third, Modifier.weight(1f)) {
                            selected = item.second
                        }
                    }
                }
                Spacer(Modifier.height(9.dp))
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("〰", color = Purple, fontSize = 24.sp, modifier = Modifier.weight(1f))
                Text("وضعیت آخرین دستگاه‌ها", color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("  ➜", color = Purple, fontSize = 18.sp)
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF29152F), Color(0xFF171219))))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("💡", fontSize = 32.sp)
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text("روشنایی سالن", color = White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(if (lightOn) "همین الان" else "خاموش", color = Muted, fontSize = 10.sp)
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
            Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 7.dp)
                .clip(RoundedCornerShape(19.dp))
                .background(Color(0xFF100D14)).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            listOf("خانه" to "⌂", "تجهیزات" to "▦", "سناریوها" to "★", "حساب" to "♙").forEach { (label, glyph) ->
                val active = selected == label
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .background(if (active) Brush.verticalGradient(listOf(Color(0xFF7020A2), Color(0xFF321044))) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
                        .clickable { selected = label }.padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(glyph, color = if (active) Gold else Muted, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(label, color = if (active) Gold else Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ShortcutCard(icon: String, title: String, isPurple: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier.height(103.dp).clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF2A192E), Color(0xFF151016))))
            .clickable(onClick = onClick).padding(vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(icon, color = if (isPurple) Purple else Gold, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        Text(title, color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    }
}
