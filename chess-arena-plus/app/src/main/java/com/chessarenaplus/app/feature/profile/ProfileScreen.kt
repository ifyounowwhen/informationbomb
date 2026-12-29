package com.chessarenaplus.app.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.NavigationRow
import com.chessarenaplus.app.core.designsystem.component.PlannedRow
import com.chessarenaplus.app.core.designsystem.component.ScreenColumn
import com.chessarenaplus.app.core.designsystem.component.ScreenHeader
import com.chessarenaplus.app.feature.account.AccountCard
import com.chessarenaplus.app.feature.account.AccountViewModel

@Composable
fun ProfileRoute(
    onSignIn: () -> Unit,
    onEditProfile: () -> Unit,
    onOpenLicenses: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val account by viewModel.state.collectAsStateWithLifecycle()
    val photo by viewModel.photo.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    ProfileScreen(onOpenLicenses) {
        AccountCard(
            state = account,
            photo = photo,
            busy = action.busy,
            onSignIn = onSignIn,
            onEditProfile = onEditProfile,
            onRetry = viewModel::retry,
            onSignOut = viewModel::signOut,
        )
    }
}

@Composable
fun ProfileScreen(onOpenLicenses: () -> Unit, accountCard: @Composable () -> Unit) {
    ScreenColumn {
        ScreenHeader(stringResource(R.string.nav_profile), stringResource(R.string.profile_intro))
        accountCard()
        PlannedRow(
            title = stringResource(R.string.profile_history_title),
            body = stringResource(R.string.profile_history_body),
        )
        PlannedRow(
            title = stringResource(R.string.profile_settings_title),
            body = stringResource(R.string.profile_settings_body),
        )
        NavigationRow(
            icon = R.drawable.ic_info,
            title = stringResource(R.string.licenses_title),
            body = stringResource(R.string.licenses_row_body),
            onClick = onOpenLicenses,
        )
    }
}
