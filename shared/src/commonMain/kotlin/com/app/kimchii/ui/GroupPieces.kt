/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.app.kimchii.data.NICKNAME_MAX_LENGTH
import com.app.kimchii.model.Group
import com.app.kimchii.theme.Danger
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.Paper
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.action_cancel
import kimchii.shared.generated.resources.action_save
import kimchii.shared.generated.resources.group_label_my_name
import kimchii.shared.generated.resources.group_memories
import kimchii.shared.generated.resources.group_my_name_hint
import kimchii.shared.generated.resources.group_people
import kimchii.shared.generated.resources.group_summary
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Pieces that more than one of the group screens uses.

/** An invite code is always this many letters and digits. */
internal const val INVITE_CODE_LENGTH = 6

/**
 * The frame of every group screen: back arrow on top, content that scrolls,
 * and the main buttons kept at the bottom.
 */
@Composable
internal fun BackScreen(
    onBack: () -> Unit,
    bottom: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(vertical = Dimens.SpaceLg),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
    ) {
        Box(Modifier.padding(horizontal = Dimens.ScreenPadding)) { BackButton(onBack) }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                // Inside the scrolling part, so the corners of a tilted stamp aren't cut off.
                .padding(horizontal = Dimens.ScreenPadding, vertical = Dimens.SpaceXs),
            verticalArrangement = Arrangement.spacedBy(Dimens.SpaceLg),
            content = content
        )
        Column(
            modifier = Modifier.padding(horizontal = Dimens.ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap),
            content = bottom
        )
    }
}

/** The field for what the user wants to be called in one group. */
@Composable
internal fun NameInGroupField(value: String, onValueChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)) {
        SectionLabel(stringResource(Res.string.group_label_my_name))
        OutlinedTextField(
            value = value,
            onValueChange = { typed -> onValueChange(typed.take(NICKNAME_MAX_LENGTH)) },
            label = { Text(stringResource(Res.string.group_my_name_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            ),
            shape = CardShape,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** "3 people · 12 memories". */
@Composable
internal fun groupSummary(group: Group): String = stringResource(
    Res.string.group_summary,
    pluralStringResource(Res.plurals.group_people, group.memberCount, group.memberCount),
    pluralStringResource(Res.plurals.group_memories, group.entryCount, group.entryCount)
)

/**
 * Asks for a new name, starting from the current one. Save stays off until the name has
 * actually changed and is not blank.
 *
 * @param hint an optional line under the field saying what the change affects
 */
@Composable
internal fun NameDialog(
    title: String,
    label: String,
    current: String,
    maxLength: Int,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    hint: String? = null
) {
    var name by remember { mutableStateOf(current) }
    val cleaned = name.trim()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Title(title, size = TextSizes.TitleDialog) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { typed -> name = typed.take(maxLength) },
                label = { Text(label) },
                supportingText = hint?.let { { Text(it) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    autoCorrectEnabled = false
                ),
                shape = CardShape,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(cleaned) }, enabled = cleaned.isNotEmpty() && cleaned != current) {
                Text(stringResource(Res.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        },
        containerColor = Paper,
        shape = CardShape
    )
}

/** Asks "are you sure?" before something that can't be undone. [confirm] is the word on the red button. */
@Composable
internal fun ConfirmDialog(
    title: String,
    text: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Title(title, size = TextSizes.TitleDialog) },
        text = { Text(text, color = Ink) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm, color = Danger) } },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        },
        containerColor = Paper,
        shape = CardShape
    )
}
