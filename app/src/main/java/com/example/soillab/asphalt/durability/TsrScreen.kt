package com.example.soillab.asphalt.durability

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
fun TsrScreen(
    viewModel: TsrViewModel = hiltViewModel(),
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
            showButton = uiState.tsrResult > 0,
            aiViewModel = aiViewModel,
            onBotOpen = {
                aiViewModel.analyzeTest(
                    com.example.soillab.ui.ai.request.TestAnalysisRequest.AsphaltTSR(
                        tsrPercent = uiState.tsrResult,
                        dryStrength = uiState.avgItsDry,
                        wetStrength = uiState.avgItsWet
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
                                    Text(stringResource(R.string.tsr_title), fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.std_astm_d4867), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                    SoilMasterAdBanner(isPro = false, onUpgradeClick = {})
                    AnimatedContent(targetState = uiState.selectedTab, label = "TabTransition") { targetTab ->
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            when (targetTab) {
                                0 -> TsrInfoTab(uiState, viewModel, onLinkBorehole = { showBoreholeSelector = true })
                                1 -> TsrDataTab(uiState, viewModel)
                                2 -> TsrResultsTab(uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TsrInfoTab(uiState: TsrUiState, viewModel: TsrViewModel, onLinkBorehole: () -> Unit) {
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

    SectionCard(title = "Data Linkage", icon = Icons.Default.Source) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            var expandedJmf by remember { mutableStateOf(false) }
            Box(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = uiState.selectedMixDesign?.name ?: "Select Mix Design",
                    onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    label = { Text("Asphalt Mix Design") },
                    trailingIcon = { IconButton(onClick = { expandedJmf = true }) { Icon(Icons.Default.ArrowDropDown, null) } }
                )
                DropdownMenu(expanded = expandedJmf, onDismissRequest = { expandedJmf = false }) {
                    DropdownMenuItem(text = { Text("None") }, onClick = { viewModel.onMixDesignSelected(null); expandedJmf = false })
                    uiState.availableMixDesigns.forEach { mix ->
                        DropdownMenuItem(text = { Text(mix.name) }, onClick = { viewModel.onMixDesignSelected(mix); expandedJmf = false })
                    }
                }
            }
        }
    }
}

@Composable
fun TsrDataTab(uiState: TsrUiState, viewModel: TsrViewModel) {
    SectionCard(title = stringResource(R.string.tsr_dry_specimens), icon = Icons.Default.WbSunny) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            uiState.drySpecimens.forEachIndexed { index, s ->
                SpecimenTsrCard(index, s, onUpdate = { viewModel.onSpecimenUpdate(index, it, false) }, isWet = false)
            }
        }
    }
    SectionCard(title = stringResource(R.string.tsr_wet_specimens), icon = Icons.Default.Opacity) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            uiState.wetSpecimens.forEachIndexed { index, s ->
                SpecimenTsrCard(index, s, onUpdate = { viewModel.onSpecimenUpdate(index, it, true) }, isWet = true)
            }
        }
    }
}

@Composable
fun SpecimenTsrCard(index: Int, specimen: TsrSpecimenUiModel, onUpdate: (TsrSpecimenUiModel) -> Unit, isWet: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${if(isWet) "Wet" else "Dry"} Specimen #${index + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = specimen.diameter, onValueChange = { onUpdate(specimen.copy(diameter = it)) }, label = "Diam (mm)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = specimen.thickness, onValueChange = { onUpdate(specimen.copy(thickness = it)) }, label = "Thickness", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = specimen.load, onValueChange = { onUpdate(specimen.copy(load = it)) }, label = "Load (kN)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

@Composable
fun TsrResultsTab(uiState: TsrUiState) {
    if (uiState.tsrResult > 0) {
        SectionCard(title = "Durability Results", icon = Icons.Default.Shield) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ResultItemRow("Avg. Dry Strength", String.format(Locale.US, "%.1f kPa", uiState.avgItsDry))
                ResultItemRow("Avg. Wet Strength", String.format(Locale.US, "%.1f kPa", uiState.avgItsWet))
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("TSR Ratio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.tsr_result_label, uiState.tsrResult), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = if(uiState.tsrResult >= 80) Color(0xFF4CAF50) else Color.Red)
                }
            }
        }
    } else {
        EmptyResultsPlaceholder()
    }
}
