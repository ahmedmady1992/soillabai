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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.example.soillab.R
import com.example.soillab.ui.components.TitledTextField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickTestScreen(
    onNavigateBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.tab_water_content),
        stringResource(R.string.tab_field_density),
        "AASHTO Group Index"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.quick_test_title)) },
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
                2 -> QuickGroupIndexCalculator()
            }
        }
    }
}

@Composable
fun QuickGroupIndexCalculator() {
    var p200 by remember { mutableStateOf("") }
    var liquidLimit by remember { mutableStateOf("") }
    var plasticLimit by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<com.example.soillab.sieveanalysis.AASHTOResult?>(null) }

    Column {
        Text("AASHTO Group Index Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text("Standard: AASHTO M 145", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        Spacer(modifier = Modifier.height(16.dp))

        TitledTextField(title = "Percent Passing No. 200 Sieve (%)", value = p200, onValueChange = { p200 = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = "Liquid Limit (LL)", value = liquidLimit, onValueChange = { liquidLimit = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = "Plastic Limit (PL)", value = plasticLimit, onValueChange = { plasticLimit = it })

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                val f = p200.toDoubleOrNull() ?: 0.0
                val ll = liquidLimit.toDoubleOrNull() ?: 0.0
                val pl = plasticLimit.toDoubleOrNull() ?: 0.0
                val pi = (ll - pl).coerceAtLeast(0.0)
                
                val inputs = com.example.soillab.sieveanalysis.AashtoClassifier.AashtoInputs(
                    p10 = 0.0, p40 = 0.0, p200 = f, ll = ll, pi = pi
                )
                result = com.example.soillab.sieveanalysis.AashtoClassifier.classify(inputs)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Calculate, null)
            Spacer(Modifier.width(8.dp))
            Text("Calculate GI")
        }

        result?.let { res ->
            Spacer(modifier = Modifier.height(24.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Group Index (GI)", style = MaterialTheme.typography.labelMedium)
                    Text("${res.groupIndex.toInt()}", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    
                    HorizontalDivider(Modifier.padding(vertical = 12.dp))
                    
                    Text("Suitability Rating", style = MaterialTheme.typography.labelMedium)
                    val rating = res.descriptionFallback.split(" - ").firstOrNull() ?: "N/A"
                    Text(rating, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = if(res.groupIndex <= 4) Color(0xFF4CAF50) else Color(0xFFE91E63))
                }
            }
        }
    }
}

@Composable
fun QuickMoistureCalculator() {
    val context = LocalContext.current
    var wetWeight by remember { mutableStateOf("") }
    var dryWeight by remember { mutableStateOf("") }
    var containerWeight by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }

    Column {
        Text(stringResource(R.string.moisture_content_calc), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        TitledTextField(title = stringResource(R.string.container_weight_g), value = containerWeight, onValueChange = { containerWeight = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = stringResource(R.string.wet_sample_container_g), value = wetWeight, onValueChange = { wetWeight = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = stringResource(R.string.dry_sample_container_g), value = dryWeight, onValueChange = { dryWeight = it })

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
                    result = context.getString(R.string.error_values)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Icon(Icons.Default.Calculate, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.calculate_result))
        }

        result?.let {
            Spacer(modifier = Modifier.height(24.dp))
            ResultCard(title = stringResource(R.string.tab_water_content), value = it)
        }
    }
}

@Composable
fun QuickFieldDensityCalculator() {
    val context = LocalContext.current
    var sandInHole by remember { mutableStateOf("") }
    var sandBulkDensity by remember { mutableStateOf("1.45") }
    var wetSoilWeight by remember { mutableStateOf("") }
    var moistureContent by remember { mutableStateOf("") }
    var proctorDensity by remember { mutableStateOf("") }

    var dryDensityResult by remember { mutableStateOf<String?>(null) }
    var compactionResult by remember { mutableStateOf<String?>(null) }

    Column {
        Text(stringResource(R.string.field_density_calc), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        TitledTextField(title = stringResource(R.string.sand_density_g_cm3), value = sandBulkDensity, onValueChange = { sandBulkDensity = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = stringResource(R.string.sand_in_hole_g), value = sandInHole, onValueChange = { sandInHole = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = stringResource(R.string.soil_from_hole_g), value = wetSoilWeight, onValueChange = { wetSoilWeight = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = stringResource(R.string.moisture_percent), value = moistureContent, onValueChange = { moistureContent = it })
        Spacer(modifier = Modifier.height(8.dp))
        TitledTextField(title = stringResource(R.string.max_dry_density_proctor_g_cm3), value = proctorDensity, onValueChange = { proctorDensity = it })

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
            Text(stringResource(R.string.calculate_compaction))
        }

        dryDensityResult?.let {
            Spacer(modifier = Modifier.height(24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { ResultCard(title = stringResource(R.string.dry_density_label), value = it) }
                compactionResult?.let { comp ->
                    Box(Modifier.weight(1f)) {
                        ResultCard(
                            title = stringResource(R.string.compaction_label),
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
