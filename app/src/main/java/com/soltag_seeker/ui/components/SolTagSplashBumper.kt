package com.soltag_seeker.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soltag_seeker.R
import com.soltag_seeker.ui.theme.Obsidian
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Crisp reusable SolTag brand emblem for Top Bar & headers (original logo preserved!). */
@Composable
fun SolTagBrandMark(size: Dp = 30.dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF141B29), Color(0xFF06080C)),
                ),
            )
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "SolTag Logo",
            modifier = Modifier.fillMaxSize().scale(1.26f),
        )
    }
}

/**
 * Luxury Minimalist Launch Bumper (1.75s, tap anywhere to skip).
 * Matte Obsidian Deep canvas, hairline titanium emblem rim, precision mint laser sweep,
 * and official SolTag tagline: "EVERY PRICE. EVERY RAIL. ONE TAP."
 */
@Composable
fun SolTagSplashBumper(
    visible: Boolean,
    onFinished: () -> Unit,
) {
    val emblemScale = remember { Animatable(0.84f) }
    val emblemAlpha = remember { Animatable(0f) }
    val laserProgress = remember { Animatable(0f) }
    val pulseProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        launch { emblemAlpha.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
        launch { emblemScale.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
        launch {
            delay(160)
            pulseProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
        launch {
            delay(240)
            laserProgress.animateTo(1f, tween(620, easing = LinearEasing))
        }
        launch {
            delay(460)
            textAlpha.animateTo(1f, tween(440, easing = FastOutSlowInEasing))
        }
        delay(1750)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(320, easing = FastOutSlowInEasing)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF0E1522), Obsidian, Color(0xFF030407)),
                    ),
                )
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) { onFinished() },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier.size(172.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Single refined radar pulse ring (Monochrome Mint + Titanium)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val p = pulseProgress.value
                        if (p > 0f && p < 1f) {
                            val r = (size.minDimension * 0.30f) + (size.minDimension * 0.20f * p)
                            drawCircle(
                                color = SolanaEmerald.copy(alpha = (1f - p) * 0.45f),
                                radius = r,
                                style = Stroke(width = 2.2f),
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = (1f - p) * 0.16f),
                                radius = r * 0.85f,
                                style = Stroke(width = 1.4f),
                            )
                        }
                    }

                    // SolTag Brand Emblem framed with hairline titanium border
                    Box(
                        modifier = Modifier
                            .size(112.dp)
                            .scale(emblemScale.value)
                            .alpha(emblemAlpha.value)
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF151C2B), Color(0xFF070A10)),
                                ),
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.24f),
                                        SolanaEmerald.copy(alpha = 0.35f),
                                        Color.White.copy(alpha = 0.08f),
                                    ),
                                ),
                                shape = RoundedCornerShape(28.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "SolTag Emblem",
                            modifier = Modifier.fillMaxSize().scale(1.22f),
                        )

                        // Precision hairline scan laser sweep
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val lp = laserProgress.value
                            if (lp > 0.02f && lp < 0.98f) {
                                val y = size.height * lp
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color.Transparent, SolanaEmerald, Color.White, SolanaEmerald, Color.Transparent),
                                    ),
                                    start = Offset(12f, y),
                                    end = Offset(size.width - 12f, y),
                                    strokeWidth = 3f,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.alpha(textAlpha.value),
                ) {
                    Text(
                        text = "SolTag",
                        color = TextPrimary,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "EVERY PRICE. EVERY RAIL. ONE TAP.",
                        color = SolanaEmerald,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.4.sp,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 34.dp)
                    .alpha(textAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CoinGeckoAttributionPill()
                Text(
                    text = "SOLANA SEEKER NATIVE",
                    color = TextMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.2.sp,
                )
            }
        }
    }
}
