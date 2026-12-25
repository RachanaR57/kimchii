/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.Paper
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.action_close
import kimchii.shared.generated.resources.credits_fonts
import kimchii.shared.generated.resources.credits_open_geonames
import kimchii.shared.generated.resources.credits_places
import kimchii.shared.generated.resources.legal_credits
import kimchii.shared.generated.resources.legal_privacy_policy
import org.jetbrains.compose.resources.stringResource

/**
 * Where the privacy policy is published: GitHub Pages, from the docs/ folder of this repository.
 * The same address goes into both store listings.
 */
internal const val PRIVACY_POLICY_URL = "https://rachanar57.github.io/kimchii/privacy.html"

/** Home of the place names behind the country and city suggestions. */
internal const val GEONAMES_URL = "https://www.geonames.org/"

/** Gives back a function that opens a web address in the phone's browser. */
@Composable
private fun browserOpener(): (String) -> Unit {
    val browser = LocalUriHandler.current
    return { url ->
        try {
            browser.openUri(url)
        } catch (_: IllegalArgumentException) {
            // No app on this phone can open a web page. There is nothing useful to do about that.
        }
    }
}

/** An underlined "Privacy policy" link that opens the policy in the phone's browser. */
@Composable
internal fun PrivacyPolicyLink() {
    val open = browserOpener()
    TextLink(stringResource(Res.string.legal_privacy_policy), onClick = { open(PRIVACY_POLICY_URL) })
}

/**
 * An underlined "Credits" link. It opens a small dialog naming the work of others that the app
 * is built on. The licence of the GeoNames place data (CC BY 4.0) asks for exactly this: a
 * credit that users of the app can find.
 */
@Composable
internal fun CreditsLink() {
    var showing by remember { mutableStateOf(false) }

    TextLink(stringResource(Res.string.legal_credits), onClick = { showing = true })
    if (showing) CreditsDialog(onDismiss = { showing = false })
}

@Composable
private fun CreditsDialog(onDismiss: () -> Unit) {
    val open = browserOpener()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Title(stringResource(Res.string.legal_credits), size = TextSizes.TitleDialog) },
        text = {
            Column {
                Text(stringResource(Res.string.credits_places), color = Ink)
                Spacer(Modifier.height(Dimens.SpaceMd))
                Text(stringResource(Res.string.credits_fonts), color = Ink)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_close)) }
        },
        dismissButton = {
            TextButton(onClick = { open(GEONAMES_URL) }) { Text(stringResource(Res.string.credits_open_geonames)) }
        },
        containerColor = Paper,
        shape = CardShape
    )
}
