package com.example.soillab.dcp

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.soillab.R
import com.example.soillab.hydrometer.ResultsHeader
import com.example.soillab.ui.components.*
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DcpScreen(
    modifier: Modifier = Modifier,
    viewModel: DcpViewModel = viewModel(),
    onNavigateUp: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(id = R.string.dcp_test)) },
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
            // --- 1. قسم الإعداد الأولي ---
            item {
                Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            text = "Field Test Setup (ASTM D6951)",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Hammer: 8.0 kg (17.6 lb)\nDrop: 575 mm (22.6 in)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // --- 2. قسم القراءات ---
            item {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp)) {
                    Text(
                        text = "DCP Readings",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { viewModel.addReading() }) {
                        Icon(Icons.Default.AddCircle, contentDescription = "Add Reading")
                    }
                }
            }

            // رؤوس جدول القراءات
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Cumulative Blows", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Text("Cumulative Pen. (mm)", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.width(40.dp)) // For delete icon
                }
            }

            // قائمة القراءات الديناميكية
            items(uiState.readings, key = { it.id }) { reading ->
                DcpReadingInputRow(
                    reading = reading,
                    onValueChange = { blows, penetration ->
                        viewModel.onReadingChanged(reading.id, blows, penetration)
                    },
                    onDelete = { viewModel.removeReading(reading.id) },
                    // لا تسمح بتعديل أو حذف صف البداية (0,0)
                    isReadOnly = reading.cumulativeBlows == "0" && reading.cumulativePenetration == "0"
                )
            }

            // --- 3. زر الحساب ---
            item {
                Button(
                    onClick = { viewModel.calculateDcpResults() },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                ) {
                    Text("Calculate DCP & Est. CBR")
                }
            }

            // --- 4. عرض النتائج ---
            if (uiState.isCalculated) {
                item {
                    Text(
                        text = "Calculated Results",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
                item { ResultsHeader(headers = listOf("Depth (mm)", "DCP (mm/blow)", "Est. CBR (%)")) }
                items(uiState.results) { result ->
                    DcpResultRow(result = result)
                }
            }
        }
    }
}

@Composable
fun DcpReadingInputRow(
    reading: DcpReading,
    onValueChange: (String, String) -> Unit,
    onDelete: () -> Unit,
    isReadOnly: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = reading.cumulativeBlows,
            onValueChange = { onValueChange(it, reading.cumulativePenetration) },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodySmall,
            readOnly = isReadOnly
        )
        OutlinedTextField(
            value = reading.cumulativePenetration,
            onValueChange = { onValueChange(reading.cumulativeBlows, it) },
            modifier = Modifier.weight(1f),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodySmall,
            readOnly = isReadOnly
        )
        IconButton(onClick = onDelete, enabled = !isReadOnly) {
            Icon(
                Icons.Default.RemoveCircleOutline,
                contentDescription = "Delete Reading",
                tint = if (isReadOnly) Color.Transparent else LocalContentColor.current
            )
        }
    }
}

@Composable
fun DcpResultRow(result: DcpResult) {
    val df1 = DecimalFormat("#0.0")
    val df2 = DecimalFormat("#0.00")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${df1.format(result.startDepth)} - ${df1.format(result.endDepth)}",
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center
        )
        Text(text = df2.format(result.dcpIndex), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
        Text(text = df1.format(result.estimatedCbr), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
    }
}