/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class GroupTextTest {
    @Test
    fun initialsComeFromTheFirstTwoWords() {
        assertEquals("FB", initials("Friday Beats"))
        assertEquals("FA", initials("Family"))
        assertEquals("UT", initials("  us   two "))
        assertEquals("RS", initials("rachana's space"))
        assertEquals("?", initials(" "))
    }

    @Test
    fun inviteCodesAreCleanedAsTheyAreTyped() {
        assertEquals("7Q4XKP", cleanInviteCode("7q4-xkp"))
        assertEquals("7Q4XKP", cleanInviteCode(" 7Q4 XKP please"))
    }
}
