/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.model

import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** The time right now, in milliseconds since 1970. Memories are stamped with this when they change. */
@OptIn(ExperimentalTime::class)
fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()
