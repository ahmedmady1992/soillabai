package com.example.soillab.resilientmodulus

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Tune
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
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResilientModulusScreen(
    viewModel: ResilientModulusViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.userMessage.collect { messageRes ->
            messageRes?.let { snackbarHostState.showSnackbar(context.getString(it)) }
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
                // Implementation in VM
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ResilientModulusDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.resilient_modulus_test), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = viewModel::saveReport) {
                            Icon(Icons.Default.Save, contentDescription = "Save")
                        }
                        IconButton(onClick = {
                            val activity = context as Activity
                            RewardedAdManager.showAd(activity) {
                                isExporting = true
                                viewModel.exportToPdf(
                                    onComplete = { uri ->
                                        isExporting = false
                                        val pdfIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                        }
                                        try {
                                            context.startActivity(Intent.createChooser(pdfIntent, "Open Report"))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, "No PDF viewer found", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onError = { msg ->
                                        isExporting = false
                                        Toast.makeText(context, "Export failed: $msg", Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        }, enabled = uiState.result != null && !isExporting) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surface),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.boreholeId != null) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item {
                    ResilientModulusParametersInput(
                        testType = uiState.testType,
                        onTestTypeChange = viewModel::onTestTypeChange,
                        sampleHeight = uiState.sampleHeightInput,
                        sampleDiameter = uiState.sampleDiameterInput,
                        onSampleDimensionsChange = viewModel::onSampleDimensionsChange
                    )
                }
                item {
                    Text("Test Points", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                itemsIndexed(uiState.points) { index, point ->
                    ResilientModulusPointInputRow(
                        point = point,
                        onDeformationChange = { viewModel.onDeformationChange(point.sequenceNo, it) }
                    )
                }

                item {
                    ActionButtons(
                        onCompute = { viewModel.calculateResults() },
                        onLoadExample = { viewModel.loadExampleData() },
                        computeEnabled = !uiState.isLoading
                    )
                }

                item {
                    AnimatedVisibility(visible = uiState.isCalculated && uiState.result != null) {
                        uiState.result?.let { result ->
                            ResilientModulusResultSection(result = result)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResilientModulusDrawerContent(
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
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.close_drawer)) }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResilientModulusParametersInput(
    testType: ModulusTestType,
    onTestTypeChange: (ModulusTestType) -> Unit,
    sampleHeight: String,
    sampleDiameter: String,
    onSampleDimensionsChange: (String, String) -> Unit
) {
    SectionCard(title = "Test Parameters", icon = Icons.Outlined.Tune) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var expanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                OutlinedTextField(
                    value = testType.name,
                    onValueChange = {}, readOnly = true,
                    label = { Text("Modulus Test Type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    ModulusTestType.entries.forEach { type ->
                        DropdownMenuItem(text = { Text(type.name) }, onClick = { onTestTypeChange(type); expanded = false })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = sampleDiameter, onValueChange = { onSampleDimensionsChange(it, sampleHeight) }, label = "Sample Diameter (mm)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = sampleHeight, onValueChange = { onSampleDimensionsChange(sampleDiameter, it) }, label = "Sample Height (mm)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
        }
    }
}

@Composable
fun ResilientModulusPointInputRow(
    point: ModulusTestPoint,
    onDeformationChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = "Sequence ${point.sequenceNo}: Confining = ${point.confiningStress} kPa, Cyclic = ${point.cyclicStress} kPa",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            NeuralInput(
                value = point.resilientDeformation_mm,
                onValueChange = onDeformationChange,
                label = "Resilient Deformation (mm)",
                keyboardType = KeyboardType.Decimal,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ResilientModulusResultSection(result: ResilientModulusResult) {
    DataPanel(title = stringResource(R.string.analysis_results)) {
        ResultDisplay(title = "K1 (Constant)", value = String.format(Locale.US, "%.2f", result.k1), isPrimary = true)
        ResultDisplay(title = "K2 (Exponent)", value = String.format(Locale.US, "%.2f", result.k2), isPrimary = true)
        ResultDisplay(title = "R-Squared (R²)", value = String.format(Locale.US, "%.3f", result.rSquared))
    }
}
