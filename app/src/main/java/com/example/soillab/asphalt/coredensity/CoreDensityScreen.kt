package com.example.soillab.asphalt.coredensity

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.util.FileOpener
import com.example.soillab.asphalt.common.ResultItemRow
import com.example.soillab.asphalt.common.EmptyResultsPlaceholder
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoreDensityScreen(
    viewModel: CoreDensityViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    aiViewModel: SpecAdvisorViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val tabs = listOf(
        Triple(stringResource(R.string.info_tab), Icons.Default.Info, 0),
        Triple(stringResource(R.string.data_tab), Icons.Default.TableChart, 1),
        Triple(stringResource(R.string.results_tab), Icons.Default.Analytics, 2)
    )

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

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
                projectViewModel.uiState.value.currentProject?.let { currentProject ->
                    viewModel.onBoreholeSelected(currentProject, borehole)
                }
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    HorizontalDivider(Modifier.padding(vertical = 12.dp))
                    TestInfoSection(
                        info = uiState.testInfo,
                        onInfoChange = { viewModel.onTestInfoChange(it) }
                    )
                }
            }
        }
    ) {
        AIBotWrapper(
            showButton = uiState.avgCompaction > 0,
            aiViewModel = aiViewModel,
            onBotOpen = {
                aiViewModel.analyzeTest(
                    com.example.soillab.ui.ai.request.TestAnalysisRequest.AsphaltCore(
                        avgCompaction = uiState.avgCompaction,
                        stdDev = uiState.stdDev,
                        layer = uiState.layerName
                    )
                )
            }
        ) {
            Scaffold(
                topBar = {
                    Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
                        CenterAlignedTopAppBar(
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(stringResource(R.string.core_density_title), fontWeight = FontWeight.Bold)
                                    Text("ASTM D2726 / Smart LIMS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.EditNote, null) }
                                IconButton(
                                    onClick = { 
                                        val activity = context as? Activity
                                        activity?.let { act ->
                                            com.example.soillab.util.RewardedAdManager.showAd(act) {
                                                viewModel.exportToPdf(act) { uri ->
                                                    uri?.let { FileOpener.openFile(context, it) }
                                                }
                                            }
                                        }
                                    },
                                    enabled = !uiState.isExporting
                                ) { Icon(Icons.Default.PictureAsPdf, null) }
                                IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, null) }
                            }
                        )
                        SecondaryTabRow(selectedTabIndex = uiState.selectedTab, divider = {}) {
                            tabs.forEach { (title, icon, index) ->
                                Tab(
                                    selected = uiState.selectedTab == index,
                                    onClick = { viewModel.onTabSelected(index) },
                                    text = { Text(title, fontSize = 11.sp) },
                                    icon = { Icon(icon, null, modifier = Modifier.size(18.dp)) }
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            ) { padding ->
                Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                    AnimatedContent(targetState = uiState.selectedTab, label = "TabTransition") { targetTab ->
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            when (targetTab) {
                                0 -> CoreInfoTab(uiState, viewModel, onLinkBorehole = { showBoreholeSelector = true })
                                1 -> CoreDataTab(uiState, viewModel)
                                2 -> CoreResultsTab(uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CoreInfoTab(uiState: CoreDensityUiState, viewModel: CoreDensityViewModel, onLinkBorehole: () -> Unit) {
    Card(onClick = onLinkBorehole, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Link, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.location_bh), style = MaterialTheme.typography.labelSmall)
                Text(uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.primary)
        }
    }

    SectionCard(title = stringResource(R.string.core_setup), icon = Icons.Default.Layers) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = uiState.layerName, onValueChange = viewModel::onLayerNameChange, label = stringResource(R.string.layer_name))
            NeuralInput(value = uiState.thicknessDesign, onValueChange = viewModel::onDesignThicknessChange, label = stringResource(R.string.design_thickness_mm), keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun CoreDataTab(uiState: CoreDensityUiState, viewModel: CoreDensityViewModel) {
    SectionCard(title = stringResource(R.string.standard_gmm_ref), icon = Icons.Default.HistoryEdu) {
        var expanded by remember { mutableStateOf(false) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                OutlinedTextField(
                    value = uiState.selectedMixDesign?.name ?: stringResource(R.string.select_jmf_prompt),
                    onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } }
                )
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.sandcone_no_proctor)) }, onClick = { viewModel.onMixDesignSelected(null); expanded = false })
                    uiState.availableMixDesigns.forEach { mix ->
                        DropdownMenuItem(text = { Text(mix.name) }, onClick = { viewModel.onMixDesignSelected(mix); expanded = false })
                    }
                }
            }
            IconButton(onClick = { viewModel.loadExample() }, modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))) {
                Icon(Icons.Default.Bolt, stringResource(R.string.load_example_btn), tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(12.dp))
        NeuralInput(value = uiState.standardDensity, onValueChange = viewModel::onStandardDensityChange, label = stringResource(R.string.avg_gmb), keyboardType = KeyboardType.Decimal)
    }

    uiState.cores.forEachIndexed { index, core ->
        CoreEntryCard(index = index, core = core, onUpdate = { viewModel.onCoreUpdate(core.id, it) }, onRemove = { viewModel.removeCore(core.id) })
    }

    Button(onClick = { viewModel.addCore() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)) {
        Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.add_core_btn))
    }
}

