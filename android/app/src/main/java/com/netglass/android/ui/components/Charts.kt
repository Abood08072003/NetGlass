package com.netglass.android.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netglass.android.data.NetGlassApi
import com.netglass.android.data.SpeedPoint
import com.netglass.android.data.TimelinePoint
import com.netglass.android.ui.theme.LocalNetGlassPalette
import kotlin.math.max

@Composable
fun StackedUsageBarChart(
    points: List<TimelinePoint>,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 152.dp,
    ar: Boolean = true,
    showLegend: Boolean = true,
) {
    val pal = LocalNetGlassPalette.current
    var selectedIdx by remember(points) { mutableIntStateOf(-1) }
    val maxVal = remember(points) {
        max(1L, points.maxOfOrNull { it.rx + it.tx } ?: 1L).toFloat()
    }
    val sel = points.getOrNull(selectedIdx)

    Column(modifier = modifier.fillMaxWidth()) {
        // Header row: Title / tooltip + Peak
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (sel != null) {
                Text(
                    text = NetGlassApi.ltr("${sel.label}  ↓${NetGlassApi.fmtBytesCompact(sel.rx)}  ↑${NetGlassApi.fmtBytesCompact(sel.tx)}"),
                    color = pal.accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            } else if (showLegend) {
                Text(
                    text = if (ar) "استهلاك البيانات" else "Data Usage",
                    color = pal.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
            } else {
                Text(
                    text = "",
                    fontSize = 11.sp,
                )
            }

            Text(
                text = NetGlassApi.fmtBytesCompact(maxVal.toLong()),
                color = if (pal.useGlowStyle) pal.textDim else pal.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
        }

        // Strictly LTR chart + time axis so 00:00 -> 06:00 -> 12:00 -> 18:00 -> 23:00 never flips in RTL
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight)
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            if (points.isNotEmpty()) {
                                val idx = ((offset.x / size.width) * points.size).toInt().coerceIn(0, points.lastIndex)
                                selectedIdx = if (selectedIdx == idx) -1 else idx
                            }
                        }
                    },
            ) {
                if (points.isEmpty()) return@Canvas
                val n = points.size
                val slotW = size.width / n
                val barW = (slotW * 0.60f).coerceAtLeast(3f)
                val gap = (slotW - barW) / 2f
                val r = pal.barRadiusDp.dp.toPx()

                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                for (g in 1..3) {
                    val y = size.height * (g / 4f)
                    drawLine(
                        color = pal.cardBorder.copy(alpha = 0.45f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                        pathEffect = if (pal.useGlowStyle) dashEffect else null,
                    )
                }

                points.forEachIndexed { idx, pt ->
                    val x = idx * slotW + gap
                    val total = (pt.rx + pt.tx).toFloat()
                    val totalH = if (total > 0f) ((total / maxVal) * (size.height - 4f)).coerceAtLeast(3f) else 0f
                    val dlH = if (total > 0f) (pt.rx.toFloat() / total) * totalH else 0f
                    val ulH = (totalH - dlH).coerceAtLeast(0f)

                    drawRoundRect(
                        color = pal.cardBorder.copy(alpha = if (pal.useGlowStyle) 0.16f else 0.12f),
                        topLeft = Offset(x, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = CornerRadius(r, r),
                    )

                    val alpha = if (selectedIdx == -1 || selectedIdx == idx) 1f else 0.35f
                    if (pal.useGlowStyle) {
                        // Glass Aurora / Daylight gradient stacked bars
                        if (totalH > 0f) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        pal.ulColor.copy(alpha = alpha),
                                        pal.dlColor.copy(alpha = alpha),
                                        pal.ulGradEnd.copy(alpha = alpha),
                                    ),
                                    startY = size.height - totalH,
                                    endY = size.height,
                                ),
                                topLeft = Offset(x, size.height - totalH),
                                size = Size(barW, totalH),
                                cornerRadius = CornerRadius(r, r),
                            )
                        }
                    } else {
                        if (dlH > 0f) {
                            drawRoundRect(
                                color = pal.dlColor.copy(alpha = alpha),
                                topLeft = Offset(x, size.height - dlH),
                                size = Size(barW, dlH),
                                cornerRadius = CornerRadius(r, r),
                            )
                        }
                        if (ulH > 0f) {
                            val gapPx = if (dlH > 2f && ulH > 2f) 1.5.dp.toPx() else 0f
                            val topY = (size.height - totalH - gapPx).coerceAtLeast(0f)
                            drawRoundRect(
                                color = pal.ulColor.copy(alpha = alpha),
                                topLeft = Offset(x, topY),
                                size = Size(barW, ulH),
                                cornerRadius = CornerRadius(r, r),
                            )
                        }
                    }
                }
            }

            if (points.size >= 5) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val indices = listOf(0, points.size / 4, points.size / 2, (points.size * 3) / 4, points.lastIndex)
                    indices.forEach { i ->
                        Text(points[i].label, color = pal.textDim, fontSize = 10.5.sp, maxLines = 1)
                    }
                }
            } else if (points.size >= 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(points.first().label, color = pal.textDim, fontSize = 10.5.sp, maxLines = 1)
                    Text(points.last().label, color = pal.textDim, fontSize = 10.5.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun UsageDonutRing(
    rx: Long,
    tx: Long,
    ar: Boolean = true,
    sizeDp: Dp = 114.dp,
) {
    val pal = LocalNetGlassPalette.current
    val total = (rx + tx).coerceAtLeast(0L)
    val totalText = NetGlassApi.fmtBytesCompact(total)
    val dlSweep = if (total > 0L) (rx.toFloat() / total.toFloat()) * 360f else 0f
    val ulSweep = if (total > 0L) (360f - dlSweep) else 0f

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = Modifier.size(sizeDp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(if (pal.useGlowStyle) 6.dp else 4.dp)) {
                val strokeW = 8.dp.toPx()
                if (pal.useGlowStyle) {
                    // Subtle outer concentric halo arcs (only in Glass Aurora / Glass Daylight!)
                    val haloInset = -5.dp.toPx()
                    val haloSize = Size(size.width - haloInset * 2, size.height - haloInset * 2)
                    val haloTopLeft = Offset(haloInset, haloInset)
                    drawArc(
                        color = pal.dlColor.copy(alpha = 0.25f),
                        startAngle = -140f,
                        sweepAngle = 100f,
                        useCenter = false,
                        topLeft = haloTopLeft,
                        size = haloSize,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = pal.ulColor.copy(alpha = 0.28f),
                        startAngle = 40f,
                        sweepAngle = 100f,
                        useCenter = false,
                        topLeft = haloTopLeft,
                        size = haloSize,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                    )
                    // Soft glow track
                    drawArc(
                        color = pal.cardBorder.copy(alpha = 0.55f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW + 6.dp.toPx()),
                    )
                    if (dlSweep > 0f) {
                        drawArc(
                            brush = Brush.sweepGradient(listOf(pal.ulGradEnd, pal.dlColor, pal.ulColor, pal.ulGradEnd)),
                            startAngle = -90f,
                            sweepAngle = dlSweep,
                            useCenter = false,
                            style = Stroke(width = strokeW + 3.dp.toPx(), cap = StrokeCap.Round),
                            alpha = 0.25f,
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(pal.ulGradEnd, pal.dlColor, pal.dlGradEnd, pal.ulGradEnd)),
                            startAngle = -90f,
                            sweepAngle = dlSweep,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                    if (ulSweep > 0f) {
                        drawArc(
                            brush = Brush.linearGradient(listOf(pal.dlGradEnd, pal.ulColor)),
                            startAngle = -90f + dlSweep,
                            sweepAngle = ulSweep,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                } else {
                    // Clean flat ring for Obsidian, Daylight, Bento, Telemetry, Sunset, Material You
                    drawArc(
                        color = pal.cardBorder.copy(alpha = 0.65f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW),
                    )
                    if (dlSweep > 0f) {
                        drawArc(
                            color = pal.dlColor,
                            startAngle = -90f,
                            sweepAngle = dlSweep,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                    if (ulSweep > 0f) {
                        drawArc(
                            color = pal.ulColor,
                            startAngle = -90f + dlSweep,
                            sweepAngle = ulSweep,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                }
            }
            val noPad = PlatformTextStyle(includeFontPadding = false)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    totalText,
                    color = pal.text,
                    style = TextStyle(fontSize = 14.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, platformStyle = noPad),
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    if (ar) "إجمالي الاستهلاك" else "Total Usage",
                    color = pal.textDim,
                    style = TextStyle(fontSize = 8.5.sp, lineHeight = 11.sp, fontWeight = FontWeight.Medium, platformStyle = noPad),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
fun LiveWaveChart(
    history: List<SpeedPoint>,
    modifier: Modifier = Modifier,
) {
    val pal = LocalNetGlassPalette.current
    val maxBps = remember(history) {
        max(8_000L, history.maxOfOrNull { max(it.rxBps, it.txBps) } ?: 8_000L).toFloat()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(modifier = modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(pal.dlColor))
                        Text("DL", color = pal.textDim, fontSize = 11.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(pal.ulColor))
                        Text("UL", color = pal.textDim, fontSize = 11.sp)
                    }
                }
                Text(NetGlassApi.fmtSpeed(maxBps.toLong()), color = pal.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
            ) {
                for (g in 1..3) {
                    val y = size.height * (g / 4f)
                    drawLine(
                        color = pal.cardBorder.copy(alpha = 0.4f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                    )
                }
                if (history.size < 2) return@Canvas

                val stepX = size.width / (history.size - 1).coerceAtLeast(1)

                fun drawSeries(color: Color, selector: (SpeedPoint) -> Long) {
                    val linePath = Path()
                    val fillPath = Path()
                    history.forEachIndexed { idx, pt ->
                        val x = idx * stepX
                        val y = size.height - ((selector(pt).toFloat() / maxBps) * (size.height - 8f))
                        if (idx == 0) {
                            linePath.moveTo(x, y)
                            fillPath.moveTo(x, size.height)
                            fillPath.lineTo(x, y)
                        } else {
                            linePath.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo(size.width, size.height)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.02f)),
                        ),
                    )
                    drawPath(
                        path = linePath,
                        color = color,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                drawSeries(pal.dlColor) { it.rxBps }
                drawSeries(pal.ulColor) { it.txBps }
            }
        }
    }
}
