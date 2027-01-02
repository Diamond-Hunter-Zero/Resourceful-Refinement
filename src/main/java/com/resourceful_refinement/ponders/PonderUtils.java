package com.resourceful_refinement.ponders;

import net.minecraft.core.particles.ParticleTypes;
import net.createmod.catnip.math.Pointing;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import com.resourceful_refinement.registry.ModItems;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.mojang.math.Axis;
import com.resourceful_refinement.content.fracking_pump.FrackingPumpOutletBlockEntity;
import com.resourceful_refinement.content.refinery.RefineryAccessPortBlock;
import com.resourceful_refinement.content.refinery.RefineryAccessPortBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.TextElementBuilder;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Display;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.lang.reflect.Field;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Shared choreography helpers for Resourceful Refinement Ponder scenes.
 * See {@code Resourceful Refinement Design Docs/Ponder Authoring Guide.md} for the rules these encode.
 *
 * <p>Methods marked <b>blocking</b> call {@code scene.idle(...)} and so advance the scene timeline;
 * every other method schedules instructions at the current tick and takes no time.</p>
 */
public final class PonderUtils {

    // -------------------------------------------------------------------------
    // Timing constants (Guide §7)
    // -------------------------------------------------------------------------

    /** Settle after {@code showBasePlate()} and after the opening subject reveal. */
    public static final int OPENING_SETTLE = 20;
    /** Element shown, then its text: gives the player time to look at it first. */
    public static final int LEAD_IN = 20;
    /** Tail after a text's duration before the next beat. */
    public static final int READ_GAP = 20;
    /** Settle after {@code rotateCameraY} before the next text. */
    public static final int CAMERA_SETTLE = 20;

    private PonderUtils() {}

    // -------------------------------------------------------------------------
    // Pacing
    // -------------------------------------------------------------------------

    /** <b>Blocking.</b> Shows a section, then waits {@link #LEAD_IN} so its text can follow immediately. */
    public static void revealForText(CreateSceneBuilder scene, Selection selection, Direction fadeInDirection) {
        scene.world().showSection(selection, fadeInDirection);
        scene.idle(LEAD_IN);
    }

    /** <b>Blocking.</b> Shows a section from above ({@link Direction#DOWN}), then waits {@link #LEAD_IN}. */
    public static void revealForText(CreateSceneBuilder scene, Selection selection) {
        revealForText(scene, selection, Direction.DOWN);
    }

    /** <b>Blocking.</b> Waits out a text of {@code textDuration} plus {@link #READ_GAP}. */
    public static void idleAfterText(CreateSceneBuilder scene, int textDuration) {
        scene.idle(textDuration + READ_GAP);
    }

    /** <b>Blocking.</b> Rotates the camera and waits {@link #CAMERA_SETTLE}. Rotate back the same way afterwards. */
    public static void rotateCamera(CreateSceneBuilder scene, float degrees) {
        scene.rotateCameraY(degrees);
        scene.idle(CAMERA_SETTLE);
    }

    // -------------------------------------------------------------------------
    // Stacked text (Guide §4.8)
    // -------------------------------------------------------------------------

    /** Starts a text stack lasting {@code stackDuration} ticks from now, with the first text at {@code y = 0}. */
    public static TextStack textStack(CreateSceneBuilder scene, int stackDuration) {
        return new TextStack(scene, stackDuration, 0);
    }

    /** Starts a text stack lasting {@code stackDuration} ticks; use {@code firstY = -8} for a three-high stack. */
    public static TextStack textStack(CreateSceneBuilder scene, int stackDuration, int firstY) {
        return new TextStack(scene, stackDuration, firstY);
    }

    /**
     * Shows several independent texts that stack downward and all exit on the same tick.
     * Each text is given {@code stackDuration - elapsed} as its duration, so they cannot drift apart.
     * Route all waiting inside the stack through {@link #idle(int)}, or report time spent in other blocking
     * helpers (gel sprays, per-tick loops) with {@link #advance(int)}.
     *
     * <pre>{@code
     * TextStack stack = PonderUtils.textStack(scene, 220);
     * stack.show("resourceful_refinement.ponder.example.text_3");
     * stack.idle(120);
     * stack.show("resourceful_refinement.ponder.example.text_4");   // y and duration (100) derived
     * stack.idleToEnd();                                            // 100 + READ_GAP
     * }</pre>
     */
    public static final class TextStack {

