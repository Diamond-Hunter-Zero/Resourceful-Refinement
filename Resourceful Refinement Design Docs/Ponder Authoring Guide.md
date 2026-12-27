# Ponder Authoring Guide

How Ponder scenes are built, choreographed and linked in Resourceful Refinement. Derived from the
13 scene classes in `ponders/` (≈25 scenes, v0.1–v0.3 content), the Ponder 1.0 library source,
Create 6.0.11's `CreateSceneBuilder`, and the structure files in `assets/resourceful_refinement/ponder/`.

Rules marked **[House]** are the established style and must be followed. **[API]** is library
behaviour you cannot change. **[Rec]** is a recommendation where existing scenes are inconsistent.

---

## 1. Pipeline overview

| Piece | Where | Notes |
|---|---|---|
| Plugin hook | `registry/ModClientEvents.registerClientExtensions` | `PonderIndex.addPlugin(new ModPonders())` |
| Plugin | `ponders/ModPonders` (`PonderPlugin`) | `registerScenes` + `registerTags` |
| Scene code | `ponders/<Feature>Ponders.java` | One class per feature, one `public static void xScene(SceneBuilder, SceneBuildingUtil)` per scene |
| Shared helpers | `ponders/PonderUtils.java`, `ponders/PonderGelSprayHelper.java` | See §8 |
| Schematics | `src/main/resources/assets/resourceful_refinement/ponder/<name>.nbt` | Vanilla structure-block NBT, referenced by name (no extension) |
| Text | `assets/resourceful_refinement/lang/en_us.json` | Hand-written. No Ponder datagen is run |
| BE hooks | `setFalse…` / `TriggerFalse…` methods on block entities | Ponder-only visual state (see §9) |

### Registration and linking

```java
helper.forComponents(ModBlocks.A.getId(), ModBlocks.B.getId())
      .addStoryBoard("schematic_name", FeaturePonders::someScene, RESOURCEFUL_REFINEMENT_CHAPTER)
      .addStoryBoard("other_schematic", FeaturePonders::otherScene, RESOURCEFUL_REFINEMENT_CHAPTER);
```

- **[House] One topic per scene.** A machine with several topics gets several scenes
  (refinery has structure → crafting → heating → stacking; sieve has single → stack).
- **Order matters.** The order of `addStoryBoard` calls under a component is the order of its
  "Next Scene" chain. Put the introductory/structure scene first, advanced topics after.
- **Cross-linking.** A scene may be registered under every component it teaches. E.g.
  `gelPropertiesScene` is registered on the Paint Nozzle, Hosegun and all five gel splatter blocks;
  `refineryHeatingScene` is on the Refinery and the Radiator; `radiatorCraftingScene` is on
  Create's Basin. Registering on another mod's component (Basin, Hose Pulley) is fine.
- **One schematic can back several scenes** (`basic_refinery_ponder`, `large_fracking_ponder`):
  each scene reveals a different subset.
- **Tags.** Single tag `RESOURCEFUL_REFINEMENT_CHAPTER` (`addToIndex()`, icon = Mechanical Sieve).
  Every new primary component must also be added in `registerTagsHelper` via `addToTag(...).add(id)`.
  Tag text lives in lang: `resourceful_refinement.ponder.tag.resourceful_refinement[.description]`.

### Lang keys **[API]**

- Header: `resourceful_refinement.ponder.<sceneId>.header` (sceneId = first arg of `scene.title`).
  The second arg of `title()` is only a default; the lang header wins at runtime.
- Text: `resourceful_refinement.ponder.<sceneId>.text_<n>`, where **n is the call order of
  `showText` in that scene (1-based), not the string you pass to `.text(...)`.** Ponder's
  `registerText` assigns `text_1, text_2…` in sequence and the string argument is discarded at
  runtime (it is only used by Ponder datagen, which this project does not run).
- **[House]** Pass the matching full key as the `.text(...)` argument
  (`.text("resourceful_refinement.ponder.distillery_basics.text_4")`) so the code reads as a
  script. It must equal the key that the call order produces, or the code lies (see §11).
- Consequence: inserting or removing a `showText` call renumbers every later key. Update the lang
  file and the in-code strings together.
- Shared text (`sharedText`) is available but unused; keys would be `resourceful_refinement.ponder.shared.<key>`.

---

## 2. Schematic conventions

- Built with a structure block and saved under `ponder/`. Coordinates in code are relative to the
  structure origin (`util.grid().at(x, y, z)`); `y = 0` is the baseplate layer.
