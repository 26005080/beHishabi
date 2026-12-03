package com.example.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.domain.model.TransactionType
import com.example.domain.util.AppYearMonth
import com.example.domain.util.DateUtils
import com.example.ui.ReportPeriod
import com.example.ui.components.ChartFocusMode
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppThemeMode

@Immutable
data class AppStrings(
    val language: AppLanguage,
    // Navigation & Accessibility
    val navHome: String,
    val navTransactions: String,
    val navReports: String,
    val navCategories: String,
    val navSettings: String,
    val cdAddTransaction: String,
    val cdPreviousMonth: String,
    val cdNextMonth: String,
    val cdBack: String,
    val cdEditTransaction: String,
    val cdDeleteTransaction: String,
    val cdClearSearch: String,
    val cdSelectDate: String,
    val signedOutMessage: String,
    val gmailConnectedSyncingMessage: String,

    // Home Screen
    val appSubtitle: String,
    val loadingAccounts: String,
    val gmailSyncLabel: String,
    val syncingShort: String,
    val syncedShort: String,
    val totalBalanceLabel: String,
    val selectedMonthBalanceLabel: String,
    val chartsPercentChip: String,
    val monthlyIncome: String,
    val monthlyExpense: String,
    val todaysSummary: String,
    val incomeShort: String,
    val expenseShort: String,
    val balanceShort: String,
    val recentTransactions: String,
    val viewAll: String,
    val noTransactionsYet: String,
    val tapPlusToAdd: String,

    // Report & Chart
    val reportAndChartTitle: String,
    val detailsButton: String,
    val netBalance: String,
    val tabPercentageChart: String,
    val tabCategoryBreakdown: String,
    val tabDailyBreakdown: String,
    val selectButton: String,
    val cancelButton: String,
    val noTransactionsInPeriod: String,
    val chartTitlePrefix: String,
    val noDataInPeriod: String,
    val totalIncome: String,
    val totalExpense: String,
    val totalVolume: String,
    val tapChartHint: String,
    val cdPreviousPeriod: String,
    val cdNextPeriod: String,
    val customDateRangeTitle: String,
    val customDateSelectHint: String,
    val pdfA4ButtonLabel: String,
    val pdfPreviewTitle: String,
    val pdfReportTitle: String,
    val pdfGeneratedAtPrefix: String,
    val pdfGeneratingText: String,
    val pdfSaveButton: String,
    val pdfShareButton: String,
    val pdfSavedMessage: String,
    val pdfSaveFailedError: String,
    val pdfGenerateFailedError: String,
    val pdfTransactionsLedgerTitle: String,
    val pdfDateHeader: String,
    val pdfCountHeader: String,
    val pdfAmountHeader: String,
    val pdfExpenseCountLabel: String,
    val pdfIncomeSummaryChartTitle: String,
    val pdfExpenseSummaryChartTitle: String,
    val pdfDateChartSubtitle: String,
    val pdfCategoryChartSubtitle: String,
    val pdfAllIncomeTitle: String,
    val pdfAllExpenseTitle: String,
    val pdfNoIncomeInPeriod: String,
    val pdfNoExpenseInPeriod: String,
    val pdfSerialHeader: String,

    // Transactions Screen
    val allTransactionsTitle: String,
    val searchPlaceholder: String,
    val filterAll: String,
    val filterCategory: String,
    val filterDate: String,
    val resetButton: String,
    val noTransactionsFound: String,
    val categoryFilterDialogTitle: String,
    val allCategoriesOption: String,
    val closeButton: String,
    val clearButton: String,
    val dailySummaryExpandHint: String,
    val categorySummaryExpandHint: String,
    val viewByCategoryChip: String,
    val viewByDateChip: String,
    val expandAllButton: String,
    val collapseAllButton: String,
    val cdExpandDateTransactions: String,
    val cdCollapseDateTransactions: String,
    val cdExpandCategoryTransactions: String,
    val cdCollapseCategoryTransactions: String,

    // Add / Edit Transaction Screen
    val editTransactionTitle: String,
    val addTransactionTitle: String,
    val typeLabel: String,
    val categoryDropdownLabel: String,
    val amountLabel: String,
    val amountPlaceholder: String,
    val cdOpenCalculator: String,
    val calculatorTitle: String,
    val calculatorApplyButton: String,
    val calculatorInvalidExprError: String,
    val dateLabel: String,
    val descriptionLabel: String,
    val descriptionPlaceholder: String,
    val descriptionSuggestionsLabel: String,
    val accountLabel: String,
    val invalidAmountError: String,
    val updateButton: String,
    val saveButton: String,
    val deleteTransactionButton: String,

    // Categories Screen
    val categoriesTitle: String,
    val newCategoryButton: String,
    val addCategoryCd: String,
    val noTransactionsInCategory: String,
    val addCategoryTitle: String,
    val addButton: String,
    val editCategoryTitle: String,
    val deleteCategoryTitle: String,
    val deleteButton: String,
    val selectTypeLabel: String,
    val categoryTypeLockedNote: String,
    val categoryNameLabel: String,
    val categoryNamePlaceholder: String,
    val editCategoryCd: String,
    val deleteCategoryCd: String,

    // Settings & Auth
    val settingsTitle: String,
    val gmailCloudSyncTitle: String,
    val gmailCloudSyncDescription: String,
    val googleSignInButton: String,
    val signingInText: String,
    val googleConnectedFallback: String,
    val syncingStatus: String,
    val errorPrefix: String,
    val lastSyncedPrefix: String,
    val readyToSync: String,
    val syncNowButton: String,
    val signOutButton: String,
    val languageCardTitle: String,
    val languageCardDescription: String,
    val themeCardTitle: String,
    val displayModeLabel: String,
    val colorThemeLabel: String,
    val dataSummaryTitle: String,
    val totalTransactionsLabel: String,
    val totalIncomeCountLabel: String,
    val dateRangeLabel: String,
    val noDataText: String,
    val csvBackupTitle: String,
    val csvBackupDescription: String,
    val exportCsvButton: String,
    val importCsvButton: String,
    val deleteAllDataButton: String,
    val appVersionTitle: String,
    val appVersionDescription: String,
    val csvImportMethodTitle: String,
    val csvImportMethodMessage: String,
    val appendButton: String,
    val replaceButton: String,
    val replaceConfirmTitle: String,
    val replaceConfirmMessage: String,
    val deleteAllConfirmTitle: String,
    val deleteAllConfirmMessage: String,
    val restoringStatus: String,
    val restoreFromGmailButton: String,
    val noBackupYetHint: String,
    val restoreConfirmTitle: String,
    val restoreConfirmButton: String,
    val cdAppLogo: String,

    // Common Components
    val balancePrefix: String,
    val selectMonthTitle: String,
    val previousYearCd: String,
    val nextYearCd: String,
    val okButton: String,
    val typedDeletePrompt: String,
    val deleteTransactionTitle: String,

    // ViewModel / Toast / Error Messages
    val categoryNameRequiredError: String,
    val categoryAlreadyExistsError: String,
    val categoryAddFailedError: String,
    val categoryNotFoundError: String,
    val categoryTypeLockedError: String,
    val categoryUpdatedMessage: String,
    val categoryUpdateFailedError: String,
    val categoryDeleteFailedError: String,
    val invalidCategoryError: String,
    val transactionUpdatedMessage: String,
    val transactionSavedMessage: String,
    val transactionDeletedMessage: String,
    val fileOpenError: String,
    val csvNoValidTransactionsError: String,
    val fileSaveError: String,
    val genericErrorWord: String,
    val languageChangedMessage: String,
    val cloudSyncFailedError: String,
    val syncProblemError: String,
    val googleConfigMissingError: String,
    val unexpectedCredentialError: String,
    val googleSignInFailedError: String,
    val allDataDeletedMessage: String
) {
    val isEnglish: Boolean get() = language == AppLanguage.ENGLISH

    fun txCountLabel(count: Int): String =
        if (isEnglish) "$count transactions" else "$count টি লেনদেন"

    fun totalTxCountBadge(count: Int): String =
        if (isEnglish) "Total $count transactions" else "মোট $count টি লেনদেন"

    fun totalTxSummaryValue(count: Int): String =
        if (isEnglish) "$count" else "$count টি"

    fun totalIncomeWithPercent(pct: String): String =
        if (isEnglish) "Income ($pct)" else "মোট আয় ($pct)"

    fun totalExpenseWithPercent(pct: String): String =
        if (isEnglish) "Expense ($pct)" else "মোট ব্যয় ($pct)"

    fun yearTitle(year: Int): String =
        if (isEnglish) "Year $year" else "বছর $year"

    fun dailyIncomeLabel(amount: String): String =
        if (isEnglish) "Income: $amount" else "আয়: $amount"

    fun dailyExpenseLabel(amount: String): String =
        if (isEnglish) "Expense: $amount" else "ব্যয়: $amount"

    fun top8ChartHint(totalCount: Int): String =
        if (isEnglish) {
            "Top 8 categories shown with arrows; view all $totalCount categories below"
        } else {
            "চার্টে শীর্ষ ৮টি খাত তীর চিহ্নে দেখানো হয়েছে; নিচে সকল ${totalCount}টি খাত দেখুন"
        }

    fun categoriesSubtitle(total: Int, income: Int, expense: Int): String =
        if (isEnglish) {
            "$total categories ($income income, $expense expense)"
        } else {
            "মোট $total টি খাত (${income}টি আয় ও ${expense}টি ব্যয়)"
        }

    fun incomeCategoriesHeader(count: Int): String =
        if (isEnglish) "Income Categories ($count)" else "আয়ের খাত ($count)"

    fun expenseCategoriesHeader(count: Int): String =
        if (isEnglish) "Expense Categories ($count)" else "ব্যয়ের খাত ($count)"

    fun deleteCategoryMessage(name: String, type: TransactionType, txCount: Int): String {
        val typeText = transactionTypeLabel(type)
        return if (isEnglish) {
            val extra = if (txCount > 0) {
                "\n($txCount existing transactions use this category — their totals will remain intact.)"
            } else {
                ""
            }
            "“$name” ($typeText) will be removed from the category list.$extra"
        } else {
            val extra = if (txCount > 0) {
                "\n(এই খাতে পূর্বের $txCount টি লেনদেন রয়েছে—লেনদেনের মোট হিসাব অক্ষুন্ন থাকবে।)"
            } else {
                ""
            }
            "“$name” ($typeText) ক্যাটাগরিটি তালিকা থেকে মুছে ফেলা হবে।$extra"
        }
    }

    fun deleteTransactionMessage(category: String, amountFormatted: String): String =
        if (isEnglish) {
            "“$category” ($amountFormatted) will be permanently deleted."
        } else {
            "“$category” ($amountFormatted) স্থায়ীভাবে মুছে ফেলা হবে।"
        }

    fun dateRangeValue(start: String, end: String): String =
        if (isEnglish) "$start to $end" else "$start থেকে $end"

    fun transactionTypeLabel(type: TransactionType): String = when (type) {
        TransactionType.INCOME -> incomeShort
        TransactionType.EXPENSE -> expenseShort
    }

    fun reportPeriodLabel(period: ReportPeriod): String = when (period) {
        ReportPeriod.DAILY -> if (isEnglish) "Daily" else "দৈনিক"
        ReportPeriod.WEEKLY -> if (isEnglish) "Weekly" else "সাপ্তাহিক"
        ReportPeriod.MONTHLY -> if (isEnglish) "Monthly" else "মাসিক"
        ReportPeriod.YEARLY -> if (isEnglish) "Yearly" else "বাৎসরিক"
        ReportPeriod.CUSTOM -> if (isEnglish) "Custom Date" else "নির্দিষ্ট তারিখ"
        ReportPeriod.ALL_TIME -> if (isEnglish) "All Time" else "সকল হিসাব"
    }

    fun pdfPageFooter(pageNumber: Int): String =
        if (isEnglish) "Page $pageNumber" else "পৃষ্ঠা $pageNumber"

    fun pdfPageCounter(totalPages: Int): String =
        if (isEnglish) "$totalPages pages • A4" else "$totalPages পৃষ্ঠা • A4"

    fun chartFocusLabel(mode: ChartFocusMode): String = when (mode) {
        ChartFocusMode.EXPENSE -> if (isEnglish) "Expenses (%)" else "ব্যয়ের খাত (%)"
        ChartFocusMode.INCOME -> if (isEnglish) "Income (%)" else "আয়ের খাত (%)"
        ChartFocusMode.COMBINED -> if (isEnglish) "Income vs Expense (%)" else "আয় বনাম ব্যয় (%)"
    }

    fun themeModeLabel(mode: AppThemeMode): String = when (mode) {
        AppThemeMode.SYSTEM -> if (isEnglish) "System" else "সিস্টেম"
        AppThemeMode.LIGHT -> if (isEnglish) "Light" else "লাইট"
        AppThemeMode.DARK -> if (isEnglish) "Dark" else "ডার্ক"
    }

    fun colorThemeLabel(theme: AppColorTheme): String = when (theme) {
        AppColorTheme.EMERALD -> if (isEnglish) "Emerald" else "পান্না সবুজ"
        AppColorTheme.OCEAN_BLUE -> if (isEnglish) "Ocean Blue" else "সমুদ্র নীল"
        AppColorTheme.INDIGO -> if (isEnglish) "Indigo" else "ইন্ডিগো"
        AppColorTheme.AMBER_SUNSET -> if (isEnglish) "Amber Gold" else "সোনালি অ্যাম্বার"
        AppColorTheme.PLUM_VIOLET -> if (isEnglish) "Plum Violet" else "প্লাম ভায়োলেট"
    }

    fun monthName(month: Int): String = DateUtils.monthName(month, isEnglish)

    fun yearMonthLabel(yearMonth: AppYearMonth): String = yearMonth.label(isEnglish)

    fun categoryAddedMessage(name: String): String =
        if (isEnglish) "Category “$name” added" else "নতুন ক্যাটাগরি “$name” যোগ হয়েছে"

    fun categoryDeletedMessage(name: String, affectedCount: Int): String =
        if (isEnglish) {
            if (affectedCount > 0) {
                "Category “$name” deleted ($affectedCount existing transactions kept intact)"
            } else {
                "Category “$name” deleted"
            }
        } else {
            if (affectedCount > 0) {
                "“$name” ক্যাটাগরি মুছে ফেলা হয়েছে (পূর্বের $affectedCount টি লেনদেন অক্ষুন্ন আছে)"
            } else {
                "“$name” ক্যাটাগরি মুছে ফেলা হয়েছে"
            }
        }

    fun mustKeepOneCategoryError(type: TransactionType): String {
        val typeText = transactionTypeLabel(type)
        return if (isEnglish) {
            "At least one $typeText category must remain"
        } else {
            "অন্তত একটি $typeText ক্যাটাগরি রাখতে হবে"
        }
    }

    fun csvImportedMessage(count: Int): String =
        if (isEnglish) "$count transactions imported" else "$count টি লেনদেন ইমপোর্ট হয়েছে"

    fun csvImportFailedMessage(detail: String?): String =
        if (isEnglish) {
            "Import failed: ${detail ?: genericErrorWord}"
        } else {
            "ইমপোর্ট ব্যর্থ হয়েছে: ${detail ?: genericErrorWord}"
        }

    fun csvExportedMessage(count: Int): String =
        if (isEnglish) "$count transactions exported as CSV" else "$count টি লেনদেন CSV হিসেবে এক্সপোর্ট হয়েছে"

    fun csvExportFailedMessage(detail: String?): String =
        if (isEnglish) {
            "Export failed: ${detail ?: genericErrorWord}"
        } else {
            "এক্সপোর্ট ব্যর্থ হয়েছে: ${detail ?: genericErrorWord}"
        }

    fun deleteAllFailedMessage(detail: String?): String =
        if (isEnglish) {
            "Failed to delete all data: ${detail ?: genericErrorWord}"
        } else {
            "সব ডেটা মুছতে সমস্যা হয়েছে: ${detail ?: genericErrorWord}"
        }

    fun manualBackupAvailable(count: Int, timeStr: String): String =
        if (isEnglish) {
            "Saved backup: $count transactions ($timeStr)"
        } else {
            "সংরক্ষিত Gmail ব্যাকআপ: $count টি লেনদেন ($timeStr)"
        }

    fun restoreConfirmMessage(count: Int?): String =
        if (isEnglish) {
            if (count != null && count > 0) {
                "Your saved Gmail backup ($count transactions) will be restored onto this device."
            } else {
                "Your saved Gmail backup will be restored onto this device."
            }
        } else {
            if (count != null && count > 0) {
                "আপনার সংরক্ষিত Gmail ব্যাকআপ থেকে $count টি লেনদেন পুনরায় এই ডিভাইসে রিস্টোর করা হবে।"
            } else {
                "আপনার সংরক্ষিত Gmail ব্যাকআপ থেকে সব লেনদেন পুনরায় এই ডিভাইসে রিস্টোর করা হবে।"
            }
        }

    fun manualSyncSuccessMessage(count: Int): String =
        if (isEnglish) {
            "Manual Gmail sync & backup saved ($count transactions)"
        } else {
            "Gmail-এ ম্যানুয়াল সিঙ্ক ও ব্যাকআপ সম্পন্ন ($count টি লেনদেন)"
        }

    fun gmailRestoreSuccessMessage(count: Int): String =
        if (isEnglish) {
            "Restored $count transactions from Gmail"
        } else {
            "Gmail থেকে $count টি লেনদেন সফলভাবে রিস্টোর হয়েছে"
        }

    fun gmailRestoreFailedMessage(detail: String?): String =
        if (isEnglish) {
            "Restore failed: ${detail ?: genericErrorWord}"
        } else {
            "রিস্টোর ব্যর্থ হয়েছে: ${detail ?: genericErrorWord}"
        }
}

