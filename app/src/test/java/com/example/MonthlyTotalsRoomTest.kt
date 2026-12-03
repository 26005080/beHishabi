package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BeHisabiDatabase
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.data.pdf.ReportPdfGenerator
import com.example.data.remote.CloudTransaction
import com.example.data.repository.TransactionRepository
import com.example.domain.model.TransactionType
import com.example.domain.util.AppDate
import com.example.domain.util.AppYearMonth
import com.example.domain.util.DateUtils
import com.example.ui.components.AmountCalculatorEngine
import com.example.ui.groupDayTransactionsByCategory
import com.example.ui.groupTransactionsByCategory
import com.example.ui.groupTransactionsByDate
import com.example.ui.i18n.BengaliAppStrings
import com.example.ui.i18n.EnglishAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ThemePreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.util.ReflectionHelpers
import java.io.OutputStream

@Implements(PdfDocument::class)
class ShadowPdfDocumentForTest {
    private val pages = mutableListOf<PdfDocument.PageInfo>()
    private var openPage: PdfDocument.Page? = null
    private var closed = false

    @Implementation
    fun __constructor__() {
        closed = false
    }

    @Implementation
    fun startPage(pageInfo: PdfDocument.PageInfo): PdfDocument.Page {
        check(!closed) { "document is closed!" }
        check(openPage == null) { "current page not finished!" }
        val bitmap = Bitmap.createBitmap(pageInfo.pageWidth, pageInfo.pageHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val page = ReflectionHelpers.callConstructor(
            PdfDocument.Page::class.java,
            ReflectionHelpers.ClassParameter.from(Canvas::class.java, canvas),
            ReflectionHelpers.ClassParameter.from(PdfDocument.PageInfo::class.java, pageInfo)
        )
        openPage = page
        return page
    }

    @Implementation
    fun finishPage(page: PdfDocument.Page) {
        check(!closed) { "document is closed!" }
        check(openPage === page) { "page mismatch!" }
        pages.add(page.info)
        openPage = null
    }

    @Implementation
    fun writeTo(out: OutputStream) {
        check(!closed) { "document is closed!" }
        check(openPage == null) { "current page not finished!" }
        out.write("%PDF-1.4\n% pages=${pages.size}\n%%EOF\n".toByteArray())
    }

    @Implementation
    fun close() {
        closed = true
    }

    @Implementation
    fun getPages(): List<PdfDocument.PageInfo> = pages.toList()
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], shadows = [ShadowPdfDocumentForTest::class])
class MonthlyTotalsRoomTest {

    private lateinit var database: BeHisabiDatabase
    private lateinit var dao: TransactionDao

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, BeHisabiDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.transactionDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `fresh launch has zero demo transactions and 24 default categories`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TransactionRepository(database, dao)

