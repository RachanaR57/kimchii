package org.app.project.ui

import androidx.compose.runtime.Composable

/** Returns a function that opens the phone's own share sheet with some text. */
@Composable
expect fun rememberShareText(): (String) -> Unit
