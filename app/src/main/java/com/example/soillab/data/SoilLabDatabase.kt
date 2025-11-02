package com.example.soillab.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * (تحديث جذري)
 * تعريف قاعدة البيانات الرئيسية للتطبيق باستخدام Room.
 *
 * - entities: قائمة بجميع الجداول (Entities) التي ستديرها قاعدة البيانات.
 * (تمت إضافة جميع أنواع التقارير الـ 12 + جدول المواصفات المخصصة).
 * - version: رقم إصدار قاعدة البيانات (يجب زيادته عند تغيير المخطط).
 * - exportSchema = false: لإيقاف تحذير Kapt الخاص بتصدير المخطط.
 */
@Database(
    entities = [
        AtterbergReport::class,
        CBRReport::class,
        SieveAnalysisReport::class,
        Specification::class, // جدول المواصفات المخصصة
        ProctorReport::class,
        SpecificGravityReport::class,
        SandConeReport::class,
        LAAbrasionReport::class,
        ParticleShapeReport::class,
        SoundnessReport::class,
        ClayLumpsReport::class,
        SandEquivalentReport::class
    ],
    version = 1,
    exportSchema = false // <-- لإخفاء التحذير
)
@TypeConverters(RoomConverters::class) // <-- إخبار Room باستخدام ملف المحولات
abstract class SoilLabDatabase : RoomDatabase() {

    // دالة مجردة للحصول على واجهة الوصول للبيانات (DAO)
    abstract fun reportDao(): ReportDao

    companion object {
        // @Volatile يضمن أن تكون المتغيرات مرئية لجميع الخيوط (Threads)
        @Volatile
        private var INSTANCE: SoilLabDatabase? = null

        // دالة لإنشاء أو جلب النسخة الوحيدة (Singleton) من قاعدة البيانات
        fun getDatabase(context: Context): SoilLabDatabase {
            // إذا كانت النسخة موجودة، قم بإرجاعها
            return INSTANCE ?: synchronized(this) {
                // إذا لم تكن موجودة، قم بإنشائها
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SoilLabDatabase::class.java,
                    "soil_lab_database" // اسم ملف قاعدة البيانات
                )
                    // (اختياري) في التطوير، يمكن السماح بتدمير وإعادة بناء قاعدة البيانات
                    // .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                // إرجاع النسخة الجديدة
                instance
            }
        }
    }
}

