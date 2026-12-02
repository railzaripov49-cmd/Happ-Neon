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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF07090E)
private val Muted = Color(0xFF8994A8)
private val Cyan = Color(0xFF8DECF4)
private val White = Color(0xFFF4F7FC)
private const val PREFS = "happ_neon"
private const val SUBSCRIPTION_KEY = "subscription_url"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 9, 14)
        window.navigationBarColor = android.graphics.Color.rgb(7, 9, 14)
        setContent { HappNeonApp() }
    }
}

@Composable
private fun HappNeonApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var subscription by remember { mutableStateOf(prefs.getString(SUBSCRIPTION_KEY, "").orEmpty()) }
    var editing by remember { mutableStateOf(subscription.isBlank()) }
    var connected by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    MaterialTheme {
        Box(
            Modifier.fillMaxSize().background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF18283A), Night, Night),
                    center = androidx.compose.ui.geometry.Offset(850f, 160f),
                    radius = 1250f
                )
            )
        ) {
            AnimatedContent(
                targetState = editing,
                transitionSpec = {
                    (fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 12 }) togetherWith
                        (fadeOut(tween(220)) + slideOutVertically(tween(220)) { -it / 16 })
                },
                label = "main-flow",
                modifier = Modifier.fillMaxSize()
            ) { showImport ->
                if (showImport) {
                    SubscriptionScreen(
                        initialValue = subscription,
                        error = error,
                        onSave = { value ->
                            val clean = value.trim()
                            if (!clean.startsWith("https://") && !clean.startsWith("http://")) {
                                error = "Ссылка должна начинаться с https:// или http://"
                            } else if (clean.length < 12) {
                                error = "Проверьте ссылку подписки"
                            } else {
                                prefs.edit().putString(SUBSCRIPTION_KEY, clean).apply()
                                subscription = clean
                                error = null
                                editing = false
                            }
                        }
                    )
                } else {
                    HomeScreen(
                        subscription = subscription,
                        connected = connected,
                        onToggleConnection = { connected = !connected },
                        onEditSubscription = { editing = true }
                    )
                }
            }
        }
    }
}

@Composable
private fun SubscriptionScreen(initialValue: String, error: String?, onSave: (String) -> Unit) {
    var url by remember(initialValue) { mutableStateOf(initialValue) }
    val clipboard = LocalClipboardManager.current

    Column(
        Modifier.fillMaxSize().padding(horizontal = 25.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("HAPP", color = White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                Text("N E O N   /   VPN CLIENT", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.clip(RoundedCornerShape(30.dp))
                    .background(Color(0x263FE0EA))
                    .border(1.dp, Color(0x4078E9F5), RoundedCornerShape(30.dp))
                    .padding(horizontal = 11.dp, vertical = 7.dp)
            ) {
                Text("INITIAL SETUP", color = Cyan, fontSize = 8.sp, letterSpacing = 1.3.sp)
            }
        }

        Spacer(Modifier.weight(0.75f))
        Text("01  /  CONFIGURATION", color = Cyan, fontSize = 9.sp, letterSpacing = 2.2.sp)
        Spacer(Modifier.height(15.dp))
        Text("Вставьте\nподписку", color = White, fontSize = 39.sp, lineHeight = 43.sp, fontWeight = FontWeight.Light, letterSpacing = (-1.3).sp)
        Spacer(Modifier.height(12.dp))
        Text(
            "Добавьте ссылку на вашу VPN-подписку, чтобы сохранить конфигурацию в приложении.",
            color = Muted, fontSize = 14.sp, lineHeight = 21.sp
        )

        Spacer(Modifier.height(34.dp))
        Text("SUBSCRIPTION URL", color = Color(0xFFB7C2D3), fontSize = 9.sp, letterSpacing = 1.7.sp)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("https://example.com/sub...", color = Color(0xFF657185), fontSize = 13.sp) },
            minLines = 3,
            maxLines = 4,
            shape = RoundedCornerShape(19.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = White, unfocusedTextColor = White,
                focusedBorderColor = Cyan.copy(alpha = 0.8f),
                unfocusedBorderColor = Color(0x45FFFFFF),
                cursorColor = Cyan,
                focusedContainerColor = Color(0xA51A2230),
                unfocusedContainerColor = Color(0x80151C28)
            )
        )
        if (error != null) {
            Spacer(Modifier.height(8.dp))
            Text(error, color = Color(0xFFFF8C98), fontSize = 11.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                .background(Color(0x641A2432))
                .border(1.dp, Color(0x25FFFFFF), RoundedCornerShape(15.dp))
                .clickable { clipboard.getText()?.text?.let { url = it.trim() } }
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("▣", color = Cyan, fontSize = 16.sp)
            Spacer(Modifier.width(10.dp))
            Text("Вставить из буфера обмена", color = White, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("PASTE", color = Cyan, fontSize = 9.sp, letterSpacing = 1.2.sp)
        }

        Spacer(Modifier.weight(1f))
        Button(
            onClick = { onSave(url) },
            modifier = Modifier.fillMaxWidth().height(57.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEAFBFF), contentColor = Color(0xFF081018))
        ) {
            Text("Добавить подписку", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.width(9.dp))
            Text("↗", fontSize = 18.sp)
        }
        Spacer(Modifier.height(15.dp))
        Text("Ссылка хранится локально на устройстве.", Modifier.fillMaxWidth(), color = Color(0xFF657185), fontSize = 10.sp)
        Spacer(Modifier.height(13.dp))
    }
}

