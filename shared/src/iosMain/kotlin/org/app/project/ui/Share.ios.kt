package org.app.project.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import platform.UIKit.UIActivityViewController
import platform.UIKit.popoverPresentationController

@Composable
actual fun rememberShareText(): (String) -> Unit {
    val screen = LocalUIViewController.current
    return remember(screen) {
        { text ->
            val sheet = UIActivityViewController(activityItems = listOf(text), applicationActivities = null)
            // On iPad the sheet is a popover and has to be told what to point at.
            sheet.popoverPresentationController?.sourceView = screen.view
            screen.presentViewController(sheet, animated = true, completion = null)
        }
    }
}
