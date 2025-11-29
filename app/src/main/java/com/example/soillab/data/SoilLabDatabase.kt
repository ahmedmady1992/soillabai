package com.example.soillab.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import com.example.soillab.reports.settings.OrganizationProfile
import com.example.soillab.reports.settings.OrganizationProfileDao

import com.example.soillab.aggquality.*
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.cbr.CBRReport
import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.data.offline.MapTileEntity
import com.example.soillab.data.offline.OfflineMapDao
import com.example.soillab.dcp.DcpReport
import com.example.soillab.directshear.DirectShearReport
import com.example.soillab.triaxial.TriaxialTestReport
import com.example.soillab.unconfined.UnconfinedTestReport
import com.example.soillab.fielddensity.SandConeReport
import com.example.soillab.fwd.FwdReport
import com.example.soillab.hydrometer.HydrometerReport
import com.example.soillab.liquidlimittest.AtterbergReport
import com.example.soillab.permeability.PermeabilityReport
import com.example.soillab.proctor.ProctorReport
import com.example.soillab.proctor.ProctorTypeConverters
import com.example.soillab.resilientmodulus.ResilientModulusReport
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import com.example.soillab.specificgravity.SpecificGravityReport
import com.example.soillab.strength.MaterialStrengthReport
import com.example.soillab.project.Project
import com.example.soillab.project.Borehole
import com.example.soillab.consolidation.ConsolidationDao


@Database(
    entities = [
        Project::class,
        Borehole::class,
        Specification::class,
        ReportSummary::class,
        OrganizationProfile::class,
        AtterbergReport::class,
        SieveAnalysisReport::class,
        SpecificGravityReport::class,
        HydrometerReport::class,
        ProctorReport::class,
        CBRReport::class,
        SandConeReport::class,
        DcpReport::class,
        OversizeCorrectionReport::class,
        LAAbrasionReport::class,
        ParticleShapeReport::class,
        SoundnessReport::class,
        ClayLumpsReport::class,
        SandEquivalentReport::class,
        AggregateSgReport::class,
        UnitWeightReport::class,
        ResilientModulusReport::class,
        DirectShearReport::class,
        UnconfinedTestReport::class,
        TriaxialTestReport::class,
        ConsolidationTestReport::class,
        PermeabilityReport::class,
        MaterialStrengthReport::class,
        FwdReport::class,
        MapTileEntity::class
    ],
    version = 20, // Incremented version
    exportSchema = false
)
@TypeConverters(RoomConverters::class, ProctorTypeConverters::class)
abstract class SoilLabDatabase : RoomDatabase() {

    abstract fun reportDao(): ReportDao
    abstract fun projectDao(): ProjectDao
    abstract fun sieveDao(): SieveDao
    abstract fun proctorDao(): ProctorDao
    abstract fun cbrDao(): CbrDao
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

