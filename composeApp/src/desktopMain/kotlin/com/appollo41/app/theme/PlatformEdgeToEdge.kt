package com.appollo41.app.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
actual fun PlatformEdgeToEdge(statusBarColor: Color?, navBarColor: Color?) {
    // Desktop windows have no system bars to draw behind, so there is nothing to configure.
}
