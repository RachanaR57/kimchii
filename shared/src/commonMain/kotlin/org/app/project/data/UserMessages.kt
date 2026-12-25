/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.data

import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.error_no_connection
import kimchii.shared.generated.resources.error_unknown
import org.app.project.model.UiText
import org.jetbrains.compose.resources.StringResource

/** Something went wrong in a way the user can do something about. [text] says what, in their words. */
class UserFacingException(val text: UiText) : Exception() {
    constructor(message: StringResource) : this(UiText.Resource(message))
}

/** A short message that is safe to show on screen (the raw ones include URLs and headers). */
fun Throwable.toUserMessage(): UiText = when (this) {
    is UserFacingException -> text
    is AuthRestException -> UiText.Plain(errorDescription)
    is RestException -> UiText.Plain(description ?: error)
    is HttpRequestException -> UiText.Resource(Res.string.error_no_connection)
    else -> firstLineOfMessage()?.let { UiText.Plain(it) } ?: UiText.Resource(Res.string.error_unknown)
}

private fun Throwable.firstLineOfMessage(): String? =
    message?.lineSequence()?.firstOrNull()?.takeIf { it.isNotBlank() }
