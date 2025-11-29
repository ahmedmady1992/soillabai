package com.example.soillab.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// Modern Rounded System
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp), // Tags, small inputs
    small = RoundedCornerShape(8.dp),      // Buttons, TextFields
    medium = RoundedCornerShape(16.dp),    // Cards, Dialogs (Modern standard)
    large = RoundedCornerShape(24.dp),     // Bottom Sheets
    extraLarge = RoundedCornerShape(32.dp) // FABs, Special containers
)