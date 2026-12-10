@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)
package com.soltag_seeker.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soltag_seeker.domain.RegionalCultureEngine
import com.soltag_seeker.domain.SolTagEngine
import com.soltag_seeker.ui.theme.LocalSolTagColors

/**
 * Official CoinGecko Attribution Pill:
 * - Single tap: opens https://www.coingecko.com/en/api (per CoinGecko Attribution Guide)
 * - Long-press (Easter Egg): runs live Zero-Key Analyst Proxy proof diagnostic when wired
 */
@Composable
fun CoinGeckoAttributionPill(
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
) {
    val c = LocalSolTagColors.current
    val context = LocalContext.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .combinedClickable(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.coingecko.com/en/api")))
                    }
                },
                onLongClick = onLongPress,
            ),
        shape = RoundedCornerShape(999.dp),
        color = c.lime.copy(alpha = if (c.isDark) 0.10f else 0.14f),
        border = BorderStroke(0.5.dp, c.lime.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(c.lime),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                "Data by CoinGecko",
                color = c.lime,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** Ultra-clean, non-truncating live status indicator (adapts to Dark & Light Mode). */
@Composable
fun LiveBadge(isLive: Boolean, compact: Boolean = false, modifier: Modifier = Modifier) {
    val c = LocalSolTagColors.current
    val color = if (isLive) c.accent else c.amber
    val label = when {
        compact && isLive -> "LIVE"
        compact -> "CACHED"
        isLive -> "LIVE • CoinGecko"
        else -> "CACHED REF"
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.75.dp, color.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                label,
                color = color,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    padding: Dp = 15.dp,
    content: @Composable () -> Unit,
) {
    val c = LocalSolTagColors.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(0.5.dp, c.border, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = c.card,
        shadowElevation = if (c.isDark) 0.dp else 1.5.dp,
    ) {
        Column(modifier = Modifier.padding(padding)) { content() }
    }
}

/** Revolut / Apple-style smooth segmented capsule switcher (adapts to Dark & Light Mode). */
@Composable
fun LuxurySegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
) {
    val c = LocalSolTagColors.current
    val activeBg = accentColor ?: if (c.isDark) c.elevated else c.card
    val activeFg = when {
        accentColor != null -> if (c.isDark) Color(0xFF06080C) else Color.White
        else -> c.textPrimary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(c.surface)
            .border(0.5.dp, c.border, RoundedCornerShape(12.dp))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) activeBg else Color.Transparent)
                    .then(
                        if (selected && accentColor == null) {
                            Modifier.border(0.5.dp, c.border, RoundedCornerShape(9.dp))
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (selected) activeFg else c.textMuted,
                    fontSize = 11.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Sleek matte pill chip — borderless when inactive, subtle tinted hairline when selected. */
@Composable
fun LuxuryPillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColor: Color? = null,
) {
    val c = LocalSolTagColors.current
    val tone = selectedColor ?: c.accent
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) tone.copy(alpha = if (c.isDark) 0.16f else 0.14f) else c.elevated,
        border = if (selected) BorderStroke(0.75.dp, tone.copy(alpha = 0.7f)) else null,
    ) {
        Text(
            text = label,
            color = if (selected) tone else c.textSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

/** Auto-dismissing floating toast pill above bottom navigation bar. */
@Composable
fun FloatingStatusToast(
    message: String?,
    modifier: Modifier = Modifier,
) {
    val c = LocalSolTagColors.current
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(tween(200)) + slideInVertically { it / 2 },
        exit = fadeOut(tween(240)) + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (c.isDark) c.elevated.copy(alpha = 0.96f) else Color(0xFF0F172A),
            border = BorderStroke(0.75.dp, c.accent.copy(alpha = 0.45f)),
            shadowElevation = 8.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(c.accent),
                )
                Text(
                    text = message.orEmpty(),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Searchable 26-Currency Bottom Sheet (adapts to Dark & Light Mode). */
@Composable
fun CurrencyPickerBottomSheet(
    activeCurrency: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = LocalSolTagColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) RegionalCultureEngine.ALL_CURRENCIES
        else RegionalCultureEngine.ALL_CURRENCIES.filter {
            it.code.lowercase().contains(q) || it.name.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.card,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Select Currency (26 CoinGecko Spot Rates)",
                color = c.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search USD, IDR, JPY, KWD, EUR…", color = c.textMuted, fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = c.textMuted, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.accent,
                    unfocusedBorderColor = c.border,
                    focusedTextColor = c.textPrimary,
                    unfocusedTextColor = c.textPrimary,
                    cursorColor = c.accent,
                ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                filtered.forEach { cur ->
                    val selected = cur.code == activeCurrency
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) c.accent.copy(alpha = 0.12f) else Color.Transparent)
                            .clickable {
                                onSelect(cur.code)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(cur.flag, fontSize = 18.sp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(cur.code, color = if (selected) c.accent else c.textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(cur.name, color = c.textSecondary, fontSize = 11.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(cur.symbol.trim(), color = c.textMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            if (selected) {
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Filled.Check, contentDescription = null, tint = c.accent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    HorizontalDivider(color = c.divider, thickness = 0.5.dp)
                }
            }
        }
    }
}

@Composable
fun KpiPill(label: String, value: String, tone: Color? = null, modifier: Modifier = Modifier) {
    val c = LocalSolTagColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = c.elevated,
        border = BorderStroke(0.75.dp, c.border),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, color = c.textMuted, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
            Spacer(Modifier.height(3.dp))
            Text(
                value,
                color = tone ?: c.textPrimary,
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
    val c = LocalSolTagColors.current
    val color = when (verdict) {
        SolTagEngine.SafetyVerdict.SAFE -> c.accent
        SolTagEngine.SafetyVerdict.CAUTION -> c.amber
        SolTagEngine.SafetyVerdict.DANGER -> c.crimson
    }
    val trackColor = if (c.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = 12f, cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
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
            Text("/ 100", color = c.textSecondary, fontSize = 10.sp)
        }
    }
}

@Composable
fun SparklineChartCanvas(
    points: List<Double>,
    isPositive: Boolean,
    modifier: Modifier = Modifier,
) {
    if (points.size < 2) return
    val c = LocalSolTagColors.current
    val lineColor = if (isPositive) c.accent else c.crimson
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(c.surface)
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
                drawCircle(color = lineColor, radius = 5f, center = Offset(x, y))
            }
        }
        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.24f), Color.Transparent),
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun PulsingNfcRadarRing(modifier: Modifier = Modifier, size: Dp = 110.dp) {
    val c = LocalSolTagColors.current
    val accent = c.accent
    val transition = rememberInfiniteTransition(label = "nfc-radar")
    val scale by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Restart),
        label = "radar-scale",
    )
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Restart),
        label = "radar-alpha",
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val ctr = center
            drawCircle(color = accent.copy(alpha = alpha), radius = (size.toPx() / 2f) * scale, style = Stroke(width = 2.5f))
            drawCircle(color = accent.copy(alpha = 0.22f), radius = size.toPx() * 0.32f, style = Stroke(width = 1.5f))
            drawCircle(color = accent.copy(alpha = 0.12f), radius = size.toPx() * 0.45f, style = Stroke(width = 1.5f))
            drawCircle(color = accent, radius = 8f, center = ctr)
            drawCircle(color = Color.White, radius = 3.5f, center = ctr)
        }
    }
}

@Composable
fun RowLabelValue(label: String, value: String, valueColor: Color? = null) {
    val c = LocalSolTagColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = c.textSecondary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            color = valueColor ?: c.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
