package com.farmbuilder.client;

import com.farmbuilder.FarmBuilder;
import com.farmbuilder.entity.MinionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Minion: cabeza grande con casco, cuerpo pequeño y dos alas que aletean. */
public class MinionModel extends EntityModel<MinionEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(FarmBuilder.id("minion"), "main");
    private final ModelPart head, body, leftWing, rightWing;

    public MinionModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        head = root.getChild("head");
        body = root.getChild("body");
        leftWing = root.getChild("left_wing");
        rightWing = root.getChild("right_wing");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-3f, -6f, -3f, 6, 6, 6), PartPose.offset(0, 18, 0));
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 12).addBox(-2f, 0f, -1.5f, 4, 4, 3), PartPose.offset(0, 18, 0));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(14, 12).addBox(0f, -3f, 0f, 6, 6, 0), PartPose.offset(1.5f, 19, 1.5f));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(14, 18).addBox(-6f, -3f, 0f, 6, 6, 0), PartPose.offset(-1.5f, 19, 1.5f));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(MinionEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float flap = Mth.cos(ageInTicks * 1.6f) * 0.7f;
        leftWing.yRot = -0.5f - flap;
        rightWing.yRot = 0.5f + flap;
        head.xRot = Mth.sin(ageInTicks * 0.1f) * 0.08f;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        head.render(pose, buffer, light, overlay, color);
        body.render(pose, buffer, light, overlay, color);
        leftWing.render(pose, buffer, light, overlay, color);
        rightWing.render(pose, buffer, light, overlay, color);
    }
}
