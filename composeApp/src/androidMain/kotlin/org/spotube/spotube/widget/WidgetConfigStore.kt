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

package org.spotube.spotube.widget

import android.content.Context
import kotlinx.serialization.json.Json
import org.spotube.spotube.modules.widget.WidgetConfig

/**
 * Each home-screen widget's settings, keyed by its app-widget id. A missing or unreadable entry (an older
 * format, a value this version doesn't know) falls back to the widget type's defaults.
 */
class WidgetConfigStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun get(appWidgetId: Int, defaults: WidgetConfig): WidgetConfig =
        prefs.getString(key(appWidgetId), null)
            ?.let { runCatching { json.decodeFromString<WidgetConfig>(it) }.getOrNull() }
            ?.normalized()
            ?: defaults

    fun put(appWidgetId: Int, config: WidgetConfig) {
        prefs.edit().putString(key(appWidgetId), json.encodeToString(config.normalized())).apply()
    }

    fun delete(appWidgetIds: IntArray) {
        prefs.edit().apply { appWidgetIds.forEach { remove(key(it)) } }.apply()
    }

    private fun key(appWidgetId: Int) = "config_$appWidgetId"

    private companion object {
        const val PREFS = "nova_widgets"
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
    }
}
