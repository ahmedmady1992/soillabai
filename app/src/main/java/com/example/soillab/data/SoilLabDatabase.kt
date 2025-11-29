package com.example.soillab.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgTest
import com.example.soillab.aggregate.UnitWeightTest
import com.example.soillab.cbr.*
import com.example.soillab.consolidation.ConsolidationReadingEntity
import com.example.soillab.consolidation.ConsolidationResult
import com.example.soillab.consolidation.ConsolidationTest
import com.example.soillab.correction.OversizeCorrectionTest
import com.example.soillab.data.offline.MapTileEntity
import com.example.soillab.data.offline.OfflineMapDao
import com.example.soillab.dcp.DcpReadingEntity
import com.example.soillab.dcp.DcpResult
import com.example.soillab.dcp.DcpTest
import com.example.soillab.directshear.DirectShearResult
import com.example.soillab.directshear.DirectShearSpecimenEntity
import com.example.soillab.directshear.DirectShearTest
import com.example.soillab.fielddensity.SandConeTest
import com.example.soillab.fwd.FwdResult
import com.example.soillab.fwd.FwdSensorReadingEntity
import com.example.soillab.fwd.FwdTest
import com.example.soillab.liquidlimittest.AtterbergResult
import com.example.soillab.liquidlimittest.AtterbergTest
import com.example.soillab.liquidlimittest.LiquidLimitSampleEntity
import com.example.soillab.liquidlimittest.PlasticLimitSampleEntity
import com.example.soillab.permeability.PermeabilityTest
import com.example.soillab.proctor.ProctorDataPointEntity
import com.example.soillab.proctor.ProctorResult
import com.example.soillab.proctor.ProctorTest
import com.example.soillab.project.Borehole
import com.example.soillab.project.Project
import com.example.soillab.project.ProjectDao
import com.example.soillab.relativesandtest.RelativeDensityTest
import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.resilientmodulus.ModulusTestPointEntity
import com.example.soillab.resilientmodulus.ResilientModulusResult
import com.example.soillab.resilientmodulus.ResilientModulusTest
import com.example.soillab.sieveanalysis.SieveEntity
import com.example.soillab.sieveanalysis.SieveResult
import com.example.soillab.sieveanalysis.SieveTest
import com.example.soillab.specificgravity.SpecificGravityTest
import com.example.soillab.strength.MaterialStrengthTest
import com.example.soillab.triaxial.TriaxialResult
import com.example.soillab.triaxial.TriaxialSpecimenEntity
import com.example.soillab.triaxial.TriaxialTest
import com.example.soillab.unconfined.UnconfinedTest

val MIGRATION_6_7_ADD_DRAFT_FLAG = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN isDraft INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE design_cbr_tests ADD COLUMN isDraft INTEGER NOT NULL DEFAULT 0")
    }
}

// ... other migrations remain the same
val MIGRATION_3_4_CBR_ENHANCEMENT = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN selectedStandard TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN testMode TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN swellInitialDial REAL DEFAULT NULL")
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN swellFinalDial REAL DEFAULT NULL")
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN swellPercent REAL DEFAULT NULL")
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN calibrationFactor REAL DEFAULT NULL")
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN provingRingSerial TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN calibrationDate INTEGER DEFAULT NULL")
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN isApproved INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN approvedBy TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN approvalDate INTEGER DEFAULT NULL")
    }
}

