package com.example.soillab.asphalt.marshall

import android.app.Activity
import android.widget.Toast
import com.example.soillab.util.RewardedAdManager
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import com.example.soillab.R
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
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

    val tabs = listOf(
        Triple("General", Icons.Default.Info, 0),
        Triple("Design Points", Icons.Default.TableChart, 1),
        Triple("OAC Analysis", Icons.Default.Analytics, 2)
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
                    Text("Design Header", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                                Text("Marshall Mix Design", fontWeight = FontWeight.Bold)
                                Text("Standard ASTM D6927 / 5-Point", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                        },
                        actions = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Default.EditNote, null) }
                            IconButton(onClick = { 
                                RewardedAdManager.showAd(context as Activity) {
                                    viewModel.exportToPdf(context as Activity) { /* Handle result */ }
                                }
                            }) { Icon(Icons.Default.PictureAsPdf, null) }
                            IconButton(onClick = { viewModel.saveDesign() }) { Icon(Icons.Default.Save, null) }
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

    SectionCard(title = "Thermal Control", icon = Icons.Default.Thermostat) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NeuralInput(
                value = uiState.mixingTemp,
                onValueChange = { viewModel.onTemperatureChange(mixing = it) },
                label = "Mixing Temp (°C)",
                modifier = Modifier.weight(1f)
            )
            NeuralInput(
                value = uiState.compactionTemp,
                onValueChange = { viewModel.onTemperatureChange(compaction = it) },
                label = "Compaction Temp (°C)",
                modifier = Modifier.weight(1f)
            )
        }
    }

    SectionCard(title = "Sustainability & RAP", icon = Icons.Default.Recycling) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Use Reclaimed Asphalt (RAP)", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = uiState.useRap, onCheckedChange = { viewModel.onRapUpdate(use = it) })
            }
            
            if (uiState.useRap) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeuralInput(
                        value = uiState.rapPercent,
                        onValueChange = { viewModel.onRapUpdate(percent = it) },
                        label = "RAP % in Mix",
                        modifier = Modifier.weight(1f),
                        keyboardType = KeyboardType.Decimal
                    )
                    NeuralInput(
                        value = uiState.rapBinderContent,
                        onValueChange = { viewModel.onRapUpdate(binder = it) },
                        label = "RAP Pb (%)",
                        modifier = Modifier.weight(1f),
                        keyboardType = KeyboardType.Decimal
                    )
                }
                
                if (uiState.binderReplacementRatio > 0) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Eco, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Binder Replacement Ratio: ${String.format(Locale.US, "%.1f", uiState.binderReplacementRatio)}%",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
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
                        Text("Asphalt Content Point", style = MaterialTheme.typography.labelSmall)
                        if (point.avgResult.gmb > 0) {
                            Text("Gmb: ${String.format("%.3f", point.avgResult.gmb)} | VTM: ${String.format("%.1f%%", point.avgResult.vtm)}", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Text("Awaiting Data", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                        }
                    }
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null)
                    }
                }
                
                if (expanded) {
                    Spacer(Modifier.height(16.dp))
                    point.specimens.forEachIndexed { specIdx, spec ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                            NeuralInput(
                                value = spec.air, 
                                onValueChange = { 
                                    val newList = point.specimens.toMutableList()
                                    newList[specIdx] = spec.copy(air = it)
                                    viewModel.onPointUpdate(index, point.copy(specimens = newList))
                                }, 
                                label = "Air (g)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal
                            )
                            NeuralInput(
                                value = spec.ssd, 
                                onValueChange = { 
                                    val newList = point.specimens.toMutableList()
                                    newList[specIdx] = spec.copy(ssd = it)
                                    viewModel.onPointUpdate(index, point.copy(specimens = newList))
                                }, 
                                label = "SSD (g)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal
                            )
                            NeuralInput(
                                value = spec.water, 
                                onValueChange = { 
                                    val newList = point.specimens.toMutableList()
                                    newList[specIdx] = spec.copy(water = it)
                                    viewModel.onPointUpdate(index, point.copy(specimens = newList))
                                }, 
                                label = "Water (g)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DesignAnalysisTab(uiState: MarshallDesignUiState) {
    if (uiState.optimumAsphaltContent > 0) {
        SectionCard(title = stringResource(R.string.oac_suggested_title), icon = Icons.Default.AutoAwesome) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("${String.format(Locale.US, "%.2f", uiState.optimumAsphaltContent)}%", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                Text("Based on 4.0% Air Voids Target", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            }
        }
        
        uiState.alerts.forEach { alert ->
            InfoPanel(text = alert)
        }

        SectionCard(title = "Design Curves Analysis", icon = Icons.Default.ShowChart) {
            Text("Stability, Flow, and Density trends are calculated. OAC is verified against ${uiState.trafficCategory} traffic criteria.", style = MaterialTheme.typography.bodySmall)
        }
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.design_points_required), color = Color.Gray, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}
