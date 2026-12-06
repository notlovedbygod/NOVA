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

import android.app.Application
import android.appwidget.AppWidgetManager
import android.os.Build
import android.widget.RemoteViews
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import org.spotube.spotube.modules.widget.WidgetAccent
import org.spotube.spotube.modules.widget.WidgetConfig

data class WidgetConfigUiState(
    val config: WidgetConfig,
    /** The widget drawn with [config] at its current size and with what is playing now. */
    val preview: RemoteViews,
    val previewWidthDp: Float,
    val previewHeightDp: Float,
    val accents: List<WidgetAccent>,
)

/** Edits one widget's [WidgetConfig]; nothing is stored until [save]. */
class WidgetConfigViewModel(application: Application, private val appWidgetId: Int) : AndroidViewModel(application) {
    private val store = WidgetConfigStore(application)
    private val manager = AppWidgetManager.getInstance(application)
    private val kind = NowPlayingWidgets.kindOf(manager, appWidgetId)
    private val size = NowPlayingWidgets.sizeOf(application, manager, appWidgetId, kind)
    private val accents = WidgetAccent.entries.filter {
        it != WidgetAccent.MaterialYou || Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    }

    private val config = MutableStateFlow(store.get(appWidgetId, kind.defaults))

    val uiState: StateFlow<WidgetConfigUiState> = config
        .map(::uiStateOf)
        .stateIn(viewModelScope, SharingStarted.Eagerly, uiStateOf(config.value))

    private fun uiStateOf(config: WidgetConfig) = WidgetConfigUiState(
        config = config,
        preview = NowPlayingWidgets.preview(getApplication(), kind, config, size.first, size.second),
        previewWidthDp = size.first,
        previewHeightDp = size.second,
        accents = accents,
    )

    fun update(transform: (WidgetConfig) -> WidgetConfig) {
        config.update { transform(it).normalized() }
    }

    /** Stores the settings and redraws the widget. */
    fun save() {
        store.put(appWidgetId, config.value)
        NowPlayingWidgets.render(getApplication(), appWidgetId)
    }
}
