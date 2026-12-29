package com.driplab.app.ui.bean

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.core.bean.CoffeeBeanUtils
import com.driplab.app.core.database.dao.CoffeeBeanDao
import com.driplab.app.core.database.dao.OptionLibraryDao
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import com.driplab.app.core.database.entity.OptionLibraryEntity
import com.driplab.app.data.BeanLibraryCategory
import com.driplab.app.data.BeanLibraryPresets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class BeanEditUiState(
    val beanId: Long = 0,
    val loading: Boolean = true,
    val brand: String = "",
    val variety: String = "",
    val species: String = "",
    val roastLevel: String = "",
    val processMethod: String = "",
    val flavors: List<String> = emptyList(),
    val flavorInput: String = "",
    val purchaseDate: Long = 0,
    val roastDate: Long = 0,
    val shelfLife: String = "",
    val licenseNumber: String = "",
    val producer: String = "",
    val processingStation: String = "",
    val roaster: String = "",
    val unit: String = CoffeeBeanUtils.UNIT_GRAM,
    val totalText: String = "",
    val usedText: String = "",
    val remainingText: String = "",
    val storageLocation: String = "",
    val brewSuggestions: List<String> = emptyList(),
    val note: String = "",
    val photoPaths: List<String> = emptyList(),
    val archived: Boolean = false,
    val library: Map<String, List<OptionLibraryEntity>> = emptyMap(),
    val saved: Boolean = false,
    val toast: String? = null
)

