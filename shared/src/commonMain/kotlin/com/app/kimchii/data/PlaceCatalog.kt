/*
 * Copyright (c) 2026 Rachana R. All rights reserved.
 *
 * This file is part of Kimchii.
 */

package com.app.kimchii.data

import kimchii.shared.generated.resources.Res
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** A country in the bundled list: its two-letter code and its English name. */
data class Country(val code: String, val name: String)

private const val COUNTRIES_FILE = "files/countries.txt"
private const val CITIES_FILE = "files/cities.txt"
private const val FIELD_SEPARATOR = '\t'

/** In the cities file, a line starting with this begins a country's block: `#IN`. */
private const val COUNTRY_MARKER = "#"

/**
 * A city from the bundled list.
 * [searchKeys] are all the lowercase spellings it can be found by, e.g. "zürich", "zurich", "zuerich".
 */
data class CityOption(val name: String, val searchKeys: List<String>)

/**
 * The countries and cities shipped inside the app (see tools/generate_places.py).
 * Everything is read from two text files, so it works with no network.
 *
 * @param readFile how to read a bundled file; passed in so tests can supply their own text
 * @param parseDispatcher the threads the text is parsed on, off the one that draws the screen
 */
class PlaceCatalog(
    private val readFile: suspend (path: String) -> String = { path -> Res.readBytes(path).decodeToString() },
    private val parseDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    // The files are read once, the first time they are needed, and kept in memory.
    private val mutex = Mutex()
    private var countries: List<Country>? = null
    private var citiesText: String? = null

    /** Every country, in the order of the file (alphabetical). */
    suspend fun countries(): List<Country> = mutex.withLock {
        countries ?: withContext(parseDispatcher) {
            parseCountries(readFile(COUNTRIES_FILE))
        }.also { parsed -> countries = parsed }
    }

    /** Cities of one country, biggest first. Empty if the list has none for it. */
    suspend fun cities(countryCode: String): List<CityOption> {
        val text = mutex.withLock {
            citiesText ?: readFile(CITIES_FILE).also { read -> citiesText = read }
        }
        return withContext(parseDispatcher) { parseCitiesOf(text, countryCode) }
    }
}

/** Each line is `CODE<tab>Name`. */
internal fun parseCountries(text: String): List<Country> =
    text.lineSequence()
        .mapNotNull { line ->
            val parts = line.split(FIELD_SEPARATOR)
            if (parts.size == 2 && parts[0].isNotBlank()) Country(parts[0], parts[1].trim()) else null
        }
        .toList()

/**
 * The cities file is one long list: a `#CODE` line starts a country and the lines after it are
 * that country's cities (`Name`, optionally followed by tab-separated other spellings).
 * Only the block for [countryCode] is turned into objects, so picking a country stays cheap.
 */
internal fun parseCitiesOf(text: String, countryCode: String): List<CityOption> {
    val header = "$COUNTRY_MARKER$countryCode\n"
    val start = when {
        text.startsWith(header) -> header.length
        else -> text.indexOf("\n$header").takeIf { it >= 0 }?.plus(header.length + 1) ?: return emptyList()
    }
    val end = text.indexOf("\n$COUNTRY_MARKER", start).takeIf { it >= 0 } ?: text.length

    return text.substring(start, end)
        .lineSequence()
        .filter { it.isNotBlank() }
        .map { line ->
            val spellings = line.split(FIELD_SEPARATOR)
            CityOption(name = spellings.first(), searchKeys = spellings.map { it.lowercase() })
        }
        .toList()
}
