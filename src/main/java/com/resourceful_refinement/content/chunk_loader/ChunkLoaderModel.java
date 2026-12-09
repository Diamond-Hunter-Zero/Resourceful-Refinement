package com.resourceful_refinement.content.chunk_loader;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * Shared Basic/Advanced Chunk Loader model (from basic_chunk_loader.bbmodel), modelled with the fluid/Lux port on top.
 * While the loader runs, {@code segment_shaft} turns slowly at a fixed rate whatever the input RPM, and its two weight
 * sets bob up and down half a cycle apart.
 */
public class ChunkLoaderModel extends HierarchicalModel<Entity> {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "chunk_loader"), "main");

    /** Shaft spin, radians per tick: one full turn every 8 seconds. */
    private static final float SPIN_PER_TICK = Mth.TWO_PI / (8.0F * 20.0F);
    /** Weight bob: one up-and-down cycle every 4 seconds, 1.5 px either side of rest. */
    private static final float BOB_PER_TICK = Mth.TWO_PI / (4.0F * 20.0F);
    private static final float BOB_AMPLITUDE = 1.5F;

    private final ModelPart root;
    private final ModelPart segmentShaft;
    private final ModelPart weightsA;
    private final ModelPart weightsB;
    private final ModelPart body;

    public ChunkLoaderModel(ModelPart root) {
        this.root = root;
        this.segmentShaft = root.getChild("segment_shaft");
        this.weightsA = segmentShaft.getChild("weights_a");
        this.weightsB = segmentShaft.getChild("weights_b");
        this.body = root.getChild("bb_main");
    }

    @Override
    public ModelPart root() {
        return root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        PartDefinition segment_shaft = partdefinition.addOrReplaceChild("segment_shaft", CubeListBuilder.create(), PartPose.offset(0.0F, 16.0F, 0.0F));

        PartDefinition weights_a = segment_shaft.addOrReplaceChild("weights_a", CubeListBuilder.create().texOffs(32, 41).addBox(-2.0F, -4.5F, -9.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        weights_a.addOrReplaceChild("segment_weight_r1", CubeListBuilder.create().texOffs(32, 41).addBox(-2.0F, -4.5F, -9.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.0944F, 0.0F));
        weights_a.addOrReplaceChild("segment_weight_r2", CubeListBuilder.create().texOffs(32, 41).addBox(-2.0F, -4.5F, -9.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 2.0944F, 0.0F));

        PartDefinition weights_b = segment_shaft.addOrReplaceChild("weights_b", CubeListBuilder.create().texOffs(0, 55).addBox(-2.0F, -4.5F, -9.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.0472F, 0.0F));
        weights_b.addOrReplaceChild("segment_weight_r3", CubeListBuilder.create().texOffs(0, 55).addBox(-2.0F, -4.5F, -9.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.0944F, 0.0F));
        weights_b.addOrReplaceChild("segment_weight_r4", CubeListBuilder.create().texOffs(0, 55).addBox(-2.0F, -4.5F, -9.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 2.0944F, 0.0F));

        PartDefinition bb_main = partdefinition.addOrReplaceChild("bb_main", CubeListBuilder.create().texOffs(0, 18).addBox(-8.0F, -2.0F, -8.0F, 16.0F, 1.0F, 16.0F, new CubeDeformation(0.0F))
                .texOffs(0, 35).addBox(-4.0F, -14.0F, -4.0F, 8.0F, 12.0F, 8.0F, new CubeDeformation(0.0F))
                .texOffs(32, 35).addBox(-8.0F, -1.0F, 6.0F, 16.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(64, 0).addBox(-8.0F, -14.0F, -8.0F, 1.0F, 12.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(0, 68).addBox(-5.0F, -16.0F, -5.0F, 10.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
                .texOffs(64, 0).addBox(7.0F, -14.0F, -8.0F, 1.0F, 12.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 0).addBox(-8.0F, -14.0F, 7.0F, 1.0F, 12.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(64, 0).addBox(7.0F, -14.0F, 7.0F, 1.0F, 12.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

        bb_main.addOrReplaceChild("rim_b_r1", CubeListBuilder.create().texOffs(32, 38).mirror().addBox(-6.0F, 0.0F, -8.0F, 12.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, -15.0F, 0.0F, 0.0F, 1.5708F, 3.1416F));
        bb_main.addOrReplaceChild("rim_a_r1", CubeListBuilder.create().texOffs(32, 35).addBox(-8.0F, 0.0F, 6.0F, 16.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -15.0F, 0.0F, 3.1416F, 0.0F, 0.0F));
        bb_main.addOrReplaceChild("rim_a_r2", CubeListBuilder.create().texOffs(32, 35).addBox(-8.0F, 0.0F, 6.0F, 16.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -15.0F, 0.0F, 0.0F, 0.0F, 3.1416F));
        bb_main.addOrReplaceChild("rim_b_r2", CubeListBuilder.create().texOffs(32, 38).addBox(-6.0F, 0.0F, -8.0F, 12.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -15.0F, 0.0F, 0.0F, -1.5708F, 3.1416F));
        bb_main.addOrReplaceChild("top_face_r1", CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -2.0F, -8.0F, 16.0F, 1.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -16.0F, 0.0F, 0.0F, 0.0F, -3.1416F));
        bb_main.addOrReplaceChild("rim_a_r3", CubeListBuilder.create().texOffs(32, 35).addBox(-8.0F, -1.0F, 6.0F, 16.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 3.1416F, 0.0F));
        bb_main.addOrReplaceChild("rim_b_r3", CubeListBuilder.create().texOffs(32, 38).mirror().addBox(-6.0F, -1.0F, -8.0F, 12.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        bb_main.addOrReplaceChild("rim_b_r4", CubeListBuilder.create().texOffs(32, 38).addBox(-6.0F, -1.0F, -8.0F, 12.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.5708F, 0.0F));

        return LayerDefinition.create(meshdefinition, 128, 128);
    }

    @Override
    public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
    }

    /** Poses the animated bones for an animation clock value in ticks (0 is the rest pose). */
    public void animate(float ticks) {
        segmentShaft.yRot = ticks * SPIN_PER_TICK;
        float bob = Mth.sin(ticks * BOB_PER_TICK) * BOB_AMPLITUDE;
        weightsA.y = bob;
        weightsB.y = -bob;
    }

    public void render(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay) {
        segmentShaft.render(poseStack, vertexConsumer, packedLight, packedOverlay);
        body.render(poseStack, vertexConsumer, packedLight, packedOverlay);
    }
}
