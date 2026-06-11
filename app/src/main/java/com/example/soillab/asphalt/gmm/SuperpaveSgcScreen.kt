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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.asphalt.common.ResultItemRow
import com.example.soillab.asphalt.common.EmptyResultsPlaceholder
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
        Triple("Machine Setup", Icons.Default.Settings, 0),
        Triple("Laboratory Data", Icons.Default.TableChart, 1),
        Triple("Densification", Icons.Default.Analytics, 2)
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
                            IconButton(onClick = { 
                                com.example.soillab.util.RewardedAdManager.showAd(context as android.app.Activity) {
                                    viewModel.exportToPdf(context as android.app.Activity) { /* Handle */ }
                                }
                            }) { Icon(Icons.Default.PictureAsPdf, null) }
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

@Composable
fun SgcSetupTab(uiState: SgcUiState, viewModel: SuperpaveSgcViewModel, onLinkBorehole: () -> Unit) {
    Card(onClick = onLinkBorehole, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Link, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Linked Borehole", style = MaterialTheme.typography.labelSmall)
                Text(uiState.testInfo.boreholeNo.ifEmpty { "Not Linked" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.primary)
        }
    }

    SectionCard(title = "Gyration Counts", icon = Icons.Default.Numbers) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(value = uiState.nIni, onValueChange = { viewModel.onParamsChange(ni = it) }, label = "N-ini", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
            NeuralInput(value = uiState.nDes, onValueChange = { viewModel.onParamsChange(nd = it) }, label = "N-des", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
            NeuralInput(value = uiState.nMax, onValueChange = { viewModel.onParamsChange(nm = it) }, label = "N-max", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Number)
        }
    }

    SectionCard(title = "Input Parameters", icon = Icons.Default.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = uiState.specimenMassG, onValueChange = { viewModel.onParamsChange(mass = it) }, label = "Specimen Mass (g)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.measuredGmb, onValueChange = { viewModel.onParamsChange(gmb = it) }, label = "Measured Gmb (@Nmax)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.gmm, onValueChange = { viewModel.onParamsChange(gmm = it) }, label = "Reference Gmm (Rice)", keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun SgcDataTab(uiState: SgcUiState, viewModel: SuperpaveSgcViewModel) {
    SectionCard(title = "Compaction Heights", icon = Icons.Default.Height) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = uiState.heightIni, onValueChange = { viewModel.onHeightsChange(hi = it) }, label = "Height at N-ini (mm)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.heightDes, onValueChange = { viewModel.onHeightsChange(hd = it) }, label = "Height at N-des (mm)", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.heightMax, onValueChange = { viewModel.onHeightsChange(hm = it) }, label = "Height at N-max (mm)", keyboardType = KeyboardType.Decimal)
        }
    }
    
    SectionCard(title = "Standard 600 kPa Pressure", icon = Icons.Default.Info) {
        Text("The AASHTO T 312 standard requires a constant vertical pressure of 600 ± 18 kPa and an internal angle of 1.16 ± 0.02°.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun SgcResultsTab(uiState: SgcUiState) {
    if (uiState.pctGmmDes > 0) {
        SectionCard(title = "Relative Density (%Gmm)", icon = Icons.Outlined.Analytics) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ResultItemRow("Density @ N-ini", String.format(Locale.US, "%.1f %%", uiState.pctGmmIni))
                ResultItemRow("Density @ N-des", String.format(Locale.US, "%.1f %%", uiState.pctGmmDes))
                ResultItemRow("Density @ N-max", String.format(Locale.US, "%.1f %%", uiState.pctGmmMax))
                
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("Design VTM (at N-des)", style = MaterialTheme.typography.labelSmall)
                    Text(String.format(Locale.US, "%.1f %%", 100.0 - uiState.pctGmmDes), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        
        SectionCard(title = "AI Volumetric Check", icon = Icons.Default.AutoAwesome) {
            Text(uiState.aiAnalysis, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        EmptyResultsPlaceholder()
    }
}
