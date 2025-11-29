package com.example.soillab.fielddensity

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Save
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

// --- شاشة المخروط الرملي الرئيسية (تصميم مدمج) ---
// 🟢 (تعديل) الدالة (Signature)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandConeScreen(
    viewModel: SandConeViewModel, // ViewModel الخاص بالشاشة
    projectViewModel: ProjectViewModel, // 🟢 (إضافة)
    reportIdToLoad: String?,      // معرف التقرير المراد تحميله (إن وجد)
    // ❌ (حذف) boreholeId: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)


    // 🟢 (إضافة) حالة لعرض نافذة اختيار الجسّة
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Removed the problematic LaunchedEffect related to viewModel.onRequestBoreholeLink

    // 🟢 (إضافة) عرض النافذة المنبثقة عند الحاجة
    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { project, borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            }
        )
    }

    // تحميل التقرير عند فتح الشاشة لأول مرة أو عند تغيير معرف التقرير
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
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
                    title = { Text(stringResource(R.string.sand_cone_title), fontWeight = FontWeight.Bold) }, // Changed to sand_cone_title
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back)) }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save)) }
                        // Add export button later if needed
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.surface),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            IdentityRow(
                                label = stringResource(R.string.location_bh),
                                value = uiState.selectedBorehole?.boreholeName ?: stringResource(R.string.not_linked),
                                onAction = { showBoreholeSelector = true }, // Direct control
                                actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                            )
                        }
                    }
                }
                item {
                    SandConeCalibrationPanel(
                        data = uiState.calibrationData,
                        onDataChange = viewModel::onCalibrationDataChange // تمرير دالة التحديث
                    )
                }
                item {
                    SandConeFieldTestPanel(
                        data = uiState.fieldTestData,
                        onDataChange = viewModel::onFieldDataChange, // تمرير دالة التحديث
                        proctorReports = uiState.availableProctorReports, // قائمة تقارير بروكتور
                        selectedReport = uiState.selectedProctorReport, // التقرير المحدد
                        onReportSelected = viewModel::onProctorReportSelected, // دالة عند اختيار تقرير
                        manualMdd = uiState.manualMdd,
                        onManualMddChange = viewModel::onManualMddChange,
                        requiredCompaction = uiState.fieldTestData.requiredCompaction,
                        onRequiredCompactionChange = { newValue ->
                            viewModel.onFieldDataChange(uiState.fieldTestData.copy(requiredCompaction = newValue))
                        }
                    )
                }
                item {
                    ActionButtons(
                        onCompute = viewModel::calculate, // استدعاء دالة الحساب
                        onLoadExample = viewModel::loadExampleData // 🟢 (تصحيح) إزالة context
                    )
                }
                item {
                    AnimatedVisibility(visible = uiState.result == null && !uiState.isLoading) {
                        InfoPanel(stringResource(R.string.info_awaiting_data_general))
                    }
                }
                item {
                    AnimatedVisibility(visible = uiState.result != null) {
                        uiState.result?.let { result ->
                            SandConeResultsPanel(result = result)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandConeDrawerContent(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.report_header_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onCloseDrawer) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer))
                }
            }
            HorizontalDivider()

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = testInfo.sampleNo,
                onValueChange = { onTestInfoChange(testInfo.copy(sampleNo = it)) },
                label = { Text(stringResource(R.string.sample_no)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.depth,
                onValueChange = { onTestInfoChange(testInfo.copy(depth = it)) },
                label = { Text(stringResource(R.string.borehole_depth_m_label)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.sampleDescription,
                onValueChange = { onTestInfoChange(testInfo.copy(sampleDescription = it)) },
                label = { Text(stringResource(R.string.sample_description)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.testDate,
                onValueChange = { onTestInfoChange(testInfo.copy(testDate = it)) },
                label = { Text(stringResource(R.string.test_date)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.testedBy,
                onValueChange = { onTestInfoChange(testInfo.copy(testedBy = it)) },
                label = { Text(stringResource(R.string.tested_by)) },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = testInfo.checkedBy,
                onValueChange = { onTestInfoChange(testInfo.copy(checkedBy = it)) },
                label = { Text(stringResource(R.string.checked_by)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}


// --- قسم بيانات معايرة الرمل والمخروط ---
@Composable
fun SandConeCalibrationPanel(
    data: SandConeCalibrationData, // بيانات المعايرة الحالية
    onDataChange: (SandConeCalibrationData) -> Unit // دالة لتحديث البيانات
) {
    DataPanel(title = stringResource(R.string.sandcone_calibration_title)) {
        NeuralInput(
            value = data.sandDensity,
            onValueChange = { onDataChange(data.copy(sandDensity = it)) },
            label = stringResource(R.string.sandcone_sand_density_g_cm3)
        )
        NeuralInput(
            value = data.coneWeight,
            onValueChange = { onDataChange(data.copy(coneWeight = it)) },
            label = stringResource(R.string.sandcone_cone_weight_g)
        )
    }
}

// --- قسم بيانات الاختبار الميداني واختيار بروكتور المرجعي ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SandConeFieldTestPanel(
    data: SandConeFieldData,
    onDataChange: (SandConeFieldData) -> Unit,
    proctorReports: List<ProctorReport>,
    selectedReport: ProctorReport?,
    onReportSelected: (ProctorReport?) -> Unit,
    manualMdd: String,
    onManualMddChange: (String) -> Unit,
    requiredCompaction: String,
    onRequiredCompactionChange: (String) -> Unit
) {
    var proctorMenuExpanded by remember { mutableStateOf(false) }

    DataPanel(title = stringResource(R.string.sandcone_field_test_title)) {
        NeuralInput(
            value = data.initialWeight,
            onValueChange = { onDataChange(data.copy(initialWeight = it)) },
            label = stringResource(R.string.sandcone_initial_weight_g)
        )
        NeuralInput(
            value = data.finalWeight,
            onValueChange = { onDataChange(data.copy(finalWeight = it)) },
            label = stringResource(R.string.sandcone_final_weight_g)
        )
        NeuralInput(
            value = data.wetSoilWeight,
            onValueChange = { onDataChange(data.copy(wetSoilWeight = it)) },
            label = stringResource(R.string.sandcone_wet_soil_weight_g)
        )
        NeuralInput(
            value = data.moistureContent,
            onValueChange = { onDataChange(data.copy(moistureContent = it)) },
            label = stringResource(R.string.proctor_moisture_content_percent)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(stringResource(R.string.sandcone_proctor_link_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

        ExposedDropdownMenuBox(
            expanded = proctorMenuExpanded,
            onExpandedChange = { proctorMenuExpanded = !proctorMenuExpanded },
            modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
        ) {
            OutlinedTextField(
                value = selectedReport?.parameters?.testInfo?.let { "${it.boreholeNo} / ${it.sampleNo}" } ?: stringResource(R.string.sandcone_select_proctor),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.sandcone_select_proctor_label)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = proctorMenuExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            )

            ExposedDropdownMenu(
                expanded = proctorMenuExpanded,
                onDismissRequest = { proctorMenuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.sandcone_no_proctor)) },
                    onClick = {
                        onReportSelected(null)
                        proctorMenuExpanded = false
                    }
                )

                proctorReports.forEach { report ->
                    DropdownMenuItem(
                        text = { Text("${report.parameters.testInfo.boreholeNo} / ${report.parameters.testInfo.sampleNo} (MDD: ${String.format(Locale.US, "%.3f", report.result?.maxDryDensity ?: 0.0)})") },
                        onClick = {
                            onReportSelected(report)
                            proctorMenuExpanded = false
                        }
                    )
                }
            }
        }

        AnimatedVisibility(visible = selectedReport == null) {
            NeuralInput(
                value = manualMdd,
                onValueChange = onManualMddChange,
                label = stringResource(R.string.sandcone_manual_mdd_g_cm3),
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        NeuralInput(
            value = requiredCompaction,
            onValueChange = onRequiredCompactionChange,
            label = stringResource(R.string.proctor_required_compaction)
        )
    }
}

// --- قسم عرض نتائج اختبار المخروط الرملي ---
@Composable
fun SandConeResultsPanel(
    result: SandConeResult
) {
    DataPanel(title = stringResource(R.string.sandcone_results_title)) {
        ResultDisplay(stringResource(R.string.sandcone_sand_in_hole_g), String.format(Locale.US, "%.1f", result.sandInHoleWeight))
        ResultDisplay(stringResource(R.string.sandcone_hole_volume_cm3), String.format(Locale.US, "%.1f", result.holeVolume))
        ResultDisplay(stringResource(R.string.sandcone_wet_density_g_cm3), String.format(Locale.US, "%.3f", result.wetDensity), isPrimary = true)
        ResultDisplay(stringResource(R.string.sandcone_dry_density_g_cm3), String.format(Locale.US, "%.3f", result.dryDensity), isPrimary = true)

        result.proctorMDD?.let { mdd ->
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))

            ResultDisplay(stringResource(R.string.sandcone_mdd_g_cm3), String.format(Locale.US, "%.3f", mdd))

            result.compactionPercentage?.let { compaction ->
                val isPass = compaction >= result.requiredCompaction
                val color = if (isPass) Green500 else MaterialTheme.colorScheme.error

                ResultDisplay(
                    title = stringResource(R.string.sandcone_compaction_percent),
                    value = "${String.format(Locale.US, "%.1f", compaction)}%",
                    isPrimary = true,
                    valueColor = color
                )

                Text(
                    text = if(isPass) "(${stringResource(R.string.pass)})" else "(${stringResource(R.string.fail)})",
                    color = color,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.End)
                )

                Text(
                    text = stringResource(R.string.required_compaction_display, String.format(Locale.US, "%.1f", result.requiredCompaction)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.End).padding(top = 4.dp)
                )
            }
        }
    }
}