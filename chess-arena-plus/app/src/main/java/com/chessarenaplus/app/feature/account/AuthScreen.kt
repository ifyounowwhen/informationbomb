package com.chessarenaplus.app.feature.account

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.BackHeader
import com.chessarenaplus.app.core.designsystem.component.ScreenColumn
import com.chessarenaplus.app.domain.model.AccountState

@Composable
fun AuthRoute(
    onClose: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel(),
    accountViewModel: AccountViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val account by accountViewModel.state.collectAsStateWithLifecycle()
    var closed by rememberSaveable { mutableStateOf(false) }
    // Oturum burada veya e-postadaki bağlantıyla açılabilir; ikisinde de ekranın işi biter.
    LaunchedEffect(account is AccountState.SignedIn) {
        if (account is AccountState.SignedIn && !closed) {
            closed = true
            onClose()
        }
    }
    AuthScreen(
        uiState = uiState,
        onClose = onClose,
        onEmailChange = viewModel::onEmailChange,
        onUsernameChange = viewModel::onUsernameChange,
        onPasswordChange = viewModel::onPasswordChange,
        onShowMode = viewModel::showMode,
        onSubmit = viewModel::submit,
    )
}

@Composable
fun AuthScreen(
    uiState: AuthUiState,
    onClose: () -> Unit,
    onEmailChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onShowMode: (AuthMode) -> Unit,
    onSubmit: () -> Unit,
) {
    val mode = uiState.mode
    val toSignIn = { onShowMode(AuthMode.SIGN_IN) }
    BackHandler(enabled = mode != AuthMode.SIGN_IN, onBack = toSignIn)
    ScreenColumn(Modifier.imePadding()) {
        BackHeader(stringResource(mode.title), if (mode == AuthMode.SIGN_IN) onClose else toSignIn)
        when (mode) {
            AuthMode.SIGN_IN -> {
                Intro(stringResource(R.string.sign_in_intro))
                EmailField(uiState.email, onEmailChange, ImeAction.Next, onSubmit)
                PasswordField(uiState.password, onPasswordChange, onSubmit)
                ErrorText(uiState.error)
                SubmitButton(R.string.action_sign_in, uiState.busy, onSubmit)
                TextButton({ onShowMode(AuthMode.FORGOT_PASSWORD) }) {
                    Text(stringResource(R.string.action_forgot_password))
                }
                SecondaryButton(R.string.action_create_account) { onShowMode(AuthMode.SIGN_UP) }
            }
            AuthMode.SIGN_UP -> {
                Intro(stringResource(R.string.sign_up_intro))
                UsernameField(uiState.username, onUsernameChange, ImeAction.Next, onSubmit)
                EmailField(uiState.email, onEmailChange, ImeAction.Next, onSubmit)
                PasswordField(uiState.password, onPasswordChange, onSubmit, isNew = true)
                ErrorText(uiState.error)
                SubmitButton(R.string.action_create_account, uiState.busy, onSubmit)
            }
            AuthMode.FORGOT_PASSWORD -> {
                Intro(stringResource(R.string.forgot_password_intro))
                EmailField(uiState.email, onEmailChange, ImeAction.Done, onSubmit)
                ErrorText(uiState.error)
                SubmitButton(R.string.action_send_link, uiState.busy, onSubmit)
            }
            AuthMode.CONFIRM_EMAIL -> {
                Intro(stringResource(R.string.confirm_email_body, uiState.email.trim()))
                Intro(stringResource(R.string.email_spam_hint))
                if (uiState.emailResent) Text(stringResource(R.string.confirm_email_resent))
                ErrorText(uiState.error)
                SubmitButton(R.string.action_resend_email, uiState.busy, onSubmit)
                SecondaryButton(R.string.action_go_to_sign_in, toSignIn)
            }
            AuthMode.RESET_SENT -> {
                Intro(stringResource(R.string.reset_sent_body, uiState.email.trim()))
                Intro(stringResource(R.string.email_spam_hint))
                SecondaryButton(R.string.action_go_to_sign_in, toSignIn)
            }
        }
    }
}

@Composable
internal fun Intro(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SecondaryButton(@StringRes label: Int, onClick: () -> Unit) {
    OutlinedButton(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(stringResource(label)) }
}

@get:StringRes
private val AuthMode.title: Int
    get() = when (this) {
        AuthMode.SIGN_IN -> R.string.action_sign_in
        AuthMode.SIGN_UP -> R.string.action_create_account
        AuthMode.FORGOT_PASSWORD -> R.string.forgot_password_title
        AuthMode.CONFIRM_EMAIL, AuthMode.RESET_SENT -> R.string.check_email_title
    }
