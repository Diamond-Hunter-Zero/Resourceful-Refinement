package com.resourceful_refinement.content.hoverpack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Blockbench Hoverpack wings: two mirrored wings hinged at the centre of the wearer's back, each carrying a
 * {@code turbine_blades} fan. Shared by the worn {@link HoverpackWingsLayer} and the {@link HoverpackItemRenderer}.
 *
 * <p>The wings follow the vanilla elytra's animation states (rest, crouching, gliding — see
 * {@code ElytraModel#setupAnim}), including the player's smoothed {@code elytraRot*} fields, on top of this model's own
 * authored rest pose. The backward tilt is applied in full, so at rest the wings lean off the back like the elytra; the
 * outward spread is applied relative to the elytra's rest spread, and opens less far in flight.</p>
 *
 * <p>The model is authored with its outer (turbine) face on -Z, Blockbench's front, so renderers draw it turned 180°
 * about Y to put that face away from the wearer. After the turn {@code left_wing} sits on the wearer's +X side, like the
 * elytra's left wing, and {@code right_wing} mirrors it.</p>
 *
 * <p>The turbines idle slowly and spin up with flight speed. Spin is integrated per entity over render time, so speed
 * changes never make the blades jump.</p>
 */
@OnlyIn(Dist.CLIENT)
public class HoverpackWingsModel<T extends LivingEntity> extends EntityModel<T> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "hoverpack_wings"), "main");

    // Vanilla elytra rest pose (its +X wing). The outward spread (Z) is applied as a delta from this so the authored
    // rest spread is kept; the backward tilt (X) is applied in full, so at rest the wings hang off the back like a cape.
    private static final float ELYTRA_REST_X_ROT = (float) (Math.PI / 12);
    private static final float ELYTRA_REST_Z_ROT = (float) (-Math.PI / 12);
    /** Full-glide spread target. The elytra uses -π/2 (wings horizontal); the Hoverpack opens less far. */
    private static final float FLIGHT_Z_ROT = (float) (-Math.PI / 3);

    /**
     * Pushes the zero-thickness inner-face planes (Blockbench export) this far towards the body, in pixels. Exported,
     * each plane is coplanar with its box's outer face; both draw double-sided, so once the wings rotate and the two
     * faces light differently they z-fight. Mirror this in Blockbench if the model is re-exported.
     */
    private static final float INNER_PLANE_OFFSET = 0.05F;

    // Turbine spin speeds, in radians per tick.
    private static final float IDLE_SPIN_SPEED = 0.04F;
    private static final float FLIGHT_SPIN_BASE = 0.2F;
    /** Extra spin per block/tick of flight speed. */
    private static final float FLIGHT_SPIN_PER_SPEED = 0.45F;
    /** Kept under the blades' symmetry angle per frame so fast spin doesn't strobe backwards. */
    private static final float MAX_SPIN_SPEED = 0.9F;
    /** Fraction of the gap to the target speed closed per tick (spin-up/spin-down rate). */
    private static final float SPIN_RESPONSE = 0.1F;
    /** Longest step integrated at once, so an entity that drops out of view doesn't lurch on return. */
    private static final float MAX_SPIN_STEP_TICKS = 5.0F;

    private static final Map<LivingEntity, TurbineSpin> SPIN = new WeakHashMap<>();

    // Centre of each thruster's bottom (blue jet) face, in that thruster part's local pixels.
    private static final float EXHAUST_X = 5.5F;
    private static final float EXHAUST_Y = 6.0F;
    private static final float EXHAUST_Z = 1.1F;

    private final ModelPart left_wing;
    private final ModelPart turbine_ring;
    private final ModelPart turbine_blades;
    private final ModelPart right_wing;
    private final ModelPart turbine_ring_2;
    private final ModelPart turbine_blades_2;
    private final ModelPart left_thruster;
    private final ModelPart right_thruster;

    public HoverpackWingsModel(ModelPart root) {
        this.left_wing = root.getChild("left_wing");
        this.turbine_ring = this.left_wing.getChild("turbine_ring");
        this.turbine_blades = this.turbine_ring.getChild("turbine_blades");
        this.right_wing = root.getChild("right_wing");
        this.turbine_ring_2 = this.right_wing.getChild("turbine_ring_2");
        this.turbine_blades_2 = this.turbine_ring_2.getChild("turbine_blades_2");
        this.left_thruster = this.left_wing.getChild("thruster_r1");
        this.right_thruster = this.right_wing.getChild("thruster_r2");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition left_wing = partdefinition.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 22).addBox(-7.0F, 0.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(2, 26).mirror().addBox(-7.0F, 0.0F, -1.0F + INNER_PLANE_OFFSET, 8.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false)
        .texOffs(0, 0).addBox(-9.0F, 2.0F, -1.0F, 10.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
        .texOffs(0, 28).mirror().addBox(-9.0F, 2.0F, -1.0F + INNER_PLANE_OFFSET, 10.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.1309F, 0.0873F));

        PartDefinition thruster_r1 = left_wing.addOrReplaceChild("thruster_r1", CubeListBuilder.create().texOffs(20, 22).addBox(3.0F, 0.0F, 0.1F, 5.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.0F, 11.0F, -1.09F, 0.2618F, 0.0F, -0.1745F));

        PartDefinition lower_wing_inner_r1 = left_wing.addOrReplaceChild("lower_wing_inner_r1", CubeListBuilder.create().texOffs(0, 37).mirror().addBox(0.0F, 0.0F, -0.9F + INNER_PLANE_OFFSET, 10.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false)
        .texOffs(0, 11).addBox(0.0F, 0.0F, -0.9F, 10.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.0F, 11.0F, -0.09F, 0.0F, 0.0F, -0.1745F));

        PartDefinition turbine_ring = left_wing.addOrReplaceChild("turbine_ring", CubeListBuilder.create().texOffs(24, 0).addBox(-2.0F, -4.0F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-4.0F, 7.0F, -1.0F));

        PartDefinition rim_a_r1 = turbine_ring.addOrReplaceChild("rim_a_r1", CubeListBuilder.create().texOffs(24, 0).addBox(-2.0F, -4.0F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.5708F));

        PartDefinition rim_b_r1 = turbine_ring.addOrReplaceChild("rim_b_r1", CubeListBuilder.create().texOffs(24, 2).addBox(-1.5F, -4.2F, -0.4F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.09F, 0.0F, 0.0F, -2.3562F));

        PartDefinition rim_b_r2 = turbine_ring.addOrReplaceChild("rim_b_r2", CubeListBuilder.create().texOffs(24, 2).addBox(-1.5F, -4.2F, -0.4F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.09F, 0.0F, 0.0F, 2.3562F));

        PartDefinition rim_a_r2 = turbine_ring.addOrReplaceChild("rim_a_r2", CubeListBuilder.create().texOffs(24, 0).addBox(-2.0F, -4.0F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 3.1416F));

        PartDefinition rim_a_r3 = turbine_ring.addOrReplaceChild("rim_a_r3", CubeListBuilder.create().texOffs(24, 0).addBox(-2.0F, -4.0F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));

        PartDefinition rim_b_r3 = turbine_ring.addOrReplaceChild("rim_b_r3", CubeListBuilder.create().texOffs(24, 2).addBox(-1.5F, -4.2F, -0.4F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.09F, 0.0F, 0.0F, 0.7854F));

        PartDefinition rim_b_r4 = turbine_ring.addOrReplaceChild("rim_b_r4", CubeListBuilder.create().texOffs(24, 2).addBox(-1.5F, -4.2F, -0.4F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.09F, 0.0F, 0.0F, -0.7854F));

        PartDefinition turbine_blades = turbine_ring.addOrReplaceChild("turbine_blades", CubeListBuilder.create().texOffs(24, 4).addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.5F));

        PartDefinition blade_r1 = turbine_blades.addOrReplaceChild("blade_r1", CubeListBuilder.create().texOffs(26, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, 0.5236F));

        PartDefinition blade_r2 = turbine_blades.addOrReplaceChild("blade_r2", CubeListBuilder.create().texOffs(24, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, 1.0472F));

        PartDefinition blade_r3 = turbine_blades.addOrReplaceChild("blade_r3", CubeListBuilder.create().texOffs(26, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, 1.5708F));

        PartDefinition blade_r4 = turbine_blades.addOrReplaceChild("blade_r4", CubeListBuilder.create().texOffs(24, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, 2.0944F));

        PartDefinition blade_r5 = turbine_blades.addOrReplaceChild("blade_r5", CubeListBuilder.create().texOffs(24, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, -2.0944F));

        PartDefinition blade_r6 = turbine_blades.addOrReplaceChild("blade_r6", CubeListBuilder.create().texOffs(26, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, -2.618F));

        PartDefinition blade_r7 = turbine_blades.addOrReplaceChild("blade_r7", CubeListBuilder.create().texOffs(24, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, 3.1416F));

        PartDefinition blade_r8 = turbine_blades.addOrReplaceChild("blade_r8", CubeListBuilder.create().texOffs(26, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, 2.618F));

        PartDefinition blade_r9 = turbine_blades.addOrReplaceChild("blade_r9", CubeListBuilder.create().texOffs(26, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, -1.5708F));

        PartDefinition blade_r10 = turbine_blades.addOrReplaceChild("blade_r10", CubeListBuilder.create().texOffs(24, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, -1.0472F));

        PartDefinition blade_r11 = turbine_blades.addOrReplaceChild("blade_r11", CubeListBuilder.create().texOffs(26, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, -0.5236F));

        PartDefinition blade_r12 = turbine_blades.addOrReplaceChild("blade_r12", CubeListBuilder.create().texOffs(24, 6).addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, -0.3491F, 0.0F));

        PartDefinition right_wing = partdefinition.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 22).mirror().addBox(-1.0F, 0.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
        .texOffs(2, 26).addBox(-1.0F, 0.0F, -1.0F + INNER_PLANE_OFFSET, 8.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
        .texOffs(0, 0).mirror().addBox(-1.0F, 2.0F, -1.0F, 10.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
        .texOffs(0, 28).addBox(-1.0F, 2.0F, -1.0F + INNER_PLANE_OFFSET, 10.0F, 9.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, -0.1309F, -0.0873F));

        PartDefinition thruster_r2 = right_wing.addOrReplaceChild("thruster_r2", CubeListBuilder.create().texOffs(20, 22).mirror().addBox(-8.0F, 0.0F, 0.1F, 5.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(9.0F, 11.0F, -1.09F, 0.2618F, 0.0F, 0.1745F));

        PartDefinition lower_wing_inner_r2 = right_wing.addOrReplaceChild("lower_wing_inner_r2", CubeListBuilder.create().texOffs(0, 37).addBox(-10.0F, 0.0F, -0.9F + INNER_PLANE_OFFSET, 10.0F, 9.0F, 0.0F, new CubeDeformation(0.0F))
        .texOffs(0, 11).mirror().addBox(-10.0F, 0.0F, -0.9F, 10.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(9.0F, 11.0F, -0.09F, 0.0F, 0.0F, 0.1745F));

        PartDefinition turbine_ring_2 = right_wing.addOrReplaceChild("turbine_ring_2", CubeListBuilder.create().texOffs(24, 0).mirror().addBox(-2.0F, -4.0F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(4.0F, 7.0F, -1.0F));

        PartDefinition rim_a_r4 = turbine_ring_2.addOrReplaceChild("rim_a_r4", CubeListBuilder.create().texOffs(24, 0).mirror().addBox(-2.0F, -4.0F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.5708F));

        PartDefinition rim_b_r5 = turbine_ring_2.addOrReplaceChild("rim_b_r5", CubeListBuilder.create().texOffs(24, 2).mirror().addBox(-1.5F, -4.2F, -0.4F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.09F, 0.0F, 0.0F, 2.3562F));

        PartDefinition rim_b_r6 = turbine_ring_2.addOrReplaceChild("rim_b_r6", CubeListBuilder.create().texOffs(24, 2).mirror().addBox(-1.5F, -4.2F, -0.4F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.09F, 0.0F, 0.0F, -2.3562F));

        PartDefinition rim_a_r5 = turbine_ring_2.addOrReplaceChild("rim_a_r5", CubeListBuilder.create().texOffs(24, 0).mirror().addBox(-2.0F, -4.0F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -3.1416F));

        PartDefinition rim_a_r6 = turbine_ring_2.addOrReplaceChild("rim_a_r6", CubeListBuilder.create().texOffs(24, 0).mirror().addBox(-2.0F, -4.0F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.5708F));

        PartDefinition rim_b_r7 = turbine_ring_2.addOrReplaceChild("rim_b_r7", CubeListBuilder.create().texOffs(24, 2).mirror().addBox(-1.5F, -4.2F, -0.4F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.09F, 0.0F, 0.0F, -0.7854F));

        PartDefinition rim_b_r8 = turbine_ring_2.addOrReplaceChild("rim_b_r8", CubeListBuilder.create().texOffs(24, 2).mirror().addBox(-1.5F, -4.2F, -0.4F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.09F, 0.0F, 0.0F, 0.7854F));

        PartDefinition turbine_blades_2 = turbine_ring_2.addOrReplaceChild("turbine_blades_2", CubeListBuilder.create().texOffs(24, 4).mirror().addBox(-0.5F, -0.5F, -1.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, 0.0F, 0.5F));

        PartDefinition blade_r13 = turbine_blades_2.addOrReplaceChild("blade_r13", CubeListBuilder.create().texOffs(26, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, -0.5236F));

        PartDefinition blade_r14 = turbine_blades_2.addOrReplaceChild("blade_r14", CubeListBuilder.create().texOffs(24, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, -1.0472F));

        PartDefinition blade_r15 = turbine_blades_2.addOrReplaceChild("blade_r15", CubeListBuilder.create().texOffs(26, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, -1.5708F));

        PartDefinition blade_r16 = turbine_blades_2.addOrReplaceChild("blade_r16", CubeListBuilder.create().texOffs(24, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, -2.0944F));

        PartDefinition blade_r17 = turbine_blades_2.addOrReplaceChild("blade_r17", CubeListBuilder.create().texOffs(24, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, 2.0944F));

        PartDefinition blade_r18 = turbine_blades_2.addOrReplaceChild("blade_r18", CubeListBuilder.create().texOffs(26, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, 2.618F));

        PartDefinition blade_r19 = turbine_blades_2.addOrReplaceChild("blade_r19", CubeListBuilder.create().texOffs(24, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, -3.1416F));

        PartDefinition blade_r20 = turbine_blades_2.addOrReplaceChild("blade_r20", CubeListBuilder.create().texOffs(26, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, -2.618F));

        PartDefinition blade_r21 = turbine_blades_2.addOrReplaceChild("blade_r21", CubeListBuilder.create().texOffs(26, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, 1.5708F));

        PartDefinition blade_r22 = turbine_blades_2.addOrReplaceChild("blade_r22", CubeListBuilder.create().texOffs(24, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, 1.0472F));

        PartDefinition blade_r23 = turbine_blades_2.addOrReplaceChild("blade_r23", CubeListBuilder.create().texOffs(26, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, 0.5236F));

        PartDefinition blade_r24 = turbine_blades_2.addOrReplaceChild("blade_r24", CubeListBuilder.create().texOffs(24, 6).mirror().addBox(-0.5F, -3.5F, 0.0F, 1.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.75F, 0.0F, 0.3491F, 0.0F));

        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        applyElytraPose(entity);
        setTurbineAngle(advanceSpin(entity, ageInTicks));
    }

    /** Authored rest pose with the turbines at {@code turbineAngle}; used for the item renderer. */
    public void setupItemPose(float turbineAngle) {
        left_wing.resetPose();
        right_wing.resetPose();
        setTurbineAngle(turbineAngle);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, int color) {
        left_wing.render(poseStack, buffer, packedLight, packedOverlay, color);
        right_wing.render(poseStack, buffer, packedLight, packedOverlay, color);
    }

    /**
     * Resolves a thruster's exhaust under the current pose: {@code outPos} receives the centre of its jet face and
     * {@code outDir} the (normalised) direction the jet points, both in the space of {@code poseStack}. Call after
     * {@link #setupAnim}.
     */
    public void exhaust(PoseStack poseStack, boolean leftWing, Vector3f outPos, Vector3f outDir) {
        poseStack.pushPose();
        (leftWing ? left_wing : right_wing).translateAndRotate(poseStack);
        (leftWing ? left_thruster : right_thruster).translateAndRotate(poseStack);
        Matrix4f pose = poseStack.last().pose();
        float x = leftWing ? EXHAUST_X : -EXHAUST_X;
        pose.transformPosition(x / 16.0F, EXHAUST_Y / 16.0F, EXHAUST_Z / 16.0F, outPos);
        pose.transformDirection(0.0F, 1.0F, 0.0F, outDir).normalize();
        poseStack.popPose();
    }

    // --- Elytra animation ---------------------------------------------------------------------------------------

    private void applyElytraPose(T entity) {
        // Targets for the elytra's +X wing, as in ElytraModel#setupAnim.
        float xRot = ELYTRA_REST_X_ROT;
        float zRot = ELYTRA_REST_Z_ROT;
        float yRot = 0.0F;
        float yOffset = 0.0F;
        if (entity.isFallFlying()) {
            float spread = 1.0F;
            Vec3 motion = entity.getDeltaMovement();
            if (motion.y < 0.0) {
                spread = 1.0F - (float) Math.pow(-motion.normalize().y, 1.5);
            }
            xRot = spread * (float) (Math.PI / 9) + (1.0F - spread) * xRot;
            zRot = spread * FLIGHT_Z_ROT + (1.0F - spread) * zRot;
        } else if (entity.isCrouching()) {
            xRot = (float) (Math.PI * 2.0 / 9.0);
            zRot = (float) (-Math.PI / 4);
            yOffset = 3.0F;
            yRot = 0.08726646F;
        }

        // Players smooth towards the targets via the same fields the vanilla elytra uses (only one chest item is worn).
        if (entity instanceof AbstractClientPlayer player) {
            player.elytraRotX += (xRot - player.elytraRotX) * 0.1F;
            player.elytraRotY += (yRot - player.elytraRotY) * 0.1F;
            player.elytraRotZ += (zRot - player.elytraRotZ) * 0.1F;
            xRot = player.elytraRotX;
            yRot = player.elytraRotY;
            zRot = player.elytraRotZ;
        }

        // Tilt applies in full (cape-like lean at rest); spread is relative to the elytra's rest spread.
        float deltaZ = zRot - ELYTRA_REST_Z_ROT;

        // The model is drawn turned 180° about Y (see HoverpackWingsLayer), so left_wing ends up on the wearer's +X side
        // and a world-space rotation (x, y, z) becomes (-x, y, -z) in model space.
        left_wing.resetPose();
        left_wing.y += yOffset;
        left_wing.xRot -= xRot;
        left_wing.yRot += yRot;
        left_wing.zRot -= deltaZ;

        right_wing.resetPose();
        right_wing.y += yOffset;
        right_wing.xRot -= xRot;
        right_wing.yRot -= yRot;
        right_wing.zRot += deltaZ;
    }

    // --- Turbines -----------------------------------------------------------------------------------------------

    private void setTurbineAngle(float angle) {
        // Mirrored wings spin in mirrored directions.
        turbine_blades.zRot = angle;
        turbine_blades_2.zRot = -angle;
    }

    private static float advanceSpin(LivingEntity entity, float ageInTicks) {
        TurbineSpin spin = SPIN.computeIfAbsent(entity, e -> new TurbineSpin());
        float dt = 0.0F;
        if (Float.isNaN(spin.lastAge) || ageInTicks < spin.lastAge - 20.0F) {
            spin.lastAge = ageInTicks; // first sight, or the entity's tick count restarted
        } else if (ageInTicks > spin.lastAge) {
            // Renders behind the latest one (e.g. the inventory preview's fixed partial tick) don't advance the spin.
            dt = Math.min(ageInTicks - spin.lastAge, MAX_SPIN_STEP_TICKS);
            spin.lastAge = ageInTicks;
        }

        float target = IDLE_SPIN_SPEED;
        if (entity.isFallFlying()) {
            // Distance moved over the last tick, so this works for remote players too.
            float speed = (float) Math.sqrt(entity.distanceToSqr(entity.xo, entity.yo, entity.zo));
            target = Math.min(FLIGHT_SPIN_BASE + speed * FLIGHT_SPIN_PER_SPEED, MAX_SPIN_SPEED);
        }
        spin.speed += (target - spin.speed) * Math.min(1.0F, dt * SPIN_RESPONSE);
        spin.angle = (spin.angle + spin.speed * dt) % Mth.TWO_PI;
        return spin.angle;
    }

    private static final class TurbineSpin {
        float angle;
        float speed = IDLE_SPIN_SPEED;
        float lastAge = Float.NaN;
    }
}
