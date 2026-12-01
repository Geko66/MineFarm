package com.farmbuilder.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.function.Predicate;

/**
 * Mobs que forman parte de una granja (aldeanos, zombi, gallinas, endermite).
 * Creativo: se generan. Supervivencia: el constructor "captura" uno del tipo pedido que esté a menos de
 * {@link #CAPTURE_RADIUS} bloques y lo lleva a su sitio (el jugador tiene que traerlo, como en vanilla).
 */
public final class FarmEntities {
    public static final int CAPTURE_RADIUS = 8;
    /** Marca de los mobs ya colocados, para no volver a capturarlos. */
    public static final String PLACED_TAG = "farmbuilder_placed";
    /** Semillas con las que llega el granjero de una granja de cultivos. */
    private static final int FARMER_SEEDS = 64; // ranura llena: si no, se queda la cosecha hasta llenarla

    private FarmEntities() {}

    public static EntityType<?> typeOf(FarmTemplate.EntityKind kind) {
        return switch (kind) {
            case VILLAGER, FARMER, FARMER_CARROTS, FARMER_POTATOES, FARMER_WHEAT -> EntityType.VILLAGER;
            case ZOMBIE -> EntityType.ZOMBIE;
            case CHICKEN -> EntityType.CHICKEN;
            case ENDERMITE_CART -> EntityType.ENDERMITE;
        };
    }

    /** Semilla que planta el granjero de una granja de cultivos (o null si no es de cultivos). */
    private static Item seedOf(FarmTemplate.EntityKind kind) {
        return switch (kind) {
            case FARMER_CARROTS -> Items.CARROT;
            case FARMER_POTATOES -> Items.POTATO;
            case FARMER_WHEAT -> Items.WHEAT_SEEDS;
            default -> null;
        };
    }

    private static boolean isFarmer(FarmTemplate.EntityKind kind) {
        return kind == FarmTemplate.EntityKind.FARMER || seedOf(kind) != null;
    }

    /** Objetos que se gastan además del mob. */
    public static List<ItemStack> cost(FarmTemplate.EntityKind kind) {
        if (kind == FarmTemplate.EntityKind.ENDERMITE_CART) return List.of(new ItemStack(Items.MINECART));
        Item seed = seedOf(kind);
        if (seed != null) return List.of(new ItemStack(Items.BREAD, 7), new ItemStack(seed, FARMER_SEEDS));
        return List.of();
    }

    /** Descripción para el jugador (un granjero solo puede salir de un aldeano sin profesión o ya granjero). */
    public static Component describe(FarmTemplate.EntityKind kind) {
        return isFarmer(kind) ? Component.translatable("farmbuilder.mob.farmer") : typeOf(kind).getDescription();
    }

    static FarmPlan.Result place(ServerLevel level, BlockPos builderPos, BlockPos pos, FarmTemplate.EntityKind kind, boolean free) {
        EntityType<?> type = typeOf(kind);
        Entity mob;
        if (free) {
            mob = type.create(level);
            if (mob == null) return FarmPlan.Result.SKIPPED;
        } else {
            Predicate<Entity> ok = e -> e.isAlive() && !e.getTags().contains(PLACED_TAG) && !(e instanceof LivingEntity l && l.isBaby());
            if (isFarmer(kind)) {
                ok = ok.and(e -> e instanceof Villager v && (v.getVillagerData().getProfession() == VillagerProfession.NONE
                        || v.getVillagerData().getProfession() == VillagerProfession.FARMER));
            }
            List<? extends Entity> found = level.getEntities(type, new AABB(builderPos).inflate(CAPTURE_RADIUS), ok);
            if (found.isEmpty()) {
                return FarmPlan.Result.waiting(Component.translatable("farmbuilder.status.bring", describe(kind), CAPTURE_RADIUS));
            }
            for (ItemStack extra : cost(kind)) {
                if (FarmPlan.count(level, builderPos, extra.getItem()) < extra.getCount()) {
                    return FarmPlan.Result.waiting(Component.translatable("farmbuilder.status.missing", extra.getHoverName()));
                }
            }
            for (ItemStack extra : cost(kind)) {
                for (int i = 0; i < extra.getCount(); i++) FarmPlan.consume(level, builderPos, extra.getItem());
            }
            mob = found.get(0);
            mob.stopRiding();
        }

        double x = pos.getX() + 0.5, y = pos.getY(), z = pos.getZ() + 0.5;
        mob.addTag(PLACED_TAG);
        if (mob instanceof Mob m) m.setPersistenceRequired(); // no desaparecen al alejarse el jugador
        if (mob instanceof Villager v && isFarmer(kind)) prepareFarmer(v, seedOf(kind));
        if (kind == FarmTemplate.EntityKind.ENDERMITE_CART) {
            // El endermite va dentro de una vagoneta: así no se mueve, y los endermans lo ven y van a por él.
            Minecart cart = new Minecart(level, x, y + 0.0625, z);
            cart.addTag(PLACED_TAG);
            level.addFreshEntity(cart);
            if (free) {
                mob.moveTo(x, y + 0.0625, z, 0, 0);
                level.addFreshEntity(mob);
            } else {
                mob.teleportTo(x, y + 0.0625, z);
            }
            mob.startRiding(cart, true);
        } else if (free) {
            mob.moveTo(x, y, z, level.random.nextFloat() * 360f, 0);
            level.addFreshEntity(mob);
        } else {
            mob.teleportTo(x, y, z);
        }
        return FarmPlan.Result.DONE;
    }

    /**
     * Granjero. En una granja de cultivos llega con 7 de sus 8 huecos ocupados por 1 pan cada uno (el pan no se planta ni
     * se composta) y el octavo con la semilla: así solo recoge lo justo para replantar y la cosecha cae a las tolvas.
     * Sin esto se queda con todo lo que cosecha (recoge lo que tiene a 1 bloque y le caben 8 montones).
     */
    private static void prepareFarmer(Villager villager, Item seed) {
        villager.setVillagerData(villager.getVillagerData().setProfession(VillagerProfession.FARMER));
        if (seed == null) return;
        SimpleContainer inv = villager.getInventory();
        inv.clearContent();
        inv.setItem(0, new ItemStack(seed, FARMER_SEEDS));
        for (int i = 1; i < inv.getContainerSize(); i++) inv.setItem(i, new ItemStack(Items.BREAD));
    }
}
