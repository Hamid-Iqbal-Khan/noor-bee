package com.hamidiqbal.noorbee.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.delay
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import android.content.Context

import androidx.compose.ui.graphics.graphicsLayer

private val Honey = Color(0xFFFBC02D)
private val Bronze = Color(0xFF3E2723)
private val Cocoa = Color(0xFF5D4037)

/** Letters that drift slowly in the background: Arabic and English, the two scripts the app teaches. */
private val floatingLetters = listOf(
    "ا" to 0.08f, "A" to 0.22f, "ب" to 0.36f, "B" to 0.52f, "ت" to 0.66f, "C" to 0.80f, "ث" to 0.92f,
    "ج" to 0.15f, "D" to 0.44f, "ح" to 0.73f
)

private data class Feature(val emoji: String, val title: String, val sub: String, val tint: Color)

private val features = listOf(
    Feature("📖", "Noorani Qaida", "letters to Quran reading", Color(0xFFE8F5E9)),
    Feature("🕋", "Quran", "short surahs with audio", Color(0xFFE3F2FD)),
    Feature("🤲", "Daily Duas", "with meanings", Color(0xFFFFF3E0)),
    Feature("🔤", "English", "ABC to speaking", Color(0xFFF3E5F5)),
    Feature("✍️", "Arabic Words", "picture word cards", Color(0xFFFFEBEE)),
    Feature("⭐", "Quizzes & Stars", "progress for parents", Color(0xFFFFFDE7)),
)

private fun greetingForNow(): String {
    val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    return when (h) {
        in 4..11 -> "Assalamu alaikum! Good morning ☀️"
        in 12..16 -> "Assalamu alaikum! Good afternoon 🌤️"
        in 17..19 -> "Assalamu alaikum! Good evening 🌇"
        else -> "Assalamu alaikum! Ready for a bedtime lesson? 🌙"
    }
}

