package com.farmbuilder.client;

import com.farmbuilder.FarmBuilder;
import com.farmbuilder.entity.MinionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Dibuja el minion (flotando y aleteando) y el bloque que lleva debajo, entre las manos. */
public class MinionRenderer extends EntityRenderer<MinionEntity> {
    private static final ResourceLocation TEXTURE = FarmBuilder.id("textures/entity/minion.png");
    private final MinionModel model;
    private final ItemRenderer items;

    public MinionRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new MinionModel(ctx.bakeLayer(MinionModel.LAYER));
        this.items = ctx.getItemRenderer();
        this.shadowRadius = 0.2f;
    }

    @Override
    public void render(MinionEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        float bob = Mth.sin(age * 0.15f) * 0.06f;
        float rot = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());

        pose.pushPose();
        pose.translate(0, bob, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180f - rot));
        pose.scale(-1f, -1f, 1f);
        pose.translate(0, -1.501f, 0);
        model.setupAnim(entity, 0, 0, age, 0, 0);
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();

        ItemStack carried = entity.carried();
        if (!carried.isEmpty()) {
            pose.pushPose();
            pose.translate(0, bob + 0.12, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-rot));
            pose.translate(0, 0, 0.18);
            pose.scale(0.55f, 0.55f, 0.55f);
            items.renderStatic(carried, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
            pose.popPose();
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(MinionEntity entity) {
        return TEXTURE;
    }
}
