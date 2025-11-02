package com.example.soillab.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * واجهة الوصول للبيانات (DAO) لجميع عمليات قاعدة البيانات.
 * تحتوي على جميع الاستعلامات (Queries) لإنشاء، قراءة، تحديث، وحذف التقارير.
 */
@Dao
interface ReportDao {

    // --- Atterberg Reports ---

    @Query("SELECT * FROM atterberg_reports ORDER BY testDate DESC")
    fun getAtterbergReports(): Flow<List<AtterbergReport>>

    @Query("SELECT * FROM atterberg_reports WHERE id = :id")
    suspend fun getAtterbergReportById(id: String): AtterbergReport?

    @Upsert // (Upsert = Insert + Update)
    suspend fun saveAtterbergReport(report: AtterbergReport)

    @Query("DELETE FROM atterberg_reports WHERE id = :reportId")
    suspend fun deleteAtterbergReport(reportId: String)

    // --- CBR Reports ---

    // (تصحيح) الفرز الآن يستخدم الاسم المدمج المتداخل الصحيح
    @Query("SELECT * FROM cbr_reports")
    fun getCBRReports(): Flow<List<CBRReport>>

    @Query("SELECT * FROM cbr_reports WHERE id = :id")
    suspend fun getCBRReportById(id: String): CBRReport?

    @Upsert
    suspend fun saveCBRReport(report: CBRReport)

    @Query("DELETE FROM cbr_reports WHERE id = :reportId")
    suspend fun deleteCBRReport(reportId: String)

    // --- Sieve Analysis Reports ---

    @Query("SELECT * FROM sieve_reports ORDER BY testDate DESC")
    fun getSieveAnalysisReports(): Flow<List<SieveAnalysisReport>>

    @Query("SELECT * FROM sieve_reports WHERE id = :id")
    suspend fun getSieveAnalysisReportById(id: String): SieveAnalysisReport?

    @Upsert
    suspend fun saveSieveAnalysisReport(report: SieveAnalysisReport)

    @Query("DELETE FROM sieve_reports WHERE id = :reportId")
    suspend fun deleteSieveAnalysisReport(reportId: String)

    // --- Custom Specifications ---

    @Query("SELECT * FROM custom_specifications WHERE isCustom = 1 ORDER BY name ASC")
    fun getCustomSpecifications(): Flow<List<Specification>>

    @Upsert
    suspend fun saveCustomSpecification(spec: Specification)

    @Query("DELETE FROM custom_specifications WHERE id = :specId")
    suspend fun deleteCustomSpecification(specId: String)

    // --- Proctor Reports ---

    // (تصحيح) الفرز الآن يستخدم الاسم المدمج المتداخل الصحيح
    @Query("SELECT * FROM proctor_reports")
    fun getProctorReports(): Flow<List<ProctorReport>>

    @Query("SELECT * FROM proctor_reports WHERE id = :id")
    suspend fun getProctorReportById(id: String): ProctorReport?

    @Upsert
    suspend fun saveProctorReport(report: ProctorReport)

    @Query("DELETE FROM proctor_reports WHERE id = :id")
    suspend fun deleteProctorReport(id: String)

    // --- Specific Gravity Reports ---

    // (تصحيح) استخدام اسم الجدول الصحيح "gs_reports"
    @Query("SELECT * FROM gs_reports ORDER BY testDate DESC")
    fun getSpecificGravityReports(): Flow<List<SpecificGravityReport>>

    @Query("SELECT * FROM gs_reports WHERE id = :id")
    suspend fun getSpecificGravityReportById(id: String): SpecificGravityReport?

    @Upsert
    suspend fun saveSpecificGravityReport(report: SpecificGravityReport)

    @Query("DELETE FROM gs_reports WHERE id = :id")
    suspend fun deleteSpecificGravityReport(id: String)

    // --- Sand Cone Reports ---

    @Query("SELECT * FROM sand_cone_reports ORDER BY testDate DESC")
    fun getSandConeReports(): Flow<List<SandConeReport>>

    @Query("SELECT * FROM sand_cone_reports WHERE id = :id")
    suspend fun getSandConeReportById(id: String): SandConeReport?

    @Upsert
    suspend fun saveSandConeReport(report: SandConeReport)

    @Query("DELETE FROM sand_cone_reports WHERE id = :id")
    suspend fun deleteSandConeReport(id: String)

    // --- LA Abrasion Reports ---

    @Query("SELECT * FROM la_abrasion_reports ORDER BY testDate DESC")
    fun getLaAbrasionReports(): Flow<List<LAAbrasionReport>>

    @Query("SELECT * FROM la_abrasion_reports WHERE id = :id")
    suspend fun getLAAbrasionReportById(id: String): LAAbrasionReport?

    @Upsert
    suspend fun saveLAAbrasionReport(report: LAAbrasionReport)

    @Query("DELETE FROM la_abrasion_reports WHERE id = :id")
    suspend fun deleteLAAbrasionReport(id: String)

    // --- Particle Shape Reports ---

    @Query("SELECT * FROM particle_shape_reports ORDER BY testDate DESC")
    fun getParticleShapeReports(): Flow<List<ParticleShapeReport>>

    @Query("SELECT * FROM particle_shape_reports WHERE id = :id")
    suspend fun getParticleShapeReportById(id: String): ParticleShapeReport?

    @Upsert
    suspend fun saveParticleShapeReport(report: ParticleShapeReport)

    @Query("DELETE FROM particle_shape_reports WHERE id = :id")
    suspend fun deleteParticleShapeReport(id: String)

    // --- Soundness Reports ---

    @Query("SELECT * FROM soundness_reports ORDER BY testDate DESC")
    fun getSoundnessReports(): Flow<List<SoundnessReport>>

    @Query("SELECT * FROM soundness_reports WHERE id = :id")
    suspend fun getSoundnessReportById(id: String): SoundnessReport?

    @Upsert
    suspend fun saveSoundnessReport(report: SoundnessReport)

    @Query("DELETE FROM soundness_reports WHERE id = :id")
    suspend fun deleteSoundnessReport(id: String)

    // --- Clay Lumps Reports ---

    @Query("SELECT * FROM clay_lumps_reports ORDER BY testDate DESC")
    fun getClayLumpsReports(): Flow<List<ClayLumpsReport>>

    @Query("SELECT * FROM clay_lumps_reports WHERE id = :id")
    suspend fun getClayLumpsReportById(id: String): ClayLumpsReport?

    @Upsert
    suspend fun saveClayLumpsReport(report: ClayLumpsReport)

    @Query("DELETE FROM clay_lumps_reports WHERE id = :id")
    suspend fun deleteClayLumpsReport(id: String)

    // --- Sand Equivalent Reports ---

    @Query("SELECT * FROM sand_equivalent_reports ORDER BY testDate DESC")
    fun getSandEquivalentReports(): Flow<List<SandEquivalentReport>>

    @Query("SELECT * FROM sand_equivalent_reports WHERE id = :id")
    suspend fun getSandEquivalentReportById(id: String): SandEquivalentReport?

    @Upsert
    suspend fun saveSandEquivalentReport(report: SandEquivalentReport)

    @Query("DELETE FROM sand_equivalent_reports WHERE id = :id")
    suspend fun deleteSandEquivalentReport(id: String)
}

