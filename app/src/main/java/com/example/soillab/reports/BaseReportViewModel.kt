package com.example.soillab.reports

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.project.ProjectDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.ReportSummaryDao
import com.example.soillab.data.ReportSummary
import com.example.soillab.data.TestInfo
import com.example.soillab.project.Borehole
import com.example.soillab.ui.auth.UserManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * Base class for all report ViewModels.
 * Handles common logic for loading, creating, and saving reports.
 *
 * @param T The type of the specific report data class (e.g., SieveAnalysisReport).
 * @param U The type of the UI state data class for the specific report screen.
 */
abstract class BaseReportViewModel<T, U>(
    protected val savedStateHandle: SavedStateHandle,
    protected val userManager: UserManager,
    open protected val projectDao: ProjectDao, 
    open protected val reportDao: ReportDao,
    open protected val reportSummaryDao: ReportSummaryDao
) : ViewModel() {

    protected val currentUserId: String
        get() = userManager.userId ?: ""

    protected val reportId: String = checkNotNull(savedStateHandle["reportId"])
    protected val boreholeId: String = checkNotNull(savedStateHandle["boreholeId"])
    val isNewReport: Boolean = reportId == "new"

    /**
     * A safe version of boreholeId that is null if it's "new", empty, or blank.
     * Use this when creating or updating reports to avoid Foreign Key constraint failures
     * when a report is not linked to a specific borehole.
     */
    protected val safeBoreholeId: String? = if (boreholeId == "new" || boreholeId.isBlank()) null else boreholeId

    private val _borehole = MutableStateFlow<Borehole?>(null)
    val borehole = _borehole.asStateFlow()

    init {
        loadBoreholeInfo()
    }

    private fun loadBoreholeInfo() {
        if (safeBoreholeId != null) {
            viewModelScope.launch {
                _borehole.value = projectDao.getBoreholeById(safeBoreholeId, currentUserId).firstOrNull()
            }
        }
    }

    /**
     * A function to be implemented by child ViewModels to create a ReportSummary
     * from their specific report data.
     */
    protected abstract fun createSummary(report: T): ReportSummary

    /**
     * Central save function.
     * @param report The specific report data to be saved (e.g., an instance of SieveAnalysisReport).
     * @param saveReportAction A suspend function that takes the report and saves it to its specific DAO.
     */
    protected fun executeSave(report: T, saveReportAction: suspend (T) -> Unit) {
        val uid = currentUserId
        // We allow empty UID for local-only guest mode
        viewModelScope.launch {
            try {
                // Step 1: Save the actual detailed report using the provided action.
                saveReportAction(report)

                // Step 2: Create a summary from the report.
                val summary = createSummary(report).copy(userId = uid)

                // Step 3: Save the summary to the central summary table using the dedicated DAO.
                reportSummaryDao.insertReportSummary(summary)
                Log.d("BaseReportVm", "Report saved successfully: '${summary.reportId}', Type: '${summary.testType}'")
            } catch (e: Exception) {
                Log.e("BaseReportVm", "Failed to save report: ${e.localizedMessage}", e)
                // We should ideally have a user-facing error here
            }
        }
    }

    /**
     * A helper function to initialize TestInfo for a new report.
     */
    protected fun createNewTestInfo(sampleNumber: String = ""): TestInfo {
        return TestInfo(
            boreholeId = safeBoreholeId ?: "",
            boreholeNo = _borehole.value?.boreholeName ?: "",
            sampleNo = sampleNumber
            // testDate will be set automatically
        )
    }

    protected fun createReportSummary(
        reportId: String, 
        testType: String, 
        sampleNo: String, 
        testDate: String, 
        summaryText: String,
        boreholeId: String? = null
    ): ReportSummary {
        return ReportSummary(
            reportId = reportId,
            userId = currentUserId,
            boreholeId = boreholeId ?: safeBoreholeId,
            testType = testType,
            sampleNo = sampleNo,
            testDate = testDate,
            testDateLong = System.currentTimeMillis(),
            summaryText = summaryText,
            status = "COMPLETED"
        )
    }
}
