package com.driplab.app.core.bean

import com.google.gson.Gson
import java.util.Locale
import kotlin.math.max

object CoffeeBeanUtils {
    const val MAX_PHOTOS = 10
    const val UNIT_GRAM = "g"
    const val UNIT_OUNCE = "oz"
    const val OZ_TO_GRAM = 28.349523125f

    fun toGrams(value: Float, unit: String): Float =
        if (unit == UNIT_OUNCE) value * OZ_TO_GRAM else value

    fun fromGrams(grams: Float, unit: String): Float =
        if (unit == UNIT_OUNCE) grams / OZ_TO_GRAM else grams

    fun remainingFrom(total: Float, used: Float): Float = max(0f, total - used)

    fun usedFrom(total: Float, remaining: Float): Float = max(0f, total - remaining)

    fun formatAmount(value: Float): String {
        val rounded = Math.round(value * 10f) / 10f
        return if (rounded == rounded.toInt().toFloat()) {
            rounded.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }

    fun formatGrams(grams: Float): String = "${formatAmount(grams)}g"

    fun parseAmount(text: String): Float? =
        text.trim().replace(",", ".").toFloatOrNull()?.takeIf { it >= 0f }

    fun encodeFlavors(flavors: List<String>): String =
        flavors.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n")

    fun parseFlavors(raw: String): List<String> =
        raw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    fun encodeSuggestions(suggestions: List<String>): String =
        Gson().toJson(suggestions.map { it.trim() }.filter { it.isNotEmpty() })

    fun parseSuggestions(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = Gson().fromJson(raw, Array<String>::class.java)
            arr?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun encodePhotoPaths(paths: List<String>): String =
        paths.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n")

    fun parsePhotoPaths(raw: String): List<String> =
        raw.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}
