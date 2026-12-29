package com.chessarenaplus.app.di

import android.content.Context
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

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    abstract fun bindOpeningRepository(implementation: LocalOpeningRepository): OpeningRepository

    @Binds
    abstract fun bindChessRules(implementation: LibraryChessRules): ChessRules

    @Binds
    abstract fun bindGameRepository(implementation: PreferencesGameRepository): GameRepository

    companion object {
        @Provides
        fun provideClock(): Clock = Clock.systemDefaultZone()

        /** İşlemci kullanan işler (kural hesabı) için; ana iş parçacığı dokunmalara kalır. */
        @Provides
        fun provideBackgroundDispatcher(): CoroutineDispatcher = Dispatchers.Default

        /** Android, motoru kurulumda yerel kütüphane klasörüne çıkarır (bkz. src/main/cpp). */
        @Provides
        @Singleton
        fun provideComputerPlayer(@ApplicationContext context: Context): ComputerPlayer {
            val executable = File(context.applicationInfo.nativeLibraryDir, "libstockfish.so")
            return StockfishPlayer(UciEngine(executable, StockfishPlayer.startupOptions))
        }
    }
}
