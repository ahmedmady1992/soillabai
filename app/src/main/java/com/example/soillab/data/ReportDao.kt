    package com.example.soillab.data

    import androidx.room.*
    import com.example.soillab.aggquality.ClayLumpsReport
    import com.example.soillab.aggquality.LAAbrasionReport
    import com.example.soillab.aggquality.ParticleShapeReport
    import com.example.soillab.aggquality.SandEquivalentReport
    import com.example.soillab.aggquality.SoundnessReport
    import com.example.soillab.aggregate.AggregateSgReport
    import com.example.soillab.aggregate.UnitWeightReport
    import com.example.soillab.cbr.CBRReport
    import com.example.soillab.consolidation.ConsolidationTestReport
    import com.example.soillab.correction.OversizeCorrectionReport
    import com.example.soillab.dcp.DcpReport
    import com.example.soillab.directshear.DirectShearReport
    import com.example.soillab.directshear.TriaxialTestReport
    import com.example.soillab.directshear.UnconfinedTestReport
    import com.example.soillab.fielddensity.SandConeReport
    import com.example.soillab.fwd.FwdReport
    import com.example.soillab.hydrometer.HydrometerReport
    import com.example.soillab.liquidlimittest.AtterbergReport
    import com.example.soillab.permeability.PermeabilityReport
    import com.example.soillab.proctor.ProctorReport
    import com.example.soillab.resilientmodulus.ResilientModulusReport
    import com.example.soillab.sieveanalysis.SieveAnalysisReport
    import com.example.soillab.specificgravity.SpecificGravityReport
    import com.example.soillab.strength.MaterialStrengthReport
    import kotlinx.coroutines.flow.Flow

    @Dao
    interface ReportDao {

        // --- دوال المشاريع (Projects) ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertProject(project: Project)

        @Update
        suspend fun updateProject(project: Project)

        @Query("SELECT * FROM projects ORDER BY dateCreated DESC")
        fun getAllProjects(): Flow<List<Project>>

        @Query("SELECT * FROM projects WHERE id = :id")
        suspend fun getProjectById(id: String): Project?

        @Query("DELETE FROM projects WHERE id = :projectId")
        suspend fun deleteProjectById(projectId: String)

        // --- دوال الجسّات (Boreholes) ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertBorehole(borehole: Borehole)

        @Update
        suspend fun updateBorehole(borehole: Borehole)

        @Query("SELECT * FROM boreholes ORDER BY dateCreated DESC")
        fun getAllBoreholes(): Flow<List<Borehole>>

        @Query("SELECT * FROM boreholes WHERE projectId = :projectId ORDER BY name ASC")
        fun getBoreholesForProject(projectId: String): Flow<List<Borehole>>

        @Query("SELECT * FROM boreholes WHERE id = :id")
        suspend fun getBoreholeById(id: String): Borehole?

        @Query("DELETE FROM boreholes WHERE id = :boreholeId")
        suspend fun deleteBoreholeById(boreholeId: String)

        // --- Atterberg Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertAtterbergReport(report: AtterbergReport)

        @Update
        suspend fun updateAtterbergReport(report: AtterbergReport)

        @Delete
        suspend fun deleteAtterbergReport(report: AtterbergReport)

        @Query("SELECT * FROM atterberg_reports WHERE id = :id")
        suspend fun getAtterbergReport(id: String): AtterbergReport?

        @Query("SELECT * FROM atterberg_reports ORDER BY testDate DESC")
        fun getAllAtterbergReports(): Flow<List<AtterbergReport>>

        @Query("SELECT * FROM atterberg_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
        fun getAtterbergReportsForBorehole(boreholeId: String): Flow<List<AtterbergReport>>

        // --- CBR Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertCbrReport(report: CBRReport)

        @Update
        suspend fun updateCbrReport(report: CBRReport)

        @Delete
        suspend fun deleteCbrReport(report: CBRReport)

        @Query("SELECT * FROM cbr_reports WHERE id = :id")
        suspend fun getCbrReport(id: String): CBRReport?

        @Query("SELECT * FROM cbr_reports ORDER BY testDate DESC")
        fun getAllCbrReports(): Flow<List<CBRReport>>

        @Query("SELECT * FROM cbr_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
        fun getCBRReportsForBorehole(boreholeId: String): Flow<List<CBRReport>>

        // --- Sieve Analysis Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertSieveAnalysisReport(report: SieveAnalysisReport)

        @Update
        suspend fun updateSieveAnalysisReport(report: SieveAnalysisReport)

        @Delete
        suspend fun deleteSieveAnalysisReport(report: SieveAnalysisReport)

        @Query("SELECT * FROM sieve_reports WHERE id = :id")
        suspend fun getSieveAnalysisReportById(id: String): SieveAnalysisReport?

        @Query("SELECT * FROM sieve_reports ORDER BY testDate DESC")
        fun getAllSieveAnalysisReports(): Flow<List<SieveAnalysisReport>>

        @Query("SELECT * FROM sieve_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
        fun getSieveAnalysisReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>>

        // --- Custom Specifications ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertCustomSpec(spec: Specification)

        @Delete
        suspend fun deleteCustomSpec(spec: Specification)

        @Query("SELECT * FROM custom_specifications WHERE id = :id")
        suspend fun getCustomSpecById(id: String): Specification?

        @Query("SELECT * FROM custom_specifications WHERE isCustom = 1 ORDER BY name ASC")
        fun getAllCustomSpecs(): Flow<List<Specification>>

        // --- Proctor Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertProctorReport(report: ProctorReport)

        @Update
        suspend fun updateProctorReport(report: ProctorReport)

        @Delete
        suspend fun deleteProctorReport(report: ProctorReport)

        @Query("SELECT * FROM proctor_reports WHERE id = :id")
        suspend fun getProctorReport(id: String): ProctorReport?

        @Query("SELECT * FROM proctor_reports ORDER BY testDate DESC")
        fun getAllProctorReports(): Flow<List<ProctorReport>>

        @Query("SELECT * FROM proctor_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
        fun getProctorReportsForBorehole(boreholeId: String): Flow<List<ProctorReport>>

        // --- Specific Gravity Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertSpecificGravityReport(report: SpecificGravityReport)

        @Update
        suspend fun updateSpecificGravityReport(report: SpecificGravityReport)

        @Delete
        suspend fun deleteSpecificGravityReport(report: SpecificGravityReport)

        @Query("SELECT * FROM gs_reports WHERE id = :id")
        suspend fun getSpecificGravityReport(id: String): SpecificGravityReport?

        @Query("SELECT * FROM gs_reports ORDER BY testDate DESC")
        fun getAllSpecificGravityReports(): Flow<List<SpecificGravityReport>>

        @Query("SELECT * FROM gs_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
        fun getSpecificGravityReportsForBorehole(boreholeId: String): Flow<List<SpecificGravityReport>>

        // --- Sand Cone Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertSandConeReport(report: SandConeReport)

        @Update
        suspend fun updateSandConeReport(report: SandConeReport)

        @Delete
        suspend fun deleteSandConeReport(report: SandConeReport)

        @Query("SELECT * FROM sand_cone_reports WHERE id = :id")
        suspend fun getSandConeReport(id: String): SandConeReport?

        @Query("SELECT * FROM sand_cone_reports ORDER BY testDate DESC")
        fun getAllSandConeReports(): Flow<List<SandConeReport>>

        @Query("SELECT * FROM sand_cone_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
        fun getSandConeReportsForBorehole(boreholeId: String): Flow<List<SandConeReport>>

        // --- LA Abrasion Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertLAAbrasionReport(report: LAAbrasionReport)

        @Update
        suspend fun updateLAAbrasionReport(report: LAAbrasionReport)

        @Delete
        suspend fun deleteLAAbrasionReport(report: LAAbrasionReport)

        @Query("SELECT * FROM la_abrasion_reports WHERE id = :id")
        suspend fun getLAAbrasionReport(id: String): LAAbrasionReport?

        @Query("SELECT * FROM la_abrasion_reports ORDER BY testDate DESC")
        fun getAllLAAbrasionReports(): Flow<List<LAAbrasionReport>>

        @Query("SELECT * FROM la_abrasion_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
        fun getLaAbrasionReportsForBorehole(boreholeId: String): Flow<List<LAAbrasionReport>>

        // --- Particle Shape Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertParticleShapeReport(report: ParticleShapeReport)

        @Update
        suspend fun updateParticleShapeReport(report: ParticleShapeReport)

        @Delete
        suspend fun deleteParticleShapeReport(report: ParticleShapeReport)

        @Query("SELECT * FROM particle_shape_reports WHERE id = :id")
        suspend fun getParticleShapeReport(id: String): ParticleShapeReport?

        @Query("SELECT * FROM particle_shape_reports ORDER BY testDate DESC")
        fun getAllParticleShapeReports(): Flow<List<ParticleShapeReport>>

        @Query("SELECT * FROM particle_shape_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
        fun getParticleShapeReportsForBorehole(boreholeId: String): Flow<List<ParticleShapeReport>>

        // --- Soundness Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertSoundnessReport(report: SoundnessReport)

        @Update
        suspend fun updateSoundnessReport(report: SoundnessReport)

        @Delete
        suspend fun deleteSoundnessReport(report: SoundnessReport)

        @Query("SELECT * FROM soundness_reports WHERE id = :id")
        suspend fun getSoundnessReport(id: String): SoundnessReport?

        @Query("SELECT * FROM soundness_reports ORDER BY testDate DESC")
        fun getAllSoundnessReports(): Flow<List<SoundnessReport>>

        @Query("SELECT * FROM soundness_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
        fun getSoundnessReportsForBorehole(boreholeId: String): Flow<List<SoundnessReport>>

        // --- Clay Lumps Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertClayLumpsReport(report: ClayLumpsReport)

        @Update
        suspend fun updateClayLumpsReport(report: ClayLumpsReport)

        @Delete
        suspend fun deleteClayLumpsReport(report: ClayLumpsReport)

        @Query("SELECT * FROM clay_lumps_reports WHERE id = :id")
        suspend fun getClayLumpsReport(id: String): ClayLumpsReport?

        @Query("SELECT * FROM clay_lumps_reports ORDER BY testDate DESC")
        fun getAllClayLumpsReports(): Flow<List<ClayLumpsReport>>

        @Query("SELECT * FROM clay_lumps_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
        fun getClayLumpsReportsForBorehole(boreholeId: String): Flow<List<ClayLumpsReport>>

        // --- Sand Equivalent Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertSandEquivalentReport(report: SandEquivalentReport)

        @Update
        suspend fun updateSandEquivalentReport(report: SandEquivalentReport)

        @Delete
        suspend fun deleteSandEquivalentReport(report: SandEquivalentReport)

        @Query("SELECT * FROM sand_equivalent_reports WHERE id = :id")
        suspend fun getSandEquivalentReport(id: String): SandEquivalentReport?

        @Query("SELECT * FROM sand_equivalent_reports ORDER BY testDate DESC")
        fun getAllSandEquivalentReports(): Flow<List<SandEquivalentReport>>

        @Query("SELECT * FROM sand_equivalent_reports WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
        fun getSandEquivalentReportsForBorehole(boreholeId: String): Flow<List<SandEquivalentReport>>

        // --- Resilient Modulus Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertResilientModulusReport(report: ResilientModulusReport)

        @Update
        suspend fun updateResilientModulusReport(report: ResilientModulusReport)

        @Delete
        suspend fun deleteResilientModulusReport(report: ResilientModulusReport)

        @Query("SELECT * FROM resilient_modulus_reports WHERE id = :id")
        suspend fun getResilientModulusReport(id: String): ResilientModulusReport?

        @Query("SELECT * FROM resilient_modulus_reports ORDER BY testDate DESC")
        fun getAllResilientModulusReports(): Flow<List<ResilientModulusReport>>

        @Query("SELECT * FROM resilient_modulus_reports WHERE boreholeId = :boreholeId")
        fun getResilientModulusReportsForBorehole(boreholeId: String): Flow<List<ResilientModulusReport>>

        // --- (إضافة جديدة) Oversize Correction ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertOversizeCorrectionReport(report: OversizeCorrectionReport)

        @Update
        suspend fun updateOversizeCorrectionReport(report: OversizeCorrectionReport)

        @Delete
        suspend fun deleteOversizeCorrectionReport(report: OversizeCorrectionReport)

        @Query("SELECT * FROM oversize_correction_reports ORDER BY testDate DESC")
        fun getAllOversizeCorrectionReports(): Flow<List<OversizeCorrectionReport>>

        @Query("SELECT * FROM oversize_correction_reports WHERE boreholeId = :boreholeId")
        fun getOversizeCorrectionReportsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionReport>>

        @Query("SELECT * FROM oversize_correction_reports WHERE id = :id")
        suspend fun getOversizeCorrectionReport(id: String): OversizeCorrectionReport? // 🟢 تصحيح: الدالة يجب أن تكون suspend

        // --- (إضافة جديدة) Direct Shear (ASTM D3080) ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertDirectShearReport(report: DirectShearReport)

        @Update
        suspend fun updateDirectShearReport(report: DirectShearReport)

        @Delete
        suspend fun deleteDirectShearReport(report: DirectShearReport)

        @Query("SELECT * FROM direct_shear_reports WHERE id = :id")
        suspend fun getDirectShearReport(id: String): DirectShearReport? // 🟢 تصحيح: الدالة يجب أن تكون suspend

        @Query("SELECT * FROM direct_shear_reports ORDER BY testDate DESC")
        fun getAllDirectShearReports(): Flow<List<DirectShearReport>>

        @Query("SELECT * FROM direct_shear_reports WHERE boreholeId = :boreholeId")
        fun getDirectShearReportsForBorehole(boreholeId: String): Flow<List<DirectShearReport>>

        // --- (إضافة جديدة) Unconfined Compression (ASTM D2166) ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertUnconfinedTestReport(report: UnconfinedTestReport)

        @Update
        suspend fun updateUnconfinedTestReport(report: UnconfinedTestReport)

        @Delete
        suspend fun deleteUnconfinedTestReport(report: UnconfinedTestReport)

        @Query("SELECT * FROM unconfined_reports WHERE id = :id")
        suspend fun getUnconfinedTestReport(id: String): UnconfinedTestReport? // 🟢 تصحيح: الدالة يجب أن تكون suspend

        @Query("SELECT * FROM unconfined_reports ORDER BY testDate DESC")
        fun getAllUnconfinedTestReports(): Flow<List<UnconfinedTestReport>>

        @Query("SELECT * FROM unconfined_reports WHERE boreholeId = :boreholeId")
        fun getUnconfinedTestReportsForBorehole(boreholeId: String): Flow<List<UnconfinedTestReport>>

        // --- (إضافة جديدة) UU Triaxial (ASTM D2850) ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertTriaxialTestReport(report: TriaxialTestReport)

        @Update
        suspend fun updateTriaxialTestReport(report: TriaxialTestReport)

        @Delete
        suspend fun deleteTriaxialTestReport(report: TriaxialTestReport)

        @Query("SELECT * FROM triaxial_reports WHERE id = :id")
        suspend fun getTriaxialTestReport(id: String): TriaxialTestReport? // 🟢 تصحيح: الدالة يجب أن تكون suspend

        @Query("SELECT * FROM triaxial_reports ORDER BY testDate DESC")
        fun getAllTriaxialTestReports(): Flow<List<TriaxialTestReport>>

        @Query("SELECT * FROM triaxial_reports WHERE boreholeId = :boreholeId")
        fun getTriaxialTestReportsForBorehole(boreholeId: String): Flow<List<TriaxialTestReport>>

        // --- (إضافة جديدة) Consolidation (ASTM D2435) ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertConsolidationTestReport(report: ConsolidationTestReport)

        @Update
        suspend fun updateConsolidationTestReport(report: ConsolidationTestReport)

        @Delete
        suspend fun deleteConsolidationTestReport(report: ConsolidationTestReport)

        @Query("SELECT * FROM consolidation_reports WHERE id = :id")
        suspend fun getConsolidationTestReport(id: String): ConsolidationTestReport? // 🟢 تصحيح: الدالة يجب أن تكون suspend

        @Query("SELECT * FROM consolidation_reports ORDER BY testDate DESC")
        fun getAllConsolidationTestReports(): Flow<List<ConsolidationTestReport>>

        @Query("SELECT * FROM consolidation_reports WHERE boreholeId = :boreholeId")
        fun getConsolidationTestReportsForBorehole(boreholeId: String): Flow<List<ConsolidationTestReport>>

        // --- (إضافة جديدة) Hydrometer Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertHydrometerReport(report: HydrometerReport)
        @Update
        suspend fun updateHydrometerReport(report: HydrometerReport)
        @Delete
        suspend fun deleteHydrometerReport(report: HydrometerReport)
        @Query("SELECT * FROM hydrometer_reports WHERE id = :id")
        suspend fun getHydrometerReportById(id: String): HydrometerReport?
        @Query("SELECT * FROM hydrometer_reports ORDER BY testDate DESC")
        fun getAllHydrometerReports(): Flow<List<HydrometerReport>>
        @Query("SELECT * FROM hydrometer_reports WHERE boreholeId = :boreholeId")
        fun getHydrometerReportsForBorehole(boreholeId: String): Flow<List<HydrometerReport>>

        // --- (إضافة جديدة) Permeability Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertPermeabilityReport(report: PermeabilityReport)
        @Update
        suspend fun updatePermeabilityReport(report: PermeabilityReport)
        @Delete
        suspend fun deletePermeabilityReport(report: PermeabilityReport)
        @Query("SELECT * FROM permeability_reports WHERE id = :id")
        suspend fun getPermeabilityReportById(id: String): PermeabilityReport?
        @Query("SELECT * FROM permeability_reports ORDER BY testDate DESC")
        fun getAllPermeabilityReports(): Flow<List<PermeabilityReport>>
        @Query("SELECT * FROM permeability_reports WHERE boreholeId = :boreholeId")
        fun getPermeabilityReportsForBorehole(boreholeId: String): Flow<List<PermeabilityReport>>

        // --- (إضافة جديدة) Dcp Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertDcpReport(report: DcpReport)
        @Update
        suspend fun updateDcpReport(report: DcpReport)
        @Delete
        suspend fun deleteDcpReport(report: DcpReport)
        @Query("SELECT * FROM dcp_reports WHERE id = :id")
        suspend fun getDcpReportById(id: String): DcpReport?
        @Query("SELECT * FROM dcp_reports ORDER BY testDate DESC")
        fun getAllDcpReports(): Flow<List<DcpReport>>
        @Query("SELECT * FROM dcp_reports WHERE boreholeId = :boreholeId")
        fun getDcpReportsForBorehole(boreholeId: String): Flow<List<DcpReport>>

        // --- (إضافة جديدة) MaterialStrength Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertMaterialStrengthReport(report: MaterialStrengthReport)
        @Update
        suspend fun updateMaterialStrengthReport(report: MaterialStrengthReport)
        @Delete
        suspend fun deleteMaterialStrengthReport(report: MaterialStrengthReport)
        @Query("SELECT * FROM material_strength_reports WHERE id = :id")
        suspend fun getMaterialStrengthReportById(id: String): MaterialStrengthReport?
        @Query("SELECT * FROM material_strength_reports ORDER BY testDate DESC")
        fun getAllMaterialStrengthReports(): Flow<List<MaterialStrengthReport>>
        @Query("SELECT * FROM material_strength_reports WHERE boreholeId = :boreholeId")
        fun getMaterialStrengthReportsForBorehole(boreholeId: String): Flow<List<MaterialStrengthReport>>

        // --- (إضافة جديدة) Fwd Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertFwdReport(report: FwdReport)
        @Update
        suspend fun updateFwdReport(report: FwdReport)
        @Delete
        suspend fun deleteFwdReport(report: FwdReport)
        @Query("SELECT * FROM fwd_reports WHERE id = :id")
        suspend fun getFwdReportById(id: String): FwdReport?
        @Query("SELECT * FROM fwd_reports ORDER BY testDate DESC")
        fun getAllFwdReports(): Flow<List<FwdReport>>
        @Query("SELECT * FROM fwd_reports WHERE projectId = :projectId")
        fun getFwdReportsForProject(projectId: String): Flow<List<FwdReport>>

        // --- (إضافة جديدة) AggregateSg Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertAggregateSgReport(report: AggregateSgReport)
        @Update
        suspend fun updateAggregateSgReport(report: AggregateSgReport)
        @Delete
        suspend fun deleteAggregateSgReport(report: AggregateSgReport)
        @Query("SELECT * FROM aggregate_sg_reports WHERE id = :id")
        suspend fun getAggregateSgReportById(id: String): AggregateSgReport?
        @Query("SELECT * FROM aggregate_sg_reports ORDER BY testDate DESC")
        fun getAllAggregateSgReports(): Flow<List<AggregateSgReport>>
        @Query("SELECT * FROM aggregate_sg_reports WHERE boreholeId = :boreholeId")
        fun getAggregateSgReportsForBorehole(boreholeId: String): Flow<List<AggregateSgReport>>

        // --- (إضافة جديدة) UnitWeight Reports ---
        @Insert(onConflict = OnConflictStrategy.REPLACE)
        suspend fun insertUnitWeightReport(report: UnitWeightReport)
        @Update
        suspend fun updateUnitWeightReport(report: UnitWeightReport)
        @Delete
        suspend fun deleteUnitWeightReport(report: UnitWeightReport)
        @Query("SELECT * FROM unit_weight_reports WHERE id = :id")
        suspend fun getUnitWeightReportById(id: String): UnitWeightReport?
        @Query("SELECT * FROM unit_weight_reports ORDER BY testDate DESC")
        fun getAllUnitWeightReports(): Flow<List<UnitWeightReport>>
        @Query("SELECT * FROM unit_weight_reports WHERE boreholeId = :boreholeId")
        fun getUnitWeightReportsForBorehole(boreholeId: String): Flow<List<UnitWeightReport>>
    }