package com.farmbuilder.neoforge;

import com.farmbuilder.FarmBuilder;
import com.farmbuilder.ModContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Punto de entrada NeoForge: registra el contenido común durante RegisterEvent. */
@Mod(FarmBuilder.MOD_ID)
public class FarmBuilderNeoForge {
    public FarmBuilderNeoForge(IEventBus modBus) {
        modBus.addListener(RegisterEvent.class, FarmBuilderNeoForge::onRegister);
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, FarmBuilderNeoForge::onCreativeTabs);
    }

    private static void onRegister(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> ModContent.registerBlocks(helper::register));
        event.register(Registries.ITEM, helper -> ModContent.registerItems(helper::register));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> ModContent.registerBlockEntities(helper::register));
    }

    private static void onCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            ModContent.creativeItems().forEach(event::accept);
        }
    }
}
