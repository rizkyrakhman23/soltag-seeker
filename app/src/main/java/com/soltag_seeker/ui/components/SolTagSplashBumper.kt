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
import com.soltag_seeker.ui.theme.SkyCyan
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.SolanaPurple
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Crisp reusable SolTag brand emblem for Top Bar & headers. */
@Composable
fun SolTagBrandMark(size: Dp = 30.dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.26f))
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF16223A), Color(0xFF060A12)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = "SolTag Logo",
            modifier = Modifier.fillMaxSize().scale(1.28f),
        )
    }
}

/**
 * Cinematic 60fps Launch Bumper (1.9s) played once on cold app launch.
 * Features expanding radar pulse, emblem scale-in, neon laser sweep,
 * crisp wordmark reveal, and smooth fade-out into the live terminal.
 * Tapping anywhere skips immediately.
 */
@Composable
fun SolTagSplashBumper(
    visible: Boolean,
    onFinished: () -> Unit,
) {
    val emblemScale = remember { Animatable(0.72f) }
    val emblemAlpha = remember { Animatable(0f) }
    val laserProgress = remember { Animatable(0f) }
    val pulseProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        launch {
            emblemAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            emblemScale.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            delay(180)
            pulseProgress.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
        launch {
            delay(280)
            laserProgress.animateTo(1f, tween(700, easing = LinearEasing))
        }
        launch {
            delay(520)
            textAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        }
        delay(1900)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(380, easing = FastOutSlowInEasing)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF101B32), Obsidian, Color(0xFF04070D)),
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
                    modifier = Modifier.size(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    // Expanding NFC / Scanner Pulse Ring + Laser Sweep
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val p = pulseProgress.value
                        if (p > 0f && p < 1f) {
                            val r = (size.minDimension * 0.28f) + (size.minDimension * 0.22f * p)
                            drawCircle(
                                color = SolanaEmerald.copy(alpha = (1f - p) * 0.55f),
                                radius = r,
                                style = Stroke(width = 3.5f),
                            )
                            drawCircle(
                                color = SolanaPurple.copy(alpha = (1f - p) * 0.35f),
                                radius = r * 0.82f,
                                style = Stroke(width = 2.5f),
                            )
                        }
                    }

                    // SolTag Brand Emblem
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .scale(emblemScale.value)
                            .alpha(emblemAlpha.value)
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFF182742), Color(0xFF060A12)),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_foreground),
                            contentDescription = "SolTag Emblem",
                            modifier = Modifier.fillMaxSize().scale(1.22f),
                        )

                        // Neon Scan Laser Sweeping Once Across Emblem
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val lp = laserProgress.value
                            if (lp > 0.02f && lp < 0.98f) {
                                val y = size.height * lp
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        listOf(Color.Transparent, SolanaEmerald, SkyCyan, Color.Transparent),
                                    ),
                                    start = Offset(10f, y),
                                    end = Offset(size.width - 10f, y),
                                    strokeWidth = 4.5f,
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
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.5.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "SCAN  •  SPLIT  •  X-RAY",
                        color = SolanaEmerald,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                    )
                }
            }

            // Bottom subtle footer stamp
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 32.dp)
                    .alpha(textAlpha.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CoinGeckoAttributionPill()
                Text(
                    text = "SOLANA SEEKER NATIVE",
                    color = TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp,
                )
            }
        }
    }
}
