package com.example.soillab.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soillab.R
import com.example.soillab.data.GsTestType
import com.example.soillab.data.SampleType

// 1. نموذج بيانات موحد لجميع إجراءات الاختبار
data class HubAction(
    val titleResId: Int,
    val screen: AppScreen?,
    val icon: ImageVector,
    val navigationArgs: Any? = null
)

// 2. مستودع موحد يجمع *جميع* الاختبارات (التربة + الركام)
object HubRepository {
    fun getHubActions(): List<HubAction> {
        return listOf(
            // --- الاختبارات الرئيسية (التربة) ---
            HubAction(R.string.hub_atterberg, AppScreen.ATTERBERG_LIMITS_TEST, Icons.Default.WaterDrop),
            HubAction(R.string.hub_proctor, AppScreen.PROCTOR_TEST, Icons.Default.LineWeight),
            HubAction(R.string.hub_cbr, AppScreen.CBR_TEST, Icons.Default.Compress),
            HubAction(R.string.hub_field_density, AppScreen.FIELD_DENSITY, Icons.Default.Grass),
            HubAction(R.string.hub_sieve, AppScreen.SIEVE_ANALYSIS, Icons.Default.Grain, navigationArgs = SampleType.SOIL),
            HubAction(R.string.hub_resilient_modulus, AppScreen.RESILIENT_MODULUS, Icons.Default.Analytics),

            // 🟢 (إضافة جديدة) اختبار تصحيح الكثافة
            HubAction(
                R.string.oversize_correction_title, // (نص جديد مطلوب في strings.xml)
                AppScreen.OVERSIZE_CORRECTION,
                Icons.Default.Calculate // (أيقونة مناسبة)
            ),

            // --- 🟢 (إضافة الاختبارات المفقودة هنا) ---
            HubAction(
                R.string.direct_shear_test, // (من strings.xml)
                AppScreen.DIRECT_SHEAR,
                Icons.Default.ContentCut // أيقونة القص
            ),
            HubAction(
                R.string.unconfined_compression_test, // (من strings.xml)
                AppScreen.UNCONFINED_TEST,
                Icons.Default.VerticalAlignCenter // أيقونة الضغط
            ),
            HubAction(
                R.string.triaxial_test_uu, // (من strings.xml)
                AppScreen.TRIAXIAL_TEST,
                Icons.Default.DonutLarge // أيقونة الثلاثي المحاور
            ),
            HubAction(
                R.string.consolidation_test, // (من strings.xml)
                AppScreen.CONSOLIDATION_TEST,
                Icons.Default.ArrowDownward // أيقونة الهبوط
            ),
            // --- (نهاية الإضافة) ---

            // --- (جديد) تم دمج اختبارات الركام هنا ---
            HubAction(
                R.string.hub_sieve_agg, // (تحليل منخلي - ركام) (نص جديد مطلوب)
                AppScreen.SIEVE_ANALYSIS,
                Icons.Default.Grain, // يمكنك تغيير الأيقونة إذا أردت
                navigationArgs = SampleType.AGGREGATE
            ),
            HubAction(
                R.string.hub_specific_gravity_agg, // (وزن نوعي - ركام) (نص جديد مطلوب)
                AppScreen.SPECIFIC_GRAVITY,
                Icons.Default.Iso,
                navigationArgs = GsTestType.COARSE_AGG
            ),
            HubAction(
                R.string.agg_la_abrasion_title, // (لوس أنجلوس)
                AppScreen.LA_ABRASION_TEST,
                Icons.Default.Diamond
            ),
            HubAction(
                R.string.particle_shape_title, // (شكل الحبيبات)
                AppScreen.PARTICLE_SHAPE_TEST,
                Icons.Default.AspectRatio
            ),
            HubAction(
                R.string.soundness_title, // (الأصالة)
                AppScreen.SOUNDNESS_TEST,
                Icons.Default.FilterFrames
            ),
            HubAction(
                R.string.clay_lumps_title, // (الكتل الطينية)
                AppScreen.CLAY_LUMPS_TEST,
                Icons.Default.BubbleChart
            ),
            HubAction(
                R.string.sand_eq_title, // (المكافئ الرملي)
                AppScreen.SAND_EQUIVALENT_TEST,
                Icons.Default.Science
            )
            // --- نهاية الدمج ---
        )
    }
}

/**
 * 3. مكون شبكة الاختبارات القابل لإعادة الاستخدام (يحتوي الآن على جميع الاختبارات)
 */
@Composable
fun TestGridComponent(
    onNavigate: (AppScreen, Any?) -> Unit,
    isEnabled: Boolean
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3), // 3 أعمدة
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(), // سيتم تحديد الارتفاع من الشاشة الأم (Dashboard/Borehole)
        userScrollEnabled = false
    ) {
        items(HubRepository.getHubActions()) { action ->
            TestProcedureCard(
                action = action,
                onNavigate = onNavigate,
                isEnabled = isEnabled && action.screen != null
            )
        }
    }
}

/**
 * 4. بطاقة الاختبار (Composable)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestProcedureCard(
    action: HubAction,
    onNavigate: (AppScreen, Any?) -> Unit,
    isEnabled: Boolean
) {
    Card(
        onClick = { if (isEnabled) onNavigate(action.screen!!, action.navigationArgs) },
        enabled = isEnabled,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // ❌ (حذف) .aspectRatio(1f) // مربع
                .height(100.dp) // 🟢 (إضافة) تحديد ارتفاع ثابت أصغر
                .padding(8.dp), // 🟢 (تعديل) تقليل الهامش الداخلي
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = stringResource(id = action.titleResId),
                modifier = Modifier.size(28.dp), // 🟢 (تعديل) تصغير حجم الأيقونة
                tint = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(6.dp)) // 🟢 (تعديل) تقليل المسافة
            Text(
                text = stringResource(id = action.titleResId),
                style = MaterialTheme.typography.labelMedium, // استخدام هذا الحجم جيد
                fontWeight = FontWeight.SemiBold,
                color = if (isEnabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = MaterialTheme.typography.labelMedium.lineHeight * 0.9
            )
        }
    }
}