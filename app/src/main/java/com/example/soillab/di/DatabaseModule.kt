package com.example.soillab.di

import android.content.Context
import androidx.room.Room
import com.example.soillab.consolidation.ConsolidationDao
import com.example.soillab.reports.ReportDao
import com.example.soillab.data.SoilLabDatabase
import com.example.soillab.data.offline.OfflineMapDao
import com.example.soillab.project.ProjectDao
import com.example.soillab.reports.settings.OrganizationProfileDao
import com.example.soillab.reports.SpecificationDao // Added import
import com.example.soillab.data.ReportSummaryDao // Added import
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
        return Room.databaseBuilder(
            context,
            SoilLabDatabase::class.java,
            "soil_lab_database"
        )
            .addMigrations(SoilLabDatabase.MIGRATION_11_12)
            .fallbackToDestructiveMigration() // للخيار الآمن أثناء التطوير
            .build()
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

    @Provides // Added
    fun provideSpecificationDao(db: SoilLabDatabase): SpecificationDao {
        return db.specificationDao()
    }

    @Provides // Added
    fun provideReportSummaryDao(db: SoilLabDatabase): ReportSummaryDao {
        return db.reportSummaryDao()
    }
}