        val imported = repo.ensureSeedDataImported(context)
        assertFalse(imported)
        assertEquals(0, dao.countAll())
        assertEquals(24, database.categoryDao().countAll())
    }

    @Test
    fun `monthly weekly and custom date range queries use exact epochDay boundaries`() = runTest {
        val jan31 = AppDate(2026, 1, 31).epochDay // Saturday
        val feb1 = AppDate(2026, 2, 1).epochDay
        val feb6 = AppDate(2026, 2, 6).epochDay // Friday (end of Sat..Fri week starting Jan 31)
        val feb28 = AppDate(2026, 2, 28).epochDay
        val mar1 = AppDate(2026, 3, 1).epochDay

        dao.insertAll(
            listOf(
                TransactionEntity(
                    dateEpochDay = jan31,
                    type = TransactionType.EXPENSE,
                    category = "দৈনিক বাজার",
                    description = "Jan last day",
                    amountPaisa = 10_000L
                ),
                TransactionEntity(
                    dateEpochDay = feb1,
                    type = TransactionType.INCOME,
                    category = "Salary",
                    description = "Feb salary",
                    amountPaisa = 3_000_000L
                ),
                TransactionEntity(
                    dateEpochDay = feb6,
                    type = TransactionType.EXPENSE,
                    category = "যাতায়াত",
                    description = "Week end ride",
                    amountPaisa = 25_000L
                ),
                TransactionEntity(
                    dateEpochDay = feb28,
                    type = TransactionType.EXPENSE,
                    category = "বাসা ভাড়া",
                    description = "Feb rent",
                    amountPaisa = 1_050_050L
                ),
                TransactionEntity(
                    dateEpochDay = mar1,
                    type = TransactionType.EXPENSE,
                    category = "যাতায়াত",
                    description = "Mar first day",
                    amountPaisa = 5_000L
                )
            )
        )

        val febMonth = AppYearMonth(2026, 2)
        val febTotals = dao.getTotalsInRangeOnce(febMonth.startEpochDay, febMonth.endEpochDay)
        assertEquals(3_000_000L, febTotals.incomePaisa)
        assertEquals(1_075_050L, febTotals.expensePaisa)
        assertEquals(1_924_950L, febTotals.netPaisa)

        // Verify Sat..Fri week boundaries & weekly totals
        assertEquals(jan31, DateUtils.weekStartEpochDay(feb1))
        assertEquals(feb6, DateUtils.weekEndEpochDay(feb1))
        val weekTotals = dao.getTotalsInRangeOnce(
            DateUtils.weekStartEpochDay(feb1),
            DateUtils.weekEndEpochDay(feb1)
        )
        assertEquals(3_000_000L, weekTotals.incomePaisa)
        assertEquals(35_000L, weekTotals.expensePaisa)

        // Verify DataSummary includes both totalCount and incomeCount
        val summary = dao.getDataSummary().first()
        assertEquals(5, summary.totalCount)
        assertEquals(1, summary.incomeCount)
        assertEquals(3_000_000L, summary.totalIncomePaisa)
    }

    @Test
    fun `running balance accumulates chronologically and descriptions suggest partial matches`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TransactionRepository(database, dao)
        repo.ensureSeedDataImported(context)

        val day1 = AppDate(2026, 12, 1).epochDay
        val day2 = AppDate(2026, 12, 2).epochDay
        repo.insert(
            TransactionEntity(
                dateEpochDay = day1,
                type = TransactionType.INCOME,
                category = "Salary",
                description = "মাসিক বেতন ডিসেম্বর",
                amountPaisa = 5_000_000L,
                updatedAt = 1000L
            )
        )
        repo.insert(
            TransactionEntity(
                dateEpochDay = day2,
                type = TransactionType.EXPENSE,
                category = "দৈনিক বাজার",
                description = "সকালের সবজি বাজার",
                amountPaisa = 45_000L,
                updatedAt = 2000L
            )
        )
        repo.insert(
            TransactionEntity(
                dateEpochDay = day2,
                type = TransactionType.EXPENSE,
                category = "দৈনিক বাজার",
                description = "মাছ ও মাংস বাজার",
                amountPaisa = 120_000L,
                updatedAt = 3000L
            )
        )

        val withBalanceDesc = repo.allTransactionsWithRunningBalanceDesc.first()
        assertEquals(3, withBalanceDesc.size)
        // Running net = 50000 - 450 - 1200 = 48350 BDT -> 4835000 paisa
        assertEquals(4_835_000L, withBalanceDesc.first().runningBalancePaisa)

        val expenseSuggestions = repo.getSuggestedDescriptions(TransactionType.EXPENSE).first()
        val matched = expenseSuggestions.filter { it.contains("বাজার", ignoreCase = true) }
        assertEquals(listOf("মাছ ও মাংস বাজার", "সকালের সবজি বাজার"), matched)
    }

    @Test
    fun `amount calculator engine evaluates exact BigDecimal expressions`() {
        assertEquals("650.50", AmountCalculatorEngine.evaluateToAmountText("500+150.50"))
        assertEquals("450", AmountCalculatorEngine.evaluateToAmountText("150×3"))
        assertEquals("250.25", AmountCalculatorEngine.evaluateToAmountText("1001÷4"))
        assertEquals("300", AmountCalculatorEngine.evaluateToAmountText("৫০০-২০০"))
        assertNull(AmountCalculatorEngine.evaluateExpression("10÷0"))
        assertNull(AmountCalculatorEngine.evaluateToAmountText("100-100"))
    }

    @Test
    fun `a4 pdf generator creates valid multi-page pdf file`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TransactionRepository(database, dao)
        repo.ensureSeedDataImported(context)

        val dec1 = AppDate(2026, 12, 1).epochDay
        val dec2 = AppDate(2026, 12, 2).epochDay
        val dec5 = AppDate(2026, 12, 5).epochDay
        val txs = listOf(
            TransactionEntity(
                id = 1L,
                dateEpochDay = dec5,
                type = TransactionType.INCOME,
                category = "Salary",
                description = "Dec 5 income",
                amountPaisa = 1_000_000L
            ),
            TransactionEntity(
                id = 2L,
                dateEpochDay = dec1,
                type = TransactionType.INCOME,
                category = "Bonus",
                description = "Dec 1 income",
                amountPaisa = 2_500_000L
            ),
            TransactionEntity(
                id = 3L,
                dateEpochDay = dec2,
                type = TransactionType.INCOME,
                category = "Bill",
                description = "Dec 2 income",
                amountPaisa = 300_000L
            )
        ) + (4..38).map { idx ->
            TransactionEntity(
                id = idx.toLong(),
                dateEpochDay = dec1 + (idx % 10),
                type = TransactionType.EXPENSE,
                category = "দৈনিক বাজার",
                description = "আইটেম #$idx",
                amountPaisa = idx * 10_000L
            )
        }
        dao.insertAll(txs)
        val dayStart = AppDate(2026, 12, 1).epochDay
        val dayEnd = AppDate(2026, 12, 31).epochDay
        val totals = dao.getTotalsInRangeOnce(dayStart, dayEnd)
        val cats = dao.getCategoryTotalsInRange(dayStart, dayEnd).first()

        // Date-wise summary bars must be separate and sorted highest to lowest amount
        val incDateBars = ReportPdfGenerator.buildDateSummaryBars(txs, TransactionType.INCOME)
        assertEquals(listOf(dec1, dec5, dec2), incDateBars.map { it.dateEpochDay })
        assertTrue(incDateBars.zipWithNext().all { (a, b) -> a.totalPaisa >= b.totalPaisa })

        val expDateBars = ReportPdfGenerator.buildDateSummaryBars(txs, TransactionType.EXPENSE)
        assertTrue(expDateBars.size > 1)
        assertTrue(expDateBars.zipWithNext().all { (a, b) -> a.totalPaisa >= b.totalPaisa })

        // Income and Expense tables must be separate and strictly chronological by date
        val incChrono = ReportPdfGenerator.sortTransactionsChronologically(txs, TransactionType.INCOME)
        assertEquals(listOf(dec1, dec2, dec5), incChrono.map { it.dateEpochDay })

        val expChrono = ReportPdfGenerator.sortTransactionsChronologically(txs, TransactionType.EXPENSE)
        assertEquals(35, expChrono.size)
        assertTrue(expChrono.zipWithNext().all { (a, b) -> a.dateEpochDay <= b.dateEpochDay })

        val generated = ReportPdfGenerator.generate(
            context = context,
            periodTitle = "ডিসেম্বর 2026",
            totals = totals,
            categoryTotals = cats,
            transactions = txs,
            strings = BengaliAppStrings,
            suggestedFileName = "test_a4_report.pdf"
        )
        assertTrue(generated.file.exists())
        assertTrue(generated.pageCount >= 1)
        val header = generated.file.inputStream().use { stream ->
            val buf = ByteArray(5)
            stream.read(buf)
            String(buf)
        }
        assertEquals("%PDF-", header)
        generated.file.delete()
    }

    @Test
    fun `reconcileRemoteTransactions applies remote updates without duplication`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TransactionRepository(database, dao)
        repo.ensureSeedDataImported(context)

        val tx = TransactionEntity(
            dateEpochDay = AppDate(2026, 12, 1).epochDay,
            type = TransactionType.EXPENSE,
            category = "দৈনিক বাজার",
            description = "সবজি বাজার",
            amountPaisa = 50_000L,
            updatedAt = 10_000L
        )
        repo.insert(tx)

        val local = repo.getAllIncludingDeletedSnapshot().first()
        val remoteMatch = CloudTransaction(
            id = local.syncId,
            userId = "uid_test",
            dateEpochDay = local.dateEpochDay,
            type = local.type.name,
            category = local.category,
            description = local.description,
            amountPaisa = local.amountPaisa,
            account = local.account,
            clientCreatedAt = local.createdAt,
            clientUpdatedAt = local.updatedAt,
            deleted = false
        )
        val plan1 = repo.reconcileRemoteTransactions(listOf(remoteMatch))
        assertEquals(0, plan1.transactionsToPush.size)
        assertEquals(0, plan1.appliedFromRemoteCount)
        assertEquals(1, dao.countAll())

        val newerRemote = remoteMatch.copy(
            description = "আপডেটেড বিবরণ",
            clientUpdatedAt = local.updatedAt + 50_000L
        )
        val plan2 = repo.reconcileRemoteTransactions(listOf(newerRemote))
        assertEquals(1, plan2.appliedFromRemoteCount)
        assertEquals(1, dao.countAll())
        assertEquals("আপডেটেড বিবরণ", dao.getBySyncId(local.syncId)?.description)
    }

    @Test
    fun `category add edit rename and delete preserve transaction totals`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TransactionRepository(database, dao)
        repo.ensureSeedDataImported(context)

        val categoryDao = database.categoryDao()
        assertEquals(24, categoryDao.countAll())

        val added = repo.addCategory("ফ্রিল্যান্সিং", TransactionType.INCOME).getOrThrow()
        assertEquals(25, categoryDao.countAll())
        assertTrue(repo.isCategoryValid("ফ্রিল্যান্সিং", TransactionType.INCOME))

        repo.insert(
            TransactionEntity(
                dateEpochDay = AppDate(2026, 12, 1).epochDay,
                type = TransactionType.INCOME,
                category = "ফ্রিল্যান্সিং",
                description = "প্রজেক্ট পেমেন্ট",
                amountPaisa = 500_000L
            )
        )

        repo.updateCategory(added.id, "আউটসোর্সিং", TransactionType.INCOME).getOrThrow()
        assertFalse(repo.isCategoryValid("ফ্রিল্যান্সিং", TransactionType.INCOME))
        assertTrue(repo.isCategoryValid("আউটসোর্সিং", TransactionType.INCOME))
        assertEquals(1, dao.countByTypeAndCategory(TransactionType.INCOME, "আউটসোর্সিং"))

        val affected = repo.deleteCategory(added.id).getOrThrow()
        assertEquals(1, affected)
        assertEquals(24, categoryDao.countAll())
        assertEquals(1, dao.countAll())
    }

    @Test
    fun `theme preferences persist selected mode and color theme`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ThemePreferences(context)
        prefs.setThemeMode(AppThemeMode.DARK)
        prefs.setColorTheme(AppColorTheme.INDIGO)
        prefs.setLanguage(AppLanguage.ENGLISH)

        val reloaded = ThemePreferences(context).settings.value
        assertEquals(AppThemeMode.DARK, reloaded.mode)
        assertEquals(AppColorTheme.INDIGO, reloaded.colorTheme)
        assertEquals(AppLanguage.ENGLISH, reloaded.language)

        val bn = stringsFor(AppLanguage.BENGALI)
        val en = stringsFor(AppLanguage.ENGLISH)
        assertEquals("হোম", bn.navHome)
        assertEquals("Home", en.navHome)
        assertNotNull(EnglishAppStrings.pdfA4ButtonLabel)
        assertEquals("ফেব্রুয়ারি 2026", AppYearMonth(2026, 2).label(isEnglish = false))
        assertEquals("February 2026", AppYearMonth(2026, 2).label(isEnglish = true))
    }

    @Test
    fun `deleteAllExistingData wipes all transactions permanently and restore brings backup back`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TransactionRepository(database, dao)
        repo.ensureSeedDataImported(context)

        repo.insert(
            TransactionEntity(
                dateEpochDay = AppDate(2026, 12, 1).epochDay,
                type = TransactionType.INCOME,
                category = "Salary",
                description = "Salary",
                amountPaisa = 2_000_000L
            )
        )
        repo.insert(
            TransactionEntity(
                dateEpochDay = AppDate(2026, 12, 2).epochDay,
                type = TransactionType.EXPENSE,
                category = "দৈনিক বাজার",
                description = "Groceries",
                amountPaisa = 50_000L
            )
        )
        assertEquals(2, dao.countAll())

        val snapshotBeforeDelete = repo.getAllActiveSnapshotAsc()
        val categoriesSnapshot = repo.getAllCategoriesSnapshot()
        assertEquals(2, snapshotBeforeDelete.size)

        val wipeTime = repo.deleteAllExistingData(context)
        assertTrue(wipeTime > 0L)
        assertEquals(0, dao.countAll())
        assertEquals(0, dao.countAllIncludingDeleted())

        assertFalse(repo.ensureSeedDataImported(context))
        assertEquals(0, dao.countAll())

        val oldRemote = CloudTransaction(
            id = snapshotBeforeDelete.first().syncId,
            userId = "uid_test",
            dateEpochDay = snapshotBeforeDelete.first().dateEpochDay,
            type = snapshotBeforeDelete.first().type.name,
            category = snapshotBeforeDelete.first().category,
            description = snapshotBeforeDelete.first().description,
            amountPaisa = snapshotBeforeDelete.first().amountPaisa,
            account = "Cash",
            clientCreatedAt = snapshotBeforeDelete.first().createdAt,
            clientUpdatedAt = wipeTime - 10_000L,
            deleted = false
        )
        val planWhileWiped = repo.reconcileRemoteTransactions(
            remoteTransactions = listOf(oldRemote),
            minRemoteUpdatedAtMillis = repo.getLocalWipeTimestampMillis(context)
        )
        assertEquals(0, planWhileWiped.appliedFromRemoteCount)
        assertEquals(0, dao.countAll())

        val restored = repo.replaceAllWithRestoredData(context, snapshotBeforeDelete, categoriesSnapshot)
        assertEquals(2, restored)
        assertEquals(2, dao.countAll())
        assertEquals(0L, repo.getLocalWipeTimestampMillis(context))
    }

    @Test
    fun `daily history and report grouping aggregates income expense net per date accurately`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TransactionRepository(database, dao)
        repo.ensureSeedDataImported(context)

        val day1 = AppDate(2026, 12, 1).epochDay
        val day2 = AppDate(2026, 12, 2).epochDay
        repo.insert(
            TransactionEntity(
                dateEpochDay = day1,
                type = TransactionType.INCOME,
                category = "Salary",
                description = "Salary",
                amountPaisa = 1_000_000L
            )
        )
        repo.insert(
            TransactionEntity(
                dateEpochDay = day1,
                type = TransactionType.EXPENSE,
                category = "দৈনিক বাজার",
                description = "Vegetables",
                amountPaisa = 25_050L
            )
        )
        repo.insert(
            TransactionEntity(
                dateEpochDay = day2,
                type = TransactionType.EXPENSE,
                category = "যাতায়াত",
                description = "Bus",
                amountPaisa = 10_000L
            )
        )

        val history = repo.allTransactionsWithRunningBalanceDesc.first()
        val groups = groupTransactionsByDate(history)
        assertEquals(2, groups.size)

        // Newest date first (day2)
        assertEquals(day2, groups[0].dateEpochDay)
        assertEquals(0L, groups[0].incomePaisa)
        assertEquals(10_000L, groups[0].expensePaisa)
        assertEquals(-10_000L, groups[0].netPaisa)
        assertEquals(1, groups[0].txCount)

        // Older date (day1)
        assertEquals(day1, groups[1].dateEpochDay)
        assertEquals(1_000_000L, groups[1].incomePaisa)
        assertEquals(25_050L, groups[1].expensePaisa)
        assertEquals(974_950L, groups[1].netPaisa)
        assertEquals(2, groups[1].txCount)

        // Range flow used for Report Summary date expansion
        val rangeTxs = repo.getTransactionsInRange(day1, day2).first()
        assertEquals(3, rangeTxs.size)
        assertEquals(2, rangeTxs.groupBy { it.dateEpochDay }[day1]?.size)
    }

    @Test
    fun `category grouping for history and daily report groups exact Long paisa sorted income then expense`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = TransactionRepository(database, dao)
        repo.ensureSeedDataImported(context)

        val day1 = AppDate(2026, 12, 1).epochDay
        val day2 = AppDate(2026, 12, 2).epochDay
        repo.insert(
            TransactionEntity(
                dateEpochDay = day1,
                type = TransactionType.EXPENSE,
                category = "দৈনিক বাজার",
                description = "সবজি",
                amountPaisa = 20_000L
            )
        )
        repo.insert(
            TransactionEntity(
                dateEpochDay = day1,
                type = TransactionType.EXPENSE,
                category = "দৈনিক বাজার",
                description = "মাছ",
                amountPaisa = 85_050L
            )
        )
        repo.insert(
            TransactionEntity(
                dateEpochDay = day1,
                type = TransactionType.INCOME,
                category = "Salary",
                description = "বেতন",
                amountPaisa = 2_000_000L
            )
        )
        repo.insert(
            TransactionEntity(
                dateEpochDay = day2,
                type = TransactionType.EXPENSE,
                category = "যাতায়াত",
                description = "রাইড",
                amountPaisa = 15_000L
            )
        )

        val history = repo.allTransactionsWithRunningBalanceDesc.first()
        val catGroups = groupTransactionsByCategory(history)
        assertEquals(3, catGroups.size)

        // Income first, then Expense sorted descending by totalPaisa
        assertEquals(TransactionType.INCOME, catGroups[0].type)
        assertEquals("Salary", catGroups[0].category)
        assertEquals(2_000_000L, catGroups[0].totalPaisa)
        assertEquals(1, catGroups[0].txCount)

        assertEquals(TransactionType.EXPENSE, catGroups[1].type)
        assertEquals("দৈনিক বাজার", catGroups[1].category)
        assertEquals(105_050L, catGroups[1].totalPaisa)
        assertEquals(2, catGroups[1].txCount)

        assertEquals(TransactionType.EXPENSE, catGroups[2].type)
        assertEquals("যাতায়াত", catGroups[2].category)
        assertEquals(15_000L, catGroups[2].totalPaisa)
        assertEquals(1, catGroups[2].txCount)

        // Daily report category grouping inside day1
        val day1Txs = repo.getTransactionsInRange(day1, day1).first()
        val day1Cats = groupDayTransactionsByCategory(day1Txs)
        assertEquals(2, day1Cats.size)
        assertEquals("Salary", day1Cats[0].category)
        assertEquals(2_000_000L, day1Cats[0].totalPaisa)
        assertEquals("দৈনিক বাজার", day1Cats[1].category)
        assertEquals(105_050L, day1Cats[1].totalPaisa)
        assertEquals(2, day1Cats[1].transactions.size)
    }
}
