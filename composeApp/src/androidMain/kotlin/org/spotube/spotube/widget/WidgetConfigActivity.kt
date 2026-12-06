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

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.composeunstyled.Text
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.spotube.millennium.composables.MillenniumButton
import org.spotube.millennium.composables.MillenniumButtonStyle
import org.spotube.millennium.composables.MillenniumSlider
import org.spotube.spotube.core.i18n.AppLocaleProvider
import org.spotube.spotube.core.ui.theming.AppTheme
import org.spotube.spotube.core.ui.theming.SpotubeTheme
import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.engine.ThemeRuntime
import org.spotube.spotube.modules.settings.SettingsRepository
import org.spotube.spotube.modules.settings.components.SelectionSettingCard
import org.spotube.spotube.modules.settings.components.SettingCardItem
import org.spotube.spotube.modules.settings.components.SwitchSettingCard
import org.spotube.spotube.modules.settings.sections.SettingsSectionLabel
import org.spotube.spotube.modules.widget.WidgetAccent
import org.spotube.spotube.modules.widget.WidgetBackground
import org.spotube.spotube.modules.widget.WidgetCorners
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.*

/**
 * The widget's settings: opened when a widget is added (before Android 12) and from the launcher's
 * "reconfigure" (Android 12+). Leaving without saving keeps the widget with its current settings.
 */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        // OK from the start: backing out must not remove a freshly added widget.
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        setContent {
            val viewModel: WidgetConfigViewModel = viewModel(
                factory = viewModelFactory { initializer { WidgetConfigViewModel(application, appWidgetId) } }
            )
            WidgetConfigTheme {
                WidgetConfigScreen(viewModel, onSave = {
                    viewModel.save()
                    finish()
                })
            }
        }
    }
}

@Composable
private fun WidgetConfigTheme(content: @Composable () -> Unit) {
    val settings by koinInject<SettingsRepository>().userSettings.collectAsStateWithLifecycle()
    val precompiled by koinInject<ThemeRuntime>().precompiled.collectAsStateWithLifecycle()
    AppLocaleProvider(settings.language) {
        SpotubeTheme(settings = settings, precompiled = precompiled, content = content)
    }
}

