package com.chessarenaplus.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.chessarenaplus.app.R
import com.chessarenaplus.app.domain.model.AccountState

/** Ana sayfadaki hesap satırı: misafirde girişe, oturum açıkken profile götürür. */
@Composable
fun AccountRow(state: AccountState, photo: ByteArray?, onSignIn: () -> Unit, onOpenProfile: () -> Unit) {
    val signedIn = state as? AccountState.SignedIn
    Surface(
        onClick = if (signedIn == null) onSignIn else onOpenProfile,
        enabled = state !is AccountState.Loading,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            AvatarImage(signedIn?.profile, photo, 40.dp)
            AccountNames(
                title = when (state) {
                    AccountState.Loading -> stringResource(R.string.account_loading)
                    AccountState.Guest -> stringResource(R.string.account_guest_title)
                    is AccountState.SignedIn -> state.profile?.username ?: state.email
                },
                body = if (state is AccountState.Guest) stringResource(R.string.account_guest_row) else null,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Profil sekmesindeki hesap kartı. */
@Composable
fun AccountCard(
    state: AccountState,
    photo: ByteArray?,
    busy: Boolean,
    onSignIn: () -> Unit,
    onEditProfile: () -> Unit,
    onRetry: () -> Unit,
    onSignOut: () -> Unit,
) {
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
    val button = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) {
            when (state) {
                AccountState.Loading -> Text(stringResource(R.string.account_loading))
                AccountState.Guest -> {
                    AccountNames(
                        stringResource(R.string.account_guest_heading),
                        stringResource(R.string.account_guest_body),
                    )
                    Button(onSignIn, button) { Text(stringResource(R.string.account_guest_title)) }
                }
                is AccountState.SignedIn -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AvatarImage(state.profile, photo, 64.dp)
                        AccountNames(
                            state.profile?.username ?: stringResource(R.string.account_signed_in),
                            state.email,
                            Modifier.weight(1f),
                        )
                    }
                    if (state.profileError != null) {
                        ErrorText(state.profileError)
                        OutlinedButton(onRetry, button, enabled = !busy) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                    if (state.profile != null) {
                        Button(onEditProfile, button) { Text(stringResource(R.string.edit_profile_title)) }
                    }
                    OutlinedButton({ confirmSignOut = true }, button, enabled = !busy) {
                        Text(stringResource(R.string.action_sign_out))
                    }
                }
            }
        }
    }
    if (confirmSignOut && state is AccountState.SignedIn) {
        AlertDialog(
            onDismissRequest = { confirmSignOut = false },
            title = { Text(stringResource(R.string.sign_out_title)) },
            text = { Text(stringResource(R.string.sign_out_body)) },
            confirmButton = {
                TextButton({
                    confirmSignOut = false
                    onSignOut()
                }) { Text(stringResource(R.string.action_sign_out)) }
            },
            dismissButton = {
                TextButton({ confirmSignOut = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun AccountNames(title: String, body: String?, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (body != null) {
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
