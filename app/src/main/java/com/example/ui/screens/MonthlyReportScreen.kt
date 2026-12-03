package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryTotal
import com.example.data.local.DailyTotal
import com.example.data.local.TransactionEntity
import com.example.data.pdf.GeneratedReportPdf
import com.example.domain.model.TransactionType
import com.example.domain.util.AppYearMonth
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyUtils
import com.example.ui.ReportPeriod
import com.example.ui.ReportUiState
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.PercentageChartSection
import com.example.ui.components.ReportPdfPreviewDialog
import com.example.ui.components.categoryIcon
import com.example.ui.groupDayTransactionsByCategory
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.BengaliAppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BeHisabiThemeExtras

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthlyReportScreen(
    uiState: ReportUiState,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onSelectDay: (Long) -> Unit,
    onPreviousWeek: () -> Unit = {},
    onNextWeek: () -> Unit = {},
    onSelectWeekAnchor: (Long) -> Unit = {},
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (AppYearMonth) -> Unit,
    onPreviousYear: () -> Unit,
    onNextYear: () -> Unit,
    onSelectCustomRange: (Long, Long) -> Unit = { _, _ -> },
    onGeneratePdf: (suspend () -> Result<GeneratedReportPdf>)? = null,
    onShowMessage: (String) -> Unit = {},
    onEditTransaction: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Percentage Chart, 1 = Category List, 2 = Daily
    var expandedDates by remember { mutableStateOf(emptySet<Long>()) }
    var expandedCategories by remember { mutableStateOf(emptySet<Pair<TransactionType, String>>()) }
    var showDayPicker by remember { mutableStateOf(false) }
    var showWeekAnchorPicker by remember { mutableStateOf(false) }
    var showCustomRangePicker by remember { mutableStateOf(false) }
    var showPdfPreview by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            reportPartItems(
                uiState = uiState,
                strings = strings,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                expandedDates = expandedDates,
                onToggleDateExpand = { epochDay ->
                    expandedDates = if (epochDay in expandedDates) {
                        expandedDates - epochDay
                    } else {
                        expandedDates + epochDay
                    }
                },
                onSetExpandedDates = { expandedDates = it },
                expandedCategories = expandedCategories,
                onToggleCategoryExpand = { key ->
                    expandedCategories = if (key in expandedCategories) {
                        expandedCategories - key
                    } else {
                        expandedCategories + key
                    }
                },
                onSetExpandedCategories = { expandedCategories = it },
                onEditTransaction = onEditTransaction,
                onSelectPeriod = onSelectPeriod,
                onPreviousDay = onPreviousDay,
                onNextDay = onNextDay,
                onOpenDayPicker = { showDayPicker = true },
                onPreviousWeek = onPreviousWeek,
                onNextWeek = onNextWeek,
                onOpenWeekPicker = { showWeekAnchorPicker = true },
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onSelectMonth = onSelectMonth,
                onPreviousYear = onPreviousYear,
                onNextYear = onNextYear,
                onOpenCustomRangePicker = { showCustomRangePicker = true },
                onOpenPdfPreview = onGeneratePdf?.let { { showPdfPreview = true } }
            )
        }
    }

    if (showDayPicker) {
        ReportDayPickerDialog(
            initialEpochDay = uiState.selectedDateEpochDay,
            onSelectDay = onSelectDay,
            onDismiss = { showDayPicker = false }
        )
    }

    if (showWeekAnchorPicker) {
        ReportDayPickerDialog(
            initialEpochDay = uiState.selectedWeekAnchorEpochDay,
            onSelectDay = onSelectWeekAnchor,
            onDismiss = { showWeekAnchorPicker = false }
        )
    }

    if (showCustomRangePicker) {
        ReportCustomDateRangeDialog(
            initialStartEpochDay = uiState.customStartEpochDay,
            initialEndEpochDay = uiState.customEndEpochDay,
            onSelectRange = onSelectCustomRange,
            onDismiss = { showCustomRangePicker = false }
        )
    }

    if (showPdfPreview && onGeneratePdf != null) {
        ReportPdfPreviewDialog(
            uiState = uiState,
            onSelectPeriod = onSelectPeriod,
            onPreviousDay = onPreviousDay,
            onNextDay = onNextDay,
            onSelectDay = onSelectDay,
            onPreviousWeek = onPreviousWeek,
            onNextWeek = onNextWeek,
            onSelectWeekAnchor = onSelectWeekAnchor,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            onSelectMonth = onSelectMonth,
            onPreviousYear = onPreviousYear,
            onNextYear = onNextYear,
            onSelectCustomRange = onSelectCustomRange,
            generatePdf = onGeneratePdf,
            onShowMessage = onShowMessage,
            onDismiss = { showPdfPreview = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
fun LazyListScope.reportPartItems(
    uiState: ReportUiState,
    strings: AppStrings = BengaliAppStrings,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    expandedDates: Set<Long> = emptySet(),
    onToggleDateExpand: (Long) -> Unit = {},
    onSetExpandedDates: (Set<Long>) -> Unit = {},
    expandedCategories: Set<Pair<TransactionType, String>> = emptySet(),
    onToggleCategoryExpand: (Pair<TransactionType, String>) -> Unit = {},
    onSetExpandedCategories: (Set<Pair<TransactionType, String>>) -> Unit = {},
    onEditTransaction: ((Long) -> Unit)? = null,
    onSelectPeriod: (ReportPeriod) -> Unit,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenDayPicker: () -> Unit,
    onPreviousWeek: () -> Unit = {},
    onNextWeek: () -> Unit = {},
    onOpenWeekPicker: () -> Unit = {},
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (AppYearMonth) -> Unit,
    onPreviousYear: () -> Unit,
    onNextYear: () -> Unit,
    onOpenCustomRangePicker: () -> Unit = {},
    onOpenPdfPreview: (() -> Unit)? = null,
    onOpenFullReport: (() -> Unit)? = null
) {
    item(key = "report_header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.reportAndChartTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onOpenPdfPreview != null) {
                    FilledTonalButton(
                        onClick = onOpenPdfPreview,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("open_pdf_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PictureAsPdf,
                            contentDescription = strings.pdfA4ButtonLabel,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.pdfA4ButtonLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (onOpenFullReport != null) {
                    TextButton(
                        onClick = onOpenFullReport,
                        modifier = Modifier.testTag("home_full_report_button")
                    ) {
                        Text(strings.detailsButton)
                    }
                }
            }
        }
    }

    // 6 Time Scopes: দৈনিক, সাপ্তাহিক, মাসিক, বাৎসরিক, নির্দিষ্ট তারিখ, সকল হিসাব
    item(key = "report_period_chips") {
        ReportPeriodChipsRow(
            selectedPeriod = uiState.selectedPeriod,
            strings = strings,
            onSelectPeriod = onSelectPeriod
        )
    }

    // Context Selector Bar for the chosen period
    item(key = "report_period_selector") {
        ReportPeriodSelectorBar(
            uiState = uiState,
            strings = strings,
            onPreviousDay = onPreviousDay,
            onNextDay = onNextDay,
            onOpenDayPicker = onOpenDayPicker,
            onPreviousWeek = onPreviousWeek,
            onNextWeek = onNextWeek,
            onOpenWeekPicker = onOpenWeekPicker,
            onPreviousMonth = onPreviousMonth,
            onNextMonth = onNextMonth,
            onSelectMonth = onSelectMonth,
            onPreviousYear = onPreviousYear,
            onNextYear = onNextYear,
            onOpenCustomRangePicker = onOpenCustomRangePicker
        )
    }

    // Period Totals Card + Income vs Expense % Split Bar
    item(key = "report_totals_card") {
        val financeColors = BeHisabiThemeExtras.financeColors
        val combined = uiState.monthTotals.incomePaisa + uiState.monthTotals.expensePaisa
        val incPercent = MoneyUtils.formatPercentFromPaisa(uiState.monthTotals.incomePaisa, combined)
        val expPercent = MoneyUtils.formatPercentFromPaisa(uiState.monthTotals.expensePaisa, combined)
        val incBarSweep = MoneyUtils.calcSweepMillidegrees(uiState.monthTotals.incomePaisa, combined)
        val incFraction = if (combined > 0L) (incBarSweep / 360_000f).coerceIn(0f, 1f) else 0.5f

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReportStatTile(
                        label = strings.totalIncomeWithPercent(incPercent),
                        amount = MoneyUtils.formatBdt(uiState.monthTotals.incomePaisa),
                        color = financeColors.income,
                        container = financeColors.incomeContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("report_month_income")
                    )
                    ReportStatTile(
                        label = strings.totalExpenseWithPercent(expPercent),
                        amount = MoneyUtils.formatBdt(uiState.monthTotals.expensePaisa),
                        color = financeColors.expense,
                        container = financeColors.expenseContainer.copy(alpha = 0.55f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("report_month_expense")
                    )
                }

                if (combined > 0L) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(financeColors.expense)
                    ) {
                        if (incFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(incFraction)
                                    .fillMaxHeight()
                                    .background(financeColors.income)
                            )
                        }
                    }
                }

                val net = uiState.monthTotals.netPaisa
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.netBalance,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = MoneyUtils.formatBdt(net, showPlusSign = true),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (net >= 0) financeColors.income else financeColors.expense,
                            modifier = Modifier.testTag("report_month_net")
                        )
                    }
                }
            }
        }
    }

    // Tab switcher: শতাংশ চার্ট / ক্যাটাগরি হিসাব / দিনভিত্তিক হিসাব
    item(key = "report_tab_row") {
        SecondaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) },
                text = { Text(strings.tabPercentageChart, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("report_tab_chart")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) },
                text = { Text(strings.tabCategoryBreakdown, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("report_tab_category")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { onSelectTab(2) },
                text = { Text(strings.tabDailyBreakdown, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("report_tab_daily")
            )
        }
    }

    when (selectedTab) {
        0 -> {
            item(key = "report_percentage_chart") {
                val periodTitle = formatReportPeriodTitle(uiState, strings)
                PercentageChartSection(
                    totals = uiState.monthTotals,
                    categoryTotals = uiState.categoryTotals,
                    periodTitle = periodTitle
                )
            }
        }
        1 -> {
            if (uiState.categoryTotals.isEmpty()) {
                item(key = "report_empty_categories") { EmptyReportMessage() }
            } else {
                item(key = "report_cat_expand_hint") {
                    val allKeys = uiState.categoryTotals.map { it.type to it.category }.toSet()
                    val allExpanded = allKeys.isNotEmpty() && allKeys.all { it in expandedCategories }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.categorySummaryExpandHint,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.categoryTotals.size > 1) {
                            TextButton(
                                onClick = {
                                    onSetExpandedCategories(if (allExpanded) emptySet() else allKeys)
                                },
                                modifier = Modifier.testTag("report_cat_expand_all_button")
                            ) {
                                Text(
                                    text = if (allExpanded) strings.collapseAllButton else strings.expandAllButton,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
                val maxCategoryPaisa = uiState.categoryTotals.maxOfOrNull { it.totalPaisa }?.coerceAtLeast(1L) ?: 1L
                items(
                    items = uiState.categoryTotals,
                    key = { "REPORT_CAT_${it.type.name}_${it.category}" }
                ) { item ->
                    val catKey = item.type to item.category
                    CategoryBreakdownRow(
                        item = item,
                        maxPaisa = maxCategoryPaisa,
                        transactions = uiState.transactionsByCategory[catKey].orEmpty(),
                        isExpanded = catKey in expandedCategories,
                        onToggleExpand = { onToggleCategoryExpand(catKey) },
                        onEditTransaction = onEditTransaction
                    )
                }
            }
        }
        else -> {
            if (uiState.dailyTotals.isEmpty()) {
                item(key = "report_empty_daily") { EmptyReportMessage() }
            } else {
                item(key = "report_daily_expand_hint") {
                    val allDates = uiState.dailyTotals.map { it.dateEpochDay }.toSet()
                    val allExpanded = allDates.isNotEmpty() && allDates.all { it in expandedDates }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.dailySummaryExpandHint,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.dailyTotals.size > 1) {
                            TextButton(
                                onClick = {
                                    onSetExpandedDates(if (allExpanded) emptySet() else allDates)
                                },
                                modifier = Modifier.testTag("report_daily_expand_all_button")
                            ) {
                                Text(
                                    text = if (allExpanded) strings.collapseAllButton else strings.expandAllButton,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
                items(
                    items = uiState.dailyTotals,
                    key = { "REPORT_DAILY_${it.dateEpochDay}" }
                ) { daily ->
                    val dayTransactions = uiState.transactionsByDate[daily.dateEpochDay].orEmpty()
                    DailyBreakdownRow(
                        daily = daily,
                        transactions = dayTransactions,
                        isExpanded = daily.dateEpochDay in expandedDates,
                        onToggleExpand = { onToggleDateExpand(daily.dateEpochDay) },
                        onEditTransaction = onEditTransaction
                    )
                }
            }
        }
    }
}

@Composable
fun ReportPeriodChipsRow(
    selectedPeriod: ReportPeriod,
    strings: AppStrings,
    onSelectPeriod: (ReportPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReportPeriod.entries.forEach { period ->
            FilterChip(
                selected = selectedPeriod == period,
                onClick = { onSelectPeriod(period) },
                label = {
                    Text(
                        text = strings.reportPeriodLabel(period),
                        fontWeight = if (selectedPeriod == period) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("report_period_${period.name.lowercase()}")
            )
        }
    }
}

@Composable
fun ReportPeriodSelectorBar(
    uiState: ReportUiState,
    strings: AppStrings,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenDayPicker: () -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onOpenWeekPicker: () -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (AppYearMonth) -> Unit,
    onPreviousYear: () -> Unit,
    onNextYear: () -> Unit,
    onOpenCustomRangePicker: () -> Unit
) {
    val periodTitle = formatReportPeriodTitle(uiState, strings)
    when (uiState.selectedPeriod) {
        ReportPeriod.DAILY -> {
            DaySelectorBar(
                epochDay = uiState.selectedDateEpochDay,
                onPreviousDay = onPreviousDay,
                onNextDay = onNextDay,
                onOpenCalendar = onOpenDayPicker
            )
        }
        ReportPeriod.WEEKLY -> {
            WeekSelectorBar(
                weekStartEpochDay = uiState.weekStartEpochDay,
                weekEndEpochDay = uiState.weekEndEpochDay,
                onPreviousWeek = onPreviousWeek,
                onNextWeek = onNextWeek,
                onOpenCalendar = onOpenWeekPicker
            )
        }
        ReportPeriod.MONTHLY -> {
            MonthSelectorBar(
                selectedMonth = uiState.selectedMonth,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
                onSelectMonth = onSelectMonth,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            )
        }
        ReportPeriod.YEARLY -> {
            YearSelectorBar(
                year = uiState.selectedYear,
                onPreviousYear = onPreviousYear,
                onNextYear = onNextYear
            )
        }
        ReportPeriod.CUSTOM -> {
            CustomDateRangeBar(
                startEpochDay = uiState.customStartEpochDay,
                endEpochDay = uiState.customEndEpochDay,
                onOpenRangePicker = onOpenCustomRangePicker
            )
        }
        ReportPeriod.ALL_TIME -> {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = periodTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDayPickerDialog(
    initialEpochDay: Long,
    onSelectDay: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(initialEpochDay)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        onSelectDay(DateUtils.utcMillisToEpochDay(millis))
                    }
                    onDismiss()
                }
            ) {
                Text(strings.selectButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton)
            }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportCustomDateRangeDialog(
    initialStartEpochDay: Long,
    initialEndEpochDay: Long,
    onSelectRange: (Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val rangeState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = DateUtils.epochDayToUtcMillis(initialStartEpochDay),
        initialSelectedEndDateMillis = DateUtils.epochDayToUtcMillis(initialEndEpochDay)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = rangeState.selectedStartDateMillis != null,
                onClick = {
                    val startMillis = rangeState.selectedStartDateMillis
                    if (startMillis != null) {
                        val endMillis = rangeState.selectedEndDateMillis ?: startMillis
                        onSelectRange(
                            DateUtils.utcMillisToEpochDay(startMillis),
                            DateUtils.utcMillisToEpochDay(endMillis)
                        )
                    }
                    onDismiss()
                }
            ) {
                Text(strings.selectButton)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelButton)
            }
        }
    ) {
        DateRangePicker(
            state = rangeState,
            title = {
                Text(
                    text = strings.customDateRangeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            },
            modifier = Modifier.height(460.dp)
        )
    }
}

fun formatReportPeriodTitle(uiState: ReportUiState, strings: AppStrings): String = when (uiState.selectedPeriod) {
    ReportPeriod.DAILY -> if (strings.isEnglish) {
        "Daily: ${DateUtils.formatDisplay(uiState.selectedDateEpochDay)}"
    } else {
        "দৈনিক: ${DateUtils.formatDisplay(uiState.selectedDateEpochDay)}"
    }
    ReportPeriod.WEEKLY -> {
        val start = DateUtils.formatDisplay(uiState.weekStartEpochDay)
        val end = DateUtils.formatDisplay(uiState.weekEndEpochDay)
        if (strings.isEnglish) "Weekly: $start — $end" else "সাপ্তাহিক: $start — $end"
    }
    ReportPeriod.MONTHLY -> if (strings.isEnglish) {
        "Monthly: ${strings.yearMonthLabel(uiState.selectedMonth)}"
    } else {
        "মাসিক: ${strings.yearMonthLabel(uiState.selectedMonth)}"
    }
    ReportPeriod.YEARLY -> if (strings.isEnglish) {
        "Yearly: ${uiState.selectedYear}"
    } else {
        "বাৎসরিক: ${uiState.selectedYear}"
    }
    ReportPeriod.CUSTOM -> {
        val start = DateUtils.formatDisplay(uiState.customStartEpochDay)
        val end = DateUtils.formatDisplay(uiState.customEndEpochDay)
        if (start == end) {
            if (strings.isEnglish) "Date: $start" else "নির্দিষ্ট তারিখ: $start"
        } else {
            if (strings.isEnglish) "Custom: $start — $end" else "তারিখের পরিসর: $start — $end"
        }
    }
    ReportPeriod.ALL_TIME -> {
        val min = uiState.minDateEpochDay
        val max = uiState.maxDateEpochDay
        if (min != null && max != null) {
            if (strings.isEnglish) {
                "All Time: ${DateUtils.formatDisplay(min)} — ${DateUtils.formatDisplay(max)}"
            } else {
                "সকল হিসাব: ${DateUtils.formatDisplay(min)} — ${DateUtils.formatDisplay(max)}"
            }
        } else {
            if (strings.isEnglish) "All Time (Combined)" else "সকল হিসাব (একত্রে)"
        }
    }
}

@Composable
private fun DaySelectorBar(
    epochDay: Long,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousDay,
                modifier = Modifier.testTag("day_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = strings.cdPreviousPeriod
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenCalendar)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = strings.cdSelectDate,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = DateUtils.formatDisplay(epochDay),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = onNextDay,
                modifier = Modifier.testTag("day_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = strings.cdNextPeriod
                )
            }
        }
    }
}

@Composable
private fun WeekSelectorBar(
    weekStartEpochDay: Long,
    weekEndEpochDay: Long,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onOpenCalendar: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousWeek,
                modifier = Modifier.testTag("week_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = strings.cdPreviousPeriod
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenCalendar)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = strings.cdSelectDate,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${DateUtils.formatDisplay(weekStartEpochDay)} — ${DateUtils.formatDisplay(weekEndEpochDay)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onNextWeek,
                modifier = Modifier.testTag("week_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = strings.cdNextPeriod
                )
            }
        }
    }
}

@Composable
private fun CustomDateRangeBar(
    startEpochDay: Long,
    endEpochDay: Long,
    onOpenRangePicker: () -> Unit
) {
    val strings = LocalAppStrings.current
    val startStr = DateUtils.formatDisplay(startEpochDay)
    val endStr = DateUtils.formatDisplay(endEpochDay)
    val rangeLabel = if (startStr == endStr) startStr else "$startStr — $endStr"

    Surface(
        onClick = onOpenRangePicker,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("custom_date_range_button"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.customDateRangeTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = rangeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = strings.cdSelectDate,
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun YearSelectorBar(
    year: Int,
    onPreviousYear: () -> Unit,
    onNextYear: () -> Unit
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPreviousYear,
                modifier = Modifier.testTag("year_prev_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = strings.previousYearCd
                )
            }
            Text(
                text = strings.yearTitle(year),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(
                onClick = onNextYear,
                modifier = Modifier.testTag("year_next_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = strings.nextYearCd
                )
            }
        }
    }
}

@Composable
private fun ReportStatTile(
    label: String,
    amount: String,
    color: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = container
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun CategoryBreakdownRow(
    item: CategoryTotal,
    maxPaisa: Long,
    transactions: List<TransactionEntity>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEditTransaction: ((Long) -> Unit)? = null
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    val isIncome = item.type == TransactionType.INCOME
    val accent = if (isIncome) financeColors.income else financeColors.expense
    val container = if (isIncome) financeColors.incomeContainer else financeColors.expenseContainer
    val permille = ((item.totalPaisa * 1000L) / maxPaisa).coerceIn(20L, 1000L)
    val fraction = permille.toInt() / 1000f
    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "report_cat_arrow"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_cat_card_${item.type.name}_${item.category}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isExpanded) 1.4.dp else 1.dp,
            color = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .minimumInteractiveComponentSize()
                    .padding(14.dp)
                    .testTag("report_cat_header_${item.type.name}_${item.category}"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(container),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon(item.category, item.type),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.category,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.txCountLabel(item.txCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = MoneyUtils.formatBdt(
                                if (isIncome) item.totalPaisa else -item.totalPaisa,
                                showPlusSign = true
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = if (isExpanded) {
                                strings.cdCollapseCategoryTransactions
                            } else {
                                strings.cdExpandCategoryTransactions
                            },
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(arrowRotation)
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
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(accent)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (transactions.isEmpty()) {
                        Text(
                            text = strings.noTransactionsInPeriod,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        transactions.forEach { tx ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (onEditTransaction != null) {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { onEditTransaction(tx.id) }
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = DateUtils.formatDisplayWithDay(tx.dateEpochDay, strings.isEnglish),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (tx.description.isNotBlank()) {
                                            Text(
                                                text = tx.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = MoneyUtils.formatBdt(
                                            if (isIncome) tx.amountPaisa else -tx.amountPaisa,
                                            showPlusSign = true
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyBreakdownRow(
    daily: DailyTotal,
    transactions: List<TransactionEntity>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEditTransaction: ((Long) -> Unit)? = null
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "daily_expand_arrow"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_daily_card_${daily.dateEpochDay}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isExpanded) 1.4.dp else 1.dp,
            color = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("report_daily_header_${daily.dateEpochDay}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = DateUtils.formatDisplayWithDay(daily.dateEpochDay, strings.isEnglish),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (transactions.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = strings.totalTxSummaryValue(transactions.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = strings.dailyIncomeLabel(MoneyUtils.formatBdt(daily.incomePaisa)),
                            style = MaterialTheme.typography.bodySmall,
                            color = financeColors.income,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = strings.dailyExpenseLabel(MoneyUtils.formatBdt(daily.expensePaisa)),
                            style = MaterialTheme.typography.bodySmall,
                            color = financeColors.expense,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val net = daily.netPaisa
                    Text(
                        text = MoneyUtils.formatBdt(net, showPlusSign = true),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (net >= 0) financeColors.income else financeColors.expense
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (isExpanded) {
                            strings.cdCollapseDateTransactions
                        } else {
                            strings.cdExpandDateTransactions
                        },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(arrowRotation)
                    )
                }
            }

            AnimatedVisibility(visible = isExpanded) {
                val categoryGroups = remember(transactions) {
                    groupDayTransactionsByCategory(transactions)
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (categoryGroups.isEmpty()) {
                        Text(
                            text = strings.noTransactionsInPeriod,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        categoryGroups.forEach { catGroup ->
                            val isIncome = catGroup.type == TransactionType.INCOME
                            val accent = if (isIncome) financeColors.income else financeColors.expense
                            val iconBg = if (isIncome) financeColors.incomeContainer else financeColors.expenseContainer
                            val onIconBg = if (isIncome) financeColors.onIncomeContainer else financeColors.onExpenseContainer

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Category Header with Income/Expense subtotal for this date
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(iconBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = categoryIcon(catGroup.category, catGroup.type),
                                                contentDescription = catGroup.category,
                                                tint = onIconBg,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = catGroup.category,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (catGroup.transactions.size > 1) {
                                            Text(
                                                text = strings.totalTxSummaryValue(catGroup.transactions.size),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = MoneyUtils.formatBdt(
                                                if (isIncome) catGroup.totalPaisa else -catGroup.totalPaisa,
                                                showPlusSign = true
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = accent
                                        )
                                    }

                                    // All transactions on this date under this category
                                    catGroup.transactions.forEach { tx ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (onEditTransaction != null) {
                                                        Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { onEditTransaction(tx.id) }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .testTag("report_daily_tx_${tx.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = tx.description.ifBlank {
                                                        "${strings.transactionTypeLabel(tx.type)} • ${tx.account}"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = MoneyUtils.formatBdt(
                                                        if (isIncome) tx.amountPaisa else -tx.amountPaisa,
                                                        showPlusSign = true
                                                    ),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accent
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyReportMessage() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier.padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = LocalAppStrings.current.noTransactionsInPeriod,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
