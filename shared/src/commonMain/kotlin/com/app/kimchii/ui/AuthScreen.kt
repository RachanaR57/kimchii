/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.runtime.LaunchedEffect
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
import com.app.kimchii.data.PASSWORD_MIN_LENGTH
import com.app.kimchii.presentation.AuthStep
import com.app.kimchii.presentation.AuthViewModel
import com.app.kimchii.theme.Danger
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.InkSoft
import com.app.kimchii.theme.Paper
import com.app.kimchii.theme.Rose
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.app_name
import kimchii.shared.generated.resources.auth_back_to_sign_in
import kimchii.shared.generated.resources.auth_code
import kimchii.shared.generated.resources.auth_confirm_body
import kimchii.shared.generated.resources.auth_confirm_button
import kimchii.shared.generated.resources.auth_confirm_hint
import kimchii.shared.generated.resources.auth_create_account
import kimchii.shared.generated.resources.auth_email
import kimchii.shared.generated.resources.auth_forgot_body
import kimchii.shared.generated.resources.auth_forgot_password
import kimchii.shared.generated.resources.auth_new_password
import kimchii.shared.generated.resources.auth_password
import kimchii.shared.generated.resources.auth_password_hint
import kimchii.shared.generated.resources.auth_resend_code
import kimchii.shared.generated.resources.auth_reset_body
import kimchii.shared.generated.resources.auth_reset_hint
import kimchii.shared.generated.resources.auth_save_password
import kimchii.shared.generated.resources.auth_send_code
import kimchii.shared.generated.resources.auth_sign_in
import kimchii.shared.generated.resources.auth_switch_to_sign_in
import kimchii.shared.generated.resources.auth_switch_to_sign_up
import kimchii.shared.generated.resources.auth_tagline_confirm
import kimchii.shared.generated.resources.auth_tagline_forgot
import kimchii.shared.generated.resources.auth_tagline_new_password
import kimchii.shared.generated.resources.auth_tagline_sign_in
import kimchii.shared.generated.resources.auth_tagline_sign_up
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Emailed codes are at least this long. Supabase can be set to send longer ones, up to the maximum. */
internal const val EMAIL_CODE_MIN_LENGTH = 6
internal const val EMAIL_CODE_MAX_LENGTH = 10

/** What [typed] is worth as an emailed code: its digits only ("123 456" -> "123456"). */
internal fun cleanEmailCode(typed: String): String =
    typed.filter { it in '0'..'9' }.take(EMAIL_CODE_MAX_LENGTH)

/**
 * Everything typed on the sign-in screens. It is kept in one place, above the individual
 * steps, so that the email address carries over from one step to the next.
 */
private class AuthForm {
    var email by mutableStateOf("")
    var password by mutableStateOf("")
    var nickname by mutableStateOf("")
    var code by mutableStateOf("")
    var newPassword by mutableStateOf("")
}

/**
 * Everything before the user is signed in: signing in, signing up, confirming an email
 * address, and resetting a forgotten password. The view model says which step is showing.
 */
@Composable
fun AuthScreen(viewModel: AuthViewModel) {
    val step by viewModel.step.collectAsState()
    val error by viewModel.error.collectAsState()
    val info by viewModel.info.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val form = remember { AuthForm() }

    // The phone's Back button returns to signing in instead of closing the app.
    OnSystemBack(enabled = step != AuthStep.SignIn) { viewModel.show(AuthStep.SignIn) }

    // A code or new password typed on one step should not still be there on the next.
    LaunchedEffect(step) {
        form.code = ""
        form.newPassword = ""
    }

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
        AuthHeader(step)
        Spacer(Modifier.height(Dimens.SpaceHuge))

        val messages: @Composable () -> Unit = {
            AuthMessage(error?.asString(), Danger)
            AuthMessage(info?.asString(), InkSoft)
        }
        when (step) {
            AuthStep.SignIn -> SignInStep(form, busy, viewModel, messages)
            AuthStep.SignUp -> SignUpStep(form, busy, viewModel, messages)
            AuthStep.ConfirmEmail -> ConfirmEmailStep(form, busy, viewModel, messages)
            AuthStep.ForgotPassword -> ForgotPasswordStep(form, busy, viewModel, messages)
            AuthStep.NewPassword -> NewPasswordStep(form, busy, viewModel, messages)
        }
    }
}

/** The logo, the app's name, and a line saying which step this is. */
@Composable
private fun AuthHeader(step: AuthStep) {
    BrandLogo()
    Spacer(Modifier.height(Dimens.SpaceLg))
    Title(stringResource(Res.string.app_name), size = TextSizes.TitleBrand)
    Text(stringResource(step.tagline()), fontSize = TextSizes.BodySmall, color = InkSoft)
}

