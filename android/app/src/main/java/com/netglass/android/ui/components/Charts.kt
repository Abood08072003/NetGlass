package com.netglass.android.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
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
) {
    val pal = LocalNetGlassPalette.current
    var selectedIdx by remember { mutableIntStateOf(-1) }
    val maxVal = remember(points) {
        max(1L, points.maxOfOrNull { it.rx + it.tx } ?: 1L).toFloat()
    }
    val sel = points.getOrNull(selectedIdx)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (sel != null) "${sel.label}  ↓${NetGlassApi.fmtBytes(sel.rx)}  ↑${NetGlassApi.fmtBytes(sel.tx)}" else "",
                color = pal.accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = NetGlassApi.fmtBytes(maxVal.toLong()),
                color = pal.textDim,
                fontSize = 11.sp,
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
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
            val barW = (slotW * 0.62f).coerceAtLeast(3f)
            val gap = (slotW - barW) / 2f
            val r = pal.barRadiusDp.dp.toPx()

            // Subtle baseline grid lines
            for (g in 1..3) {
                val y = size.height * (g / 4f)
                drawLine(
                    color = pal.cardBorder.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
            }

            points.forEachIndexed { idx, pt ->
                val x = idx * slotW + gap
                val total = (pt.rx + pt.tx).toFloat()
                val totalH = (total / maxVal) * (size.height - 4f)
                val ulH = if (total > 0f) (pt.tx.toFloat() / total) * totalH else 0f
                val dlH = (totalH - ulH).coerceAtLeast(0f)

                // Track background
                drawRoundRect(
                    color = pal.cardBorder.copy(alpha = 0.16f),
                    topLeft = Offset(x, 0f),
                    size = Size(barW, size.height),
                    cornerRadius = CornerRadius(r, r),
                )

                val alpha = if (selectedIdx == -1 || selectedIdx == idx) 1f else 0.42f
                if (dlH > 0f) {
                    drawRoundRect(
                        color = pal.dlColor.copy(alpha = alpha),
                        topLeft = Offset(x, size.height - totalH),
                        size = Size(barW, dlH),
                        cornerRadius = CornerRadius(r, r),
                    )
                }
                if (ulH > 0f) {
                    drawRoundRect(
                        color = pal.ulColor.copy(alpha = alpha),
                        topLeft = Offset(x, size.height - ulH),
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
                Text(points.first().label, color = pal.textDim, fontSize = 10.sp)
                Text(points[points.size / 2].label, color = pal.textDim, fontSize = 10.sp)
                Text(points.last().label, color = pal.textDim, fontSize = 10.sp)
            }
        }
    }
}

@Composable
fun UsageDonutRing(
    rx: Long,
    tx: Long,
    sizeDp: Dp = 104.dp,
) {
    val pal = LocalNetGlassPalette.current
    val total = (rx + tx).coerceAtLeast(0L)
    val (numStr, unitStr) = NetGlassApi.fmtBytesParts(total)
    val dlSweep = if (total > 0L) (rx.toFloat() / total.toFloat()) * 360f else 0f
    val ulSweep = if (total > 0L) (360f - dlSweep) else 0f

    Box(modifier = Modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val strokeW = 10.dp.toPx()
            drawArc(
                color = pal.cardBorder,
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
            Text(numStr, color = pal.text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Text(unitStr, color = pal.textDim, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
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

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            Text(NetGlassApi.fmtSpeed(maxBps.toLong()), color = pal.textDim, fontSize = 11.sp)
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(145.dp),
        ) {
            for (g in 1..3) {
                val y = size.height * (g / 4f)
                drawLine(
                    color = pal.cardBorder.copy(alpha = 0.45f),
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
                        listOf(color.copy(alpha = 0.30f), color.copy(alpha = 0.02f)),
                    ),
                )
                drawPath(
                    path = linePath,
                    color = color,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }

            drawSeries(pal.dlColor) { it.rxBps }
            drawSeries(pal.ulColor) { it.txBps }
        }
    }
}
