package com.resourceful_refinement.content.glare.wrench;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/** Relay Wrench held model (Blockbench export). The {@code lens} bone spins about its own centre. */
public class RelayWrenchModel {

    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "relay_wrench"), "main");

    private final ModelPart lens;
    private final ModelPart arm;
    private final ModelPart arm2;
    private final ModelPart bbMain;

    public RelayWrenchModel(ModelPart root) {
        this.lens = root.getChild("lens");
        this.arm = root.getChild("arm");
        this.arm2 = root.getChild("arm2");
        this.bbMain = root.getChild("bb_main");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();

        partdefinition.addOrReplaceChild("lens", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 7.0F, 0.0F));

        PartDefinition arm = partdefinition.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(0, 8).addBox(1.75F, -2.5F, -2.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
                .texOffs(0, 18).addBox(1.75F, -4.5F, 1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(4, 18).addBox(1.75F, -4.5F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(10, 8).addBox(1.75F, -5.5F, -2.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(1.0F, 11.0F, 0.0F));

        arm.addOrReplaceChild("arm_branch_r1", CubeListBuilder.create().texOffs(16, 13).addBox(0.0F, -3.0F, -0.9F, 1.0F, 4.0F, 1.9F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -0.05F, 0.0F, 0.0F, 0.7854F));

        PartDefinition arm2 = partdefinition.addOrReplaceChild("arm2", CubeListBuilder.create().texOffs(0, 8).mirror().addBox(-2.75F, -2.5F, -2.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(0, 18).mirror().addBox(-2.75F, -4.5F, 1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(4, 18).mirror().addBox(-2.75F, -4.5F, -2.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false)
                .texOffs(10, 8).mirror().addBox(-2.75F, -5.5F, -2.0F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(-1.0F, 11.0F, 0.0F));

        arm2.addOrReplaceChild("arm_branch_r2", CubeListBuilder.create().texOffs(16, 13).mirror().addBox(-1.0F, -3.0F, -0.9F, 1.0F, 4.0F, 1.9F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(0.0F, 0.0F, -0.05F, 0.0F, 0.0F, -0.7854F));

        partdefinition.addOrReplaceChild("bb_main", CubeListBuilder.create().texOffs(0, 13).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
                .texOffs(16, 0).addBox(-0.5F, -10.0F, -0.5F, 1.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
                .texOffs(8, 13).addBox(-1.0F, -13.0F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    /** Spins the lens about its X and Y axes; angles in radians. */
    public void setLensRotation(float xRot, float yRot) {
        lens.xRot = xRot;
        lens.yRot = yRot;
    }

    public void render(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay) {
        lens.render(poseStack, vertexConsumer, packedLight, packedOverlay);
        arm.render(poseStack, vertexConsumer, packedLight, packedOverlay);
        arm2.render(poseStack, vertexConsumer, packedLight, packedOverlay);
        bbMain.render(poseStack, vertexConsumer, packedLight, packedOverlay);
    }
}
