package com.chessarenaplus.app.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.NavigationRow
import com.chessarenaplus.app.core.designsystem.component.PlannedRow
import com.chessarenaplus.app.core.designsystem.component.ScreenColumn
import com.chessarenaplus.app.core.designsystem.component.ScreenHeader

@Composable
fun ProfileScreen(onOpenLicenses: () -> Unit) {
    ScreenColumn {
        ScreenHeader(stringResource(R.string.nav_profile), stringResource(R.string.profile_intro))
        PlannedRow(
            title = stringResource(R.string.profile_account_title),
            body = stringResource(R.string.profile_account_body),
        )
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
