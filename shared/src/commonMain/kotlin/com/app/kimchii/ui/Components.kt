/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.app.kimchii.model.UiText
import com.app.kimchii.theme.CardWhite
import com.app.kimchii.theme.Danger
import com.app.kimchii.theme.Dimens
import com.app.kimchii.theme.Ink
import com.app.kimchii.theme.InkSoft
import com.app.kimchii.theme.Lime
import com.app.kimchii.theme.LimeDeep
import com.app.kimchii.theme.LocalTitleFont
import com.app.kimchii.theme.Rose
import com.app.kimchii.theme.RoseInk
import com.app.kimchii.theme.RosePale
import com.app.kimchii.theme.RoseText
import com.app.kimchii.theme.TextSizes
import kimchii.shared.generated.resources.Res
import kimchii.shared.generated.resources.action_back
import kimchii.shared.generated.resources.brand_initial
import kimchii.shared.generated.resources.entry_tag_food
import kimchii.shared.generated.resources.entry_tag_travel
import kimchii.shared.generated.resources.members_unknown
import org.jetbrains.compose.resources.stringResource

// The building blocks every screen is made of: titles, buttons, icons, badges and tags.

/** The slightly rounded rectangle of cards, buttons and fields. */
val CardShape = RoundedCornerShape(Dimens.CornerCard)

private val TagShape = RoundedCornerShape(Dimens.CornerTag)

/** A title's lines sit this much further apart than its letters are tall. */
private const val TITLE_LINE_HEIGHT = 1.15f

// ---- text ----

/** Turns a message from below the screens into words, looking it up in the strings file if needed. */
@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Plain -> value
    is UiText.Resource -> stringResource(id)
}

/** A screen or card title, in the title font. */
@Composable
fun Title(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = TextSizes.TitleScreen,
    weight: FontWeight = FontWeight.ExtraBold,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text,
        modifier = modifier.semantics { heading() },
        fontFamily = LocalTitleFont.current,
        fontSize = size,
        lineHeight = size * TITLE_LINE_HEIGHT,
        fontWeight = weight,
        color = Ink,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

/** The small spaced-out capitals above a part of a screen. */
@Composable
fun SectionLabel(text: String, color: Color = RoseText) {
    Text(
        text,
        fontSize = TextSizes.Label,
        letterSpacing = TextSizes.TrackingLabel,
        color = color,
        fontWeight = FontWeight.Bold
    )
}

/** A problem, in red. Draws nothing when there is none. */
@Composable
fun ErrorText(error: String?) {
    if (error != null) Text(error, fontSize = TextSizes.BodySmall, color = Danger)
}

/** A quiet line of explanation under a field or above a button. */
@Composable
fun Hint(text: String, color: Color = InkSoft) {
    Text(text, fontSize = TextSizes.Caption, lineHeight = TextSizes.LineCaption, color = color)
}

/** Underlined text that acts as a button, for the less important actions. */
@Composable
fun TextLink(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        modifier = Modifier
            .heightIn(min = Dimens.TouchTarget)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text,
            fontSize = TextSizes.Body,
            fontWeight = FontWeight.Medium,
            color = Ink,
            textDecoration = TextDecoration.Underline
        )
    }
}

// ---- buttons ----

/** The filled button for the main action of a screen. Shows a spinner in place of its text while [busy]. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    busy: Boolean = false
) {
    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        shape = CardShape,
        modifier = modifier.fillMaxWidth().heightIn(min = Dimens.ButtonHeight)
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(Dimens.ProgressSize),
                color = Ink,
                strokeWidth = Dimens.ProgressStroke
            )
        } else {
            Text(text, fontWeight = FontWeight.Medium)
        }
    }
}

/** The outlined button for the other actions. [color] is the colour of its text. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = Ink
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = CardShape,
        border = BorderStroke(Dimens.BorderThick, Ink),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = CardWhite, contentColor = color),
        modifier = modifier.fillMaxWidth().heightIn(min = Dimens.ButtonHeight)
    ) { Text(text, fontWeight = FontWeight.Medium) }
}

/** The bold arrow at the top left of every screen you can go back from. */
@Composable
fun BackButton(onClick: () -> Unit) {
    val description = stringResource(Res.string.action_back)
    Box(
        modifier = Modifier
            .size(Dimens.TouchTarget)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.CenterStart
    ) {
        LineIcon(Dimens.IconBack, STROKE_BOLD, backArrow, Modifier.offset(x = -Dimens.IconBackNudge))
    }
}

/** A cross. [description] is what a screen reader says it does: "Close", "Cancel". */
@Composable
fun CloseButton(description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(Dimens.TouchTarget)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) { LineIcon(Dimens.IconClose, STROKE_REGULAR, cross) }
}

@Composable
fun ChevronDown() = LineIcon(Dimens.IconChevronDown, STROKE_BOLD, chevronDown)

@Composable
fun ChevronRight() = LineIcon(Dimens.IconChevronRight, STROKE_REGULAR, chevronRight)

// ---- icons ----

/** One stroke of an icon: the points it passes through. */
private typealias IconLine = List<Pair<Float, Float>>

/** Icons are drawn on a grid this many units wide and tall, like the ones in the design. */
private const val ICON_GRID = 24f

// Stroke widths, in grid units.
private const val STROKE_BOLD = 3.2f
private const val STROKE_REGULAR = 2.8f

