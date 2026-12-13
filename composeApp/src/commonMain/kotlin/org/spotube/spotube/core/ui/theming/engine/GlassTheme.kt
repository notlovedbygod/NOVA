/*
 * Copyright (C) 2026 Kingkor Roy Tirtho and Spotube Contributors
 * Copyright (C) 2026 NOVA contributors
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

package org.spotube.spotube.core.ui.theming.engine

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Glass (`builtin:glass`): a modern messenger-style built-in theme, separate from NOVA. It switches the phone to the
 * Glass layout (`tokens.app.layout`): the mini player and the tabs float as glass capsules over the content, Home and
 * Library get large titles and grouped lists, Settings gets coloured icon tiles and the player a cover-coloured
 * backdrop. Light grouped backgrounds or pure black, white or elevated gray cards, one accent colour.
 *
 * Built like NOVA: it takes NOVA's merged component set and replaces the parameters, variables, tokens and defaults,
 * declaring every variable those components read (same names), then overrides a few components.
 */
internal val glassThemeJson: String by lazy {
    val json = Json { prettyPrint = false }
    val nova = json.parseToJsonElement(novaThemeJson) as JsonObject
    val overrides = json.parseToJsonElement(GLASS_OVERRIDES_JSON) as JsonObject
    val base = JsonObject(nova - "parameters" - "vars" - "tokens" - "defaults")
    json.encodeToString(JsonElement.serializer(), deepMerge(base, overrides))
}

