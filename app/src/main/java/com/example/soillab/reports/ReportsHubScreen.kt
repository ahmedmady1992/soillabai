package com.example.soillab.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items // <-- استيراد items الصحيح
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.soillab.R
import com.example.soillab.aggquality.ClayLumpsReport
import com.example.soillab.aggquality.LAAbrasionReport
import com.example.soillab.aggquality.ParticleShapeReport
import com.example.soillab.aggquality.SandEquivalentReport
import com.example.soillab.aggquality.SoundnessReport
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.data.*
import com.example.soillab.dcp.DcpReport
import com.example.soillab.directshear.DirectShearReport
import com.example.soillab.directshear.TriaxialTestReport
import com.example.soillab.directshear.UnconfinedTestReport
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.fwd.FwdReport
import com.example.soillab.hydrometer.HydrometerReport
import com.example.soillab.liquidlimittest.AtterbergReportSummary
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.permeability.PermeabilityTestType
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.specificgravity.GsTestType
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.strength.MaterialStrengthReport
// 🟢 (إضافة) استيراد الأيقونات الجديدة
import com.example.soillab.ui.AppScreen
import com.example.soillab.ui.theme.Green500 // (تأكد من وجود هذا اللون أو استبدله)
import com.example.soillab.ui.theme.Yellow500
import java.text.DecimalFormat
import java.util.Locale

