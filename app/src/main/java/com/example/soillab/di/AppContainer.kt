package com.example.soillab.di

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.soillab.aggquality.ClayLumpsViewModel
import com.example.soillab.aggquality.LAAbrasionViewModel
import com.example.soillab.aggquality.ParticleShapeViewModel
import com.example.soillab.aggquality.SandEquivalentViewModel
import com.example.soillab.aggquality.SoundnessViewModel
import com.example.soillab.cbr.CBRViewModel
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.ReportDao
import com.example.soillab.data.SoilLabDatabase
import com.example.soillab.data.TestReportRepository
import com.example.soillab.fielddensity.SandConeViewModel
import com.example.soillab.liquidlimittest.AtterbergCoreViewModel
import com.example.soillab.proctor.ProctorViewModel
import com.example.soillab.reports.ReportsViewModel
import com.example.soillab.search.SearchViewModel
import com.example.soillab.sieveanalysis.SieveAnalysisViewModel
import com.example.soillab.specificgravity.SpecificGravityViewModel
import com.example.soillab.util.LanguageViewModel

// حاوية لتوفير الاعتماديات (مثل Repository) في التطبيق
class AppContainer(context: Context) {
    // 1. الاحتفاظ بـ Application context
    private val application = context.applicationContext as Application

    // --- (تعديل) إنشاء قاعدة البيانات و DAO ---
    // 1. إنشاء نسخة وحيدة من قاعدة بيانات Room
    // 🟢 التصحيح: استخدام getDatabase بدلاً من getInstance
    private val database = SoilLabDatabase.getDatabase(context)
    // 2. الحصول على واجهة الوصول للبيانات (DAO) من قاعدة البيانات
    private val reportDao = database.reportDao()
    // --- (نهاية التعديل) ---

    // --- (تعديل) تمرير DAO إلى المستودع بدلاً من Context ---
    // 3. إنشاء نسخة واحدة من مستودع التقارير وتمرير DAO إليه
    val reportRepository: IReportRepository = TestReportRepository(reportDao)
    // --- (نهاية التعديل) ---


    // 4. إنشاء المصنع هنا وتمرير الاعتماديات المطلوبة (Application و Repository)
    val viewModelFactory: AppViewModelFactory = AppViewModelFactory(application, reportRepository)
}

/**
 * مصنع (Factory) مخصص لإنشاء كائنات ViewModel.
 * تم تحديثه ليقبل Application و Repository
 */
class AppViewModelFactory(
    private val application: Application,
    private val repository: IReportRepository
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
            // --- إضافة ViewModel الخاص بالبحث ---
            modelClass.isAssignableFrom(SearchViewModel::class.java) -> {
                SearchViewModel(repository) as T
            }
            // --- (إضافة) ViewModels جودة الركام الجديدة ---
            modelClass.isAssignableFrom(SoundnessViewModel::class.java) -> {
                SoundnessViewModel(repository) as T
            }
            modelClass.isAssignableFrom(ClayLumpsViewModel::class.java) -> {
                ClayLumpsViewModel(repository) as T
            }
            modelClass.isAssignableFrom(SandEquivalentViewModel::class.java) -> {
                SandEquivalentViewModel(repository) as T
            }
            // --- (نهاية الإضافة) ---
            // --- نهاية ViewModels التي تحتاج Repository ---

            // --- ViewModels التي تحتاج Application (مثل AndroidViewModel) ---
            // (DataStore الخاص باللغة ما زال يعمل بشكل صحيح لأنه يستخدم "application")
            modelClass.isAssignableFrom(LanguageViewModel::class.java) -> {
                LanguageViewModel(application) as T
            }
            // (يمكن إضافة ThemeViewModel هنا أيضًا إذا لزم الأمر بنفس الطريقة)
            // --- نهاية معالجة ViewModels ---

            // إذا لم يتم التعرف على الفئة المطلوبة، إطلاق استثناء
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name} in AppViewModelFactory")
        }
    }
}
