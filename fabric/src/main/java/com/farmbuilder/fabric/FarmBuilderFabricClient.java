package com.farmbuilder.fabric;

import com.farmbuilder.ModContent;
import com.farmbuilder.Platform;
import com.farmbuilder.client.BuilderRenderer;
import com.farmbuilder.client.FarmBookScreen;
import com.farmbuilder.client.MinionModel;
import com.farmbuilder.client.MinionRenderer;
import com.farmbuilder.network.SyncFarmsPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Cliente Fabric: vista previa, minion, menú del libro y envío del paquete de elección. */
public class FarmBuilderFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(ModContent.FARM_BUILDER_BE, BuilderRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(MinionModel.LAYER, MinionModel::createLayer);
        EntityRendererRegistry.register(ModContent.MINION, MinionRenderer::new);
        Platform.sendToServer = ClientPlayNetworking::send;
        ClientPlayNetworking.registerGlobalReceiver(SyncFarmsPayload.TYPE,
                (payload, context) -> context.client().execute(() -> SyncFarmsPayload.handle(payload)));
        Platform.openFarmBook = stack -> Minecraft.getInstance().setScreen(new FarmBookScreen(stack));
    }
}
