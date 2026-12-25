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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.app.kimchii.data.SyncStatus
import com.app.kimchii.model.Entry
import com.app.kimchii.model.EntryType
import com.app.kimchii.model.Group
import com.app.kimchii.presentation.EntryListViewModel
import com.app.kimchii.theme.CardWhite
import com.app.kimchii.theme.Danger
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.Hairline
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.InkSoft
import com.app.kimchii.theme.Paper
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.action_retry
import kimchii.shared.generated.resources.entry_added_by
import kimchii.shared.generated.resources.entry_added_by_you
import kimchii.shared.generated.resources.entry_city_and_notes
import kimchii.shared.generated.resources.home_default_group
import kimchii.shared.generated.resources.home_empty
import kimchii.shared.generated.resources.home_log
import kimchii.shared.generated.resources.home_no_results
import kimchii.shared.generated.resources.home_search_hint
import kimchii.shared.generated.resources.home_switch_group
import kimchii.shared.generated.resources.home_sync_failed
import kimchii.shared.generated.resources.home_title
import org.jetbrains.compose.resources.stringResource

private val TabShape = RoundedCornerShape(topStart = Dimens.CornerTab, topEnd = Dimens.CornerTab)
private val LogButtonShape = RoundedCornerShape(Dimens.CornerLogButton)

/** The technical reason for a failed sync takes at most this many lines. */
private const val SYNC_REASON_MAX_LINES = 2

/**
 * Home: the open group's memories, with a search box above them and the "+ Log" button on top.
 *
 * @param group the group that is open, or null before the first one has loaded
 * @param profileIcon drawn at the top right; passed in so Home needn't know about accounts
 */
@Composable
fun EntryListScreen(
    viewModel: EntryListViewModel,
    group: Group?,
    profileIcon: @Composable () -> Unit,
    onGroupClick: () -> Unit,
    onLogClick: () -> Unit,
    onEntryClick: (String) -> Unit
) {
    val entries by viewModel.entries.collectAsState()
    val syncStatus by viewModel.syncStatus.collectAsState()
    val query by viewModel.query.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(Paper)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(start = Dimens.ScreenPadding, end = Dimens.ScreenPadding, top = Dimens.SpaceMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.ListGap)
        ) {
            HomeHeader(group, onGroupClick, profileIcon)
            Title(stringResource(Res.string.home_title))

            // Only shown when the last sync failed; it goes away once a sync succeeds.
            (syncStatus as? SyncStatus.Failed)?.let { failed ->
                SyncErrorBanner(reason = failed.reason.asString(), onRetry = { viewModel.retrySync() })
            }

            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.onQueryChange(it) },
                placeholder = { Text(stringResource(Res.string.home_search_hint), color = InkSoft) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = CardShape
            )

            if (entries.isEmpty()) {
                Text(
                    stringResource(if (query.isBlank()) Res.string.home_empty else Res.string.home_no_results),
                    fontSize = TextSizes.Body,
                    color = InkSoft
                )
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(Dimens.ListGap),
                contentPadding = PaddingValues(bottom = Dimens.ListBottomRoom)
            ) {
                items(entries, key = { it.id }) { entry ->
                    EntryCard(
                        entry = entry,
                        // A blank author is someone whose account is gone, never the user.
                        isMine = entry.createdBy.isNotBlank() && entry.createdBy == group?.myName,
                        onClick = { onEntryClick(entry.id) }
                    )
                }
            }
        }

        Button(
            onClick = onLogClick,
            shape = LogButtonShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(Dimens.ScreenPadding)
                .heightIn(min = Dimens.ButtonHeight)
        ) {
            Text(stringResource(Res.string.home_log))
        }
    }
}

/** The open group as a folder tab standing on a line across the screen. Tapping it switches groups. */
@Composable
private fun HomeHeader(group: Group?, onGroupClick: () -> Unit, profileIcon: @Composable () -> Unit) {
    val tabColor = group?.let { badgeColorsFor(it.id).first } ?: CardWhite

    Box(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            modifier = Modifier.align(Alignment.BottomCenter),
            thickness = Dimens.BorderThick,
            color = Ink
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .height(Dimens.TouchTarget)
                    .clip(TabShape)
                    .background(tabColor)
                    .border(Dimens.BorderThick, Ink, TabShape)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(Res.string.home_switch_group),
                        onClick = onGroupClick
                    )
                    .padding(start = Dimens.CardPadding, end = Dimens.SpaceMd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
            ) {
                Text(
                    group?.name ?: stringResource(Res.string.home_default_group),
                    fontSize = TextSizes.Body,
                    fontWeight = FontWeight.Bold,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                ChevronDown()
            }
            Box(Modifier.padding(start = Dimens.SpaceLg, bottom = Dimens.SpaceSm)) { profileIcon() }
        }
    }
}

/**
 * Says the last sync failed, and offers to try again.
 *
 * @param reason the short explanation from the server or network, to help work out what went wrong
 */
@Composable
private fun SyncErrorBanner(reason: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(Dimens.BorderThick, Danger, CardShape)
            .background(CardWhite, CardShape)
            .padding(start = Dimens.SpaceMd, top = Dimens.SpaceSm, end = Dimens.SpaceSm, bottom = Dimens.SpaceSm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(Res.string.home_sync_failed), fontSize = TextSizes.BodySmall, color = Danger)
            Text(
                reason,
                fontSize = TextSizes.Label,
                color = InkSoft,
                maxLines = SYNC_REASON_MAX_LINES,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(Dimens.ItemGap))
        OutlinedButton(onClick = onRetry, shape = CardShape) {
            Text(stringResource(Res.string.action_retry), color = Ink)
        }
    }
}

/** One memory in the list. [isMine] turns "Added by Asha" into "Added by you". */
@Composable
private fun EntryCard(entry: Entry, isMine: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(CardWhite)
            .border(Dimens.BorderThick, Ink, CardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = Dimens.CardPadding, vertical = Dimens.SpaceMd),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.BadgeRating),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TypeTag(isFood = entry.type == EntryType.FOOD)
            entry.rating?.let { rating -> RatingBadge(rating) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.TitleSubtitleGap)) {
            Title(entry.headline, size = TextSizes.TitleCard, weight = FontWeight.SemiBold, maxLines = 2)
            Text(
                entry.notes?.let { notes -> stringResource(Res.string.entry_city_and_notes, entry.city, notes) }
                    ?: entry.city,
                fontSize = TextSizes.BodySmall,
                color = InkSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        HorizontalDivider(color = Hairline)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.BylineGap)
        ) {
            val author = authorName(entry.createdBy)
            PersonBadge(author, Dimens.BadgeByline)
            Text(
                if (isMine) {
                    stringResource(Res.string.entry_added_by_you)
                } else {
                    stringResource(Res.string.entry_added_by, author)
                },
                fontSize = TextSizes.Caption,
                color = InkSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** The rating as a number in a small circle. */
@Composable
private fun RatingBadge(rating: Int) {
    Box(
        modifier = Modifier.size(Dimens.BadgeRating).border(Dimens.BorderMedium, Ink, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            rating.toString(),
            fontSize = TextSizes.Label,
            lineHeight = TextSizes.LineTiny,
            fontWeight = FontWeight.Medium,
            color = Ink
        )
    }
}
