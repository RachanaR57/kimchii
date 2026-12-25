/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class EmailCodeTest {

    @Test
    fun keepsOnlyTheDigits() {
        assertEquals("123456", cleanEmailCode("123456"))
        assertEquals("123456", cleanEmailCode(" 123 456 "))
        assertEquals("123456", cleanEmailCode("123-456"))
        assertEquals("", cleanEmailCode("abc"))
    }

    @Test
    fun stopsAtTheLongestCodeTheServerCanSend() {
        assertEquals(EMAIL_CODE_MAX_LENGTH, cleanEmailCode("12345678901234").length)
    }
}
