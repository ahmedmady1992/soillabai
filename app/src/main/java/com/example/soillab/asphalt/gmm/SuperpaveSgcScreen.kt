package com.example.soillab.asphalt.gmm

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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperpaveSgcScreen(
    viewModel: SuperpaveSgcViewModel = hiltViewModel(),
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
                    Text("Report Header", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
            showButton = uiState.pctGmmDes > 0,
            aiViewModel = aiViewModel,
            onBotOpen = {
                aiViewModel.analyzeTest(
                    com.example.soillab.ui.ai.request.TestAnalysisRequest.AsphaltSGC(
                        airVoids = 100.0 - uiState.pctGmmDes,
                        nDesign = uiState.nDes.toIntOrNull() ?: 75,
                        gmm = uiState.gmm.toDoubleOrNull() ?: 2.450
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
                                    Text("Superpave Compaction", fontWeight = FontWeight.Bold)
                                    Text("AASHTO T 312 (SGC)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.EditNote, null) }
                                IconButton(
                                    onClick = { 
                                        val activity = context as? android.app.Activity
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
                                0 -> SgcSetupTab(uiState, viewModel, onLinkBorehole = { showBoreholeSelector = true })
                                1 -> SgcDataTab(uiState, viewModel)
                                2 -> SgcResultsTab(uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SgcSetupTab(uiState: SgcUiState, viewModel: SuperpaveSgcViewModel, onLinkBorehole: () -> Unit) {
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

    SectionCard(title = "Compaction Parameters (N)", icon = Icons.Default.Settings) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = uiState.nIni, onValueChange = { viewModel.onParamsChange(ni = it) }, label = "N-Initial", keyboardType = KeyboardType.Number)
            NeuralInput(value = uiState.nDes, onValueChange = { viewModel.onParamsChange(nd = it) }, label = "N-Design", keyboardType = KeyboardType.Number)
            NeuralInput(value = uiState.nMax, onValueChange = { viewModel.onParamsChange(nm = it) }, label = "N-Maximum", keyboardType = KeyboardType.Number)
        }
    }
}

@Composable
fun SgcDataTab(uiState: SgcUiState, viewModel: SuperpaveSgcViewModel) {
    SectionCard(title = "Specimen Measurements", icon = Icons.Default.MonitorWeight) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = uiState.specimenMassG, onValueChange = { viewModel.onParamsChange(mass = it) }, label = "Specimen Mass (g)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.measuredGmb, onValueChange = { viewModel.onParamsChange(gmb = it) }, label = "Measured Gmb", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.gmm, onValueChange = { viewModel.onParamsChange(gmm = it) }, label = "Theoretical Gmm", keyboardType = KeyboardType.Decimal)
        }
    }

    SectionCard(title = "Gyratory Heights (mm)", icon = Icons.Default.Straighten) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = uiState.heightIni, onValueChange = { viewModel.onHeightsChange(hi = it) }, label = "Height @ N-Initial", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.heightDes, onValueChange = { viewModel.onHeightsChange(hd = it) }, label = "Height @ N-Design", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.heightMax, onValueChange = { viewModel.onHeightsChange(hm = it) }, label = "Height @ N-Maximum", keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun SgcResultsTab(uiState: SgcUiState) {
    if (uiState.pctGmmDes > 0) {
        SectionCard(title = "Densification Summary", icon = Icons.Default.StackedLineChart) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ResultItemRow("% Gmm @ N-Initial", String.format(Locale.US, "%.1f %%", uiState.pctGmmIni))
                ResultItemRow("% Gmm @ N-Design", String.format(Locale.US, "%.1f %%", uiState.pctGmmDes))
                ResultItemRow("% Gmm @ N-Maximum", String.format(Locale.US, "%.1f %%", uiState.pctGmmMax))
                HorizontalDivider()
                val airVoids = 100.0 - uiState.pctGmmDes
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Air Voids (Va)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.US, "%.1f %%", airVoids), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black, color = if(airVoids in 3.0..5.0) Color(0xFF4CAF50) else Color.Red)
                }
            }
        }
    } else {
        EmptyResultsPlaceholder()
    }
}
