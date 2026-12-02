package com.farmbuilder.neoforge;

import com.farmbuilder.FarmBuilder;
import com.farmbuilder.ModContent;
import com.farmbuilder.farm.FarmDataLoader;
import com.farmbuilder.network.SelectFarmPayload;
import com.farmbuilder.network.SyncFarmsPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Punto de entrada NeoForge: registra el contenido común durante RegisterEvent y el paquete del libro. */
@Mod(FarmBuilder.MOD_ID)
public class FarmBuilderNeoForge {
    public FarmBuilderNeoForge(IEventBus modBus) {
        modBus.addListener(RegisterEvent.class, FarmBuilderNeoForge::onRegister);
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, FarmBuilderNeoForge::onCreativeTabs);
        modBus.addListener(RegisterPayloadHandlersEvent.class, FarmBuilderNeoForge::onPayloads);
        NeoForge.EVENT_BUS.addListener(AddReloadListenerEvent.class, e -> e.addListener(new FarmDataLoader()));
        NeoForge.EVENT_BUS.addListener(OnDatapackSyncEvent.class, FarmBuilderNeoForge::onDatapackSync);
        if (FMLEnvironment.dist == Dist.CLIENT) FarmBuilderNeoForgeClient.init(modBus);
    }

    private static void onRegister(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> ModContent.registerBlocks(helper::register));
        event.register(Registries.ITEM, helper -> ModContent.registerItems(helper::register));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> ModContent.registerBlockEntities(helper::register));
        event.register(Registries.ENTITY_TYPE, helper -> ModContent.registerEntities(helper::register));
    }

    private static void onCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            ModContent.creativeItems().forEach(event::accept);
        }
    }

    private static void onPayloads(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("2");
        registrar.playToServer(SelectFarmPayload.TYPE, SelectFarmPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> SelectFarmPayload.handle((ServerPlayer) context.player(), payload)));
        // El manejador solo usa código común: se puede registrar también en el servidor dedicado.
        registrar.playToClient(SyncFarmsPayload.TYPE, SyncFarmsPayload.CODEC,
                (payload, context) -> context.enqueueWork(() -> SyncFarmsPayload.handle(payload)));
    }

    /** Al entrar un jugador (solo él) o tras /reload (todos): granjas de datapacks. */
    private static void onDatapackSync(OnDatapackSyncEvent event) {
        SyncFarmsPayload payload = FarmDataLoader.syncPayload();
        if (event.getPlayer() != null) PacketDistributor.sendToPlayer(event.getPlayer(), payload);
        else event.getPlayerList().getPlayers().forEach(p -> PacketDistributor.sendToPlayer(p, payload));
    }
}
