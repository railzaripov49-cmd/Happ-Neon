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
import androidx.compose.foundation.layout.*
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
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF030504)
private val Card = Color(0xFF1D1E1F)
private val Lime = Color(0xFFD4FF45)
private val White = Color(0xFFF4F4F1)
private val Muted = Color(0xFF929493)
private val Hairline = Color(0xFF303332)
private const val PREFS = "happ_neon"
private const val SUBSCRIPTION_KEY = "subscription_url"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.BLACK
        window.navigationBarColor = android.graphics.Color.BLACK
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
    var error by remember { mutableStateOf<String?>(null) }
    var servers by remember { mutableStateOf<List<SubscriptionServer>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(subscription) {
        if (subscription.isNotBlank()) {
            loading = true
            error = null
            try {
                servers = withContext(Dispatchers.IO) { SubscriptionReader.load(subscription) }
            } catch (e: Exception) {
                servers = emptyList()
                error = e.message ?: "Не удалось загрузить подписку"
            } finally {
                loading = false
            }
        }
    }

    MaterialTheme {
        Box(Modifier.fillMaxSize().background(Bg)) {
            AnimatedContent(
                targetState = importing,
                transitionSpec = {
                    (fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 18 }) togetherWith
                        (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 22 })
                },
                label = "blook-transition"
            ) { showImport ->
                if (showImport) {
                    ImportScreen(subscription, error) { value ->
                        val clean = value.trim()
                        if (!(clean.startsWith("https://") || clean.startsWith("http://")) || clean.length < 12) {
                            error = "Проверь ссылку подписки"
                        } else {
                            prefs.edit().putString(SUBSCRIPTION_KEY, clean).apply()
                            subscription = clean
                            error = null
                            importing = false
                        }
                    }
                } else {
                    Dashboard(
                        servers = servers,
                        loading = loading,
                        subscriptionError = error,
                        onSubscription = { importing = true }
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
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.Start
    ) {
        BrandHeader()
        Spacer(Modifier.height(76.dp))
        Text("SETUP  /  01", color = Lime, fontSize = 10.sp, letterSpacing = 2.8.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text("Вставьте\nподписку", color = White, fontSize = 42.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp)
        Spacer(Modifier.height(14.dp))
        Text("Добавьте ссылку на вашу конфигурацию.", color = Muted, fontSize = 14.sp, lineHeight = 22.sp)
        Spacer(Modifier.height(38.dp))
        Text("SUBSCRIPTION LINK", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(11.dp))
        OutlinedTextField(
            value = url, onValueChange = { url = it }, modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("https://your-subscription.link", color = Muted, fontSize = 12.sp) },
            minLines = 3, maxLines = 4, shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = White, unfocusedTextColor = White,
                focusedBorderColor = Lime, unfocusedBorderColor = Hairline,
                cursorColor = Lime, focusedContainerColor = Card, unfocusedContainerColor = Card
            )
        )
        if (error != null) {
            Spacer(Modifier.height(9.dp))
            Text(error, color = Color(0xFFFF7777), fontSize = 11.sp)
        }
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Card)
                .border(1.dp, Hairline, RoundedCornerShape(15.dp))
                .clickable { clipboard.getText()?.text?.let { url = it.trim() } }.padding(17.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("＋", color = Lime, fontSize = 20.sp)
            Spacer(Modifier.width(12.dp))
            Text("Вставить из буфера обмена", color = White, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("PASTE", color = Lime, fontSize = 9.sp, letterSpacing = 1.4.sp)
        }
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = { onSave(url) }, modifier = Modifier.fillMaxWidth().height(60.dp),
            shape = RoundedCornerShape(17.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Lime, contentColor = Bg)
        ) {
            Text("ИМПОРТИРОВАТЬ", fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
            Spacer(Modifier.width(9.dp))
            Text("↗", fontSize = 18.sp)
        }
        Spacer(Modifier.height(14.dp))
        Text("Ссылка сохранится на устройстве.", color = Muted, fontSize = 10.sp)
    }
}

@Composable
private fun BrandHeader() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(Lime), contentAlignment = Alignment.Center) {
            Text("B", color = Bg, fontSize = 27.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(13.dp))
        Column {
            Text("BLOOK", color = White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 3.2.sp)
            Text("PRIVATE NETWORK", color = Muted, fontSize = 8.sp, letterSpacing = 2.7.sp)
        }
        Spacer(Modifier.weight(1f))
        Text("•  ONLINE UI", color = Lime, fontSize = 9.sp, letterSpacing = 1.1.sp)
    }
}

