/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.app.kimchii.model.Group
import com.app.kimchii.theme.CardWhite
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.InkSoft
import com.app.kimchii.theme.Lime
import com.app.kimchii.theme.LimeDeep
import com.app.kimchii.theme.Paper
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.action_close
import kimchii.shared.generated.resources.group_create
import kimchii.shared.generated.resources.group_join_with_code
import kimchii.shared.generated.resources.switcher_label
import kimchii.shared.generated.resources.switcher_members_of
import kimchii.shared.generated.resources.switcher_show_invite_code
import kimchii.shared.generated.resources.switcher_tag_active
import org.jetbrains.compose.resources.stringResource

/** How dark the rest of the screen goes behind the sheet. */
private const val SCRIM_ALPHA = 0.55f

/** The sheet that opens from the tab on Home: pick another group, or make or join one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupSwitcherSheet(
    groups: List<Group>,
    onPick: (Group) -> Unit,
    onMembers: (Group) -> Unit,
    onInviteCode: (Group) -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Paper,
        scrimColor = Ink.copy(alpha = SCRIM_ALPHA)
    ) {
        GroupSwitcherContent(groups, onPick, onMembers, onInviteCode, onCreate, onJoin, onDismiss)
    }
}

/** What is inside the sheet. Separate from the sheet itself so it can be shown on its own. */
@Composable
fun GroupSwitcherContent(
    groups: List<Group>,
    onPick: (Group) -> Unit,
    onMembers: (Group) -> Unit,
    onInviteCode: (Group) -> Unit,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = Dimens.ScreenPadding, end = Dimens.ScreenPadding, bottom = Dimens.SheetBottomPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.ItemGap)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel(stringResource(Res.string.switcher_label))
            CloseButton(stringResource(Res.string.action_close), onDismiss)
        }
        groups.forEach { group -> GroupRow(group, onClick = { onPick(group) }) }
        groups.find { it.isActive }?.let { active ->
            // The code stays the same until it expires or is replaced, so the owner can look it up any time.
            if (active.isOwner) {
                TextLink(
                    stringResource(Res.string.switcher_show_invite_code, active.name),
                    onClick = { onInviteCode(active) }
                )
            }
            TextLink(stringResource(Res.string.switcher_members_of, active.name), onClick = { onMembers(active) })
        }
        PrimaryButton(stringResource(Res.string.group_create), onCreate)
        SecondaryButton(stringResource(Res.string.group_join_with_code), onJoin)
    }
}

/** One group in the list: its stamp, name and counts, and a tag on the one that is open. */
@Composable
private fun GroupRow(group: Group, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.SwitcherRowHeight)
            .clip(CardShape)
            .background(CardWhite)
            .border(Dimens.BorderThick, Ink, CardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Dimens.SpaceMd, vertical = Dimens.ItemGap),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceMd)
    ) {
        GroupStamp(group.id, group.name, Dimens.StampSwitcher)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                group.name,
                fontSize = TextSizes.RowTitle,
                fontWeight = FontWeight.Medium,
                color = Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(groupSummary(group), fontSize = TextSizes.Caption, color = InkSoft)
        }
        if (group.isActive) Tag(stringResource(Res.string.switcher_tag_active), Lime, LimeDeep)
    }
}
