package com.chessarenaplus.app.di

import com.chessarenaplus.app.BuildConfig
import com.chessarenaplus.app.data.auth.SupabaseAuthRepository
import com.chessarenaplus.app.domain.repository.AuthRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import javax.inject.Singleton

/** Ağ kullanan hesap bağlantıları. Ayrı modüldür; testler bunu sahte sürümle değiştirir. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AccountModule {

    @Binds
    abstract fun bindAuthRepository(implementation: SupabaseAuthRepository): AuthRepository

    companion object {
        @Provides
        @Singleton
        fun provideSupabaseClient(): SupabaseClient =
            createSupabaseClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY) {
                install(Auth)
                install(Postgrest)
            }
    }
}
