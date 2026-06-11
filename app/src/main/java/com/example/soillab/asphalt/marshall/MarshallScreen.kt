package com.example.soillab.asphalt.marshall

import android.app.Activity
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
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
import com.example.soillab.util.RewardedAdManager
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

    var isExporting by remember { mutableStateOf(false) }

    val tabs = listOf(
        Triple(stringResource(R.string.info_tab), Icons.Default.Info, 0),
        Triple(stringResource(R.string.data_tab), Icons.Default.TableChart, 1),
        Triple(stringResource(R.string.results_tab), Icons.Default.Analytics, 2)
    )

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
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
                                            val activity = context as Activity
                                            RewardedAdManager.showAd(activity) {
                                                isExporting = true
                                                viewModel.exportToPdf(
                                                    onComplete = { uri ->
                                                        isExporting = false
                                                        FileOpener.openFile(context, uri)
                                                    },
                                                    onError = { 
                                                        isExporting = false
                                                        Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                            }
                                        },
                                        enabled = !isExporting
                                    ) { 
                                        Icon(Icons.Default.PictureAsPdf, null) 
                                    }
                                    if (isExporting) {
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

                    Box(modifier = Modifier.weight(1f)) {
                        AnimatedContent(
                            targetState = uiState.selectedTab,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "TabTransition"
                        ) { targetTab ->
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

        SectionCard(title = "Design Constants", icon = Icons.Default.Science) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NeuralInput(
                    value = uiState.asphaltContent,
                    onValueChange = viewModel::onAsphaltContentChange,
                    label = "A. % Bitumen By Wt. Total Mix",
                    keyboardType = KeyboardType.Decimal
                )
                
                val ps = 100.0 - (uiState.asphaltContent.toDoubleOrNull() ?: 0.0)
                ResultItemRow("Y. % Agg. By Wt. Total Mix", String.format(Locale.US, "%.2f %%", ps))
                
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                
                NeuralInput(
                    value = uiState.gsb,
                    onValueChange = viewModel::onGsbChange,
                    label = "Bulk Sp. Gr. of Aggregate (Gsb)",
                    keyboardType = KeyboardType.Decimal
                )
                NeuralInput(
                    value = uiState.gb,
                    onValueChange = viewModel::onGbChange,
                    label = "Sp. Gr. of Bitumen (Gb)",
                    keyboardType = KeyboardType.Decimal
                )
                NeuralInput(
                    value = uiState.gmmOverride,
                    onValueChange = viewModel::onGmmOverrideChange,
                    label = "H. Max. Sp. Gr. (Gmm) - Rice",
                    keyboardType = KeyboardType.Decimal
                )
                
                HorizontalDivider(Modifier.padding(vertical = 4.dp))
                
                NeuralInput(
                    value = uiState.dialFactor,
                    onValueChange = viewModel::onDialFactorChange,
                    label = "Dial Factor (KN to Kg)",
                    keyboardType = KeyboardType.Decimal
                )
            }
        }
    }
}

@Composable
fun MarshallDataTab(uiState: MarshallUiState, viewModel: MarshallViewModel) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- 1. Laboratory Grid (The Core Table) ---
        SectionCard(title = "Marshall Test Matrix (Specimens 1-6)", icon = Icons.Default.GridOn) {
            Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                // Table Header Row
                Row(modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                    TableCell("Parameter", Modifier.width(140.dp), isHeader = true)
                    for (i in 1..6) {
                        TableCell("Spec $i", Modifier.width(80.dp), isHeader = true)
                    }
                }

                // Row C1: Wt in Air
                MeasurementRow("C1. Wt. In Air Dry (gm)", uiState.specimens.map { it.air }) { idx, v ->
                    viewModel.onSpecimenUpdate(uiState.specimens[idx].id, uiState.specimens[idx].copy(air = v))
                }
                
                // Row C2: S.S.D Wt
                MeasurementRow("C2. S.S.D. Wt", uiState.specimens.map { it.ssd }) { idx, v ->
                    viewModel.onSpecimenUpdate(uiState.specimens[idx].id, uiState.specimens[idx].copy(ssd = v))
                }
                
                // Row D: Wt in Water
                MeasurementRow("D. Wt in Water", uiState.specimens.map { it.water }) { idx, v ->
                    viewModel.onSpecimenUpdate(uiState.specimens[idx].id, uiState.specimens[idx].copy(water = v))
                }

                // Calculated Row E: Volume
                CalculatedRow("E. Volume (cc)", uiState.specimens.map { String.format("%.1f", it.volume) })
                
                // Calculated Row F: Sp. Gr.
                CalculatedRow("F. Sp. Gr. (Gmb)", uiState.specimens.map { String.format("%.3f", it.gmb) })

                HorizontalDivider(Modifier.padding(vertical = 8.dp))

                // Row O: Stability KN
                MeasurementRow("O. Stability KN", uiState.specimens.map { it.stab }) { idx, v ->
                    viewModel.onSpecimenUpdate(uiState.specimens[idx].id, uiState.specimens[idx].copy(stab = v))
                }
                
                // Calculated Row S: Stability Kg
                CalculatedRow("S. Stability Kg", uiState.specimens.map { String.format("%.0f", it.stabilityKg) })
                
                // Row U: Flow (mm)
                MeasurementRow("U. Flow (mm)", uiState.specimens.map { it.flow }) { idx, v ->
                    viewModel.onSpecimenUpdate(uiState.specimens[idx].id, uiState.specimens[idx].copy(flow = v))
                }
            }
        }

        // --- 2. Quick Actions ---
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { viewModel.loadExample() },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Bolt, null)
                Spacer(Modifier.width(8.dp))
                Text("Load Daily Example")
            }
        }
    }
}

