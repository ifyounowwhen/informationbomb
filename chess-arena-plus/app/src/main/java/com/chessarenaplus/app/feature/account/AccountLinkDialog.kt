package com.chessarenaplus.app.feature.account

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessarenaplus.app.R
import com.chessarenaplus.app.domain.account.LinkResult
import com.chessarenaplus.app.domain.model.AccountState
import com.chessarenaplus.app.domain.repository.AuthLink

/** E-postadaki bağlantının sonucunu hangi ekran açık olursa olsun gösterir. */
@Composable
fun AccountLinkDialog(
    onNewPassword: () -> Unit,
    onSignIn: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val link by viewModel.link.collectAsStateWithLifecycle()
    val account by viewModel.state.collectAsStateWithLifecycle()
    val result = link ?: return

    if (result == LinkResult.Opened(AuthLink.PASSWORD_RECOVERY)) {
        LaunchedEffect(Unit) {
            viewModel.onLinkShown()
            onNewPassword()
        }
        return
    }
    val needsSignIn =
        result == LinkResult.Opened(AuthLink.CONFIRMED_SIGN_IN_NEEDED) && account !is AccountState.SignedIn
    val failed = result as? LinkResult.Failed
    AlertDialog(
        onDismissRequest = viewModel::onLinkShown,
        title = {
            Text(stringResource(if (failed == null) R.string.link_confirmed_title else R.string.link_failed_title))
        },
        text = {
            Text(
                stringResource(
                    when {
                        failed != null -> failed.error.text
                        needsSignIn -> R.string.link_confirmed_sign_in_body
                        else -> R.string.link_confirmed_body
                    },
                ),
            )
        },
        confirmButton = {
            TextButton({
                viewModel.onLinkShown()
                if (needsSignIn) onSignIn()
            }) {
                Text(stringResource(if (needsSignIn) R.string.action_sign_in else R.string.action_ok))
            }
        },
    )
}