// --- واجهة مركز التقارير (Composable) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsHubScreen(
    viewModel: ReportsViewModel,
    onLoadAtterbergReport: (String) -> Unit,
    onLoadCBRReport: (String) -> Unit,
    onLoadSieveReport: (String) -> Unit,
    onLoadProctorReport: (String) -> Unit,
    onLoadSpecificGravityReport: (String) -> Unit,
    onLoadFieldDensityReport: (String) -> Unit,
    onLoadLAAbrasionReport: (String) -> Unit,
    onLoadParticleShapeReport: (String) -> Unit,
    onLoadSoundnessReport: (String) -> Unit,
    onLoadClayLumpsReport: (String) -> Unit,
    onLoadSandEquivalentReport: (String) -> Unit,
    onLoadResilientModulusReport: (String) -> Unit,
    onLoadOversizeCorrectionReport: (String) -> Unit,
    onLoadDirectShearReport: (String) -> Unit,
    onLoadUnconfinedReport: (String) -> Unit,
    onLoadTriaxialReport: (String) -> Unit,
    onLoadConsolidationReport: (String) -> Unit,
    // --- 🟢 (إضافة 7 دوال جديدة) ---
    onLoadHydrometerReport: (String) -> Unit,
    onLoadPermeabilityReport: (String) -> Unit,
    onLoadDcpReport: (String) -> Unit,
    onLoadMaterialStrengthReport: (String) -> Unit,
    onLoadFwdReport: (String) -> Unit,
    onLoadAggregateSgReport: (String) -> Unit,
    onLoadUnitWeightReport: (String) -> Unit,
    // --- (نهاية الإضافة) ---
    onNavigateBack: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        SearchAndFilterControls(
            searchTerm = uiState.searchTerm,
            onSearchTermChange = viewModel::onSearchTermChange,
            filterType = uiState.filterType,
            onFilterChange = viewModel::onFilterChange,
            sortState = uiState.sortState,
            onSortChange = viewModel::onSortChange
        )

        when {
            uiState.isLoading -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }
            // --- (تحديث) التحقق من جميع قوائم التقارير ---
            uiState.atterbergReports.isEmpty() && uiState.cbrReports.isEmpty() && uiState.sieveReports.isEmpty() &&
                    uiState.proctorReports.isEmpty() && uiState.gsReports.isEmpty() && uiState.sandConeReports.isEmpty() &&
                    uiState.laAbrasionReports.isEmpty() && uiState.particleShapeReports.isEmpty() &&
                    uiState.soundnessTestReports.isEmpty() && uiState.clayLumpsReports.isEmpty() && uiState.sandEquivalentReports.isEmpty() &&
                    uiState.resilientModulusReports.isEmpty() && uiState.oversizeCorrectionReports.isEmpty() &&
                    uiState.directShearReports.isEmpty() && uiState.unconfinedTestReports.isEmpty() &&
                    uiState.triaxialTestReports.isEmpty() && uiState.consolidationTestReports.isEmpty() &&
                    // --- 🟢 (إضافة 7 قوائم جديدة للتحقق) ---
                    uiState.hydrometerReports.isEmpty() && uiState.permeabilityReports.isEmpty() &&
                    uiState.dcpReports.isEmpty() && uiState.materialStrengthReports.isEmpty() &&
                    uiState.fwdReports.isEmpty() && uiState.aggregateSgReports.isEmpty() &&
                    uiState.unitWeightReports.isEmpty()
                -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Icon(Icons.Filled.FindInPage, stringResource(R.string.no_reports_found), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), modifier = Modifier.size(80.dp))
                        Text(stringResource(R.string.no_reports_found), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f), fontSize = 16.sp)
                    }
                }
            }
            // --- نهاية التحديث ---
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (uiState.atterbergReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.atterberg_reports)) }
                        items(items = uiState.atterbergReports, key = { "att_${it.id}" }) { report ->
                            AtterbergReportCard(report = report, onLoad = { onLoadAtterbergReport(report.id) }, onDelete = { viewModel.deleteAtterbergReport(report.id) })
                        }
                    }
                    if (uiState.cbrReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.cbr_reports)) }
                        items(items = uiState.cbrReports, key = { "cbr_${it.id}" }) { report ->
                            CBRReportCard(report = report, onLoad = { onLoadCBRReport(report.id) }, onDelete = { viewModel.deleteCBRReport(report.id) })
                        }
                    }

                    if (uiState.resilientModulusReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.resilient_modulus_reports)) }
                        items(items = uiState.resilientModulusReports, key = { "mr_${it.id}" }) { report ->
                            ResilientModulusReportCard(
                                report = report,
                                onLoad = { onLoadResilientModulusReport(report.id) },
                                onDelete = { viewModel.deleteResilientModulusReport(report.id) }
                            )
                        }
                    }

                    if (uiState.oversizeCorrectionReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.oversize_correction_reports_title)) }
                        items(items = uiState.oversizeCorrectionReports, key = { "oversize_${it.id}" }) { report ->
                            OversizeCorrectionReportCard(
                                report = report,
                                onLoad = { onLoadOversizeCorrectionReport(report.id) },
                                onDelete = { viewModel.deleteOversizeCorrectionReport(report.id) }
                            )
                        }
                    }

                    if (uiState.directShearReports.isNotEmpty() || uiState.unconfinedTestReports.isNotEmpty() || uiState.triaxialTestReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.shear_strength_tests)) }
                    }
                    items(items = uiState.directShearReports, key = { "ds_${it.id}" }) { report ->
                        DirectShearReportCard(report = report, onLoad = { onLoadDirectShearReport(report.id) }, onDelete = { viewModel.deleteDirectShearReport(report.id) })
                    }
                    items(items = uiState.unconfinedTestReports, key = { "uc_${it.id}" }) { report ->
                        UnconfinedTestReportCard(report = report, onLoad = { onLoadUnconfinedReport(report.id) }, onDelete = { viewModel.deleteUnconfinedTestReport(report.id) })
                    }
                    items(items = uiState.triaxialTestReports, key = { "uu_${it.id}" }) { report ->
                        TriaxialTestReportCard(report = report, onLoad = { onLoadTriaxialReport(report.id) }, onDelete = { viewModel.deleteTriaxialTestReport(report.id) })
                    }

                    if (uiState.consolidationTestReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.settlement_tests)) }
                    }
                    items(items = uiState.consolidationTestReports, key = { "consol_${it.id}" }) { report ->
                        ConsolidationTestReportCard(report = report, onLoad = { onLoadConsolidationReport(report.id) }, onDelete = { viewModel.deleteConsolidationTestReport(report.id) })
                    }

                    // --- 🟢 (إضافة 7 أقسام جديدة) ---
                    if (uiState.hydrometerReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.hydrometer_analysis)) }
                        items(items = uiState.hydrometerReports, key = { "hydro_${it.id}" }) { report ->
                            HydrometerReportCard(report = report, onLoad = { onLoadHydrometerReport(report.id) }, onDelete = { viewModel.deleteHydrometerReport(report.id) })
                        }
                    }

                    if (uiState.permeabilityReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.permeability_test)) }
                        items(items = uiState.permeabilityReports, key = { "perm_${it.id}" }) { report ->
                            PermeabilityReportCard(report = report, onLoad = { onLoadPermeabilityReport(report.id) }, onDelete = { viewModel.deletePermeabilityReport(report.id) })
                        }
                    }

                    if (uiState.dcpReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.dcp_test)) }
                        items(items = uiState.dcpReports, key = { "dcp_${it.id}" }) { report ->
                            DcpReportCard(report = report, onLoad = { onLoadDcpReport(report.id) }, onDelete = { viewModel.deleteDcpReport(report.id) })
                        }
                    }

                    if (uiState.materialStrengthReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.material_strength_test)) }
                        items(items = uiState.materialStrengthReports, key = { "strength_${it.id}" }) { report ->
                            MaterialStrengthReportCard(report = report, onLoad = { onLoadMaterialStrengthReport(report.id) }, onDelete = { viewModel.deleteMaterialStrengthReport(report.id) })
                        }
                    }

                    if (uiState.fwdReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.fwd_test)) }
                        items(items = uiState.fwdReports, key = { "fwd_${it.id}" }) { report ->
                            FwdReportCard(report = report, onLoad = { onLoadFwdReport(report.id) }, onDelete = { viewModel.deleteFwdReport(report.id) })
                        }
                    }

                    if (uiState.aggregateSgReports.isNotEmpty() || uiState.unitWeightReports.isNotEmpty()) {
                        item { SectionHeader("Aggregate Properties") }
                    }
                    items(items = uiState.aggregateSgReports, key = { "agg_sg_${it.id}" }) { report ->
                        AggregateSgReportCard(report = report, onLoad = { onLoadAggregateSgReport(report.id) }, onDelete = { viewModel.deleteAggregateSgReport(report.id) })
                    }
                    items(items = uiState.unitWeightReports, key = { "agg_uw_${it.id}" }) { report ->
                        UnitWeightReportCard(report = report, onLoad = { onLoadUnitWeightReport(report.id) }, onDelete = { viewModel.deleteUnitWeightReport(report.id) })
                    }
                    // --- (نهاية الإضافة) ---

                    if (uiState.sieveReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.sieve_reports)) }
                        items(items = uiState.sieveReports, key = { "sieve_${it.id}" }) { report ->
                            SieveReportCard(report = report, onLoad = { onLoadSieveReport(report.id) }, onDelete = { viewModel.deleteSieveAnalysisReport(report.id) })
                        }
                    }
                    if (uiState.proctorReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.proctor_reports)) }
                        items(items = uiState.proctorReports, key = { "proctor_${it.id}" }) { report ->
                            ProctorReportCard(report = report, onLoad = { onLoadProctorReport(report.id) }, onDelete = { viewModel.deleteProctorReport(report.id) })
                        }
                    }
                    if (uiState.gsReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.gs_reports)) }
                        items(items = uiState.gsReports, key = { "gs_${it.id}" }) { report ->
                            SpecificGravityReportCard(report = report, onLoad = { onLoadSpecificGravityReport(report.id) }, onDelete = { viewModel.deleteSpecificGravityReport(report.id) })
                        }
                    }
                    if (uiState.sandConeReports.isNotEmpty()) {
                        item { SectionHeader(stringResource(R.string.sandcone_reports)) }
                        items(items = uiState.sandConeReports, key = { "sandcone_${it.id}" }) { report ->
                            SandConeReportCard(report = report, onLoad = { onLoadFieldDensityReport(report.id) }, onDelete = { viewModel.deleteSandConeReport(report.id) })
                        }
                    }

                    // --- (تحديث) تجميع تقارير جودة الركام ---
                    val aggQualityReportsExist = uiState.laAbrasionReports.isNotEmpty() ||
                            uiState.particleShapeReports.isNotEmpty() ||
                            uiState.soundnessTestReports.isNotEmpty() ||
                            uiState.clayLumpsReports.isNotEmpty() ||
                            uiState.sandEquivalentReports.isNotEmpty()

                    if (aggQualityReportsExist) {
                        item { SectionHeader(stringResource(R.string.hub_aggregate_tests)) }
                    }

                    items(items = uiState.laAbrasionReports, key = { "la_${it.id}" }) { report ->
                        LAAbrasionReportCard(report = report, onLoad = { onLoadLAAbrasionReport(report.id) }, onDelete = { viewModel.deleteLAAbrasionReport(report.id) })
                    }
                    items(items = uiState.particleShapeReports, key = { "shape_${it.id}" }) { report ->
                        ParticleShapeReportCard(report = report, onLoad = { onLoadParticleShapeReport(report.id) }, onDelete = { viewModel.deleteParticleShapeReport(report.id) })
                    }
                    items(items = uiState.soundnessTestReports, key = { "soundness_${it.id}" }) { report ->
                        SoundnessReportCard(report = report, onLoad = { onLoadSoundnessReport(report.id) }, onDelete = { viewModel.deleteSoundnessReport(report.id) })
                    }
                    items(items = uiState.clayLumpsReports, key = { "clay_${it.id}" }) { report ->
                        ClayLumpsReportCard(report = report, onLoad = { onLoadClayLumpsReport(report.id) }, onDelete = { viewModel.deleteClayLumpsReport(report.id) })
                    }
                    items(items = uiState.sandEquivalentReports, key = { "sandeq_${it.id}" }) { report ->
                        SandEquivalentReportCard(report = report, onLoad = { onLoadSandEquivalentReport(report.id) }, onDelete = { viewModel.deleteSandEquivalentReport(report.id) })
                    }
                }
            }
        }
    }
}

