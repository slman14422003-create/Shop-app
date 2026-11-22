package com.shopmanager.app.ui.debts

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import com.shopmanager.app.data.debts.Person
import com.shopmanager.app.ui.common.AppSettingsState
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.ImageRow
import com.shopmanager.app.ui.common.ReportImagePages
import com.shopmanager.app.ui.common.ReportPdf
import com.shopmanager.app.ui.common.ReportRow
import com.shopmanager.app.util.DateFormats
import java.util.Date
import java.util.Locale

object DebtsReportImage {

    private const val WIDTH = 1080
    private const val PADDING = 56f
    private const val ROW_HEIGHT = 104f
    private const val HEADER_HEIGHT = 220f
    private const val FOOTER_HEIGHT = 130f

    fun generate(
        context: Context,
        persons: List<Person>,
        totalAmount: Double,
        brandColor: Int
    ): Uri = generateAll(context, persons, totalAmount, brandColor).first()

    fun generateAll(
        context: Context,
        persons: List<Person>,
        totalAmount: Double,
        brandColor: Int
    ): List<Uri> {
        val sorted = persons.sortedByDescending { it.amount }
        val currency = AppSettingsState.currencySymbol

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = brandColor }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 56f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        val datePaint = TextPaint(titlePaint).apply {
            textSize = 30f
            isFakeBoldText = false
            alpha = 210
        }
        val countPaint = TextPaint(datePaint).apply { textAlign = Paint.Align.LEFT }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1A1A")
            textSize = 40f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        val amountPaint = TextPaint(namePaint).apply {
            color = brandColor
            textSize = 38f
            textAlign = Paint.Align.LEFT
        }
        val dividerPaint = Paint().apply { color = Color.parseColor("#EDEDED"); strokeWidth = 2f }

        val rows = ArrayList<ImageRow>()
        if (sorted.isEmpty()) {
            val emptyPaint = TextPaint(namePaint).apply {
                textAlign = Paint.Align.CENTER
                color = Color.parseColor("#999999")
                isFakeBoldText = false
                textSize = 34f
            }
            rows.add(ImageRow(ROW_HEIGHT) { canvas, y -> canvas.drawText("لا توجد ديون حالياً", WIDTH / 2f, y + 50f, emptyPaint) })
        }
        sorted.forEachIndexed { index, p ->
            rows.add(ImageRow(ROW_HEIGHT) { canvas, y ->
                val amountText = "${Formatters.number(p.amount)} $currency"
                val amountW = amountPaint.measureText(amountText)
                val name = TextUtils.ellipsize(p.name, namePaint, WIDTH - 2 * PADDING - amountW - 32f, TextUtils.TruncateAt.END).toString()
                canvas.drawText(name, WIDTH - PADDING, y + 60f, namePaint)
                canvas.drawText(amountText, PADDING, y + 60f, amountPaint)
                if (index != sorted.lastIndex) {
                    canvas.drawLine(PADDING, y + ROW_HEIGHT - 14f, WIDTH - PADDING, y + ROW_HEIGHT - 14f, dividerPaint)
                }
            })
        }

        val footer = ImageRow(PADDING / 2 + FOOTER_HEIGHT) { canvas, y0 ->
            val footerTop = y0 + PADDING / 2
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = brandColor; alpha = 24 }
            canvas.drawRect(0f, footerTop, WIDTH.toFloat(), footerTop + FOOTER_HEIGHT, footerPaint)
            val totalLabelPaint = TextPaint(namePaint).apply { textSize = 34f }
            val totalValuePaint = TextPaint(amountPaint).apply { textSize = 44f }
            canvas.drawText("الإجمالي", WIDTH - PADDING, footerTop + 76f, totalLabelPaint)
            canvas.drawText("${Formatters.number(totalAmount)} $currency", PADDING, footerTop + 76f, totalValuePaint)
        }

        val dateText = DateFormats.get("d MMMM yyyy، h:mm a", Locale("ar")).format(Date())
        return ReportImagePages.render(
            context = context,
            prefix = "debts_report",
            background = Color.WHITE,
            headerHeight = HEADER_HEIGHT,
            topGap = PADDING,
            bottomPad = 0f,
            rows = rows,
            footer = footer
        ) { canvas ->
            canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEADER_HEIGHT, headerPaint)
            canvas.drawText("كشف الديون", WIDTH - PADDING, 100f, titlePaint)
            canvas.drawText(dateText, WIDTH - PADDING, 152f, datePaint)
            canvas.drawText("${sorted.size} عميل", PADDING, 152f, countPaint)
        }
    }

    fun generatePdf(
        context: Context,
        persons: List<Person>,
        totalAmount: Double,
        brandColor: Int
    ): Uri {
        val sorted = persons.sortedByDescending { it.amount }
        val currency = AppSettingsState.currencySymbol
        return ReportPdf.create(
            context = context,
            filePrefix = "debts_report",
            title = "كشف الديون",
            date = DateFormats.get("d MMMM yyyy، h:mm a", Locale("ar")).format(Date()),
            rows = sorted.map { ReportRow(primary = it.name, value = "${Formatters.number(it.amount)} $currency") },
            brandColor = brandColor,
            subtitle = "${sorted.size} عميل",
            footerLabel = "الإجمالي",
            footerValue = "${Formatters.number(totalAmount)} $currency"
        )
    }
}
