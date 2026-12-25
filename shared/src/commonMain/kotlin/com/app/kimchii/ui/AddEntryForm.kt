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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.app.kimchii.data.CityChoices
import com.app.kimchii.data.Country
import com.app.kimchii.data.NO_GROUP
import com.app.kimchii.data.suggestCities
import com.app.kimchii.data.suggestCountries
import com.app.kimchii.model.Entry
import com.app.kimchii.model.EntryStatus
import com.app.kimchii.model.EntryType
import com.app.kimchii.model.Group
import com.app.kimchii.model.nowMillis
import com.app.kimchii.theme.CardWhite
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.Lime
import com.app.kimchii.theme.Paper
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.action_cancel
import kimchii.shared.generated.resources.form_city
import kimchii.shared.generated.resources.form_city_been_here
import kimchii.shared.generated.resources.form_country
import kimchii.shared.generated.resources.form_country_no_match
import kimchii.shared.generated.resources.form_country_pick
import kimchii.shared.generated.resources.form_label_essentials
import kimchii.shared.generated.resources.form_label_rating
import kimchii.shared.generated.resources.form_label_saving_to
import kimchii.shared.generated.resources.form_notes_optional
import kimchii.shared.generated.resources.form_save
import kimchii.shared.generated.resources.form_title
import kimchii.shared.generated.resources.form_type_food
import kimchii.shared.generated.resources.form_type_travel
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

private val ChipShape = RoundedCornerShape(Dimens.CornerChip)

/**
 * The form for a new memory. Country, city and date are required; the rest is optional.
 *
 * @param groups the user's groups; a picker appears when there is more than one
 * @param nickname the author's name if no group is known yet
 * @param countries every country that can be picked
 * @param cityChoicesFor what to suggest in the city field once a country is chosen
 */
