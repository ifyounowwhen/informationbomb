package com.chessarenaplus.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.chessarenaplus.app.core.designsystem.theme.ChessArenaTheme
import com.chessarenaplus.app.core.navigation.ChessArenaApp
import com.chessarenaplus.app.domain.account.AccountManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var account: AccountManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Döndürmede veya son uygulamalardan dönüşte aynı niyet yeniden gelir; bağlantı bir kez işlenir.
        val fromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromHistory) openLink(intent)
        setContent {
            ChessArenaTheme {
                ChessArenaApp()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openLink(intent)
    }

    /** E-postadaki doğrulama ve şifre sıfırlama bağlantıları. */
    private fun openLink(intent: Intent) {
        intent.dataString?.let(account::openLink)
    }
}
