package com.farmbuilder.fabric;

import com.farmbuilder.ModContent;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;

/** Punto de entrada Fabric: registra el contenido común con los registros vanilla. */
public class FarmBuilderFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ModContent.registerBlocks((id, value) -> Registry.register(BuiltInRegistries.BLOCK, id, value));
        ModContent.registerItems((id, value) -> Registry.register(BuiltInRegistries.ITEM, id, value));
        ModContent.registerBlockEntities((id, value) -> Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id, value));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS)
                .register(entries -> ModContent.creativeItems().forEach(entries::accept));
    }
}