@Composable
private fun Dashboard(
    servers: List<SubscriptionServer>,
    loading: Boolean,
    subscriptionError: String?,
    onSubscription: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(15.dp))
        Row(Modifier.fillMaxWidth().height(54.dp), verticalAlignment = Alignment.CenterVertically) {
            HeaderIcon("▤")
            Spacer(Modifier.weight(1f))
            Text("BLOOK", color = Lime, fontSize = 29.sp, fontWeight = FontWeight.Black, letterSpacing = (-1.8).sp)
            Spacer(Modifier.weight(1f))
            HeaderIcon("◎")
        }
        Spacer(Modifier.height(22.dp))
        Text("Время подключения", color = White, fontSize = 17.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(5.dp))
        Text("00:00", color = White, fontSize = 24.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp)
        Spacer(Modifier.height(12.dp))
        WorldMap()
        Spacer(Modifier.height(4.dp))
        ConnectControl()
        Spacer(Modifier.height(12.dp))
        Text("TAP TO CONNECT", color = Muted, fontSize = 10.sp, letterSpacing = 2.4.sp)
        Spacer(Modifier.height(32.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Metric("SESSION", "00:00:00")
            Metric("DOWNLOAD", "— Mbps")
            Metric("UPLOAD", "— Mbps")
        }
        Spacer(Modifier.height(27.dp))
        CurrentConnection()
        Spacer(Modifier.height(32.dp))
        SectionTitle("Недавние", "◉")
        EmptySection("История подключений появится здесь")
        Spacer(Modifier.height(25.dp))
        if (subscriptionError != null) {
            Spacer(Modifier.height(16.dp))
            Text(subscriptionError, color = Color(0xFFFF7777), fontSize = 11.sp)
            Text("НАЖМИТЕ «ПОДПИСКА», ЧТОБЫ ПОВТОРИТЬ", color = Lime, fontSize = 9.sp,
                modifier = Modifier.clickable(onClick = onSubscription).padding(vertical = 10.dp))
        }
        if (loading) {
            Spacer(Modifier.height(20.dp))
            Text("ЗАГРУЗКА ПОДПИСКИ…", color = Lime, fontSize = 10.sp, letterSpacing = 1.6.sp)
        }
        SectionTitle("Белый список", "⌃")
        val whitelist = servers.filter { it.category == ServerCategory.WHITELIST }
        if (whitelist.isEmpty()) EmptySection(if (loading) "Загрузка серверов…" else "Серверов с меткой 💵 не найдено")
        else ServerGrid(whitelist)
        Spacer(Modifier.height(25.dp))
        SectionTitle("Обычные", "⌃")
        val normal = servers.filter { it.category == ServerCategory.NORMAL }
        if (normal.isEmpty()) EmptySection(if (loading) "Загрузка серверов…" else "Обычные серверы появятся после импорта")
        else ServerGrid(normal)
        Spacer(Modifier.height(27.dp))
        Text("НАСТРОЙКИ  /  ПОДПИСКА", Modifier.clickable(onClick = onSubscription).padding(10.dp), color = Lime, fontSize = 11.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(28.dp))
        Text("BLOOK UI  •  ${servers.size} SERVERS LOADED", color = Color(0xFF5C605D), fontSize = 8.sp, letterSpacing = 1.2.sp)
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun HeaderIcon(glyph: String) {
    Box(Modifier.size(42.dp).clip(CircleShape).border(1.dp, Hairline, CircleShape), contentAlignment = Alignment.Center) {
        Text(glyph, color = White, fontSize = 23.sp)
    }
}

@Composable
private fun WorldMap() {
    val rows = listOf(
        "000000000000000000000000000000000000000000000000",
        "000000000000000000000000000000000000000000000000",
        "000000001111111000000000000000000111100000000000",
        "000000111111111110000000000000011111111000000000",
        "000001111111111111000000000000111111111100000000",
        "000011111111111111100000000001111111111110000000",
        "000011111111111111110000000011111111111111000000",
        "000001111111111111100000000011111111111111000000",
        "000000111111111110000000000001111111111110000000",
        "000000011111111000000000000000111111111000000000",
        "000000001111000000000000000000001111000000000000",
        "000000000110000000000000000000000110000000000000",
        "000000000000000000000000000000000000000000000000"
    )
    Canvas(Modifier.fillMaxWidth().height(150.dp)) {
        val dot = 3.2.dp.toPx()
        val stepX = 7.dp.toPx()
        val stepY = 7.dp.toPx()
        val width = 48 * stepX
        val left = (size.width - width) / 2f
        rows.forEachIndexed { y, row ->
            row.forEachIndexed { x, c ->
                if (c == '1') {
                    val alpha = when ((x * 3 + y * 7) % 5) { 0 -> .18f; 1 -> .32f; else -> .58f }
                    drawCircle(Color(0xFF777D79).copy(alpha), dot / 2f, Offset(left + x * stepX, 15.dp.toPx() + y * stepY))
                }
            }
        }
        val server = Offset(size.width * .535f, size.height * .45f)
        drawCircle(Lime.copy(alpha = .14f), 18.dp.toPx(), server)
        drawCircle(Lime, 5.dp.toPx(), server)
        drawCircle(Color.White.copy(alpha = .9f), 2.dp.toPx(), Offset(size.width * .76f, size.height * .57f))
    }
}

@Composable
private fun ConnectControl() {
    val pulse = rememberInfiniteTransition(label = "blook-pulse")
    val scale by pulse.animateFloat(.98f, 1.025f, infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "scale")
    Box(Modifier.size(250.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(Lime.copy(alpha = .045f), size.minDimension * .49f * scale, c)
            drawCircle(Color(0xFF1D1E1F), size.minDimension * .45f, c)
            drawCircle(Lime.copy(alpha = .2f), size.minDimension * .45f, c, style = Stroke(1.dp.toPx()))
        }
        Box(
            Modifier.size(170.dp).clip(RoundedCornerShape(42.dp)).background(Color(0xFF1D1E1F))
                .border(1.dp, Color(0xFF262A26), RoundedCornerShape(42.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(Modifier.size(104.dp).clip(CircleShape).background(Lime), contentAlignment = Alignment.Center) {
                Box(Modifier.size(32.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF1D1E1F)))
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(label, color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(14.dp))
        Text(value, color = White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CurrentConnection() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(27.dp)).background(Card)
            .border(1.dp, Color(0xFF373A38), RoundedCornerShape(27.dp)).padding(24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("CURRENT CONNECTION", color = Muted, fontSize = 9.sp, letterSpacing = 1.8.sp)
            Spacer(Modifier.weight(1f))
            Text("NOT CONNECTED", color = Muted, fontSize = 8.sp, letterSpacing = 1.1.sp)
        }
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🌐", fontSize = 34.sp)
            Spacer(Modifier.width(18.dp))
            Column {
                Text("No server selected", color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("Import a subscription to load servers", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, action: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Box(Modifier.clip(CircleShape).background(Card).border(1.dp, Hairline, CircleShape).padding(horizontal = 17.dp, vertical = 9.dp)) {
            Text(action, color = White, fontSize = 17.sp)
        }
    }
}


@Composable
private fun ServerGrid(servers: List<SubscriptionServer>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        servers.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { server ->
                    Column(
                        Modifier.weight(1f).heightIn(min = 142.dp)
                            .clip(RoundedCornerShape(25.dp)).background(Card)
                            .border(1.dp, Hairline, RoundedCornerShape(25.dp)).padding(17.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("◉", color = Lime, fontSize = 18.sp)
                            Spacer(Modifier.weight(1f))
                            Text("●", color = Lime, fontSize = 8.sp)
                        }
                        Spacer(Modifier.height(15.dp))
                        Text(server.name, color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(6.dp))
                        Text(server.address + (server.port?.let { ":$it" } ?: ""),
                            color = Muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(12.dp))
                        Text(server.protocol, color = Lime, fontSize = 9.sp, letterSpacing = 1.2.sp)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun EmptySection(message: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 14.dp).clip(RoundedCornerShape(25.dp))
            .background(Card).border(1.dp, Hairline, RoundedCornerShape(25.dp)).padding(22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("•", color = Lime, fontSize = 22.sp)
        Spacer(Modifier.width(14.dp))
        Text(message, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
    }
}
