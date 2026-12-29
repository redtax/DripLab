package com.driplab.app.ui.note

import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.domain.model.MokaPotNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MokaPotTimelineTest {

    private fun timestamp(year: Int, month: Int, day: Int, hour: Int = 10): Long =
        Calendar.getInstance().apply {
            set(year, month - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun mokaNoteEntryIsIncludedAndSorted() {
        val older = TimelineEntry(
            key = "MOKA_POT_1", id = 1, method = BrewMethod.MOKA_POT,
            recipeName = "经典摩卡壶 · 两人份", brewDate = timestamp(2026, 12, 1),
            totalSeconds = 180, rating = 4, review = "醇厚", notes = "", photoPath = "",
            mokaPot = MokaPotNote(id = 1, recipeName = "经典摩卡壶 · 两人份")
        )
        val newer = TimelineEntry(
            key = "MOKA_POT_2", id = 2, method = BrewMethod.MOKA_POT,
            recipeName = "经典摩卡壶 · 两人份", brewDate = timestamp(2026, 12, 26),
            totalSeconds = 150, rating = 5, review = "顺滑", notes = "", photoPath = "",
            mokaPot = MokaPotNote(id = 2, recipeName = "经典摩卡壶 · 两人份")
        )
        val now = timestamp(2026, 12, 26, 12)
        val rows = buildTimelineRows(
            entries = listOf(older, newer),
            now = now,
            expandedKeys = allKeysForEntries(listOf(older, newer), now)
        )
        val noteRows = rows.filterIsInstance<TimelineRow.NoteRow>()
        assertEquals(2, noteRows.size)
        assertEquals("MOKA_POT_2", noteRows[0].entry.key)
        assertEquals(BrewMethod.MOKA_POT, noteRows[0].entry.method)
        assertTrue(formatRelativeTime(newer.brewDate, now).contains("今天"))
    }
}
