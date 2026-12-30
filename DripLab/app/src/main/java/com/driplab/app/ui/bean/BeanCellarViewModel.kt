package com.driplab.app.ui.bean

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.core.bean.CoffeeBeanUtils
import com.driplab.app.core.database.dao.BeanConsumptionDao
import com.driplab.app.core.database.dao.CoffeeBeanDao
import com.driplab.app.core.database.dao.OptionLibraryDao
import com.driplab.app.core.database.entity.BeanConsumptionEntity
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import com.driplab.app.core.database.entity.OptionLibraryEntity
import com.driplab.app.data.BeanLibraryCategory
import com.driplab.app.data.BeanLibraryPresets
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

enum class BeanSort(val label: String) {
    UPDATED_NEWEST("最近更新"),
    ROAST_NEWEST("烘焙日期新→旧"),
    REMAINING_ASC("剩余量少→多")
}

data class BeanCellarUiState(
    val beans: List<CoffeeBeanEntity> = emptyList(),
    val query: String = "",
    val sort: BeanSort = BeanSort.UPDATED_NEWEST,
    val showArchived: Boolean = false,
    val library: List<OptionLibraryEntity> = emptyList(),
    val deleteTarget: CoffeeBeanEntity? = null,
    val archiveTarget: CoffeeBeanEntity? = null,
    val restoreTarget: CoffeeBeanEntity? = null,
    val newBagTarget: CoffeeBeanEntity? = null,
    val consumptions: List<BeanConsumptionEntity> = emptyList(),
    val toast: String? = null
)

@HiltViewModel
class BeanCellarViewModel @Inject constructor(
    private val coffeeBeanDao: CoffeeBeanDao,
    private val optionLibraryDao: OptionLibraryDao,
    private val beanConsumptionDao: BeanConsumptionDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(BeanCellarUiState())
    val uiState: StateFlow<BeanCellarUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            coffeeBeanDao.observeAll().collect { beans ->
                _uiState.value = _uiState.value.copy(beans = beans)
            }
        }
        viewModelScope.launch {
            beanConsumptionDao.observeAll().collect { records ->
                _uiState.value = _uiState.value.copy(consumptions = records)
            }
        }
        viewModelScope.launch {
            optionLibraryDao.observeAll().collect { options ->
                val sorted = options.groupBy { it.category }.flatMap { (category, list) ->
                    if (category == BeanLibraryCategory.BRAND) {
                        val byValue = list.associateBy { it.value }
                        BeanLibraryPresets.sortBrands(list.map { it.value }).mapNotNull { byValue[it] }
                    } else list
                }
                _uiState.value = _uiState.value.copy(library = sorted)
            }
        }
    }

    fun updateQuery(query: String) {
        _uiState.value = _uiState.value.copy(query = query)
    }

    fun setSort(sort: BeanSort) {
        _uiState.value = _uiState.value.copy(sort = sort)
    }

    fun toggleShowArchived() {
        _uiState.value = _uiState.value.copy(showArchived = !_uiState.value.showArchived)
    }

    fun requestArchive(bean: CoffeeBeanEntity) {
        _uiState.value = _uiState.value.copy(archiveTarget = bean)
    }

    fun dismissArchive() {
        _uiState.value = _uiState.value.copy(archiveTarget = null)
    }

    fun confirmArchive(remainingDisplayText: String) {
        val target = _uiState.value.archiveTarget ?: return
        val unit = target.displayUnit.ifBlank { CoffeeBeanUtils.UNIT_GRAM }
        val remainingDisplay = CoffeeBeanUtils.parseAmount(remainingDisplayText)
            ?: CoffeeBeanUtils.fromGrams(target.remainingGrams, unit)
        val remainingGrams = CoffeeBeanUtils.toGrams(remainingDisplay, unit).coerceAtLeast(0f)
        val usedGrams = (target.totalGrams - remainingGrams).coerceAtLeast(0f)
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            coffeeBeanDao.update(
                target.copy(
                    archived = true,
                    remainingGrams = remainingGrams,
                    usedGrams = usedGrams,
                    updatedAt = now
                )
            )
            beanConsumptionDao.insert(
                BeanConsumptionEntity(
                    beanId = target.id,
                    brand = target.brand,
                    variety = target.variety,
                    species = target.species,
                    purchaseDate = target.purchaseDate,
                    finishedAt = now,
                    totalGrams = target.totalGrams,
                    displayUnit = unit,
                    createdAt = now
                )
            )
            _uiState.value = _uiState.value.copy(archiveTarget = null, toast = "已喝完归档，并记录本次消费")
        }
    }

    fun requestRestore(bean: CoffeeBeanEntity) {
        _uiState.value = _uiState.value.copy(restoreTarget = bean)
    }

    fun dismissRestore() {
        _uiState.value = _uiState.value.copy(restoreTarget = null)
    }

    fun chooseRestoreNewBag() {
        val target = _uiState.value.restoreTarget ?: return
        _uiState.value = _uiState.value.copy(restoreTarget = null, newBagTarget = target)
    }

    fun dismissNewBag() {
        _uiState.value = _uiState.value.copy(newBagTarget = null)
    }

    fun confirmRestoreMistake() {
        val target = _uiState.value.restoreTarget ?: return
        viewModelScope.launch {
            coffeeBeanDao.update(
                target.copy(archived = false, updatedAt = System.currentTimeMillis())
            )
            _uiState.value = _uiState.value.copy(restoreTarget = null, toast = "已恢复为在喝豆仓")
        }
    }

    fun confirmNewBag(purchaseDate: Long, roastDate: Long, totalDisplayText: String) {
        val target = _uiState.value.newBagTarget ?: return
        val unit = target.displayUnit.ifBlank { CoffeeBeanUtils.UNIT_GRAM }
        val totalDisplay = CoffeeBeanUtils.parseAmount(totalDisplayText)
        if (totalDisplay == null || totalDisplay <= 0f) {
            _uiState.value = _uiState.value.copy(toast = "请输入正确的新总克数")
            return
        }
        val totalGrams = CoffeeBeanUtils.toGrams(totalDisplay, unit)
        viewModelScope.launch {
            coffeeBeanDao.update(
                target.copy(
                    archived = false,
                    purchaseDate = purchaseDate,
                    roastDate = roastDate,
                    totalGrams = totalGrams,
                    usedGrams = 0f,
                    remainingGrams = totalGrams,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _uiState.value = _uiState.value.copy(newBagTarget = null, toast = "已恢复在喝，并更新为新的一袋")
        }
    }

    fun requestDelete(bean: CoffeeBeanEntity) {
        _uiState.value = _uiState.value.copy(deleteTarget = bean)
    }

    fun dismissDelete() {
        _uiState.value = _uiState.value.copy(deleteTarget = null)
    }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        viewModelScope.launch {
            CoffeeBeanUtils.parsePhotoPaths(target.photoPaths).forEach { path ->
                runCatching { File(path).delete() }
            }
            coffeeBeanDao.delete(target)
            _uiState.value = _uiState.value.copy(deleteTarget = null, toast = "已删除咖啡豆记录")
        }
    }

    fun deleteCustomOption(id: Long) {
        viewModelScope.launch {
            optionLibraryDao.deleteCustomById(id)
            _uiState.value = _uiState.value.copy(toast = "已从词库移除")
        }
    }

    fun clearToast() {
        _uiState.value = _uiState.value.copy(toast = null)
    }
}
