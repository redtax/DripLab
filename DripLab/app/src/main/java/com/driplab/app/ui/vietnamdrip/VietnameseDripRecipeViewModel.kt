package com.driplab.app.ui.vietnamdrip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.data.VietnameseDripSession
import com.driplab.app.domain.model.VietnameseDripRecipe
import com.driplab.app.domain.repository.VietnameseDripRecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VietnameseDripRecipeListState(
    val recipes: List<VietnameseDripRecipe> = emptyList(),
    val isLoading: Boolean = true,
    val exportText: String? = null,
    val navigationTarget: VietnameseDripRecipeNavigation? = null,
    val selectedRecipeName: String? = null,
    val importErrors: List<String>? = null
)

sealed class VietnameseDripRecipeNavigation {
    data class EditRecipe(val recipeId: Long) : VietnameseDripRecipeNavigation()
    data class EditImported(val recipeJson: String) : VietnameseDripRecipeNavigation()
}

@HiltViewModel
class VietnameseDripRecipeViewModel @Inject constructor(
    private val repository: VietnameseDripRecipeRepository,
    private val session: VietnameseDripSession
) : ViewModel() {

    private val _state = MutableStateFlow(VietnameseDripRecipeListState())
    val state: StateFlow<VietnameseDripRecipeListState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeRecipes().collect { list ->
                _state.value = _state.value.copy(recipes = list, isLoading = false)
            }
        }
    }

    fun selectRecipe(recipe: VietnameseDripRecipe) {
        session.selectRecipe(recipe.id)
        _state.value = _state.value.copy(selectedRecipeName = recipe.name)
    }

    fun clearSelectedRecipe() {
        _state.value = _state.value.copy(selectedRecipeName = null)
    }

    fun deleteRecipe(recipe: VietnameseDripRecipe) {
        if (recipe.isDefault) return
        viewModelScope.launch { repository.deleteRecipe(recipe.id) }
    }

    fun exportRecipe(recipe: VietnameseDripRecipe) {
        viewModelScope.launch {
            val text = repository.exportRecipe(recipe.id)
            _state.value = _state.value.copy(exportText = text)
        }
    }

    fun clearExportText() {
        _state.value = _state.value.copy(exportText = null)
    }

    fun editRecipe(recipe: VietnameseDripRecipe) {
        _state.value = _state.value.copy(
            navigationTarget = VietnameseDripRecipeNavigation.EditRecipe(recipe.id)
        )
    }

    fun importRecipeText(text: String) {
        viewModelScope.launch {
            val result = repository.importRecipe(text)
            if (result.success && result.recipe != null) {
                val json = com.google.gson.Gson().toJson(result.recipe)
                _state.value = _state.value.copy(
                    navigationTarget = VietnameseDripRecipeNavigation.EditImported(json),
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
