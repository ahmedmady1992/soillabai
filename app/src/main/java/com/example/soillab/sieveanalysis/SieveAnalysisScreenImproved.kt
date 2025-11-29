package com.example.soillab.sieveanalysis

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.data.Borehole
import com.example.soillab.project.BoreholeContextSelector
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.*
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SieveAnalysisScreenImproved(
    viewModel: SieveAnalysisViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val userMessage by viewModel.userMessage.collectAsState(initial = null)
    val pdfFile by viewModel.pdfFile.collectAsState() // 🟢 مراقبة حالة ملف PDF
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Show Toasts
    LaunchedEffect(userMessage) {
        userMessage?.let {
            android.widget.Toast.makeText(context, context.getString(it), android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    // 🟢 كود فتح ملف PDF عند الجاهزية
    LaunchedEffect(pdfFile) {
        pdfFile?.let { file ->
            try {
                // استخدام FileProvider لإنشاء URI آمن
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    file
                )

                // إنشاء Intent لفتح الملف
                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }

                context.startActivity(intent)
                viewModel.onPdfOpened() // إعادة تعيين الحالة
            } catch (e: Exception) {
                e.printStackTrace()
                android.widget.Toast.makeText(context, "Error opening PDF or no viewer installed.", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    var showBoreholeSelector by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        viewModel.onRequestBoreholeLink.collect { showBoreholeSelector = true }
    }

    if (showBoreholeSelector) {
        ModalBottomSheet(
            onDismissRequest = { showBoreholeSelector = false },
            sheetState = sheetState
        ) {
            BoreholeContextSelector(
                viewModel = projectViewModel,
                sheetState = sheetState,
                onDismiss = { showBoreholeSelector = false },
                onBoreholeSelected = { _, borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false },
                onBoreholeCreated = { borehole -> viewModel.onBoreholeSelected(borehole); showBoreholeSelector = false }
            )
        }
    }

    if (uiState.showingCustomSpecDialog) {
        CustomSpecDialog(
            sieves = uiState.sieves.filter { it.opening > 0 },
            onDismiss = { viewModel.showCustomSpecDialog(false) },
            onSave = { name, limits -> viewModel.saveCustomSpec(name, limits) }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Sieve Analysis", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onNavigateBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Back") } },
                actions = {
                    var menuExpanded by remember { mutableStateOf(false) }
                    IconButton(onClick = { menuExpanded = true }) { Icon(Icons.Default.MoreVert, contentDescription = "Options") }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }, modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                        DropdownMenuItem(text = { Text("Load Example Data") }, onClick = { viewModel.loadExampleData(); menuExpanded = false }, leadingIcon = { Icon(Icons.Default.Science, null) })
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp))
            )
        },
        bottomBar = {
            Surface(tonalElevation = 8.dp, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp).navigationBarsPadding().height(56.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (uiState.result == null) {
                        Button(onClick = { viewModel.calculate() }, modifier = Modifier.fillMaxSize(), enabled = !uiState.isLoading, shape = RoundedCornerShape(12.dp)) {
                            if (uiState.isLoading) { CircularProgressIndicator(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp); Spacer(Modifier.width(12.dp)); Text("Calculating...") } else { Icon(Icons.Default.Calculate, null); Spacer(Modifier.width(8.dp)); Text("CALCULATE RESULTS", fontWeight = FontWeight.Bold) }
                        }
                    } else {
                        OutlinedButton(onClick = { viewModel.calculate() }, modifier = Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(12.dp)) { Icon(Icons.Default.Refresh, null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(4.dp)); Text("Update") }
                        Button(onClick = { viewModel.saveReport() }, modifier = Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(12.dp)) { Icon(Icons.Default.Save, null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(4.dp)); Text("Save") }
                        FilledTonalIconButton(onClick = { viewModel.exportReport() }, modifier = Modifier.fillMaxHeight().aspectRatio(1f), shape = RoundedCornerShape(12.dp)) { if (viewModel.isGeneratingPdf.collectAsState().value) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) else Icon(Icons.Default.PictureAsPdf, "Export PDF") }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues).fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(scrollState).padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            BoreholeHeader(borehole = uiState.selectedBorehole, onLinkClick = { showBoreholeSelector = true }, onUnlinkClick = { viewModel.onBoreholeUnlink() })

            OutlinedCard(colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Test Parameters", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SampleType.values().forEach { type ->
                                InputChip(selected = uiState.sampleType == type, onClick = { viewModel.onSampleTypeChange(type) }, label = { Text(stringResource(type.displayNameResId)) }, modifier = Modifier.padding(start = 4.dp), colors = InputChipDefaults.inputChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer, selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer), border = null)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(value = uiState.parameters.initialWeight, onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(initialWeight = it)) }, label = { Text("Dry Mass (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp))
                        FilterChip(selected = uiState.parameters.isWashed, onClick = { viewModel.onParamsChange(uiState.parameters.copy(isWashed = !uiState.parameters.isWashed)) }, label = { Text("Washed") }, leadingIcon = { if(uiState.parameters.isWashed) Icon(Icons.Default.Check, null) }, modifier = Modifier.height(56.dp).align(Alignment.CenterVertically))
                    }
                    AnimatedVisibility(visible = uiState.parameters.isWashed) {
                        OutlinedTextField(value = uiState.parameters.dryWeightAfterWash, onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(dryWeightAfterWash = it)) }, label = { Text("Dry Mass After Wash (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().padding(top = 12.dp), shape = RoundedCornerShape(8.dp))
                    }
                    if (uiState.sampleType == SampleType.SOIL) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(value = uiState.parameters.liquidLimit, onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(liquidLimit = it)) }, label = { Text("Liquid Limit") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp))
                            OutlinedTextField(value = uiState.parameters.plasticLimit, onValueChange = { viewModel.onParamsChange(uiState.parameters.copy(plasticLimit = it)) }, label = { Text("Plastic Limit") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp))
                        }
                    }
                }
            }

            Card(elevation = CardDefaults.cardElevation(defaultElevation = 2.dp), shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column {
                    Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Sieve", Modifier.weight(0.9f), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                        Row(Modifier.weight(2f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            val isCum = uiState.parameters.weighingMethod == WeighingMethod.CUMULATIVE
                            Text(if(isCum) "Cumulative Input" else "Individual Input", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.width(8.dp))
                            Switch(checked = isCum, onCheckedChange = { viewModel.toggleWeighingMethod(it) }, modifier = Modifier.scale(0.7f).height(30.dp))
                        }
                        Text("Pass %", Modifier.weight(0.6f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    }
                    Divider(color = MaterialTheme.colorScheme.outlineVariant)
                    uiState.sieves.forEachIndexed { index, sieve ->
                        SieveRowItemSingleInput(sieve = sieve, onUpdate = { viewModel.updateSieveWeights(index, it) })
                        if (index < uiState.sieves.lastIndex) Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }

            AnimatedVisibility(visible = uiState.result?.validationWarnings?.isNotEmpty() == true) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), shape = RoundedCornerShape(8.dp)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Quality Checks", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                            uiState.result?.validationWarnings?.forEach { warning -> Text("• $warning", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer) }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = uiState.result != null, enter = fadeIn() + expandVertically()) {
                uiState.result?.let { result ->
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        SpecificationSelector(selectedSpec = uiState.selectedSpec, customSpecs = uiState.customSpecs, onSpecSelected = { spec -> viewModel.updateSpec(spec) }, onCreateCustom = { viewModel.showCustomSpecDialog(true) })
                        OutlinedCard(colors = CardDefaults.outlinedCardColors(containerColor = Color.White), shape = RoundedCornerShape(12.dp)) {
                            Column {
                                Text("Gradation Curve", modifier = Modifier.padding(top = 16.dp, start = 16.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Box(Modifier.height(300.dp).fillMaxWidth()) { GradationChart(result.sieves, uiState.selectedSpec, result.d10, result.d30, result.d60) }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Card(modifier = Modifier.weight(1.5f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                                Column(Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Category, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer); Spacer(Modifier.width(8.dp)); Text("Classification", style = MaterialTheme.typography.labelLarge) }
                                    Spacer(Modifier.height(8.dp))
                                    ResultItem("AASHTO", "${result.classification?.aashto?.groupName} (${result.classification?.aashto?.groupIndex})")
                                    Spacer(Modifier.height(4.dp))
                                    ResultItem("USCS", "${result.classification?.uscs?.groupSymbol} - ${result.classification?.uscs?.groupName}")
                                }
                            }
                            Card(modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text("Composition", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                    Spacer(Modifier.height(8.dp))
                                    Text("Gravel: ${String.format("%.1f%%", result.percentGravel)}", style = MaterialTheme.typography.bodySmall)
                                    Text("Sand: ${String.format("%.1f%%", result.percentSand)}", style = MaterialTheme.typography.bodySmall)
                                    Text("Fines: ${String.format("%.1f%%", result.percentFines)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(80.dp))
        }
    }
}

@Composable
fun SieveRowItemSingleInput(sieve: Sieve, onUpdate: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(0.9f)) {
            Text(sieve.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text("${sieve.opening} mm", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        CompactDecimalField(value = sieve.retainedWeight, placeholder = "Weight", onValueChange = onUpdate, modifier = Modifier.weight(1.5f))
        Text(text = String.format(Locale.US, "%.1f", sieve.percentPassing), modifier = Modifier.weight(0.6f), textAlign = TextAlign.End, fontWeight = FontWeight.Bold, color = if (sieve.percentPassing > 0) MaterialTheme.colorScheme.primary else Color.Gray, fontSize = 14.sp)
    }
}

@Composable
fun BoreholeHeader(borehole: Borehole?, onLinkClick: () -> Unit, onUnlinkClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painter = painterResource(id = R.drawable.ic_launcher_foreground), contentDescription = null, modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp)).padding(4.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Project Source", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = borehole?.let { "${it.projectId} / ${it.name}" } ?: "Not Linked", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
            if (borehole == null) { TextButton(onClick = onLinkClick) { Icon(Icons.Default.Link, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Link") } } else { IconButton(onClick = onUnlinkClick) { Icon(Icons.Default.LinkOff, null, tint = MaterialTheme.colorScheme.error) } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpecificationSelector(selectedSpec: SieveSpecification?, customSpecs: List<SieveSpecification>, onSpecSelected: (SieveSpecification?) -> Unit, onCreateCustom: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val allSpecs = listOf(
        SieveSpecification("1", "AASHTO M147 Grade A", listOf(SieveSpecLimit(25.0, 100f, 100f), SieveSpecLimit(9.5, 30f, 65f), SieveSpecLimit(4.75, 25f, 55f), SieveSpecLimit(2.0, 15f, 40f), SieveSpecLimit(0.425, 8f, 20f), SieveSpecLimit(0.075, 2f, 8f))),
        SieveSpecification("2", "AASHTO M147 Grade B", emptyList())
    ) + customSpecs
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(value = selectedSpec?.name ?: "Select Specification Limit (Optional)", onValueChange = {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = MaterialTheme.colorScheme.secondary, focusedLabelColor = MaterialTheme.colorScheme.secondary))
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("None") }, onClick = { onSpecSelected(null); expanded = false })
            allSpecs.forEach { spec -> DropdownMenuItem(text = { Text(spec.name) }, onClick = { onSpecSelected(spec); expanded = false }) }
            Divider()
            DropdownMenuItem(text = { Text("Create Custom...", color = MaterialTheme.colorScheme.primary) }, onClick = { onCreateCustom(); expanded = false }, leadingIcon = { Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary) })
        }
    }
}

@Composable
fun ResultItem(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun CompactDecimalField(value: String, placeholder: String, onValueChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, modifier = modifier.height(48.dp), singleLine = true,
        placeholder = { Text(placeholder, fontSize = 10.sp, color = Color.LightGray) },
        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        shape = RoundedCornerShape(8.dp)
    )
}

@Composable
fun CustomSpecDialog(sieves: List<Sieve>, onDismiss: () -> Unit, onSave: (String, List<SieveSpecLimit>) -> Unit) {
    var name by remember { mutableStateOf("") }
    val limitsState = remember { mutableStateMapOf<Double, Pair<String, String>>() }
    Dialog(onDismissRequest = onDismiss) {
        Card(modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(16.dp)) {
                Text("New Specification", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold); Spacer(Modifier.height(16.dp))
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Specification Name") }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(8.dp))
                Spacer(Modifier.height(12.dp)); Text("Limits (% Passing):", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium); Divider(Modifier.padding(vertical = 8.dp))
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    sieves.forEach { sieve ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(sieve.name, Modifier.width(60.dp), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            val current = limitsState[sieve.opening] ?: ("" to "")
                            OutlinedTextField(value = current.first, onValueChange = { limitsState[sieve.opening] = it to current.second }, placeholder = { Text("Min") }, modifier = Modifier.weight(1f).padding(end = 4.dp), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center), shape = RoundedCornerShape(8.dp))
                            OutlinedTextField(value = current.second, onValueChange = { limitsState[sieve.opening] = current.first to it }, placeholder = { Text("Max") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.Center), shape = RoundedCornerShape(8.dp))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Button(onClick = {
                        val limits = limitsState.mapNotNull { (size, pair) ->
                            val min = pair.first.toFloatOrNull(); val max = pair.second.toFloatOrNull()
                            if (min != null || max != null) SieveSpecLimit(size, min ?: 0f, max ?: 100f) else null
                        }
                        onSave(name, limits)
                    }, enabled = name.isNotEmpty()) { Text("Save Spec") }
                }
            }
        }
    }
}

@Composable
fun GradationChart(sieves: List<Sieve>, spec: SieveSpecification?, d10: Double?, d30: Double?, d60: Double?) {
    val context = LocalContext.current
    val primaryColor = MaterialTheme.colorScheme.primary.toArgb()
    val surfaceColor = Color.Black.toArgb()
    AndroidView(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        factory = { ctx ->
            LineChart(ctx).apply {
                description.isEnabled = false; setTouchEnabled(true); setPinchZoom(true); setBackgroundColor(android.graphics.Color.WHITE)
                xAxis.apply { position = XAxis.XAxisPosition.BOTTOM; textColor = surfaceColor; setDrawGridLines(true); enableGridDashedLine(10f, 10f, 0f); valueFormatter = object : ValueFormatter() { override fun getFormattedValue(value: Float): String { val actualSize = 10.0.pow(value.toDouble()); return if (actualSize >= 1) String.format("%.0f", actualSize) else String.format("%.2f", actualSize) } }; axisMinimum = -2f; axisMaximum = 2.3f }
                axisLeft.apply { textColor = surfaceColor; axisMinimum = 0f; axisMaximum = 100f; setDrawGridLines(true) }; axisRight.isEnabled = false; legend.isEnabled = true
            }
        },
        update = { chart ->
            chart.xAxis.removeAllLimitLines()
            listOfNotNull(d10?.let { "D10" to it }, d30?.let { "D30" to it }, d60?.let { "D60" to it }).forEach { (label, value) ->
                val ll = LimitLine(log10(value).toFloat(), "$label"); ll.lineColor = android.graphics.Color.BLUE; ll.lineWidth = 1f; ll.enableDashedLine(10f, 10f, 0f); ll.labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP; ll.textSize = 8f; chart.xAxis.addLimitLine(ll)
            }

            // 🔥 FIX: Filter out empty fields to ensure smooth curve
            val entries = sieves
                .filter { it.opening > 0.001 && it.retainedWeight.isNotBlank() } // ✅ استبعاد الحقول الفارغة
                .map { Entry(log10(it.opening).toFloat(), it.percentPassing.toFloat()) }
                .sortedBy { it.x }

            val dataSet = LineDataSet(entries, "Gradation").apply { color = primaryColor; setCircleColor(primaryColor); lineWidth = 2.5f; circleRadius = 3.5f; mode = LineDataSet.Mode.CUBIC_BEZIER; setDrawValues(false); setDrawCircles(true); setDrawCircleHole(false) }
            val dataSets = mutableListOf<ILineDataSet>(dataSet)
            spec?.limits?.let { limits ->
                val minEntries = limits.map { Entry(log10(it.sieveOpening).toFloat(), it.minPassing) }.sortedBy { it.x }
                val maxEntries = limits.map { Entry(log10(it.sieveOpening).toFloat(), it.maxPassing) }.sortedBy { it.x }
                val minSet = LineDataSet(minEntries, "Min Spec").apply { color = android.graphics.Color.RED; lineWidth = 1.5f; enableDashedLine(15f, 10f, 0f); setDrawCircles(false); setDrawValues(false) }
                val maxSet = LineDataSet(maxEntries, "Max Spec").apply { color = android.graphics.Color.RED; lineWidth = 1.5f; enableDashedLine(15f, 10f, 0f); setDrawCircles(false); setDrawValues(false) }
                dataSets.add(minSet); dataSets.add(maxSet)
            }
            chart.data = LineData(dataSets); chart.invalidate()
        }
    )
}