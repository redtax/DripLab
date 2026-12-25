package com.driplab.app.ui.recipe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.data.BrewSessionManager
import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.domain.model.Recipe
import com.driplab.app.domain.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecipeListState(
    val recipes: List<Recipe> = emptyList(),
    val allRecipes: List<Recipe> = emptyList(),
    val selectedMethod: BrewMethod? = BrewMethod.POUR_OVER,
    val isLoading: Boolean = true,
    val exportText: String? = null,
    val navigationTarget: RecipeNavigation? = null,
    val selectedRecipeName: String? = null
)

sealed class RecipeNavigation {
    data class EditRecipe(val recipeId: Long) : RecipeNavigation()
    data class EditImported(val recipe: Recipe, val steps: List<com.driplab.app.core.recipe.ParsedRecipeStep>) : RecipeNavigation()
}

@HiltViewModel
class RecipeViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository,
    private val brewSessionManager: BrewSessionManager
) : ViewModel() {

    private val _state = MutableStateFlow(RecipeListState())
    val state: StateFlow<RecipeListState> = _state.asStateFlow()

    init {
        loadRecipes()
    }

    fun loadRecipes() {
        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true)
            // 手冲配方库只展示手冲配方
            val recipes = recipeRepository.getRecipesByMethod(BrewMethod.POUR_OVER)
            _state.value = _state.value.copy(
                recipes = recipes,
                allRecipes = recipes,
                selectedMethod = BrewMethod.POUR_OVER,
                isLoading = false
            )
        }
    }

    fun selectRecipe(recipe: Recipe) {
        brewSessionManager.setActiveRecipe(recipe)
        _state.value = _state.value.copy(selectedRecipeName = recipe.name)
    }

    fun clearSelectedRecipe() {
        _state.value = _state.value.copy(selectedRecipeName = null)
    }

    fun deleteRecipe(recipe: Recipe) {
        if (recipe.isDefault) return
        viewModelScope.launch {
            recipeRepository.deleteRecipe(recipe.id)
            loadRecipes()
        }
    }

    fun exportRecipe(recipe: Recipe) {
        viewModelScope.launch {
            val text = recipeRepository.exportRecipe(recipe.id)
            _state.value = _state.value.copy(exportText = text)
        }
    }

    fun clearExportText() {
        _state.value = _state.value.copy(exportText = null)
    }

    fun editRecipe(recipe: Recipe) {
        _state.value = _state.value.copy(
            navigationTarget = RecipeNavigation.EditRecipe(recipe.id)
        )
    }

    fun importRecipe(text: String) {
        viewModelScope.launch {
            val result = recipeRepository.importRecipe(text)
            if (result.success && result.recipe != null) {
                val imported = result.recipe.copy(steps = result.steps.map { step ->
                    com.driplab.app.domain.model.RecipeStep(
                        sequence = step.sequence,
                        phase = step.phase,
                        duration = step.duration,
                        temperature = step.temperature,
                        targetWater = step.targetWater,
                        waterRatio = step.waterRatio,
                        durationRatio = step.durationRatio,
                        instruction = step.instruction
                    )
                })
                _state.value = _state.value.copy(
                    navigationTarget = RecipeNavigation.EditImported(imported, result.steps)
                )
            }
        }
    }

    fun clearNavigation() {
        _state.value = _state.value.copy(navigationTarget = null)
    }
}