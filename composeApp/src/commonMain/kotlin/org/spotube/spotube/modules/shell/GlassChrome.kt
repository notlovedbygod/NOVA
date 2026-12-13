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

package org.spotube.spotube.modules.shell

import org.spotube.spotube.core.ui.theming.appBackground
import org.spotube.spotube.core.ui.theming.LocalAppGlass
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.hazeSource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.composeunstyled.Text
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.blurEffect
import dev.chrisbanes.haze.hazeEffect
import org.jetbrains.compose.resources.stringResource
import org.spotube.millennium.composables.MillenniumIconButton
import org.spotube.millennium.composables.MillenniumIconButtonStyle
import org.spotube.millennium.theme.MillenniumTheme
import org.spotube.spotube.NavigationItem
import org.spotube.spotube.bottombarTabs
import org.spotube.spotube.core.navigation.NavigationState
import org.spotube.spotube.core.navigation.Navigator
import org.spotube.spotube.core.navigation.Routes
import org.spotube.spotube.core.ui.theming.AppIcon
import org.spotube.spotube.core.ui.theming.engine.AppGlass
import org.spotube.spotube.resources.iconsax.Iconsax
import org.spotube.spotube.resources.iconsax.IconsaxMusic
import org.spotube.spotube.resources.iconsax.IconsaxNext
import org.spotube.spotube.resources.iconsax.IconsaxPause
import org.spotube.spotube.resources.iconsax.IconsaxPlay
import spotube.composeapp.generated.resources.Res
import spotube.composeapp.generated.resources.player_next_content_description
import spotube.composeapp.generated.resources.player_nothing_playing
import spotube.composeapp.generated.resources.player_pause_content_description
import spotube.composeapp.generated.resources.player_play_content_description

/** Space between the mini player capsule and the tab bar capsule, and between the tab bar and the screen's bottom. */
private val CapsuleGap = 8.dp
private val CapsuleSideMargin = 12.dp
private val TabBarHeight = 64.dp
private val MiniPlayerCapsuleHeight = FloatingPlayerContentHeight - CapsuleGap

/**
 * Paints a floating capsule of the Glass layout: what scrolls beneath is blurred when the theme's glass has a blur
 * (and a [HazeState] records the content), otherwise the glass tint is a plain fill. Provided by the phone shell.
 */
internal class GlassCapsule(private val glass: AppGlass?, private val hazeState: HazeState?) {
    fun surface(shape: Shape, fallback: Color, stroke: Color): Modifier {
        val base = Modifier
            .shadow(16.dp, shape, ambientColor = Color(0x29000000), spotColor = Color(0x29000000))
            .clip(shape)
        val fill = if (glass != null && glass.blurs && hazeState != null) {
            base.hazeEffect(state = hazeState) {
                blurEffect {
                    blurRadius = glass.blurRadius
                    colorEffects = listOf(HazeColorEffect.tint(glass.tint))
                }
            }
        } else {
            base.background(glass?.tint?.takeIf { it.alpha > 0f } ?: fallback)
        }
        return fill.border(0.8.dp, stroke, shape)
    }
}

/** The capsule painter of the current Glass shell (phone or desktop); null outside it (previews). */
internal val LocalGlassCapsule = staticCompositionLocalOf<GlassCapsule?> { null }

/** A Glass capsule over the content; [overContent] false = a panel with nothing behind it to blur (plain surface). */
@Composable
internal fun capsuleSurface(shape: Shape, overContent: Boolean = true): Modifier {
    val colors = MillenniumTheme.colors
    val light = colors.background.luminance() > 0.5f
    val stroke = if (light) Color(0x33FFFFFF) else Color(0x1FFFFFFF)
    val capsule = LocalGlassCapsule.current?.takeIf { overContent } ?: PlainCapsule
    return capsule.surface(shape, colors.surface, stroke)
}

private val PlainCapsule = GlassCapsule(null, null)

