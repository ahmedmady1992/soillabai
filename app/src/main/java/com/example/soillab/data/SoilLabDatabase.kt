package com.example.soillab.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * تعريف قاعدة البيانات الرئيسية للتطبيق باستخدام Room.
 * (محدثة بالإصدار 7 والترحيل الكامل لجميع الاختبارات)
 */
@Database(
    entities = [
        Project::class,
        Borehole::class,
        AtterbergReport::class,
        CBRReport::class,
        SieveAnalysisReport::class,
        Specification::class,
        ProctorReport::class,
        SpecificGravityReport::class,
        SandConeReport::class,
        LAAbrasionReport::class,
        ParticleShapeReport::class,
        SoundnessReport::class,
        ClayLumpsReport::class,
        SandEquivalentReport::class,
        ResilientModulusReport::class,
        OversizeCorrectionReport::class,
        DirectShearReport::class,
        UnconfinedTestReport::class,
        TriaxialTestReport::class,
        ConsolidationTestReport::class,

        // --- (إضافة جديدة) إضافة الكيانات 7 الجديدة ---
        HydrometerReport::class,
        PermeabilityReport::class,
        DcpReport::class,
        MaterialStrengthReport::class,
        FwdReport::class,
        AggregateSgReport::class,
        UnitWeightReport::class
        // --- (نهاية الإضافة) ---
    ],
    version = 7, // (تمت الترقية إلى 7)
    exportSchema = false
)
@TypeConverters(RoomConverters::class)
abstract class SoilLabDatabase : RoomDatabase() {
    abstract fun reportDao(): ReportDao

