/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.presentation

import kotlinx.coroutines.flow.SharingStarted

/**
 * How long a view model keeps its data flowing after the last screen stops watching.
 * Five seconds covers a rotation, where the screen goes away and comes straight back.
 */
private const val STOP_TIMEOUT_MILLIS = 5_000L

/** Keep data flowing while a screen is showing it, and a moment longer. */
internal val WhileScreenIsShown: SharingStarted = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS)
