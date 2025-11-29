package com.example.soillab.ui.developer

import androidx.lifecycle.ViewModel
import com.example.soillab.BuildConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

@HiltViewModel
class DeveloperInfoViewModel @Inject constructor() : ViewModel() {

    private val _state = MutableStateFlow(DeveloperInfoState())
    val state: StateFlow<DeveloperInfoState> = _state.asStateFlow()

    init {
        // Load app version dynamically
        val versionName = BuildConfig.VERSION_NAME
        _state.update { 
            it.copy(version = versionName)
        }
    }
}
