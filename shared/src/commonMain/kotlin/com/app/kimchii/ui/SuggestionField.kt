/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.InkSoft
import com.app.kimchii.theme.TextSizes

/** One row in a suggestion menu: the text to fill in, and an optional small note beside it. */
internal data class Suggestion(val text: String, val hint: String? = null)

/**
 * A text field with a dropdown of suggestions under it. Typing filters the list (the caller
 * passes the already-filtered [suggestions]); tapping a row fills the field with it.
 *
 * @param error what is wrong with the text, shown under the field once the menu is closed
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SuggestionField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    suggestions: List<Suggestion>,
    error: String? = null
) {
    var expanded by remember { mutableStateOf(false) }
    // No point opening a menu whose only row is exactly what is already in the field.
    val onlyRowIsTheValue = suggestions.size == 1 && suggestions[0].text.equals(value.trim(), ignoreCase = true)
    val showMenu = expanded && suggestions.isNotEmpty() && !onlyRowIsTheValue
    // Only flag a problem once the menu is closed; while it is open the list is the prompt.
    val shownError = error.takeIf { !showMenu }

    ExposedDropdownMenuBox(
        expanded = showMenu,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { typed ->
                onValueChange(typed)
                expanded = true
            },
            label = { Text(label) },
            singleLine = true,
            isError = shownError != null,
            supportingText = shownError?.let { message -> { Text(message) } },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            shape = CardShape,
            modifier = Modifier
                // PrimaryEditable = the field stays typable and keeps the keyboard while the menu is open
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(
            expanded = showMenu,
            onDismissRequest = { expanded = false }
        ) {
            suggestions.forEach { suggestion ->
                DropdownMenuItem(
                    text = { Text(suggestion.text, color = Ink) },
                    trailingIcon = suggestion.hint?.let { hint ->
                        { Text(hint, fontSize = TextSizes.Label, color = InkSoft) }
                    },
                    onClick = {
                        onValueChange(suggestion.text)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}
