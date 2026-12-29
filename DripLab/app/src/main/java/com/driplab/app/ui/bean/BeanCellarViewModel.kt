package com.driplab.app.ui.bean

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
    val toast: String? = null
)

@HiltViewModel
class BeanCellarViewModel @Inject constructor(
    private val coffeeBeanDao: CoffeeBeanDao,
    private val optionLibraryDao: OptionLibraryDao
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

    fun toggleArchive(bean: CoffeeBeanEntity) {
        viewModelScope.launch {
            coffeeBeanDao.update(
                bean.copy(archived = !bean.archived, updatedAt = System.currentTimeMillis())
            )
            _uiState.value = _uiState.value.copy(
                toast = if (bean.archived) "已恢复到在喝豆仓" else "已标记为喝完并归档"
            )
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
