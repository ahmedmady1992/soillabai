package com.example.soillab.asphalt.jmf

import android.app.Activity
import android.widget.Toast
import com.example.soillab.util.RewardedAdManager
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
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
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.R
import com.example.soillab.asphalt.common.JmfGradationPoint
import com.example.soillab.ui.components.*
import com.example.soillab.util.FileOpener
import androidx.compose.ui.viewinterop.AndroidView
import com.example.soillab.asphalt.common.ResultItemRow
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.ValueFormatter
import java.util.Locale
import kotlin.math.pow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MixDesignScreen(
    viewModel: MixDesignViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val tabs = listOf(
        Triple(stringResource(R.string.info_tab), Icons.Default.Settings, 0),
        Triple(stringResource(R.string.data_tab), Icons.Default.TableChart, 1),
        Triple(stringResource(R.string.results_tab), Icons.Default.Assessment, 2)
    )

    LaunchedEffect(Unit) {
        viewModel.userMessage.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.surface)) {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(R.string.jmf_library_title), fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.asphalt_tech_hub), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                    },
                    actions = {
                        Box(contentAlignment = Alignment.Center) {
                            IconButton(
                                onClick = { 
                                    val activity = context as? Activity
                                    activity?.let { act ->
                                        RewardedAdManager.showAd(act) {
                                            viewModel.exportPdf(act) { uri ->
                                                uri?.let { FileOpener.openFile(context, it) }
                                            }
                                        }
                                    }
                                },
                                enabled = !uiState.isExporting
                            ) { 
                                Icon(Icons.Default.PictureAsPdf, null) 
                            }
                            if (uiState.isExporting) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            }
                        }
                        IconButton(onClick = { viewModel.saveJmf() }) { Icon(Icons.Default.Save, null) }
                    }
                )
                
                SecondaryTabRow(
                    selectedTabIndex = uiState.selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    divider = {}
                ) {
                    tabs.forEach { (title, icon, index) ->
                        Tab(
                            selected = uiState.selectedTab == index,
                            onClick = { viewModel.onTabSelected(index) },
                            text = { Text(title, fontSize = 11.sp) },
                            icon = { Icon(icon, null, modifier = Modifier.size(18.dp)) }
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            AnimatedContent(
                targetState = uiState.selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "TabTransition"
            ) { targetTab ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (targetTab) {
                        0 -> JmfInfoTab(uiState, viewModel)
                        1 -> JmfGradationTab(uiState, viewModel)
                        2 -> JmfSummaryTab(uiState)
                    }
                }
            }
        }
    }
}

@Composable
fun JmfInfoTab(uiState: JmfUiState, viewModel: MixDesignViewModel) {
    SectionCard(title = stringResource(R.string.jmf_setup), icon = Icons.Default.Info) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = uiState.name, onValueChange = viewModel::onNameChange, label = stringResource(R.string.mix_name))
            NeuralInput(value = uiState.mixType, onValueChange = viewModel::onMixTypeChange, label = stringResource(R.string.mix_type_class))
        }
    }

    SectionCard(title = stringResource(R.string.design_targets), icon = Icons.Default.Science) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NeuralInput(value = uiState.targetAc, onValueChange = viewModel::onAcChange, label = stringResource(R.string.target_ac_pct), keyboardType = KeyboardType.Decimal)
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
            NeuralInput(value = uiState.gsb, onValueChange = viewModel::onGsbChange, label = "Bulk Gsb", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.gsa, onValueChange = viewModel::onGsaChange, label = "Apparent Gsa", keyboardType = KeyboardType.Decimal)
            NeuralInput(value = uiState.bitumenGs, onValueChange = viewModel::onBitumenGsChange, label = "Bitumen Gs", keyboardType = KeyboardType.Decimal)
        }
    }
}

@Composable
fun JmfGradationTab(uiState: JmfUiState, viewModel: MixDesignViewModel) {
    SectionCard(title = stringResource(R.string.gradation_spec), icon = Icons.Default.LinearScale) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            uiState.gradation.forEach { point ->
                GradationPointRow(
                    point = point,
                    onUpdate = { viewModel.updateGradationPoint(point, it) },
                    onDelete = { viewModel.removeGradationPoint(point) }
                )
            }
            
            Button(
                onClick = { viewModel.addGradationPoint("New Sieve", 4.75) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
            ) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.add_sieve_btn))
            }
        }
    }
}

