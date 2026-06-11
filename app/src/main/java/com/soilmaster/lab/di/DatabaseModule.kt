package com.soilmaster.lab.di

import android.content.Context
import androidx.room.Room
import com.soilmaster.lab.asphalt.common.AsphaltDao
import com.soilmaster.lab.data.ConsolidationDao
import com.soilmaster.lab.data.ReportDao
import com.soilmaster.lab.data.SoilLabDatabase
import com.soilmaster.lab.data.UnitWeightDao
import com.soilmaster.lab.data.offline.OfflineMapDao
import com.soilmaster.lab.project.ProjectDao
import com.soilmaster.lab.reports.settings.OrganizationProfileDao
import com.soilmaster.lab.data.ReportSummaryDao
import com.soilmaster.lab.data.AggregateReportDao
import com.soilmaster.lab.data.AtterbergDao
import com.soilmaster.lab.data.ChatDao
import com.soilmaster.lab.data.CbrDao
import com.soilmaster.lab.data.LaAbrasionDao
import com.soilmaster.lab.data.SoundnessDao
import com.soilmaster.lab.data.ClayLumpsDao
import com.soilmaster.lab.data.SandEquivalentDao
import com.soilmaster.lab.data.ParticleShapeDao
import com.soilmaster.lab.data.DcpDao
import com.soilmaster.lab.data.DirectShearDao
import com.soilmaster.lab.data.FwdDao
import com.soilmaster.lab.data.HydrometerDao
import com.soilmaster.lab.data.MaterialStrengthDao
import com.soilmaster.lab.data.OversizeCorrectionDao
import com.soilmaster.lab.data.PermeabilityDao
import com.soilmaster.lab.data.ProctorDao
import com.soilmaster.lab.data.ResilientModulusDao
import com.soilmaster.lab.data.SandConeDao
import com.soilmaster.lab.data.SieveDao
import com.soilmaster.lab.data.SpecificGravityDao
import com.soilmaster.lab.data.TriaxialDao
import com.soilmaster.lab.data.UnconfinedDao
import com.soilmaster.lab.data.UnconfinedTestDao
import com.soilmaster.lab.data.TriaxialTestDao
import com.soilmaster.lab.data.ConsolidationTestDao
import com.soilmaster.lab.data.RelativeDensityDao
import com.soilmaster.lab.kml.KmlDao
import com.soilmaster.lab.library.LibraryDao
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
