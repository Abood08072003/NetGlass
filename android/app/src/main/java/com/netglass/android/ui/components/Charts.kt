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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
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
    chartHeight: Dp = 148.dp,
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
        // Legend + Peak Pill row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showLegend && sel == null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(pal.dlColor))
                        Text(if (ar) "تحميل" else "DL", color = pal.textDim, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(pal.ulColor))
                        Text(if (ar) "رفع" else "UL", color = pal.textDim, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                }
            } else {
                Text(
                    text = if (sel != null) NetGlassApi.ltr("${sel.label}  ↓${NetGlassApi.fmtBytesCompact(sel.rx)}  ↑${NetGlassApi.fmtBytesCompact(sel.tx)}") else "",
                    color = pal.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }

            Surface(
                color = pal.accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(99.dp),
            ) {
                Text(
                    text = NetGlassApi.fmtBytesCompact(maxVal.toLong()),
                    color = pal.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        // Strictly LTR chart + time axis so 00:00 -> 12:00 -> 23:00 never reverses in RTL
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
                val barW = (slotW * 0.64f).coerceAtLeast(3f)
                val gap = (slotW - barW) / 2f
                val r = pal.barRadiusDp.dp.toPx()

                for (g in 1..3) {
                    val y = size.height * (g / 4f)
                    drawLine(
                        color = pal.cardBorder.copy(alpha = 0.35f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                    )
                }

                points.forEachIndexed { idx, pt ->
                    val x = idx * slotW + gap
                    val total = (pt.rx + pt.tx).toFloat()
                    val totalH = if (total > 0f) ((total / maxVal) * (size.height - 4f)).coerceAtLeast(3f) else 0f
                    val dlH = if (total > 0f) (pt.rx.toFloat() / total) * totalH else 0f
                    val ulH = (totalH - dlH).coerceAtLeast(0f)

                    // Subtle empty slot rail
                    drawRoundRect(
                        color = pal.cardBorder.copy(alpha = 0.14f),
                        topLeft = Offset(x, 0f),
                        size = Size(barW, size.height),
                        cornerRadius = CornerRadius(r, r),
                    )

                    val alpha = if (selectedIdx == -1 || selectedIdx == idx) 1f else 0.36f
                    // Download on bottom, Upload stacked cleanly on top (matching Stitch)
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

            if (points.size >= 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(points.first().label, color = pal.textDim, fontSize = 11.sp, maxLines = 1)
                    Text(points[points.size / 2].label, color = pal.textDim, fontSize = 11.sp, maxLines = 1)
                    Text(points.last().label, color = pal.textDim, fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun UsageDonutRing(
    rx: Long,
    tx: Long,
    sizeDp: Dp = 96.dp,
) {
    val pal = LocalNetGlassPalette.current
    val total = (rx + tx).coerceAtLeast(0L)
    val (numStr, unitStr) = NetGlassApi.fmtBytesParts(total)
    val dlSweep = if (total > 0L) (rx.toFloat() / total.toFloat()) * 360f else 0f
    val ulSweep = if (total > 0L) (360f - dlSweep) else 0f

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = Modifier.size(sizeDp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
                val strokeW = 9.dp.toPx()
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
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    numStr,
                    color = pal.text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    unitStr,
                    color = pal.textDim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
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
