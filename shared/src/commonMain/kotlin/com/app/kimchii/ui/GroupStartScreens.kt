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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.app.kimchii.theme.CardWhite
import com.app.kimchii.theme.Danger
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.InkSoft
import com.app.kimchii.theme.Lime
import com.app.kimchii.theme.LimeDeep
import com.app.kimchii.theme.Paper
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.action_try_again
import kimchii.shared.generated.resources.group_join_with_code
import kimchii.shared.generated.resources.profile_title
import kimchii.shared.generated.resources.start_body
import kimchii.shared.generated.resources.start_create_subtitle
import kimchii.shared.generated.resources.start_create_title
import kimchii.shared.generated.resources.start_failed_title
import kimchii.shared.generated.resources.start_join_subtitle
import kimchii.shared.generated.resources.start_just_me
import kimchii.shared.generated.resources.start_just_me_hint
import kimchii.shared.generated.resources.start_opening
import kimchii.shared.generated.resources.start_title
import kimchii.shared.generated.resources.status_one_moment
import org.jetbrains.compose.resources.stringResource

// What is shown after signing in, before there is a group to open.

/**
 * Shown while the app asks the cloud which groups the user has.
 *
 * @param problem null while waiting; what went wrong once asking has failed
 */
@Composable
fun LoadingGroupsScreen(problem: String?, onRetry: () -> Unit, onProfile: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .padding(Dimens.ScreenPaddingWide),
        verticalArrangement = Arrangement.spacedBy(Dimens.ListGap, Alignment.CenterVertically)
    ) {
        if (problem == null) {
            Text(stringResource(Res.string.start_opening), fontSize = TextSizes.Body, color = InkSoft)
        } else {
            Title(stringResource(Res.string.start_failed_title), size = TextSizes.TitleSection)
            Text(problem, fontSize = TextSizes.Body, color = Danger)
            PrimaryButton(stringResource(Res.string.action_try_again), onRetry)
            // The way out when it keeps failing: the profile sheet has the log-out button.
            SecondaryButton(stringResource(Res.string.profile_title), onProfile)
        }
    }
}

/** The first screen for someone with no group: start one, join one, or carry on alone. */
@Composable
fun NoGroupsScreen(
    busy: Boolean,
    error: String?,
    onCreate: () -> Unit,
    onJoin: () -> Unit,
    onJustMe: () -> Unit,
    profileIcon: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPaddingWide),
        verticalArrangement = Arrangement.spacedBy(Dimens.ListGap)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BrandLogo()
            profileIcon()
        }
        Spacer(Modifier.height(Dimens.SpaceXs))
        Title(stringResource(Res.string.start_title), size = TextSizes.TitleWelcome)
        Text(
            stringResource(Res.string.start_body),
            fontSize = TextSizes.Body,
            lineHeight = TextSizes.LineBody,
            color = InkSoft
        )
        Spacer(Modifier.height(Dimens.SpaceXs))
        ChoiceCard(
            title = stringResource(Res.string.start_create_title),
            subtitle = stringResource(Res.string.start_create_subtitle),
            background = Lime,
            subtitleColor = LimeDeep,
            enabled = !busy,
            onClick = onCreate
        )
        ChoiceCard(
            title = stringResource(Res.string.group_join_with_code),
            subtitle = stringResource(Res.string.start_join_subtitle),
            background = CardWhite,
            subtitleColor = InkSoft,
            enabled = !busy,
            onClick = onJoin
        )
        ErrorText(error)
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            TextLink(
                stringResource(if (busy) Res.string.status_one_moment else Res.string.start_just_me),
                onClick = onJustMe,
                enabled = !busy
            )
            Hint(stringResource(Res.string.start_just_me_hint))
        }
    }
}

/** A large card that is one of the choices: a title, a line under it, and an arrow. */
@Composable
private fun ChoiceCard(
    title: String,
    subtitle: String,
    background: Color,
    subtitleColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.ChoiceCardHeight)
            .clip(CardShape)
            .background(background)
            .border(Dimens.BorderThick, Ink, CardShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(Dimens.CardPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Dimens.SpaceXs)) {
            Text(title, fontSize = TextSizes.ChoiceTitle, fontWeight = FontWeight.Bold, color = Ink)
            Text(subtitle, fontSize = TextSizes.BodySmall, color = subtitleColor)
        }
        ChevronRight()
    }
}
