package com.example.domain.util

import kotlin.math.abs

/**
 * Exact integer (paisa) money utilities.
 * 1 BDT = 100 paisa. Never uses Float or Double.
 */
object MoneyUtils {

    private const val CURRENCY_SYMBOL = "৳"

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '০'..'৯' -> sb.append(('0'.code + (ch.code - '০'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Parses a decimal BDT string (e.g. "150.50", "30,990.00", "2299.5") into signed paisa (Long).
     * Returns null if malformed or negative when allowNegative is false.
     */
    fun parseBdtToPaisa(raw: String, allowNegative: Boolean = false): Long? {
        val cleaned = normalizeDigits(raw)
            .replace(",", "")
            .replace(CURRENCY_SYMBOL, "")
            .trim()
        if (cleaned.isEmpty()) return null

        val isNegative = cleaned.startsWith("-")
        if (isNegative && !allowNegative) return null

        val unsigned = when {
            cleaned.startsWith("-") || cleaned.startsWith("+") -> cleaned.substring(1).trim()
            else -> cleaned
        }
        if (unsigned.isEmpty()) return null

        val dotIndex = unsigned.indexOf('.')
        val wholePartStr: String
        val fracPartStr: String
        if (dotIndex == -1) {
            wholePartStr = unsigned
            fracPartStr = ""
        } else {
            if (unsigned.indexOf('.', dotIndex + 1) != -1) return null
            wholePartStr = unsigned.substring(0, dotIndex)
            fracPartStr = unsigned.substring(dotIndex + 1)
        }

        if (wholePartStr.isEmpty() && fracPartStr.isEmpty()) return null
        if (wholePartStr.any { !it.isDigit() } || fracPartStr.any { !it.isDigit() }) return null
        if (fracPartStr.length > 2) return null

        val whole = if (wholePartStr.isEmpty()) 0L else wholePartStr.toLongOrNull() ?: return null
        val frac = when (fracPartStr.length) {
            0 -> 0L
            1 -> (fracPartStr[0] - '0') * 10L
            2 -> ((fracPartStr[0] - '0') * 10L) + (fracPartStr[1] - '0')
            else -> return null
        }

        val totalPaisa = try {
            val mul = Math.multiplyExact(whole, 100L)
            Math.addExact(mul, frac)
        } catch (_: ArithmeticException) {
            return null
        }

        return if (isNegative) -totalPaisa else totalPaisa
    }

    /**
     * Formats paisa to BDT string with ৳ symbol and grouping commas, e.g. ৳596,893.00 or -৳2,436.50.
     */
    fun formatBdt(
        amountPaisa: Long,
        showPlusSign: Boolean = false,
        withSymbol: Boolean = true
    ): String {
        val isNegative = amountPaisa < 0L
        val absPaisa = if (amountPaisa == Long.MIN_VALUE) Long.MAX_VALUE else abs(amountPaisa)
        val whole = absPaisa / 100L
        val paisa = absPaisa % 100L

        val wholeFormatted = formatWithCommas(whole)
        val paisaFormatted = if (paisa < 10L) "0$paisa" else "$paisa"
        val numberStr = "$wholeFormatted.$paisaFormatted"
        val symbol = if (withSymbol) CURRENCY_SYMBOL else ""

        return when {
            isNegative -> "-$symbol$numberStr"
            showPlusSign && amountPaisa > 0L -> "+$symbol$numberStr"
            else -> "$symbol$numberStr"
        }
    }

    /**
     * Plain decimal formatting without commas or currency symbol, e.g. "150.50", for CSV export & inputs.
     */
    fun formatPlainDecimal(amountPaisa: Long): String {
        val isNegative = amountPaisa < 0L
        val absPaisa = abs(amountPaisa)
        val whole = absPaisa / 100L
        val paisa = absPaisa % 100L
        val paisaFormatted = if (paisa < 10L) "0$paisa" else "$paisa"
        return if (isNegative) "-$whole.$paisaFormatted" else "$whole.$paisaFormatted"
    }

    private fun formatWithCommas(value: Long): String {
        val raw = value.toString()
        if (raw.length <= 3) return raw
        val sb = StringBuilder(raw.length + raw.length / 3)
        var count = 0
        for (i in raw.length - 1 downTo 0) {
            sb.append(raw[i])
            count++
            if (count == 3 && i > 0) {
                sb.append(',')
                count = 0
            }
        }
        return sb.reverse().toString()
    }

    /**
     * Computes percentage rounded to 1 decimal place (e.g. "28.4%") using pure Long arithmetic.
     */
    fun formatPercentFromPaisa(partPaisa: Long, totalPaisa: Long): String {
        if (totalPaisa <= 0L || partPaisa <= 0L) return "0.0%"
        val tenths = ((partPaisa * 1000L) + (totalPaisa / 2L)) / totalPaisa
        val clamped = tenths.coerceIn(0L, 1000L)
        val whole = clamped / 10L
        val frac = clamped % 10L
        return "$whole.$frac%"
    }

    /**
     * Computes arc sweep in millidegrees (0..360000) using Long integer math.
     */
    fun calcSweepMillidegrees(partPaisa: Long, totalPaisa: Long): Long {
        if (totalPaisa <= 0L || partPaisa <= 0L) return 0L
        return ((partPaisa * 360_000L) + (totalPaisa / 2L)) / totalPaisa
    }
}
