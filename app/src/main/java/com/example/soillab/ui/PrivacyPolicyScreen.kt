package com.example.soillab.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(onNavigateBack: () -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.privacy_policy), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Last Updated: September 2026",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )

            PolicySection(
                title = "1. Information We Collect",
                content = "Soil Master collects basic account information (email, name) to sync your engineering reports across devices. We also collect laboratory test data you manually input for calculations and report generation."
            )

            PolicySection(
                title = "2. How We Use Information",
                content = "Your data is used to perform geotechnical calculations, generate PDF reports, and provide AI-driven engineering insights. We do not sell your data to third parties."
            )

            PolicySection(
                title = "3. Advertising",
                content = "This app uses Google AdMob to display advertisements. AdMob may collect and use advertising identifiers and other data to serve personalized ads based on your interests."
            )

            PolicySection(
                title = "4. Data Storage",
                content = "Your test data and project information are stored locally on your device and synced to our secure cloud database for backup and cross-device access."
            )

            PolicySection(
                title = "5. Your Rights",
                content = "You can delete your account and all associated data at any time from within the app settings."
            )

            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                "By using Soil Master, you agree to these terms.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun PolicySection(title: String, content: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(content, style = MaterialTheme.typography.bodyMedium)
    }
}
