package org.app.project.ui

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
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.app.project.theme.Ink
import org.app.project.theme.Lime
import org.app.project.theme.LimeDeep
import org.app.project.theme.LocalTitleFont
import org.app.project.theme.RoseInk
import org.app.project.theme.RosePale
import org.app.project.theme.RoseText

val CardShape = RoundedCornerShape(4.dp)

// ---- text ----

/** A screen or card title, in the title font. */
@Composable
fun Title(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 28.sp,
    weight: FontWeight = FontWeight.ExtraBold,
    maxLines: Int = Int.MAX_VALUE
) {
    Text(
        text,
        modifier = modifier.semantics { heading() },
        fontFamily = LocalTitleFont.current,
        fontSize = size,
        lineHeight = size * 1.15f,
        fontWeight = weight,
        color = Ink,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

/** The small spaced-out capitals above a part of a screen. */
@Composable
fun SectionLabel(text: String, color: Color = RoseText) {
    Text(text, fontSize = 11.sp, letterSpacing = 1.sp, color = color, fontWeight = FontWeight.Bold)
}

// ---- buttons ----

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
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) {
        if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = Ink, strokeWidth = 2.dp)
        else Text(text, fontWeight = FontWeight.Medium)
    }
}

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
        border = BorderStroke(2.dp, Ink),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = color),
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp)
    ) { Text(text, fontWeight = FontWeight.Medium) }
}

/** The bold arrow at the top left of every screen you can go back from. */
@Composable
fun BackButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = "Back" },
        contentAlignment = Alignment.CenterStart
    ) {
        // The arrow's own drawing starts 4/24 in; pull it back so it lines up with the text below.
        LineIcon(30.dp, 3.2f, Modifier.offset(x = (-3).dp), listOf(20f to 12f, 4f to 12f), listOf(11f to 5f, 4f to 12f, 11f to 19f))
    }
}

@Composable
fun CloseButton(description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) { LineIcon(24.dp, 2.8f, Modifier, listOf(5f to 5f, 19f to 19f), listOf(19f to 5f, 5f to 19f)) }
}

@Composable
fun ChevronDown() = LineIcon(16.dp, 3.2f, Modifier, listOf(5f to 9f, 12f to 16f, 19f to 9f))

@Composable
fun ChevronRight() = LineIcon(20.dp, 2.8f, Modifier, listOf(9f to 5f, 16f to 12f, 9f to 19f))

/** Draws lines given as points on a 24 x 24 grid, like the icons in the design. */
@Composable
private fun LineIcon(size: Dp, strokeWidth: Float, modifier: Modifier, vararg lines: List<Pair<Float, Float>>) {
    Canvas(modifier.size(size)) {
        val unit = this.size.minDimension / 24f
        for (points in lines) {
            val path = Path().apply {
                points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * unit, y * unit) else lineTo(x * unit, y * unit) }
            }
            drawPath(path, Ink, style = Stroke(strokeWidth * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

// ---- groups and people ----

private val badgeColors = listOf(Lime to LimeDeep, RosePale to RoseInk, Color.White to Ink)
private val stampTilts = listOf(-5f, 4f, -3f)

/** Background and text colour for a group or person. The same key always gets the same pair. */
fun badgeColorsFor(key: String): Pair<Color, Color> = badgeColors[key.stableIndex(badgeColors.size)]

/** Like hashCode, but written out so both platforms are guaranteed to agree. */
private fun String.stableIndex(size: Int): Int = fold(0) { sum, char -> (sum * 31 + char.code) and 0xFFFFFF } % size

/** "Friday Beats" -> "FB", "Family" -> "FA". */
internal fun initials(name: String): String {
    val words = name.split(' ', '-').map { word -> word.filter { it.isLetterOrDigit() } }.filter { it.isNotEmpty() }
    return when (words.size) {
        0 -> "?"
        1 -> words[0].take(2)
        else -> "${words[0].first()}${words[1].first()}"
    }.uppercase()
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
            .border(2.dp, Ink, CardShape),
        contentAlignment = Alignment.Center
    ) {
        Text(initials(name), fontSize = (size.value * 0.34f).sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, color = foreground)
    }
}

/** The round badge with a person's first letter. */
@Composable
fun PersonBadge(name: String, size: Dp, modifier: Modifier = Modifier) {
    val (background, foreground) = badgeColorsFor(name.lowercase())
    Box(
        modifier = modifier
            .size(size)
            .background(background, CircleShape)
            .border(if (size < 40.dp) 1.5.dp else 2.dp, Ink, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.trim().take(1).uppercase(),
            fontSize = (size.value * 0.42f).sp, lineHeight = (size.value * 0.5f).sp,
            fontWeight = FontWeight.Bold, color = foreground
        )
    }
}

/** A small framed word: FOOD, ACTIVE, OWNER. */
@Composable
fun Tag(text: String, background: Color, foreground: Color) {
    Text(
        text,
        fontSize = 10.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, color = foreground,
        modifier = Modifier
            .background(background, RoundedCornerShape(3.dp))
            .border(1.5.dp, Ink, RoundedCornerShape(3.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    )
}

@Composable
fun TypeTag(isFood: Boolean) =
    if (isFood) Tag("FOOD", RosePale, RoseInk) else Tag("TRAVEL", Lime, LimeDeep)

