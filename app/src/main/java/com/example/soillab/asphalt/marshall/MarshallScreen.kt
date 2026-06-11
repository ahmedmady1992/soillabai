package com.example.soillab.asphalt.marshall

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.util.FileOpener
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarshallScreen(
    viewModel: MarshallViewModel = hiltViewModel(),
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
            showButton = uiState.result.gmb > 0,
            aiViewModel = aiViewModel,
            onBotOpen = {
                aiViewModel.analyzeTest(
                    com.example.soillab.ui.ai.request.TestAnalysisRequest.AsphaltMarshall(
                        stability = uiState.result.correctedStability,
                        flow = uiState.result.flow,
                        vtm = uiState.result.vtm,
                        mixType = uiState.selectedMixDesign?.name ?: "Marshall Mix"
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
                                    Text(stringResource(R.string.marshall_title), fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.std_astm_d6927), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                    SoilMasterAdBanner(isPro = false, onUpgradeClick = { })

                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "TabTransition"
                    ) { targetTab ->
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            when (targetTab) {
                                0 -> MarshallInfoTab(uiState, onLinkBorehole = { showBoreholeSelector = true }, viewModel)
                                1 -> MarshallDataTab(uiState, viewModel)
                                2 -> MarshallResultsTab(uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MarshallInfoTab(uiState: MarshallUiState, onLinkBorehole: () -> Unit, viewModel: MarshallViewModel) {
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

    SectionCard(title = stringResource(R.string.mix_parameters), icon = Icons.Default.HistoryEdu) {
        NeuralInput(
            value = uiState.asphaltContent,
            onValueChange = viewModel::onAsphaltContentChange,
            label = stringResource(R.string.asphalt_content_label),
            keyboardType = KeyboardType.Decimal
        )
    }
}

@Composable
fun MarshallDataTab(uiState: MarshallUiState, viewModel: MarshallViewModel) {
    SectionCard(title = stringResource(R.string.specification), icon = Icons.Default.Assignment) {
        var expanded by remember { mutableStateOf(false) }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.weight(1f)) {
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
            IconButton(
                onClick = { viewModel.loadExample() },
                modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.Bolt, stringResource(R.string.load_example_btn), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }

    uiState.specimens.forEachIndexed { index, specimen ->
        SpecimenEntryCard(
            index = index,
            specimen = specimen,
            onUpdate = { viewModel.onSpecimenUpdate(specimen.id, it) },
            onRemove = { viewModel.removeSpecimen(specimen.id) }
        )
    }

    Button(
        onClick = { viewModel.addSpecimen() },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
    ) {
        Icon(Icons.Default.Add, null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.add_specimen))
    }
}

@Composable
fun SpecimenEntryCard(
    index: Int,
    specimen: MarshallSpecimenUiModel,
    onUpdate: (MarshallSpecimenUiModel) -> Unit,
    onRemove: () -> Unit
) {
    SectionCard(
        title = stringResource(R.string.specimen_data_title, index + 1), 
        icon = Icons.Outlined.Compress,
        action = {
            if (index > 0) {
                IconButton(onClick = onRemove) { Icon(Icons.Default.DeleteOutline, null, tint = Color.Red) }
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = specimen.air, onValueChange = { onUpdate(specimen.copy(air = it)) }, label = stringResource(R.string.weight_air), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = specimen.ssd, onValueChange = { onUpdate(specimen.copy(ssd = it)) }, label = stringResource(R.string.weight_ssd), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = specimen.water, onValueChange = { onUpdate(specimen.copy(water = it)) }, label = stringResource(R.string.weight_water), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = specimen.stab, onValueChange = { onUpdate(specimen.copy(stab = it)) }, label = stringResource(R.string.stability_kn), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = specimen.flow, onValueChange = { onUpdate(specimen.copy(flow = it)) }, label = stringResource(R.string.flow_mm), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = specimen.thickness, onValueChange = { onUpdate(specimen.copy(thickness = it)) }, label = stringResource(R.string.thickness_mm), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            
            if (specimen.gmb > 0) {
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Gmb: ${String.format(Locale.US, "%.3f", specimen.gmb)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Stability: ${String.format(Locale.US, "%.2f", specimen.correctedStability)} kN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun MarshallResultsTab(uiState: MarshallUiState) {
    if (uiState.result.gmb > 0) {
        SectionCard(title = stringResource(R.string.avg_results_analysis), icon = Icons.Outlined.Analytics) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultItemRow(stringResource(R.string.avg_gmb), String.format(Locale.US, "%.3f", uiState.result.gmb))
                ResultItemRow(stringResource(R.string.avg_bulk_density), String.format(Locale.US, "%.1f kg/m³", uiState.result.gmb * 1000))
                ResultItemRow(stringResource(R.string.avg_corrected_stability), String.format(Locale.US, "%.2f kN", uiState.result.correctedStability))
                ResultItemRow(stringResource(R.string.avg_flow), String.format(Locale.US, "%.1f mm", uiState.result.flow))
                ResultItemRow(stringResource(R.string.vtm_label), String.format(Locale.US, "%.1f %%", uiState.result.vtm))
                ResultItemRow(stringResource(R.string.vma_label), String.format(Locale.US, "%.1f %%", uiState.result.vma))
                ResultItemRow(stringResource(R.string.vfa_label), String.format(Locale.US, "%.1f %%", uiState.result.vfa))
            }
        }

        SectionCard(title = stringResource(R.string.ai_engineering_insights), icon = Icons.Default.AutoAwesome) {
            Text(
                text = uiState.aiAnalysis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        EmptyResultsPlaceholder()
    }
}

@Composable
fun ResultItemRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun EmptyResultsPlaceholder() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Calculate, null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.enter_data_to_analyze), style = MaterialTheme.typography.titleMedium, color = Color.Gray, textAlign = TextAlign.Center)
        }
    }
}
