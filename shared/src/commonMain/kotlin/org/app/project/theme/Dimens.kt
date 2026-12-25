/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.theme

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Every size and distance the screens use, in one place.
 *
 * Compose Multiplatform has no `dimens.xml` (that is an Android-only file the iOS app could not
 * read), so sizes shared by both platforms live in this object instead. A name says what a size
 * is for, not how big it is, so changing a value here changes it everywhere it is used.
 */
object Dimens {

    // ---- Borders ----

    /** The ink outline around cards, buttons and stamps. */
    val BorderThick = 2.dp

    /** A lighter outline for small things: tags, small badges. */
    val BorderMedium = 1.5.dp

    /** The quietest outline: boxes that should not shout. */
    val BorderThin = 1.dp

    // ---- Corners ----

    val CornerCard = 4.dp
    val CornerTag = 3.dp
    val CornerChip = 2.dp
    val CornerTab = 6.dp
    val CornerLogButton = 12.dp

    // ---- Spacing: the general scale ----

    val SpaceXxs = 2.dp
    val SpaceXs = 4.dp
    val SpaceSm = 8.dp
    val SpaceMd = 12.dp
    val SpaceLg = 16.dp
    val SpaceXl = 20.dp
    val SpaceXxl = 24.dp
    val SpaceHuge = 32.dp
    val SpaceHero = 40.dp

    // ---- Spacing: named by what it separates ----

    /** Around the content of a normal screen. */
    val ScreenPadding = SpaceLg

    /** Around the content of the roomier screens: signing in, first start. */
    val ScreenPaddingWide = SpaceXxl

    /** Under the last thing in a bottom sheet. */
    val SheetBottomPadding = SpaceXxl

    /** Inside a card, between its border and its content. */
    val CardPadding = 14.dp

    /** Between cards in a list, and between the blocks of a screen. */
    val ListGap = 14.dp

    /** Between a stamp or badge and the text beside it. */
    val BadgeGap = 14.dp

    /** Between neighbours of the same kind: two buttons, two fields, two rows. */
    val ItemGap = 10.dp

    /** Between larger parts of a form. */
    val FormBlockGap = 18.dp

    /** Above the button that finishes the form. */
    val FormSubmitGap = 22.dp

    /** Between a field and the small button that belongs to it. */
    val FieldButtonGap = 6.dp

    /** Between a card's title and the line under it. */
    val TitleSubtitleGap = 3.dp

    /** Between the small badge and the "Added by" text. */
    val BylineGap = 7.dp

    /** Between the NOTES label and the notes. */
    val NotesLabelGap = 5.dp

    /** Between the numbers in the row of facts on a memory. */
    val StatGap = 28.dp

    /** Empty room under a list so its last card can scroll clear of the "+ Log" button. */
    val ListBottomRoom = 96.dp

    // ---- Things you tap ----

    /** The smallest comfortable area for a finger. */
    val TouchTarget = 44.dp
    val ButtonHeight = 48.dp
    val FieldHeight = 56.dp
    val ProgressSize = 18.dp
    val ProgressStroke = 2.dp

    // ---- Icons ----

    val IconBack = 30.dp

    /** The arrow is drawn a little inside its box; this pulls it back in line with the text below. */
    val IconBackNudge = 3.dp
    val IconClose = 24.dp
    val IconChevronDown = 16.dp
    val IconChevronRight = 20.dp
    val IconCalendar = 20.dp
    val IconCalendarStroke = 1.6.dp
    val IconCalendarCorner = 2.5.dp

    // ---- Tags and chips ----

    val TagPaddingHorizontal = 7.dp
    val TagPaddingVertical = 3.dp

    /** Between the border of the Food / Travel switch and the two choices inside it. */
    val TogglePadding = 3.dp
    val ChipPaddingHorizontal = 18.dp
    val ChipPaddingVertical = 7.dp

    // ---- Badges (round, a person) and stamps (square, a group) ----

    val LogoSize = 52.dp

    /** Badges smaller than this get the lighter border. */
    val BadgeLargeFrom = 40.dp
    val BadgeProfileIcon = 38.dp
    val BadgeProfileSheet = 56.dp
    val BadgeMember = 34.dp
    val BadgeByline = 20.dp
    val BadgeRating = 26.dp
    val StampSwitcher = 38.dp
    val StampHeader = 46.dp
    val StampMembers = 52.dp
    val StarSize = 40.dp
    val StarGap = 6.dp

    // ---- Rows and boxes with a fixed height ----

    val SwitcherRowHeight = 64.dp
    val MemberRowHeight = 60.dp
    val ChoiceCardHeight = 84.dp
    val CodeBoxHeight = 60.dp

    /** Extra room under the row of code boxes on the invite card. */
    val InviteCardBottomPadding = 18.dp
}

/** Every text size the screens use. Named by where the text appears. */
object TextSizes {

    // ---- Running text, smallest to largest ----

    /** Tags and the labels above a number. */
    val Tiny = 10.sp

    /** Section labels and other small print. */
    val Label = 11.sp
    val Caption = 12.sp
    val BodySmall = 13.sp
    val Body = 14.sp

    /** A name in a row. */
    val RowTitle = 15.sp
    val Field = 16.sp
    val ChoiceTitle = 17.sp

    // ---- Titles, smallest to largest ----

    val TitleCard = 18.sp
    val TitleDialog = 20.sp
    val TitleSheet = 22.sp
    val TitleSection = 24.sp
    val TitleDetail = 26.sp
    val TitleScreen = 28.sp
    val TitleWelcome = 30.sp
    val TitleBrand = 34.sp

    // ---- One-offs ----

    val LogoLetter = 24.sp
    val CodeBox = 26.sp
    val CodeInput = 30.sp

    // ---- Line heights ----

    val LineTiny = 13.sp
    val LineCaption = 17.sp
    val LineBodySmall = 19.sp
    val LineBody = 21.sp

    // ---- Letter spacing ----

    val TrackingNone = 0.sp
    val TrackingStat = 0.5.sp
    val TrackingLabel = 1.sp

    /** Spreads the invite code out so each character reads on its own. */
    val TrackingCode = 12.sp
}
