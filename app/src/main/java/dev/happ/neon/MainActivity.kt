package dev.happ.neon

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF050706)
private val Panel = Color(0xFF101511)
private val Lime = Color(0xFFC7FF35)
private val White = Color(0xFFF1F5EC)
private val Gray = Color(0xFF899187)
private const val PREFS = "happ_neon"
private const val SUBSCRIPTION_KEY = "subscription_url"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(5, 7, 6)
        window.navigationBarColor = android.graphics.Color.rgb(5, 7, 6)
        window.decorView.systemUiVisibility = 0
        setContent { BlookApp() }
    }
}

@Composable
private fun BlookApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var subscription by remember { mutableStateOf(prefs.getString(SUBSCRIPTION_KEY, "").orEmpty()) }
    var importing by remember { mutableStateOf(subscription.isBlank()) }
    var connected by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    MaterialTheme {
        Box(Modifier.fillMaxSize().background(Bg)) {
            AnimatedContent(
                targetState = importing,
                transitionSpec = {
                    (fadeIn(tween(360)) + slideInVertically(tween(360)) { it / 14 }) togetherWith
                        (fadeOut(tween(220)) + slideOutVertically(tween(220)) { -it / 18 })
                },
                label = "blook-screen"
            ) { showImport ->
                if (showImport) {
                    ImportScreen(
                        initial = subscription,
                        error = error,
                        onSave = { value ->
                            val clean = value.trim()
                            if (!(clean.startsWith("https://") || clean.startsWith("http://"))) {
                                error = "Введите корректную ссылку http:// или https://"
                            } else if (clean.length < 12) {
                                error = "Ссылка выглядит слишком короткой"
                            } else {
                                prefs.edit().putString(SUBSCRIPTION_KEY, clean).apply()
                                subscription = clean
                                error = null
                                importing = false
                            }
                        }
                    )
                } else {
                    Dashboard(
                        connected = connected,
                        onToggle = { connected = !connected },
                        onEdit = { importing = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportScreen(initial: String, error: String?, onSave: (String) -> Unit) {
    var url by remember(initial) { mutableStateOf(initial) }
    val clipboard = LocalClipboardManager.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.Start
    ) {
        BrandHeader()
        Spacer(Modifier.height(70.dp))
        Text("SETUP  /  01", color = Lime, fontSize = 10.sp, letterSpacing = 2.4.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        Text("Вставьте\nподписку", color = White, fontSize = 42.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.6).sp)
        Spacer(Modifier.height(12.dp))
        Text("Добавьте ссылку на вашу конфигурацию. После импорта она сохранится на устройстве.", color = Gray, fontSize = 14.sp, lineHeight = 21.sp)
        Spacer(Modifier.height(34.dp))
        Text("SUBSCRIPTION LINK", color = Gray, fontSize = 9.sp, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("https://your-subscription.link", color = Color(0xFF626A60), fontSize = 12.sp) },
            minLines = 3,
            maxLines = 4,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = White, unfocusedTextColor = White,
                focusedBorderColor = Lime, unfocusedBorderColor = Color(0xFF343C32),
                cursorColor = Lime,
                focusedContainerColor = Panel, unfocusedContainerColor = Panel
            )
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = Color(0xFFFF7777), fontSize = 11.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(Panel).border(1.dp, Color(0xFF293027), RoundedCornerShape(14.dp))
                .clickable { clipboard.getText()?.text?.let { url = it.trim() } }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("＋", color = Lime, fontSize = 20.sp)
            Spacer(Modifier.width(10.dp))
            Text("Вставить из буфера обмена", color = White, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("PASTE", color = Lime, fontSize = 9.sp, letterSpacing = 1.2.sp)
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = { onSave(url) },
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Bg)
        ) {
            Text("ИМПОРТИРОВАТЬ", fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
            Spacer(Modifier.width(8.dp))
            Text("↗", fontSize = 18.sp)
        }
        Spacer(Modifier.height(14.dp))
        Text("Подписка хранится локально. Получение списка серверов ещё не подключено.", color = Color(0xFF626A60), fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun BrandHeader() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(Lime), contentAlignment = Alignment.Center) {
            Text("B", color = Bg, fontSize = 20.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text("BLOOK", color = White, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Text("PRIVATE NETWORK", color = Gray, fontSize = 7.sp, letterSpacing = 2.sp)
        }
        Spacer(Modifier.weight(1f))
        Text("●  ONLINE UI", color = Lime, fontSize = 8.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun Dashboard(connected: Boolean, onToggle: () -> Unit, onEdit: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BrandHeader()
        Spacer(Modifier.height(22.dp))
        PixelWorldMap()
        Spacer(Modifier.height(2.dp))
        Text(if (connected) "PROTECTED" else "YOUR NETWORK", color = if (connected) Lime else Gray, fontSize = 9.sp, letterSpacing = 2.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        ConnectButton(connected, onToggle)
        Spacer(Modifier.height(8.dp))
        Text(if (connected) "CONNECTED  •  DEMO MODE" else "TAP TO CONNECT", color = if (connected) Lime else Gray, fontSize = 9.sp, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(17.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Metric("SESSION", if (connected) "00:01:24" else "00:00:00")
            Metric("DOWNLOAD", "— Mbps")
            Metric("UPLOAD", "— Mbps")
        }
        Spacer(Modifier.height(17.dp))
        CurrentConnection(connected)
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("SERVERS", color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
            Spacer(Modifier.weight(1f))
            Text("VIEW ALL  ↗", color = Lime, fontSize = 8.sp, letterSpacing = 1.1.sp)
        }
        Spacer(Modifier.height(11.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ServerCard("🇳🇱", "Netherlands", "Amsterdam", "DEMO", Modifier.weight(1f))
            ServerCard("🇩🇪", "Germany", "Frankfurt", "DEMO", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ServerCard("🇫🇷", "France", "Paris", "DEMO", Modifier.weight(1f))
            ServerCard("🇵🇱", "Poland", "Warsaw", "DEMO", Modifier.weight(1f))
        }
        Spacer(Modifier.height(19.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("RECENT", color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
            Spacer(Modifier.weight(1f))
            Text("CLEAR", color = Gray, fontSize = 8.sp, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel)
                .border(1.dp, Color(0xFF252D24), RoundedCornerShape(14.dp)).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("◷", color = Lime, fontSize = 18.sp)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("No recent connections", color = White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Text("Your connection history will appear here", color = Gray, fontSize = 9.sp)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("SETTINGS  /  SUBSCRIPTION", Modifier.clickable(onClick = onEdit), color = Lime, fontSize = 9.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(20.dp))
        Text("BLOOK UI PREVIEW  •  VPN CORE NOT CONNECTED", color = Color(0xFF535B50), fontSize = 7.sp, letterSpacing = 1.sp)
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun PixelWorldMap() {
    val dots = remember {
        val rows = listOf(
            "00000000000000000000",
            "00011110000000000000",
            "00111111000000111000",
            "01111111100001111100",
            "01111111000011111110",
            "00111100000001111100",
            "00011000000000111000",
            "00000000000000010000",
            "00000000000000000000"
        )
        rows
    }
    Canvas(Modifier.fillMaxWidth().height(112.dp)) {
        val cell = 7.dp.toPx()
        val gap = 5.dp.toPx()
        val totalW = 20 * (cell + gap)
        val startX = (size.width - totalW) / 2f
        dots.forEachIndexed { y, row ->
            row.forEachIndexed { x, bit ->
                if (bit == '1') {
                    val alpha = if ((x + y) % 4 == 0) 0.9f else 0.38f
                    drawCircle(Lime.copy(alpha = alpha), radius = cell / 2f, center = Offset(startX + x * (cell + gap), 14.dp.toPx() + y * (cell + gap)))
                }
            }
        }
        drawCircle(Lime, radius = 3.dp.toPx(), center = Offset(size.width * 0.53f, 48.dp.toPx()))
        drawCircle(Lime.copy(alpha = 0.22f), radius = 9.dp.toPx(), center = Offset(size.width * 0.53f, 48.dp.toPx()))
        drawCircle(Color.White.copy(alpha = 0.9f), radius = 2.dp.toPx(), center = Offset(size.width * 0.78f, 66.dp.toPx()))
    }
}

@Composable
private fun ConnectButton(connected: Boolean, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "connect-pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.94f, targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val ringAlpha by animateFloatAsState(if (connected) 0.95f else 0.48f, tween(400), label = "ring")
    Box(Modifier.size(184.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(Lime.copy(alpha = 0.08f), radius = size.minDimension * 0.43f * pulse, center = center)
            drawCircle(Lime.copy(alpha = ringAlpha), radius = size.minDimension * 0.43f, center = center, style = Stroke(width = 1.2.dp.toPx()))
            drawCircle(Color(0xFF151D12), radius = size.minDimension * 0.34f, center = center)
            drawCircle(Lime.copy(alpha = 0.18f), radius = size.minDimension * 0.34f, center = center, style = Stroke(width = 1.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("⏻", color = Lime, fontSize = 45.sp, fontWeight = FontWeight.Light)
            Text(if (connected) "STOP" else "CONNECT", color = White, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        }
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Gray, fontSize = 7.sp, letterSpacing = 1.1.sp)
        Spacer(Modifier.height(4.dp))
        Text(value, color = White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CurrentConnection(connected: Boolean) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF182015), Panel)))
            .border(1.dp, Color(0xFF39472C), RoundedCornerShape(16.dp)).padding(15.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("CURRENT CONNECTION", color = Gray, fontSize = 8.sp, letterSpacing = 1.5.sp)
            Spacer(Modifier.weight(1f))
            Text(if (connected) "DEMO ACTIVE" else "NOT CONNECTED", color = if (connected) Lime else Gray, fontSize = 7.sp, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(11.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🌐", fontSize = 22.sp)
            Spacer(Modifier.width(11.dp))
            Column {
                Text("No server selected", color = White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Import a subscription to load servers", color = Gray, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun ServerCard(flag: String, country: String, city: String, tag: String, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(15.dp)).background(Panel)
            .border(1.dp, Color(0xFF293027), RoundedCornerShape(15.dp)).padding(13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(flag, fontSize = 19.sp)
            Spacer(Modifier.weight(1f))
            Text("●", color = Lime.copy(alpha = 0.7f), fontSize = 7.sp)
        }
        Spacer(Modifier.height(12.dp))
        Text(country, color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(3.dp))
        Text(city, color = Gray, fontSize = 9.sp)
        Spacer(Modifier.height(10.dp))
        Text(tag, color = Lime, fontSize = 7.sp, letterSpacing = 1.3.sp)
    }
}
