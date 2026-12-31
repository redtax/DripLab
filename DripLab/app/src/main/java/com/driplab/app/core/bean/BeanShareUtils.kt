package com.driplab.app.core.bean

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import com.google.gson.Gson
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BeanSharePayload(
    val version: Int = 1,
    val brand: String = "",
    val variety: String = "",
    val species: String = "",
    val roastLevel: String = "",
    val processMethod: String = "",
    val flavors: String = "",
    val purchaseDate: Long = 0L,
    val roastDate: Long = 0L,
    val shelfLife: String = "",
    val standardCode: String = "",
    val licenseNumber: String = "",
    val producer: String = "",
    val producerAddress: String = "",
    val region: String = "",
    val origin: String = "",
    val processingStation: String = "",
    val roaster: String = "",
    val totalGrams: Float = 0f,
    val usedGrams: Float = 0f,
    val remainingGrams: Float = 0f,
    val displayUnit: String = CoffeeBeanUtils.UNIT_GRAM,
    val storageLocation: String = "",
    val brewSuggestions: String = "",
    val note: String = "",
    val photos: List<String> = emptyList()
)

object BeanShareUtils {

    private const val DATA_ID = "bean-share-data"
    private val DATA_REGEX = Regex("(?s)<script[^>]*id=\"$DATA_ID\"[^>]*>(.*?)</script>")

    fun buildPayload(bean: CoffeeBeanEntity): BeanSharePayload {
        val photoPaths = CoffeeBeanUtils.parsePhotoPaths(bean.photoPaths)
        val photos = photoPaths.mapNotNull { path ->
            runCatching {
                val file = File(path)
                if (!file.exists()) return@runCatching null
                Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
            }.getOrNull()
        }
        return BeanSharePayload(
            brand = bean.brand,
            variety = bean.variety,
            species = bean.species,
            roastLevel = bean.roastLevel,
            processMethod = bean.processMethod,
            flavors = bean.flavors,
            purchaseDate = bean.purchaseDate,
            roastDate = bean.roastDate,
            shelfLife = bean.shelfLife,
            standardCode = bean.standardCode,
            licenseNumber = bean.licenseNumber,
            producer = bean.producer,
            producerAddress = bean.producerAddress,
            region = bean.region,
            origin = bean.origin,
            processingStation = bean.processingStation,
            roaster = bean.roaster,
            totalGrams = bean.totalGrams,
            usedGrams = bean.usedGrams,
            remainingGrams = bean.remainingGrams,
            displayUnit = bean.displayUnit,
            storageLocation = bean.storageLocation,
            brewSuggestions = bean.brewSuggestions,
            note = bean.note,
            photos = photos
        )
    }

