---
title: Stuffing & Skins
category: Fluid
status: Implemented
introduced: v0.5
recipe_type: n/a
related:
  - "[[Fox Plushie]]"
  - "[[Sports Ball]]"
  - "[[Fluid Properties]]"
  - "[[Paint Nozzle]]"
tags:
  - fluid
  - block
  - decorative
  - v0-5
---

Stuffing is a wool-like fluid mixed from wool, string and water. It is piped into **Stuffing Skins**: empty shells that attach to the open end of a Create pipe. A skin that has taken in 1000 mB of Stuffing disappears and drops its finished item.

**IDs:** `stuffing` (fluid), `plushie_skin`, `sports_ball_skin`

## Gameplay Role

Skins turn the mod's soft toys into something made on a small production line. Filling a Plushie Skin is the only way to make a [[Fox Plushie]] in survival; the old crafting table recipe has been removed. Filling a Sports Ball Skin is the only way to make a [[Sports Ball]].

```mermaid
flowchart LR
    A[Wool + String + Water] -->|Mechanical Mixer| B[Stuffing]
    B -->|Pipe| C[Skin on the pipe's end]
    C -->|1000 mB| D[Finished item drops]
    B -->|Pipe with no skin| E[White Wool block]
```

## Recipes

| Output | Method | Ingredients |
|---|---|---|
| 250 mB Stuffing | Mechanical Mixer and Basin, unheated | 1 wool (any colour), 1 string, 1000 mB water |
| Plushie Skin | Crafting table | 4 carpets (any colour), 1 copper ingot, 1 Create cogwheel |
| Sports Ball Skin | Crafting table | 4 leather around 1 string |

> [!note] Balance
> The quantities and both skin recipes were chosen during implementation and are open to tuning. The Plushie Skin keeps the shape of the old plushie recipe, with carpet in place of wool. A skin takes four batches of Stuffing to fill. One wool block placed back also costs four batches, so the loop can't duplicate wool.

## Stuffing

Stuffing never exists in the world as a liquid. Placing a source block puts a **White Wool** block there instead, whichever way it is placed: bucket, dispenser, open pipe, hose pulley or command. The wool can't be picked back up as fluid.

In tanks, basins and pipes it behaves like any other fluid. Its properties are listed under `STUFFING` in [[Fluid Properties]].

## Stuffing Skins

| Skin | Drops when full |
|---|---|
| **Plushie Skin** | Fox Plushie |
| **Sports Ball Skin** | Sports Ball, as a football (`ball_type` 1) |

- **Placement:** skins face any of the 6 directions. The back goes against the block face that was clicked, so clicking a pipe's open end attaches the skin to it.
- **Connection:** only the back face connects to pipes.
- **Contents:** a skin accepts Stuffing and nothing else, up to 1000 mB. Stuffing can't be drained back out.
- **Finishing:** when full, the skin is removed with its block-break effect and the item drops where it was.
- **Breaking early:** an unfinished skin drops itself, and any Stuffing inside is lost.
- **Swelling:** a skin grows as it fills, from 3% larger than its model when empty to 12% when full. Its hitbox stays the same.
- **Goggles:** Engineer's Goggles show how full a skin is.

> [!warning] Keep the pipe under control
> When a skin finishes, its pipe is open again. If Stuffing keeps flowing, the next 1000 mB places a White Wool block at the outlet, which blocks it. Stop the pump or attach another skin before then.

## Implementation

- **Package:** `content/stuffing/`
- **Fluid:** `ModFluids.STUFFING`, group `FluidGroup.STUFFING`, textures `block/fluids/stuffing_still` and `stuffing_flow`.
- **Wool conversion:** `StuffingBlock.onPlace` swaps source blocks for `Blocks.WHITE_WOOL`. Every placement route ends in `setBlock`, so this needs no Create mixin, unlike [[Poured Cement]].
- **Skin block:** `StuffingSkinBlock`, a `DirectionalBlock`. Both skins use the same class and differ by `StuffingSkinType`, which also creates the finished item.
- **Skin block entity:** `StuffingSkinBlockEntity`, registered once as `stuffing_skin` for both blocks. It has a fill-only 1000 mB tank, exposed on the back face in `ResourcefulRefinementMain.registerCapabilities`. Finishing happens on the block entity's tick rather than during the fill, so the block is never removed while a pipe network is using it.
- **Model:** `models/block/stuffing_skin.json` holds the shared geometry and the particle texture (vanilla white wool). `plushie_skin.json` and `sports_ball_skin.json` only set its `skin` texture. The source is `plush_stuffing_skin.bbmodel`.
- **Renderer:** `StuffingSkinRenderer` draws the block model scaled from the middle of its back face, so the block is `ENTITYBLOCK_ANIMATED`. The 3% minimum is needed: Create's pipe drain reaches into the skin and is slightly larger than it, so it shows through below a scale of about 1.017.
- **Ponder:** `StuffingPonders.stuffingSkinScene` ("Filling Stuffing Skins"), on schematic `stuffing_skin_ponder`. It is registered for both skins, the Stuffing bucket, the Fox Plushie and the Sports Ball. Its pump really does fill the skins, because pipe networks run inside Ponder, but finishing is server-only, so the scene removes the skins and drops the items itself. It stops the pump first, or the open pipe would place a Stuffing source.
- **Tests:** `StuffingGameTests`, including a full tank, pump, pipe and skin line.

### Adding another skin

1. Add a constant to `StuffingSkinType` with the item it makes.
2. Register the block and item in `ModBlocks` and `ModItems`, and add the block to `ModBlockEntities.STUFFING_SKIN_BE`. Link it to the Ponder scene and tag in `ModPonders`.
3. Add a texture, blockstate, block and item models, a name and a recipe, then run `runData` for the loot table.

## Possible Extensions

- Basketball and volleyball skin textures exist in the Blockbench folder but aren't used. The ball's type can still be changed with shears once it is made.
- There is no JEI page for filling skins. The Ponder scene and the item tooltip explain it for now.

## Related

- [[Fox Plushie]] and [[Sports Ball]]: the finished items.
- [[Paint Nozzle]]: another block that attaches to the end of a pipe.
- [[Poured Cement]]: the other fluid that turns into a solid block.
- [[Primary Design Doc]]: the original design.
- [[Ponder Authoring Guide]]: the style the Ponder scene follows.
