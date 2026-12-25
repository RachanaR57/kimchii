/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import kotlin.test.Test
import kotlin.test.assertEquals

class MigrationsTest {

    /**
     * Fails when the database version was raised without writing the upgrade step for it.
     * Shipping that would stop the app from opening for everyone who updates.
     */
    @Test
    fun thereIsAnUpgradeStepForEveryVersion() {
        val steps = MIGRATIONS.map { it.startVersion to it.endVersion }
        val needed = (1 until DATABASE_VERSION).map { it to it + 1 }

        assertEquals(needed, steps)
    }
}
