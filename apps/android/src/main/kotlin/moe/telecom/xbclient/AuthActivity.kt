package moe.telecom.xbclient

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.browser.auth.AuthTabIntent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class AuthActivity : ComponentActivity() {
    private val viewModel: XbClientViewModel by viewModels()
    private var redirectedToMain = false
    private val browserLogin = AuthTabIntent.registerActivityResultLauncher(this) { result ->
        if (result.resultCode == AuthTabIntent.RESULT_OK) {
            result.resultUri?.let { viewModel.pxboardAuthAdapter.handleBrowserReturn(it) }
        }
        // Closing the tab leaves the request available for resuming or cancelling in the app.
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.events.collect { event ->
                    when (event) {
                        is XbClientEvent.Message -> Toast.makeText(this@AuthActivity, event.text, Toast.LENGTH_SHORT).show()
                        is XbClientEvent.OpenExternalUrl -> if (event.nativeLogin) {
                            try {
                                AuthTabIntent.Builder().build().launch(browserLogin, Uri.parse(event.url), PX_AUTH_SCHEME)
                            } catch (_: ActivityNotFoundException) {
                                viewModel.pxboardAuthAdapter.browserUnavailable(getString(R.string.auth_no_browser))
                            }
                        } else {
                            BrowserOpener.open(this@AuthActivity, event.url)
                        }
                        else -> Unit
                    }
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.netoClient.snapshot.collect { snap ->
                    applyEdgeToEdge(snap.settings.themeMode)
                }
            }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    if (!state.loaded) {
                        return@collect
                    }
                    if (state.isLoggedIn && state.vpnDisclosureDone && !redirectedToMain) {
                        redirectedToMain = true
                        startActivity(
                            Intent(this@AuthActivity, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        )
                        finish()
                    }
                }
            }
        }
        setContent {
            XbClientAuthApp(viewModel)
        }
        handleLaunchIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val uri = intent?.data ?: return
        if (PxBoardApi.enabled && uri.scheme == PX_AUTH_SCHEME && uri.host == "authorize" && uri.path == "/complete") {
            intent.data = null
            viewModel.pxboardAuthAdapter.handleBrowserReturn(uri)
        } else if (uri.scheme == BuildConfig.OAUTH_CALLBACK_SCHEME && uri.host == "oauth") {
            viewModel.handleOAuthCallback(uri)
        }
    }

    private fun applyEdgeToEdge(themeMode: String) {
        val darkTheme = when (themeMode) {
            "dark" -> true
            "light" -> false
            else -> (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        }
        if (darkTheme) {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
            )
        } else {
            enableEdgeToEdge(
                statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            )
        }
    }
}
