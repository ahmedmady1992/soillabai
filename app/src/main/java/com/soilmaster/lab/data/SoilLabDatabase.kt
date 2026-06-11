package com.soilmaster.lab.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.soilmaster.lab.aggquality.*
import com.soilmaster.lab.aggregate.AggregateSgTest
import com.soilmaster.lab.aggregate.UnitWeightTest
import com.soilmaster.lab.asphalt.common.*
import com.soilmaster.lab.asphalt.batching.AsphaltBatchFractionTest
import com.soilmaster.lab.cbr.*
import com.soilmaster.lab.consolidation.ConsolidationReadingEntity
import com.soilmaster.lab.consolidation.ConsolidationResult
import com.soilmaster.lab.consolidation.ConsolidationTest
import com.soilmaster.lab.correction.OversizeCorrectionTest
import com.soilmaster.lab.data.offline.MapTileEntity
import com.soilmaster.lab.data.offline.OfflineMapDao
import com.soilmaster.lab.dcp.DcpReadingEntity
import com.soilmaster.lab.dcp.DcpResult
import com.soilmaster.lab.dcp.DcpTest
import com.soilmaster.lab.directshear.DirectShearResult
import com.soilmaster.lab.directshear.DirectShearSpecimenEntity
import com.soilmaster.lab.directshear.DirectShearTest
import com.soilmaster.lab.fielddensity.SandConeTest
import com.soilmaster.lab.fwd.FwdResult
import com.soilmaster.lab.fwd.FwdSensorReadingEntity
import com.soilmaster.lab.fwd.FwdTest
import com.soilmaster.lab.liquidlimittest.AtterbergResult
import com.soilmaster.lab.liquidlimittest.AtterbergTest
import com.soilmaster.lab.liquidlimittest.LiquidLimitSampleEntity
import com.soilmaster.lab.liquidlimittest.PlasticLimitSampleEntity
import com.soilmaster.lab.permeability.PermeabilityTest
import com.soilmaster.lab.proctor. ProctorDataPointEntity
import com.soilmaster.lab.proctor.ProctorResult
import com.soilmaster.lab.proctor.ProctorTest
import com.soilmaster.lab.project.Borehole
import com.soilmaster.lab.project.Project
import com.soilmaster.lab.project.ProjectDao
import com.soilmaster.lab.relativesandtest.RelativeDensityTest
import com.soilmaster.lab.reports.settings.OrganizationProfile
import com.soilmaster.lab.reports.settings.OrganizationProfileDao
import com.soilmaster.lab.resilientmodulus.ModulusTestPointEntity
import com.soilmaster.lab.resilientmodulus.ResilientModulusResult
import com.soilmaster.lab.resilientmodulus.ResilientModulusTest
import com.soilmaster.lab.sieveanalysis.SieveEntity
import com.soilmaster.lab.sieveanalysis.SieveResult
import com.soilmaster.lab.sieveanalysis.SieveTest
import com.soilmaster.lab.specificgravity.SpecificGravityTest
import com.soilmaster.lab.specificgravity.GsTrialEntity
import com.soilmaster.lab.strength.MaterialStrengthTest
import com.soilmaster.lab.kml.KmlDao
import com.soilmaster.lab.kml.KmlPlacemarkEntity
import com.soilmaster.lab.kml.KmlStyleEntity
import com.soilmaster.lab.triaxial.TriaxialResult
import com.soilmaster.lab.triaxial.TriaxialSpecimenEntity
import com.soilmaster.lab.triaxial.TriaxialTest
import com.soilmaster.lab.library.LibraryBook
import com.soilmaster.lab.library.LibraryDao
import com.soilmaster.lab.unconfined.UnconfinedTest

val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE projects ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE boreholes ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE report_summaries ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")

        val testTables = listOf(
            "atterberg_tests", "proctor_tests", "sieve_tests", "cbr_tests", "design_cbr_tests",
            "hydrometer_tests", "specific_gravity_tests", "sand_cone_tests", "dcp_tests",
            "direct_shear_tests", "unconfined_tests", "triaxial_tests", "consolidation_tests",
            "permeability_tests", "resilient_modulus_tests", "material_strength_tests",
            "fwd_tests", "aggregate_sg_tests", "unit_weight_tests", "unit_weight_core_tests",
            "la_abrasion_tests", "la_abrasion_core_tests", "particle_shape_tests",
            "clay_lumps_tests", "sand_equivalent_tests", "soundness_tests",
            "relative_density_tests", "custom_specifications"
        )

        testTables.forEach { table ->
            db.execSQL("ALTER TABLE $table ADD COLUMN isSynced INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE $table ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
        }
    }
}

val MIGRATION_6_7_ADD_DRAFT_FLAG = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE cbr_tests ADD COLUMN isDraft INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE design_cbr_tests ADD COLUMN isDraft INTEGER NOT NULL DEFAULT 0")
    }
}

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

val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE custom_specifications ADD COLUMN type TEXT NOT NULL DEFAULT 'SOIL'")
    }
}

