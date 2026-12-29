---
title: HUD Toolbar
category: Framework
status: Implemented
introduced: v0.5
recipe_type: n/a
related:
  - "[[Build Tool]]"
  - "[[Radial Menu Framework]]"
tags:
  - framework
  - gui
  - client
  - v0-5
---

A reusable row of tools above the hotbar, in the style of Create's schematic toolbar. The [[Build Tool]] is its first user.

Create's own `ToolSelectionScreen` can't be reused: it only accepts Create's fixed list of schematic tools, and its drawing is private. This framework reuses what Create does expose: the tool icons, the *Focus Schematic Overlay* key (`Alt` by default) and the translated key hints.

## Behaviour

| | Normal | Focused (holding `Alt`) |
|---|---|---|
| **Bar** | Half see-through, with only the selected tool bright | Nearly solid, with every tool bright |
| **Description** | Hidden | A box below says what the tool does and how to use it |
| **Line above** | "Hold [LEFT ALT] to Focus" | "[SCROLL] to Cycle", if there is more than one tool |
| **Scrolling** | As usual | Changes tool |

- A **status** message, such as why something can't be placed, takes the place of the line above.
- The bar is as wide as its longest description needs, and doesn't change size between tools. Lines wrap if the screen is too narrow.
- `reduced_motion` replaces the slide with a fade.
- `.readout(...)` adds a gauge to the right of the bar: a title, a value, and one pip for each step in its range. It has a solid plate, so it stays readable over bright ground, and flashes briefly when the value changes. On a screen too narrow to fit it beside the bar, it goes above the right end. Its plate is the nine-slice sprite `textures/gui/sprites/toolbar/readout.png`, which can be repainted.
- A status, such as a warning, gets its own line above that one, which shrinks slightly to make room. It shrinks by one whole screen pixel per texel, so it stays crisp. At GUI scales 1 and 2 it keeps its size, because it would be too small to read.
- The focus key also opens Create's toolbox menu when a toolbox is near. While a toolbar is showing, the toolbar gets the key.

## API

```java
HudToolbar<Mode> toolbar = HudToolbar.<Mode>builder(session::setMode)   // runs when the player changes tool
    .tool(Mode.ROTATE, label, AllIcons.I_TOOL_ROTATE::render, whatItDoes, howToUseIt)
    // ...
    .theme(() -> valid ? ToolbarTheme.BLUEPRINT : ToolbarTheme.REFUSED)  // asked every frame
    .status(() -> problemOrNull)                                         // asked every frame
    .build();

HudToolbars.register(() -> isActive() ? toolbar : null);   // once, at startup
```

A tool's description can also be a supplier, for text that changes while the tool is selected, such as the current size.

The framework handles drawing, focus and changing tool. What the tools do, such as reacting to `Ctrl` + scroll, is up to the feature.

| Part | Responsibility |
|---|---|
| `HudToolbar` | The tools and which one is selected |
| `HudToolbars` | Which toolbar is showing, and its input |
| `ToolbarTheme` | Backdrop texture and colours |
| `ToolbarLayout` | Sizes and positions. Has no client code, so it can be tested. |
| `ToolbarRenderer` | Drawing |

## Art

The backdrop is `textures/gui/toolbar/backdrop.png`, a 16x16 tile. It is drawn in greys because the theme's colours multiply it, and so are the icons. A theme can also name its own texture.

## Tests

`HudToolbarGameTests` covers scrolling through tools, and fitting on the screen for 1 to 6 tools at several window sizes.

## Related

- [[Build Tool]]
- [[Radial Menu Framework]]
