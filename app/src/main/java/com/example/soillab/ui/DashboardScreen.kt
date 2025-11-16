package com.example.soillab.ui

import android.Manifest
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.components.DashboardSheetContent
import com.example.soillab.ui.map.DashboardMapContent
import com.example.soillab.ui.map.MapOverlayControls
import com.example.soillab.ui.map.MapSearchBar
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun DashboardScreen(
    projectViewModel: ProjectViewModel,
    onTestClick: (String) -> Unit,
    onNavigateToProjectList: () -> Unit,
    onNavigateToBorehole: (String, String) -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onHydrometerClick: () -> Unit,
    onPermeabilityClick: () -> Unit,
    onDcpClick: () -> Unit,
    onMaterialStrengthClick: () -> Unit,
    onFwdClick: () -> Unit,
    onAggregateSgClick: () -> Unit,
    onUnitWeightClick: () -> Unit
) {
    // 1. جمع الحالة (State) من الـ ViewModel
    val uiState by projectViewModel.uiState.collectAsStateWithLifecycle()

    // 2. إدارة صلاحيات الموقع
    val locationPermission = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)

    // 3. حالة القائمة السفلية (Bottom Sheet)
    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(
            initialValue = SheetValue.PartiallyExpanded,
            skipHiddenState = true
        )
    )

    // الهيكل الرئيسي للشاشة
    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        sheetPeekHeight = 140.dp, // ارتفاع الجزء الظاهر من القائمة
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetContainerColor = MaterialTheme.colorScheme.surface,
        sheetShadowElevation = 16.dp,
        // محتوى القائمة السفلية
        sheetContent = {
            DashboardSheetContent(
                uiState = uiState,
                onNavigateToProjectList = onNavigateToProjectList,
                onProjectClick = { projectId -> /* يمكن إضافة منطق تنقل خاص هنا */ },
                onTestClick = onTestClick,
                onHydrometerClick = onHydrometerClick,
                onPermeabilityClick = onPermeabilityClick,
                onDcpClick = onDcpClick,
                onMaterialStrengthClick = onMaterialStrengthClick,
                onFwdClick = onFwdClick,
                onAggregateSgClick = onAggregateSgClick,
                onUnitWeightClick = onUnitWeightClick
            )
        },
        // لا نستخدم TopBar هنا لأننا صممنا شريط بحث عائم مخصص
        topBar = {}
    ) { paddingValues ->

        // الحاوية التي تجمع الخريطة والعناصر العائمة
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            // أ. طبقة الخريطة (في الخلفية)
            DashboardMapContent(
                uiState = uiState,
                projectViewModel = projectViewModel,
                onNavigateToBorehole = onNavigateToBorehole,
                hasLocationPermission = locationPermission.status.isGranted,
                // تمرير Padding للأسفل حتى لا يغطي الـ Bottom Sheet شعار Google أو أزرار التحكم
                paddingValues = PaddingValues(bottom = 140.dp)
            )

            // ب. شريط البحث العائم (في الأعلى)
            MapSearchBar(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 50.dp, start = 16.dp, end = 16.dp), // 50dp لتفادي شريط الحالة (Status Bar)
                onSearchClick = onNavigateToSearch,
                onSettingsClick = onNavigateToSettings,
                onProfileClick = { /* فتح الملف الشخصي */ }
            )

            // ج. أدوات التحكم بالخريطة (على اليمين)
            MapOverlayControls(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp, bottom = 160.dp), // رفعها قليلاً فوق القائمة السفلية
                uiState = uiState,
                onMapStyleChange = { style -> projectViewModel.setMapStyleMode(style) },
                onToggleHeatmap = projectViewModel::toggleHeatmap,
                onToggle3D = projectViewModel::toggle3dMode,
                onRequestLocation = { locationPermission.launchPermissionRequest() }
            )
        }
    }
}