@Composable
fun SplashScreen(
    onStartClick: () -> Unit,
    onParentSetupClick: () -> Unit
) {
    var showDeveloperDialog by remember { mutableStateOf(false) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }

    val infinite = rememberInfiniteTransition(label = "welcome")
    val bob by infinite.animateFloat(-6f, 6f,
        infiniteRepeatable(tween(1800, easing = EaseInOutSine), RepeatMode.Reverse), label = "bob")
    val glow by infinite.animateFloat(0.92f, 1.06f,
        infiniteRepeatable(tween(2200, easing = EaseInOutSine), RepeatMode.Reverse), label = "glow")
    val drift by infinite.animateFloat(0f, 1f,
        infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart), label = "drift")
    val ctaPulse by infinite.animateFloat(1f, 1.035f,
        infiniteRepeatable(tween(900, easing = EaseInOutSine), RepeatMode.Reverse), label = "cta")
    val logoIn by animateFloatAsState(if (shown) 1f else 0.5f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), label = "logoIn")

    // The welcome page must always fit on one screen, on any phone, tablet or desktop window,
    // and with any system font size. Text follows the screen size (s), not the font setting.
    val density = androidx.compose.ui.platform.LocalDensity.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(density.density, fontScale = 1f)
    ) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFFFFFDF2), Color(0xFFFFF6C9), Color(0xFFFFE08A))))
            .testTag("splash_screen_container")
    ) {
        val w = maxWidth
        val h = maxHeight
        val wide = w > h && w >= 560.dp
        // scale relative to a typical phone (400 x 800 dp); two panes on wide screens
        val s = if (wide) minOf(h / 520.dp, w / 900.dp).coerceIn(0.7f, 1.4f)
                else minOf(h / 800.dp, w / 400.dp).coerceIn(0.6f, 1.45f)
        fun t(x: Float) = (x * s).sp
        fun d(x: Float) = (x * s).dp
        val compact = s < 0.82f

        WelcomeBackground(drift, w, h)

        @Composable
        fun Greeting() = Text(greetingForNow(), color = Cocoa, fontWeight = FontWeight.SemiBold, fontSize = t(15f),
            textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.testTag("welcome_greeting"))

        @Composable
        fun DuaCard() = Card(
            shape = RoundedCornerShape(d(20f)),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.82f)),
            border = BorderStroke(1.5.dp, Honey.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth().testTag("welcome_dua_card")
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = d(14f), vertical = d(9f)), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("رَبِّ زِدْنِي عِلْمًا", fontSize = t(30f), lineHeight = t(42f), fontWeight = FontWeight.Bold, color = Bronze, textAlign = TextAlign.Center)
                Text("“My Lord, increase me in knowledge.”", fontSize = t(14f), fontWeight = FontWeight.SemiBold, color = Cocoa, textAlign = TextAlign.Center, maxLines = 1)
                Text("اے میرے رب! میرے علم میں اضافہ فرما", fontSize = t(14f), color = Cocoa, textAlign = TextAlign.Center, maxLines = 1)
                Text("Surah Ta-Ha 20:114", fontSize = t(10.5f), color = Cocoa.copy(alpha = 0.7f))
            }
        }

        /** The logo takes whatever space is left, so the page never needs scrolling. */
        @Composable
        fun Logo(modifier: Modifier) = BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
            val size = minOf(maxWidth * 0.7f, maxHeight * 0.86f, 360.dp)
            Box(contentAlignment = Alignment.Center, modifier = Modifier.offset(y = (bob * s).dp)) {
                Box(Modifier.size(size * 1.16f).scale(glow).clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFFFFF59D).copy(alpha = 0.9f), Color.Transparent))))
                Box(
                    Modifier.size(size).scale(logoIn).shadow(10.dp, CircleShape).clip(CircleShape)
                        .background(Color.White).testTag("app_logo_hero"),
                    contentAlignment = Alignment.Center
                ) {
                    Image(painterResource(com.hamidiqbal.noorbee.R.drawable.noor_bee_logo), contentDescription = "Noor Bee",
                        contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().clip(CircleShape))
                }
                AnimatedNoorBeeMascot(
                    modifier = Modifier.size(size * 0.28f).align(Alignment.TopEnd)
                        .offset(x = size * 0.06f, y = -size * 0.03f).testTag("floating_dynamic_bee"),
                    isCelebrating = false
                )
            }
        }

        @Composable
        fun Tagline() = Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Learn English & Arabic — Playfully!", fontSize = t(21f), lineHeight = t(26f), color = Bronze,
                fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, maxLines = 2)
            Text("Qaida, Quran, duas and English — all in one place", fontSize = t(13f), color = Cocoa,
                textAlign = TextAlign.Center, maxLines = 1, modifier = Modifier.padding(top = d(2f)))
        }

        @Composable
        fun Features(columns: Int) = Column(verticalArrangement = Arrangement.spacedBy(d(7f)), modifier = Modifier.testTag("welcome_features")) {
            features.chunked(columns).forEachIndexed { row, items ->
                Row(horizontalArrangement = Arrangement.spacedBy(d(7f)), modifier = Modifier.height(IntrinsicSize.Min)) {
                    items.forEachIndexed { col, f ->
                        var visible by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { delay(150L + (row * columns + col) * 110L); visible = true }
                        val a by animateFloatAsState(if (visible) 1f else 0f, tween(350), label = "feat")
                        Card(
                            shape = RoundedCornerShape(d(14f)),
                            colors = CardDefaults.cardColors(containerColor = f.tint),
                            border = BorderStroke(1.dp, Color.White),
                            modifier = Modifier.weight(1f).fillMaxHeight().scale(0.85f + 0.15f * a).graphicsLayerAlpha(a)
                        ) {
                            Row(Modifier.fillMaxHeight().padding(horizontal = d(9f), vertical = d(7f)), verticalAlignment = Alignment.CenterVertically) {
                                Text(f.emoji, fontSize = t(20f))
                                Spacer(Modifier.width(d(7f)))
                                Column {
                                    Text(f.title, fontWeight = FontWeight.Bold, fontSize = t(13f), color = Bronze, maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                    if (!compact) Text(f.sub, fontSize = t(10.5f), lineHeight = t(13f), color = Cocoa, maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    repeat(columns - items.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        @Composable
        fun StartAndContact() = Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onStartClick,
                modifier = Modifier.fillMaxWidth(0.9f).widthIn(max = 520.dp).height(d(54f).coerceAtLeast(44.dp))
                    .scale(ctaPulse).shadow(8.dp, RoundedCornerShape(50)).testTag("submit_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Bronze, contentColor = Color.White),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Start Learning", tint = Color(0xFFFFD54F))
                Spacer(Modifier.width(8.dp))
                Text("Let's Play & Learn!", fontSize = t(18f), fontWeight = FontWeight.Bold, color = Color(0xFFFFD54F), maxLines = 1)
            }
            TextButton(onClick = { showDeveloperDialog = true }, modifier = Modifier.testTag("developer_hub_button")) {
                Icon(Icons.Default.Info, contentDescription = "Developer Info", tint = Cocoa.copy(alpha = 0.8f), modifier = Modifier.size(d(15f)))
                Spacer(Modifier.width(6.dp))
                Text("Developer & Business Contact", fontSize = t(13.5f), color = Cocoa.copy(alpha = 0.85f), fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }

        val pad = Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = d(18f), vertical = d(8f))
        if (wide) {
            Row(pad, horizontalArrangement = Arrangement.spacedBy(d(22f)), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Greeting(); Spacer(Modifier.height(d(8f)))
                    DuaCard()
                    Logo(Modifier.weight(1f).fillMaxWidth())
                }
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly) {
                    Tagline()
                    Features(columns = 2)
                    StartAndContact()
                }
            }
        } else {
            Column(pad, horizontalAlignment = Alignment.CenterHorizontally) {
                Greeting(); Spacer(Modifier.height(d(8f)))
                DuaCard()
                Logo(Modifier.weight(1f).fillMaxWidth().padding(vertical = d(6f)))
                Tagline(); Spacer(Modifier.height(d(10f)))
                Features(columns = if (w >= 600.dp) 3 else 2)
                Spacer(Modifier.height(d(12f)))
                StartAndContact()
            }
        }
    }
    }

    if (showDeveloperDialog) {
        val context = LocalContext.current
        val uriHandler = LocalUriHandler.current
        val devWhatsApp = "+919288410426"
        val devEmail = "iqbal.it.tech@gmail.com"

        AlertDialog(
            onDismissRequest = { showDeveloperDialog = false },
            containerColor = Color(0xFFFFFDE7), // Beautiful high-contrast honey cream background
            title = {
                Text(
                    text = "Developer & Business Contact",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3E2723)
                    )
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Thank you for your interest.\n\nFor app development, business inquiries, partnerships, technical consulting, or support, please contact me using the details below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF5D4037) // Deep honey-brown for excellent contrast and readability
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // WhatsApp Action Button
                    Button(
                        onClick = {
                            val cleanPhone = devWhatsApp.replace("+", "").replace(" ", "").trim()
                            val waUrl = "https://wa.me/$cleanPhone?text=Hello!%20I%20am%20interested%20in%20your%20Noor%20Bee%20app%20for%20business%20collaboration."
                            try {
                                uriHandler.openUri(waUrl)
                            } catch (e: Exception) {
                                // Fallback
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)), // WhatsApp Green
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = "WhatsApp",
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Connect via WhatsApp", color = Color.White)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Email Action Button
                    Button(
                        onClick = {
                            val emailIntent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
                                data = android.net.Uri.parse("mailto:$devEmail")
                                putExtra(android.content.Intent.EXTRA_SUBJECT, "Noor Bee App - Business Collaboration Inquiry")
                            }
                            try {
                                context.startActivity(emailIntent)
                            } catch (e: Exception) {
                                try {
                                    uriHandler.openUri("mailto:$devEmail?subject=Noor%20Bee%20Business%20Inquiry")
                                } catch (ex: Exception) {}
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3E2723)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = "Email",
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Business Email", color = Color.White)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showDeveloperDialog = false }
                ) {
                    Text("Close", color = Color(0xFF3E2723), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun NoorBeeMascot(modifier: Modifier = Modifier, rotationDegrees: Float = 0f) {
    AnimatedNoorBeeMascot(modifier = modifier, isCelebrating = false, speedMultiplier = 1.0f)
}


private fun Modifier.graphicsLayerAlpha(a: Float): Modifier =
    this.then(Modifier.graphicsLayer { alpha = a })


@Composable
private fun WelcomeBackground(drift: Float, w: androidx.compose.ui.unit.Dp, h: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.fillMaxSize()) {
        val r = 26.dp.toPx()
        val hexW = r * 1.732f
        fun hex(cx: Float, cy: Float) {
            val path = androidx.compose.ui.graphics.Path()
            for (i in 0..5) {
                val a = Math.toRadians((60.0 * i) - 30.0)
                val x = cx + r * Math.cos(a).toFloat(); val y = cy + r * Math.sin(a).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, Honey.copy(alpha = 0.16f), style = Stroke(width = 2.dp.toPx()))
        }
        for (row in 0..2) for (col in 0..(2 - row)) {
            val off = if (row % 2 == 1) hexW / 2 else 0f
            hex(size.width - hexW * col - off - hexW / 3, r * 1.5f * row + r)
            hex(hexW * col + off + hexW / 3, size.height - r * 1.5f * row - r * 2.4f)
        }
    }
    floatingLetters.forEachIndexed { i, (ch, x) ->
        val phase = (drift + i * 0.1f) % 1f
        Text(
            text = ch,
            fontSize = (22 + (i % 3) * 8).sp,
            fontWeight = FontWeight.Bold,
            color = (if (ch[0].code < 128) Color(0xFF1565C0) else Color(0xFF2E7D32)).copy(alpha = 0.10f + 0.06f * (i % 2)),
            modifier = Modifier.offset(x = w * x - 12.dp, y = h * (1f - phase) - 20.dp)
        )
    }
}
