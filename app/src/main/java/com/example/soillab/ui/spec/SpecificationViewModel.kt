package com.example.soillab.ui.spec

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.Specification
import com.example.soillab.data.SpecificationLimit
import com.example.soillab.sieveanalysis.repo.SieveRepository
import com.example.soillab.ui.auth.UserManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class SpecificationUiState(
    val id: String? = null,
    val name: String = "",
    val type: com.example.soillab.data.SampleType = com.example.soillab.data.SampleType.SOIL,
    val limits: List<SpecificationLimit> = emptyList(),
    val isSaving: Boolean = false,
    val isSuccess: Boolean = false,
    val isDeleting: Boolean = false
)

@HiltViewModel
class SpecificationViewModel @Inject constructor(
    private val sieveRepository: SieveRepository,
    private val userManager: UserManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(SpecificationUiState())
    val uiState = _uiState.asStateFlow()

    init {
        updateSieveSet(com.example.soillab.data.SampleType.SOIL)
    }

    fun onNameChange(name: String) {
        _uiState.update { it.copy(name = name) }
    }

    fun onTypeChange(type: com.example.soillab.data.SampleType) {
        _uiState.update { it.copy(type = type) }
        updateSieveSet(type)
    }

    private fun updateSieveSet(type: com.example.soillab.data.SampleType) {
        val sieveSet = if (type == com.example.soillab.data.SampleType.AGGREGATE) {
            listOf(
                SpecificationLimit(name = "3\"", sieveOpening = 75.0),
                SpecificationLimit(name = "2.5\"", sieveOpening = 63.0),
                SpecificationLimit(name = "2\"", sieveOpening = 50.0),
                SpecificationLimit(name = "1 1/2\"", sieveOpening = 37.5),
                SpecificationLimit(name = "1\"", sieveOpening = 25.0),
                SpecificationLimit(name = "3/4\"", sieveOpening = 19.0),
                SpecificationLimit(name = "1/2\"", sieveOpening = 12.5),
                SpecificationLimit(name = "3/8\"", sieveOpening = 9.5),
                SpecificationLimit(name = "No. 4", sieveOpening = 4.75),
                SpecificationLimit(name = "No. 8", sieveOpening = 2.36),
                SpecificationLimit(name = "No. 10", sieveOpening = 2.00),
                SpecificationLimit(name = "No. 16", sieveOpening = 1.18),
                SpecificationLimit(name = "No. 30", sieveOpening = 0.60),
                SpecificationLimit(name = "No. 40", sieveOpening = 0.425),
                SpecificationLimit(name = "No. 50", sieveOpening = 0.30),
                SpecificationLimit(name = "No. 100", sieveOpening = 0.15),
                SpecificationLimit(name = "No. 200", sieveOpening = 0.075)
            )
        } else {
            listOf(
                SpecificationLimit(name = "3\"", sieveOpening = 75.0),
                SpecificationLimit(name = "2\"", sieveOpening = 50.0),
                SpecificationLimit(name = "1 1/2\"", sieveOpening = 37.5),
                SpecificationLimit(name = "1\"", sieveOpening = 25.0),
                SpecificationLimit(name = "3/4\"", sieveOpening = 19.0),
                SpecificationLimit(name = "3/8\"", sieveOpening = 9.5),
                SpecificationLimit(name = "No. 4", sieveOpening = 4.75),
                SpecificationLimit(name = "No. 10", sieveOpening = 2.00),
                SpecificationLimit(name = "No. 40", sieveOpening = 0.425),
                SpecificationLimit(name = "No. 200", sieveOpening = 0.075)
            )
        }
        _uiState.update { it.copy(limits = sieveSet) }
    }

    fun updateLimit(index: Int, min: Float?, max: Float?) {
        _uiState.update { state ->
            val newList = state.limits.toMutableList()
            if (index in newList.indices) {
                newList[index] = newList[index].copy(
                    minPassing = min ?: 0f,
                    maxPassing = max ?: 100f
                )
            }
            state.copy(limits = newList)
        }
    }

    fun saveSpecification() {
        val state = _uiState.value
        if (state.name.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val spec = Specification(
                id = state.id ?: UUID.randomUUID().toString(),
                userId = userManager.userId ?: "",
                name = state.name,
                limits = state.limits,
                isCustom = true,
                type = state.type
            )
            sieveRepository.saveCustomSpec(spec)
            _uiState.update { it.copy(isSaving = false, isSuccess = true) }
        }
    }

    fun deleteSpecification() {
        val state = _uiState.value
        val specId = state.id ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            val spec = Specification(
                id = specId,
                userId = userManager.userId ?: "",
                name = state.name,
                limits = state.limits,
                isCustom = true,
                type = state.type
            )
            sieveRepository.deleteCustomSpec(spec)
            _uiState.update { it.copy(isDeleting = false, isSuccess = true) }
        }
    }
}
