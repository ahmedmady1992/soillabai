package com.soilmaster.lab.asphalt.batching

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
import com.soilmaster.lab.asphalt.common.AsphaltDao
import com.soilmaster.lab.asphalt.reporting.AsphaltReportingFacade
import com.soilmaster.lab.data.TestInfo
import com.soilmaster.lab.project.Borehole
import com.soilmaster.lab.project.Project
import com.soilmaster.lab.project.ProjectDao
import com.soilmaster.lab.reports.settings.OrganizationProfileDao
import com.soilmaster.lab.ui.auth.UserManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import javax.inject.Inject

data class AsphaltBatchFractionUiState(
    val testId: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val testInfo: TestInfo = TestInfo(),
    val presetType: String = "MARSHALL_4",
    val singleSpecimenWeightG: String = "1200.0",
    val numberOfSpecimens: String = "1",
    val bitumenPercent: String = "5.0",
    val fractions: List<AsphaltBatchSieveFraction> = defaultSieveFractions(),
    val notes: String = "",
    val isLoading: Boolean = false,
    val userMessage: String? = null
) {
    val singleWeightNum: Double get() = singleSpecimenWeightG.toDoubleOrNull() ?: 1200.0
    val numSpecimensNum: Int get() = numberOfSpecimens.toIntOrNull() ?: 1
    val bitumenPercentNum: Double get() = bitumenPercent.toDoubleOrNull() ?: 5.0

    val totalBatchWeightG: Double get() = singleWeightNum * numSpecimensNum
    val totalBitumenG: Double get() = totalBatchWeightG * (bitumenPercentNum / 100.0)
    val totalAggregateG: Double get() = totalBatchWeightG - totalBitumenG
    val singleAggregateG: Double get() = singleWeightNum * (1.0 - (bitumenPercentNum / 100.0))

    val sumPercentRetained: Double get() = fractions.sumOf { it.percentRetained }
    val isValidSum: Boolean get() = Math.abs(sumPercentRetained - 100.0) < 0.1
}

fun defaultSieveFractions(): List<AsphaltBatchSieveFraction> {
    val defaultSieves = listOf(
        "1 1/2\" (37.5 mm)" to 37.5,
        "1\" (25.0 mm)" to 25.0,
        "3/4\" (19.0 mm)" to 19.0,
        "1/2\" (12.5 mm)" to 12.5,
        "3/8\" (9.5 mm)" to 9.5,
        "No. 4 (4.75 mm)" to 4.75,
        "No. 8 (2.36 mm)" to 2.36,
        "No. 16 (1.18 mm)" to 1.18,
        "No. 30 (0.600 mm)" to 0.600,
        "No. 50 (0.300 mm)" to 0.300,
        "No. 80 (0.180 mm)" to 0.180,
        "No. 100 (0.150 mm)" to 0.150,
        "No. 200 (0.075 mm)" to 0.075,
        "Pan" to 0.0
    )
    return defaultSieves.map { (name, size) ->
        AsphaltBatchSieveFraction(
            sieveId = UUID.randomUUID().toString(),
            sieveName = name,
            sieveSizeMm = size,
            percentRetained = 0.0
        )
    }
}

