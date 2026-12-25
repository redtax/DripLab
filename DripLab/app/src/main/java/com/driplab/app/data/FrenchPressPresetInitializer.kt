package com.driplab.app.data

import com.driplab.app.core.database.DripLabDatabase
import com.driplab.app.core.database.entity.FrenchPressRecipeEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FrenchPressPresetInitializer @Inject constructor() {
    fun initialize(database: DripLabDatabase) {
        CoroutineScope(Dispatchers.IO).launch {
            val dao = database.frenchPressRecipeDao()
            // 已有预设时不重复创建，避免覆盖用户编辑过的预设或产生重名副本
            if (dao.countPresets() > 0) return@launch
            presets().forEach { preset ->
                dao.insertRecipe(preset)
            }
        }
    }

    private fun presets(): List<FrenchPressRecipeEntity> = listOf(
        FrenchPressRecipeEntity(
            name = "经典法压",
            coffeeWeight = 15f,
            waterRatio = "1:16",
            waterTemperature = 92,
            grindSize = "粗研磨（粗海盐/砂糖粗细 / C40 #30-32）",
            pourSeconds = 30,
            steepSeconds = 240,
            pressSeconds = 20,
            preparation = "温壶：倒入热水摇晃壶身预热后倒掉；称取 15g 咖啡粉，烧好 92°C 热水；准备法压壶、勺子与杯子",
            equipment = "法压壶 350ml",
            beanSuggestion = "巴西 喜拉多 日晒",
            roastLevel = "中烘",
            flavorTags = "可可、坚果、焦糖",
            isDefault = true
        ),
        FrenchPressRecipeEntity(
            name = "浓郁醇厚法压",
            coffeeWeight = 18f,
            waterRatio = "1:15",
            waterTemperature = 93,
            grindSize = "粗研磨（粗海盐/砂糖粗细 / C40 #30-32）",
            pourSeconds = 30,
            steepSeconds = 240,
            pressSeconds = 20,
            preparation = "温壶：倒入热水摇晃壶身预热后倒掉；称取 18g 咖啡粉，烧好 93°C 热水；准备法压壶、勺子与杯子",
            equipment = "法压壶 600ml",
            beanSuggestion = "印尼 曼特宁 湿刨",
            roastLevel = "中深烘",
            flavorTags = "黑巧克力、草本、焦糖",
            isDefault = true
        ),
        FrenchPressRecipeEntity(
            name = "浅烘清爽法压",
            coffeeWeight = 15f,
            waterRatio = "1:17",
            waterTemperature = 90,
            grindSize = "粗研磨（粗海盐/砂糖粗细 / C40 #30-32）",
            pourSeconds = 30,
            steepSeconds = 300,
            pressSeconds = 20,
            preparation = "温壶：倒入热水摇晃壶身预热后倒掉；称取 15g 咖啡粉，烧好 90°C 热水；浅烘延长浸泡至 5 分钟",
            equipment = "法压壶 350ml",
            beanSuggestion = "埃塞俄比亚 耶加雪菲 水洗",
            roastLevel = "浅烘",
            flavorTags = "柑橘、茉莉、红茶",
            isDefault = true
        )
    )
}
