package com.example.domain.util

import java.util.Calendar

/**
 * Pure Kotlin proleptic Gregorian calendar date & YearMonth utilities.
 * Matches java.time.LocalDate.toEpochDay() identically while supporting minSdk 24 without desugaring.
 */
data class AppDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<AppDate> {

    init {
        require(month in 1..12) { "Invalid month: $month" }
        val maxDay = DateUtils.daysInMonth(year, month)
        require(day in 1..maxDay) { "Invalid day $day for $year-$month" }
    }

    val epochDay: Long
        get() = DateUtils.toEpochDay(year, month, day)

    val yearMonth: AppYearMonth
        get() = AppYearMonth(year, month)

    fun formatDisplay(): String = DateUtils.formatDisplay(year, month, day)

    override fun compareTo(other: AppDate): Int = epochDay.compareTo(other.epochDay)

    companion object {
        fun fromEpochDay(epochDay: Long): AppDate = DateUtils.fromEpochDay(epochDay)
    }
}

data class AppYearMonth(
    val year: Int,
    val month: Int
) : Comparable<AppYearMonth> {

    init {
        require(month in 1..12) { "Invalid month: $month" }
    }

    val startEpochDay: Long
        get() = DateUtils.toEpochDay(year, month, 1)

    val endEpochDay: Long
        get() = DateUtils.toEpochDay(year, month, DateUtils.daysInMonth(year, month))

    fun next(): AppYearMonth =
        if (month == 12) AppYearMonth(year + 1, 1) else AppYearMonth(year, month + 1)

    fun previous(): AppYearMonth =
        if (month == 1) AppYearMonth(year - 1, 12) else AppYearMonth(year, month - 1)

    fun bengaliLabel(): String = "${DateUtils.bengaliMonthName(month)} $year"

    fun label(isEnglish: Boolean): String = "${DateUtils.monthName(month, isEnglish)} $year"

    fun shortLabel(): String = "${month.toString().padStart(2, '0')}-$year"

    override fun compareTo(other: AppYearMonth): Int =
        if (year != other.year) year.compareTo(other.year) else month.compareTo(other.month)
}

object DateUtils {

    private const val MILLIS_PER_DAY = 86_400_000L

    private val bengaliMonths = arrayOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর"
    )

    private val englishMonths = arrayOf(
        "January",
        "February",
        "March",
        "April",
        "May",
        "June",
        "July",
        "August",
        "September",
        "October",
        "November",
        "December"
    )

    fun bengaliMonthName(month: Int): String = bengaliMonths[(month - 1).coerceIn(0, 11)]

    fun monthName(month: Int, isEnglish: Boolean): String =
        if (isEnglish) englishMonths[(month - 1).coerceIn(0, 11)] else bengaliMonthName(month)

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> throw IllegalArgumentException("Invalid month: $month")
    }

    /**
     * Howard Hinnant's civil-to-days algorithm (epoch = 1970-01-01).
     * Exact match with java.time.LocalDate.toEpochDay().
     */
    fun toEpochDay(year: Int, month: Int, day: Int): Long {
        var y = year.toLong()
        val m = month.toLong()
        val d = day.toLong()
        if (m <= 2L) y -= 1L
        val era = if (y >= 0L) y / 400L else (y - 399L) / 400L
        val yoe = y - era * 400L
        val doy = (153L * (m + if (m > 2L) -3L else 9L) + 2L) / 5L + d - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    /**
     * Howard Hinnant's days-to-civil algorithm (epoch = 1970-01-01).
     */
    fun fromEpochDay(epochDay: Long): AppDate {
        val z = epochDay + 719468L
        val era = if (z >= 0L) z / 146097L else (z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        var y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = mp + if (mp < 10L) 3L else -9L
        if (m <= 2L) y += 1L
        return AppDate(y.toInt(), m.toInt(), d.toInt())
    }

    fun formatDisplay(year: Int, month: Int, day: Int): String {
        val dd = day.toString().padStart(2, '0')
        val mm = month.toString().padStart(2, '0')
        val yyyy = year.toString().padStart(4, '0')
        return "$dd-$mm-$yyyy"
    }

    fun formatDisplay(epochDay: Long): String = fromEpochDay(epochDay).formatDisplay()

    /**
     * Parses both DD-MM-YYYY and DD/MM/YYYY formats into AppDate.
     */
    fun parseDate(raw: String): AppDate? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val sep = when {
            '-' in trimmed -> '-'
            '/' in trimmed -> '/'
            else -> return null
        }
        val parts = trimmed.split(sep)
        if (parts.size != 3) return null
        val day = parts[0].trim().toIntOrNull() ?: return null
        val month = parts[1].trim().toIntOrNull() ?: return null
        val year = parts[2].trim().toIntOrNull() ?: return null
        if (year !in 1900..2100 || month !in 1..12) return null
        val maxDay = daysInMonth(year, month)
        if (day !in 1..maxDay) return null
        return AppDate(year, month, day)
    }

    private val bengaliWeekdays = arrayOf(
        "রবিবার",
        "সোমবার",
        "মঙ্গলবার",
        "বুধবার",
        "বৃহস্পতিবার",
        "শুক্রবার",
        "শনিবার"
    )

    private val englishWeekdays = arrayOf(
        "Sunday",
        "Monday",
        "Tuesday",
        "Wednesday",
        "Thursday",
        "Friday",
        "Saturday"
    )

    fun dayOfWeekName(epochDay: Long, isEnglish: Boolean): String {
        val index = Math.floorMod(epochDay + 4L, 7L).toInt()
        return if (isEnglish) englishWeekdays[index] else bengaliWeekdays[index]
    }

    fun formatDisplayWithDay(epochDay: Long, isEnglish: Boolean): String =
        "${dayOfWeekName(epochDay, isEnglish)}, ${formatDisplay(epochDay)}"

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return toEpochDay(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentYearMonth(): AppYearMonth {
        val today = fromEpochDay(todayEpochDay())
        return today.yearMonth
    }

    fun millisUntilNextMidnight(): Long {
        val now = Calendar.getInstance()
        val nextMidnight = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 500)
        }
        return (nextMidnight.timeInMillis - now.timeInMillis).coerceAtLeast(1_000L)
    }

    fun weekStartEpochDay(epochDay: Long): Long {
        // 1970-01-01 was Thursday (dayIndex=4 where 0=Sun..6=Sat). Map Saturday=0..Friday=6.
        val dayOfWeekSun0 = Math.floorMod(epochDay + 4L, 7L)
        val offsetFromSaturday = (dayOfWeekSun0 + 1L) % 7L
        return epochDay - offsetFromSaturday
    }

    fun weekEndEpochDay(epochDay: Long): Long = weekStartEpochDay(epochDay) + 6L

    fun epochDayToUtcMillis(epochDay: Long): Long = epochDay * MILLIS_PER_DAY

    fun utcMillisToEpochDay(utcMillis: Long): Long = Math.floorDiv(utcMillis, MILLIS_PER_DAY)
}
