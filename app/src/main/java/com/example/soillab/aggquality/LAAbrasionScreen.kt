package com.example.soillab.aggquality

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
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
import com.example.soillab.ui.components.*
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LAAbrasionScreen(
    viewModel: LAAbrasionViewModel = hiltViewModel(),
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
        viewModel.userMessage.collectLatest { msgId ->
            msgId?.let { snackbarHostState.showSnackbar(context.getString(it)) }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collectLatest {
            showBoreholeSelector = true
        }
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
                // Handled in ProjectViewModel, assume selected after creation or manual selection
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            LAAbrasionDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = viewModel::onTestInfoChange,
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.la_abrasion_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.la_abrasion_astm_standard), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_button_description))
                        }
                    },
                    actions = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_header_button_description))
                        }
                        IconButton(onClick = { viewModel.saveReport() }) {
                            Icon(Icons.Filled.Save, contentDescription = stringResource(R.string.save_button_description))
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
                                            context.startActivity(Intent.createChooser(pdfIntent, context.getString(R.string.open_report_chooser_title)))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, R.string.no_pdf_viewer_found, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onError = { msg ->
                                        isExporting = false
                                        Toast.makeText(context, context.getString(R.string.export_failed_message, msg), Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        }, enabled = uiState.result != null && !isExporting) {
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf_button_description))
                        }
                    }
                )
            },
            floatingActionButton = {
               // Optional: Add history or other actions
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Info) {
                        IdentityRow(
                            label = stringResource(R.string.location_bh),
                            value = uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.boreholeId != null) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }

                item {
                    LAAbrasionInputSection(
                        grading = uiState.data.grading,
                        initialWeight = uiState.data.initialWeight,
                        finalWeight = uiState.data.finalWeight,
                        specLimit = uiState.data.specLimit,
                        onDataChange = { g, i, f, s ->
                            viewModel.onDataChange(uiState.data.copy(grading = g, initialWeight = i, finalWeight = f, specLimit = s))
                        }
                    )
                }

                item {
                    ActionButtons(
                        onCompute = { viewModel.calculate() },
                        onLoadExample = { viewModel.loadExampleData() },
                        computeEnabled = !uiState.isLoading
                    )
                }

                item {
                    if (uiState.result != null) {
                        LAAbrasionResultCard(uiState.result!!)
                    }
                }
                
                item { Spacer(modifier = Modifier.height(32.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LAAbrasionDrawerContent(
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
                IconButton(onClick = onCloseDrawer) { Icon(Icons.Default.Close, stringResource(R.string.close_button_description)) }
            }
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            TestInfoSection(info = testInfo, onInfoChange = onTestInfoChange, isEnabled = true)
        }
    }
}

@Composable
fun LAAbrasionInputSection(
    grading: String,
    initialWeight: String,
    finalWeight: String,
    specLimit: String,
    onDataChange: (String, String, String, String) -> Unit
) {
    SectionCard(title = stringResource(R.string.test_data_section_title), icon = Icons.Outlined.History) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = grading,
                onValueChange = { onDataChange(it, initialWeight, finalWeight, specLimit) },
                label = { Text(stringResource(R.string.grading_label)) },
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(
                    value = initialWeight,
                    onValueChange = { onDataChange(grading, it, finalWeight, specLimit) },
                    label = stringResource(R.string.initial_weight_label),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
                NeuralInput(
                    value = finalWeight,
                    onValueChange = { onDataChange(grading, initialWeight, it, specLimit) },
                    label = stringResource(R.string.final_weight_label),
                    modifier = Modifier.weight(1f),
                    keyboardType = KeyboardType.Decimal
                )
            }
            NeuralInput(
                value = specLimit,
                onValueChange = { onDataChange(grading, initialWeight, finalWeight, it) },
                label = stringResource(R.string.spec_limit_label),
                keyboardType = KeyboardType.Decimal
            )
        }
    }
}

@Composable
fun LAAbrasionResultCard(result: LAAbrasionResult) {
    SectionCard(title = stringResource(R.string.results_section_title), icon = Icons.Default.CheckCircle) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.percentage_loss_label), style = MaterialTheme.typography.labelMedium)
            Text(
                text = String.format(Locale.US, "%.1f %%", result.percentLoss),
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            
            val statusColor = if (result.isPassing) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
            val statusText = if (result.isPassing) stringResource(R.string.status_pass) else stringResource(R.string.status_fail)
            
            Surface(
                color = statusColor.copy(alpha = 0.1f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, statusColor)
            ) {
                Text(
                    text = stringResource(R.string.status_text, statusText),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
