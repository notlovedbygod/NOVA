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

/**
 * Picks the few lines the update dialog shows from a release's Markdown notes.
 *
 * Preferred: a summary block, invisible on GitHub, one highlight per line, prefixed with a language code:
 * ```
 * <!-- nova-summary
 * en: Settings → About shows your version
 * ru: В «Настройки → О приложении» видна версия
 * -->
 * ```
 * Without one (or without the language), the bullets of the notes' first `##` section are used, reduced to plain
 * text and their first sentence.
 */
internal object AppReleaseNotes {
    const val MAX_HIGHLIGHTS = 4
    private const val MAX_LENGTH = 160
    private val summaryBlock = Regex("""<!--\s*nova-summary\s*\n(.*?)-->""", RegexOption.DOT_MATCHES_ALL)
    private val summaryLine = Regex("""^\s*([a-zA-Z]{2,3}(?:-[a-zA-Z]{2,4})?)\s*:\s*(.+)$""")
    private val link = Regex("""\[([^\]]*)]\([^)]*\)""")

    fun highlights(markdown: String, language: String): List<String> {
        val summary = summaryBlock.find(markdown)?.groupValues?.get(1).orEmpty()
            .lineSequence()
            .mapNotNull { summaryLine.find(it) }
            .map { it.groupValues[1].lowercase() to clean(it.groupValues[2]) }
            .filter { it.second.isNotEmpty() }
            .toList()
        val lang = language.lowercase()
        val forLanguage = summary.filter { it.first == lang }.ifEmpty {
            summary.filter { it.first.substringBefore('-') == lang.substringBefore('-') }
        }.ifEmpty { summary.filter { it.first == "en" } }
        if (forLanguage.isNotEmpty()) return forLanguage.map { it.second }.take(MAX_HIGHLIGHTS)
        return firstSectionBullets(markdown)
    }

    private fun firstSectionBullets(markdown: String): List<String> {
        val bullets = mutableListOf<StringBuilder>()
        var inSection = false
        for (raw in markdown.lineSequence()) {
            val line = raw.trimEnd()
            if (line.startsWith("## ")) {
                if (inSection) break
                inSection = true
                continue
            }
            if (!inSection) continue
            val trimmed = line.trimStart()
            when {
                trimmed.startsWith("* ") || trimmed.startsWith("- ") -> bullets += StringBuilder(trimmed.drop(2))
                trimmed.isNotEmpty() && raw.startsWith(" ") && bullets.isNotEmpty() -> bullets.last().append(' ').append(trimmed)
                trimmed.isEmpty() -> Unit
                else -> if (bullets.isNotEmpty()) break // a paragraph after the list ends it
            }
        }
        return bullets.map { firstSentence(clean(it.toString())) }.filter { it.isNotEmpty() }.take(MAX_HIGHLIGHTS)
    }

    private fun clean(text: String): String = link.replace(text) { it.groupValues[1] }
        .replace("**", "")
        .replace("`", "")
        .replace(Regex("""\s+"""), " ")
        .trim()

    private fun firstSentence(text: String): String {
        val end = Regex("""[.!?](\s|$)""").find(text)?.range?.first
        val sentence = if (end != null) text.substring(0, end + 1) else text
        return if (sentence.length <= MAX_LENGTH) sentence else sentence.take(MAX_LENGTH - 1).trimEnd() + "…"
    }
}
