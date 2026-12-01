package com.droidforge.imageai

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import com.caverock.androidsvg.SVG
import java.io.OutputStream

object ImageExporter {
    fun renderBitmap(svgText: String, size: Int = 1024): Bitmap {
        val svg = SVG.getFromString(svgText)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        svg.renderToCanvas(canvas, RectF(0f, 0f, size.toFloat(), size.toFloat()))
        return bitmap
    }

    fun writePng(svgText: String, output: OutputStream) {
        val bitmap = renderBitmap(svgText)
        try {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                "PNG encode failed"
            }
        } finally {
            bitmap.recycle()
        }
    }

    @Suppress("DEPRECATION")
    fun writeWebp(svgText: String, output: OutputStream) {
        val bitmap = renderBitmap(svgText)
        try {
            val format = if (android.os.Build.VERSION.SDK_INT >= 30) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.WEBP
            }
            check(bitmap.compress(format, 92, output)) { "WebP encode failed" }
        } finally {
            bitmap.recycle()
        }
    }
}
