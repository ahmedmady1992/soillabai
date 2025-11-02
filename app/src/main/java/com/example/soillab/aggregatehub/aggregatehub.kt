package com.example.soillab.aggregatehub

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
import com.example.soillab.AppScreen
import com.example.soillab.R
import com.example.soillab.data.GsTestType
import com.example.soillab.data.SampleType
import com.example.soillab.ui.SectionTitle

// نموذج بيانات لإجراء اختبار الركام (الزر في الشبكة)
data class AggregateTestAction(
    val titleResId: Int, // معرف نص العنوان
    val screen: AppScreen, // الشاشة التي سينتقل إليها
    val icon: ImageVector, // الأيقونة التي ستعرض
    val navigationArgs: Any? = null // وسائط اختيارية لتمريرها
)

// مستودع لتوفير قائمة إجراءات اختبارات الركام
object AggregateTestRepository {
    fun getAggregateTestActions(): List<AggregateTestAction> {
        return listOf(
            // التحليل المنخلي للركام
            AggregateTestAction(
                R.string.hub_sieve,
                AppScreen.SIEVE_ANALYSIS,
                Icons.Default.Grain,
                navigationArgs = SampleType.AGGREGATE
            ),
            // الوزن النوعي للركام الخشن
            AggregateTestAction(
                R.string.hub_specific_gravity,
                AppScreen.SPECIFIC_GRAVITY,
                Icons.Default.Iso,
                navigationArgs = GsTestType.COARSE_AGG
            ),
            // اختبار لوس أنجلوس
            AggregateTestAction(
                R.string.agg_la_abrasion_title,
                AppScreen.LA_ABRASION_TEST,
                Icons.Default.Diamond
            ),
            // اختبار شكل الحبيبات
            AggregateTestAction(
                R.string.particle_shape_title,
                AppScreen.PARTICLE_SHAPE_TEST,
                Icons.Default.AspectRatio
            ),
            // --- (إضافة) الاختبارات الجديدة ---
            // 1. اختبار الأصالة (Soundness)
            AggregateTestAction(
                R.string.soundness_title,
                AppScreen.SOUNDNESS_TEST,
                Icons.Default.FilterFrames // أيقونة مناسبة
            ),
            // 2. الكتل الطينية
            AggregateTestAction(
                R.string.clay_lumps_title,
                AppScreen.CLAY_LUMPS_TEST,
                Icons.Default.StopCircle // أيقونة مناسبة
            ),
            // 3. المكافئ الرملي
            AggregateTestAction(
                R.string.sand_eq_title,
                AppScreen.SAND_EQUIVALENT_TEST,
                Icons.Default.HourglassEmpty // أيقونة مناسبة
            )
            // --- (نهاية الإضافة) ---
        )
    }
}

// --- واجهة مركز اختبارات الركام (Composable) ---
@Composable
fun AggregateHubScreen(onNavigate: (AppScreen, Any?) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        SectionTitle(title = stringResource(R.string.aggregate_tests_title))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3), // 3 أعمدة
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(AggregateTestRepository.getAggregateTestActions()) { action ->
                AggregateTestCard(action = action, onNavigate = onNavigate)
            }
        }
    }
}

// --- بطاقة إجراء اختبار الركام (Composable) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AggregateTestCard(action: AggregateTestAction, onNavigate: (AppScreen, Any?) -> Unit) {
    Card(
        onClick = { onNavigate(action.screen, action.navigationArgs) },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f) // مربع
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = stringResource(id = action.titleResId),
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = action.titleResId),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
