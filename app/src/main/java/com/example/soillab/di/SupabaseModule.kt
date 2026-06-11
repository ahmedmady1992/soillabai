package com.example.soillab.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.gotrue.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SupabaseModule {

    @Provides
    @Singleton
    fun provideSupabaseClient(): SupabaseClient {
        return createSupabaseClient(
            supabaseUrl = "https://niqpwepxzjritisttqck.supabase.co",
            supabaseKey = "sb_publishable_z6F62-QmXl1JjgTyJvTBiA_N-16Aty3"
        ) {
            install(Auth)
            install(Postgrest)
            install(Storage)
        }
    }
}
