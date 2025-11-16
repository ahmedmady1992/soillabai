package com.example.soillab.fwd

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.R
import com.example.soillab.ui.components.TitledTextField
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FwdScreen(
    modifier: Modifier = Modifier,
    viewModel: FwdViewModel = viewModel(),
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.fwd_test)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.clearData() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear Data")
                    }
                    IconButton(onClick = { /* Save action */ }) {
                        Icon(Icons.Default.Save, contentDescription = "Save Report")
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = modifier
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // --- 1. إعدادات الاختبار ---
            item {
                Text(
                    text = "1. Test Setup",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TitledTextField(
                        modifier = Modifier.weight(1f),
                        title = "Load",
                        value = uiState.load,
                        onValueChange = { viewModel.onSetupChanged(load = it) },
                        unit = "kN"
                    )
                    TitledTextField(
                        modifier = Modifier.weight(1f),
                        title = "Plate Radius",
                        value = uiState.plateRadius,
                        onValueChange = { viewModel.onSetupChanged(radius = it) },
                        unit = "mm"
                    )
                }
            }

            // --- 2. رسم حوض الانحراف (Deflection Bowl) ---
            item {
                Button(
                    onClick = { viewModel.prepareChartData() },
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                ) {
                    Text("Plot Deflection Bowl")
                }
            }
            if (uiState.isCalculated && uiState.chartData.isNotEmpty()) {
                item {
                    Text(
                        text = "2. Deflection Bowl",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                    )
                }
                item {
                    DeflectionBowlChart(
                        data = uiState.chartData,
                        maxDeflection = uiState.maxDeflection,
                        maxDistance = uiState.maxDistance,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .padding(bottom = 16.dp)
                    )
                }
            }

            // --- 3. جدول قراءات المستشعرات ---
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = "3. Sensor Readings",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.addSensor() }) {
                        Icon(Icons.Default.AddCircle, contentDescription = "Add Sensor")
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Distance (mm)", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Text("Deflection (µm)", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(40.dp)) // For delete icon
                }
            }
            items(uiState.sensorReadings, key = { it.id }) { reading ->
                SensorReadingInputRow(
                    reading = reading,
                    onValueChange = { distance, deflection ->
                        viewModel.onReadingChanged(reading.id, distance, deflection)
                    },
                    onDelete = { viewModel.removeSensor(reading.id) }
                )
            }
        }
    }
}

@Composable
fun SensorReadingInputRow(
    reading: SensorReading,
    onValueChange: (String, String) -> Unit,
    onDelete: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = reading.distance,
            onValueChange = { onValueChange(it, reading.deflection) },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodySmall
        )
        OutlinedTextField(
            value = reading.deflection,
            onValueChange = { onValueChange(reading.distance, it) },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodySmall
        )
        IconButton(onClick = onDelete) {
            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Delete Reading")
        }
    }
}

@Composable
fun DeflectionBowlChart(
    data: List<Pair<Float, Float>>,
    maxDeflection: Float,
    maxDistance: Float,
    modifier: Modifier = Modifier
) {
    val padding = 40.dp.value
    val axisColor = MaterialTheme.colorScheme.onBackground
    val pathColor = MaterialTheme.colorScheme.primary
    val pointColor = MaterialTheme.colorScheme.secondary

    val df = DecimalFormat("#0")
    val labelPaint = android.graphics.Paint().apply {
        color = axisColor.toArgb()
        textSize = 12.sp.value
        textAlign = android.graphics.Paint.Align.RIGHT
    }

    Canvas(modifier = modifier) {
        val canvasWidth = size.width
        val canvasHeight = size.height
        val chartWidth = canvasWidth - (2 * padding)
        val chartHeight = canvasHeight - (2 * padding)

        // --- رسم المحاور ---
        // Y-axis (Deflection)
        drawLine(axisColor, Offset(padding, padding), Offset(padding, canvasHeight - padding), strokeWidth = 2f)
        // X-axis (Distance)
        drawLine(axisColor, Offset(padding, canvasHeight - padding), Offset(canvasWidth - padding, canvasHeight - padding), strokeWidth = 2f)

        // --- تسميات المحاور (Labels) ---
        // Y-axis labels
        drawContext.canvas.nativeCanvas.apply {
            drawText(df.format(maxDeflection), padding - 8, padding + 8, labelPaint)
            drawText("0", padding - 8, canvasHeight - padding, labelPaint)
            // X-axis labels
            labelPaint.textAlign = android.graphics.Paint.Align.CENTER
            drawText("0", padding, canvasHeight - padding + 30, labelPaint)
            drawText(df.format(maxDistance), canvasWidth - padding, canvasHeight - padding + 30, labelPaint)

            // Axis Titles
            labelPaint.textSize = 14.sp.value
            save()
            rotate(-90f)
            drawText("Deflection (µm)", -(canvasHeight/2), padding - 25, labelPaint)
            restore()
            drawText("Distance (mm)", canvasWidth/2, canvasHeight - padding + 60, labelPaint)

        }

        // --- رسم البيانات ---
        val path = Path()
        val points = mutableListOf<Offset>()

        data.forEachIndexed { index, pair ->
            val x = padding + (pair.first / maxDistance) * chartWidth
            val y = (canvasHeight - padding) - (pair.second / maxDeflection) * chartHeight

            val offset = Offset(x, y)
            points.add(offset)

            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }

        // رسم المنحنى
        drawPath(path, pathColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4f))

        // رسم النقاط
        points.forEach {
            drawCircle(pointColor, radius = 8f, center = it)
        }
    }
}