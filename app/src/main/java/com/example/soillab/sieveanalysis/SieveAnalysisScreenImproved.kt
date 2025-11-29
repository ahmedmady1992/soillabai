package com.example.soillab.sieveanalysis

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * واجهة اختبار التدرج الحبيبي المطورة - SoilMaster Pro
 * المهندس أحمد: تم دمج جميع الخصائص الهندسية مع واجهة مستخدم تفاعلية وقوية.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SieveAnalysisScreenImproved(
    viewModel: SieveAnalysisViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // الاستماع لرسائل المستخدم (Toasts)
    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    var isExporting by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Sieve Analysis", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { viewModel.saveReport() }) { Icon(Icons.Default.Save, contentDescription = "Save") }
                    IconButton(onClick = {
                        isExporting = true
                        viewModel.exportToPdf(
                            onComplete = { uri ->
                                isExporting = false
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "application/pdf")
                                    flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                                }
                                // محاولة فتح ملف PDF مباشرة
                                try {
                                    context.startActivity(Intent.createChooser(intent, "Open Report"))
                                } catch (e: Exception) {
                                    Toast.makeText(context, "No PDF Viewer found", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onError = { error ->
                                isExporting = false
                                Toast.makeText(context, error, Toast.LENGTH_LONG).show()
                            }
                        )
                    }, enabled = !isExporting) {
                        if (isExporting) CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary)
                        else Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // 1. Borehole Information
            item {
                val selectedBorehole = state.selectedBorehole
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Project / Borehole", style = MaterialTheme.typography.labelMedium)
                            Text(text = selectedBorehole?.name ?: "Not Linked", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Button(onClick = { viewModel.requestBoreholeLink() }) { Text(if (selectedBorehole == null) "Link" else "Change") }
                    }
                }
            }

            // 2. Test Configuration
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Test Configuration", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Text("Sample Type:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = state.parameters.sampleType == SampleType.SOIL, onClick = { viewModel.onSampleTypeChanged(SampleType.SOIL) })
                            Text("Soil", modifier = Modifier.padding(end = 16.dp))
                            RadioButton(selected = state.parameters.sampleType == SampleType.AGGREGATE, onClick = { viewModel.onSampleTypeChanged(SampleType.AGGREGATE) })
                            Text("Aggregate")
                        }
                        Divider(Modifier.padding(vertical = 8.dp))
                        Text("Weighing Method:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = state.parameters.weighingMethod == WeighingMethod.INDIVIDUAL, onClick = { viewModel.onParameterChange(state.parameters.copy(weighingMethod = WeighingMethod.INDIVIDUAL)) })
                            Text("Individual", modifier = Modifier.padding(end = 16.dp))
                            RadioButton(selected = state.parameters.weighingMethod == WeighingMethod.CUMULATIVE, onClick = { viewModel.onParameterChange(state.parameters.copy(weighingMethod = WeighingMethod.CUMULATIVE)) })
                            Text("Cumulative")
                        }
                    }
                }
            }

            // 3. Sample Parameters
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Sample Information", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.parameters.initialWeight,
                            onValueChange = { viewModel.onParameterChange(state.parameters.copy(initialWeight = it)) },
                            label = { Text("Total Dry Weight (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(), singleLine = true
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                            Checkbox(checked = state.parameters.isWashed, onCheckedChange = { viewModel.onParameterChange(state.parameters.copy(isWashed = it)) })
                            Text("Washed Sample (ASTM C117)?")
                        }
                        if (state.parameters.isWashed) {
                            OutlinedTextField(
                                value = state.parameters.dryWeightAfterWash,
                                onValueChange = { viewModel.onParameterChange(state.parameters.copy(dryWeightAfterWash = it)) },
                                label = { Text("Dry Weight After Wash (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(), singleLine = true
                            )
                        }
                    }
                }
            }

            // 4. Atterberg Limits (For Classification)
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Atterberg Limits (For Classification)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = state.parameters.liquidLimit,
                                onValueChange = { viewModel.onParameterChange(state.parameters.copy(liquidLimit = it)) },
                                label = { Text("Liquid Limit (LL)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f), singleLine = true
                            )
                            OutlinedTextField(
                                value = state.parameters.plasticLimit,
                                onValueChange = { viewModel.onParameterChange(state.parameters.copy(plasticLimit = it)) },
                                label = { Text("Plastic Limit (PL)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f), singleLine = true
                            )
                        }
                    }
                }
            }

            // 5. Specification Selection
            item {
                var expanded by remember { mutableStateOf(false) }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Specification / Limits", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                            OutlinedTextField(
                                value = state.selectedSpec?.name ?: "None (General Analysis)",
                                onValueChange = {}, readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                DropdownMenuItem(text = { Text("None") }, onClick = { viewModel.onSpecSelected(null); expanded = false })
                                state.availableSpecs.forEach { spec ->
                                    DropdownMenuItem(text = { Text(spec.name) }, onClick = { viewModel.onSpecSelected(spec); expanded = false })
                                }
                            }
                        }
                    }
                }
            }

            // 6. Sieve Readings Input
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Sieve Readings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { viewModel.loadExampleData() }) { Text("Load Example") }
                }
            }

            items(state.sieves) { sieve ->
                SieveRowItem(sieve, state.parameters.weighingMethod, onWeightChange = { viewModel.onSieveWeightChange(sieve.id, it) })
            }

            item {
                Button(onClick = { viewModel.addSieve("New Sieve", 0.0) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Custom Sieve")
                }
            }

            // =========================
            // 7. Results Section (Graphs & Classification)
            // =========================
            if (state.result != null) {
                val result = state.result!!
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Divider(thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Analysis Results", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }

                // Classification Card (USCS + AASHTO)
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = if (result.isPassingQualityControl) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer)) {
                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                            Text("Soil Classification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))

                            // USCS
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("USCS:", fontWeight = FontWeight.SemiBold)
                                Text("${result.classification?.uscs?.groupSymbol} - ${result.classification?.uscs?.groupNameFallback}", fontWeight = FontWeight.Bold)
                            }

                            // AASHTO
                            Divider(Modifier.padding(vertical = 4.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("AASHTO:", fontWeight = FontWeight.SemiBold)
                                val gi = result.classification?.aashto?.groupIndex?.roundToInt() ?: 0
                                Text("${result.classification?.aashto?.groupName} ($gi)", fontWeight = FontWeight.Bold)
                            }

                            if (!result.isPassingQualityControl) {
                                Spacer(Modifier.height(8.dp))
                                Text("⚠️ Check Error > 0.3% (${String.format("%.2f", result.errorPercent)}%)", color = MaterialTheme.colorScheme.onErrorContainer, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // The Professional Graph
                item {
                    Card(modifier = Modifier.fillMaxWidth().height(350.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            SieveGraphProfessional(state.sieves, state.selectedSpec)
                        }
                    }
                }

                // Components Summary (Gravel, Sand, Fines)
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryCard("Gravel", result.percentGravel, MaterialTheme.colorScheme.tertiaryContainer, Modifier.weight(1f))
                        SummaryCard("Sand", result.percentSand, MaterialTheme.colorScheme.secondaryContainer, Modifier.weight(1f))
                        SummaryCard("Fines", result.percentFines, MaterialTheme.colorScheme.errorContainer, Modifier.weight(1f))
                    }
                }

                // Engineering Parameters (D10, D30, Cu, Cc)
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Engineering Parameters", fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                ParamColumn("D10", result.d10, "mm")
                                ParamColumn("D30", result.d30, "mm")
                                ParamColumn("D60", result.d60, "mm")
                                ParamColumn("Cu", result.cu, "")
                                ParamColumn("Cc", result.cc, "")
                            }
                            if (result.finenessModulus != null) {
                                Divider(Modifier.padding(vertical = 8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Fineness Modulus (FM)", style = MaterialTheme.typography.bodyMedium)
                                    Text(String.format("%.2f", result.finenessModulus), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Specification Check Result
                if(state.selectedSpec != null && result.specCheck != null) {
                    item {
                        val isPassing = result.specCheck.isPassing
                        Card(colors = CardDefaults.cardColors(containerColor = if(isPassing) Color(0xFFE8F5E9) else Color(0xFFFFEBEE))) {
                            Column(Modifier.padding(16.dp).fillMaxWidth()) {
                                Text(if(isPassing) "✅ Meets Specifications" else "❌ Failed Specifications", fontWeight = FontWeight.Bold, color = if(isPassing) Color(0xFF2E7D32) else Color(0xFFC62828))
                                if(!isPassing) {
                                    result.specCheck.failedSieves.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = Color(0xFFC62828)) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// 🟢 Helper Components

@Composable
fun SieveRowItem(sieve: Sieve, method: WeighingMethod, onWeightChange: (String) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1.2f)) {
                Text(sieve.name, fontWeight = FontWeight.Bold)
                if(!sieve.isPan) Text("${sieve.sizeMm} mm", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            OutlinedTextField(
                value = sieve.retainedWeight,
                onValueChange = onWeightChange,
                modifier = Modifier.weight(1f),
                label = { Text(if (method == WeighingMethod.CUMULATIVE) "Cumul. (g)" else "Retained (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp), horizontalAlignment = Alignment.End) {
                Text("Passing", style = MaterialTheme.typography.labelSmall)
                Text(
                    text = "${String.format("%.1f", sieve.percentPassing)}%",
                    fontWeight = FontWeight.Bold,
                    color = if (sieve.percentPassing < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun SummaryCard(title: String, value: Double, color: Color, modifier: Modifier = Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = color), modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text("${String.format("%.1f", value)}%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ParamColumn(label: String, value: Double?, unit: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        Text(if (value != null) String.format("%.2f", value) else "-", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        if (unit.isNotEmpty()) Text(unit, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp)
    }
}

@Composable
fun SieveGraphProfessional(sieves: List<Sieve>, spec: SieveSpecification?) {
    // 🔥 FILTER: Only plot sieves that have data and exist
    val validPoints = sieves.filter {
        !it.isPan &&
                it.retainedWeight.isNotEmpty() &&
                it.sizeMm > 0
    }.sortedByDescending { it.sizeMm }

    Canvas(modifier = Modifier.fillMaxSize().padding(top = 20.dp, bottom = 20.dp, start = 10.dp, end = 10.dp)) {
        val w = size.width
        val h = size.height
        val paddingLeft = 60f
        val paddingBottom = 60f
        val graphW = w - paddingLeft
        val graphH = h - paddingBottom
        val maxLog = 2.0 // 100 mm
        val minLog = -2.0 // 0.01 mm
        val logRange = maxLog - minLog

        fun getX(sizeMm: Double): Float {
            if (sizeMm <= 0.01) return paddingLeft + graphW
            val logVal = log10(sizeMm)
            val fraction = (logVal - minLog) / logRange
            return paddingLeft + graphW * (1 - fraction.toFloat())
        }
        fun getY(percent: Double): Float = (graphH * (1 - (percent / 100.0))).toFloat()

        val textPaint = android.graphics.Paint().apply { color = android.graphics.Color.DKGRAY; textSize = 24f; textAlign = android.graphics.Paint.Align.CENTER }

        // Grid Lines (Major)
        val majorTicks = listOf(100.0, 10.0, 1.0, 0.1, 0.01)
        majorTicks.forEach { tick ->
            val x = getX(tick)
            drawLine(Color.LightGray.copy(alpha = 0.5f), Offset(x, 0f), Offset(x, graphH), 2f)
            drawContext.canvas.nativeCanvas.drawText(if(tick >= 1) tick.toInt().toString() else tick.toString(), x, graphH + 40f, textPaint)
        }
        // Grid Lines (Minor)
        for (i in -2 until 2) {
            val base = 10.0.pow(i)
            for (j in 2..9) {
                drawLine(Color.LightGray.copy(alpha = 0.2f), Offset(getX(base * j), 0f), Offset(getX(base * j), graphH), 1f)
            }
        }
        // Horizontal Lines
        for (i in 0..100 step 20) {
            val y = getY(i.toDouble())
            drawLine(Color.LightGray.copy(alpha = 0.5f), Offset(paddingLeft, y), Offset(w, y), 2f)
            drawContext.canvas.nativeCanvas.drawText(i.toString(), paddingLeft - 30f, y + 10f, textPaint)
        }
        // Border
        drawRect(Color.Black, topLeft = Offset(paddingLeft, 0f), size = androidx.compose.ui.geometry.Size(graphW, graphH), style = Stroke(3f))

        // Draw Specification Bounds
        spec?.limits?.let { limits ->
            val minPath = Path()
            val maxPath = Path()
            val sortedLimits = limits.sortedByDescending { it.sizeMm }
            if (sortedLimits.isNotEmpty()) {
                maxPath.moveTo(getX(sortedLimits.first().sizeMm), getY(sortedLimits.first().maxPassing))
                sortedLimits.forEach { limit -> maxPath.lineTo(getX(limit.sizeMm), getY(limit.maxPassing)) }

                minPath.moveTo(getX(sortedLimits.last().sizeMm), getY(sortedLimits.last().minPassing))
                sortedLimits.reversed().forEach { limit -> minPath.lineTo(getX(limit.sizeMm), getY(limit.minPassing)) }

                drawPath(maxPath, Color.Red.copy(alpha = 0.5f), style = Stroke(3f))
                drawPath(minPath, Color.Red.copy(alpha = 0.5f), style = Stroke(3f))
            }
        }

        // Draw Actual Curve
        if (validPoints.isNotEmpty()) {
            val path = Path()
            validPoints.forEachIndexed { index, sieve ->
                val x = getX(sieve.sizeMm)
                val y = getY(sieve.percentPassing)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                drawCircle(Color(0xFF1976D2), 8f, Offset(x, y))
            }
            drawPath(path, Color(0xFF1976D2), style = Stroke(5f))
        }
    }
}