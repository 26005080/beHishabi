package com.example.ui

import android.app.Application
import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BeHisabiApplication
import com.example.data.local.CategoryEntity
import com.example.data.local.CategoryTotal
import com.example.data.local.DailyTotal
import com.example.data.local.DataSummary
import com.example.data.local.TransactionEntity
import com.example.data.local.TypeTotals
import com.example.data.pdf.GeneratedReportPdf
import com.example.data.pdf.ReportPdfGenerator
import com.example.data.repository.TransactionRepository
import com.example.data.repository.TransactionWithBalance
import com.example.domain.model.CategoryCatalog
import com.example.domain.model.TransactionType
import com.example.domain.util.AppYearMonth
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyUtils
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ThemePreferences
import com.example.ui.theme.ThemeSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ReportPeriod(val bengaliLabel: String) {
    DAILY("দৈনিক"),
    WEEKLY("সাপ্তাহিক"),
    MONTHLY("মাসিক"),
    YEARLY("বাৎসরিক"),
    CUSTOM("নির্দিষ্ট তারিখ"),
    ALL_TIME("সকল হিসাব")
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val todayEpochDay: Long = DateUtils.todayEpochDay(),
    val todayTotals: TypeTotals = TypeTotals(0L, 0L),
    val selectedMonth: AppYearMonth = DateUtils.currentYearMonth(),
    val monthTotals: TypeTotals = TypeTotals(0L, 0L),
    val allTimeTotals: TypeTotals = TypeTotals(0L, 0L),
    val recentTransactions: List<TransactionWithBalance> = emptyList()
)

data class TransactionsFilterState(
    val searchQuery: String = "",
    val selectedType: TransactionType? = null,
    val selectedCategory: String? = null,
    val selectedDateEpochDay: Long? = null
) {
    val hasActiveFilter: Boolean
        get() = searchQuery.isNotBlank() || selectedType != null || selectedCategory != null || selectedDateEpochDay != null
}

data class TransactionsUiState(
    val filter: TransactionsFilterState = TransactionsFilterState(),
    val items: List<TransactionWithBalance> = emptyList(),
    val filteredTotalIncomePaisa: Long = 0L,
    val filteredTotalExpensePaisa: Long = 0L
)

data class DailyHistoryGroup(
    val dateEpochDay: Long,
    val incomePaisa: Long,
    val expensePaisa: Long,
    val items: List<TransactionWithBalance>
) {
    val netPaisa: Long get() = incomePaisa - expensePaisa
    val txCount: Int get() = items.size
}

fun groupTransactionsByDate(items: List<TransactionWithBalance>): List<DailyHistoryGroup> {
    if (items.isEmpty()) return emptyList()
    val grouped = LinkedHashMap<Long, MutableList<TransactionWithBalance>>()
    for (item in items) {
        grouped.getOrPut(item.transaction.dateEpochDay) { ArrayList() }.add(item)
    }
    return grouped.entries.map { (epochDay, dayItems) ->
        var income = 0L
        var expense = 0L
        for (item in dayItems) {
            if (item.transaction.type == TransactionType.INCOME) {
                income += item.transaction.amountPaisa
            } else {
                expense += item.transaction.amountPaisa
            }
        }
        DailyHistoryGroup(
            dateEpochDay = epochDay,
            incomePaisa = income,
            expensePaisa = expense,
            items = dayItems
        )
    }
}

data class CategoryHistoryGroup(
    val category: String,
    val type: TransactionType,
    val totalPaisa: Long,
    val items: List<TransactionWithBalance>
) {
    val txCount: Int get() = items.size
    val latestEpochDay: Long get() = items.firstOrNull()?.transaction?.dateEpochDay ?: 0L
}

fun groupTransactionsByCategory(items: List<TransactionWithBalance>): List<CategoryHistoryGroup> {
    if (items.isEmpty()) return emptyList()
    val grouped = LinkedHashMap<Pair<TransactionType, String>, MutableList<TransactionWithBalance>>()
    for (item in items) {
        val tx = item.transaction
        grouped.getOrPut(tx.type to tx.category) { ArrayList() }.add(item)
    }
    return grouped.entries
        .map { (key, catItems) ->
            var total = 0L
            for (item in catItems) {
                total += item.transaction.amountPaisa
            }
            CategoryHistoryGroup(
                category = key.second,
                type = key.first,
                totalPaisa = total,
                items = catItems
            )
        }
        .sortedWith(
            compareBy<CategoryHistoryGroup> { if (it.type == TransactionType.INCOME) 0 else 1 }
                .thenByDescending { it.totalPaisa }
                .thenBy { it.category }
        )
}

