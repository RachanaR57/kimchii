/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import com.app.kimchii.model.Group
import com.app.kimchii.model.Invite
import com.app.kimchii.presentation.GroupViewModel
import com.app.kimchii.theme.CardWhite
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.InkSoft
import com.app.kimchii.theme.Lime
import com.app.kimchii.theme.LimeDeep
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.action_done
import kimchii.shared.generated.resources.action_try_again
import kimchii.shared.generated.resources.group_label_invite_code
import kimchii.shared.generated.resources.invite_body
import kimchii.shared.generated.resources.invite_code_description
import kimchii.shared.generated.resources.invite_copied
import kimchii.shared.generated.resources.invite_copy
import kimchii.shared.generated.resources.invite_expiry
import kimchii.shared.generated.resources.invite_loading
import kimchii.shared.generated.resources.invite_loading_description
import kimchii.shared.generated.resources.invite_new_code
import kimchii.shared.generated.resources.invite_share
import kimchii.shared.generated.resources.invite_share_message
import kimchii.shared.generated.resources.invite_title
import org.jetbrains.compose.resources.stringResource

/** What the buttons on the invite screen do. */
class InviteActions(
    /** Ask for the code again after it could not be fetched. */
    val onRetry: () -> Unit,
    /** Replace the code with a new one; the old one stops working. */
    val onRenew: () -> Unit,
    val onBack: () -> Unit,
    val onDone: () -> Unit
)

/** Connects [InviteContent] to the view model, and fetches the code when the screen opens. */
@Composable
fun InviteScreen(viewModel: GroupViewModel, group: Group, onBack: () -> Unit, onDone: () -> Unit) {
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    val latest by viewModel.invite.collectAsState()
    LaunchedEffect(group.id) { viewModel.loadInvite(group.id) }

    InviteContent(
        group = group,
        // The view model keeps the last code it fetched, which may belong to another group.
        invite = latest?.takeIf { it.groupId == group.id }?.invite,
        busy = busy,
        error = error?.asString(),
        actions = InviteActions(
            onRetry = { viewModel.loadInvite(group.id) },
            onRenew = { viewModel.loadInvite(group.id, renew = true) },
            onBack = onBack,
            onDone = onDone
        )
    )
}

/**
 * A group's invite code, with ways to copy it, share it, or replace it.
 *
 * @param invite null while the code is still being fetched
 */
@Composable
fun InviteContent(group: Group, invite: Invite?, busy: Boolean, error: String?, actions: InviteActions) {
    BackScreen(
        onBack = actions.onBack,
        bottom = { SecondaryButton(stringResource(Res.string.action_done), actions.onDone) }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.BadgeGap)
        ) {
            GroupStamp(group.id, group.name, Dimens.StampHeader)
            Title(stringResource(Res.string.invite_title, group.name), size = TextSizes.TitleSection)
        }
        Text(
            stringResource(Res.string.invite_body),
            fontSize = TextSizes.Body,
            lineHeight = TextSizes.LineBody,
            color = InkSoft
        )
        InviteCodeCard(invite)
        if (error != null) {
            ErrorText(error)
            if (invite == null) {
                SecondaryButton(stringResource(Res.string.action_try_again), actions.onRetry, enabled = !busy)
            }
        }
        CopyAndShareButtons(group, invite)
        TextLink(
            stringResource(Res.string.invite_new_code),
            onClick = actions.onRenew,
            enabled = !busy && invite != null
        )
    }
}

/** The lime card with the code, one character per box, and how long it works. */
@Composable
private fun InviteCodeCard(invite: Invite?) {
    val code = invite?.code.orEmpty()
    // A screen reader reads the code one character at a time instead of trying to say it as a word.
    val description = if (invite == null) {
        stringResource(Res.string.invite_loading_description)
    } else {
        stringResource(Res.string.invite_code_description, code.toList().joinToString(" "))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Lime, CardShape)
            .border(Dimens.BorderThick, Ink, CardShape)
            .padding(
                start = Dimens.CardPadding,
                end = Dimens.CardPadding,
                top = Dimens.SpaceLg,
                bottom = Dimens.InviteCardBottomPadding
            ),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
    ) {
        SectionLabel(stringResource(Res.string.group_label_invite_code), color = LimeDeep)
        Row(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description },
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
        ) {
            repeat(INVITE_CODE_LENGTH) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(Dimens.CodeBoxHeight)
                        .background(CardWhite, CardShape)
                        .border(Dimens.BorderThick, Ink, CardShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        code.getOrNull(index)?.toString().orEmpty(),
                        fontSize = TextSizes.CodeBox,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                }
            }
        }
        Hint(
            if (invite == null) {
                stringResource(Res.string.invite_loading)
            } else {
                stringResource(Res.string.invite_expiry, displayDate(epochMillisToIsoDate(invite.expiresAt)))
            },
            color = LimeDeep
        )
    }
}

@Composable
private fun CopyAndShareButtons(group: Group, invite: Invite?) {
    val copy = rememberCopyText()
    val share = rememberShareText()
    // Goes back to "Copy code" when a new code arrives.
    var copied by remember(invite) { mutableStateOf(false) }
    val shareMessage = stringResource(Res.string.invite_share_message, group.name, invite?.code.orEmpty())

    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        SecondaryButton(
            stringResource(if (copied) Res.string.invite_copied else Res.string.invite_copy),
            onClick = {
                invite?.let {
                    copy(it.code)
                    copied = true
                }
            },
            enabled = invite != null,
            modifier = Modifier.weight(1f)
        )
        PrimaryButton(
            stringResource(Res.string.invite_share),
            onClick = { share(shareMessage) },
            enabled = invite != null,
            modifier = Modifier.weight(1f)
        )
    }
}