    companion object {
        @Volatile
        private var INSTANCE: SoilLabDatabase? = null

        // (ترحيل من 1 إلى 2: إضافة 11 حقل boreholeId + 11 فهرس)
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // إضافة الأعمدة
                db.execSQL("ALTER TABLE `atterberg_reports` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cbr_reports` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `sieve_reports` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `proctor_reports` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `gs_reports` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `sand_cone_reports` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `la_abrasion_reports` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `particle_shape_reports` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `soundness_reports` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `clay_lumps_reports` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `sand_equivalent_reports` ADD COLUMN `boreholeId` TEXT NOT NULL DEFAULT ''")
                //  🟢  (التصحيح) إضافة الفهارس المفقودة
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_atterberg_reports_boreholeId` ON `atterberg_reports` (`boreholeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_cbr_reports_boreholeId` ON `cbr_reports` (`boreholeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sieve_reports_boreholeId` ON `sieve_reports` (`boreholeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_proctor_reports_boreholeId` ON `proctor_reports` (`boreholeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_gs_reports_boreholeId` ON `gs_reports` (`boreholeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sand_cone_reports_boreholeId` ON `sand_cone_reports` (`boreholeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_la_abrasion_reports_boreholeId` ON `la_abrasion_reports` (`boreholeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_particle_shape_reports_boreholeId` ON `particle_shape_reports` (`boreholeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_soundness_reports_boreholeId` ON `soundness_reports` (`boreholeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_clay_lumps_reports_boreholeId` ON `clay_lumps_reports` (`boreholeId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_sand_equivalent_reports_boreholeId` ON `sand_equivalent_reports` (`boreholeId`)")
            }
        }

        // (ترحيل من 2 إلى 3: إضافة جداول المشاريع/الجسّات + جدول Mr)
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. إنشاء جدول المشاريع (Projects)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `projects` (
                        `id` TEXT NOT NULL, 
                        `name` TEXT NOT NULL, 
                        `client` TEXT NOT NULL, 
                        `location` TEXT NOT NULL, 
                        `dateCreated` TEXT NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                // 2. إنشاء جدول الجسّات (Boreholes)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `boreholes` (
                        `id` TEXT NOT NULL, 
                        `projectId` TEXT NOT NULL, 
                        `name` TEXT NOT NULL, 
                        `depth` REAL NOT NULL, 
                        `dateCreated` TEXT NOT NULL, 
                        PRIMARY KEY(`id`), 
                        FOREIGN KEY(`projectId`) REFERENCES `projects`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                // إنشاء فهرس للجسّات
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_boreholes_projectId` ON `boreholes` (`projectId`)")
                // 3. إنشاء جدول معامل المرونة (Resilient Modulus)
                // (ملاحظة: هذا النص لـ testInfo يفترض وجود TypeConverter)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `resilient_modulus_reports` (
                        `id` TEXT NOT NULL, 
                        `boreholeId` TEXT NOT NULL, 
                        `testInfo` TEXT NOT NULL, 
                        `sampleHeight` REAL NOT NULL, 
                        `sampleDiameter` REAL NOT NULL, 
                        `testType` TEXT NOT NULL, 
                        `sequences` TEXT NOT NULL, 
                        `result` TEXT, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                // إنشاء فهرس لـ Mr
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_resilient_modulus_reports_boreholeId` ON `resilient_modulus_reports` (`boreholeId`)")
            }
        }

        // 🟢 (ترحيل من 3 إلى 4: إضافة حقلي خط الطول وخط العرض لجدول Borehole)
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `boreholes` ADD COLUMN `latitude` REAL")
                db.execSQL("ALTER TABLE `boreholes` ADD COLUMN `longitude` REAL")
            }
        }

        // --- (إضافة جديدة) ترحيل من 4 إلى 5 ---
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. إنشاء جدول تصحيح الحجم الزائد (Oversize Correction)
                // يستخدم @Embedded لـ TestInfo، لذا يجب تفصيل الأعمدة
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `oversize_correction_reports` (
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
                // 2. إنشاء فهرس
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_oversize_correction_reports_boreholeId` ON `oversize_correction_reports` (`boreholeId`)")
            }
        }
        // --- (نهاية الإضافة) ---

        // --- (إضافة جديدة) ترحيل من 5 إلى 6 لجميع الاختبارات الجديدة ---
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. جدول القص المباشر (Direct Shear)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `direct_shear_reports` (
                        `id` TEXT NOT NULL, 
                        `boreholeId` TEXT NOT NULL, 
                        `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, 
                        `data` TEXT NOT NULL, 
                        `result` TEXT, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_direct_shear_reports_boreholeId` ON `direct_shear_reports` (`boreholeId`)")

                // 2. جدول الضغط غير المحصور (Unconfined)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `unconfined_reports` (
                        `id` TEXT NOT NULL, 
                        `boreholeId` TEXT NOT NULL, 
                        `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, 
                        `data` TEXT NOT NULL, 
                        `result` TEXT, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_unconfined_reports_boreholeId` ON `unconfined_reports` (`boreholeId`)")

                // 3. جدول الثلاثي المحاور (Triaxial)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `triaxial_reports` (
                        `id` TEXT NOT NULL, 
                        `boreholeId` TEXT NOT NULL, 
                        `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, 
                        `data` TEXT NOT NULL, 
                        `result` TEXT, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_triaxial_reports_boreholeId` ON `triaxial_reports` (`boreholeId`)")

                // 4. جدول الانضغاط (Consolidation)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `consolidation_reports` (
                        `id` TEXT NOT NULL, 
                        `boreholeId` TEXT NOT NULL, 
                        `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, 
                        `data` TEXT NOT NULL, 
                        `result` TEXT, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_consolidation_reports_boreholeId` ON `consolidation_reports` (`boreholeId`)")
            }
        }
        // --- (نهاية الإضافة) ---

        // --- (إضافة جديدة) ترحيل من 6 إلى 7 للاختبارات الجديدة ---
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Hydrometer
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `hydrometer_reports` (
                        `id` TEXT NOT NULL, 
                        `boreholeId` TEXT NOT NULL, 
                        `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, 
                        `data` TEXT NOT NULL, 
                        `result` TEXT, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_hydrometer_reports_boreholeId` ON `hydrometer_reports` (`boreholeId`)")

                // 2. Permeability
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `permeability_reports` (
                        `id` TEXT NOT NULL, 
                        `boreholeId` TEXT NOT NULL, 
                        `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, 
                        `testType` TEXT NOT NULL, 
                        `data` TEXT NOT NULL, 
                        `result` TEXT, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_permeability_reports_boreholeId` ON `permeability_reports` (`boreholeId`)")

                // 3. DCP
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `dcp_reports` (
                        `id` TEXT NOT NULL, 
                        `boreholeId` TEXT NOT NULL, 
                        `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, 
                        `readings` TEXT NOT NULL, 
                        `result` TEXT, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_dcp_reports_boreholeId` ON `dcp_reports` (`boreholeId`)")

                // 4. Material Strength (UCS/ITS)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `material_strength_reports` (
                        `id` TEXT NOT NULL, 
                        `boreholeId` TEXT NOT NULL, 
                        `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, 
                        `testType` TEXT NOT NULL, 
                        `data` TEXT NOT NULL, 
                        `result` TEXT, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_material_strength_reports_boreholeId` ON `material_strength_reports` (`boreholeId`)")

                // 5. FWD
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `fwd_reports` (
                        `id` TEXT NOT NULL, 
                        `projectId` TEXT NOT NULL, 
                        `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, 
                        `data` TEXT NOT NULL, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_fwd_reports_projectId` ON `fwd_reports` (`projectId`)")

                // 6. Aggregate SG
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `aggregate_sg_reports` (
                        `id` TEXT NOT NULL, 
                        `boreholeId` TEXT NOT NULL, 
                        `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, 
                        `testType` TEXT NOT NULL, 
                        `data` TEXT NOT NULL, 
                        `result` TEXT, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_aggregate_sg_reports_boreholeId` ON `aggregate_sg_reports` (`boreholeId`)")

                // 7. Unit Weight
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `unit_weight_reports` (
                        `id` TEXT NOT NULL, 
                        `boreholeId` TEXT NOT NULL, 
                        `boreholeNo` TEXT NOT NULL, `sampleNo` TEXT NOT NULL, `sampleDescription` TEXT NOT NULL, `testDate` TEXT NOT NULL, `testedBy` TEXT NOT NULL, `checkedBy` TEXT NOT NULL, 
                        `data` TEXT NOT NULL, 
                        `result` TEXT, 
                        PRIMARY KEY(`id`)
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_unit_weight_reports_boreholeId` ON `unit_weight_reports` (`boreholeId`)")
            }
        }
        // --- (نهاية الإضافة) ---


        fun getDatabase(context: Context): SoilLabDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SoilLabDatabase::class.java,
                    "soil_lab_database"
                )
                    // 🟢 إضافة الترحيل 6->7
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}