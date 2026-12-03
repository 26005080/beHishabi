package com.example

import com.example.domain.util.AppDate
import com.example.domain.util.AppYearMonth
import com.example.domain.util.DateUtils
import com.example.domain.util.MoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MoneyDateTest {

    @Test
    fun `paisa conversion parses exact integer amounts without floating point`() {
        assertEquals(15050L, MoneyUtils.parseBdtToPaisa("150.50"))
        assertEquals(15000L, MoneyUtils.parseBdtToPaisa("150"))
        assertEquals(229950L, MoneyUtils.parseBdtToPaisa("2299.5"))
        assertEquals(5L, MoneyUtils.parseBdtToPaisa("0.05"))
        assertEquals(3099000L, MoneyUtils.parseBdtToPaisa("30,990.00"))
        assertEquals(15050L, MoneyUtils.parseBdtToPaisa("১৫০.৫০"))
        assertNull(MoneyUtils.parseBdtToPaisa("-10.00", allowNegative = false))
        assertEquals(-1000L, MoneyUtils.parseBdtToPaisa("-10.00", allowNegative = true))
        assertNull(MoneyUtils.parseBdtToPaisa("12.345"))
        assertNull(MoneyUtils.parseBdtToPaisa("abc"))
    }

    @Test
    fun `bdt formatting includes taka symbol and exact decimals`() {
        assertEquals("৳150.50", MoneyUtils.formatBdt(15050L))
        assertEquals("৳596,893.00", MoneyUtils.formatBdt(59_689_300L))
        assertEquals("৳599,329.50", MoneyUtils.formatBdt(59_932_950L))
        assertEquals("-৳2,436.50", MoneyUtils.formatBdt(-243_650L))
        assertEquals("+৳500.00", MoneyUtils.formatBdt(50_000L, showPlusSign = true))
    }

    @Test
    fun `date parsing handles both DD-MM-YYYY and DD slash MM slash YYYY`() {
        val d1 = DateUtils.parseDate("01/08/2025")
        assertNotNull(d1)
        assertEquals(2025, d1!!.year)
        assertEquals(8, d1.month)
        assertEquals(1, d1.day)
        assertEquals("01-08-2025", d1.formatDisplay())

        val d2 = DateUtils.parseDate("30-11-2026")
        assertNotNull(d2)
        assertEquals("30-11-2026", d2!!.formatDisplay())

        assertNull(DateUtils.parseDate("29/02/2025")) // non-leap year
        assertNotNull(DateUtils.parseDate("29/02/2024")) // leap year
        assertNull(DateUtils.parseDate("32-01-2026"))
    }

    @Test
    fun `epochDay and YearMonth ranges match java time LocalDate exactly`() {
        val testDates = listOf(
            LocalDate.of(2024, 2, 29),
            LocalDate.of(2025, 8, 1),
            LocalDate.of(2025, 12, 31),
            LocalDate.of(2026, 2, 28),
            LocalDate.of(2026, 11, 30)
        )
        for (ld in testDates) {
            val appDate = AppDate(ld.year, ld.monthValue, ld.dayOfMonth)
            assertEquals(ld.toEpochDay(), appDate.epochDay)
            assertEquals(appDate, AppDate.fromEpochDay(ld.toEpochDay()))
        }

        val ymLeap = AppYearMonth(2024, 2)
        assertEquals(LocalDate.of(2024, 2, 1).toEpochDay(), ymLeap.startEpochDay)
        assertEquals(LocalDate.of(2024, 2, 29).toEpochDay(), ymLeap.endEpochDay)

        val ym2026 = YearMonth.of(2026, 11)
        val appYm2026 = AppYearMonth(2026, 11)
        assertEquals(ym2026.atDay(1).toEpochDay(), appYm2026.startEpochDay)
        assertEquals(ym2026.atEndOfMonth().toEpochDay(), appYm2026.endEpochDay)
    }

    @Test
    fun `pure Long percentage formatting and sweep angles are accurate`() {
        assertEquals("0.0%", MoneyUtils.formatPercentFromPaisa(0L, 10_000L))
        assertEquals("0.0%", MoneyUtils.formatPercentFromPaisa(5_000L, 0L))
        assertEquals("50.0%", MoneyUtils.formatPercentFromPaisa(5_000L, 10_000L))
        assertEquals("100.0%", MoneyUtils.formatPercentFromPaisa(10_000L, 10_000L))
        // 170509.00 / 599329.50 = 28.4499% -> 28.5% or 28.4%
        assertEquals("28.4%", MoneyUtils.formatPercentFromPaisa(17_050_900L, 59_932_950L))
        assertEquals(180_000L, MoneyUtils.calcSweepMillidegrees(5_000L, 10_000L))
        assertEquals(90_000L, MoneyUtils.calcSweepMillidegrees(2_500L, 10_000L))
    }

    @Test
    fun `day of week formatting matches calendar dates in Bengali and English`() {
        val dec1 = AppDate(2026, 12, 1).epochDay // Tuesday
        assertEquals("মঙ্গলবার", DateUtils.dayOfWeekName(dec1, isEnglish = false))
        assertEquals("Tuesday", DateUtils.dayOfWeekName(dec1, isEnglish = true))
        assertEquals("মঙ্গলবার, 01-12-2026", DateUtils.formatDisplayWithDay(dec1, isEnglish = false))
        assertEquals("Tuesday, 01-12-2026", DateUtils.formatDisplayWithDay(dec1, isEnglish = true))

        val aug1 = AppDate(2025, 8, 1).epochDay // Friday
        assertEquals("শুক্রবার", DateUtils.dayOfWeekName(aug1, isEnglish = false))
        assertEquals("Friday", DateUtils.dayOfWeekName(aug1, isEnglish = true))
    }
}
