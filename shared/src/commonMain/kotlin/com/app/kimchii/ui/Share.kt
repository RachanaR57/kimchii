/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.runtime.Composable

// Things the phone itself does, which Android and iOS each do in their own way.
// `expect` says "this exists"; each platform's folder holds the `actual` code for it.

/** Returns a function that opens the phone's own share sheet with some text. */
@Composable
expect fun rememberShareText(): (String) -> Unit

/** Returns a function that puts some text on the clipboard, ready to paste. */
@Composable
expect fun rememberCopyText(): (String) -> Unit

/**
 * Runs [onBack] when the phone's own Back button or gesture is used, instead of what the
 * system would do (leave the screen, or close the app). Android only: iPhones have no such button.
 *
 * @param enabled false leaves Back to the system
 */
@Composable
expect fun OnSystemBack(enabled: Boolean, onBack: () -> Unit)
