package com.example.soillab.project

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.data.Borehole
// Imports for all report types
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.aggquality.*
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.directshear.DirectShearReport
import com.example.soillab.directshear.UnconfinedTestReport
import com.example.soillab.directshear.TriaxialTestReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.hydrometer.HydrometerReport
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.dcp.DcpReport
import com.example.soillab.strength.MaterialStrengthReport
import com.example.soillab.fwd.FwdReport
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.data.TestInfo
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
                title = { Text(uiState.borehole?.name ?: "Loading...") },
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
                        .padding(horizontal = 16.dp)
                ) {
                    item {
                        // 🟢 هنا يتم استدعاء الكومبوننت المفقود سابقاً
                        BoreholeInfoCard(
                            borehole = borehole,
                            isEditing = isEditing,
                            onSave = { name, depth, lat, lon ->
                                viewModel.updateBorehole(name, depth, lat, lon)
                                isEditing = false
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // --- Classification Tests ---
                    item {
                        TestCategoryCard(title = "Classification & Index Tests") {
                            TestReportList(
                                title = stringResource(R.string.atterberg_title),
                                reports = testsState.atterbergReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.ATTERBERG_LIMITS_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.ATTERBERG_LIMITS_TEST, "new") },
                                onDeleteReport = { viewModel.deleteAtterbergReport(it as AtterbergReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.sieve_title),
                                reports = testsState.sieveReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.SIEVE_ANALYSIS, id) },
                                onAddNew = { onNavigateToTest(AppScreen.SIEVE_ANALYSIS, "new") },
                                onDeleteReport = { viewModel.deleteSieveReport(it as SieveAnalysisReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.hydrometer_analysis),
                                reports = testsState.hydrometerReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.HYDROMETER, id) },
                                onAddNew = { onNavigateToTest(AppScreen.HYDROMETER, "new") },
                                onDeleteReport = { viewModel.deleteHydrometerReport(it as HydrometerReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.gs_title),
                                reports = testsState.gsReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.SPECIFIC_GRAVITY, id) },
                                onAddNew = { onNavigateToTest(AppScreen.SPECIFIC_GRAVITY, "new") },
                                onDeleteReport = { viewModel.deleteGsReport(it as SpecificGravityReport) }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // --- Compaction & Density Tests ---
                    item {
                        TestCategoryCard(title = "Compaction & Density Tests") {
                            TestReportList(
                                title = stringResource(R.string.proctor_title),
                                reports = testsState.proctorReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.PROCTOR_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.PROCTOR_TEST, "new") },
                                onDeleteReport = { viewModel.deleteProctorReport(it as ProctorReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.sandcone_title),
                                reports = testsState.sandConeReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.FIELD_DENSITY, id) },
                                onAddNew = { onNavigateToTest(AppScreen.FIELD_DENSITY, "new") },
                                onDeleteReport = { viewModel.deleteSandConeReport(it as SandConeReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.cbr_title),
                                reports = testsState.cbrReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.CBR_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.CBR_TEST, "new") },
                                onDeleteReport = { viewModel.deleteCBRReport(it as CBRReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.dcp_test),
                                reports = testsState.dcpReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.DCP, id) },
                                onAddNew = { onNavigateToTest(AppScreen.DCP, "new") },
                                onDeleteReport = { viewModel.deleteDcpReport(it as DcpReport) }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // --- Aggregate Quality Tests ---
                    item {
                        TestCategoryCard(title = stringResource(R.string.hub_aggregate_tests)) {
                            TestReportList(
                                title = stringResource(R.string.agg_la_abrasion_title),
                                reports = testsState.laaReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.LA_ABRASION_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.LA_ABRASION_TEST, "new") },
                                onDeleteReport = { viewModel.deleteLAAbrasionReport(it as LAAbrasionReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.particle_shape_title),
                                reports = testsState.particleShapeReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.PARTICLE_SHAPE_TEST, id) },
                                onAddNew = { onNavigateToTest(AppScreen.PARTICLE_SHAPE_TEST, "new") },
                                onDeleteReport = { viewModel.deleteParticleShapeReport(it as ParticleShapeReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.agg_sg_title),
                                reports = testsState.aggregateSgReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.AGGREGATE_SG, id) },
                                onAddNew = { onNavigateToTest(AppScreen.AGGREGATE_SG, "new") },
                                onDeleteReport = { viewModel.deleteAggregateSgReport(it as AggregateSgReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            TestReportList(
                                title = stringResource(R.string.unit_weight_title),
                                reports = testsState.unitWeightReports,
                                onReportClick = { id -> onNavigateToTest(AppScreen.AGGREGATE_UNIT_WEIGHT, id) },
                                onAddNew = { onNavigateToTest(AppScreen.AGGREGATE_UNIT_WEIGHT, "new") },
                                onDeleteReport = { viewModel.deleteUnitWeightReport(it as UnitWeightReport) }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}

// 🟢 تعريف الـ Composable المفقود: BoreholeInfoCard
@Composable
fun BoreholeInfoCard(
    borehole: Borehole,
    isEditing: Boolean,
    onSave: (name: String, depth: String, lat: String, lon: String) -> Unit
) {
    var name by remember(borehole) { mutableStateOf(borehole.name) }
    var depth by remember(borehole) { mutableStateOf(borehole.depth.toString()) }
    var lat by remember(borehole) { mutableStateOf(borehole.latitude?.toString() ?: "") }
    var lon by remember(borehole) { mutableStateOf(borehole.longitude?.toString() ?: "") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.borehole_details_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (isEditing) {
                    IconButton(onClick = { onSave(name, depth, lat, lon) }) {
                        Icon(Icons.Default.Save, contentDescription = "Save", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (isEditing) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.borehole_name_label)) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = depth,
                    onValueChange = { depth = it },
                    label = { Text(stringResource(R.string.borehole_depth_m_label)) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lat,
                        onValueChange = { lat = it },
                        label = { Text("Latitude") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    OutlinedTextField(
                        value = lon,
                        onValueChange = { lon = it },
                        label = { Text("Longitude") },
                        modifier = Modifier.weight(1f),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            } else {
                Text(
                    text = "${stringResource(R.string.borehole_name_label)}: ${borehole.name}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${stringResource(R.string.borehole_depth_m_label)}: ${borehole.depth}m",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (borehole.latitude != null && borehole.longitude != null) {
                    Text(
                        text = "Location: ${borehole.latitude}, ${borehole.longitude}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun TestCategoryCard(title: String, content: @Composable () -> Unit) {
    var expanded by remember { mutableStateOf(true) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    content()
                }
            }
        }
    }
}

// --- Helper to extract TestInfo from Any report type ---
private fun getTestInfoFromReport(report: Any): TestInfo? {
    return when (report) {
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
}

@Composable
fun TestReportList(
    title: String,
    reports: List<Any>,
    onReportClick: (String) -> Unit,
    onAddNew: () -> Unit,
    onDeleteReport: (Any) -> Unit
) {
    val df = DecimalFormat("#.##")
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            SmallFloatingActionButton(
                onClick = onAddNew,
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add $title Test", modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (reports.isEmpty()) {
            Text(
                stringResource(R.string.no_reports_found),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
            )
        }
        reports.forEach { report ->
            val testInfo = getTestInfoFromReport(report)
            val id = try { report::class.java.getDeclaredField("id").apply { isAccessible = true }.get(report) as String } catch(e:Exception) { "" }

            if (testInfo != null) {
                // Generate summary text based on report type
                val summary = when (report) {
                    is AtterbergReport -> "LL: ${report.calculationResult?.liquidLimit ?: "-"}, PI: ${report.calculationResult?.plasticityIndex ?: "-"}"
                    is CBRReport -> "CBR: ${df.format(report.result?.finalCbrValue ?: 0)}%"
                    is ProctorReport -> "MDD: ${df.format(report.result?.maxDryDensity ?: 0)} g/cm³"
                    is AggregateSgReport -> "Bulk SG: ${df.format(report.result?.bulkDryGs ?: 0)}"
                    else -> "View Report"
                }
                TestReportRow(
                    sampleNo = testInfo.sampleNo.ifBlank { "Sample" },
                    date = testInfo.testDate,
                    summary = summary,
                    onClick = { onReportClick(id) },
                    onDelete = { onDeleteReport(report) }
                )
            }
        }
    }
}

@Composable
fun TestReportRow(
    sampleNo: String,
    date: String,
    summary: String,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(sampleNo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(
                "$date - $summary",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Default.Delete,
                contentDescription = "Delete Report",
                tint = MaterialTheme.colorScheme.error
            )
        }
    }
}