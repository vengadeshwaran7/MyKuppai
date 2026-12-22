package com.example.ui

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
import com.example.ui.theme.StreamCompostColor
import com.example.ui.theme.StreamEwasteColor
import com.example.ui.theme.StreamHazardColor
import com.example.ui.theme.StreamRecyclingColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DeepObsidianTop = Color(0xFF031009)
private val DeepEmeraldCore = Color(0xFF0B2B1A)
private val DeepObsidianBottom = Color(0xFF020A05)
private val MintGlow = Color(0xFF34D399)
private val GoldFlare = Color(0xFFFBBF24)
private val WarmCreamText = Color(0xFFF8FAFC)

@Composable
fun BrandIntroScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Choreographed animation timeline
    val logoScale = remember { Animatable(0.32f) }
    val logoAlpha = remember { Animatable(0f) }
    val shockwavePrimary = remember { Animatable(0f) }
    val shockwaveSecondary = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }
    val glintSweep = remember { Animatable(-0.6f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(32f) }
    val letterTracking = remember { Animatable(6.5f) }
    val ribbonProgress = remember { Animatable(0f) }
    val taglineAlpha = remember { Animatable(0f) }
    val exitFade = remember { Animatable(1f) }

    val infiniteTransition = rememberInfiniteTransition(label = "brand_aurora")
    val haloRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_rotation"
    )

    // Launch sonobranding audio jingle once on screen mount & clean up on dispose
    DisposableEffect(Unit) {
        BrandSonoPlayer.playJingle()
        onDispose {
            BrandSonoPlayer.stop()
        }
    }

    LaunchedEffect(Unit) {
        // Stage 1: Rapid convergence & spring emblem lock synced to 0.38s sub-drop
        launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        // Stage 2: Shockwaves & gold particle burst at impact moment (340ms)
        delay(320)
        launch {
            shockwavePrimary.animateTo(1f, tween(durationMillis = 950, easing = FastOutSlowInEasing))
        }
        launch {
            delay(130)
            shockwaveSecondary.animateTo(1f, tween(durationMillis = 1050, easing = FastOutSlowInEasing))
        }
        launch {
            burstProgress.animateTo(1f, tween(durationMillis = 1250, easing = FastOutSlowInEasing))
        }
        launch {
            delay(180)
            glintSweep.animateTo(1.6f, tween(durationMillis = 820, easing = FastOutSlowInEasing))
        }

        // Stage 3: Kinetic brand wordmark + 4-stream civic ribbon + bilingual tagline
        delay(220)
        launch {
            titleAlpha.animateTo(1f, tween(durationMillis = 480))
        }
        launch {
            titleOffsetY.animateTo(0f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
        launch {
            letterTracking.animateTo(0.8f, tween(durationMillis = 680, easing = FastOutSlowInEasing))
        }
        launch {
            delay(180)
            ribbonProgress.animateTo(1f, tween(durationMillis = 620, easing = FastOutSlowInEasing))
        }
        launch {
            delay(280)
            taglineAlpha.animateTo(1f, tween(durationMillis = 520))
        }

        // Hold for full sonobranding chime resonance, then exit smoothly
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
                    colors = listOf(DeepEmeraldCore, DeepObsidianTop, DeepObsidianBottom),
                    radius = 1400f
                )
            )
            .testTag("brand_splash_root")
    ) {
        // Mass-effect atmospheric rays, shockwaves, orbiting arc, and gold burst particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.43f)
            val minDim = minOf(size.width, size.height)

            // Rotating cinematic light cones behind emblem
            rotate(degrees = haloRotation, pivot = center) {
                for (ray in 0 until 6) {
                    val angle = ray * 60f
                    rotate(degrees = angle, pivot = center) {
                        drawLine(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    MintGlow.copy(alpha = 0.14f * logoAlpha.value),
                                    GoldFlare.copy(alpha = 0.06f * logoAlpha.value),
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

            // Soft radial aura behind crest
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        MintGlow.copy(alpha = 0.34f * logoAlpha.value),
                        GoldFlare.copy(alpha = 0.12f * logoAlpha.value),
                        Color.Transparent
                    ),
                    center = center,
                    radius = minDim * 0.45f
                ),
                radius = minDim * 0.45f,
                center = center
            )

            // Shockwave Ring 1 (Gold impact flare)
            val sw1 = shockwavePrimary.value
            if (sw1 > 0f && sw1 < 1f) {
                val radius = minDim * (0.18f + sw1 * 0.68f)
                drawCircle(
                    color = GoldFlare.copy(alpha = (1f - sw1) * 0.72f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = (10.dp.toPx() * (1f - sw1)).coerceAtLeast(1.5f))
                )
            }

            // Shockwave Ring 2 (Electric emerald mass wave)
            val sw2 = shockwaveSecondary.value
            if (sw2 > 0f && sw2 < 1f) {
                val radius = minDim * (0.15f + sw2 * 0.78f)
                drawCircle(
                    color = MintGlow.copy(alpha = (1f - sw2) * 0.60f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = (7.dp.toPx() * (1f - sw2)).coerceAtLeast(1f))
                )
            }

            // Orbiting energy arc framing the logo crest
            val arcRadius = minDim * 0.275f
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color.Transparent,
                        MintGlow.copy(alpha = 0.75f * logoAlpha.value),
                        GoldFlare.copy(alpha = 0.90f * logoAlpha.value),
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

            // 18 radiating gold & emerald particles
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
                    val color = if (i % 2 == 0) GoldFlare else MintGlow
                    drawCircle(
                        color = color.copy(alpha = particleAlpha * 0.85f),
                        radius = dotRadius,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // Main center logo crest + kinetic typography
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.weight(0.75f))

            // 3D studio logo crest with spring scale & diagonal specular light sweep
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
                                GoldFlare.copy(alpha = 0.9f),
                                MintGlow.copy(alpha = 0.85f),
                                GoldFlare.copy(alpha = 0.9f)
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
                                        GoldFlare.copy(alpha = 0.25f),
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
                    painter = painterResource(id = R.drawable.img_brand_splash_logo_1797566960069),
                    contentDescription = lStr(R.string.brand_splash_logo_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Kinetic Brand Wordmark
            Text(
                text = lStr(R.string.app_name),
                style = TextStyle(
                    brush = Brush.linearGradient(
                        colors = listOf(WarmCreamText, MintGlow.copy(alpha = 0.92f), GoldFlare)
                    ),
                    fontSize = 40.sp,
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

            // 4-Stream SWM Civic Accent Bar expanding outward from center
            Row(
                modifier = Modifier
                    .width((168.dp * ribbonProgress.value).coerceAtLeast(1.dp))
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .alpha(ribbonProgress.value),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(StreamCompostColor))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(StreamRecyclingColor))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(StreamHazardColor))
                Box(modifier = Modifier.weight(1f).fillMaxSize().background(StreamEwasteColor))
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = lStr(R.string.brand_splash_tagline),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = WarmCreamText.copy(alpha = 0.94f),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(taglineAlpha.value)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, MintGlow.copy(alpha = 0.35f)),
                modifier = Modifier.alpha(taglineAlpha.value)
            ) {
                Text(
                    text = lStr(R.string.brand_splash_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = MintGlow,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Spacer(modifier = Modifier.weight(1f))
        }
    }
}
