package com.soilmaster.lab.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

import com.soilmaster.lab.repository.ProjectRepository
import com.soilmaster.lab.repository.ProjectRepositoryImpl

import com.soilmaster.lab.reports.ReportsRepository
import com.soilmaster.lab.reports.ReportsRepositoryImpl

import com.soilmaster.lab.sieveanalysis.repo.SieveRepository
import com.soilmaster.lab.sieveanalysis.repo.SieveRepositoryImpl

import com.soilmaster.lab.liquidlimittest.repo.AtterbergRepository
import com.soilmaster.lab.liquidlimittest.repo.AtterbergRepositoryImpl

// import com.soilmaster.lab.hydrometer.repo.HydrometerRepository // Removed, as it's a concrete class with @Inject constructor

import com.soilmaster.lab.specificgravity.repo.SpecificGravityRepository
import com.soilmaster.lab.specificgravity.repo.SpecificGravityRepositoryImpl

import com.soilmaster.lab.proctor.repo.ProctorRepository
import com.soilmaster.lab.proctor.repo.ProctorRepositoryImpl

import com.soilmaster.lab.fielddensity.repo.SandConeRepository
import com.soilmaster.lab.fielddensity.repo.SandConeRepositoryImpl

import com.soilmaster.lab.cbr.repo.CbrRepository
import com.soilmaster.lab.cbr.repo.CbrRepositoryImpl

import com.soilmaster.lab.dcp.repo.DcpRepository
import com.soilmaster.lab.dcp.repo.DcpRepositoryImpl

import com.soilmaster.lab.correction.repo.OversizeCorrectionRepository
import com.soilmaster.lab.correction.repo.OversizeCorrectionRepositoryImpl

import com.soilmaster.lab.directshear.repo.DirectShearRepository
import com.soilmaster.lab.directshear.repo.DirectShearRepositoryImpl

import com.soilmaster.lab.unconfined.repo.UnconfinedRepository
import com.soilmaster.lab.unconfined.repo.UnconfinedRepositoryImpl

import com.soilmaster.lab.triaxial.repo.TriaxialRepository
import com.soilmaster.lab.triaxial.repo.TriaxialRepositoryImpl

import com.soilmaster.lab.consolidation.repo.ConsolidationRepository
import com.soilmaster.lab.consolidation.repo.ConsolidationRepositoryImpl

import com.soilmaster.lab.permeability.repo.PermeabilityRepository
import com.soilmaster.lab.permeability.repo.PermeabilityRepositoryImpl

import com.soilmaster.lab.aggregate.repo.AggregatePropertiesRepository
import com.soilmaster.lab.aggregate.repo.AggregatePropertiesRepositoryImpl

import com.soilmaster.lab.aggquality.repo.AggregateQualityRepository
import com.soilmaster.lab.aggquality.repo.AggregateQualityRepositoryImpl

import com.soilmaster.lab.strength.repo.MaterialStrengthRepository
import com.soilmaster.lab.strength.repo.MaterialStrengthRepositoryImpl

import com.soilmaster.lab.resilientmodulus.repo.ResilientModulusRepository
import com.soilmaster.lab.resilientmodulus.repo.ResilientModulusRepositoryImpl

import com.soilmaster.lab.fwd.repo.FwdRepository
import com.soilmaster.lab.fwd.repo.FwdRepositoryImpl
import com.soilmaster.lab.repository.BoreholeReportRepository
import com.soilmaster.lab.repository.BoreholeReportRepositoryImpl
import com.soilmaster.lab.aggregate.repo.AggregateUnitWeightRepository
import com.soilmaster.lab.aggregate.repo.AggregateUnitWeightRepositoryImpl
import com.soilmaster.lab.asphalt.repo.AsphaltRepository
import com.soilmaster.lab.asphalt.repo.AsphaltRepositoryImpl
import com.soilmaster.lab.relativesandtest.repo.RelativeDensityRepository
import com.soilmaster.lab.relativesandtest.repo.RelativeDensityRepositoryImpl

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
    
    @Binds
    @Singleton
    abstract fun bindBoreholeReportRepository(
        impl: BoreholeReportRepositoryImpl
    ): BoreholeReportRepository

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

    // @Binds // Removed, as HydrometerRepository is a concrete class with @Inject constructor
    // @Singleton
    // abstract fun bindHydrometerRepository(
    //     impl: HydrometerRepositoryImpl
    // ): HydrometerRepository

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

    @Binds
    @Singleton
    abstract fun bindRelativeDensityRepository(
        impl: RelativeDensityRepositoryImpl
    ): RelativeDensityRepository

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
    abstract fun bindAggregateQualityRepository(
        impl: AggregateQualityRepositoryImpl
    ): AggregateQualityRepository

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
    
    @Binds
    @Singleton
    abstract fun bindAggregateUnitWeightRepository(
        impl: AggregateUnitWeightRepositoryImpl
    ): AggregateUnitWeightRepository

    @Binds
    @Singleton
    abstract fun bindAsphaltRepository(
        impl: AsphaltRepositoryImpl
    ): AsphaltRepository
}
