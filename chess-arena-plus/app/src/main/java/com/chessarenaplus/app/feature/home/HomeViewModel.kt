package com.chessarenaplus.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chessarenaplus.app.domain.model.BoardPosition
import com.chessarenaplus.app.domain.model.OpeningId
import com.chessarenaplus.app.domain.repository.OpeningRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** [opening] yüklenene kadar null'dır. */
data class HomeUiState(val opening: OpeningOfTheDay? = null)

data class OpeningOfTheDay(val id: OpeningId, val position: BoardPosition)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val openingRepository: OpeningRepository,
    private val clock: Clock,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    /** Ekran her öne geldiğinde çağrılır; uygulama açıkken gün değişmişse açılış da değişir. */
    fun refresh() {
        viewModelScope.launch {
            val opening = openingRepository.openingOfTheDay(LocalDate.now(clock))
            _uiState.value = HomeUiState(
                OpeningOfTheDay(opening.id, BoardPosition.fromFen(opening.fen)),
            )
        }
    }
}