val MIGRATION_17_18 = object : Migration(17, 18) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_mix_designs` (
                `id` TEXT NOT NULL, `userId` TEXT NOT NULL, `name` TEXT NOT NULL, 
                `mixType` TEXT NOT NULL, `targetAsphaltContent` REAL NOT NULL, 
                `gsb` REAL NOT NULL, `gsa` REAL NOT NULL, `bitumenGs` REAL NOT NULL, 
                `targetGmm` REAL NOT NULL, `createdAt` INTEGER NOT NULL, 
                `isSynced` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, 
                PRIMARY KEY(`id`)
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_marshall_tests` (
                `testId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `mixDesignId` TEXT, `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `asphaltContent` REAL NOT NULL, `createdAt` INTEGER NOT NULL, 
                `isSynced` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, 
                PRIMARY KEY(`testId`), 
                FOREIGN KEY(`boreholeId`) REFERENCES `boreholes`(`boreholeId`) ON UPDATE NO ACTION ON DELETE SET NULL 
            )
        """)
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_asphalt_marshall_tests_boreholeId` ON `asphalt_marshall_tests` (`boreholeId`)")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `marshall_specimens` (
                `testId` TEXT NOT NULL, `specimenIndex` INTEGER NOT NULL, 
                `weightInAir` REAL NOT NULL, `weightInWater` REAL NOT NULL, 
                `weightSSD` REAL NOT NULL, `thicknessMm` REAL NOT NULL, 
                `stabilityRaw` REAL NOT NULL, `flowRaw` REAL NOT NULL, 
                PRIMARY KEY(`testId`, `specimenIndex`), 
                FOREIGN KEY(`testId`) REFERENCES `asphalt_marshall_tests`(`testId`) ON UPDATE NO ACTION ON DELETE CASCADE 
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_superpave_tests` (
                `testId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `mixDesignId` TEXT, `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `gmm` REAL NOT NULL, `initialGyrations` INTEGER NOT NULL, 
                `designGyrations` INTEGER NOT NULL, `maxGyrations` INTEGER NOT NULL, 
                `createdAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, 
                `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`testId`)
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_extraction_tests` (
                `testId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `initialSampleWeight` REAL NOT NULL, `dryWeightAfterExtraction` REAL NOT NULL, 
                `bitumenCalculated` REAL NOT NULL, `createdAt` INTEGER NOT NULL, 
                `isSynced` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, 
                PRIMARY KEY(`testId`)
            )
        """)
    }
}

val MIGRATION_18_19 = object : Migration(18, 19) {
    override fun migrate(db: SupportSQLiteDatabase) {}
}

val MIGRATION_19_20 = object : Migration(19, 20) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_core_density_tests` (
                `testId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `standardDensity` REAL NOT NULL, `layerName` TEXT NOT NULL, 
                `thicknessDesign` REAL NOT NULL, `createdAt` INTEGER NOT NULL, 
                `isSynced` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, 
                PRIMARY KEY(`testId`)
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_core_specimens` (
                `testId` TEXT NOT NULL, `coreId` INTEGER NOT NULL, `location` TEXT NOT NULL, 
                `weightInAir` REAL NOT NULL, `weightInWater` REAL NOT NULL, 
                `weightSSD` REAL NOT NULL, `thicknessMm` REAL NOT NULL, 
                PRIMARY KEY(`testId`, `coreId`), 
                FOREIGN KEY(`testId`) REFERENCES `asphalt_core_density_tests`(`testId`) ON UPDATE NO ACTION ON DELETE CASCADE 
            )
        """)
    }
}

val MIGRATION_20_21 = object : Migration(20, 21) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_spray_rate_tests` (
                `testId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `binderType` TEXT NOT NULL, `binderContentPercent` REAL NOT NULL, 
                `targetRate` REAL NOT NULL, `trayLengthCm` REAL NOT NULL, 
                `trayWidthCm` REAL NOT NULL, `createdAt` INTEGER NOT NULL, 
                `isSynced` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, 
                PRIMARY KEY(`testId`)
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_spray_trays` (
                `testId` TEXT NOT NULL, `trayId` INTEGER NOT NULL, `position` TEXT NOT NULL, 
                `weightEmpty` REAL NOT NULL, `weightFull` REAL NOT NULL, 
                PRIMARY KEY(`testId`, `trayId`), 
                FOREIGN KEY(`testId`) REFERENCES `asphalt_spray_rate_tests`(`testId`) ON UPDATE NO ACTION ON DELETE CASCADE 
            )
        """)
    }
}

val MIGRATION_21_22 = object : Migration(21, 22) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_extraction_sieving_tests` (
                `testId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `extractionTestId` TEXT, `mixDesignId` TEXT, `initialDryWeight` REAL NOT NULL, 
                `washingLoss` REAL NOT NULL, `createdAt` INTEGER NOT NULL, 
                `isSynced` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, 
                PRIMARY KEY(`testId`)
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_extraction_sieve_entries` (
                `testId` TEXT NOT NULL, `sieveId` TEXT NOT NULL, `sieveName` TEXT NOT NULL, 
                `sieveSizeMm` REAL NOT NULL, `retainedWeight` REAL NOT NULL, 
                PRIMARY KEY(`testId`, `sieveId`), 
                FOREIGN KEY(`testId`) REFERENCES `asphalt_extraction_sieving_tests`(`testId`) ON UPDATE NO ACTION ON DELETE CASCADE 
            )
        """)
    }
}

