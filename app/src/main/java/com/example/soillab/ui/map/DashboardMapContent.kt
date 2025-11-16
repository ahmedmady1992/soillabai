package com.example.soillab.ui.map

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.soillab.project.MapStyle // استيراد الـ Enum
import com.example.soillab.ui.MapStyle as MapStyleHelper
import com.example.soillab.R
import com.example.soillab.project.DashboardUiState
import com.example.soillab.project.*
import com.example.soillab.ui.BoreholeClusterItem
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.*
import com.google.maps.android.compose.clustering.Clustering

@SuppressLint("MissingPermission")
@Composable
fun DashboardMapContent(
    uiState: DashboardUiState,
    projectViewModel: ProjectViewModel,
    onNavigateToBorehole: (String, String) -> Unit,
    hasLocationPermission: Boolean,
    paddingValues: PaddingValues
) {
    val context = LocalContext.current

    // 1. إعداد حالة الكاميرا (تبدأ بلقطة عامة أو آخر موقع معروف)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(24.7136, 46.6753), 6f) // موقع افتراضي (الرياض)
    }

    // 2. إعداد خصائص الخريطة بشكل ديناميكي بناءً على الـ UI State
    val mapProperties by remember(uiState.mapStyle, uiState.is3dMode, hasLocationPermission) {
        mutableStateOf(
            MapProperties(
                isMyLocationEnabled = hasLocationPermission,
                // تحديد نوع الخريطة (قمر صناعي، تضاريس، عادي)
                mapType = when (uiState.mapStyle) {
                    MapStyle.STANDARD -> MapType.NORMAL
                    MapStyle.SATELLITE -> MapType.SATELLITE
                    MapStyle.TERRAIN -> MapType.TERRAIN
                    else -> MapType.HYBRID
                },
                isBuildingEnabled = uiState.is3dMode, // تفعيل المباني 3D
                isTrafficEnabled = false,
                // تحميل ملف التصميم الداكن (JSON Style) إذا كان النمط عادي
                mapStyleOptions = if (uiState.mapStyle == MapStyle.STANDARD) {
                    MapStyleOptions.loadRawResourceStyle(context, R.raw.map_style_dark)
                } else null
            )
        )
    }

    // 3. إعداد واجهة المستخدم للخريطة (إخفاء العناصر الافتراضية لاستخدام أدواتنا الخاصة)
    val mapUiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = false,       // لدينا تحكم بالإيماءات
            myLocationButtonEnabled = false,   // لدينا زر عائم مخصص
            compassEnabled = false,            // يمكن إضافتها كعنصر مخصص لاحقاً
            mapToolbarEnabled = false,         // إخفاء شريط الأدوات السفلي عند تحديد موقع
            rotationGesturesEnabled = true,
            tiltGesturesEnabled = true
        )
    }

    // 4. تحويل قائمة الجسات (Boreholes) إلى عناصر قابلة للتجميع (Cluster Items)
    // يتم إعادة الحساب فقط عند تغير قائمة الجسات لزيادة الأداء
    val clusterItems = remember(uiState.boreholes) {
        uiState.boreholes.map { borehole ->
            BoreholeClusterItem(
                borehole = borehole,
                itemPosition = LatLng(borehole.latitude ?: 0.0, borehole.longitude ?: 0.0),
                itemTitle = borehole.name,
                itemSnippet = "Project: ${borehole.projectId}"
            )
        }
    }

    // 5. مكون الخريطة الأساسي
    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = mapProperties,
        uiSettings = mapUiSettings,
        contentPadding = paddingValues, // ضبط الحواف (Padding) لضمان عدم تغطية عناصر Google بالشريط السفلي
        onMapClick = { latLng ->
            // 🟢 تفعيل الرسم: عند النقر على الخريطة، نضيف نقطة إذا كان وضع الرسم مفعلاً
            projectViewModel.addDrawingPoint(latLng)
        }
    ) {
        // أ. التجميع الذكي (Clustering)
        // يعرض الجسات كمجموعات عند التصغير، وكنقاط فردية عند التكبير
        Clustering(
            items = clusterItems,
            onClusterClick = { cluster ->
                // يمكن إضافة أنيميشن للكاميرا هنا إذا رغبت
                false // إرجاع false يسمح للسلوك الافتراضي (التكبير) بالعمل
            },
            onClusterItemClick = { item ->
                // الانتقال إلى تفاصيل الجسة عند النقر عليها
                onNavigateToBorehole(item.borehole.id, item.borehole.projectId)
                true
            },
            // يمكنك هنا تخصيص شكل العلامة (Cluster Render) إذا أردت أيقونات مخصصة
        )

        // ب. عرض المناطق المحفوظة (Polygons)
        uiState.savedAreas.forEach { area ->
            Polygon(
                points = area.points,
                strokeColor = Color(0xFF6200EE),
                fillColor = Color(0x336200EE), // لون بنفسجي شفاف
                strokeWidth = 4f,
                clickable = true,
                onClick = {
                    // يمكن هنا فتح نافذة معلومات المنطقة
                }
            )
        }

        // ج. معاينة الرسم المباشر (Active Drawing Preview)
        // يعرض الخطوط والنقاط أثناء قيام المستخدم بالرسم
        if (uiState.currentDrawingPoints.isNotEmpty()) {
            // 1. رسم الخط المتصل بين النقاط
            Polyline(
                points = uiState.currentDrawingPoints,
                color = Color(0xFFE91E63), // لون وردي مميز للرسم
                width = 8f
            )

            // 2. رسم نقاط الارتكاز (Vertices)
            uiState.currentDrawingPoints.forEach { point ->
                Circle(
                    center = point,
                    radius = 8.0, // نصف القطر بالمتر
                    fillColor = Color.White,
                    strokeColor = Color(0xFFE91E63),
                    strokeWidth = 2f
                )
            }
        }
    }
}