/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.model

import org.jetbrains.compose.resources.StringResource

/**
 * A message for the user that has not been turned into words yet.
 *
 * Code below the screens (view models, syncing) cannot read the strings file directly, because
 * looking a string up needs the screen. So that code hands over a [UiText], and the screen turns
 * it into words when it draws it.
 */
sealed interface UiText {

    /** Text that is already final, such as an explanation sent by the server. */
    data class Plain(val value: String) : UiText

    /** One of the app's own strings, by its name in the strings file. */
    data class Resource(val id: StringResource) : UiText
}
