package com.driplab.app.data

import android.content.Context
import com.driplab.app.core.database.DripLabDatabase
import com.driplab.app.core.database.entity.RecipeEntity
import com.driplab.app.core.database.entity.RecipeStepEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PresetRecipeInitializer @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun initialize(database: DripLabDatabase) {
        CoroutineScope(Dispatchers.IO).launch {
            val dao = database.recipeDao()
            dao.deleteAllPresets()
            val presets = listOf(
                createOnePour(),
                createThreeStage(),
                createFourStage(),
                createKasuya46(),
                createWangCeFourStage(),
                createFrenchPress(),
                createAeroPress(),
                createMokaPot(),
                createColdBrew(),
                createSiphon(),
                createImmersion(),
                createEspresso()
            )
            presets.forEach { (recipe, steps) ->
                val recipeId = dao.insertRecipe(recipe)
                val totalDuration = steps.sumOf { it.duration }
                val stepsWithRatio = steps.map { step ->
                    step.copy(
                        recipeId = recipeId,
                        waterRatio = calculateWaterRatio(step.targetWater, recipe),
                        durationRatio = if (totalDuration > 0) step.duration.toFloat() / totalDuration * 100f else 0f
                    )
                }
                dao.insertSteps(stepsWithRatio)
            }
        }
    }

    private fun calculateWaterRatio(targetWater: Int, recipe: RecipeEntity): Float {
        val ratioNum = recipe.waterRatio.replace("1:", "").toFloatOrNull() ?: 15f
        val totalWater = recipe.coffeeWeight * ratioNum
        if (totalWater <= 0f) return 0f
        return (targetWater.toFloat() / totalWater * 100f)
    }

    private fun createOnePour(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "一刀流",
            method = "POUR_OVER",
            coffeeWeight = 15f,
            waterRatio = "1:16",
            temperature = 90,
            preparation = "准备好 V60 02 滤杯与滤纸，冲洗滤纸并温杯，称取 15g 咖啡粉，烧好 90°C 热水",
            equipment = "V60 02",
            grindSize = "中细（白砂糖粗细 / C40 #22-24）",
            beanSuggestion = "埃塞俄比亚 耶加雪菲 水洗",
            roastLevel = "浅烘",
            flavorTags = "柑橘、茉莉、红茶",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "BLOOM", duration = 30, targetWater = 40, instruction = "闷蒸阶段开始，缓慢注入40g水，让咖啡粉充分浸润"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "POUR", duration = 120, targetWater = 200, instruction = "一次性持续注水至目标水量，保持水流稳定，等待滴滤完成")
        )
    }

    private fun createThreeStage(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "三段式手冲",
            method = "POUR_OVER",
            coffeeWeight = 15f,
            waterRatio = "1:16",
            temperature = 90,
            preparation = "准备好 V60 01 滤杯与滤纸，冲洗滤纸并温杯，称取 15g 咖啡粉，烧好 90°C 热水",
            equipment = "V60 01",
            grindSize = "中细（C40 #23-25）",
            beanSuggestion = "哥伦比亚 慧兰 水洗",
            roastLevel = "中烘",
            flavorTags = "焦糖、坚果、柑橘",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "BLOOM", duration = 30, targetWater = 45, instruction = "闷蒸开始，缓慢注入45g水，等待30秒，让咖啡粉释放气体"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "POUR", duration = 35, targetWater = 70, instruction = "第一段注水，绕圈注入70g水，形成咖啡液的骨架结构"),
            RecipeStepEntity(recipeId = 0, sequence = 3, phase = "POUR", duration = 35, targetWater = 70, instruction = "第二段注水，继续绕圈注入70g水，萃取咖啡的甜感与层次"),
            RecipeStepEntity(recipeId = 0, sequence = 4, phase = "WAIT", duration = 45, targetWater = 55, instruction = "最后一段注水，注入55g水，等待咖啡液自然滴落完成")
        )
    }

    private fun createFourStage(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "四段式",
            method = "POUR_OVER",
            coffeeWeight = 15f,
            waterRatio = "1:16",
            temperature = 90,
            preparation = "准备好蛋糕滤杯与滤纸，冲洗滤纸并温杯，称取 15g 咖啡粉，烧好 90°C 热水",
            equipment = "蛋糕滤杯 02",
            grindSize = "中细（白砂糖粗细）",
            beanSuggestion = "巴西 喜拉多 日晒",
            roastLevel = "中深烘",
            flavorTags = "坚果、可可、黑糖",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "BLOOM", duration = 30, targetWater = 45, instruction = "闷蒸开始，注入45g水，等待30秒"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "POUR", duration = 25, targetWater = 50, instruction = "第一段注水，绕圈注入50g水，为萃取建立基础"),
            RecipeStepEntity(recipeId = 0, sequence = 3, phase = "POUR", duration = 25, targetWater = 50, instruction = "第二段注水，继续注入50g水，释放咖啡的香气与甜感"),
            RecipeStepEntity(recipeId = 0, sequence = 4, phase = "POUR", duration = 25, targetWater = 50, instruction = "第三段注水，注入50g水，丰富口感层次"),
            RecipeStepEntity(recipeId = 0, sequence = 5, phase = "WAIT", duration = 40, targetWater = 45, instruction = "最后一段注水，注入45g水，等待咖啡液完全滴落")
        )
    }

    private fun createKasuya46(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "粕谷哲·46手冲法",
            method = "POUR_OVER",
            coffeeWeight = 15f,
            waterRatio = "1:15",
            temperature = 92,
            preparation = "准备好 V60 02 滤杯与滤纸，冲洗滤纸并温杯，称取 15g 咖啡粉，烧好 92°C 热水并备好 88°C 后段用水",
            equipment = "V60 02",
            grindSize = "中粗（粗砂糖粗细 / C40 #26-28）",
            beanSuggestion = "哥斯达黎加 塔拉珠 蜜处理",
            roastLevel = "浅中烘",
            flavorTags = "莓果、蜂蜜、乌龙茶",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "POUR", duration = 45, targetWater = 45, instruction = "第一段注水，注入45g水，这决定了咖啡的酸度与甜度的平衡"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "POUR", duration = 45, targetWater = 45, instruction = "第二段注水，注入45g水，这决定了咖啡的甜度表现"),
            RecipeStepEntity(recipeId = 0, sequence = 3, phase = "POUR", duration = 45, targetWater = 30, instruction = "第三段注水，注入30g水，决定咖啡的口感强度"),
            RecipeStepEntity(recipeId = 0, sequence = 4, phase = "POUR", duration = 45, temperature = 88, targetWater = 30, instruction = "第四段注水，注入30g水，后段低温注水，减少杂味"),
            RecipeStepEntity(recipeId = 0, sequence = 5, phase = "WAIT", duration = 45, temperature = 88, targetWater = 75, instruction = "最后一段注入75g水，等待咖啡液滴滤完成")
        )
    }

    private fun createWangCeFourStage(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "王策·四段式手法",
            method = "POUR_OVER",
            coffeeWeight = 15f,
            waterRatio = "1:15",
            temperature = 92,
            preparation = "准备好 Origami 折纸滤杯与滤纸，冲洗滤纸并温杯，称取 15g 咖啡粉，烧好 92°C 热水",
            equipment = "Origami 折纸滤杯 01",
            grindSize = "中细（C40 #24-26）",
            beanSuggestion = "巴拿马 波奎特 水洗",
            roastLevel = "浅中烘",
            flavorTags = "花香、柑橘、奶油",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "BLOOM", duration = 35, targetWater = 35, instruction = "闷蒸开始，注入35g水，等待35秒，唤醒咖啡风味"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "POUR", duration = 45, targetWater = 50, instruction = "第一段注水，绕圈注入50g水，提升香气的释放"),
            RecipeStepEntity(recipeId = 0, sequence = 3, phase = "POUR", duration = 45, targetWater = 60, instruction = "第二段注水，注入60g水，支撑咖啡的整体结构"),
            RecipeStepEntity(recipeId = 0, sequence = 4, phase = "POUR", duration = 45, targetWater = 40, instruction = "第三段注水，注入40g水，完成层次收尾"),
            RecipeStepEntity(recipeId = 0, sequence = 5, phase = "WAIT", duration = 45, targetWater = 40, instruction = "最后一段注水，注入40g水，让水流自然滴落完毕")
        )
    }

    private fun createFrenchPress(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "法压壶·经典浸泡",
            method = "FRENCH_PRESS",
            coffeeWeight = 18f,
            waterRatio = "1:15",
            temperature = 92,
            equipment = "法压壶 350ml",
            grindSize = "粗（海盐粗细 / C40 #30-32）",
            beanSuggestion = "印尼 曼特宁 湿刨",
            roastLevel = "中深烘",
            flavorTags = "黑巧克力、草本、焦糖",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "STEEP", duration = 240, targetWater = 270, instruction = "注入270g热水，轻轻搅拌均匀，盖上盖子浸泡4分钟"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "PRESS", duration = 30, targetWater = 0, instruction = "缓慢压下滤网，将咖啡液倒出完成萃取")
        )
    }

    private fun createAeroPress(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "爱乐压·标准压滤",
            method = "AERO_PRESS",
            coffeeWeight = 15f,
            waterRatio = "1:13",
            temperature = 88,
            equipment = "AeroPress 标准版",
            grindSize = "中细（白砂糖粗细 / C40 #22-24）",
            beanSuggestion = "埃塞俄比亚 西达摩 日晒",
            roastLevel = "浅中烘",
            flavorTags = "莓果、柑橘、黑糖",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "STEEP", duration = 60, targetWater = 195, instruction = "注入195g热水，充分搅拌10秒后浸泡1分钟"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "PRESS", duration = 30, targetWater = 0, instruction = "缓慢压下活塞，听到嘶声即停止")
        )
    }

    private fun createMokaPot(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "摩卡壶·炉火萃取",
            method = "MOKA_POT",
            coffeeWeight = 14f,
            waterRatio = "1:10",
            temperature = 90,
            equipment = "摩卡壶 2人份",
            grindSize = "细（细盐粗细 / C40 #14-16）",
            beanSuggestion = "意式拼配 深烘",
            roastLevel = "深烘",
            flavorTags = "黑巧克力、烟熏、榛子",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "STEEP", duration = 180, targetWater = 140, instruction = "下壶注入140g热水（低于安全阀），粉槽填粉抹平，中火加热"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "WAIT", duration = 30, targetWater = 0, instruction = "听到嘶嘶声立即离火，余温完成萃取")
        )
    }

    private fun createColdBrew(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "冷萃·冷水慢泡",
            method = "COLD_BREW",
            coffeeWeight = 30f,
            waterRatio = "1:10",
            temperature = 5,
            equipment = "冷萃瓶 500ml",
            grindSize = "中粗（粗砂糖粗细 / C40 #28-30）",
            beanSuggestion = "巴西 喜拉多 日晒",
            roastLevel = "中烘",
            flavorTags = "可可、坚果、焦糖",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "STEEP", duration = 43200, targetWater = 300, instruction = "注入300g冷水，搅拌均匀后密封冷藏浸泡12小时"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "WAIT", duration = 60, targetWater = 0, instruction = "用滤纸过滤咖啡液，冷藏保存")
        )
    }

    private fun createSiphon(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "虹吸壶·经典手法",
            method = "SIPHON",
            coffeeWeight = 18f,
            waterRatio = "1:15",
            temperature = 92,
            equipment = "虹吸壶 2人份（Hario TCA-2）",
            grindSize = "中细（C40 #20-22）",
            beanSuggestion = "危地马拉 安提瓜 水洗",
            roastLevel = "中烘",
            flavorTags = "烟草、黑巧、坚果",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "POUR", duration = 30, targetWater = 270, instruction = "下壶加入270g热水，加热至水上升至上壶"),
            RecipeStepEntity(recipeId = 0, sequence = 2, phase = "STEEP", duration = 60, targetWater = 0, instruction = "倒入咖啡粉，轻搅30秒，静置浸泡1分钟"),
            RecipeStepEntity(recipeId = 0, sequence = 3, phase = "WAIT", duration = 45, targetWater = 0, instruction = "移开火源，待咖啡液自然回流下壶")
        )
    }

    private fun createImmersion(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "杯测浸泡法",
            method = "IMMERSION",
            coffeeWeight = 15f,
            waterRatio = "1:16",
            temperature = 92,
            equipment = "杯测碗 + 滤网",
            grindSize = "中细（C40 #22-24）",
            beanSuggestion = "埃塞俄比亚 耶加雪菲 水洗",
            roastLevel = "浅烘",
            flavorTags = "花香、柑橘、柠檬",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "STEEP", duration = 240, targetWater = 240, instruction = "一次性注入240g热水，浸泡4分钟后破渣滤出")
        )
    }

    private fun createEspresso(): Pair<RecipeEntity, List<RecipeStepEntity>> {
        return RecipeEntity(
            name = "意式浓缩",
            method = "ESPRESSO",
            coffeeWeight = 18f,
            waterRatio = "1:2",
            temperature = 93,
            equipment = "意式半自动咖啡机 58mm 粉碗",
            grindSize = "细（面粉略粗 / C40 #8-10）",
            beanSuggestion = "意式拼配 深烘",
            roastLevel = "深烘",
            flavorTags = "焦糖、黑巧、榛果",
            isDefault = true
        ) to listOf(
            RecipeStepEntity(recipeId = 0, sequence = 1, phase = "POUR", duration = 28, targetWater = 36, instruction = "布粉压粉后萃取，目标液重36g")
        )
    }
}
