package com.example.soillab.asphalt.jmf

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.asphalt.common.*
import com.example.soillab.asphalt.repo.AsphaltRepository
import com.example.soillab.asphalt.reporting.JmfPdfRenderer
import com.example.soillab.R
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.util.RewardedAdManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.*
import javax.inject.Inject

data class JmfUiState(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val mixType: String = "AC-19",
    val targetAc: String = "4.5",
    val gsb: String = "2.650",
    val gsa: String = "2.750",
    val bitumenGs: String = "1.030",
    val targetGmm: String = "2.450",
    val gradation: List<JmfGradationPoint> = emptyList(),
    
    val selectedTab: Int = 0,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val aiInsights: String = ""
)

@HiltViewModel
class MixDesignViewModel @Inject constructor(
    private val asphaltRepository: AsphaltRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfRenderer: JmfPdfRenderer,
    private val userManager: UserManager,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(JmfUiState())
    val uiState = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    private val jmfId: String = savedStateHandle["jmfId"] ?: "new"

    init {
        loadJmf()
    }

    private fun loadJmf() {
        if (jmfId != "new") {
            viewModelScope.launch {
                _uiState.update { it.copy(isLoading = true) }
                val jmf = asphaltRepository.getMixDesignById(jmfId)
                if (jmf != null) {
                    _uiState.update { 
                        it.copy(
                            id = jmf.id,
                            name = jmf.name,
                            mixType = jmf.mixType,
                            targetAc = jmf.targetAsphaltContent.toString(),
                            gsb = jmf.gsb.toString(),
                            gsa = jmf.gsa.toString(),
                            bitumenGs = jmf.bitumenGs.toString(),
                            targetGmm = jmf.targetGmm.toString(),
                            gradation = jmf.gradation,
                            isLoading = false
                        )
                    }
                    generateAiInsights()
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _userMessage.emit("JMF not found")
                }
            }
        }
    }

    fun onNameChange(v: String) { _uiState.update { it.copy(name = v) } }
    fun onMixTypeChange(v: String) { _uiState.update { it.copy(mixType = v) } }
    fun onAcChange(v: String) { _uiState.update { it.copy(targetAc = v) } }
    fun onGsbChange(v: String) { _uiState.update { it.copy(gsb = v) } }
    fun onGsaChange(v: String) { _uiState.update { it.copy(gsa = v) } }
    fun onBitumenGsChange(v: String) { _uiState.update { it.copy(bitumenGs = v) } }
    fun onTargetGmmChange(v: String) { _uiState.update { it.copy(targetGmm = v) } }

    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
        if (index == 2) generateAiInsights()
    }

    fun addGradationPoint(sieveName: String, sizeMm: Double) {
        val newPoint = JmfGradationPoint(sizeMm, sieveName, 100.0, 90.0, 100.0)
        _uiState.update { it.copy(gradation = (it.gradation + newPoint).sortedByDescending { p -> p.sieveSizeMm }) }
    }

    fun removeGradationPoint(point: JmfGradationPoint) {
        _uiState.update { it.copy(gradation = it.gradation.filter { p -> p != point }) }
    }

    fun updateGradationPoint(old: JmfGradationPoint, updated: JmfGradationPoint) {
        _uiState.update { state ->
            val newList = state.gradation.map { if (it == old) updated else it }
            state.copy(gradation = newList)
        }
    }

    private fun generateAiInsights() {
        val state = _uiState.value
        val insights = StringBuilder()
        insights.append("AI Engineering Review of ${state.name}:\n\n")
        
        val ac = state.targetAc.toDoubleOrNull() ?: 0.0
        if (ac < 4.0) insights.append("⚠️ Binder content is relatively low. Ensure aggregate packing is optimal for durability.\n")
        
        val gsb = state.gsb.toDoubleOrNull() ?: 0.0
        val gsa = state.gsa.toDoubleOrNull() ?: 0.0
        if (gsb > gsa && gsa > 0) insights.append("❌ Physical Impossibility: Bulk Gsb cannot be higher than Apparent Gsa.\n")
        
        _uiState.update { it.copy(aiInsights = insights.toString()) }
    }

    fun saveJmf() {
        val state = _uiState.value
        if (state.name.isBlank()) {
            viewModelScope.launch { _userMessage.emit("Name is required") }
            return
        }

        val jmf = AsphaltMixDesign(
            id = state.id,
            userId = userManager.userId ?: "",
            name = state.name,
            mixType = state.mixType,
            targetAsphaltContent = state.targetAc.toDoubleOrNull() ?: 4.5,
            gsb = state.gsb.toDoubleOrNull() ?: 2.650,
            gsa = state.gsa.toDoubleOrNull() ?: 2.750,
            bitumenGs = state.bitumenGs.toDoubleOrNull() ?: 1.030,
            targetGmm = state.targetGmm.toDoubleOrNull() ?: 2.450,
            gradation = state.gradation,
            updatedAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            try {
                asphaltRepository.saveMixDesign(jmf)
                _userMessage.emit(context.getString(R.string.success_report_saved))
            } catch (e: Exception) {
                _userMessage.emit("${context.getString(R.string.error_saving_report)}: ${e.localizedMessage}")
            }
        }
    }

    fun exportPdf(activity: Activity, onComplete: (Uri?) -> Unit) {
        RewardedAdManager.showAd(activity) {
            viewModelScope.launch {
                _uiState.update { it.copy(isExporting = true) }
                try {
                    val state = _uiState.value
                    val jmf = AsphaltMixDesign(
                        id = state.id,
                        userId = userManager.userId ?: "",
                        name = state.name,
                        mixType = state.mixType,
                        targetAsphaltContent = state.targetAc.toDoubleOrNull() ?: 4.5,
                        gsb = state.gsb.toDoubleOrNull() ?: 2.650,
                        gsa = state.gsa.toDoubleOrNull() ?: 2.750,
                        bitumenGs = state.bitumenGs.toDoubleOrNull() ?: 1.030,
                        targetGmm = state.targetGmm.toDoubleOrNull() ?: 2.450,
                        gradation = state.gradation
                    )
                    
                    val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()
                    val tempFile = File(activity.cacheDir, "JMF_${jmf.id}.pdf")
                    
                    withContext(Dispatchers.IO) {
                        pdfRenderer.generate(jmf, profile, null, tempFile)
                    }
                    
                    val publicUri = saveFileToPublicDownloads(tempFile, "JMF_Report_${jmf.name}.pdf")
                    if (publicUri != null) {
                        onComplete(publicUri)
                        _userMessage.emit("JMF Report Exported")
                    } else {
                        onComplete(null)
                    }
                } catch (e: Exception) {
                    _userMessage.emit("Export Error: ${e.localizedMessage}")
                    onComplete(null)
                } finally {
                    _uiState.update { it.copy(isExporting = false) }
                }
            }
        }
    }

    private fun saveFileToPublicDownloads(tempFile: File, fileName: String): Uri? {
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/SoilLab")
            }
        }
        return context.contentResolver.insert(MediaStore.Files.getContentUri("external"), contentValues)?.also { uri ->
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                FileInputStream(tempFile).use { it.copyTo(outputStream) }
            }
        }
    }
}
