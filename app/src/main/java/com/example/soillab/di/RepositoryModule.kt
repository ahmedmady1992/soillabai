package com.example.soillab.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// 1. استيراد ProjectRepository من المسار الصحيح

// 2. استيراد ReportsRepository من المسار الصحيح
import com.example.soillab.reports.*

// 3. استيراد باقي المستودعات (تأكد من وجود Impl لكل واجهة في ملفاتها)
import com.example.soillab.sieveanalysis.repo.SieveRepository
import com.example.soillab.sieveanalysis.repo.SieveRepositoryImpl

import com.example.soillab.liquidlimittest.repo.AtterbergRepository
import com.example.soillab.liquidlimittest.repo.AtterbergRepositoryImpl

import com.example.soillab.hydrometer.repo.HydrometerRepository
import com.example.soillab.hydrometer.repo.HydrometerRepositoryImpl

import com.example.soillab.specificgravity.repo.SpecificGravityRepository
import com.example.soillab.specificgravity.repo.SpecificGravityRepositoryImpl

import com.example.soillab.proctor.repo.ProctorRepository
import com.example.soillab.proctor.repo.ProctorRepositoryImpl

import com.example.soillab.fielddensity.repo.SandConeRepository
import com.example.soillab.fielddensity.repo.SandConeRepositoryImpl

import com.example.soillab.cbr.repo.CbrRepository
import com.example.soillab.cbr.repo.CbrRepositoryImpl

import com.example.soillab.dcp.repo.DcpRepository
import com.example.soillab.dcp.repo.DcpRepositoryImpl

import com.example.soillab.correction.repo.OversizeCorrectionRepository
import com.example.soillab.correction.repo.OversizeCorrectionRepositoryImpl

import com.example.soillab.directshear.repo.DirectShearRepository
import com.example.soillab.directshear.repo.DirectShearRepositoryImpl

import com.example.soillab.unconfined.repo.UnconfinedRepository
import com.example.soillab.unconfined.repo.UnconfinedRepositoryImpl

import com.example.soillab.triaxial.repo.TriaxialRepository
import com.example.soillab.triaxial.repo.TriaxialRepositoryImpl

import com.example.soillab.consolidation.repo.ConsolidationRepository
import com.example.soillab.consolidation.repo.ConsolidationRepositoryImpl

import com.example.soillab.permeability.repo.PermeabilityRepository
import com.example.soillab.permeability.repo.PermeabilityRepositoryImpl

import com.example.soillab.aggregate.repo.AggregatePropertiesRepository
import com.example.soillab.aggregate.repo.AggregatePropertiesRepositoryImpl

import com.example.soillab.aggquality.repo.AggQualityRepository
import com.example.soillab.aggquality.repo.AggQualityRepositoryImpl

import com.example.soillab.strength.repo.MaterialStrengthRepository
import com.example.soillab.strength.repo.MaterialStrengthRepositoryImpl

import com.example.soillab.resilientmodulus.repo.ResilientModulusRepository
import com.example.soillab.resilientmodulus.repo.ResilientModulusRepositoryImpl

import com.example.soillab.fwd.repo.FwdRepository
import com.example.soillab.fwd.repo.FwdRepositoryImpl
import com.example.soillab.repository.ProjectRepository
import com.example.soillab.repository.ProjectRepositoryImpl

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    // -----------------------------------------------------------
    // 1. الأساسيات (Projects & Reports Hub)
    // -----------------------------------------------------------

    @Binds
    @Singleton
    abstract fun bindProjectRepository(
        impl: ProjectRepositoryImpl
    ): ProjectRepository

    @Binds
    @Singleton
    abstract fun bindReportsRepository(
        impl: ReportsRepositoryImpl
    ): ReportsRepository

    // -----------------------------------------------------------
    // 2. تصنيف التربة (Classification)
    // -----------------------------------------------------------

    @Binds
    @Singleton
    abstract fun bindSieveRepository(
        impl: SieveRepositoryImpl
    ): SieveRepository

    @Binds
    @Singleton
    abstract fun bindAtterbergRepository(
        impl: AtterbergRepositoryImpl
    ): AtterbergRepository

    @Binds
    @Singleton
    abstract fun bindHydrometerRepository(
        impl: HydrometerRepositoryImpl
    ): HydrometerRepository

    @Binds
    @Singleton
    abstract fun bindSpecificGravityRepository(
        impl: SpecificGravityRepositoryImpl
    ): SpecificGravityRepository

    // -----------------------------------------------------------
    // 3. الدمك والكثافة (Compaction & Density)
    // -----------------------------------------------------------

    @Binds
    @Singleton
    abstract fun bindProctorRepository(
        impl: ProctorRepositoryImpl
    ): ProctorRepository

    @Binds
    @Singleton
    abstract fun bindSandConeRepository(
        impl: SandConeRepositoryImpl
    ): SandConeRepository

    @Binds
    @Singleton
    abstract fun bindCbrRepository(
        impl: CbrRepositoryImpl
    ): CbrRepository

    @Binds
    @Singleton
    abstract fun bindDcpRepository(
        impl: DcpRepositoryImpl
    ): DcpRepository

    @Binds
    @Singleton
    abstract fun bindOversizeCorrectionRepository(
        impl: OversizeCorrectionRepositoryImpl
    ): OversizeCorrectionRepository

    // -----------------------------------------------------------
    // 4. قوة القص والجيوتقنية (Shear Strength & Geotechnical)
    // -----------------------------------------------------------

    @Binds
    @Singleton
    abstract fun bindDirectShearRepository(
        impl: DirectShearRepositoryImpl
    ): DirectShearRepository

    @Binds
    @Singleton
    abstract fun bindUnconfinedRepository(
        impl: UnconfinedRepositoryImpl
    ): UnconfinedRepository

    @Binds
    @Singleton
    abstract fun bindTriaxialRepository(
        impl: TriaxialRepositoryImpl
    ): TriaxialRepository

    @Binds
    @Singleton
    abstract fun bindConsolidationRepository(
        impl: ConsolidationRepositoryImpl
    ): ConsolidationRepository

    @Binds
    @Singleton
    abstract fun bindPermeabilityRepository(
        impl: PermeabilityRepositoryImpl
    ): PermeabilityRepository

    // -----------------------------------------------------------
    // 5. الركام والطرق (Aggregate & Asphalt/Roads)
    // -----------------------------------------------------------

    @Binds
    @Singleton
    abstract fun bindAggregatePropertiesRepository(
        impl: AggregatePropertiesRepositoryImpl
    ): AggregatePropertiesRepository

    @Binds
    @Singleton
    abstract fun bindAggQualityRepository(
        impl: AggQualityRepositoryImpl
    ): AggQualityRepository

    @Binds
    @Singleton
    abstract fun bindMaterialStrengthRepository(
        impl: MaterialStrengthRepositoryImpl
    ): MaterialStrengthRepository

    @Binds
    @Singleton
    abstract fun bindResilientModulusRepository(
        impl: ResilientModulusRepositoryImpl
    ): ResilientModulusRepository

    @Binds
    @Singleton
    abstract fun bindFwdRepository(
        impl: FwdRepositoryImpl
    ): FwdRepository
}