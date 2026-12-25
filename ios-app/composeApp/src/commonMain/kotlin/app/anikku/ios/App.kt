package app.anikku.ios

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import app.anikku.ios.ui.library.LibraryScreen
import app.anikku.ios.ui.theme.AnikkuTheme

@Composable
fun App() {
    AnikkuTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            LibraryScreen()
        }
    }
}