- Baseplate: checkerboard of `snow_block` / `white_concrete` at `y = 0`, sized by
  `configureBasePlate(xOffset, zOffset, size)`. The plate may sit inside a larger structure
  (offset > 0) or be extended (`configureBasePlate(0,-3,12)` in the paint nozzle scene).
- **The schematic holds the full working build, including parts that are never shown**: creative
  motors, extra cogwheels, pumps and tanks behind the camera. They are left out of every revealed
  selection (or `substract`ed). Kinetic motion is driven by `setKineticSpeed`, not by these
  sources. Example: `advanced_pump_ponder` has a creative motor at (4,1,2) that the scene never shows.
- Blocks that a scene swaps (shaft → blender blade, scaffold → blaze burner → radiator, outlet →
  molten fluid) are placed in their *first* state in the schematic and changed with `setBlock(s)` /
  `modifyBlock` before being revealed.

To inspect a schematic's block list and coordinates without loading the game, read the `.nbt` as
gzip NBT (`size`, `palette`, `blocks[].pos/state`); listing each block type with its positions is
enough to map a script's sections onto real coordinates.

---

## 3. Scene anatomy (template)

```java
public static void exampleScene(SceneBuilder builder, SceneBuildingUtil util) {

    //Build scene
    CreateSceneBuilder scene = new CreateSceneBuilder(builder);
    scene.title("example_topic", "Example Topic");

    scene.configureBasePlate(0, 0, 5);
    scene.removeShadow();                 // all v0.3+ scenes
    scene.rotateCameraY(0);
    scene.scaleSceneView(1f);             // 1.5 small builds, 1.25 medium, 0.725–0.8 tall builds
    // scene.setSceneOffsetY(-3);         // tall builds only

    // ---- 1. Section & location map: every distinct part of the schematic ----
    BlockPos machinePos = util.grid().at(2, 1, 2);
    Selection machineSegment = util.select().fromTo(machinePos, machinePos);

    BlockPos pumpPos = util.grid().at(3, 1, 4);
    Selection pumpSegment = util.select().fromTo(pumpPos, pumpPos);
    Selection pipesSegment = util.select().fromTo(2, 1, 3, 4, 2, 4);
    Selection kineticSegment = util.select().fromTo(3, 2, 1, 3, 4, 1);

    Object machineHighlight = new Object();   // outline slots

    // ---- 2. Opening ----
    scene.showBasePlate();
    scene.idle(20);

    scene.world().showSection(machineSegment, Direction.DOWN);
    scene.idle(20);


    // --- Page 1: <Subject> ---
    scene.addKeyframe();
    scene.overlay().showText(100)
            .text("resourceful_refinement.ponder.example_topic.text_1")
            .pointAt(machinePos.getCenter());
    scene.idle(120);


    // --- Page 2: <Inputs> ---
    scene.addKeyframe();
    scene.world().showSection(pipesSegment, Direction.DOWN);
    scene.idle(20);

    scene.world().setKineticSpeed(pumpSegment, 32);     // activate only now: inputs are the topic
    scene.overlay().showText(90)
            .text("resourceful_refinement.ponder.example_topic.text_2")
            .pointAt(pipesSegment.getCenter());
    scene.idle(110);

    scene.markAsFinished();
}
```

Structure **[House]**:

1. `CreateSceneBuilder` wrapper (gives belts, kinetics, arms, funnels, deployers…).
2. Camera/plate configuration.
3. **Section & location map first.** Declare a `BlockPos` + `Selection` for every distinct part
   (the subject, each pipe run, each kinetic train, each belt/funnel line, each layer of a
   multiblock), plus compound selections (`full…Segment`, `…WithoutX`) and outline slot objects.
   Naming: `xxxPos`, `xxxSegment`, `xxxSlot`/`xxxHighlight`, `xxxLink` for element links.
4. `showBasePlate(); idle(20);` then reveal only the subject; `idle(20)`.
5. Pages, each headed by a `// --- Page N: Title ---` comment and an `addKeyframe()`.
6. Final text, `idle(duration + 20)`, `markAsFinished()`.

---

## 4. Choreography rules

### 4.1 Progressive reveal **[House]**
Only the subject is visible at the start. Every other section appears when the text turns to it:
pipes when fluids are discussed, axles/cogs when rotational force is discussed, belts when items
are discussed, a lever on the redstone page, a heat source on the heating page. Sections no longer
relevant are removed with `hideSection(..., Direction.UP)` (forge scene hides the tank before
showing the filter, the belt before the casting depot).

### 4.2 Lead-in before text **[House]**
An element that a text is about appears **20 ticks before** that text, so the player has
already looked at it when the words arrive. Measured over all scenes: section → text gaps are
20 ticks in 43 cases (the norm), 10 ticks in 11, and 0 where the element is the backdrop for an
independent statement.

