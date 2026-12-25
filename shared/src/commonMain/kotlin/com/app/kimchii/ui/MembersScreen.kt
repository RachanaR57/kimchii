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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.app.kimchii.model.Group
import com.app.kimchii.model.GroupMember
import com.app.kimchii.presentation.GroupViewModel
import com.app.kimchii.theme.CardWhite
import com.app.kimchii.theme.Danger
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.Hairline
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.InkSoft
import com.app.kimchii.theme.Paper
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.action_leave
import kimchii.shared.generated.resources.action_remove
import kimchii.shared.generated.resources.create_name
import kimchii.shared.generated.resources.members_invite
import kimchii.shared.generated.resources.members_label
import kimchii.shared.generated.resources.members_leave
import kimchii.shared.generated.resources.members_leave_body
import kimchii.shared.generated.resources.members_leave_body_last
import kimchii.shared.generated.resources.members_leave_title
import kimchii.shared.generated.resources.members_remove_body
import kimchii.shared.generated.resources.members_remove_title
import kimchii.shared.generated.resources.members_rename
import kimchii.shared.generated.resources.members_show_invite_code
import kimchii.shared.generated.resources.members_tag_owner
import kimchii.shared.generated.resources.members_unknown
import kimchii.shared.generated.resources.members_you
import kimchii.shared.generated.resources.status_one_moment
import org.jetbrains.compose.resources.stringResource

/** What the buttons on the members screen do. */
class MembersActions(
    val onBack: () -> Unit,
    val onInvite: () -> Unit,
    /** Called with the new name once the owner has saved it. */
    val onRename: (String) -> Unit,
    /** Called once the owner has confirmed removing someone. */
    val onRemove: (GroupMember) -> Unit,
    /** Called once the user has confirmed leaving. */
    val onLeave: () -> Unit
)

/**
 * Connects [MembersContent] to the view model.
 *
 * @param onLeft where to go once the user has left the group
 */
@Composable
fun MembersScreen(
    viewModel: GroupViewModel,
    group: Group,
    onBack: () -> Unit,
    onInvite: () -> Unit,
    onLeft: () -> Unit
) {
    val members by remember(group.id) { viewModel.members(group.id) }.collectAsState(emptyList())
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    LaunchedEffect(Unit) { viewModel.clearMessages() }

    MembersContent(
        group = group,
        members = members,
        busy = busy,
        error = error?.asString(),
        actions = MembersActions(
            onBack = onBack,
            onInvite = onInvite,
            onRename = { name -> viewModel.rename(group.id, name) },
            onRemove = { member -> viewModel.removeMember(group.id, member.userId) },
            onLeave = { viewModel.leave(group.id, onLeft) }
        )
    )
}

/** Who is in a group. The owner can rename it and remove people; anyone can invite or leave. */
@Composable
fun MembersContent(
    group: Group,
    members: List<GroupMember>,
    busy: Boolean,
    error: String?,
    actions: MembersActions
) {
    // Removing and leaving both ask first. These remember which question is open.
    var removing by remember { mutableStateOf<GroupMember?>(null) }
    var leaving by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }

    BackScreen(
        onBack = actions.onBack,
        bottom = {
            ErrorText(error)
            PrimaryButton(
                stringResource(
                    if (group.isOwner) Res.string.members_show_invite_code else Res.string.members_invite
                ),
                onClick = actions.onInvite,
                enabled = !busy
            )
            SecondaryButton(
                stringResource(if (busy) Res.string.status_one_moment else Res.string.members_leave),
                onClick = { leaving = true },
                enabled = !busy,
                color = Danger
            )
        }
    ) {
        MembersHeader(group)
        if (group.isOwner) {
            TextLink(stringResource(Res.string.members_rename), onClick = { renaming = true }, enabled = !busy)
        }
        SectionLabel(stringResource(Res.string.members_label))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(CardWhite)
                .border(Dimens.BorderThick, Ink, CardShape)
        ) {
            members.forEachIndexed { index, member ->
                if (index > 0) HorizontalDivider(color = Hairline)
                MemberRow(
                    member = member,
                    showRemove = group.isOwner,
                    removeEnabled = !busy,
                    onRemove = { removing = member }
                )
            }
        }
    }

    if (renaming) {
        NameDialog(
            title = stringResource(Res.string.members_rename),
            label = stringResource(Res.string.create_name),
            current = group.name,
            maxLength = GROUP_NAME_MAX_LENGTH,
            onSave = { name ->
                renaming = false
                actions.onRename(name)
            },
            onDismiss = { renaming = false }
        )
    }
    removing?.let { member ->
        ConfirmDialog(
            title = stringResource(Res.string.members_remove_title, member.displayName()),
            text = stringResource(Res.string.members_remove_body),
            confirm = stringResource(Res.string.action_remove),
            onConfirm = {
                removing = null
                actions.onRemove(member)
            },
            onDismiss = { removing = null }
        )
    }
    if (leaving) {
        // The last person out takes the only key with them, so they get a stronger warning.
        val isLastMember = members.size <= 1
        ConfirmDialog(
            title = stringResource(Res.string.members_leave_title, group.name),
            text = stringResource(
                if (isLastMember) Res.string.members_leave_body_last else Res.string.members_leave_body
            ),
            confirm = stringResource(Res.string.action_leave),
            onConfirm = {
                leaving = false
                actions.onLeave()
            },
            onDismiss = { leaving = false }
        )
    }
}

/** The group's stamp, its name, and how many people and memories it has. */
@Composable
private fun MembersHeader(group: Group) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.BadgeGap)
    ) {
        GroupStamp(group.id, group.name, Dimens.StampMembers)
        Column {
            Title(group.name, size = TextSizes.TitleSection)
            Text(groupSummary(group), fontSize = TextSizes.BodySmall, color = InkSoft)
        }
    }
}

/** The name to show for a member; "Someone" when the server sent none. */
@Composable
private fun GroupMember.displayName(): String = name.ifBlank { stringResource(Res.string.members_unknown) }

/**
 * One person in the list.
 *
 * @param showRemove true when the signed-in user owns the group, so may remove others
 * @param removeEnabled false while a request is running, which greys the button out
 */
@Composable
private fun MemberRow(member: GroupMember, showRemove: Boolean, removeEnabled: Boolean, onRemove: () -> Unit) {
    val name = member.displayName()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.MemberRowHeight)
            .padding(start = Dimens.SpaceMd, end = Dimens.SpaceXs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
    ) {
        PersonBadge(name, Dimens.BadgeMember)
        Text(
            if (member.isMe) stringResource(Res.string.members_you, name) else name,
            fontSize = TextSizes.RowTitle,
            fontWeight = FontWeight.Medium,
            color = Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (member.isOwner) {
            Box(Modifier.padding(end = Dimens.SpaceSm)) {
                Tag(stringResource(Res.string.members_tag_owner), Paper, Ink)
            }
        } else if (showRemove) {
            TextButton(onClick = onRemove, enabled = removeEnabled) {
                Text(stringResource(Res.string.action_remove), fontSize = TextSizes.BodySmall, color = Danger)
            }
        }
    }
}
