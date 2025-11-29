package com.example.soillab.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.ui.components.TitledTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickTestScreen(
    onNavigateBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("المحتوى المائي", "الكثافة الحقلية")
    // val focusManager = LocalFocusManager.current // Removed unused variable

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("حاسبة الموقع السريعة") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Tab Row
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    SecondaryIndicator(
                        Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            when (selectedTab) {
                0 -> QuickMoistureCalculator()
                1 -> QuickFieldDensityCalculator()
            }
        }
    }
}

@Composable
fun QuickMoistureCalculator() {
    var wetWeight by remember { mutableStateOf("") }
    var dryWeight by remember { mutableStateOf("") }
    var containerWeight by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }

    Column {
        Text("حساب نسبة الرطوبة (Moisture Content)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        TitledTextField(title = "وزن الوعاء (جم)", value = containerWeight, onValueChange = { containerWeight = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = "وزن العينة رطبة + الوعاء (جم)", value = wetWeight, onValueChange = { wetWeight = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = "وزن العينة جافة + الوعاء (جم)", value = dryWeight, onValueChange = { dryWeight = it })

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                val wWet = wetWeight.toDoubleOrNull() ?: 0.0
                val wDry = dryWeight.toDoubleOrNull() ?: 0.0
                val wCont = containerWeight.toDoubleOrNull() ?: 0.0

                if (wDry > wCont && wWet >= wDry) {
                    val water = wWet - wDry
                    val soil = wDry - wCont
                    val content = (water / soil) * 100
                    result = "%.2f %%".format(content)
                } else {
                    result = "خطأ في القيم"
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.Calculate, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("احسب النتيجة")
        }

        result?.let {
            Spacer(modifier = Modifier.height(24.dp))
            ResultCard(title = "نسبة الرطوبة", value = it)
        }
    }
}

@Composable
fun QuickFieldDensityCalculator() {
    // Sand Cone Method Simplified
    var sandInHole by remember { mutableStateOf("") }
    var sandBulkDensity by remember { mutableStateOf("1.45") } // Default value
    var wetSoilWeight by remember { mutableStateOf("") }
    var moistureContent by remember { mutableStateOf("") }
    var proctorDensity by remember { mutableStateOf("") } // Max Dry Density

    var dryDensityResult by remember { mutableStateOf<String?>(null) }
    var compactionResult by remember { mutableStateOf<String?>(null) }

    Column {
        Text("حساب الكثافة الحقلية (Sand Cone)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        TitledTextField(title = "كثافة الرمل القياسي (جم/سم3)", value = sandBulkDensity, onValueChange = { sandBulkDensity = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = "وزن الرمل في الحفرة (جم)", value = sandInHole, onValueChange = { sandInHole = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = "وزن التربة المستخرجة (جم)", value = wetSoilWeight, onValueChange = { wetSoilWeight = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = "نسبة الرطوبة %", value = moistureContent, onValueChange = { moistureContent = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = "أقصى كثافة جافة (Proctor) (جم/سم3)", value = proctorDensity, onValueChange = { proctorDensity = it })

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                val sandW = sandInHole.toDoubleOrNull() ?: 0.0
                val sandD = sandBulkDensity.toDoubleOrNull() ?: 0.0
                val soilW = wetSoilWeight.toDoubleOrNull() ?: 0.0
                val moist = moistureContent.toDoubleOrNull() ?: 0.0
                val proctor = proctorDensity.toDoubleOrNull() ?: 0.0

                if (sandD > 0 && sandW > 0) {
                    val holeVol = sandW / sandD
                    val wetDens = soilW / holeVol
                    val dryDens = wetDens / (1 + (moist / 100))

                    dryDensityResult = "%.3f gm/cm³".format(dryDens)

                    if (proctor > 0) {
                        val comp = (dryDens / proctor) * 100
                        compactionResult = "%.1f %%".format(comp)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.Calculate, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("احسب الدمك")
        }

        dryDensityResult?.let {
            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { ResultCard(title = "الكثافة الجافة", value = it) }
                compactionResult?.let { comp ->
                    Box(Modifier.weight(1f)) {
                        ResultCard(
                            title = "نسبة الدمك",
                            value = comp,
                            color = if ((comp.replace("%","").trim().toDoubleOrNull() ?: 0.0) >= 95.0) Color(0xFF4CAF50) else Color(0xFFE91E63)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ResultCard(title: String, value: String, color: Color = MaterialTheme.colorScheme.primary) {
    Card(
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
