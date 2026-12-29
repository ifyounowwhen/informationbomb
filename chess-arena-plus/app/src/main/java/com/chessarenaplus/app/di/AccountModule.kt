package com.chessarenaplus.app.di

import com.chessarenaplus.app.BuildConfig
import com.chessarenaplus.app.data.auth.SupabaseAuthRepository
import com.chessarenaplus.app.data.profile.AndroidPhotoEncoder
import com.chessarenaplus.app.data.profile.SupabaseProfileRepository
import com.chessarenaplus.app.domain.repository.AuthRepository
import com.chessarenaplus.app.domain.repository.PhotoEncoder
import com.chessarenaplus.app.domain.repository.ProfileRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.logging.LogLevel
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.HttpClientEngine
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

/** Ağ kullanan hesap bağlantıları. Ayrı modüldür; testler bunu sahte sürümle değiştirir. */
@Module
@InstallIn(SingletonComponent::class)
abstract class AccountModule {

    @Binds
    abstract fun bindAuthRepository(implementation: SupabaseAuthRepository): AuthRepository

    @Binds
    abstract fun bindProfileRepository(implementation: SupabaseProfileRepository): ProfileRepository

    @Binds
    abstract fun bindPhotoEncoder(implementation: AndroidPhotoEncoder): PhotoEncoder

    companion object {
        @Provides
        @Singleton
        fun provideSupabaseClient(): SupabaseClient =
            createAccountClient(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY)
    }
}

/** Testler aynı ayarları sahte bir ağ motoruyla kullanır. */
internal fun createAccountClient(url: String, key: String, engine: HttpClientEngine? = null): SupabaseClient =
    createSupabaseClient(url, key) {
        // Ayrıntılı günlükler oturum anahtarlarını da yazar.
        defaultLogLevel = LogLevel.WARNING
        requestTimeout = 20.seconds
        if (engine != null) httpEngine = engine
        // E-postadaki bağlantı ancak isteği başlatan telefonda oturum açabilir.
        install(Auth) { flowType = FlowType.PKCE }
        install(Postgrest)
        install(Storage)
        install(Functions)
    }
