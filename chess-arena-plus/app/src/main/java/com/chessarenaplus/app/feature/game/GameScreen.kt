package com.chessarenaplus.app.feature.game

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.BoardState
import com.chessarenaplus.app.core.designsystem.component.PieceIcon
import com.chessarenaplus.app.core.designsystem.component.PlayableChessBoard
import com.chessarenaplus.app.core.designsystem.theme.Wood
import com.chessarenaplus.app.domain.model.ChessGame
import com.chessarenaplus.app.domain.model.Piece
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.PlayedMove
import com.chessarenaplus.app.domain.model.Square

/** Ekrandan çıkan tüm olaylar. */
class GameActions(
    val onBack: () -> Unit,
    val onSquareTapped: (Square) -> Unit,
    val onPieceGrabbed: (Square) -> Unit,
    val onPieceDropped: (Square) -> Unit,
    val onPromotionChosen: (PieceType) -> Unit,
    val onPromotionCancelled: () -> Unit,
    val onUndo: () -> Unit,
    val onFlip: () -> Unit,
    val onDraw: () -> Unit,
    val onResign: () -> Unit,
    val onNewGame: () -> Unit,
    val onRetryComputer: () -> Unit,
)

@Composable
fun GameRoute(onBack: () -> Unit, viewModel: GameViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    val actions = remember(viewModel) {
        GameActions(
            onBack = { currentOnBack() },
            onSquareTapped = viewModel::onSquareTapped,
            onPieceGrabbed = viewModel::onPieceGrabbed,
            onPieceDropped = viewModel::onPieceDropped,
            onPromotionChosen = viewModel::onPromotionChosen,
            onPromotionCancelled = viewModel::onPromotionCancelled,
            onUndo = viewModel::undo,
            onFlip = viewModel::flipBoard,
            onDraw = viewModel::draw,
            onResign = viewModel::resign,
            onNewGame = viewModel::newGame,
            onRetryComputer = viewModel::retryComputerMove,
        )
    }
    GameScreen(uiState, actions)
}

internal enum class GameDialog { DRAW, RESIGN, NEW_GAME }

@Composable
fun GameScreen(uiState: GameUiState, actions: GameActions) {
    val game = uiState.game ?: return // Kayıt okunurken (birkaç milisaniye) boş kalır.
    var dialog by rememberSaveable { mutableStateOf<GameDialog?>(null) }
    // Taş seçimi yalnızca tahtayı ilgilendirir. Seçimsiz durum aynı nesne kaldığı sürece Compose
    // başlığı, hamle listesini ve düğmeleri atlar; seçim bu sayede bir karede görünür.
    val panel = uiState.copy(selected = null, pendingPromotion = null).let { remember(it) { it } }
    // Bitmiş veya boş oyunda kaybedilecek bir şey yoktur; onay sorulmaz.
    val requestNewGame = { if (panel.isOngoing && game.history.isNotEmpty()) dialog = GameDialog.NEW_GAME else actions.onNewGame() }

    BoxWithConstraints(Modifier.fillMaxSize().keepScreenOn()) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize()) {
                Board(uiState, game, actions, Modifier.fillMaxHeight())
                Column(Modifier.weight(1f)) {
                    GameHeader(panel, game, actions, requestNewGame)
                    PlayerRow(panel, game, topColor(panel))
                    MoveList(game.history, Modifier.weight(1f))
                    PlayerRow(panel, game, topColor(panel).opposite)
                    GameControls(panel, actions, { dialog = it })
                }
            }
        } else {
            // Uzun ekranda tahta tam genişliktedir ve altında hamle listesi durur; kısa ekranda
            // liste tek satıra iner ve tahta kalan yüksekliğe sığar.
            val hasRoomForList = maxHeight - maxWidth > 330.dp
            Column(Modifier.fillMaxSize()) {
                GameHeader(panel, game, actions, requestNewGame)
                PlayerRow(panel, game, topColor(panel))
                if (hasRoomForList) {
                    Board(uiState, game, actions, Modifier.fillMaxWidth())
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Board(uiState, game, actions)
                    }
                }
                PlayerRow(panel, game, topColor(panel).opposite)
                if (hasRoomForList) {
                    MoveList(game.history, Modifier.weight(1f))
                } else {
                    MoveStrip(game.history)
                }
                GameControls(panel, actions, { dialog = it })
            }
        }
    }

    if (uiState.pendingPromotion != null) {
        PromotionDialog(game.sideToMove, actions.onPromotionChosen, actions.onPromotionCancelled)
    }
    dialog?.let { current ->
        ConfirmationDialog(current, uiState, game, actions, onClose = { dialog = null })
    }
}

