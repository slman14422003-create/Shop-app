package com.shopmanager.app.ui.common

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import java.io.File
import java.io.FileOutputStream

data class ReportRow(
    val primary: String,
    val secondary: String? = null,
    val value: String? = null,
    val accent: Int? = null,
    val isSection: Boolean = false
)

object ReportPdf {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 36f
    private const val BAND_H = 76f
    private const val ROW_H = 30f
    private const val ROW_H_SUB = 42f
    private const val SECTION_H = 34f
    private const val FOOTER_H = 52f
    private const val NUMBER_H = 28f

    private fun rowHeight(r: ReportRow) = when {
        r.isSection -> SECTION_H
        r.secondary != null -> ROW_H_SUB
        else -> ROW_H
    }

    private fun paint(color: Int, size: Float, bold: Boolean, align: Paint.Align) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        textAlign = align
        typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
    }

    fun create(
        context: Context,
        filePrefix: String,
        title: String,
        date: String,
        rows: List<ReportRow>,
        brandColor: Int,
        subtitle: String? = null,
        footerLabel: String? = null,
        footerValue: String? = null
    ): Uri {
        val right = PAGE_W - MARGIN
        val left = MARGIN
        val top = BAND_H + 14f
        val bottom = PAGE_H - MARGIN - NUMBER_H
        val hasFooter = footerLabel != null || footerValue != null

        val pages = ArrayList<List<ReportRow>>()
        var cur = ArrayList<ReportRow>()
        var used = top
        for (r in rows) {
            val h = rowHeight(r)
            if (cur.isNotEmpty() && used + h > bottom) {
                pages.add(cur)
                cur = ArrayList()
                used = top
            }
            cur.add(r)
            used += h
        }
        if (hasFooter && used + FOOTER_H > bottom && cur.isNotEmpty()) {
            pages.add(cur)
            cur = ArrayList()
        }
        pages.add(cur)

        val ink = Color.parseColor("#17181C")
        val muted = Color.parseColor("#7A7F8A")
        val zebra = Color.parseColor("#F4F5F7")
        val line = Color.parseColor("#E3E5E9")
        val namePaint = paint(ink, 12f, true, Paint.Align.RIGHT)
        val subPaint = paint(muted, 9.5f, false, Paint.Align.RIGHT)
        val valuePaint = paint(brandColor, 12f, true, Paint.Align.LEFT)
        val sectionPaint = paint(brandColor, 12.5f, true, Paint.Align.RIGHT)
        val sectionMeta = paint(muted, 10f, false, Paint.Align.LEFT)
        val titlePaint = paint(Color.WHITE, 20f, true, Paint.Align.RIGHT)
        val datePaint = paint(Color.argb(220, 255, 255, 255), 10f, false, Paint.Align.RIGHT)
        val subtitlePaint = paint(Color.WHITE, 11f, true, Paint.Align.LEFT)
        val numberPaint = paint(muted, 10f, false, Paint.Align.CENTER)
        val band = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = brandColor }
        val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint().apply { color = line; strokeWidth = 0.6f }

        val doc = PdfDocument()
        try {
            pages.forEachIndexed { index, pageRows ->
                val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, index + 1).create())
                val c: Canvas = page.canvas
                c.drawRect(0f, 0f, PAGE_W.toFloat(), BAND_H, band)
                c.drawText(TextUtils.ellipsize(title, titlePaint, PAGE_W - 2 * MARGIN - 120f, TextUtils.TruncateAt.END).toString(), right, 36f, titlePaint)
                c.drawText(date, right, 56f, datePaint)
                if (subtitle != null) c.drawText(subtitle, left, 56f, subtitlePaint)

                var y = top
                var zebraIndex = 0
                for (r in pageRows) {
                    val h = rowHeight(r)
                    if (r.isSection) {
                        bg.color = Color.argb(28, Color.red(brandColor), Color.green(brandColor), Color.blue(brandColor))
                        c.drawRoundRect(RectF(left, y + 2f, right, y + h - 2f), 6f, 6f, bg)
                        val meta = r.value
                        var metaW = 0f
                        if (meta != null) {
                            metaW = sectionMeta.measureText(meta) + 16f
                            c.drawText(meta, left + 8f, y + h / 2f + 4f, sectionMeta)
                        }
                        val txt = TextUtils.ellipsize(r.primary, sectionPaint, right - left - 24f - metaW, TextUtils.TruncateAt.END).toString()
                        c.drawText(txt, right - 8f, y + h / 2f + 4.5f, sectionPaint)
                        zebraIndex = 0
                    } else {
                        if (zebraIndex % 2 == 0) {
                            bg.color = zebra
                            c.drawRect(left, y, right, y + h, bg)
                        }
                        zebraIndex++
                        var valueW = 0f
                        if (r.value != null) {
                            valuePaint.color = r.accent ?: brandColor
                            valueW = valuePaint.measureText(r.value) + 16f
                            c.drawText(r.value, left + 8f, y + (if (r.secondary != null) 17f else h / 2f + 4f), valuePaint)
                        }
                        val avail = right - left - 16f - valueW
                        val name = TextUtils.ellipsize(r.primary, namePaint, avail, TextUtils.TruncateAt.END).toString()
                        c.drawText(name, right - 8f, y + (if (r.secondary != null) 17f else h / 2f + 4f), namePaint)
                        if (r.secondary != null) {
                            val sec = TextUtils.ellipsize(r.secondary, subPaint, avail, TextUtils.TruncateAt.END).toString()
                            c.drawText(sec, right - 8f, y + 32f, subPaint)
                        }
                        c.drawLine(left, y + h, right, y + h, stroke)
                    }
                    y += h
                }

                if (index == pages.lastIndex && hasFooter) {
                    bg.color = Color.argb(28, Color.red(brandColor), Color.green(brandColor), Color.blue(brandColor))
                    c.drawRoundRect(RectF(left, y + 8f, right, y + FOOTER_H), 8f, 8f, bg)
                    if (footerLabel != null) c.drawText(footerLabel, right - 10f, y + 34f, paint(ink, 13f, true, Paint.Align.RIGHT))
                    if (footerValue != null) c.drawText(footerValue, left + 10f, y + 34f, paint(brandColor, 15f, true, Paint.Align.LEFT))
                }

                c.drawText("${index + 1} / ${pages.size}", PAGE_W / 2f, PAGE_H - MARGIN + 4f, numberPaint)
                doc.finishPage(page)
            }
            val file = File(ReportFiles.dir(context), "${filePrefix}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { doc.writeTo(it) }
            return ReportFiles.uri(context, file)
        } finally {
            doc.close()
        }
    }
}