@HiltViewModel
class BeanEditViewModel @Inject constructor(
    private val coffeeBeanDao: CoffeeBeanDao,
    private val optionLibraryDao: OptionLibraryDao,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(BeanEditUiState())
    val uiState: StateFlow<BeanEditUiState> = _uiState.asStateFlow()

    private var originalPhotoPaths: List<String> = emptyList()
    private var createdAt: Long = 0

    init {
        viewModelScope.launch {
            optionLibraryDao.observeAll().collect { options ->
                val grouped = options.groupBy { it.category }.mapValues { (category, list) ->
                    if (category == BeanLibraryCategory.BRAND) {
                        val byValue = list.associateBy { it.value }
                        BeanLibraryPresets.sortBrands(list.map { it.value }).mapNotNull { byValue[it] }
                    } else list
                }
                _uiState.value = _uiState.value.copy(library = grouped)
            }
        }
    }

    fun load(beanId: Long) {
        viewModelScope.launch {
            if (beanId <= 0) {
                _uiState.value = _uiState.value.copy(loading = false)
                return@launch
            }
            val bean = coffeeBeanDao.getById(beanId)
            if (bean == null) {
                _uiState.value = _uiState.value.copy(loading = false, toast = "咖啡豆记录不存在")
                return@launch
            }
            createdAt = bean.createdAt
            originalPhotoPaths = CoffeeBeanUtils.parsePhotoPaths(bean.photoPaths)
            val unit = bean.displayUnit.ifBlank { CoffeeBeanUtils.UNIT_GRAM }
            _uiState.value = _uiState.value.copy(
                beanId = bean.id,
                loading = false,
                brand = bean.brand,
                variety = bean.variety,
                species = bean.species,
                roastLevel = bean.roastLevel,
                processMethod = bean.processMethod,
                flavors = CoffeeBeanUtils.parseFlavors(bean.flavors),
                purchaseDate = bean.purchaseDate,
                roastDate = bean.roastDate,
                shelfLife = bean.shelfLife,
                licenseNumber = bean.licenseNumber,
                producer = bean.producer,
                processingStation = bean.processingStation,
                roaster = bean.roaster,
                unit = unit,
                totalText = amountText(bean.totalGrams, unit),
                usedText = amountText(bean.usedGrams, unit),
                remainingText = amountText(bean.remainingGrams, unit),
                storageLocation = bean.storageLocation,
                brewSuggestions = CoffeeBeanUtils.parseSuggestions(bean.brewSuggestions),
                note = bean.note,
                photoPaths = originalPhotoPaths,
                archived = bean.archived
            )
        }
    }

    private fun amountText(grams: Float, unit: String): String =
        if (grams <= 0f) "" else CoffeeBeanUtils.formatAmount(CoffeeBeanUtils.fromGrams(grams, unit))

    fun setBrand(v: String) {
        val state = _uiState.value
        val mapped = BeanLibraryPresets.roasterForBrand(v)
        _uiState.value = state.copy(
            brand = v,
            roaster = mapped ?: state.roaster
        )
        if (v.isBlank()) return
        viewModelScope.launch {
            val found = linkedSetOf<String>()
            mapped?.let { found.add(it) }
            runCatching { coffeeBeanDao.getRoastersByBrand(v.trim()) }
                .getOrDefault(emptyList())
                .forEach { if (it.isNotBlank()) found.add(it.trim()) }
            val now = System.currentTimeMillis()
            found.forEach { roaster ->
                optionLibraryDao.insertIgnore(
                    OptionLibraryEntity(
                        category = BeanLibraryCategory.ROASTER,
                        value = roaster,
                        isPreset = true,
                        createdAt = now
                    )
                )
            }
            val latest = _uiState.value
            if (mapped == null && latest.brand == v && latest.roaster.isBlank() && found.isNotEmpty()) {
                _uiState.value = latest.copy(roaster = found.first())
            }
        }
    }
    fun setVariety(v: String) { _uiState.value = _uiState.value.copy(variety = v) }
    fun setSpecies(v: String) { _uiState.value = _uiState.value.copy(species = v) }
    fun setRoastLevel(v: String) { _uiState.value = _uiState.value.copy(roastLevel = v) }
    fun setProcessMethod(v: String) { _uiState.value = _uiState.value.copy(processMethod = v) }
    fun setPurchaseDate(v: Long) { _uiState.value = _uiState.value.copy(purchaseDate = v) }
    fun setRoastDate(v: Long) { _uiState.value = _uiState.value.copy(roastDate = v) }
    fun setShelfLife(v: String) { _uiState.value = _uiState.value.copy(shelfLife = v) }
    fun setLicenseNumber(v: String) { _uiState.value = _uiState.value.copy(licenseNumber = v) }
    fun setProducer(v: String) { _uiState.value = _uiState.value.copy(producer = v) }
    fun setProcessingStation(v: String) { _uiState.value = _uiState.value.copy(processingStation = v) }
    fun setRoaster(v: String) { _uiState.value = _uiState.value.copy(roaster = v) }
    fun setStorageLocation(v: String) { _uiState.value = _uiState.value.copy(storageLocation = v) }
    fun setNote(v: String) { _uiState.value = _uiState.value.copy(note = v) }
    fun setArchived(v: Boolean) { _uiState.value = _uiState.value.copy(archived = v) }

    fun setFlavorInput(v: String) { _uiState.value = _uiState.value.copy(flavorInput = v) }

    fun addFlavor(raw: String) {
        val value = raw.trim()
        if (value.isEmpty()) return
        val state = _uiState.value
        if (!state.flavors.contains(value)) {
            _uiState.value = state.copy(flavors = state.flavors + value, flavorInput = "")
        } else {
            _uiState.value = state.copy(flavorInput = "")
        }
    }

    fun removeFlavor(value: String) {
        _uiState.value = _uiState.value.copy(flavors = _uiState.value.flavors - value)
    }

    fun addSuggestion() {
        _uiState.value = _uiState.value.copy(brewSuggestions = _uiState.value.brewSuggestions + "")
    }

    fun updateSuggestion(index: Int, value: String) {
        val list = _uiState.value.brewSuggestions.toMutableList()
        if (index in list.indices) {
            list[index] = value
            _uiState.value = _uiState.value.copy(brewSuggestions = list)
        }
    }

    fun removeSuggestion(index: Int) {
        val list = _uiState.value.brewSuggestions.toMutableList()
        if (index in list.indices) {
            list.removeAt(index)
            _uiState.value = _uiState.value.copy(brewSuggestions = list)
        }
    }

    fun setUnit(newUnit: String) {
        val state = _uiState.value
        if (state.unit == newUnit) return
        fun convert(text: String): String {
            val value = CoffeeBeanUtils.parseAmount(text) ?: return text
            return CoffeeBeanUtils.formatAmount(
                CoffeeBeanUtils.fromGrams(CoffeeBeanUtils.toGrams(value, state.unit), newUnit)
            )
        }
        _uiState.value = state.copy(
            unit = newUnit,
            totalText = convert(state.totalText),
            usedText = convert(state.usedText),
            remainingText = convert(state.remainingText)
        )
    }

    fun onTotalChange(text: String) {
        val state = _uiState.value
        val total = CoffeeBeanUtils.parseAmount(text)
        val used = CoffeeBeanUtils.parseAmount(state.usedText)
        val remaining = if (total != null && used != null) {
            CoffeeBeanUtils.formatAmount((total - used).coerceAtLeast(0f))
        } else state.remainingText
        _uiState.value = state.copy(totalText = text, remainingText = remaining)
    }

    fun onUsedChange(text: String) {
        val state = _uiState.value
        val total = CoffeeBeanUtils.parseAmount(state.totalText)
        val used = CoffeeBeanUtils.parseAmount(text)
        val remaining = if (total != null && used != null) {
            CoffeeBeanUtils.formatAmount((total - used).coerceAtLeast(0f))
        } else state.remainingText
        _uiState.value = state.copy(usedText = text, remainingText = remaining)
    }

    fun onRemainingChange(text: String) {
        val state = _uiState.value
        val total = CoffeeBeanUtils.parseAmount(state.totalText)
        val remaining = CoffeeBeanUtils.parseAmount(text)
        val used = if (total != null && remaining != null) {
            CoffeeBeanUtils.formatAmount((total - remaining).coerceAtLeast(0f))
        } else state.usedText
        _uiState.value = state.copy(remainingText = text, usedText = used)
    }

    fun addPhotoPath(path: String) {
        val state = _uiState.value
        if (state.photoPaths.size >= CoffeeBeanUtils.MAX_PHOTOS) {
            _uiState.value = state.copy(toast = "最多添加 ${CoffeeBeanUtils.MAX_PHOTOS} 张照片")
            return
        }
        if (path.isNotBlank() && !state.photoPaths.contains(path)) {
            _uiState.value = state.copy(photoPaths = state.photoPaths + path)
        }
    }

    fun onCameraResult(path: String, success: Boolean) {
        if (success) {
            addPhotoPath(path)
        } else {
            runCatching { File(path).delete() }
        }
    }

    fun importPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val remainingSlots = CoffeeBeanUtils.MAX_PHOTOS - _uiState.value.photoPaths.size
        if (remainingSlots <= 0) {
            _uiState.value = _uiState.value.copy(toast = "最多添加 ${CoffeeBeanUtils.MAX_PHOTOS} 张照片")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val dir = File(appContext.filesDir, "brew_photos").apply { mkdirs() }
            val added = mutableListOf<String>()
            uris.take(remainingSlots).forEachIndexed { index, uri ->
                val target = File(dir, "bean_${System.currentTimeMillis()}_$index.jpg")
                val ok = runCatching {
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                        true
                    } ?: false
                }.getOrDefault(false)
                if (ok) added.add(target.absolutePath)
            }
            withContext(Dispatchers.Main) {
                if (added.isNotEmpty()) {
                    val state = _uiState.value
                    val merged = (state.photoPaths + added).take(CoffeeBeanUtils.MAX_PHOTOS)
                    _uiState.value = state.copy(
                        photoPaths = merged,
                        toast = if (uris.size > added.size) "已添加 ${added.size} 张照片" else null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(toast = "照片导入失败")
                }
            }
        }
    }

    fun removePhoto(path: String) {
        val state = _uiState.value
        _uiState.value = state.copy(photoPaths = state.photoPaths - path)
        if (!originalPhotoPaths.contains(path)) {
            runCatching { File(path).delete() }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.brand.isBlank() && state.variety.isBlank() && state.species.isBlank()) {
            _uiState.value = state.copy(toast = "请至少填写豆种/型号/俗名、品牌或品种之一")
            return
        }
        val total = CoffeeBeanUtils.parseAmount(state.totalText) ?: 0f
        val usedParsed = CoffeeBeanUtils.parseAmount(state.usedText)
        val remainingParsed = CoffeeBeanUtils.parseAmount(state.remainingText)
        val usedDisplay = when {
            usedParsed != null -> usedParsed
            remainingParsed != null -> (total - remainingParsed).coerceAtLeast(0f)
            else -> 0f
        }
        val remainingDisplay = when {
            remainingParsed != null -> remainingParsed
            else -> (total - usedDisplay).coerceAtLeast(0f)
        }
        val totalGrams = CoffeeBeanUtils.toGrams(total, state.unit)
        val usedGrams = CoffeeBeanUtils.toGrams(usedDisplay, state.unit)
        val remainingGrams = CoffeeBeanUtils.toGrams(remainingDisplay, state.unit)
        val now = System.currentTimeMillis()
        val entity = CoffeeBeanEntity(
            id = state.beanId,
            brand = state.brand.trim(),
            variety = state.variety.trim(),
            species = state.species.trim(),
            roastLevel = state.roastLevel.trim(),
            processMethod = state.processMethod.trim(),
            flavors = CoffeeBeanUtils.encodeFlavors(state.flavors),
            purchaseDate = state.purchaseDate,
            roastDate = state.roastDate,
            shelfLife = state.shelfLife.trim(),
            licenseNumber = state.licenseNumber.trim(),
            producer = state.producer.trim(),
            processingStation = state.processingStation.trim(),
            roaster = state.roaster.trim(),
            totalGrams = totalGrams,
            usedGrams = usedGrams,
            remainingGrams = remainingGrams,
            displayUnit = state.unit,
            storageLocation = state.storageLocation.trim(),
            brewSuggestions = CoffeeBeanUtils.encodeSuggestions(state.brewSuggestions),
            note = state.note.trim(),
            photoPaths = CoffeeBeanUtils.encodePhotoPaths(state.photoPaths),
            archived = state.archived,
            createdAt = if (createdAt > 0) createdAt else now,
            updatedAt = now
        )
        viewModelScope.launch {
            if (entity.id > 0) coffeeBeanDao.update(entity) else coffeeBeanDao.insert(entity)
            val removedPhotos = originalPhotoPaths - state.photoPaths.toSet()
            removedPhotos.forEach { path -> runCatching { File(path).delete() } }
            learnOptions(state)
            _uiState.value = _uiState.value.copy(saved = true, toast = "已保存")
        }
    }

    private suspend fun learnOptions(state: BeanEditUiState) {
        val now = System.currentTimeMillis()
        val pairs = mutableListOf<Pair<String, String>>()
        fun add(category: String, value: String) {
            val v = value.trim()
            if (v.isNotEmpty()) pairs.add(category to v)
        }
        add(BeanLibraryCategory.BRAND, state.brand)
        add(BeanLibraryCategory.VARIETY, state.variety)
        add(BeanLibraryCategory.SPECIES, state.species)
        add(BeanLibraryCategory.ROAST, state.roastLevel)
        add(BeanLibraryCategory.PROCESS, state.processMethod)
        add(BeanLibraryCategory.ROASTER, state.roaster)
        add(BeanLibraryCategory.LICENSE, state.licenseNumber)
        add(BeanLibraryCategory.PRODUCER, state.producer)
        add(BeanLibraryCategory.PROCESSING_STATION, state.processingStation)
        state.flavors.forEach { add(BeanLibraryCategory.FLAVOR, it) }
        pairs.forEach { (category, value) ->
            optionLibraryDao.insertIgnore(
                OptionLibraryEntity(
                    category = category,
                    value = value,
                    isPreset = false,
                    createdAt = now
                )
            )
        }
    }

    fun clearToast() {
        _uiState.value = _uiState.value.copy(toast = null)
    }
}
