package com.example.soillab.aggquality

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Tune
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
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.reports.ParticleShapeReportRenderer
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParticleShapeScreen(
    viewModel: ParticleShapeViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    reportIdToLoad: String?,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }
    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { msgId ->
            msgId?.let { snackbarHostState.showSnackbar(context.getString(it)) }
        }
    }
    LaunchedEffect(reportIdToLoad) {
        viewModel.loadReportForEditing(reportIdToLoad)
    }

    if (showBoreholeSelector) {
        BoreholeContextSelector(
            viewModel = projectViewModel,
            sheetState = sheetState,
            onDismiss = { showBoreholeSelector = false },
            onBoreholeSelected = { _, borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            },
            onBoreholeCreated = { borehole ->
                viewModel.onBoreholeSelected(borehole)
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ParticleShapeDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.particle_shape_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = { viewModel.saveReport() }) {
                            Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save))
                        }
                        IconButton(onClick = {
                            val report = viewModel.getCurrentReport()
                            if (report != null) {
                                ParticleShapeReportRenderer.createPdf(context, report, projectViewModel.uiState.value.currentProject)
                            } else {
                                Toast.makeText(context, "Please save the report first", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf))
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = uiState.selectedBorehole?.boreholeName ?: uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { viewModel.requestBoreholeLink() },
                            actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                        )
                    }
                }

                item {
                    SectionCard(title = stringResource(R.string.measurements), icon = Icons.Outlined.Tune) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Particle Type", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = uiState.particleShapeData.particleType == ParticleShapeType.FLAKY,
                                    onClick = { viewModel.onDataChange(uiState.particleShapeData.copy(particleType = ParticleShapeType.FLAKY)) },
                                    label = { Text("Flaky") }
                                )
                                FilterChip(
                                    selected = uiState.particleShapeData.particleType == ParticleShapeType.ELONGATED,
                                    onClick = { viewModel.onDataChange(uiState.particleShapeData.copy(particleType = ParticleShapeType.ELONGATED)) },
                                    label = { Text("Elongated") }
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            NeuralInput(
                                value = uiState.particleShapeData.initialWeight,
                                onValueChange = { viewModel.onDataChange(uiState.particleShapeData.copy(initialWeight = it)) },
                                label = "Total Weight of Test Fraction (g)",
                                keyboardType = KeyboardType.Number
                            )
                            NeuralInput(
                                value = uiState.particleShapeData.weightExceedingRatio,
                                onValueChange = { viewModel.onDataChange(uiState.particleShapeData.copy(weightExceedingRatio = it)) },
                                label = "Weight Exceeding Ratio (g)",
                                keyboardType = KeyboardType.Number
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                NeuralInput(
                                    value = uiState.particleShapeData.ratio,
                                    onValueChange = { viewModel.onDataChange(uiState.particleShapeData.copy(ratio = it)) },
                                    label = "Ratio (e.g. 1:3)",
                                    modifier = Modifier.weight(1f)
                                )
                                NeuralInput(
                                    value = uiState.particleShapeData.specLimit,
                                    onValueChange = { viewModel.onDataChange(uiState.particleShapeData.copy(specLimit = it)) },
                                    label = "Max Limit (%)",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                item {
                    ActionButtons(
                        onCompute = { viewModel.calculate() },
                        onLoadExample = viewModel::loadExampleData
                    )
                }

                if (uiState.particleShapeResult != null) {
                    item {
                        ParticleShapeResultPanel(
                            data = uiState.particleShapeData,
                            result = uiState.particleShapeResult!!
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParticleShapeDrawerContent(
    testInfo: TestInfo,
    onTestInfoChange: (TestInfo) -> Unit,
    onCloseDrawer: () -> Unit
) {
    ModalDrawerSheet {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.report_header_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                IconButton(onClick = onCloseDrawer) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer))
                }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@Composable
fun ParticleShapeResultPanel(
    data: ParticleShapeData,
    result: ParticleShapeResult
) {
    val specLimitValue = data.specLimit.toDoubleOrNull()
    val isPass = specLimitValue == null || result.percentExceedingRatio <= specLimitValue
    val particleTypeText = if (data.particleType == ParticleShapeType.FLAKY) "Flaky" else "Elongated"

    SectionCard(title = stringResource(R.string.analysis_results), icon = Icons.Default.Analytics) {
        Column(modifier = Modifier.padding(top = 8.dp)) {
            if (specLimitValue != null) {
                val (text, color) = if (isPass) {
                    Pair(stringResource(R.string.pass), Green500)
                } else {
                    Pair(stringResource(R.string.fail), MaterialTheme.colorScheme.error)
                }
                Box(
                    modifier = Modifier.fillMaxWidth().background(color, MaterialTheme.shapes.medium).padding(horizontal = 16.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = text, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(12.dp))
            }

            ResultDisplay(
                title = "Percent $particleTypeText (Ratio ${data.ratio})",
                value = "${String.format(Locale.US, "%.1f", result.percentExceedingRatio)}%",
                isPrimary = true,
                valueColor = if (specLimitValue == null) MaterialTheme.colorScheme.primary else if (isPass) Green500 else MaterialTheme.colorScheme.error
            )
        }
    }
}
