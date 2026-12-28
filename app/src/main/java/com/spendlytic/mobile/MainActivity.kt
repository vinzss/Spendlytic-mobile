package com.spendlytic.mobile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.spendlytic.mobile.core.security.SecureTokenStorage
import com.spendlytic.mobile.ui.navigation.SpendlyticAppRoot
import com.spendlytic.mobile.ui.viewmodel.AuthViewModel
import com.spendlytic.mobile.ui.viewmodel.SpendlyticViewModelFactory

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { (application as SpendlyticApplication).container }
    private val authViewModel: AuthViewModel by viewModels { SpendlyticViewModelFactory(appContainer) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!BuildConfig.DEBUG) {
            // Protect financial balances, transactions, and OTP screens from Recents snapshots & screen capture
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        }
        enableEdgeToEdge()
        consumeOAuthIntent(intent)

        setContent {
            SpendlyticAppRoot(
                container = appContainer,
                authViewModel = authViewModel
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeOAuthIntent(intent)
    }

    private fun consumeOAuthIntent(intent: Intent?) {
        val data: Uri = intent?.data ?: return
        if (data.scheme != "spendlytic" || data.host != "oauth" || data.path != "/callback") return

        // Clear URI immediately so token is never retained on configuration change or intent replay
        intent.data = null

        // Block unsolicited deep-link login CSRF unless an OAuth flow was recently initiated by this app
        if (!appContainer.tokenStorage.consumePendingOAuth()) {
            authViewModel.handleOAuthCallback(null, "Sesi OAuth tidak valid atau sudah kedaluwarsa. Silakan ulangi login.")
            return
        }

        val fragment = data.fragment.orEmpty()
        val fragmentParams = fragment
            .split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else Uri.decode(pair.substring(0, idx)) to Uri.decode(pair.substring(idx + 1))
            }
            .toMap()

        val accessToken = fragmentParams["accessToken"] ?: data.getQueryParameter("accessToken")
        val error = fragmentParams["error"] ?: data.getQueryParameter("error")

        if (error.isNullOrBlank() && !SecureTokenStorage.isPlausibleJwt(accessToken)) {
            authViewModel.handleOAuthCallback(null, "Format token login sosial tidak valid.")
            return
        }

        authViewModel.handleOAuthCallback(accessToken, error)
    }
}
