---
title: Build Tool
category: Tool
status: Partial
introduced: v0.5
recipe_type: n/a
related:
  - "[[Buildables]]"
  - "[[Radial Menu Framework]]"
  - "[[HUD Toolbar]]"
  - "[[Buildable Frame Models]]"
tags:
  - tool
  - multiblock
  - gui
  - planning
  - v0-5
---

The Build Tool chooses, places and welds [[Buildables]]. One button does most of the work: **right-click** opens the build menu, places the preview, and welds frames, depending on what the player is looking at.

**ID:** *build_tool* (stacks to 1)

> [!warning] Status
> Everything here works, for all four machines.

## Controls

| State | Input | Action |
|---|---|---|
| **Idle** | Hold right-click on anything except a frame | Open the build menu. Release on a segment to choose it. |
| | Hold right-click on a frame | Weld |
| | Sneak + right-click on a frame | Open the resize panel |
| **Aiming** | Look around | The hologram follows the crosshair |
| **Adjusting** | Look around | The hologram stays put |
| Both | Hold `Alt` + scroll | Choose a tool from the toolbar |
| | Right-click | Use the selected tool |
| | `Ctrl` + scroll | Adjust with the selected tool |

**Tools.** As with Create's schematics, right-click only does what the selected tool says. Move and Rotate don't use it, so chests, levers and frames work as usual while one of them is selected.

| Tool | Available | Right-click | `Ctrl` + scroll |
|---|---|---|---|
| **Position** | Aiming | Pin the hologram, then switch to Move | Rotate |
| | Adjusting | Pick the hologram up and aim again | – |
| **Move** | Adjusting | – | Push or pull the side being looked at |
| **Rotate** | Adjusting | – | Turn by 90 degrees |
| **Resize** | Adjusting | – | Push or pull a resizable side |
| **Build** | Adjusting | Place the frame | – |
| **Cancel** | Both | Discard the hologram | – |

`Ctrl` + scroll and hold-`Alt` are Create's schematic controls, so they should already be familiar. The toolbar reads Create's own *Focus Schematic Overlay* keybind, so rebinding it there applies here too.

An **empty hand** on a frame also opens the resize panel.

```mermaid
stateDiagram-v2
    Idle --> Menu: hold right-click
    Menu --> Idle: release in the centre
    Menu --> Aiming: release on a buildable
    Aiming --> Adjusting: Position
    Aiming --> Idle: Cancel
    Adjusting --> Aiming: Position
    Adjusting --> Idle: Build or Cancel
```

Switching away from the tool hides the preview and keeps it for when the tool is held again. The preview is client-only and is lost on disconnect or when changing dimension.

While there is a preview, a [[HUD Toolbar]] above the hotbar shows the tools. Holding `Alt` opens a description of the selected one and how to use it, using the player's own key names. When something is wrong or was just refused, the toolbar turns red and the reason shows above it.

If the buildable's definition has a [[Buildables#Resize functionality|resize functionality]], a gauge to the right of the toolbar shows that property and its value at the current size. It follows every size change at once.

There is no radial menu for these modes. It would only repeat the toolbar.

Only the first moment of a click counts. Holding the button down never pins, places and welds in one go.

## Build menu