/** Glass layout mini player: a floating capsule with a round cover, the title, play/pause and next. */
@Composable
internal fun GlassFloatingPlayerContent(
    playerUiState: PlayerUiState,
    modifier: Modifier,
    albumArtModifier: Modifier,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = MillenniumTheme.colors
    val shape = RoundedCornerShape(MiniPlayerCapsuleHeight / 2)
    val empty = playerUiState.queue.isEmpty()
    Box(
        modifier
            .fillMaxWidth()
            .height(FloatingPlayerContentHeight)
            .padding(start = CapsuleSideMargin, end = CapsuleSideMargin, bottom = CapsuleGap)
    ) {
        Box(Modifier.fillMaxSize().then(capsuleSurface(shape))) {
            Row(
                Modifier.fillMaxSize().padding(start = 6.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(MiniPlayerCapsuleHeight - 12.dp).then(albumArtModifier).clip(CircleShape)
                        .background(colors.inset),
                    contentAlignment = Alignment.Center
                ) {
                    val cover = playerUiState.coverModel
                    if (cover != null) AsyncImage(
                        model = cover, contentDescription = playerUiState.title,
                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                    ) else AppIcon(Iconsax.IconsaxMusic, contentDescription = null, tint = colors.muted,
                        modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        text = if (empty) stringResource(Res.string.player_nothing_playing) else playerUiState.title,
                        style = TextStyle(color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    if (!empty) Text(
                        text = playerUiState.artists,
                        style = TextStyle(color = colors.muted, fontSize = 13.sp),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                MillenniumIconButton(onClick = onPlayPause, enabled = !empty, style = MillenniumIconButtonStyle.Quiet) {
                    AppIcon(
                        if (playerUiState.isPlaying) Iconsax.IconsaxPause else Iconsax.IconsaxPlay,
                        contentDescription = stringResource(
                            if (playerUiState.isPlaying) Res.string.player_pause_content_description
                            else Res.string.player_play_content_description),
                        tint = colors.text
                    )
                }
                MillenniumIconButton(onClick = onNext, enabled = !empty, style = MillenniumIconButtonStyle.Quiet) {
                    AppIcon(Iconsax.IconsaxNext, contentDescription = stringResource(Res.string.player_next_content_description),
                        tint = colors.text)
                }
            }
            // Playback progress as a hairline along the capsule's bottom edge (clipped to its rounded shape).
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth(playerUiState.progress.coerceIn(0f, 1f)).height(2.dp)
                .background(colors.accent))
        }
    }
}

/** Glass layout tab bar: a floating capsule; the current tab sits on an accent-tinted pill. */
@Composable
internal fun GlassTabBar(
    navigator: Navigator,
    navigationState: NavigationState,
    modifier: Modifier,
    libraryBadge: @Composable () -> Unit,
) {
    val colors = MillenniumTheme.colors
    val shape = RoundedCornerShape(TabBarHeight / 2)
    Box(
        modifier
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(start = CapsuleSideMargin, end = CapsuleSideMargin, bottom = CapsuleGap)
    ) {
        Row(Modifier.fillMaxWidth().height(TabBarHeight).then(capsuleSurface(shape)).padding(5.dp)) {
            bottombarTabs.filterIsInstance<NavigationItem.Tab<*>>().forEach { tab ->
                val selected = navigationState.topLevelRoute == tab.route
                val title = stringResource(tab.title)
                val tint = if (selected) colors.accent else colors.muted
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape((TabBarHeight - 10.dp) / 2))
                        .background(if (selected) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() }, indication = null,
                            role = Role.Tab, onClickLabel = title
                        ) { navigator.navigate(tab.route) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box {
                        AppIcon(imageVector = tab.icon, contentDescription = null, tint = tint, modifier = Modifier.size(23.dp))
                        if (tab.route == Routes.Library) Box(Modifier.align(Alignment.TopEnd)) { libraryBadge() }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        title,
                        style = TextStyle(
                            color = tint, fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Glass layout on wide screens (desktop): the sidebar is a floating rounded panel and the player a floating capsule
 * over the content, which scrolls (and, with a blurring glass, blurs) beneath it. The Haze state exists only when the
 * theme's glass blurs, so the solid variant records nothing.
 */
@Composable
internal fun GlassDesktopChrome(
    sidebar: @Composable (Modifier) -> Unit,
    player: @Composable (Modifier) -> Unit,
    content: @Composable () -> Unit,
) {
    val glass = LocalAppGlass.current
    val hazeState = if (glass?.blurs == true) rememberHazeState() else null
    val capsule = remember(glass, hazeState) { GlassCapsule(glass, hazeState) }
    val fallbackInset = LocalAppShellBottomInset.current
    val density = LocalDensity.current
    // Measured, so lists end exactly above the capsule whatever the theme's density makes its height.
    var playerHeight by remember { mutableStateOf<Dp?>(null) }
    CompositionLocalProvider(LocalGlassCapsule provides capsule) {
        Row(Modifier.fillMaxSize().appBackground()) {
            sidebar(
                Modifier
                    .padding(start = DesktopMargin, top = DesktopMargin, bottom = DesktopMargin)
                    .fillMaxHeight()
                    .then(capsuleSurface(RoundedCornerShape(22.dp), overContent = false))
            )
            Box(Modifier.weight(1f).fillMaxHeight()) {
                Box(Modifier.fillMaxSize().then(if (hazeState != null) Modifier.hazeSource(hazeState) else Modifier)) {
                    CompositionLocalProvider(LocalAppShellBottomInset provides (playerHeight ?: fallbackInset)) {
                        content()
                    }
                }
                player(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .onSizeChanged { playerHeight = with(density) { it.height.toDp() } }
                )
            }
        }
    }
}

private val DesktopMargin = 12.dp
