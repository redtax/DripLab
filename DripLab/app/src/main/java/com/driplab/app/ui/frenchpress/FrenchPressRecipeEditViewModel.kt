package com.driplab.app.ui.frenchpress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.domain.model.FrenchPressRecipe
import com.driplab.app.domain.repository.FrenchPressRecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FrenchPressRecipeEditState(
    val recipe: FrenchPressRecipe = FrenchPressRecipe(
        name = "",
        coffeeWeight = 15f,
        waterRatio = "1:16",
        waterTemperature = 92,
        grindSize = "粗研磨（粗海盐/砂糖粗细 / C40 #30-32）",
        pourSeconds = 30,
        steepSeconds = 240,
        pressSeconds = 20
    ),
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val errors: List<String> = emptyList()
)

@HiltViewModel
class FrenchPressRecipeEditViewModel @Inject constructor(
    private val repository: FrenchPressRecipeRepository
) : ViewModel() {

    private val _state = MutableStateFlow(FrenchPressRecipeEditState())
    val state: StateFlow<FrenchPressRecipeEditState> = _state.asStateFlow()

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
            val recipe = com.google.gson.Gson().fromJson(json, FrenchPressRecipe::class.java)
            if (recipe != null) {
                _state.value = _state.value.copy(
                    recipe = recipe.copy(id = 0, isDefault = false),
                    isEditing = false
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun update(transform: (FrenchPressRecipe) -> FrenchPressRecipe) {
        _state.value = _state.value.copy(recipe = transform(_state.value.recipe), errors = emptyList())
    }

    fun updateName(value: String) = update { it.copy(name = value) }
    fun updateCoffeeWeight(value: Float) = update { it.copy(coffeeWeight = value) }
    fun updateWaterRatio(value: String) = update { it.copy(waterRatio = value) }
    fun updateWaterTemperature(value: Int) = update { it.copy(waterTemperature = value) }
    fun updateGrindSize(value: String) = update { it.copy(grindSize = value) }
    fun updatePourSeconds(value: Int) = update { it.copy(pourSeconds = value) }
    fun updateSteepSeconds(value: Int) = update { it.copy(steepSeconds = value) }
    fun updatePressSeconds(value: Int) = update { it.copy(pressSeconds = value) }
    fun updatePreparation(value: String) = update { it.copy(preparation = value) }
    fun updateEquipment(value: String) = update { it.copy(equipment = value) }
    fun updateBeanSuggestion(value: String) = update { it.copy(beanSuggestion = value) }
    fun updateRoastLevel(value: String) = update { it.copy(roastLevel = value) }
    fun updateFlavorTags(value: String) = update { it.copy(flavorTags = value) }

    fun saveRecipe() {
        val recipe = _state.value.recipe
        val errors = mutableListOf<String>()
        if (recipe.name.isBlank()) errors.add("配方名不能为空")
        if (recipe.coffeeWeight <= 0f) errors.add("咖啡粉量必须大于 0")
        if (!RATIO_REGEX.matches(recipe.waterRatio.trim())) errors.add("粉水比格式应为 1:数字")
        if (recipe.waterTemperature !in 1..100) errors.add("水温应在 1–100°C 之间")
        if (recipe.pourSeconds <= 0) errors.add("注水时长必须大于 0 秒")
        if (recipe.steepSeconds < 10) errors.add("浸泡时长至少 10 秒")
        if (recipe.pressSeconds < 0) errors.add("下压时长不能为负")
        if (errors.isNotEmpty()) {
            _state.value = _state.value.copy(errors = errors)
            return
        }
        viewModelScope.launch {
            repository.saveRecipe(recipe)
            _state.value = _state.value.copy(isSaved = true)
        }
    }

    fun clearErrors() {
        _state.value = _state.value.copy(errors = emptyList())
    }

    companion object {
        private val RATIO_REGEX = Regex("""^1:\d+(\.\d+)?$""")
    }
}
