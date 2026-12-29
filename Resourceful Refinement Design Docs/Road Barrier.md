---
title: Road Barrier
category: Block
status: Implemented
introduced: v0.5
recipe_type: resourceful_refinement:mechanical_forge_mould
related:
  - "[[Forge Mould]]"
  - "[[Casting Depot]]"
  - "[[Poured Cement]]"
  - "[[Traffic Cone]]"
tags:
  - block
  - decoration
  - v0-5
---

The Road Barrier is a decorative concrete block with warning stripes that can be removed.

**ID:** `road_barrier`

## Recipe

A [[Forge Mould]] above a [[Casting Depot]] turns 500mb of Liquid Concrete into 1 barrier in 120 ticks.

## Behaviour

- **Material:** hardness, blast resistance and sound match concrete. It needs a pickaxe to drop.
- **Placing:** it faces the player, in any of 4 directions, and can be waterlogged.
- **Wrench:** using a Create Wrench on any side turns it 90°. Sneaking picks it up, as with Create's blocks.
- **Stripes:** it is placed with stripes. An axe scrapes them off, like wax, and any dye (`c:dyes`) paints them back on and is used up. A barrier always drops with its stripes.
- **Hitbox:** follows the model, with the slopes in steps of 1 pixel that stay just inside it.
- **Connections:** fences, walls, bars and glass panes join its two flat ends, but not the sloped front and back. The ends count as solid, so torches, ladders and the like can also be attached there.
- **Mobs** walk around it.

## Implementation

**Package:** `content/road_barrier/`

`RoadBarrierBlock` has the states `facing`, `striped` and `waterlogged`. Both looks share one model, and `road_barrier_warning` only swaps its texture. Scraping goes through NeoForge's `AXE_WAX_OFF` ability, so it works with modded axes.