val BengaliAppStrings = AppStrings(
    language = AppLanguage.BENGALI,
    navHome = "হোম",
    navTransactions = "লেনদেন",
    navReports = "রিপোর্ট",
    navCategories = "ক্যাটাগরি",
    navSettings = "সেটিংস",
    cdAddTransaction = "নতুন আয় বা ব্যয় যোগ করুন",
    cdPreviousMonth = "আগের মাস",
    cdNextMonth = "পরের মাস",
    cdBack = "পেছনে যান",
    cdEditTransaction = "লেনদেন সম্পাদনা করুন",
    cdDeleteTransaction = "লেনদেন মুছে ফেলুন",
    cdClearSearch = "সার্চ মুছুন",
    cdSelectDate = "তারিখ নির্বাচন করুন",
    signedOutMessage = "Gmail অ্যাকাউন্ট থেকে সাইন আউট হয়েছে",
    gmailConnectedSyncingMessage = "Gmail অ্যাকাউন্ট সংযুক্ত হয়েছে — সিঙ্ক শুরু হচ্ছে",
    appSubtitle = "দৈনিক আয়-ব্যয়ের নির্ভুল হিসাব",
    loadingAccounts = "হিসাব লোড হচ্ছে...",
    gmailSyncLabel = "Gmail সিঙ্ক",
    syncingShort = "সিঙ্ক...",
    syncedShort = "সিঙ্কযুক্ত",
    totalBalanceLabel = "মোট ব্যালেন্স",
    selectedMonthBalanceLabel = "নির্বাচিত মাসের ব্যালেন্স",
    chartsPercentChip = "চার্ট (%)",
    monthlyIncome = "মাসিক আয়",
    monthlyExpense = "মাসিক ব্যয়",
    todaysSummary = "আজকের হিসাব",
    incomeShort = "আয়",
    expenseShort = "ব্যয়",
    balanceShort = "ব্যালেন্স",
    recentTransactions = "সাম্প্রতিক লেনদেন",
    viewAll = "সব দেখুন",
    noTransactionsYet = "এখনও কোনো লেনদেন নেই",
    tapPlusToAdd = "নিচের + বাটনে ট্যাপ করে প্রথম আয় বা ব্যয় যোগ করুন",
    reportAndChartTitle = "রিপোর্ট ও শতাংশ চার্ট",
    detailsButton = "বিস্তারিত",
    netBalance = "নিট ব্যালেন্স",
    tabPercentageChart = "শতাংশ চার্ট",
    tabCategoryBreakdown = "ক্যাটাগরি হিসাব",
    tabDailyBreakdown = "দিনভিত্তিক হিসাব",
    selectButton = "নির্বাচন করুন",
    cancelButton = "বাতিল",
    noTransactionsInPeriod = "এই সময়কালে কোনো লেনদেন নেই",
    chartTitlePrefix = "শতাংশ চার্ট",
    noDataInPeriod = "নির্বাচিত সময়কালে কোনো তথ্য নেই",
    totalIncome = "মোট আয়",
    totalExpense = "মোট ব্যয়",
    totalVolume = "মোট লেনদেন",
    tapChartHint = "বিস্তারিত শতাংশ দেখতে চার্টের অংশ, নাম বা নিচের তালিকায় ট্যাপ করুন",
    cdPreviousPeriod = "আগের সময়কাল",
    cdNextPeriod = "পরের সময়কাল",
    customDateRangeTitle = "নির্দিষ্ট তারিখ বা পরিসর বেছে নিন",
    customDateSelectHint = "একটি তারিখ বা শুরু–শেষ তারিখ বেছে নিতে ট্যাপ করুন",
    pdfA4ButtonLabel = "A4 PDF",
    pdfPreviewTitle = "A4 PDF রিপোর্ট প্রিভিউ",
    pdfReportTitle = "A4 আর্থিক প্রতিবেদন",
    pdfGeneratedAtPrefix = "তৈরি",
    pdfGeneratingText = "A4 PDF তৈরি হচ্ছে...",
    pdfSaveButton = "PDF সেভ করুন",
    pdfShareButton = "শেয়ার / ওপেন",
    pdfSavedMessage = "A4 PDF রিপোর্ট সংরক্ষণ করা হয়েছে",
    pdfSaveFailedError = "PDF সংরক্ষণ করা যায়নি",
    pdfGenerateFailedError = "A4 PDF তৈরি করা যায়নি",
    pdfTransactionsLedgerTitle = "লেনদেনের তালিকা",
    pdfDateHeader = "তারিখ",
    pdfCountHeader = "সংখ্যা",
    pdfAmountHeader = "পরিমাণ",
    pdfExpenseCountLabel = "মোট ব্যয় সংখ্যা",
    pdfIncomeSummaryChartTitle = "আয়ের সারাংশ ও চার্ট (বেশি হতে কম)",
    pdfExpenseSummaryChartTitle = "ব্যয়ের সারাংশ ও চার্ট (বেশি হতে কম)",
    pdfDateChartSubtitle = "তারিখ অনুযায়ী চার্ট (বেশি হতে কম)",
    pdfCategoryChartSubtitle = "খাত অনুযায়ী চার্ট (বেশি হতে কম)",
    pdfAllIncomeTitle = "সকল আয় (তারিখ অনুযায়ী ক্রমানুসারে)",
    pdfAllExpenseTitle = "সকল ব্যয় (তারিখ অনুযায়ী ক্রমানুসারে)",
    pdfNoIncomeInPeriod = "এই সময়কালে কোনো আয় নেই",
    pdfNoExpenseInPeriod = "এই সময়কালে কোনো ব্যয় নেই",
    pdfSerialHeader = "#",
    allTransactionsTitle = "সকল লেনদেন",
    searchPlaceholder = "বিবরণ দিয়ে খুঁজুন...",
    filterAll = "সব",
    filterCategory = "ক্যাটাগরি",
    filterDate = "তারিখ",
    resetButton = "রিসেট",
    noTransactionsFound = "কোনো লেনদেন পাওয়া যায়নি",
    categoryFilterDialogTitle = "ক্যাটাগরি ফিল্টার",
    allCategoriesOption = "সব ক্যাটাগরি",
    closeButton = "বন্ধ করুন",
    clearButton = "মুছুন",
    dailySummaryExpandHint = "বিস্তারিত দেখতে তারিখে ক্লিক করুন",
    categorySummaryExpandHint = "বিস্তারিত হিস্ট্রি দেখতে ক্যাটাগরীতে ক্লিক করুন",
    viewByCategoryChip = "ক্যাটাগরী অনুযায়ী",
    viewByDateChip = "তারিখ অনুযায়ী",
    expandAllButton = "সব খুলুন",
    collapseAllButton = "সব বন্ধ করুন",
    cdExpandDateTransactions = "এই তারিখের লেনদেন দেখুন",
    cdCollapseDateTransactions = "এই তারিখের লেনদেন লুকান",
    cdExpandCategoryTransactions = "এই ক্যাটাগরীর হিস্ট্রি দেখুন",
    cdCollapseCategoryTransactions = "এই ক্যাটাগরীর হিস্ট্রি লুকান",
    editTransactionTitle = "লেনদেন সম্পাদনা করুন",
    addTransactionTitle = "আয়/ব্যয় যোগ করুন",
    typeLabel = "ধরণ",
    categoryDropdownLabel = "খাত (ক্যাটাগরি)",
    amountLabel = "পরিমাণ (টাকা)",
    amountPlaceholder = "যেমন: 150.50",
    cdOpenCalculator = "ক্যালকুলেটর খুলুন",
    calculatorTitle = "হিসাব ক্যালকুলেটর",
    calculatorApplyButton = "হিসাব প্রয়োগ করুন",
    calculatorInvalidExprError = "সঠিক হিসাব লিখুন",
    dateLabel = "তারিখ (DD-MM-YYYY)",
    descriptionLabel = "বিবরণ",
    descriptionPlaceholder = "খরচ বা আয়ের বিস্তারিত লিখুন...",
    descriptionSuggestionsLabel = "পূর্বের মিল থাকা বিবরণ",
    accountLabel = "অ্যাকাউন্ট",
    invalidAmountError = "০-এর বেশি সঠিক পরিমাণ লিখুন (সর্বোচ্চ ২ দশমিক ঘর)",
    updateButton = "আপডেট করুন",
    saveButton = "সংরক্ষণ করুন",
    deleteTransactionButton = "লেনদেন মুছে ফেলুন",
    categoriesTitle = "ক্যাটাগরি হিসাব",
    newCategoryButton = "নতুন খাত",
    addCategoryCd = "নতুন ক্যাটাগরি যোগ করুন",
    noTransactionsInCategory = "এই খাতে কোনো লেনদেন নেই",
    addCategoryTitle = "নতুন ক্যাটাগরি যোগ করুন",
    addButton = "যোগ করুন",
    editCategoryTitle = "ক্যাটাগরি সংশোধন করুন",
    deleteCategoryTitle = "ক্যাটাগরি মুছবেন?",
    deleteButton = "মুছে ফেলুন",
    selectTypeLabel = "ধরণ নির্বাচন করুন",
    categoryTypeLockedNote = "লেনদেন থাকায় ধরণ পরিবর্তনযোগ্য নয়; নাম সংশোধন করলে সব লেনদেনে আপডেট হবে।",
    categoryNameLabel = "ক্যাটাগরির নাম",
    categoryNamePlaceholder = "যেমন: বাজার খরচ",
    editCategoryCd = "ক্যাটাগরি সংশোধন",
    deleteCategoryCd = "ক্যাটাগরি মুছুন",
    settingsTitle = "সেটিংস ও ডাটা",
    gmailCloudSyncTitle = "Gmail ক্লাউড সিঙ্ক্রোনাইজেশন",
    gmailCloudSyncDescription = "আপনার সকল বর্তমান লেনদেন অক্ষুন্ন রেখে Gmail অ্যাকাউন্টের সাথে স্বয়ংক্রিয়ভাবে ব্যাকআপ ও সিঙ্ক করতে Google দিয়ে সাইন-ইন করুন।",
    googleSignInButton = "Gmail দিয়ে সাইন-ইন ও সিঙ্ক করুন",
    signingInText = "সাইন-ইন হচ্ছে...",
    googleConnectedFallback = "Google অ্যাকাউন্ট সংযুক্ত",
    syncingStatus = "সিঙ্ক হচ্ছে...",
    errorPrefix = "ত্রুটি",
    lastSyncedPrefix = "সর্বশেষ সিঙ্ক",
    readyToSync = "সিঙ্কের জন্য প্রস্তুত",
    syncNowButton = "এখনই সিঙ্ক",
    signOutButton = "সাইন আউট",
    languageCardTitle = "অ্যাপের ভাষা পরিবর্তন",
    languageCardDescription = "পছন্দের ভাষা বেছে নিন (তথ্য ও ক্যাটাগরি অক্ষুন্ন থাকবে)",
    themeCardTitle = "অ্যাপের থিম পরিবর্তন",
    displayModeLabel = "ডিসপ্লে মোড",
    colorThemeLabel = "রঙের থিম",
    dataSummaryTitle = "তথ্যের সারসংক্ষেপ",
    totalTransactionsLabel = "মোট লেনদেন",
    totalIncomeCountLabel = "মোট আয় সংখ্যা",
    dateRangeLabel = "তারিখের পরিসর",
    noDataText = "কোনো তথ্য নেই",
    csvBackupTitle = "CSV ব্যাকআপ ও ইমপোর্ট",
    csvBackupDescription = "মূল CSV ফরম্যাটে সব লেনদেন এক্সপোর্ট বা নতুন CSV ফাইল থেকে ইমপোর্ট করুন।",
    exportCsvButton = "CSV এক্সপোর্ট করুন",
    importCsvButton = "CSV ইমপোর্ট করুন",
    deleteAllDataButton = "সকল ডেটা ডিলিট করুন",
    appVersionTitle = "beHisabi (সংস্করণ ১.০.০)",
    appVersionDescription = "অফলাইন-ফার্স্ট ও Gmail ক্লাউড সিঙ্ক সমর্থিত অ্যাপ। প্রতিটি টাকা পয়সায় (Long) এবং প্রতিটি তারিখ epochDay হিসেবে সংরক্ষিত হয় যাতে হিসাব ১০০% নির্ভুল থাকে।",
    csvImportMethodTitle = "CSV ইমপোর্ট পদ্ধতি",
    csvImportMethodMessage = "নতুন লেনদেনগুলো বর্তমান তথ্যের সাথে যোগ করবেন, নাকি আগের সব তথ্য মুছে নতুন ফাইল থেকে লোড করবেন?",
    appendButton = "যোগ করুন",
    replaceButton = "প্রতিস্থাপন করুন",
    replaceConfirmTitle = "আগের তথ্য মুছে প্রতিস্থাপন করবেন?",
    replaceConfirmMessage = "আপনার বর্তমান সব লেনদেন মুছে নতুন CSV ফাইল থেকে তথ্য লোড করা হবে।",
    deleteAllConfirmTitle = "সকল existing ডেটা মুছবেন?",
    deleteAllConfirmMessage = "আপনার ডিভাইসের সকল বর্তমান লেনদেন (হোম, ইতিহাস ও রিপোর্টের সব হিসাব) স্থায়ীভাবে মুছে ফেলা হবে। পূর্বে Gmail-এ ম্যানুয়াল সিঙ্ক করা থাকলে পরে সেটিংস থেকে রিস্টোর করতে পারবেন।",
    restoringStatus = "Gmail থেকে রিস্টোর হচ্ছে...",
    restoreFromGmailButton = "ডেটা রিস্টোর",
    noBackupYetHint = "রিস্টোর পয়েন্ট সংরক্ষণ করতে 'এখনই সিঙ্ক' চাপুন",
    restoreConfirmTitle = "Gmail থেকে ডেটা রিস্টোর করবেন?",
    restoreConfirmButton = "হ্যাঁ, রিস্টোর করুন",
    cdAppLogo = "beHisabi লোগো",
    balancePrefix = "ব্যালেন্স",
    selectMonthTitle = "মাস নির্বাচন করুন",
    previousYearCd = "আগের বছর",
    nextYearCd = "পরের বছর",
    okButton = "ঠিক আছে",
    typedDeletePrompt = "নিশ্চিত করতে নিচের ঘরে বড় হাতের অক্ষরে DELETE লিখুন:",
    deleteTransactionTitle = "লেনদেন মুছবেন?",
    categoryNameRequiredError = "ক্যাটাগরির নাম লিখুন",
    categoryAlreadyExistsError = "এই নামে ক্যাটাগরি ইতিমধ্যে আছে",
    categoryAddFailedError = "ক্যাটাগরি যোগ করা যায়নি",
    categoryNotFoundError = "ক্যাটাগরি পাওয়া যায়নি",
    categoryTypeLockedError = "লেনদেন থাকায় এই ক্যাটাগরির ধরণ (আয়/ব্যয়) পরিবর্তন করা যাবে না",
    categoryUpdatedMessage = "ক্যাটাগরি সংশোধন হয়েছে",
    categoryUpdateFailedError = "ক্যাটাগরি সংশোধন করা যায়নি",
    categoryDeleteFailedError = "ক্যাটাগরি মুছে ফেলা যায়নি",
    invalidCategoryError = "সঠিক ক্যাটাগরি নির্বাচন করুন",
    transactionUpdatedMessage = "লেনদেন আপডেট হয়েছে",
    transactionSavedMessage = "নতুন লেনদেন সংরক্ষিত হয়েছে",
    transactionDeletedMessage = "লেনদেন মুছে ফেলা হয়েছে",
    fileOpenError = "ফাইলটি খোলা যায়নি",
    csvNoValidTransactionsError = "CSV ফাইলে কোনো বৈধ লেনদেন পাওয়া যায়নি",
    fileSaveError = "ফাইল সংরক্ষণ করা যায়নি",
    genericErrorWord = "ত্রুটি",
    languageChangedMessage = "অ্যাপের ভাষা বাংলায় পরিবর্তিত হয়েছে",
    cloudSyncFailedError = "ক্লাউড সিঙ্ক ব্যর্থ হয়েছে",
    syncProblemError = "সিঙ্ক করতে সমস্যা হয়েছে",
    googleConfigMissingError = "Google Sign-In কনফিগারেশন পাওয়া যায়নি",
    unexpectedCredentialError = "অপ্রত্যাশিত ক্রেডেনশিয়াল ধরন",
    googleSignInFailedError = "Google সাইন-ইন ব্যর্থ হয়েছে",
    allDataDeletedMessage = "সকল existing ডেটা সফলভাবে মুছে ফেলা হয়েছে"
)

