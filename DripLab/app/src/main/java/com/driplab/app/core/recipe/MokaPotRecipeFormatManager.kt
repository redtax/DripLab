package com.driplab.app.core.recipe

import com.driplab.app.domain.model.MokaPotRecipe
import javax.inject.Inject

data class MokaPotImportResult(
    val success: Boolean,
    val recipe: MokaPotRecipe? = null,
    val errors: List<String> = emptyList()
)

class MokaPotRecipeFormatManager @Inject constructor() {

    fun exportRecipe(recipe: MokaPotRecipe): String = buildString {
        appendLine("滴落间Lab·摩卡壶配方")
        appendLine("---")
        appendLine("配方名: ${recipe.name}")
        if (recipe.equipment.isNotBlank()) appendLine("器具: ${recipe.equipment}")
        if (recipe.beanSuggestion.isNotBlank()) appendLine("建议用豆: ${recipe.beanSuggestion}")
        if (recipe.roastLevel.isNotBlank()) appendLine("烘焙度: ${recipe.roastLevel}")
        if (recipe.flavorTags.isNotBlank()) appendLine("风味: ${recipe.flavorTags}")
        appendLine("咖啡粉量: ${formatNumber(recipe.coffeeWeight)}g")
        if (recipe.grindSize.isNotBlank()) appendLine("研磨度: ${recipe.grindSize}")
        appendLine("水温: ${recipe.waterTempMin}-${recipe.waterTempMax}°C")
        appendLine("目标出液: ${recipe.targetYieldMinMl}-${recipe.targetYieldMaxMl}ml")
        if (recipe.heatSource.isNotBlank()) appendLine("热源: ${recipe.heatSource}")
        if (recipe.waterLevelNote.isNotBlank()) appendLine("水位: ${recipe.waterLevelNote}")
        if (recipe.preparation.isNotBlank()) appendLine("准备阶段: ${recipe.preparation}")
    }.trimEnd()

    fun parseRecipe(text: String): MokaPotImportResult {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return MokaPotImportResult(false, errors = listOf("导入文本为空"))
        if (lines.first() != HEADER) {
            return MokaPotImportResult(false, errors = listOf("首行必须为「$HEADER」"))
        }
        val fields = mutableMapOf<String, String>()
        lines.drop(1).forEach { line ->
            if (line == "---") return@forEach
            val idx = line.indexOfFirst { it == ':' || it == '：' }
            if (idx > 0) {
                val key = line.substring(0, idx).trim()
                val value = line.substring(idx + 1).trim()
                if (key.isNotEmpty()) fields[key] = value
            }
        }
        val errors = mutableListOf<String>()
        val name = fields["配方名"].orEmpty().trim()
        if (name.isEmpty()) errors.add("缺少配方名")
        val coffeeWeight = fields["咖啡粉量"]?.let { parseNumber(it) }
        if (coffeeWeight == null || coffeeWeight <= 0f) errors.add("咖啡粉量格式错误")
        val yieldRange = fields["目标出液"]?.let { parseRangeInts(it) }
        val yieldMin = yieldRange?.first ?: 90
        val yieldMax = yieldRange?.second ?: 105
        if (yieldMin <= 0 || yieldMax < yieldMin) errors.add("目标出液格式错误")
        val tempRange = fields["水温"]?.let { parseRangeInts(it) }
        val tempMin = tempRange?.first ?: 60
        val tempMax = tempRange?.second ?: 70
        if (tempMin !in 1..100 || tempMax !in 1..100 || tempMax < tempMin) errors.add("水温格式错误")

        if (errors.isNotEmpty()) return MokaPotImportResult(false, errors = errors)
        return MokaPotImportResult(
            success = true,
            recipe = MokaPotRecipe(
                name = name,
                equipment = fields["器具"].orEmpty(),
                beanSuggestion = fields["建议用豆"].orEmpty(),
                roastLevel = fields["烘焙度"].orEmpty(),
                flavorTags = fields["风味"].orEmpty(),
                coffeeWeight = coffeeWeight ?: 17f,
                grindSize = fields["研磨度"].orEmpty(),
                waterTempMin = tempMin,
                waterTempMax = tempMax,
                targetYieldMinMl = yieldMin,
                targetYieldMaxMl = yieldMax,
                heatSource = fields["热源"].orEmpty(),
                waterLevelNote = fields["水位"].orEmpty(),
                preparation = fields["准备阶段"].orEmpty(),
                isDefault = false
            )
        )
    }

    companion object {
        const val HEADER = "滴落间Lab·摩卡壶配方"

        private fun parseNumber(raw: String): Float? {
            val cleaned = raw.replace("g", "").replace("G", "").replace("ml", "")
                .replace("ML", "").replace("°C", "").replace("℃", "").trim()
            return cleaned.toFloatOrNull()
        }

        private fun parseRangeInts(raw: String): Pair<Int, Int>? {
            val cleaned = raw.replace("g", "").replace("G", "").replace("ml", "")
                .replace("ML", "").replace("°C", "").replace("℃", "").trim()
            val parts = cleaned.split('-', '～', '~', '–', '—').map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size >= 2) {
                val a = parts[0].toIntOrNull()
                val b = parts[1].toIntOrNull()
                if (a != null && b != null) return a to b
            }
            val single = cleaned.toIntOrNull()
            return single?.let { it to it }
        }

        private fun formatNumber(value: Float): String =
            if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
    }
}
