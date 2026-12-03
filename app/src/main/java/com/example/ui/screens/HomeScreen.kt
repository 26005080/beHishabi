package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.pdf.GeneratedReportPdf
import com.example.domain.util.AppYearMonth
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyUtils
import com.example.ui.CloudSyncUiState
import com.example.ui.HomeUiState
import com.example.ui.ReportPeriod
import com.example.ui.ReportUiState
import com.example.ui.components.MonthSelectorBar
import com.example.ui.components.ReportPdfPreviewDialog
import com.example.ui.components.TransactionRowCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BeHisabiThemeExtras
import com.example.ui.theme.EmeraldPrimary

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    reportState: ReportUiState = ReportUiState(),
    syncState: CloudSyncUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (AppYearMonth) -> Unit,
    onSelectReportPeriod: (ReportPeriod) -> Unit = {},
    onPreviousReportDay: () -> Unit = {},
    onNextReportDay: () -> Unit = {},
    onSelectReportDay: (Long) -> Unit = {},
    onPreviousReportWeek: () -> Unit = {},
    onNextReportWeek: () -> Unit = {},
    onSelectReportWeekAnchor: (Long) -> Unit = {},
    onPreviousReportMonth: () -> Unit = {},
    onNextReportMonth: () -> Unit = {},
    onSelectReportMonth: (AppYearMonth) -> Unit = {},
    onPreviousReportYear: () -> Unit = {},
    onNextReportYear: () -> Unit = {},
    onSelectCustomReportRange: (Long, Long) -> Unit = { _, _ -> },
    onGeneratePdf: (suspend () -> Result<GeneratedReportPdf>)? = null,
    onShowMessage: (String) -> Unit = {},
    onViewAllTransactions: () -> Unit,
    onOpenCharts: () -> Unit,
    onOpenSyncSettings: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    var selectedReportTab by remember { mutableIntStateOf(0) }
    var expandedReportDates by remember { mutableStateOf(emptySet<Long>()) }
    var expandedReportCategories by remember { mutableStateOf(emptySet<Pair<com.example.domain.model.TransactionType, String>>()) }
    var showReportDayPicker by remember { mutableStateOf(false) }
    var showReportWeekPicker by remember { mutableStateOf(false) }
    var showCustomRangePicker by remember { mutableStateOf(false) }
    var showPdfPreview by remember { mutableStateOf(false) }

    if (uiState.isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Text(
                    text = strings.loadingAccounts,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        return
    }

    val topRecent = remember(uiState.recentTransactions) {
        uiState.recentTransactions.take(5)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Clean Top Header Bar: Brand Logo + Sync Pill
            item(key = "home_top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.behisabi_logo),
                            contentDescription = strings.cdAppLogo,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .height(34.dp)
                                .testTag("home_app_logo")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (syncState.isSignedIn) {
                            financeColors.incomeContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            1.dp,
                            if (syncState.isSignedIn) {
                                financeColors.income.copy(alpha = 0.3f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenSyncSettings)
                            .testTag("home_sync_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (syncState.isSignedIn) {
                                    Icons.Outlined.CloudDone
                                } else {
                                    Icons.Outlined.CloudSync
                                },
                                contentDescription = strings.gmailSyncLabel,
                                tint = if (syncState.isSignedIn) {
                                    financeColors.income
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when {
                                    syncState.isSyncing -> strings.syncingShort
                                    syncState.isSignedIn -> strings.syncedShort
                                    else -> strings.gmailSyncLabel
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (syncState.isSignedIn) {
                                    financeColors.onIncomeContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // 2. Executive Hero Card (Overall Net Balance + Month Selector + Selected Month Balance + Income/Expense)
            item(key = "home_hero_card") {
                val primaryColor = MaterialTheme.colorScheme.primary
                val gradientColors = if (primaryColor == EmeraldPrimary) {
                    listOf(
                        Color(0xFF0F766E),
                        Color(0xFF0D5C56),
                        Color(0xFF115E59)
                    )
                } else {
                    listOf(
                        primaryColor,
                        lerp(primaryColor, Color.Black, 0.25f),
                        lerp(primaryColor, Color.Black, 0.14f)
                    )
                }
                val gradient = Brush.linearGradient(colors = gradientColors)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(gradient)
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Top Overview Strip inside Hero: Overall Running Balance + Charts Shortcut
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = strings.totalBalanceLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = MoneyUtils.formatBdt(uiState.allTimeTotals.netPaisa),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenCharts)
                                    .testTag("home_open_charts_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PieChart,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = strings.chartsPercentChip,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.16f))

                        MonthSelectorBar(
                            selectedMonth = uiState.selectedMonth,
                            onPreviousMonth = onPreviousMonth,
                            onNextMonth = onNextMonth,
                            onSelectMonth = onSelectMonth,
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color.White
                        )

                        Column {
                            Text(
                                text = strings.selectedMonthBalanceLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = MoneyUtils.formatBdt(uiState.monthTotals.netPaisa),
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.testTag("home_month_balance")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HeroPillStat(
                                label = strings.monthlyIncome,
                                amount = MoneyUtils.formatBdt(uiState.monthTotals.incomePaisa),
                                icon = Icons.Outlined.ArrowDownward,
                                accent = Color(0xFF6EE7B7),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_month_income")
                            )
                            HeroPillStat(
                                label = strings.monthlyExpense,
                                amount = MoneyUtils.formatBdt(uiState.monthTotals.expensePaisa),
                                icon = Icons.Outlined.ArrowUpward,
                                accent = Color(0xFFFCA5A5),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_month_expense")
                            )
                        }
                    }
                }
            }

            // 3. Today's Live Summary Card
            item(key = "home_today_card") {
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Today,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = strings.todaysSummary,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            ) {
                                Text(
                                    text = DateUtils.formatDisplayWithDay(uiState.todayEpochDay, strings.isEnglish),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                        .testTag("home_today_date")
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TodayStatColumn(
                                label = strings.incomeShort,
                                amount = MoneyUtils.formatBdt(uiState.todayTotals.incomePaisa),
                                color = financeColors.income,
                                containerColor = financeColors.incomeContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("today_income")
                            )
                            TodayStatColumn(
                                label = strings.expenseShort,
                                amount = MoneyUtils.formatBdt(uiState.todayTotals.expensePaisa),
                                color = financeColors.expense,
                                containerColor = financeColors.expenseContainer.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("today_expense")
                            )
                            val todayNet = uiState.todayTotals.netPaisa
                            TodayStatColumn(
                                label = strings.balanceShort,
                                amount = MoneyUtils.formatBdt(todayNet),
                                color = if (todayNet >= 0) financeColors.income else financeColors.expense,
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("today_balance")
                            )
                        }
                    }
                }
            }

            // 4. Recent Transactions Section (cleanly organized above Reports)
            item(key = "home_recent_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = strings.recentTransactions,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (uiState.recentTransactions.isNotEmpty()) {
                        TextButton(
                            onClick = onViewAllTransactions,
                            modifier = Modifier.testTag("view_all_transactions_button")
                        ) {
                            Text(strings.viewAll)
                        }
                    }
                }
            }

            if (topRecent.isEmpty()) {
                item(key = "home_empty_transactions") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = strings.noTransactionsYet,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = strings.tapPlusToAdd,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = topRecent,
                    key = { it.transaction.id }
                ) { item ->
                    TransactionRowCard(
                        transaction = item.transaction,
                        runningBalancePaisa = item.runningBalancePaisa,
                        onClick = { onEditTransaction(item.transaction.id) }
                    )
                }
            }

            // Visual Section Break before Dedicated Report & Chart Part
            item(key = "home_report_divider") {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }

            // 5. Embedded Report Part on Home Screen (দৈনিক, সাপ্তাহিক, মাসিক, বাৎসরিক, নির্দিষ্ট তারিখ, সকল হিসাব + A4 PDF + শতাংশ পাই চার্ট)
            reportPartItems(
                uiState = reportState,
                strings = strings,
                selectedTab = selectedReportTab,
                onSelectTab = { selectedReportTab = it },
                expandedDates = expandedReportDates,
                onToggleDateExpand = { epochDay ->
                    expandedReportDates = if (epochDay in expandedReportDates) {
                        expandedReportDates - epochDay
                    } else {
                        expandedReportDates + epochDay
                    }
                },
                onSetExpandedDates = { expandedReportDates = it },
                expandedCategories = expandedReportCategories,
                onToggleCategoryExpand = { key ->
                    expandedReportCategories = if (key in expandedReportCategories) {
                        expandedReportCategories - key
                    } else {
                        expandedReportCategories + key
                    }
                },
                onSetExpandedCategories = { expandedReportCategories = it },
                onEditTransaction = onEditTransaction,
                onSelectPeriod = onSelectReportPeriod,
                onPreviousDay = onPreviousReportDay,
                onNextDay = onNextReportDay,
                onOpenDayPicker = { showReportDayPicker = true },
                onPreviousWeek = onPreviousReportWeek,
                onNextWeek = onNextReportWeek,
                onOpenWeekPicker = { showReportWeekPicker = true },
                onPreviousMonth = onPreviousReportMonth,
                onNextMonth = onNextReportMonth,
                onSelectMonth = onSelectReportMonth,
                onPreviousYear = onPreviousReportYear,
                onNextYear = onNextReportYear,
                onOpenCustomRangePicker = { showCustomRangePicker = true },
                onOpenPdfPreview = onGeneratePdf?.let { { showPdfPreview = true } },
                onOpenFullReport = onOpenCharts
            )
        }
    }

    if (showReportDayPicker) {
        ReportDayPickerDialog(
            initialEpochDay = reportState.selectedDateEpochDay,
            onSelectDay = onSelectReportDay,
            onDismiss = { showReportDayPicker = false }
        )
    }

    if (showReportWeekPicker) {
        ReportDayPickerDialog(
            initialEpochDay = reportState.selectedWeekAnchorEpochDay,
            onSelectDay = onSelectReportWeekAnchor,
            onDismiss = { showReportWeekPicker = false }
        )
    }

    if (showCustomRangePicker) {
        ReportCustomDateRangeDialog(
            initialStartEpochDay = reportState.customStartEpochDay,
            initialEndEpochDay = reportState.customEndEpochDay,
            onSelectRange = onSelectCustomReportRange,
            onDismiss = { showCustomRangePicker = false }
        )
    }

    if (showPdfPreview && onGeneratePdf != null) {
        ReportPdfPreviewDialog(
            uiState = reportState,
            onSelectPeriod = onSelectReportPeriod,
            onPreviousDay = onPreviousReportDay,
            onNextDay = onNextReportDay,
            onSelectDay = onSelectReportDay,
            onPreviousWeek = onPreviousReportWeek,
            onNextWeek = onNextReportWeek,
            onSelectWeekAnchor = onSelectReportWeekAnchor,
            onPreviousMonth = onPreviousReportMonth,
            onNextMonth = onNextReportMonth,
            onSelectMonth = onSelectReportMonth,
            onPreviousYear = onPreviousReportYear,
            onNextYear = onNextReportYear,
            onSelectCustomRange = onSelectCustomReportRange,
            generatePdf = onGeneratePdf,
            onShowMessage = onShowMessage,
            onDismiss = { showPdfPreview = false }
        )
    }
}

@Composable
private fun HeroPillStat(
    label: String,
    amount: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.13f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = amount,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TodayStatColumn(
    label: String,
    amount: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