private fun topColor(uiState: GameUiState) = if (uiState.whiteAtBottom) PieceColor.BLACK else PieceColor.WHITE

@Composable
private fun Board(uiState: GameUiState, game: ChessGame, actions: GameActions, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val describe: (Square, Piece?, Boolean) -> String = remember(resources) {
        { square, piece, isTarget -> resources.describeSquare(square, piece, isTarget) }
    }
    PlayableChessBoard(
        state = BoardState(
            position = game.board,
            ply = game.history.size,
            lastMove = game.history.lastOrNull()?.move,
            selected = uiState.selected,
            targets = uiState.targets,
            checkedKing = if (game.isCheck) game.kingSquare(game.sideToMove) else null,
            movableColor = game.sideToMove.takeIf { uiState.canPlay },
            whiteAtBottom = uiState.whiteAtBottom,
        ),
        describeSquare = describe,
        onSquareTapped = actions.onSquareTapped,
        onPieceGrabbed = actions.onPieceGrabbed,
        onPieceDropped = actions.onPieceDropped,
        modifier = modifier,
    )
}

private fun ChessGame.kingSquare(color: PieceColor): Square? =
    board.pieces().firstOrNull { (_, piece) -> piece == Piece(color, PieceType.KING) }?.first

@Composable
private fun GameHeader(uiState: GameUiState, game: ChessGame, actions: GameActions, onNewGame: () -> Unit) {
    val outcome = uiState.outcome
    val title = when {
        outcome != null -> stringResource(outcome.title(uiState.computer))
        uiState.engineFailed -> stringResource(R.string.computer_failed)
        uiState.isComputerTurn -> stringResource(R.string.computer_thinking)
        uiState.computer != null -> stringResource(R.string.turn_yours)
        game.sideToMove == PieceColor.WHITE -> stringResource(R.string.turn_white)
        else -> stringResource(R.string.turn_black)
    }
    val subtitle = when {
        outcome != null -> stringResource(outcome.reason.label)
        game.isCheck -> stringResource(R.string.status_check)
        else -> stringResource(R.string.status_move_number, game.history.size / 2 + 1)
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp, vertical = 4.dp),
    ) {
        IconButton(onClick = actions.onBack) {
            Icon(painterResource(R.drawable.ic_back), stringResource(R.string.action_back))
        }
        Column(
            Modifier
                .weight(1f)
                .padding(start = 4.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                // Büyük adım: başlık her hamlede değişir ve her deneme yazıyı yeniden ölçer.
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 22.sp, stepSize = 4.sp),
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = if (outcome == null && game.isCheck) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        if (uiState.engineFailed) {
            TextButton(actions.onRetryComputer) { Text(stringResource(R.string.action_retry)) }
        } else {
            IconButton(onClick = onNewGame) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.action_new_game))
            }
        }
    }
}

