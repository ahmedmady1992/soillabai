package com.example.soillab.unconfined

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnconfinedScreen(
    viewModel: UnconfinedViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val context = LocalContext.current
    var isExporting by remember { mutableStateOf(false) }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect {
            it?.let { snackbarHostState.showSnackbar(context.getString(it)) }
        }
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { _, borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false },
            onBoreholeCreated = { borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false }
        )
    }

    LaunchedEffect(reportIdToLoad) { viewModel.loadReport(reportIdToLoad ?: "") }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            UnconfinedDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.unconfined_compressive_strength_qu_kpa), fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, "Back") } },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = "Edit Report Header")
                        }
                        IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, "Save") }
                        IconButton(onClick = {
                            isExporting = true
                            viewModel.exportToPdf(
                                onComplete = { uri ->
                                    isExporting = false
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "application/pdf")
                                        flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                    }
                                    try {
                                        context.startActivity(Intent.createChooser(intent, "Open Report"))
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "No PDF viewer found.", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onError = { error ->
                                    isExporting = false
                                    Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                                }
                            )
                        }, enabled = !isExporting && uiState.result != null) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, contentDescription = "Export to PDF")
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = uiState.selectedBorehole?.boreholeName ?: stringResource(R.string.not_linked),
                            onAction = { viewModel.requestBoreholeLink() },
                            actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                        )
                    }
                }
                item {
                    DataPanel(title = stringResource(R.string.measurements)) {
                        NeuralInput(value = uiState.data.sampleDiameter, onValueChange = viewModel::onDiameterChange, label = "Sample Diameter (mm)")
                        NeuralInput(value = uiState.data.sampleHeight, onValueChange = viewModel::onHeightChange, label = "Sample Height (mm)")
                        NeuralInput(value = uiState.data.sampleMass, onValueChange = viewModel::onMassChange, label = "Sample Mass (g)")
                        NeuralInput(value = uiState.data.maxLoad, onValueChange = viewModel::onLoadChange, label = "Max Load at Failure (N)")
                        NeuralInput(value = uiState.data.axialDeformation, onValueChange = viewModel::onDeformationChange, label = "Axial Deformation (mm)")
                    }
                }
                item {
                    ActionButtons(onCompute = { viewModel.calculateResults() }, onLoadExample = viewModel::loadExampleData)
                }
                item {
                    AnimatedVisibility(visible = uiState.result != null) {
                        uiState.result?.let { UnconfinedResultSection(result = it) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnconfinedDrawerContent(testInfo: TestInfo, onTestInfoChange: (TestInfo) -> Unit, onCloseDrawer: () -> Unit) {
    ModalDrawerSheet {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer)) }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = testInfo.sampleNo, onValueChange = { onTestInfoChange(testInfo.copy(sampleNo = it)) }, label = { Text(stringResource(R.string.sample_no)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.depth, onValueChange = { onTestInfoChange(testInfo.copy(depth = it)) }, label = { Text(stringResource(R.string.borehole_depth_m_label)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.sampleDescription, onValueChange = { onTestInfoChange(testInfo.copy(sampleDescription = it)) }, label = { Text(stringResource(R.string.sample_description)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.testDate, onValueChange = { onTestInfoChange(testInfo.copy(testDate = it)) }, label = { Text(stringResource(R.string.test_date)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.testedBy, onValueChange = { onTestInfoChange(testInfo.copy(testedBy = it)) }, label = { Text(stringResource(R.string.tested_by)) }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = testInfo.checkedBy, onValueChange = { onTestInfoChange(testInfo.copy(checkedBy = it)) }, label = { Text(stringResource(R.string.checked_by)) }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun UnconfinedResultSection(result: com.example.soillab.unconfined.UnconfinedTestResult) {
    DataPanel(title = stringResource(R.string.analysis_results)) {
        ResultDisplay(title = "Unconfined Compressive Strength (Qu)", value = "${String.format(Locale.US, "%.2f", result.unconfinedCompressiveStrength)} kPa", isPrimary = true)
        ResultDisplay(title = "Shear Strength (Su)", value = "${String.format(Locale.US, "%.2f", result.shearStrength)} kPa")
        Divider()
        ResultDisplay(title = "Axial Strain", value = "${String.format(Locale.US, "%.2f", result.axialStrain)} %")
    }
}