// --- شريط أدوات البحث والتصفية والفرز (Composable) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchAndFilterControls(
    searchTerm: String,
    onSearchTermChange: (String) -> Unit,
    filterType: FilterType,
    onFilterChange: (FilterType) -> Unit,
    sortState: SortState,
    onSortChange: (SortState) -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = searchTerm,
            onValueChange = onSearchTermChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.search_hint)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                cursorColor = MaterialTheme.colorScheme.primary,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
            )
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider()
            ScrollableTabRow(
                selectedTabIndex = 0,
                modifier = Modifier.weight(1f),
                edgePadding = 0.dp
            ) {
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(selected = filterType == FilterType.ALL, onClick = { onFilterChange(FilterType.ALL) }, shape = MaterialTheme.shapes.small) { Text(stringResource(R.string.all)) }
                    SegmentedButton(selected = filterType == FilterType.ATTERBERG, onClick = { onFilterChange(FilterType.ATTERBERG) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.WaterDrop, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.CBR, onClick = { onFilterChange(FilterType.CBR) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Compress, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.SIEVE, onClick = { onFilterChange(FilterType.SIEVE) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Grain, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.PROCTOR, onClick = { onFilterChange(FilterType.PROCTOR) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.LineWeight, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.GS, onClick = { onFilterChange(FilterType.GS) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Iso, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.FIELD_DENSITY, onClick = { onFilterChange(FilterType.FIELD_DENSITY) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Grass, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.AGG_QUALITY, onClick = { onFilterChange(FilterType.AGG_QUALITY) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Diamond, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.RESILIENT_MODULUS, onClick = { onFilterChange(FilterType.RESILIENT_MODULUS) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.OVERSIZE_CORRECTION, onClick = { onFilterChange(FilterType.OVERSIZE_CORRECTION) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.SHEAR_STRENGTH, onClick = { onFilterChange(FilterType.SHEAR_STRENGTH) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.SETTLEMENT, onClick = { onFilterChange(FilterType.SETTLEMENT) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    // --- 🟢 (إضافة 7 أزرار فلاتر جديدة) ---
                    SegmentedButton(selected = filterType == FilterType.HYDROMETER, onClick = { onFilterChange(FilterType.HYDROMETER) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.PERMEABILITY, onClick = { onFilterChange(FilterType.PERMEABILITY) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.FilterAlt, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.DCP, onClick = { onFilterChange(FilterType.DCP) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.TrendingDown, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.MATERIAL_STRENGTH, onClick = { onFilterChange(FilterType.MATERIAL_STRENGTH) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.FWD, onClick = { onFilterChange(FilterType.FWD) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.Waves, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.AGGREGATE_SG, onClick = { onFilterChange(FilterType.AGGREGATE_SG) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.ScatterPlot, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    SegmentedButton(selected = filterType == FilterType.AGGREGATE_UNIT_WEIGHT, onClick = { onFilterChange(FilterType.AGGREGATE_UNIT_WEIGHT) }, shape = MaterialTheme.shapes.small) { Icon(Icons.Default.FitnessCenter, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    // --- (نهاية الإضافة) ---
                }
            }

            Box {
                IconButton(onClick = { sortMenuExpanded = true }) {
                    Icon(Icons.Default.Sort, stringResource(R.string.sort_options), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.date_newest_first)) }, onClick = { onSortChange(SortState(SortOption.DATE, SortDirection.DESC)); sortMenuExpanded = false })
                    DropdownMenuItem(text = { Text(stringResource(R.string.date_oldest_first)) }, onClick = { onSortChange(SortState(SortOption.DATE, SortDirection.ASC)); sortMenuExpanded = false })
                    DropdownMenuItem(text = { Text(stringResource(R.string.bh_no_az)) }, onClick = { onSortChange(SortState(SortOption.BOREHOLE, SortDirection.ASC)); sortMenuExpanded = false })
                    DropdownMenuItem(text = { Text(stringResource(R.string.bh_no_za)) }, onClick = { onSortChange(SortState(SortOption.BOREHOLE, SortDirection.DESC)); sortMenuExpanded = false })
                }
            }
        }
    }
}

// --- بطاقة عرض تقرير أتربرج (Composable) ---
@Composable
fun AtterbergReportCard(
    report: AtterbergReportSummary,
    onLoad: () -> Unit,
    onDelete: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.WaterDrop, "Atterberg Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.report_card_bh, report.boreholeNo, report.sampleNo), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))

            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(label = stringResource(R.string.report_card_class), value = report.soilClassification, color = MaterialTheme.colorScheme.primary)
                DataChip(label = stringResource(R.string.report_card_ll), value = report.liquidLimit?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A", color = MaterialTheme.colorScheme.primary)
                DataChip(label = stringResource(R.string.report_card_pi), value = report.plasticityIndex?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A", color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- بطاقة عرض تقرير CBR (Composable) ---
@Composable
fun CBRReportCard(report: CBRReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val primaryColor = MaterialTheme.colorScheme.primary
    val qualityColor = remember(report.result?.insights, primaryColor) {
        try {
            Color(android.graphics.Color.parseColor(report.result?.insights?.ratingColorHex ?: "#FFFFFF"))
        } catch (e: Exception) {
            primaryColor
        }
    }

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Compress, "CBR Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testParameters.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(10.dp).background(qualityColor, CircleShape))
            }
            Text(stringResource(R.string.report_card_date, report.testParameters.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(label = stringResource(R.string.report_card_final_cbr), value = report.result?.finalCbrValue?.let { String.format(Locale.US, "%.1f%%", it) } ?: "N/A", color = qualityColor)
                report.result?.insights?.let { DataChip(label = stringResource(R.string.report_card_quality), value = stringResource(it.qualityRatingResId), color = qualityColor) }
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- (إضافة جديدة) بطاقة عرض تقرير معامل المرونة ---
@Composable
fun ResilientModulusReportCard(report: ResilientModulusReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFF4DB6AC) // لون سماوي مميز لـ Mr

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Analytics, "Mr Icon", tint = accentColor, modifier = Modifier.size(24.dp)) // أيقونة مناسبة
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))

            // عرض نتائج K-Theta
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = stringResource(R.string.report_card_mr_k1),
                    value = report.result?.k1?.let { String.format(Locale.US, "%.0f", it) } ?: "N/A",
                    color = accentColor
                )
                DataChip(
                    label = stringResource(R.string.report_card_mr_k2),
                    value = report.result?.k2?.let { String.format(Locale.US, "%.3f", it) } ?: "N/A",
                    color = accentColor
                )
                DataChip(
                    label = stringResource(R.string.report_card_mr_r2),
                    value = report.result?.rSquared?.let { String.format(Locale.US, "%.3f", it) } ?: "N/A",
                    color = accentColor
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}
// --- (نهاية الإضافة) ---

// 🟢 --- (إضافة جديدة) بطاقة عرض تقرير تصحيح الحجم الزائد ---
@Composable
fun OversizeCorrectionReportCard(report: OversizeCorrectionReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFF8D6E63) // لون بني/ترابي مميز

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Calculate, "Oversize Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = stringResource(R.string.oversize_corrected_density), // γd,T
                    value = report.result?.correctedDryDensity?.let { String.format(Locale.US, "%.3f", it) } ?: "N/A",
                    color = accentColor
                )
                DataChip(
                    label = stringResource(R.string.oversize_corrected_water_content), // wT %
                    value = report.result?.correctedWaterContent?.let { String.format(Locale.US, "%.1f%%", it) } ?: "N/A",
                    color = accentColor
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}
// 🟢 --- (نهاية الإضافة) ---

// 🟢 --- (إضافة 4 بطاقات جديدة) ---
@Composable
fun DirectShearReportCard(report: DirectShearReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFFEF5350) // لون أحمر مميز

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ContentCut, "Direct Shear Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = stringResource(R.string.peak_cohesion_c_kpa),
                    value = report.result?.peakCohesion?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A",
                    color = accentColor
                )
                DataChip(
                    label = stringResource(R.string.peak_friction_angle_phi_degrees),
                    value = report.result?.peakFrictionAngle?.let { "${String.format(Locale.US, "%.1f", it)}°" } ?: "N/A",
                    color = accentColor
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}

@Composable
fun UnconfinedTestReportCard(report: UnconfinedTestReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFFEC407A) // لون وردي

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.VerticalAlignCenter, "Unconfined Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = stringResource(R.string.unconfined_compressive_strength_qu_kpa),
                    value = report.result?.unconfinedCompressiveStrength?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A",
                    color = accentColor
                )
                DataChip(
                    label = stringResource(R.string.shear_strength_su_kpa),
                    value = report.result?.shearStrength?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A",
                    color = accentColor
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}

@Composable
fun TriaxialTestReportCard(report: TriaxialTestReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFFAB47BC) // لون بنفسجي

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.DonutLarge, "Triaxial Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = stringResource(R.string.cohesion_c_kpa),
                    value = report.result?.cohesion?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A",
                    color = accentColor
                )
                DataChip(
                    label = stringResource(R.string.friction_angle_phi_degrees),
                    value = report.result?.frictionAngle?.let { "${String.format(Locale.US, "%.1f", it)}°" } ?: "N/A",
                    color = accentColor
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}

@Composable
fun ConsolidationTestReportCard(report: ConsolidationTestReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFF26A69A) // لون أخضر مزرق

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ArrowDownward, "Consolidation Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = stringResource(R.string.compression_index_cc),
                    value = report.result?.compressionIndex?.let { String.format(Locale.US, "%.3f", it) } ?: "N/A",
                    color = accentColor
                )
                DataChip(
                    label = stringResource(R.string.preconsolidation_pressure_pc_kpa),
                    value = report.result?.preconsolidationPressure?.let { String.format(Locale.US, "%.1f", it) } ?: "N/A",
                    color = accentColor
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}
// 🟢 --- (نهاية الإضافة) ---

// --- 🟢 (إضافة 7 بطاقات جديدة) ---
@Composable
fun HydrometerReportCard(report: HydrometerReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFF29B6F6) // أزرق فاتح

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Science, "Hydrometer Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))
            DataChip(
                label = "% Finer (at last reading)",
                value = report.result?.hydrometerResultPoints?.lastOrNull()?.percentFiner?.let { String.format(Locale.US, "%.1f%%", it) } ?: "N/A",
                color = accentColor
            )
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}

@Composable
fun PermeabilityReportCard(report: PermeabilityReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFF26C6DA) // سماوي

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.FilterAlt, "Permeability Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = "Permeability (K)",
                    value = report.result?.permeability?.let { String.format(Locale.US, "%.2E", it) } ?: "N/A",
                    color = accentColor
                )
                DataChip(
                    label = "Test Type",
                    value = if(report.testType == PermeabilityTestType.CONSTANT_HEAD) "Constant" else "Falling",
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}

@Composable
fun DcpReportCard(report: DcpReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFFFFA726) // برتقالي

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.TrendingDown, "DCP Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))

            // 🟢 (تصحيح) حساب المتوسط بشكل آمن
            val layers = report.result?.layers
            val avgCbr = layers?.map { it.estimatedCbr }?.average()

            val avgCbrText = if (avgCbr != null && !avgCbr.isNaN()) {
                String.format(Locale.US, "%.1f%%", avgCbr)
            } else {
                "N/A"
            }

            DataChip(
                label = "Avg. Est. CBR",
                value = avgCbrText,
                color = accentColor
            )
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}

@Composable
fun MaterialStrengthReportCard(report: MaterialStrengthReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFF7E57C2) // بنفسجي داكن

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bolt, "Strength Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))
            DataChip(
                label = report.testType.name,
                value = report.result?.let { String.format(Locale.US, "%.2f", it.calculatedStress) + " ${it.resultUnit}" } ?: "N/A",
                color = accentColor
            )
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}

@Composable
fun FwdReportCard(report: FwdReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFF42A5F5) // أزرق

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Waves, "FWD Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))
            DataChip(
                label = "Load",
                value = "${report.data.load} kN",
                color = accentColor
            )
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}

@Composable
fun AggregateSgReportCard(report: AggregateSgReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFFBCAAA4) // بني فاتح

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.ScatterPlot, "Agg SG Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = "Gs (Dry)",
                    value = report.result?.bulkDryGs?.let { String.format(Locale.US, "%.3f", it) } ?: "N/A",
                    color = accentColor
                )
                DataChip(
                    label = "Absorption",
                    value = report.result?.absorption?.let { String.format(Locale.US, "%.2f%%", it) } ?: "N/A",
                    color = accentColor
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}

@Composable
fun UnitWeightReportCard(report: UnitWeightReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val accentColor = Color(0xFF78909C) // رمادي مزرق

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, accentColor.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.FitnessCenter, "Unit Weight Icon", tint = accentColor, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = accentColor.copy(alpha = 0.2f))
            DataChip(
                label = "Unit Weight",
                value = report.result?.unitWeight?.let { String.format(Locale.US, "%.1f", it) + " kg/m³" } ?: "N/A",
                color = accentColor
            )
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO */ }, accentColor = accentColor)
        }
    }
}
// --- (نهاية الإضافة) ---