internal const val GLASS_OVERRIDES_JSON = """
{
  "schema": "1.6.0",
  "id": "glass",
  "name": "Glass",
  "version": "1.0.0",
  "author": "NOVA contributors",
  "description": "Modern and airy: floating glass tab bar and mini player, large titles and grouped lists.",

  "parameters": {
    "accent": {
      "type": "enum", "label": "Accent color", "default": "blue",
      "options": [
        { "value": "blue",   "label": "Blue",   "color": "#2F8CF0" },
        { "value": "violet", "label": "Violet", "color": "#7C5CFA" },
        { "value": "pink",   "label": "Pink",   "color": "#FF2D6F" },
        { "value": "orange", "label": "Orange", "color": "#FF8A00" },
        { "value": "green",  "label": "Green",  "color": "#2DBE60" },
        { "value": "teal",   "label": "Teal",   "color": "#1DB4C4" }
      ]
    },
    "blur": {
      "type": "enum", "label": "Glass", "default": "blur",
      "options": [
        { "value": "blur",  "label": "Blurred" },
        { "value": "solid", "label": "Solid (lighter on the battery)" }
      ]
    },
    "radius": { "type": "number", "label": "Corner radius", "default": 14, "min": 8, "max": 22, "step": 1 },
    "density": {
      "type": "enum", "label": "Density", "default": "comfortable",
      "options": [
        { "value": "compact", "label": "Compact" },
        { "value": "comfortable", "label": "Comfortable" },
        { "value": "spacious", "label": "Spacious" }
      ]
    }
  },

  "vars": {
    "none":    { "type": "color", "default": "#00000000" },
    "r":       { "type": "number", "value": "{params.radius}" },
    "rSm":     { "type": "number", "value": ["max", 6, ["sub", "{params.radius}", 4]] },
    "rLg":     { "type": "number", "value": ["add", "{params.radius}", 4] },
    "rXl":     { "type": "number", "value": ["add", "{params.radius}", 12] },
    "padH":    { "type": "number", "value": ["match", "{params.density}", { "compact": 14, "comfortable": 18, "spacious": 22 }] },
    "padV":    { "type": "number", "value": ["match", "{params.density}", { "compact": 6, "comfortable": 10, "spacious": 12 }] },
    "ctl":     { "type": "number", "value": ["match", "{params.density}", { "compact": 36, "comfortable": 44, "spacious": 50 }] },
    "rowH":    { "type": "number", "value": ["match", "{params.density}", { "compact": 48, "comfortable": 60, "spacious": 72 }] },
    "rowPadH": { "type": "number", "value": ["match", "{params.density}", { "compact": 10, "comfortable": 16, "spacious": 20 }] },
    "rowPadV": { "type": "number", "value": ["match", "{params.density}", { "compact": 6, "comfortable": 10, "spacious": 14 }] },

    "bg":      { "type": "color", "value": { "light": "#F1F2F6", "dark": "#000000" } },
    "surface": { "type": "color", "value": { "light": "#FFFFFF", "dark": "#1C1C1E" } },
    "raised":  { "type": "color", "value": { "light": "#FFFFFF", "dark": "#2C2C2E" } },
    "fg":      { "type": "color", "value": { "light": "#000000", "dark": "#FFFFFF" } },
    "muted":   { "type": "color", "value": { "light": "#E6E7EC", "dark": "#2C2C2E" } },
    "mutedFg": { "type": "color", "value": { "light": "#8A8A8E", "dark": "#8E8E93" } },
    "border":  { "type": "color", "value": { "light": "#E4E4E9", "dark": "#2C2C2E" } },
    "primary": { "type": "color", "value": ["match", "{params.accent}", {
      "blue":   { "light": "#2F8CF0", "dark": "#4AA3FF" },
      "violet": { "light": "#7C5CFA", "dark": "#9A80FF" },
      "pink":   { "light": "#FF2D6F", "dark": "#FF4D85" },
      "orange": { "light": "#F57F00", "dark": "#FF9A1F" },
      "green":  { "light": "#24A955", "dark": "#34D06E" },
      "teal":   { "light": "#139FB0", "dark": "#36CBDB" }
    }] },
    "primary2": { "type": "color", "value": "{vars.primary}" },
    "primaryFg": { "type": "color", "default": "#FFFFFF" },
    "primaryHover": { "type": "color", "value": ["alpha", "{vars.primary}", 0.85] },
    "primarySoft":  { "type": "color", "value": { "light": ["alpha", "{vars.primary}", 0.12], "dark": ["alpha", "{vars.primary}", 0.2] } },
    "destructive":   { "type": "color", "value": { "light": "#FF3B30", "dark": "#FF453A" } },
    "destructiveFg": { "type": "color", "default": "#FFFFFF" },
    "destructiveHover": { "type": "color", "value": ["alpha", "{vars.destructive}", 0.85] },
    "ring":   { "type": "color", "value": ["alpha", "{vars.primary}", 0.6] },
    "wash":   { "type": "color", "value": { "light": "#0000000D", "dark": "#FFFFFF14" } },
    "shadow": { "type": "color", "value": { "light": "#0000001A", "dark": "#00000099" } },
    "glowTop": { "type": "color", "value": "{vars.bg}" },
    "glassTint": { "type": "color", "value": ["match", "{params.blur}", {
      "blur":  { "light": "#FFFFFFB3", "dark": "#1C1C1E8C" },
      "solid": { "light": "#FFFFFFF7", "dark": "#1C1C1EF7" }
    }] },
    "glassBlur": { "type": "number", "value": ["match", "{params.blur}", { "blur": 26, "solid": 0 }] },
    "field":  { "type": "color", "value": { "light": "#E6E7EC", "dark": "#2C2C2E" } },
    "switchOn": { "type": "color", "value": { "light": "#34C759", "dark": "#30D158" } },
    "switchOff": { "type": "color", "value": { "light": "#78788033", "dark": "#78788052" } }
  },

  "tokens": {
    "color": {
      "background": "{vars.bg}", "surface": "{vars.surface}", "inset": "{vars.muted}", "raised": "{vars.raised}",
      "text": "{vars.fg}", "muted": "{vars.mutedFg}", "border": "{vars.border}", "highlight": "{vars.none}",
      "accent": "{vars.primary}", "accentTop": "{vars.primary}", "accentBottom": "{vars.primary}", "onAccent": "{vars.primaryFg}",
      "success": { "light": "#34C759", "dark": "#30D158" }, "danger": "{vars.destructive}",
      "scrim": "#00000066"
    },
    "shape": { "small": "{vars.rSm}", "medium": "{vars.r}", "large": "{vars.rLg}" },
    "interaction": { "lighting": false },
    "surface": { "shadows": false, "glow": false },
    "app": {
      "background": "{vars.bg}",
      "panel": "{vars.surface}",
      "bevel": "{vars.muted}",
      "layout": "glass",
      "glass": { "blur": "{vars.glassBlur}", "tint": "{vars.glassTint}" }
    }
  },

  "defaults": { "shape": "{vars.r}", "innerGlowColor": "{vars.none}", "bottomRimColor": null },

  "components": {
    "scrollbar": {
      "base": {
        "trackBackground": "{vars.none}", "borderWidth": 0, "borderColor": "{vars.none}", "trackInnerGlowColor": "{vars.none}",
        "thickness": 6, "shape": 999, "thumbShape": 999, "thumbBackground": "{vars.border}", "thumbBorderWidth": 0,
        "thumbBorderColor": "{vars.none}", "thumbInnerGlowColor": "{vars.none}", "thumbBottomRimColor": "{vars.none}"
      }
    },

    "sidebar": {
      "variants": {
        "root": { "base": { "background": "{vars.none}", "overlayBrush": "{vars.none}", "borderWidth": 0, "borderColor": "{vars.none}", "shadowElevation": 0, "innerGlowColor": "{vars.none}", "bottomRimColor": "{vars.none}" } },
        "content": { "base": { "showScrollbar": false } },
        "item": {
          "base": { "shape": 999, "selectedIndicatorWidth": 0, "selectedBackground": "{vars.primarySoft}" },
          "states": { "selected": { "background": "{vars.primarySoft}", "iconTint": "{vars.primary}", "foreground": "{vars.primary}" } }
        }
      }
    },

    "button": {
      "base": { "shape": 999, "textStyle": { "fontSize": 15, "lineHeight": 20, "fontWeight": 600 } },
      "variants": {
        "primary": {
          "base": { "background": "{vars.primary}", "foreground": "{vars.primaryFg}" },
          "states": { "hovered": { "background": "{vars.primaryHover}" }, "pressed": { "background": "{vars.primaryHover}" } }
        },
        "secondary": {
          "base": { "background": "{vars.primarySoft}", "foreground": "{vars.primary}", "borderWidth": 0, "borderColor": "{vars.none}" }
        }
      }
    },

    "iconButton": {
      "base": { "shape": 999 },
      "variants": {
        "primary":   { "base": { "background": "{vars.primary}", "foreground": "{vars.primaryFg}" } },
        "secondary": { "base": { "background": "{vars.field}" } }
      }
    },

    "textField": {
      "base": { "background": "{vars.field}", "borderColor": "{vars.none}", "borderWidth": 0, "shape": "{vars.r}", "cursorColor": "{vars.primary}" },
      "states": { "focused": { "borderColor": "{vars.none}", "borderWidth": 0 } }
    },

    "dialog": { "base": { "shape": "{vars.rXl}", "scrimColor": "#00000066" } },
    "modalBottomSheet": { "base": { "background": "{vars.surface}", "scrimColor": "#00000066", "scrimBrush": "#00000066" } },
    "bottomSheet": { "base": { "background": "{vars.surface}" } },

    "toggleSwitch": {
      "base": {
        "trackSize": [51, 31], "trackBackground": "{vars.switchOff}", "selectedTrackBackground": "{vars.switchOn}",
        "thumbBackground": "#FFFFFF", "selectedThumbBackground": "#FFFFFF", "thumbSize": 27, "thumbInset": 2
      }
    },

    "slider": { "base": { "activeTrackBackground": "{vars.primary}", "thumbBackground": "#FFFFFF" } },

    "progress": { "base": { "height": 4, "progressBackground": "{vars.primary}" } },

    "tabGroup": {
      "base": { "listBackground": "{vars.field}", "listShape": "{vars.r}", "selectedTabBackground": "{vars.raised}" }
    },

    "segmentedButton": {
      "base": { "background": "{vars.field}" },
      "states": { "selected": { "background": "{vars.raised}" } }
    },

    "expandedPlayer": {
      "variants": {
        "artwork": { "base": { "shape": "{vars.rXl}" } },
        "info": { "base": { "titleStyle": { "fontSize": 24, "fontWeight": 700 } } }
      }
    },

    "topAppBar": { "base": { "titleStyle": { "fontSize": 28, "lineHeight": 34, "fontWeight": 800 } } },

    "mediaListTile": {
      "base": { "shape": "{vars.r}", "borderWidth": 0, "background": "{vars.surface}" },
      "states": { "selected": { "background": "{vars.primarySoft}" } }
    },

    "mediaArtwork": { "base": { "shape": "{vars.r}", "borderWidth": 0 } },

    "collectionHeader": { "base": { "titleStyle": { "fontWeight": 800 } } },

    "section": {
      "variants": { "header": { "base": { "titleStyle": { "fontSize": 20, "fontWeight": 700 } } } }
    }
  }
}
"""
