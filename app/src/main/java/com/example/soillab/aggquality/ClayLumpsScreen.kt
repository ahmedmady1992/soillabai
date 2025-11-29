package com.example.soillab.aggquality

import android.content.Intent
import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.ui.theme.Green500
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClayLumpsScreen(
    viewModel: ClayLumpsViewModel = hiltViewModel(),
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
        viewModel.uiEvents.collect { event ->
            when (event) {
                is ClayLumpsViewModel.UiEvent.ShowSnackbar -> {
                    scope.launch { snackbarHostState.showSnackbar(event.message) }
                }
                is ClayLumpsViewModel.UiEvent.ShowToast -> {
                    Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                }
                is ClayLumpsViewModel.UiEvent.RequestBoreholeLink -> {
                    showBoreholeSelector = true
                }
            }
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

    LaunchedEffect(reportIdToLoad) { viewModel.loadReportForEditing(reportIdToLoad) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ClayLumpsDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text("Clay Lumps Test", fontWeight = FontWeight.Bold) },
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SectionCard(title = "Project Identifiers", icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = "Location/BH",
                            value = uiState.selectedBorehole?.boreholeName ?: uiState.testInfo.boreholeNo.ifEmpty { "Not Linked" },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.selectedBorehole == null) Icons.Default.Link else Icons.Default.LinkOff
                        )
                    }
                }
                item {
                    DataPanel(title = "Measurements") {
                        NeuralInput(
                            value = uiState.data.initialWeight,
                            onValueChange = { viewModel.onDataChange(uiState.data.copy(initialWeight = it)) },
                            label = "Initial Weight (g)",
                            keyboardType = KeyboardType.Number
                        )
                        NeuralInput(
                            value = uiState.data.finalWeight,
                            onValueChange = { viewModel.onDataChange(uiState.data.copy(finalWeight = it)) },
                            label = "Final Weight (g)",
                            keyboardType = KeyboardType.Number
                        )
                        NeuralInput(
                            value = uiState.data.specLimit,
                            onValueChange = { viewModel.onDataChange(uiState.data.copy(specLimit = it)) },
                            label = "Spec. Limit Max (%)",
                            keyboardType = KeyboardType.Number
                        )
                    }
                }
                item {
                    ActionButtons(onCompute = { viewModel.calculate() }, onLoadExample = viewModel::loadExampleData)
                }
                item {
                    if (uiState.result != null) {
                        ClayLumpsResultPanel(uiState.result!!, uiState.data.specLimit)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClayLumpsDrawerContent(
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
                Text(
                    "Report Header",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onCloseDrawer) {
                    Icon(Icons.Default.Close, contentDescription = "Close Drawer")
                }
            }
            HorizontalDivider()

            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@Composable
fun ClayLumpsResultPanel(result: com.example.soillab.aggquality.ClayLumpsResult, specLimitStr: String) {
    val specLimit = specLimitStr.toDoubleOrNull()
    val isPass = specLimit == null || result.percentLoss <= specLimit

    DataPanel(title = "Results") {
        ResultDisplay(
            title = "Weight Loss",
            value = String.format(Locale.US, "%.2f g", result.weightLoss)
        )
        ResultDisplay(
            title = "Percent Loss",
            value = String.format(Locale.US, "%.2f%%", result.percentLoss),
            isPrimary = true,
            valueColor = if (isPass) Green500 else MaterialTheme.colorScheme.error
        )
        
        if (specLimit != null) {
            Text(
                text = if (isPass) "PASS (Limit: $specLimit%)" else "FAIL (Limit: $specLimit%)",
                color = if (isPass) Green500 else MaterialTheme.colorScheme.error,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}
