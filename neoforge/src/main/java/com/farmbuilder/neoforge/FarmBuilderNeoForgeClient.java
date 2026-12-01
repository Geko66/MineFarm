package com.farmbuilder.neoforge;

import com.farmbuilder.ModContent;
import com.farmbuilder.Platform;
import com.farmbuilder.client.BuilderRenderer;
import com.farmbuilder.client.FarmBookScreen;
import com.farmbuilder.client.MinionModel;
import com.farmbuilder.client.MinionRenderer;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Cliente NeoForge: vista previa, minion, menú del libro y envío del paquete de elección. Solo se carga en el cliente. */
public final class FarmBuilderNeoForgeClient {
    private FarmBuilderNeoForgeClient() {}

    static void init(IEventBus modBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, e -> {
            e.registerBlockEntityRenderer(ModContent.FARM_BUILDER_BE, BuilderRenderer::new);
            e.registerEntityRenderer(ModContent.MINION, MinionRenderer::new);
        });
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class,
                e -> e.registerLayerDefinition(MinionModel.LAYER, MinionModel::createLayer));
        modBus.addListener(FMLClientSetupEvent.class, e -> {
            Platform.sendToServer = PacketDistributor::sendToServer;
            Platform.openFarmBook = stack -> Minecraft.getInstance().setScreen(new FarmBookScreen(stack));
        });
    }
}
