/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.uikit.LocalUIViewController
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIPasteboard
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

@Composable
actual fun rememberCopyText(): (String) -> Unit = remember {
    { text -> UIPasteboard.generalPasteboard.string = text }
}

@Composable
actual fun OnSystemBack(enabled: Boolean, onBack: () -> Unit) {
    // Nothing to do: iOS has no system Back button, and each screen draws its own.
}
