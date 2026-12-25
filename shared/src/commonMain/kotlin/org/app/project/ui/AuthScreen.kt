/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.app_name
import kimchii.shared.generated.resources.auth_create_account
import kimchii.shared.generated.resources.auth_email
import kimchii.shared.generated.resources.auth_password
import kimchii.shared.generated.resources.auth_sign_in
import kimchii.shared.generated.resources.auth_switch_to_sign_in
import kimchii.shared.generated.resources.auth_switch_to_sign_up
import kimchii.shared.generated.resources.auth_tagline_sign_in
import kimchii.shared.generated.resources.auth_tagline_sign_up
import org.app.project.presentation.AuthViewModel
import org.app.project.theme.Danger
import org.app.project.theme.Dimens
import org.app.project.theme.InkSoft
import org.app.project.theme.Paper
import org.app.project.theme.Rose
import org.app.project.theme.TextSizes
import org.jetbrains.compose.resources.stringResource

/** Signing in and signing up share this one screen; the link at the bottom switches between them. */
@Composable
fun AuthScreen(viewModel: AuthViewModel) {
    var isSignUp by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var nickname by remember { mutableStateOf("") }

    val error by viewModel.error.collectAsState()
    val info by viewModel.info.collectAsState()
    val busy by viewModel.busy.collectAsState()

    // A nickname is only asked for, and so only required, when signing up.
    val formFilled = email.isNotBlank() && password.isNotBlank() && (!isSignUp || nickname.isNotBlank())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPaddingWide),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(Dimens.SpaceHero))
        AuthHeader(isSignUp)

        Spacer(Modifier.height(Dimens.SpaceHuge))
        if (isSignUp) {
            NicknameField(nickname, onValueChange = { nickname = it; viewModel.clearError() })
            Spacer(Modifier.height(Dimens.SpaceMd))
        }
        CredentialField(
            value = email,
            onValueChange = { email = it; viewModel.clearError() },
            label = stringResource(Res.string.auth_email),
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        )
        Spacer(Modifier.height(Dimens.SpaceMd))
        CredentialField(
            value = password,
            onValueChange = { password = it; viewModel.clearError() },
            label = stringResource(Res.string.auth_password),
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
            hidden = true
        )

        AuthMessage(error?.asString(), Danger)
        AuthMessage(info?.asString(), InkSoft)

        Spacer(Modifier.height(Dimens.SpaceXxl))
        SubmitButton(
            text = stringResource(if (isSignUp) Res.string.auth_create_account else Res.string.auth_sign_in),
            enabled = !busy && formFilled,
            busy = busy,
            onClick = {
                if (isSignUp) viewModel.signUp(email, password, nickname) else viewModel.signIn(email, password)
            }
        )

        Spacer(Modifier.height(Dimens.SpaceLg))
        Text(
            stringResource(if (isSignUp) Res.string.auth_switch_to_sign_in else Res.string.auth_switch_to_sign_up),
            fontSize = TextSizes.BodySmall,
            color = Rose,
            modifier = Modifier.clickable { isSignUp = !isSignUp; viewModel.clearMessages() }
        )
    }
}

/** The logo, the app's name, and a line that changes with what the screen is for. */
@Composable
private fun AuthHeader(isSignUp: Boolean) {
    BrandLogo()
    Spacer(Modifier.height(Dimens.SpaceLg))
    Title(stringResource(Res.string.app_name), size = TextSizes.TitleBrand)
    Text(
        stringResource(if (isSignUp) Res.string.auth_tagline_sign_up else Res.string.auth_tagline_sign_in),
        fontSize = TextSizes.BodySmall,
        color = InkSoft
    )
}

/** The email or password field. Typed exactly as entered: no capitals added, nothing auto-corrected. */
@Composable
private fun CredentialField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    hidden: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        visualTransformation = if (hidden) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        shape = CardShape,
        modifier = Modifier.fillMaxWidth()
    )
}

/** An error or a piece of good news under the fields. Draws nothing when there is none. */
@Composable
private fun AuthMessage(message: String?, color: Color) {
    if (message != null) {
        Spacer(Modifier.height(Dimens.ItemGap))
        Text(message, fontSize = TextSizes.BodySmall, color = color)
    }
}

@Composable
private fun SubmitButton(text: String, enabled: Boolean, busy: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = enabled, shape = CardShape, modifier = Modifier.fillMaxWidth()) {
        if (busy) {
            CircularProgressIndicator(modifier = Modifier.size(Dimens.ProgressSize), color = Paper)
        } else {
            Text(text, fontWeight = FontWeight.Medium)
        }
    }
}
