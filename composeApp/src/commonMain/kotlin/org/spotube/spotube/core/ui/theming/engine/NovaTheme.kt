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
 * The NOVA design system, shipped as the default built-in theme (`builtin:nova`).
 *
 * It is built on the Modern theme's component set (every Millennium component already restyled flat), so only
 * what differs is written here: the NOVA parameters, variables and tokens, plus per-component overrides. The two
 * documents are deep-merged once ([novaThemeJson]); keys in the overrides win. Every component reads the same
 * variables, which are the design tokens documented in DESIGN_SYSTEM.md.
 */
internal val novaThemeJson: String by lazy {
    val json = Json { prettyPrint = false }
    val modern = json.parseToJsonElement(MODERN_JSON).jsonObjectOrEmpty()
    val nova = json.parseToJsonElement(NOVA_OVERRIDES_JSON).jsonObjectOrEmpty()
    // Modern's parameters/vars are replaced wholesale: NOVA declares every variable the shared components use.
    val base = JsonObject(modern - "parameters" - "vars" - "tokens" - "defaults")
    json.encodeToString(JsonElement.serializer(), deepMerge(base, nova))
}

private fun JsonElement.jsonObjectOrEmpty(): JsonObject = this as? JsonObject ?: JsonObject(emptyMap())

/** Recursively merges [override] into [base]: objects merge key by key, anything else is replaced. */
internal fun deepMerge(base: JsonObject, override: JsonObject): JsonObject {
    val result = LinkedHashMap<String, JsonElement>(base)
    for ((key, value) in override) {
        val existing = result[key]
        result[key] = if (existing is JsonObject && value is JsonObject) deepMerge(existing, value) else value
    }
    return JsonObject(result)
}

