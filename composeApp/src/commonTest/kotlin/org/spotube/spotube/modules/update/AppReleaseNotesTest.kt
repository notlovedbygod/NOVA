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

package org.spotube.spotube.modules.update

import kotlin.test.Test
import kotlin.test.assertEquals

class AppReleaseNotesTest {
    private val withSummary = """
        # NOVA 1.0.3
        <!-- nova-summary
        en: Clearer update dialog
        ru: Понятное окно обновления
        ru: Логотип в окне
        -->

        ## New
        * Something long.
    """.trimIndent()

    @Test
    fun picksTheAppLanguage() {
        assertEquals(listOf("Понятное окно обновления", "Логотип в окне"), AppReleaseNotes.highlights(withSummary, "ru"))
        assertEquals(listOf("Понятное окно обновления", "Логотип в окне"), AppReleaseNotes.highlights(withSummary, "ru-RU"))
    }

    @Test
    fun fallsBackToEnglishSummary() {
        assertEquals(listOf("Clearer update dialog"), AppReleaseNotes.highlights(withSummary, "de"))
    }

    @Test
    fun withoutSummaryUsesFirstSectionBullets() {
        val notes = """
            # NOVA 1.0.2

            ## New in 1.0.2
            * **Settings → About** shows the installed version. It asks GitHub
              right away, and more.
            * Releases carry only the [APK](https://x) and `the installer`.

            If you have 1.0.1, NOVA offers this update.

            ## NOVA 1.0.1
            * Old bullet.
        """.trimIndent()
        assertEquals(
            listOf("Settings → About shows the installed version.", "Releases carry only the APK and the installer."),
            AppReleaseNotes.highlights(notes, "ru"))
    }

    @Test
    fun emptyNotesGiveNoHighlights() {
        assertEquals(emptyList(), AppReleaseNotes.highlights("", "en"))
        assertEquals(emptyList(), AppReleaseNotes.highlights("Just a paragraph.", "en"))
    }
}
