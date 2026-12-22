package com.example.admin

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.BrandSonoPlayer
import com.example.ui.i18n.lStr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val CommandMidnightTop = Color(0xFF061120)
private val CommandNavyCore = Color(0xFF0E2944)
private val CommandObsidianBottom = Color(0xFF030812)
private val EmeraldGlow = Color(0xFF34D399)
private val RoyalGold = Color(0xFFFBBF24)
private val CyanPulse = Color(0xFF38BDF8)
private val CreamWhite = Color(0xFFF8FAFC)

@Composable
fun AdminBrandIntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val logoScale = remember { Animatable(0.32f) }
    val logoAlpha = remember { Animatable(0f) }
    val shockwavePrimary = remember { Animatable(0f) }
    val shockwaveSecondary = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }
    val glintSweep = remember { Animatable(-0.6f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(32f) }
    val letterTracking = remember { Animatable(5.5f) }
    val ribbonProgress = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }
    val exitFade = remember { Animatable(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "admin_brand_aurora")
    val haloRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "admin_halo_rotation"
    )

    DisposableEffect(Unit) {
        BrandSonoPlayer.playJingle()
        onDispose {
            BrandSonoPlayer.stop()
        }
    }

    LaunchedEffect(Unit) {
        launch { logoAlpha.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing)) }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        delay(320)
        launch { shockwavePrimary.animateTo(1f, tween(durationMillis = 950, easing = FastOutSlowInEasing)) }
        launch {
            delay(130)
            shockwaveSecondary.animateTo(1f, tween(durationMillis = 1050, easing = FastOutSlowInEasing))
        }
        launch { burstProgress.animateTo(1f, tween(durationMillis = 1250, easing = FastOutSlowInEasing)) }
        launch {
            delay(180)
            glintSweep.animateTo(1.6f, tween(durationMillis = 820, easing = FastOutSlowInEasing))
        }

        delay(220)
        launch { titleAlpha.animateTo(1f, tween(durationMillis = 480)) }
        launch { titleOffsetY.animateTo(0f, tween(durationMillis = 520, easing = FastOutSlowInEasing)) }
        launch { letterTracking.animateTo(0.6f, tween(durationMillis = 680, easing = FastOutSlowInEasing)) }
        launch {
            delay(180)
            ribbonProgress.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
        }
        launch {
            delay(280)
            taglineAlpha.animateTo(1f, tween(durationMillis = 520))
        }

        delay(2150)
        exitFade.animateTo(0f, tween(durationMillis = 320))
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitFade.value }
            .background(
                Brush.radialGradient(
                    colors = listOf(CommandNavyCore, CommandMidnightTop, CommandObsidianBottom),
                    radius = 1400f
                )
            )
            .testTag("admin_brand_splash_root")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.43f)
            val minDim = minOf(size.width, size.height)

            rotate(degrees = haloRotation, pivot = center) {
                for (ray in 0 until 6) {
                    val angle = ray * 60f
                    rotate(degrees = angle, pivot = center) {
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    EmeraldGlow.copy(alpha = 0.14f * logoAlpha.value),
                                    RoyalGold.copy(alpha = 0.08f * logoAlpha.value),
                                    Color.Transparent
                                ),
                                start = center,
                                end = Offset(center.x, center.y - minDim * 0.68f)
                            ),
                            start = center,
                            end = Offset(center.x, center.y - minDim * 0.68f),
                            strokeWidth = minDim * 0.09f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EmeraldGlow.copy(alpha = 0.34f * logoAlpha.value),
                        RoyalGold.copy(alpha = 0.14f * logoAlpha.value),
                        Color.Transparent
                    ),
                    center = center,
                    radius = minDim * 0.45f
                ),
                radius = minDim * 0.45f,
                center = center
            )

            val sw1 = shockwavePrimary.value
            if (sw1 > 0f && sw1 < 1f) {
                drawCircle(
                    color = RoyalGold.copy(alpha = (1f - sw1) * 0.72f),
                    radius = minDim * (0.18f + sw1 * 0.68f),
                    center = center,
                    style = Stroke(width = (10.dp.toPx() * (1f - sw1)).coerceAtLeast(1.5f))
                )
            }

            val sw2 = shockwaveSecondary.value
            if (sw2 > 0f && sw2 < 1f) {
                drawCircle(
                    color = EmeraldGlow.copy(alpha = (1f - sw2) * 0.60f),
                    radius = minDim * (0.15f + sw2 * 0.78f),
                    center = center,
                    style = Stroke(width = (7.dp.toPx() * (1f - sw2)).coerceAtLeast(1f))
                )
            }

            val arcRadius = minDim * 0.275f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        CyanPulse.copy(alpha = 0.75f * logoAlpha.value),
                        RoyalGold.copy(alpha = 0.92f * logoAlpha.value),
                        Color.Transparent
                    ),
                    center = center
                ),
                startAngle = haloRotation * 1.4f,
                sweepAngle = 210f,
                useCenter = false,
                topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                size = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            val burst = burstProgress.value
            if (burst > 0f && burst < 1f) {
                val particleAlpha = (1f - burst).coerceIn(0f, 1f)
                for (i in 0 until 18) {
                    val theta = (i * (2.0 * PI / 18.0)) + 0.18
                    val speedFactor = if (i % 2 == 0) 0.56f else 0.42f
                    val dist = minDim * (0.19f + burst * speedFactor)
                    val px = center.x + (cos(theta) * dist).toFloat()
                    val py = center.y + (sin(theta) * dist).toFloat()
                    val dotRadius = ((if (i % 3 == 0) 4.5f else 2.8f).dp.toPx()) * (1f - burst * 0.55f)
                    drawCircle(
                        color = (if (i % 2 == 0) RoyalGold else EmeraldGlow).copy(alpha = particleAlpha * 0.85f),
                        radius = dotRadius,
                        center = Offset(px, py)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.weight(0.75f))

            Box(
                modifier = Modifier
                    .size(204.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                        alpha = logoAlpha.value
                    }
                    .clip(CircleShape)
                    .border(
                        width = 2.5.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                RoyalGold.copy(alpha = 0.92f),
                                EmeraldGlow.copy(alpha = 0.85f),
                                RoyalGold.copy(alpha = 0.92f)
                            )
                        ),
                        shape = CircleShape
                    )
                    .drawWithContent {
                        drawContent()
                        val sweepPos = glintSweep.value
                        if (sweepPos in -0.55f..1.55f) {
                            val startX = size.width * sweepPos
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.42f),
                                        RoyalGold.copy(alpha = 0.25f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX - size.width * 0.25f, 0f),
                                    end = Offset(startX + size.width * 0.25f, size.height)
                                ),
                                blendMode = BlendMode.Screen
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_admin_splash_logo_1797569116765),
                    contentDescription = lStr(R.string.admin_brand_logo_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(26.dp))

            Text(
                text = lStr(R.string.admin_app_name),
                style = TextStyle(
                    brush = Brush.linearGradient(
                        colors = listOf(CreamWhite, EmeraldGlow.copy(alpha = 0.92f), RoyalGold)
                    ),
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = letterTracking.value.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = titleOffsetY.value
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .width((160.dp * ribbonProgress.value).coerceAtLeast(1.dp))
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .alpha(ribbonProgress.value),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(EmeraldGlow))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(RoyalGold))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(CyanPulse))
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = lStr(R.string.admin_brand_tagline),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = CreamWhite.copy(alpha = 0.94f),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(taglineAlpha.value)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.35f)),
                modifier = Modifier.alpha(taglineAlpha.value)
            ) {
                Text(
                    text = lStr(R.string.admin_brand_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldGlow,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