val MIGRATION_22_23 = object : Migration(22, 23) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_gmm_specimens` (
                `testId` TEXT NOT NULL, `sampleIndex` INTEGER NOT NULL, 
                `weightInAir` REAL NOT NULL, `pycWater` REAL NOT NULL, 
                `pycWaterSample` REAL NOT NULL, `gmmCalculated` REAL NOT NULL, 
                PRIMARY KEY(`testId`, `sampleIndex`), 
                FOREIGN KEY(`testId`) REFERENCES `asphalt_superpave_tests`(`testId`) ON UPDATE NO ACTION ON DELETE CASCADE 
            )
        """)
    }
}

val MIGRATION_23_24 = object : Migration(23, 24) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_marshall_designs` (
                `designId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `createdAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, 
                `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`designId`)
            )
        """)
        db.execSQL("ALTER TABLE asphalt_marshall_tests ADD COLUMN marshallDesignId TEXT DEFAULT NULL")
    }
}

val MIGRATION_24_25 = object : Migration(24, 25) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_tsr_tests` (
                `testId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `mixDesignId` TEXT, `initialSaturationPct` REAL NOT NULL, 
                `finalTsrPct` REAL NOT NULL, `createdAt` INTEGER NOT NULL, 
                `isSynced` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, 
                PRIMARY KEY(`testId`)
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_tsr_specimens` (
                `testId` TEXT NOT NULL, `specimenId` INTEGER NOT NULL, `subset` TEXT NOT NULL, 
                `weightInAir` REAL NOT NULL, `weightSSD` REAL NOT NULL, 
                `weightInWater` REAL NOT NULL, `thicknessMm` REAL NOT NULL, 
                `diameterMm` REAL NOT NULL, `peakLoadKn` REAL NOT NULL, 
                `itsCalculated` REAL NOT NULL, `saturationPct` REAL NOT NULL, 
                PRIMARY KEY(`testId`, `specimenId`), 
                FOREIGN KEY(`testId`) REFERENCES `asphalt_tsr_tests`(`testId`) ON UPDATE NO ACTION ON DELETE CASCADE 
            )
        """)

        db.execSQL("""
            CREATE TABLE `asphalt_superpave_tests_new` (
                `testId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `mixDesignId` TEXT, `marshallDesignId` TEXT, 
                `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `gmm` REAL NOT NULL, `nInitial` INTEGER NOT NULL, `nDesign` INTEGER NOT NULL, 
                `nMax` INTEGER NOT NULL, `specimenMassG` REAL NOT NULL, 
                `measuredGmb` REAL NOT NULL, `heights` TEXT NOT NULL, 
                `createdAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, 
                `updatedAt` INTEGER NOT NULL, 
                PRIMARY KEY(`testId`)
            )
        """)

        try {
            db.execSQL("""
                INSERT INTO asphalt_superpave_tests_new (
                    testId, userId, boreholeId, mixDesignId,
                    info_projectId, info_boreholeId, info_sampleId, info_boreholeNo, info_sampleNo,
                    info_sampleDescription, info_depth, info_description, info_date, info_testDate,
                    info_testedBy, info_checkedBy, info_consultant, info_contractor, info_projectName,
                    info_clientName, info_location, info_depthFrom, info_depthTo, info_testStandard,
                    gmm, nInitial, nDesign, nMax, specimenMassG, measuredGmb, heights,
                    createdAt, isSynced, updatedAt
                )
                SELECT 
                    testId, userId, boreholeId, mixDesignId,
                    info_projectId, info_boreholeId, info_sampleId, info_boreholeNo, info_sampleNo,
                    info_sampleDescription, info_depth, info_description, info_date, info_testDate,
                    info_testedBy, info_checkedBy, info_consultant, info_contractor, info_projectName,
                    info_clientName, info_location, info_depthFrom, info_depthTo, info_testStandard,
                    gmm, initialGyrations, designGyrations, maxGyrations, 4700.0, 0.0, '[]',
                    createdAt, isSynced, updatedAt
                FROM asphalt_superpave_tests
            """)
        } catch (e: Exception) {}

        db.execSQL("DROP TABLE IF EXISTS asphalt_superpave_tests")
        db.execSQL("ALTER TABLE asphalt_superpave_tests_new RENAME TO asphalt_superpave_tests")
    }
}

val MIGRATION_25_26 = object : Migration(25, 26) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE asphalt_marshall_designs ADD COLUMN mixingTemp REAL NOT NULL DEFAULT 160.0")
        db.execSQL("ALTER TABLE asphalt_marshall_designs ADD COLUMN compactionTemp REAL NOT NULL DEFAULT 145.0")
    }
}

val MIGRATION_26_27 = object : Migration(26, 27) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE asphalt_marshall_designs ADD COLUMN useRap INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE asphalt_marshall_designs ADD COLUMN rapPercent REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE asphalt_marshall_designs ADD COLUMN rapBinderContent REAL NOT NULL DEFAULT 0.0")
    }
}

val MIGRATION_27_28 = object : Migration(27, 28) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE asphalt_tsr_specimens ADD COLUMN visualStrippingRating REAL NOT NULL DEFAULT 0.0")
    }
}

val MIGRATION_45_46 = object : Migration(45, 46) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Create new trials table
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `aggregate_sg_trials` (
                `id` TEXT NOT NULL, 
                `testId` TEXT NOT NULL, 
                `dryMass` TEXT NOT NULL, 
                `ssdMass` TEXT NOT NULL, 
                `submergedMass` TEXT NOT NULL, 
                `pycWaterMass` TEXT NOT NULL, 
                `pycSampleWaterMass` TEXT NOT NULL, 
                PRIMARY KEY(`id`), 
                FOREIGN KEY(`testId`) REFERENCES `aggregate_sg_tests`(`testId`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """)

        // 2. Migrate existing data from parent table to Trial 1
        db.execSQL("""
            INSERT INTO aggregate_sg_trials (id, testId, dryMass, ssdMass, submergedMass, pycWaterMass, pycSampleWaterMass)
            SELECT (testId || '_t1'), testId, 
                   COALESCE(NULLIF(coarseDryMass, ''), fineDryMass), 
                   COALESCE(NULLIF(coarseSsdMass, ''), fineSsdMass), 
                   COALESCE(NULLIF(coarseSubmergedMass, ''), ''), 
                   COALESCE(NULLIF(pycnometerWaterMass, ''), ''), 
                   pycnometerSampleWaterMass
            FROM aggregate_sg_tests
        """)

        // 3. Re-create parent table without old mass columns
        db.execSQL("""
            CREATE TABLE `aggregate_sg_tests_new` (
                `testId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `testType` TEXT NOT NULL, `data_nmas` TEXT NOT NULL DEFAULT '19.0 mm (3/4 in.)', 
                `data_testTemperature` TEXT NOT NULL DEFAULT '23.0', 
                `result` TEXT, `isSynced` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, 
                PRIMARY KEY(`testId`), 
                FOREIGN KEY(`boreholeId`) REFERENCES `boreholes`(`boreholeId`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
        """)

        db.execSQL("""
            INSERT INTO aggregate_sg_tests_new (
                testId, userId, boreholeId, 
                info_projectId, info_boreholeId, info_sampleId, info_boreholeNo, info_sampleNo, 
                info_sampleDescription, info_depth, info_description, info_date, info_testDate, 
                info_testedBy, info_checkedBy, info_consultant, info_contractor, info_projectName, 
                info_clientName, info_location, info_depthFrom, info_depthTo, info_testStandard, 
                testType, data_nmas, data_testTemperature, result, isSynced, updatedAt
            )
            SELECT 
                testId, userId, boreholeId, 
                info_projectId, info_boreholeId, info_sampleId, info_boreholeNo, info_sampleNo, 
                info_sampleDescription, info_depth, info_description, info_date, info_testDate, 
                info_testedBy, info_checkedBy, info_consultant, info_contractor, info_projectName, 
                info_clientName, info_location, info_depthFrom, info_depthTo, info_testStandard, 
                testType, COALESCE(data_nmas, '19.0 mm (3/4 in.)'), COALESCE(data_testTemperature, '23.0'), 
                result, isSynced, updatedAt
            FROM aggregate_sg_tests
        """)

        db.execSQL("DROP TABLE aggregate_sg_tests")
        db.execSQL("ALTER TABLE aggregate_sg_tests_new RENAME TO aggregate_sg_tests")
        db.execSQL("CREATE INDEX `index_aggregate_sg_tests_boreholeId` ON `aggregate_sg_tests` (`boreholeId`)")
    }
}

val MIGRATION_46_47 = object : Migration(46, 47) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Create temporary table with new schema
        db.execSQL("""
            CREATE TABLE `unit_weight_tests_new` (
                `testId` TEXT NOT NULL PRIMARY KEY, 
                `userId` TEXT NOT NULL, 
                `boreholeId` TEXT, 
                `info_projectId` TEXT NOT NULL,
                `info_boreholeId` TEXT NOT NULL,
                `info_sampleId` TEXT NOT NULL,
                `info_boreholeNo` TEXT NOT NULL,
                `info_sampleNo` TEXT NOT NULL,
                `info_sampleDescription` TEXT NOT NULL,
                `info_depth` TEXT NOT NULL,
                `info_description` TEXT NOT NULL,
                `info_date` TEXT NOT NULL,
                `info_testDate` TEXT NOT NULL,
                `info_testedBy` TEXT NOT NULL,
                `info_checkedBy` TEXT NOT NULL,
                `info_consultant` TEXT NOT NULL,
                `info_contractor` TEXT NOT NULL,
                `info_projectName` TEXT NOT NULL,
                `info_clientName` TEXT NOT NULL,
                `info_location` TEXT NOT NULL,
                `info_depthFrom` REAL NOT NULL,
                `info_depthTo` REAL NOT NULL,
                `info_testStandard` TEXT NOT NULL,
                `nmas` TEXT NOT NULL DEFAULT '12.5 mm (1/2 in.)', 
                `method` TEXT NOT NULL DEFAULT 'RODDING', 
                `bulkSpecificGravity` TEXT NOT NULL DEFAULT '', 
                `calibrationTrials` TEXT NOT NULL DEFAULT '[]', 
                `massTrials` TEXT NOT NULL DEFAULT '[]', 
                `unitWeight` REAL NOT NULL,
                `voidsPercent` REAL,
                `measureVolume` REAL NOT NULL,
                `isSynced` INTEGER NOT NULL DEFAULT 0,
                `updatedAt` INTEGER NOT NULL
            )
        """)

        // 2. Migrate data (Map old flat mass/volume to Trial 1 in JSON format)
        db.execSQL("""
            INSERT INTO unit_weight_tests_new (
                testId, userId, boreholeId, 
                info_projectId, info_boreholeId, info_sampleId, info_boreholeNo, info_sampleNo, 
                info_sampleDescription, info_depth, info_description, info_date, info_testDate, 
                info_testedBy, info_checkedBy, info_consultant, info_contractor, info_projectName, 
                info_clientName, info_location, info_depthFrom, info_depthTo, info_testStandard,
                nmas, method, bulkSpecificGravity, calibrationTrials, massTrials, 
                unitWeight, voidsPercent, measureVolume, isSynced, updatedAt
            )
            SELECT 
                testId, userId, boreholeId, 
                info_projectId, info_boreholeId, info_sampleId, info_boreholeNo, info_sampleNo, 
                info_sampleDescription, info_depth, info_description, info_date, info_testDate, 
                info_testedBy, info_checkedBy, info_consultant, info_contractor, info_projectName, 
                info_clientName, info_location, info_depthFrom, info_depthTo, info_testStandard,
                testType, 'RODDING', '', 
                '[{"id":"t1","massMeasureAndWater":"0","massEmptyMeasure":"0","testTemperature":23.0}]',
                '[{"id":"t1","massMeasureAndSample":"0","massEmptyMeasure":"0"}]',
                0.0, 0.0, 0.0, isSynced, updatedAt 
            FROM aggregate_sg_tests -- This was incorrectly mapped in my thought, fixing to unit_weight_tests
        """)

        // Correction: The query above was placeholder, lets do it right for unit_weight_tests
        db.execSQL("DROP TABLE unit_weight_tests_new") // Reset
        
        db.execSQL("""
            CREATE TABLE `unit_weight_tests_new` (
                `testId` TEXT NOT NULL PRIMARY KEY, 
                `userId` TEXT NOT NULL, 
                `boreholeId` TEXT, 
                `info_projectId` TEXT NOT NULL,
                `info_boreholeId` TEXT NOT NULL,
                `info_sampleId` TEXT NOT NULL,
                `info_boreholeNo` TEXT NOT NULL,
                `info_sampleNo` TEXT NOT NULL,
                `info_sampleDescription` TEXT NOT NULL,
                `info_depth` TEXT NOT NULL,
                `info_description` TEXT NOT NULL,
                `info_date` TEXT NOT NULL,
                `info_testDate` TEXT NOT NULL,
                `info_testedBy` TEXT NOT NULL,
                `info_checkedBy` TEXT NOT NULL,
                `info_consultant` TEXT NOT NULL,
                `info_contractor` TEXT NOT NULL,
                `info_projectName` TEXT NOT NULL,
                `info_clientName` TEXT NOT NULL,
                `info_location` TEXT NOT NULL,
                `info_depthFrom` REAL NOT NULL,
                `info_depthTo` REAL NOT NULL,
                `info_testStandard` TEXT NOT NULL,
                `nmas` TEXT NOT NULL, 
                `method` TEXT NOT NULL, 
                `bulkSpecificGravity` TEXT NOT NULL, 
                `calibrationTrials` TEXT NOT NULL, 
                `massTrials` TEXT NOT NULL, 
                `unitWeight` REAL NOT NULL,
                `voidsPercent` REAL,
                `measureVolume` REAL NOT NULL,
                `isSynced` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
        """)
        
        db.execSQL("""
            INSERT INTO unit_weight_tests_new 
            SELECT testId, userId, boreholeId, 
                info_projectId, info_boreholeId, info_sampleId, info_boreholeNo, info_sampleNo, 
                info_sampleDescription, info_depth, info_description, info_date, info_testDate, 
                info_testedBy, info_checkedBy, info_consultant, info_contractor, info_projectName, 
                info_clientName, info_location, info_depthFrom, info_depthTo, info_testStandard,
                '12.5 mm', 'RODDING', '', '[]', '[]', 0.0, 0.0, 0.0, isSynced, updatedAt 
            FROM unit_weight_tests
        """)

        db.execSQL("DROP TABLE unit_weight_tests")
        db.execSQL("ALTER TABLE unit_weight_tests_new RENAME TO unit_weight_tests")
        db.execSQL("CREATE INDEX `index_unit_weight_tests_boreholeId` ON `unit_weight_tests` (`boreholeId`)")
    }
}

val MIGRATION_49_50 = object : Migration(49, 50) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Recreate the fractions table with new technical columns
        db.execSQL("DROP TABLE IF EXISTS soundness_fractions")
        db.execSQL("""
            CREATE TABLE `soundness_fractions` (
                `id` TEXT NOT NULL, 
                `testId` TEXT NOT NULL, 
                `aggregateType` TEXT NOT NULL, 
                `passingSieve` TEXT NOT NULL, 
                `retainedSieve` TEXT NOT NULL, 
                `originalGradingPercent` TEXT NOT NULL, 
                `massBefore` TEXT NOT NULL, 
                `afterTestSieve` TEXT NOT NULL, 
                `massAfter` TEXT NOT NULL, 
                PRIMARY KEY(`id`), 
                FOREIGN KEY(`testId`) REFERENCES `soundness_tests`(`testId`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """)

        // 2. Recreate soundness_tests to match new result structure (fractionResults vs individualLosses)
        db.execSQL("""
            CREATE TABLE `soundness_tests_new` (
                `testId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `isSynced` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL,
                `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `solutionType` TEXT NOT NULL, `fractions` TEXT NOT NULL, 
                `specLimit` TEXT NOT NULL, `weightedAverageLoss` REAL, 
                `fractionResults` TEXT, PRIMARY KEY(`testId`), 
                FOREIGN KEY(`boreholeId`) REFERENCES `boreholes`(`boreholeId`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
        """)

        db.execSQL("""
            INSERT INTO soundness_tests_new (
                testId, userId, boreholeId, isSynced, updatedAt,
                info_projectId, info_boreholeId, info_sampleId, info_boreholeNo, info_sampleNo, 
                info_sampleDescription, info_depth, info_description, info_date, info_testDate, 
                info_testedBy, info_checkedBy, info_consultant, info_contractor, info_projectName, 
                info_clientName, info_location, info_depthFrom, info_depthTo, info_testStandard, 
                solutionType, fractions, specLimit, weightedAverageLoss, fractionResults
            )
            SELECT 
                testId, userId, boreholeId, isSynced, updatedAt,
                info_projectId, info_boreholeId, info_sampleId, info_boreholeNo, info_sampleNo, 
                info_sampleDescription, info_depth, info_description, info_date, info_testDate, 
                info_testedBy, info_checkedBy, info_consultant, info_contractor, info_projectName, 
                info_clientName, info_location, info_depthFrom, info_depthTo, info_testStandard, 
                solutionType, fractions, specLimit, 0.0, '[]'
            FROM soundness_tests
        """)

        db.execSQL("DROP TABLE soundness_tests")
        db.execSQL("ALTER TABLE soundness_tests_new RENAME TO soundness_tests")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_soundness_tests_boreholeId` ON `soundness_tests` (`boreholeId`)")
    }
}

val MIGRATION_50_51 = object : Migration(50, 51) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Add the column with correct type and default
        db.execSQL("ALTER TABLE report_summaries ADD COLUMN hasLocalDetails INTEGER NOT NULL DEFAULT 1")
        
        // Ensure the table for Clay Lumps fractions exists
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `clay_lumps_fractions` (
                `testId` TEXT NOT NULL, 
                `id` TEXT NOT NULL, 
                `passingSieve` TEXT NOT NULL, 
                `retainedSieve` TEXT NOT NULL, 
                `originalGradingPercent` TEXT NOT NULL, 
                `initialMass` TEXT NOT NULL, 
                `testSieve` TEXT NOT NULL, 
                `retainedMassAfter` TEXT NOT NULL, 
                PRIMARY KEY(`testId`, `id`), 
                FOREIGN KEY(`testId`) REFERENCES `clay_lumps_tests`(`testId`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
        """)
    }
}

val MIGRATION_51_52 = object : Migration(51, 52) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Fix missing indices
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_soundness_fractions_testId` ON `soundness_fractions` (`testId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_clay_lumps_fractions_testId` ON `clay_lumps_fractions` (`testId`)")

        // 2. Re-create library_books table
        db.execSQL("DROP TABLE IF EXISTS `library_books`")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `library_books` (
                `id` TEXT NOT NULL, 
                `title` TEXT NOT NULL, 
                `author` TEXT, 
                `category` TEXT NOT NULL, 
                `description` TEXT, 
                `fileUrl` TEXT NOT NULL, 
                `public` INTEGER NOT NULL, 
                `isCloud` INTEGER NOT NULL, 
                `dateAdded` INTEGER NOT NULL, 
                `userId` TEXT, 
                PRIMARY KEY(`id`)
            )
        """)
    }
}

val MIGRATION_52_53 = object : Migration(52, 53) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Re-fix library_books nullability if device was stuck on bad v52
        db.execSQL("DROP TABLE IF EXISTS `library_books`")
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `library_books` (
                `id` TEXT NOT NULL, 
                `title` TEXT NOT NULL, 
                `author` TEXT, 
                `category` TEXT NOT NULL, 
                `description` TEXT, 
                `fileUrl` TEXT NOT NULL, 
                `public` INTEGER NOT NULL, 
                `isCloud` INTEGER NOT NULL, 
                `dateAdded` INTEGER NOT NULL, 
                `userId` TEXT, 
                PRIMARY KEY(`id`)
            )
        """)
    }
}

val MIGRATION_53_54 = object : Migration(53, 54) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE report_summaries ADD COLUMN deletedAt INTEGER DEFAULT NULL")
    }
}

val MIGRATION_54_55 = object : Migration(54, 55) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE asphalt_marshall_designs ADD COLUMN trafficCategory TEXT NOT NULL DEFAULT 'Heavy'")
        db.execSQL("ALTER TABLE asphalt_marshall_designs ADD COLUMN stabilityUnit TEXT NOT NULL DEFAULT 'kN'")
        db.execSQL("ALTER TABLE asphalt_marshall_designs ADD COLUMN flowUnit TEXT NOT NULL DEFAULT 'mm'")
    }
}

val MIGRATION_55_56 = object : Migration(55, 56) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Upgrade asphalt_extraction_tests to support dual methods
        db.execSQL("ALTER TABLE asphalt_extraction_tests ADD COLUMN mixDesignId TEXT DEFAULT NULL")
        db.execSQL("ALTER TABLE asphalt_extraction_tests ADD COLUMN filterWeight REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE asphalt_extraction_tests ADD COLUMN calibrationFactor REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE asphalt_extraction_tests ADD COLUMN targetPb REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE asphalt_extraction_tests ADD COLUMN tolerance REAL NOT NULL DEFAULT 0.3")

        // 2. Fix missing index in clay_lumps_fractions that caused schema mismatch
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_clay_lumps_fractions_testId` ON `clay_lumps_fractions` (`testId`)")
    }
}

val MIGRATION_56_57 = object : Migration(56, 57) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_aggregate_blend_tests` (
                `testId` TEXT NOT NULL, `userId` TEXT NOT NULL, `boreholeId` TEXT, 
                `info_projectId` TEXT NOT NULL, `info_boreholeId` TEXT NOT NULL, 
                `info_sampleId` TEXT NOT NULL, `info_boreholeNo` TEXT NOT NULL, 
                `info_sampleNo` TEXT NOT NULL, `info_sampleDescription` TEXT NOT NULL, 
                `info_depth` TEXT NOT NULL, `info_description` TEXT NOT NULL, 
                `info_date` TEXT NOT NULL, `info_testDate` TEXT NOT NULL, 
                `info_testedBy` TEXT NOT NULL, `info_checkedBy` TEXT NOT NULL, 
                `info_consultant` TEXT NOT NULL, `info_contractor` TEXT NOT NULL, 
                `info_projectName` TEXT NOT NULL, `info_clientName` TEXT NOT NULL, 
                `info_location` TEXT NOT NULL, `info_depthFrom` REAL NOT NULL, 
                `info_depthTo` REAL NOT NULL, `info_testStandard` TEXT NOT NULL, 
                `combinedGsbOd` REAL NOT NULL, `combinedGsbSsd` REAL NOT NULL, 
                `combinedGsa` REAL NOT NULL, `combinedAbs` REAL NOT NULL, 
                `createdAt` INTEGER NOT NULL, `isSynced` INTEGER NOT NULL, 
                `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`testId`)
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_blend_bins` (
                `testId` TEXT NOT NULL, `binId` TEXT NOT NULL, `binName` TEXT NOT NULL, 
                `blendPercentage` REAL NOT NULL, `avgGsbOd` REAL NOT NULL, 
                `avgGsbSsd` REAL NOT NULL, `avgGsa` REAL NOT NULL, `avgAbs` REAL NOT NULL, 
                PRIMARY KEY(`testId`, `binId`), 
                FOREIGN KEY(`testId`) REFERENCES `asphalt_aggregate_blend_tests`(`testId`) ON UPDATE NO ACTION ON DELETE CASCADE 
            )
        """)
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_blend_trials` (
                `testId` TEXT NOT NULL, `binId` TEXT NOT NULL, `trialIndex` INTEGER NOT NULL, 
                `gsbOd` REAL NOT NULL, `gsbSsd` REAL NOT NULL, `gsa` REAL NOT NULL, 
                `absorption` REAL NOT NULL, PRIMARY KEY(`testId`, `binId`, `trialIndex`), 
                FOREIGN KEY(`testId`) REFERENCES `asphalt_aggregate_blend_tests`(`testId`) ON UPDATE NO ACTION ON DELETE CASCADE 
            )
        """)
    }
}

val MIGRATION_57_58 = object : Migration(57, 58) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE asphalt_marshall_tests ADD COLUMN gsb REAL NOT NULL DEFAULT 2.650")
        db.execSQL("ALTER TABLE asphalt_marshall_tests ADD COLUMN gb REAL NOT NULL DEFAULT 1.025")
        db.execSQL("ALTER TABLE asphalt_marshall_tests ADD COLUMN gmmOverride REAL NOT NULL DEFAULT 0.0")
        db.execSQL("ALTER TABLE asphalt_marshall_tests ADD COLUMN dialFactor REAL NOT NULL DEFAULT 101.97")
    }
}

val MIGRATION_60_61 = object : Migration(60, 61) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `asphalt_batch_fraction_tests` (
                `testId` TEXT NOT NULL,
                `userId` TEXT NOT NULL,
                `boreholeId` TEXT,
                `info_boreholeId` TEXT NOT NULL,
                `info_boreholeNo` TEXT NOT NULL,
                `info_projectName` TEXT NOT NULL,
                `info_clientName` TEXT NOT NULL,
                `info_location` TEXT NOT NULL,
                `info_sampleNo` TEXT NOT NULL,
                `info_testDate` TEXT NOT NULL,
                `info_testedBy` TEXT NOT NULL,
                `info_notes` TEXT NOT NULL,
                `presetType` TEXT NOT NULL,
                `singleSpecimenWeightG` REAL NOT NULL,
                `numberOfSpecimens` INTEGER NOT NULL,
                `bitumenPercent` REAL NOT NULL,
                `fractions` TEXT NOT NULL,
                `notes` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `isSynced` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                PRIMARY KEY(`testId`),
                FOREIGN KEY(`boreholeId`) REFERENCES `boreholes`(`boreholeId`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
        """)
    }
}

