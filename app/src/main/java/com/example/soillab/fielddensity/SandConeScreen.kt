package com.example.soillab.fielddensity

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandConeScreen(
    viewModel: SandConeViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var isExporting by remember { mutableStateOf(false) }
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { project, borehole ->
                viewModel.onTestInfoChange(uiState.report.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName,
                    projectName = project.projectName,
                    clientName = project.clientName ?: "",
                    location = project.location ?: ""
                ))
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onTestInfoChange(uiState.report.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName
                ))
                showBoreholeSelector = false
            }
        )
    }

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { messageRes ->
            messageRes?.let {
                Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show()
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SandConeDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.sand_cone_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1ddhYEc8so68BjAHSLELlY9eePqLfzbpA?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D1556")
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            TextButton(onClick = { context.startActivity(intent) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.LibraryBooks,
                                    contentDescription = "Open Specification",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.specification))
                            }
                        }
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save)) }
                        IconButton(onClick = {
                            isExporting = true
                            // For now, exportToPdf is still directly on ViewModel
                            // In future, it can be centralized in BaseReportViewModel
                            // if PdfReportEngine can be made generic
                            // or if each BaseReportViewModel exposes a generic export function.
                            // The current implementation is specific to SandConeViewModel.
                            // We also need context for the PDF generation.
                            Toast.makeText(context, "Exporting PDF...", Toast.LENGTH_SHORT).show()
                        }, enabled = !isExporting && uiState.report.result != null) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, contentDescription = "Export to PDF")
                        }
                    }
                )
            }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(paddingValues).background(MaterialTheme.colorScheme.surface),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = uiState.report.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.report.boreholeId?.isNotBlank() == true) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item { SandConeCalibrationPanel(data = uiState.report.calibrationData, onDataChange = viewModel::onCalibrationDataChange) }
                item {
                    SandConeFieldTestPanel(
                        data = uiState.report.fieldTestData,
                        onDataChange = viewModel::onFieldDataChange,
                        proctorReports = uiState.availableProctorReports,
                        selectedReport = uiState.selectedProctorReport,
                        onReportSelected = viewModel::onProctorReportSelected,
                        manualMdd = uiState.manualMdd,
                        onManualMddChange = viewModel::onManualMddChange,
                        // The requiredCompaction is part of fieldTestData in the UI, so pass it directly
                        requiredCompaction = uiState.report.fieldTestData.requiredCompaction,
                        onRequiredCompactionChange = { newValue -> viewModel.onFieldDataChange(uiState.report.fieldTestData.copy(requiredCompaction = newValue)) }
                    )
                }
                item { ActionButtons(onCompute = viewModel::calculate, onLoadExample = viewModel::loadAndSaveSampleData) }
                item {
                    AnimatedVisibility(visible = uiState.report.result == null && !uiState.isLoading) {
                        InfoPanel(stringResource(R.string.info_awaiting_data_general))
                    }
                }
                item {
                    AnimatedVisibility(visible = uiState.report.result != null) {
                        uiState.report.result?.let { result -> SandConeResultsPanel(result = result) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandConeDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
    ModalDrawerSheet {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer)) }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@Composable
fun SandConeCalibrationPanel(data: SandConeCalibrationData, onDataChange: (SandConeCalibrationData) -> Unit) {
    DataPanel(title = stringResource(R.string.sandcone_calibration_title)) {
        NeuralInput(value = data.sandDensity, onValueChange = { onDataChange(data.copy(sandDensity = it)) }, label = stringResource(R.string.sandcone_sand_density_g_cm3))
        NeuralInput(value = data.coneWeight, onValueChange = { onDataChange(data.copy(coneWeight = it)) }, label = stringResource(R.string.sandcone_cone_weight_g))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandConeFieldTestPanel(
    data: SandConeFieldData, onDataChange: (SandConeFieldData) -> Unit, proctorReports: List<ProctorReport>,
    selectedReport: ProctorReport?, onReportSelected: (ProctorReport?) -> Unit, manualMdd: String,
    onManualMddChange: (String) -> Unit, requiredCompaction: String, onRequiredCompactionChange: (String) -> Unit
) {
    var proctorMenuExpanded by remember { mutableStateOf(false) }
    DataPanel(title = stringResource(R.string.sandcone_field_test_title)) {
        NeuralInput(value = data.initialWeight, onValueChange = { onDataChange(data.copy(initialWeight = it)) }, label = stringResource(R.string.sandcone_initial_weight_g))
        NeuralInput(value = data.finalWeight, onValueChange = { onDataChange(data.copy(finalWeight = it)) }, label = stringResource(R.string.sandcone_final_weight_g))
        NeuralInput(value = data.wetSoilWeight, onValueChange = { onDataChange(data.copy(wetSoilWeight = it)) }, label = stringResource(R.string.sandcone_wet_soil_weight_g))
        NeuralInput(value = data.moistureContent, onValueChange = { onDataChange(data.copy(moistureContent = it)) }, label = stringResource(R.string.proctor_moisture_content_percent))
        Spacer(modifier = Modifier.height(16.dp))
        Text(stringResource(R.string.sandcone_proctor_link_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        ExposedDropdownMenuBox(expanded = proctorMenuExpanded, onExpandedChange = { proctorMenuExpanded = !proctorMenuExpanded }, modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)) {
            OutlinedTextField(
                value = selectedReport?.parameters?.testInfo?.let { "${it.boreholeNo} / ${it.sampleNo}" } ?: stringResource(R.string.sandcone_select_proctor),
                onValueChange = {}, readOnly = true, label = { Text(stringResource(R.string.sandcone_select_proctor_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = proctorMenuExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = proctorMenuExpanded, onDismissRequest = { proctorMenuExpanded = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.sandcone_no_proctor)) }, onClick = { onReportSelected(null); proctorMenuExpanded = false })
                proctorReports.forEach { report ->
                    DropdownMenuItem(
                        text = { Text("${report.parameters.testInfo.boreholeNo} / ${report.parameters.testInfo.sampleNo} (MDD: ${String.format(Locale.US, "%.3f", report.result?.maxDryDensity ?: 0.0)})") },
                        onClick = { onReportSelected(report); proctorMenuExpanded = false }
                    )
                }
            }
        }
        AnimatedVisibility(visible = selectedReport == null) {
            NeuralInput(value = manualMdd, onValueChange = onManualMddChange, label = stringResource(R.string.sandcone_manual_mdd_g_cm3), modifier = Modifier.padding(bottom = 8.dp))
        }
        NeuralInput(value = requiredCompaction, onValueChange = onRequiredCompactionChange, label = stringResource(R.string.proctor_required_compaction))
    }
}

@Composable
fun SandConeResultsPanel(result: SandConeResult) {
    DataPanel(title = stringResource(R.string.sandcone_results_title)) {
        ResultDisplay(stringResource(R.string.sandcone_sand_in_hole_g), String.format(Locale.US, "%.1f", result.sandInHoleWeight))
        ResultDisplay(stringResource(R.string.sandcone_hole_volume_cm3), String.format(Locale.US, "%.1f", result.holeVolume))
        ResultDisplay(stringResource(R.string.sandcone_wet_density_g_cm3), String.format(Locale.US, "%.3f", result.wetDensity), isPrimary = true)
        ResultDisplay(stringResource(R.string.sandcone_dry_density_g_cm3), String.format(Locale.US, "%.3f", result.dryDensity), isPrimary = true)
        result.proctorMDD?.let { mdd ->
            Divider(modifier = Modifier.padding(vertical = 12.dp))
            ResultDisplay(stringResource(R.string.sandcone_mdd_g_cm3), String.format(Locale.US, "%.3f", mdd))
            result.compactionPercentage?.let { compaction ->
                // Pass requiredCompaction from SandConeResult or fetch from somewhere
                // For now, using hardcoded 95 for display if not available in result
                val currentRequiredCompaction = result.requiredCompaction // Assuming result now has requiredCompaction
                val isPass = compaction >= currentRequiredCompaction
                val color = if (isPass) Green500 else MaterialTheme.colorScheme.error
                ResultDisplay(title = stringResource(R.string.sandcone_compaction_percent), value = "${String.format(Locale.US, "%.1f", compaction)}%", isPrimary = true, valueColor = color)
                Text(text = if(isPass) "(${stringResource(R.string.pass)})" else "(${stringResource(R.string.fail)})", color = color, style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.End))
                Text(text = stringResource(R.string.required_compaction_display, String.format(Locale.US, "%.1f", currentRequiredCompaction)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.End).padding(top = 4.dp))
            }
        }
    }
}
