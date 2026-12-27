---
title: Lures
category: Block
status: Implemented
introduced: v0.5
recipe_type: n/a
related:
  - "[[Codebase Overview]]"
  - "[[Primary Design Doc]]"
tags:
  - block
  - redstone
  - combat
  - v0-5
---

Lures are decoy blocks that hostile mobs attack as if they were alive. Each one is a metal base holding up an inflated bladder. What happens when the bladder is hit depends on the lure: an **Explosive Lure** blows up, and a **Signal Lure** pops and sends a redstone pulse.

**IDs:** `explosive_lure`, `signal_lure`, `lure_bladder` (item), `lure` (entity)

## Gameplay Role

Lures pull mobs away from players and builds, and turn the attack into something useful. Explosive Lures are single-use traps. Signal Lures are reusable mob detectors that can trigger other machinery.

## Recipes

| Output | Method | Ingredients |
|---|---|---|
| 2 Lure Bladders | Crafting table | 5 leather in a helmet shape, 1 string below |
| Explosive Lure | Crafting table | 1 Lure Bladder, 1 TNT, 3 Create iron sheets |
| Signal Lure | Crafting table | 1 Lure Bladder, 1 redstone dust, 3 Create iron sheets |

> [!note] Balance
> The recipes and every number on this page were chosen during implementation and are open to tuning.

## Attracting Mobs

Twice a second, a lure looks for hostile mobs within 24 blocks. A mob is attracted if it can see the lure and the lure is within its own follow range. It then attacks in its usual way: Zombies punch, Skeletons shoot, Witches throw potions and Creepers explode.

- **Against other targets:** a mob goes for the lure if it is closer than its current target. Mobs that were hit in the last 5 seconds stay on their attacker, so hitting a distracted mob gets its attention back.
- **Neutral mobs:** Endermen and Zombified Piglins ignore lures unless they are already angry.
- **Never attracted:** the Warden, and bosses. These are listed in the entity type tag `resourceful_refinement:ignores_lures`. The Wither may still attack a lure, because it attacks nearly everything.

## Hits

Any melee attack, projectile, explosion or harmful splash potion counts as one hit, whatever its damage. Snowballs and eggs work too. After a hit, others are ignored for 10 ticks. Fire, poison and other damage with no attacker does nothing.

| | Explosive Lure | Signal Lure |
|---|---|---|
| **Hits needed** | 2 by default, set in the server config | 1 |
| **Earlier hits** | Hisses, and smokes from then on | n/a |
| **Final hit** | Explodes with the power of TNT, destroying the lure | Pops, and emits a pulse |

- **Explosion:** hurts players, mobs and other living things. It breaks no blocks, and spares dropped items and item frames. It can set off other lures. If a player landed the hit, they get credit for the kills.
- **Pulse:** signal strength 15 on all sides for 10 ticks (half a second). The block underneath is strongly powered. The base lights up during the pulse.
- **Resetting:** right-click a popped Signal Lure with a Lure Bladder. Deployers should be able to do this too, but it hasn't been tested.

## Configuration

Server config, `Lures` section:

| Key | Default | Range | Effect |
|---|---|---|---|
| `explosive_lure_hits` | 2 | 1 to 100 | How many hits an Explosive Lure takes to detonate. At 1, any hit sets it off. |

The item tooltip and the Ponder scene both show the configured number. Changing it affects lures that are already placed, which keep the hits they have taken.

## Placing and Breaking

- Lures don't rotate, and can be waterlogged.
- Only the base can be mined. Hitting the bladder counts as an attack, even from the player who placed it.
- A popped Signal Lure drops as a popped lure, and is still popped when placed again.
- A damaged Explosive Lure drops as a new one, with no hits taken.
- The base survives Creeper and TNT explosions (blast resistance 20).

## Implementation

**Package:** `content/lure/`

### Block entity and entity pair

Vanilla mob AI can only target a `LivingEntity`, so the bladder has to be one. A block entity alone would need a custom attack goal for each kind of mob. An entity alone could be lost, duplicated or left behind. Lures use both, each with a small job:

```mermaid
flowchart LR
    S[Block state: inflated, damaged, powered] --> B[LureBlockEntity]
    B -->|spawns, removes| E[LureEntity]
    E -->|counts hits| B
    M[Hostile mobs] -->|target and hit| E
    E -->|passes on hits| S
    E -->|LureTargeting| M
```

- **`LureBlock`** (`ExplosiveLureBlock`, `SignalLureBlock`): saved state is in block state properties, apart from the hit count, and each subclass decides what a hit does.
- **`LureBlockEntity`**: respawns the entity whenever it is missing, and removes it with the block. It saves only the number of hits taken (`Hits`), because the configurable count has no fixed limit that a block state property could use.
- **`LureEntity`**: invisible, unsaved and immobile. It skips normal living entity ticking and removes itself if its block entity doesn't own it.
- **`LureTargeting`**: gives nearby mobs the lure as their target.

> [!warning] Keep the bladder out of the block's shape
> Mobs check line of sight against block collision, so a block shape covering the bladder would hide it from them. The block's shape is only the base. The bladder is solid because the entity can be collided with.

### Targeting

The lure looks for mobs, rather than every mob being given a goal to look for lures. Worlds without lures pay nothing, and hostile mobs from other mods should work without extra support. Vanilla's target goals keep whichever target a mob is given, so no mixins are needed. Three cases need special handling:

- Piglins, Hoglins and Breezes store their target in their brain, so it is set there. Piglins must also be made angry at the lure, or they drop it.
- Slimes only hurt players and Iron Golems on contact, so the lure registers the hit itself.
- Witches start with potions that do no damage, so harmful effects also count as hits.

### Assets

- `models/block/lure/base.json` and `bladder.json` are the two groups of `lure_bladder.bbmodel`, exported as separate models. The blockstate files combine them, so no renderer is needed.
- `signal_lure_active.png` is used for the base while it is powered.
- The item models combine both parts, and switch to the base alone for popped lures through the `popped` item property.

### Ponder

`LurePonders.lureScene` ("Using Lures"), on schematic `lure_ponder`, is registered for both lures and the Lure Bladder. It covers attracting mobs, both lures and resetting. The Zombie lands as many hits as the server config asks for.

### Tests

`LureGameTests` covers both lures' hits (with the hit count set to 3), the pulse and reset, drops, target choice, and a Zombie, Skeleton, Witch, Slime and Piglin each popping a lure with their real AI.

### Adding another lure

1. Extend `LureBlock` and implement `onBladderHit`.
2. Register the block and item, and add the block to `ModBlockEntities.LURE_BE` and `mineable/pickaxe`.
3. Add a texture, base and bladder models, a blockstate, an item model, a name, a `tooltip.resourceful_refinement.lure.<id>` line and a recipe. Add the item to the `popped` property in `ModClientEvents` if it can be popped. Then run `runData` for the loot table.

## Possible Extensions

- Textures for jute and hessian exist in the Blockbench folder but aren't used. Hessian could replace leather in the Lure Bladder recipe.

## Related

- [[Codebase Overview]]: where this feature sits in the code.
- [[Primary Design Doc]]: the v0.5 content list.
