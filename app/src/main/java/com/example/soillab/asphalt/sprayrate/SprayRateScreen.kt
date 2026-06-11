package com.example.soillab.asphalt.sprayrate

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
import com.example.soillab.asphalt.common.ResultItemRow
import com.example.soillab.asphalt.common.EmptyResultsPlaceholder
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SprayRateScreen(
    viewModel: SprayRateViewModel = hiltViewModel(),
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
            showButton = uiState.avgRate > 0,
            aiViewModel = aiViewModel,
            onBotOpen = {
                aiViewModel.analyzeTest(
                    com.example.soillab.ui.ai.request.TestAnalysisRequest.AsphaltSprayRate(
                        actualRate = uiState.avgRate,
                        targetRate = uiState.targetRate.toDoubleOrNull() ?: 0.0,
                        deviation = uiState.variance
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
                                    Text(stringResource(R.string.spray_rate_title), fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.std_astm_d2995), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                                0 -> SprayInfoTab(uiState, viewModel, onLinkBorehole = { showBoreholeSelector = true })
                                1 -> SprayDataTab(uiState, viewModel)
                                2 -> SprayResultsTab(uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SprayInfoTab(uiState: SprayRateUiState, viewModel: SprayRateViewModel, onLinkBorehole: () -> Unit) {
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

    SectionCard(title = stringResource(R.string.material_params), icon = Icons.Default.Layers) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = uiState.binderType, onValueChange = { viewModel.onGeneralInfoUpdate(type = it) }, label = stringResource(R.string.binder_type_hint))
            NeuralInput(value = uiState.binderContentPercent, onValueChange = { viewModel.onGeneralInfoUpdate(content = it) }, label = stringResource(R.string.residual_binder_pct), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.targetRate, onValueChange = { viewModel.onGeneralInfoUpdate(target = it) }, label = stringResource(R.string.target_rate_kg_m2), keyboardType = KeyboardType.Decimal)
        }
    }

    SectionCard(title = stringResource(R.string.tray_dimensions), icon = Icons.Default.SquareFoot) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = uiState.trayLengthCm, onValueChange = { viewModel.onGeneralInfoUpdate(len = it) }, label = stringResource(R.string.tray_length_cm), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.trayWidthCm, onValueChange = { viewModel.onGeneralInfoUpdate(wid = it) }, label = stringResource(R.string.tray_width_cm), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun SprayDataTab(uiState: SprayRateUiState, viewModel: SprayRateViewModel) {
    SectionCard(title = stringResource(R.string.tray_weights), icon = Icons.Default.HistoryEdu) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.load_example), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
            IconButton(onClick = { viewModel.loadExample() }, modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))) {
                Icon(Icons.Default.Bolt, stringResource(R.string.load_example_btn), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }

    uiState.trays.forEachIndexed { index, tray ->
        TrayEntryCard(index, tray, onUpdate = { viewModel.onTrayUpdate(tray.id, it) }, onRemove = { viewModel.removeTray(tray.id) })
    }

    Button(onClick = { viewModel.addTray() }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Icon(Icons.Default.Add, null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.add_tray_btn))
    }
}

@Composable
fun TrayEntryCard(index: Int, tray: TrayUiModel, onUpdate: (TrayUiModel) -> Unit, onRemove: () -> Unit) {
    SectionCard(title = stringResource(R.string.tray_entry_title, index + 1, tray.position), icon = Icons.Outlined.Inventory2, action = {
        if (index > 0) IconButton(onClick = onRemove) { Icon(Icons.Default.DeleteOutline, null, tint = Color.Red) }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = tray.weightEmpty, onValueChange = { onUpdate(tray.copy(weightEmpty = it)) }, label = stringResource(R.string.weight_empty_g), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = tray.weightFull, onValueChange = { onUpdate(tray.copy(weightFull = it)) }, label = stringResource(R.string.weight_full_g), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            if (tray.rate > 0) {
                Text("${stringResource(R.string.result_prefix, String.format(Locale.US, "%.3f", tray.rate))} kg/m²", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun SprayResultsTab(uiState: SprayRateUiState) {
    if (uiState.avgRate > 0) {
        SectionCard(title = stringResource(R.string.analysis_results), icon = Icons.Outlined.Analytics) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ResultItemRow(stringResource(R.string.avg_spray_rate), String.format(Locale.US, "%.3f kg/m²", uiState.avgRate))
                ResultItemRow(stringResource(R.string.residual_binder_rate), String.format(Locale.US, "%.3f kg/m²", uiState.avgResidualRate))
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.variance_from_target), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.US, "%.1f %%", uiState.variance), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = if (kotlin.math.abs(uiState.variance) > 10.0) Color.Red else MaterialTheme.colorScheme.primary)
                }
            }
        }
        SectionCard(title = stringResource(R.string.ai_field_audit), icon = Icons.Default.AutoAwesome) {
            Text(uiState.aiAnalysis, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        EmptyResultsPlaceholder()
    }
}
