package ir.aut.foodnotifier.ui

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // Desktop window close / explicit back button handles navigation
}