private fun AuthStep.tagline(): StringResource = when (this) {
    AuthStep.SignIn -> Res.string.auth_tagline_sign_in
    AuthStep.SignUp -> Res.string.auth_tagline_sign_up
    AuthStep.ConfirmEmail -> Res.string.auth_tagline_confirm
    AuthStep.ForgotPassword -> Res.string.auth_tagline_forgot
    AuthStep.NewPassword -> Res.string.auth_tagline_new_password
}

@Composable
private fun ColumnScope.SignInStep(
    form: AuthForm,
    busy: Boolean,
    viewModel: AuthViewModel,
    messages: @Composable () -> Unit
) {
    EmailField(form.email, onValueChange = { form.email = it; viewModel.clearError() })
    Spacer(Modifier.height(Dimens.SpaceMd))
    PasswordField(
        value = form.password,
        onValueChange = { form.password = it; viewModel.clearError() },
        label = stringResource(Res.string.auth_password)
    )
    messages()

    Spacer(Modifier.height(Dimens.SpaceXxl))
    SubmitButton(
        text = stringResource(Res.string.auth_sign_in),
        enabled = !busy && form.email.isNotBlank() && form.password.isNotBlank(),
        busy = busy,
        onClick = { viewModel.signIn(form.email, form.password) }
    )

    Spacer(Modifier.height(Dimens.SpaceLg))
    StepLink(Res.string.auth_switch_to_sign_up) { viewModel.show(AuthStep.SignUp) }
    Spacer(Modifier.height(Dimens.SpaceMd))
    StepLink(Res.string.auth_forgot_password) { viewModel.show(AuthStep.ForgotPassword) }
    Spacer(Modifier.height(Dimens.SpaceSm))
    PrivacyPolicyLink()
}

@Composable
private fun ColumnScope.SignUpStep(
    form: AuthForm,
    busy: Boolean,
    viewModel: AuthViewModel,
    messages: @Composable () -> Unit
) {
    NicknameField(form.nickname, onValueChange = { form.nickname = it; viewModel.clearError() })
    Spacer(Modifier.height(Dimens.SpaceMd))
    EmailField(form.email, onValueChange = { form.email = it; viewModel.clearError() })
    Spacer(Modifier.height(Dimens.SpaceMd))
    PasswordField(
        value = form.password,
        onValueChange = { form.password = it; viewModel.clearError() },
        label = stringResource(Res.string.auth_password),
        hint = stringResource(Res.string.auth_password_hint, PASSWORD_MIN_LENGTH)
    )
    messages()

    Spacer(Modifier.height(Dimens.SpaceXxl))
    val formFilled = form.nickname.isNotBlank() &&
        form.email.isNotBlank() &&
        form.password.length >= PASSWORD_MIN_LENGTH
    SubmitButton(
        text = stringResource(Res.string.auth_create_account),
        enabled = !busy && formFilled,
        busy = busy,
        onClick = { viewModel.signUp(form.email, form.password, form.nickname) }
    )

    Spacer(Modifier.height(Dimens.SpaceLg))
    StepLink(Res.string.auth_switch_to_sign_in) { viewModel.show(AuthStep.SignIn) }
    // Both stores want the policy to be reachable before an account is made.
    Spacer(Modifier.height(Dimens.SpaceSm))
    PrivacyPolicyLink()
}

/** After signing up: type the code from the email to prove the address is real. */
@Composable
private fun ColumnScope.ConfirmEmailStep(
    form: AuthForm,
    busy: Boolean,
    viewModel: AuthViewModel,
    messages: @Composable () -> Unit
) {
    StepText(stringResource(Res.string.auth_confirm_body, form.email.trim()))
    Spacer(Modifier.height(Dimens.SpaceLg))
    CodeField(form.code, onValueChange = { form.code = it; viewModel.clearError() }, imeAction = ImeAction.Done)
    messages()

    Spacer(Modifier.height(Dimens.SpaceXxl))
    SubmitButton(
        text = stringResource(Res.string.auth_confirm_button),
        enabled = !busy && form.code.length >= EMAIL_CODE_MIN_LENGTH,
        busy = busy,
        onClick = { viewModel.confirmEmail(form.email, form.code) }
    )

    Spacer(Modifier.height(Dimens.SpaceLg))
    Hint(stringResource(Res.string.auth_confirm_hint))
    Spacer(Modifier.height(Dimens.SpaceSm))
    TextLink(
        stringResource(Res.string.auth_resend_code),
        onClick = { viewModel.resendCode(form.email) },
        enabled = !busy
    )
    StepLink(Res.string.auth_back_to_sign_in) { viewModel.show(AuthStep.SignIn) }
}

