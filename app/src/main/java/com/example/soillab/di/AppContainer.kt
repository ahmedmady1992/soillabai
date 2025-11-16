package com.example.soillab.di

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.soillab.SoilLabApplication
import com.example.soillab.aggregate.AggregateSgViewModel
import com.example.soillab.aggregate.UnitWeightViewModel
import com.example.soillab.aggquality.ClayLumpsViewModel
import com.example.soillab.aggquality.LAAbrasionViewModel
import com.example.soillab.aggquality.ParticleShapeViewModel
import com.example.soillab.aggquality.SandEquivalentViewModel
import com.example.soillab.aggquality.SoundnessViewModel
import com.example.soillab.cbr.CBRViewModel
import com.example.soillab.consolidation.ConsolidationViewModel
import com.example.soillab.correction.OversizeCorrectionViewModel
import com.example.soillab.data.IReportRepository
import com.example.soillab.data.SoilLabDatabase
import com.example.soillab.data.TestReportRepository
import com.example.soillab.data.reportsDataStore
import com.example.soillab.dcp.DcpViewModel
import com.example.soillab.directshear.DirectShearViewModel
import com.example.soillab.fielddensity.SandConeViewModel
import com.example.soillab.fwd.FwdViewModel
import com.example.soillab.hydrometer.HydrometerViewModel
import com.example.soillab.liquidlimittest.AtterbergCoreViewModel
import com.example.soillab.permeability.PermeabilityViewModel
import com.example.soillab.proctor.ProctorViewModel
import com.example.soillab.project.BoreholeViewModel
import com.example.soillab.project.ProjectDetailsViewModel
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.reports.ReportsViewModel
import com.example.soillab.resilientmodulus.ResilientViewModel
import com.example.soillab.search.SearchViewModel
import com.example.soillab.sieveanalysis.SieveAnalysisViewModel
import com.example.soillab.specificgravity.SpecificGravityViewModel
import com.example.soillab.strength.MaterialStrengthViewModel
import com.example.soillab.triaxial.TriaxialViewModel
import com.example.soillab.unconfined.UnconfinedViewModel
import com.example.soillab.util.LanguageViewModel
import com.example.soillab.util.ThemeViewModel

/**
 * حاوية الاعتماديات على مستوى التطبيق.
 */
interface AppContainer {
    val reportRepository: IReportRepository
    val dataStore: DataStore<Preferences> // 🟢 (إضافة)
}

/**
 * التنفيذ الفعلي لـ AppContainer الذي يوفر مثيل ReportRepository
 * باستخدام قاعدة بيانات Room.
 */
class AppDataContainer(private val context: Context) : AppContainer {
    override val reportRepository: IReportRepository by lazy {
        TestReportRepository(SoilLabDatabase.getDatabase(context).reportDao())
    }
    // 🟢 (إضافة) توفير DataStore
    override val dataStore: DataStore<Preferences> by lazy {
        context.reportsDataStore
    }
}

/**
 * يوفر Factory لإنشاء ViewModels.
 * يتيح هذا لـ ViewModels الحصول على الاعتماديات (مثل ReportRepository)
 * دون معرفة كيفية إنشائها.
 */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        // --- ViewModels الرئيسية وإدارة المشاريع ---
        initializer {
            ProjectViewModel(
                soillabApplication().container.reportRepository,
                soillabApplication().container.dataStore // 🟢 (تصحيح) إضافة dataStore
            )
        }
        initializer {
            ProjectDetailsViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            BoreholeViewModel(
                this.createSavedStateHandle(),
                soillabApplication().container.reportRepository
            )
        }

        // --- ViewModels للاختبارات المعملية ---
        initializer {
            AtterbergCoreViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            SieveAnalysisViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            CBRViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            ProctorViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            SpecificGravityViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            SandConeViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            ResilientViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            OversizeCorrectionViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }

        // --- (إضافة جديدة) Direct Shear ViewModel ---
        initializer {
            DirectShearViewModel(
                this.createSavedStateHandle(),
                soillabApplication().container.reportRepository
            )
        }

        // --- (إضافة جديدة) Unconfined Compression ViewModel ---
        initializer {
            UnconfinedViewModel(
                this.createSavedStateHandle(),
                soillabApplication().container.reportRepository
            )
        }

        // --- (إضافة جديدة) Triaxial ViewModel ---
        initializer {
            TriaxialViewModel(
                this.createSavedStateHandle(),
                soillabApplication().container.reportRepository
            )
        }

        // --- (إضافة جديدة) Consolidation ViewModel ---
        initializer {
            ConsolidationViewModel(
                this.createSavedStateHandle(),
                soillabApplication().container.reportRepository
            )
        }

        // --- 🟢 (إضافة جديدة) ViewModels من المراحل 1-7 ---

        initializer {
            HydrometerViewModel(
                // (لا يتطلب SavedStateHandle)
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            PermeabilityViewModel(
                // (لا يتطلب SavedStateHandle)
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            DcpViewModel(
                // (لا يتطلب SavedStateHandle)
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            MaterialStrengthViewModel(
                // (لا يتطلب SavedStateHandle)
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            FwdViewModel(
                // (لا يتطلب SavedStateHandle)
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            AggregateSgViewModel(
                // (لا يتطلب SavedStateHandle)
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            UnitWeightViewModel(
                // (لا يتطلب SavedStateHandle)
                soillabApplication().container.reportRepository
            )
        }

        // --- ViewModels لاختبارات جودة الركام ---
        initializer {
            LAAbrasionViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            ParticleShapeViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            ClayLumpsViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            SandEquivalentViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }
        initializer {
            // 🟢 (تصحيح) استخدام الاسم الصحيح SoundnessViewModel
            SoundnessViewModel(
                // ❌ (تصحيح) حذف SavedStateHandle
                soillabApplication().container.reportRepository
            )
        }


        // --- ViewModels للأدوات المساعدة ---
        initializer {
            ReportsViewModel(soillabApplication().container.reportRepository)
        }
        initializer {
            SearchViewModel(soillabApplication().container.reportRepository)
        }
        initializer {
            LanguageViewModel(soillabApplication())
        }
        initializer {
            ThemeViewModel(soillabApplication())
        }
    }
}

/**
 * دالة ملحقة (extension function) للحصول على مثيل التطبيق
 * من CreationExtras.
 */
fun CreationExtras.soillabApplication(): SoilLabApplication =
    (this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SoilLabApplication)