/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import com.app.kimchii.model.UiText
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.error_code_invalid
import kimchii.shared.generated.resources.error_no_connection
import kimchii.shared.generated.resources.error_too_many_emails
import kimchii.shared.generated.resources.error_unknown
import org.jetbrains.compose.resources.StringResource

/** Something went wrong in a way the user can do something about. [text] says what, in their words. */
class UserFacingException(val text: UiText) : Exception() {
    constructor(message: StringResource) : this(UiText.Resource(message))
}

/** A short message that is safe to show on screen (the raw ones include URLs and headers). */
fun Throwable.toUserMessage(): UiText = when (this) {
    is UserFacingException -> text
    is AuthRestException -> when (errorCode) {
        AuthErrorCode.OtpExpired -> UiText.Resource(Res.string.error_code_invalid)
        AuthErrorCode.OverEmailSendRateLimit -> UiText.Resource(Res.string.error_too_many_emails)
        else -> UiText.Plain(errorDescription)
    }
    is RestException -> UiText.Plain(description ?: error)
    is HttpRequestException -> UiText.Resource(Res.string.error_no_connection)
    else -> firstLineOfMessage()?.let { UiText.Plain(it) } ?: UiText.Resource(Res.string.error_unknown)
}

private fun Throwable.firstLineOfMessage(): String? =
    message?.lineSequence()?.firstOrNull()?.takeIf { it.isNotBlank() }