```java
scene.world().showSection(tankSegment, Direction.DOWN);
scene.idle(20);                                   // LEAD_IN
scene.overlay().showText(80).text(...).pointAt(tankSegment.getCenter());
```

Variants in use:
- `idle(10); showSection; idle(10); showText` when following directly after a previous text
  (10 settle + 10 lead-in).
- Several pieces staggered `idle(5–10)` apart, then 20 before the text (radiator, brewer's tap).
- An action that the text describes (click, flow, explosion) is scheduled **inside** the text's
  duration, typically 20–40 ticks after the text appears, so the text primes it.

### 4.3 Reading gap **[House]**
After a text, idle **duration + 20** before the next beat (78 of ~200 texts; most others are
+10/+30/+40 for longer pauses before a page change). The 20-tick tail is the breathing room
between one text fading and the next element arriving.

### 4.4 Text duration **[House, measured]**
Roughly 1.4 ticks per character with a 60-tick floor:

| Text length | Typical duration |
|---|---|
| < 40 chars | 60–70 |
| 40–70 | 80–90 |
| 70–100 | 100 |
| 100–130 | 120–140 |

Round to 10. Longer if an animation must finish under it.

### 4.5 Pages and keyframes
- Every page begins with `addKeyframe()`; long pages add another keyframe at each sub-beat.
- **[Rec]** Place the keyframe *before* the page's first reveal, so jumping to it replays the
  lead-in. Existing scenes place it both before and after the reveal.

### 4.6 Representative elements **[House]**

| Concept | Representation | Activation |
|---|---|---|
| Kinetic input | Shaft / cogwheel run into the machine (`kineticSegment`, `axelSegment`, `cogSegment`) | `setKineticSpeed(sel, rpm)` only when the scene talks about power or the assembly becomes active |
| Fluid in/out | Pipes + mechanical pump, often a tank | Pump spun with `setKineticSpeed(pumpSegment, …)`; tank contents changed when the scene is about the fluid itself |
| Item in/out | Belt + funnel/tunnel, depot | Real belt items (`createItemOnBelt`, `createItemOnBeltLike`), funnel flap on insert |
| Redstone | Lever (+ lamp/dust) | `modifyBlock(LeverBlock.POWERED)` + `effects().indicateRedstone(pos)` |
| Player use | `overlay().showControls(...)` with `.rightClick()` / `.withItem(...)` | Effect follows 10–20 ticks later |
| A held tool (hosegun, glue pot) | Scaled `Display.ItemDisplay` entity floating in the scene | Rotated / moved with `modifyEntity` |
| Readout (display board) | `Display.TextDisplay` entity or Create's `setDisplayBoardText` | after `flashDisplayLink` |

- **[House]** These stay static until their topic, *or* until the whole assembly turns on, *or*
  the scene is short and small (fuel tank, radiator crafting) where everything may run at once.
- Stop motion (`setKineticSpeed(sel, 0)`) when a demo ends or before swapping state
  (radiator scene: stop pump → change fluid → restart pump).
- Common speeds: 16, 24, 32 (default), 48, 64, 72, 96, 128, 160. Sign = direction; match the
  real gearing (combustion train uses −40). `effects().rotationSpeedIndicator(pos)` when a
  speed change is the point.

### 4.7 Text placement
- `.pointAt(vec)` when the text is about one location; aim at the part being described, not the
  machine centre (`tapPos.getCenter().add(-0.375,0,0)`, `forgePos.above().above()` for the top input).
- `.independent()` for general statements, rules and summaries.
- `.placeNearTarget()` and `.colored(PonderPalette)` exist but are unused.

### 4.8 Stacked text **[House]**
A large informative passage may be split into 2–3 texts that appear one after another and stack
vertically.

- **They must stack downward:** the first uses `independent(0)` (or `-8` for a three-high stack),
  each later one a larger `y`.
- **They must exit together:** every text in the stack ends on the same tick. Give the first text
  the full stack duration, and each later one `stackEnd − timeShown`.
- `y` is pixels from the text area top; one line is 9 px plus box padding. Measured increments:
  ~+32 for ≤ 50 chars, +40 for 50–90, +56 for 90–125, +64 above. Tune by eye in-game.
- Only `independent` texts stack. Never mix a `pointAt` text into a stack.

```java
// stack ends at t+220
scene.overlay().showText(220).text("...text_3").independent();        // t
scene.idle(120);
scene.overlay().showText(100).text("...text_4").independent(32);      // t+120, ends t+220
scene.idle(120);                                                     // 100 + 20 gap
```

In new scenes use `PonderUtils.textStack(...)` (§8), which derives durations and y-offsets and
enforces both rules.

Correct examples: `refineryStructureScene` (text_4/5, 6/7, 8/9/10), `frackingBuildScene`
(text_3/4), `gloopyHosegunScene` (text_1/2), `coatingScene` (text_2/3), `advancedPumpBasicsScene` (text_4/5).

### 4.9 Outlines
- `showOutline(palette, slot, selection, duration)`; `slot` is an `Object` identity. Reusing a slot
  replaces the outline in place, which is how the refinery walks one red outline from layer to layer
  and the radiator turns blue → red.
- Palette semantics: `RED` = the region being built / required placement / heat; `BLUE` = cool;
  `INPUT` = affected group (chamber train, tower height, display target); `OUTPUT` unused so far.
- Outline duration spans the texts that discuss it; start it ~10–20 ticks before the text.
- `showLine(palette, from, to, duration)` connects a source to a target (display link → board).

### 4.10 Camera: temporary rotation to show hidden connections **[House]**

**Rule.** A scene may turn the camera for a while to show how a representative element (belt,
funnel, pipe, pump, shaft or cog; §4.6) connects to a port on a multiblock or assembly. Only do it
when that port is mostly hidden behind the back or side face of the structure in the default view.
Never rotate just for variety, and never rotate for something you can already see; use an outline
or `pointAt` instead.

**Which faces are hidden [API].** The default camera (`xRot −35`, `yRot 145`) looks at the
**north and west** faces. **East and south are hidden.** Positive `rotateCameraY` brings east into
view (+90: east; −90: south; 180: both). So a port on the east face needs `rotateCamera(90)` and a
port on the south face needs `rotateCamera(-90)`. `rotateSection`/`rotateBearing` use the opposite
sense: a positive y rotation turns a section's east side towards north.

**Shape of a rotation beat:**
1. Optionally hide whatever blocks the view (`hideSection(…, UP)`) and wait 10 ticks.
2. `rotateCameraY(±90 or 180)`, followed by the **easing settle** (below).
3. Reveal the connection (`showSection`), then show its text (lead-in §4.2 still applies),
   and turn on the flow (pump speed, tank fill, belt item) if this beat is about it.
4. Rotate back by the opposite angle. The scene must end each page at its original angle,
   and the total rotation across the scene must be 0 (review checklist).
5. Settle again before the next beat.

**Easing.** `rotateCameraY` doesn't block, and its length can't be set. The camera eases toward
the target by 10% of the remaining angle each tick, so the turn is about 65% done after 10 ticks,
about 88% after 20 and about 96% after 30. The idle after it is the only control you have:

| Settle | Use |
|---|---|
| 20 (`PonderUtils.rotateCamera`, `CAMERA_SETTLE`) | default, for ±90° turns and anything that has text or a reveal right after it |
| 10 | only when the text points at something already visible, and the motion that is still finishing doesn't matter (forge 180°) |

**Existing examples:**

| Scene | Beat | Turns and settles |
|---|---|---|
| `DistilleryPonders` page 3 (recipes) | input pipes/pump on the far side of the distillery | `rotateCameraY(90)`, idle 20, reveal `pipes1Segment` + text_5, fill input tank and start pump 2; then `rotateCameraY(-90)`, idle 20, reveal `pipes2Segment` + text_6. Done inside a `TextStack`, so the stack stays on screen through both turns. |
| `ForgeAndCastingPonders` mechanical forge page 3 | the forge's back face (filter/output) | hide `tankSegment`, idle 10, `rotateCameraY(-180)`, idle 10, text_7 `pointAt(forgePos)` for 80; then `rotateCameraY(180)`, idle 10. |
| `FrackingPonders` crafting scene | pylon input pipe, kinetic input and output pipe on three faces | `rotateCamera(90)` → text_2, reveal `inPipeSegment`; `rotateCamera(-90)` → text_4, reveal `kineticSegment`; `rotateCamera(-90)` → text_5, reveal `outPipeSegment`; `rotateCamera(90)` back, then the pylon starts (`setKineticSpeed`). All settles 20; total 0°. A `addKeyframe()` follows each turn, so every face gets its own keyframe. |

Pattern from Fracking: when an assembly has inputs on several faces, visit each face in turn.
Leave the "everything runs" moment until the camera is back at the default angle.

### 4.11 Directions
`showSection(…, DOWN)` drops in from above (default). `UP` for things rising from the plate
(gels, radiators under machines, baseplate parts). `hideSection(…, UP)` for removal.

---

## 5. Common idioms

**Multiblock shown assembled** (controller renders the whole structure):
```java
scene.world().modifyBlockEntity(portPos, RefineryAccessPortBlockEntity.class, be -> be.setFalseRenderingLevel(3));
scene.world().modifyBlock(portPos, s -> s.setValue(RefineryAccessPortBlock.ASSEMBLED, true), false);
scene.world().replaceBlocks(memberSelection, Blocks.AIR.defaultBlockState(), false);
```

**Buildable placed, welded and finished** ([[Buildables]]). Show only the controller's block: the frame draws itself from there.
```java
PonderUtils.placeFrame(scene, corePos, ModBuildables.FLUID_REFINERY.get(), BuildableSize.ONE, Direction.NORTH);
scene.world().showSection(coreSegment, Direction.DOWN);
PonderUtils.weldFrame(scene, corePos, weldAt, Pointing.LEFT, 0, 1, 110);   // blocking
scene.world().setBlock(corePos, controllerState, false);                  // then the assembled swap above
```
Outline the footprint in BLUE before the frame appears, like the Build Tool's preview.

**Fill a Create tank** (repeated in 4 scenes):
```java
scene.world().modifyBlockEntity(tankPos, FluidTankBlockEntity.class, be -> {
    var cap = be.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, be.getBlockPos(), null);
    if (cap != null) { cap.drain(32000, EXECUTE); cap.fill(stack, EXECUTE); }
    be.sendData();                       // required, or the Ponder client won't render it
});
```
Own BEs: fill the tank field directly, then `sendData()` (or `setChanged()`).

**Gradual fill:** `PonderUtils.fillTankGradually(scene, pos, perStep, steps, interval)` (milking station).

**Frozen mob** (no wandering, no walk animation):
```java
var cow = PonderUtils.spawnFrozenMob(scene, PonderUtils.FrozenCow::new, pos, 180f, null);
PonderUtils.moveFrozenMob(scene, cow, newPos);
PonderUtils.discard(scene, cow);
```

**Per-tick motion:** `for (i < N) { modifyEntity(link, …); scene.idle(1); }` (blender blade vortex
using `BlenderBladeBlockEntity.computeTangentPush`, burning sheep). The loop *is* the timeline;
budget its length into the page timing.

**Staging with independent sections:** `showIndependentSection` + `moveSection(link, offset, 0)` to
park a section elsewhere (refinery stacking top layer at −5 Y; gel back row moved −6 Z into view),
`makeSectionIndependent` + `moveSection(…, 15)` to lift a layer and show insertion.

**Belts:** `createItemOnBelt(startPos, UP, stack)` returns a link; consume with
`changeBeltItemTo(link, ItemStack.EMPTY)` when the item enters, together with `flapFunnel`.
Depots: `createItemOnBeltLike` / `removeItemsFromBelt`.

---

## 6. API cheat sheet

**Scene:** `title`, `configureBasePlate`, `scaleSceneView`, `setSceneOffsetY`, `removeShadow`,
`showBasePlate`, `idle`, `idleSeconds`, `addKeyframe`, `addLazyKeyframe`, `rotateCameraY`,
`markAsFinished`, `setNextUpEnabled`, `addInstruction(Consumer<PonderScene>)`.

**world():** `showSection`, `hideSection`, `showIndependentSection(Immediately)`,
`hideIndependentSection`, `makeSectionIndependent`, `moveSection`, `rotateSection`,
`configureCenterOfRotation`, `glueBlockOnto`, `setBlock(s)`, `replaceBlocks`, `modifyBlock(s)`,
`cycleBlockProperty`, `toggleRedstonePower`, `destroyBlock`, `incrementBlockBreakingProgress`,
`restoreBlocks`, `modifyBlockEntity`, `createEntity`, `createItemEntity`, `modifyEntity`,
`modifyEntities`.
Create extras: `setKineticSpeed`, `multiplyKineticSpeed`, `modifyKineticSpeed`,
`createItemOnBelt(Like)`, `removeItemsFromBelt`, `changeBeltItemTo`, `stallBeltItem`, `flapFunnel`,
`instructArm`, `moveDeployer`, `movePulley`, `rotateBearing`, `propagatePipeChange`,
`setFilterData`, `setDisplayBoardText`, `dyeDisplayBoard`, `flashDisplayLink`,
`setCraftingResult`, `connectCrafterInvs`, `toggleControls`, `conductorBlaze`.

**overlay():** `showText(duration)` → `.text/.pointAt/.independent(y)/.placeNearTarget/.colored/.attachKeyFrame`;
`showControls(vec, Pointing, duration)` → `.rightClick/.leftClick/.scroll/.withItem/.whileSneaking/.whileCTRL`;
`showOutline`, `showOutlineWithText`, `chaseBoundingBoxOutline`, `showLine`, `showBigLine`,
`showScrollInput`, `showCenteredScrollInput`, `showFilterSlotInput`.

**effects():** `indicateRedstone`, `indicateSuccess`, `simpleParticleEmitter`,
`particleEmitterWithinBlockSpace`, `emitParticles`, `createRedstoneParticles`; Create:
`rotationSpeedIndicator`, `rotationDirectionIndicator`, `superGlue`.

**special():** `movePointOfInterest`, birbs, minecarts, `hideElement`.

---

## 7. Timing constants

| Name | Ticks | Use |
|---|---|---|
| Opening settle | 20 | after `showBasePlate`, after the subject reveal |
| Lead-in | 20 | element shown → its text |
| Reading gap | 20 | text end → next beat |
| Camera settle | 20 (10 min.) | after `rotateCameraY`; see §4.10 for the easing curve |
| Stagger | 5–10 | between pieces of one reveal |
| Click → effect | 10–20 | `showControls` → state change |

---

## 8. Utility library

**Existing — `PonderGelSprayHelper`** (client-side, built from `createEntity` + per-tick `modifyEntity`):
- `playGelSpray(scene, start, end, flightTicks, tint, sprayTicks[, onFirstImpact])`: gel blobs on
  a flattened ballistic arc, one every 2 ticks. **Blocks the timeline** for
  `sprayTicks + flightTicks`. Use `onFirstImpact` to place gels/recolour blocks at the moment of impact.
- `playTravelingItem(scene, stack, start, end, ticks, bounces)`: item entity sliding/bouncing
  along a path, discarded at the end. Also blocks for `ticks`.
- `arcPosition`, `travelingItemPosition`: pure maths, reusable.

**`PonderUtils`** — use these in all new scenes. All old scenes were migrated to them on
2026-12-09 with no timing change (checked by a tick-by-tick timeline diff). **Blocking** = calls `scene.idle`, so it advances the timeline.

| Helper | Blocking | Replaces |
|---|---|---|
| `OPENING_SETTLE`, `LEAD_IN`, `READ_GAP`, `CAMERA_SETTLE` (all 20) | — | magic numbers (§7) |
| `revealForText(scene, sel[, dir])` | `LEAD_IN` | `showSection` + `idle(20)` before a text |
| `idleAfterText(scene, duration)` | duration + 20 | the reading gap |
| `rotateCamera(scene, degrees)` | 20 | `rotateCameraY` + settle |
| `textStack(scene, stackDuration[, firstY])` → `TextStack.show(key[, y])`, `.idle(t)`, `.advance(t)`, `.idleToEnd([extra])`, `.remaining()` | via `idle` | hand-computed stack durations; each text gets `stackDuration − elapsed`; y is auto-derived from the previous text's English length or given explicitly; throws if the stack has ended or a text isn't lower than the last |
| `setTankFluid`, `fillTank`, `drainTank`, `emptyTank` | — | capability drain/fill/`sendData` block; works on any block with the fluid capability |
| `fillTankGradually(scene, pos, perStep, steps, interval)` | steps × interval | milking-station fill loop |
| `syncToPonderClient(be)` | — | `sendData()` / `setChanged` + block update |
| `spawnFrozenMob(scene, FrozenX::new, pos, yRot, configure)`, `moveFrozenMob(scene, link, pos)`; `FrozenSheep`, `FrozenCow`, `FrozenCreeper`, `FrozenSkeleton`, `FrozenZombie` (walks while moved, punches after `swing`) | — | anonymous `tick()`-override subclass |
| `moveEntity`, `discard` | — | `modifyEntity(setPos…)`, `modifyEntity(Entity::discard)` |
| `spawnItemDisplay(scene, stack, pos, scale, yRot or Quaternionf)`, `rotateItemDisplay`, `rotateDisplay` | — | ~35-line reflection block per held tool |
| `spawnTextDisplay(scene, text, pos, yRot, lineWidth)`, `setDisplayText` | — | text-display reflection; prefer Create's `setDisplayBoardText` on a real board |
| `setLever(scene, pos, powered)` | — | `modifyBlock(LeverBlock.POWERED)` + `indicateRedstone` |
| `assembleRefinery`, `assembleFrackingPylon`, `assembleMultiblock` (generic) | — | assembled-state swap (§5) |
| `placeFrame`, `resizeFrame`, `fillFrame`, `weldFrame(scene, core, at, pointing, from, to, ticks)` | `weldFrame` only | buildable frames (§5) |
| `placeBlocks(scene, sel, state)` | — | `world().setBlocks` for positions outside the schematic's saved blocks, which `setBlocks` silently skips (see §10) |

**`PonderFx`** (added for v0.4): the mod's own effects as Ponder scene elements. None of them
block. `show…` fades the effect in over `ticks`; `remove(scene, link, ticks)` fades it out.
Positions are scene coordinates (`pos.getCenter()`).

| Helper | Draws |
|---|---|
| `showGlareLink(scene, from, to, ticks)` | a GLARE link beam that grows from `from` to `to` (reads as "forming a link"); `remove` retracts it |
| `setGlareLinkBlocked(scene, link, blocked)` | switches a link to the broken, line-of-sight-blocked look |
| `showLightning(scene, from, to, style, seed, ticks)` | a `LightningStyle` arc (Tesla coil, transporter strike); remove after the strike's length |
| `showPingBeam(scene, column, y0, y1, fadeTicks)` | the Resource Resonator's beacon-style ping column |

Link endpoints are block centres, not the exact lens/prism anchor the in-world renderer uses.

Frozen mobs need a never-ticking subclass (`FrozenSheep` etc.; add one per new mob type). A
ticking mob in Ponder walks forever after a teleport (Ponder never updates `xo`), and on a
client-side level `baseTick` clears fire every tick, which would kill `igniteForSeconds` visuals.
`yRot` sets body and head. The old scenes' authored yaws (225°, 180°) never took effect, because
their renderer reads `yBodyRot`, which stayed 0, so the mobs faced away from the camera. They now
use 180° (facing the default camera); use 180 as the default for new scenes.
Display data accessors are resolved once by reflection (Mojang names, stable on NeoForge 1.21.1).

---

## 9. Block-entity Ponder hooks

Machines whose real state comes from server logic (multiblock assembly, recipes, heat) expose
Ponder-only setters, grouped under a `// Ponder Utilities` comment:

| Method | Class | Effect |
|---|---|---|
| `setFalseRenderingLevel(int)` | `RefineryAccessPortBlockEntity`, `FrackingPumpOutletBlockEntity` | render the assembled multiblock at a given height |
| `SetFalseHeatRendering(ExtendedHeatCondition)` | `RefineryAccessPortBlockEntity` | burner/heat visuals |
| `TriggerFalseAnimation()` | `MechanicalForgeMouldBlockEntity` | one press cycle |

Renderers that animate from game time use their own counter in false mode
(`FrackingPumpRenderer.ponderTimer`). v0.4 renderers use **`client.RenderClock`** instead:
`RenderClock.ticks(level)` / `time(level, partialTicks)` read game time in the world and the
Ponder scene's own clock inside Ponder, so a renderer animates in both without a false mode. Use
it in any new renderer that animates from time.

**Client-only NBT [API].** `modifyBlockEntityNBT` calls `read(tag, clientPacket = false)`, so it
can't set keys that a block entity reads only from client packets (for example the telemetry
terminal's `PulseTicks` / `SendPulseTicks`). For those, use `modifyBlockEntity` and call
`be.handleUpdateTag(tag, registryAccess)` with the key added to `be.getUpdateTag(...)`.

**Block entities that never tick on the client** (telemetry terminal, depots, transporter,
radiator, GLARE nodes) never decay timers or animate state changes by themselves in Ponder. The
scene sets each state and clears it again. New v0.4 machines that need a Ponder-only state follow the
same naming, call `sendData()` inside the setter, and are driven via `modifyBlockEntity`.

---

## 10. Gotchas

- **Text keys are positional** (§1). Reordering texts renumbers keys.
- **`Selection` mutability [API]:** a `fromTo` selection returns a *new* compound from
  `add`/`substract`, but a compound selection *mutates itself* and returns `this`. Always `.copy()`
  a compound before deriving from it (`baseLayerSegment.copy().substract(...)`).
- **Fluid changes need `sendData()`** or the Ponder client does not render them.
- **Helpers that loop with `idle(1)` advance time.** Account for the full blocked duration
  when placing texts around `playGelSpray` / per-tick loops.
- **Entities persist** until discarded; discard mobs, item entities and display entities when their
  page ends.
- `scene.title` default text ≠ header shown: the lang `header` is what players see.
- Kinetic blocks in the schematic don't spin until `setKineticSpeed`; creative motors in the
  schematic do nothing visible.
- **Kinetic ratios:** large cog to diagonal small cog is ×−2; small to large is ×−0.5. Set each
  train's speed with its sign, or cogs visibly grind.
- **Belt direction [API]:** items move towards the axis's *negative* end when
  `(speed < 0) XOR (axis == X)`, otherwise towards the positive end. So on an X belt positive speed
  moves items west, and on a Z belt positive speed moves them south.
- **One render type at a time [API].** Ponder renders into a plain buffer source that shares one
  builder between render types. A renderer that fetches several `getBuffer(...)` consumers first
  and then writes into them in turn either crashes ("Not building!") or draws every quad with the
  last texture fetched. That has happened twice, to the GLARE link beam and the assembled Cyclotron. Fetch
  each buffer right before the geometry that uses it, and finish that geometry before fetching the
  next one. The main world often hides this bug, so test new renderers in Ponder.
- **Breaking blocks:** `incrementBlockBreakingProgress` needs 10 calls per block; the 10th
  removes it with particles. Space the calls to time the crack.
- **The scene world is only as big as the schematic's saved blocks [API].** Air isn't saved, so the
  world's box covers only the real blocks. `world().setBlocks`/`setBlock` silently skip any position
  outside it. Use `PonderUtils.placeBlocks`, which sets blocks directly and grows the box.
- **Ponder doesn't load schematic entities [observed].** Entities saved in a schematic (packages,
  train carriages, PUGs, bearing contraptions) are missing from the scene world. All four we tried
  were absent, including a PUG that has no reason to remove itself. Likely cause: Ponder places the
  schematic into a level that can't supply the `ServerLevel` that structure placement uses to
  create entities, so they're dropped silently. So build every entity in the scene with
  `createEntity` (`PackageEntity.fromItemStack`, `new PugEntity(level)`, …), and place a contraption's
  blocks with `placeBlocks` (`LaunchpadPonders.placeCarriage`, the drill pylon arm), turning them
  with `rotateSection` if they move. Read the entity's position and data from the schematic dump.
