package com.example.soillab.di

import android.content.Context
import androidx.room.Room
import com.example.soillab.asphalt.common.AsphaltDao
import com.example.soillab.data.ConsolidationDao
import com.example.soillab.data.ReportDao
import com.example.soillab.data.SoilLabDatabase
import com.example.soillab.data.UnitWeightDao
import com.example.soillab.data.offline.OfflineMapDao
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.data.ReportSummaryDao
import com.example.soillab.data.AggregateReportDao
import com.example.soillab.data.AtterbergDao
import com.example.soillab.data.ChatDao
import com.example.soillab.data.CbrDao
import com.example.soillab.data.LaAbrasionDao
import com.example.soillab.data.SoundnessDao
import com.example.soillab.data.ClayLumpsDao
import com.example.soillab.data.SandEquivalentDao
import com.example.soillab.data.ParticleShapeDao
import com.example.soillab.data.DcpDao
import com.example.soillab.data.DirectShearDao
import com.example.soillab.data.FwdDao
import com.example.soillab.data.HydrometerDao
import com.example.soillab.data.MaterialStrengthDao
import com.example.soillab.data.OversizeCorrectionDao
import com.example.soillab.data.PermeabilityDao
import com.example.soillab.data.ProctorDao
import com.example.soillab.data.ResilientModulusDao
import com.example.soillab.data.SandConeDao
import com.example.soillab.data.SieveDao
import com.example.soillab.data.SpecificGravityDao
import com.example.soillab.data.TriaxialDao
import com.example.soillab.data.UnconfinedDao
import com.example.soillab.data.UnconfinedTestDao
import com.example.soillab.data.TriaxialTestDao
import com.example.soillab.data.ConsolidationTestDao
import com.example.soillab.data.RelativeDensityDao
import com.example.soillab.kml.KmlDao
import com.example.soillab.library.LibraryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SoilLabDatabase {
        return SoilLabDatabase.getDatabase(context)
    }

    @Provides
    fun provideReportDao(db: SoilLabDatabase): ReportDao {
        return db.reportDao()
    }

    @Provides
    fun provideOfflineMapDao(db: SoilLabDatabase): OfflineMapDao {
        return db.offlineMapDao()
    }

    @Provides
    @Singleton
    fun provideOrganizationProfileDao(db: SoilLabDatabase): OrganizationProfileDao {
        return db.organizationProfileDao()
    }

    @Provides
    fun provideProjectDao(db: SoilLabDatabase): ProjectDao {
        return db.projectDao()
    }

    @Provides
    fun provideConsolidationDao(db: SoilLabDatabase): ConsolidationDao {
        return db.consolidationDao()
    }

    @Provides
    fun provideReportSummaryDao(db: SoilLabDatabase): ReportSummaryDao {
        return db.reportSummaryDao()
    }

    @Provides
    fun provideAggregateReportDao(db: SoilLabDatabase): AggregateReportDao {
        return db.aggregateReportDao()
    }

    @Provides
    fun provideAtterbergDao(db: SoilLabDatabase): AtterbergDao {
        return db.atterbergDao()
    }

    @Provides
    fun provideCbrDao(db: SoilLabDatabase): CbrDao {
        return db.cbrDao()
    }

    @Provides
    fun provideLaAbrasionDao(db: SoilLabDatabase): LaAbrasionDao {
        return db.laAbrasionDao()
    }

    @Provides
    fun provideSoundnessDao(db: SoilLabDatabase): SoundnessDao {
        return db.soundnessDao()
    }

    @Provides
    fun provideClayLumpsDao(db: SoilLabDatabase): ClayLumpsDao {
        return db.clayLumpsDao()
    }

    @Provides
    fun provideSandEquivalentDao(db: SoilLabDatabase): SandEquivalentDao {
        return db.sandEquivalentDao()
    }

    @Provides
    fun provideParticleShapeDao(db: SoilLabDatabase): ParticleShapeDao {
        return db.particleShapeDao()
    }

    @Provides
    fun provideDcpDao(db: SoilLabDatabase): DcpDao {
        return db.dcpDao()
    }

    @Provides
    fun provideDirectShearDao(db: SoilLabDatabase): DirectShearDao {
        return db.directShearDao()
    }

    @Provides
    fun provideFwdDao(db: SoilLabDatabase): FwdDao {
        return db.fwdDao()
    }

    @Provides
    fun provideHydrometerDao(db: SoilLabDatabase): HydrometerDao {
        return db.hydrometerDao()
    }

    @Provides
    fun provideMaterialStrengthDao(db: SoilLabDatabase): MaterialStrengthDao {
        return db.materialStrengthDao()
    }

    @Provides
    fun provideOversizeCorrectionDao(db: SoilLabDatabase): OversizeCorrectionDao {
        return db.oversizeCorrectionDao()
    }

    @Provides
    fun providePermeabilityDao(db: SoilLabDatabase): PermeabilityDao {
        return db.permeabilityDao()
    }

    @Provides
    fun provideProctorDao(db: SoilLabDatabase): ProctorDao {
        return db.proctorDao()
    }

    @Provides
    fun provideResilientModulusDao(db: SoilLabDatabase): ResilientModulusDao {
        return db.resilientModulusDao()
    }

    @Provides
    fun provideSandConeDao(db: SoilLabDatabase): SandConeDao {
        return db.sandConeDao()
    }

    @Provides
    fun provideSieveDao(db: SoilLabDatabase): SieveDao {
        return db.sieveDao()
    }

    @Provides
    fun provideSpecificGravityDao(db: SoilLabDatabase): SpecificGravityDao {
        return db.specificGravityDao()
    }

    @Provides
    fun provideTriaxialDao(db: SoilLabDatabase): TriaxialDao {
        return db.triaxialDao()
    }

    @Provides
    fun provideUnconfinedDao(db: SoilLabDatabase): UnconfinedDao {
        return db.unconfinedDao()
    }

    @Provides
    fun provideUnconfinedTestDao(db: SoilLabDatabase): UnconfinedTestDao {
        return db.unconfinedTestDao()
    }

    @Provides
    fun provideTriaxialTestDao(db: SoilLabDatabase): TriaxialTestDao {
        return db.triaxialTestDao()
    }

    @Provides
    fun provideConsolidationTestDao(db: SoilLabDatabase): ConsolidationTestDao {
        return db.consolidationTestDao()
    }

    @Provides
    fun provideRelativeDensityDao(db: SoilLabDatabase): RelativeDensityDao {
        return db.relativeDensityDao()
    }
    
    @Provides
    fun provideUnitWeightDao(db: SoilLabDatabase): UnitWeightDao {
        return db.unitWeightDao()
    }

    @Provides
    fun provideChatDao(db: SoilLabDatabase): ChatDao {
        return db.chatDao()
    }

    @Provides
    fun provideKmlDao(db: SoilLabDatabase): KmlDao {
        return db.kmlDao()
    }

    @Provides
    fun provideLibraryDao(db: SoilLabDatabase): LibraryDao {
        return db.libraryDao()
    }

    @Provides
    fun provideAsphaltDao(db: SoilLabDatabase): AsphaltDao {
        return db.asphaltDao()
    }
}
