The **Research System** is a optional complementary system which allows players or server moderators to lock gameplay content behind a progression-tree of research nodes.

The Research Nodes system defines a 'research tree' of nodes, which can be unlocked in branching sequential fashion (either by a server command, or a code API calls). This progression, and in-game UI representation, is akin to Minecraft's Advancements system.

The entire system should be enabled (by default) or disabled from a boolean field in the server-config file.


### **Nodes**
Research Nodes are primarily used to do two things:
- Offer reward items
- Lock recipe validation

Each node is associated with the following data:
- A unique node ID
- A title
- A description
- An icon
- A list of prerequisite nodes
- A list of item rewards
- A list of recipe unlocks, and of items whose recipes are all unlocked
- A list of requirements: the items and fluids a [[Research Terminal]] spends to unlock it

When a research node is unlocked by a player, they will:
- Be able to claim the node's reward items
- Be flagged as having unlocked that node for the purposes of recipe validation

#### **Rewards**
Rewards work as they do in quest mods. They wait until the player claims them from the screen of a [[Research Terminal]] they can use, one node at a time or all at once. Whatever doesn't fit in their inventory is dropped. Each player claims for themself, even with global unlocks on. Revoking a node resets its claims, so unlocking it again offers its rewards again.

#### **Datapack format**
A node is `data/<namespace>/research_nodes/<tree>/<node>.json`, and `_tree.json` beside it names the tree. IDs follow the path, such as `resourceful_refinement:example/casting`. Parents must be written as full IDs. A node with a missing parent, or in a loop, is left out with a warning in the log, as is any unknown recipe.

```json
{
  "title": { "text": "Fluid Handling" },
  "description": { "text": "Refinery access and coolant production." },
  "icon": { "id": "resourceful_refinement:refinery_access_port" },
  "parents": ["resourceful_refinement:example/root"],
  "rewards": [{ "id": "resourceful_refinement:blender_blade", "count": 1 }],
  "recipes": ["resourceful_refinement:buildable/fluid_refinery"],
  "items": ["minecraft:compass"],
  "requirements": {
    "items": [{ "id": "minecraft:copper_ingot", "count": 16 }],
    "fluids": [{ "id": "minecraft:water", "amount": 4000 }]
  }
}
```

Fluid amounts are rounded up to whole buckets.

The mod ships without any nodes. The example tree for testing is a datapack in `dev/datapacks/research_example`. Worlds opened from Gradle list it as an optional datapack (`/datapack enable "file/research_example"`), and GameTests always use it.

### Server Progression Architecture
Player progression along research trees are recorded in a server-storage data structure, keyed by node ID. Whenever a player unlocks a node, their UUID is added to the according entry.

This storage structure API is also responsible for recording recipe IDs which are locked behind research nodes, and exposing API methods for returning whether recipes are locked, unlocked, or setting lock states.

By toggling a 'global_unlocks' boolean in the server config, the Research Nodes system can also be placed into a 'global unlock' mode. In this mode, any unlock unlocks the node for all players on the server, and is stored under a special 'everyone' ID (`ResearchSavedData.EVERYONE`). Progress is shared too, and Research Terminals have no owner. Anything a player had unlocked before the mode was switched on counts for everyone.


### Recipe Implementation
Research Nodes are particularly orientated towards controlling recipe usage. When automated machines run their processing logic for crafting, those who wish to utilise the research system should integrate into the Research API and check whether a recipe is linked to a research node, and if so, whether the node is unlocked.

For standard API calls, a research-linked recipe is considered unlocked if at least one player on the server has unlocked the node.

If a research-linked recipe is locked, processing logic should abort and surface a helpful message to outputs such as the Goggle Tooltips.

**Which machines:** every machine of this mod, and Create's Mechanical Crafter, for both regular crafting and mechanical crafting recipes. The Mechanical Crafter is the test-bed for the rest of Create's machines, which are unchanged for now. A crafter drops its items if their recipe is locked.

##### **Showing a lock**
`ResearchLockIndicator` is shared by every machine. `allows(blockEntity, recipe)` checks a recipe, and if it's locked tells nearby players, who see a lock floating above the machine. `addToTooltip` adds "Recipe Locked" and the research needed to its goggle tooltip. To add another Create machine, call `allows` where it picks its recipe. Kinetic machines already have the tooltip, through `KineticBlockEntityMixin`.

JEI shows a lock in the corner of locked recipes, with the research needed on its tooltip (`ResearchLockDecorator`). Recipe types are listed in `ModJeiPlugin.registerAdvanced`. Leave out those whose machines ignore locks.

##### **Buildables**
A [[Buildables|buildable]] is locked through its cost recipe, for each player. It's disabled with a lock in the [[Build Tool]]'s menu, and the player can't place or weld its frame.

##### **Player Crafting**
In addition to global machine unlocks as per above, research nodes also lock whether individual players are able to craft shaped or shapeless crafting recipes in their Inventory GUI or Crafting Table. This is a mixin implementation into vanilla Minecraft.

If a player has not unlocked a research node linked to a shaped or shapeless crafting recipe, they will not be able to craft the recipe in any form of crafting table. A warning label/message should instead appear below the output saying "Recipe Locked". This progression is recorded on a per-player basis.



### **Unlocking Nodes**
Players unlock nodes with a [[Research Terminal]]. Nodes can also be granted and revoked with `/researchSystem`. Commands should permit the granting or revoking of individual nodes (even if their prerequisites are not met), and expose an optional 'cascade' flag, which when true, also grants all prerequisite nodes to the target node as well or also revokes all dependent nodes linked to the target node.
