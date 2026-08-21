package com.camera.qrscanner.barcode.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.camera.qrscanner.barcode.ui.theme.SurfaceVariant

/**
 * Biểu đồ tròn dạng donut vẽ bằng Canvas thuần (không thêm thư viện chart) — dùng cho Stats tab
 * (docs §4.2) và biểu đồ tổng tài sản ở Accounts tab.
 */
@Composable
fun DonutChart(
    slices: List<Pair<Float, Color>>,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 28.dp,
    emptyColor: Color = SurfaceVariant,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val total = slices.sumOf { it.first.toDouble() }.toFloat()
    Box(modifier = modifier.size(160.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(width = strokeWidth.toPx())
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            val topLeft = androidx.compose.ui.geometry.Offset(stroke.width / 2, stroke.width / 2)
            if (total <= 0f) {
                drawArc(
                    color = emptyColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = stroke,
                )
            } else {
                var startAngle = -90f
                slices.forEach { (value, color) ->
                    val sweep = 360f * (value / total)
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke,
                    )
                    startAngle += sweep
                }
            }
        }
        content()
    }
}
