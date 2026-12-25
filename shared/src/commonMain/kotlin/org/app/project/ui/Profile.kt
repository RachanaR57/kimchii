/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.profile_log_out
import kimchii.shared.generated.resources.profile_log_out_anyway
import kimchii.shared.generated.resources.profile_nickname
import kimchii.shared.generated.resources.profile_nickname_hint
import kimchii.shared.generated.resources.profile_save_nickname
import kimchii.shared.generated.resources.profile_stay_logged_in
import kimchii.shared.generated.resources.profile_title
import kimchii.shared.generated.resources.profile_unsynced_warning
import kimchii.shared.generated.resources.status_one_moment
import org.app.project.data.NICKNAME_MAX_LENGTH
import org.app.project.data.Profile
import org.app.project.presentation.AuthViewModel
import org.app.project.theme.Danger
import org.app.project.theme.Dimens
import org.app.project.theme.InkSoft
import org.app.project.theme.Paper
import org.app.project.theme.TextSizes
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The round button on Home: the first letter of the nickname. Opens the profile sheet. */
@Composable
fun ProfileIcon(profile: Profile?, onClick: () -> Unit) {
    val description = stringResource(Res.string.profile_title)
    // The badge is drawn smaller than the area that reacts to a finger.
    Box(
        modifier = Modifier
            .size(Dimens.TouchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) { PersonBadge(profile?.displayName.orEmpty(), Dimens.BadgeProfileIcon) }
}

/** The field for a nickname. Stops taking letters at [NICKNAME_MAX_LENGTH]. */
@Composable
fun NicknameField(value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { typed -> onValueChange(typed.take(NICKNAME_MAX_LENGTH)) },
        label = { Text(stringResource(Res.string.profile_nickname)) },
        supportingText = { Text(stringResource(Res.string.profile_nickname_hint)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Next
        ),
        shape = CardShape,
        modifier = Modifier.fillMaxWidth()
    )
}

/** What the buttons on the profile sheet do. */
class ProfileActions(
    val onSaveNickname: (String) -> Unit,
    val onLogOut: () -> Unit,
    /** Log out even though some changes will be lost. */
    val onLogOutAnyway: () -> Unit,
    /** Backs out of logging out after the warning. */
    val onStay: () -> Unit
)

/** Connects [ProfileContent] to the view model and puts it in a bottom sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(viewModel: AuthViewModel, onDismiss: () -> Unit) {
    val profile by viewModel.profile.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    val unsynced by viewModel.unsyncedOnLogout.collectAsState()

    // Start clean: no warning or error left over from the last time it was open.
    LaunchedEffect(Unit) { viewModel.clearMessages() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Paper
    ) {
        ProfileContent(
            profile = profile,
            busy = busy,
            error = error?.asString(),
            unsyncedChanges = unsynced,
            actions = ProfileActions(
                onSaveNickname = { viewModel.setNickname(it) },
                onLogOut = { viewModel.logOut() },
                onLogOutAnyway = { viewModel.logOut(discardUnsynced = true) },
                onStay = { viewModel.clearMessages() }
            )
        )
    }
}

/**
 * What is inside the profile sheet: who is signed in, and logging out.
 *
 * @param unsyncedChanges null normally; a number once logging out would lose that many changes,
 *   which swaps the log-out button for a warning and a choice
 */
@Composable
fun ProfileContent(
    profile: Profile?,
    busy: Boolean,
    error: String?,
    unsyncedChanges: Int?,
    actions: ProfileActions
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = Dimens.ScreenPadding, end = Dimens.ScreenPadding, bottom = Dimens.SheetBottomPadding)
    ) {
        ProfileHeader(profile)

        // Accounts made before nicknames existed can add theirs here.
        if (profile != null && profile.nickname == null) {
            AddNickname(enabled = !busy, onSave = actions.onSaveNickname)
        }

        if (error != null) {
            Spacer(Modifier.height(Dimens.SpaceMd))
            ErrorText(error)
        }

        Spacer(Modifier.height(Dimens.SpaceXl))
        if (unsyncedChanges == null) {
            SheetButton(
                text = stringResource(if (busy) Res.string.status_one_moment else Res.string.profile_log_out),
                onClick = actions.onLogOut,
                enabled = !busy,
                danger = true
            )
        } else {
            UnsyncedWarning(unsyncedChanges, enabled = !busy, actions = actions)
        }
    }
}

/** The badge, the name and the email address. */
@Composable
private fun ProfileHeader(profile: Profile?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.BadgeGap)
    ) {
        PersonBadge(profile?.displayName.orEmpty(), Dimens.BadgeProfileSheet)
        Column {
            Title(profile?.displayName.orEmpty(), size = TextSizes.TitleSheet, maxLines = 1)
            Text(
                profile?.email.orEmpty(),
                fontSize = TextSizes.BodySmall,
                color = InkSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AddNickname(enabled: Boolean, onSave: (String) -> Unit) {
    var nickname by remember { mutableStateOf("") }
    Spacer(Modifier.height(Dimens.FormBlockGap))
    NicknameField(nickname, onValueChange = { nickname = it })
    Spacer(Modifier.height(Dimens.FieldButtonGap))
    SheetButton(
        text = stringResource(Res.string.profile_save_nickname),
        onClick = { onSave(nickname) },
        enabled = enabled && nickname.isNotBlank(),
        filled = true
    )
}

/** Shown in place of the log-out button when logging out would throw changes away. */
@Composable
private fun UnsyncedWarning(changes: Int, enabled: Boolean, actions: ProfileActions) {
    Text(
        pluralStringResource(Res.plurals.profile_unsynced_warning, changes, changes),
        fontSize = TextSizes.Body,
        color = Danger
    )
    Spacer(Modifier.height(Dimens.SpaceMd))
    SheetButton(
        text = stringResource(Res.string.profile_stay_logged_in),
        onClick = actions.onStay,
        enabled = enabled,
        filled = true
    )
    SheetButton(
        text = stringResource(Res.string.profile_log_out_anyway),
        onClick = actions.onLogOutAnyway,
        enabled = enabled,
        danger = true
    )
}

/** A full-width button on the sheet: [filled] for the safe choice, outlined otherwise. */
@Composable
private fun SheetButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean,
    filled: Boolean = false,
    danger: Boolean = false
) {
    val modifier = Modifier.fillMaxWidth()
    if (filled) {
        Button(onClick = onClick, enabled = enabled, shape = CardShape, modifier = modifier) { Text(text) }
    } else {
        OutlinedButton(onClick = onClick, enabled = enabled, shape = CardShape, modifier = modifier) {
            if (danger) Text(text, color = Danger) else Text(text)
        }
    }
}
