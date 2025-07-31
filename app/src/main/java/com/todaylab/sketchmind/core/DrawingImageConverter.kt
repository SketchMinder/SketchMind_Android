package com.todaylab.sketchmind.core

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.ui.graphics.toArgb
import com.google.firebase.crashlytics.buildtools.reloc.org.apache.commons.io.output.ByteArrayOutputStream
import com.todaylab.sketchmind.ui.model.PathData

fun bitmapToByteArray(bitmap: Bitmap): ByteArray {
    val stream = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    return stream.toByteArray()
}


fun generateBitmapFromPaths(
    paths: List<PathData>,
    width: Int,
    height: Int
): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)

    paths.forEach { pathData ->
        val paint = Paint().apply {
            color = pathData.color.toArgb()
            strokeWidth = pathData.strokeWidth
            style = Paint.Style.STROKE
            isAntiAlias = true
            strokeCap = Paint.Cap.ROUND
        }

        val path = android.graphics.Path().apply {
            val pts = pathData.points
            if (pts.isNotEmpty()) {
                moveTo(pts[0].x, pts[0].y)
                for (i in 1 until pts.size) {
                    lineTo(pts[i].x, pts[i].y)
                }
            }
        }

        canvas.drawPath(path, paint)
    }

    return bitmap
}
