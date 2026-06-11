package com.example.soillab.asphalt.sieving

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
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
fun AsphaltSieveScreen(
    viewModel: AsphaltSieveViewModel = hiltViewModel(),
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
                                                    viewModel.exportToPdf(act) { uri ->
                                                        uri?.let { FileOpener.openFile(context, it) }
                                                    }
                                                }
                                            }
                                        },
                                        enabled = !uiState.isExporting
                                    ) { Icon(Icons.Default.PictureAsPdf, null) }
                                    if (uiState.isExporting) {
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
                    AnimatedContent(targetState = uiState.selectedTab, label = "TabTransition") { targetTab ->
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            when (targetTab) {
                                0 -> GradationInfoTab(uiState, viewModel, onLinkBorehole = { showBoreholeSelector = true })
                                1 -> GradationDataTab(uiState, viewModel)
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
fun GradationInfoTab(uiState: AsphaltSieveUiState, viewModel: AsphaltSieveViewModel, onLinkBorehole: () -> Unit) {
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
            NeuralInput(value = uiState.initialDryWeight, onValueChange = { viewModel.onInitialWeightsUpdate(dry = it) }, label = stringResource(R.string.total_dry_aggregate_g), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.washingLoss, onValueChange = { viewModel.onInitialWeightsUpdate(wash = it) }, label = stringResource(R.string.washing_loss_g), keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun GradationDataTab(uiState: AsphaltSieveUiState, viewModel: AsphaltSieveViewModel) {
    SectionCard(title = stringResource(R.string.sieve_weights_table), icon = Icons.Default.TableRows) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            uiState.sieves.forEach { sieve ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(sieve.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    NeuralInput(
                        value = sieve.retainedWeight,
                        onValueChange = { viewModel.onSieveWeightUpdate(sieve.id, it) },
                        label = stringResource(R.string.sieve_retained_weight_g),
                        modifier = Modifier.weight(2f),
                        keyboardType = KeyboardType.Decimal
                    )
                    Text(stringResource(R.string.percent_value_format, sieve.percentPassing), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            }
        }
    }
}

@Composable
fun GradationResultsTab(uiState: AsphaltSieveUiState) {
    if (uiState.sieves.any { it.retainedWeight.isNotEmpty() }) {
        SectionCard(title = stringResource(R.string.gradation_vs_design), icon = Icons.Outlined.CheckCircle) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(8.dp)) {
                    Text(stringResource(R.string.sieve_header_name), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text("Actual %", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text("Target %", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.status_text, ""), Modifier.weight(0.8f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
                uiState.sieves.forEach { sieve ->
                    val isPassing = sieve.targetPassing?.let { 
                        sieve.percentPassing >= (sieve.minLimit ?: 0.0) && sieve.percentPassing <= (sieve.maxLimit ?: 100.0)
                    } ?: true
                    
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Text(sieve.name, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Text(String.format(Locale.US, "%.1f", sieve.percentPassing), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Text(sieve.targetPassing?.toString() ?: "-", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        Icon(
                            if (isPassing) Icons.Default.CheckCircle else Icons.Default.Error, 
                            null, 
                            tint = if (isPassing) Color(0xFF4CAF50) else Color.Red,
                            modifier = Modifier.size(16.dp).weight(0.8f)
                        )
                    }
                }
            }
        }
        
        SectionCard(title = stringResource(R.string.engineering_review), icon = Icons.Default.AutoAwesome) {
            Text(stringResource(R.string.enter_data_to_analyze), style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        EmptyResultsPlaceholder()
    }
}