internal const val NOVA_OVERRIDES_JSON = """
{
  "schema": "1.5.0",
  "id": "nova",
  "name": "NOVA",
  "version": "1.0.0",
  "author": "NOVA contributors",
  "description": "Dark-first, calm and premium. The NOVA design system.",

  "parameters": {
    "accent": {
      "type": "enum", "label": "Accent color", "default": "aurora",
      "options": [
        { "value": "aurora", "label": "Aurora", "color": "#8B7CFF" },
        { "value": "ember",  "label": "Ember",  "color": "#FF7A59" },
        { "value": "lagoon", "label": "Lagoon", "color": "#2DD4BF" },
        { "value": "bloom",  "label": "Bloom",  "color": "#F472B6" },
        { "value": "sky",    "label": "Sky",    "color": "#60A5FA" }
      ]
    },
    "radius": { "type": "number", "label": "Corner radius", "default": 12, "min": 4, "max": 20, "step": 1 },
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
    "rSm":     { "type": "number", "value": ["max", 2, ["sub", "{params.radius}", 4]] },
    "rLg":     { "type": "number", "value": ["add", "{params.radius}", 4] },
    "rXl":     { "type": "number", "value": ["add", "{params.radius}", 10] },
    "padH":    { "type": "number", "value": ["match", "{params.density}", { "compact": 14, "comfortable": 18, "spacious": 22 }] },
    "padV":    { "type": "number", "value": ["match", "{params.density}", { "compact": 6, "comfortable": 10, "spacious": 12 }] },
    "ctl":     { "type": "number", "value": ["match", "{params.density}", { "compact": 36, "comfortable": 44, "spacious": 52 }] },
    "rowH":    { "type": "number", "value": ["match", "{params.density}", { "compact": 48, "comfortable": 60, "spacious": 72 }] },
    "rowPadH": { "type": "number", "value": ["match", "{params.density}", { "compact": 10, "comfortable": 14, "spacious": 18 }] },
    "rowPadV": { "type": "number", "value": ["match", "{params.density}", { "compact": 6, "comfortable": 10, "spacious": 14 }] },

    "bg":      { "type": "color", "value": { "light": "#F6F6F9", "dark": "#0B0B10" } },
    "surface": { "type": "color", "value": { "light": "#FFFFFF", "dark": "#121219" } },
    "raised":  { "type": "color", "value": { "light": "#FFFFFF", "dark": "#1A1A23" } },
    "fg":      { "type": "color", "value": { "light": "#0E0E16", "dark": "#F4F4F8" } },
    "muted":   { "type": "color", "value": { "light": "#ECECF2", "dark": "#23232E" } },
    "mutedFg": { "type": "color", "value": { "light": "#56566C", "dark": "#ADADBF" } },
    "border":  { "type": "color", "value": { "light": "#E1E1EA", "dark": "#2A2A37" } },
    "primary": { "type": "color", "value": ["match", "{params.accent}", {
      "aurora": { "light": "#6A55F5", "dark": "#8B7CFF" },
      "ember":  { "light": "#C2410C", "dark": "#FF7A59" },
      "lagoon": { "light": "#0E7C6E", "dark": "#2DD4BF" },
      "bloom":  { "light": "#BE2F78", "dark": "#F472B6" },
      "sky":    { "light": "#2563EB", "dark": "#60A5FA" }
    }] },
    "primary2": { "type": "color", "value": ["match", "{params.accent}", {
      "aurora": { "light": "#2563EB", "dark": "#5EB0FF" },
      "ember":  { "light": "#D02F5E", "dark": "#FF5C8A" },
      "lagoon": { "light": "#2B6CD9", "dark": "#38BDF8" },
      "bloom":  { "light": "#7C3AED", "dark": "#A78BFA" },
      "sky":    { "light": "#5A45E0", "dark": "#8B7CFF" }
    }] },
    "primaryFg": { "type": "color", "value": { "light": "#FFFFFF", "dark": "#0B0B10" } },
    "primaryHover": { "type": "color", "value": ["alpha", "{vars.primary}", 0.88] },
    "primarySoft":  { "type": "color", "value": ["alpha", "{vars.primary}", 0.16] },
    "destructive":   { "type": "color", "value": { "light": "#DC2626", "dark": "#F25555" } },
    "destructiveFg": { "type": "color", "default": "#FFFFFF" },
    "destructiveHover": { "type": "color", "value": ["alpha", "{vars.destructive}", 0.88] },
    "ring":   { "type": "color", "value": ["alpha", "{vars.primary}", 0.7] },
    "wash":   { "type": "color", "value": { "light": "#0000000A", "dark": "#FFFFFF0F" } },
    "shadow": { "type": "color", "value": { "light": "#0000001F", "dark": "#00000099" } },
    "glowTop": { "type": "color", "value": { "light": ["mix", "{vars.bg}", "{vars.primary}", 0.07], "dark": ["mix", "{vars.bg}", "{vars.primary}", 0.12] } }
  },

  "tokens": {
    "color": {
      "background": "{vars.bg}", "surface": "{vars.surface}", "inset": "{vars.muted}", "raised": "{vars.raised}",
      "text": "{vars.fg}", "muted": "{vars.mutedFg}", "border": "{vars.border}", "highlight": "{vars.none}",
      "accent": "{vars.primary}", "accentTop": "{vars.primary}", "accentBottom": "{vars.primary2}", "onAccent": "{vars.primaryFg}",
      "success": { "light": "#16A34A", "dark": "#34D399" }, "danger": "{vars.destructive}",
      "scrim": "#000000A6"
    },
    "shape": { "small": "{vars.rSm}", "medium": "{vars.r}", "large": "{vars.rLg}" },
    "interaction": { "lighting": false },
    "surface": { "shadows": false, "glow": false },
    "app": {
      "background": ["radial", 0.15, 0.0, 1.1, ["{vars.glowTop}", 0], ["{vars.bg}", 0.55], ["{vars.bg}", 1]],
      "panel": "{vars.surface}",
      "bevel": "{vars.muted}"
    }
  },

  "defaults": { "shape": "{vars.r}", "innerGlowColor": "{vars.none}", "bottomRimColor": null },

  "components": {
    "button": {
      "base": { "textStyle": { "fontSize": 14, "lineHeight": 20, "fontWeight": 600 } },
      "variants": {
        "primary": {
          "base": { "background": ["linear", 90, "{vars.primary}", "{vars.primary2}"], "foreground": "{vars.primaryFg}" },
          "states": { "hovered": { "background": ["linear", 90, "{vars.primaryHover}", "{vars.primary2}"] }, "pressed": { "background": "{vars.primaryHover}" } }
        },
        "secondary": {
          "base": { "background": "{vars.raised}", "foreground": "{vars.fg}", "borderWidth": 1, "borderColor": "{vars.border}" }
        }
      }
    },

    "iconButton": {
      "base": { "iconSize": 18 },
      "variants": {
        "primary":   { "base": { "background": ["linear", 135, "{vars.primary}", "{vars.primary2}"], "foreground": "{vars.primaryFg}" } },
        "secondary": { "base": { "background": "{vars.raised}" } }
      }
    },

    "textField": {
      "base": { "background": "{vars.raised}", "borderColor": "{vars.border}", "shape": "{vars.rLg}", "cursorColor": "{vars.primary}" },
      "states": { "focused": { "borderColor": "{vars.primary}", "borderWidth": 2 } }
    },

    "card": { "base": { "background": "{vars.surface}", "shadowElevation": 0 } },

    "listTile": { "base": { "selectedBackground": "{vars.primarySoft}" } },

    "icon": { "base": { "size": 18 } },

    "dialog": {
      "base": {
        "panelBackground": "{vars.raised}", "titleBarBackground": "{vars.raised}", "footerBackground": "{vars.raised}",
        "shape": "{vars.rXl}", "scrimColor": "#000000A6"
      }
    },

    "dropdownMenu": {
      "base": { "panelBackground": "{vars.raised}", "panelShape": "{vars.rLg}", "itemSelectedBackground": "{vars.primarySoft}" }
    },

    "tooltip": { "base": { "background": "{vars.raised}", "foreground": "{vars.fg}", "borderWidth": 1 } },

    "autocomplete": { "base": { "panelBackground": "{vars.raised}", "panelShape": "{vars.rLg}" } },

    "bottomSheet":      { "base": { "background": "{vars.raised}" } },
    "modalBottomSheet": { "base": { "background": "{vars.raised}", "scrimColor": "#000000A6", "scrimBrush": "#000000A6" } },
    "drawer":           { "base": { "background": "{vars.surface}" } },

    "slider": {
      "base": {
        "activeTrackBackground": ["linear", 90, "{vars.primary}", "{vars.primary2}"],
        "thumbBackground": "{vars.fg}", "thumbBorderColor": "{vars.none}", "thumbBorderWidth": 0
      }
    },

    "progress": {
      "base": { "height": 4, "progressBackground": ["linear", 90, "{vars.primary}", "{vars.primary2}"] }
    },

    "tabGroup": {
      "base": { "listBackground": "{vars.surface}", "listShape": "{vars.rLg}", "selectedTabBackground": "{vars.muted}", "tabElevation": 0 }
    },

    "segmentedButton": {
      "base": { "background": "{vars.surface}" },
      "states": { "selected": { "background": "{vars.primarySoft}" } }
    },

    "snackbar": { "base": { "background": "{vars.raised}", "shape": "{vars.rLg}" } },

    "topAppBar": { "base": { "background": "{vars.none}", "separatorColor": "{vars.none}" } },

    "bottomNavigationBar": {
      "variants": {
        "main": {
          "base": {
            "background": "{vars.raised}", "shape": 0, "borderWidth": 0, "shadowElevation": 0,
            "margin": 0, "insetsInsideSurface": true, "minimumHeight": 56, "contentPadding": [4, 4], "itemSpacing": 0,
            "overlayBrush": "{vars.none}"
          }
        },
        "item": {
          "base": { "shape": "{vars.rLg}", "foreground": "{vars.mutedFg}", "minimumHeight": 48, "labelStyle": { "fontSize": 11, "fontWeight": 500 } },
          "states": {
            "hovered":  { "background": "{vars.wash}", "foreground": "{vars.fg}" },
            "pressed":  { "background": "{vars.wash}", "foreground": "{vars.fg}" },
            "selected": { "background": "{vars.none}", "foreground": "{vars.primary}", "labelStyle": { "fontWeight": 700 } }
          }
        }
      }
    },

    "sidebar": {
      "variants": {
        "root": { "base": { "background": "{vars.surface}", "overlayBrush": "{vars.none}" } },
        "footer": { "base": { "dividerColor": "{vars.none}", "dividerWidth": 0 } },
        "item": {
          "base": {
            "shape": "{vars.r}", "iconSize": 20, "labelStyle": { "fontSize": 14, "lineHeight": 20, "fontWeight": 500 }, "iconTint": "{vars.mutedFg}", "foreground": "{vars.mutedFg}",
            "hoverBackground": "{vars.wash}", "focusBackground": "{vars.primarySoft}", "pressedBackground": "{vars.primarySoft}",
            "selectedBackground": "{vars.primarySoft}", "selectedIndicatorColor": "{vars.primary}", "selectedIndicatorBrush": "{vars.primary}", "selectedIndicatorWidth": 3
          },
          "states": {
            "hovered":  { "background": "{vars.wash}", "iconTint": "{vars.fg}", "foreground": "{vars.fg}" },
            "pressed":  { "background": "{vars.primarySoft}", "iconTint": "{vars.fg}", "foreground": "{vars.fg}" },
            "focused":  { "background": "{vars.primarySoft}", "iconTint": "{vars.primary}", "foreground": "{vars.fg}" },
            "selected": { "background": "{vars.primarySoft}", "iconTint": "{vars.primary}", "foreground": "{vars.fg}", "labelStyle": { "fontWeight": 700 } }
          }
        }
      }
    },

    "mediaCard": {
      "variants": {
        "root": {
          "base": { "shape": "{vars.rLg}", "borderWidth": 0, "background": "{vars.none}" },
          "states": {
            "hovered": { "highlightBackground": ["gradient", "{vars.muted}", "{vars.muted}"], "borderColor": "{vars.none}", "borderWidth": 0 },
            "pressed": { "highlightBackground": ["gradient", "{vars.muted}", "{vars.muted}"], "borderColor": "{vars.none}", "borderWidth": 0, "scale": 0.98 },
            "focused": { "highlightBackground": ["gradient", "{vars.muted}", "{vars.muted}"], "borderColor": "{vars.ring}", "borderWidth": 2 }
          }
        },
        "artwork": { "base": { "shape": "{vars.r}" } },
        "info": { "base": { "titleStyle": { "fontSize": 14, "fontWeight": 600 } } }
      }
    },

    "mediaListTile": {
      "states": { "selected": { "background": "{vars.primarySoft}" } }
    },

    "mediaArtwork": { "base": { "background": "{vars.muted}", "borderWidth": 0 } },

    "floatingPlayer": {
      "variants": {
        "root": {
          "base": {
            "background": "{vars.raised}", "shape": 0, "borderWidth": 0, "shadowElevation": 0,
            "horizontalMargin": 0, "progressHeight": 2, "progressAtBottom": true, "plainControls": true
          }
        },
        "artwork": { "base": { "shape": "{vars.rSm}", "background": "{vars.muted}" } },
        "info": { "base": { "titleStyle": { "fontWeight": 600 } } }
      }
    },

    "largePlayer": {
      "variants": {
        "root": { "base": { "tint": ["alpha", "{vars.surface}", 0.92] } },
        "artwork": { "base": { "shape": "{vars.rSm}", "background": "{vars.muted}" } },
        "info": { "base": { "titleStyle": { "fontWeight": 600 } } },
        "transport": { "base": { "activeTint": "{vars.primary}", "inactiveTint": "{vars.mutedFg}" } }
      }
    },

    "expandedPlayer": {
      "variants": {
        "root": { "base": { "contentPadding": [24, 0] } },
        "artwork": { "base": { "shape": "{vars.rXl}", "background": "{vars.muted}", "widthFraction": 1, "padding": [0, 16] } },
        "info": { "base": { "titleStyle": { "fontSize": 22, "fontWeight": 700 } } },
        "transport": { "base": { "activeTint": "{vars.primary}", "inactiveTint": "{vars.mutedFg}" } },
        "lyrics": { "base": { "shadowElevation": 0 } }
      }
    },

    "playerQueue": {
      "variants": {
        "row": { "states": { "selected": { "titleStyle": { "fontWeight": 700 } } } }
      }
    },

    "trackList": {
      "variants": {
        "row": {
          "base": { "artworkShape": "{vars.rSm}", "leadingSpacing": 12, "titleStyle": { "fontSize": 15, "lineHeight": 21, "fontWeight": 500 } },
          "states": { "selected": { "selectedBackground": "{vars.primarySoft}", "titleStyle": { "fontWeight": 700 } } }
        }
      }
    },

    "collectionHeader": {
      "base": { "artworkShape": "{vars.rLg}", "collapsedArtworkShape": "{vars.rSm}", "titleStyle": { "fontWeight": 800 } }
    },

    "featuredCarousel": { "base": { "cardShape": "{vars.rXl}" } },

    "section": {
      "variants": { "header": { "base": { "titleStyle": { "fontSize": 20, "fontWeight": 700 } } } }
    },

    "errorDisplay": { "base": { "spacing": 16, "iconSize": 44, "titleStyle": { "fontSize": 20, "lineHeight": 26, "fontWeight": 700 } } },

    "emptyState": { "base": { "maxWidth": 400, "titleStyle": { "fontSize": 18, "lineHeight": 24, "fontWeight": 600 }, "descriptionStyle": { "fontSize": 14, "lineHeight": 20 }, "iconBoxShape": "{vars.rLg}", "iconBoxBackground": "{vars.primarySoft}", "iconBoxBorderColor": "{vars.none}", "iconTint": "{vars.primary}" } },

    "loginRequired": { "base": { "badgeSize": 64, "iconSize": 30, "spacing": 12, "titleStyle": { "fontSize": 20, "lineHeight": 26 }, "badgeShape": "{vars.rLg}", "badgeBackground": "{vars.primarySoft}", "iconTint": "{vars.primary}" } },

    "lyricsLine": {
      "variants": {
        "root": { "states": { "selected": { "textStyle": { "fontWeight": 700 } } } }
      }
    }
  }
}
"""
