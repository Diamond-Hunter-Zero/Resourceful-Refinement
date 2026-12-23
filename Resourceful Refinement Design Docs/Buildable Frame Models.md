---
title: Buildable Frame Models
category: Framework
status: Implemented
introduced: v0.5
recipe_type: n/a
related:
  - "[[Buildables]]"
  - "[[Build Tool]]"
tags:
  - framework
  - rendering
  - art
  - v0-5
---

How [[Buildables]] frames look, how they are made, and which parts of them are solid.

The aim is the feel of Space Engineers: a bare steel skeleton that is clad piece by piece as it is welded, then becomes the finished machine.

> [!note] Status
> The second art pass for all four machines is in the game, with ports added. It is open to change: see [Changing the art](#Changing%20the%20art).

## Rules

1. **The outline never changes.** Every silhouette and edge beam is part of the skeleton, so it is there from the moment the frame is placed. Cladding only fills the gaps between beams.
2. **What you see is what you can hit.** The skeleton matches the frame's target outline. The Fracking Pylon and Drill Pylon have custom shapes for this. See [Shapes](#Shapes).
3. **Solid machines look solid.** A dark steel lining sits behind the beams, so a bare frame reads as an object and its far side adds no noise. The exception is anything that is glass on the finished machine: the Fluid Refinery is an open tank above its base.
4. **It looks like its machine.** Each frame follows the finished model's proportions, not its blocks.
5. **Few stages.** A bare skeleton plus two layers of cladding. The last stage looks complete.
6. **Steel only.** Mid to pale grey in the pixel-art style of Create, at 16 pixels per block. The only strong colours are the glow of fresh welds and the rings on [ports](#Ports). Interiors have dull hints of copper and circuit board.
7. **Workings show early.** Mechanics and electronics are visible in a few places where the machine would have them, never all over. The first layer leaves them open and the second covers them.
8. **Ports always show.** Every place the machine takes or gives something is marked from the moment the frame is placed, and nothing ever covers it.

## Stages

| Stage | Group | Look |
|---|---|---|
| Placed | `skeleton` | Edge beams, struts, dark lining and exposed workings |
| First layer | `clad_1` | Riveted lattice or thin plate over the lining. The Refinery's thin pillars |
| Second layer | `clad_2` | Pale plates and vents, flush with the beams. The edges of the Refinery's glass |

Each layer is added on top of the last. Nothing is swapped out.

**Order.** Every section gains its first layer in turn, from the bottom up or the front back. Then every section gains its second. The steps are spread evenly over the weld, so a large machine changes often and a small one still shows both layers. `FrameDisplay` works this out from the ledger, so nothing extra is synced.

**After a break** the frame is almost fully clad, which makes it clear that a single weld restores it. Enlarging a frame lowers its progress and simply hides cladding.

## Weld glow

- New cladding appears white-hot, then cools through orange and red to steel over 1.5 seconds.
- The section that gains cladding next warms to a dull red with every weld, so there is feedback between steps.
- The glow is a second, full-bright pass over the same boxes, so it also shows at night. The steel beneath is darkened while hot, or the colour looks washed out.
- Frames that come into view already welded don't glow.
- Ports never heat up, so their colours stay readable while welding.

## Ports

Ports show players where to connect things before the machine is finished. They look the same on every frame.

| Port | Look | Ring |
|---|---|---|
| **Item hatch** | Dark edge, ribbed shutter with a locking seam | Blue for inputs, orange for outputs |
| **Fluid pipe** | Copper edge, dark open pipe | Blue for inputs, orange for outputs |
| **Kinetic shaft** | Dark bezel and socket with the end of a shaft in it | None |
| **Lux socket** | Dark plate with a square emblem | Dull hazard stripes |

The rings are the outermost pixel of a port and sit flush with the rest of it. Blue and orange follow Satisfactory's convention, which the finished Fracking Pylon already uses. The hazard stripes are kept dull so they don't look like an output.

| Frame | Item in | Item out | Fluid in | Fluid out | Shaft | Lux |
|---|---|---|---|---|---|---|
| **Fluid Refinery** | Outer sides of the top front corners | | Top of the back corners | Front | Top and bottom centre | |
| **Fracking Pylon** (reversed when facing east or west) | | | Back | Front | Left and right | |
| **Drill Pylon** | | Front | | | Left and right | Top |
| **Cyclotron** | Back, top corners | Front, left | Back, bottom corners | Front, right | Back centre | Left, right, top and bottom of both caps |

The Refinery's burners also accept fuel, but that isn't marked on the frame or on the finished machine. Left and right are as seen by someone facing the front. A GameTest compares this with what the finished machines really connect to, so a port can't be missing or in the wrong place. No beam or cladding may cross in front of a port: leave a gap for it.

## The four frames

| Frame | Sections | Notes |
|---|---|---|
| **Fluid Refinery** | `base`, `middle` ×n, `top` | Burner vents in the base corners. Above the base only the corner pillars and top frame are there from the start |
| **Fracking Pylon** | `base`, `pole` ×n, `ring_bottom`, `ring` ×n, `ring_top`, `cap` | Octagonal counterweight, diagonal legs and the meter box, as on the finished pylon. Mechanics in the column, electronics in the meter box |
| **Drill Pylon** | `pylon` | Octagonal body, four splayed legs and a crude drill bit. Mechanics and electronics in the body, rams in the legs |
| **Cyclotron** | `output_cap`, `coil` ×n, `input_cap` | Coils set in from the end caps. Electronics in the caps, mechanics behind the shaft input |

Diagonal parts are ordinary boxes with a rotation.

## Changing the art

```mermaid
flowchart LR
    A[frames.py generate] --> B[.bbmodel files]
    B -->|edit in Blockbench| B
    B --> C[frames.py export]
    C --> D[buildable_frames/*.json]
    D --> E[BuildableFrameRenderer]
    F[buildable_frame.png] --> E
```

- **Models** are in `Blockbench Models/Resourceful Refinement/Buildable Frames/`, one per machine. They are the source of truth. After editing one, run `python tools/buildable_frames/frames.py export` and reload resources with F3+T.
- **Texture:** `textures/block/buildable_frame.png`, 256×256, shared by every frame. Repainting it restyles all four machines with no other changes. The Blockbench files point to this image, and the game reads it directly, so it needs no export.
- **First versions** come from `tools/buildable_frames/frames.py`. `generate` and `texture` won't replace existing files without `--force`, so hand edits are safe.
- **Previews:** `tools/buildable_frames/preview.py` draws frames beside their finished machines without starting the game.

### In Blockbench

- Folders are sections, in order, with `skeleton`, `clad_1`, `clad_2` and any ports inside. Add boxes only inside those.
- A section marked `(repeated)` is stacked once per unit of size, so its two ends must join up. Give it beams at one end only, or they will flicker against the next copy.
- A port is a folder named `port: <kind>`, where the kind is `item input`, `item output`, `fluid input`, `fluid output`, `shaft` or `lux socket`. To add one, copy it from any frame and move it. The box called `port` is its middle and must keep its single face, which tells the exporter which way the port points.
- In `frames.py`, the same port is one line: `ports.add(section, "fluid input", "south", (0, 8, 8))`.
- Keep faces that overlap at slightly different depths. Two faces in the same place flicker.
- Leave out faces that can never be seen.

### The texture sheet

Boxes take strips from the sheet rather than each owning an area, so beams of any length use the same few pixels.

| Area | Use |
|---|---|
| `beam2` to `beam8` | Beams by width, lit from above. Horizontal and vertical versions |
| `strut` | Diagonal bracing |
| `end` | Cut ends of beams |
| `liner` | Dark lining behind the skeleton |
| `lattice` | First layer of cladding |
| `plate`, `vent`, `hatch` | Second layer of cladding |
| `ring_input`, `ring_output` | The blue and orange rings, shared by item and fluid ports |
| `port_item`, `port_fluid`, `port_shaft`, `port_lux` | One picture per port, including its own inner rim |
| `mechanics`, `electronics` | 64×64 interiors that tile in every direction. Each has a 32-pixel strip for wide openings and two 16-pixel strips for narrow ones |
| `glass`, `glass_top` | Pale edges of the Refinery's glass. Clear pixels must be black, or they show when the frame glows |

**Painting ports.** Each port and ring has a 16×16 area. Its first 12×12 pixels show the port from the front, exactly as it looks in the game. The strips along the right and bottom are its outer sides, with the front edge nearest the picture. Item and fluid ports leave the outermost pixel to the ring. Nothing is shared between ports except the two rings.

**Whole pixels only.** Every UV must land on whole pixels, or the sheet can't be painted. Faces with odd sizes, such as those on the octagons, stretch by less than a pixel instead. `export` warns about any face that breaks this.

> [!info] Why not a kit of fixed parts?
> The original plan gave every part its own area on the sheet, including 48×16×48 and 46×16×46 layers. Those layers are closed boxes, so they hid the skeleton and brought back the full-block look. Strips also leave room on the sheet and allow beams of any length.

## Shapes

Set per definition with `.frameShape(...)`, in code. It gives each block an **outline**, which can be aimed at, and a **collision** shape, which blocks movement. The finished machine uses the same shapes.

| Machine | Outline | Collision |
|---|---|---|
| Fluid Refinery, Cyclotron | Full blocks | Full blocks |
| Drill Pylon | `DrillPylonShapes`, including the drill bit | Same |
| Fracking Pylon | `FrackingPumpShapes`: column and octagonal counterweight | **Central column only** |

- The Fracking Pylon's counterweight can be aimed at, welded and broken, but players walk through it. Its legs and meter box reach outside the pylon's blocks, so they are only for show.
- Every block keeps an outline, or it couldn't be welded or broken.
- The drill bit belongs to the controller's block, but reaches into the empty blocks around it.
- Frames are solid from the moment they are placed (**D3** in [[Buildables#Decisions]]). Anything standing inside is pushed out.

## Implementation

- **`FrameModels`** loads `assets/<namespace>/buildable_frames/<buildable>.json`. Resource packs can replace both the models and the texture. A buildable without a model logs a warning and has invisible frames.
- **`BuildableFrameRenderer`** draws the whole frame from its core block. It turns the frame to match the finished machine's model, never the other way round. Most models follow the machine's front. The Fracking Pylon's is reversed when facing east or west, so its definition sets `.modelFront(...)`. Light is sampled once per section.
- **Performance:** hidden faces are left out of the models, and all frames share one texture. The largest frames have a few hundred boxes. If a base full of frames proves slow, the skeleton can move into chunk geometry.

## Tests

- `onlyThePylonsColumnIsSolid` checks the Fracking Pylon's outline and collision, before and after the last weld.
- `framesAreSolidFromTheStart` checks an empty frame's collision, and that it pushes entities out.
- `frameModelsMatchTheirLayouts` checks that each model's sections add up to the machine's length at its smallest and largest sizes.
- `framePortsMatchTheFinishedMachines` compares the ports on each model with the finished machine's item, fluid, shaft and Lux connections, at its smallest and largest sizes and facing two ways.
- `claddingAppearsInOrder` checks the stages.
- Seams, texture and glow are checked by eye.

## Related

- [[Buildables]]
- [[Build Tool]]
