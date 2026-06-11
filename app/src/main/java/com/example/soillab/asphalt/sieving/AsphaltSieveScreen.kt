package com.example.soillab.asphalt.sieving

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.soillab.asphalt.common.EmptyResultsPlaceholder
import com.example.soillab.asphalt.common.ResultItemRow
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsphaltSieveScreen(
    viewModel: AsphaltSieveViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    aiViewModel: SpecAdvisorViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToAddSpec: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showBoreholeSelector by remember { mutableStateOf(false) }
    var showAddSieveDialog by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val tabs = listOf(
        Triple(stringResource(R.string.info_tab), Icons.Default.Info, 0),
        Triple(stringResource(R.string.data_tab), Icons.Default.TableChart, 1),
        Triple(stringResource(R.string.results_tab), Icons.Default.Analytics, 2)
    )

    LaunchedEffect(Unit) {
        com.example.soillab.util.RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    var isExporting by remember { mutableStateOf(false) }

    if (showAddSieveDialog) {
        com.example.soillab.sieveanalysis.AddSieveDialog(
            onDismiss = { showAddSieveDialog = false },
            onSieveAdded = { name, size ->
                viewModel.addSieve(name, size)
                showAddSieveDialog = false
            }
        )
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
            showButton = uiState.sieves.any { it.retainedWeight.isNotEmpty() },
            aiViewModel = aiViewModel,
            onBotOpen = {
                aiViewModel.analyzeTest(
                    com.example.soillab.ui.ai.request.TestAnalysisRequest.ExtractedSieve(
                        bitumenContent = uiState.selectedExtraction?.bitumenContentCalculated ?: 0.0,
                        passingSieves = uiState.sieves.map { "${it.name}: ${it.percentPassing}%" }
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
                                    Text(stringResource(R.string.ext_gradation_title), fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.std_astm_c136), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                                            val activity = context as? Activity
                                            activity?.let { act ->
                                                com.example.soillab.util.RewardedAdManager.showAd(act) {
                                                    isExporting = true
                                                    viewModel.exportToPdf(act) { uri ->
                                                        isExporting = false
                                                        uri?.let { FileOpener.openFile(context, it) }
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !isExporting
                                    ) { Icon(Icons.Default.PictureAsPdf, null) }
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
                    SoilMasterAdBanner(isPro = false, onUpgradeClick = {})
                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedContent(targetState = uiState.selectedTab, label = "TabTransition") { targetTab ->
                            when (targetTab) {
                                0 -> GradationInfoTab(uiState, viewModel, onLinkBorehole = { showBoreholeSelector = true }, onNavigateToAddSpec)
                                1 -> GradationDataTab(uiState, viewModel, onAddSieve = { showAddSieveDialog = true })
                                2 -> GradationResultsTab(uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GradationInfoTab(
    uiState: AsphaltSieveUiState, 
    viewModel: AsphaltSieveViewModel, 
    onLinkBorehole: () -> Unit,
    onAddCustomSpec: () -> Unit
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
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

        SectionCard(title = stringResource(R.string.spec_select), icon = Icons.Default.Assignment) {
            var expanded by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = uiState.selectedSpec?.name ?: stringResource(R.string.select_specification_default),
                        onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } }
                    )
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.spec_none)) }, onClick = { viewModel.onSpecSelected(null); expanded = false })
                        uiState.availableSpecs.forEach { spec ->
                            DropdownMenuItem(text = { Text(spec.name) }, onClick = { viewModel.onSpecSelected(spec); expanded = false })
                        }
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text(stringResource(R.string.spec_custom)) }, onClick = { onAddCustomSpec(); expanded = false }, leadingIcon = { Icon(Icons.Default.Add, null) })
                    }
                }
            }
        }

        SectionCard(title = stringResource(R.string.data_linkage), icon = Icons.Default.Source) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                var expandedExt by remember { mutableStateOf(false) }
                Box(Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = uiState.selectedExtraction?.testInfo?.sampleNo ?: stringResource(R.string.extraction_source),
                        onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(stringResource(R.string.extraction_source)) },
                        trailingIcon = { IconButton(onClick = { expandedExt = true }) { Icon(Icons.Default.ArrowDropDown, null) } }
                    )
                    DropdownMenu(expanded = expandedExt, onDismissRequest = { expandedExt = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.spec_none)) }, onClick = { viewModel.onExtractionSelected(null); expandedExt = false })
                        uiState.availableExtractions.forEach { ext ->
                            DropdownMenuItem(text = { Text(ext.testInfo.sampleNo) }, onClick = { viewModel.onExtractionSelected(ext); expandedExt = false })
                        }
                    }
                }

                var expandedJmf by remember { mutableStateOf(false) }
                Box(Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = uiState.selectedMixDesign?.name ?: stringResource(R.string.design_envelope),
                        onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        label = { Text(stringResource(R.string.design_envelope)) },
                        trailingIcon = { IconButton(onClick = { expandedJmf = true }) { Icon(Icons.Default.ArrowDropDown, null) } }
                    )
                    DropdownMenu(expanded = expandedJmf, onDismissRequest = { expandedJmf = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.spec_none)) }, onClick = { viewModel.onMixDesignSelected(null); expandedJmf = false })
                        uiState.availableMixDesigns.forEach { mix ->
                            DropdownMenuItem(text = { Text(mix.name) }, onClick = { viewModel.onMixDesignSelected(mix); expandedJmf = false })
                        }
                    }
                }
            }
        }

        SectionCard(title = stringResource(R.string.aggregate_weights), icon = Icons.Default.Scale) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val isLinked = uiState.selectedExtraction != null
                NeuralInput(
                    value = uiState.initialDryWeight, 
                    onValueChange = { viewModel.onInitialWeightsUpdate(dry = it) }, 
                    label = stringResource(R.string.total_dry_aggregate_g), 
                    isEnabled = !isLinked, 
                    keyboardType = KeyboardType.Decimal
                )
                if (isLinked) {
                    Text(
                        "Weight locked: Sourced from linked extraction report.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                NeuralInput(value = uiState.washingLoss, onValueChange = { viewModel.onInitialWeightsUpdate(wash = it) }, label = stringResource(R.string.washing_loss_g), keyboardType = KeyboardType.Decimal)
            }
        }
    }
}

