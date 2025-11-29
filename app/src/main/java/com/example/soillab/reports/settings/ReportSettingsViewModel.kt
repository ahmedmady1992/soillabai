package com.example.soillab.reports.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.SoilLabDatabase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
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
            database.organizationProfileDao().getProfileFlow().collectLatest { profile ->
                if (profile != null) {
                    _uiState.value = profile
                }
            }
        }
    }

    fun updateInfo(
        clientName: String = _uiState.value.clientName,
        clientTitle: String = _uiState.value.clientTitle,
        consultantName: String = _uiState.value.consultantName,
        consultantTitle: String = _uiState.value.consultantTitle,
        contractorName: String = _uiState.value.contractorName,
        contractorTitle: String = _uiState.value.contractorTitle,
        reportTitle: String = _uiState.value.reportMainTitle,
        reportSubTitle: String = _uiState.value.reportSubTitle
    ) {
        _uiState.update {
            it.copy(
                clientName = clientName, clientTitle = clientTitle,
                consultantName = consultantName, consultantTitle = consultantTitle,
                contractorName = contractorName, contractorTitle = contractorTitle,
                reportMainTitle = reportTitle, reportSubTitle = reportSubTitle
            )
        }
    }

    fun updateLogo(uri: Uri?, type: LogoType) {
        if (uri == null) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // حفظ الصورة في ملفات التطبيق الخاصة لضمان استمراريتها
                val fileName = "logo_${type.name.lowercase()}.png"
                val destFile = File(context.filesDir, fileName)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output -> input.copyTo(output) }
                }
                val savedUri = Uri.fromFile(destFile).toString()

                _uiState.update {
                    when(type) {
                        LogoType.CLIENT -> it.copy(clientLogoUri = savedUri)
                        LogoType.CONSULTANT -> it.copy(consultantLogoUri = savedUri)
                        LogoType.CONTRACTOR -> it.copy(contractorLogoUri = savedUri)
                    }
                }
            } catch (e: Exception) {
                _message.value = "Error saving image: ${e.message}"
            }
        }
    }

    fun saveSettings() {
        viewModelScope.launch(Dispatchers.IO) {
            database.organizationProfileDao().insertOrUpdate(_uiState.value)
            _message.value = "تم الحفظ بنجاح"
        }
    }

    fun clearMessage() { _message.value = null }
}

enum class LogoType { CLIENT, CONSULTANT, CONTRACTOR }