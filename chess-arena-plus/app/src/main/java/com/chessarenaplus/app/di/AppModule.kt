package com.chessarenaplus.app.di

import com.chessarenaplus.app.data.chess.LibraryChessRules
import com.chessarenaplus.app.data.game.PreferencesLocalGameRepository
import com.chessarenaplus.app.data.opening.LocalOpeningRepository
import com.chessarenaplus.app.domain.chess.ChessRules
import com.chessarenaplus.app.domain.repository.LocalGameRepository
import com.chessarenaplus.app.domain.repository.OpeningRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    @Binds
    abstract fun bindOpeningRepository(implementation: LocalOpeningRepository): OpeningRepository

    @Binds
    abstract fun bindChessRules(implementation: LibraryChessRules): ChessRules

    @Binds
    abstract fun bindLocalGameRepository(implementation: PreferencesLocalGameRepository): LocalGameRepository

    companion object {
        @Provides
        fun provideClock(): Clock = Clock.systemDefaultZone()
    }
}
