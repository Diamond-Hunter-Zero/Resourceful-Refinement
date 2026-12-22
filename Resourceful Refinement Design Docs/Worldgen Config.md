---
title: Worldgen Config
category: System
introduced: v0.4
related:
  - "[[Resource Resonator]]"
  - "[[Nether Geyser Worldgen]]"
  - "[[Crystal Node Worldgen Plan]]"
  - "[[Codebase Overview]]"
---

# Worldgen Config

The density and spacing of the mod's terrain features come from a separate server config,
`resourceful_refinement-worldgen.toml`, not from the structure-set JSON. It is a SERVER config, so each world has its
own copy (`saves/<world>/serverconfig/`), and new worlds start from `defaultconfigs/`.

## What it controls

One entry per structure set, grouped by feature: geysers, cave geysers, Nether geysers, mineral deposits, resonance
crystals and crystal fissures (one Crystal Fissure Bud per fissure). Each entry has:

- `spacing`: grid cell size in chunks (lower = denser)
- `separation`: minimum gap in chunks; must be lower than `spacing` (clamped with a warning if not)
- `frequency`: chance (0-1) that a grid cell places the feature; `1.0` matches the old behaviour

The defaults are pinned by `WorldgenPlacementGameTests`, which checks them against equivalent vanilla `random_spread`
placements; changing a default is a deliberate generation change and must be mirrored in that test. The v0.4
defaults retuned geysers (all six sets) and the stone, coal and andesite deposits from their original values. Choral Cluster mountains are not in this config.

The Nether Resonance Crystal was removed from world generation (structure, structure set and biome tag deleted).
In existing worlds, crystals that already generated stay in place; new Nether chunks no longer get them.

## How it works

- Structure sets use `resourceful_refinement:configurable_spread`, which subclasses vanilla `random_spread`. The
  JSON keeps `salt`, `spread_type` and `exclusion_zone`, and names its entry with `config_key`.
- Values are read once when the server starts (after NeoForge loads server configs, before any level exists), and
  are not re-read while the world is running. Edits apply on the next load.
- `/locate` and the [[Resource Resonator]] read the same values, so their predictions follow the config.

## Limitations: editing an existing world

Change these values **before** generating a world. On a world that already exists:

- Only chunks that have not been generated yet use the new values; existing features stay where they are.
- The Resource Resonator predicts using the new values, so in explored areas it can show pins where nothing
  generated and miss features that did.
- Features at the edge of explored terrain can generate cut off.

## Notes

- The Nether lava-ocean geyser set's salt was `6232342737`, which is out of `int` range; Minecraft wrapped it to
  `1937375441`. The JSON now uses `1937375441` directly, so ocean geysers are unchanged.