- **Chapters that "follow up with" another topic:** register the follow-up scenes again after the
  component's own scenes (`ModPonders.glareChapter`, `resonatorChapter`), so they appear as the
  next scenes in that component's Ponder.

---

## 11. Deviations in existing scenes (fixed 2026-12-09)

Fixed by changing text durations and key strings only; no idle or reveal moved.

| Scene | Issue | Fix |
|---|---|---|
| `combustion_chamber` | Stack text_8/9/10: text_10 ended 20 ticks after the others | text_8 360→380, text_9 220→240 (all end together; next text still 10 ticks later) |
| `distillery_basics` | Stack text_4/5/6: text_5 ended 90 ticks early | text_5 120→210 |
| `distillery_basics` | `.text(...text_10)` passed for texts 10–12; two "Page 4" comments | strings → text_11/text_12; "Page 5: Explosions" |
| `advanced_pump` | `.text(...text_4)` passed for text 5 | → text_5 |
| `refinery_crafting`, `refinery_stacking` | final text passed `refinery_basics.text_9` | → `refinery_crafting.text_9` / `refinery_stacking.text_7` |
| `ModPonders` | Glue Pot not in the tag | added |

---

## 12. Workflow: script + schematic → scene

1. **Read the script.** Split it into pages (one per idea) and confirm the scene has one topic;
   split into more scenes if not. Note which lines want a stack.
