package com.example.soillab.sieveanalysis

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.Borehole
import com.example.soillab.data.Project
import com.example.soillab.data.TestInfo
import com.example.soillab.reports.engine.PdfReportEngine
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.sieveanalysis.repo.SieveRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.UUID
import javax.inject.Inject

data class SieveUiState(
    val testInfo: TestInfo = TestInfo(),
    val parameters: ClassificationParameters = ClassificationParameters(),
    val sieves: List<Sieve> = emptyList(),
    val result: SieveCalculationResult? = null,
    val isLoading: Boolean = false,
    val currentReportId: String? = null,
    val selectedBorehole: Borehole? = null,
    val availableSpecs: List<SieveSpecification> = emptyList(),
    val selectedSpec: SieveSpecification? = null
)

@HiltViewModel
class SieveAnalysisViewModel @Inject constructor(
    private val repository: SieveRepository,
    private val projectRepository: ProjectRepository,
    private val profileDao: OrganizationProfileDao,
    private val pdfEngine: PdfReportEngine,
    private val sieveLogic: SieveLogic,
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val boreholeIdArg: String = savedStateHandle["boreholeId"] ?: ""
    private val reportIdArg: String? = savedStateHandle["reportId"]

    private val _uiState = MutableStateFlow(SieveUiState())
    val uiState: StateFlow<SieveUiState> = _uiState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage = _userMessage.asSharedFlow()

    private val _onRequestBoreholeLink = MutableSharedFlow<Unit>()
    val onRequestBoreholeLink = _onRequestBoreholeLink.asSharedFlow()

    init {
        loadSpecifications()
        setupReactiveCalculation()

        if (!reportIdArg.isNullOrEmpty() && reportIdArg != "new") {
            loadReportForEditing(reportIdArg)
        } else {
            initNewReport()
        }
    }

    private fun loadSpecifications() {
        _uiState.update { it.copy(availableSpecs = sieveLogic.getStandardSpecifications()) }
    }

    @OptIn(FlowPreview::class)
    private fun setupReactiveCalculation() {
        // نراقب أي تغيير في المدخلات (المناخل، البارامترات، المواصفة)
        combine(
            _uiState.map { it.sieves }.distinctUntilChanged(),
            _uiState.map { it.parameters }.distinctUntilChanged(),
            _uiState.map { it.selectedSpec }.distinctUntilChanged()
        ) { sieves, params, spec ->
            Triple(sieves, params, spec)
        }
            .debounce(100L) // تقليل الانتظار لاستجابة أسرع (100ms)
            .onEach { (sieves, params, spec) ->
                // شرط الحساب: وجود وزن كلي > 0
                if (sieves.isNotEmpty() && (params.initialWeight.toDoubleOrNull() ?: 0.0) > 0.0) {
                    calculateInBackground(sieves, params, spec)
                }
            }
            .launchIn(viewModelScope)
    }

    private fun calculateInBackground(sieves: List<Sieve>, params: ClassificationParameters, spec: SieveSpecification?) {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                // استدعاء المنطق الهندسي للحساب
                val result = sieveLogic.calculate(sieves, params, spec)

                // 🛑 النقطة الجوهرية: تحديث "قائمة المناخل" في الـ State بالنسخة المحسوبة (التي تحتوي على %)
                // هذا ما يظهر النسب المئوية في الجدول فوراً
                _uiState.update {
                    it.copy(
                        result = result,
                        sieves = result.sieves // تحديث القائمة بالقيم المحسوبة
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun initNewReport() {
        viewModelScope.launch {
            val borehole = if (boreholeIdArg.isNotEmpty()) projectRepository.getBoreholeById(boreholeIdArg) else null
            _uiState.update {
                it.copy(
                    selectedBorehole = borehole,
                    testInfo = it.testInfo.copy(boreholeNo = borehole?.name ?: ""),
                    sieves = sieveLogic.getSievesForType(SampleType.SOIL),
                    currentReportId = null
                )
            }
        }
    }

    // --- التغيير الديناميكي لنوع العينة ---
    fun onSampleTypeChanged(type: SampleType) {
        if (_uiState.value.parameters.sampleType != type) {
            val newSieves = sieveLogic.getSievesForType(type)
            _uiState.update {
                it.copy(
                    parameters = it.parameters.copy(sampleType = type),
                    sieves = newSieves,
                    selectedSpec = null
                )
            }
        }
    }

    // --- تحديث الأوزان في الجدول ---
    fun onSieveWeightChange(sieveId: String, weight: String) {
        // نقوم بتحديث القيمة المدخلة فقط، ونترك الحساب لـ setupReactiveCalculation
        _uiState.update { s ->
            s.copy(sieves = s.sieves.map { if (it.id == sieveId) it.copy(retainedWeight = weight) else it })
        }
    }

    fun removeSieve(sieve: Sieve) {
        if (!sieve.isPan) {
            _uiState.update { it.copy(sieves = it.sieves.filter { s -> s.id != sieve.id }) }
        }
    }

    fun addSieve(name: String, size: Double) {
        val list = _uiState.value.sieves.toMutableList()
        val panIndex = list.indexOfFirst { it.isPan }
        val newSieve = Sieve(name = name, sizeMm = size)

        if (panIndex != -1) list.add(panIndex, newSieve) else list.add(newSieve)

        // إعادة الترتيب حسب الحجم
        val sortedList = list.sortedByDescending { if (it.isPan) -1.0 else it.sizeMm }
        _uiState.update { it.copy(sieves = sortedList) }
    }

    fun onParameterChange(newParams: ClassificationParameters) {
        _uiState.update { it.copy(parameters = newParams) }
    }

    fun onSpecSelected(spec: SieveSpecification?) {
        _uiState.update { it.copy(selectedSpec = spec) }
    }

    fun loadExampleData() {
        val totalWeight = 1000.0
        val exampleSieves = _uiState.value.sieves.map { s ->
            when (s.sizeMm) {
                19.0 -> s.copy(retainedWeight = "0")
                9.5 -> s.copy(retainedWeight = "50")
                4.75 -> s.copy(retainedWeight = "150")
                2.0 -> s.copy(retainedWeight = "200")
                0.425 -> s.copy(retainedWeight = "300")
                0.075 -> s.copy(retainedWeight = "200")
                0.0 -> s.copy(retainedWeight = "100") // Pan
                else -> s.copy(retainedWeight = "0")
            }
        }
        _uiState.update {
            it.copy(
                parameters = it.parameters.copy(initialWeight = totalWeight.toString(), sampleType = SampleType.AGGREGATE),
                sieves = exampleSieves
            )
        }
    }

    fun saveReport() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val s = _uiState.value
                val r = s.result ?: return@launch
                val report = SieveAnalysisReport(
                    id = s.currentReportId ?: UUID.randomUUID().toString(),
                    boreholeId = s.selectedBorehole?.id ?: boreholeIdArg,
                    testInfo = s.testInfo,
                    parameters = s.parameters,
                    sieves = s.sieves,
                    result = r,
                    selectedSpecId = s.selectedSpec?.id
                )
                repository.saveReport(report)
                _userMessage.emit("Report Saved Successfully")
            } catch (e: Exception) {
                _userMessage.emit("Save Failed: ${e.message}")
            }
        }
    }

    fun exportToPdf(onComplete: (Uri) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val state = _uiState.value
                val result = state.result ?: throw Exception("No results available")
                val borehole = state.selectedBorehole ?: if(boreholeIdArg.isNotEmpty()) projectRepository.getBoreholeById(boreholeIdArg) else null
                val project = if(borehole != null) projectRepository.getProjectById(borehole.projectId) else null
                val finalBorehole = borehole ?: Borehole(name = state.testInfo.boreholeNo.ifEmpty { "N/A" }, projectId = "")
                val finalProject = project ?: Project(name = "General Project", client = "Client")
                val profile = profileDao.getProfile() ?: com.example.soillab.reports.settings.OrganizationProfile()

                val tempFile = File(context.cacheDir, "Sieve_Report_${System.currentTimeMillis()}.pdf")
                pdfEngine.generateSieveReport(
                    project = finalProject,
                    borehole = finalBorehole,
                    result = result,
                    profile = profile,
                    spec = state.selectedSpec,
                    testInfo = state.testInfo,
                    file = tempFile
                )
                val publicUri = saveFileToPublicDownloads(tempFile, "Sieve_Report_${state.testInfo.sampleNo}_${System.currentTimeMillis()}.pdf")
                if (publicUri != null) launch(Dispatchers.Main) { onComplete(publicUri) }
                else launch(Dispatchers.Main) { onError("Failed to save to Downloads") }
            } catch (e: Exception) {
                launch(Dispatchers.Main) { onError(e.message ?: "Export Failed") }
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
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Files.getContentUri("external"), contentValues)
        return uri?.also {
            resolver.openOutputStream(it)?.use { outputStream ->
                FileInputStream(tempFile).use { inputStream -> inputStream.copyTo(outputStream) }
            }
        }
    }

    private fun loadReportForEditing(id: String) {
        viewModelScope.launch {
            repository.getReportById(id)?.let { r ->
                val bh = if (r.boreholeId.isNotEmpty()) projectRepository.getBoreholeById(r.boreholeId) else null
                val spec = _uiState.value.availableSpecs.find { it.id == r.selectedSpecId }
                _uiState.update {
                    it.copy(
                        testInfo = r.testInfo,
                        parameters = r.parameters,
                        sieves = r.sieves,
                        result = r.result,
                        currentReportId = r.id,
                        selectedBorehole = bh,
                        selectedSpec = spec
                    )
                }
            }
        }
    }

    fun requestBoreholeLink() { viewModelScope.launch { _onRequestBoreholeLink.emit(Unit) } }
    fun onBoreholeSelected(bh: Borehole) { _uiState.update { it.copy(selectedBorehole = bh, testInfo = it.testInfo.copy(boreholeNo = bh.name)) } }
    fun onBoreholeUnlink() { _uiState.update { it.copy(selectedBorehole = null, testInfo = it.testInfo.copy(boreholeNo = "")) } }
    fun onTestInfoChange(newInfo: TestInfo) { _uiState.update { it.copy(testInfo = newInfo) } }
}