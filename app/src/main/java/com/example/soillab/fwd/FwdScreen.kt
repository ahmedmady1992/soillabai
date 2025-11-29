package com.example.soillab.fwd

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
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
import com.example.soillab.R
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.example.soillab.util.RewardedAdManager
import kotlinx.coroutines.launch
import java.util.*
import androidx.core.net.toUri

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FwdScreen(
    viewModel: FwdViewModel,
    projectViewModel: ProjectViewModel,
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var isExporting by remember { mutableStateOf(false) }
    val openReportString = stringResource(R.string.open_report)
    val noPdfViewerFoundString = stringResource(R.string.no_pdf_viewer_found)

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        RewardedAdManager.loadAd(context)
        viewModel.events.collect { event ->
            when (event) {
                is FwdScreenEvent.ShowErrorSnackbar -> {
                    Toast.makeText(context, context.getString(event.messageResId), Toast.LENGTH_SHORT).show()
                }
                is FwdScreenEvent.ShowSuccessSnackbar -> {
                    Toast.makeText(context, context.getString(event.messageResId), Toast.LENGTH_SHORT).show()
                }
            }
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
                // Handled in VM
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            FwdDrawerContent(
                testInfo = uiState.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChange(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.fwd_title), fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onNavigateUp) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) } },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1J6ZwRjVrZG8bGTzBHAVvs3cXCG3S3rjY?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, url.toUri()) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D4694")
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            TextButton(onClick = { context.startActivity(intent) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.LibraryBooks,
                                    contentDescription = stringResource(R.string.open_specification),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.specification))
                            }
                        }
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = viewModel::saveReport) { Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save)) }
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
                                            context.startActivity(Intent.createChooser(pdfIntent, openReportString))
                                        } catch (_: Exception) {
                                            Toast.makeText(context, noPdfViewerFoundString, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onError = { _ ->
                                        isExporting = false
                                        Toast.makeText(context, context.getString(R.string.export_failed_generic), Toast.LENGTH_LONG).show()
                                    }
                                )
                            }
                        }, enabled = !isExporting && uiState.result != null) { 
                            if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            else Icon(Icons.Default.PictureAsPdf, contentDescription = stringResource(R.string.export_pdf))
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    item {
                        SectionCard(title = stringResource(R.string.project_identifiers), icon = Icons.Outlined.Business) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                IdentityRow(
                                    label = stringResource(R.string.location_bh),
                                    value = uiState.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                                    onAction = { showBoreholeSelector = true },
                                    actionIcon = if (uiState.boreholeId != null) Icons.Default.LinkOff else Icons.Default.Link
                                )
                            }
                        }
                    }
                    item {
                        DataPanel("Test Configuration") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                NeuralInput(
                                    value = uiState.plateRadius,
                                    onValueChange = viewModel::onPlateRadiusChange,
                                    label = "Plate Radius (mm)",
                                    modifier = Modifier.weight(1f),
                                    keyboardType = KeyboardType.Decimal
                                )
                                NeuralInput(
                                    value = uiState.appliedLoad,
                                    onValueChange = viewModel::onAppliedLoadChange,
                                    label = "Load (kN)",
                                    modifier = Modifier.weight(1f),
                                    keyboardType = KeyboardType.Decimal
                                )
                            }
                        }
                    }

                    item { Text("Deflection Sensors (microns)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }

                    itemsIndexed(uiState.readings) { index, reading ->
                        FwdSensorRow(
                            index = index,
                            reading = reading,
                            onUpdate = { value -> viewModel.updateReading(reading.id, value) }
                        )
                    }

                    item {
                        Button(
                            onClick = viewModel::calculate,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = uiState.readings.isNotEmpty() && uiState.readings.all { it.deflectionMicrons.isNotBlank() }
                        ) { Text("Calculate Modulus") }
                    }

                    item {
                        AnimatedVisibility(visible = uiState.result != null) {
                            uiState.result?.let { result ->
                                DataPanel("Results") {
                                    ResultDisplay(
                                        title = "Surface Modulus (E0)",
                                        value = "${String.format(Locale.US, "%.1f", result.elasticModulus)} MPa",
                                        isPrimary = true
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FwdDrawerContent(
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
                    stringResource(R.string.report_header_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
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
fun FwdSensorRow(
    index: Int,
    reading: FwdSensorReading,
    onUpdate: (String) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "D$index (${reading.offsetMm} mm):",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(100.dp)
        )
        OutlinedTextField(
            value = reading.deflectionMicrons,
            onValueChange = onUpdate,
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            label = { Text("Deflection") },
            singleLine = true
        )
    }
}