@Composable
fun AddEntryForm(
    groups: List<Group>,
    nickname: String,
    userId: String?,
    countries: Flow<List<Country>>,
    cityChoicesFor: (Country) -> Flow<CityChoices>,
    onSave: (Entry) -> Unit,
    onCancel: () -> Unit
) {
    var type by remember { mutableStateOf(EntryType.FOOD) }
    // Starts on the group that is open; null until another one is picked.
    var pickedGroupId by remember { mutableStateOf<String?>(null) }
    val group = groups.find { it.id == pickedGroupId } ?: groups.find { it.isActive }
    var city by remember { mutableStateOf("") }
    var countryText by remember { mutableStateOf("") }
    // Kept as YYYY-MM-DD.
    var date by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf<Int?>(null) }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val allCountries by countries.collectAsState(initial = emptyList())
    // Country is a strict pick: the text only counts once it is exactly a country from the list.
    val selectedCountry = remember(countryText, allCountries) {
        allCountries.firstOrNull { it.name.equals(countryText.trim(), ignoreCase = true) }
    }
    // City suggestions are reloaded whenever a different country is chosen.
    val cityChoices by produceState(initialValue = CityChoices.Empty, selectedCountry) {
        value = CityChoices.Empty
        selectedCountry?.let { country -> cityChoicesFor(country).collect { value = it } }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding)
    ) {
        FormHeader(onCancel)

        Spacer(Modifier.height(Dimens.SpaceLg))
        TypeToggle(type, onChange = { type = it })

        // Only worth asking when there is a choice.
        if (groups.size > 1) {
            Spacer(Modifier.height(Dimens.SpaceXl))
            SectionLabel(stringResource(Res.string.form_label_saving_to))
            Spacer(Modifier.height(Dimens.SpaceSm))
            GroupPicker(groups, selected = group, onPick = { pickedGroupId = it.id })
        }

        Spacer(Modifier.height(Dimens.SpaceXl))
        SectionLabel(stringResource(Res.string.form_label_essentials))
        Spacer(Modifier.height(Dimens.ItemGap))
        // Country comes first so the city suggestions can be narrowed to it.
        CountryField(countryText, onValueChange = { countryText = it }, allCountries, selectedCountry)
        Spacer(Modifier.height(Dimens.ItemGap))
        CityField(city, onValueChange = { city = it }, cityChoices)
        Spacer(Modifier.height(Dimens.ItemGap))
        DateField(date = date, onClick = { showDatePicker = true })

        Spacer(Modifier.height(Dimens.SpaceXl))
        SectionLabel(stringResource(Res.string.form_label_rating))
        Spacer(Modifier.height(Dimens.ItemGap))
        StarRating(rating = rating, onRatingChange = { rating = it }, fillColor = type.color())

        Spacer(Modifier.height(Dimens.SpaceXl))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(stringResource(Res.string.form_notes_optional)) },
            singleLine = true,
            shape = CardShape,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(Dimens.FormSubmitGap))
        Button(
            onClick = {
                val now = nowMillis()
                onSave(
                    Entry(
                        id = Uuid.random().toString(),
                        groupId = group?.id ?: NO_GROUP,
                        type = type,
                        city = city.trim(),
                        date = date.trim(),
                        // the list's own spelling, even if it was typed in lowercase
                        country = selectedCountry?.name ?: countryText.trim(),
                        status = EntryStatus.BEEN,
                        rating = rating,
                        notes = notes.trim().ifBlank { null },
                        createdBy = group?.myName ?: nickname,
                        createdByUser = userId,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            },
            enabled = city.isNotBlank() && selectedCountry != null && isValidIsoDate(date),
            shape = CardShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(Res.string.form_save), fontWeight = FontWeight.Medium)
        }
    }

    if (showDatePicker) {
        EntryDatePickerDialog(
            initialDate = date,
            onDateSelected = { date = it; showDatePicker = false },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
private fun FormHeader(onCancel: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Title(stringResource(Res.string.form_title), size = TextSizes.TitleSection)
        CloseButton(stringResource(Res.string.action_cancel), onCancel)
    }
}

/** The Food / Travel switch. The chosen side is filled with that kind's colour. */
@Composable
private fun TypeToggle(type: EntryType, onChange: (EntryType) -> Unit) {
    Row(
        modifier = Modifier
            .border(Dimens.BorderThick, Ink, CardShape)
            .padding(Dimens.TogglePadding)
    ) {
        TypeChip(stringResource(Res.string.form_type_food), EntryType.FOOD, selected = type, onChange)
        TypeChip(stringResource(Res.string.form_type_travel), EntryType.TRAVEL, selected = type, onChange)
    }
}

@Composable
private fun TypeChip(label: String, type: EntryType, selected: EntryType, onPick: (EntryType) -> Unit) {
    Text(
        label,
        fontSize = TextSizes.BodySmall,
        fontWeight = FontWeight.Medium,
        color = Ink,
        modifier = Modifier
            .clickable { onPick(type) }
            .background(if (type == selected) type.color() else Color.Transparent, ChipShape)
            .padding(horizontal = Dimens.ChipPaddingHorizontal, vertical = Dimens.ChipPaddingVertical)
    )
}

/** Which group the memory goes to: one chip per group, the chosen one filled. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupPicker(groups: List<Group>, selected: Group?, onPick: (Group) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpaceSm),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpaceSm)
    ) {
        groups.forEach { group ->
            val isSelected = group.id == selected?.id
            Row(
                modifier = Modifier
                    .heightIn(min = Dimens.TouchTarget)
                    .clip(CardShape)
                    .background(if (isSelected) Lime else CardWhite)
                    .border(Dimens.BorderThick, Ink, CardShape)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onPick(group) }
                    .padding(horizontal = Dimens.CardPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    group.name,
                    fontSize = TextSizes.BodySmall,
                    fontWeight = FontWeight.Medium,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * The country field. It suggests as you type and complains until the text is a country on the list.
 *
 * @param selected the country the text matches exactly, or null while it matches none
 */
@Composable
private fun CountryField(
    text: String,
    onValueChange: (String) -> Unit,
    countries: List<Country>,
    selected: Country?
) {
    val suggestions = remember(text, countries) {
        suggestCountries(text, countries).map { Suggestion(it.name) }
    }
    val error = when {
        text.isBlank() || selected != null -> null
        suggestions.isEmpty() -> stringResource(Res.string.form_country_no_match)
        else -> stringResource(Res.string.form_country_pick)
    }
    SuggestionField(
        value = text,
        onValueChange = onValueChange,
        label = stringResource(Res.string.form_country),
        suggestions = suggestions,
        error = error
    )
}

/** The city field. Any text is allowed; places logged before are offered first, marked "been here". */
@Composable
private fun CityField(text: String, onValueChange: (String) -> Unit, choices: CityChoices) {
    val beenHere = stringResource(Res.string.form_city_been_here)
    val suggestions = remember(text, choices, beenHere) {
        suggestCities(text, choices).map { city ->
            Suggestion(city.name, hint = if (city.fromHistory) beenHere else null)
        }
    }
    SuggestionField(
        value = text,
        onValueChange = onValueChange,
        label = stringResource(Res.string.form_city),
        suggestions = suggestions
    )
}
