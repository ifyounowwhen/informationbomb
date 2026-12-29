package com.chessarenaplus.app.feature.account

import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.BackHeader
import com.chessarenaplus.app.core.designsystem.component.ScreenColumn

/** Şifre sıfırlama bağlantısından sonra açılır. */
@Composable
fun NewPasswordRoute(onClose: () -> Unit, viewModel: NewPasswordViewModel = hiltViewModel()) {
    val action by viewModel.action.collectAsStateWithLifecycle()
    var password by remember { mutableStateOf("") }
    val save = { viewModel.save(password) }
    ScreenColumn(Modifier.imePadding()) {
        BackHeader(stringResource(R.string.new_password_title), onClose)
        if (action.done) {
            Intro(stringResource(R.string.new_password_done))
            SubmitButton(R.string.action_ok, busy = false, onClose)
        } else {
            Intro(stringResource(R.string.new_password_intro))
            PasswordField(password, { password = it }, save, isNew = true, label = R.string.new_password_title)
            ErrorText(action.error)
            SubmitButton(R.string.action_save, action.busy, save)
        }
    }
}

@Composable
fun DeleteAccountRoute(
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: DeleteAccountViewModel = hiltViewModel(),
) {
    val action by viewModel.action.collectAsStateWithLifecycle()
    var password by remember { mutableStateOf("") }
    val delete = { if (password.isNotEmpty()) viewModel.delete(password) }
    LaunchedEffect(action.done) { if (action.done) onDeleted() }
    ScreenColumn(Modifier.imePadding()) {
        BackHeader(stringResource(R.string.delete_account_title), onBack)
        Intro(stringResource(R.string.delete_account_body))
        Intro(stringResource(R.string.delete_account_games))
        PasswordField(password, { password = it }, delete)
        ErrorText(action.error)
        SubmitButton(R.string.action_delete_account, action.busy, delete, enabled = password.isNotEmpty())
    }
}