        private final CreateSceneBuilder scene;
        private final int stackDuration;
        private int elapsed;
        private int nextY;
        private int lastY;
        private boolean started;

        private TextStack(CreateSceneBuilder scene, int stackDuration, int firstY) {
            this.scene = scene;
            this.stackDuration = stackDuration;
            this.nextY = firstY;
        }

        /** Shows the next text under the previous one, deriving the y-offset from the previous text's length. */
        public TextElementBuilder show(String langKey) {
            return show(langKey, nextY);
        }

        /** Shows the next text at an explicit y-offset (pixels from the top of the text area). */
        public TextElementBuilder show(String langKey, int y) {
            int duration = remaining();
            if (duration <= 0)
                throw new IllegalStateException("Ponder text stack already ended (" + elapsed + "/" + stackDuration
                        + " ticks) before showing " + langKey);
            if (started && y <= lastY)
                throw new IllegalStateException("Ponder stacked text must stack downward: " + langKey
                        + " at y=" + y + " is not below y=" + lastY);

            started = true;
            lastY = y;
            nextY = y + stepFor(langKey);
            return scene.overlay().showText(duration)
                    .text(langKey)
                    .independent(y);
        }

        /** <b>Blocking.</b> Idles the scene and counts the time against the stack. */
        public TextStack idle(int ticks) {
            scene.idle(ticks);
            elapsed += ticks;
            return this;
        }

        /** Counts time already spent by another blocking helper, without idling again. */
        public TextStack advance(int ticks) {
            elapsed += ticks;
            return this;
        }

        /** <b>Blocking.</b> Idles until every text in the stack has exited, plus {@link #READ_GAP}. */
        public void idleToEnd() {
            idleToEnd(READ_GAP);
        }

        /** <b>Blocking.</b> Idles until every text in the stack has exited, plus {@code extraTicks}. */
        public void idleToEnd(int extraTicks) {
            idle(Math.max(0, remaining()) + extraTicks);
        }

        /** Ticks left before the whole stack exits. */
        public int remaining() {
            return stackDuration - elapsed;
        }

        /** Vertical space a text takes, from its resolved English length. Measured from existing scenes. */
        private static int stepFor(String langKey) {
            int length = Language.getInstance().getOrDefault(langKey).length();
            if (length <= 50) return 32;
            if (length <= 90) return 40;
            if (length <= 125) return 56;
            return 64;
        }
    }

    // -------------------------------------------------------------------------
    // Fluids
    // -------------------------------------------------------------------------

    /** Replaces the contents of the fluid handler at {@code pos} (any block exposing the fluid capability). */
    public static void setTankFluid(CreateSceneBuilder scene, BlockPos pos, FluidStack stack) {
        modifyFluidHandler(scene, pos, handler -> {
            handler.drain(Integer.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE);
            if (!stack.isEmpty())
                handler.fill(stack.copy(), IFluidHandler.FluidAction.EXECUTE);
        });
    }

    /** Adds {@code stack} to the fluid handler at {@code pos}. */
    public static void fillTank(CreateSceneBuilder scene, BlockPos pos, FluidStack stack) {
        modifyFluidHandler(scene, pos, handler -> handler.fill(stack.copy(), IFluidHandler.FluidAction.EXECUTE));
    }

    /** Removes up to {@code amount} mB from the fluid handler at {@code pos}. */
    public static void drainTank(CreateSceneBuilder scene, BlockPos pos, int amount) {
        modifyFluidHandler(scene, pos, handler -> handler.drain(amount, IFluidHandler.FluidAction.EXECUTE));
    }

    /** Empties the fluid handler at {@code pos}. */
    public static void emptyTank(CreateSceneBuilder scene, BlockPos pos) {
        drainTank(scene, pos, Integer.MAX_VALUE);
    }

