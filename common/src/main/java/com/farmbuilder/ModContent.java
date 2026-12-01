package com.farmbuilder;

import com.farmbuilder.block.FarmBuilderBlock;
import com.farmbuilder.block.FarmBuilderBlockEntity;
import com.farmbuilder.farm.FarmTemplates;
import com.farmbuilder.item.BlueprintItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import java.util.ArrayList;
import java.util.List;

/**
 * Contenido del mod. Cada cargador llama a los métodos register* en el orden bloques → ítems → block entities
 * pasando su propio mecanismo de registro (Fabric: Registry.register; NeoForge: RegisterEvent).
 */
public final class ModContent {
    public static Block FARM_BUILDER;
    public static Item FARM_BUILDER_ITEM;
    public static final List<Item> BLUEPRINTS = new ArrayList<>();
    public static BlockEntityType<FarmBuilderBlockEntity> FARM_BUILDER_BE;

    @FunctionalInterface
    public interface Registrar<T> {
        void register(ResourceLocation id, T value);
    }

    private ModContent() {}

    public static void registerBlocks(Registrar<Block> r) {
        FARM_BUILDER = new FarmBuilderBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.5f, 6.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL));
        r.register(FarmBuilder.id("farm_builder"), FARM_BUILDER);
    }

    public static void registerItems(Registrar<Item> r) {
        FARM_BUILDER_ITEM = new BlockItem(FARM_BUILDER, new Item.Properties());
        r.register(FarmBuilder.id("farm_builder"), FARM_BUILDER_ITEM);
        for (FarmTemplates.FarmType type : FarmTemplates.types()) {
            Item blueprint = new BlueprintItem(type.id(), new Item.Properties().stacksTo(1));
            r.register(FarmBuilder.id("blueprint_" + type.id()), blueprint);
            BLUEPRINTS.add(blueprint);
        }
    }

    public static void registerBlockEntities(Registrar<BlockEntityType<?>> r) {
        FARM_BUILDER_BE = BlockEntityType.Builder.of(FarmBuilderBlockEntity::new, FARM_BUILDER).build(null);
        r.register(FarmBuilder.id("farm_builder"), FARM_BUILDER_BE);
    }

    /** Ítems que se añaden a la pestaña creativa de bloques funcionales. */
    public static List<ItemLike> creativeItems() {
        List<ItemLike> items = new ArrayList<>();
        items.add(FARM_BUILDER_ITEM);
        items.addAll(BLUEPRINTS);
        return items;
    }
}
