package com.resourceful_refinement.content.hoverpack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.resourceful_refinement.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Client-side thruster exhaust for the Hoverpack: a short trail of blue flames out of each thruster's jet while gliding,
 * and a stronger burst for a moment after a launch.
 *
 * <p>Exhaust positions come from the rendered model. {@link HoverpackWingsLayer} reports where each jet sits relative
 * to the wearer every frame ({@link #capture}); the client tick then emits particles along the path each jet travelled
 * since the last tick, so the trail stays continuous at glide speed. When the wearer hasn't been rendered recently
 * (e.g. the local player in first person) an approximate body-relative position is used instead.</p>
 */
@OnlyIn(Dist.CLIENT)
public final class HoverpackExhaustFx {

    /** Ticks of boosted exhaust after a launch. */
    private static final int BOOST_TICKS = 15;
    /** Particles per jet per tick while gliding / while boosting. */
    private static final int GLIDE_PARTICLES = 2;
    private static final int BOOST_PARTICLES = 5;
    /** Extra particles per jet in the instant of a launch. */
    private static final int LAUNCH_BURST_PARTICLES = 10;
    /** Particle speed along the jet direction while gliding / while boosting, in blocks per tick. */
    private static final double GLIDE_JET_SPEED = 0.04;
    private static final double BOOST_JET_SPEED = 0.14;
    private static final double JITTER = 0.015;
    /** Boosted particles are drawn larger. */
    private static final float BOOST_SCALE = 1.6F;
    /** A capture older than this many ticks is ignored in favour of the approximate position. */
    private static final int CAPTURE_MAX_AGE = 2;
    /** A captured jet further than this from its wearer came from a non-world render (e.g. the inventory preview). */
    private static final double MAX_CAPTURE_DISTANCE_SQR = 3.0 * 3.0;
    /** Trail segments longer than this (teleports, respawns) aren't filled in. */
    private static final double MAX_SEGMENT_SQR = 8.0 * 8.0;

    private static final Map<LivingEntity, State> STATES = new WeakHashMap<>();

    private HoverpackExhaustFx() {}

    /** Called from the render layer after posing the model: records each jet's position relative to the wearer. */
    public static void capture(LivingEntity entity, PoseStack poseStack, HoverpackWingsModel<?> model, float partialTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || entity.level() != minecraft.level) {
            return;
        }
        // Entity render poses are camera-relative; the camera position takes them back to world space.
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        Vec3 base = entity.getPosition(partialTicks);
        Vector3f pos = new Vector3f();
        Vector3f dir = new Vector3f();
        Vec3[] offsets = new Vec3[2];
        Vec3[] dirs = new Vec3[2];
        for (int side = 0; side < 2; side++) {
            model.exhaust(poseStack, side == 0, pos, dir);
            Vec3 offset = new Vec3(camera.x + pos.x() - base.x, camera.y + pos.y() - base.y, camera.z + pos.z() - base.z);
            if (offset.lengthSqr() > MAX_CAPTURE_DISTANCE_SQR || !Float.isFinite(dir.x())) {
                return;
            }
            offsets[side] = offset;
            dirs[side] = new Vec3(dir.x(), dir.y(), dir.z());
        }
        State state = STATES.computeIfAbsent(entity, e -> new State());
        state.capturedOffsets = offsets;
        state.capturedDirs = dirs;
        state.captureTick = minecraft.level.getGameTime();
    }

    /** A launch was confirmed by the server for {@code entityId}: start the boosted exhaust. */
    public static void onLaunch(int entityId) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        Entity entity = level.getEntity(entityId);
        if (entity instanceof LivingEntity living) {
            State state = STATES.computeIfAbsent(living, e -> new State());
            state.boostTicks = BOOST_TICKS;
            state.burstPending = true;
        }
    }

    /** Emits exhaust for every Hoverpack wearer in view. Called once per client tick. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.isPaused()) {
            return;
        }
        ParticleStatus status = minecraft.options.particles().get();
        for (AbstractClientPlayer player : level.players()) {
            State state = STATES.get(player);
            boolean wearing = player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof HoverpackItem;
            boolean gliding = wearing && player.isFallFlying();
            boolean boosting = wearing && state != null && state.boostTicks > 0;
            if (!gliding && !boosting) {
                if (state != null) {
                    state.lastJets = null;
                    state.boostTicks = 0;
                    state.burstPending = false;
                }
                continue;
            }
            if (state == null) {
                state = new State();
                STATES.put(player, state);
            }
            emit(minecraft, level, player, state, boosting, status);
            if (state.boostTicks > 0) {
                state.boostTicks--;
            }
        }
    }

    private static void emit(Minecraft minecraft, ClientLevel level, AbstractClientPlayer player, State state,
                             boolean boosting, ParticleStatus status) {
        Vec3[] jets = new Vec3[2];
        Vec3[] dirs = new Vec3[2];
        resolveJets(level, player, state, jets, dirs);

        RandomSource random = level.random;
        int perTick = boosting ? BOOST_PARTICLES : GLIDE_PARTICLES;
        double speed = boosting ? BOOST_JET_SPEED : GLIDE_JET_SPEED;
        float scale = boosting ? BOOST_SCALE : 1.0F;
        for (int side = 0; side < 2; side++) {
            Vec3 to = jets[side];
            Vec3 from = state.lastJets != null ? state.lastJets[side] : null;
            if (from == null || from.distanceToSqr(to) > MAX_SEGMENT_SQR) {
                from = to;
            }
            // Spread this tick's particles along the jet's path since last tick, newest at the jet itself.
            for (int i = 1; i <= perTick; i++) {
                spawn(minecraft, random, from.lerp(to, (double) i / perTick), dirs[side], speed, scale, status);
            }
            if (state.burstPending) {
                for (int i = 0; i < LAUNCH_BURST_PARTICLES; i++) {
                    spawn(minecraft, random, to, dirs[side], speed * (0.6 + random.nextDouble()), BOOST_SCALE, status);
                }
            }
        }
        state.burstPending = false;
        state.lastJets = jets;
    }

    /** World positions and directions of both jets this tick, from the latest render capture or an approximation. */
    private static void resolveJets(ClientLevel level, AbstractClientPlayer player, State state, Vec3[] jets, Vec3[] dirs) {
        Vec3 position = player.position();
        if (state.capturedOffsets != null && level.getGameTime() - state.captureTick <= CAPTURE_MAX_AGE) {
            for (int side = 0; side < 2; side++) {
                jets[side] = position.add(state.capturedOffsets[side]);
                dirs[side] = state.capturedDirs[side];
            }
            return;
        }
        // Approximate: behind the body, one jet either side, firing backwards (gliding) or downwards (standing).
        Vec3 forward;
        Vec3 jetDir;
        Vec3 centre;
        if (player.isFallFlying()) {
            forward = player.getViewVector(1.0F);
            jetDir = forward.reverse();
            centre = position.add(0.0, 0.3, 0.0).subtract(forward.scale(0.7));
        } else {
            forward = Vec3.directionFromRotation(0.0F, player.yBodyRot);
            jetDir = new Vec3(0.0, -1.0, 0.0).add(forward.scale(-0.3)).normalize();
            centre = position.add(0.0, 0.6, 0.0).subtract(forward.scale(0.35));
        }
        Vec3 right = forward.cross(new Vec3(0.0, 1.0, 0.0));
        right = right.lengthSqr() < 1.0E-4
                ? Vec3.directionFromRotation(0.0F, player.getYRot() + 90.0F)
                : right.normalize();
        jets[0] = centre.add(right.scale(0.5));
        jets[1] = centre.subtract(right.scale(0.5));
        dirs[0] = jetDir;
        dirs[1] = jetDir;
    }

    private static void spawn(Minecraft minecraft, RandomSource random, Vec3 at, Vec3 dir, double speed, float scale,
                              ParticleStatus status) {
        if (status == ParticleStatus.MINIMAL || (status == ParticleStatus.DECREASED && random.nextInt(3) != 0)) {
            return;
        }
        double vx = dir.x * speed + Mth.nextDouble(random, -JITTER, JITTER);
        double vy = dir.y * speed + Mth.nextDouble(random, -JITTER, JITTER);
        double vz = dir.z * speed + Mth.nextDouble(random, -JITTER, JITTER);
        Particle particle = minecraft.particleEngine.createParticle(ModParticles.HOVERPACK_EXHAUST.get(),
                at.x, at.y, at.z, vx, vy, vz);
        if (particle != null && scale != 1.0F) {
            particle.scale(scale);
        }
    }

    private static final class State {
        Vec3[] capturedOffsets;
        Vec3[] capturedDirs;
        long captureTick = Long.MIN_VALUE;
        Vec3[] lastJets;
        int boostTicks;
        boolean burstPending;
    }
}
