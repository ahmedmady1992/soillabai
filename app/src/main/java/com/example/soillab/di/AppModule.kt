package com.example.soillab.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    // Database provisioning moved to DatabaseModule.kt
    // Add other application-level dependencies here if needed
}