// --- بطاقة عرض تقرير التحليل المنخلي (Composable) ---
@Composable
fun SieveReportCard(report: SieveAnalysisReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, Yellow500.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Grain, "Sieve Icon", tint = Yellow500, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = Yellow500.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                val classification = report.result?.classification
                if (classification != null) {
                    DataChip("AASHTO", classification.aashto.groupName, color = Yellow500)
                    DataChip("USCS", classification.uscs.groupName, color = Yellow500)
                } else {
                    report.result?.let { res ->
                        DataChip(stringResource(R.string.sieve_percent_gravel), String.format(Locale.US, "%.1f%%", res.percentGravel), color = Yellow500.copy(alpha = 0.8f))
                        DataChip(stringResource(R.string.sieve_percent_sand), String.format(Locale.US, "%.1f%%", res.percentSand), color = Yellow500.copy(alpha = 0.8f))
                        DataChip(stringResource(R.string.sieve_percent_fines), String.format(Locale.US, "%.1f%%", res.percentFines), color = Yellow500.copy(alpha = 0.8f))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { /* TODO  */ }, onExport = { /* TODO  */ }, accentColor = Yellow500)
        }
    }
}

// --- بطاقة عرض تقرير بروكتور (Composable) ---
@Composable
fun ProctorReportCard(report: ProctorReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.LineWeight, "Proctor Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.parameters.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.parameters.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = stringResource(R.string.report_card_mdd),
                    value = report.result?.maxDryDensity?.let { String.format(Locale.US, "%.3f", it) } ?: "N/A",
                    color = MaterialTheme.colorScheme.primary
                )
                DataChip(
                    label = stringResource(R.string.report_card_omc),
                    value = report.result?.optimumMoistureContent?.let { "${String.format(Locale.US, "%.1f", it)}%" } ?: "N/A",
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO  */ }, accentColor = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- بطاقة عرض تقرير الوزن النوعي (Composable) ---
@Composable
fun SpecificGravityReportCard(report: SpecificGravityReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Iso, "Gs Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = stringResource(R.string.report_card_gs),
                    value = report.result?.specificGravity?.let { String.format(Locale.US, "%.3f", it) } ?: "N/A",
                    color = MaterialTheme.colorScheme.primary
                )
                if (report.testType == GsTestType.COARSE_AGG) {
                    report.result?.specificGravitySSD?.let {
                        DataChip("Gs (SSD)", String.format(Locale.US, "%.3f", it), color = MaterialTheme.colorScheme.secondary)
                    }
                    report.result?.absorption?.let {
                        DataChip("Absorp. %", String.format(Locale.US, "%.2f", it), color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO  */ }, accentColor = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- بطاقة عرض تقرير المخروط الرملي (الكثافة الحقلية) (Composable) ---
@Composable
fun SandConeReportCard(report: SandConeReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val compaction = report.result?.compactionPercentage
    val isPass = compaction != null && report.result?.requiredCompaction != null && compaction >= (report.result?.requiredCompaction ?: 95.0)
    val compactionColor = if (compaction == null) MaterialTheme.colorScheme.onSurfaceVariant else if (isPass) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Grass, "Field Density Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = stringResource(R.string.sandcone_dry_density_g_cm3),
                    value = report.result?.dryDensity?.let { String.format(Locale.US, "%.3f", it) } ?: "N/A",
                    color = MaterialTheme.colorScheme.primary
                )
                DataChip(
                    label = stringResource(R.string.report_card_compaction),
                    value = compaction?.let { "${String.format(Locale.US, "%.1f", it)}%" } ?: "N/A",
                    color = compactionColor
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO  */ }, accentColor = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- بطاقة عرض تقرير لوس أنجلوس (Composable) ---
@Composable
fun LAAbrasionReportCard(report: LAAbrasionReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val specLimit = report.data.specLimit.toDoubleOrNull()
    val isPass = specLimit != null && report.result != null && report.result!!.percentLoss <= specLimit
    val lossColor = if (specLimit == null) MaterialTheme.colorScheme.primary else if (isPass) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Diamond, "LA Abrasion Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = stringResource(R.string.report_card_la_loss),
                    value = report.result?.percentLoss?.let { "${String.format(Locale.US, "%.1f", it)}%" } ?: "N/A",
                    color = lossColor
                )
                DataChip(
                    label = stringResource(R.string.agg_la_grading_label),
                    value = report.data.grading,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO  */ }, accentColor = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- بطاقة عرض تقرير شكل الحبيبات (Composable) ---
@Composable
fun ParticleShapeReportCard(report: ParticleShapeReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val specLimit = report.data.specLimit.toDoubleOrNull()
    val isPass = specLimit != null && report.result != null && report.result!!.percentExceedingRatio <= specLimit
    val resultColor = if (specLimit == null) MaterialTheme.colorScheme.primary else if (isPass) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error

    val reportCardDateText = stringResource(R.string.report_card_date, report.testInfo.testDate)
    val labelExceedingText = stringResource(R.string.particle_shape_percent_exceeding_ratio_short, report.data.ratio)
    val labelTypeText = stringResource(R.string.particle_shape_type_label)
    val valueTypeText = stringResource(report.data.particleType.displayResId)

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AspectRatio, "Particle Shape Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(reportCardDateText, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = labelExceedingText,
                    value = report.result?.percentExceedingRatio?.let { "${String.format(Locale.US, "%.1f", it)}%" } ?: "N/A",
                    color = resultColor
                )
                DataChip(
                    label = labelTypeText,
                    value = valueTypeText,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO  */ }, accentColor = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- (إضافة) بطاقة تقرير الأصالة ---
@Composable
fun SoundnessReportCard(report: SoundnessReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val specLimit = report.data.specLimit.toDoubleOrNull()
    val isPass = specLimit != null && report.result != null && report.result!!.weightedAverageLoss <= specLimit
    val resultColor = if (specLimit == null) MaterialTheme.colorScheme.primary else if (isPass) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.AcUnit, "Soundness Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                DataChip(
                    label = stringResource(R.string.soundness_total_weighted_loss),
                    value = report.result?.weightedAverageLoss?.let { "${String.format(Locale.US, "%.1f", it)}%" } ?: "N/A",
                    color = resultColor
                )
                DataChip(
                    label = stringResource(R.string.soundness_solution_type),
                    value = stringResource(id = report.data.solutionType.displayResId),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO  */ }, accentColor = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- (إضافة) بطاقة تقرير الكتل الطينية ---
@Composable
fun ClayLumpsReportCard(report: ClayLumpsReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val specLimit = report.data.specLimit.toDoubleOrNull()
    val isPass = specLimit != null && report.result != null && report.result!!.percentLoss <= specLimit
    val resultColor = if (specLimit == null) MaterialTheme.colorScheme.primary else if (isPass) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.BubbleChart, "Clay Lumps Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            DataChip(
                label = stringResource(R.string.clay_lumps_percent_loss),
                value = report.result?.percentLoss?.let { "${String.format(Locale.US, "%.1f", it)}%" } ?: "N/A",
                color = resultColor
            )
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO  */ }, accentColor = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- (إضافة) بطاقة تقرير المكافئ الرملي ---
@Composable
fun SandEquivalentReportCard(report: SandEquivalentReport, onLoad: () -> Unit, onDelete: () -> Unit) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    if (showDeleteDialog) { DeleteDialog(onConfirm = { onDelete(); showDeleteDialog = false }, onDismiss = { showDeleteDialog = false }) }

    val specLimit = report.data.specLimit.toDoubleOrNull()
    val isPass = specLimit != null && report.result != null && report.result!!.averageResult >= specLimit
    val resultColor = if (specLimit == null) MaterialTheme.colorScheme.primary else if (isPass) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error

    ElevatedCard(
        shape = MaterialTheme.shapes.medium,
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Science, "Sand Eq. Icon", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(report.testInfo.boreholeNo, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            Text(stringResource(R.string.report_card_date, report.testInfo.testDate), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 32.dp))
            Divider(modifier = Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            DataChip(
                label = stringResource(R.string.sand_eq_average_result),
                value = report.result?.averageResult?.let { "${String.format(Locale.US, "%.0f", it)}%" } ?: "N/A",
                color = resultColor
            )
            Spacer(Modifier.height(16.dp))
            ActionRow(onLoad = onLoad, onDelete = { showDeleteDialog = true }, onExport = { /* TODO  */ }, accentColor = MaterialTheme.colorScheme.primary)
        }
    }
}


// --- صف أزرار الإجراءات (تحميل، حذف، تصدير) ---
@Composable
private fun ActionRow(
    onLoad: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit,
    accentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onExport) {
            Icon(Icons.Default.Share, stringResource(R.string.export), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
        }
        Spacer(modifier = Modifier.width(4.dp))
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.Delete, stringResource(R.string.delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = onLoad,
            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
        ) {
            Text(stringResource(R.string.load_data), color = MaterialTheme.colorScheme.onPrimary)
        }
    }
}

// --- عنوان القسم (Composable) ---
@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp, top = 16.dp)
    )
}

// --- رقاقة عرض البيانات (Composable) ---
@Composable
fun DataChip(label: String, value: String, color: Color = MaterialTheme.colorScheme.primary) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, letterSpacing = 0.8.sp)
        Text(value, color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
    }
}

// --- نافذة تأكيد الحذف (Composable) ---
@Composable
fun DeleteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        title = { Text(stringResource(R.string.confirm_deletion), color = MaterialTheme.colorScheme.onSurface) },
        text = { Text(stringResource(R.string.confirm_deletion_message), color = MaterialTheme.colorScheme.onSurfaceVariant) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) {
                Text(stringResource(R.string.purge_record), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel), color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}
