package com.farmbuilder.farm;

import com.farmbuilder.farm.design.AnimalFarms;
import com.farmbuilder.farm.design.CropFarms;
import com.farmbuilder.farm.design.MobFarms;
import com.farmbuilder.farm.design.VillagerFarms;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Blocks;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Catálogo: cada tipo de granja tiene uno o varios tamaños (pequeña, mediana, grande).
 * Id de plantilla = tipo + "_" + tamaño (p. ej. "iron_large"). Se construyen de forma perezosa
 * (los bloques vanilla tienen que estar registrados antes).
 */
public final class FarmTemplates {
    public static final String SMALL = "small", MEDIUM = "medium", LARGE = "large";

    /** @param dimension "overworld", "nether" o "end": dónde funciona la granja. */
    public record FarmType(String id, List<String> sizes, String dimension, Function<String, FarmTemplate> factory) {
        public String defaultSize() { return sizes.get(0); }
    }

    private static final Map<String, FarmType> TYPES = new LinkedHashMap<>();
    private static final Map<String, FarmTemplate> CACHE = new LinkedHashMap<>();

    private static void type(String id, String dimension, Map<String, Function<String, FarmTemplate>> bySize) {
        TYPES.put(id, new FarmType(id, List.copyOf(bySize.keySet()), dimension, size -> bySize.get(size).apply(id + "_" + size)));
    }

    private static Map<String, Function<String, FarmTemplate>> sizes(Function<String, FarmTemplate> s, Function<String, FarmTemplate> m,
                                                                    Function<String, FarmTemplate> l) {
        Map<String, Function<String, FarmTemplate>> map = new LinkedHashMap<>();
        if (s != null) map.put(SMALL, s);
        if (m != null) map.put(MEDIUM, m);
        if (l != null) map.put(LARGE, l);
        return map;
    }

    static {
        type("sugar_cane", "overworld", sizes(i -> CropFarms.sugarCane(i, 7), i -> CropFarms.sugarCane(i, 15), i -> CropFarms.sugarCane(i, 31)));
        type("melon", "overworld", sizes(i -> CropFarms.stemFarm(i, Blocks.MELON_STEM, 6), i -> CropFarms.stemFarm(i, Blocks.MELON_STEM, 12),
                i -> CropFarms.stemFarm(i, Blocks.MELON_STEM, 24)));
        type("pumpkin", "overworld", sizes(i -> CropFarms.stemFarm(i, Blocks.PUMPKIN_STEM, 6), i -> CropFarms.stemFarm(i, Blocks.PUMPKIN_STEM, 12),
                i -> CropFarms.stemFarm(i, Blocks.PUMPKIN_STEM, 24)));
        type("kelp", "overworld", sizes(i -> CropFarms.kelp(i, 8), i -> CropFarms.kelp(i, 16), i -> CropFarms.kelp(i, 32)));
        type("bamboo", "overworld", sizes(null, i -> CropFarms.bamboo(i, 12), i -> CropFarms.bamboo(i, 24)));
        type("chicken", "overworld", sizes(i -> AnimalFarms.chicken(i, 8), i -> AnimalFarms.chicken(i, 16), i -> AnimalFarms.chicken(i, 32)));
        type("villager_carrots", "overworld", sizes(i -> VillagerFarms.crops(i, Blocks.CARROTS, FarmTemplate.EntityKind.FARMER_CARROTS, 1),
                i -> VillagerFarms.crops(i, Blocks.CARROTS, FarmTemplate.EntityKind.FARMER_CARROTS, 2),
                i -> VillagerFarms.crops(i, Blocks.CARROTS, FarmTemplate.EntityKind.FARMER_CARROTS, 4)));
        type("villager_potatoes", "overworld", sizes(i -> VillagerFarms.crops(i, Blocks.POTATOES, FarmTemplate.EntityKind.FARMER_POTATOES, 1),
                i -> VillagerFarms.crops(i, Blocks.POTATOES, FarmTemplate.EntityKind.FARMER_POTATOES, 2),
                i -> VillagerFarms.crops(i, Blocks.POTATOES, FarmTemplate.EntityKind.FARMER_POTATOES, 4)));
        type("villager_wheat", "overworld", sizes(i -> VillagerFarms.crops(i, Blocks.WHEAT, FarmTemplate.EntityKind.FARMER_WHEAT, 1),
                i -> VillagerFarms.crops(i, Blocks.WHEAT, FarmTemplate.EntityKind.FARMER_WHEAT, 2),
                i -> VillagerFarms.crops(i, Blocks.WHEAT, FarmTemplate.EntityKind.FARMER_WHEAT, 4)));
        type("villager_breeder", "overworld", sizes(null, VillagerFarms::breeder, null));
        type("iron", "overworld", sizes(i -> MobFarms.iron(i, 1), i -> MobFarms.iron(i, 2), i -> MobFarms.iron(i, 4)));
        type("mob_tower", "overworld", sizes(i -> MobFarms.mobTower(i, 1), i -> MobFarms.mobTower(i, 2), i -> MobFarms.mobTower(i, 4)));
        type("gold", "nether", sizes(i -> MobFarms.gold(i, 17), i -> MobFarms.gold(i, 33), i -> MobFarms.gold(i, 47)));
        type("enderman", "end", sizes(i -> MobFarms.enderman(i, 17), i -> MobFarms.enderman(i, 33), i -> MobFarms.enderman(i, 49)));
    }

    private FarmTemplates() {}

    public static List<FarmType> types() { return List.copyOf(TYPES.values()); }

    public static FarmType type(String typeId) { return TYPES.get(typeId); }

    public static String templateId(String typeId, String size) { return typeId + "_" + size; }

    /** Tipo de una plantilla ("iron_large" → "iron"). */
    public static String typeOf(String templateId) {
        int i = templateId.lastIndexOf('_');
        return i < 0 ? templateId : templateId.substring(0, i);
    }

    public static String sizeOf(String templateId) {
        int i = templateId.lastIndexOf('_');
        return i < 0 ? "" : templateId.substring(i + 1);
    }

    public static synchronized FarmTemplate get(String templateId) {
        FarmTemplate cached = CACHE.get(templateId);
        if (cached != null) return cached;
        FarmType type = TYPES.get(typeOf(templateId));
        if (type == null || !type.sizes().contains(sizeOf(templateId))) return null;
        FarmTemplate t = type.factory().apply(sizeOf(templateId));
        CACHE.put(templateId, t);
        return t;
    }

    /** "Granja de hierro (grande)". */
    public static Component displayName(String templateId) {
        return Component.translatable("farmbuilder.farm_sized", Component.translatable("farmbuilder.farm." + typeOf(templateId)),
                Component.translatable("farmbuilder.size." + sizeOf(templateId)));
    }
}