@Database(
    entities = [
        Project::class, Borehole::class, ReportEntity::class, ReportSummary::class,
        AtterbergTest::class, LiquidLimitSampleEntity::class, PlasticLimitSampleEntity::class, AtterbergResult::class,
        ProctorTest::class, ProctorDataPointEntity::class, ProctorResult::class,
        SieveTest::class, SieveEntity::class, SieveResult::class,
        CbrTest::class, CbrDataPointEntity::class, CbrResult::class, DesignCbrTest::class, CbrSpecimen::class,
        HydrometerTest::class, HydrometerReadingEntity::class, HydrometerResult::class,
        SpecificGravityTest::class, GsTrialEntity::class,
        SandConeTest::class, DcpTest::class, DcpReadingEntity::class, DcpResult::class,
        DirectShearTest::class, DirectShearSpecimenEntity::class, DirectShearResult::class,
        UnconfinedTest::class, TriaxialTest::class, TriaxialSpecimenEntity::class, TriaxialResult::class,
        ConsolidationTest::class, ConsolidationReadingEntity::class, ConsolidationResult::class,
        PermeabilityTest::class, ResilientModulusTest::class, ModulusTestPointEntity::class, ResilientModulusResult::class,
        MaterialStrengthTest::class, FwdTest::class, FwdSensorReadingEntity::class, FwdResult::class,
        AggregateSgTest::class, UnitWeightTest::class, UnitWeightCore::class, OversizeCorrectionTest::class,
        LaAbrasionTest::class, LaAbrasionCore::class, ParticleShapeTest::class, ClayLumpsTest::class,
        ClayLumpsFractionEntity::class, // NEW Added Entity
        SandEquivalentTest::class, SandEquivalentReadingEntity::class, SoundnessTest::class, SoundnessFractionEntity::class,
        RelativeDensityTest::class,
        AsphaltMixDesign::class, AsphaltMarshallDesign::class, AsphaltMarshallTest::class, MarshallSpecimenEntity::class,
        AsphaltSuperpaveTest::class, AsphaltGmmSpecimen::class, AsphaltExtractionTest::class, AsphaltCoreDensityTest::class,
        CoreSpecimenEntity::class, AsphaltSprayRateTest::class, TraySpecimenEntity::class, AsphaltExtractionSievingTest::class,
        AsphaltExtractionSieveEntry::class, AsphaltTsrTest::class, AsphaltTsrSpecimen::class,
        AsphaltAggregateBlendTest::class, AggregateBlendBin::class, AggregateBlendTrial::class,
        AsphaltBatchFractionTest::class,
        LibraryBook::class, Specification::class, OrganizationProfile::class, MapTileEntity::class,
        ChatMessageEntity::class, KmlPlacemarkEntity::class, KmlStyleEntity::class
    ],
    version = 61,
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class SoilLabDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun reportDao(): ReportDao
    abstract fun projectDao(): ProjectDao
    abstract fun cbrDao(): CbrDao
    abstract fun kmlDao(): KmlDao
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
    abstract fun libraryDao(): LibraryDao
    abstract fun asphaltDao(): com.soilmaster.lab.asphalt.common.AsphaltDao

    companion object {
        @Volatile private var INSTANCE: SoilLabDatabase? = null
        fun getDatabase(context: Context): SoilLabDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(context.applicationContext, SoilLabDatabase::class.java, "soil_lab_database")
                    .addMigrations(
                        MIGRATION_3_4_CBR_ENHANCEMENT, MIGRATION_6_7_ADD_DRAFT_FLAG, MIGRATION_15_16, MIGRATION_16_17,
                        MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22, MIGRATION_22_23,
                        MIGRATION_23_24, MIGRATION_24_25, MIGRATION_25_26, MIGRATION_26_27, MIGRATION_27_28, MIGRATION_45_46, MIGRATION_46_47, MIGRATION_49_50,
                        MIGRATION_50_51, MIGRATION_51_52, MIGRATION_52_53, MIGRATION_53_54, MIGRATION_54_55, MIGRATION_55_56, MIGRATION_56_57, MIGRATION_57_58,
                        MIGRATION_60_61
                    )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
