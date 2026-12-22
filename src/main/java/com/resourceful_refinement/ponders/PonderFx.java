package com.resourceful_refinement.ponders;

import com.mojang.blaze3d.vertex.PoseStack;
import com.resourceful_refinement.client.fx.lightning.LightningRenderer;
import com.resourceful_refinement.client.fx.lightning.LightningStyle;
import com.resourceful_refinement.content.glare.GlareSavedData;
import com.resourceful_refinement.content.glare.rendering.GlareClientLinks;
import com.resourceful_refinement.content.resonator.ping.PingBeaconRenderer;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.element.AnimatedSceneElementBase;
import net.createmod.ponder.foundation.element.ElementLinkImpl;
import net.createmod.ponder.foundation.instruction.FadeOutOfSceneInstruction;
import net.createmod.ponder.foundation.instruction.TickingInstruction;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;

/**
 * World-space effects that the mod normally draws from server data or into the main world, which a
 * Ponder level never receives: GLARE links, lightning arcs and the Resource Resonator's ping beam.
 *
 * <p>Each effect is a scene element. {@code show…} fades it in over {@code ticks} (GLARE links grow
 * from {@code from} to {@code to} instead, which reads as "forming a link"), and {@link #remove}
 * fades it out. Positions are scene coordinates, e.g. {@code util.grid().at(x, y, z).getCenter()}.
 * None of these calls blocks the timeline.</p>
 */
public final class PonderFx {

    private PonderFx() {}

    /** A GLARE link beam between two nodes, drawn from {@code from} towards {@code to} over {@code ticks}. */
    public static ElementLink<FxElement> showGlareLink(CreateSceneBuilder scene, Vec3 from, Vec3 to, int ticks) {
        FxElement element = new FxElement((world, ms, buffer, fade, time, e) -> {
            Vec3 end = from.lerp(to, fade);
            GlareSavedData.LinkValidity validity = e.blocked ? GlareSavedData.LinkValidity.BLOCKED : GlareSavedData.LinkValidity.VALID;
            GlareClientLinks.renderBeam(ms, buffer, from, end, validity, time);
        });
        return add(scene, element, ticks);
    }

    /** Switches a GLARE link between its normal look and the broken, line-of-sight-blocked look. */
    public static void setGlareLinkBlocked(CreateSceneBuilder scene, ElementLink<FxElement> link, boolean blocked) {
        scene.addInstruction(ponderScene -> ponderScene.runWith(link, e -> e.blocked = blocked));
    }

    /**
     * An animated lightning arc between two points, re-striking on its style's own schedule while it
     * is shown. Remove it after the strike's duration.
     */
    public static ElementLink<FxElement> showLightning(CreateSceneBuilder scene, Vec3 from, Vec3 to, LightningStyle style,
                                                       long seed, int fadeTicks) {
        FxElement element = new FxElement((world, ms, buffer, fade, time, e) ->
                LightningRenderer.render(ms, buffer, from, to, style, seed, time, fade));
        return add(scene, element, fadeTicks);
    }

    /** The Resource Resonator's ping beam: a beacon-style column centred on {@code column}'s x/z, from y0 to y1. */
    public static ElementLink<FxElement> showPingBeam(CreateSceneBuilder scene, Vec3 column, int y0, int y1, int fadeTicks) {
        FxElement element = new FxElement((world, ms, buffer, fade, time, e) ->
                PingBeaconRenderer.renderBeam(ms, buffer, (float) column.x, (float) column.z, y0, y1, time, fade));
        return add(scene, element, fadeTicks);
    }

    /** Fades an effect out over {@code ticks} (GLARE links retract back to their start). */
    public static void remove(CreateSceneBuilder scene, ElementLink<FxElement> link, int ticks) {
        scene.addInstruction(new FadeOutOfSceneInstruction<>(Math.max(1, ticks), null, link));
    }

    private static ElementLink<FxElement> add(CreateSceneBuilder scene, FxElement element, int ticks) {
        ElementLink<FxElement> link = new ElementLinkImpl<>(FxElement.class);
        scene.addInstruction(new FadeIn(element, link, Math.max(1, ticks)));
        return link;
    }

    @FunctionalInterface
    public interface FxRenderer {
        void render(PonderLevel world, PoseStack ms, MultiBufferSource buffer, float fade, float time, FxElement element);
    }

    /** A scene element that draws one effect in scene coordinates. */
    public static final class FxElement extends AnimatedSceneElementBase {
        private final FxRenderer renderer;
        private boolean blocked;

        private FxElement(FxRenderer renderer) {
            this.renderer = renderer;
        }

        @Override
        protected void renderLast(PonderLevel world, MultiBufferSource buffer, GuiGraphics graphics, float fade, float pt) {
            if (fade <= 0.001f)
                return;
            PoseStack ms = graphics.pose();
            ms.pushPose();
            renderer.render(world, ms, buffer, fade, AnimationTickHolder.getRenderTime(world), this);
            ms.popPose();
        }
    }

    /** Adds the element and eases its fade from 0 to 1, like Ponder's own fade-in but without a slide. */
    private static final class FadeIn extends TickingInstruction {
        private final FxElement element;
        private final ElementLink<FxElement> link;

        private FadeIn(FxElement element, ElementLink<FxElement> link, int ticks) {
            super(false, ticks);
            this.element = element;
            this.link = link;
        }

        @Override
        protected void firstTick(PonderScene scene) {
            super.firstTick(scene);
            element.blocked = false;
            scene.addElement(element);
            scene.linkElement(element, link);
            element.setVisible(true);
            element.setFade(0);
            element.setFadeVec(Vec3.ZERO);
        }

        @Override
        public void tick(PonderScene scene) {
            super.tick(scene);
            float remaining = remainingTicks / (float) totalTicks;
            element.setFade(1 - remaining * remaining);
        }
    }
}