/** Forgot the password, part one: say which account, and a code is emailed. */
@Composable
private fun ColumnScope.ForgotPasswordStep(
    form: AuthForm,
    busy: Boolean,
    viewModel: AuthViewModel,
    messages: @Composable () -> Unit
) {
    StepText(stringResource(Res.string.auth_forgot_body))
    Spacer(Modifier.height(Dimens.SpaceLg))
    EmailField(
        form.email,
        onValueChange = { form.email = it; viewModel.clearError() },
        imeAction = ImeAction.Done
    )
    messages()

    Spacer(Modifier.height(Dimens.SpaceXxl))
    SubmitButton(
        text = stringResource(Res.string.auth_send_code),
        enabled = !busy && form.email.isNotBlank(),
        busy = busy,
        onClick = { viewModel.sendPasswordReset(form.email) }
    )

    Spacer(Modifier.height(Dimens.SpaceLg))
    StepLink(Res.string.auth_back_to_sign_in) { viewModel.show(AuthStep.SignIn) }
}

/** Forgot the password, part two: the emailed code and the new password together. */
@Composable
private fun ColumnScope.NewPasswordStep(
    form: AuthForm,
    busy: Boolean,
    viewModel: AuthViewModel,
    messages: @Composable () -> Unit
) {
    StepText(stringResource(Res.string.auth_reset_body, form.email.trim()))
    Spacer(Modifier.height(Dimens.SpaceLg))
    CodeField(form.code, onValueChange = { form.code = it; viewModel.clearError() }, imeAction = ImeAction.Next)
    Spacer(Modifier.height(Dimens.SpaceMd))
    PasswordField(
        value = form.newPassword,
        onValueChange = { form.newPassword = it; viewModel.clearError() },
        label = stringResource(Res.string.auth_new_password),
        hint = stringResource(Res.string.auth_password_hint, PASSWORD_MIN_LENGTH)
    )
    messages()

    Spacer(Modifier.height(Dimens.SpaceXxl))
    // Checked here, before the code is sent off: a code only works once, so it would be
    // wasted on a password the server is going to refuse.
    val formFilled = form.code.length >= EMAIL_CODE_MIN_LENGTH && form.newPassword.length >= PASSWORD_MIN_LENGTH
    SubmitButton(
        text = stringResource(Res.string.auth_save_password),
        enabled = !busy && formFilled,
        busy = busy,
        onClick = { viewModel.resetPassword(form.email, form.code, form.newPassword) }
    )

    Spacer(Modifier.height(Dimens.SpaceLg))
    Hint(stringResource(Res.string.auth_reset_hint))
    Spacer(Modifier.height(Dimens.SpaceSm))
    TextLink(
        stringResource(Res.string.auth_resend_code),
        onClick = { viewModel.resendCode(form.email) },
        enabled = !busy
    )
    StepLink(Res.string.auth_back_to_sign_in) { viewModel.show(AuthStep.SignIn) }
}

/** A sentence or two explaining a step, above its fields. */
@Composable
private fun StepText(text: String) {
    Text(
        text,
        fontSize = TextSizes.Body,
        lineHeight = TextSizes.LineBody,
        color = InkSoft,
        modifier = Modifier.fillMaxWidth()
    )
}

/** A rose-coloured line of text that leads to another step. */
@Composable
private fun StepLink(text: StringResource, onClick: () -> Unit) {
    Text(
        stringResource(text),
        fontSize = TextSizes.BodySmall,
        color = Rose,
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun EmailField(value: String, onValueChange: (String) -> Unit, imeAction: ImeAction = ImeAction.Next) {
    CredentialField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(Res.string.auth_email),
        keyboardType = KeyboardType.Email,
        imeAction = imeAction
    )
}

/** @param hint a note under the field, such as the shortest password allowed */
@Composable
private fun PasswordField(value: String, onValueChange: (String) -> Unit, label: String, hint: String? = null) {
    CredentialField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        keyboardType = KeyboardType.Password,
        imeAction = ImeAction.Done,
        hidden = true,
        hint = hint
    )
}

/** The field for an emailed code. Only digits get in, whatever is typed or pasted. */
@Composable
private fun CodeField(value: String, onValueChange: (String) -> Unit, imeAction: ImeAction) {
    CredentialField(
        value = value,
        onValueChange = { typed -> onValueChange(cleanEmailCode(typed)) },
        label = stringResource(Res.string.auth_code),
        keyboardType = KeyboardType.Number,
        imeAction = imeAction
    )
}

/** A field on the sign-in screens. Typed exactly as entered: no capitals added, nothing auto-corrected. */
@Composable
private fun CredentialField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    hidden: Boolean = false,
    hint: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        supportingText = hint?.let { text -> { Text(text) } },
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
