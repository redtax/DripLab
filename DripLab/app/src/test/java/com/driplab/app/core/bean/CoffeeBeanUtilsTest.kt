package com.driplab.app.core.bean

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoffeeBeanUtilsTest {

    @Test
    fun ounceAndGramConvertBothWays() {
        val grams = CoffeeBeanUtils.toGrams(1f, CoffeeBeanUtils.UNIT_OUNCE)
        assertTrue(kotlin.math.abs(grams - 28.3495f) < 0.01f)
        val back = CoffeeBeanUtils.fromGrams(grams, CoffeeBeanUtils.UNIT_OUNCE)
        assertTrue(kotlin.math.abs(back - 1f) < 0.001f)
    }

    @Test
    fun remainingAndUsedAreLinked() {
        assertEquals(150f, CoffeeBeanUtils.remainingFrom(250f, 100f), 0.001f)
        assertEquals(100f, CoffeeBeanUtils.usedFrom(250f, 150f), 0.001f)
        assertEquals(0f, CoffeeBeanUtils.remainingFrom(100f, 150f), 0.001f)
    }

    @Test
    fun suggestionsRoundTrip() {
        val list = listOf("V60 15g / 92°C", "法压壶 18g 浸泡 4 分钟", "  ")
        val encoded = CoffeeBeanUtils.encodeSuggestions(list)
        assertEquals(listOf("V60 15g / 92°C", "法压壶 18g 浸泡 4 分钟"), CoffeeBeanUtils.parseSuggestions(encoded))
        assertTrue(CoffeeBeanUtils.parseSuggestions("").isEmpty())
    }

    @Test
    fun flavorsAndPhotoPathsRoundTrip() {
        assertEquals(listOf("柑橘", "茉莉"), CoffeeBeanUtils.parseFlavors(CoffeeBeanUtils.encodeFlavors(listOf("柑橘", "茉莉", "柑橘"))))
        assertEquals(listOf("/a.jpg", "/b.jpg"), CoffeeBeanUtils.parsePhotoPaths("/a.jpg\n/b.jpg\n/a.jpg"))
    }
}
