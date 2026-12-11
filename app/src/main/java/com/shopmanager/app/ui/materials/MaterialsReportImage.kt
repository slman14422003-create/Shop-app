package com.shopmanager.app.ui.materials

import com.shopmanager.app.data.materials.MaterialOrdering
import com.shopmanager.app.util.UnitNames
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
import com.shopmanager.app.data.materials.Material
import com.shopmanager.app.data.materials.level
import com.shopmanager.app.data.materials.linePrice
import com.shopmanager.app.data.materials.priceBreakdown
import com.shopmanager.app.data.materials.priceSummary
import com.shopmanager.app.data.materials.quantityLabel
import com.shopmanager.app.data.materials.weightSummary
import com.shopmanager.app.ui.common.AppSettingsState
import com.shopmanager.app.ui.common.Formatters
import com.shopmanager.app.ui.common.ImageRow
import com.shopmanager.app.ui.common.ReportImagePages
import com.shopmanager.app.ui.common.ReportPdf
import com.shopmanager.app.ui.common.ReportRow
import com.shopmanager.app.ui.common.arabicSortKey
import com.shopmanager.app.util.DateFormats
import java.util.Date
import java.util.Locale

object MaterialsReportImage {

    private const val WIDTH = 1080
    private const val PAD = 48f
    private const val HEADER_H = 300f
    private const val SECTION_H = 92f
    private const val ROW_H = 118f
    private const val ROW_GAP = 10f
    private const val SUMMARY_H = 200f
    private const val RADIUS = 28f

    private sealed class Item {
        data class Section(val name: String, val count: Int, val total: Double) : Item()
        data class Row(val m: Material, val first: Boolean, val last: Boolean) : Item()
    }

    private class Prepared(
        val sorted: List<Material>,
        val items: List<Item>,
        val hasFolders: Boolean,
        val folderCount: Int
    )

    private fun prepare(materials: List<Material>, prices: Map<String, Double>, groupOf: (String) -> String): Prepared {
        val sorted = MaterialOrdering.sorted(materials).sortedByDescending { it.level }
        val byGroup = sorted.groupBy { groupOf(it.name).trim() }
        val items = ArrayList<Item>()
        val hasFolders = byGroup.keys.any { it.isNotEmpty() }
        val orderedKeys = byGroup.keys.filter { it.isNotEmpty() }.sortedBy { arabicSortKey(it) } + (if (byGroup.containsKey("")) listOf("") else emptyList())
        for (key in orderedKeys) {
            val list = byGroup.getValue(key)
            if (hasFolders) {
                items.add(Item.Section(if (key.isEmpty()) "أخرى" else key, list.size, list.priceSummary(prices).total))
            }
            list.forEachIndexed { i, m -> items.add(Item.Row(m, i == 0, i == list.lastIndex)) }
        }
        return Prepared(sorted, items, hasFolders, byGroup.keys.count { it.isNotEmpty() })
    }

    fun generate(
        context: Context,
        materials: List<Material>,
        prices: Map<String, Double>,
        brandColor: Int,
        groupOf: (String) -> String = { "" }
    ): Uri = generateAll(context, materials, prices, brandColor, groupOf).first()

