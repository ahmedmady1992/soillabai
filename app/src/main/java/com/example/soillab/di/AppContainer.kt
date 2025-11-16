package com.example.soillab.di

import android.app.Application
import android.content.Context
// 🟢 (جديد) استيراد DataStore
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.soillab.aggquality.ClayLumpsViewModel
import com.example.soillab.aggquality.LAAbrasionViewModel
import com.example.soillab.aggquality.ParticleShapeViewModel
import com.example.soillab.aggquality.SandEquivalentViewModel
import com.example.soillab.aggquality.SoundnessViewModel
// 🟢 (إضافة جديدة)
import com.example.soillab.correction.OversizeCorrectionViewModel
import com.example.soillab.cbr.CBRViewModel
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.ReportDao
import com.example.soillab.data.SoilLabDatabase
// 🟢 (إضافة) استيراد المستودع
import com.example.soillab.data.TestReportRepository
// 🟢 (جديد) استيراد dataStore
import com.example.soillab.data.reportsDataStore
import com.example.soillab.fielddensity.SandConeViewModel
import com.example.soillab.liquidlimittest.AtterbergCoreViewModel
import com.example.soillab.proctor.ProctorViewModel
// 🟢 (إضافة) استيراد ViewModels المشاريع
import com.example.soillab.project.BoreholeViewModel
import com.example.soillab.project.ProjectDetailsViewModel // 🟢 (جديد)
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.reports.ReportsViewModel
import com.example.soillab.resilientmodulus.ResilientViewModel
import com.example.soillab.search.SearchViewModel
import com.example.soillab.sieveanalysis.SieveAnalysisViewModel
import com.example.soillab.specificgravity.SpecificGravityViewModel
import com.example.soillab.util.LanguageViewModel
// 🟢 (إضافة) استيراد ThemeViewModel
import com.example.soillab.util.ThemeViewModel

// حاوية لتوفير الاعتماديات (مثل Repository) في التطبيق
class AppContainer(context: Context) {
    // 1. الاحتفاظ بـ Application context
    private val application = context.applicationContext as Application

    // 🟢 (جديد) جلب DataStore
    private val dataStore = application.reportsDataStore

    // --- إنشاء قاعدة البيانات و DAO ---
    // 1. إنشاء نسخة وحيدة من قاعدة بيانات Room
    private val database = SoilLabDatabase.getDatabase(context)
    // 2. الحصول على واجهة الوصول للبيانات (DAO) من قاعدة البيانات
    private val reportDao = database.reportDao()
    // --- (نهاية) ---

    // --- تمرير DAO إلى المستودع بدلاً من Context ---
    // 3. إنشاء نسخة واحدة من مستودع التقارير وتمرير DAO إليه
    val reportRepository: IReportRepository = TestReportRepository(reportDao)
    // --- (نهاية) ---


    // 4. إنشاء المصنع هنا وتمرير الاعتماديات المطلوبة (Application و Repository)
    // 🟢 (تعديل) تمرير dataStore
    val viewModelFactory: AppViewModelFactory = AppViewModelFactory(application, reportRepository, dataStore)
}

/**
 * مصنع (Factory) مخصص لإنشاء كائنات ViewModel.
 * 🟢 (تعديل) قبول DataStore
 */
class AppViewModelFactory(
    private val application: Application,
    private val repository: IReportRepository,
    private val dataStore: DataStore<Preferences> // 🟢 (جديد)
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST") // لكبت التحذير عند تحويل النوع العام T
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        // تحديد ViewModel المطلوب إنشاؤه بناءً على الفئة المطلوبة (modelClass)
        return when {
            // --- ViewModels التي تحتاج Repository فقط ---
            modelClass.isAssignableFrom(AtterbergCoreViewModel::class.java) -> {
                AtterbergCoreViewModel(repository) as T
            }
            modelClass.isAssignableFrom(ReportsViewModel::class.java) -> {
                ReportsViewModel(repository) as T
            }
            modelClass.isAssignableFrom(CBRViewModel::class.java) -> {
                CBRViewModel(repository) as T
            }
            modelClass.isAssignableFrom(SieveAnalysisViewModel::class.java) -> {
                SieveAnalysisViewModel(repository) as T
            }
            modelClass.isAssignableFrom(ProctorViewModel::class.java) -> {
                ProctorViewModel(repository) as T
            }
            modelClass.isAssignableFrom(SpecificGravityViewModel::class.java) -> {
                SpecificGravityViewModel(repository) as T
            }
            modelClass.isAssignableFrom(SandConeViewModel::class.java) -> {
                SandConeViewModel(repository) as T
            }
            modelClass.isAssignableFrom(LAAbrasionViewModel::class.java) -> {
                LAAbrasionViewModel(repository) as T
            }
            modelClass.isAssignableFrom(ParticleShapeViewModel::class.java) -> {
                ParticleShapeViewModel(repository) as T
            }
            modelClass.isAssignableFrom(SearchViewModel::class.java) -> {
                SearchViewModel(repository) as T
            }
            modelClass.isAssignableFrom(SoundnessViewModel::class.java) -> {
                SoundnessViewModel(repository) as T
            }
            modelClass.isAssignableFrom(ClayLumpsViewModel::class.java) -> {
                ClayLumpsViewModel(repository) as T
            }
            modelClass.isAssignableFrom(SandEquivalentViewModel::class.java) -> {
                SandEquivalentViewModel(repository) as T
            }
            modelClass.isAssignableFrom(ResilientViewModel::class.java) -> {
                ResilientViewModel(repository) as T
            }
            // 🟢 (إضافة جديدة)
            modelClass.isAssignableFrom(OversizeCorrectionViewModel::class.java) -> {
                OversizeCorrectionViewModel(repository) as T
            }
            // 🟢 (تعديل) ViewModels المشاريع
            modelClass.isAssignableFrom(ProjectViewModel::class.java) -> {
                // 🟢 (تعديل) تمرير dataStore
                ProjectViewModel(repository, dataStore) as T
            }
            // 🟢 (جديد) إضافة VM تفاصيل المشروع
            modelClass.isAssignableFrom(ProjectDetailsViewModel::class.java) -> {
                ProjectDetailsViewModel(repository) as T
            }
            modelClass.isAssignableFrom(BoreholeViewModel::class.java) -> {
                BoreholeViewModel(repository) as T
            }
            // --- نهاية الإضافة ---

            // --- ViewModels التي تحتاج Application (مثل AndroidViewModel) ---
            modelClass.isAssignableFrom(LanguageViewModel::class.java) -> {
                LanguageViewModel(application) as T
            }
            // 🟢 (إضافة) إضافة ThemeViewModel
            modelClass.isAssignableFrom(ThemeViewModel::class.java) -> {
                ThemeViewModel(application) as T
            }
            // --- نهاية معالجة ViewModels ---

            // إذا لم يتم التعرف على الفئة المطلوبة، إطلاق استثناء
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name} in AppViewModelFactory")
        }
    }
}