data class DailyCategoryBreakdownGroup(
    val category: String,
    val type: TransactionType,
    val totalPaisa: Long,
    val transactions: List<TransactionEntity>
)

fun groupDayTransactionsByCategory(transactions: List<TransactionEntity>): List<DailyCategoryBreakdownGroup> {
    if (transactions.isEmpty()) return emptyList()
    val grouped = LinkedHashMap<Pair<TransactionType, String>, MutableList<TransactionEntity>>()
    for (tx in transactions) {
        grouped.getOrPut(tx.type to tx.category) { ArrayList() }.add(tx)
    }
    return grouped.entries
        .map { (key, txs) ->
            var total = 0L
            for (tx in txs) {
                total += tx.amountPaisa
            }
            DailyCategoryBreakdownGroup(
                category = key.second,
                type = key.first,
                totalPaisa = total,
                transactions = txs
            )
        }
        .sortedWith(
            compareBy<DailyCategoryBreakdownGroup> { if (it.type == TransactionType.INCOME) 0 else 1 }
                .thenByDescending { it.totalPaisa }
                .thenBy { it.category }
        )
}

data class ReportUiState(
    val selectedPeriod: ReportPeriod = ReportPeriod.MONTHLY,
    val selectedDateEpochDay: Long = DateUtils.todayEpochDay(),
    val selectedWeekAnchorEpochDay: Long = DateUtils.todayEpochDay(),
    val weekStartEpochDay: Long = DateUtils.weekStartEpochDay(DateUtils.todayEpochDay()),
    val weekEndEpochDay: Long = DateUtils.weekEndEpochDay(DateUtils.todayEpochDay()),
    val selectedMonth: AppYearMonth = DateUtils.currentYearMonth(),
    val selectedYear: Int = DateUtils.fromEpochDay(DateUtils.todayEpochDay()).year,
    val customStartEpochDay: Long = DateUtils.todayEpochDay(),
    val customEndEpochDay: Long = DateUtils.todayEpochDay(),
    val monthTotals: TypeTotals = TypeTotals(0L, 0L),
    val dailyTotals: List<DailyTotal> = emptyList(),
    val categoryTotals: List<CategoryTotal> = emptyList(),
    val transactionsByDate: Map<Long, List<TransactionEntity>> = emptyMap(),
    val transactionsByCategory: Map<Pair<TransactionType, String>, List<TransactionEntity>> = emptyMap(),
    val minDateEpochDay: Long? = null,
    val maxDateEpochDay: Long? = null
) {
    fun effectiveRangeOrNull(): Pair<Long, Long>? = when (selectedPeriod) {
        ReportPeriod.DAILY -> selectedDateEpochDay to selectedDateEpochDay
        ReportPeriod.WEEKLY -> weekStartEpochDay to weekEndEpochDay
        ReportPeriod.MONTHLY -> selectedMonth.startEpochDay to selectedMonth.endEpochDay
        ReportPeriod.YEARLY -> DateUtils.toEpochDay(selectedYear, 1, 1) to DateUtils.toEpochDay(selectedYear, 12, 31)
        ReportPeriod.CUSTOM -> {
            val s = minOf(customStartEpochDay, customEndEpochDay)
            val e = maxOf(customStartEpochDay, customEndEpochDay)
            s to e
        }
        ReportPeriod.ALL_TIME -> null
    }
}

data class CategorySummaryItem(
    val id: Long = 0L,
    val name: String,
    val type: TransactionType,
    val totalPaisa: Long,
    val txCount: Int
)

data class CategoriesUiState(
    val incomeCategories: List<CategorySummaryItem> = emptyList(),
    val expenseCategories: List<CategorySummaryItem> = emptyList(),
    val totalIncomePaisa: Long = 0L,
    val totalExpensePaisa: Long = 0L
)

