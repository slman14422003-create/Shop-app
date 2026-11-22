package com.shopmanager.app.ui.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

class ImageRow(val height: Float, val draw: (Canvas, Float) -> Unit)

object ReportImagePages {

    const val MAX_PX = 4096
    const val WIDTH = 1080

    fun render(
        context: Context,
        prefix: String,
        background: Int,
        headerHeight: Float,
        topGap: Float,
        bottomPad: Float,
        rows: List<ImageRow>,
        footer: ImageRow?,
        drawHeader: (Canvas) -> Unit
    ): List<Uri> {
        val scale = ReportScale.factor(context)
        val avail = MAX_PX / scale - headerHeight - topGap - bottomPad
        val pages = ArrayList<List<ImageRow>>()
        var cur = ArrayList<ImageRow>()
        var used = 0f
        for (r in rows) {
            if (cur.isNotEmpty() && used + r.height > avail) {
                pages.add(cur)
                cur = ArrayList()
                used = 0f
            }
            cur.add(r)
            used += r.height
        }
        if (footer != null && cur.isNotEmpty() && used + footer.height > avail) {
            pages.add(cur)
            cur = ArrayList()
        }
        pages.add(cur)

        val dir = ReportFiles.dir(context)
        val stamp = System.currentTimeMillis()
        val uris = ArrayList<Uri>()
        pages.forEachIndexed { index, pageRows ->
            val last = index == pages.lastIndex
            var height = headerHeight + topGap + bottomPad
            for (r in pageRows) height += r.height
            if (last && footer != null) height += footer.height
            val w = (WIDTH * scale).toInt()
            val h = (height * scale).toInt().coerceIn(1, MAX_PX)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(bitmap)
                canvas.scale(scale, scale)
                canvas.drawColor(background)
                drawHeader(canvas)
                var y = headerHeight + topGap
                for (r in pageRows) {
                    r.draw(canvas, y)
                    y += r.height
                }
                if (last && footer != null) footer.draw(canvas, y)
                val suffix = if (pages.size > 1) "_${index + 1}" else ""
                val file = File(dir, "${prefix}_$stamp$suffix.png")
                FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
                uris.add(ReportFiles.uri(context, file))
            } finally {
                bitmap.recycle()
            }
        }
        return uris
    }
}
