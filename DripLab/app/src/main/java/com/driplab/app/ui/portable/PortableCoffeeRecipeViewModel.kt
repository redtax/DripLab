package com.driplab.app.ui.portable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.data.PortableCoffeeSession
import com.driplab.app.domain.model.PortableCoffeeRecipe
import com.driplab.app.domain.repository.PortableCoffeeRecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PortableCoffeeRecipeListState(
    val recipes: List<PortableCoffeeRecipe> = emptyList(),
    val isLoading: Boolean = true,
    val exportText: String? = null,
    val navigationTarget: PortableCoffeeRecipeNavigation? = null,
    val selectedRecipeName: String? = null,
    val importErrors: List<String>? = null
)

sealed class PortableCoffeeRecipeNavigation {
    data class EditRecipe(val recipeId: Long) : PortableCoffeeRecipeNavigation()
    data class EditImported(val recipeJson: String) : PortableCoffeeRecipeNavigation()
}

@HiltViewModel
class PortableCoffeeRecipeViewModel @Inject constructor(
    private val repository: PortableCoffeeRecipeRepository,
    private val session: PortableCoffeeSession
) : ViewModel() {

    private val _state = MutableStateFlow(PortableCoffeeRecipeListState())
    val state: StateFlow<PortableCoffeeRecipeListState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeRecipes().collect { list ->
                _state.value = _state.value.copy(recipes = list, isLoading = false)
            }
        }
    }

    fun selectRecipe(recipe: PortableCoffeeRecipe) {
        session.selectRecipe(recipe.id)
        _state.value = _state.value.copy(selectedRecipeName = recipe.name)
    }

    fun clearSelectedRecipe() {
        _state.value = _state.value.copy(selectedRecipeName = null)
    }

    fun deleteRecipe(recipe: PortableCoffeeRecipe) {
        if (recipe.isDefault) return
        viewModelScope.launch { repository.deleteRecipe(recipe.id) }
    }

    fun exportRecipe(recipe: PortableCoffeeRecipe) {
        viewModelScope.launch {
            val text = repository.exportRecipe(recipe.id)
            _state.value = _state.value.copy(exportText = text)
        }
    }

    fun clearExportText() {
        _state.value = _state.value.copy(exportText = null)
    }

    fun editRecipe(recipe: PortableCoffeeRecipe) {
        _state.value = _state.value.copy(
            navigationTarget = PortableCoffeeRecipeNavigation.EditRecipe(recipe.id)
        )
    }

    fun importRecipeText(text: String) {
        viewModelScope.launch {
            val result = repository.importRecipe(text)
            if (result.success && result.recipe != null) {
                val json = com.google.gson.Gson().toJson(result.recipe)
                _state.value = _state.value.copy(
                    navigationTarget = PortableCoffeeRecipeNavigation.EditImported(json),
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
