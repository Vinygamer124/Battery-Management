@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiep.batterymanager.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hiep.batterymanager.data.Sample

fun <T> List<T>.downsample(max: Int): List<T> {
    if (size <= max) return this
    val step = size.toFloat() / max
    return List(max) { this[(it * step).toInt().coerceAtMost(size - 1)] }
}

@Composable
fun LineChart(
    xs: List<Long>,
    ys: List<Float>,
    color: Color,
    modifier: Modifier = Modifier,
    fixedMin: Float? = null,
    fixedMax: Float? = null
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        val n = xs.size
        if (n < 2 || ys.size != n) return@Canvas
        val minX = xs.first()
        val maxX = xs.last()
        if (maxX <= minX) return@Canvas
        var lo = fixedMin ?: ys.min()
        var hi = fixedMax ?: ys.max()
        if (hi - lo < 1f) hi = lo + 1f
        if (fixedMin == null) {
            val pad = (hi - lo) * 0.1f
            lo -= pad
        }
        if (fixedMax == null) {
            val pad = (hi - lo) * 0.1f
            hi += pad
        }
        for (g in 0..2) {
            val y = size.height * g / 2f
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
        val path = Path()
        var lastX = 0f
        var lastY = 0f
        for (i in 0 until n) {
            val x = size.width * (xs[i] - minX).toFloat() / (maxX - minX).toFloat()
            val y = size.height * (1f - (ys[i] - lo) / (hi - lo))
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            lastX = x
            lastY = y
        }
        drawPath(
            path, color,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawCircle(color, radius = 4.dp.toPx(), center = Offset(lastX, lastY))
    }
}

@Composable
fun ChartCard(
    title: String,
    samples: List<Sample>,
    color: Color,
    fixedMin: Float? = null,
    fixedMax: Float? = null,
    valueOf: (Sample) -> Float
) {
    val pts = remember(samples) { samples.downsample(300) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            if (pts.size < 2) {
                Text(
                    "Chưa đủ dữ liệu để vẽ biểu đồ.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val ys = pts.map(valueOf)
                Text(
                    fmtF(ys.min()) + "  –  " + fmtF(ys.max()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LineChart(
                    xs = pts.map { it.ts },
                    ys = ys,
                    color = color,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    fixedMin = fixedMin,
                    fixedMax = fixedMax
                )
            }
        }
    }
}
