package com.driplab.app.core.recipe

import com.driplab.app.domain.model.VietnameseDripRecipe
import javax.inject.Inject

data class VietnameseDripImportResult(
    val success: Boolean,
    val recipe: VietnameseDripRecipe? = null,
    val errors: List<String> = emptyList()
)

class VietnameseDripRecipeFormatManager @Inject constructor() {

    fun exportRecipe(recipe: VietnameseDripRecipe): String = buildString {
        appendLine("滴落间Lab·越南滴滤配方")
        appendLine("---")
        appendLine("配方名: ${recipe.name}")
        appendLine("风格: ${recipe.style}")
        if (recipe.equipment.isNotBlank()) appendLine("器具: ${recipe.equipment}")
        if (recipe.beanSuggestion.isNotBlank()) appendLine("建议用豆: ${recipe.beanSuggestion}")
        if (recipe.roastLevel.isNotBlank()) appendLine("烘焙度: ${recipe.roastLevel}")
        if (recipe.flavorTags.isNotBlank()) appendLine("风味: ${recipe.flavorTags}")
        appendLine("咖啡粉量: ${formatNumber(recipe.coffeeWeight)}g")
        appendLine("粉水比: ${recipe.waterRatio}")
        appendLine("总注水: ${recipe.totalWaterGrams}g")
        appendLine("目标出液: ${recipe.targetYieldMinMl}-${recipe.targetYieldMaxMl}g")
        if (recipe.grindSize.isNotBlank()) appendLine("研磨度: ${recipe.grindSize}")
        appendLine("炼乳: ${recipe.condensedMilkGrams}g")
        if (recipe.iceNote.isNotBlank()) appendLine("冰块/食用方式: ${recipe.iceNote}")
        if (recipe.toppingNote.isNotBlank()) appendLine("顶料/组装: ${recipe.toppingNote}")
        appendLine("水温: ${recipe.waterTempMin}-${recipe.waterTempMax}°C")
        appendLine("闷蒸时间: ${formatDuration(recipe.bloomSeconds)}")
        appendLine("注满时间: ${formatDuration(recipe.fillSeconds)}")
        appendLine("总时长: ${formatDuration(recipe.totalMinSeconds)}-${formatDuration(recipe.totalMaxSeconds)}")
        if (recipe.preparation.isNotBlank()) appendLine("准备阶段: ${recipe.preparation}")
    }.trimEnd()

    fun parseRecipe(text: String): VietnameseDripImportResult {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return VietnameseDripImportResult(false, errors = listOf("导入文本为空"))
        if (lines.first() != HEADER) {
            return VietnameseDripImportResult(false, errors = listOf("首行必须为「$HEADER」"))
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
        val waterRatio = fields["粉水比"].orEmpty().trim()
        if (!RATIO_REGEX.matches(waterRatio)) errors.add("粉水比格式错误（应为 1:数字）")
        val totalWater = fields["总注水"]?.let { parseNumber(it)?.toInt() }
        if (totalWater == null || totalWater <= 0) errors.add("总注水格式错误")
        val condensedMilk = fields["炼乳"]?.let { parseNumber(it)?.toInt() } ?: 0
        if (condensedMilk < 0) errors.add("炼乳格式错误")
        val bloomSeconds = fields["闷蒸时间"]?.let { FrenchPressRecipeFormatManager.parseDurationSeconds(it) } ?: 30
        if (bloomSeconds <= 0) errors.add("闷蒸时间格式错误")
        val fillSeconds = fields["注满时间"]?.let { FrenchPressRecipeFormatManager.parseDurationSeconds(it) } ?: 60
        if (fillSeconds <= 0) errors.add("注满时间格式错误")
        val totalRange = fields["总时长"]?.let { parseRangeSeconds(it) }
        val totalMin = totalRange?.first ?: 300
        val totalMax = totalRange?.second ?: 420
        if (totalMin <= 0 || totalMax < totalMin) errors.add("总时长格式错误")
        val yieldRange = fields["目标出液"]?.let { parseRangeInts(it) }
        val yieldMin = yieldRange?.first ?: 90
        val yieldMax = yieldRange?.second ?: 100
        val tempRange = fields["水温"]?.let { parseRangeInts(it) }
        val tempMin = tempRange?.first ?: 93
        val tempMax = tempRange?.second ?: 95

        if (errors.isNotEmpty()) return VietnameseDripImportResult(false, errors = errors)
        return VietnameseDripImportResult(
            success = true,
            recipe = VietnameseDripRecipe(
                name = name,
                style = fields["风格"].orEmpty().ifBlank { "热萃冰饮" },
                equipment = fields["器具"].orEmpty(),
                beanSuggestion = fields["建议用豆"].orEmpty(),
                roastLevel = fields["烘焙度"].orEmpty(),
                flavorTags = fields["风味"].orEmpty(),
                coffeeWeight = coffeeWeight ?: 15f,
                waterRatio = waterRatio,
                totalWaterGrams = totalWater ?: 130,
                targetYieldMinMl = yieldMin,
                targetYieldMaxMl = yieldMax,
                grindSize = fields["研磨度"].orEmpty(),
                condensedMilkGrams = condensedMilk,
                iceNote = fields["冰块/食用方式"].orEmpty(),
                toppingNote = fields["顶料/组装"].orEmpty(),
                waterTempMin = tempMin,
                waterTempMax = tempMax,
                bloomSeconds = bloomSeconds,
                fillSeconds = fillSeconds,
                totalMinSeconds = totalMin,
                totalMaxSeconds = totalMax,
                preparation = fields["准备阶段"].orEmpty(),
                isDefault = false
            )
        )
    }

    companion object {
        const val HEADER = "滴落间Lab·越南滴滤配方"
        private val RATIO_REGEX = Regex("""^1:\d+(\.\d+)?$""")

        private fun formatDuration(seconds: Int): String =
            FrenchPressRecipeFormatManager.formatDuration(seconds)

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

        private fun parseRangeSeconds(raw: String): Pair<Int, Int>? {
            val parts = raw.split('-', '～', '~', '–', '—').map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size >= 2) {
                val a = FrenchPressRecipeFormatManager.parseDurationSeconds(parts[0])
                val b = FrenchPressRecipeFormatManager.parseDurationSeconds(parts[1])
                if (a != null && b != null) return a to b
            }
            val single = FrenchPressRecipeFormatManager.parseDurationSeconds(raw)
            return single?.let { it to it }
        }

        private fun formatNumber(value: Float): String =
            if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
    }
}
