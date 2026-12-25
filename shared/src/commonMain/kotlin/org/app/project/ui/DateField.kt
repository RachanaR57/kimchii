/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.action_cancel
import kimchii.shared.generated.resources.action_ok
import kimchii.shared.generated.resources.form_date
import kimchii.shared.generated.resources.form_pick_date
import org.app.project.theme.Dimens
import org.app.project.theme.Ink
import org.app.project.theme.InkSoft
import org.app.project.theme.TextSizes
import org.jetbrains.compose.resources.stringResource

// Where the parts of the calendar icon sit, as shares of its height or width.
private const val CALENDAR_PAGE_TOP = 0.16f
private const val CALENDAR_HEADER_LINE = 0.42f
private const val CALENDAR_RING_BOTTOM = 0.28f
private val calendarRings = listOf(0.3f, 0.7f)

/**
 * Looks like the other fields, but tapping it opens the calendar instead of the keyboard.
 *
 * @param date the chosen day as YYYY-MM-DD, or blank when none is chosen yet
 */
@Composable
internal fun DateField(date: String, onClick: () -> Unit) {
    val label = stringResource(Res.string.form_date)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = Dimens.FieldHeight)
            .clip(CardShape)
            .border(Dimens.BorderThin, MaterialTheme.colorScheme.outline, CardShape)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(Res.string.form_pick_date),
                onClick = onClick
            )
            .padding(horizontal = Dimens.SpaceLg),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (date.isBlank()) {
            Text(label, fontSize = TextSizes.Field, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Column {
                Text(label, fontSize = TextSizes.Caption, color = InkSoft)
                Text(displayDate(date), fontSize = TextSizes.Field, color = Ink)
            }
        }
        CalendarIcon(color = Ink)
    }
}

/** A page with a header line and two binder rings. */
@Composable
private fun CalendarIcon(color: Color) {
    Canvas(modifier = Modifier.size(Dimens.IconCalendar)) {
        val stroke = Dimens.IconCalendarStroke.toPx()
        val pageTop = size.height * CALENDAR_PAGE_TOP
        drawRoundRect(
            color = color,
            topLeft = Offset(stroke / 2, pageTop),
            size = Size(size.width - stroke, size.height - pageTop - stroke / 2),
            cornerRadius = CornerRadius(Dimens.IconCalendarCorner.toPx()),
            style = Stroke(stroke)
        )
        val headerY = size.height * CALENDAR_HEADER_LINE
        drawLine(color, Offset(stroke / 2, headerY), Offset(size.width - stroke / 2, headerY), stroke)
        for (ring in calendarRings) {
            drawLine(
                color,
                Offset(size.width * ring, stroke / 2),
                Offset(size.width * ring, size.height * CALENDAR_RING_BOTTOM),
                stroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * The calendar for choosing a memory's date.
 *
 * @param initialDate the day to open on, as YYYY-MM-DD; anything else opens on today
 * @param onDateSelected gets the chosen day as YYYY-MM-DD
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryDatePickerDialog(
    initialDate: String,
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = isoDateToEpochMillis(initialDate))
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = { state.selectedDateMillis?.let { millis -> onDateSelected(epochMillisToIsoDate(millis)) } },
                enabled = state.selectedDateMillis != null
            ) { Text(stringResource(Res.string.action_ok)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        }
    ) {
        DatePicker(state = state)
    }
}
