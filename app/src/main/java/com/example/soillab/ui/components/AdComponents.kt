package com.example.soillab.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Banner previously used for PRO upgrades.
 * Now hidden to provide an unlocked experience.
 */
@Composable
fun SoilMasterAdBanner(
    isPro: Boolean,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Hidden to unlock experience. We keep the function signature to avoid breaking callers.
}

@Composable
fun LockedProFeatureOverlay(
    label: String,
    onUpgradeClick: () -> Unit
) {
    // No longer locking features.
}