@Composable
fun TableCell(text: String, modifier: Modifier = Modifier, isHeader: Boolean = false, isNumeric: Boolean = false) {
    Box(
        modifier = modifier
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            .padding(8.dp),
        contentAlignment = if (isNumeric) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = if (isHeader) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1
        )
    }
}

@Composable
fun MeasurementRow(label: String, values: List<String>, onValueChange: (Int, String) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TableCell(label, Modifier.width(140.dp))
        values.forEachIndexed { index, value ->
            Box(Modifier.width(80.dp).border(0.5.dp, MaterialTheme.colorScheme.outlineVariant).padding(2.dp)) {
                androidx.compose.foundation.text.BasicTextField(
                    value = value,
                    onValueChange = { onValueChange(index, it) },
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(textAlign = TextAlign.Center),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        }
    }
}

@Composable
fun CalculatedRow(label: String, values: List<String>) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f))) {
        TableCell(label, Modifier.width(140.dp))
        values.forEach { value ->
            TableCell(if (value == "0.0" || value == "0.000") "-" else value, Modifier.width(80.dp), isNumeric = true)
        }
    }
}

@Composable
fun MarshallResultsTab(uiState: MarshallUiState) {
    if (uiState.result.gmb > 0) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionCard(title = "Volumetric Summary", icon = Icons.Outlined.Analytics) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResultItemRow("Average Bulk Density (Gmb)", String.format(Locale.US, "%.3f", uiState.result.gmb))
                    ResultItemRow("Bitumen % By Volume (Vb)", String.format(Locale.US, "%.2f %%", uiState.result.bitumenByVolume))
                    ResultItemRow("Air Voids (VTM)", String.format(Locale.US, "%.2f %%", uiState.result.vtm))
                    ResultItemRow("Voids in Agg. (VMA)", String.format(Locale.US, "%.2f %%", uiState.result.vma))
                    ResultItemRow("Voids Filled (VFA)", String.format(Locale.US, "%.2f %%", uiState.result.vfa))
                }
            }

            SectionCard(title = "Aggregate Constants", icon = Icons.Outlined.Compare) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResultItemRow("Effective Sp. Gr. (Gse)", String.format(Locale.US, "%.3f", uiState.result.gse))
                    ResultItemRow("Absorbed Bitumen (Pba)", String.format(Locale.US, "%.3f %%", uiState.result.pba))
                    ResultItemRow("Effective Bitumen (Pbe)", String.format(Locale.US, "%.3f %%", uiState.result.pbe))
                }
            }

            SectionCard(title = "Stability & Flow", icon = Icons.Outlined.Straighten) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResultItemRow("Average Stability", String.format(Locale.US, "%.0f Kg", uiState.result.stabilityKg))
                    ResultItemRow("Average Flow", String.format(Locale.US, "%.1f mm", uiState.result.flow))
                    ResultItemRow("Marshall Quotient", String.format(Locale.US, "%.2f kN/mm", uiState.result.marshallQuotient))
                }
            }

            SectionCard(title = stringResource(R.string.ai_engineering_insights), icon = Icons.Default.AutoAwesome) {
                Text(text = uiState.aiAnalysis, style = MaterialTheme.typography.bodyMedium)
            }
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
