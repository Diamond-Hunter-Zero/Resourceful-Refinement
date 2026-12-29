---
title: Traffic Cone
category: Entity
status: Implemented
introduced: v0.5
recipe_type: n/a
related:
  - "[[Codebase Overview]]"
  - "[[Primary Design Doc]]"
tags:
  - entity
  - decoration
  - v0-5
---

The Traffic Cone is a decorative entity that can be placed anywhere, shoved and knocked about, much like Create's packages.

**ID:** `traffic_cone` (item and entity)

## Recipe

Crafting table: 5 Polymer Residue and 1 orange dye (`c:dyes/orange`) make 2 cones.

```
_ P _
P D P
P _ P
```

## Behaviour

- **Placing:** use the item on any face. The cone stands exactly where you clicked, and falls if nothing is under it. Items stack to 64.
- **Collecting:** use an empty hand on it, or a stack of cones with room for another.
- **Hits:** it has 4 health and regains 1 every 2 seconds. Weak hits knock it back, and strong ones break it into an item.
- **Knockback resistance:** 50%, for both hits and explosions.
- **Moving:** players and mobs shove it by walking into it. Like any living entity, it can ride belts, boats and minecarts.
- **Stacking:** a cone that lands on another rests on top.
- **Damage:** hurt by attacks, explosions and fire. Not by falling, drowning or suffocating. Potions have no effect, and the Wither ignores it.

## Implementation

**Package:** `content/traffic_cone/`

`TrafficConeEntity` is a `LivingEntity`, as Create's packages are. Its health and resistance are constants at the top of the class. The renderer draws the item model.