@Composable
private fun WidgetConfigScreen(viewModel: WidgetConfigViewModel, onSave: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val config = state.config
    Box(Modifier.fillMaxSize().appBackground().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(Res.string.widget_config_title),
                style = AppTheme.typography.headlineSmall,
                color = AppTheme.colors.onSurface,
                modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 12.dp)
            )
            AndroidView(
                factory = { FrameLayout(it) },
                update = { frame ->
                    frame.removeAllViews()
                    frame.addView(state.preview.apply(frame.context, frame))
                },
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .widthIn(max = state.previewWidthDp.dp)
                    .fillMaxWidth()
                    .height(state.previewHeightDp.dp)
                    .align(Alignment.CenterHorizontally)
            )

            SettingsSectionLabel(Res.string.widget_config_section_look, Modifier.padding(top = 16.dp))
            SelectionSettingCard(
                title = stringResource(Res.string.widget_config_background),
                selectedOption = config.background,
                options = WidgetBackground.entries,
                optionLabel = { stringResource(it.label) },
                onOptionSelected = { option -> viewModel.update { it.copy(background = option) } }
            )
            SettingCardItem(
                title = stringResource(Res.string.widget_config_opacity),
                subtitle = stringResource(Res.string.widget_config_opacity_value, config.opacity),
                trailingContent = {
                    MillenniumSlider(
                        value = config.opacity / 100f,
                        onValueChange = { value -> viewModel.update { it.copy(opacity = (value * 100).toInt()) } },
                        label = stringResource(Res.string.widget_config_opacity),
                        modifier = Modifier.widthIn(min = 140.dp, max = 180.dp)
                    )
                }
            )
            SelectionSettingCard(
                title = stringResource(Res.string.widget_config_accent),
                selectedOption = config.accent,
                options = state.accents,
                optionLabel = { stringResource(it.label) },
                onOptionSelected = { option -> viewModel.update { it.copy(accent = option) } }
            )
            SelectionSettingCard(
                title = stringResource(Res.string.widget_config_corners),
                selectedOption = config.corners,
                options = WidgetCorners.entries,
                optionLabel = { stringResource(it.label) },
                onOptionSelected = { option -> viewModel.update { it.copy(corners = option) } }
            )
            SwitchSettingCard(
                title = stringResource(Res.string.widget_config_cover_background),
                subtitle = stringResource(Res.string.widget_config_cover_background_subtitle),
                checked = config.coverAsBackground,
                onCheckedChange = { checked -> viewModel.update { it.copy(coverAsBackground = checked) } }
            )

            SettingsSectionLabel(Res.string.widget_config_section_content, Modifier.padding(top = 16.dp))
            if (!config.coverAsBackground) {
                SwitchSettingCard(
                    title = stringResource(Res.string.widget_config_show_cover),
                    checked = config.showCover,
                    onCheckedChange = { checked -> viewModel.update { it.copy(showCover = checked) } }
                )
            }
            SwitchSettingCard(
                title = stringResource(Res.string.widget_config_show_artist),
                checked = config.showArtist,
                onCheckedChange = { checked -> viewModel.update { it.copy(showArtist = checked) } }
            )
            SwitchSettingCard(
                title = stringResource(Res.string.widget_config_show_album),
                subtitle = stringResource(Res.string.widget_config_show_album_subtitle),
                checked = config.showAlbum,
                onCheckedChange = { checked -> viewModel.update { it.copy(showAlbum = checked) } }
            )
            SwitchSettingCard(
                title = stringResource(Res.string.widget_config_show_like),
                subtitle = stringResource(Res.string.widget_config_show_like_subtitle),
                checked = config.showLike,
                onCheckedChange = { checked -> viewModel.update { it.copy(showLike = checked) } }
            )
            SwitchSettingCard(
                title = stringResource(Res.string.widget_config_show_shuffle_repeat),
                subtitle = stringResource(Res.string.widget_config_show_shuffle_repeat_subtitle),
                checked = config.showShuffleRepeat,
                onCheckedChange = { checked -> viewModel.update { it.copy(showShuffleRepeat = checked) } }
            )
        }
        MillenniumButton(
            onClick = onSave,
            style = MillenniumButtonStyle.Primary,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp)
        ) {
            Text(stringResource(Res.string.widget_config_save))
        }
    }
}

private val WidgetBackground.label: StringResource
    get() = when (this) {
        WidgetBackground.Dark -> Res.string.widget_config_background_dark
        WidgetBackground.Light -> Res.string.widget_config_background_light
        WidgetBackground.System -> Res.string.widget_config_background_system
        WidgetBackground.Glass -> Res.string.widget_config_background_glass
        WidgetBackground.Cover -> Res.string.widget_config_background_cover
    }

private val WidgetAccent.label: StringResource
    get() = when (this) {
        WidgetAccent.Aurora -> Res.string.widget_config_accent_aurora
        WidgetAccent.Ember -> Res.string.widget_config_accent_ember
        WidgetAccent.Lagoon -> Res.string.widget_config_accent_lagoon
        WidgetAccent.Bloom -> Res.string.widget_config_accent_bloom
        WidgetAccent.Sky -> Res.string.widget_config_accent_sky
        WidgetAccent.Cover -> Res.string.widget_config_accent_cover
        WidgetAccent.MaterialYou -> Res.string.widget_config_accent_material
    }

private val WidgetCorners.label: StringResource
    get() = when (this) {
        WidgetCorners.None -> Res.string.widget_config_corners_none
        WidgetCorners.Medium -> Res.string.widget_config_corners_medium
        WidgetCorners.Large -> Res.string.widget_config_corners_large
        WidgetCorners.System -> Res.string.widget_config_corners_system
    }
