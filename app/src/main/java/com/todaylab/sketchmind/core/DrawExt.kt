package com.todaylab.sketchmind.core

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.todaylab.sketchmind.ui.model.PathData

fun DrawScope.drawPathFromPoints(pathData: PathData) {
    val points = pathData.points
    if (points.size < 2) return

    for (i in 0 until points.size - 1) {
        drawLine(
            color = pathData.color,
            start = points[i],
            end = points[i + 1],
            strokeWidth = pathData.strokeWidth,
            cap = StrokeCap.Round
        )
    }
}