@HiltViewModel
class AsphaltBatchFractionViewModel @Inject constructor(
    private val asphaltDao: AsphaltDao,
    private val projectDao: ProjectDao,
    private val organizationProfileDao: OrganizationProfileDao,
    private val userManager: UserManager,
    private val reportingFacade: AsphaltReportingFacade,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val currentUserId: String get() = userManager.userId ?: ""

    private val _uiState = MutableStateFlow(AsphaltBatchFractionUiState())
    val uiState: StateFlow<AsphaltBatchFractionUiState> = _uiState.asStateFlow()

    init {
        val boreholeIdParam: String? = savedStateHandle["boreholeId"]
        val testIdParam: String? = savedStateHandle["reportId"]

        viewModelScope.launch {
            if (!testIdParam.isNullOrBlank() && testIdParam != "new") {
                loadTest(testIdParam)
            } else {
                _uiState.update {
                    it.copy(
                        boreholeId = if (boreholeIdParam != "new") boreholeIdParam else null,
                        testInfo = TestInfo(sampleNo = "BATCH-${System.currentTimeMillis() % 10000}")
                    )
                }
                recalculateFractions()
            }
        }
    }

    private suspend fun loadTest(testId: String) {
        val test = asphaltDao.getBatchFractionTestById(testId, currentUserId) ?: return
        // Ensure fractions have sieveId if loaded from old DB records
        val loadedFractions = test.fractions.map { f ->
            if (f.sieveId.isBlank()) f.copy(sieveId = UUID.randomUUID().toString()) else f
        }
        _uiState.update {
            it.copy(
                testId = test.testId,
                boreholeId = test.boreholeId,
                testInfo = test.testInfo,
                presetType = test.presetType,
                singleSpecimenWeightG = test.singleSpecimenWeightG.toString(),
                numberOfSpecimens = test.numberOfSpecimens.toString(),
                bitumenPercent = test.bitumenPercent.toString(),
                fractions = loadedFractions,
                notes = test.notes
            )
        }
    }

    fun selectPreset(preset: String) {
        val weight = when (preset) {
            "MARSHALL_4" -> "1200.0"
            "MARSHALL_6" -> "4050.0"
            "RICE_GMM" -> "2000.0"
            "EXTRACTION" -> "1500.0"
            else -> _uiState.value.singleSpecimenWeightG
        }
        _uiState.update { it.copy(presetType = preset, singleSpecimenWeightG = weight) }
        recalculateFractions()
    }

    fun updateSingleWeight(weightStr: String) {
        _uiState.update { it.copy(singleSpecimenWeightG = weightStr) }
        recalculateFractions()
    }

    fun updateNumberOfSpecimens(nStr: String) {
        _uiState.update { it.copy(numberOfSpecimens = nStr) }
        recalculateFractions()
    }

    fun updateBitumenPercent(pctStr: String) {
        _uiState.update { it.copy(bitumenPercent = pctStr) }
        recalculateFractions()
    }

    fun updateFractionRetained(sieveId: String, pctStr: String) {
        val pct = pctStr.toDoubleOrNull() ?: 0.0
        val currentList = _uiState.value.fractions.map { frac ->
            if (frac.sieveId == sieveId) frac.copy(percentRetained = pct) else frac
        }
        _uiState.update { it.copy(fractions = currentList) }
        recalculateFractions()
    }

    fun addSieve(name: String, sizeMm: Double) {
        if (sizeMm < 0 && !name.contains("Pan", true)) return
        val currentList = _uiState.value.fractions.toMutableList()
        val newFraction = AsphaltBatchSieveFraction(
            sieveId = UUID.randomUUID().toString(),
            sieveName = name,
            sieveSizeMm = sizeMm,
            percentRetained = 0.0
        )
        currentList.add(newFraction)
        val sorted = currentList.sortedWith(compareByDescending<AsphaltBatchSieveFraction> { if (it.sieveName.contains("Pan", true) || it.sieveSizeMm == 0.0) -1.0 else it.sieveSizeMm })
        _uiState.update { it.copy(fractions = sorted) }
        recalculateFractions()
    }

    fun removeSieve(sieveId: String) {
        val currentList = _uiState.value.fractions.filter { it.sieveId != sieveId }
        _uiState.update { it.copy(fractions = currentList) }
        recalculateFractions()
    }

    fun resetToDefaultSieves() {
        _uiState.update { it.copy(fractions = defaultSieveFractions()) }
        recalculateFractions()
    }

    fun updateNotes(notesStr: String) {
        _uiState.update { it.copy(notes = notesStr) }
    }

    private fun recalculateFractions() {
        val state = _uiState.value
        val singleAggG = state.singleAggregateG
        val numSpecimens = state.numSpecimensNum

        var runCumulSingleG = 0.0
        var runCumulTotalG = 0.0

        val updatedFractions = state.fractions.map { frac ->
            val indSingleG = if (frac.sieveName.contains("Pan", true) || frac.sieveSizeMm == 0.0) {
                // Pan retained weight or calculation
                singleAggG * (frac.percentRetained / 100.0)
            } else {
                singleAggG * (frac.percentRetained / 100.0)
            }
            runCumulSingleG += indSingleG
            val indTotalG = indSingleG * numSpecimens
            runCumulTotalG += indTotalG

            frac.copy(
                individualWeightG = Math.round(indSingleG * 10.0) / 10.0,
                cumulativeWeightG = Math.round(runCumulSingleG * 10.0) / 10.0,
                totalBatchCumulativeWeightG = Math.round(runCumulTotalG * 10.0) / 10.0
            )
        }

        _uiState.update { it.copy(fractions = updatedFractions) }
    }

    fun saveTest(onComplete: (() -> Unit)? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val state = _uiState.value

            val cleanBoreholeId = if (state.boreholeId.isNullOrBlank() || state.boreholeId == "new") null else state.boreholeId

            val testEntity = AsphaltBatchFractionTest(
                testId = state.testId,
                userId = currentUserId,
                boreholeId = cleanBoreholeId,
                testInfo = state.testInfo,
                presetType = state.presetType,
                singleSpecimenWeightG = state.singleWeightNum,
                numberOfSpecimens = state.numSpecimensNum,
                bitumenPercent = state.bitumenPercentNum,
                fractions = state.fractions,
                notes = state.notes
            )

            asphaltDao.insertBatchFractionTest(testEntity)
            _uiState.update { it.copy(isLoading = false, userMessage = "تم حفظ بيانات الأوزان والمناخل بنجاح") }
            onComplete?.invoke()
        }
    }

    fun exportPdf(activity: Activity) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val state = _uiState.value
                saveTest()

                val project = state.boreholeId?.let { projectDao.getProjectById(it, currentUserId).firstOrNull() }
                    ?: Project(projectName = "Asphalt Batch Prep", clientName = "SoilMaster Lab", location = "Site Laboratory")
                val borehole = state.boreholeId?.let { projectDao.getBoreholeById(it, currentUserId).firstOrNull() }
                    ?: Borehole(boreholeName = "Batch Sample", depth = 1.0, latitude = 0.0, longitude = 0.0, projectId = project.id)

                val profile = organizationProfileDao.getProfile() ?: com.soilmaster.lab.reports.settings.OrganizationProfile()
                val tempFile = File.createTempFile("asphalt_batch_${state.testId}_", ".pdf", activity.cacheDir)

                val testEntity = AsphaltBatchFractionTest(
                    testId = state.testId,
                    userId = currentUserId,
                    boreholeId = state.boreholeId,
                    testInfo = state.testInfo,
                    presetType = state.presetType,
                    singleSpecimenWeightG = state.singleWeightNum,
                    numberOfSpecimens = state.numSpecimensNum,
                    bitumenPercent = state.bitumenPercentNum,
                    fractions = state.fractions,
                    notes = state.notes
                )

                reportingFacade.batch.generate(project, borehole, testEntity, profile, null, tempFile)
                saveFileToPublicDownloads(activity, tempFile, "Asphalt_Batch_Fractions_${state.testInfo.sampleNo}.pdf")
                _uiState.update { it.copy(isLoading = false, userMessage = "تم تصدير تقرير أوزان الخلطة بنجاح") }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, userMessage = "خطأ في التصدير: ${e.localizedMessage}") }
            }
        }
    }

    private suspend fun saveFileToPublicDownloads(context: Context, sourceFile: File, fileName: String): Uri? = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { output ->
                    FileInputStream(sourceFile).use { input -> input.copyTo(output) }
                }
                uri
            } else null
        } else {
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val destFile = File(downloadsDir, fileName)
            FileInputStream(sourceFile).use { input -> destFile.outputStream().use { output -> input.copyTo(output) } }
            Uri.fromFile(destFile)
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }
}
