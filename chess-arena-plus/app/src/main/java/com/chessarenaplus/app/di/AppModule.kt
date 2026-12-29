
package com.chessarenaplus.app.di

import android.content.Context
import com.chessarenaplus.app.BuildConfig
import com.chessarenaplus.app.data.chess.LibraryChessRules
import com.chessarenaplus.app.data.engine.StockfishPlayer
import com.chessarenaplus.app.data.engine.UciEngine
import com.chessarenaplus.app.data.game.PreferencesGameRepository
import com.chessarenaplus.app.data.opening.LocalOpeningRepository
import com.chessarenaplus.app.domain.chess.ChessRules
import com.chessarenaplus.app.domain.engine.ComputerPlayer
import com.chessarenaplus.app.domain.repository.GameRepository
import com.chessarenaplus.app.domain.repository.OpeningRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.plugins.Auth
import io.github.jan.supabase.postgrest.Postgrest
import com.chessarenaplus.app.data.auth.SupabaseAuthRepository
import com.chessarenaplus.app.domain.repository.AuthRepository
@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
@Binds
abstract fun bindAuthRepository(implementation: SupabaseAuthRepository): AuthRepository
    @Binds
    abstract fun bindOpeningRepository(implementation: LocalOpeningRepository): OpeningRepository

    @Binds
    abstract fun bindChessRules(implementation: LibraryChessRules): ChessRules

    @Binds
    abstract fun bindGameRepository(implementation: PreferencesGameRepository): GameRepository

    companion object {
        @Provides
        @Singleton
        fun provideSupabaseClient(): SupabaseClient =
            createSupabaseClient(
                supabaseUrl = BuildConfig.SUPABASE_URL,
                supabaseKey = BuildConfig.SUPABASE_KEY
            ) {
                install(Auth)
                install(Postgrest)
            }

        @Provides
        fun provideClock(): Clock = Clock.systemDefaultZone()

        @Provides
        fun provideBackgroundDispatcher(): CoroutineDispatcher = Dispatchers.Default

        @Provides
        @Singleton
        fun provideComputerPlayer(@ApplicationContext context: Context): ComputerPlayer {
            val executable = File(context.applicationInfo.nativeLibraryDir, "libstockfish.so")
            return StockfishPlayer(UciEngine(executable, StockfishPlayer.startupOptions))
        }
    }
}
