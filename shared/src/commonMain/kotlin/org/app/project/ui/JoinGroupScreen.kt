/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.group_label_invite_code
import kimchii.shared.generated.resources.join_body
import kimchii.shared.generated.resources.join_button
import kimchii.shared.generated.resources.join_hint
import kimchii.shared.generated.resources.join_rejected
import kimchii.shared.generated.resources.join_title
import org.app.project.presentation.GroupViewModel
import org.app.project.theme.CardWhite
import org.app.project.theme.Danger
import org.app.project.theme.Dimens
import org.app.project.theme.Ink
import org.app.project.theme.InkSoft
import org.app.project.theme.TextSizes
import org.jetbrains.compose.resources.stringResource

/**
 * Typing an invite code to join someone's group.
 *
 * @param nickname what the name-in-group field starts with
 */
@Composable
fun JoinGroupScreen(viewModel: GroupViewModel, nickname: String, onBack: () -> Unit, onJoined: () -> Unit) {
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    val rejected by viewModel.codeRejected.collectAsState()

    val codeField = rememberTextFieldState()
    val code = codeField.text.toString()
    // A "wrong code" message belongs to the code that was tried, not the one being typed now.
    LaunchedEffect(code) { viewModel.clearMessages() }
    var myName by remember { mutableStateOf(nickname) }

    BackScreen(
        onBack = onBack,
        bottom = {
            ErrorText(error?.asString())
            Hint(stringResource(Res.string.join_hint))
            PrimaryButton(
                stringResource(Res.string.join_button),
                onClick = { viewModel.join(code, myName, onJoined) },
                enabled = code.length == INVITE_CODE_LENGTH && myName.isNotBlank(),
                busy = busy
            )
        }
    ) {
        Title(stringResource(Res.string.join_title))
        Text(
            stringResource(Res.string.join_body, INVITE_CODE_LENGTH),
            fontSize = TextSizes.Body,
            color = InkSoft
        )
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)) {
            SectionLabel(stringResource(Res.string.group_label_invite_code))
            CodeField(codeField, isError = rejected)
            if (rejected) ErrorText(stringResource(Res.string.join_rejected))
        }
        NameInGroupField(myName) { myName = it }
    }
}

/** The big, spaced-out field the code is typed into. */
@Composable
private fun CodeField(state: TextFieldState, isError: Boolean) {
    OutlinedTextField(
        state = state,
        inputTransformation = CodeInput,
        lineLimits = TextFieldLineLimits.SingleLine,
        isError = isError,
        textStyle = TextStyle(
            fontFamily = LocalTextStyle.current.fontFamily,
            fontSize = TextSizes.CodeInput,
            fontWeight = FontWeight.Bold,
            letterSpacing = TextSizes.TrackingCode,
            textAlign = TextAlign.Center,
            color = Ink
        ),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Ascii,
            imeAction = ImeAction.Next
        ),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = CardWhite,
            focusedContainerColor = CardWhite,
            errorContainerColor = CardWhite,
            unfocusedBorderColor = Ink,
            errorBorderColor = Danger
        ),
        shape = CardShape,
        modifier = Modifier.fillMaxWidth()
    )
}

/** Keeps only letters and digits, in capitals, whatever is typed or pasted ("7q4-xkp" -> "7Q4XKP"). */
private val CodeInput = InputTransformation {
    val typed = asCharSequence().toString()
    val clean = cleanInviteCode(typed)
    if (clean != typed) {
        replace(0, length, clean)
        placeCursorAtEnd()
    }
}

/** What [typed] is worth as an invite code: its letters and digits, in capitals, up to the code's length. */
internal fun cleanInviteCode(typed: String): String =
    typed.filter { it.isLetterOrDigit() }.uppercase().take(INVITE_CODE_LENGTH)
