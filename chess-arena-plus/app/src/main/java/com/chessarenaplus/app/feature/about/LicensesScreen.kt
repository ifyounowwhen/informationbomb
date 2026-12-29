package com.chessarenaplus.app.feature.about

import androidx.annotation.RawRes
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.chessarenaplus.app.R
import com.chessarenaplus.app.core.designsystem.component.BackHeader
import com.chessarenaplus.app.core.designsystem.component.NavigationRow
import com.chessarenaplus.app.core.designsystem.component.ScreenColumn
import com.chessarenaplus.app.core.designsystem.component.SectionTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SOURCE_URL = "https://github.com/ifyounowwhen/informationbomb"

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    ScreenColumn {
        BackHeader(stringResource(R.string.licenses_title), onBack)
        Text(stringResource(R.string.licenses_app))
        NavigationRow(
            icon = R.drawable.ic_info,
            title = stringResource(R.string.licenses_source),
            body = SOURCE_URL.removePrefix("https://"),
            onClick = {
                try {
                    uriHandler.openUri(SOURCE_URL)
                } catch (_: IllegalArgumentException) {
                    // Cihazda tarayıcı yok; adres satırda zaten yazıyor.
                }
            },
        )
        Text(stringResource(R.string.licenses_stockfish))
        Text(stringResource(R.string.licenses_apache))
        LicenseText(stringResource(R.string.licenses_chessgame_title), R.raw.license_chessgame)
        LicenseText(stringResource(R.string.licenses_supabase_title), R.raw.license_supabase)
        LicenseText(stringResource(R.string.licenses_gpl_title), R.raw.license_gpl_3)
    }
}

@Composable
private fun LicenseText(title: String, @RawRes resource: Int) {
    val resources = LocalContext.current.resources
    val text by produceState("", resource) {
        value = withContext(Dispatchers.IO) {
            resources.openRawResource(resource).bufferedReader().use { it.readText() }
        }
    }
    SectionTitle(title, Modifier.padding(top = 12.dp))
    Text(text, style = MaterialTheme.typography.bodySmall)
}
