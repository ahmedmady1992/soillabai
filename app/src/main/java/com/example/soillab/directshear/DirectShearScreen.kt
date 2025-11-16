package com.example.soillab.directshear

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.FloatPair
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.ExpandableInfoCard
import com.example.soillab.ui.components.ReadOnlyTextField
import com.example.soillab.ui.components.TestInfoSection
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectShearScreen(
    viewModel: DirectShearViewModel = hiltViewModel(),
    onNavigateUp: () -> Unit
) {
    val reportState by viewModel.reportState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // للاستماع لرسائل الخطأ من الـ ViewModel
    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { msgId ->
            msgId?.let { snackbarHostState.showSnackbar("Message: $it") } // يفضل جلب النص من الموارد
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.direct_shear_test_astm_d3080)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.saveReport()
                        onNavigateUp()
                    }) {
                        Icon(Icons.Filled.Done, contentDescription = "Save")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.addSpecimen() },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Add Specimen") }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Test Info Section
            item {
                TestInfoSection(
                    info = reportState.testInfo,
                    onInfoChange = { viewModel.onTestInfoChanged(it) }
                )
            }

            // 2. Data Input Section
            item {
                DirectShearInputCard(
                    data = reportState.data,
                    onDataChanged = viewModel::onDataChanged,
                    onSpecimenChanged = viewModel::onSpecimenChanged,
                    onRemoveSpecimen = viewModel::removeSpecimen
                )
            }

            // 3. Calculate Button
            item {
                Button(
                    onClick = { viewModel.calculate() },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(stringResource(R.string.compute))
                }
            }

            // 4. Results Section & Chart
            reportState.result?.let { result ->
                item {
                    DirectShearResultCard(result = result)
                }
                item {
                    ShearStressChart(
                        points = reportState.data.specimens,
                        peakLine = result.peakRegressionPoints,
                        residualLine = result.residualRegressionPoints
                    )
                    Spacer(modifier = Modifier.height(80.dp)) // Space for FAB
                }
            }
        }
    }
}

