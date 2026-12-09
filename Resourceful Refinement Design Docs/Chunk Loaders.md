---
title: Chunk Loaders
category: Machine
status: Implemented
introduced: v0.4
recipe_type: n/a
related:
  - "[[GLARE Networks]]"
  - "[[GLARE  Lux Transceiver]]"
  - "[[Fuel Tank]]"
  - "[[Plunger]]"
  - "[[PUG & Launch Pads]]"
tags:
  - machine
  - kinetic
  - glare
  - fuel
  - chunk-loading
---

The **Basic Chunk Loader** and **Advanced Chunk Loader** keep a square of chunks around themselves loaded and
ticking while they run. Both tiers need **64 RPM** on their bottom face. The Basic loader also burns
[[Fluid Properties|Carborax]] fuel, and the Advanced loader draws **1 Lux** from a [[GLARE Networks|GLARE
network]]. The two blocks share one block entity, one model and one documentation page. They differ in upkeep,
area and texture.

**IDs:** `basic_chunk_loader`, `advanced_chunk_loader` (shared block entity `chunk_loader`)

## Gameplay Role

They keep remote factories running without a player nearby: farms, processing lines, or the far end of a GLARE
or [[PUG & Launch Pads|PUG]] route. The Basic loader is the early, self-contained option: a fuel line or a
[[Fuel Tank]] keeps it going. The Advanced loader covers more chunks and needs no fuel, but it has to sit on an
online GLARE network.

## Construction & Placement

A single block, **fully directional** (six-way). Its `FACING` is its **local top**. It places like any Create
directional kinetic block, so placing it against a shaft points the top away from that shaft.

| Face | Basic | Advanced |
|---|---|---|
| Local bottom | Kinetic input (shaft) | Kinetic input (shaft) |
| Local top | Fluid input port | Lux Socket (seat a [[GLARE  Lux Transceiver]]) |
| Sides | — | — |

Rotation is **not** passed through to the top face.

## Inputs & Upkeep

| | Basic Chunk Loader | Advanced Chunk Loader |
|---|---|---|
| Speed | ≥ 64 RPM | ≥ 64 RPM |
| Stress impact | 12 su/RPM | 16 su/RPM |
| Upkeep | 1 mB Carborax fuel per 2 s | 1 Lux allocation |
| Internal tank | 1000 mB, `#resourceful_refinement:carborax_fuel` only | — |
| Default area | 3×3 chunks (radius 1) | 5×5 chunks (radius 2) |

- **Basic fuel:** any fluid in the `carborax_fuel` tag. That tag is shared with the Launchpad, so all
  carborax-group fuels count. The tank can be filled with pipes on the top face, or by a placed [[Fuel Tank]]
  against the top face. Players can also use a bucket (or any fluid container item) on the block. A [[Plunger]]
  empties it.
- **Advanced Lux:** the loader becomes a GLARE receiver node that allocates 1 Lux while chunk loaders are enabled,
  whether or not it is spinning. It cannot be linked directly: it joins a network only through a Lux Transceiver
  seated on its top face.

## Operation

Every tick the loader works out its status, in this order:

1. **Disabled.** `chunk_loaders_enabled` is off.
2. **Needs speed.** Less than 64 RPM on the input shaft.
3. **Overstressed.** The kinetic network is overstressed.
4. **No fuel** (Basic). Burning works in 2-second units: when the last unit runs out, the loader drains 1 mB
   to start the next one. Fuel is only burned while 1–3 pass.
5. **No Lux** (Advanced). Its GLARE node must be on a network that is online, not overloaded, and has enough
   capacity.
6. **Operational.**

While **operational**, the loader holds a NeoForge ticking ticket (`resourceful_refinement:chunk_loaders`) on
every chunk within its radius. That is a (2r+1)×(2r+1) square centred on the loader's own chunk. As soon as it
stops being operational, it releases them all. Breaking the block also releases them.

Tickets survive a server restart, so a loader keeps its area loaded and resumes without a player visiting. On
world load, the ticket validator drops every loader ticket if chunk loaders are disabled. It also drops tickets
beyond the maximum configurable radius. Each loader re-checks its tickets on its first tick after loading.

## Area Preview

Right-click a loader with an **empty hand** to outline its area for **10 seconds**, using Create's outliner:

