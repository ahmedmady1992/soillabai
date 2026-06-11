package com.example.soillab.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.LibraryBooks
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R

@Composable
fun UniversalNavigationDrawer(
    drawerState: DrawerState,
    gesturesEnabled: Boolean = true,
    onNavigateToProjectList: () -> Unit,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDeveloperInfo: () -> Unit,
    onNavigateToSavedReports: () -> Unit,
    onNavigateToAISpecAdvisor: () -> Unit,
    onKmlLoadClick: () -> Unit,
    onKmlUnloadClick: () -> Unit,
    onHeatmapSettingsClick: () -> Unit,
    onExportClick: () -> Unit,
    onCloseDrawer: () -> Unit,
    content: @Composable () -> Unit
) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = gesturesEnabled,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(16.dp)
                ) {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.projects)) },
                        selected = false,
                        onClick = { onNavigateToProjectList(); onCloseDrawer() },
                        icon = { Icon(Icons.Outlined.Folder, null) }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.engineering_library)) },
                        selected = false,
                        onClick = { onNavigateToLibrary(); onCloseDrawer() },
                        icon = { Icon(Icons.AutoMirrored.Outlined.LibraryBooks, null) }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.reports_archive)) },
                        selected = false,
                        onClick = { onNavigateToSavedReports(); onCloseDrawer() },
                        icon = { Icon(Icons.Outlined.Description, null) }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.ai_spec_advisor)) },
                        selected = false,
                        onClick = { onNavigateToAISpecAdvisor(); onCloseDrawer() },
                        icon = { Icon(Icons.Outlined.AutoAwesome, null) }
                    )

                    HorizontalDivider(Modifier.padding(vertical = 16.dp))

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.load_kml_kmz)) },
                        selected = false,
                        onClick = { onKmlLoadClick(); onCloseDrawer() },
                        icon = { Icon(Icons.Outlined.Map, null) }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.clear_kml_drawer)) },
                        selected = false,
                        onClick = { onKmlUnloadClick(); onCloseDrawer() },
                        icon = { Icon(Icons.Outlined.LayersClear, null) }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.heatmap_settings_drawer)) },
                        selected = false,
                        onClick = { onHeatmapSettingsClick(); onCloseDrawer() },
                        icon = { Icon(Icons.Outlined.Grain, null) }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.export_data_drawer)) },
                        selected = false,
                        onClick = { onExportClick(); onCloseDrawer() },
                        icon = { Icon(Icons.Outlined.Download, null) }
                    )

                    Spacer(Modifier.weight(1f))

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.settings)) },
                        selected = false,
                        onClick = { onNavigateToSettings(); onCloseDrawer() },
                        icon = { Icon(Icons.Outlined.Settings, null) }
                    )
                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.developer_info_drawer)) },
                        selected = false,
                        onClick = { onNavigateToDeveloperInfo(); onCloseDrawer() },
                        icon = { Icon(Icons.Outlined.Code, null) }
                    )
                }
            }
        },
        content = content
    )
}