@Database(
    entities = [
        // Core Entities
        Project::class,
        Borehole::class,
        ReportEntity::class,
        ReportSummary::class,

        // Refactored Entities (ALL TESTS)
        AtterbergTest::class, LiquidLimitSampleEntity::class, PlasticLimitSampleEntity::class, AtterbergResult::class,
        ProctorTest::class, ProctorDataPointEntity::class, ProctorResult::class,
        SieveTest::class, SieveEntity::class, SieveResult::class,
        
        // CBR Entities (Updated)
        CbrTest::class, CbrDataPointEntity::class, CbrResult::class,
        DesignCbrTest::class, CbrSpecimen::class, // NEW Added Entities

        HydrometerTest::class, HydrometerReadingEntity::class, HydrometerResult::class,
        SpecificGravityTest::class,
        SandConeTest::class,
        DcpTest::class, DcpReadingEntity::class, DcpResult::class,
        DirectShearTest::class, DirectShearSpecimenEntity::class, DirectShearResult::class,
        UnconfinedTest::class,
        TriaxialTest::class, TriaxialSpecimenEntity::class, TriaxialResult::class,
        ConsolidationTest::class, ConsolidationReadingEntity::class, ConsolidationResult::class,
        PermeabilityTest::class,
        ResilientModulusTest::class, ModulusTestPointEntity::class, ResilientModulusResult::class,
        MaterialStrengthTest::class,
        FwdTest::class, FwdSensorReadingEntity::class, FwdResult::class,
        AggregateSgTest::class,
        UnitWeightTest::class, 
        UnitWeightCore::class, 
        OversizeCorrectionTest::class,
        LaAbrasionTest::class, 
        LaAbrasionCore::class, 
        ParticleShapeTest::class,
        ClayLumpsTest::class,
        SandEquivalentTest::class, SandEquivalentReadingEntity::class,
        SoundnessTest::class, SoundnessFractionEntity::class,
        RelativeDensityTest::class,

        // Auxiliary Entities
        Specification::class,
        OrganizationProfile::class,
        MapTileEntity::class
    ],
    version = 11, // Incremented version to 10
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class SoilLabDatabase : RoomDatabase() {

    abstract fun reportDao(): ReportDao
    abstract fun projectDao(): ProjectDao
    abstract fun cbrDao(): CbrDao
    // ... other DAOs
    abstract fun sieveDao(): SieveDao
    abstract fun proctorDao(): ProctorDao
    abstract fun sandConeDao(): SandConeDao
    abstract fun specificGravityDao(): SpecificGravityDao
    abstract fun aggregateReportDao(): AggregateReportDao
    abstract fun unitWeightDao(): UnitWeightDao 
    abstract fun hydrometerDao(): HydrometerDao
    abstract fun unconfinedDao(): UnconfinedDao
    abstract fun directShearDao(): DirectShearDao
    abstract fun triaxialDao(): TriaxialDao
    abstract fun consolidationDao(): ConsolidationDao
    abstract fun permeabilityDao(): PermeabilityDao
    abstract fun materialStrengthDao(): MaterialStrengthDao
    abstract fun fwdDao(): FwdDao
    abstract fun oversizeCorrectionDao(): OversizeCorrectionDao
    abstract fun resilientModulusDao(): ResilientModulusDao
    abstract fun atterbergDao(): AtterbergDao
    abstract fun clayLumpsDao(): ClayLumpsDao
    abstract fun laAbrasionDao(): LaAbrasionDao
    abstract fun particleShapeDao(): ParticleShapeDao
    abstract fun sandEquivalentDao(): SandEquivalentDao
    abstract fun soundnessDao(): SoundnessDao
    abstract fun dcpDao(): DcpDao
    abstract fun offlineMapDao(): OfflineMapDao
    abstract fun organizationProfileDao(): OrganizationProfileDao
    abstract fun reportSummaryDao(): ReportSummaryDao
    abstract fun relativeDensityDao(): RelativeDensityDao
    abstract fun unconfinedTestDao(): UnconfinedTestDao
    abstract fun triaxialTestDao(): TriaxialTestDao
    abstract fun consolidationTestDao(): ConsolidationTestDao

    companion object {
        @Volatile
        private var INSTANCE: SoilLabDatabase? = null

        fun getDatabase(context: Context): SoilLabDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SoilLabDatabase::class.java,
                    "soil_lab_database"
                )
                    .addMigrations(MIGRATION_3_4_CBR_ENHANCEMENT, MIGRATION_6_7_ADD_DRAFT_FLAG)
                    .fallbackToDestructiveMigration() // Allow destructive migration for dev changes
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
