package com.driplab.app.ui.frenchpress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.data.FrenchPressSession
import com.driplab.app.domain.model.FrenchPressRecipe
import com.driplab.app.domain.repository.FrenchPressRecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FrenchPressRecipeListState(
    val recipes: List<FrenchPressRecipe> = emptyList(),
    val isLoading: Boolean = true,
    val exportText: String? = null,
    val navigationTarget: FrenchPressRecipeNavigation? = null,
    val selectedRecipeName: String? = null,
    val importErrors: List<String>? = null
)

sealed class FrenchPressRecipeNavigation {
    data class EditRecipe(val recipeId: Long) : FrenchPressRecipeNavigation()
    data class EditImported(val recipeJson: String) : FrenchPressRecipeNavigation()
}

@HiltViewModel
class FrenchPressRecipeViewModel @Inject constructor(
    private val repository: FrenchPressRecipeRepository,
    private val session: FrenchPressSession
) : ViewModel() {

    private val _state = MutableStateFlow(FrenchPressRecipeListState())
    val state: StateFlow<FrenchPressRecipeListState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeRecipes().collect { list ->
                _state.value = _state.value.copy(recipes = list, isLoading = false)
            }
        }
    }

    fun selectRecipe(recipe: FrenchPressRecipe) {
        session.selectRecipe(recipe.id)
        _state.value = _state.value.copy(selectedRecipeName = recipe.name)
    }

    fun clearSelectedRecipe() {
        _state.value = _state.value.copy(selectedRecipeName = null)
    }

    fun deleteRecipe(recipe: FrenchPressRecipe) {
        if (recipe.isDefault) return
        viewModelScope.launch {
            repository.deleteRecipe(recipe.id)
        }
    }

    fun exportRecipe(recipe: FrenchPressRecipe) {
        viewModelScope.launch {
            val text = repository.exportRecipe(recipe.id)
            _state.value = _state.value.copy(exportText = text)
        }
    }

    fun clearExportText() {
        _state.value = _state.value.copy(exportText = null)
    }

    fun editRecipe(recipe: FrenchPressRecipe) {
        _state.value = _state.value.copy(
            navigationTarget = FrenchPressRecipeNavigation.EditRecipe(recipe.id)
        )
    }

    fun importRecipeText(text: String) {
        viewModelScope.launch {
            val result = repository.importRecipe(text)
            if (result.success && result.recipe != null) {
                val json = com.google.gson.Gson().toJson(result.recipe)
                _state.value = _state.value.copy(
                    navigationTarget = FrenchPressRecipeNavigation.EditImported(json),
                    importErrors = null
                )
            } else {
                _state.value = _state.value.copy(importErrors = result.errors)
            }
        }
    }

    fun clearNavigation() {
        _state.value = _state.value.copy(navigationTarget = null)
    }

    fun clearImportErrors() {
        _state.value = _state.value.copy(importErrors = null)
    }
}
