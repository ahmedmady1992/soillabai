package com.example.soillab.di

import android.content.Context
import com.example.soillab.data.ReportDao
import com.example.soillab.data.SoilLabDatabase
import com.example.soillab.data.offline.OfflineMapDao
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
    fun provideReportDao(database: SoilLabDatabase): ReportDao {
        return database.reportDao()
    }


    @Provides
    fun provideOfflineMapDao(database: SoilLabDatabase): OfflineMapDao {
        return database.offlineMapDao()
    }
}