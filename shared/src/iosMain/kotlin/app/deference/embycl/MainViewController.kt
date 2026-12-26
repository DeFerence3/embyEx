package app.deference.embycl

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.ComposeUIViewController
import app.deference.embycl.core.session.Session
import app.deference.embycl.theme.EmbympvTheme
import app.deference.embycl.ui.core.isAppInDarkTheme

fun MainViewController() = ComposeUIViewController {
    EmbympvTheme(darkTheme = isAppInDarkTheme()) {
        val isLoggedIn by Session.isLoggedInState.collectAsState()
        EmbyExApp(isLoggedIn = isLoggedIn)
    }
}
