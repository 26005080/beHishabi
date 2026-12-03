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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.domain.model.CategoryCatalog
import com.example.domain.model.TransactionType
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyUtils
import com.example.ui.CategoryHistoryGroup
import com.example.ui.DailyHistoryGroup
import com.example.ui.TransactionsUiState
import com.example.ui.components.DeleteTransactionDialog
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.categoryIcon
import com.example.ui.groupTransactionsByCategory
import com.example.ui.groupTransactionsByDate
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BeHisabiThemeExtras

private enum class HistoryGroupingMode {
    BY_CATEGORY,
    BY_DATE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    uiState: TransactionsUiState,
    incomeCategories: List<String> = CategoryCatalog.incomeCategories,
    expenseCategories: List<String> = CategoryCatalog.expenseCategories,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (TransactionType?) -> Unit,
    onCategoryFilterChange: (String?) -> Unit,
    onDateFilterChange: (Long?) -> Unit,
    onClearFilters: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    var pendingDelete by remember { mutableStateOf<TransactionEntity?>(null) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var groupingMode by remember { mutableStateOf(HistoryGroupingMode.BY_CATEGORY) }
    var expandedCategories by remember { mutableStateOf(emptySet<Pair<TransactionType, String>>()) }
    var expandedDates by remember { mutableStateOf(emptySet<Long>()) }

    val categoryGroups = remember(uiState.items) {
        groupTransactionsByCategory(uiState.items)
    }
    val dailyGroups = remember(uiState.items) {
        groupTransactionsByDate(uiState.items)
    }

    LaunchedEffect(uiState.filter.selectedCategory, categoryGroups) {
        val pickedCat = uiState.filter.selectedCategory
        if (pickedCat != null) {
            val matchingKeys = categoryGroups
                .filter { it.category == pickedCat }
                .map { it.type to it.category }
                .toSet()
            if (matchingKeys.isNotEmpty()) {
                expandedCategories = expandedCategories + matchingKeys
            }
        }
    }

    LaunchedEffect(uiState.filter.selectedDateEpochDay) {
        uiState.filter.selectedDateEpochDay?.let { pickedDay ->
            expandedDates = expandedDates + pickedDay
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.allTransactionsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = uiState.filter.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.filter.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    Icons.Outlined.Clear,
                                    contentDescription = strings.cdClearSearch
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("transactions_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = uiState.filter.selectedType == null,
                        onClick = { onTypeFilterChange(null) },
                        label = { Text(strings.filterAll) },
                        modifier = Modifier.testTag("filter_type_all")
                    )
                    FilterChip(
                        selected = uiState.filter.selectedType == TransactionType.INCOME,
                        onClick = {
                            onTypeFilterChange(
                                if (uiState.filter.selectedType == TransactionType.INCOME) null else TransactionType.INCOME
                            )
                        },
                        label = { Text(strings.incomeShort) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = financeColors.incomeContainer,
                            selectedLabelColor = financeColors.onIncomeContainer
                        ),
                        modifier = Modifier.testTag("filter_type_income")
                    )
                    FilterChip(
                        selected = uiState.filter.selectedType == TransactionType.EXPENSE,
                        onClick = {
                            onTypeFilterChange(
                                if (uiState.filter.selectedType == TransactionType.EXPENSE) null else TransactionType.EXPENSE
                            )
                        },
                        label = { Text(strings.expenseShort) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = financeColors.expenseContainer,
                            selectedLabelColor = financeColors.onExpenseContainer
                        ),
                        modifier = Modifier.testTag("filter_type_expense")
                    )
                    FilterChip(
                        selected = uiState.filter.selectedCategory != null,
                        onClick = { showCategoryDialog = true },
                        leadingIcon = { Icon(Icons.Outlined.Category, contentDescription = null) },
                        label = { Text(uiState.filter.selectedCategory ?: strings.filterCategory) },
                        modifier = Modifier.testTag("filter_category_chip")
                    )
                    FilterChip(
                        selected = uiState.filter.selectedDateEpochDay != null,
                        onClick = { showDatePicker = true },
                        leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                        label = {
                            Text(
                                uiState.filter.selectedDateEpochDay?.let { DateUtils.formatDisplay(it) }
                                    ?: strings.filterDate
                            )
                        },
                        modifier = Modifier.testTag("filter_date_chip")
                    )
                    if (uiState.filter.hasActiveFilter) {
                        TextButton(
                            onClick = onClearFilters,
                            modifier = Modifier.testTag("clear_filters_button")
                        ) {
                            Text(strings.resetButton)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.totalTxCountBadge(uiState.items.size),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "+${MoneyUtils.formatBdt(uiState.filteredTotalIncomePaisa)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = financeColors.income,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "-${MoneyUtils.formatBdt(uiState.filteredTotalExpensePaisa)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = financeColors.expense,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (uiState.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = strings.noTransactionsFound,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "history_grouping_controls") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = groupingMode == HistoryGroupingMode.BY_CATEGORY,
                                        onClick = { groupingMode = HistoryGroupingMode.BY_CATEGORY },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.Category,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(strings.viewByCategoryChip) },
                                        modifier = Modifier.testTag("history_group_by_category_chip")
                                    )
                                    FilterChip(
                                        selected = groupingMode == HistoryGroupingMode.BY_DATE,
                                        onClick = { groupingMode = HistoryGroupingMode.BY_DATE },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Outlined.CalendarMonth,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(strings.viewByDateChip) },
                                        modifier = Modifier.testTag("history_group_by_date_chip")
                                    )
                                }

                                if (groupingMode == HistoryGroupingMode.BY_CATEGORY && categoryGroups.size > 1) {
                                    val allKeys = categoryGroups.map { it.type to it.category }.toSet()
                                    val allExpanded = allKeys.isNotEmpty() && allKeys.all { it in expandedCategories }
                                    TextButton(
                                        onClick = {
                                            expandedCategories = if (allExpanded) emptySet() else allKeys
                                        },
                                        modifier = Modifier.testTag("history_expand_all_categories_button")
                                    ) {
                                        Text(
                                            text = if (allExpanded) strings.collapseAllButton else strings.expandAllButton,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                } else if (groupingMode == HistoryGroupingMode.BY_DATE && dailyGroups.size > 1) {
                                    val allDates = dailyGroups.map { it.dateEpochDay }.toSet()
                                    val allExpanded = allDates.isNotEmpty() && allDates.all { it in expandedDates }
                                    TextButton(
                                        onClick = {
                                            expandedDates = if (allExpanded) emptySet() else allDates
                                        },
                                        modifier = Modifier.testTag("history_expand_all_button")
                                    ) {
                                        Text(
                                            text = if (allExpanded) strings.collapseAllButton else strings.expandAllButton,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (groupingMode == HistoryGroupingMode.BY_CATEGORY) {
                                    strings.categorySummaryExpandHint
                                } else {
                                    strings.dailySummaryExpandHint
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 2.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (groupingMode == HistoryGroupingMode.BY_CATEGORY) {
                        val incomeGroups = categoryGroups.filter { it.type == TransactionType.INCOME }
                        val expenseGroups = categoryGroups.filter { it.type == TransactionType.EXPENSE }

                        if (incomeGroups.isNotEmpty()) {
                            item(key = "history_cat_section_income") {
                                HistoryCategorySectionHeader(
                                    title = strings.incomeCategoriesHeader(incomeGroups.size),
                                    totalPaisa = incomeGroups.sumOf { it.totalPaisa },
                                    isIncome = true
                                )
                            }
                            items(
                                items = incomeGroups,
                                key = { "HISTORY_CAT_${it.type.name}_${it.category}" }
                            ) { group ->
                                val key = group.type to group.category
                                val isExpanded = key in expandedCategories
                                CategoryHistorySummaryCard(
                                    group = group,
                                    showRunningBalance = !uiState.filter.hasActiveFilter,
                                    isExpanded = isExpanded,
                                    onToggleExpand = {
                                        expandedCategories = if (isExpanded) {
                                            expandedCategories - key
                                        } else {
                                            expandedCategories + key
                                        }
                                    },
                                    onEditTransaction = onEditTransaction,
                                    onRequestDelete = { pendingDelete = it }
                                )
                            }
                        }

                        if (expenseGroups.isNotEmpty()) {
                            item(key = "history_cat_section_expense") {
                                HistoryCategorySectionHeader(
                                    title = strings.expenseCategoriesHeader(expenseGroups.size),
                                    totalPaisa = expenseGroups.sumOf { it.totalPaisa },
                                    isIncome = false
                                )
                            }
                            items(
                                items = expenseGroups,
                                key = { "HISTORY_CAT_${it.type.name}_${it.category}" }
                            ) { group ->
                                val key = group.type to group.category
                                val isExpanded = key in expandedCategories
                                CategoryHistorySummaryCard(
                                    group = group,
                                    showRunningBalance = !uiState.filter.hasActiveFilter,
                                    isExpanded = isExpanded,
                                    onToggleExpand = {
                                        expandedCategories = if (isExpanded) {
                                            expandedCategories - key
                                        } else {
                                            expandedCategories + key
                                        }
                                    },
                                    onEditTransaction = onEditTransaction,
                                    onRequestDelete = { pendingDelete = it }
                                )
                            }
                        }
                    } else {
                        items(
                            items = dailyGroups,
                            key = { "HISTORY_DAY_${it.dateEpochDay}" }
                        ) { group ->
                            val isExpanded = group.dateEpochDay in expandedDates
                            DailyHistorySummaryCard(
                                group = group,
                                showRunningBalance = !uiState.filter.hasActiveFilter,
                                isExpanded = isExpanded,
                                onToggleExpand = {
                                    expandedDates = if (isExpanded) {
                                        expandedDates - group.dateEpochDay
                                    } else {
                                        expandedDates + group.dateEpochDay
                                    }
                                },
                                onEditTransaction = onEditTransaction,
                                onRequestDelete = { pendingDelete = it }
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { tx ->
        DeleteTransactionDialog(
            transaction = tx,
            onConfirm = {
                onDeleteTransaction(tx)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    if (showCategoryDialog) {
        val categories = when (uiState.filter.selectedType) {
            TransactionType.INCOME -> incomeCategories
            TransactionType.EXPENSE -> expenseCategories
            null -> incomeCategories + expenseCategories
        }
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text(strings.categoryFilterDialogTitle, style = MaterialTheme.typography.titleLarge) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        TextButton(
                            onClick = {
                                onCategoryFilterChange(null)
                                showCategoryDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.allCategoriesOption, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    items(categories) { cat ->
                        TextButton(
                            onClick = {
                                onCategoryFilterChange(cat)
                                showCategoryDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = cat,
                                fontWeight = if (cat == uiState.filter.selectedCategory) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryDialog = false }) {
                    Text(strings.closeButton)
                }
            }
        )
    }

    if (showDatePicker) {
        val initialDay = uiState.filter.selectedDateEpochDay ?: DateUtils.todayEpochDay()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.epochDayToUtcMillis(initialDay)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateFilterChange(DateUtils.utcMillisToEpochDay(millis))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(strings.selectButton)
                }
            },
            dismissButton = {
                Row {
                    if (uiState.filter.selectedDateEpochDay != null) {
                        TextButton(
                            onClick = {
                                onDateFilterChange(null)
                                showDatePicker = false
                            }
                        ) {
                            Text(strings.clearButton)
                        }
                    }
                    TextButton(onClick = { showDatePicker = false }) {
                        Text(strings.cancelButton)
                    }
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun HistoryCategorySectionHeader(
    title: String,
    totalPaisa: Long,
    isIncome: Boolean
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val accent = if (isIncome) financeColors.income else financeColors.expense
    val container = if (isIncome) financeColors.incomeContainer else financeColors.expenseContainer
    val onContainer = if (isIncome) financeColors.onIncomeContainer else financeColors.onExpenseContainer

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = container.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = onContainer
            )
            Text(
                text = MoneyUtils.formatBdt(
                    if (isIncome) totalPaisa else -totalPaisa,
                    showPlusSign = true
                ),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}

@Composable
private fun CategoryHistorySummaryCard(
    group: CategoryHistoryGroup,
    showRunningBalance: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onRequestDelete: (TransactionEntity) -> Unit
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    val isIncome = group.type == TransactionType.INCOME
    val accent = if (isIncome) financeColors.income else financeColors.expense
    val container = if (isIncome) financeColors.incomeContainer else financeColors.expenseContainer
    val onContainer = if (isIncome) financeColors.onIncomeContainer else financeColors.onExpenseContainer
    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "history_category_expand_arrow"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_cat_card_${group.type.name}_${group.category}"),
        shape = MaterialTheme.shapes.large,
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
                    .testTag("history_cat_header_${group.type.name}_${group.category}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(group.category, group.type),
                        contentDescription = group.category,
                        tint = onContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = group.category,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = strings.txCountLabel(group.txCount),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (group.latestEpochDay > 0L) {
                            Text(
                                text = DateUtils.formatDisplay(group.latestEpochDay),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = MoneyUtils.formatBdt(
                            if (isIncome) group.totalPaisa else -group.totalPaisa,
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

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    group.items.forEach { item ->
                        TransactionRowCard(
                            transaction = item.transaction,
                            runningBalancePaisa = if (showRunningBalance) item.runningBalancePaisa else null,
                            onClick = { onEditTransaction(item.transaction.id) },
                            onEdit = { onEditTransaction(item.transaction.id) },
                            onDelete = { onRequestDelete(item.transaction) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyHistorySummaryCard(
    group: DailyHistoryGroup,
    showRunningBalance: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEditTransaction: (Long) -> Unit,
    onRequestDelete: (TransactionEntity) -> Unit
) {
    val financeColors = BeHisabiThemeExtras.financeColors
    val strings = LocalAppStrings.current
    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "history_date_expand_arrow"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_date_card_${group.dateEpochDay}"),
        shape = MaterialTheme.shapes.large,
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
                    .testTag("history_date_header_${group.dateEpochDay}"),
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
                            text = DateUtils.formatDisplayWithDay(group.dateEpochDay, strings.isEnglish),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = strings.totalTxSummaryValue(group.txCount),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = strings.dailyIncomeLabel(MoneyUtils.formatBdt(group.incomePaisa)),
                            style = MaterialTheme.typography.bodySmall,
                            color = financeColors.income,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = strings.dailyExpenseLabel(MoneyUtils.formatBdt(group.expensePaisa)),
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
                    val net = group.netPaisa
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
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    group.items.forEach { item ->
                        TransactionRowCard(
                            transaction = item.transaction,
                            runningBalancePaisa = if (showRunningBalance) item.runningBalancePaisa else null,
                            onClick = { onEditTransaction(item.transaction.id) },
                            onEdit = { onEditTransaction(item.transaction.id) },
                            onDelete = { onRequestDelete(item.transaction) }
                        )
                    }
                }
            }
        }
    }
}

