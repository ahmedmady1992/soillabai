package com.example.soillab.di

import com.example.soillab.cbr.repo.CbrRepository
import com.example.soillab.cbr.repo.CbrRepositoryImpl
import com.example.soillab.data.repository.ProjectRepository
import com.example.soillab.data.repository.ProjectRepositoryImpl
import com.example.soillab.liquidlimittest.repo.AtterbergRepository
import com.example.soillab.liquidlimittest.repo.AtterbergRepositoryImpl
import com.example.soillab.proctor.repo.ProctorRepository
import com.example.soillab.proctor.repo.ProctorRepositoryImpl
import com.example.soillab.sieveanalysis.repo.SieveRepository
import com.example.soillab.sieveanalysis.repo.SieveRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    // المشاريع والجسات (تبقى في data.repository لأنها مشتركة)
    @Binds
    @Singleton
    abstract fun bindProjectRepository(
        impl: ProjectRepositoryImpl
    ): ProjectRepository

    // المناخل
    @Binds
    @Singleton
    abstract fun bindSieveRepository(
        impl: SieveRepositoryImpl
    ): SieveRepository

    // حدود أتربرج
    @Binds
    @Singleton
    abstract fun bindAtterbergRepository(
        impl: AtterbergRepositoryImpl
    ): AtterbergRepository

    // CBR
    @Binds
    @Singleton
    abstract fun bindCbrRepository(
        impl: CbrRepositoryImpl
    ): CbrRepository

    // بروكتور
    @Binds
    @Singleton
    abstract fun bindProctorRepository(
        impl: ProctorRepositoryImpl
    ): ProctorRepository
}