A four-segment [[Radial Menu Framework|radial menu]] in held mode: **Fluid Refinery, Fracking Pylon, Drill Pylon, Cyclotron**. It uses the white and blue [[Radial Menu Framework#Minimal Schematic|Minimal Schematic]] theme, to go with the toolbar.

The menu lists every registered buildable that has a cost recipe, so buildables from other mods appear without any extra work. This mod's own come first, so they keep their places whatever else is installed. The wheel grows with the number of buildables: 2 segments, then 4, then 8. From nine on it has [[Radial Menu Framework#Pages|pages]], turned with the left and right segments.

The centre shows the highlighted buildable's name, size range, and how many of the items it needs the player has. A panel to the right of the menu, headed "Min. Materials", lists each ingredient at the smallest size as *have / need*. The full list doesn't fit in the centre.

A buildable locked by the [[Research System]] is disabled, with a lock on its icon, and the centre says which research it needs.

Buildables the player can't afford are still selectable, because frames can be filled gradually. Icons are the finished machine in miniature. A buildable with no model for the hologram uses its first ingredient, which is the controller, instead.

## Preview

The hologram is the **finished machine**, drawn translucent, so players see what they'll get.

| Colour | Meaning |
|---|---|
| Blue | Valid |
| Red | Can't be placed. The cells in the way are outlined and the reason is shown above the toolbar, such as "Needs a geyser below". |

- **Anchoring.** The structure's lowest layer rests on the targeted surface. Aiming at a wall puts it against the wall, level with the targeted block, and aiming at a ceiling hangs it underneath. Grass and other replaceable blocks are built over. The Drill Pylon and Fracking Pylon must stand on a Crystal Fissure Bud or geyser, so aiming at one snaps the hologram onto it. Anywhere else, the hologram is red.
- **Resizing** pulls the face being looked at. The opposite face stays still. Only faces on a resizable axis respond, and only those light up, with a bright rim that also shows from below. Scrolling up pushes the face away from the player and scrolling down pulls it closer.
- **The top can be resized from above or below.** Looking up through the preview's sides at its top picks the top, so players can resize tall machines from the ground. From below, scrolling up makes the machine taller. A nearer face that can be resized comes first. The toolbar's description shows the current size.
- **Adjustments into a blocked space are refused** with a short shake and sound, and the hologram stays where it was. A hologram that is already red can still be pinned, and moves freely until it fits.
- **Moving** follows Create's schematics: scrolling up pushes the hologram away from the player, scrolling down pulls it closer.
- The client checks validity for display. The server checks again before placing anything.

**Drawing.** The part of a machine's renderer that draws the static model is a `BuildableVisual`, shared by the in-world renderer, the hologram and the menu icons, and registered in `BuildableVisuals`. A buildable without one still previews as an outline. The hologram draws the model twice, first its depth and then its tinted, translucent colour, so its insides don't show through. With `reduced_motion` on, it doesn't glide, pulse or shake.

## Welding

While welding, the player holds the tool up in both hands, with the same animation as drawing a bow.

Holding right-click on a frame uses vanilla item use (`startUsingItem`), so it stops on release or when switching items. Every `weld_interval` ticks, the **server** re-checks what the player is looking at and runs one [[Buildables#Weld cycle|weld cycle]]. No custom packet is involved, so a modified client can't weld faster.

**Feedback**

- Sparks and a flickering light at the point being welded, visible to nearby players.
- A small thud as each item goes in, rising in pitch with progress.
- A progress bar below the crosshair with a small wrench to its left, and nothing else.
- When the player has nothing to contribute, a dull click and a brief red flash of the bar and wrench.

Welding in creative fills the frame without consuming items.

A player who hasn't researched the buildable can't weld its frame, even if somebody else placed it. Nothing is taken, and the action bar says which research is needed.

## Goggles panel

Looking at any block of a frame while wearing Engineer's Goggles shows everything it needs, as a grid of item icons. Under the buildable's name, a dark grey line says "(Under construction)".

```
 Cyclotron Forge
 [icon]  [icon]  [icon]  [icon]  [icon]
  1/1    9/13     0/2     2/2    24/32
```

- Every ingredient is listed, including finished ones, in recipe order.
- The usual stack count is replaced by **X/Y** beneath the icon: X supplied, Y required at the current size.
- Finished ingredients are green. After shrinking a frame, surplus shows as it is, such as `40/32`, in gold.
- An ingredient that accepts several items, such as glass, cycles through their icons.
- If the frame can't be completed because its geyser or bud is gone, a line below the grid says so.
- While the player is welding, the panel hides and only the progress bar shows.

> [!note] Implementation
> Create's goggle tooltip can only hold lines of text, so the icon grid can't go through `IHaveGoggleInformation`. `FrameGoggleOverlay` is our own GUI layer instead. It uses `GogglesItem.isWearingGoggles` and copies Create's tooltip position, colours and fade, including the player's Create overlay settings, so it looks the same. Frames don't implement `IHaveGoggleInformation`, which keeps Create from drawing a second tooltip. Labels are smaller than normal text, by whatever amount keeps each texel on whole screen pixels: half size at GUI scale 2, two thirds at 3. At scale 1 they can't shrink. Items sit close together, and columns widen only if a label needs it.

## Resize panel

A small panel for placed frames, near the bottom of the screen so that the frame stays visible. It has one snapping slider per resizable axis, built on the mod's `ValueBoardSlider`, in the style of Create's value settings.

- Each axis shows its size in real terms, such as "Height: 5 blocks" or "Coils: 4".
- Steps blocked by terrain are greyed out and can't be chosen. Pointing at one shows the reason and outlines the blocks in the way.
- It has the same solid, brass-edged plate as the toolbar's gauge. Parts sit in lighter slots, or dark ones would be lost against it. The weld bar has the welding overlay's wrench beside it.
- If the buildable has a [[Buildables#Resize functionality|resize functionality]], its gauge is to the right of the panel. In narrow windows the panel moves left to make room.
- Moving the slider previews the new outline, cost, progress and gauge. The change is sent once, on release. Scrolling over a slider also works.
- `STATIC` frames have nothing to resize, so the panel doesn't open.
- It closes with `Esc` or the inventory key, and by itself when the frame is gone or out of reach.

**Naming sizes.** By default, an axis is called Width, Height or Depth, and its size is given in blocks. A buildable can use its own words through the lang keys `buildable.<namespace>.<id>.size.<axis>.name` and `.value`. The Cyclotron's depth is "Coils" this way.

## Implementation

| Class | Role |
|---|---|
| `BuildToolItem` | Use ticks and welding |
| `BuildToolPlacement` | The server's checks before placing or resizing a frame |
| `BuildToolClientHandler` | Input and the state machine above |
| `BuildPreviewSession` | What is being placed, where, and whether it fits. Has no client code, so it can be tested. |
| `BuildMenus` | The build menu |
| `BuildPreviewRenderer` | Hologram and blocked-cell outlines |
| `BuildableVisual`, `BuildableVisuals` | Drawing a finished machine that isn't in the world |
| `BuildToolbars` | The toolbars for aiming and adjusting |
| `IngredientGrid` | Item icons with X/Y labels, for the build menu and goggles panel |
| `WeldProgressOverlay` | Progress bar while welding |
| `FrameGoggleOverlay` | The goggles panel |
| `FrameResizeScreen` | The resize panel |
| `SizeText` | Names and values of sizes, for the toolbar and resize panel |

- **Opening the menu.** We cancel `InputEvent.InteractionKeyMappingTriggered` for the use key when the player isn't targeting a frame, then open the screen. Cancelling it for the main hand stops the off hand too. This also stops the click from opening a chest behind the menu.
- **Detecting release.** Opening a screen clears held keys, so release is read from the screen's own `mouseReleased` and `keyReleased`. Create's `ValueSettingsScreen` does the same.
- **Repeated clicks.** The game fires the same event again every four ticks while the button is held, so everything after the first is ignored until release.
- **Main hand only.** The tool does nothing in the off hand.
- **Movement slowdown** while using an item is left on for welding. The mod removes it for the Hosegun in `LocalPlayerMixin`, so it can be removed here too if it feels bad.

## Crafting

Shaped, in `build_tool_shaped_crafting.json`:

| | | |
|---|---|---|
| Diamond | Precision Mechanism | Brass Ingot |
| Any button | Create Shaft | |

Its Ponder scene, `BuildToolPonders`, explains frames from start to finish. Each machine's chapter ends with it too.

## Related

- [[Buildables]]
- [[Radial Menu Framework]]
- [[HUD Toolbar]]
- [[Buildable Frame Models]]
