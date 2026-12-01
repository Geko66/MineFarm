package com.farmbuilder;

import com.farmbuilder.block.FarmBuilderBlock;
import com.farmbuilder.block.FarmBuilderBlockEntity;
import com.farmbuilder.block.BuildChestBlock;
import com.farmbuilder.block.BuildChestBlockEntity;
import com.farmbuilder.entity.MinionEntity;
import com.farmbuilder.item.FarmBookItem;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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
 * Contenido del mod. Cada cargador llama a los métodos register* en el orden bloques → ítems → block entities → entidades
 * pasando su propio mecanismo de registro (Fabric: Registry.register; NeoForge: RegisterEvent).
 */
public final class ModContent {
    public static Block FARM_BUILDER;
    public static Item FARM_BUILDER_ITEM;
    public static Block BUILD_CHEST;
    public static Item BUILD_CHEST_ITEM;
    public static Item FARM_BOOK;
    public static BlockEntityType<FarmBuilderBlockEntity> FARM_BUILDER_BE;
    public static BlockEntityType<BuildChestBlockEntity> BUILD_CHEST_BE;
    public static EntityType<MinionEntity> MINION;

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
        BUILD_CHEST = new BuildChestBlock(BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(2.5f)
                .sound(SoundType.WOOD));
        r.register(FarmBuilder.id("build_chest"), BUILD_CHEST);
    }

    public static void registerItems(Registrar<Item> r) {
        FARM_BUILDER_ITEM = new BlockItem(FARM_BUILDER, new Item.Properties());
        r.register(FarmBuilder.id("farm_builder"), FARM_BUILDER_ITEM);
        BUILD_CHEST_ITEM = new BlockItem(BUILD_CHEST, new Item.Properties());
        r.register(FarmBuilder.id("build_chest"), BUILD_CHEST_ITEM);
        FARM_BOOK = new FarmBookItem(new Item.Properties().stacksTo(1));
        r.register(FarmBuilder.id("farm_book"), FARM_BOOK);
    }

    public static void registerBlockEntities(Registrar<BlockEntityType<?>> r) {
        FARM_BUILDER_BE = BlockEntityType.Builder.of(FarmBuilderBlockEntity::new, FARM_BUILDER).build(null);
        r.register(FarmBuilder.id("farm_builder"), FARM_BUILDER_BE);
        BUILD_CHEST_BE = BlockEntityType.Builder.of(BuildChestBlockEntity::new, BUILD_CHEST).build(null);
        r.register(FarmBuilder.id("build_chest"), BUILD_CHEST_BE);
    }

    public static void registerEntities(Registrar<EntityType<?>> r) {
        MINION = EntityType.Builder.<MinionEntity>of(MinionEntity::new, MobCategory.MISC)
                .sized(0.5f, 0.5f)
                .clientTrackingRange(10)
                .updateInterval(1)
                .build("minion");
        r.register(FarmBuilder.id("minion"), MINION);
    }

    /** Ítems que se añaden a la pestaña creativa de bloques funcionales. */
    public static List<ItemLike> creativeItems() {
        List<ItemLike> items = new ArrayList<>();
        items.add(FARM_BOOK);
        items.add(FARM_BUILDER_ITEM);
        items.add(BUILD_CHEST_ITEM);
        return items;
    }
}