    // Added missing Test DAOs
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
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_9_10,
                        MIGRATION_11_12,
                        MIGRATION_19_20 // Added new migration
                    )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val tables = listOf(
                    "atterberg_reports", "cbr_reports", "sieve_reports", "proctor_reports",
                    "gs_reports", "sand_cone_reports", "la_abrasion_reports",
                    "particle_shape_reports", "soundness_reports", "clay_lumps_reports",
                    "sand_equivalent_reports"
                )
                for (table in tables) {
                    try {
                        db.execSQL("ALTER TABLE `$table` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                        db.execSQL("CREATE INDEX IF NOT EXISTS `index_${table}_boreholeId` ON `$table` (`boreholeId`)")
                    } catch (_: Exception) { } // Replaced e with _
                }
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `projects` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `client` TEXT NOT NULL, `location` TEXT NOT NULL, `dateCreated` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `boreholes` (`id` TEXT NOT NULL, `projectId` TEXT NOT NULL, `name` TEXT NOT NULL, `depth` REAL NOT NULL, `dateCreated` TEXT NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_boreholes_projectId` ON `boreholes` (`projectId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `resilient_modulus_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `testInfo` TEXT NOT NULL, `sampleHeight` REAL REAL NOT NULL, `sampleDiameter` REAL NOT NULL, `testType` TEXT NOT NULL, `sequences` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_resilient_modulus_reports_boreholeId` ON `resilient_modulus_reports` (`boreholeId`)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE `boreholes` ADD COLUMN `latitude` REAL")
                } catch (_: Exception) {} // Ignore if exists // Replaced e with _
                try {
                    db.execSQL("ALTER TABLE `boreholes` ADD COLUMN `longitude` REAL")
                } catch (_: Exception) {} // Ignore if exists // Replaced e with _
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `oversize_correction_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `data` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_oversize_correction_reports_boreholeId` ON `oversize_correction_reports` (`boreholeId`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `direct_shear_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `data` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_direct_shear_reports_boreholeId` ON `direct_shear_reports` (`boreholeId`)")

                db.execSQL("CREATE TABLE IF NOT EXISTS `unconfined_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `data` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_unconfined_reports_boreholeId` ON `unconfined_reports` (`boreholeId`)")

                db.execSQL("CREATE TABLE IF NOT EXISTS `triaxial_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `data` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_triaxial_reports_boreholeId` ON `triaxial_reports` (`boreholeId`)")

                db.execSQL("CREATE TABLE IF NOT EXISTS `consolidation_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `data` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_consolidation_reports_boreholeId` ON `consolidation_reports` (`boreholeId`)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `hydrometer_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `data` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hydrometer_reports_boreholeId` ON `hydrometer_reports` (`boreholeId`)")

                db.execSQL("CREATE TABLE IF NOT EXISTS `permeability_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `testType` TEXT NOT NULL, `data` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_permeability_reports_boreholeId` ON `permeability_reports` (`boreholeId`)")

                db.execSQL("CREATE TABLE IF NOT EXISTS `dcp_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `readings` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_dcp_reports_boreholeId` ON `dcp_reports` (`boreholeId`)")

                db.execSQL("CREATE TABLE IF NOT EXISTS `material_strength_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `testType` TEXT NOT NULL, `data` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_material_strength_reports_boreholeId` ON `material_strength_reports` (`boreholeId`)")

                db.execSQL("CREATE TABLE IF NOT EXISTS `fwd_reports` (`id` TEXT NOT NULL, `projectId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `data` TEXT NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_fwd_reports_projectId` ON `fwd_reports` (`projectId`)")

                db.execSQL("CREATE TABLE IF NOT EXISTS `aggregate_sg_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `testType` TEXT NOT NULL, `data` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_aggregate_sg_reports_boreholeId` ON `aggregate_sg_reports` (`boreholeId`)")

                db.execSQL("CREATE TABLE IF NOT EXISTS `unit_weight_reports` (`id` TEXT NOT NULL, `boreholeId` TEXT NOT NULL, `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, `data` TEXT NOT NULL, `result` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_unit_weight_reports_boreholeId` ON `unit_weight_reports` (`boreholeId`)")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `map_tiles` (`x` INTEGER NOT NULL, `y` INTEGER NOT NULL, `zoom` INTEGER NOT NULL, `data` BLOB NOT NULL, `timestamp` INTEGER NOT NULL, PRIMARY KEY(`x`, `y`, `zoom`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_map_tiles_x_y_zoom` ON `map_tiles` (`x`, `y`, `zoom`)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `organization_profile` (
                        `id` INTEGER NOT NULL, 
                        `clientTitle` TEXT NOT NULL DEFAULT '', 
                        `clientName` TEXT NOT NULL DEFAULT '', 
                        `clientLogoUri` TEXT, 
                        `consultantTitle` TEXT NOT NULL DEFAULT '', 
                        `consultantName` TEXT NOT NULL DEFAULT '', 
                        `consultantLogoUri` TEXT, 
                        `contractorTitle` TEXT NOT NULL DEFAULT '', 
                        `contractorName` TEXT NOT NULL DEFAULT '', 
                        `contractorLogoUri` TEXT, 
                        `reportMainTitle` TEXT NOT NULL DEFAULT 'LABORATORY TEST REPORT', 
                        `footerTestedByTitle` TEXT NOT NULL DEFAULT 'Tested By', 
                        `footerCheckedByTitle` TEXT NOT NULL DEFAULT 'Checked By', 
                        `footerApprovedByTitle` TEXT NOT NULL DEFAULT 'Approved By', 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())

                db.execSQL("INSERT OR IGNORE INTO `organization_profile` (`id`) VALUES (0)")
            }
        }

        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `unconfined_test_reports` (
                        `id` TEXT NOT NULL,
                        `boreholeId` TEXT NOT NULL,
                        `boreholeNo` TEXT NOT NULL,
                        `sampleNo` TEXT NOT NULL,
                        `sampleDescription` TEXT NOT NULL,
                        `testDate` TEXT NOT NULL,
                        `testedBy` TEXT NOT NULL,
                        `checkedBy` TEXT NOT NULL,
                        `data` TEXT NOT NULL,
                        `result` TEXT,
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_unconfined_test_reports_boreholeId` ON `unconfined_test_reports` (`boreholeId`)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `triaxial_test_reports` (
                        `id` TEXT NOT NULL,
                        `boreholeId` TEXT NOT NULL,
                        `boreholeNo` TEXT NOT NULL,
                        `sampleNo` TEXT NOT NULL,
                        `sampleDescription` TEXT NOT NULL,
                        `testDate` TEXT NOT NULL,
                        `testedBy` TEXT NOT NULL,
                        `checkedBy` TEXT NOT NULL,
                        `data` TEXT NOT NULL,
                        `result` TEXT,
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_triaxial_test_reports_boreholeId` ON `triaxial_test_reports` (`boreholeId`)")

                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `consolidation_test_reports` (
                        `id` TEXT NOT NULL,
                        `boreholeId` TEXT NOT NULL,
                        `boreholeNo` TEXT NOT NULL,
                        `sampleNo` TEXT NOT NULL,
                        `sampleDescription` TEXT NOT NULL,
                        `testDate` TEXT NOT NULL,
                        `testedBy` TEXT NOT NULL,
                        `checkedBy` TEXT NOT NULL,
                        `data` TEXT NOT NULL,
                        `result` TEXT,
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_consolidation_test_reports_boreholeId` ON `consolidation_test_reports` (`boreholeId`)")
            }
        }
    }
}
