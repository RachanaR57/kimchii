/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.app.kimchii.presentation.GroupViewModel
import com.app.kimchii.theme.CardWhite
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.create_button
import kimchii.shared.generated.resources.create_label_name
import kimchii.shared.generated.resources.create_name
import kimchii.shared.generated.resources.create_name_hint
import kimchii.shared.generated.resources.create_next_hint
import kimchii.shared.generated.resources.create_stamp_note
import kimchii.shared.generated.resources.create_title
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

internal const val GROUP_NAME_MAX_LENGTH = 40

/** Each dash of the dashed border, and each gap, is this many times as long as the line is thick. */
private const val DASH_LENGTH_IN_STROKES = 3

/**
 * Naming a new group.
 *
 * @param nickname what the name-in-group field starts with
 * @param onCreated called with the new group's id once the server has made it
 */
@Composable
fun CreateGroupScreen(
    viewModel: GroupViewModel,
    nickname: String,
    onBack: () -> Unit,
    onCreated: (groupId: String) -> Unit
) {
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    LaunchedEffect(Unit) { viewModel.clearMessages() }

    // Picked once per visit, so pressing the button again after a lost connection can't make two groups.
    val id = remember { Uuid.random().toString() }
    var name by remember { mutableStateOf("") }
    var myName by remember { mutableStateOf(nickname) }

    BackScreen(
        onBack = onBack,
        bottom = {
            ErrorText(error?.asString())
            Hint(stringResource(Res.string.create_next_hint))
            PrimaryButton(
                stringResource(Res.string.create_button),
                onClick = { viewModel.create(id, name, myName) { onCreated(id) } },
                enabled = name.isNotBlank() && myName.isNotBlank(),
                busy = busy
            )
        }
    ) {
        Title(stringResource(Res.string.create_title))
        GroupNameField(name, onValueChange = { name = it })
        NameInGroupField(myName) { myName = it }
        StampPreview(id, name)
    }
}

@Composable
private fun GroupNameField(name: String, onValueChange: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)) {
        SectionLabel(stringResource(Res.string.create_label_name))
        OutlinedTextField(
            value = name,
            onValueChange = { typed -> onValueChange(typed.take(GROUP_NAME_MAX_LENGTH)) },
            label = { Text(stringResource(Res.string.create_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = CardWhite,
                focusedContainerColor = CardWhite,
                unfocusedBorderColor = Ink
            ),
            shape = CardShape,
            modifier = Modifier.fillMaxWidth()
        )
        Hint(stringResource(Res.string.create_name_hint))
    }
}

/** Shows the stamp the group will get. It changes as the name is typed. */
@Composable
private fun StampPreview(groupId: String, name: String) {
    Row(
        modifier = Modifier.fillMaxWidth().dashedBorder().padding(Dimens.CardPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.BadgeGap)
    ) {
        GroupStamp(groupId, name, Dimens.StampHeader)
        Text(
            stringResource(Res.string.create_stamp_note),
            fontSize = TextSizes.BodySmall,
            lineHeight = TextSizes.LineBodySmall,
            color = Ink
        )
    }
}

/** A dashed ink outline with the same corners as a card. */
private fun Modifier.dashedBorder() = drawBehind {
    val width = Dimens.BorderThick.toPx()
    val dash = width * DASH_LENGTH_IN_STROKES
    drawRoundRect(
        Ink,
        cornerRadius = CornerRadius(Dimens.CornerCard.toPx()),
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)))
    )
}
