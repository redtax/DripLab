package com.driplab.app.ui.note

import com.driplab.app.domain.model.BrewMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class NoteTimelineTest {

    private fun timestamp(year: Int, month: Int, day: Int, hour: Int = 10): Long {
        return Calendar.getInstance().apply {
            set(year, month - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private fun entry(key: String, date: Long, method: BrewMethod = BrewMethod.POUR_OVER): TimelineEntry =
        TimelineEntry(
            key = key,
            id = key.hashCode().toLong(),
            method = method,
            recipeName = "配方$key",
            brewDate = date,
            totalSeconds = 120,
            rating = 4,
            review = "",
            notes = "",
            photoPath = ""
        )

    @Test
    fun defaultExpandedOnlyCurrentMonth() {
        val now = timestamp(2026, 12, 26)
        val keys = defaultExpandedKeys(now)
        assertEquals(setOf(monthKey(2026, 12)), keys)
    }

    @Test
    fun currentMonthExpandedPastMonthsCollapsedPastYearsTree() {
        val now = timestamp(2026, 12, 26)
        val entries = listOf(
            entry("dec", timestamp(2026, 12, 20)),
            entry("nov", timestamp(2026, 11, 15)),
            entry("old", timestamp(2025, 11, 25))
        )
        val rows = buildTimelineRows(entries, now, defaultExpandedKeys(now))
        // 2026 年 12 月默认展开：应有本月标题 + 笔记
        assertTrue(rows.any { it is TimelineRow.MonthHeader && it.year == 2026 && it.month == 12 && it.expanded })
        assertTrue(rows.any { it is TimelineRow.NoteRow && it.entry.key == "dec" })
        // 2026 年 11 月折叠
        assertTrue(rows.any { it is TimelineRow.MonthHeader && it.year == 2026 && it.month == 11 && !it.expanded })
        assertTrue(rows.none { it is TimelineRow.NoteRow && it.entry.key == "nov" })
        // 2025 年按年折叠，且不展示月份
        assertTrue(rows.any { it is TimelineRow.YearHeader && it.year == 2025 && !it.expanded })
        assertTrue(rows.none { it is TimelineRow.MonthHeader && it.year == 2025 })
    }

    @Test
    fun expandingPastYearShowsCollapsedMonthsThenNotes() {
        val now = timestamp(2026, 12, 26)
        val entries = listOf(
            entry("old", timestamp(2025, 11, 25)),
            entry("older", timestamp(2025, 6, 1))
        )
        val rowsYearExpanded = buildTimelineRows(entries, now, setOf(yearKey(2025)))
        assertTrue(rowsYearExpanded.any { it is TimelineRow.MonthHeader && it.year == 2025 && it.month == 11 && !it.expanded })
        assertTrue(rowsYearExpanded.none { it is TimelineRow.NoteRow })

        val rowsMonthExpanded = buildTimelineRows(entries, now, setOf(yearKey(2025), monthKey(2025, 11)))
        assertTrue(rowsMonthExpanded.any { it is TimelineRow.NoteRow && it.entry.key == "old" })
        assertTrue(rowsMonthExpanded.none { it is TimelineRow.NoteRow && it.entry.key == "older" })
    }

    @Test
    fun relativeAndAbsoluteTimeFormatting() {
        val now = timestamp(2026, 12, 26, 15)
        assertEquals("刚刚", formatRelativeTime(now - 10_000, now))
        assertEquals("5分钟前", formatRelativeTime(now - 5 * 60_000, now))
        assertEquals("今天 14:00", formatRelativeTime(timestamp(2026, 12, 26, 14), now))
        assertEquals("昨天 09:00", formatRelativeTime(timestamp(2026, 12, 25, 9), now))
        assertEquals("3天前", formatRelativeTime(timestamp(2026, 12, 23, 9), now))
        assertEquals("2个月前", formatRelativeTime(timestamp(2026, 10, 20, 9), now))
        assertEquals("1年前", formatRelativeTime(timestamp(2025, 11, 25, 9), now))
        assertTrue(formatAbsoluteTime(timestamp(2026, 12, 26, 14)).matches(Regex("""\d{4}-\d{2}-\d{2} 14:00""")))
    }
}