    fun generateAll(
        context: Context,
        materials: List<Material>,
        prices: Map<String, Double>,
        brandColor: Int,
        groupOf: (String) -> String = { "" }
    ): List<Uri> {
        val data = prepare(materials, prices, groupOf)
        val sorted = data.sorted
        val breakdown = sorted.priceBreakdown(prices)
        val weights = sorted.weightSummary()
        val hasTotal = breakdown.all.total > 0.0
        val summaryH = if (hasTotal || weights.hasAnything) SUMMARY_H + (if (hasTotal && breakdown.important.total > 0.0) 64f else 0f) else 0f

        val currency = AppSettingsState.currencySymbol
        fun text(color: Int, size: Float, bold: Boolean, align: Paint.Align) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color; textSize = size; textAlign = align
            typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
        }
        val ink = Color.parseColor("#17181C")
        val muted = Color.parseColor("#7A7F8A")
        val right = WIDTH - PAD
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val divider = Paint().apply { color = Color.parseColor("#EEF0F3"); strokeWidth = 2f }
        val namePaint = text(ink, 40f, true, Paint.Align.RIGHT)
        val qtyPaint = text(muted, 30f, false, Paint.Align.RIGHT)
        val pricePaint = text(brandColor, 38f, true, Paint.Align.LEFT)
        val secPaint = text(ink, 38f, true, Paint.Align.RIGHT)
        val secMeta = text(muted, 28f, false, Paint.Align.LEFT)
        val starPaint = text(Color.parseColor("#E5383B"), 40f, true, Paint.Align.LEFT)
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = brandColor }

        val rows = ArrayList<ImageRow>()
        if (data.items.isEmpty()) {
            rows.add(ImageRow(160f) { canvas, y ->
                canvas.drawText("لا توجد نواقص حالياً", WIDTH / 2f, y + 80f, text(muted, 36f, false, Paint.Align.CENTER))
            })
        }
        for (entry in data.items) {
            when (entry) {
                is Item.Section -> rows.add(ImageRow(SECTION_H) { canvas, y0 ->
                    val y = y0 + 14f
                    canvas.drawRoundRect(RectF(right - 10f, y + 10f, right, y + 58f), 5f, 5f, accent)
                    val meta = if (entry.total > 0.0) "${entry.count} - ${Formatters.number(entry.total)} $currency" else "${entry.count}"
                    val metaW = secMeta.measureText(meta)
                    canvas.drawText(meta, PAD, y + 48f, secMeta)
                    val name = TextUtils.ellipsize(entry.name, secPaint, right - 30f - PAD - metaW - 24f, TextUtils.TruncateAt.END).toString()
                    canvas.drawText(name, right - 30f, y + 50f, secPaint)
                })
                is Item.Row -> rows.add(ImageRow(ROW_H + ROW_GAP) { canvas, top ->
                    val bottom = top + ROW_H
                    val big = RADIUS
                    val small = 6f
                    val t = if (entry.first) big else small
                    val b = if (entry.last) big else small
                    val path = Path().apply {
                        addRoundRect(RectF(PAD, top, right, bottom), floatArrayOf(t, t, t, t, b, b, b, b), Path.Direction.CW)
                    }
                    canvas.drawPath(path, card)
                    val price = entry.m.linePrice(prices)
                    val priceText = if (price != null) "${Formatters.number(price)} $currency" else ""
                    val priceW = if (price != null) pricePaint.measureText(priceText) + (if (entry.m.level > 0) 60f else 0f) else (if (entry.m.level > 0) 60f else 0f)
                    val nameAvail = right - 32f - (PAD + 32f + priceW + 24f)
                    val name = TextUtils.ellipsize(entry.m.name, namePaint, nameAvail, TextUtils.TruncateAt.END).toString()
                    canvas.drawText(name, right - 32f, top + 54f, namePaint)
                    val qty = TextUtils.ellipsize(entry.m.quantityLabel(), qtyPaint, nameAvail, TextUtils.TruncateAt.END).toString()
                    canvas.drawText(qty, right - 32f, top + 96f, qtyPaint)
                    val left = PAD + 32f
                    if (price != null) canvas.drawText(priceText, left, top + 72f, pricePaint)
                    if (entry.m.level > 0) {
                        starPaint.color = if (entry.m.level == 2) Color.parseColor("#E5383B") else Color.parseColor("#F5A623")
                        val pw = if (price != null) pricePaint.measureText(priceText) + 20f else 0f
                        canvas.drawText("★", left + pw, top + 72f, starPaint)
                    }
                    if (!entry.last) canvas.drawLine(PAD + 32f, bottom + ROW_GAP / 2f, right - 32f, bottom + ROW_GAP / 2f, divider)
                })
            }
        }

        val footer = if (summaryH > 0f) ImageRow(summaryH + 36f) { canvas, y0 ->
            val y = y0 + 36f
            fill.color = ink
            canvas.drawRoundRect(RectF(PAD, y, right, y + summaryH), RADIUS + 8f, RADIUS + 8f, fill)
            val light = text(Color.WHITE, 40f, true, Paint.Align.RIGHT)
            val dim = text(Color.argb(180, 255, 255, 255), 28f, false, Paint.Align.RIGHT)
            val parts = buildList {
                if (weights.kilos > 0.0) add("${Formatters.number(weights.kilos)} كيلو")
                if (weights.okes > 0.0) add("${Formatters.number(weights.okes)} ${UnitNames.DISPLAY_OKE}")
                if (weights.pieces > 0.0) add("${Formatters.number(weights.pieces)} بالعدد")
            }
            canvas.drawText("الأوزان المطلوبة", right - 36f, y + 56f, dim)
            canvas.drawText(parts.joinToString("  •  ").ifEmpty { "-" }, right - 36f, y + 108f, light)
            if (hasTotal) {
                val totalPaint = text(Color.WHITE, 46f, true, Paint.Align.LEFT)
                canvas.drawText("الإجمالي", PAD + 36f, y + 56f, text(Color.argb(180, 255, 255, 255), 28f, false, Paint.Align.LEFT))
                canvas.drawText("${Formatters.number(breakdown.all.total)} $currency", PAD + 36f, y + 108f, totalPaint)
                if (breakdown.important.total > 0.0) {
                    val sub = text(Color.argb(210, 255, 255, 255), 30f, false, Paint.Align.RIGHT)
                    canvas.drawText("★ الهامة: ${Formatters.number(breakdown.important.total)} $currency", right - 36f, y + 168f, sub)
                    canvas.drawText("البقية: ${Formatters.number(breakdown.regular.total)} $currency", right - 36f - 380f, y + 168f, sub)
                }
            }
        } else null

        val dateText = DateFormats.get("EEEE d MMMM yyyy، h:mm a", Locale("ar")).format(Date())
        val chips = buildList {
            add("${sorted.size} مادة")
            if (data.hasFolders) add("${data.folderCount} مجلد")
            val star = sorted.count { it.level > 0 }
            if (star > 0) add("★ $star هامة")
        }
        return ReportImagePages.render(
            context = context,
            prefix = "materials_report",
            background = Color.parseColor("#F4F5F7"),
            headerHeight = HEADER_H,
            topGap = 36f,
            bottomPad = 90f,
            rows = rows,
            footer = footer
        ) { canvas ->
            fill.color = brandColor
            val headerPath = Path().apply {
                addRoundRect(RectF(0f, -80f, WIDTH.toFloat(), HEADER_H), floatArrayOf(0f, 0f, 0f, 0f, 56f, 56f, 56f, 56f), Path.Direction.CW)
            }
            canvas.drawPath(headerPath, fill)
            canvas.drawText("قائمة النواقص", right, 120f, text(Color.WHITE, 64f, true, Paint.Align.RIGHT))
            canvas.drawText(dateText, right, 176f, text(Color.argb(215, 255, 255, 255), 30f, false, Paint.Align.RIGHT))
            var cx = right
            val chipText = text(Color.WHITE, 28f, true, Paint.Align.CENTER)
            val chipBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 255, 255, 255) }
            for (c in chips) {
                val w = chipText.measureText(c) + 48f
                canvas.drawRoundRect(RectF(cx - w, 212f, cx, 264f), 26f, 26f, chipBg)
                canvas.drawText(c, cx - w / 2f, 248f, chipText)
                cx -= w + 14f
            }
        }
    }

    fun generatePdf(
        context: Context,
        materials: List<Material>,
        prices: Map<String, Double>,
        brandColor: Int,
        groupOf: (String) -> String = { "" }
    ): Uri {
        val data = prepare(materials, prices, groupOf)
        val sorted = data.sorted
        val breakdown = sorted.priceBreakdown(prices)
        val weights = sorted.weightSummary()
        val hasTotal = breakdown.all.total > 0.0
        val currency = AppSettingsState.currencySymbol
        val red = Color.parseColor("#E5383B")
        val orange = Color.parseColor("#F5A623")
        val rows = ArrayList<ReportRow>()
        for (entry in data.items) {
            when (entry) {
                is Item.Section -> rows.add(
                    ReportRow(
                        primary = entry.name,
                        value = if (entry.total > 0.0) "${entry.count} - ${Formatters.number(entry.total)} $currency" else "${entry.count}",
                        isSection = true
                    )
                )
                is Item.Row -> {
                    val price = entry.m.linePrice(prices)
                    val star = if (entry.m.level > 0) "★ " else ""
                    rows.add(
                        ReportRow(
                            primary = star + entry.m.name,
                            secondary = entry.m.quantityLabel(),
                            value = if (price != null) "${Formatters.number(price)} $currency" else null,
                            accent = when (entry.m.level) { 2 -> red; 1 -> orange; else -> null }
                        )
                    )
                }
            }
        }
        val parts = buildList {
            if (weights.kilos > 0.0) add("${Formatters.number(weights.kilos)} كيلو")
            if (weights.okes > 0.0) add("${Formatters.number(weights.okes)} ${UnitNames.DISPLAY_OKE}")
            if (weights.pieces > 0.0) add("${Formatters.number(weights.pieces)} بالعدد")
        }
        if (parts.isNotEmpty()) rows.add(ReportRow(primary = "الأوزان المطلوبة", secondary = parts.joinToString("  •  ")))
        return ReportPdf.create(
            context = context,
            filePrefix = "materials_report",
            title = "قائمة النواقص",
            date = DateFormats.get("EEEE d MMMM yyyy، h:mm a", Locale("ar")).format(Date()),
            rows = rows,
            brandColor = brandColor,
            subtitle = "${sorted.size} مادة",
            footerLabel = if (hasTotal) "الإجمالي" else null,
            footerValue = if (hasTotal) "${Formatters.number(breakdown.all.total)} $currency" else null
        )
    }
}
