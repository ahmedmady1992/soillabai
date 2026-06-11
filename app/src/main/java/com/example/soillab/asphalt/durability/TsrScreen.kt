package com.example.soillab.asphalt.durability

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
import com.example.soillab.asphalt.common.ResultItemRow
import com.example.soillab.asphalt.common.EmptyResultsPlaceholder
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

    SectionCard(title = stringResource(R.string.tsr_setup), icon = Icons.Default.SettingsInputComponent) {
        var expanded by remember { mutableStateOf(false) }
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
    
    InfoPanel(text = stringResource(R.string.tsr_pass_fail_info))
}

@Composable
fun TsrDataTab(uiState: TsrUiState, viewModel: TsrViewModel) {
    Text(stringResource(R.string.tsr_dry_subset), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    uiState.drySpecimens.forEachIndexed { index, s ->
        SpecimenTsrCard(index, s, onUpdate = { viewModel.onSpecimenUpdate(index, it, false) }, isWet = false)
    }
    
    Spacer(Modifier.height(8.dp))
    Text(stringResource(R.string.tsr_wet_subset), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
    uiState.wetSpecimens.forEachIndexed { index, s ->
        SpecimenTsrCard(index, s, onUpdate = { viewModel.onSpecimenUpdate(index, it, true) }, isWet = true)
    }
}

@Composable
fun SpecimenTsrCard(index: Int, specimen: TsrSpecimenUiModel, onUpdate: (TsrSpecimenUiModel) -> Unit, isWet: Boolean) {
    SectionCard(title = "Specimen #${index + 1}", icon = if (isWet) Icons.Default.WaterDrop else Icons.Default.WbSunny) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (isWet) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeuralInput(value = specimen.air, onValueChange = { onUpdate(specimen.copy(air = it)) }, label = stringResource(R.string.weight_air), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = specimen.ssd, onValueChange = { onUpdate(specimen.copy(ssd = it)) }, label = stringResource(R.string.weight_ssd), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                    NeuralInput(value = specimen.water, onValueChange = { onUpdate(specimen.copy(water = it)) }, label = stringResource(R.string.weight_water), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = specimen.thickness, onValueChange = { onUpdate(specimen.copy(thickness = it)) }, label = stringResource(R.string.thickness_mm), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = specimen.load, onValueChange = { onUpdate(specimen.copy(load = it)) }, label = "Peak P (kN)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            
            if (isWet) {
                Column {
                    Text("Visual Stripping: ${specimen.visualStripping}%", style = MaterialTheme.typography.labelSmall)
                    Slider(
                        value = specimen.visualStripping.toFloatOrNull() ?: 0f,
                        onValueChange = { onUpdate(specimen.copy(visualStripping = it.toInt().toString())) },
                        valueRange = 0f..100f,
                        steps = 20,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (specimen.its > 0) {
                Text("ITS: ${String.format(Locale.US, "%.1f kPa", specimen.its)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun TsrResultsTab(uiState: TsrUiState) {
    if (uiState.tsrResult > 0) {
        SectionCard(title = stringResource(R.string.analysis_results), icon = Icons.Outlined.Analytics) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultItemRow(stringResource(R.string.its_dry_avg), String.format(Locale.US, "%.1f kPa", uiState.avgItsDry))
                ResultItemRow(stringResource(R.string.its_wet_avg), String.format(Locale.US, "%.1f kPa", uiState.avgItsWet))
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.tsr_result_label), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${String.format(Locale.US, "%.1f", uiState.tsrResult)}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = if (uiState.tsrResult < 80.0) Color.Red else MaterialTheme.colorScheme.primary)
                }
            }
        }
        
        SectionCard(title = stringResource(R.string.ai_engineering_insights), icon = Icons.Default.AutoAwesome) {
            Text(uiState.aiAnalysis, style = MaterialTheme.typography.bodyMedium)
        }

        InfoPanel(text = stringResource(R.string.info_its_math))
    } else {
        EmptyResultsPlaceholder()
    }
}
