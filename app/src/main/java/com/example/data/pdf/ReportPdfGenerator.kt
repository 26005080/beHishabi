package com.example.data.pdf

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.example.data.local.CategoryTotal
import com.example.data.local.TransactionEntity
import com.example.data.local.TypeTotals
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyUtils
import com.example.ui.i18n.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class GeneratedReportPdf(
    val file: File,
    val pageCount: Int,
    val periodTitle: String,
    val suggestedFileName: String
)

data class PdfDateSummaryBar(
    val dateEpochDay: Long,
    val totalPaisa: Long,
    val txCount: Int
)

private data class PdfChartBarRow(
    val label: String,
    val amountPaisa: Long,
    val percentText: String
)

object ReportPdfGenerator {

    // Standard ISO 216 A4 size in points (72 dpi): 595 x 842 pt
    const val A4_WIDTH_PT = 595
    const val A4_HEIGHT_PT = 842

    private const val MARGIN_H = 32f
    private const val MARGIN_TOP = 32f
    private const val MARGIN_BOTTOM = 42f
    private const val CONTENT_WIDTH = A4_WIDTH_PT - (MARGIN_H * 2f)

    /**
     * Groups transactions of the requested [type] by date and orders them descending
     * by total amount (highest to lowest), tie-breaking chronologically by date.
     */
    fun buildDateSummaryBars(
        transactions: List<TransactionEntity>,
        type: TransactionType
    ): List<PdfDateSummaryBar> {
        val grouped = LinkedHashMap<Long, Pair<Long, Int>>()
        for (tx in transactions) {
            if (tx.type != type) continue
            val prev = grouped[tx.dateEpochDay]
            grouped[tx.dateEpochDay] = if (prev == null) {
                tx.amountPaisa to 1
            } else {
                (prev.first + tx.amountPaisa) to (prev.second + 1)
            }
        }
        return grouped.entries
            .map { (epochDay, pair) ->
                PdfDateSummaryBar(
                    dateEpochDay = epochDay,
                    totalPaisa = pair.first,
                    txCount = pair.second
                )
            }
            .sortedWith(
                compareByDescending<PdfDateSummaryBar> { it.totalPaisa }
                    .thenBy { it.dateEpochDay }
            )
    }

    /**
     * Filters transactions by [type] and sorts strictly chronologically by date (ASC), then insertion id (ASC).
     */
    fun sortTransactionsChronologically(
        transactions: List<TransactionEntity>,
        type: TransactionType
    ): List<TransactionEntity> =
        transactions
            .filter { it.type == type }
            .sortedWith(compareBy<TransactionEntity> { it.dateEpochDay }.thenBy { it.id })

