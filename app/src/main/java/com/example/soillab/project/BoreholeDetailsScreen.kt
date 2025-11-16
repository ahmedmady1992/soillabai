package com.example.soillab.project

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.data.Borehole
import com.example.soillab.data.TestInfo
// Imports for all report types (Classification, Compaction, Aggregate, Geotech...)
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.hydrometer.HydrometerReport
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.dcp.DcpReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.directshear.DirectShearReport
import com.example.soillab.directshear.UnconfinedTestReport
import com.example.soillab.directshear.TriaxialTestReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.strength.MaterialStrengthReport
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.fwd.FwdReport
import java.text.DecimalFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoreholeDetailsScreen(
    onNavigateToTest: (AppScreen, Any?) -> Unit,
    onNavigateBack: () -> Unit,
    viewModel: BoreholeViewModel = hiltViewModel(),
    boreholeId: String
) {
    val uiState by viewModel.uiState.collectAsState()
    val testsState by viewModel.testsState.collectAsState()
    var isEditing by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.borehole?.name ?: stringResource(R.string.borehole_details_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!isEditing) {
                        IconButton(onClick = { isEditing = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Borehole")
                        }
                    } else {
                        IconButton(onClick = { isEditing = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancel Edit")
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (uiState.error != null) {
                Text(
                    text = uiState.error!!,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else if (uiState.borehole != null) {
                val borehole = uiState.borehole!!
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. بطاقة معلومات الجسّة
                    item {
                        BoreholeInfoCard(
                            borehole = borehole,
                            isEditing = isEditing,
                            onSave = { name, depth, lat, lon ->
                                viewModel.updateBorehole(name, depth, lat, lon)
                                isEditing = false
                            }
                        )
                    }

                    // 2. قسم اختبارات التصنيف (Classification)
                    item {
                        TestCategoryCard(
                            title = "Classification & Index Properties",
                            icon = Icons.Default.Category
                        ) {
                            TestReportList(
                                title = stringResource(R.string.atterberg_title),
                                reports = testsState.atterbergReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.ATTERBERG_LIMITS_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.ATTERBERG_LIMITS_TEST, "new") },
                                onDeleteReport = { viewModel.deleteAtterbergReport(it as AtterbergReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.sieve_title),
                                reports = testsState.sieveReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.SIEVE_ANALYSIS, id) },
                                onAddNew = { onNavigateToTest(AppScreen.SIEVE_ANALYSIS, "new") },
                                onDeleteReport = { viewModel.deleteSieveReport(it as SieveAnalysisReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.hydrometer_analysis),
                                reports = testsState.hydrometerReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.HYDROMETER, id) },
                                onAddNew = { onNavigateToTest(AppScreen.HYDROMETER, "new") },
                                onDeleteReport = { viewModel.deleteHydrometerReport(it as HydrometerReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.gs_title),
                                reports = testsState.gsReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.SPECIFIC_GRAVITY, id) },
                                onAddNew = { onNavigateToTest(AppScreen.SPECIFIC_GRAVITY, "new") },
                                onDeleteReport = { viewModel.deleteGsReport(it as SpecificGravityReport) }
                            )
                        }
                    }

                    // 3. قسم اختبارات الدمك والكثافة (Compaction & Density)
                    item {
                        TestCategoryCard(
                            title = "Compaction & Field Density",
                            icon = Icons.Default.Compress
                        ) {
                            TestReportList(
                                title = stringResource(R.string.proctor_title),
                                reports = testsState.proctorReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.PROCTOR_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.PROCTOR_TEST, "new") },
                                onDeleteReport = { viewModel.deleteProctorReport(it as ProctorReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.sandcone_title),
                                reports = testsState.sandConeReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.FIELD_DENSITY, id) },
                                onAddNew = { onNavigateToTest(AppScreen.FIELD_DENSITY, "new") },
                                onDeleteReport = { viewModel.deleteSandConeReport(it as SandConeReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.cbr_title),
                                reports = testsState.cbrReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.CBR_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.CBR_TEST, "new") },
                                onDeleteReport = { viewModel.deleteCBRReport(it as CBRReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.dcp_test),
                                reports = testsState.dcpReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.DCP, id) },
                                onAddNew = { onNavigateToTest(AppScreen.DCP, "new") },
                                onDeleteReport = { viewModel.deleteDcpReport(it as DcpReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.oversize_correction_title),
                                reports = testsState.oversizeCorrectionReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.OVERSIZE_CORRECTION, id) },
                                onAddNew = { onNavigateToTest(AppScreen.OVERSIZE_CORRECTION, "new") },
                                onDeleteReport = { viewModel.deleteOversizeCorrectionReport(it as OversizeCorrectionReport) }
                            )
                        }
                    }

                    // 4. قسم اختبارات الركام (Aggregate Quality)
                    item {
                        TestCategoryCard(
                            title = stringResource(R.string.hub_aggregate_tests),
                            icon = Icons.Default.Terrain
                        ) {
                            TestReportList(
                                title = stringResource(R.string.agg_la_abrasion_title),
                                reports = testsState.laaReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.LA_ABRASION_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.LA_ABRASION_TEST, "new") },
                                onDeleteReport = { viewModel.deleteLAAbrasionReport(it as LAAbrasionReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.particle_shape_title),
                                reports = testsState.particleShapeReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.PARTICLE_SHAPE_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.PARTICLE_SHAPE_TEST, "new") },
                                onDeleteReport = { viewModel.deleteParticleShapeReport(it as ParticleShapeReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.soundness_title),
                                reports = testsState.soundnessReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.SOUNDNESS_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.SOUNDNESS_TEST, "new") },
                                onDeleteReport = { viewModel.deleteSoundnessReport(it as SoundnessReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.clay_lumps_title),
                                reports = testsState.clayLumpsReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.CLAY_LUMPS_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.CLAY_LUMPS_TEST, "new") },
                                onDeleteReport = { viewModel.deleteClayLumpsReport(it as ClayLumpsReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.sand_equivalent_title),
                                reports = testsState.sandEquivalentReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.SAND_EQUIVALENT_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.SAND_EQUIVALENT_TEST, "new") },
                                onDeleteReport = { viewModel.deleteSandEquivalentReport(it as SandEquivalentReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.agg_sg_title),
                                reports = testsState.aggregateSgReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.AGGREGATE_SG, id) },
                                onAddNew = { onNavigateToTest(AppScreen.AGGREGATE_SG, "new") },
                                onDeleteReport = { viewModel.deleteAggregateSgReport(it as AggregateSgReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.unit_weight_title),
                                reports = testsState.unitWeightReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.AGGREGATE_UNIT_WEIGHT, id) },
                                onAddNew = { onNavigateToTest(AppScreen.AGGREGATE_UNIT_WEIGHT, "new") },
                                onDeleteReport = { viewModel.deleteUnitWeightReport(it as UnitWeightReport) }
                            )
                        }
                    }

                    // 5. قسم الاختبارات الجيوتقنية المتقدمة (Advanced Geotech)
                    item {
                        TestCategoryCard(
                            title = "Geotechnical & Strength Tests",
                            icon = Icons.Default.Science
                        ) {
                            TestReportList(
                                title = stringResource(R.string.direct_shear_title),
                                reports = testsState.directShearReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.DIRECT_SHEAR, id) },
                                onAddNew = { onNavigateToTest(AppScreen.DIRECT_SHEAR, "new") },
                                onDeleteReport = { viewModel.deleteDirectShearReport(it as DirectShearReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.unconfined_title),
                                reports = testsState.unconfinedTestReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.UNCONFINED_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.UNCONFINED_TEST, "new") },
                                onDeleteReport = { viewModel.deleteUnconfinedTestReport(it as UnconfinedTestReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.triaxial_title),
                                reports = testsState.triaxialTestReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.TRIAXIAL_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.TRIAXIAL_TEST, "new") },
                                onDeleteReport = { viewModel.deleteTriaxialTestReport(it as TriaxialTestReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.consolidation_title),
                                reports = testsState.consolidationTestReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.CONSOLIDATION_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.CONSOLIDATION_TEST, "new") },
                                onDeleteReport = { viewModel.deleteConsolidationTestReport(it as ConsolidationTestReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.permeability_title),
                                reports = testsState.permeabilityReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.PERMEABILITY, id) },
                                onAddNew = { onNavigateToTest(AppScreen.PERMEABILITY, "new") },
                                onDeleteReport = { viewModel.deletePermeabilityReport(it as PermeabilityReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.material_strength_test),
                                reports = testsState.materialStrengthReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.MATERIAL_STRENGTH, id) },
                                onAddNew = { onNavigateToTest(AppScreen.MATERIAL_STRENGTH, "new") },
                                onDeleteReport = { viewModel.deleteMaterialStrengthReport(it as MaterialStrengthReport) }
                            )
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.resilient_modulus_title),
                                reports = testsState.resilientModulusReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.RESILIENT_MODULUS, id) },
                                onAddNew = { onNavigateToTest(AppScreen.RESILIENT_MODULUS, "new") },
                                onDeleteReport = { viewModel.deleteResilientModulusReport(it as ResilientModulusReport) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// --- 🟢 المكون المفقود: BoreholeInfoCard ---
@Composable
fun BoreholeInfoCard(
    borehole: Borehole,
    isEditing: Boolean,
    onSave: (name: String, depth: String, lat: String, lon: String) -> Unit
) {
    var name by remember(borehole.name) { mutableStateOf(borehole.name) }
    var depth by remember(borehole.depth) { mutableStateOf(borehole.depth.toString()) }
    var lat by remember(borehole.latitude) { mutableStateOf(borehole.latitude?.toString() ?: "") }
    var lon by remember(borehole.longitude) { mutableStateOf(borehole.longitude?.toString() ?: "") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (isEditing) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.borehole_name_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = depth,
                    onValueChange = { depth = it },
                    label = { Text(stringResource(R.string.borehole_depth_m_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lat,
                        onValueChange = { lat = it },
                        label = { Text("Lat") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = lon,
                        onValueChange = { lon = it },
                        label = { Text("Lon") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { onSave(name, depth, lat, lon) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.save_and_apply))
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = borehole.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${stringResource(R.string.depth_label)}: ${borehole.depth} m",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (borehole.latitude != null && borehole.longitude != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Coordinates: ${String.format(Locale.US, "%.5f, %.5f", borehole.latitude, borehole.longitude)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// --- مكون البطاقة القابلة للتوسيع (للترتيب) ---
@Composable
fun TestCategoryCard(
    title: String,
    icon: ImageVector = Icons.Default.Folder,
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                    content()
                }
            }
        }
    }
}

// --- دالة مساعدة لاستخراج TestInfo ومعرف التقرير من أي نوع ---
private fun getReportMeta(report: Any): Pair<String, TestInfo?> {
    return try {
        val id = report::class.java.getDeclaredField("id").apply { isAccessible = true }.get(report) as String
        val testInfo = when (report) {
            is AtterbergReport -> report.testInfo
            is SieveAnalysisReport -> report.testInfo
            is CBRReport -> report.testParameters.testInfo
            is ProctorReport -> report.parameters.testInfo
            is SpecificGravityReport -> report.testInfo
            is SandConeReport -> report.testInfo
            is LAAbrasionReport -> report.testInfo
            is ParticleShapeReport -> report.testInfo
            is SoundnessReport -> report.testInfo
            is ClayLumpsReport -> report.testInfo
            is SandEquivalentReport -> report.testInfo
            is ResilientModulusReport -> report.testInfo
            is OversizeCorrectionReport -> report.testInfo
            is DirectShearReport -> report.testInfo
            is UnconfinedTestReport -> report.testInfo
            is TriaxialTestReport -> report.testInfo
            is ConsolidationTestReport -> report.testInfo
            is HydrometerReport -> report.testInfo
            is PermeabilityReport -> report.testInfo
            is DcpReport -> report.testInfo
            is MaterialStrengthReport -> report.testInfo
            is FwdReport -> report.testInfo
            is AggregateSgReport -> report.testInfo
            is UnitWeightReport -> report.testInfo
            else -> null
        }
        Pair(id, testInfo)
    } catch (e: Exception) {
        Pair("", null)
    }
}

// --- دالة مساعدة لتوليد ملخص سريع للنتيجة ---
private fun getReportSummary(report: Any): String {
    val df = DecimalFormat("#.##")
    return when (report) {
        is AtterbergReport -> "LL: ${report.calculationResult?.liquidLimit?.let { df.format(it) } ?: "-"} | PI: ${report.calculationResult?.plasticityIndex?.let { df.format(it) } ?: "-"}"
        is SieveAnalysisReport -> "Gravel: ${df.format(report.result?.percentGravel ?: 0)}% | Fines: ${df.format(report.result?.percentFines ?: 0)}%"
        is CBRReport -> "CBR: ${df.format(report.result?.finalCbrValue ?: 0)}%"
        is ProctorReport -> "MDD: ${df.format(report.result?.maxDryDensity ?: 0)} | OMC: ${df.format(report.result?.optimumMoistureContent ?: 0)}%"
        is SpecificGravityReport -> "Gs: ${df.format(report.result?.specificGravity ?: 0.0)}"
        is SandConeReport -> "Compaction: ${df.format(report.result?.compactionPercentage ?: 0)}%"
        is LAAbrasionReport -> "Loss: ${df.format(report.result?.percentLoss ?: 0)}%"
        is SoundnessReport -> "Loss: ${df.format(report.result?.weightedAverageLoss ?: 0)}%"
        is SandEquivalentReport -> "SE: ${df.format(report.result?.averageResult ?: 0)}%"
        is UnconfinedTestReport -> "Qu: ${df.format(report.result?.unconfinedCompressiveStrength ?: 0)} kPa"
        is DirectShearReport -> "C: ${df.format(report.result?.peakCohesion ?: 0)} | Phi: ${df.format(report.result?.peakFrictionAngle ?: 0)}°"
        else -> "Tap to view details"
    }
}

@Composable
fun TestReportList(
    title: String,
    reports: List<Any>,
    onReportClick: (String) -> Unit,
    onAddNew: () -> Unit,
    onDeleteReport: (Any) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = onAddNew) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add", style = MaterialTheme.typography.labelLarge)
            }
        }

        if (reports.isEmpty()) {
            Text(
                text = stringResource(R.string.no_reports_found),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
            )
        } else {
            reports.forEach { report ->
                val (id, testInfo) = getReportMeta(report)
                if (testInfo != null && id.isNotEmpty()) {
                    val summary = getReportSummary(report)
                    TestReportItem(
                        sampleNo = testInfo.sampleNo.ifBlank { "No Sample #" },
                        date = testInfo.testDate,
                        summary = summary,
                        onClick = { onReportClick(id) },
                        onDelete = { onDeleteReport(report) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
    }
}

@Composable
fun TestReportItem(
    sampleNo: String,
    date: String,
    summary: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.confirm_deletion)) },
            text = { Text(stringResource(R.string.confirm_deletion_message)) },
            confirmButton = {
                Button(
                    onClick = { onDelete(); showDeleteDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = sampleNo,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = date,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Medium
            )
        }
        IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.size(32.dp)) {
            Icon(
                Icons.Default.DeleteOutline,
                contentDescription = "Delete",
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}