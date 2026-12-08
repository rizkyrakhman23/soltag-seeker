package com.soltag_seeker.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.ui.theme.Amber
import com.soltag_seeker.ui.theme.CoinGeckoLime
import com.soltag_seeker.ui.theme.Crimson
import com.soltag_seeker.ui.theme.GlassBorder
import com.soltag_seeker.ui.theme.GlassCard
import com.soltag_seeker.ui.theme.SolanaEmerald
import com.soltag_seeker.ui.theme.TextMuted
import com.soltag_seeker.ui.theme.TextPrimary
import com.soltag_seeker.ui.theme.TextSecondary

@Composable
fun CoinGeckoAttributionPill(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = CoinGeckoLime.copy(alpha = 0.14f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(CoinGeckoLime),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                "Data by CoinGecko API",
                color = CoinGeckoLime,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun LiveBadge(isLive: Boolean, modifier: Modifier = Modifier) {
    val color = if (isLive) SolanaEmerald else Amber
    val label = if (isLive) "● LIVE CoinGecko API" else "CACHED REF"
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, GlassBorder, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = GlassCard,
    ) {
        Column(modifier = Modifier.padding(14.dp)) { content() }
    }
}

@Composable
fun KpiPill(label: String, value: String, tone: Color = TextPrimary, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.04f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Spacer(Modifier.height(2.dp))
            Text(
                value,
                color = tone,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun SafetyScoreGauge(
    score: Int,
    verdict: SolTagEngine.SafetyVerdict,
    modifier: Modifier = Modifier,
    size: Dp = 136.dp,
) {
    val color = when (verdict) {
        SolTagEngine.SafetyVerdict.SAFE -> SolanaEmerald
        SolTagEngine.SafetyVerdict.CAUTION -> Amber
        SolTagEngine.SafetyVerdict.DANGER -> Crimson
    }
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = 13f, cap = StrokeCap.Round)
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = stroke,
            )
            drawArc(
                color = color,
                startAngle = 135f,
                sweepAngle = 270f * (score.coerceIn(0, 100) / 100f),
                useCenter = false,
                style = stroke,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", style = MaterialTheme.typography.displaySmall, color = color)
            Text(verdict.name, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("/ 100", color = TextSecondary, fontSize = 10.sp)
        }
    }
}

/** Native Jetpack Compose 24h OHLCV Sparkline Chart drawn directly from CoinGecko / GeckoTerminal candles. */
@Composable
fun SparklineChartCanvas(
    points: List<Double>,
    isPositive: Boolean,
    modifier: Modifier = Modifier,
) {
    if (points.size < 2) return
    val lineColor = if (isPositive) SolanaEmerald else Crimson
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.03f))
            .padding(horizontal = 8.dp, vertical = 10.dp),
    ) {
        val minVal = points.minOrNull() ?: 0.0
        val maxVal = points.maxOrNull() ?: 1.0
        val range = (maxVal - minVal).takeIf { it > 0.0 } ?: 1.0
        val stepX = size.width / (points.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, v ->
            val x = idx * stepX
            val normY = ((v - minVal) / range).toFloat()
            val y = size.height - (normY * size.height)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == points.lastIndex) {
                fillPath.lineTo(x, size.height)
                fillPath.close()
                drawCircle(color = lineColor, radius = 5.5f, center = Offset(x, y))
            }
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun PulsingNfcRadarRing(modifier: Modifier = Modifier, size: Dp = 148.dp) {
    val transition = rememberInfiniteTransition(label = "nfc-radar")
    val scale by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Restart),
        label = "radar-scale",
    )
    val alpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Restart),
        label = "radar-alpha",
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val c = center
            drawCircle(color = SolanaEmerald.copy(alpha = alpha), radius = (size.toPx() / 2f) * scale, style = Stroke(width = 3f))
            drawCircle(color = SolanaEmerald.copy(alpha = 0.25f), radius = size.toPx() * 0.32f, style = Stroke(width = 2f))
            drawCircle(color = SolanaEmerald.copy(alpha = 0.12f), radius = size.toPx() * 0.45f, style = Stroke(width = 2f))
            drawCircle(color = SolanaEmerald, radius = 10f, center = c)
            drawCircle(color = Color.White, radius = 4f, center = c)
        }
    }
}

@Composable
fun RowLabelValue(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = TextSecondary, fontSize = 13.sp)
        Text(
            value,
            color = valueColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
        )
    }
}
