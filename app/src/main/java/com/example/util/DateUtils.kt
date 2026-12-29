package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object DateUtils {
    private val isoFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
        }
    }

    private val shortDateFormat = ThreadLocal.withInitial {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault())
    }

    private val fullDateFormat = ThreadLocal.withInitial {
        SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault())
    }

    private val monthYearFormat = ThreadLocal.withInitial {
        SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    }

    private val timestampFormat = ThreadLocal.withInitial {
        SimpleDateFormat("MMM d, yyyy · HH:mm", Locale.getDefault())
    }

    fun today(): String = formatCalendar(Calendar.getInstance())

    fun yesterday(): String = plusDays(today(), -1)

    fun tomorrow(): String = plusDays(today(), 1)

    fun plusDays(isoDate: String, days: Int): String {
        val cal = parseToCalendar(isoDate)
        cal.add(Calendar.DAY_OF_YEAR, days)
        return formatCalendar(cal)
    }

    fun formatCalendar(cal: Calendar): String {
        return isoFormat.get()!!.format(cal.time)
    }

    fun parseToCalendar(isoDate: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { isoFormat.get()!!.parse(isoDate) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun isEditableJournalDate(isoDate: String, referenceToday: String = today()): Boolean {
        return isoDate == referenceToday || isoDate == plusDays(referenceToday, -1)
    }

    fun formatDueHeader(isoDate: String, referenceToday: String = today()): String {
        return when {
            isoDate < referenceToday -> "Overdue"
            isoDate == referenceToday -> "Today"
            isoDate == plusDays(referenceToday, 1) -> "Tomorrow"
            else -> shortDateFormat.get()!!.format(parseToCalendar(isoDate).time)
        }
    }

    fun formatShortDate(isoDate: String): String {
        return shortDateFormat.get()!!.format(parseToCalendar(isoDate).time)
    }

    fun formatFullDate(isoDate: String): String {
        return fullDateFormat.get()!!.format(parseToCalendar(isoDate).time)
    }

    fun formatTimestamp(epochMillis: Long): String {
        return timestampFormat.get()!!.format(Date(epochMillis))
    }

    fun epochMillisToIsoDate(epochMillis: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMillis
        return formatCalendar(cal)
    }

    /**
     * Converts UTC midnight millis from Material3 DatePicker to local YYYY-MM-DD.
     */
    fun utcPickerMillisToIsoDate(utcMillis: Long): String {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utcCal.timeInMillis = utcMillis
        val year = utcCal.get(Calendar.YEAR)
        val month = utcCal.get(Calendar.MONTH) + 1
        val day = utcCal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    /**
     * Converts YYYY-MM-DD to UTC midnight millis for Material3 DatePicker initial selection.
     */
    fun isoDateToUtcPickerMillis(isoDate: String): Long {
        val parts = isoDate.split("-")
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utcCal.clear()
        if (parts.size == 3) {
            utcCal.set(
                parts[0].toIntOrNull() ?: 2026,
                (parts[1].toIntOrNull() ?: 1) - 1,
                parts[2].toIntOrNull() ?: 1,
            )
        }
        return utcCal.timeInMillis
    }

    fun yearMonthOf(isoDate: String): Pair<Int, Int> {
        val parts = isoDate.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val month = parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)
        return year to month
    }

    fun shiftMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month - 1, 1)
        cal.add(Calendar.MONTH, deltaMonths)
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    fun formatMonthYear(year: Int, month: Int): String {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month - 1, 1)
        return monthYearFormat.get()!!.format(cal.time)
    }

    fun buildIsoDate(year: Int, month: Int, day: Int): String {
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    /**
     * Returns calendar grid cells for a given year/month starting on Monday (0 = Mon .. 6 = Sun).
     * Null entries represent leading/trailing blank cells.
     */
    fun monthGridDates(year: Int, month: Int): List<String?> {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(year, month - 1, 1)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val javaDow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2 .. Sat=7
        val leadingBlanks = (javaDow + 5) % 7
        val cells = ArrayList<String?>(leadingBlanks + daysInMonth + 7)
        repeat(leadingBlanks) { cells.add(null) }
        for (d in 1..daysInMonth) {
            cells.add(buildIsoDate(year, month, d))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    fun lastNDates(n: Int, referenceToday: String = today()): List<String> {
        return (-(n - 1)..0).map { offset -> plusDays(referenceToday, offset) }
    }

    fun dayNumberOf(isoDate: String): String {
        return isoDate.substringAfterLast("-").toIntOrNull()?.toString() ?: ""
    }

    fun daysBetween(startIso: String, endIso: String): Int {
        val start = parseToCalendar(startIso).timeInMillis
        val end = parseToCalendar(endIso).timeInMillis
        return ((end - start) / (24L * 60L * 60L * 1000L)).toInt()
    }

    fun safeCompareTimeTrigger(a: String?, b: String?): Int {
        if (a.isNullOrBlank() && b.isNullOrBlank()) return 0
        if (a.isNullOrBlank()) return 1
        if (b.isNullOrBlank()) return -1
        return a.compareTo(b)
    }

    fun absDaysDiff(a: String, b: String): Int = abs(daysBetween(a, b))
}
