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
 * Cupertino (`builtin:cupertino`): an iOS-style built-in theme, separate from NOVA. Light grouped backgrounds and pure
 * black in dark mode, white/elevated gray cards, system-like accent tints (solid, no gradients), tinted secondary
 * buttons, filled search fields and bold large titles.
 *
 * Built like NOVA: it takes NOVA's merged component set and replaces the parameters, variables, tokens and defaults,
 * declaring every variable those components read (same names), then overrides a few components.
 */
internal val cupertinoThemeJson: String by lazy {
    val json = Json { prettyPrint = false }
    val nova = json.parseToJsonElement(novaThemeJson) as JsonObject
    val overrides = json.parseToJsonElement(CUPERTINO_OVERRIDES_JSON) as JsonObject
    val base = JsonObject(nova - "parameters" - "vars" - "tokens" - "defaults")
    json.encodeToString(JsonElement.serializer(), deepMerge(base, overrides))
}

internal const val CUPERTINO_OVERRIDES_JSON = """
{
  "schema": "1.6.0",
  "id": "cupertino",
  "name": "Cupertino",
  "version": "1.0.0",
  "author": "NOVA contributors",
  "description": "Clean, rounded and airy, in the style of iOS.",

  "parameters": {
    "accent": {
      "type": "enum", "label": "Accent color", "default": "blue",
      "options": [
        { "value": "blue",   "label": "Blue",   "color": "#007AFF" },
        { "value": "pink",   "label": "Pink",   "color": "#FF2D55" },
        { "value": "indigo", "label": "Indigo", "color": "#5856D6" },
        { "value": "purple", "label": "Purple", "color": "#AF52DE" },
        { "value": "orange", "label": "Orange", "color": "#FF9500" },
        { "value": "green",  "label": "Green",  "color": "#34C759" },
        { "value": "teal",   "label": "Teal",   "color": "#30B0C7" }
      ]
    },
    "material": {
      "type": "enum", "label": "Material", "default": "solid",
      "options": [
        { "value": "solid", "label": "Solid" },
        { "value": "glass", "label": "Liquid glass" }
      ]
    },
    "radius": { "type": "number", "label": "Corner radius", "default": 12, "min": 6, "max": 20, "step": 1 },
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
    "rSm":     { "type": "number", "value": ["max", 4, ["sub", "{params.radius}", 4]] },
    "rLg":     { "type": "number", "value": ["add", "{params.radius}", 4] },
    "rXl":     { "type": "number", "value": ["add", "{params.radius}", 12] },
    "padH":    { "type": "number", "value": ["match", "{params.density}", { "compact": 14, "comfortable": 18, "spacious": 22 }] },
    "padV":    { "type": "number", "value": ["match", "{params.density}", { "compact": 6, "comfortable": 10, "spacious": 12 }] },
    "ctl":     { "type": "number", "value": ["match", "{params.density}", { "compact": 36, "comfortable": 44, "spacious": 50 }] },
    "rowH":    { "type": "number", "value": ["match", "{params.density}", { "compact": 48, "comfortable": 60, "spacious": 72 }] },
    "rowPadH": { "type": "number", "value": ["match", "{params.density}", { "compact": 10, "comfortable": 16, "spacious": 20 }] },
    "rowPadV": { "type": "number", "value": ["match", "{params.density}", { "compact": 6, "comfortable": 10, "spacious": 14 }] },

    "bg":      { "type": "color", "value": { "light": "#F2F2F7", "dark": "#000000" } },
    "surface": { "type": "color", "value": { "light": "#FFFFFF", "dark": "#1C1C1E" } },
    "raised":  { "type": "color", "value": { "light": "#FFFFFF", "dark": "#2C2C2E" } },
    "fg":      { "type": "color", "value": { "light": "#000000", "dark": "#FFFFFF" } },
    "muted":   { "type": "color", "value": { "light": "#E9E9EE", "dark": "#2C2C2E" } },
    "mutedFg": { "type": "color", "value": { "light": "#6E6E73", "dark": "#98989F" } },
    "border":  { "type": "color", "value": { "light": "#D8D8DD", "dark": "#38383A" } },
    "primary": { "type": "color", "value": ["match", "{params.accent}", {
      "pink":   { "light": "#FF2D55", "dark": "#FF375F" },
      "blue":   { "light": "#007AFF", "dark": "#0A84FF" },
      "indigo": { "light": "#5856D6", "dark": "#5E5CE6" },
      "purple": { "light": "#AF52DE", "dark": "#BF5AF2" },
      "orange": { "light": "#F58A00", "dark": "#FF9F0A" },
      "green":  { "light": "#28A745", "dark": "#30D158" },
      "teal":   { "light": "#1E9DB3", "dark": "#40C8E0" }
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
    "bar":    { "type": "color", "value": ["match", "{params.material}", {
      "solid": { "light": "#F9F9FBF2", "dark": "#161618F2" },
      "glass": "#00000000"
    }] },
    "glassTint":  { "type": "color", "value": { "light": "#F7F7FA8C", "dark": "#1C1C1E8C" } },
    "glassShine": { "type": "color", "value": { "light": "#FFFFFF73", "dark": "#FFFFFF1F" } },
    "glassBlur": { "type": "number", "value": ["match", "{params.material}", { "solid": 0, "glass": 28 }] },
    "field":  { "type": "color", "value": { "light": "#7676801F", "dark": "#7676803D" } },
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
      "glass": { "blur": "{vars.glassBlur}", "tint": "{vars.glassTint}" }
    }
  },

  "defaults": { "shape": "{vars.r}", "innerGlowColor": "{vars.none}", "bottomRimColor": null },

  "components": {
    "button": {
      "base": { "textStyle": { "fontSize": 15, "lineHeight": 20, "fontWeight": 600 } },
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

    "slider": {
      "base": { "activeTrackBackground": "{vars.primary}", "thumbBackground": "#FFFFFF" }
    },

    "progress": { "base": { "height": 4, "progressBackground": "{vars.primary}" } },

    "tabGroup": {
      "base": { "listBackground": "{vars.field}", "listShape": "{vars.r}", "selectedTabBackground": "{vars.raised}" }
    },

    "segmentedButton": {
      "base": { "background": "{vars.field}" },
      "states": { "selected": { "background": "{vars.raised}" } }
    },

    "bottomNavigationBar": {
      "variants": {
        "main": { "base": { "background": ["match", "{params.material}", { "solid": "{vars.bar}", "glass": ["linear", 90, "{vars.glassShine}", "#00000000"] }], "overlayBrush": "{vars.none}" } },
        "item": {
          "base": { "foreground": "{vars.mutedFg}", "labelStyle": { "fontSize": 10, "fontWeight": 500 } },
          "states": { "selected": { "foreground": "{vars.primary}", "labelStyle": { "fontWeight": 600 } } }
        }
      }
    },

    "floatingPlayer": {
      "variants": { "root": { "base": { "background": ["match", "{params.material}", { "solid": "{vars.bar}", "glass": ["linear", 90, "{vars.glassShine}", "#00000000"] }] } } }
    },

    "sidebar": {
      "variants": {
        "item": {
          "base": { "selectedIndicatorWidth": 0 },
          "states": { "selected": { "background": "{vars.primarySoft}", "iconTint": "{vars.primary}", "foreground": "{vars.primary}" } }
        }
      }
    },

    "expandedPlayer": {
      "variants": {
        "artwork": { "base": { "shape": "{vars.rLg}" } },
        "info": { "base": { "titleStyle": { "fontSize": 22, "fontWeight": 700 } } }
      }
    },

    "collectionHeader": { "base": { "titleStyle": { "fontWeight": 800 } } },

    "section": {
      "variants": { "header": { "base": { "titleStyle": { "fontSize": 22, "fontWeight": 700 } } } }
    }
  }
}
"""
