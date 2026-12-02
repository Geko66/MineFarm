package com.farmbuilder.fabric;

import com.farmbuilder.FarmBuilder;
import com.farmbuilder.ModContent;
import com.farmbuilder.farm.FarmDataLoader;
import com.farmbuilder.network.SelectFarmPayload;
import com.farmbuilder.network.SyncFarmsPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.CreativeModeTabs;

/** Punto de entrada Fabric: registra el contenido común con los registros vanilla y el paquete del libro. */
public class FarmBuilderFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ModContent.registerBlocks((id, value) -> Registry.register(BuiltInRegistries.BLOCK, id, value));
        ModContent.registerItems((id, value) -> Registry.register(BuiltInRegistries.ITEM, id, value));
        ModContent.registerBlockEntities((id, value) -> Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id, value));
        ModContent.registerEntities((id, value) -> Registry.register(BuiltInRegistries.ENTITY_TYPE, id, value));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(entries -> ModContent.creativeItems().forEach(entries::accept));

        PayloadTypeRegistry.playC2S().register(SelectFarmPayload.TYPE, SelectFarmPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SelectFarmPayload.TYPE,
                (payload, context) -> context.server().execute(() -> SelectFarmPayload.handle(context.player(), payload)));

        // Granjas de datapacks: se leen en cada carga o /reload y se mandan a cada jugador al entrar y tras recargar.
        PayloadTypeRegistry.playS2C().register(SyncFarmsPayload.TYPE, SyncFarmsPayload.CODEC);
        ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new Loader());
        ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS.register((player, joined) ->
                ServerPlayNetworking.send(player, FarmDataLoader.syncPayload()));
    }

    private static final class Loader extends FarmDataLoader implements IdentifiableResourceReloadListener {
        @Override
        public ResourceLocation getFabricId() {
            return FarmBuilder.id("farms");
        }
    }
}
