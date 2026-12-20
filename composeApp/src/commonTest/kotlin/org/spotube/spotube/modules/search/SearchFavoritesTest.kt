/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.spotube.spotube.modules.search

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SearchFavoritesTest {
    @Test
    fun failedFavoriteLookupDoesNotDiscardSearchResults() = runTest {
        val errors = mutableListOf<Exception>()
        checkSearchFavorites(listOf("track"), { error("offline") }) { errors.add(it) }
        assertEquals("offline", errors.single().message)
    }

    @Test
    fun cancellationIsNotReportedAsALookupFailure() = runTest {
        assertFailsWith<CancellationException> {
            checkSearchFavorites(listOf("track"), { throw CancellationException("new query") }) {
                error("Unexpected error callback")
            }
        }
    }

    @Test
    fun skipsEmptyPagesAndChecksOnlyDistinctIds() = runTest {
        val requests = mutableListOf<List<String>>()
        for (ids in listOf(emptyList(), listOf("a", "a", "b"))) {
            checkSearchFavorites(ids, { requests.add(it) }) { throw it }
        }
        assertEquals(listOf(listOf("a", "b")), requests)
    }
}