val EnglishAppStrings = AppStrings(
    language = AppLanguage.ENGLISH,
    navHome = "Home",
    navTransactions = "History",
    navReports = "Reports",
    navCategories = "Categories",
    navSettings = "Settings",
    cdAddTransaction = "Add income or expense",
    cdPreviousMonth = "Previous month",
    cdNextMonth = "Next month",
    cdBack = "Go back",
    cdEditTransaction = "Edit transaction",
    cdDeleteTransaction = "Delete transaction",
    cdClearSearch = "Clear search",
    cdSelectDate = "Select date",
    signedOutMessage = "Signed out from Gmail account",
    gmailConnectedSyncingMessage = "Gmail connected — starting sync",
    appSubtitle = "Accurate daily income & expense tracker",
    loadingAccounts = "Loading accounts...",
    gmailSyncLabel = "Gmail Sync",
    syncingShort = "Syncing...",
    syncedShort = "Synced",
    totalBalanceLabel = "Total Balance",
    selectedMonthBalanceLabel = "Selected Month Balance",
    chartsPercentChip = "Charts (%)",
    monthlyIncome = "Monthly Income",
    monthlyExpense = "Monthly Expense",
    todaysSummary = "Today's Summary",
    incomeShort = "Income",
    expenseShort = "Expense",
    balanceShort = "Balance",
    recentTransactions = "Recent Transactions",
    viewAll = "View All",
    noTransactionsYet = "No transactions yet",
    tapPlusToAdd = "Tap the + button below to add your first income or expense",
    reportAndChartTitle = "Reports & Percentage Chart",
    detailsButton = "Details",
    netBalance = "Net Balance",
    tabPercentageChart = "% Chart",
    tabCategoryBreakdown = "Categories",
    tabDailyBreakdown = "Daily",
    selectButton = "Select",
    cancelButton = "Cancel",
    noTransactionsInPeriod = "No transactions in this period",
    chartTitlePrefix = "Percentage Chart",
    noDataInPeriod = "No data in selected period",
    totalIncome = "Total Income",
    totalExpense = "Total Expense",
    totalVolume = "Total Volume",
    tapChartHint = "Tap a slice, side label, or row below to view percentage details",
    cdPreviousPeriod = "Previous period",
    cdNextPeriod = "Next period",
    customDateRangeTitle = "Select Specific Date or Range",
    customDateSelectHint = "Tap to choose a specific date or date range",
    pdfA4ButtonLabel = "A4 PDF",
    pdfPreviewTitle = "A4 PDF Report Preview",
    pdfReportTitle = "A4 Financial Report",
    pdfGeneratedAtPrefix = "Generated",
    pdfGeneratingText = "Preparing A4 PDF...",
    pdfSaveButton = "Save PDF",
    pdfShareButton = "Share / Open",
    pdfSavedMessage = "A4 PDF report saved",
    pdfSaveFailedError = "Could not save PDF",
    pdfGenerateFailedError = "Could not generate A4 PDF",
    pdfTransactionsLedgerTitle = "Transactions Ledger",
    pdfDateHeader = "Date",
    pdfCountHeader = "Count",
    pdfAmountHeader = "Amount",
    pdfExpenseCountLabel = "Total Expense Count",
    pdfIncomeSummaryChartTitle = "Income Summary & Chart (Highest to Lowest)",
    pdfExpenseSummaryChartTitle = "Expense Summary & Chart (Highest to Lowest)",
    pdfDateChartSubtitle = "Date-wise Chart (Highest to Lowest)",
    pdfCategoryChartSubtitle = "Category-wise Chart (Highest to Lowest)",
    pdfAllIncomeTitle = "All Income (Chronological by Date)",
    pdfAllExpenseTitle = "All Expenses (Chronological by Date)",
    pdfNoIncomeInPeriod = "No income in this period",
    pdfNoExpenseInPeriod = "No expenses in this period",
    pdfSerialHeader = "#",
    allTransactionsTitle = "All Transactions",
    searchPlaceholder = "Search by description...",
    filterAll = "All",
    filterCategory = "Category",
    filterDate = "Date",
    resetButton = "Reset",
    noTransactionsFound = "No transactions found",
    categoryFilterDialogTitle = "Filter by Category",
    allCategoriesOption = "All Categories",
    closeButton = "Close",
    clearButton = "Clear",
    dailySummaryExpandHint = "Tap any date to expand details",
    categorySummaryExpandHint = "Tap any category to expand history",
    viewByCategoryChip = "By Category",
    viewByDateChip = "By Date",
    expandAllButton = "Expand all",
    collapseAllButton = "Collapse all",
    cdExpandDateTransactions = "Expand transactions for this date",
    cdCollapseDateTransactions = "Collapse transactions for this date",
    cdExpandCategoryTransactions = "Expand history for this category",
    cdCollapseCategoryTransactions = "Collapse history for this category",
    editTransactionTitle = "Edit Transaction",
    addTransactionTitle = "Add Income / Expense",
    typeLabel = "Type",
    categoryDropdownLabel = "Category",
    amountLabel = "Amount (BDT)",
    amountPlaceholder = "e.g. 150.50",
    cdOpenCalculator = "Open calculator",
    calculatorTitle = "Amount Calculator",
    calculatorApplyButton = "Apply Amount",
    calculatorInvalidExprError = "Enter a valid expression",
    dateLabel = "Date (DD-MM-YYYY)",
    descriptionLabel = "Description",
    descriptionPlaceholder = "Write expense or income details...",
    descriptionSuggestionsLabel = "Matching previous descriptions",
    accountLabel = "Account",
    invalidAmountError = "Enter a valid amount above 0 (max 2 decimals)",
    updateButton = "Update",
    saveButton = "Save",
    deleteTransactionButton = "Delete Transaction",
    categoriesTitle = "Category Summary",
    newCategoryButton = "New",
    addCategoryCd = "Add new category",
    noTransactionsInCategory = "No transactions in this category",
    addCategoryTitle = "Add New Category",
    addButton = "Add",
    editCategoryTitle = "Edit Category",
    deleteCategoryTitle = "Delete Category?",
    deleteButton = "Delete",
    selectTypeLabel = "Select Type",
    categoryTypeLockedNote = "Type cannot change while transactions exist; renaming updates all transactions.",
    categoryNameLabel = "Category Name",
    categoryNamePlaceholder = "e.g. Groceries",
    editCategoryCd = "Edit category",
    deleteCategoryCd = "Delete category",
    settingsTitle = "Settings & Data",
    gmailCloudSyncTitle = "Gmail Cloud Sync",
    gmailCloudSyncDescription = "Sign in with Google to automatically back up and sync all transactions with your Gmail account while keeping your data intact.",
    googleSignInButton = "Sign in & sync with Gmail",
    signingInText = "Signing in...",
    googleConnectedFallback = "Google account connected",
    syncingStatus = "Syncing...",
    errorPrefix = "Error",
    lastSyncedPrefix = "Last synced",
    readyToSync = "Ready to sync",
    syncNowButton = "Sync Now",
    signOutButton = "Sign Out",
    languageCardTitle = "App Language",
    languageCardDescription = "Choose display language (all records & category names stay intact)",
    themeCardTitle = "App Theme",
    displayModeLabel = "Display Mode",
    colorThemeLabel = "Color Theme",
    dataSummaryTitle = "Data Summary",
    totalTransactionsLabel = "Total Transactions",
    totalIncomeCountLabel = "Total Income Count",
    dateRangeLabel = "Date Range",
    noDataText = "No data",
    csvBackupTitle = "CSV Backup & Import",
    csvBackupDescription = "Export all transactions in the original CSV format or import from a CSV file.",
    exportCsvButton = "Export CSV",
    importCsvButton = "Import CSV",
    deleteAllDataButton = "Delete All Data",
    appVersionTitle = "beHisabi (Version 1.0.0)",
    appVersionDescription = "Offline-first app with Gmail cloud sync. Every amount is stored in exact Long paisa and every date as epochDay for 100% accuracy.",
    csvImportMethodTitle = "CSV Import Method",
    csvImportMethodMessage = "Do you want to append new transactions to existing data, or replace all existing data from the new file?",
    appendButton = "Append",
    replaceButton = "Replace",
    replaceConfirmTitle = "Replace All Existing Data?",
    replaceConfirmMessage = "All current transactions will be removed and replaced with transactions from the selected CSV file.",
    deleteAllConfirmTitle = "Delete All Existing Data?",
    deleteAllConfirmMessage = "All existing transactions on this device will be permanently deleted. If you synced manually to Gmail earlier, you can restore them anytime from Settings.",
    restoringStatus = "Restoring from Gmail...",
    restoreFromGmailButton = "Restore Data",
    noBackupYetHint = "Tap 'Sync Now' to save a manual restore point",
    restoreConfirmTitle = "Restore Data from Gmail?",
    restoreConfirmButton = "Yes, Restore",
    cdAppLogo = "beHisabi logo",
    balancePrefix = "Balance",
    selectMonthTitle = "Select Month",
    previousYearCd = "Previous year",
    nextYearCd = "Next year",
    okButton = "OK",
    typedDeletePrompt = "Type DELETE in uppercase below to confirm:",
    deleteTransactionTitle = "Delete Transaction?",
    categoryNameRequiredError = "Please enter a category name",
    categoryAlreadyExistsError = "A category with this name already exists",
    categoryAddFailedError = "Could not add category",
    categoryNotFoundError = "Category not found",
    categoryTypeLockedError = "Cannot change type (Income/Expense) while transactions exist",
    categoryUpdatedMessage = "Category updated",
    categoryUpdateFailedError = "Could not update category",
    categoryDeleteFailedError = "Could not delete category",
    invalidCategoryError = "Please select a valid category",
    transactionUpdatedMessage = "Transaction updated",
    transactionSavedMessage = "New transaction saved",
    transactionDeletedMessage = "Transaction deleted",
    fileOpenError = "Could not open file",
    csvNoValidTransactionsError = "No valid transactions found in CSV file",
    fileSaveError = "Could not save file",
    genericErrorWord = "Error",
    languageChangedMessage = "Language changed to English",
    cloudSyncFailedError = "Cloud sync failed",
    syncProblemError = "Problem while syncing",
    googleConfigMissingError = "Google Sign-In configuration not found",
    unexpectedCredentialError = "Unexpected credential type",
    googleSignInFailedError = "Google Sign-In failed",
    allDataDeletedMessage = "All existing data deleted"
)

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.BENGALI -> BengaliAppStrings
    AppLanguage.ENGLISH -> EnglishAppStrings
}

val LocalAppStrings = staticCompositionLocalOf { BengaliAppStrings }

@Composable
fun appStrings(): AppStrings = LocalAppStrings.current
