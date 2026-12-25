/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.model

/** What kind of memory it is. Decides its colour and tag. */
enum class EntryType {
    TRAVEL,
    FOOD
}

/** Whether the place has been visited or is on the wish list. */
enum class EntryStatus {
    BEEN,
    WANT_TO_GO
}