@Composable
fun DirectShearInputCard(
    data: DirectShearData,
    onDataChanged: (DirectShearData) -> Unit,
    onSpecimenChanged: (Int, DirectShearSpecimenPoint) -> Unit,
    onRemoveSpecimen: (DirectShearSpecimenPoint) -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.sample_parameters),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = data.sampleDiameter,
                    onValueChange = { onDataChanged(data.copy(sampleDiameter = it)) },
                    label = { Text(stringResource(R.string.mr_sample_diameter)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = data.sampleHeight,
                    onValueChange = { onDataChanged(data.copy(sampleHeight = it)) },
                    label = { Text(stringResource(R.string.mr_sample_height)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Divider()
            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(R.string.specimen_data),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            data.specimens.forEachIndexed { index, specimen ->
                SpecimenInputRow(
                    index = index,
                    specimen = specimen,
                    onSpecimenChanged = { onSpecimenChanged(index, it) },
                    onRemoveSpecimen = { onRemoveSpecimen(specimen) },
                    canRemove = data.specimens.size > 1
                )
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
    Column(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), MaterialTheme.shapes.small)
            .padding(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "${stringResource(R.string.specimen)} ${index + 1}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.secondary
            )
            if (canRemove) {
                IconButton(onClick = onRemoveSpecimen, modifier = Modifier.size(24.dp)) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Remove",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = specimen.normalStress,
                onValueChange = { onSpecimenChanged(specimen.copy(normalStress = it)) },
                label = { Text("Normal (kPa)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            OutlinedTextField(
                value = specimen.peakShearStress,
                onValueChange = { onSpecimenChanged(specimen.copy(peakShearStress = it)) },
                label = { Text("Peak (kPa)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = specimen.residualShearStress,
            onValueChange = { onSpecimenChanged(specimen.copy(residualShearStress = it)) },
            label = { Text("Residual (kPa) [Opt]") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
    }
}

@Composable
fun DirectShearResultCard(result: DirectShearResult) {
    // استخدام remember لمنع إنشاء الكائن مع كل recomposition
    val df = remember { DecimalFormat("#.##") }

    ExpandableInfoCard(
        title = stringResource(R.string.analysis_results),
        initiallyExpanded = true
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            ResultRow(
                label1 = "Cohesion (c)", value1 = "${df.format(result.peakCohesion)} kPa",
                label2 = "Friction (φ)", value2 = "${df.format(result.peakFrictionAngle)}°"
            )

            if (result.residualCohesion != null && result.residualFrictionAngle != null) {
                Divider(modifier = Modifier.padding(vertical = 12.dp))
                Text("Residual Parameters", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                Spacer(modifier = Modifier.height(4.dp))
                ResultRow(
                    label1 = "Cohesion (cr)", value1 = "${df.format(result.residualCohesion)} kPa",
                    label2 = "Friction (φr)", value2 = "${df.format(result.residualFrictionAngle)}°"
                )
            }
        }
    }
}

@Composable
fun ResultRow(label1: String, value1: String, label2: String, value2: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label1, style = MaterialTheme.typography.bodySmall)
            Text(value1, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label2, style = MaterialTheme.typography.bodySmall)
            Text(value2, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

// --- Modern UI Component: Chart ---
@Composable
fun ShearStressChart(
    points: List<DirectShearSpecimenPoint>,
    peakLine: List<FloatPair>,
    residualLine: List<FloatPair>?
) {
    // إعداد البيانات للرسم
    val validPoints = remember(points) {
        points.mapNotNull {
            val x = it.normalStress.toFloatOrNull()
            val y = it.peakShearStress.toFloatOrNull()
            if (x != null && y != null) FloatPair(x, y) else null
        }
    }

    if (validPoints.isEmpty()) return

    ElevatedCard(
        modifier = Modifier.fillMaxWidth().height(300.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Mohr-Coulomb Envelope", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(8.dp))

            Canvas(modifier = Modifier.fillMaxSize()) {
                val padding = 40f
                val width = size.width - padding * 2
                val height = size.height - padding * 2

                // 1. تحديد المقاييس (Scaling)
                val maxX = (peakLine.maxOfOrNull { it.mc } ?: 100f).coerceAtLeast(validPoints.maxOfOrNull { it.mc } ?: 100f)
                val maxY = (peakLine.maxOfOrNull { it.dd } ?: 100f).coerceAtLeast(validPoints.maxOfOrNull { it.dd } ?: 100f)

                // 2. رسم المحاور
                drawLine(Color.Black, Offset(padding, size.height - padding), Offset(size.width - padding, size.height - padding), strokeWidth = 2f) // X-Axis
                drawLine(Color.Black, Offset(padding, size.height - padding), Offset(padding, padding), strokeWidth = 2f) // Y-Axis

                fun toOffset(x: Float, y: Float): Offset {
                    val px = padding + (x / maxX) * width
                    val py = (size.height - padding) - (y / maxY) * height
                    return Offset(px, py)
                }

                // 3. رسم خط الذروة (Peak Line)
                if (peakLine.isNotEmpty()) {
                    val start = toOffset(peakLine[0].mc, peakLine[0].dd)
                    val end = toOffset(peakLine[1].mc, peakLine[1].dd)
                    drawLine(Color.Blue, start, end, strokeWidth = 4f)
                }

                // 4. رسم النقاط (Points)
                validPoints.forEach { p ->
                    val center = toOffset(p.mc, p.dd)
                    drawCircle(Color.Red, radius = 8f, center = center)
                    drawCircle(Color.White, radius = 4f, center = center)
                }

                // تسمية المحاور (بسيط)
                drawContext.canvas.nativeCanvas.apply {
                    drawText("Normal Stress (kPa)", size.width / 2, size.height - 5f, android.graphics.Paint().apply { textSize = 30f; textAlign = android.graphics.Paint.Align.CENTER })
                }
            }
        }
    }
}