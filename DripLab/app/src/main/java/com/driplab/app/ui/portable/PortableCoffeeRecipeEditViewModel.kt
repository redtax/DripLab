package com.driplab.app.ui.portable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.domain.model.PortableCoffeeRecipe
import com.driplab.app.domain.repository.PortableCoffeeRecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PortableCoffeeRecipeEditState(
    val recipe: PortableCoffeeRecipe = PortableCoffeeRecipe(name = ""),
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val errors: List<String> = emptyList()
)

@HiltViewModel
class PortableCoffeeRecipeEditViewModel @Inject constructor(
    private val repository: PortableCoffeeRecipeRepository
) : ViewModel() {

    private val _state = MutableStateFlow(PortableCoffeeRecipeEditState())
    val state: StateFlow<PortableCoffeeRecipeEditState> = _state.asStateFlow()

    fun loadRecipe(recipeId: Long) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            val recipe = repository.getRecipeById(recipeId)
            if (recipe != null) {
                _state.value = _state.value.copy(recipe = recipe, isEditing = true, isLoading = false)
            } else {
                _state.value = _state.value.copy(isLoading = false)
            }
        }
    }

    fun loadImportedRecipe(json: String) {
        try {
            val recipe = com.google.gson.Gson().fromJson(json, PortableCoffeeRecipe::class.java)
            if (recipe != null) {
                _state.value = _state.value.copy(
                    recipe = recipe.copy(id = 0, isDefault = false),
                    isEditing = false
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun update(transform: (PortableCoffeeRecipe) -> PortableCoffeeRecipe) {
        _state.value = _state.value.copy(recipe = transform(_state.value.recipe), errors = emptyList())
    }

    fun updateName(v: String) = update { it.copy(name = v) }
    fun updateEquipment(v: String) = update { it.copy(equipment = v) }
    fun updateBeanSuggestion(v: String) = update { it.copy(beanSuggestion = v) }
    fun updateRoastLevel(v: String) = update { it.copy(roastLevel = v) }
    fun updateFlavorTags(v: String) = update { it.copy(flavorTags = v) }
    fun updateCoffeeWeight(v: Float) = update { it.copy(coffeeWeight = v) }
    fun updateGrindSize(v: String) = update { it.copy(grindSize = v) }
    fun updateWaterTempMin(v: Int) = update { it.copy(waterTempMin = v) }
    fun updateWaterTempMax(v: Int) = update { it.copy(waterTempMax = v) }
    fun updateWaterMl(v: Int) = update { it.copy(waterMl = v) }
    fun updateYieldMin(v: Int) = update { it.copy(targetYieldMinG = v) }
    fun updateYieldMax(v: Int) = update { it.copy(targetYieldMaxG = v) }
    fun updateAutoStopSeconds(v: Int) = update { it.copy(autoStopSeconds = v) }
    fun updatePreparation(v: String) = update { it.copy(preparation = v) }

    fun saveRecipe() {
        val r = _state.value.recipe
        val errors = mutableListOf<String>()
        if (r.name.isBlank()) errors.add("配方名不能为空")
        if (r.coffeeWeight <= 0f) errors.add("咖啡粉量必须大于 0")
        if (r.waterMl <= 0) errors.add("加水量必须大于 0")
        if (r.targetYieldMinG <= 0 || r.targetYieldMaxG < r.targetYieldMinG) errors.add("目标浓缩范围不正确")
        if (r.waterTempMin !in 1..100 || r.waterTempMax !in 1..100 || r.waterTempMax < r.waterTempMin) errors.add("水温范围不正确")
        if (r.autoStopSeconds <= 0) errors.add("自动停止秒数必须大于 0")
        if (errors.isNotEmpty()) {
            _state.value = _state.value.copy(errors = errors)
            return
        }
        viewModelScope.launch {
            repository.saveRecipe(r)
            _state.value = _state.value.copy(isSaved = true)
        }
    }

    fun clearErrors() {
        _state.value = _state.value.copy(errors = emptyList())
    }
}
