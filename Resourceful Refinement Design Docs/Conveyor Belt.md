---
title: Conveyor Belt
category: Machine
status: Implemented
introduced: v0.6
recipe_type: n/a
related:
  - "[[Conveyor Rotator]]"
  - "[[Block Assembly]]"
tags:
  - machine
  - kinetic
---

The Conveyor Belt is a conveyor-like belt which, instead of moving items, moves blocks above it.

**ID:** *conveyor_belt*

## Gameplay Role

The Conveyor Belt is a block-transport primitive: a Create-style belt reworked to physically shuffle placed blocks along its length rather than carry items or entities. It underpins block-moving factory setups and pairs with the [[Conveyor Rotator]], which reorients directional blocks before they continue down a line.

## Construction & Placement

The Conveyor Belt places like a standard Create mechanical_belt, utilising the same logic and client mid-placement visuals. However, Conveyor Belts cannot form vertical or diagonal connections! They may only be placed horizontally. They also have a much lower maximum distance, spanning no more than 8 blocks.

Like Create Mechanical Belts, breaking a segment in a Conveyor Belt train destroys all other segments, and drops a single item. Players can also extend a placed belt by right-clicking an end-segment with the Conveyor Belt item (which does not consume the item). Additional shafts may also be inserted into any empty segment by right-clicking (which consumes the shaft, as per normal).

## Inputs & Outputs

The belt takes kinetic input via its shafts (as a Create belt does) and transports blocks placed directly above it. Its hitbox (and visuals) are a full block in height.

## Operation

The Conveyor Belt moves blocks, not items or entities.

While receiving kinetic input, a Conveyor Belt will move blocks directly above it as if they were pushed by a piston in the direction of the belt's rotation. A block will only move if the space it would be pushed into is empty, and the block is movable by piston. Blocks which are marked as immovable, or drop when pushed by pistons, will not be moved, and will block other blocks. For a belt train, blocks are moved in order from the front of the train to the back.

Blocks slide smoothly at the same speed as items on a Mechanical Belt: a block takes `480 / RPM` ticks to cross one space, and at least 2. At 64 RPM that is 8 ticks.

- **Settling:** a block that has just been placed or put down stays for 2 ticks before it is moved, so that every machine nearby can notice it. A block that no machine wants slides along without stopping.
- **Redstone:** a signal on any segment stops the whole belt from moving more blocks. Blocks that are already sliding finish their step.
- **While sliding:** a block can be mined, and drops what it normally would. Otherwise it does nothing, so it gives no redstone signal, for example.
- **Block entities:** blocks with their own data can't be moved unless they support it. [[Manifold]]s do, and so do blocks partway through a [[Block Assembly]] recipe.
- **Entities:** a block doesn't push or carry entities that are in its way or on top of it.

Machines along a belt can stop blocks and work on them. See [[Block Assembly]].

## Rendering

The moving surface and pulleys are Create's own belt models, stretched to a full block in height. The sides are a block model, and use a placeholder texture.

## Implementation

- **Package:** `content/conveyor`. Rendering is in `client/conveyor`.
- **Moving:** each conveyor has a `ConveyorSpot` for every space above it, and moves blocks with `ConveyorBlockMover`. The first segment of a belt does the work for all of them.
- **Blocks on the move:** `ConveyorTransitBlock` takes the block's place in the space it is going to, much like a piston's moving block, and carries its data. It is saved, so nothing is lost if the world closes halfway.
- **Drawing:** `ConveyorTransitRenderer` draws sliding blocks itself rather than through block entity renderers, which flicker when a block entity exists for only a few ticks. Each move is sent to clients as one bundled packet for the same reason.
- **New movable blocks:** implement `AssemblyTarget` on the block entity.
- **Tests:** `ConveyorGameTests`, `AssemblyLineGameTests`.

## Related

- [[Conveyor Rotator]]
- [[Block Assembly]]
