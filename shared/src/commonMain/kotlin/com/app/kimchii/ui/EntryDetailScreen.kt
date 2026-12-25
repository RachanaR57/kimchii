/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.app.kimchii.model.Entry
import com.app.kimchii.model.EntryType
import com.app.kimchii.model.nowMillis
import com.app.kimchii.presentation.EntryListViewModel
import com.app.kimchii.theme.CardWhite
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.InkSoft
import com.app.kimchii.theme.Lime
import com.app.kimchii.theme.Paper
import com.app.kimchii.theme.RosePale
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.action_cancel
import kimchii.shared.generated.resources.action_delete
import kimchii.shared.generated.resources.action_edit
import kimchii.shared.generated.resources.action_save
import kimchii.shared.generated.resources.entry_editing
import kimchii.shared.generated.resources.entry_label_notes
import kimchii.shared.generated.resources.entry_label_rating
import kimchii.shared.generated.resources.entry_missing
import kimchii.shared.generated.resources.entry_notes
import kimchii.shared.generated.resources.entry_place_and_date
import kimchii.shared.generated.resources.entry_stat_added_by
import kimchii.shared.generated.resources.entry_stat_dishes
import kimchii.shared.generated.resources.entry_stat_rating
import kimchii.shared.generated.resources.rating_out_of
import kimchii.shared.generated.resources.status_loading
import org.jetbrains.compose.resources.stringResource

/** One memory in full. The same screen turns into a small editor for its rating and notes. */
@Composable
fun EntryDetailScreen(
    entryId: String,
    viewModel: EntryListViewModel,
    onBack: () -> Unit
) {
    var entry by remember { mutableStateOf<Entry?>(null) }
    var loadFinished by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }

    LaunchedEffect(entryId) {
        viewModel.entry(entryId).collect { loaded ->
            entry = loaded
            loadFinished = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .padding(Dimens.ScreenPadding)
    ) {
        BackButton(onBack)

        val current = entry
        when {
            current == null -> {
                Spacer(Modifier.height(Dimens.SpaceXxl))
                Text(
                    stringResource(if (loadFinished) Res.string.entry_missing else Res.string.status_loading),
                    color = InkSoft
                )
            }
            editing -> EntryEditor(
                entry = current,
                onSave = { updated ->
                    viewModel.updateEntry(updated)
                    entry = updated
                    editing = false
                },
                onCancel = { editing = false }
            )
            else -> EntryView(
                entry = current,
                onEdit = { editing = true },
                onDelete = {
                    viewModel.deleteEntry(current.id)
                    onBack()
                }
            )
        }
    }
}

/** The colour that belongs to a kind of memory: rose for food, lime for travel. */
internal fun EntryType.color() = if (this == EntryType.FOOD) RosePale else Lime

/** Reading a memory: what, where, when, how good, and the notes. */
@Composable
private fun EntryView(entry: Entry, onEdit: () -> Unit, onDelete: () -> Unit) {
    Spacer(Modifier.height(Dimens.SpaceLg))
    TypeTag(isFood = entry.type == EntryType.FOOD)
    Spacer(Modifier.height(Dimens.SpaceMd))
    Title(entry.headline, size = TextSizes.TitleDetail)
    Spacer(Modifier.height(Dimens.SpaceXs))
    Text(
        stringResource(Res.string.entry_place_and_date, entry.city, entry.country, displayDate(entry.date)),
        fontSize = TextSizes.BodySmall,
        color = InkSoft
    )

    Spacer(Modifier.height(Dimens.SpaceLg))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(Dimens.BorderThin, Ink, CardShape)
            .padding(Dimens.CardPadding),
        horizontalArrangement = Arrangement.spacedBy(Dimens.StatGap)
    ) {
        entry.rating?.let { rating ->
            DetailStat(
                stringResource(Res.string.entry_stat_rating),
                stringResource(Res.string.rating_out_of, rating, MAX_RATING)
            )
        }
        entry.dishes?.let { dishes -> DetailStat(stringResource(Res.string.entry_stat_dishes), dishes) }
        DetailStat(stringResource(Res.string.entry_stat_added_by), authorName(entry.createdBy))
    }

    entry.notes?.let { notes ->
        Spacer(Modifier.height(Dimens.SpaceLg))
        NotesCard(notes)
    }

    Spacer(Modifier.height(Dimens.SpaceXxl))
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        OutlinedButton(onClick = onEdit, shape = CardShape) {
            Text(stringResource(Res.string.action_edit), color = Ink)
        }
        Button(onClick = onDelete, shape = CardShape) { Text(stringResource(Res.string.action_delete)) }
    }
}

@Composable
private fun NotesCard(notes: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(Dimens.BorderThick, Ink, CardShape)
            .background(CardWhite, CardShape)
            .padding(Dimens.CardPadding)
    ) {
        SectionLabel(stringResource(Res.string.entry_label_notes))
        Spacer(Modifier.height(Dimens.NotesLabelGap))
        Text(notes, fontSize = TextSizes.Body, color = Ink)
    }
}

/** A small label with a value under it. */
@Composable
private fun DetailStat(label: String, value: String) {
    Column {
        Text(label, fontSize = TextSizes.Tiny, color = InkSoft, letterSpacing = TextSizes.TrackingStat)
        Spacer(Modifier.height(Dimens.SpaceXxs))
        Text(value, fontSize = TextSizes.Body, color = Ink, fontWeight = FontWeight.Medium)
    }
}

/**
 * Changing a memory's rating and notes. Nothing is saved until Save is pressed;
 * [onSave] then gets a copy of [entry] with the changes and a new "last changed" time.
 */
@Composable
private fun EntryEditor(entry: Entry, onSave: (Entry) -> Unit, onCancel: () -> Unit) {
    var notes by remember(entry.id) { mutableStateOf(entry.notes.orEmpty()) }
    // Ratings saved by older versions may be out of range; bring them into 1..MAX_RATING.
    var rating by remember(entry.id) { mutableStateOf(entry.rating?.coerceIn(1, MAX_RATING)) }

    Spacer(Modifier.height(Dimens.SpaceLg))
    Title(stringResource(Res.string.entry_editing, entry.city), size = TextSizes.TitleDialog)
    Spacer(Modifier.height(Dimens.SpaceLg))
    SectionLabel(stringResource(Res.string.entry_label_rating))
    Spacer(Modifier.height(Dimens.ItemGap))
    StarRating(rating = rating, onRatingChange = { rating = it }, fillColor = entry.type.color())
    Spacer(Modifier.height(Dimens.FormBlockGap))
    OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text(stringResource(Res.string.entry_notes)) },
        shape = CardShape,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(Dimens.SpaceLg))
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.ItemGap)) {
        Button(
            onClick = {
                onSave(entry.copy(rating = rating, notes = notes.trim().ifBlank { null }, updatedAt = nowMillis()))
            },
            shape = CardShape
        ) { Text(stringResource(Res.string.action_save)) }
        OutlinedButton(onClick = onCancel, shape = CardShape) {
            Text(stringResource(Res.string.action_cancel), color = Ink)
        }
    }
}
