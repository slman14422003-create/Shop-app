package com.shopmanager.app.ui.materials

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import com.shopmanager.app.ui.common.AppSettingsState
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.ImageRow
import com.shopmanager.app.ui.common.ReportImagePages
import com.shopmanager.app.ui.common.ReportPdf
import com.shopmanager.app.ui.common.ReportRow
import com.shopmanager.app.util.DateFormats
import java.util.Date
import java.util.Locale
import kotlin.math.abs

internal object ChangedPricesImage {

    private const val WIDTH = 1080
    private const val PAD = 48f
    private const val HEADER_H = 250f
    private const val ROW_H = 190f
    private const val ROW_GAP = 16f
    private const val RADIUS = 28f

    fun generate(context: Context, items: List<ChangedPriceItem>, brandColor: Int): Uri =
        generateAll(context, items, brandColor).first()

    fun generateAll(context: Context, items: List<ChangedPriceItem>, brandColor: Int): List<Uri> {
        val currency = AppSettingsState.currencySymbol
        fun text(color: Int, size: Float, bold: Boolean, align: Paint.Align) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textSize = size; textAlign = align
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }
        val ink = Color.parseColor("#17181C")
        val muted = Color.parseColor("#7A7F8A")
        val red = Color.parseColor("#E5383B")
        val green = Color.parseColor("#2E9E5B")
        val right = WIDTH - PAD
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val namePaint = text(ink, 42f, true, Paint.Align.RIGHT)
        val oldNewPaint = text(muted, 32f, false, Paint.Align.RIGHT)
        val sellPaint = text(brandColor, 36f, true, Paint.Align.RIGHT)
        val deltaPaint = text(ink, 36f, true, Paint.Align.LEFT)

        val rows = ArrayList<ImageRow>()
        if (items.isEmpty()) {
            rows.add(ImageRow(160f) { canvas, y ->
                canvas.drawText("لا توجد أسعار متغيّرة ضمن موادك", WIDTH / 2f, y + 80f, text(muted, 36f, false, Paint.Align.CENTER))
            })
        }
        for (item in items) {
            rows.add(ImageRow(ROW_H + ROW_GAP) { canvas, y ->
                canvas.drawRoundRect(RectF(PAD, y, right, y + ROW_H), RADIUS, RADIUS, card)
                val name = TextUtils.ellipsize(item.name, namePaint, right - 32f - (PAD + 32f + 40f + 170f), TextUtils.TruncateAt.END).toString()
                canvas.drawText(name, right - 32f, y + 62f, namePaint)
                canvas.drawText(
                    "من ${Formatters.number(item.oldPrice)} إلى ${Formatters.number(item.newPrice)} $currency",
                    right - 32f, y + 112f, oldNewPaint
                )
                canvas.drawText(
                    "سعر البيع الجديد: ${Formatters.number(item.sellPrice)} $currency",
                    right - 32f, y + 160f, sellPaint
                )
                val up = item.delta > 0.0
                val color = if (up) red else green
                deltaPaint.color = color
                val label = Formatters.number(abs(item.delta))
                canvas.drawText(label, PAD + 32f + 40f, y + 112f, deltaPaint)
                val tri = Path().apply {
                    val cx = PAD + 32f + 14f
                    val cy = y + 98f
                    if (up) { moveTo(cx, cy - 16f); lineTo(cx + 16f, cy + 14f); lineTo(cx - 16f, cy + 14f) }
                    else { moveTo(cx, cy + 16f); lineTo(cx + 16f, cy - 14f); lineTo(cx - 16f, cy - 14f) }
                    close()
                }
                fill.color = color
                canvas.drawPath(tri, fill)
            })
        }

        val dateText = DateFormats.get("EEEE d MMMM yyyy، h:mm a", Locale("ar")).format(Date())
        return ReportImagePages.render(
            context = context,
            prefix = "changed_prices",
            background = Color.parseColor("#F4F5F7"),
            headerHeight = HEADER_H,
            topGap = 36f,
            bottomPad = 60f,
            rows = rows,
            footer = null
        ) { canvas ->
            fill.color = brandColor
            val headerPath = Path().apply {
                addRoundRect(RectF(0f, -80f, WIDTH.toFloat(), HEADER_H), floatArrayOf(0f, 0f, 0f, 0f, 56f, 56f, 56f, 56f), Path.Direction.CW)
            }
            canvas.drawPath(headerPath, fill)
            canvas.drawText("الأسعار المعدّلة", right, 110f, text(Color.WHITE, 64f, true, Paint.Align.RIGHT))
            canvas.drawText(dateText, right, 166f, text(Color.argb(215, 255, 255, 255), 30f, false, Paint.Align.RIGHT))
            canvas.drawText("${items.size} مادة", right, 216f, text(Color.WHITE, 32f, true, Paint.Align.RIGHT))
        }
    }

    fun generatePdf(context: Context, items: List<ChangedPriceItem>, brandColor: Int): Uri {
        val currency = AppSettingsState.currencySymbol
        val red = Color.parseColor("#E5383B")
        val green = Color.parseColor("#2E9E5B")
        val rows = items.map {
            val sign = if (it.delta > 0.0) "▲ " else "▼ "
            ReportRow(
                primary = it.name,
                secondary = "من ${Formatters.number(it.oldPrice)} إلى ${Formatters.number(it.newPrice)} - البيع: ${Formatters.number(it.sellPrice)} $currency",
                value = sign + Formatters.number(abs(it.delta)),
                accent = if (it.delta > 0.0) red else green
            )
        }
        return ReportPdf.create(
            context = context,
            filePrefix = "changed_prices",
            title = "الأسعار المعدّلة",
            date = DateFormats.get("EEEE d MMMM yyyy، h:mm a", Locale("ar")).format(Date()),
            rows = rows,
            brandColor = brandColor,
            subtitle = "${items.size} مادة"
        )
    }
}
