/*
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

package org.spotube.spotube.modules.settings

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SupportedLanguagesSerializerTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun keepsShippedLanguages() {
        val stored = json.encodeToString(UserSettings(language = SupportedLanguages.RU))
        assertEquals(SupportedLanguages.RU, json.decodeFromString<UserSettings>(stored).language)
    }

    @Test
    fun removedLanguageFallsBackToSystemWithoutLosingSettings() {
        val stored = json.encodeToString(UserSettings(updateOnWifiOnly = false))
            .replace("\"appLanguage\":\"SYSTEM\"", "\"appLanguage\":\"DE\"")
        assertTrue("\"appLanguage\":\"DE\"" in stored)
        val settings = json.decodeFromString<UserSettings>(stored)
        assertEquals(SupportedLanguages.SYSTEM, settings.language)
        assertEquals(false, settings.updateOnWifiOnly)
    }

    @Test
    fun legacyOptOutDoesNotDisableAutomaticUpdates() {
        val settings = json.decodeFromString<UserSettings>(
            """{"autoCheckForUpdates":false,"autoDownloadUpdates":false}"""
        )
        assertTrue(settings.autoCheckForUpdates)
        assertTrue(settings.autoDownloadUpdates)
    }
}
