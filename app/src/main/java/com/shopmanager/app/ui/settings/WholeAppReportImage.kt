package com.shopmanager.app.ui.settings

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import com.shopmanager.app.data.debts.Person
import com.shopmanager.app.data.materials.Material
import com.shopmanager.app.data.materials.quantityLabel
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.ImageRow
import com.shopmanager.app.ui.common.ReportImagePages
import com.shopmanager.app.ui.common.ReportPdf
import com.shopmanager.app.ui.common.ReportRow
import com.shopmanager.app.util.DateFormats
import java.util.Date
import java.util.Locale

object WholeAppReportImage {

    private const val WIDTH = 1080
    private const val PADDING = 56f
    private const val ROW_HEIGHT = 96f
    private const val HEADER_HEIGHT = 220f
    private const val SECTION_HEIGHT = 84f

    fun generate(
        context: Context,
        persons: List<Person>,
        totalDebt: Double,
        materials: List<Material>,
        prices: Map<String, Double>,
        currency: String,
        brandColor: Int
    ): Uri = generateAll(context, persons, totalDebt, materials, prices, currency, brandColor).first()

    fun generateAll(
        context: Context,
        persons: List<Person>,
        totalDebt: Double,
        materials: List<Material>,
        prices: Map<String, Double>,
        currency: String,
        brandColor: Int
    ): List<Uri> {
        val sortedPersons = persons.sortedByDescending { it.amount }
        val sortedMaterials = materials.sortedBy { it.name }

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = brandColor }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        val datePaint = TextPaint(titlePaint).apply {
            textSize = 30f
            isFakeBoldText = false
            alpha = 210
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = brandColor
            textSize = 40f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A1A1A")
            textSize = 36f
            textAlign = Paint.Align.RIGHT
        }
        val subPaint = TextPaint(namePaint).apply {
            color = Color.parseColor("#6B6B6B")
            textSize = 28f
        }
        val valuePaint = TextPaint(namePaint).apply {
            color = brandColor
            isFakeBoldText = true
            textAlign = Paint.Align.LEFT
        }
        val dividerPaint = Paint().apply { color = Color.parseColor("#EDEDED"); strokeWidth = 2f }

        val rows = ArrayList<ImageRow>()
        rows.add(ImageRow(SECTION_HEIGHT) { canvas, y ->
            val t = TextUtils.ellipsize(
                "الديون (${sortedPersons.size} عميل — الإجمالي ${Formatters.number(totalDebt)} $currency)",
                sectionPaint, WIDTH - 2 * PADDING, TextUtils.TruncateAt.END
            ).toString()
            canvas.drawText(t, WIDTH - PADDING, y + 46f, sectionPaint)
        })
        if (sortedPersons.isEmpty()) {
            rows.add(ImageRow(ROW_HEIGHT) { canvas, y -> canvas.drawText("لا يوجد عملاء حالياً", WIDTH - PADDING, y + 44f, subPaint) })
        }
        sortedPersons.forEach { p ->
            rows.add(ImageRow(ROW_HEIGHT) { canvas, y ->
                val v = "${Formatters.number(p.amount)} $currency"
                val name = TextUtils.ellipsize(p.name, namePaint, WIDTH - 2 * PADDING - valuePaint.measureText(v) - 32f, TextUtils.TruncateAt.END).toString()
                canvas.drawText(name, WIDTH - PADDING, y + 44f, namePaint)
                canvas.drawText(v, PADDING, y + 44f, valuePaint)
                canvas.drawLine(PADDING, y + ROW_HEIGHT - 12f, WIDTH - PADDING, y + ROW_HEIGHT - 12f, dividerPaint)
            })
        }
        rows.add(ImageRow(SECTION_HEIGHT + PADDING / 2) { canvas, y ->
            canvas.drawText("المواد والأسعار (${sortedMaterials.size})", WIDTH - PADDING, y + PADDING / 2 + 46f, sectionPaint)
        })
        if (sortedMaterials.isEmpty()) {
            rows.add(ImageRow(ROW_HEIGHT) { canvas, y -> canvas.drawText("لا توجد نواقص حالياً", WIDTH - PADDING, y + 44f, subPaint) })
        }
        sortedMaterials.forEach { m ->
            rows.add(ImageRow(ROW_HEIGHT) { canvas, y ->
                val price = prices[m.name]
                val v = if (price != null) "${Formatters.number(price)} $currency" else ""
                val avail = WIDTH - 2 * PADDING - (if (price != null) valuePaint.measureText(v) + 32f else 0f)
                canvas.drawText(TextUtils.ellipsize(m.name, namePaint, avail, TextUtils.TruncateAt.END).toString(), WIDTH - PADDING, y + 40f, namePaint)
                canvas.drawText(TextUtils.ellipsize(m.quantityLabel(), subPaint, avail, TextUtils.TruncateAt.END).toString(), WIDTH - PADDING, y + 72f, subPaint)
                if (price != null) canvas.drawText(v, PADDING, y + 56f, valuePaint)
                canvas.drawLine(PADDING, y + ROW_HEIGHT - 12f, WIDTH - PADDING, y + ROW_HEIGHT - 12f, dividerPaint)
            })
        }

        val dateText = DateFormats.get("d MMMM yyyy، h:mm a", Locale("ar")).format(Date())
        return ReportImagePages.render(
            context = context,
            prefix = "full_report",
            background = Color.WHITE,
            headerHeight = HEADER_HEIGHT,
            topGap = PADDING,
            bottomPad = PADDING / 2,
            rows = rows,
            footer = null
        ) { canvas ->
            canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEADER_HEIGHT, headerPaint)
            canvas.drawText("تقرير شامل — إدارة المحل", WIDTH - PADDING, 100f, titlePaint)
            canvas.drawText(dateText, WIDTH - PADDING, 152f, datePaint)
        }
    }

    fun generatePdf(
        context: Context,
        persons: List<Person>,
        totalDebt: Double,
        materials: List<Material>,
        prices: Map<String, Double>,
        currency: String,
        brandColor: Int
    ): Uri {
        val sortedPersons = persons.sortedByDescending { it.amount }
        val sortedMaterials = materials.sortedBy { it.name }
        val rows = ArrayList<ReportRow>()
        rows.add(ReportRow(primary = "الديون (${sortedPersons.size} عميل)", value = "${Formatters.number(totalDebt)} $currency", isSection = true))
        if (sortedPersons.isEmpty()) rows.add(ReportRow(primary = "لا يوجد عملاء حالياً"))
        sortedPersons.forEach { rows.add(ReportRow(primary = it.name, value = "${Formatters.number(it.amount)} $currency")) }
        rows.add(ReportRow(primary = "المواد والأسعار (${sortedMaterials.size})", isSection = true))
        if (sortedMaterials.isEmpty()) rows.add(ReportRow(primary = "لا توجد نواقص حالياً"))
        sortedMaterials.forEach { m ->
            val price = prices[m.name]
            rows.add(
                ReportRow(
                    primary = m.name,
                    secondary = m.quantityLabel(),
                    value = if (price != null) "${Formatters.number(price)} $currency" else null
                )
            )
        }
        return ReportPdf.create(
            context = context,
            filePrefix = "full_report",
            title = "تقرير شامل — إدارة المحل",
            date = DateFormats.get("d MMMM yyyy، h:mm a", Locale("ar")).format(Date()),
            rows = rows,
            brandColor = brandColor,
            footerLabel = "إجمالي الديون",
            footerValue = "${Formatters.number(totalDebt)} $currency"
        )
    }
}