@Composable
fun CoreEntryCard(index: Int, core: CoreSpecimenUiModel, onUpdate: (CoreSpecimenUiModel) -> Unit, onRemove: () -> Unit) {
    val isFailing = core.compaction > 0 && core.compaction < 92.0
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = if (isFailing) BorderStroke(2.dp, Color.Red) else null,
        colors = CardDefaults.cardColors(containerColor = if (isFailing) Color.Red.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.PinDrop, null, tint = if (isFailing) Color.Red else MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.core_entry_title, index + 1), fontWeight = FontWeight.Bold)
                }
                if (index > 0) { IconButton(onClick = onRemove) { Icon(Icons.Default.DeleteOutline, null, tint = Color.Red) } }
            }
            if (isFailing) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.background(Color.Red.copy(alpha = 0.1f), RoundedCornerShape(8.dp)).padding(8.dp)) {
                    Icon(Icons.Default.Warning, null, tint = Color.Red, modifier = Modifier.size(16.dp))
                    Text("CRITICAL: Under-compaction risk", style = MaterialTheme.typography.labelSmall, color = Color.Red, fontWeight = FontWeight.Bold)
                }
            }
            NeuralInput(value = core.location, onValueChange = { onUpdate(core.copy(location = it)) }, label = stringResource(R.string.location))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = core.weightInAir, onValueChange = { onUpdate(core.copy(weightInAir = it)) }, label = "Air (g)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = core.weightSSD, onValueChange = { onUpdate(core.copy(weightSSD = it)) }, label = "SSD (g)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = core.weightInWater, onValueChange = { onUpdate(core.copy(weightInWater = it)) }, label = "Water (g)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            NeuralInput(value = core.thicknessMm, onValueChange = { onUpdate(core.copy(thicknessMm = it)) }, label = stringResource(R.string.thickness_mm), keyboardType = KeyboardType.Decimal)
            if (core.gmb > 0) {
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Gmb: ${String.format(Locale.US, "%.3f", core.gmb)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("${stringResource(R.string.compaction_label)}: ${String.format(Locale.US, "%.1f%%", core.compaction)}", style = MaterialTheme.typography.labelMedium, color = if (core.compaction < 92.0) Color.Red else if (core.compaction < 97.0) Color(0xFFFFA000) else MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun CoreResultsTab(uiState: CoreDensityUiState) {
    if (uiState.avgCompaction > 0) {
        // Lot Acceptance Evaluation Card
        SectionCard(title = "Lot Acceptance Analysis", icon = Icons.Default.Gavel) {
            val (statusText, statusColor) = when (uiState.acceptanceStatus) {
                LotAcceptanceStatus.PASS -> "PASS (Full Payment)" to Color(0xFF4CAF50)
                LotAcceptanceStatus.PENALTY -> "PENALTY (Adjusted Pay)" to Color(0xFFFFA000)
                LotAcceptanceStatus.REJECT -> "REJECT (Remove & Replace)" to Color.Red
                else -> "PENDING" to Color.Gray
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally, 
                modifier = Modifier.fillMaxWidth().background(statusColor.copy(alpha = 0.1f), RoundedCornerShape(12.dp)).padding(16.dp)
            ) {
                Text(statusText, style = MaterialTheme.typography.headlineMedium, color = statusColor, fontWeight = FontWeight.Black)
                Text("Statistical quality assessment based on mean and variability (σ)", style = MaterialTheme.typography.labelSmall, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }

        // Quality Control Chart
        SectionCard(title = "Compaction Quality Control Chart", icon = Icons.Default.StackedLineChart) {
            Box(Modifier.fillMaxWidth().height(250.dp).padding(8.dp)) {
                AndroidView(factory = { context ->
                    BarChart(context).apply {
                        description.isEnabled = false; legend.isEnabled = true; setDrawGridBackground(false)
                        xAxis.apply {
                            position = XAxis.XAxisPosition.BOTTOM; setDrawGridLines(false); granularity = 1f
                            valueFormatter = object : ValueFormatter() { override fun getFormattedValue(value: Float): String = "Core ${value.toInt() + 1}" }
                        }
                        axisLeft.apply {
                            setDrawGridLines(true); axisMinimum = 85f; axisMaximum = 105f
                            addLimitLine(LimitLine(97f, "Target (97%)").apply { lineColor = android.graphics.Color.GREEN; lineWidth = 2f; enableDashedLine(10f, 10f, 0f); labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP })
                            addLimitLine(LimitLine(92f, "Min Limit (92%)").apply { lineColor = android.graphics.Color.RED; lineWidth = 2f; labelPosition = LimitLine.LimitLabelPosition.RIGHT_BOTTOM })
                        }
                        axisRight.isEnabled = false
                    }
                }, update = { chart ->
                    val entries = uiState.cores.filter { it.compaction > 0 }.mapIndexed { index, core -> BarEntry(index.toFloat(), core.compaction.toFloat()) }
                    val dataSet = BarDataSet(entries, "Lot Compaction (%)").apply {
                        colors = uiState.cores.filter { it.compaction > 0 }.map { if (it.compaction < 92.0) android.graphics.Color.RED else android.graphics.Color.parseColor("#1976D2") }
                        valueTextSize = 10f
                        valueFormatter = object : ValueFormatter() { override fun getFormattedValue(value: Float): String = String.format(Locale.US, "%.1f%%", value) }
                    }
                    chart.data = BarData(dataSet); chart.invalidate()
                }, modifier = Modifier.fillMaxSize())
            }
        }

        SectionCard(title = stringResource(R.string.compaction_results), icon = Icons.Outlined.Analytics) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultItemRow(stringResource(R.string.avg_field_gmb), String.format(Locale.US, "%.3f", uiState.avgGmb))
                ResultItemRow("Lot Variability (σ)", String.format(Locale.US, "%.2f %%", uiState.stdDev))
                ResultItemRow(stringResource(R.string.avg_thickness_mm), String.format(Locale.US, "%.1f mm", uiState.avgThickness))
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.compaction_label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.US, "%.1f %%", uiState.avgCompaction), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = if (uiState.avgCompaction < 92.0) Color.Red else if (uiState.avgCompaction < 97.0) Color(0xFFFFA000) else MaterialTheme.colorScheme.primary)
                }
            }
        }

        SectionCard(title = stringResource(R.string.ai_engineering_insights), icon = Icons.Default.AutoAwesome) {
            Text(uiState.aiAnalysis, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        EmptyResultsPlaceholder()
    }
}