    fun buildHtml(payload: BeanSharePayload): String {
        val title = payload.species.ifBlank {
            payload.brand.ifBlank { payload.variety.ifBlank { "未命名咖啡豆" } }
        }
        val subtitle = listOf(payload.roastLevel, payload.processMethod, payload.brand)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        val unit = payload.displayUnit.ifBlank { CoffeeBeanUtils.UNIT_GRAM }
        val unitLabel = if (unit == CoffeeBeanUtils.UNIT_OUNCE) "oz" else "g"
        fun amount(grams: Float): String =
            "${CoffeeBeanUtils.formatAmount(CoffeeBeanUtils.fromGrams(grams, unit))}$unitLabel"

        val json = Gson().toJson(payload)
        val basicRows = buildList {
            addIf("品牌", payload.brand)
            addIf("产区", payload.region)
            addIf("产地", payload.origin)
            addIf("品种", payload.variety)
            addIf("豆种 / 型号 / 俗名", payload.species)
            addIf("烘焙度", payload.roastLevel)
            addIf("处理法", payload.processMethod)
            if (payload.purchaseDate > 0L) add("购买时间" to formatDate(payload.purchaseDate))
            if (payload.roastDate > 0L) add("烘焙时间" to formatDate(payload.roastDate))
        }
        val storageRows = buildList {
            addIf("存储位置", payload.storageLocation)
            addIf("保质期", payload.shelfLife)
        }
        val productionRows = buildList {
            addIf("产品标准代码", payload.standardCode)
            addIf("生产许可证编号", payload.licenseNumber)
            addIf("生产商", payload.producer)
            addIf("生产商地址", payload.producerAddress)
            addIf("处理站", payload.processingStation)
            addIf("烘焙商", payload.roaster)
        }
        val flavors = CoffeeBeanUtils.parseFlavors(payload.flavors)
        val suggestions = CoffeeBeanUtils.parseSuggestions(payload.brewSuggestions)

        val html = StringBuilder()
        html.append(
            """
            <!DOCTYPE html>
            <html lang="zh-CN">
            <head>
            <meta charset="utf-8">
            <meta name="viewport" content="width=device-width, initial-scale=1">
            <title>滴落间Lab · ${escapeHtml(title)}</title>
            <style>
            body{margin:0;padding:20px;background:#f5f1ea;color:#2d2620;font-family:-apple-system,"PingFang SC","Microsoft YaHei",sans-serif;}
            .wrap{max-width:720px;margin:0 auto;}
            .hero{background:#efe6d8;border-radius:18px;padding:18px;margin-bottom:14px;}
            .hero h1{margin:0 0 6px;font-size:24px;}
            .hero .sub{color:#6b5e50;font-size:14px;}
            .stock{display:flex;gap:8px;margin-top:14px;}
            .stock div{flex:1;background:#fff;border-radius:12px;padding:8px;text-align:center;}
            .stock span{display:block;font-size:12px;color:#7a6c5c;}
            .stock b{font-size:16px;color:#8a5a2b;}
            .card{background:#fff;border-radius:16px;padding:16px;margin-bottom:14px;}
            .card h2{margin:0 0 10px;font-size:16px;color:#8a5a2b;}
            .row{display:flex;padding:5px 0;font-size:14px;}
            .row .k{width:120px;color:#7a6c5c;}
            .row .v{flex:1;}
            .chip{display:inline-block;background:#f1e7d8;border-radius:10px;padding:4px 10px;margin:0 6px 6px 0;font-size:13px;}
            .sugg{display:flex;gap:8px;background:#faf5ec;border-radius:12px;padding:10px 12px;margin-bottom:8px;font-size:14px;line-height:1.6;}
            .sugg:last-child{margin-bottom:0;}
            .sugg .idx{color:#8a5a2b;font-weight:700;flex-shrink:0;}
            .note{white-space:pre-wrap;font-size:14px;line-height:1.6;}
            .photo{width:100%;border-radius:14px;margin-bottom:10px;display:block;}
            .foot{text-align:center;color:#9a8c7c;font-size:12px;padding:12px 0 24px;}
            </style>
            </head>
            <body>
            <div class="wrap">
            <div class="hero">
            <h1>${escapeHtml(title)}</h1>
            <div class="sub">${escapeHtml(subtitle)}</div>
            <div class="stock">
            <div><span>剩余</span><b>${escapeHtml(amount(payload.remainingGrams))}</b></div>
            <div><span>已用</span><b>${escapeHtml(amount(payload.usedGrams))}</b></div>
            <div><span>总量</span><b>${escapeHtml(amount(payload.totalGrams))}</b></div>
            </div>
            </div>
            """.trimIndent()
        )
        if (basicRows.isNotEmpty()) html.append(section("基本信息", rowsHtml(basicRows)))
        if (storageRows.isNotEmpty()) html.append(section("存放信息", rowsHtml(storageRows)))
        if (suggestions.isNotEmpty()) {
            val suggHtml = buildString {
                suggestions.forEachIndexed { i, s ->
                    append("<div class=\"sugg\"><span class=\"idx\">${i + 1}.</span><span>${escapeHtml(s)}</span></div>")
                }
            }
            html.append(section("建议冲煮方案", suggHtml))
        }
        if (flavors.isNotEmpty()) {
            val chips = flavors.joinToString("") { "<span class=\"chip\">${escapeHtml(it)}</span>" }
            html.append(section("风味描述", chips))
        }
        if (productionRows.isNotEmpty()) html.append(section("生产信息", rowsHtml(productionRows)))
        html.append(section("备注", "<div class=\"note\">${escapeHtml(payload.note.ifBlank { "暂无备注" })}</div>"))
        if (payload.photos.isNotEmpty()) {
            val imgs = payload.photos.joinToString("") {
                "<img class=\"photo\" src=\"data:image/jpeg;base64,$it\" alt=\"咖啡豆照片\">"
            }
            html.append(section("照片记录（${payload.photos.size}）", imgs))
        }
        html.append(
            """
            <div class="foot">由滴落间Lab分享 · 在「我的豆仓 → 添加豆子 → 一键导入」导入本文件</div>
            </div>
            <script type="application/json" id="$DATA_ID">$json</script>
            </body>
            </html>
            """.trimIndent()
        )
        return html.toString()
    }

    private fun section(title: String, body: String): String =
        "<div class=\"card\"><h2>$title</h2>$body</div>\n"

    private fun rowsHtml(rows: List<Pair<String, String>>): String =
        rows.joinToString("") { (k, v) ->
            "<div class=\"row\"><div class=\"k\">${escapeHtml(k)}</div><div class=\"v\">${escapeHtml(v)}</div></div>"
        }

    private fun MutableList<Pair<String, String>>.addIf(label: String, value: String) {
        if (value.isNotBlank()) add(label to value)
    }

    private fun escapeHtml(text: String): String =
        text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    private fun formatDate(millis: Long): String =
        SimpleDateFormat("yyyy年M月d日", Locale.getDefault()).format(Date(millis))

    fun writeShareFile(context: Context, bean: CoffeeBeanEntity): File {
        val html = buildHtml(buildPayload(bean))
        val dir = File(context.cacheDir, "bean_share").apply { mkdirs() }
        val name = bean.species.ifBlank { bean.brand }.ifBlank { "咖啡豆" }
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .take(24)
        val file = File(dir, "DripLab_${name}_${System.currentTimeMillis()}.html")
        file.writeText(html, Charsets.UTF_8)
        return file
    }

    fun shareBean(context: Context, bean: CoffeeBeanEntity): Boolean {
        return runCatching {
            val file = writeShareFile(context, bean)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "滴落间Lab 咖啡豆分享")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "分享咖啡豆").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }

    fun parsePayload(html: String): BeanSharePayload? {
        val match = DATA_REGEX.find(html) ?: return null
        return runCatching {
            Gson().fromJson(match.groupValues[1], BeanSharePayload::class.java)
        }.getOrNull()
    }

    fun readHtml(context: Context, uri: Uri): String? =
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            }
        }.getOrNull()
}
