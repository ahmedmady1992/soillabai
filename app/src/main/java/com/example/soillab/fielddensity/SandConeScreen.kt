package com.example.soillab.fielddensity

import android.app.Activity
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
import com.example.soillab.proctor.ProctorTestWithDetails
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import com.example.soillab.util.RewardedAdManager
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
                viewModel.onBoreholeSelected(project, borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                // When a borehole is created, it's implicitly part of the current project
                projectViewModel.uiState.value.currentProject?.let { currentProject ->
                    viewModel.onBoreholeSelected(currentProject, borehole)
                }
                showBoreholeSelector = false
            }
        )
    }

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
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
                testInfo = uiState.testInfo,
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
                            val activity = context as Activity
                            RewardedAdManager.showAd(activity) {
                                isExporting = true
                                viewModel.exportToPdf(
                                    onComplete = { uri ->
                                        isExporting = false
                                        val pdfIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        }
                                        context.startActivity(pdfIntent)
                                    },
                                    onError = { msg ->
                                        isExporting = false
                                        scope.launch { Toast.makeText(context, "Error: $msg", Toast.LENGTH_LONG).show() }
                                    }
                                )
                            }
                        }, enabled = !isExporting && uiState.result != null) {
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
                            value = uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.boreholeId != null) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item { SandConeCalibrationPanel(data = uiState.calibrationData, onDataChange = viewModel::onCalibrationDataChange) }
                item {
                    SandConeFieldTestPanel(
                        data = uiState.fieldTestData,
                        onDataChange = viewModel::onFieldDataChange,
                        proctorTests = uiState.availableProctorTests,
                        selectedTest = uiState.selectedProctorTest,
                        onTestSelected = viewModel::onProctorTestSelected,
                        manualMdd = uiState.manualMdd,
                        onManualMddChange = viewModel::onManualMddChange,
                        requiredCompaction = uiState.fieldTestData.requiredCompaction,
                        onRequiredCompactionChange = { newValue -> viewModel.onFieldDataChange(uiState.fieldTestData.copy(requiredCompaction = newValue)) }
                    )
                }
                item { ActionButtons(onCompute = viewModel::calculate, onLoadExample = viewModel::loadExampleData) }
                item {
                    AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                        InfoPanel(stringResource(R.string.info_awaiting_data_general))
                    }
                }
                item {
                    AnimatedVisibility(visible = uiState.result != null) {
                        uiState.result?.let { result -> SandConeResultsPanel(result = result, requiredCompaction = uiState.fieldTestData.requiredCompaction.toDoubleOrNull() ?: 95.0) }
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
    data: SandConeFieldData, onDataChange: (SandConeFieldData) -> Unit, proctorTests: List<ProctorTestWithDetails>,
    selectedTest: ProctorTestWithDetails?, onTestSelected: (ProctorTestWithDetails?) -> Unit, manualMdd: String,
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
                value = selectedTest?.test?.testInfo?.let { "${it.boreholeNo} / ${it.sampleNo}" } ?: stringResource(R.string.sandcone_select_proctor),
                onValueChange = {}, readOnly = true, label = { Text(stringResource(R.string.sandcone_select_proctor_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = proctorMenuExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = proctorMenuExpanded, onDismissRequest = { proctorMenuExpanded = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.sandcone_no_proctor)) }, onClick = { onTestSelected(null); proctorMenuExpanded = false })
                proctorTests.forEach { proctor ->
                    DropdownMenuItem(
                        text = { Text("${proctor.test.testInfo.boreholeNo} / ${proctor.test.testInfo.sampleNo} (MDD: ${String.format(Locale.US, "%.3f", proctor.result?.maxDryDensity ?: 0.0)})") },
                        onClick = { onTestSelected(proctor); proctorMenuExpanded = false }
                    )
                }
            }
        }
        AnimatedVisibility(visible = selectedTest == null) {
            NeuralInput(value = manualMdd, onValueChange = onManualMddChange, label = stringResource(R.string.sandcone_manual_mdd_g_cm3), modifier = Modifier.padding(bottom = 8.dp))
        }
        NeuralInput(value = requiredCompaction, onValueChange = onRequiredCompactionChange, label = stringResource(R.string.proctor_required_compaction))
    }
}

@Composable
fun SandConeResultsPanel(result: SandConeResult, requiredCompaction: Double) {
    DataPanel(title = stringResource(R.string.sandcone_results_title)) {
        ResultDisplay(stringResource(R.string.sandcone_sand_in_hole_g), String.format(Locale.US, "%.1f", result.sandInHoleWeight))
        ResultDisplay(stringResource(R.string.sandcone_hole_volume_cm3), String.format(Locale.US, "%.1f", result.holeVolume))
        ResultDisplay(stringResource(R.string.sandcone_wet_density_g_cm3), String.format(Locale.US, "%.3f", result.wetDensity), isPrimary = true)
        ResultDisplay(stringResource(R.string.sandcone_dry_density_g_cm3), String.format(Locale.US, "%.3f", result.dryDensity), isPrimary = true)
        result.proctorMDD?.let { mdd ->
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            ResultDisplay(stringResource(R.string.sandcone_mdd_g_cm3), String.format(Locale.US, "%.3f", mdd))
            result.compactionPercentage?.let { compaction ->
                val isPass = compaction >= requiredCompaction
                val color = if (isPass) Green500 else MaterialTheme.colorScheme.error
                ResultDisplay(title = stringResource(R.string.sandcone_compaction_percent), value = "${String.format(Locale.US, "%.1f", compaction)}%", isPrimary = true, valueColor = color)
                Text(text = if(isPass) "(${stringResource(R.string.pass)})" else "(${stringResource(R.string.fail)})", color = color, style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.End))
                Text(text = stringResource(R.string.required_compaction_display, String.format(Locale.US, "%.1f", requiredCompaction)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.End).padding(top = 4.dp))
            }
        }
    }
}
