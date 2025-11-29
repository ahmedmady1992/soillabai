package com.example.soillab.directshear

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.FloatPair
import com.example.soillab.data.TestInfo
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import kotlinx.coroutines.launch
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectShearScreen(
    viewModel: DirectShearViewModel = hiltViewModel(),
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

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { msgId ->
            msgId?.let { Toast.makeText(context, context.getString(it), Toast.LENGTH_SHORT).show() }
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
                viewModel.onBoreholeCreated(borehole)
                showBoreholeSelector = false
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DirectShearDrawerContent(
                testInfo = uiState.report.testInfo,
                onTestInfoChange = { viewModel.onTestInfoChanged(it) },
                onCloseDrawer = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(stringResource(R.string.direct_shear_test_astm_d3080), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    actions = {
                        val url = "https://drive.google.com/drive/folders/1FXMf1tmCzwhBL2-CZPnENcYNdiZwjP_W?usp=drive_link"
                        val intent = remember { Intent(Intent.ACTION_VIEW, Uri.parse(url)) }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text("ASTM D3080")
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            TextButton(onClick = { context.startActivity(intent) }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.LibraryBooks,
                                    contentDescription = "Open Specification",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.specification))
                            }
                        }
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.EditNote, contentDescription = stringResource(R.string.edit_report_header))
                        }
                        IconButton(onClick = viewModel::saveReport) {
                            Icon(Icons.Default.Save, contentDescription = "Save")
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
                            value = uiState.report.testInfo.boreholeNo.ifEmpty { stringResource(R.string.not_linked) },
                            onAction = { showBoreholeSelector = true },
                            actionIcon = if (uiState.report.boreholeId?.isNotBlank() == true) Icons.Default.LinkOff else Icons.Default.Link
                        )
                    }
                }
                item {
                    DirectShearInputCard(
                        data = uiState.report.data,
                        onDataChanged = viewModel::onDataChanged,
                        onSpecimenChanged = viewModel::onSpecimenChanged,
                        onRemoveSpecimen = viewModel::removeSpecimen,
                        onAddSpecimen = viewModel::addSpecimen
                    )
                }

                item {
                    Button(
                        onClick = { viewModel.calculate() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = MaterialTheme.shapes.medium,
                        enabled = !uiState.isLoading
                    ) {
                        Text(stringResource(R.string.compute))
                    }
                }

                item {
                    AnimatedVisibility(visible = uiState.report.result != null) {
                        uiState.report.result?.let { result ->
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                DirectShearResultCard(result = result)
                                if (uiState.report.data.specimens.size >= 2) {
                                    ShearStressChart(
                                        points = uiState.report.data.specimens,
                                        peakLine = result.peakRegressionPoints,
                                        residualLine = result.residualRegressionPoints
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
fun DirectShearDrawerContent(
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

@Composable
fun DirectShearInputCard(
    data: DirectShearData,
    onDataChanged: (DirectShearData) -> Unit,
    onSpecimenChanged: (Int, DirectShearSpecimenPoint) -> Unit,
    onRemoveSpecimen: (DirectShearSpecimenPoint) -> Unit,
    onAddSpecimen: () -> Unit
) {
    SectionCard(title = stringResource(R.string.sample_parameters), icon = Icons.Default.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                NeuralInput(
                    value = data.sampleDiameter,
                    onValueChange = { onDataChanged(data.copy(sampleDiameter = it)) },
                    label = stringResource(R.string.mr_sample_diameter),
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
                NeuralInput(
                    value = data.sampleHeight,
                    onValueChange = { onDataChanged(data.copy(sampleHeight = it)) },
                    label = stringResource(R.string.mr_sample_height),
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider()
            Text(text = stringResource(R.string.specimen_data), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            data.specimens.forEachIndexed { index, specimen ->
                SpecimenInputRow(
                    index = index,
                    specimen = specimen,
                    onSpecimenChanged = { onSpecimenChanged(index, it) },
                    onRemoveSpecimen = { onRemoveSpecimen(specimen) },
                    canRemove = data.specimens.size > 1
                )
            }
            OutlinedButton(onClick = onAddSpecimen, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text("Add Specimen")
            }
        }
    }
}

@Composable
fun SpecimenInputRow(
    index: Int,
    specimen: DirectShearSpecimenPoint,
    onSpecimenChanged: (DirectShearSpecimenPoint) -> Unit,
    onRemoveSpecimen: () -> Unit,
    canRemove: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(text = "${stringResource(R.string.specimen)} ${index + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                if (canRemove) {
                    IconButton(onClick = onRemoveSpecimen, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeuralInput(value = specimen.normalStress, onValueChange = { onSpecimenChanged(specimen.copy(normalStress = it)) }, label = "Normal (kPa)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
                NeuralInput(value = specimen.peakShearStress, onValueChange = { onSpecimenChanged(specimen.copy(peakShearStress = it)) }, label = "Peak (kPa)", modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
            }
            Spacer(modifier = Modifier.height(8.dp))
            NeuralInput(value = specimen.residualShearStress, onValueChange = { onSpecimenChanged(specimen.copy(residualShearStress = it)) }, label = "Residual (kPa) [Opt]", keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun DirectShearResultCard(result: DirectShearResult) {
    val df = remember { DecimalFormat("#.##") }
    DataPanel(title = stringResource(R.string.analysis_results)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Cohesion (c)", style = MaterialTheme.typography.bodySmall)
                Text("${df.format(result.peakCohesion)} kPa", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Friction (φ)", style = MaterialTheme.typography.bodySmall)
                Text("${df.format(result.peakFrictionAngle)}°", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            }
        }

        if (result.residualCohesion != 0.0 || result.residualFrictionAngle != 0.0) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            Text("Residual Parameters", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Cohesion (cr)", style = MaterialTheme.typography.bodySmall)
                    Text("${df.format(result.residualCohesion)} kPa", style = MaterialTheme.typography.titleMedium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Friction (φr)", style = MaterialTheme.typography.bodySmall)
                    Text("${df.format(result.residualFrictionAngle)}°", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@Composable
fun ShearStressChart(
    points: List<DirectShearSpecimenPoint>,
    peakLine: List<FloatPair>,
    residualLine: List<FloatPair>?
) {
    val validPoints = remember(points) {
        points.mapNotNull {
            val x = it.normalStress.toFloatOrNull()
            val y = it.peakShearStress.toFloatOrNull()
            if (x != null && y != null) FloatPair(x, y) else null
        }
    }

    if (validPoints.isEmpty()) return

    Card(modifier = Modifier.fillMaxWidth().height(300.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Mohr-Coulomb Envelope", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padding = 40f
                val width = size.width - padding * 2
                val height = size.height - padding * 2

                val maxX = (peakLine.maxOfOrNull { it.mc } ?: 100f).coerceAtLeast(validPoints.maxOfOrNull { it.mc } ?: 100f).coerceAtLeast(100f)
                val maxY = (peakLine.maxOfOrNull { it.dd } ?: 100f).coerceAtLeast(validPoints.maxOfOrNull { it.dd } ?: 100f).coerceAtLeast(100f)

                val scaleX = width / (maxX * 1.1f)
                val scaleY = height / (maxY * 1.1f)

                drawLine(Color.Black, Offset(padding, size.height - padding), Offset(size.width - padding, size.height - padding), strokeWidth = 2f)
                drawLine(Color.Black, Offset(padding, size.height - padding), Offset(padding, padding), strokeWidth = 2f)

                fun toOffset(x: Float, y: Float): Offset {
                    val px = padding + (x * scaleX)
                    val py = (size.height - padding) - (y * scaleY)
                    return Offset(px, py)
                }

                if (peakLine.size >= 2) {
                    drawLine(Color.Blue, toOffset(peakLine[0].mc, peakLine[0].dd), toOffset(peakLine[1].mc, peakLine[1].dd), strokeWidth = 4f)
                }
                residualLine?.let { if (it.size >= 2) drawLine(Color.Green, toOffset(it[0].mc, it[0].dd), toOffset(it[1].mc, it[1].dd), strokeWidth = 3f) }

                validPoints.forEach { p ->
                    drawCircle(Color.Red, radius = 8f, center = toOffset(p.mc, p.dd))
                    drawCircle(Color.White, radius = 4f, center = toOffset(p.mc, p.dd))
                }

                drawContext.canvas.nativeCanvas.apply {
                    val textPaint = android.graphics.Paint().apply { textSize = 30f; textAlign = android.graphics.Paint.Align.CENTER; color = Color.Black.toArgb() }
                    drawText("Normal Stress (kPa)", size.width / 2, size.height - 5f, textPaint)
                    save()
                    rotate(-90f, 15f, size.height / 2)
                    drawText("Shear Stress (kPa)", 15f, size.height / 2, textPaint)
                    restore()
                }
            }
        }
    }
}
