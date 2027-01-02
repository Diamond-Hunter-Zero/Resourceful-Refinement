#### **Description**
The Manifold is a fully directional blockEntity, which serves as a dynamic ingredient for Artefact Deliveries. Manifolds are a unique blockEntity which record a list of 'Assembly-Actions' applied to them by blocks from Create and Resourceful Refinement.

Each Assembly-Action is expressed in some way on the Manifold's renderer, as either a toggled model layer, tinted texture, or enabled multipart. Each combination of Assembly-Actions serves as a distinct GUID, which is preserved between breaking and placing Manifolds.

**ID:** *manifold_block*

**Vertical Slice:** 0.6



#### **Behaviour**
The Manifold acts as a fully directional block, to which Assembly-Actions can be applied to alter it's visual appearance. Manifolds internally store the list of all actions applied to them, and preserve this list between itemStacks and blockEntity instances. The order in which actions are applied is irrelevant, so the sorting of entries must follow a uniform order.

The ultimate goal for Manifolds is to act as complex, multi-step, ingredients for a research deposit system (like *Satisfactory* or *Shapez*), where the types and amount of manifolds needed to complete a task can be randomly generated.

##### **Assembly-Actions**
Manifolds support the following Assembly actions. Each action requires an acting machine/block, add an entry to the record with a stored value, and may require item or fluid inputs depending on the machine type. 

Some actions are specific to only one face, and are distinct entries to other actions of the same type on different faces. Face-specific entries/actions refer to the block's local orientation, not the absolute world face.

If a Manifold already has a matching action type applied to it, subsequent applications override the previous value.

The list of possible actions are:
	(*Type Name - Target Type - Machine BlockEntity - Inputs - Stored Value Type*)

- **Etching** - Whole Block - Mechanical Saw - None - Boolean (true if applied)
- **Charge** - Whole Block - Pair of Tesla Coils - None - Boolean (true if applied)
- **Indent** - Any Single Face - Mechanical Press - None - Boolean (true if applied)
- **Fill** - Whole Block - Spout - 1000mb of FluidStack - Fluid ID
- **Stamp** - Any Single Face - Mechanical Stamper - Stamp Item and Fill Fluid (1000 mb)/Medium - Stamp item ID, and Fill Fluid/Medium ID
- **Temperature** - Whole Block - Radiator - None - ExtendedHeatCondition blazeHeatLevel
- **Embedding** - Any Single Face - Deployer - ItemStack - Item ID

Every action takes time, and holds the Manifold where it is on a conveyor until it is done. Machines do this through the interface described in [[Block Assembly]]. They are placed as follows:
- **Mechanical Saw** - Facing the Manifold from any side. One that points up can also be part of the line: once the Manifold is etched, the Saw moves it on like a Conveyor Belt would.
- **Mechanical Press** - Two blocks above. It indents the top.
- **Spout** - Two blocks above, with at least 1000mb of fluid.
- **Mechanical Stamper** - Directly next to the Manifold and facing it, with no partner opposite. It stamps the side facing it. It uses its fluid if it has 1000mb, and otherwise one of its fill medium.
- **Radiator** - Directly next to the Manifold, and not idle.
- **Deployer** - Two blocks away and facing the Manifold, in its 'use' mode. It embeds one item in the side facing it.
- **Tesla Coil** - A pair, directly on opposite sides of the Manifold, at least one of them powered. They strike it once.

A machine only works on a Manifold if that would change it, and if it has everything it needs. Otherwise the Manifold moves on. On a line, each machine works on a Manifold at most once before it moves, so two machines that undo each other's work can't trap it.


#### **Rendering**
The Manifold appears as a full block, and uses a blockEntityRenderer for both its block visuals and item visuals. The visual appearance of a manifold is procedurally determined by its record of applied Assembly-Actions.

Each Assembly-Action has a visual impact on either its target face, or the whole block, as follows:

- **Etching** - An overlay texture is applied to the whole block
- **Charge** - Not decided yet
- **Indent** - The target face switches one flat multipart, for another indented multipart
- **Fill** - The base texture of the block is tinted to match the tint of the fill fluid
- **Stamp** - An overlay texture is enabled on the target face. Its tint and texture path is determined by the fill fluid/medium and stamp item used respectively
- **Temperature** - The tint of a model-part is altered according to the temperature
- **Embedding** - An itemStack representation of the embedded item is rendered on the target face