---
title: Block Assembly
category: System
status: Implemented
introduced: v0.6
recipe_type: resourceful_refinement:block_assembly
related:
  - "[[Conveyor Belt]]"
  - "[[Conveyor Rotator]]"
  - "[[Manifold]]"
  - "[[Mechanical Stamper]]"
  - "[[Radiator]]"
tags:
  - system
  - recipes
  - v0-6
---

Block Assembly lets machines work on placed blocks as they travel along [[Conveyor Belt]]s. It serves two kinds of production line:

- **Sequenced recipes** turn one block into another through a fixed order of steps, like Create's sequenced assembly.
- **Free-form lines** change a [[Manifold]] in any order, with whatever machines the player chooses.

## Machines

| Machine | Position | Uses |
|---|---|---|
| Mechanical Press | Two blocks above | Nothing |
| Mechanical Saw | Facing the block, or pointing up as part of the line | Nothing |
| Spout | Two blocks above | Fluid |
| Deployer | Two blocks away, facing the block, in 'use' mode | Its held item |
| [[Mechanical Stamper]] | Directly next to the block, facing it, with no partner opposite | Fill medium or fluid, but never the stamp |
| [[Radiator]] | Touching the block | Nothing |
| Tesla Coil | A pair, directly on opposite sides of the block, at least one of them powered | Nothing |

- A machine stops the block, works on it, then lets it go. Only one machine works on a block at a time.
- If a machine is busy, the next block waits for it.
- A machine that is broken, or loses power, lets go of its block.
- Each machine works on a block at most once before it moves. This only applies on a line, which means on a Conveyor Belt, Conveyor Rotator or Mechanical Saw.
- Tesla Coils take as long as they do to charge an item: about 20 ticks a strike at 128 RPM, with a short pause between strikes. The faster coil of the pair counts. A pair charges one thing at a time, whether that is a block or an item.
- Saws never break a Manifold or an unfinished block.
- A Deployer above an empty space on a line doesn't place blocks into it, as with Create's belts.

## Sequenced Recipes

A recipe starts when a block on a line meets a machine that can do its first step. From then on the block is unfinished:

- It still looks like the original block. Goggles show what it is becoming and the next step.
- Its progress is kept when it moves, leaves the line, or the world is reloaded.
- Breaking it gives back the original block, and the progress is lost.
- If no machine finishes the first step, it turns back into the original block.

**Supplies:** the block waits at a machine that is right for the next step but is empty, has too little, or is a Radiator with no heat. It passes one that holds something else, since that may be for another step. A Radiator that is still warming up counts as a different heat, so let it reach its temperature first.

**Research:** a locked recipe doesn't start, and the machine shows the lock.

### Recipe format

```json
{
  "type": "resourceful_refinement:block_assembly",
  "input": "create:andesite_casing",
  "result": "create:copper_casing",
  "loops": 2,
  "steps": [
    { "machine": "spout", "fluid": { "fluid": "minecraft:water", "amount": 250 } },
    { "machine": "deployer", "item": { "tag": "c:ingots/copper" } },
    { "machine": "press" }
  ]
}
```

- `input`: a block, a list of blocks, or a block tag. Blocks with a block entity aren't supported.
- `result`: a block. It keeps the original's properties where both have them, such as the direction it faces.
- `loops`: optional, 1 by default.

| `machine` | Fields |
|---|---|
| `press`, `saw` | None |
| `spout` | `fluid` |
| `deployer` | `item`, and optionally `keep_held_item` if the item is a tool that isn't used up |
| `stamper` | `stamp`, and optionally either `medium` or `fluid` |
| `radiator` | `heat`, such as `heated` or `chilled` |
| `tesla_coil` | `charges`, optional, which is how many times the coils strike the block (1 to 16, 1 by default) |

> [!note] No recipes yet
> The mod ships none. Three examples are in the `assembly_example` development datapack.

## Implementation

- **Interface:** `api/assembly`. Each tick, a machine calls `Assembly.claim` with an `AssemblyOperation`, which says what it could do. When its work takes effect it calls `Assembly.complete`, and uses up what the `AssemblyResponse` says.
- **Adding a machine:** make those two calls. For sequenced recipes, also add an `AssemblyOperation` if none fits, and an `AssemblyStep`.
- **Adding a block:** implement `AssemblyTarget` on its block entity.
- **Create's machines:** connected by `PressingBehaviourMixin`, `SpoutBlockEntityMixin`, `DeployerBlockEntityMixin`, `DeployerHandlerMixin` and `SawBlockEntityMixin`.
- **Recipes:** `content/block_assembly`. `AssemblingBlock` takes the place of an unfinished block.
- **Lines:** the block tag `resourceful_refinement:assembly_lines`.
- **Tests:** `AssemblyLineGameTests`.

## Not Yet Done

- The Brewer's Tap can't be used as a step.
- The [[Manifold]]'s renderer doesn't show what has been done to it.
