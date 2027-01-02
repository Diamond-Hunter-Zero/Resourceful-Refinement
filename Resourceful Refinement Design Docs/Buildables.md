---
title: Buildables
category: Framework
status: Partial
introduced: v0.5
recipe_type: resourceful_refinement:buildable
related:
  - "[[Build Tool]]"
  - "[[Radial Menu Framework]]"
  - "[[Buildable Frame Models]]"
  - "[[Fluid Refinery]]"
  - "[[Fracking Pump]]"
  - "[[Drill Pylon]]"
  - "[[Cyclotron Forge]]"
tags:
  - framework
  - multiblock
  - planning
  - v0-5
---

**Buildables** are skeletal frames for large multiblocks. A player places a frame with the [[Build Tool]], then *welds* it into a working machine using items from their inventory. They replace the mod's four separate "stack the right blocks, then right-click" assembly routines with one shared system.

This page is the technical design for the core system: data, blocks, state changes and rollout. Three companion pages cover the rest:

- [[Build Tool]]: the item, placement preview, welding input and resize panel.
- [[Radial Menu Framework]]: the reusable radial UI.
- [[Buildable Frame Models]]: the modular frame art, the Blockbench pipeline and colliders.

> [!warning] Status
> All seven phases are built and tested. The four machines are placed with the [[Build Tool]], resized, welded, broken and rebuilt. Block-by-block assembly is gone. The design is agreed: decisions are marked **D1–D9** and collected under [Decisions](#Decisions).

## Goals

1. **One system, four machines.** The Fluid Refinery, Fracking Pylon, Drill Pylon and Cyclotron all use it, and adding a fifth means writing a definition, not a new assembly routine.
2. **Nothing is lost.** Every contributed item is always in exactly one place: the frame, the machine, a player, or the world.
3. **Co-operative.** Several players can weld one frame at once without duplicating or losing items.
4. **Procedural frames.** Frame models are split into sections that repeat to fit any allowed size.

**Out of scope for v0.5:** pulling items from anything but the player's inventory, automated welding (Deployers), and moving frames on contraptions.

## Terms

| Term | Meaning |
|---|---|
| **Definition** | The registered description of a buildable: layout, sizing, site rule and machine hooks. |
| **Frame** | The placed, unfinished structure. |
| **Assembly** | The finished machine: controller plus proxies, as today. |
| **Section** | A slice of the layout along an axis. Either *fixed* or *repeated*. |
| **Size** | How many times the repeated sections repeat, per axis. Not a block count. |
| **Ledger** | The exact item stacks contributed so far. |
| **Core** | The frame block at the position the controller will occupy. |

## Lifecycle

```mermaid
stateDiagram-v2
    [*] --> Preview: Build Tool selection
    Preview --> Frame: confirm, if there is room
    Frame --> Frame: weld, or resize
    Frame --> Assembly: weld cycle with nothing missing
    Assembly --> Frame: any block broken, space is free
    Assembly --> [*]: any block broken, space is blocked (drops items)
    Frame --> [*]: any block broken (drops items)
```

| Event | Result |
|---|---|
| Frame block broken | The whole frame disappears. Contributed items go to the breaking player's inventory, with overflow dropped in the world. A player in Creative gets nothing back, and the items are gone. With no player involved, everything drops in the world. The frame itself drops nothing. |
| Assembly block broken, by any means | The whole assembly becomes a frame of the same size and facing, pre-filled with its ledger. |
| Assembly broken but a frame can't be placed | The assembly is removed and its ledger drops as items. This happens when the broken position is immediately filled by another block, such as with `/setblock` or `/fill`. |
| Frame resized | Requirements are recalculated. The ledger is untouched, so progress may rise or fall. |
| Weld completes with excess items | The assembly is placed and the excess is returned to that player, or dropped. |

### Progress

> `progress = satisfied / required`, where `satisfied` is the sum of `min(contributed, needed)` over each ingredient.

This is the literal share of items supplied. Excess items never count towards it, so a shrunken frame reads 100% but still needs one weld cycle to finish.

## Sizing

| Mode | Resizable axes | v0.5 user |
|---|---|---|
| `STATIC` | none | Drill Pylon |
| `HORIZONTAL` | depth (away from the front) | Cyclotron |
| `VERTICAL` | height | Fluid Refinery, Fracking Pylon |
| `VOLUME` | width, height, depth | none yet (**D9**) |

Each resizable axis has its own `min` and `max`, relative to the buildable's front. Structures always grow **away from the controller**, so resizing a placed frame never moves its core.

### The four definitions

These counts come from the current validators in code. Default costs match what players pay today (**D2**).

| | Fluid Refinery | Fracking Pylon | Drill Pylon | Cyclotron |
|---|---|---|---|---|
| Mode | `VERTICAL` | `VERTICAL` | `STATIC` | `HORIZONTAL` |
| Size `n` | 1–6 middle layers | 1–4 ring layers | – | 1–14 coils |
| Overall size | 3–8 blocks tall | 6–12 blocks tall | 5×5×5 | 3–16 blocks long |
| Controller | `refinery_access_port` | `fracking_pump_outlet` | `drill_pylon_head` | `cyclotron_controller` |
| Total items | `18 + 9n` (27–72) | `4 + 10n` (14–44) | 48 | `18 + 8n` (26–130) |
| Must stand on | anything | geyser | Crystal Fissure Bud | anything |

**Site rule (D7).** The Fracking Pylon and Drill Pylon follow the same rule: the block they depend on must be directly below the controller.

| Moment | If the dependency is missing |
|---|---|
| Placing a frame | Refused |
| Welding | Items can still be added, but the last weld won't complete the machine |
| Finished machine | Stays assembled but idles, as today |

A Fracking Pylon accepts a Geyser Block, or any other block a loaded fracking recipe uses as its `source_block`. Geysers are the only one the mod ships, but datapacks can add more. Pylons built before v0.5 never had to stand on one, so one built elsewhere can't be rebuilt from its frame until there is a geyser below it.

**Cost breakdown**, including the controller item:

| Buildable | Fixed | Per unit of size |
|---|---|---|
| Fluid Refinery | 1 Access Port, 4 Empty Blaze Burner, 4 Copper Casing, 4 glass, 1 Blender Blade, 2 Fluid Tank, 2 Item Vault | 8 glass, 1 Blender Blade |
| Fracking Pylon | 1 Outlet, 2 Brass Casing, 1 Andesite Alloy Block | 2 Metal Girder, 8 Industrial Iron Block |
| Drill Pylon | 1 Drill Pylon Head, 3 Gearbox, 24 Brass Casing, 20 Metal Girder | – |
| Cyclotron | 1 Controller, 13 Durasteel Plating, 2 Item Vault, 2 Fluid Tank | 8 Heavy Plate Shielding |

The Refinery accepts lit Blaze Burners as well as empty ones, through the item tag `refinery_burners`. Whichever was used comes back.

## Defining a buildable

### Resize functionality

A resizable definition can say what a larger size does for the machine. The [[Build Tool]] shows it beside its toolbar while placing one, and beside the resize panel of a placed frame.

```java
.resizeFunctionality(new ResizeFunctionality(nameKey, formatKey, base, increase))
```

| Field | Meaning |
|---|---|
| `nameKey` | Lang key of the property, such as "Efficiency" |
| `formatKey` | Lang key that turns the value into text, such as `%s%%` |
| `base` | The value at the smallest size |
| `increase` | Added for every step up in size, on any axis |

| Buildable | Property | Smallest | Per step | Largest |
|---|---|---|---|---|
| Fluid Refinery | Efficiency | 75% | +25% | 200% |
| Fracking Pylon | Efficiency | 100% | +25% | 175% |
| Cyclotron | Coil Length | 1 | +1 | 14 |

It is optional, and only describes the machine. The Refinery's and Fracking Pylon's numbers are constants on their controllers, which the machines use too, so the two can't disagree. Efficiency is compared with the processing time a recipe lists. A definition with only one size can't have this.

> [!info] Adding buildables from other mods
> Register a `BuildableDefinition` under `ModBuildables.REGISTRY_KEY`, and add a `buildable` cost recipe. The [[Build Tool]]'s menu, JEI and `/rrbuildable` then list it by themselves. A frame model, a `BuildableVisual` for the hologram and icon, and lang entries are optional, but without a frame model its frames are invisible.
>
> A datapack alone can change what a buildable costs, but can't add one. A definition needs code: its `BuildableAssembler` turns the frame into a working machine.

A definition has two halves. Code owns the **structure**, because it has to agree with the machine's logic. Data owns the **cost**, so it can be rebalanced and overridden by packs.

### Structure (code)

Definitions live in a custom NeoForge registry, `resourceful_refinement:buildable`, so addons can register their own.

```java
public static final DeferredHolder<BuildableDefinition, BuildableDefinition> CYCLOTRON_FORGE = BUILDABLES.register("cyclotron_forge",
    () -> BuildableDefinition.builder(BuildableSizing.horizontal(1, 14), BuildableLayout.along(BuildAxis.DEPTH)
        .fixed("output_cap", slice("PPP", "PAP", "PPP"))
        .repeated("coil",    slice("SSS", "S.S", "SSS"))
        .fixed("input_cap",  slice("VPV", "PKP", "TPT"))
        .key('A', CellKind.CONTROLLER)
        .key('K', CellKind.KINETIC)
        .key('.', CellKind.CLEARANCE)
        .key('P', CellKind.PROXY)      // and so on for S, V and T
        .build()).build());
```

All four live in `ModBuildables`. Their IDs are `fluid_refinery`, `fracking_pump`, `drill_pylon` and `cyclotron_forge`.

**How slices are drawn.** Columns run along +X. Rows run front to back when slices stack upwards, and top to bottom when they stack backwards. A space is not part of the buildable. Mistakes such as an undefined symbol, a missing controller, or a repeated section that would move the controller fail at startup.

**Optional parts.** The Drill Pylon uses all three:

| Part | Purpose | If left out |
|---|---|---|
| `.site(...)` | The site rule, usually `BuildableSite.above(...)` | Can stand anywhere |
| `.frameShape(...)` | What can be aimed at and what is solid, per cell | Full blocks |
| `.assembler(...)` | The [machine hooks](#Machine%20hooks%20(code)) | Frames can't be placed |

**Cells.** A layout turns a size into a list of cells. This one list drives placement checks, frame blocks, colliders and proxies, so they can't disagree.

| Cell kind | Must be free to place | Frame block | Assembly block |
|---|---|---|---|
| `CONTROLLER` | yes | core | controller |
| `PROXY` / `KINETIC` | yes | part | proxy / kinetic proxy |
| `CLEARANCE` | yes | none | none |

`CLEARANCE` covers space that must be empty but holds no block: the Cyclotron's coil bore and the 3×3 around the Drill Pylon's bit. The Drill Pylon's is new: today's assembly doesn't check that space.

**Repeats aren't always one block thick.** Each ring layer on a Fracking Pylon also adds two pole blocks, and the ring sits on the *top* half. That is expressed as two repeated sections driven by the same size:

`base (3) → bare pole × n → ringed pole × n → cap (1)`

**Local space.** +X is right (`front.getClockWise()`), +Y is up, and +Z runs back from the front, with the controller at the origin. This matches the existing `RefineryStructureHelper.toWorldPos` and `CyclotronControllerBlockEntity.slicePos`.

**`VOLUME`** splits every axis into start, middle and end. That gives 27 regions (corners, edges, faces, interior), of which only the middles repeat.

### Machine hooks (code)

```java
public interface BuildableAssembler {
    BlockState controllerState(BuildableContext ctx);
    BlockState proxyState(BuildableContext ctx, BuildableCell cell);
    void bindProxy(BuildableContext ctx, BuildableCell cell, BlockEntity proxy);

    /** All blocks exist. Set size and capacities, register with GLARE, and so on. */
    void onAssembled(BuildableContext ctx, BlockEntity controller, CompoundTag remains);

    /** Shut the machine down. Returns items to drop and state for the frame to keep. */
    MachineRemains dismantle(BuildableContext ctx, BlockEntity controller);
}
```

Machines keep the controllers, proxies, recipes and renderers they had before v0.5. This interface is the only way to assemble one.

**Porting a machine** takes four changes. `content/drill_pylon` is the example to copy:

1. Write its `BuildableAssembler` and add it to the definition.
2. In `onRemove` of the controller and every proxy, call `prepareBreak` first, then `super.onRemove`, then run what `prepareBreak` returned. The frame can only be placed once the broken block's own block entity is gone.
3. Override the controller's `getDrops` to return nothing while assembled (edge case 1).
4. Describe a manually assembled machine as a `BuildableInstance`, so that breaking one still returns what it was built from.

Client-only behaviour is registered separately, in `BuildableVisuals`, so that no client class is reachable from a server. Extract the machine's static model into a `BuildableVisual` there, as `DrillPylonVisual` does, to give it a hologram and menu icon.

### Cost (data)

Costs are a recipe type, `resourceful_refinement:buildable`. That gives us syncing, datapack overrides and a JEI category using patterns the mod already has.

```json
{
  "type": "resourceful_refinement:buildable",
  "buildable": "resourceful_refinement:cyclotron_forge",
  "base": [
    { "item": "resourceful_refinement:cyclotron_controller", "count": 1 },
    { "item": "resourceful_refinement:durasteel_plating", "count": 13 },
    { "item": "create:item_vault", "count": 2 },
    { "item": "create:fluid_tank", "count": 2 }
  ],
  "per_unit": [
    { "item": "resourceful_refinement:heavy_plate_shielding", "count": 8 }
  ]
}
```

- Order only affects how the list is displayed. It has no effect on welding.
- `per_unit` multiplies by size. `VOLUME` will need a cost per region instead, which will be added with the first machine that uses it.
- An ingredient listed in both `base` and `per_unit` is merged into one entry.
- Entries may use tags. The refinery's glass uses `resourceful_refinement:refinery_glass`, which covers everything the refinery accepts today, including Create's windows. Two entries in one recipe must not accept the same item, and the loader logs an error if they do.
- A definition with no valid recipe is hidden from the build menu.

## Runtime design

### Blocks

Two blocks serve every buildable:

| Block | Role |
|---|---|
| `buildable_frame_core` | Sits where the controller will go. Its block entity holds the definition, size, front, ledger and remains. It also renders the whole frame. |
| `buildable_frame_part` | Fills every other solid cell. Stores only its **relative** offset to the core and forwards everything there. |

Both are `PushReaction.BLOCK`, have no loot table and are pickaxe-mineable. They also register a Create `MovementAllowedCheck` returning `FAIL`, as assembled Drill Pylons do. A part that can't find its core removes itself. Both blocks share one class, `BuildableFrameBlock`.

### Ledger

The ledger stores real `ItemStack`s, not counts, so a player who contributed Tinted Glass gets Tinted Glass back. Stacks are matched to requirements when needed rather than saved against an ingredient index, so a changed recipe can't corrupt a frame.

While assembled, the ledger, definition ID, size and front live in a NeoForge **data attachment** on the controller block entity. No machine has to add NBT fields for it. The client doesn't need this data, so attachment syncing is not used.

### Weld cycle

Welding runs on the server from the tool's use tick (see [[Build Tool]]). Each cycle:

1. Wait out the interval, 8 ticks by default (**D8**). Looking away or changing target restarts it. Stop here if the player hasn't done the research that locks the buildable's recipe, see [[Research System#Buildables]].
2. Go through the player's inventory in slot order (hotbar, main inventory, then off hand) and stop at the first item the frame still needs. Move **one** of it into the ledger.
3. If nothing is missing any more and the site rule is met, complete the assembly.

There is no build queue. Ingredients can go in in any order, and players can steer it by arranging their inventory.

A player carrying nothing useful is refused, unless the frame already has everything it needs. This one rule also covers rebuilding a broken machine and finishing a shrunken frame: nothing is missing, so the first cycle completes it at no cost.

Step 2 happens inside a single server tick, so concurrent welders simply take turns. No locking or reservation is needed, and each extra player adds their full rate.

| At 8 ticks per item | Smallest | Largest |
|---|---|---|
| Fracking Pylon | 6 s | 18 s |
| Fluid Refinery | 11 s | 29 s |
| Drill Pylon | 19 s | 19 s |
| Cyclotron | 10 s | 52 s |

### Transitions

`BuildableTransitions` is the only class allowed to swap between frame and assembly. Every swap runs in two phases:

1. **Write.** Set all blocks with neighbour updates suppressed, then fill in block entity data.
2. **Announce.** Invalidate capabilities and update neighbours.

The machine hooks run between the two, so neighbours only ever see a machine that is already running.

Pipes, shafts and GLARE transceivers therefore never see a half-built machine. A re-entrancy guard makes the `onRemove` calls caused by our own swap do nothing.

**Breaking** is caught in `onRemove` of controllers and proxies, which is where disassembly is caught today and which covers players, explosions, commands and other mods. If the incoming state is air or fluid, and the rest of the machine is still in place, the frame takes the space. Otherwise the ledger drops.

### Machine contents

> [!bug] Existing behaviour
> From reading the code, none of the four machines drop their contents, so breaking a controller appears to delete the items and fluids inside it. This still needs confirming in-game.

On conversion to a frame:

- **Items** in the machine's inventories drop immediately.
- **Fluids** are kept in the frame as `remains` and restored on rebuild, clamped to the new tank size. Destroying the frame voids them (**D4**).
- **Progress** on a recipe is discarded.

### Networking

| Payload | Direction | Server checks |
|---|---|---|
| `PlaceBuildableFramePayload` | C→S | Holding the tool, definition exists, size in range, in reach, chunks loaded, inside build height and world border, site rule, all cells free, build permission |
| `ResizeBuildableFramePayload` | C→S | Core exists and is in reach, size in range, new cells free, build permission |
| `BuildableTransitionFxPayload` | S→C | – (sound, sparks and flash when a frame completes or a machine breaks) |

`ServerPayloadGuard` measures 8 blocks to a block's centre, which is too short for a 16-long structure. Buildables measure to the nearest point of the structure's bounds instead. Build permission fires `BlockEvent.EntityMultiPlaceEvent`, so claim mods work. If one cancels it, every replaced block is put back.

The definition, size, front and controller position travel together as a `BuildablePlacement`, which the client's preview, the payload and the server all use. Its `findProblem` is the single check for whether a structure fits, so the preview and server can only disagree if the world has changed.

The core's normal block entity sync carries the contributed amount of each ingredient. The weld progress bar and the goggles panel (see [[Build Tool#Goggles panel]]) both read from it.

## Edge cases

These are the ones most likely to cause duplication or loss. Each gets a test.

| # | Case | Handling |
|---|---|---|
| 1 | **Explosion on an assembled controller.** Vanilla rolls loot *before* removing the block, so the controller would drop **and** be refunded in the frame. `Level.destroyBlock` does the same, which affects Create's drills. | Controllers return no drops while assembled. |
| 2 | **One explosion hits many blocks.** The first hit makes a frame and the second would destroy it. | A frame ignores damage during the tick it was created. |
| 3 | **Creative or held mining** breaks the machine, then immediately breaks the new frame. | Player damage is ignored for 10 ticks after conversion. The block is sent to the client again afterwards, because a client that predicted the break has already thrown away its data. |
| 4 | **Structure spans chunks.** | Transitions load the chunks they need. The largest structure is 16 blocks, so this is at most a few. |
| 5 | **Entity inside the frame** when it completes. | It is moved to the nearest free space outside. |
| 6 | **Schematics** copy a filled frame. | Frame blocks stay out of Create's `safe_nbt` tag, so printed copies have no ledger and remove themselves. |
| 7 | **Recipe changes** between sessions. | Ledger is re-matched: newly missing items lower progress, surplus is returned on completion. |
| 8 | **Definition removed** (addon uninstalled). | The core keeps its ledger, shows as "Unknown frame" and drops its items when broken. |
| 9 | **Resize while someone welds.** | Both run on the server thread. The next cycle uses the new size. |
| 10 | **Free scaffolding.** Frames cost nothing, so they could be used as instant bridges. | Accepted: frames are always solid (**D3**). An empty frame breaks instantly, and needs a clear space the size of the whole machine. |
| 11 | **Geyser or bud removed** under a frame. | The frame keeps its items and won't complete until the block is back. Breaking the frame returns everything. |
| 12 | **Holding the button as the last weld lands** would count as a new click on the finished machine and open its screen. | The tool stays in use until the button is released. |
| 13 | **Carry On** picks a block up together with its data, which would copy the ledger. | Frame blocks, controllers and proxies are on its blacklist. |

## Existing worlds

- **Assembled machines keep working.** They load as today, without a ledger.
- **First break of a legacy machine** builds its ledger from the original block states the proxies already store. Anything unreadable falls back to the recipe cost, so owners get back what they built with.
- **Fracking Pumps built without a geyser** keep standing. If one is broken, its frame can't be completed there, but breaking the frame returns the items.
- **Unassembled block stacks** stay as ordinary blocks to be picked up. They no longer assemble (**D1**). Right-clicking a controller with an empty hand shows a hint to use the Build Tool. Holding anything else, the click works as on any other block.
- **The Drill Pylon Head** keeps its standalone 3×3 drill behaviour, including on contraptions.

## Configuration

New `Buildables` section in `ServerConfig`:

| Key | Default | Meaning |
|---|---|---|
| `weld_interval` | 8 | Ticks per welded item |
| `placement_reach` | 32 | Maximum distance to aim at a block or place a frame |
| `conversion_grace` | 10 | Ticks a new frame ignores player damage |

## JEI

The *Buildables* category makes one page for every registered definition that has a cost recipe, including those from other mods.

| Part | Comes from |
|---|---|
| **Core** | The recipe's `base`: what every size needs |
| **Per Size** | The recipe's `per_unit`: added for **each** unit of size, including the first. Left out for buildables with one size |
| Picture and size range | The definition's visual and sizing |
| Dark plate at the bottom | The definition's site rule, such as "Needs a Geyser below" |

- Hovering over the machine lists its size range and [[#Resize functionality|resize functionality]].
- The Build Tool is the category's catalyst, so looking up uses of the tool, or of any part, leads there.
- Pages are as tall as the largest cost needs, six slots to a row, so longer costs still fit.
- The artwork is `textures/gui/jei/jei_buildable_backdrop.png`: the machine's frame at the top, and the label plates from y = 128 down.

## Commands

Operators can place a frame without the [[Build Tool]]:

`/rrbuildable place <buildable> [size] [controller position]`

Without a position, the controller goes on top of the block being looked at. The front faces whoever runs the command.

## Package layout

```
content/buildable/
├── BuildableDefinition, BuildableSizing, BuildableSize, BuildableSite,
│   BuildableInstance, BuildablePlacement, BuildableContext, BuildableCommands
├── layout/      BuildableLayout, SectionedLayout, VolumeLayout, BuildableCell
├── frame/       BuildableFrameBlock, BuildableFrameCoreBlockEntity, BuildableFramePartBlockEntity, BuildableLedger
├── assembly/    BuildableAssembler, BuildableTransitions, BuildableWelding, LegacyMachines, MachineRemains, TankRemains
├── recipe/      BuildableRecipe, BuildableCosts, BuildableRecipeCategory
├── tool/        BuildToolItem, BuildToolPlacement, BuildPreviewSession
└── client/      input, menus, hologram, goggles panel, weld bar, resize panel frame renderer
client/gui/radial/                      # Radial Menu Framework, no dependency on buildables
client/gui/toolbar/                     # HUD Toolbar, no dependency on buildables
content/<machine>/<Machine>Assembler    # One per machine
```

## Implementation plan

Each phase ends playable and tested. Placeholder art was used until phase 6.

| Phase | Delivers | Done when |
|---|---|---|
| **1. Core model** ✅ | Registry, sizing, layouts, ledger, cost recipe | GameTests confirm every machine's cells and costs match the current validators at every size |
| **2. Frames and transitions** ✅ | Frame blocks, `BuildableTransitions`, basic welding, **Drill Pylon** ported | Place by command, weld, break, rebuild and destroy with item counts conserved |
| **3. Radial menu** ✅ | [[Radial Menu Framework]] with 2, 4 and 8 segments, held and fixed | A demo screen shows all three layouts crisp at several window sizes |
| **4. Build Tool** ✅ | Selection, hologram, placement and adjustment, weld progress bar, goggles panel | Drill Pylon can be built in survival from start to finish |
| **5. Sizing** ✅ | **Refinery**, **Fracking Pylon** and **Cyclotron** ported, preview resizing, resize panel | All four machines work at minimum and maximum size |
| **6. Frame art** ✅ | [[Buildable Frame Models]], colliders, weld effects | Placeholder frames are gone |
| **7. Switch-over** ✅ | Manual assembly removed, Ponders rewritten, JEI, lang, recipe for the tool, vault pages updated | No references to the old assembly remain |

The Drill Pylon goes first because it has no sizing, yet covers site rules, GLARE and shaped colliders. Phase 3 is independent of 1 and 2.

## Test plan

GameTests, in the mod's existing style. New classes must be added to the list in `generateGameTestStructures` in `build.gradle`.

- **Layout:** cell count, bounds and uniqueness for every definition at every size and all four facings. `VOLUME` is covered by a test-only definition.
- **Conservation:** for each machine, at minimum and maximum size, total items (player + frame + world) are the same before and after weld, break, rebuild and destroy.
- **Break routes:** player, creative, explosion, `/setblock`, `destroyBlock` with drops.
- **Weld order:** items are taken in inventory slot order, whatever order the recipe lists them in. Items the frame has enough of are skipped.
- **Site rule:** for both pylons, placement and completion are refused without the block below, and completion works once it is restored.
- **Concurrency:** two players welding the last missing item. Exactly one is consumed.
- **Resize:** grow into an obstruction is refused. Shrink returns excess on completion only.
- **Legacy:** a machine without a ledger converts to a correctly filled frame.
- **Payloads:** out of reach, out of range and obstructed requests change nothing.

Phase 1 tests are in `BuildableGameTests`, phase 2 tests in `BuildableFrameGameTests`, phase 4 tests in `BuildToolGameTests`, and phase 5 and 6 tests in `BuildableSizingGameTests`. Tests read costs from the recipes, so rebalancing them breaks nothing as long as each still includes the controller once. Other tests that need a finished machine call `BuildableFrameGameTests.build`, and `buildLegacy` recreates one from an older save. Until phase 7, tests compared every welded machine with one assembled by the old code, at both ends of its size range and in all four directions. Rendering and UI are checked by hand in the client.

## Decisions

All agreed on 2026-12-22.

| # | Question | Decision |
|---|---|---|
| **D1** | Does manual block-by-block assembly go away? | Yes. Removed in phase 7, once all four machines were ported. |
| **D2** | What do buildables cost? | The same blocks as today, including the crafted controller item. |
| **D3** | How do we stop free frames being used as scaffolding? | We don't. Frames are solid from placement. Frames that could be walked through until the first weld were confusing, and let players see inside the models. Empty frames still break instantly. |
| **D4** | What happens to fluids when a machine breaks? | Kept through a rebuild, lost if the frame is destroyed. |
| **D5** | Right-click both welds and opens the resize panel. How are they told apart? | Holding the Build Tool welds. An empty hand, or sneaking with the tool, opens the panel. |
| **D6** | Size limits? | Same as today for all four. |
| **D7** | Must a Fracking Pylon stand on a geyser? | Yes. It follows the same rule as the Drill Pylon and its Crystal Fissure Bud. |
| **D8** | Weld speed? | 8 ticks per item, configurable. |
| **D9** | `VOLUME` has no machine in v0.5. How far do we build it? | Layout logic and tests only. Its frame art waits for a real machine. |

## Related

- [[Build Tool]]
- [[Radial Menu Framework]]
- [[Buildable Frame Models]]
- [[Codebase Overview]]
- [[Primary Design Doc]]