private val backArrow: List<IconLine> = listOf(
    listOf(20f to 12f, 4f to 12f),
    listOf(11f to 5f, 4f to 12f, 11f to 19f)
)
private val cross: List<IconLine> = listOf(
    listOf(5f to 5f, 19f to 19f),
    listOf(19f to 5f, 5f to 19f)
)
private val chevronDown: List<IconLine> = listOf(listOf(5f to 9f, 12f to 16f, 19f to 9f))
private val chevronRight: List<IconLine> = listOf(listOf(9f to 5f, 16f to 12f, 9f to 19f))

/** Draws [lines] in ink, scaled from the icon grid to [size]. */
@Composable
private fun LineIcon(size: Dp, strokeWidth: Float, lines: List<IconLine>, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val unit = this.size.minDimension / ICON_GRID
        val stroke = Stroke(strokeWidth * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
        for (points in lines) {
            val path = Path().apply {
                points.forEachIndexed { index, (x, y) ->
                    if (index == 0) moveTo(x * unit, y * unit) else lineTo(x * unit, y * unit)
                }
            }
            drawPath(path, Ink, style = stroke)
        }
    }
}

// ---- groups and people ----

/** The background and text colours a stamp or badge can have. */
private val badgeColors = listOf(Lime to LimeDeep, RosePale to RoseInk, CardWhite to Ink)

/** How far, in degrees, a group's stamp is turned. */
private val stampTilts = listOf(-5f, 4f, -3f)

// The size of the letters in a stamp or badge, as a share of its width.
private const val STAMP_TEXT_SHARE = 0.34f
private const val BADGE_TEXT_SHARE = 0.42f
private const val BADGE_LINE_SHARE = 0.5f

// The usual way to turn text into a number (the same sum String.hashCode does).
private const val HASH_MULTIPLIER = 31
private const val HASH_MASK = 0xFFFFFF

/** Background and text colour for a group or person. The same key always gets the same pair. */
fun badgeColorsFor(key: String): Pair<Color, Color> = badgeColors[key.stableIndex(badgeColors.size)]

/** Like hashCode, but written out so both platforms are guaranteed to agree. */
private fun String.stableIndex(size: Int): Int =
    fold(0) { sum, char -> (sum * HASH_MULTIPLIER + char.code) and HASH_MASK } % size

/** "Friday Beats" -> "FB", "Family" -> "FA". */
internal fun initials(name: String): String {
    val words = name.split(' ', '-')
        .map { word -> word.filter { it.isLetterOrDigit() } }
        .filter { it.isNotEmpty() }
    return when (words.size) {
        0 -> "?"
        1 -> words[0].take(2)
        else -> "${words[0].first()}${words[1].first()}"
    }.uppercase()
}

/** The app's mark: a K in a rose circle. */
@Composable
fun BrandLogo() {
    Box(
        modifier = Modifier
            .size(Dimens.LogoSize)
            .background(Rose, CircleShape)
            .border(Dimens.BorderThick, Ink, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            stringResource(Res.string.brand_initial),
            fontSize = TextSizes.LogoLetter,
            fontWeight = FontWeight.Bold,
            color = RoseInk
        )
    }
}

/** The slightly crooked square with a group's initials. */
@Composable
fun GroupStamp(groupId: String, name: String, size: Dp) {
    val (background, foreground) = badgeColorsFor(groupId)
    Box(
        modifier = Modifier
            .size(size)
            .rotate(stampTilts[groupId.stableIndex(stampTilts.size)])
            .background(background, CardShape)
            .border(Dimens.BorderThick, Ink, CardShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initials(name),
            fontSize = (size.value * STAMP_TEXT_SHARE).sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = TextSizes.TrackingStat,
            color = foreground
        )
    }
}

/** The name to show for whoever added a memory: "Someone" once that person's account is gone. */
@Composable
internal fun authorName(createdBy: String): String =
    createdBy.ifBlank { stringResource(Res.string.members_unknown) }

/** The round badge with a person's first letter. */
@Composable
fun PersonBadge(name: String, size: Dp, modifier: Modifier = Modifier) {
    val (background, foreground) = badgeColorsFor(name.lowercase())
    val border = if (size < Dimens.BadgeLargeFrom) Dimens.BorderMedium else Dimens.BorderThick
    Box(
        modifier = modifier
            .size(size)
            .background(background, CircleShape)
            .border(border, Ink, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.trim().take(1).uppercase(),
            fontSize = (size.value * BADGE_TEXT_SHARE).sp,
            lineHeight = (size.value * BADGE_LINE_SHARE).sp,
            fontWeight = FontWeight.Bold,
            color = foreground
        )
    }
}

/** A small framed word: FOOD, ACTIVE, OWNER. */
@Composable
fun Tag(text: String, background: Color, foreground: Color) {
    Text(
        text,
        fontSize = TextSizes.Tiny,
        lineHeight = TextSizes.LineTiny,
        fontWeight = FontWeight.Bold,
        letterSpacing = TextSizes.TrackingLabel,
        color = foreground,
        modifier = Modifier
            .background(background, TagShape)
            .border(Dimens.BorderMedium, Ink, TagShape)
            .padding(horizontal = Dimens.TagPaddingHorizontal, vertical = Dimens.TagPaddingVertical)
    )
}

/** The tag that says what kind of memory it is, in that kind's colour. */
@Composable
fun TypeTag(isFood: Boolean) {
    if (isFood) {
        Tag(stringResource(Res.string.entry_tag_food), RosePale, RoseInk)
    } else {
        Tag(stringResource(Res.string.entry_tag_travel), Lime, LimeDeep)
    }
}
