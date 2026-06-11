package com.example.soillab.di

import android.content.Context
import com.example.soillab.reports.settings.ReportSettingsRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ReportModule {

    @Provides
    @Singleton
    fun provideReportSettingsRepository(@ApplicationContext context: Context): ReportSettingsRepository {
        return ReportSettingsRepository(context)
    }
}
