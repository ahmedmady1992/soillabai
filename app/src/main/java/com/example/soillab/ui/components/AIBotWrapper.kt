package com.example.soillab.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.soillab.ui.ai.SpecAdvisorScreen
import com.example.soillab.ui.ai.SpecAdvisorViewModel
import com.example.soillab.ui.ai.components.AIFloatingButton

/**
 * A reusable wrapper that adds the AI Floating Button and the AI Chat BottomSheet
 * to any test screen.
 *
 * @param showButton Whether the AI button should be visible.
 * @param aiViewModel The ViewModel for the AI advisor.
 * @param onBotOpen Optional callback when the bot is opened.
 * @param content The actual content of the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIBotWrapper(
    showButton: Boolean = true,
    aiViewModel: SpecAdvisorViewModel = hiltViewModel(),
    onBotOpen: () -> Unit = {},
    content: @Composable () -> Unit
) {
    var showAISheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    Box(modifier = Modifier.fillMaxSize()) {
        // The main content (usually a Scaffold with test data)
        content()

        // The animated AI Floating Button
        AnimatedVisibility(
            visible = showButton,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .padding(bottom = 32.dp) // Offset from the very bottom
        ) {
            AIFloatingButton(
                onClick = {
                    onBotOpen()
                    showAISheet = true
                }
            )
        }

    // The AI Advisor Bottom Sheet
    if (showAISheet) {
        ModalBottomSheet(
            onDismissRequest = { showAISheet = false },
            sheetState = sheetState,
            dragHandle = { BottomSheetDefaults.DragHandle() },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Box(Modifier.imePadding()) { // Defensive padding within sheet
                SpecAdvisorScreen(
                    viewModel = aiViewModel,
                    onNavigateBack = { showAISheet = false }
                )
            }
        }
    }
    }
}
