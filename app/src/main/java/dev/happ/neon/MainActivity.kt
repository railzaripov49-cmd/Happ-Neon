package dev.happ.neon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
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
import androidx.compose.animation.with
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF07090E)
private val Glass = Color(0xFF171D29)
private val Muted = Color(0xFF8994A8)
private val Cyan = Color(0xFF78E9F5)
private val Violet = Color(0xFF9A82FF)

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
    var connected by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf("Netherlands") }

    MaterialTheme {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF182234), Night, Night),
                        center = Offset(850f, 300f),
                        radius = 1150f
                    )
                )
        ) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("HAPP", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                        Text("N E O N   /   PROXY", color = Muted, fontSize = 9.sp, letterSpacing = 2.sp)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("●  SYSTEM READY", color = Cyan, fontSize = 10.sp, letterSpacing = 1.sp)
                }

                Spacer(Modifier.height(27.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SpeedPanel("DOWNLOAD", "— —", "Mbps  ↓", Modifier.weight(1f))
                    SpeedPanel("UPLOAD", "— —", "Mbps  ↑", Modifier.weight(1f))
                }

                Spacer(Modifier.weight(0.75f))
                DiamondControl(connected = connected, onClick = { connected = !connected })
                Spacer(Modifier.height(13.dp))
                AnimatedContent(
                    targetState = connected,
                    transitionSpec = {
                        (fadeIn(tween(360)) + slideInVertically(tween(360)) { it / 3 }) togetherWith
                            (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 4 })
                    },
                    label = "connection-label"
                ) { active ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (active) "CONNECTED" else "DISCONNECTED",
                            color = if (active) Color.White else Muted,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 3.sp
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            if (active) "SECURE TUNNEL ACTIVE" else "TAP THE DIAMOND TO CONNECT",
                            color = if (active) Cyan else Muted,
                            fontSize = 9.sp,
                            letterSpacing = 1.7.sp
                        )
                    }
                }
                Spacer(Modifier.weight(0.7f))

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("NODES", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.weight(1f))
                    Text("LATENCY TEST", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
                }
                Spacer(Modifier.height(11.dp))
                listOf(Triple("Netherlands", "VLESS  /  REALITY", "— ms"), Triple("Germany", "VLESS  /  REALITY", "— ms"), Triple("Finland", "VLESS  /  REALITY", "— ms")).forEach { node ->
                    ServerRow(node.first, node.second, node.third, selected == node.first) { selected = node.first }
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text("HAPP NEON  •  UI PREVIEW 0.1.0", color = Color(0xFF566174), fontSize = 9.sp, letterSpacing = 1.4.sp)
            }
        }
    }
}

@Composable
private fun SpeedPanel(title: String, value: String, unit: String, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(19.dp))
            .background(Brush.linearGradient(listOf(Color(0xB82B3547), Color(0x70202735))))
            .border(1.dp, Color(0x35FFFFFF), RoundedCornerShape(19.dp))
            .padding(horizontal = 16.dp, vertical = 13.dp)
    ) {
        Text(title, color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(5.dp))
        Text(value, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Light, letterSpacing = 1.sp)
        Text(unit, color = Muted, fontSize = 9.sp)
    }
}

@Composable
private fun DiamondControl(connected: Boolean, onClick: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "diamond-pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val sweep by transition.animateFloat(
        initialValue = -0.15f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "sweep"
    )
    val glow by animateFloatAsState(if (connected) 1f else 0.35f, tween(650), label = "glow")

    Box(
        Modifier.size(width = 200.dp, height = 320.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val top = size.height * 0.025f
            val bottom = size.height * 0.975f
            val half = size.width * 0.34f
            val path = Path().apply {
                moveTo(cx, top)
                lineTo(cx + half, size.height / 2f)
                lineTo(cx, bottom)
                lineTo(cx - half, size.height / 2f)
                close()
            }
            drawPath(path, Color(0xFF17202D).copy(alpha = 0.56f))
            drawPath(path, Color(0xFFB7C7E4).copy(alpha = 0.12f + pulse * 0.08f), style = Stroke(width = 15.dp.toPx()))
            drawPath(
                path,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.95f * glow), Cyan.copy(alpha = 0.65f), Violet.copy(alpha = 0.55f))),
                style = Stroke(width = 1.5.dp.toPx())
            )
            // A narrow white neon beam travels vertically through the diamond while connected.
            if (connected) {
                val y = top + (bottom - top) * sweep
                drawLine(Color.White.copy(alpha = 0.16f), Offset(cx, top), Offset(cx, bottom), strokeWidth = 12.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color.White, Offset(cx, y - 25.dp.toPx()), Offset(cx, y + 25.dp.toPx()), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(Color.White.copy(alpha = 0.7f), radius = 7.dp.toPx(), center = Offset(cx, y))
            } else {
                drawLine(Color.White.copy(alpha = 0.35f), Offset(cx, top + 22.dp.toPx()), Offset(cx, bottom - 22.dp.toPx()), strokeWidth = 1.dp.toPx())
            }
        }
        Text(if (connected) "ON" else "H", color = Color.White.copy(alpha = 0.88f), fontSize = 16.sp, fontWeight = FontWeight.Light, letterSpacing = 4.sp)
    }
}

@Composable
private fun ServerRow(name: String, protocol: String, latency: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color(0xB52A3546) else Color(0x70151B26))
            .border(1.dp, if (selected) Color(0x6678E9F5) else Color(0x25FFFFFF), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).clip(RoundedCornerShape(50)).background(if (selected) Cyan else Color(0xFF667184)))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(protocol, color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
        }
        Spacer(Modifier.weight(1f))
        Text(latency, color = if (selected) Cyan else Muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
