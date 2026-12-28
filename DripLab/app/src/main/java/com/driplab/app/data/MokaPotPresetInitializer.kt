package com.driplab.app.data

import com.driplab.app.core.database.DripLabDatabase
import com.driplab.app.core.database.entity.MokaPotRecipeEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MokaPotPresetInitializer @Inject constructor() {
    fun initialize(database: DripLabDatabase) {
        CoroutineScope(Dispatchers.IO).launch {
            val dao = database.mokaPotRecipeDao()
            val preset = MokaPotRecipeEntity(
                name = "经典摩卡壶 · 两人份",
                equipment = "摩卡壶（两人份，带泄压阀与粉槽）",
                beanSuggestion = "巴西 喜拉多 / 哥伦比亚 慧兰 拼配",
                roastLevel = "中深烘",
                flavorTags = "坚果、可可、焦糖、醇厚",
                coffeeWeight = 17f,
                grindSize = "细砂糖粗细（比意式粗、比手冲细）",
                waterTempMin = 60,
                waterTempMax = 70,
                targetYieldMinMl = 90,
                targetYieldMaxMl = 105,
                heatSource = "中小火（500-700瓦），火焰范围控制在底部以内，不要灼烧壶身侧壁",
                waterLevelNote = "下壶加入预热好的60～70℃温水，水位控制在泄压阀下缘以下0.5厘米，不可没过阀门",
                preparation = "1. 下壶加入预热好的60～70℃温水，水位在泄压阀下缘以下0.5厘米，不可没过阀门；2. 放入粉槽，倒入17g咖啡粉，轻轻晃动粉槽让粉分布均匀，刮板刮平表面，不压粉（最好用布粉器）；3. 对齐螺纹拧紧上下壶，擦干壶外壁水渍；4. 盖上上壶盖子，放在热源上加热",
                isDefault = true
            )
            if (dao.countPresetByName(preset.name) == 0) {
                dao.insertRecipe(preset)
            }
        }
    }
}
