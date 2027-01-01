---
title: Radial Menu Framework
category: Framework
status: Partial
introduced: v0.5
recipe_type: n/a
related:
  - "[[Build Tool]]"
  - "[[Buildables]]"
tags:
  - framework
  - gui
  - client
  - planning
  - v0-5
---

A reusable, client-only framework for radial menus with **2, 4 or 8 segments**. The [[Build Tool]] is its first user, but it knows nothing about [[Buildables]], so any item, block or screen can use it.

It should feel lively without losing crisp pixel art. Most of this page is about getting both.

> [!info] Status
> Built and tested. The [[Build Tool]] uses it for its build menu. In a development build, `/rr_radial` opens [demos](#Demo).

## Style

The look is a cross between Satisfactory's build wheel and chunky pixel art, in the mod's brass and slate colours.

- **Wedges** are flat, dark and slightly see-through, with rounded corners, even gaps and a thin brass edge.
- **The highlighted wedge** fills with solid brass, loses its shading and pushes outwards. It is the only bright area, so the choice is obvious at a glance.
- **The hub** is a dark disc in a brass ring. An arrow inside the ring points at the highlighted entry. The menu's title sits above the entry's name, between two thin lines. With nothing highlighted it shows a cross, because letting go there cancels. `.centreLabel(...)` replaces the title at that point. The [[Build Tool]]'s menu says "Cancel", with the page number below the cross if there are several.
- **Small menus** have no room for text, so the highlighted entry's name goes underneath. In the `BRASS` theme, their hub holds a cog that turns to follow the cursor.
- **Numbers** on the inner edge show which key chooses each entry (medium and large).
- **A small triangle** on the outer edge marks an entry that opens another menu.

## Contexts

The same menu definition works in either context.

| | **Held** | **Fixed** |
|---|---|---|
| Opened by | Holding a key or mouse button | Any interaction, or as part of another screen |
| Choose | Release over a segment | Click a segment |
| Cancel | Release in the centre, or `Esc` | Click the centre or outside, or `Esc` |
| Stays open after choosing | No | Optional |
| Used for | [[Build Tool]] (build menu) | Machine GUIs, settings |

In both contexts, number keys `1`–`8` choose directly and scrolling moves the highlight.

**Quick taps.** If a held menu is released within 200 ms and the cursor hasn't left the centre, it stays open and behaves as a fixed menu. This stops a normal click from flashing the menu, and helps players who can't comfortably hold a button.

The game keeps running behind a radial menu, and the player stands still while it is open.

## Layout

Segments run clockwise from the top. Counts are fixed so that every shape can be hand-drawn.

| Count | Segment centres | Suits |
|---|---|---|
| 2 | left, right | Either/or choices |
| 4 | up, right, down, left | Short lists |
| 8 | every 45°, starting at up | Larger lists |

- A menu with fewer entries than segments leaves the rest **empty**: drawn dimmed and not selectable. Three entries use the 4-segment layout.
- Entries keep a fixed position. A disabled entry stays in place, so muscle memory works.

### Pages

A menu with nine or more entries is split into pages. Each page is an eight-segment wheel whose **left** and **right** segments turn the page, leaving six for entries.

| Entries | Wheel |
|---|---|
| 1–2 | 2 segments |
| 3–4 | 4 segments |
| 5–8 | 8 segments |
| 9 or more | Pages of 6, with 8 segments |

- Entries fill each page clockwise from the top, skipping left and right. The last page may have gaps.
- The last page leads back to the first, so both segments always do something. The title shows the page, such as "Build 1/2".
- **Clicking** left or right, or pressing their number keys (`7` and `3`), turns the page.
- **While held**, letting go is how you choose, so resting on left or right for 400 ms turns the page instead, and again every 900 ms. Letting go there leaves the menu open to be clicked.
- Turning a page only replaces the icons. The wedges and hub stay still.
- A menu always opens on its first page, so entries can be found without looking.

This needs nothing from whoever makes the menu: add every entry, and the layout and pages follow. Only a menu given a 2- or 4-segment `.layout(...)` refuses entries that don't fit.

## Selection

Selection depends on the cursor's **angle**, not on hitting the artwork.

- **Dead zone:** nothing is selected near the centre.
- **No outer limit:** a fast flick past the edge still selects.
- **Hysteresis:** the highlight changes only once the cursor is 4° past a boundary, so it doesn't flicker along an edge.
- **Fixed menus** embedded in a larger screen do have an outer limit, so they don't capture clicks meant for other widgets.

Releasing on a disabled entry cancels, with a dull click.

## API

```java
RadialMenuDefinition<BuildableDefinition> menu = RadialMenuDefinition.<BuildableDefinition>builder(session::begin)
    .title(Component.translatable("..."))   // about ten characters, only shown on large menus
    .size(RadialSize.LARGE)
    .entry(RadialEntry.of(cyclotron, cyclotron.displayName(), RadialIcon.sprite(cyclotronIcon, 32))
        .withDetail((graphics, font, ink) -> drawCost(graphics, font, ink, cyclotron))
        .enabledWhen(() -> true))
    // ...
    .build();

RadialMenus.openHeld(menu, mc.options.keyUse);   // held
RadialMenus.openFixed(menu);                     // fixed, as its own screen
addRenderableWidget(new RadialMenuWidget(menu, x, y)); // fixed, inside another screen
```

The builder picks the smallest layout that fits, unless `.layout(...)` sets one, and adds [pages](#Pages) for nine or more entries. `.stayOpen()` keeps a fixed menu open after choosing.

| Part | Responsibility | Touches rendering? |
|---|---|---|
| `RadialMenuDefinition`, `RadialEntry` | Immutable description of a menu | Icons only |
| `RadialMenuModel` | Angle → segment, dead zone, hysteresis, tap handling | No |
| `RadialPaging` | Which entry is in which segment of which page | No |
| `RadialAnimator` | Timelines for opening, hover, confirm and closing | No |
| `RadialMenuRenderer` | Draws a model and animator with a theme | Yes |
| `RadialMenuView` | One open menu: ties the model, animator and sounds together | Yes |
| `RadialMenuScreen` | Hosts held and fixed menus | Yes |
| `RadialMenuOverlay` | Plays the closing animation once the screen has gone | Yes |
| `RadialMenuWidget` | Hosts a fixed menu inside another screen | Yes |

Keeping the model and animator free of rendering means they can be tested without a client.

**Extension points**

- `RadialIcon`: a sprite, an item, or a custom draw callback. It is given two sizes, `iconSize` for flat icons and `modelSize` for 3D ones, both set in `RadialArt`. Flat icons need multiples of 16 to keep their pixels even; models can be any size.
- `RadialDetail`: draws anything below the highlighted entry's name. Large menus draw it in the hub, others underneath the menu.
- `RadialSidePanel`: a titled panel to the right of the menu, for anything too big for the hub. Add one with `.withSidePanel(...)`. The caller gives a title and the size of the contents and draws them, and the theme supplies the backing. It isn't moved to fit, so keep it narrow: at the default window size there are about 99 texels including the panel's 16 of margin, and less in 4:3 windows.
- `RadialTheme`: textures, colours, sounds and timings. `MINIMAL` is the default. `.theme(...)` picks another: `MINIMAL_SCHEMATIC` is the default in white and blue, and `BRASS` is more detailed. See [Art](#Art).
- `RadialInk`: the colours a theme writes in. Each theme has one for text on the hub and wedges, and one for text around the menu and on disabled wedges, because `MINIMAL_SCHEMATIC` is pale inside and needs dark text there. Details and side panels are given the one that suits what is behind them, so use its colours instead of fixed ones.
- `RadialSize`: `SMALL`, `MEDIUM` or `LARGE`.
- `RadialArt`: how a theme's files make up a menu of each size, with all its measurements.
- An entry can open another menu in place with `.opening(...)`. `Esc`, or clicking the centre, goes back one menu.

**Long names** go underneath the menu if they don't fit in the hub.

## Keeping pixels crisp

> [!important] The rule
> Every pixel of the artwork covers a whole number of screen pixels, and every sprite lands on a whole screen pixel, on every frame, including during animation.

1. **Whole-number scale.** Every menu uses the largest whole scale at which a large menu fits three quarters of the window, independent of the GUI Scale setting. Sharing one scale keeps small menus smaller than large ones. In small windows a large menu may fill more, so that text never drops to 1 pixel per texel while 2 would fit. A menu inside another screen uses that screen's scale instead.
2. **No rotated sprites.** Wedges are drawn for each direction they are used in. Mirroring and 90° turns are lossless, so few unique drawings are needed:

    | Layout | Unique wedges | Rest by |
    |---|---|---|
    | 2 | 1 | mirroring |
    | 4 | 1 | 90° turns |
    | 8 | 2 (straight and diagonal) | 90° turns |

    Lighting baked into a wedge would turn with it, so shading is a separate, unrotated layer.
3. **Motion snaps.** Easing is calculated smoothly, then rounded to whole screen pixels. At scale 4, that still allows four steps per texel, which looks smooth.
4. **No smooth scaling.** Growth is shown with hand-drawn frames or a change of whole scale, never by fractions of a pixel.
5. **Transparency is fine.** Fades don't blur pixels.

## Animation

| Moment | What happens | Time |
|---|---|---|
| **Open** | The hub appears, then wedges slide out from the centre, staggered clockwise, with a slight overshoot | 180 ms |
| **Icons** | Each rises into place just after its wedge | 80 ms |
| **Hover** | The wedge pushes outward 3 texels, brightens, and its icon lifts | 90 ms |
| **Move between** | The old wedge settles as the new one pushes out. The hub pointer steps round through 16 drawn directions. | 90 ms |
| **Confirm** | The chosen wedge flashes and pushes out, the others drop away | 140 ms |
| **Cancel** | Everything slides back to the hub | 100 ms |

- **Input never waits for animation.** Selection works from the first frame, so an experienced player can flick and release before the menu finishes opening.
- The action fires on release. The confirm animation plays over it.
- Animation uses real time, not ticks, so it is smooth at any frame rate.
- Sounds: a soft ratchet on opening, a tick per segment (pitched slightly by position), and a firm clunk on confirming. These use Create's existing sounds to start with.
- Items can't be drawn see-through, so item icons appear part-way through a fade.
- **Reduced motion:** `reduced_motion` in the client config replaces movement with short fades.

## Art

Every cell is a full canvas with the menu's centre in the middle, so artwork is drawn exactly where it appears on screen.

| File | Cells |
|---|---|
| `<size>_<count>.png` | Columns: normal, highlighted, disabled, empty. Rows: pointing up, and for 8 segments also up-right. |
| `<size>_<count>_shading.png` | Light and shadow for each segment, four to a row |
| `<size>_hub.png` | Hub, cross |
| `<size>_pointer.png` | Arrow at 0°, 22.5°, 45° and 67.5°, or for small `BRASS` menus a cog at 0°, 11.25°, 22.5° and 33.75° |
| `<size>_submenu.png` | Submenu mark pointing up, up-right |

### Minimal (default)

Hand-drawn in chunky pixels to match Create, in `textures/gui/radial/minimal/`. There is only a large set. Smaller menus use the same files with fewer texels to each pixel, so they keep all of its detail: a separate small set at the same resolution as the large one was too coarse to read.

| Texels per pixel | Small | Medium | Large | Canvas in pixels |
|---|---|---|---|---|
| Wedges, shading, hub | 2 | 3 | 4 | 56 |
| Cross (in the hub's file) | 1 | 1 | 2 | 56 |
| Pointer | 1 | 1 | 2 | 112 |
| Submenu mark | 1 | 1 | 1 | 224 |

The pointer and submenu mark are moved in or out by whole texels to sit against the ring and rim. Repainting a file changes every size at once.

| Texels | Small | Medium | Large |
|---|---|---|---|
| Canvas | 112 | 168 | 224 |
| Wedge, inner to outer radius | 28–52 | 42–78 | 56–104 |
| Flat icon | 16 | 16 | 32 |
| 3D model icon | 16 | 16 | 26 |

### Minimal Schematic

The same artwork as Minimal in the white and blue of Create's schematics, in `textures/gui/radial/minimal_schematic/`. The [[Build Tool]] uses it. The shapes, shading and measurements are Minimal's, so a change to the shape of one should be made to both. The highlighted wedge is a checkerboard of two close blues.

### Side panels

`textures/gui/sprites/radial/panel_schematic.png` and `panel_brass.png`, which `MINIMAL` and `BRASS` share. They are the same 16×32 drawing in two palettes. Minecraft stretches them as nine-slice sprites without scaling the edges. The top 14 rows are the title band and the line under it, so `RadialSidePanel` needs to change with them.

### Brass

The original, more detailed theme, with a set of files for each size at one texel per pixel. `python tools/generate_radial_menu_art.py` draws it into `textures/gui/radial/brass/`. Hand-drawn files can replace any of them, but running the script again overwrites them.

| Texels | Small | Medium | Large |
|---|---|---|---|
| Canvas | 104 | 152 | 224 |
| Wedge, inner to outer radius | 20–44 | 36–70 | 56–104 |
| Flat icon | 16 | 16 | 32 |
| 3D model icon | 16 | 16 | 26 |

Menu icons for the four buildables can be based on the blueprint images already in the Blockbench folder.

## Implementation notes

- **Held release:** opening any screen makes Minecraft release all held keys, so the framework can't ask whether the key is down. It listens for the screen's own release event and matches it against the key that opened it. It supports both mouse and keyboard bindings.
- **Missed release:** if the window loses focus while a menu is held, the menu cancels.
- **Cursor:** opening a screen centres the cursor, which puts it in the dead zone, as wanted.
- **HUD:** the crosshair is hidden while a menu is open. The background is not blurred, so the player can still see the world.
- **Narration:** the highlighted entry's label is sent to the narrator.

## Tests

`RadialMenuModel` and `RadialAnimator` are plain Java and run in the GameTest suite alongside everything else:

- Every angle maps to the right segment for 2, 4 and 8.
- Dead zone, hysteresis and wrap-around at the top.
- Quick tap stays open, slow release selects, centre release cancels.
- Disabled and empty segments are never chosen.
- From 9 to 40 entries, every entry is on exactly one page, and left and right always turn it.
- Turning a page moves nothing but the icons.
- Rounded positions are always whole screen pixels at scales 1–8.

They are in `RadialMenuGameTests`.

## Demo

`/rr_radial` only exists in development builds.

| Command | Shows |
|---|---|
| `/rr_radial open <two\|four\|eight> <small\|medium\|large>` | A fixed menu |
| `/rr_radial hold <layout> <size>` | From now on, holding right-click opens this menu |
| `/rr_radial entries <count>` | From now on, holding right-click opens a large menu with that many entries, to try layouts and pages |
| `/rr_radial hold off` | Gives right-click back |
| `/rr_radial gallery <size>` | All three layouts inside another screen |

## Related

- [[Build Tool]]
- [[Buildables]]
