package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryTotal
import com.example.data.local.TypeTotals
import com.example.domain.model.TransactionType
import com.example.domain.util.MoneyUtils
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BeHisabiThemeExtras
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot

enum class ChartFocusMode(val label: String) {
    EXPENSE("ব্যয়ের খাত (%)"),
    INCOME("আয়ের খাত (%)"),
    COMBINED("আয় বনাম ব্যয় (%)")
}

data class PercentageSlice(
    val id: String,
    val label: String,
    val type: TransactionType,
    val amountPaisa: Long,
    val txCount: Int,
    val percentText: String,
    val sweepMillidegrees: Long,
    val color: Color
)

private val expenseChartPalette = listOf(
    Color(0xFF0F766E),
    Color(0xFFDC2626),
    Color(0xFFD97706),
    Color(0xFF2563EB),
    Color(0xFF7C3AED),
    Color(0xFF0891B2),
    Color(0xFFDB2777),
    Color(0xFF059669),
    Color(0xFFEA580C),
    Color(0xFF4F46E5),
    Color(0xFF65A30D),
    Color(0xFF0284C7),
    Color(0xFF9333EA),
    Color(0xFFE11D48),
    Color(0xFF0D9488),
    Color(0xFFB45309),
    Color(0xFF1D4ED8),
    Color(0xFF6D28D9),
    Color(0xFFBE185D),
    Color(0xFF475569)
)

private val incomeChartPalette = listOf(
    Color(0xFF047857),
    Color(0xFF0D9488),
    Color(0xFF2563EB),
    Color(0xFFD97706)
)

