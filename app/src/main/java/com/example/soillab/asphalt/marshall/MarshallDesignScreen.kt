package com.example.soillab.asphalt.marshall

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import com.example.soillab.util.RewardedAdManager
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarshallDesignScreen(
    viewModel: MarshallDesignViewModel = hiltViewModel(),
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

    var isExporting by remember { mutableStateOf(false) }

    val tabs = listOf(
        Triple(stringResource(R.string.info_tab), Icons.Default.Info, 0),
        Triple(stringResource(R.string.tab_design_points), Icons.Default.TableChart, 1),
        Triple(stringResource(R.string.tab_analysis_plots), Icons.Default.Analytics, 2)
    )

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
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
            showButton = uiState.optimumAsphaltContent > 0,
            aiViewModel = aiViewModel,
            onBotOpen = {
                uiState.resultAtOac?.let { res ->
                    aiViewModel.analyzeTest(
                        com.example.soillab.ui.ai.request.TestAnalysisRequest.AsphaltMarshallDesign(
                            oac = uiState.optimumAsphaltContent,
                            trafficCategory = uiState.trafficCategory,
                            maxStability = res.correctedStability,
                            flowAtOac = res.flow,
                            vtmAtOac = res.vtm,
                            vmaAtOac = res.vma
                        )
                    )
                }
            }
        ) {
            Scaffold(
                topBar = {
                    Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
                        CenterAlignedTopAppBar(
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(stringResource(R.string.marshall_mix_design), fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.std_astm_d6927) + " / Smart LIMS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.EditNote, null) }
                                
                                Box(contentAlignment = Alignment.Center) {
                                    IconButton(
                                        onClick = { 
                                            val activity = context as Activity
                                            RewardedAdManager.showAd(activity) {
                                                isExporting = true
                                                viewModel.exportToPdf(
                                                    onComplete = { uri ->
                                                        isExporting = false
                                                        FileOpener.openFile(context, uri)
                                                    },
                                                    onError = { 
                                                        isExporting = false
                                                        Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            }
                                        },
                                        enabled = !isExporting
                                    ) { 
                                        Icon(Icons.Default.PictureAsPdf, null) 
                                    }
                                    if (isExporting) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                    }
                                }
                                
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
                                0 -> DesignInfoTab(uiState, viewModel, onLinkBorehole = { showBoreholeSelector = true })
                                1 -> DesignPointsTab(uiState, viewModel)
                                2 -> DesignAnalysisTab(uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesignInfoTab(uiState: MarshallDesignUiState, viewModel: MarshallDesignViewModel, onLinkBorehole: () -> Unit) {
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
    
    SectionCard(title = stringResource(R.string.traffic_level_label), icon = Icons.Default.DirectionsCar) {
        val categories = listOf("Heavy", "Medium", "Light")
        val labels = listOf(stringResource(R.string.traffic_heavy), stringResource(R.string.traffic_medium), stringResource(R.string.traffic_light))
        
        categories.forEachIndexed { i, cat ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                RadioButton(selected = uiState.trafficCategory == cat, onClick = { viewModel.onTrafficCategoryChange(cat) })
                Text(labels[i], style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    SectionCard(title = stringResource(R.string.design_targets), icon = Icons.Default.Tune) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.loadExample() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.Bolt, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.load_design_example))
                }
            }

            NeuralInput(value = uiState.mixingTemp, onValueChange = { viewModel.onTemperatureChange(mixing = it) }, label = stringResource(R.string.rep_label_mixing_temp) + " (°C)", modifier = Modifier.fillMaxWidth())
            NeuralInput(value = uiState.compactionTemp, onValueChange = { viewModel.onTemperatureChange(compaction = it) }, label = stringResource(R.string.rep_label_compaction_temp) + " (°C)", modifier = Modifier.fillMaxWidth())
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.rep_label_rap_usage), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = uiState.useRap, onCheckedChange = { viewModel.onRapUpdate(use = it) })
            }
        }
    }

    SectionCard(title = stringResource(R.string.design_progress_label), icon = Icons.Default.Timeline) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LinearProgressIndicator(progress = { uiState.designProgress }, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary)
            Text("${(uiState.designProgress * 100).toInt()}% Complete", style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun DesignPointsTab(uiState: MarshallDesignUiState, viewModel: MarshallDesignViewModel) {
    uiState.points.forEachIndexed { index, point ->
        var expanded by remember { mutableStateOf(false) }
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, if (point.avgResult.gmb > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                        Text("${point.acPercent}%", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.marshall_point_data), style = MaterialTheme.typography.labelSmall)
                        if (point.avgResult.gmb > 0) {
                            Text("Gmb: ${String.format("%.3f", point.avgResult.gmb)} | VTM: ${String.format("%.1f%%", point.avgResult.vtm)}", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text(stringResource(R.string.awaiting_specimen_data), style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                    }
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
                    }
                }
                
                if (expanded) {
                    Spacer(Modifier.height(16.dp))
                    point.specimens.forEachIndexed { specIdx, spec ->
                        Column(Modifier.padding(bottom = 12.dp)) {
                            Text(stringResource(R.string.specimen_data_title) + " ${specIdx + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeuralInput(value = spec.air, onValueChange = { 
                                    val newList = point.specimens.toMutableList(); newList[specIdx] = spec.copy(air = it)
                                    viewModel.onPointUpdate(index, point.copy(specimens = newList))
                                }, label = stringResource(R.string.weight_air_g), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                                NeuralInput(value = spec.ssd, onValueChange = { 
                                    val newList = point.specimens.toMutableList(); newList[specIdx] = spec.copy(ssd = it)
                                    viewModel.onPointUpdate(index, point.copy(specimens = newList))
                                }, label = stringResource(R.string.weight_ssd_g), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                                NeuralInput(value = spec.water, onValueChange = { 
                                    val newList = point.specimens.toMutableList(); newList[specIdx] = spec.copy(water = it)
                                    viewModel.onPointUpdate(index, point.copy(specimens = newList))
                                }, label = stringResource(R.string.weight_water_g), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesignAnalysisTab(uiState: MarshallDesignUiState) {
    val validPointsCount = uiState.points.count { it.avgResult.gmb > 0 }
    
    if (validPointsCount < 3) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.complete_3_points_msg), color = Color.Gray, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionCard(title = stringResource(R.string.label_oac), icon = Icons.Default.AutoAwesome) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (uiState.optimumAsphaltContent > 0) {
                    Text("${String.format(Locale.US, "%.2f", uiState.optimumAsphaltContent)}%", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.rep_label_recommended_oac) + " (4.0% VTM target)", style = MaterialTheme.typography.labelSmall, color = Color.Gray, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                } else {
                    Text(stringResource(R.string.oac_not_found), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color.Red)
                    Text(stringResource(R.string.oac_outside_range), style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
            }
        }

        // Marshall Performance Curves
        SectionCard(title = stringResource(R.string.rep_curves_title), icon = Icons.Default.StackedLineChart) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth().height(200.dp)) {
                    MarshallLineChart(stringResource(R.string.vtm_label), uiState, { it.avgResult.vtm }, Modifier.weight(1f))
                    MarshallLineChart(stringResource(R.string.stability_kn), uiState, { it.avgResult.correctedStability }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth().height(200.dp)) {
                    MarshallLineChart(stringResource(R.string.flow_mm), uiState, { it.avgResult.flow }, Modifier.weight(1f))
                    MarshallLineChart(stringResource(R.string.vma_label), uiState, { it.avgResult.vma }, Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth().height(200.dp)) {
                    MarshallLineChart(stringResource(R.string.density_gmb_label), uiState, { it.avgResult.gmb }, Modifier.weight(1f))
                    MarshallLineChart(stringResource(R.string.vfa_label), uiState, { it.avgResult.vfa }, Modifier.weight(1f))
                }
            }
        }

        // Specification Verification Card
        uiState.resultAtOac?.let { res ->
            SectionCard(title = stringResource(R.string.engineering_review), icon = Icons.Default.FactCheck) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val isHeavy = uiState.trafficCategory == "Heavy"
                    
                    SpecVerificationRow(stringResource(R.string.stability_kn), String.format("%.2f", res.correctedStability), res.correctedStability >= (if(isHeavy) 10.0 else 8.0))
                    SpecVerificationRow(stringResource(R.string.flow_mm), String.format("%.1f", res.flow), res.flow in 2.0..4.0)
                    SpecVerificationRow(stringResource(R.string.vtm_label), "4.0", true)
                    SpecVerificationRow(stringResource(R.string.vma_label), String.format("%.1f", res.vma), res.vma >= 14.0)
                    SpecVerificationRow(stringResource(R.string.vfa_label), String.format("%.1f", res.vfa), res.vfa in 65.0..75.0)
                }
            }
        }
        
        uiState.alerts.forEach { alert -> InfoPanel(text = alert) }
    }
}

@Composable
private fun SpecVerificationRow(label: String, value: String, isPassing: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Surface(
                color = if(isPassing) Color(0xFF4CAF50) else Color.Red,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    if(isPassing) stringResource(R.string.status_pass) else stringResource(R.string.status_fail), 
                    color = Color.White, 
                    fontSize = 10.sp, 
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun MarshallLineChart(title: String, uiState: MarshallDesignUiState, valueExtractor: (MarshallDesignPointUiModel) -> Double, modifier: Modifier = Modifier) {
    val labelOac = stringResource(R.string.label_oac)
    Column(modifier.padding(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        AndroidView(factory = { context ->
            LineChart(context).apply {
                description.isEnabled = false; legend.isEnabled = false; setDrawGridBackground(false)
                xAxis.apply { position = XAxis.XAxisPosition.BOTTOM; setDrawGridLines(false); granularity = 0.5f }
                axisLeft.apply { setDrawGridLines(true); setLabelCount(4, false) }
                axisRight.isEnabled = false
            }
        }, update = { chart ->
            val entries = uiState.points.filter { valueExtractor(it) > 0 }.map { 
                Entry(it.acPercent.toFloat(), valueExtractor(it).toFloat()) 
            }
            if (entries.isNotEmpty()) {
                val dataSet = LineDataSet(entries, title).apply {
                    color = android.graphics.Color.parseColor("#1976D2")
                    setCircleColor(android.graphics.Color.parseColor("#1976D2"))
                    lineWidth = 2.5f; circleRadius = 4f; mode = LineDataSet.Mode.CUBIC_BEZIER; setDrawValues(false)
                }
                chart.data = LineData(dataSet)
                chart.xAxis.apply {
                    removeAllLimitLines()
                    if (uiState.optimumAsphaltContent > 0) {
                        addLimitLine(LimitLine(uiState.optimumAsphaltContent.toFloat(), labelOac).apply {
                            lineColor = android.graphics.Color.RED; lineWidth = 1.2f; enableDashedLine(10f, 10f, 0f)
                            labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
                        })
                    }
                }
                chart.invalidate()
            }
        }, modifier = Modifier.fillMaxSize())
    }
}