    suspend fun generate(
        context: Context,
        periodTitle: String,
        totals: TypeTotals,
        categoryTotals: List<CategoryTotal>,
        transactions: List<TransactionEntity>,
        strings: AppStrings,
        suggestedFileName: String
    ): GeneratedReportPdf = withContext(Dispatchers.IO) {
        val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
        reportsDir.listFiles()?.forEach { old ->
            if (old.isFile && old.name.endsWith(".pdf")) {
                old.delete()
            }
        }
        val outFile = File(reportsDir, suggestedFileName)

        val incomeChronological = sortTransactionsChronologically(transactions, TransactionType.INCOME)
        val expenseChronological = sortTransactionsChronologically(transactions, TransactionType.EXPENSE)

        val incomeDateBars = buildDateSummaryBars(incomeChronological, TransactionType.INCOME)
        val expenseDateBars = buildDateSummaryBars(expenseChronological, TransactionType.EXPENSE)

        val incomeCategorySorted = categoryTotals
            .filter { it.type == TransactionType.INCOME }
            .sortedByDescending { it.totalPaisa }
        val expenseCategorySorted = categoryTotals
            .filter { it.type == TransactionType.EXPENSE }
            .sortedByDescending { it.totalPaisa }

        val document = PdfDocument()
        var currentPage: PdfDocument.Page? = null
        var currentPageNumber = 0
        var y = MARGIN_TOP

        val bgHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 118, 110) // Emerald Teal
            style = Paint.Style.FILL
        }
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 252)
            style = Paint.Style.FILL
        }
        val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(203, 213, 225)
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val incomeBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(236, 253, 245)
            style = Paint.Style.FILL
        }
        val incomeAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(5, 150, 105)
            style = Paint.Style.FILL
        }
        val incomeBarTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(209, 250, 229)
            style = Paint.Style.FILL
        }
        val expenseBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 242, 242)
            style = Paint.Style.FILL
        }
        val expenseAccentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 38, 38)
            style = Paint.Style.FILL
        }
        val expenseBarTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 226, 226)
            style = Paint.Style.FILL
        }
        val incomeTableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(209, 250, 229)
            style = Paint.Style.FILL
        }
        val expenseTableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(254, 226, 226)
            style = Paint.Style.FILL
        }
        val zebraRowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 252)
            style = Paint.Style.FILL
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 0.6f
        }

        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(209, 250, 229)
            textSize = 10f
        }
        val headerRightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val incomeSectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(6, 95, 70)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val expenseSectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(153, 27, 27)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subChartTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(71, 85, 105)
            textSize = 9f
        }
        val countStripPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(15, 23, 42)
            textSize = 9.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val incomeValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(5, 150, 105)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val expenseValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 38, 38)
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val tableHeaderTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 8.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 41, 59)
            textSize = 8.6f
        }
        val bodyRightIncomePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(5, 150, 105)
            textSize = 8.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val bodyRightExpensePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(220, 38, 38)
            textSize = 8.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val bodyRightNeutralPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(51, 65, 85)
            textSize = 8.4f
            textAlign = Paint.Align.RIGHT
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.2f
        }

        val generatedAtStr = SimpleDateFormat("dd-MM-yyyy hh:mm a", Locale.getDefault())
            .format(Date())

        fun finishCurrentPageIfAny() {
            currentPage?.let { page ->
                val canvas = page.canvas
                canvas.drawLine(
                    MARGIN_H,
                    A4_HEIGHT_PT - 28f,
                    A4_WIDTH_PT - MARGIN_H,
                    A4_HEIGHT_PT - 28f,
                    dividerPaint
                )
                canvas.drawText(
                    "beHisabi • $periodTitle",
                    MARGIN_H,
                    A4_HEIGHT_PT - 16f,
                    footerPaint
                )
                val pageLabelPaint = TextPaint(footerPaint).apply { textAlign = Paint.Align.RIGHT }
                canvas.drawText(
                    strings.pdfPageFooter(currentPageNumber),
                    A4_WIDTH_PT - MARGIN_H,
                    A4_HEIGHT_PT - 16f,
                    pageLabelPaint
                )
                document.finishPage(page)
                currentPage = null
            }
        }

        fun startNewPage(isContinuation: Boolean): Canvas {
            finishCurrentPageIfAny()
            currentPageNumber++
            val info = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, currentPageNumber).create()
            val page = document.startPage(info)
            currentPage = page
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            if (!isContinuation) {
                val bannerRect = RectF(MARGIN_H, MARGIN_TOP, A4_WIDTH_PT - MARGIN_H, MARGIN_TOP + 58f)
                canvas.drawRoundRect(bannerRect, 8f, 8f, bgHeaderPaint)
                canvas.drawText("beHisabi", MARGIN_H + 14f, MARGIN_TOP + 24f, brandPaint)
                canvas.drawText(periodTitle, MARGIN_H + 14f, MARGIN_TOP + 43f, headerSubPaint)
                canvas.drawText(
                    strings.pdfReportTitle,
                    A4_WIDTH_PT - MARGIN_H - 14f,
                    MARGIN_TOP + 23f,
                    headerRightPaint
                )
                canvas.drawText(
                    "${strings.pdfGeneratedAtPrefix}: $generatedAtStr",
                    A4_WIDTH_PT - MARGIN_H - 14f,
                    MARGIN_TOP + 41f,
                    headerRightPaint
                )
                y = MARGIN_TOP + 70f
            } else {
                canvas.drawText(
                    "beHisabi — $periodTitle",
                    MARGIN_H,
                    MARGIN_TOP + 12f,
                    sectionTitlePaint
                )
                canvas.drawLine(MARGIN_H, MARGIN_TOP + 18f, A4_WIDTH_PT - MARGIN_H, MARGIN_TOP + 18f, dividerPaint)
                y = MARGIN_TOP + 28f
            }
            return canvas
        }

        fun ensureSpace(neededHeight: Float, drawHeaderAfterBreak: (() -> Unit)? = null): Canvas {
            if (currentPage == null) {
                return startNewPage(isContinuation = false)
            }
            if (y + neededHeight > A4_HEIGHT_PT - MARGIN_BOTTOM) {
                val c = startNewPage(isContinuation = true)
                drawHeaderAfterBreak?.invoke()
                return c
            }
            return currentPage!!.canvas
        }

        fun drawSectionBanner(title: String, isIncome: Boolean) {
            val c = ensureSpace(88f)
            val boxPaint = if (isIncome) incomeBoxPaint else expenseBoxPaint
            val accentPaint = if (isIncome) incomeAccentPaint else expenseAccentPaint
            val titlePaint = if (isIncome) incomeSectionTitlePaint else expenseSectionTitlePaint

            val rect = RectF(MARGIN_H, y, A4_WIDTH_PT - MARGIN_H, y + 24f)
            c.drawRoundRect(rect, 5f, 5f, boxPaint)
            c.drawRoundRect(RectF(MARGIN_H, y, MARGIN_H + 4f, y + 24f), 2f, 2f, accentPaint)
            c.drawText(title, MARGIN_H + 10f, y + 16f, titlePaint)
            y += 30f
        }

        fun drawHorizontalBarChart(
            sectionBannerTitle: String,
            chartSubtitle: String,
            rows: List<PdfChartBarRow>,
            isIncome: Boolean,
            emptyText: String
        ) {
            if (rows.isEmpty()) {
                val c = ensureSpace(24f)
                c.drawText(chartSubtitle, MARGIN_H + 4f, y + 10f, subChartTitlePaint)
                y += 14f
                c.drawText(emptyText, MARGIN_H + 8f, y + 11f, labelPaint)
                y += 18f
                return
            }

            val maxAmount = rows.maxOf { it.amountPaisa }.coerceAtLeast(1L)
            val accentPaint = if (isIncome) incomeAccentPaint else expenseAccentPaint
            val trackPaint = if (isIncome) incomeBarTrackPaint else expenseBarTrackPaint
            val amountPaint = if (isIncome) bodyRightIncomePaint else bodyRightExpensePaint

            val drawSubtitle = {
                val c = currentPage!!.canvas
                c.drawText(chartSubtitle, MARGIN_H + 2f, y + 10f, subChartTitlePaint)
                y += 15f
            }

            ensureSpace(42f)
            drawSubtitle()

            val barLeft = MARGIN_H + 148f
            val barWidth = 222f
            val amountRight = A4_WIDTH_PT - MARGIN_H - 46f
            val pctRight = A4_WIDTH_PT - MARGIN_H - 4f

            rows.forEachIndexed { idx, row ->
                val c = ensureSpace(20f) {
                    currentPage!!.canvas.drawText(
                        sectionBannerTitle,
                        MARGIN_H,
                        y + 11f,
                        if (isIncome) incomeSectionTitlePaint else expenseSectionTitlePaint
                    )
                    y += 16f
                    drawSubtitle()
                }
                if (idx % 2 == 1) {
                    c.drawRect(MARGIN_H, y, A4_WIDTH_PT - MARGIN_H, y + 18f, zebraRowPaint)
                }

                c.drawText(ellipsizeToWidth(row.label, bodyTextPaint, 138f), MARGIN_H + 4f, y + 12.5f, bodyTextPaint)

                // Track + scaled bar using pure Long ratio
                val trackRect = RectF(barLeft, y + 4.5f, barLeft + barWidth, y + 13.5f)
                c.drawRoundRect(trackRect, 4.5f, 4.5f, trackPaint)

                val permille = ((row.amountPaisa * 1000L) / maxAmount).coerceIn(15L, 1000L)
                val fillW = (barWidth * permille.toInt() / 1000f).coerceAtLeast(4f)
                val fillRect = RectF(barLeft, y + 4.5f, barLeft + fillW, y + 13.5f)
                c.drawRoundRect(fillRect, 4.5f, 4.5f, accentPaint)

                c.drawText(MoneyUtils.formatBdt(row.amountPaisa), amountRight, y + 12.5f, amountPaint)
                c.drawText(row.percentText, pctRight, y + 12.5f, bodyRightNeutralPaint)
                y += 18f
            }
            y += 8f
        }

        fun drawChronologicalTransactionTable(
            sectionTitle: String,
            txList: List<TransactionEntity>,
            totalPaisa: Long,
            isIncome: Boolean,
            emptyText: String
        ) {
            drawSectionBanner(sectionTitle, isIncome = isIncome)

            if (txList.isEmpty()) {
                val c = ensureSpace(24f)
                c.drawText(emptyText, MARGIN_H + 8f, y + 12f, labelPaint)
                y += 22f
                return
            }

            val headerPaint = if (isIncome) incomeTableHeaderPaint else expenseTableHeaderPaint
            val amtPaint = if (isIncome) bodyRightIncomePaint else bodyRightExpensePaint
            val totalBoxPaint = if (isIncome) incomeBoxPaint else expenseBoxPaint

            val drawTableHeader = {
                val c = currentPage!!.canvas
                val hdrRect = RectF(MARGIN_H, y, A4_WIDTH_PT - MARGIN_H, y + 20f)
                c.drawRect(hdrRect, headerPaint)
                c.drawText(strings.pdfSerialHeader, MARGIN_H + 6f, y + 13.5f, tableHeaderTextPaint)
                c.drawText(strings.pdfDateHeader, MARGIN_H + 34f, y + 13.5f, tableHeaderTextPaint)
                c.drawText(strings.categoryDropdownLabel, MARGIN_H + 104f, y + 13.5f, tableHeaderTextPaint)
                c.drawText(strings.descriptionLabel, MARGIN_H + 214f, y + 13.5f, tableHeaderTextPaint)
                val amtHdr = TextPaint(tableHeaderTextPaint).apply { textAlign = Paint.Align.RIGHT }
                c.drawText(strings.pdfAmountHeader, A4_WIDTH_PT - MARGIN_H - 6f, y + 13.5f, amtHdr)
                y += 21f
            }

            ensureSpace(56f)
            drawTableHeader()

            val descColWidth = (CONTENT_WIDTH - 214f - 84f).toInt().coerceAtLeast(120)
            txList.forEachIndexed { idx, tx ->
                val descText = tx.description.ifBlank { "-" }
                val descLayout = StaticLayout.Builder
                    .obtain(descText, 0, descText.length, bodyTextPaint, descColWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, 1.05f)
                    .setMaxLines(3)
                    .build()
                val rowHeight = (descLayout.height + 8f).coerceAtLeast(19f)

                val c = ensureSpace(rowHeight + 2f) {
                    currentPage!!.canvas.drawText(
                        sectionTitle,
                        MARGIN_H,
                        y + 11f,
                        if (isIncome) incomeSectionTitlePaint else expenseSectionTitlePaint
                    )
                    y += 16f
                    drawTableHeader()
                }

                if (idx % 2 == 1) {
                    c.drawRect(MARGIN_H, y, A4_WIDTH_PT - MARGIN_H, y + rowHeight, zebraRowPaint)
                }

                val textY = y + 12.5f
                c.drawText("${idx + 1}", MARGIN_H + 6f, textY, bodyTextPaint)
                c.drawText(DateUtils.formatDisplay(tx.dateEpochDay), MARGIN_H + 34f, textY, bodyTextPaint)
                c.drawText(ellipsizeToWidth(tx.category, bodyTextPaint, 102f), MARGIN_H + 104f, textY, bodyTextPaint)

                c.save()
                c.translate(MARGIN_H + 214f, y + 4f)
                descLayout.draw(c)
                c.restore()

                c.drawText(
                    MoneyUtils.formatBdt(if (isIncome) tx.amountPaisa else -tx.amountPaisa, showPlusSign = true),
                    A4_WIDTH_PT - MARGIN_H - 6f,
                    textY,
                    amtPaint
                )
                c.drawLine(MARGIN_H, y + rowHeight, A4_WIDTH_PT - MARGIN_H, y + rowHeight, dividerPaint)
                y += rowHeight
            }

            // Subtotal row at end of Income / Expense table
            val c = ensureSpace(28f)
            val subRect = RectF(MARGIN_H, y + 2f, A4_WIDTH_PT - MARGIN_H, y + 24f)
            c.drawRoundRect(subRect, 4f, 4f, totalBoxPaint)
            c.drawRoundRect(subRect, 4f, 4f, cardStrokePaint)
            val totalLabel = if (isIncome) {
                "${strings.totalIncome} (${strings.totalTxSummaryValue(txList.size)})"
            } else {
                "${strings.totalExpense} (${strings.totalTxSummaryValue(txList.size)})"
            }
            c.drawText(totalLabel, MARGIN_H + 10f, y + 16f, countStripPaint)
            c.drawText(
                MoneyUtils.formatBdt(if (isIncome) totalPaisa else -totalPaisa, showPlusSign = true),
                A4_WIDTH_PT - MARGIN_H - 10f,
                y + 16f,
                amtPaint
            )
            y += 32f
        }

        try {
            var canvas = startNewPage(isContinuation = false)

            // 1. Summary KPI Row (Total Income, Total Expense, Net Balance)
            val combined = totals.incomePaisa + totals.expensePaisa
            val incPct = MoneyUtils.formatPercentFromPaisa(totals.incomePaisa, combined)
            val expPct = MoneyUtils.formatPercentFromPaisa(totals.expensePaisa, combined)

            val boxGap = 8f
            val boxWidth = (CONTENT_WIDTH - boxGap * 2f) / 3f
            val boxHeight = 50f

            val incRect = RectF(MARGIN_H, y, MARGIN_H + boxWidth, y + boxHeight)
            canvas.drawRoundRect(incRect, 6f, 6f, incomeBoxPaint)
            canvas.drawRoundRect(incRect, 6f, 6f, cardStrokePaint)
            canvas.drawText(strings.totalIncomeWithPercent(incPct), incRect.left + 10f, y + 17f, labelPaint)
            canvas.drawText(MoneyUtils.formatBdt(totals.incomePaisa), incRect.left + 10f, y + 37f, incomeValuePaint)

            val expRect = RectF(incRect.right + boxGap, y, incRect.right + boxGap + boxWidth, y + boxHeight)
            canvas.drawRoundRect(expRect, 6f, 6f, expenseBoxPaint)
            canvas.drawRoundRect(expRect, 6f, 6f, cardStrokePaint)
            canvas.drawText(strings.totalExpenseWithPercent(expPct), expRect.left + 10f, y + 17f, labelPaint)
            canvas.drawText(MoneyUtils.formatBdt(totals.expensePaisa), expRect.left + 10f, y + 37f, expenseValuePaint)

            val netRect = RectF(expRect.right + boxGap, y, A4_WIDTH_PT - MARGIN_H, y + boxHeight)
            canvas.drawRoundRect(netRect, 6f, 6f, cardFillPaint)
            canvas.drawRoundRect(netRect, 6f, 6f, cardStrokePaint)
            canvas.drawText(strings.netBalance, netRect.left + 10f, y + 17f, labelPaint)
            val netPaint = if (totals.netPaisa >= 0L) incomeValuePaint else expenseValuePaint
            canvas.drawText(
                MoneyUtils.formatBdt(totals.netPaisa, showPlusSign = true),
                netRect.left + 10f,
                y + 37f,
                netPaint
            )
            y += boxHeight + 8f

            // Secondary Counts Strip (Total, Income Count, Expense Count)
            val countRect = RectF(MARGIN_H, y, A4_WIDTH_PT - MARGIN_H, y + 25f)
            canvas.drawRoundRect(countRect, 5f, 5f, cardFillPaint)
            canvas.drawRoundRect(countRect, 5f, 5f, cardStrokePaint)
            canvas.drawText(
                "${strings.totalTransactionsLabel}: ${strings.totalTxSummaryValue(transactions.size)}   •   " +
                    "${strings.totalIncomeCountLabel}: ${strings.totalTxSummaryValue(incomeChronological.size)}   •   " +
                    "${strings.pdfExpenseCountLabel}: ${strings.totalTxSummaryValue(expenseChronological.size)}",
                MARGIN_H + 10f,
                y + 16f,
                countStripPaint
            )
            y += 35f

            // 2. Separate Income Summary via Charts (Highest to Lowest: Date-wise + Category-wise)
            drawSectionBanner(strings.pdfIncomeSummaryChartTitle, isIncome = true)
            val incomeTotalBase = totals.incomePaisa.coerceAtLeast(1L)
            drawHorizontalBarChart(
                sectionBannerTitle = strings.pdfIncomeSummaryChartTitle,
                chartSubtitle = strings.pdfDateChartSubtitle,
                rows = incomeDateBars.map { bar ->
                    val dateLabel = DateUtils.formatDisplay(bar.dateEpochDay)
                    val labelWithCount = if (bar.txCount > 1) "$dateLabel (${bar.txCount})" else dateLabel
                    PdfChartBarRow(
                        label = labelWithCount,
                        amountPaisa = bar.totalPaisa,
                        percentText = MoneyUtils.formatPercentFromPaisa(bar.totalPaisa, incomeTotalBase)
                    )
                },
                isIncome = true,
                emptyText = strings.pdfNoIncomeInPeriod
            )
            if (incomeCategorySorted.isNotEmpty()) {
                drawHorizontalBarChart(
                    sectionBannerTitle = strings.pdfIncomeSummaryChartTitle,
                    chartSubtitle = strings.pdfCategoryChartSubtitle,
                    rows = incomeCategorySorted.map { cat ->
                        PdfChartBarRow(
                            label = "${cat.category} (${cat.txCount})",
                            amountPaisa = cat.totalPaisa,
                            percentText = MoneyUtils.formatPercentFromPaisa(cat.totalPaisa, incomeTotalBase)
                        )
                    },
                    isIncome = true,
                    emptyText = strings.pdfNoIncomeInPeriod
                )
            }

            // 3. Separate Expense Summary via Charts (Highest to Lowest: Date-wise + Category-wise)
            drawSectionBanner(strings.pdfExpenseSummaryChartTitle, isIncome = false)
            val expenseTotalBase = totals.expensePaisa.coerceAtLeast(1L)
            drawHorizontalBarChart(
                sectionBannerTitle = strings.pdfExpenseSummaryChartTitle,
                chartSubtitle = strings.pdfDateChartSubtitle,
                rows = expenseDateBars.map { bar ->
                    val dateLabel = DateUtils.formatDisplay(bar.dateEpochDay)
                    val labelWithCount = if (bar.txCount > 1) "$dateLabel (${bar.txCount})" else dateLabel
                    PdfChartBarRow(
                        label = labelWithCount,
                        amountPaisa = bar.totalPaisa,
                        percentText = MoneyUtils.formatPercentFromPaisa(bar.totalPaisa, expenseTotalBase)
                    )
                },
                isIncome = false,
                emptyText = strings.pdfNoExpenseInPeriod
            )
            if (expenseCategorySorted.isNotEmpty()) {
                drawHorizontalBarChart(
                    sectionBannerTitle = strings.pdfExpenseSummaryChartTitle,
                    chartSubtitle = strings.pdfCategoryChartSubtitle,
                    rows = expenseCategorySorted.map { cat ->
                        PdfChartBarRow(
                            label = "${cat.category} (${cat.txCount})",
                            amountPaisa = cat.totalPaisa,
                            percentText = MoneyUtils.formatPercentFromPaisa(cat.totalPaisa, expenseTotalBase)
                        )
                    },
                    isIncome = false,
                    emptyText = strings.pdfNoExpenseInPeriod
                )
            }

            // 4. All Income Transactions sorted strictly chronologically by date
            drawChronologicalTransactionTable(
                sectionTitle = strings.pdfAllIncomeTitle,
                txList = incomeChronological,
                totalPaisa = totals.incomePaisa,
                isIncome = true,
                emptyText = strings.pdfNoIncomeInPeriod
            )

            // 5. All Expense Transactions sorted strictly chronologically by date
            drawChronologicalTransactionTable(
                sectionTitle = strings.pdfAllExpenseTitle,
                txList = expenseChronological,
                totalPaisa = totals.expensePaisa,
                isIncome = false,
                emptyText = strings.pdfNoExpenseInPeriod
            )

            finishCurrentPageIfAny()

            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }

        GeneratedReportPdf(
            file = outFile,
            pageCount = currentPageNumber.coerceAtLeast(1),
            periodTitle = periodTitle,
            suggestedFileName = suggestedFileName
        )
    }

    suspend fun renderPreviewBitmaps(file: File): List<Bitmap> = withContext(Dispatchers.IO) {
        if (!file.exists()) return@withContext emptyList()
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        pfd.use { descriptor ->
            val renderer = PdfRenderer(descriptor)
            renderer.use { pdf ->
                val result = ArrayList<Bitmap>(pdf.pageCount)
                val targetWidth = A4_WIDTH_PT * 2
                val targetHeight = A4_HEIGHT_PT * 2
                for (i in 0 until pdf.pageCount) {
                    val page = pdf.openPage(i)
                    page.use { p ->
                        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        p.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        result.add(bitmap)
                    }
                }
                result
            }
        }
    }

    suspend fun copyPdfToUri(
        contentResolver: ContentResolver,
        sourceFile: File,
        targetUri: Uri
    ) = withContext(Dispatchers.IO) {
        contentResolver.openOutputStream(targetUri)?.use { out ->
            sourceFile.inputStream().use { input ->
                input.copyTo(out)
            }
        } ?: error("Cannot open output stream for PDF")
    }

    fun createShareIntent(
        context: Context,
        pdfFile: File,
        chooserTitle: String
    ): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(shareIntent, chooserTitle)
    }

    private fun ellipsizeToWidth(text: String, paint: TextPaint, maxWidthPx: Float): String =
        TextUtils.ellipsize(text, paint, maxWidthPx, TextUtils.TruncateAt.END).toString()
}
