package com.example.soillab.triaxial

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.navigation.AppScreen
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TriaxialTestScreen(
    viewModel: TriaxialTestViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    aiViewModel: SpecAdvisorViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        Triple(stringResource(R.string.info_tab), Icons.Default.Info, 0),
        Triple(stringResource(R.string.data_tab), Icons.Default.TableChart, 1),
        Triple(stringResource(R.string.results_tab), Icons.Default.Analytics, 2)
    )

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { messageRes ->
            messageRes?.let { Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show() }
        }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { project, borehole ->
                viewModel.onTestInfoChange(uiState.report.testInfo.copy(
                    boreholeId = borehole.boreholeId.toString(),
                    boreholeNo = borehole.boreholeName,
                    projectName = project.projectName,
                    clientName = project.clientName ?: "",
                    location = project.location ?: ""
                ))
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onBoreholeCreated(borehole)
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            TriaxialTestDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        AIBotWrapper(
            showButton = uiState.isCalculated && uiState.report.result != null,
            aiViewModel = aiViewModel,
            onBotOpen = {
                uiState.report.result?.let { res ->
                    aiViewModel.analyzeTest(
                        com.example.soillab.ui.ai.request.TestAnalysisRequest.ShearStrength(
                            testType = "Triaxial (UU)",
                            cohesion = res.cohesion,
                            frictionAngle = res.frictionAngle
                        )
                    )
                }
            }
        ) {
            Scaffold(
                topBar = {
                    Column {
                        CenterAlignedTopAppBar(
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(stringResource(R.string.triaxial_title), fontWeight = FontWeight.Bold)
                                    Text(AppScreen.TRIAXIAL_TEST.standard, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            },
                            navigationIcon = {
                                IconButton(onClick = onNavigateUp) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                            },
                            actions = {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Outlined.EditNote, contentDescription = "Edit Header")
                                }
                                IconButton(onClick = viewModel::saveReport) { Icon(Icons.Default.Save, null) }
                                IconButton(onClick = {
                                    val activity = context as Activity
                                    RewardedAdManager.showAd(activity) {
                                        viewModel.exportToPdf(
                                            onComplete = { uri ->
                                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                                    setDataAndType(uri, "application/pdf")
                                                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                                }
                                                context.startActivity(Intent.createChooser(intent, "Open Report"))
                                            },
                                            onError = { _ -> }
                                        )
                                    }
                                }, enabled = uiState.isCalculated) {
                                    Icon(Icons.Default.PictureAsPdf, null)
                                }
                            }
                        )
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        ) {
                            tabs.forEach { (label, icon, index) ->
                                Tab(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    text = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                    icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp)) }
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                    when (selectedTab) {
                        0 -> TriaxialInfoTab(uiState, { showBoreholeSelector = true }, viewModel)
                        1 -> TriaxialDataTab(uiState, viewModel)
                        2 -> TriaxialResultsTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun TriaxialInfoTab(state: TriaxialTestUiState, onLinkBorehole: () -> Unit, viewModel: TriaxialTestViewModel) {
    val notLinked = stringResource(R.string.not_linked)
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.borehole_linked), style = MaterialTheme.typography.labelSmall)
                    Text(state.report.testInfo.boreholeNo.ifEmpty { notLinked }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onLinkBorehole) {
                    Icon(if (state.report.boreholeId.isNullOrEmpty()) Icons.Default.Link else Icons.Default.LinkOff, contentDescription = "Toggle Link")
                }
            }
        }

        SectionCard(title = "Specimen Geometry", icon = Icons.Outlined.Science) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = state.report.data.sampleDiameter, onValueChange = { viewModel.onSampleDimensionsChange(it, state.report.data.sampleHeight) }, label = "Diameter (mm)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = state.report.data.sampleHeight, onValueChange = { viewModel.onSampleDimensionsChange(state.report.data.sampleDiameter, it) }, label = "Height (mm)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
        }
    }
}

@Composable
fun TriaxialDataTab(state: TriaxialTestUiState, viewModel: TriaxialTestViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Example Data", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Load random shear strength readings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Button(
                        onClick = { viewModel.loadExampleData() },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Icon(Icons.Default.Bolt, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Randomize")
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Specimen Readings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(onClick = viewModel::addSpecimen, shape = RoundedCornerShape(8.dp)) {
                    Icon(Icons.Default.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Specimen")
                }
            }
        }

        items(state.report.data.specimens.size) { index ->
            val specimen = state.report.data.specimens[index]
            UnifiedTriaxialSpecimenRow(
                index = index,
                specimen = specimen,
                onSpecimenChanged = { updated -> viewModel.onSpecimenPointChange(index, updated.confiningStress, updated.deviatorStress) },
                onRemove = { viewModel.removeSpecimen(index) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun UnifiedTriaxialSpecimenRow(
    index: Int,
    specimen: com.example.soillab.triaxial.TriaxialSpecimenPoint,
    onSpecimenChanged: (com.example.soillab.triaxial.TriaxialSpecimenPoint) -> Unit,
    onRemove: () -> Unit
) {
    SectionCard(title = "Specimen #${index + 1}", icon = Icons.Outlined.Inbox) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                NeuralInput(value = specimen.confiningStress, onValueChange = { onSpecimenChanged(specimen.copy(confiningStress = it)) }, label = "Confining (kPa)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = specimen.deviatorStress, onValueChange = { onSpecimenChanged(specimen.copy(deviatorStress = it)) }, label = "Deviator (kPa)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                IconButton(onClick = onRemove, modifier = Modifier.padding(top = 16.dp)) { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f)) }
            }
        }
    }
}

@Composable
fun TriaxialResultsTab(state: TriaxialTestUiState) {
    if (!state.isCalculated || state.report.result == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.QueryStats, contentDescription = null, Modifier.size(64.dp), tint = MaterialTheme.colorScheme.outline)
                Text(stringResource(R.string.no_results_yet), color = MaterialTheme.colorScheme.outline)
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            UnifiedTriaxialResultDashboard(state.report.result!!)
        }
    }
}

@Composable
fun UnifiedTriaxialResultDashboard(result: com.example.soillab.triaxial.TriaxialTestResult) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Row(Modifier.padding(20.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ResultMetric("Cohesion", String.format(Locale.US, "%.1f kPa", result.cohesion))
                VerticalDivider(Modifier.height(40.dp))
                ResultMetric("Friction Angle", String.format(Locale.US, "%.1f°", result.frictionAngle))
            }
        }

        SectionCard(title = "Analysis Details", icon = Icons.Outlined.FactCheck) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResultDisplay("Peak Cohesion (c)", String.format(Locale.US, "%.2f kPa", result.cohesion))
                ResultDisplay("Internal Friction (φ)", String.format(Locale.US, "%.2f°", result.frictionAngle))
                HorizontalDivider()
                Text("Test mode: Unconsolidated Undrained (UU)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TriaxialTestDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
    ModalDrawerSheet {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, null) }
            }
            HorizontalDivider()
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange)
        }
    }
}