/** Bir oyuncunun satırı: rengi, sıra işareti, aldığı taşlar ve üstünlüğü. */
@Composable
private fun PlayerRow(uiState: GameUiState, game: ChessGame, color: PieceColor) {
    val isTurn = uiState.isOngoing && game.sideToMove == color
    val captured = game.capturedBy(color)
    val name = playerName(uiState.computer, color)
    val description = stringResource(
        R.string.captured_description,
        name,
        captured.pieces.size,
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(36.dp).padding(horizontal = 16.dp),
    ) {
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (isTurn) FontWeight.Bold else FontWeight.Normal,
        )
        if (isTurn) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
                modifier = Modifier.padding(start = 6.dp).size(8.dp),
            ) {}
        }
        Box(
            Modifier
                .weight(1f)
                .padding(start = 12.dp)
                .clearAndSetSemantics { contentDescription = description },
        ) {
            if (captured.pieces.isNotEmpty()) {
                // Ahşap zemin, iki renk taşı da açık ve koyu temada görünür kılar.
                // Çok taş alındığında dar ekrana sığsın diye taşlar daha sık dizilir.
                val overlap = if (captured.pieces.size <= 8) (-9).dp else (-14).dp
                Surface(color = Wood, shape = MaterialTheme.shapes.small) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(overlap),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        captured.pieces.forEach { PieceIcon(it, contentDescription = null, Modifier.size(24.dp)) }
                    }
                }
            }
        }
        if (captured.advantage > 0) {
            Text(
                stringResource(R.string.advantage, captured.advantage),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun MoveList(history: List<PlayedMove>, modifier: Modifier = Modifier) {
    val turns = history.chunked(2)
    val listState = rememberLazyListState()
    LaunchedEffect(history.size) {
        if (turns.isNotEmpty()) listState.animateScrollToItem(turns.lastIndex)
    }
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        if (turns.isEmpty()) {
            Box(contentAlignment = Alignment.Center) { EmptyHistoryText() }
        }
        LazyColumn(state = listState, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            itemsIndexed(turns) { index, turn ->
                TurnRow(
                    number = index + 1,
                    white = turn[0].san,
                    black = turn.getOrNull(1)?.san,
                    lastSide = if (index == turns.lastIndex) turn.lastIndex else null,
                )
            }
        }
    }
}

/** Yalnızca metin alır; yeni hamlede eski satırlar bu sayede yeniden oluşturulmaz. */
@Composable
private fun TurnRow(number: Int, white: String, black: String?, lastSide: Int?) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text(
            "$number.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(44.dp),
        )
        MoveText(turkishNotation(white), isLast = lastSide == 0, Modifier.weight(1f))
        if (black == null) {
            Box(Modifier.weight(1f))
        } else {
            MoveText(turkishNotation(black), isLast = lastSide == 1, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MoveStrip(history: List<PlayedMove>) {
    val listState = rememberLazyListState()
    LaunchedEffect(history.size) {
        if (history.isNotEmpty()) listState.animateScrollToItem(history.lastIndex)
    }
    Box(Modifier.fillMaxWidth().heightIn(min = 32.dp), contentAlignment = Alignment.CenterStart) {
        if (history.isEmpty()) EmptyHistoryText()
        LazyRow(
            state = listState,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 16.dp),
        ) {
            itemsIndexed(history) { index, move ->
                val notation = turkishNotation(move.san)
                MoveText(
                    text = if (index % 2 == 0) {
                        stringResource(R.string.history_white_move, index / 2 + 1, notation)
                    } else {
                        notation
                    },
                    isLast = index == history.lastIndex,
                )
            }
        }
    }
}

@Composable
private fun EmptyHistoryText() {
    Text(
        stringResource(R.string.history_empty),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun MoveText(text: String, isLast: Boolean, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = if (isLast) FontWeight.Bold else FontWeight.Normal,
        color = if (isLast) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    )
}

@Composable
private fun GameControls(uiState: GameUiState, actions: GameActions, onDialog: (GameDialog) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        if (uiState.outcome != null) {
            Button(actions.onNewGame, Modifier.weight(3f).padding(horizontal = 8.dp).heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_new_game))
            }
        } else {
            ControlButton(R.drawable.ic_undo, stringResource(R.string.action_undo), actions.onUndo, uiState.canUndo)
            ControlButton(R.drawable.ic_draw, stringResource(R.string.action_draw), { onDialog(GameDialog.DRAW) }, uiState.canDraw)
            ControlButton(R.drawable.ic_flag, stringResource(R.string.action_resign), { onDialog(GameDialog.RESIGN) })
        }
        ControlButton(R.drawable.ic_flip, stringResource(R.string.action_flip), actions.onFlip)
    }
}

@Composable
private fun RowScope.ControlButton(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.weight(1f)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(icon), contentDescription = null)
            Text(label, maxLines = 1, autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 13.sp, stepSize = 1.sp))
        }
    }
}
