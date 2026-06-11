package com.example.soillab.asphalt.extraction

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.util.FileOpener
import com.example.soillab.asphalt.common.EmptyResultsPlaceholder
import com.example.soillab.asphalt.common.ResultItemRow
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtractionScreen(
    viewModel: ExtractionViewModel = hiltViewModel(),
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
        com.example.soillab.util.RewardedAdManager.loadAd(context)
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
            showButton = uiState.bitumenContent > 0,
            aiViewModel = aiViewModel,
            onBotOpen = {
                aiViewModel.analyzeTest(
                    com.example.soillab.ui.ai.request.TestAnalysisRequest.AsphaltExtraction(
                        bitumenPercent = uiState.bitumenContent,
                        targetBitumen = uiState.selectedMixDesign?.targetAsphaltContent ?: 0.0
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
                                    Text(stringResource(R.string.extraction_title), fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.std_astm_d2172), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                                                    viewModel.exportToPdf(act) { uri ->
                                                        uri?.let { FileOpener.openFile(context, it) }
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !uiState.isExporting
                                    ) { 
                                        Icon(Icons.Default.PictureAsPdf, null) 
                                    }
                                    if (uiState.isExporting) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                    }
                                }
                                IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, null) }
                            }
                        )
                        
                        SecondaryTabRow(
                            selectedTabIndex = uiState.selectedTab,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary,
                            divider = {}
                        ) {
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
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                ) {
                    SoilMasterAdBanner(isPro = false, onUpgradeClick = {})

                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = uiState.selectedTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "TabTransition"
                        ) { targetTab ->
                            when (targetTab) {
                                0 -> ExtractionInfoTab(uiState, onLinkBorehole = { showBoreholeSelector = true }, viewModel)
                                1 -> ExtractionDataTab(uiState, viewModel)
                                2 -> ExtractionResultsTab(uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExtractionInfoTab(uiState: ExtractionUiState, onLinkBorehole: () -> Unit, viewModel: ExtractionViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            onClick = onLinkBorehole,
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
        ) {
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

        SectionCard(title = "Test Settings", icon = Icons.Default.Science) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Extraction Method", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                SegmentedControl(
                    label = "",
                    options = listOf("Centrifuge", "Ignition Oven"),
                    selectedIndex = if (uiState.extractionMethod == "Ignition Oven") 1 else 0,
                    onOptionSelected = { viewModel.onMethodChanged(if(it == 1) "Ignition Oven" else "Method A (Centrifuge)") }
                )
                
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                
                Text("Reporting Basis", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !uiState.useAggregateBasis, onClick = { viewModel.onBasisChanged(false) })
                    Text("Total Mix Basis (ASTM Default)", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = uiState.useAggregateBasis, onClick = { viewModel.onBasisChanged(true) })
                    Text("Aggregate Basis (Recipe)", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
fun SegmentedControl(label: String, options: List<String>, selectedIndex: Int, onOptionSelected: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label.isNotEmpty()) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.outline)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)) {
            options.forEachIndexed { index, title ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { onOptionSelected(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(title, color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun ExtractionDataTab(uiState: ExtractionUiState, viewModel: ExtractionViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionCard(title = stringResource(R.string.jmf_library_title), icon = Icons.Default.HistoryEdu) {
            var expanded by remember { mutableStateOf(false) }
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = uiState.selectedMixDesign?.name ?: stringResource(R.string.select_jmf_prompt),
                    onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } }
                )
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.spec_none)) }, onClick = { viewModel.onMixDesignSelected(null); expanded = false })
                    uiState.availableMixDesigns.forEach { mix ->
                        DropdownMenuItem(text = { Text(mix.name) }, onClick = { viewModel.onMixDesignSelected(mix); expanded = false })
                    }
                }
            }
        }

        SectionCard(title = stringResource(R.string.extraction_setup), icon = Icons.Outlined.Science) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        Text(stringResource(R.string.load_example), style = MaterialTheme.typography.labelSmall)
                    }
                    IconButton(
                        onClick = { viewModel.loadExample() },
                        modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
                    ) {
                        Icon(Icons.Default.Bolt, stringResource(R.string.load_example_btn), tint = MaterialTheme.colorScheme.primary)
                    }
                }

                if (uiState.extractionMethod == "Ignition Oven") {
                    NeuralInput(value = uiState.initialWeight, onValueChange = { viewModel.onWeightUpdate(w1 = it) }, label = "Total Initial Weight (g)", keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = uiState.dryAggregateWeight, onValueChange = { viewModel.onWeightUpdate(w3 = it) }, label = "Total Final Weight (After Burning) (g)", keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = uiState.calibrationFactor, onValueChange = { viewModel.onWeightUpdate(calib = it) }, label = "Oven Calibration Factor (%)", keyboardType = KeyboardType.Decimal)
                } else {
                    NeuralInput(value = uiState.initialWeight, onValueChange = { viewModel.onWeightUpdate(w1 = it) }, label = "Initial Sample Weight (W1) (g)", keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = uiState.dryAggregateWeight, onValueChange = { viewModel.onWeightUpdate(w3 = it) }, label = "Dry Aggregate Weight (W2) (g)", keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = uiState.filterWeight, onValueChange = { viewModel.onWeightUpdate(filter = it) }, label = "Filler in Filter/Ash (W3) (g)", keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = uiState.waterWeight, onValueChange = { viewModel.onWeightUpdate(w2 = it) }, label = "Water Weight (optional) (g)", keyboardType = KeyboardType.Decimal)
                }
            }
        }
    }
}

@Composable
fun ExtractionResultsTab(uiState: ExtractionUiState) {
    if (uiState.bitumenContent > 0) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            val basisText = if (uiState.useAggregateBasis) "% of Aggregate" else "% of Total Mix"
            val altBasisText = if (uiState.useAggregateBasis) "% of Total Mix" else "% of Aggregate"
            
            SectionCard(title = stringResource(R.string.results_analysis_title), icon = Icons.Outlined.Analytics) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.bitumen_content_total), style = MaterialTheme.typography.labelSmall)
                        Text(String.format(Locale.US, "%.2f %%", uiState.bitumenContent), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = if(uiState.isPassing) MaterialTheme.colorScheme.primary else Color.Red)
                        if (uiState.complianceMsg.isNotEmpty()) {
                            Text(uiState.complianceMsg, style = MaterialTheme.typography.labelMedium, color = if(uiState.isPassing) Color(0xFF4CAF50) else Color.Red)
                        }
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    ResultItemRow(stringResource(R.string.bitumen_content_agg), String.format(Locale.US, "%.2f %%", uiState.bitumenContentAltBasis))
                }
            }
            
            SectionCard(title = stringResource(R.string.ai_engineering_insights), icon = Icons.Default.AutoAwesome) {
                Text(uiState.aiAnalysis, style = MaterialTheme.typography.bodyMedium)
            }
        }
    } else {
        EmptyResultsPlaceholder()
    }
}