    /**
     * <b>Blocking</b> for {@code steps * intervalTicks}. Adds {@code perStep} to the tank {@code steps} times,
     * {@code intervalTicks} apart, so the fluid level visibly rises.
     */
    public static void fillTankGradually(CreateSceneBuilder scene, BlockPos pos, FluidStack perStep, int steps, int intervalTicks) {
        for (int i = 0; i < steps; i++) {
            fillTank(scene, pos, perStep);
            scene.idle(intervalTicks);
        }
    }

    private static void modifyFluidHandler(CreateSceneBuilder scene, BlockPos pos, Consumer<IFluidHandler> action) {
        scene.world().modifyBlockEntity(pos, BlockEntity.class, be -> {
            Level level = be.getLevel();
            if (level == null)
                return;
            IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, be.getBlockPos(), null);
            if (handler == null)
                return;
            action.accept(handler);
            syncToPonderClient(be);
        });
    }

    /** Pushes block-entity changes to the Ponder renderer; fluid and visual changes don't render without it. */
    public static void syncToPonderClient(BlockEntity be) {
        if (be instanceof SmartBlockEntity smart) {
            smart.sendData();
            return;
        }
        be.setChanged();
        Level level = be.getLevel();
        if (level != null)
            level.sendBlockUpdated(be.getBlockPos(), be.getBlockState(), be.getBlockState(), 3);
    }

    // -------------------------------------------------------------------------
    // Mobs
    // -------------------------------------------------------------------------

    /**
     * Spawns a mob that stands completely still. Pass one of the tick-suppressed classes below
     * ({@code FrozenSheep::new}, {@code FrozenCow::new}, {@code FrozenCreeper::new}); for a new mob type,
     * add a matching four-line class here.
     *
     * <p>Because a frozen mob never ticks, its body and head keep whatever rotation they are given here,
     * and effects that ticking would clear (fire from {@code igniteForSeconds}) stay visible.</p>
     *
     * @param yRot      facing in degrees (0 = south / +Z), applied to body and head
     * @param configure extra setup (colour, held items, ...); may be {@code null}
     */
    public static <T extends Mob> ElementLink<EntityElement> spawnFrozenMob(
            CreateSceneBuilder scene, Function<Level, T> frozenFactory, Vec3 pos, float yRot, @Nullable Consumer<T> configure) {
        return scene.world().createEntity(level -> {
            T mob = frozenFactory.apply(level);
            mob.setPos(pos);
            mob.setNoAi(true);
            mob.setYRot(yRot);
            mob.yRotO = yRot;
            mob.setYBodyRot(yRot);
            mob.yBodyRotO = yRot;
            mob.setYHeadRot(yRot);
            mob.yHeadRotO = yRot;
            mob.walkAnimation.setSpeed(0f);
            if (configure != null)
                configure.accept(mob);
            return mob;
        });
    }

    /** Teleports a frozen mob. */
    public static void moveFrozenMob(CreateSceneBuilder scene, ElementLink<EntityElement> link, Vec3 pos) {
        scene.world().modifyEntity(link, entity -> {
            entity.setPos(pos);
            entity.setDeltaMovement(Vec3.ZERO);
        });
    }

    /** Sheep that never ticks: no AI, physics, or walk animation. */
    public static class FrozenSheep extends Sheep {
        public FrozenSheep(Level level) { super(EntityType.SHEEP, level); }
        @Override public void tick() { this.walkAnimation.update(0f, 0f); }
    }

    /** Cow that never ticks: no AI, physics, or walk animation. */
    public static class FrozenCow extends Cow {
        public FrozenCow(Level level) { super(EntityType.COW, level); }
        @Override public void tick() { this.walkAnimation.update(0f, 0f); }
    }

    /** Creeper that never ticks: no AI, physics, swelling, or walk animation. */
    public static class FrozenCreeper extends Creeper {
        public FrozenCreeper(Level level) { super(EntityType.CREEPER, level); }
        @Override public void tick() { this.walkAnimation.update(0f, 0f); }
    }

    /** Zombie with no AI or physics. It still plays its walk while being moved, and its punch after {@code swing}. */
    public static class FrozenZombie extends Zombie {
        private Vec3 lastPos = Vec3.ZERO;

        public FrozenZombie(Level level) { super(EntityType.ZOMBIE, level); }

        @Override public void tick() {
            this.oAttackAnim = this.attackAnim;
            this.updateSwingTime();
            double moved = this.position().distanceTo(this.lastPos);
            this.lastPos = this.position();
            this.walkAnimation.update(moved > 0.5 ? 0f : (float) Math.min(1, moved * 8), 0.4f);
        }
    }

    /** Skeleton that never ticks: no AI, physics, or walk animation. */
    public static class FrozenSkeleton extends Skeleton {
        public FrozenSkeleton(Level level) { super(EntityType.SKELETON, level); }
        @Override public void tick() { this.walkAnimation.update(0f, 0f); }
    }

    // -------------------------------------------------------------------------
    // Entities (generic)
    // -------------------------------------------------------------------------

    /** Moves any scene entity (item display, item, mob that isn't frozen). */
    public static void moveEntity(CreateSceneBuilder scene, ElementLink<EntityElement> link, Vec3 pos) {
        scene.world().modifyEntity(link, entity -> {
            entity.setPos(pos);
            entity.setDeltaMovement(Vec3.ZERO);
        });
    }

    /**
     * Glides a scene entity (usually an item display) from {@code from} to {@code to} over {@code ticks}, eased in and
     * out. Blocking: advances the timeline by {@code ticks}. Inside a {@link TextStack}, follow it with
     * {@code stack.advance(ticks)}.
     */
    public static void slideEntity(CreateSceneBuilder scene, ElementLink<EntityElement> link, Vec3 from, Vec3 to, int ticks) {
        for (int i = 1; i <= ticks; i++) {
            double t = (double) i / ticks;
            double eased = t * t * (3 - 2 * t);
            moveEntity(scene, link, from.lerp(to, eased));
            scene.idle(1);
        }
    }

    /**
     * Places blocks anywhere, including outside the schematic's saved blocks. A Ponder world is only as big
     * as the blocks its schematic stores (air is not stored), and {@code world().setBlocks} silently skips
     * positions outside it, e.g. the arm of a contraption that the schematic saved as an entity. This sets
     * the blocks directly, which grows the world to fit them.
     */
    public static void placeBlocks(CreateSceneBuilder scene, Selection selection, BlockState state) {
        scene.addInstruction(ponderScene -> {
            selection.forEach(pos -> ponderScene.getWorld().setBlockAndUpdate(pos, state));
            ponderScene.forEach(WorldSectionElement.class, WorldSectionElement::queueRedraw);
        });
    }

    /** Removes a scene entity. Discard every entity when its page ends. */
    public static void discard(CreateSceneBuilder scene, ElementLink<EntityElement> link) {
        scene.world().modifyEntity(link, Entity::discard);
    }

    // -------------------------------------------------------------------------
    // Display entities (held tools, readouts)
    // -------------------------------------------------------------------------

    /**
     * Spawns a floating item, e.g. a hosegun representing the player's held tool.
     *
     * @param scale    uniform scale (existing scenes use 2 for tools, 1.25 for small items)
     * @param yRotDeg  rotation about the vertical axis, in degrees
     */
    public static ElementLink<EntityElement> spawnItemDisplay(
            CreateSceneBuilder scene, ItemStack stack, Vec3 pos, float scale, float yRotDeg) {
        return spawnItemDisplay(scene, stack, pos, scale, yRotation(yRotDeg));
    }

    /** As {@link #spawnItemDisplay(CreateSceneBuilder, ItemStack, Vec3, float, float)} with a full rotation. */
    public static ElementLink<EntityElement> spawnItemDisplay(
            CreateSceneBuilder scene, ItemStack stack, Vec3 pos, float scale, Quaternionf rotation) {
        return scene.world().createEntity(level -> {
            Display.ItemDisplay display = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
            display.setPos(pos);
            display.getEntityData().set(DisplayAccessors.ITEM_STACK, stack.copy());
            display.getEntityData().set(DisplayAccessors.SCALE, new Vector3f(scale, scale, scale));
            display.getEntityData().set(DisplayAccessors.RIGHT_ROTATION, rotation);
            return display;
        });
    }

    /** Re-aims a display entity about the vertical axis, e.g. tilting a hosegun before it fires. */
    public static void rotateItemDisplay(CreateSceneBuilder scene, ElementLink<EntityElement> link, float yRotDeg) {
        rotateDisplay(scene, link, yRotation(yRotDeg));
    }

    /** Sets a display entity's full rotation. */
    public static void rotateDisplay(CreateSceneBuilder scene, ElementLink<EntityElement> link, Quaternionf rotation) {
        scene.world().modifyEntity(link, entity -> {
            if (entity instanceof Display)
                entity.getEntityData().set(DisplayAccessors.RIGHT_ROTATION, rotation);
        });
    }

    /**
     * Spawns floating text, e.g. a readout on a display board. When the scene shows a real Create
     * Display Board, prefer {@code scene.world().setDisplayBoardText(...)}.
     *
     * @param lineWidth wrap width in pixels (existing scenes use 160)
     */
    public static ElementLink<EntityElement> spawnTextDisplay(
            CreateSceneBuilder scene, Component text, Vec3 pos, float yRotDeg, int lineWidth) {
        return scene.world().createEntity(level -> {
            Display.TextDisplay display = new Display.TextDisplay(EntityType.TEXT_DISPLAY, level);
            display.setPos(pos);
            display.getEntityData().set(DisplayAccessors.TEXT, text);
            display.getEntityData().set(DisplayAccessors.LINE_WIDTH, lineWidth);
            display.getEntityData().set(DisplayAccessors.RIGHT_ROTATION, yRotation(yRotDeg));
            return display;
        });
    }

    /** Changes the text of a display spawned by {@link #spawnTextDisplay}. */
    public static void setDisplayText(CreateSceneBuilder scene, ElementLink<EntityElement> link, Component text) {
        scene.world().modifyEntity(link, entity -> {
            if (entity instanceof Display.TextDisplay)
                entity.getEntityData().set(DisplayAccessors.TEXT, text);
        });
    }

    private static Quaternionf yRotation(float degrees) {
        return new Quaternionf().mul(Axis.YP.rotationDegrees(degrees));
    }

    /**
     * Private vanilla {@link Display} data accessors, resolved once. NeoForge 1.21 runs on Mojang names,
     * so the field names are stable for this Minecraft version.
     */
    private static final class DisplayAccessors {
        static final EntityDataAccessor<ItemStack> ITEM_STACK = accessor(Display.ItemDisplay.class, "DATA_ITEM_STACK_ID");
        static final EntityDataAccessor<Vector3f> SCALE = accessor(Display.class, "DATA_SCALE_ID");
        static final EntityDataAccessor<Quaternionf> RIGHT_ROTATION = accessor(Display.class, "DATA_RIGHT_ROTATION_ID");
        static final EntityDataAccessor<Component> TEXT = accessor(Display.TextDisplay.class, "DATA_TEXT_ID");
        static final EntityDataAccessor<Integer> LINE_WIDTH = accessor(Display.TextDisplay.class, "DATA_LINE_WIDTH_ID");

        @SuppressWarnings("unchecked")
        private static <T> EntityDataAccessor<T> accessor(Class<?> owner, String name) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                return (EntityDataAccessor<T>) field.get(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Ponder display helper could not access " + owner.getSimpleName() + "." + name, e);
            }
        }
    }

    // -------------------------------------------------------------------------
    // Redstone
    // -------------------------------------------------------------------------

    /** Flips a lever and shows the redstone indicator on it. */
    public static void setLever(CreateSceneBuilder scene, BlockPos leverPos, boolean powered) {
        scene.world().modifyBlock(leverPos, state -> state.setValue(LeverBlock.POWERED, powered), false);
        scene.effects().indicateRedstone(leverPos);
    }

    // -------------------------------------------------------------------------
    // Buildable frames
    // -------------------------------------------------------------------------

    private static final int WELD_INTERVAL = 5;

    /** Replaces the block at {@code core} with an empty frame. Show only that block's section: it draws the whole frame. */
    public static void placeFrame(CreateSceneBuilder scene, BlockPos core, BuildableDefinition buildable, BuildableSize size, Direction front) {
        scene.world().setBlock(core, ModBlocks.BUILDABLE_FRAME_CORE.get().defaultBlockState(), false);
        scene.world().modifyBlockEntity(core, BuildableFrameCoreBlockEntity.class,
                frame -> frame.initialise(BuildableInstance.create(buildable, size, front), new CompoundTag()));
    }

    public static void resizeFrame(CreateSceneBuilder scene, BlockPos core, BuildableSize size) {
        scene.world().modifyBlockEntity(core, BuildableFrameCoreBlockEntity.class, frame -> frame.initialise(frame.instance().resized(size), frame.remains()));
    }

    /** Fills a frame up to a share of its cost, from 0 to 1. */
    public static void fillFrame(CreateSceneBuilder scene, BlockPos core, float progress) {
        scene.world().modifyBlockEntity(core, BuildableFrameCoreBlockEntity.class, frame -> {
            // A new instance is how the frame's display notices that it has changed
            BuildableInstance instance = frame.instance().resized(frame.instance().size());
            List<SizedIngredient> requirements = instance.requirements(frame.getLevel().getRecipeManager());
            if (requirements == null) return;
            while (instance.ledger().progress(requirements) < progress - 1e-4f) instance.ledger().addNextMissing(requirements);
            frame.initialise(instance, frame.remains());
        });
    }

    /** <b>Blocking.</b> Welds a frame with the Build Tool, held at {@code at}, between two shares of its cost. */
    public static void weldFrame(CreateSceneBuilder scene, BlockPos core, Vec3 at, Pointing pointing, float from, float to, int ticks) {
        scene.overlay().showControls(at, pointing, ticks).rightClick().withItem(new ItemStack(ModItems.BUILD_TOOL.get()));
        int welds = ticks / WELD_INTERVAL;
        for (int i = 1; i <= welds; i++) {
            fillFrame(scene, core, from + (to - from) * i / welds);
            scene.effects().emitParticles(at, scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, Vec3.ZERO), 2, 1);
            scene.idle(WELD_INTERVAL);
        }
    }

    // -------------------------------------------------------------------------
    // Multiblocks (Guide §5)
    // -------------------------------------------------------------------------

    /**
     * Shows a Fluid Refinery as assembled: the access port renders the structure at {@code height}
     * layers and gets {@code ASSEMBLED = true}.
     *
     * @param members structure blocks to clear because the port now renders them; {@code null} when they
     *                were never shown (scene opens on an already-assembled refinery)
     */
    public static void assembleRefinery(CreateSceneBuilder scene, BlockPos accessPortPos, int height, @Nullable Selection members) {
        if (members != null)
            scene.world().replaceBlocks(members, Blocks.AIR.defaultBlockState(), false);
        scene.world().modifyBlockEntity(accessPortPos, RefineryAccessPortBlockEntity.class,
                be -> be.setFalseRenderingLevel(height));
        scene.world().modifyBlock(accessPortPos,
                state -> state.setValue(RefineryAccessPortBlock.ASSEMBLED, true), false);
    }

    /**
     * Shows a Fracking Pylon as assembled at {@code height}.
     *
     * @param members structure blocks to clear; {@code null} if never shown
     */
    public static void assembleFrackingPylon(CreateSceneBuilder scene, BlockPos outletPos, int height, @Nullable Selection members) {
        if (members != null)
            scene.world().replaceBlocks(members, Blocks.AIR.defaultBlockState(), false);
        scene.world().modifyBlockEntity(outletPos, FrackingPumpOutletBlockEntity.class,
                be -> be.setFalseRenderingLevel(height));
    }

    /**
     * Generic form for new multiblocks: clears {@code members} and runs {@code previewSetter} on the
     * controller block entity (typically a {@code setFalseRenderingLevel} call).
     */
    public static <T extends BlockEntity> void assembleMultiblock(
            CreateSceneBuilder scene, BlockPos controllerPos, Class<T> controllerType,
            Consumer<T> previewSetter, @Nullable Selection members) {
        if (members != null)
            scene.world().replaceBlocks(members, Blocks.AIR.defaultBlockState(), false);
        scene.world().modifyBlockEntity(controllerPos, controllerType, previewSetter);
    }
}