@Composable
fun GradationDataTab(uiState: AsphaltSieveUiState, viewModel: AsphaltSieveViewModel, onAddSieve: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.sieve_data_header), 
                style = MaterialTheme.typography.titleMedium, 
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        items(uiState.sieves) { sieve ->
            SieveInputRow(
                sieve = sieve,
                onWeightChange = { viewModel.onSieveWeightUpdate(sieve.id, it) },
                onDelete = { viewModel.removeSieve(sieve.id) }
            )
        }

        item {
            Button(
                onClick = onAddSieve,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.add_new_sieve))
            }
        }
    }
}

@Composable
fun SieveInputRow(sieve: AsphaltSieveUiModel, onWeightChange: (String) -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = sieve.name, 
                    fontWeight = FontWeight.ExtraBold, 
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.sieve_size_mm, sieve.sizeMm), 
                    style = MaterialTheme.typography.labelSmall, 
                    color = MaterialTheme.colorScheme.outline
                )
            }

            NeuralInput(
                value = sieve.retainedWeight,
                onValueChange = onWeightChange,
                modifier = Modifier.width(120.dp),
                label = stringResource(R.string.weighing_method_individual)
            )

            Spacer(Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(stringResource(R.string.pass_pct_col), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                Text(
                    text = String.format(Locale.US, "%.1f%%", sieve.percentPassing),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
fun GradationResultsTab(uiState: AsphaltSieveUiState) {
    if (uiState.sieves.any { it.retainedWeight.isNotEmpty() }) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SectionCard(title = "Gradation Analysis (0.45 Power Curve)", icon = Icons.Default.StackedLineChart) {
                Box(Modifier.fillMaxWidth().height(320.dp).padding(8.dp)) {
                    AndroidView(factory = { context ->
                        LineChart(context).apply {
                            description.isEnabled = false; legend.isEnabled = true; setDrawGridBackground(false)
                            xAxis.apply {
                                position = XAxis.XAxisPosition.BOTTOM; setDrawGridLines(true)
                                valueFormatter = object : ValueFormatter() {
                                    override fun getFormattedValue(value: Float): String {
                                        return uiState.sieves.find { abs(it.sizeMm.pow(0.45) - value) < 0.01 }?.name ?: ""
                                    }
                                }
                            }
                            axisLeft.apply { setDrawGridLines(true); axisMinimum = 0f; axisMaximum = 100f }
                            axisRight.isEnabled = false
                        }
                    }, update = { chart ->
                        val sorted = uiState.sieves.sortedBy { it.sizeMm }
                        val entries = sorted.map { Entry(it.sizeMm.pow(0.45).toFloat(), it.percentPassing.toFloat()) }
                        
                        val nmas = sorted.lastOrNull { it.percentPassing < 100 }?.sizeMm ?: sorted.lastOrNull()?.sizeMm ?: 19.0
                        val mdlEntries = listOf(Entry(0f, 0f), Entry(nmas.pow(0.45).toFloat(), 100f))
                        
                        val dataSets = mutableListOf<ILineDataSet>()
                        
                        // 1. Max Density Line
                        dataSets.add(LineDataSet(mdlEntries, "Max Density Line").apply {
                            color = android.graphics.Color.GRAY; enableDashedLine(10f, 10f, 0f)
                            setDrawCircles(false); setDrawValues(false); lineWidth = 1.0f
                        })

                        // 2. Spec Envelope
                        val spec = uiState.selectedSpec
                        if (spec != null && spec.limits.isNotEmpty()) {
                            val upperLimits = spec.limits.map { Entry(it.sizeMm.pow(0.45).toFloat(), it.maxPassing.toFloat()) }.sortedBy { it.x }
                            val lowerLimits = spec.limits.map { Entry(it.sizeMm.pow(0.45).toFloat(), it.minPassing.toFloat()) }.sortedBy { it.x }
                            
                            dataSets.add(LineDataSet(upperLimits, "Spec Limits").apply {
                                color = android.graphics.Color.parseColor("#4CAF50")
                                lineWidth = 1.2f; setDrawCircles(false); setDrawValues(false)
                            })
                            dataSets.add(LineDataSet(lowerLimits, "Spec Limits").apply {
                                color = android.graphics.Color.parseColor("#4CAF50")
                                lineWidth = 1.2f; setDrawCircles(false); setDrawValues(false)
                            })
                        }

                        // 3. Actual Gradation
                        dataSets.add(LineDataSet(entries, "Actual Gradation").apply {
                            color = android.graphics.Color.parseColor("#1976D2")
                            setCircleColor(android.graphics.Color.parseColor("#1976D2"))
                            lineWidth = 3.0f; circleRadius = 4f; mode = LineDataSet.Mode.LINEAR
                        })
                        
                        chart.data = LineData(dataSets); chart.invalidate()
                    }, modifier = Modifier.fillMaxSize())
                }
            }

            SectionCard(title = stringResource(R.string.gradation_vs_design), icon = Icons.Outlined.CheckCircle) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(8.dp)) {
                        Text(stringResource(R.string.sieve_header_name), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("Actual %", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("Spec Range", Modifier.weight(1.5f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        Text("Status", Modifier.weight(0.5f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                    uiState.sieves.forEach { sieve ->
                        val limit = uiState.selectedSpec?.limits?.find { abs(it.sizeMm - sieve.sizeMm) < 0.01 }
                        val isPassing = limit?.let { 
                            sieve.percentPassing >= it.minPassing && sieve.percentPassing <= it.maxPassing 
                        } ?: true
                        
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(sieve.name, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            Text(String.format(Locale.US, "%.1f", sieve.percentPassing), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            Text(limit?.let { "${it.minPassing}-${it.maxPassing}%" } ?: "-", Modifier.weight(1.5f), style = MaterialTheme.typography.bodySmall)
                            Icon(
                                if (isPassing) Icons.Default.CheckCircle else Icons.Default.Error, 
                                null, 
                                tint = if (isPassing) Color(0xFF4CAF50) else Color.Red,
                                modifier = Modifier.size(16.dp).weight(0.5f)
                            )
                        }
                    }
                }
            }
        }
    } else {
        EmptyResultsPlaceholder()
    }
}