- **Blue:** the loaded chunk square, from the bottom to the top of the world.
- **Gold:** the same chunk columns, limited to 8 blocks below and 8 blocks above the loader.

Showing the preview also plays a soft amethyst chime and a small burst of end-rod sparks around the loader, heard and seen only by the player who clicked.

If chunk loading is disabled on the server, the action bar says so instead.

## Configuration

Server config, `Chunk Loaders` section:

| Key | Default | Range | Effect |
|---|---|---|---|
| `chunk_loaders_enabled` | `true` | — | Master switch. When off, loaders never run, burn nothing, allocate no Lux, and their item tooltips say chunk loading is disabled. |
| `basic_chunk_loader_radius` | `1` | 0–8 | Basic loader radius in chunks (1 = 3×3). |
| `advanced_chunk_loader_radius` | `2` | 0–8 | Advanced loader radius in chunks (2 = 5×5). |

Changes made while the server is running apply on each loader's next tick. A loader whose chunk is already
unloaded only picks up a change once its chunk loads again.

## Recipes

None yet.

## Rendering

Both tiers use one entity-style model (`ChunkLoaderModel`, from `basic_chunk_loader.bbmodel`) drawn by a block
entity renderer. The textures are `textures/block/chunk_loader/basic_chunk_loader.png` and
`textures/block/chunk_loader/advanced_chunk_loader.png`. While the loader is operational:

- the `segment_shaft` bone turns at a fixed, slow rate (one turn per 18 s) whatever the input RPM;
- the `weights_a` and `weights_b` bones bob 1.5 px up and down, half a cycle apart (one cycle per 4 s).

When the loader stops, the animation holds its pose. The item form renders the same model at rest through a
BEWLR.

## Tooltips

- **Item:** the configured area, the 64 RPM requirement, the tier's upkeep, and the area-preview hint. If the
  synced server config disables chunk loaders, it shows a single red "Chunk loading is disabled on this server"
  line instead.
- **Goggles:** stress impact, tier name, status, area, and either the fuel tank's contents (Basic) or the Lux
  allocation and network status (Advanced).

## Implementation

- **Package:** `content/chunk_loader`.
- **`ChunkLoaderTier`:** `BASIC` / `ADVANCED`. Holds the config-driven radius, the texture, and which upkeep the
  tier uses.
- **`ChunkLoaderBlock`:** extends Create `DirectionalKineticBlock`, implements `IBE`. Each block instance holds
  its tier, and its codec includes the tier.
  - `hasShaftTowards` only for `FACING.getOpposite()`.
  - Render shape `ENTITYBLOCK_ANIMATED`.
  - `useWithoutItem` runs the client area preview.
  - `onRemove` unregisters the Advanced tier's GLARE node.
- **`ChunkLoaderBlockEntity`:** extends `KineticBlockEntity`, implements `IGlareNode`, `IGlareReceiver`,
  `LuxSocket`, `GlareNetworkSnapshotProvider`.
  - Only the Advanced tier registers with `GlareService`.
  - The fluid capability (`getFluidHandler`) is only returned for the Basic tier, on the top face (or `null` side).
  - `ticketRadius` is saved (server side) so tickets can be moved or released exactly.
  - `remove()` releases tickets on block removal.
- **`ChunkLoaderTickets`:** the ticket controller, its world-load validator, and the `moveArea` / `forceArea`
  helpers. `isEnabled()` (server logic) and `isKnownDisabled()` (tooltips and preview) read the config.
- **`ChunkLoaderAreaPreview`:** client-only outliner boxes.
- **Client:** `ChunkLoaderRenderer`, `ChunkLoaderModel`, `ChunkLoaderItem` + `ChunkLoaderItemRenderer`.
- **Registration:**
  - `ModBlocks`, `ModItems`, `ModBlockEntities.CHUNK_LOADER_BE` (valid for both blocks).
  - `ModStressValues` (12 / 16).
  - In `ResourcefulRefinementMain`: the fluid capability, the BER, the layer definition, and the ticket
    controller.
- **Tests:** `ChunkLoaderGameTests` covers:
  - the face ports;
  - fuel validation;
  - a fuelled loader running at 64 RPM and holding its tickets;
  - an empty, slow, or unlinked loader staying stopped with no tickets.
