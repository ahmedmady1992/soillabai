package com.example.soillab.asphalt.gmm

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
fun GmmScreen(
    viewModel: GmmViewModel = hiltViewModel(),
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
            showButton = uiState.resultGmm > 0,
            aiViewModel = aiViewModel,
            onBotOpen = {
                aiViewModel.analyzeTest(
                    com.example.soillab.ui.ai.request.TestAnalysisRequest.AsphaltGmm(
                        gmm = uiState.resultGmm,
                        targetGmm = uiState.selectedMixDesign?.targetGmm ?: 0.0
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
                                    Text(stringResource(R.string.gmm_rice_title), fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.std_aashto_t209), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                                0 -> GmmInfoTab(uiState, onLinkBorehole = { showBoreholeSelector = true }, viewModel)
                                1 -> GmmDataTab(uiState, viewModel)
                                2 -> GmmResultsTab(uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GmmInfoTab(uiState: GmmUiState, onLinkBorehole: () -> Unit, viewModel: GmmViewModel) {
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

    SectionCard(title = "Test Information", icon = Icons.Default.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Determine Theoretical Maximum Specific Gravity (ASTM D2041 / AASHTO T209)", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        }
    }
}

@Composable
fun GmmDataTab(uiState: GmmUiState, viewModel: GmmViewModel) {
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

    SectionCard(title = stringResource(R.string.load_example), icon = Icons.Default.Bolt) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.load_example), modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
            IconButton(
                onClick = { viewModel.loadExample() },
                modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp))
            ) {
                Icon(Icons.Default.Bolt, stringResource(R.string.load_example_btn), tint = MaterialTheme.colorScheme.primary)
            }
        }
    }

    uiState.samples.forEachIndexed { index, sample ->
        GmmEntryCard(
            index = index,
            sample = sample,
            onUpdate = { viewModel.onSampleUpdate(sample.id, it) },
            onRemove = { viewModel.removeSample(sample.id) }
        )
    }

    Button(
        onClick = { viewModel.addSample() },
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
fun GmmEntryCard(
    index: Int,
    sample: GmmSampleUiModel,
    onUpdate: (GmmSampleUiModel) -> Unit,
    onRemove: () -> Unit
) {
    SectionCard(
        title = stringResource(R.string.gmm_sample_title, index + 1), 
        icon = Icons.Outlined.Science,
        action = {
            if (index > 0) {
                IconButton(onClick = onRemove) { Icon(Icons.Default.DeleteOutline, null, tint = Color.Red) }
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = sample.weightInAir, onValueChange = { onUpdate(sample.copy(weightInAir = it)) }, label = stringResource(R.string.weight_sample_air), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = sample.pycWater, onValueChange = { onUpdate(sample.copy(pycWater = it)) }, label = stringResource(R.string.weight_pyc_water), keyboardType = KeyboardType.Decimal)
            NeuralInput(value = sample.pycWaterSample, onValueChange = { onUpdate(sample.copy(pycWaterSample = it)) }, label = stringResource(R.string.weight_pyc_water_sample), keyboardType = KeyboardType.Decimal)
            
            if (sample.gmm > 0) {
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                Text("${stringResource(R.string.result_prefix, String.format(Locale.US, "%.3f", sample.gmm))}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun GmmResultsTab(uiState: GmmUiState) {
    if (uiState.resultGmm > 0) {
        SectionCard(title = stringResource(R.string.avg_gmm_title), icon = Icons.Outlined.Analytics) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.overall_avg_gmm), style = MaterialTheme.typography.labelSmall)
                Text(String.format(Locale.US, "%.3f", uiState.resultGmm), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
            }
        }
        
        SectionCard(title = stringResource(R.string.sample_variances), icon = Icons.Outlined.TableRows) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.samples.forEachIndexed { idx, s ->
                    ResultItemRow(stringResource(R.string.sample_result_format, idx + 1), String.format(Locale.US, "%.3f", s.gmm))
                }
            }
        }
        
        SectionCard(title = stringResource(R.string.ai_engineering_insights), icon = Icons.Default.AutoAwesome) {
            Text(uiState.aiAnalysis, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        EmptyResultsPlaceholder()
    }
}
