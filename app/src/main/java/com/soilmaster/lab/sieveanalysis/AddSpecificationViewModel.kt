package com.soilmaster.lab.sieveanalysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.soilmaster.lab.data.Specification
import com.soilmaster.lab.data.SpecificationLimit
import com.soilmaster.lab.sieveanalysis.repo.SieveRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AddSpecificationViewModel @Inject constructor(
    private val sieveRepository: SieveRepository
) : ViewModel() {

    fun saveCustomSpecification(name: String, limits: List<SpecLimit>) {
        viewModelScope.launch {
            val customSpec = Specification(
                name = name,
                limits = limits.map {
                    SpecificationLimit(
                        sieveOpening = it.sizeMm,
                        minPassing = it.minPassing.toFloat(),
                        maxPassing = it.maxPassing.toFloat()
                    )
                },
                isCustom = true
            )
            sieveRepository.saveCustomSpec(customSpec)
        }
    }
}
