package com.example.soillab.reports.settings

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * كيان يمثل ملف تعريف المنظمة (Organization Profile).
 * يخزن بيانات الترويسة الثلاثية (العميل، الاستشاري، المختبر) والتذييل.
 */
@Entity(tableName = "organization_profile")
data class OrganizationProfile(
    @PrimaryKey val id: Int = 0, // نستخدم 0 دائماً لضمان وجود صف واحد فقط

    // --- الجهة اليسرى (المالك / العميل) ---
    val clientTitle: String = "الجهة المالكة / العميل",
    val clientName: String = "وزارة النقل والخدمات اللوجستية",
    val clientLogoUri: String? = null,

    // --- الجهة الوسطى (الاستشاري) ---
    val consultantTitle: String = "الاستشاري المشرف",
    val consultantName: String = "يورو جروب للاستشارات الهندسية",
    val consultantLogoUri: String? = null,

    // --- الجهة اليمنى (المقاول / المختبر) ---
    val contractorTitle: String = "المقاول / المختبر",
    val contractorName: String = "مؤسسة راشد للمقاولات",
    val contractorLogoUri: String? = null,

    // --- بيانات التقرير العامة ---
    val reportMainTitle: String = "LABORATORY TEST REPORT",

    // --- التوقيعات (Footer) ---
    val footerTestedByTitle: String = "Tested By",
    val footerCheckedByTitle: String = "Checked By",
    val footerApprovedByTitle: String = "Approved By"
)

@Dao
interface OrganizationProfileDao {

    // مراقبة التغييرات بشكل حي (للـ UI)
    @Query("SELECT * FROM organization_profile WHERE id = 0")
    fun getProfileFlow(): Flow<OrganizationProfile?>

    // جلب البيانات مرة واحدة (لمحرك PDF)
    @Query("SELECT * FROM organization_profile WHERE id = 0")
    suspend fun getProfile(): OrganizationProfile?

    // حفظ أو تحديث
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(profile: OrganizationProfile)
}