2. **Map the schematic.** List blocks and coordinates, then write the section & location map:
   subject, each I/O run, kinetic train, hidden sources (never revealed), swap targets.
3. **Plan reveals.** For each text, which section appears 20 ticks before it, and which kinetic /
   fluid / item element turns on.
4. **Write the scene** in the template order; durations from §4.4; gaps from §7.
5. **Stacks:** compute each text's duration so all end together; set y-offsets.
6. **Lang:** add `header` + `text_1…n` in call order; make the in-code strings match.
7. **Register:** `forComponents(...)` for every component that teaches this topic, in chain
   order; add new components to the tag.
8. **BE hooks** if the machine needs a Ponder-only visual state.
9. **Verify in-game:** text overlap, stack alignment, pointer targets, nothing visible before its
   topic, every entity discarded, scene ends cleanly.

### Review checklist

- [ ] One topic; title id unique; header in lang
- [ ] Section map declared before any instruction
- [ ] Only the subject visible at start
- [ ] Every element appears ~20 ticks before its text
- [ ] Kinetics/fluids/items idle until their topic (unless short scene)
- [ ] Each page has a keyframe and a `// --- Page N` comment
- [ ] `idle ≈ duration + 20` after each text
- [ ] Stacks: downward y, same end tick, all `independent`
- [ ] `.text(...)` strings match positional keys; lang complete
- [ ] Compound selections `.copy()`'d before reuse
- [ ] Entities discarded; camera rotated back; `markAsFinished()`
- [ ] Registered under every relevant component; tag updated

## Related

- [[Codebase Overview]]
