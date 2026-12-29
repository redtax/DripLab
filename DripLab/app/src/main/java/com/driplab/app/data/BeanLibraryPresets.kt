package com.driplab.app.data

import java.text.Collator
import java.util.Locale

object BeanLibraryCategory {
    const val BRAND = "brand"
    const val VARIETY = "variety"
    const val SPECIES = "species"
    const val ROAST = "roast"
    const val PROCESS = "process"
    const val FLAVOR = "flavor"
    const val ROASTER = "roaster"
    const val LICENSE = "license"
    const val PRODUCER = "producer"
    const val PROCESSING_STATION = "processing_station"

    val all = listOf(
        BRAND, VARIETY, SPECIES, ROAST, PROCESS, FLAVOR,
        ROASTER, LICENSE, PRODUCER, PROCESSING_STATION
    )

    fun label(category: String): String = when (category) {
        BRAND -> "品牌"
        VARIETY -> "品种"
        SPECIES -> "豆种/型号/俗名"
        ROAST -> "烘焙度"
        PROCESS -> "处理法"
        FLAVOR -> "风味描述"
        ROASTER -> "烘焙商"
        LICENSE -> "生产许可证编号"
        PRODUCER -> "生产商（庄园）"
        PROCESSING_STATION -> "处理站"
        else -> category
    }
}

object BeanLibraryPresets {
    private val brandValues = listOf(
        "星巴克", "瑞幸", "Manner", "Seesaw", "Peet's", "Lavazza", "illy",
        "三顿半", "永璞", "明谦", "治光师", "辛鹿", "前街咖啡", "Fisher Coffee",
        "Tims", "Costa", "隅田川", "时萃", "乔治队长", "捌比特", "无印良品", "山姆",
        "豆叔（UNCLE BEAN）", "云滋云味"
    )

    /** 品牌到固定烘焙商的映射，选择品牌时用于自动填充并加入系统预设 */
    val brandRoasters: Map<String, String> = brandValues.associateWith { brand ->
        when (brand) {
            "豆叔（UNCLE BEAN）" -> "豆叔"
            else -> brand
        }
    }

    fun sortBrands(values: List<String>): List<String> {
        val collator = Collator.getInstance(Locale.CHINA)
        return values.sortedWith { a, b -> collator.compare(a, b) }
    }

    fun roasterForBrand(brand: String): String? {
        val key = brand.trim()
        if (key.isEmpty()) return null
        return brandRoasters.entries.firstOrNull { it.key.equals(key, ignoreCase = true) }?.value
    }

    val presets: Map<String, List<String>> = mapOf(
        BeanLibraryCategory.BRAND to sortBrands(brandValues),
        BeanLibraryCategory.ROASTER to sortBrands(brandRoasters.values.distinct()),
        BeanLibraryCategory.VARIETY to listOf(
            "阿拉比卡", "罗布斯塔", "利比里卡", "埃塞俄比亚原生种", "铁皮卡", "波旁",
            "黄波旁", "红波旁", "卡杜拉", "卡杜艾", "瑰夏", "帕卡马拉", "SL28", "SL34",
            "薇拉萨奇", "K7", "铁比卡", "马拉戈吉佩"
        ),
        BeanLibraryCategory.SPECIES to listOf(
            "耶加雪菲", "西达摩", "古吉", "哈拉尔", "瑰夏村", "蓝山", "曼特宁",
            "摩卡", "巴西喜拉多", "哥伦比亚慧兰", "哥伦比亚考卡", "云南小粒",
            "花魁", "果丁丁", "红标瑰夏", "绿标瑰夏", "黄金曼特宁", "肯尼亚AA",
            "危地马拉安提瓜", "哥斯达黎加塔拉珠", "巴拿马波奎特"
        ),
        BeanLibraryCategory.ROAST to listOf(
            "极浅烘", "浅烘", "浅中烘", "中烘", "中深烘", "深烘", "极深烘",
            "肉桂烘焙", "城市烘焙", "全城市烘焙", "法式烘焙", "意式烘焙"
        ),
        BeanLibraryCategory.PROCESS to listOf(
            "水洗", "日晒", "蜜处理", "黄蜜", "红蜜", "黑蜜", "半水洗", "湿刨法",
            "厌氧日晒", "厌氧水洗", "双重厌氧", "二氧化碳浸渍", "酒桶发酵",
            "乳酸发酵", "酵母发酵", "冷浸日晒", "果肉日晒", "葡萄干蜜处理"
        ),
        BeanLibraryCategory.FLAVOR to listOf(
            "柑橘", "柠檬", "橙花", "茉莉", "玫瑰", "莓果", "草莓", "蓝莓", "黑莓",
            "樱桃", "热带水果", "百香果", "菠萝", "芒果", "桃子", "苹果", "梨", "葡萄",
            "焦糖", "太妃糖", "蜂蜜", "红糖", "黑糖", "枫糖", "巧克力", "可可", "黑巧克力",
            "坚果", "杏仁", "榛果", "花生", "奶油", "黄油", "香草", "红茶", "乌龙茶",
            "绿茶", "伯爵茶", "酒香", "朗姆酒", "威士忌", "发酵感", "木质", "烟熏",
            "香料", "肉桂", "丁香", "黑胡椒", "草本", "泥土", "矿物感"
        )
    )
}
