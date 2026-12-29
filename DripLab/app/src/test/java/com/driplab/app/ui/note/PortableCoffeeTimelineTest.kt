package com.driplab.app.ui.note

import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.domain.model.PortableCoffeeNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PortableCoffeeTimelineTest {

    private fun timestamp(year: Int, month: Int, day: Int, hour: Int = 10): Long =
        Calendar.getInstance().apply {
            set(year, month - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun portableCoffeeEntryIsIncludedAndSorted() {
        val older = TimelineEntry(
            key = "PORTABLE_COFFEE_1", id = 1, method = BrewMethod.PORTABLE_COFFEE,
            recipeName = "经典便携咖啡机 · 双份", brewDate = timestamp(2026, 12, 1),
            totalSeconds = 30, rating = 4, review = "油脂厚", notes = "", photoPath = "",
            portableCoffee = PortableCoffeeNote(id = 1, recipeName = "经典便携咖啡机 · 双份")
        )
        val newer = TimelineEntry(
            key = "PORTABLE_COFFEE_2", id = 2, method = BrewMethod.PORTABLE_COFFEE,
            recipeName = "经典便携咖啡机 · 双份", brewDate = timestamp(2026, 12, 27),
            totalSeconds = 24, rating = 5, review = "干净", notes = "", photoPath = "",
            portableCoffee = PortableCoffeeNote(id = 2, recipeName = "经典便携咖啡机 · 双份")
        )
        val now = timestamp(2026, 12, 27, 12)
        val rows = buildTimelineRows(
            entries = listOf(older, newer),
            now = now,
            expandedKeys = allKeysForEntries(listOf(older, newer), now)
        )
        val noteRows = rows.filterIsInstance<TimelineRow.NoteRow>()
        assertEquals(2, noteRows.size)
        assertEquals("PORTABLE_COFFEE_2", noteRows[0].entry.key)
        assertEquals(BrewMethod.PORTABLE_COFFEE, noteRows[0].entry.method)
        assertTrue(formatRelativeTime(newer.brewDate, now).contains("今天"))
    }
}
