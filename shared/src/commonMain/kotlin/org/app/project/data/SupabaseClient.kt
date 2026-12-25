/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package org.app.project.data

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

/** Where the app's Supabase project lives. */
private const val SUPABASE_URL = "https://gbvsfkrjenpdwbxcpjub.supabase.co"

/**
 * The project's publishable key. It only says which project to talk to and is meant to be shipped
 * inside apps; it is not a secret. What a signed-in user may read or change is decided on the
 * server by the row-level security rules, never by this key.
 */
private const val SUPABASE_PUBLISHABLE_KEY = "sb_publishable_0AdzdJRntMj1Um6uW6yMNw_CIfQhXMz"

/** The one connection to Supabase that the whole app shares. */
val supabase: SupabaseClient = createSupabaseClient(
    supabaseUrl = SUPABASE_URL,
    supabaseKey = SUPABASE_PUBLISHABLE_KEY
) {
    install(Auth)
    install(Postgrest)
}