@Composable
fun PercentageChartSection(
    totals: TypeTotals,
    categoryTotals: List<CategoryTotal>,
    periodTitle: String,
    modifier: Modifier = Modifier
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    var focusMode by remember { mutableStateOf(ChartFocusMode.EXPENSE) }
    var selectedSliceIndex by remember(focusMode, categoryTotals, totals) { mutableIntStateOf(-1) }

    val slices: List<PercentageSlice> = remember(focusMode, categoryTotals, totals, financeColors, strings) {
        when (focusMode) {
            ChartFocusMode.EXPENSE -> {
                val items = categoryTotals
                    .filter { it.type == TransactionType.EXPENSE && it.totalPaisa > 0L }
                    .sortedByDescending { it.totalPaisa }
                val total = items.sumOf { it.totalPaisa }
                items.mapIndexed { index, item ->
                    PercentageSlice(
                        id = "EXP_${item.category}",
                        label = item.category,
                        type = TransactionType.EXPENSE,
                        amountPaisa = item.totalPaisa,
                        txCount = item.txCount,
                        percentText = MoneyUtils.formatPercentFromPaisa(item.totalPaisa, total),
                        sweepMillidegrees = MoneyUtils.calcSweepMillidegrees(item.totalPaisa, total),
                        color = expenseChartPalette[index % expenseChartPalette.size]
                    )
                }
            }
            ChartFocusMode.INCOME -> {
                val items = categoryTotals
                    .filter { it.type == TransactionType.INCOME && it.totalPaisa > 0L }
                    .sortedByDescending { it.totalPaisa }
                val total = items.sumOf { it.totalPaisa }
                items.mapIndexed { index, item ->
                    PercentageSlice(
                        id = "INC_${item.category}",
                        label = item.category,
                        type = TransactionType.INCOME,
                        amountPaisa = item.totalPaisa,
                        txCount = item.txCount,
                        percentText = MoneyUtils.formatPercentFromPaisa(item.totalPaisa, total),
                        sweepMillidegrees = MoneyUtils.calcSweepMillidegrees(item.totalPaisa, total),
                        color = incomeChartPalette[index % incomeChartPalette.size]
                    )
                }
            }
            ChartFocusMode.COMBINED -> {
                val incomeCount = categoryTotals.filter { it.type == TransactionType.INCOME }.sumOf { it.txCount }
                val expenseCount = categoryTotals.filter { it.type == TransactionType.EXPENSE }.sumOf { it.txCount }
                val combinedTotal = totals.incomePaisa + totals.expensePaisa
                buildList {
                    if (totals.incomePaisa > 0L) {
                        add(
                            PercentageSlice(
                                id = "COMBINED_INCOME",
                                label = strings.totalIncome,
                                type = TransactionType.INCOME,
                                amountPaisa = totals.incomePaisa,
                                txCount = incomeCount,
                                percentText = MoneyUtils.formatPercentFromPaisa(totals.incomePaisa, combinedTotal),
                                sweepMillidegrees = MoneyUtils.calcSweepMillidegrees(totals.incomePaisa, combinedTotal),
                                color = financeColors.income
                            )
                        )
                    }
                    if (totals.expensePaisa > 0L) {
                        add(
                            PercentageSlice(
                                id = "COMBINED_EXPENSE",
                                label = strings.totalExpense,
                                type = TransactionType.EXPENSE,
                                amountPaisa = totals.expensePaisa,
                                txCount = expenseCount,
                                percentText = MoneyUtils.formatPercentFromPaisa(totals.expensePaisa, combinedTotal),
                                sweepMillidegrees = MoneyUtils.calcSweepMillidegrees(totals.expensePaisa, combinedTotal),
                                color = financeColors.expense
                            )
                        )
                    }
                }
            }
        }
    }

    val totalForFocusPaisa = remember(slices) { slices.sumOf { it.amountPaisa } }
    val selectedSlice = slices.getOrNull(selectedSliceIndex)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Focus mode chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChartFocusMode.entries.forEach { mode ->
                val isSelected = focusMode == mode
                FilterChip(
                    selected = isSelected,
                    onClick = { focusMode = mode },
                    label = {
                        Text(
                            text = strings.chartFocusLabel(mode),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("chart_focus_${mode.name.lowercase()}")
                )
            }
        }

        // Donut Chart Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${strings.chartTitlePrefix} — ${strings.chartFocusLabel(focusMode)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = periodTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (selectedSlice != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = selectedSlice.color.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = selectedSlice.percentText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = selectedSlice.color,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (slices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = strings.noDataInPeriod,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    PieChartWithArrowCallouts(
                        slices = slices,
                        totalAmountText = MoneyUtils.formatBdt(totalForFocusPaisa),
                        centerLabel = when (focusMode) {
                            ChartFocusMode.EXPENSE -> strings.totalExpense
                            ChartFocusMode.INCOME -> strings.totalIncome
                            ChartFocusMode.COMBINED -> strings.totalVolume
                        },
                        selectedIndex = selectedSliceIndex,
                        onSliceSelected = { idx ->
                            selectedSliceIndex = if (selectedSliceIndex == idx) -1 else idx
                        }
                    )

                    if (slices.size > 8) {
                        Text(
                            text = strings.top8ChartHint(slices.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = if (selectedSlice == null) {
                            strings.tapChartHint
                        } else {
                            "${selectedSlice.label}: ${MoneyUtils.formatBdt(selectedSlice.amountPaisa)} (${selectedSlice.percentText})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Ranked Percentage Breakdown Rows
        slices.forEachIndexed { index, slice ->
            val isHighlighted = selectedSliceIndex == index
            PercentageSliceRow(
                slice = slice,
                highlighted = isHighlighted,
                onClick = {
                    selectedSliceIndex = if (selectedSliceIndex == index) -1 else index
                }
            )
        }
    }
}

private data class IndexedSliceArc(
    val index: Int,
    val slice: PercentageSlice,
    val startAngleDeg: Float,
    val sweepAngleDeg: Float,
    val midAngleDeg: Float
)

private data class CalloutSlot(
    val arc: IndexedSliceArc,
    val isRight: Boolean,
    val slotYDp: Dp
)

@Composable
private fun PieChartWithArrowCallouts(
    slices: List<PercentageSlice>,
    totalAmountText: String,
    centerLabel: String,
    selectedIndex: Int,
    onSliceSelected: (Int) -> Unit
) {
    val selected = slices.getOrNull(selectedIndex)
    val surfaceColor = MaterialTheme.colorScheme.surface

    // Precompute arc angles for every slice (starting from 12 o'clock / -90 deg)
    val arcs = remember(slices) {
        var currentStart = -90f
        slices.mapIndexed { idx, slice ->
            val sweep = if (slices.size == 1) {
                360f
            } else {
                (slice.sweepMillidegrees / 1000f).coerceAtLeast(0.8f)
            }
            val mid = currentStart + sweep / 2f
            val item = IndexedSliceArc(
                index = idx,
                slice = slice,
                startAngleDeg = currentStart,
                sweepAngleDeg = sweep,
                midAngleDeg = mid
            )
            currentStart += sweep
            item
        }
    }

    // Show arrow callouts for top 8 slices so labels stay legible without colliding
    val topCalloutArcs = remember(arcs) {
        arcs.sortedByDescending { it.slice.amountPaisa }.take(8)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("percentage_donut_chart")
    ) {
        val totalWidthDp = maxWidth
        val labelColWidthDp = (totalWidthDp * 0.30f).coerceIn(86.dp, 152.dp)
        val pieDiameterDp = (totalWidthDp - (labelColWidthDp * 2f) - 44.dp).coerceIn(108.dp, 176.dp)
        val pieRadiusDp = pieDiameterDp / 2f

        val rightArcsRaw = topCalloutArcs.filter { arc ->
            val rad = arc.midAngleDeg * PI / 180.0
            cos(rad) >= 0.0
        }.sortedBy { arc ->
            sin(arc.midAngleDeg * PI / 180.0)
        }

        val leftArcsRaw = topCalloutArcs.filter { arc ->
            val rad = arc.midAngleDeg * PI / 180.0
            cos(rad) < 0.0
        }.sortedBy { arc ->
            sin(arc.midAngleDeg * PI / 180.0)
        }

        val maxSideCount = maxOf(rightArcsRaw.size, leftArcsRaw.size, 1)
        val chartHeightDp = maxOf(232.dp, (maxSideCount * 50).dp)
        val verticalPadDp = 18.dp
        val usableHeightDp = (chartHeightDp - verticalPadDp * 2f).coerceAtLeast(100.dp)

        val calloutSlots = remember(rightArcsRaw, leftArcsRaw, chartHeightDp) {
            buildList {
                if (rightArcsRaw.isNotEmpty()) {
                    val step = usableHeightDp / rightArcsRaw.size
                    rightArcsRaw.forEachIndexed { i, arc ->
                        add(
                            CalloutSlot(
                                arc = arc,
                                isRight = true,
                                slotYDp = verticalPadDp + step * (i + 0.5f)
                            )
                        )
                    }
                }
                if (leftArcsRaw.isNotEmpty()) {
                    val step = usableHeightDp / leftArcsRaw.size
                    leftArcsRaw.forEachIndexed { i, arc ->
                        add(
                            CalloutSlot(
                                arc = arc,
                                isRight = false,
                                slotYDp = verticalPadDp + step * (i + 0.5f)
                            )
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(chartHeightDp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(arcs, pieRadiusDp) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val dist = hypot(dx, dy)
                            val radiusPx = pieRadiusDp.toPx()
                            val innerHolePx = radiusPx * 0.40f
                            if (dist in innerHolePx..radiusPx) {
                                var angleDeg = (atan2(dy, dx) * 180.0 / PI).toFloat() + 90f
                                if (angleDeg < 0f) angleDeg += 360f
                                var acc = 0f
                                for (arc in arcs) {
                                    if (angleDeg >= acc && angleDeg <= acc + arc.sweepAngleDeg) {
                                        onSliceSelected(arc.index)
                                        break
                                    }
                                    acc += arc.sweepAngleDeg
                                }
                            } else {
                                onSliceSelected(-1)
                            }
                        }
                    }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val radiusPx = pieRadiusDp.toPx()
                val innerHolePx = radiusPx * 0.42f
                val labelColWidthPx = labelColWidthDp.toPx()
                val arrowSizePx = 5.5.dp.toPx()

                // 1. Draw Pie Slices
                if (arcs.size == 1) {
                    val only = arcs.first()
                    drawCircle(
                        color = only.slice.color,
                        radius = radiusPx,
                        center = Offset(cx, cy)
                    )
                } else {
                    arcs.forEach { arc ->
                        val isSel = arc.index == selectedIndex
                        val alpha = if (selectedIndex >= 0 && !isSel) 0.42f else 1f
                        val drawRadius = if (isSel) radiusPx + 4.dp.toPx() else radiusPx
                        drawArc(
                            color = arc.slice.color.copy(alpha = alpha),
                            startAngle = arc.startAngleDeg,
                            sweepAngle = arc.sweepAngleDeg,
                            useCenter = true,
                            topLeft = Offset(cx - drawRadius, cy - drawRadius),
                            size = Size(drawRadius * 2f, drawRadius * 2f)
                        )
                        drawArc(
                            color = surfaceColor,
                            startAngle = arc.startAngleDeg,
                            sweepAngle = arc.sweepAngleDeg,
                            useCenter = true,
                            topLeft = Offset(cx - drawRadius, cy - drawRadius),
                            size = Size(drawRadius * 2f, drawRadius * 2f),
                            style = Stroke(width = 1.4.dp.toPx())
                        )
                    }
                }

                // 2. Inner crisp donut-pie hub for center summary
                drawCircle(
                    color = surfaceColor,
                    radius = innerHolePx,
                    center = Offset(cx, cy)
                )

                // 3. Draw Leader Lines & Arrowheads to Side Category Labels
                calloutSlots.forEach { slot ->
                    val arc = slot.arc
                    val isSel = arc.index == selectedIndex
                    val lineAlpha = if (selectedIndex >= 0 && !isSel) 0.35f else 0.95f
                    val lineColor = arc.slice.color.copy(alpha = lineAlpha)
                    val strokeW = if (isSel) 2.2.dp.toPx() else 1.4.dp.toPx()

                    val rad = arc.midAngleDeg * PI / 180.0
                    val cosA = cos(rad).toFloat()
                    val sinA = sin(rad).toFloat()

                    val anchorX = cx + radiusPx * cosA
                    val anchorY = cy + radiusPx * sinA
                    val slotYPx = slot.slotYDp.toPx()

                    val tipX = if (slot.isRight) {
                        size.width - labelColWidthPx - 4.dp.toPx()
                    } else {
                        labelColWidthPx + 4.dp.toPx()
                    }

                    val rawElbowX = cx + (radiusPx + 10.dp.toPx()) * cosA
                    val rawElbowY = cy + (radiusPx + 10.dp.toPx()) * sinA
                    val bendX = if (slot.isRight) {
                        (tipX - 10.dp.toPx()).coerceAtLeast(cx + radiusPx + 4.dp.toPx())
                    } else {
                        (tipX + 10.dp.toPx()).coerceAtMost(cx - radiusPx - 4.dp.toPx())
                    }
                    val elbowX = if (slot.isRight) {
                        rawElbowX.coerceIn(anchorX, bendX)
                    } else {
                        rawElbowX.coerceIn(bendX, anchorX)
                    }

                    // Anchor dot on pie rim
                    drawCircle(
                        color = lineColor,
                        radius = 2.6.dp.toPx(),
                        center = Offset(anchorX, anchorY)
                    )

                    // Leader line segments
                    val leaderPath = Path().apply {
                        moveTo(anchorX, anchorY)
                        lineTo(elbowX, rawElbowY)
                        lineTo(bendX, slotYPx)
                        lineTo(
                            if (slot.isRight) tipX - arrowSizePx else tipX + arrowSizePx,
                            slotYPx
                        )
                    }
                    drawPath(
                        path = leaderPath,
                        color = lineColor,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    // Arrowhead pointing directly at the side category name
                    val arrowHead = Path().apply {
                        if (slot.isRight) {
                            moveTo(tipX, slotYPx)
                            lineTo(tipX - arrowSizePx, slotYPx - arrowSizePx * 0.65f)
                            lineTo(tipX - arrowSizePx, slotYPx + arrowSizePx * 0.65f)
                        } else {
                            moveTo(tipX, slotYPx)
                            lineTo(tipX + arrowSizePx, slotYPx - arrowSizePx * 0.65f)
                            lineTo(tipX + arrowSizePx, slotYPx + arrowSizePx * 0.65f)
                        }
                        close()
                    }
                    drawPath(path = arrowHead, color = lineColor)
                }
            }

            // Center summary text inside pie hub
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(pieDiameterDp * 0.40f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = selected?.percentText ?: centerLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = selected?.color ?: MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = selected?.let { MoneyUtils.formatBdt(it.amountPaisa) } ?: totalAmountText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = selected?.color ?: MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Left & Right Category Name Labels right next to arrow tips
            calloutSlots.forEach { slot ->
                val arc = slot.arc
                val isSel = arc.index == selectedIndex
                val labelHeight = 44.dp
                val xOffset = if (slot.isRight) totalWidthDp - labelColWidthDp else 0.dp
                val yOffset = (slot.slotYDp - (labelHeight / 2f)).coerceIn(0.dp, chartHeightDp - labelHeight)

                Box(
                    modifier = Modifier
                        .offset(x = xOffset, y = yOffset)
                        .width(labelColWidthDp)
                        .height(labelHeight)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSel) arc.slice.color.copy(alpha = 0.14f) else Color.Transparent
                        )
                        .clickable { onSliceSelected(arc.index) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("pie_callout_${arc.slice.label}"),
                    contentAlignment = if (slot.isRight) Alignment.CenterStart else Alignment.CenterEnd
                ) {
                    Column(
                        horizontalAlignment = if (slot.isRight) Alignment.Start else Alignment.End
                    ) {
                        Text(
                            text = arc.slice.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                lineHeight = 13.sp
                            ),
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSel) arc.slice.color else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = if (slot.isRight) TextAlign.Start else TextAlign.End
                        )
                        Text(
                            text = arc.slice.percentText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = arc.slice.color,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PercentageSliceRow(
    slice: PercentageSlice,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val barFraction = (slice.sweepMillidegrees / 360_000f).coerceIn(0.02f, 1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("percentage_row_${slice.label}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) {
                slice.color.copy(alpha = 0.08f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) slice.color else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(slice.color.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(slice.label, slice.type),
                        contentDescription = null,
                        tint = slice.color,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = slice.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = LocalAppStrings.current.txCountLabel(slice.txCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = slice.color.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = slice.percentText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = slice.color,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = MoneyUtils.formatBdt(slice.amountPaisa),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = slice.color
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(barFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(slice.color)
                )
            }
        }
    }
}