@OptIn(ExperimentalCoroutinesApi::class)
class BeHisabiViewModel(
    application: Application,
    private val repository: TransactionRepository,
    private val themePreferences: ThemePreferences =
        (application as? BeHisabiApplication)?.themePreferences ?: ThemePreferences(application)
) : AndroidViewModel(application) {

    private val _isSeeding = MutableStateFlow(true)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    val themeSettings: StateFlow<ThemeSettings> = themePreferences.settings

    private val _todayEpochDay = MutableStateFlow(DateUtils.todayEpochDay())

    private var userManuallyNavigatedHomeMonth = false
    private var userManuallyNavigatedReportDate = false

    private val _selectedHomeMonth = MutableStateFlow(DateUtils.currentYearMonth())
    private val _selectedReportPeriod = MutableStateFlow(ReportPeriod.MONTHLY)
    private val _selectedReportDay = MutableStateFlow(_todayEpochDay.value)
    private val _selectedReportWeekAnchor = MutableStateFlow(_todayEpochDay.value)
    private val _selectedReportMonth = MutableStateFlow(DateUtils.currentYearMonth())
    private val _selectedReportYear = MutableStateFlow(DateUtils.currentYearMonth().year)
    private val _customReportRange = MutableStateFlow(_todayEpochDay.value to _todayEpochDay.value)
    private val _filterState = MutableStateFlow(TransactionsFilterState())

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            try {
                repository.ensureSeedDataImported(getApplication())
                val nowDay = DateUtils.todayEpochDay()
                _todayEpochDay.value = nowDay
                val nowMonth = DateUtils.fromEpochDay(nowDay).yearMonth
                val latestDay = repository.getLatestTransactionEpochDay()
                if (latestDay != null) {
                    val latestMonth = DateUtils.fromEpochDay(latestDay).yearMonth
                    if (latestMonth < nowMonth) {
                        _selectedHomeMonth.value = latestMonth
                        _selectedReportMonth.value = latestMonth
                    }
                    if (latestDay < nowDay) {
                        _selectedReportDay.value = latestDay
                        _selectedReportWeekAnchor.value = latestDay
                        _customReportRange.value = latestDay to latestDay
                    }
                    if (latestMonth.year < nowMonth.year) {
                        _selectedReportYear.value = latestMonth.year
                    }
                }
            } finally {
                _isSeeding.value = false
            }
        }
    }

    fun refreshCurrentDateIfNeeded() {
        val nowDay = DateUtils.todayEpochDay()
        val prevDay = _todayEpochDay.value
        if (nowDay != prevDay) {
            val prevMonth = DateUtils.fromEpochDay(prevDay).yearMonth
            val newMonth = DateUtils.fromEpochDay(nowDay).yearMonth
            _todayEpochDay.value = nowDay
            if (!userManuallyNavigatedHomeMonth || _selectedHomeMonth.value == prevMonth) {
                _selectedHomeMonth.value = newMonth
            }
            if (!userManuallyNavigatedReportDate) {
                _selectedReportDay.value = nowDay
                _selectedReportWeekAnchor.value = nowDay
                _selectedReportMonth.value = newMonth
                _selectedReportYear.value = newMonth.year
                _customReportRange.value = nowDay to nowDay
            }
        }
    }

    fun emitMessage(message: String) {
        viewModelScope.launch {
            _events.emit(message)
        }
    }

    val homeUiState: StateFlow<HomeUiState> = combine(
        _isSeeding,
        _todayEpochDay,
        _todayEpochDay.flatMapLatest { day -> repository.getTotalsForDate(day) },
        _selectedHomeMonth,
        _selectedHomeMonth.flatMapLatest { repository.getTotalsForMonth(it) },
        repository.allTimeTotals,
        repository.allTransactionsWithRunningBalanceDesc
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val seeding = values[0] as Boolean
        val liveTodayEpochDay = values[1] as Long
        val todayTotals = values[2] as TypeTotals
        val selectedMonth = values[3] as AppYearMonth
        val monthTotals = values[4] as TypeTotals
        val allTimeTotals = values[5] as TypeTotals
        @Suppress("UNCHECKED_CAST")
        val allDesc = values[6] as List<TransactionWithBalance>

        HomeUiState(
            isLoading = seeding,
            todayEpochDay = liveTodayEpochDay,
            todayTotals = todayTotals,
            selectedMonth = selectedMonth,
            monthTotals = monthTotals,
            allTimeTotals = allTimeTotals,
            recentTransactions = allDesc.take(15)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState()
    )

    val transactionsUiState: StateFlow<TransactionsUiState> = combine(
        _filterState,
        repository.allTransactionsWithRunningBalanceDesc
    ) { filter, allItems ->
        val query = filter.searchQuery.trim()
        val filtered = allItems.filter { item ->
            val tx = item.transaction
            val matchesQuery = query.isEmpty() ||
                tx.description.contains(query, ignoreCase = true) ||
                tx.category.contains(query, ignoreCase = true)
            val matchesType = filter.selectedType == null || tx.type == filter.selectedType
            val matchesCategory = filter.selectedCategory == null || tx.category == filter.selectedCategory
            val matchesDate = filter.selectedDateEpochDay == null || tx.dateEpochDay == filter.selectedDateEpochDay
            matchesQuery && matchesType && matchesCategory && matchesDate
        }
        var inc = 0L
        var exp = 0L
        for (item in filtered) {
            if (item.transaction.type == TransactionType.INCOME) {
                inc += item.transaction.amountPaisa
            } else {
                exp += item.transaction.amountPaisa
            }
        }
        TransactionsUiState(
            filter = filter,
            items = filtered,
            filteredTotalIncomePaisa = inc,
            filteredTotalExpensePaisa = exp
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TransactionsUiState()
    )

    private data class ReportSelection(
        val period: ReportPeriod,
        val day: Long,
        val weekAnchor: Long,
        val month: AppYearMonth,
        val year: Int,
        val customRange: Pair<Long, Long>
    ) {
        val weekStart: Long get() = DateUtils.weekStartEpochDay(weekAnchor)
        val weekEnd: Long get() = DateUtils.weekEndEpochDay(weekAnchor)

        fun range(): Pair<Long, Long>? = when (period) {
            ReportPeriod.DAILY -> day to day
            ReportPeriod.WEEKLY -> weekStart to weekEnd
            ReportPeriod.MONTHLY -> month.startEpochDay to month.endEpochDay
            ReportPeriod.YEARLY -> DateUtils.toEpochDay(year, 1, 1) to DateUtils.toEpochDay(year, 12, 31)
            ReportPeriod.CUSTOM -> {
                val s = minOf(customRange.first, customRange.second)
                val e = maxOf(customRange.first, customRange.second)
                s to e
            }
            ReportPeriod.ALL_TIME -> null
        }
    }

    private val reportSelectionFlow = combine(
        _selectedReportPeriod,
        _selectedReportDay,
        _selectedReportWeekAnchor,
        _selectedReportMonth,
        _selectedReportYear,
        _customReportRange
    ) { values ->
        val period = values[0] as ReportPeriod
        val day = values[1] as Long
        val weekAnchor = values[2] as Long
        val month = values[3] as AppYearMonth
        val year = values[4] as Int
        @Suppress("UNCHECKED_CAST")
        val customRange = values[5] as Pair<Long, Long>
        ReportSelection(period, day, weekAnchor, month, year, customRange)
    }

    val reportUiState: StateFlow<ReportUiState> = combine(
        reportSelectionFlow,
        reportSelectionFlow.flatMapLatest { sel ->
            val r = sel.range()
            if (r == null) repository.allTimeTotals else repository.getTotalsInRange(r.first, r.second)
        },
        reportSelectionFlow.flatMapLatest { sel ->
            val r = sel.range()
            if (r == null) repository.allDailyTotals else repository.getDailyTotalsInRange(r.first, r.second)
        },
        reportSelectionFlow.flatMapLatest { sel ->
            val r = sel.range()
            if (r == null) repository.categoryTotals else repository.getCategoryTotalsInRange(r.first, r.second)
        },
        reportSelectionFlow.flatMapLatest { sel ->
            val r = sel.range()
            if (r == null) repository.allTransactionsDesc else repository.getTransactionsInRange(r.first, r.second)
        },
        repository.dataSummary
    ) { values ->
        val sel = values[0] as ReportSelection
        val totals = values[1] as TypeTotals
        @Suppress("UNCHECKED_CAST")
        val daily = values[2] as List<DailyTotal>
        @Suppress("UNCHECKED_CAST")
        val categories = values[3] as List<CategoryTotal>
        @Suppress("UNCHECKED_CAST")
        val periodTransactions = values[4] as List<TransactionEntity>
        val summary = values[5] as DataSummary

        val customStart = minOf(sel.customRange.first, sel.customRange.second)
        val customEnd = maxOf(sel.customRange.first, sel.customRange.second)
        ReportUiState(
            selectedPeriod = sel.period,
            selectedDateEpochDay = sel.day,
            selectedWeekAnchorEpochDay = sel.weekAnchor,
            weekStartEpochDay = sel.weekStart,
            weekEndEpochDay = sel.weekEnd,
            selectedMonth = sel.month,
            selectedYear = sel.year,
            customStartEpochDay = customStart,
            customEndEpochDay = customEnd,
            monthTotals = totals,
            dailyTotals = daily,
            categoryTotals = categories,
            transactionsByDate = periodTransactions.groupBy { it.dateEpochDay },
            transactionsByCategory = periodTransactions.groupBy { it.type to it.category },
            minDateEpochDay = summary.minDateEpochDay,
            maxDateEpochDay = summary.maxDateEpochDay
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReportUiState()
    )

    val incomeCategoryNames: StateFlow<List<String>> = repository.allCategories
        .map { cats ->
            val list = cats.filter { it.type == TransactionType.INCOME }.map { it.name }
            list.ifEmpty { CategoryCatalog.incomeCategories }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CategoryCatalog.incomeCategories
        )

    val expenseCategoryNames: StateFlow<List<String>> = repository.allCategories
        .map { cats ->
            val list = cats.filter { it.type == TransactionType.EXPENSE }.map { it.name }
            list.ifEmpty { CategoryCatalog.expenseCategories }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CategoryCatalog.expenseCategories
        )

    val categoriesUiState: StateFlow<CategoriesUiState> = combine(
        repository.allCategories,
        repository.categoryTotals,
        repository.allTimeTotals
    ) { dbCategories, totals, allTime ->
        val map = totals.associateBy { it.category to it.type }
        val activeCats: List<CategoryEntity> = if (dbCategories.isNotEmpty()) {
            dbCategories
        } else {
            CategoryCatalog.allCategories.mapIndexed { idx, info ->
                CategoryEntity(id = 0L, name = info.name, type = info.type, sortOrder = idx)
            }
        }

        val incomeList = activeCats
            .filter { it.type == TransactionType.INCOME }
            .map { cat ->
                val found = map[cat.name to TransactionType.INCOME]
                CategorySummaryItem(
                    id = cat.id,
                    name = cat.name,
                    type = TransactionType.INCOME,
                    totalPaisa = found?.totalPaisa ?: 0L,
                    txCount = found?.txCount ?: 0
                )
            }

        val expenseList = activeCats
            .filter { it.type == TransactionType.EXPENSE }
            .map { cat ->
                val found = map[cat.name to TransactionType.EXPENSE]
                CategorySummaryItem(
                    id = cat.id,
                    name = cat.name,
                    type = TransactionType.EXPENSE,
                    totalPaisa = found?.totalPaisa ?: 0L,
                    txCount = found?.txCount ?: 0
                )
            }
            .sortedByDescending { it.totalPaisa }

        CategoriesUiState(
            incomeCategories = incomeList,
            expenseCategories = expenseList,
            totalIncomePaisa = allTime.incomePaisa,
            totalExpensePaisa = allTime.expensePaisa
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CategoriesUiState()
    )

    val dataSummary: StateFlow<DataSummary> = repository.dataSummary.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DataSummary(0, null, null, 0L, 0L)
    )

    fun transactionsForCategory(category: String): StateFlow<List<TransactionEntity>> =
        repository.getTransactionsByCategory(category).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val incomeSuggestedDescriptions: StateFlow<List<String>> =
        repository.getSuggestedDescriptions(TransactionType.INCOME).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val expenseSuggestedDescriptions: StateFlow<List<String>> =
        repository.getSuggestedDescriptions(TransactionType.EXPENSE).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun suggestedDescriptionsFor(type: TransactionType): StateFlow<List<String>> = when (type) {
        TransactionType.INCOME -> incomeSuggestedDescriptions
        TransactionType.EXPENSE -> expenseSuggestedDescriptions
    }

    fun previousHomeMonth() {
        userManuallyNavigatedHomeMonth = true
        _selectedHomeMonth.value = _selectedHomeMonth.value.previous()
    }

    fun nextHomeMonth() {
        userManuallyNavigatedHomeMonth = true
        _selectedHomeMonth.value = _selectedHomeMonth.value.next()
    }

    fun selectHomeMonth(month: AppYearMonth) {
        userManuallyNavigatedHomeMonth = true
        _selectedHomeMonth.value = month
    }

    fun selectReportPeriod(period: ReportPeriod) {
        _selectedReportPeriod.value = period
    }

    fun previousReportDay() {
        userManuallyNavigatedReportDate = true
        _selectedReportDay.value = _selectedReportDay.value - 1L
    }

    fun nextReportDay() {
        userManuallyNavigatedReportDate = true
        _selectedReportDay.value = _selectedReportDay.value + 1L
    }

    fun selectReportDay(epochDay: Long) {
        userManuallyNavigatedReportDate = true
        _selectedReportDay.value = epochDay
    }

    fun previousReportWeek() {
        userManuallyNavigatedReportDate = true
        _selectedReportWeekAnchor.value = _selectedReportWeekAnchor.value - 7L
    }

    fun nextReportWeek() {
        userManuallyNavigatedReportDate = true
        _selectedReportWeekAnchor.value = _selectedReportWeekAnchor.value + 7L
    }

    fun selectReportWeek(anchorEpochDay: Long) {
        userManuallyNavigatedReportDate = true
        _selectedReportWeekAnchor.value = anchorEpochDay
    }

    fun previousReportMonth() {
        userManuallyNavigatedReportDate = true
        _selectedReportMonth.value = _selectedReportMonth.value.previous()
    }

    fun nextReportMonth() {
        userManuallyNavigatedReportDate = true
        _selectedReportMonth.value = _selectedReportMonth.value.next()
    }

    fun selectReportMonth(month: AppYearMonth) {
        userManuallyNavigatedReportDate = true
        _selectedReportMonth.value = month
    }

    fun previousReportYear() {
        userManuallyNavigatedReportDate = true
        _selectedReportYear.value = (_selectedReportYear.value - 1).coerceAtLeast(1970)
    }

    fun nextReportYear() {
        userManuallyNavigatedReportDate = true
        _selectedReportYear.value = (_selectedReportYear.value + 1).coerceAtMost(2100)
    }

    fun selectCustomReportRange(startEpochDay: Long, endEpochDay: Long) {
        userManuallyNavigatedReportDate = true
        val start = minOf(startEpochDay, endEpochDay)
        val end = maxOf(startEpochDay, endEpochDay)
        _customReportRange.value = start to end
    }

    suspend fun generateReportPdf(strings: AppStrings): Result<GeneratedReportPdf> = runCatching {
        val state = reportUiState.value
        val range = state.effectiveRangeOrNull()
        val transactions = repository.getTransactionsInRangeSnapshot(range?.first, range?.second)
        val periodTitle = formatReportTitleForPdf(state, strings)
        val fileSlug = when (state.selectedPeriod) {
            ReportPeriod.DAILY -> "daily_${DateUtils.formatDisplay(state.selectedDateEpochDay)}"
            ReportPeriod.WEEKLY -> "weekly_${DateUtils.formatDisplay(state.weekStartEpochDay)}_${DateUtils.formatDisplay(state.weekEndEpochDay)}"
            ReportPeriod.MONTHLY -> "monthly_${state.selectedMonth.shortLabel()}"
            ReportPeriod.YEARLY -> "yearly_${state.selectedYear}"
            ReportPeriod.CUSTOM -> "custom_${DateUtils.formatDisplay(state.customStartEpochDay)}_${DateUtils.formatDisplay(state.customEndEpochDay)}"
            ReportPeriod.ALL_TIME -> "all_time"
        }
        ReportPdfGenerator.generate(
            context = getApplication(),
            periodTitle = periodTitle,
            totals = state.monthTotals,
            categoryTotals = state.categoryTotals,
            transactions = transactions,
            strings = strings,
            suggestedFileName = "beHisabi_$fileSlug.pdf"
        )
    }

    private fun formatReportTitleForPdf(state: ReportUiState, strings: AppStrings): String = when (state.selectedPeriod) {
        ReportPeriod.DAILY -> if (strings.isEnglish) {
            "Daily: ${DateUtils.formatDisplay(state.selectedDateEpochDay)}"
        } else {
            "দৈনিক: ${DateUtils.formatDisplay(state.selectedDateEpochDay)}"
        }
        ReportPeriod.WEEKLY -> {
            val s = DateUtils.formatDisplay(state.weekStartEpochDay)
            val e = DateUtils.formatDisplay(state.weekEndEpochDay)
            if (strings.isEnglish) "Weekly: $s — $e" else "সাপ্তাহিক: $s — $e"
        }
        ReportPeriod.MONTHLY -> if (strings.isEnglish) {
            "Monthly: ${strings.yearMonthLabel(state.selectedMonth)}"
        } else {
            "মাসিক: ${strings.yearMonthLabel(state.selectedMonth)}"
        }
        ReportPeriod.YEARLY -> if (strings.isEnglish) {
            "Yearly: ${state.selectedYear}"
        } else {
            "বাৎসরিক: ${state.selectedYear}"
        }
        ReportPeriod.CUSTOM -> {
            val s = DateUtils.formatDisplay(state.customStartEpochDay)
            val e = DateUtils.formatDisplay(state.customEndEpochDay)
            if (s == e) {
                if (strings.isEnglish) "Date: $s" else "তারিখ: $s"
            } else {
                if (strings.isEnglish) "Custom: $s — $e" else "নির্দিষ্ট তারিখ: $s — $e"
            }
        }
        ReportPeriod.ALL_TIME -> if (strings.isEnglish) "All Time (Combined)" else "সকল হিসাব (একত্রে)"
    }

    fun updateSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(searchQuery = query)
    }

    private fun currentStrings(): AppStrings = stringsFor(themeSettings.value.language)

    fun setThemeMode(mode: AppThemeMode) {
        themePreferences.setThemeMode(mode)
    }

    fun setColorTheme(colorTheme: AppColorTheme) {
        themePreferences.setColorTheme(colorTheme)
    }

    fun setLanguage(language: AppLanguage) {
        if (themeSettings.value.language != language) {
            themePreferences.setLanguage(language)
            emitMessage(stringsFor(language).languageChangedMessage)
        }
    }

    fun addCategory(name: String, type: TransactionType, onSuccess: () -> Unit = {}) {
        val strings = currentStrings()
        viewModelScope.launch {
            if (name.trim().isEmpty()) {
                _events.emit(strings.categoryNameRequiredError)
                return@launch
            }
            repository.addCategory(name, type)
                .onSuccess {
                    _events.emit(strings.categoryAddedMessage(it.name))
                    onSuccess()
                }
                .onFailure { err ->
                    _events.emit(localizeRepoError(err, strings, strings.categoryAddFailedError))
                }
        }
    }

    fun updateCategory(
        categoryId: Long,
        newName: String,
        newType: TransactionType? = null,
        onSuccess: () -> Unit = {}
    ) {
        val strings = currentStrings()
        viewModelScope.launch {
            if (newName.trim().isEmpty()) {
                _events.emit(strings.categoryNameRequiredError)
                return@launch
            }
            repository.updateCategory(categoryId, newName, newType)
                .onSuccess {
                    _events.emit(strings.categoryUpdatedMessage)
                    onSuccess()
                }
                .onFailure { err ->
                    _events.emit(localizeRepoError(err, strings, strings.categoryUpdateFailedError))
                }
        }
    }

    fun deleteCategory(categoryId: Long, categoryName: String, onSuccess: () -> Unit = {}) {
        val strings = currentStrings()
        viewModelScope.launch {
            repository.deleteCategory(categoryId)
                .onSuccess { affectedCount ->
                    _events.emit(strings.categoryDeletedMessage(categoryName, affectedCount))
                    onSuccess()
                }
                .onFailure { err ->
                    _events.emit(localizeRepoError(err, strings, strings.categoryDeleteFailedError))
                }
        }
    }

    private fun localizeRepoError(err: Throwable, strings: AppStrings, fallback: String): String {
        val raw = err.localizedMessage ?: return fallback
        if (!strings.isEnglish) return raw
        return when {
            raw.contains("নাম লিখুন") -> strings.categoryNameRequiredError
            raw.contains("ইতিমধ্যে আছে") -> strings.categoryAlreadyExistsError
            raw.contains("যোগ করা যায়নি") -> strings.categoryAddFailedError
            raw.contains("পাওয়া যায়নি") -> strings.categoryNotFoundError
            raw.contains("পরিবর্তন করা যাবে না") -> strings.categoryTypeLockedError
            raw.contains("অন্তত একটি আয়") -> strings.mustKeepOneCategoryError(TransactionType.INCOME)
            raw.contains("অন্তত একটি ব্যয়") -> strings.mustKeepOneCategoryError(TransactionType.EXPENSE)
            else -> raw
        }
    }

    fun updateTypeFilter(type: TransactionType?) {
        val currentCat = _filterState.value.selectedCategory
        val validList = when (type) {
            TransactionType.INCOME -> incomeCategoryNames.value
            TransactionType.EXPENSE -> expenseCategoryNames.value
            null -> null
        }
        val validCat = if (currentCat != null && validList != null && currentCat !in validList) {
            null
        } else {
            currentCat
        }
        _filterState.value = _filterState.value.copy(selectedType = type, selectedCategory = validCat)
    }

    fun updateCategoryFilter(category: String?) {
        _filterState.value = _filterState.value.copy(selectedCategory = category)
    }

    fun updateDateFilter(epochDay: Long?) {
        _filterState.value = _filterState.value.copy(selectedDateEpochDay = epochDay)
    }

    fun clearFilters() {
        _filterState.value = TransactionsFilterState()
    }

    suspend fun getTransactionById(id: Long): TransactionEntity? = repository.getById(id)

    fun saveTransaction(
        existingId: Long?,
        dateEpochDay: Long,
        type: TransactionType,
        category: String,
        description: String,
        amountText: String,
        account: String = "Cash",
        onSuccess: () -> Unit
    ) {
        val strings = currentStrings()
        val paisa = MoneyUtils.parseBdtToPaisa(amountText, allowNegative = false)
        if (paisa == null || paisa <= 0L) {
            viewModelScope.launch { _events.emit(strings.invalidAmountError) }
            return
        }

        val now = System.currentTimeMillis()
        viewModelScope.launch {
            if (!repository.isCategoryValid(category, type)) {
                _events.emit(strings.invalidCategoryError)
                return@launch
            }
            if (existingId != null && existingId > 0L) {
                val old = repository.getById(existingId)
                val updated = TransactionEntity(
                    id = existingId,
                    dateEpochDay = dateEpochDay,
                    type = type,
                    category = category,
                    description = description.trim(),
                    amountPaisa = paisa,
                    account = account.ifBlank { "Cash" },
                    createdAt = old?.createdAt ?: now,
                    syncId = old?.syncId ?: TransactionEntity.newRandomSyncId(),
                    updatedAt = now,
                    deleted = false
                )
                repository.update(updated)
                _events.emit(strings.transactionUpdatedMessage)
            } else {
                val created = TransactionEntity(
                    dateEpochDay = dateEpochDay,
                    type = type,
                    category = category,
                    description = description.trim(),
                    amountPaisa = paisa,
                    account = account.ifBlank { "Cash" },
                    createdAt = now,
                    syncId = TransactionEntity.newRandomSyncId(),
                    updatedAt = now,
                    deleted = false
                )
                repository.insert(created)
                val txMonth = DateUtils.fromEpochDay(dateEpochDay).yearMonth
                if (txMonth == DateUtils.currentYearMonth()) {
                    _selectedHomeMonth.value = txMonth
                    userManuallyNavigatedHomeMonth = false
                }
                _events.emit(strings.transactionSavedMessage)
            }
            onSuccess()
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        val strings = currentStrings()
        viewModelScope.launch {
            repository.delete(transaction)
            _events.emit(strings.transactionDeletedMessage)
        }
    }

    fun importCsvFromUri(contentResolver: ContentResolver, uri: Uri, replaceExisting: Boolean) {
        val strings = currentStrings()
        viewModelScope.launch {
            try {
                val stream = contentResolver.openInputStream(uri)
                if (stream == null) {
                    _events.emit(strings.fileOpenError)
                    return@launch
                }
                val result = stream.use { repository.importCsv(it, replaceExisting) }
                if (result.transactions.isEmpty()) {
                    _events.emit(strings.csvNoValidTransactionsError)
                } else {
                    repository.clearLocalWipeTimestamp(getApplication())
                    _events.emit(strings.csvImportedMessage(result.transactions.size))
                }
            } catch (e: Exception) {
                _events.emit(strings.csvImportFailedMessage(e.localizedMessage))
            }
        }
    }

    fun exportCsvToUri(contentResolver: ContentResolver, uri: Uri) {
        val strings = currentStrings()
        viewModelScope.launch {
            try {
                val stream = contentResolver.openOutputStream(uri)
                if (stream == null) {
                    _events.emit(strings.fileSaveError)
                    return@launch
                }
                val count = stream.use { repository.exportCsv(it) }
                _events.emit(strings.csvExportedMessage(count))
            } catch (e: Exception) {
                _events.emit(strings.csvExportFailedMessage(e.localizedMessage))
            }
        }
    }

    fun deleteAllExistingData(onComplete: () -> Unit = {}) {
        val strings = currentStrings()
        viewModelScope.launch {
            try {
                repository.deleteAllExistingData(getApplication())
                val nowDay = DateUtils.todayEpochDay()
                val nowMonth = DateUtils.fromEpochDay(nowDay).yearMonth
                _todayEpochDay.value = nowDay
                _selectedHomeMonth.value = nowMonth
                _selectedReportDay.value = nowDay
                _selectedReportWeekAnchor.value = nowDay
                _selectedReportMonth.value = nowMonth
                _selectedReportYear.value = nowMonth.year
                _customReportRange.value = nowDay to nowDay
                userManuallyNavigatedHomeMonth = false
                userManuallyNavigatedReportDate = false
                onComplete()
                _events.emit(strings.allDataDeletedMessage)
            } catch (e: Exception) {
                _events.emit(strings.deleteAllFailedMessage(e.localizedMessage))
            }
        }
    }

    fun onRestoredFromGmail(restoredCount: Int) {
        val strings = currentStrings()
        viewModelScope.launch {
            val nowDay = DateUtils.todayEpochDay()
            _todayEpochDay.value = nowDay
            val nowMonth = DateUtils.fromEpochDay(nowDay).yearMonth
            val latestDay = repository.getLatestTransactionEpochDay()
            if (latestDay != null) {
                val latestMonth = DateUtils.fromEpochDay(latestDay).yearMonth
                _selectedHomeMonth.value = if (latestMonth < nowMonth) latestMonth else nowMonth
                _selectedReportMonth.value = _selectedHomeMonth.value
                val anchorDay = if (latestDay < nowDay) latestDay else nowDay
                _selectedReportDay.value = anchorDay
                _selectedReportWeekAnchor.value = anchorDay
                _customReportRange.value = anchorDay to anchorDay
                _selectedReportYear.value = _selectedHomeMonth.value.year
            }
            _events.emit(strings.gmailRestoreSuccessMessage(restoredCount))
        }
    }

    companion object {
        fun factory(app: BeHisabiApplication): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return BeHisabiViewModel(app, app.repository, app.themePreferences) as T
                }
            }
    }
}
