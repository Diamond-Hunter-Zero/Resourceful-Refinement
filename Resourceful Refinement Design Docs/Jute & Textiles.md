---
title: Jute & Textiles
category: Block
status: Implemented
introduced: v0.5
recipe_type: n/a
related:
  - "[[Hosegun]]"
  - "[[Paint Nozzle]]"
  - "[[Primary Design Doc]]"
tags:
  - block
  - plant
  - worldgen
  - v0-5
---

Jute is a tall plant grown for its stalks. The stalks are compacted with water into Jute Fibre, which makes Hessian Sheets, Bundled Textiles and Wadding Blocks. Hessian Sheets also make the [[Hessian Sack]].

**IDs:** `jute` (block), `jute_seeds`, `jute_stalks`, `jute_fibre`, `hessian_sheet`, `wadding_block`, `damp_wadding_block`

## Jute

- **Planting:** Jute Seeds can only be planted on farmland. The plant keeps the farmland from turning back to dirt.
- **Growth:** one block to three blocks tall, at the same speed as sugar cane. It doesn't need water or light.
- **Bone meal:** each use grows the plant by one section, whichever section it is used on.
- **Bees:** a pollinating bee speeds up growth. It takes 8 visits to grow a new plant to full height, and each counts towards the 10 crops a bee can grow per pollination.
- **Sections:** young plants, bases, middles and tops each have their own sprite.
- **Harvesting:** breaking a section also breaks everything above it. Leave the base standing and it grows back.
- **Automation:** Create's Mechanical Saw and Harvester treat it like sugar cane.

| Section | Jute Stalks | Jute Seeds |
|---|---|---|
| Young plant (1 block tall) | none | 1, guaranteed |
| Base | 40% chance of 1 | 1, guaranteed |
| Middle and top | 40% chance of 1 | 7% chance of 1 |

### Where it grows

Small patches of plants two to three blocks tall. Wild Jute stands on dirt, sand or clay, and doesn't need water beside it.

| Biomes | Placed feature | Measured frequency |
|---|---|---|
| Jungles, Swamp, Mangrove Swamp | `patch_jute` | about 10-13% of chunks |
| River | `patch_jute_river` | about 5% of chunks |
| Lush Caves | `patch_jute_lush_caves` | about 4% of chunks |

Frequencies come from a small sample of one world, so treat them as a guide.

## Wadding Block

- **Like wool:** same sounds, hardness, vibration muffling, flammability and burn time. Shears cut it quickly.
- **Fall cushioning:** halves fall damage. Vanilla wool doesn't cushion falls, so this value was chosen during implementation (`WaddingBlock.FALL_DAMAGE_MULTIPLIER`).
- **Absorbing:** when placed or updated, it removes connected water sources, like a sponge, and becomes a Damp Wadding Block. It only reaches inside the 5x5x5 cube centred on it. Flowing water is left to drain away.
- **Damp Wadding Block:** can't absorb, burn or be used as fuel, and doesn't dry out by itself. A Mechanical Press dries it. It still muffles and cushions.

## Sprayed Water

A water gel-blob from a [[Hosegun]] or [[Paint Nozzle]] turns the Sponge or Wadding Block it hits into the wet variant. Nearby water isn't absorbed.

## Implementation

- **Package:** `content/textiles/`
- **`JuteBlock`** extends `SugarCaneBlock`, which is how Create's saw and harvester recognise it. Its `part` property (`JutePart`) picks the sprite and the drops. A section that has lost its support keeps its part until it breaks, so it can't drop seeds as if it were a base.
- **Models:** every section uses `jute_cross.json`, the vanilla cross model moved down 1 pixel to meet the lower surface of farmland. On full blocks, the bottom pixel row is hidden in the ground.
- **`create:sugar_cane_variants`** must contain Jute. Without it, Create's harvester resets the plant instead of removing it, which gives free drops.
- **`WaddingBlock`** is used for both the dry and damp blocks.
- **Wool:** both blocks are in the `minecraft:wool` block tag, for shears and vibrations. They are not in the wool item tag, so recipes that take any wool don't accept them.
- **Sprayed water:** `GelBlobEntity.soakSponge`.
- **Worldgen:** data only. `patch_jute` is a random patch of block columns, added by the biome modifiers in `neoforge/biome_modifier`. The jungle and swamp biomes are listed in the `has_jute` biome tag, and the ground in the `jute_grows_on` block tag.
- **Seeds:** Jute Seeds are in `c:seeds`, so recipes that take any seed accept them, such as distilling Organic Slush.
- **Pulp:** Jute Stalks are in `create:pulpifiable`, so they can be made into Create's Pulp for cardboard.
- **Other uses:** Jute Seeds feed chickens and parrots, and have a 30% composting chance. Jute Fibre is in `c:strings`, so recipes that take that tag accept it.
- **Bees:** vanilla bees only grow block types they have code for, so being in `bee_growables` isn't enough. `BeeGrowCropGoalMixin` adds Jute.
- **Ponder:** `TextilePonders` has one chapter of three pages: `juteScene` ("Growing and Processing Jute"), `hessianSackScene` and `waddingScene`, on schematics `jute_ponder`, `hessian_sack_ponder` and `wadding_ponder`. The whole chapter is linked from every jute and hessian item, both wadding blocks and Bundled Textiles.
- **Tests:** `TextileGameTests`.

## Related

- [[Lures]]: Hessian could replace leather in the Lure Bladder recipe.
- [[Ponder Authoring Guide]]: the style the Ponder scenes follow.
- [[Codebase Overview]]: where this feature sits in the code.