@Composable
fun GradationPointRow(
    point: JmfGradationPoint,
    onUpdate: (JmfGradationPoint) -> Unit,
    onDelete: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NeuralInput(value = point.sieveName, onValueChange = { onUpdate(point.copy(sieveName = it)) }, label = stringResource(R.string.sieve_header_name), modifier = Modifier.weight(1.5f))
        NeuralInput(value = point.targetPassing.toString(), onValueChange = { onUpdate(point.copy(targetPassing = it.toDoubleOrNull() ?: 0.0)) }, label = stringResource(R.string.pass_pct_col), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        NeuralInput(value = point.minLimit.toString(), onValueChange = { onUpdate(point.copy(minLimit = it.toDoubleOrNull() ?: 0.0)) }, label = stringResource(R.string.lower_limit_label), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        NeuralInput(value = point.maxLimit.toString(), onValueChange = { onUpdate(point.copy(maxLimit = it.toDoubleOrNull() ?: 0.0)) }, label = stringResource(R.string.upper_limit_label), modifier = Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
        IconButton(onClick = onDelete) { Icon(Icons.Default.Close, null, tint = Color.Gray, modifier = Modifier.size(16.dp)) }
    }
}

@Composable
fun JmfSummaryTab(uiState: JmfUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionCard(title = "Gradation Analysis (0.45 Power Curve)", icon = Icons.Default.StackedLineChart) {
            Box(Modifier.fillMaxWidth().height(300.dp).padding(8.dp)) {
                AndroidView(factory = { context ->
                    LineChart(context).apply {
                        description.isEnabled = false; legend.isEnabled = true; setDrawGridBackground(false)
                        xAxis.apply {
                            position = XAxis.XAxisPosition.BOTTOM; setDrawGridLines(true)
                            valueFormatter = object : ValueFormatter() {
                                override fun getFormattedValue(value: Float): String {
                                    // Reverse mapping from Power position to Sieve Name
                                    return uiState.gradation.find { Math.abs(it.sieveSizeMm.pow(0.45) - value) < 0.01 }?.sieveName ?: ""
                                }
                            }
                        }
                        axisLeft.apply { setDrawGridLines(true); axisMinimum = 0f; axisMaximum = 100f }
                        axisRight.isEnabled = false
                    }
                }, update = { chart ->
                    val sorted = uiState.gradation.sortedBy { it.sieveSizeMm }
                    val entries = sorted.map { Entry(it.sieveSizeMm.pow(0.45).toFloat(), it.targetPassing.toFloat()) }
                    
                    // Maximum Density Line (MDL) from 0,0 to 100% at NMAS
                    val nmas = sorted.lastOrNull()?.sieveSizeMm ?: 19.0
                    val mdlEntries = listOf(Entry(0f, 0f), Entry(nmas.pow(0.45).toFloat(), 100f))
                    
                    val dataSet = LineDataSet(entries, "JMF Target").apply {
                        color = android.graphics.Color.BLUE; setCircleColor(android.graphics.Color.BLUE)
                        lineWidth = 2.5f; mode = LineDataSet.Mode.LINEAR
                    }
                    val mdlSet = LineDataSet(mdlEntries, "Max Density Line").apply {
                        color = android.graphics.Color.GRAY; enableDashedLine(10f, 10f, 0f)
                        setDrawCircles(false); setDrawValues(false); lineWidth = 1.5f
                    }
                    
                    chart.data = LineData(mdlSet, dataSet); chart.invalidate()
                }, modifier = Modifier.fillMaxSize())
            }
        }

        SectionCard(title = stringResource(R.string.calculated_results), icon = Icons.Default.Summarize) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                JmfSummaryRow(stringResource(R.string.target_ac_pct), uiState.targetAc + " %")
                JmfSummaryRow("Effective Gsb", uiState.gsb)
                JmfSummaryRow(stringResource(R.string.target_gmm), uiState.targetGmm)
            }
        }

        SectionCard(title = stringResource(R.string.ai_engineering_insights), icon = Icons.Default.AutoAwesome) {
            Text(uiState.aiInsights, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun JmfSummaryRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
    }
}
