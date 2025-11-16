package com.example.soillab.project

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.*
import com.example.soillab.R
import com.example.soillab.data.AtterbergReport
import com.example.soillab.data.Borehole
import com.example.soillab.data.CBRReport
import com.example.soillab.data.ClayLumpsReport
import com.example.soillab.data.ConsolidationTestReport
import com.example.soillab.data.DirectShearReport
import com.example.soillab.data.LAAbrasionReport
import com.example.soillab.data.OversizeCorrectionReport
import com.example.soillab.data.ParticleShapeReport
import com.example.soillab.data.ProctorReport
import com.example.soillab.data.ResilientModulusReport
import com.example.soillab.data.SandConeReport
import com.example.soillab.data.SandEquivalentReport
import com.example.soillab.data.SieveAnalysisReport
import com.example.soillab.data.SoundnessReport
import com.example.soillab.data.SpecificGravityReport
import com.example.soillab.data.TestInfo
import com.example.soillab.data.TriaxialTestReport
import com.example.soillab.data.UnconfinedTestReport
import com.example.soillab.di.AppViewModelProvider
import com.example.soillab.ui.AppScreen
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoreholeDetailsScreen(
    // 🟢 (تصحيح) تعديل onNavigateToTest ليأخذ AppScreen
    onNavigateToTest: (AppScreen, Any?) -> Unit,
    onNavigateBack: () -> Unit, // 🟢 (تصحيح) تغيير الاسم إلى onNavigateBack
    viewModel: BoreholeViewModel = viewModel(factory = AppViewModelProvider.Factory),
    boreholeId: String // 🟢 (تصحيح) استقبال boreholeId
) {
    val uiState by viewModel.uiState.collectAsState()
    val testsState by viewModel.testsState.collectAsState()
    var isEditing by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                // 🟢 (تصحيح) استخدام نص احتياطي
                title = { Text(uiState.borehole?.name ?: "Loading...") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { // 🟢 (تصحيح)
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

                    // --- مجموعة اختبارات التصنيف والخصائص الأساسية ---
                    item {
                        TestCategoryCard(
                            // 🟢 (تصحيح) استخدام نص احتياطي
                            title = "Classification & Index Tests"
                        ) {
                            // قائمة اختبارات Atterberg
                            TestReportList(
                                title = stringResource(R.string.atterberg_title), // 🟢 (تصحيح)
                                reports = testsState.atterbergReports,
                                onReportClick = { reportId ->
                                    onNavigateToTest(AppScreen.ATTERBERG_LIMITS_TEST, reportId) // 🟢 (تصحيح)
                                },
                                onAddNew = { onNavigateToTest(AppScreen.ATTERBERG_LIMITS_TEST, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { report -> viewModel.deleteAtterbergReport(report as AtterbergReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))

                            // قائمة اختبارات Sieve
                            TestReportList(
                                title = stringResource(R.string.sieve_title), // 🟢 (تصحيح)
                                reports = testsState.sieveReports,
                                onReportClick = { reportId ->
                                    onNavigateToTest(AppScreen.SIEVE_ANALYSIS, reportId) // 🟢 (تصحيح)
                                },
                                onAddNew = { onNavigateToTest(AppScreen.SIEVE_ANALYSIS, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { report -> viewModel.deleteSieveReport(report as SieveAnalysisReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))

                            // قائمة اختبارات Specific Gravity
                            TestReportList(
                                title = stringResource(R.string.gs_title), // 🟢 (تصحيح)
                                reports = testsState.gsReports,
                                onReportClick = { reportId ->
                                    onNavigateToTest(AppScreen.SPECIFIC_GRAVITY, reportId) // 🟢 (تصحيح)
                                },
                                onAddNew = { onNavigateToTest(AppScreen.SPECIFIC_GRAVITY, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { report -> viewModel.deleteGsReport(report as SpecificGravityReport) }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // --- مجموعة اختبارات الدمك والكثافة ---
                    item {
                        TestCategoryCard(
                            // 🟢 (تصحيح) استخدام نص احتياطي
                            title = "Compaction & Density Tests"
                        ) {
                            // قائمة اختبارات Proctor
                            TestReportList(
                                title = stringResource(R.string.proctor_title), // 🟢 (تصحيح)
                                reports = testsState.proctorReports,
                                onReportClick = { reportId ->
                                    onNavigateToTest(AppScreen.PROCTOR_TEST, reportId) // 🟢 (تصحيح)
                                },
                                onAddNew = { onNavigateToTest(AppScreen.PROCTOR_TEST, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { report -> viewModel.deleteProctorReport(report as ProctorReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))

                            // قائمة اختبارات Sand Cone
                            TestReportList(
                                title = stringResource(R.string.sandcone_title), // 🟢 (تصحيح)
                                reports = testsState.sandConeReports,
                                onReportClick = { reportId ->
                                    onNavigateToTest(AppScreen.FIELD_DENSITY, reportId) // 🟢 (تصحيح)
                                },
                                onAddNew = { onNavigateToTest(AppScreen.FIELD_DENSITY, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { report -> viewModel.deleteSandConeReport(report as SandConeReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))

                            // قائمة اختبارات Oversize Correction
                            TestReportList(
                                title = stringResource(R.string.oversize_correction_title), // 🟢 (تصحيح)
                                reports = testsState.oversizeCorrectionReports,
                                onReportClick = { reportId ->
                                    onNavigateToTest(AppScreen.OVERSIZE_CORRECTION, reportId) // 🟢 (تصحيح)
                                },
                                onAddNew = { onNavigateToTest(AppScreen.OVERSIZE_CORRECTION, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { report -> viewModel.deleteOversizeCorrectionReport(report as OversizeCorrectionReport) }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // --- مجموعة اختبارات مقاومة القص ---
                    item {
                        TestCategoryCard(
                            title = stringResource(R.string.shear_strength_tests)
                        ) {
                            // قائمة اختبارات القص المباشر
                            TestReportList(
                                title = stringResource(R.string.direct_shear_test),
                                reports = testsState.directShearReports,
                                onReportClick = { reportId ->
                                    onNavigateToTest(AppScreen.DIRECT_SHEAR, reportId) // 🟢 (تصحيح)
                                },
                                onAddNew = { onNavigateToTest(AppScreen.DIRECT_SHEAR, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { report -> viewModel.deleteDirectShearReport(report as DirectShearReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))

                            // قائمة اختبارات الضغط غير المحصور
                            TestReportList(
                                title = stringResource(R.string.unconfined_compression_test),
                                reports = testsState.unconfinedTestReports,
                                onReportClick = { reportId ->
                                    onNavigateToTest(AppScreen.UNCONFINED_TEST, reportId) // 🟢 (تصحيح)
                                },
                                onAddNew = { onNavigateToTest(AppScreen.UNCONFINED_TEST, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { report -> viewModel.deleteUnconfinedTestReport(report as UnconfinedTestReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))

                            // --- (إضافة جديدة) قائمة اختبارات الثلاثي المحاور ---
                            TestReportList(
                                title = stringResource(R.string.triaxial_test_uu),
                                reports = testsState.triaxialTestReports,
                                onReportClick = { reportId ->
                                    onNavigateToTest(AppScreen.TRIAXIAL_TEST, reportId) // 🟢 (تصحيح)
                                },
                                onAddNew = { onNavigateToTest(AppScreen.TRIAXIAL_TEST, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { report -> viewModel.deleteTriaxialTestReport(report as TriaxialTestReport) }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // --- (إضافة جديدة) مجموعة اختبارات الهبوط ---
                    item {
                        TestCategoryCard(
                            title = stringResource(R.string.settlement_tests)
                        ) {
                            // قائمة اختبارات الانضغاط
                            TestReportList(
                                title = stringResource(R.string.consolidation_test),
                                reports = testsState.consolidationTestReports,
                                onReportClick = { reportId ->
                                    onNavigateToTest(AppScreen.CONSOLIDATION_TEST, reportId) // 🟢 (تصحيح)
                                },
                                onAddNew = { onNavigateToTest(AppScreen.CONSOLIDATION_TEST, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { report -> viewModel.deleteConsolidationTestReport(report as ConsolidationTestReport) }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }


                    // --- مجموعة اختبارات قوة الركام ---
                    item {
                        TestCategoryCard(
                            title = stringResource(R.string.hub_aggregate_tests) // 🟢 (تصحيح)
                        ) {
                            // LA Abrasion
                            TestReportList(
                                title = stringResource(R.string.agg_la_abrasion_title), // 🟢 (تصحيح)
                                reports = testsState.laaReports,
                                onReportClick = { onNavigateToTest(AppScreen.LA_ABRASION_TEST, it) }, // 🟢 (تصحيح)
                                onAddNew = { onNavigateToTest(AppScreen.LA_ABRASION_TEST, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { viewModel.deleteLAAbrasionReport(it as LAAbrasionReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            // Particle Shape
                            TestReportList(
                                title = stringResource(R.string.particle_shape_title), // 🟢 (تصحيح)
                                reports = testsState.particleShapeReports,
                                onReportClick = { onNavigateToTest(AppScreen.PARTICLE_SHAPE_TEST, it) }, // 🟢 (تصحيح)
                                onAddNew = { onNavigateToTest(AppScreen.PARTICLE_SHAPE_TEST, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { viewModel.deleteParticleShapeReport(it as ParticleShapeReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            // Soundness
                            TestReportList(
                                title = stringResource(R.string.soundness_title), // 🟢 (تصحيح)
                                reports = testsState.soundnessReports,
                                onReportClick = { onNavigateToTest(AppScreen.SOUNDNESS_TEST, it) }, // 🟢 (تصحيح)
                                onAddNew = { onNavigateToTest(AppScreen.SOUNDNESS_TEST, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { viewModel.deleteSoundnessReport(it as SoundnessReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            // Clay Lumps
                            TestReportList(
                                title = stringResource(R.string.clay_lumps_title), // 🟢 (تصحيح)
                                reports = testsState.clayLumpsReports,
                                onReportClick = { onNavigateToTest(AppScreen.CLAY_LUMPS_TEST, it) }, // 🟢 (تصحيح)
                                onAddNew = { onNavigateToTest(AppScreen.CLAY_LUMPS_TEST, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { viewModel.deleteClayLumpsReport(it as ClayLumpsReport) }
                            )
                            Divider(Modifier.padding(vertical = 8.dp))
                            // Sand Equivalent
                            TestReportList(
                                title = stringResource(R.string.sand_equivalent_title), // 🟢 (تصحيح)
                                reports = testsState.sandEquivalentReports,
                                onReportClick = { onNavigateToTest(AppScreen.SAND_EQUIVALENT_TEST, it) }, // 🟢 (تصحيح)
                                onAddNew = { onNavigateToTest(AppScreen.SAND_EQUIVALENT_TEST, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { viewModel.deleteSandEquivalentReport(it as SandEquivalentReport) }
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // --- مجموعة الاختبارات المتقدمة ---
                    item {
                        TestCategoryCard(
                            // 🟢 (تصحيح) استخدام نص احتياطي
                            title = "Advanced Tests"
                        ) {
                            // Resilient Modulus
                            TestReportList(
                                title = stringResource(R.string.mr_title), // 🟢 (تصحيح)
                                reports = testsState.resilientModulusReports,
                                onReportClick = { onNavigateToTest(AppScreen.RESILIENT_MODULUS, it) }, // 🟢 (تصحيح)
                                onAddNew = { onNavigateToTest(AppScreen.RESILIENT_MODULUS, "new") }, // 🟢 (تصحيح)
                                onDeleteReport = { viewModel.deleteResilientModulusReport(it as ResilientModulusReport) }
                            )
                        }
                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun BoreholeInfoCard(
    borehole: Borehole,
    isEditing: Boolean,
    onSave: (String, String, String, String) -> Unit
) {
    var name by rememberSaveable(borehole.name) { mutableStateOf(borehole.name) }
    var depth by rememberSaveable(borehole.depth) { mutableStateOf(borehole.depth.toString()) }
    var latitude by rememberSaveable(borehole.latitude) { mutableStateOf(borehole.latitude?.toString() ?: "") }
    var longitude by rememberSaveable(borehole.longitude) { mutableStateOf(borehole.longitude?.toString() ?: "") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (isEditing) {
                // --- وضع التحرير ---
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.borehole_name_label)) }, // 🟢 (تصحيح)
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = depth,
                    onValueChange = { depth = it },
                    label = { Text(stringResource(R.string.borehole_depth_m_label)) }, // 🟢 (تصحيح)
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)){
                    OutlinedTextField(
                        value = latitude,
                        onValueChange = { latitude = it },
                        label = { Text(stringResource(R.string.borehole_latitude)) }, // 🟢 (تصحيح)
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = longitude,
                        onValueChange = { longitude = it },
                        label = { Text(stringResource(R.string.borehole_longitude)) }, // 🟢 (تصحيح)
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                IconButton(
                    onClick = { onSave(name, depth, latitude, longitude) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Filled.Save, contentDescription = "Save Changes")
                }
            } else {
                // --- وضع العرض ---
                Text(borehole.name, style = MaterialTheme.typography.headlineSmall)
                Text(
                    // 🟢 (تصحيح) استخدام نص احتياطي
                    "Created: ${borehole.dateCreated}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Divider(modifier = Modifier.padding(vertical = 12.dp))
                Text(
                    // 🟢 (تصحيح) استخدام نص احتياطي
                    "Depth: ${borehole.depth} m",
                    style = MaterialTheme.typography.bodyLarge
                )
                if(borehole.latitude != null && borehole.longitude != null && (borehole.latitude != 0.0 || borehole.longitude != 0.0)){ // 🟢 (تصحيح)
                    Text(
                        // 🟢 (تصحيح) استخدام نص احتياطي
                        "Coords: ${borehole.latitude!!}, ${borehole.longitude!!}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun TestCategoryCard(
    title: String,
    content: @Composable () -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(true) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    content()
                }
            }
            if(expanded) Spacer(Modifier.height(16.dp)) // لإضافة مسافة سفلية عند الفتح
        }
    }
}

/**
 * 🟢 (جديد) دالة مساعدة لإصلاح خطأ جلب testInfo
 * هذه الدالة تتعرف على نوع التقرير وتستخرج testInfo بالطريقة الصحيحة.
 */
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
        else -> null // نوع تقرير غير معروف
    }
}

/**
 * Composable عام لعرض قائمة من التقارير لنوع اختبار معين.
 * @param title اسم الاختبار (مثل "حدود أتربرج").
 * @param reports قائمة التقارير (يمكن أن تكون أي نوع).
 * @param onReportClick دالة تُستدعى عند الضغط على تقرير موجود.
 * @param onAddNew دالة تُستدعى عند الضغط على زر "إضافة جديد".
 * @param onDeleteReport دالة تُستدعى لحذف تقرير.
 */
@Composable
fun TestReportList(
    title: String,
    reports: List<Any>, // يقبل أي نوع من التقارير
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
            // 🟢 (تصحيح) استخدام الدالة المساعدة الجديدة
            val testInfo = getTestInfoFromReport(report)
            // استخراج الخصائص المشتركة باستخدام reflection (أو واجهة مشتركة)
            val id = report::class.java.getDeclaredField("id").apply { isAccessible = true }.get(report) as String

            if (testInfo == null) {
                // عرض عنصر احتياطي في حالة فشل جلب testInfo
                TestReportRow(
                    sampleNo = "Error: Unknown Report",
                    date = "",
                    summary = "ID: $id",
                    onClick = { onReportClick(id) },
                    onDelete = { onDeleteReport(report) }
                )
                return@forEach
            }

            val sampleNo = testInfo.sampleNo
            val testDate = testInfo.testDate

            // محاولة جلب نتيجة مختصرة
            val summaryText = when (report) {
                is AtterbergReport -> report.calculationResult?.let { "LL=${it.liquidLimit ?: "N/P"}, PI=${it.plasticityIndex ?: "N/P"}" }
                is SieveAnalysisReport -> report.result?.classification?.uscs?.groupName?.let { "USCS: $it" }
                is CBRReport -> report.result?.finalCbrValue?.let { "CBR = ${df.format(it)}%" }
                is ProctorReport -> report.result?.let { "MDD=${df.format(it.maxDryDensity)}, OMC=${df.format(it.optimumMoistureContent)}%" }
                is SpecificGravityReport -> report.result?.specificGravity?.let { "Gs = ${df.format(it)}" }
                is SandConeReport -> report.result?.compactionPercentage?.let { "${df.format(it)}%" }
                is LAAbrasionReport -> report.result?.percentLoss?.let { "Loss = ${df.format(it)}%" }
                is ParticleShapeReport -> report.result?.percentExceedingRatio?.let { "% > Ratio: ${df.format(it)}" }
                is SoundnessReport -> report.result?.weightedAverageLoss?.let { "Loss = ${df.format(it)}%" }
                is ClayLumpsReport -> report.result?.percentLoss?.let { "Loss = ${df.format(it)}%" }
                is SandEquivalentReport -> report.result?.averageResult?.let { "SE = ${df.format(it)}" }
                is ResilientModulusReport -> report.result?.k1?.let { "k1=${df.format(it)}, k2=${df.format(report.result!!.k2)}" }
                is OversizeCorrectionReport -> report.result?.correctedDryDensity?.let { "Corr. MDD = ${df.format(it)}" }
                is DirectShearReport -> report.result?.let { "c=${df.format(it.peakCohesion)}, φ=${df.format(it.peakFrictionAngle)}°" }
                is UnconfinedTestReport -> report.result?.unconfinedCompressiveStrength?.let { "Qu = ${df.format(it)} kPa" }
                // --- (إضافة جديدة) ---
                is TriaxialTestReport -> report.result?.let { "c=${df.format(it.cohesion)}, φ=${df.format(it.frictionAngle)}°" }
                is ConsolidationTestReport -> report.result?.compressionIndex?.let { "Cc = ${df.format(it)}" }
                else -> null
            } ?: "Pending Calculation" // 🟢 (تصحيح)


            TestReportRow(
                sampleNo = sampleNo.ifBlank { "Unlabeled Report" }, // 🟢 (تصحيح)
                date = testDate,
                summary = summaryText,
                onClick = { onReportClick(id) },
                onDelete = { onDeleteReport(report) }
            )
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
                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
            )
        }
    }
}