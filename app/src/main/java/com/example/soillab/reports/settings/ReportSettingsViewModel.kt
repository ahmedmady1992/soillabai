package com.example.soillab.reports.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.SoilLabDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

@HiltViewModel
class ReportSettingsViewModel @Inject constructor(
    private val database: SoilLabDatabase,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrganizationProfile())
    val uiState = _uiState.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message = _message.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch(Dispatchers.IO) {
            val settings = database.organizationProfileDao().getProfileFlow().firstOrNull()
            if (settings != null) {
                _uiState.value = settings
            }
        }
    }

    // --- تحديث النصوص ---
    fun updateClientInfo(name: String, title: String) {
        _uiState.value = _uiState.value.copy(clientName = name, clientTitle = title)
    }

    fun updateConsultantInfo(name: String, title: String) {
        _uiState.value = _uiState.value.copy(consultantName = name, consultantTitle = title)
    }

    fun updateContractorInfo(name: String, title: String) {
        _uiState.value = _uiState.value.copy(contractorName = name, contractorTitle = title)
    }

    // --- تحديث الصور (مع النسخ للذاكرة الداخلية) ---
    fun updateLogo(uri: Uri?, type: LogoType) {
        if (uri == null) return

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // ننسخ الصورة لملف داخلي لضمان بقائها
                val fileName = "logo_${type.name.lowercase()}.png"
                val destFile = File(context.filesDir, fileName)

                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }

                val savedUri = Uri.fromFile(destFile).toString()

                _uiState.value = when(type) {
                    LogoType.CLIENT -> _uiState.value.copy(clientLogoUri = savedUri)
                    LogoType.CONSULTANT -> _uiState.value.copy(consultantLogoUri = savedUri)
                    LogoType.CONTRACTOR -> _uiState.value.copy(contractorLogoUri = savedUri)
                }
            } catch (e: Exception) {
                _message.value = "Error saving image: ${e.message}"
            }
        }
    }

    fun saveSettings() {
        viewModelScope.launch(Dispatchers.IO) {
            database.organizationProfileDao().insertOrUpdate(_uiState.value)
            _message.value = "Settings Saved Successfully / تم الحفظ بنجاح"
        }
    }

    fun clearMessage() { _message.value = null }
}

enum class LogoType { CLIENT, CONSULTANT, CONTRACTOR }