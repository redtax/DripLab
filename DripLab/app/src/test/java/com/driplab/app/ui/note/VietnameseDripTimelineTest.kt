package com.driplab.app.ui.note

import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.domain.model.VietnameseDripNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class VietnameseDripTimelineTest {

    private fun timestamp(year: Int, month: Int, day: Int, hour: Int = 10): Long =
        Calendar.getInstance().apply {
            set(year, month - 1, day, hour, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun vietnameseNoteEntryIsIncludedAndSorted() {
        val older = TimelineEntry(
            key = "VIETNAM_DRIP_1", id = 1, method = BrewMethod.VIETNAM_DRIP,
            recipeName = "热饮", brewDate = timestamp(2026, 12, 1),
            totalSeconds = 330, rating = 4, review = "顺滑", notes = "", photoPath = "",
            vietnameseDrip = VietnameseDripNote(id = 1, recipeName = "热饮")
        )
        val newer = TimelineEntry(
            key = "VIETNAM_DRIP_2", id = 2, method = BrewMethod.VIETNAM_DRIP,
            recipeName = "热萃冰饮", brewDate = timestamp(2026, 12, 26),
            totalSeconds = 320, rating = 5, review = "好喝", notes = "", photoPath = "",
            vietnameseDrip = VietnameseDripNote(id = 2, recipeName = "热萃冰饮")
        )
        val now = timestamp(2026, 12, 26, 12)
        val rows = buildTimelineRows(
            entries = listOf(older, newer),
            now = now,
            expandedKeys = allKeysForEntries(listOf(older, newer), now)
        )
        val noteRows = rows.filterIsInstance<TimelineRow.NoteRow>()
        assertEquals(2, noteRows.size)
        assertEquals("VIETNAM_DRIP_2", noteRows[0].entry.key)
        assertEquals(BrewMethod.VIETNAM_DRIP, noteRows[0].entry.method)
        assertTrue(formatRelativeTime(newer.brewDate, now).contains("今天"))
    }
}