@Composable
private fun HomeScreen(subscription: String, connected: Boolean, onToggleConnection: () -> Unit, onEditSubscription: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 23.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("HAPP", color = White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                Text("N E O N   /   PROXY", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
            }
            Spacer(Modifier.weight(1f))
            Text("●  " + if (connected) "READY" else "STANDBY", color = if (connected) Cyan else Muted, fontSize = 9.sp, letterSpacing = 1.sp)
        }

        Spacer(Modifier.weight(0.6f))
        DiamondControl(connected = connected, onClick = onToggleConnection)
        Spacer(Modifier.height(17.dp))
        Text(if (connected) "CONNECTED" else "DISCONNECTED", color = White, fontSize = 17.sp, fontWeight = FontWeight.Medium, letterSpacing = 3.sp)
        Spacer(Modifier.height(6.dp))
        Text(
            if (connected) "DEMO STATE — VPN CORE NOT CONNECTED" else "TAP THE DIAMOND",
            color = if (connected) Color(0xFFFFC078) else Muted,
            fontSize = 8.sp, letterSpacing = 1.25.sp
        )
        Spacer(Modifier.weight(0.55f))

        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(Color(0xB81A2230))
                .border(1.dp, Color(0x30FFFFFF), RoundedCornerShape(20.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("SUBSCRIPTION", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.weight(1f))
                Text("SAVED", color = Cyan, fontSize = 8.sp, letterSpacing = 1.2.sp)
            }
            Spacer(Modifier.height(9.dp))
            Text(subscription, color = White, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(13.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0x25FFFFFF)))
            Spacer(Modifier.height(12.dp))
            Text(
                "Импорт конфигураций и VPN-подключение появятся после интеграции Xray-ядра.",
                color = Muted, fontSize = 10.sp, lineHeight = 15.sp
            )
            Spacer(Modifier.height(12.dp))
            Text("ИЗМЕНИТЬ ПОДПИСКУ  ↗", Modifier.clickable(onClick = onEditSubscription), color = Cyan, fontSize = 9.sp, letterSpacing = 1.2.sp)
        }
        Spacer(Modifier.height(13.dp))
        Text("HAPP NEON  •  UI PREVIEW 0.2.0", color = Color(0xFF566174), fontSize = 8.sp, letterSpacing = 1.4.sp)
    }
}

@Composable
private fun DiamondControl(connected: Boolean, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "diamond-sweep")
    val sweep by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "sweep"
    )
    val lineAlpha by animateFloatAsState(if (connected) 1f else 0.72f, tween(500), label = "spine-alpha")

    Box(Modifier.size(width = 200.dp, height = 320.dp).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val top = size.height * 0.025f
            val bottom = size.height * 0.975f
            val middle = size.height / 2f
            val half = size.width * 0.42f
            val diamond = Path().apply {
                moveTo(cx, top)
                lineTo(cx + half, middle)
                lineTo(cx, bottom)
                lineTo(cx - half, middle)
                close()
            }
            drawPath(diamond, Color(0xFF17202D).copy(alpha = 0.16f))
            drawPath(diamond, Color.White.copy(alpha = 0.94f), style = Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Butt))
            drawLine(
                Color.White.copy(alpha = lineAlpha),
                androidx.compose.ui.geometry.Offset(cx, top),
                androidx.compose.ui.geometry.Offset(cx, bottom),
                strokeWidth = 1.25.dp.toPx(), cap = StrokeCap.Butt
            )
            if (connected) {
                val y = top + (bottom - top) * sweep
                drawLine(Cyan, androidx.compose.ui.geometry.Offset(cx, y - 13.dp.toPx()), androidx.compose.ui.geometry.Offset(cx, y + 13.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Butt)
            }
        }
        Text(if (connected) "ON" else "H", color = White, fontSize = 16.sp, fontWeight = FontWeight.Light, letterSpacing = 4.sp)
    }
}
