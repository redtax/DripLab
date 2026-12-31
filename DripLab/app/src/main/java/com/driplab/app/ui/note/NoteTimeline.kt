package com.driplab.app.ui.note

import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.domain.model.BrewNote
import com.driplab.app.domain.model.FrenchPressNote
import com.driplab.app.domain.model.MokaPotNote
import com.driplab.app.domain.model.PortableCoffeeNote
import com.driplab.app.domain.model.VietnameseDripNote
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class TimelineEntry(
    val key: String,
    val id: Long,
    val method: BrewMethod,
    val recipeName: String,
    val brewDate: Long,
    val totalSeconds: Int,
    val rating: Int,
    val review: String,
    val notes: String,
    val photoPath: String,
    val photoPaths: String = "",
    val beanBrand: String = "",
    val beanSpecies: String = "",
    val beanRoastLevel: String = "",
    val beanProcessMethod: String = "",
    val acidity: Int? = null,
    val sweetness: Int? = null,
    val bitterness: Int? = null,
    val body: Int? = null,
    val pourOver: BrewNote? = null,
    val frenchPress: FrenchPressNote? = null,
    val vietnameseDrip: VietnameseDripNote? = null,
    val mokaPot: MokaPotNote? = null,
    val portableCoffee: PortableCoffeeNote? = null
)

sealed interface TimelineRow {
    data class YearHeader(val year: Int, val count: Int, val expanded: Boolean) : TimelineRow
    data class MonthHeader(
        val year: Int,
        val month: Int,
        val count: Int,
        val expanded: Boolean,
        val indent: Boolean
    ) : TimelineRow

    data class TenDayHeader(
        val year: Int,
        val month: Int,
        val period: Int,
        val count: Int,
        val expanded: Boolean,
        val indent: Boolean
    ) : TimelineRow

    data class NoteRow(val entry: TimelineEntry, val highlighted: Boolean) : TimelineRow
}

fun monthKey(year: Int, month: Int): String = "M:%04d-%02d".format(year, month)

fun yearKey(year: Int): String = "Y:$year"

fun tenDayKey(year: Int, month: Int, period: Int): String = "T:%04d-%02d-%d".format(year, month, period)

fun tenDayLabel(period: Int): String = when (period) {
    1 -> "上旬"
    2 -> "中旬"
    else -> "下旬"
}

private fun calendarOf(timeMillis: Long): Calendar =
    Calendar.getInstance().apply { timeInMillis = timeMillis }

private fun tenDayOf(timeMillis: Long): Int {
    val day = calendarOf(timeMillis).get(Calendar.DAY_OF_MONTH)
    return when {
        day <= 10 -> 1
        day <= 20 -> 2
        else -> 3
    }
}

fun defaultExpandedKeys(now: Long, entries: List<TimelineEntry> = emptyList()): Set<String> {
    val anchor = entries.maxByOrNull { it.brewDate }?.brewDate ?: now
    val cal = calendarOf(anchor)
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val period = tenDayOf(anchor)
    val keys = mutableSetOf(monthKey(year, month), tenDayKey(year, month, period))
    if (year < calendarOf(now).get(Calendar.YEAR)) keys.add(yearKey(year))
    return keys
}

fun allKeysForEntries(entries: List<TimelineEntry>, now: Long): Set<String> {
    val currentYear = calendarOf(now).get(Calendar.YEAR)
    val keys = mutableSetOf<String>()
    entries.forEach { entry ->
        val cal = calendarOf(entry.brewDate)
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        keys.add(monthKey(year, month))
        keys.add(tenDayKey(year, month, tenDayOf(entry.brewDate)))
        if (year < currentYear) keys.add(yearKey(year))
    }
    return keys
}

fun buildTimelineRows(
    entries: List<TimelineEntry>,
    now: Long,
    expandedKeys: Set<String>,
    highlightKey: String? = null
): List<TimelineRow> {
    val sorted = entries.sortedByDescending { it.brewDate }
    val currentYear = calendarOf(now).get(Calendar.YEAR)
    val rows = mutableListOf<TimelineRow>()
    val byYear = sorted.groupBy { calendarOf(it.brewDate).get(Calendar.YEAR) }
    byYear.keys.sortedDescending().forEach { year ->
        val yearEntries = byYear[year].orEmpty()
        val pastYear = year < currentYear
        if (pastYear) {
            val yKey = yearKey(year)
            val yExpanded = yKey in expandedKeys
            rows.add(TimelineRow.YearHeader(year, yearEntries.size, yExpanded))
            if (!yExpanded) return@forEach
        }
        val byMonth = yearEntries.groupBy { calendarOf(it.brewDate).get(Calendar.MONTH) + 1 }
        byMonth.keys.sortedDescending().forEach { month ->
            val monthEntries = byMonth[month].orEmpty()
            val mKey = monthKey(year, month)
            val mExpanded = mKey in expandedKeys
            rows.add(
                TimelineRow.MonthHeader(
                    year = year,
                    month = month,
                    count = monthEntries.size,
                    expanded = mExpanded,
                    indent = pastYear
                )
            )
            if (mExpanded) {
                val byTenDay = monthEntries.groupBy { tenDayOf(it.brewDate) }
                byTenDay.keys.sortedDescending().forEach { period ->
                    val tenDayEntries = byTenDay[period].orEmpty()
                    val tKey = tenDayKey(year, month, period)
                    val tExpanded = tKey in expandedKeys
                    rows.add(
                        TimelineRow.TenDayHeader(
                            year = year,
                            month = month,
                            period = period,
                            count = tenDayEntries.size,
                            expanded = tExpanded,
                            indent = pastYear
                        )
                    )
                    if (tExpanded) {
                        tenDayEntries.forEach { entry ->
                            rows.add(TimelineRow.NoteRow(entry, entry.key == highlightKey))
                        }
                    }
                }
            }
        }
    }
    return rows
}

fun formatRelativeTime(brewDate: Long, now: Long): String {
    val diff = now - brewDate
    if (diff < 60_000L) return "刚刚"
    if (diff < 3_600_000L) return "${diff / 60_000L}分钟前"
    val dateCal = calendarOf(brewDate).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val nowCal = calendarOf(now).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val dayDiff = ((nowCal.timeInMillis - dateCal.timeInMillis) / 86_400_000L).toInt()
    val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(brewDate))
    return when {
        dayDiff <= 0 -> "今天 $timeText"
        dayDiff == 1 -> "昨天 $timeText"
        dayDiff in 2..30 -> "${dayDiff}天前"
        dayDiff <= 365 -> "${maxOf(1, dayDiff / 30)}个月前"
        else -> "${maxOf(1, dayDiff / 365)}年前"
    }
}

fun formatAbsoluteTime(brewDate: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(brewDate))

fun formatAbsoluteDate(brewDate: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(brewDate))

fun formatClockTime(brewDate: Long): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(brewDate))
