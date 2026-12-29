package com.chessarenaplus.app.feature.account

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.BackHeader
import com.chessarenaplus.app.core.designsystem.component.PieceIcon
import com.chessarenaplus.app.core.designsystem.component.ScreenColumn
import com.chessarenaplus.app.core.designsystem.component.SectionTitle
import com.chessarenaplus.app.domain.model.AccountState
import com.chessarenaplus.app.domain.model.Avatar
import com.chessarenaplus.app.domain.model.Piece
import com.chessarenaplus.app.domain.model.PieceColor
import com.chessarenaplus.app.domain.model.PieceType
import com.chessarenaplus.app.domain.model.Profile

@Composable
fun EditProfileRoute(
    onBack: () -> Unit,
    onDeleteAccount: () -> Unit,
    viewModel: EditProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val photo by viewModel.photo.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    // Sistem seçicisi yalnızca seçilen fotoğrafı verir; galeri izni gerekmez.
    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) viewModel.uploadPhoto(uri.toString())
    }
    // Oturum bu ekran açıkken kapanabilir (başka cihazdan silinen hesap gibi).
    LaunchedEffect(state) { if (state is AccountState.Guest) onBack() }

    EditProfileScreen(
        profile = (state as? AccountState.SignedIn)?.profile,
        photo = photo,
        action = action,
        onBack = onBack,
        onSaveUsername = viewModel::saveUsername,
        onChooseAvatar = viewModel::chooseAvatar,
        onPickPhoto = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
        onDeleteAccount = onDeleteAccount,
    )
}

@Composable
fun EditProfileScreen(
    profile: Profile?,
    photo: ByteArray?,
    action: ActionState,
    onBack: () -> Unit,
    onSaveUsername: (String) -> Unit,
    onChooseAvatar: (Avatar.Piece?) -> Unit,
    onPickPhoto: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    ScreenColumn(Modifier.imePadding()) {
        BackHeader(stringResource(R.string.edit_profile_title), onBack)
        if (profile != null) {
            var username by rememberSaveable(profile.username) { mutableStateOf(profile.username) }
            val save = { onSaveUsername(username) }
            UsernameField(username, { username = it }, ImeAction.Done, save)
            SubmitButton(R.string.action_save, action.busy, save, enabled = username != profile.username)
            ErrorText(action.error)
            if (action.done) Text(stringResource(R.string.edit_profile_saved))

            SectionTitle(stringResource(R.string.avatar_title), Modifier.padding(top = 12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AvatarImage(profile, photo, 88.dp)
                OutlinedButton(onPickPhoto, enabled = !action.busy) {
                    Text(stringResource(R.string.action_pick_photo))
                }
            }
            PieceChoices(profile.avatar, enabled = !action.busy, onChooseAvatar)
            if (profile.avatar != null) {
                TextButton({ onChooseAvatar(null) }, enabled = !action.busy) {
                    Text(stringResource(R.string.action_remove_avatar))
                }
            }
            Text(
                stringResource(R.string.avatar_public_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onDeleteAccount, Modifier.padding(top = 24.dp), enabled = !action.busy) {
            Text(stringResource(R.string.delete_account_title), color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun PieceChoices(selected: Avatar?, enabled: Boolean, onChoose: (Avatar.Piece) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().selectableGroup(),
    ) {
        PieceType.entries.forEach { type ->
            val avatar = Avatar.Piece(type)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (avatar == selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                modifier = Modifier.selectable(
                    selected = avatar == selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = { onChoose(avatar) },
                ),
            ) {
                PieceIcon(
                    Piece(PieceColor.WHITE, type),
                    stringResource(type.label),
                    Modifier.padding(6.dp).size(44.dp),
                )
            }
        }
    }
}

@get:StringRes
private val PieceType.label: Int
    get() = when (this) {
        PieceType.PAWN -> R.string.piece_pawn
        PieceType.KNIGHT -> R.string.piece_knight
        PieceType.BISHOP -> R.string.piece_bishop
        PieceType.ROOK -> R.string.piece_rook
        PieceType.QUEEN -> R.string.piece_queen
        PieceType.KING -> R.string.piece_king
    }
