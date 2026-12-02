package com.farmbuilder.fabric.test;

import com.farmbuilder.FarmBuilder;
import com.farmbuilder.ModContent;
import com.farmbuilder.block.FarmBuilderBlockEntity;
import com.farmbuilder.entity.MinionEntity;
import com.farmbuilder.farm.FarmJson;
import com.farmbuilder.farm.FarmPlan;
import com.farmbuilder.farm.FarmTemplate;
import com.farmbuilder.farm.FarmTemplates;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pruebas dentro del juego. Cultivos: el constructor levanta la granja, se simula el crecimiento exactamente como lo hace
 * el juego (setBlockAndUpdate: es lo que detectan los observadores) y se comprueba que la cosecha llega al cofre.
 * Granjas de mobs: GameTest no tiene jugadores, así que no hay aparición natural; se generan mobs en la plataforma y se
 * comprueba la cadena entera (cebo → caída → muerte → cofre). Cada prueba va en su propio lote para que no se solapen.
 */
public class FarmGameTests implements FabricGameTest {
    /** Estructura vacía de 12x8x12: la granja de caña (10 de ancho) no cabe en la de 8x8x8. */
    private static final String BIG = "farmbuilder-gametest:big_empty";
    /** 24x52x24: caben las versiones pequeñas de todas las granjas. */
    private static final String ARENA = "farmbuilder-gametest:arena";
    private static final BlockPos ARENA_BUILDER = new BlockPos(2, 1, 22);

    // ------------------------------------------------------------------ catálogo

    /** Todos los tamaños de todas las granjas generan plantilla, plan y lista de materiales sin errores. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "catalog")
    public void everyFarmSizeHasAValidPlan(GameTestHelper helper) {
        int count = 0;
        for (FarmTemplates.FarmType type : FarmTemplates.types()) {
            for (String size : type.sizes()) {
                String id = FarmTemplates.templateId(type.id(), size);
                FarmTemplate t = FarmTemplates.get(id);
                if (t == null) helper.fail("sin plantilla: " + id);
                if (FarmPlan.create(t, BlockPos.ZERO, Direction.NORTH).isEmpty()) helper.fail("plan vacío: " + id);
                if (FarmPlan.billOfMaterials(t).isEmpty()) helper.fail("sin materiales: " + id);
                FarmBuilder.LOGGER.info("[GameTest] {}: {}x{}x{}, {} bloques, {} mobs", id, t.sizeX(), t.sizeY(), t.sizeZ(),
                        t.blocks().size(), t.entities().size());
                count++;
            }
        }
        FarmBuilder.LOGGER.info("[GameTest] catálogo: {} plantillas válidas", count);
        helper.succeed();
    }

    // ------------------------------------------------------------------ caña de azúcar

    @GameTest(template = BIG, batch = "sugar_cane", timeoutTicks = 1600)
    public void sugarCaneFarmHarvestsIntoChest(GameTestHelper helper) {
        runHarvestTest(helper, "sugar_cane_small", Direction.NORTH, new BlockPos(1, 1, 7), Items.SUGAR_CANE, 14,
                (level, b, f) -> {
                    for (int x = 0; x <= 6; x++) {
                        level.setBlockAndUpdate(FarmPlan.toWorld(b, f, new BlockPos(x, 4, 2)), Blocks.SUGAR_CANE.defaultBlockState());
                        level.setBlockAndUpdate(FarmPlan.toWorld(b, f, new BlockPos(x, 5, 2)), Blocks.SUGAR_CANE.defaultBlockState());
                    }
                },
                (level, b, f) -> {
                    for (int x = 0; x <= 6; x++) {
                        if (!level.getBlockState(FarmPlan.toWorld(b, f, new BlockPos(x, 4, 2))).isAir()) throw new GameTestAssertException("caña sin cosechar en x=" + x);
                        if (!level.getBlockState(FarmPlan.toWorld(b, f, new BlockPos(x, 3, 2))).is(Blocks.SUGAR_CANE)) throw new GameTestAssertException("se perdió la base en x=" + x);
                    }
                },
                new BlockPos(8, 1, 2));
    }

    // ------------------------------------------------------------------ sandía / calabaza

    @GameTest(template = EMPTY_STRUCTURE, batch = "melon", timeoutTicks = 1600)
    public void melonFarmHarvestsIntoChest(GameTestHelper helper) {
        stemTest(helper, "melon_small", Direction.NORTH, new BlockPos(1, 1, 7), Blocks.MELON, Blocks.ATTACHED_MELON_STEM, Items.MELON_SLICE, 18);
    }

    /** Orientada al este para comprobar también el giro de la plantilla. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "pumpkin", timeoutTicks = 1600)
    public void pumpkinFarmHarvestsIntoChestFacingEast(GameTestHelper helper) {
        stemTest(helper, "pumpkin_small", Direction.EAST, new BlockPos(0, 1, 1), Blocks.PUMPKIN, Blocks.ATTACHED_PUMPKIN_STEM, Items.PUMPKIN, 6);
    }

    private void stemTest(GameTestHelper helper, String farm, Direction facing, BlockPos builderRel,
                          Block fruit, Block attachedStem, Item product, int expected) {
        runHarvestTest(helper, farm, facing, builderRel, product, expected,
                (level, b, f) -> {
                    for (int x = 0; x <= 5; x++) {
                        level.setBlockAndUpdate(FarmPlan.toWorld(b, f, new BlockPos(x, 3, 3)), fruit.defaultBlockState());
                        level.setBlockAndUpdate(FarmPlan.toWorld(b, f, new BlockPos(x, 3, 2)),
                                attachedStem.defaultBlockState().setValue(AttachedStemBlock.FACING, f));
                    }
                },
                (level, b, f) -> {
                    for (int x = 0; x <= 5; x++) {
                        if (level.getBlockState(FarmPlan.toWorld(b, f, new BlockPos(x, 3, 3))).is(fruit)) throw new GameTestAssertException("fruto sin cosechar en x=" + x);
                    }
                },
                new BlockPos(6, 1, 3));
    }

    // ------------------------------------------------------------------ kelp

    /** Dos rondas de crecimiento: la segunda comprueba que el agua se repone donde entró la cabeza del pistón. */
    @GameTest(template = ARENA, batch = "kelp", timeoutTicks = 2400)
    public void kelpFarmHarvestsTwiceIntoChest(GameTestHelper helper) {
        int[] kelpColumns = {0, 2, 4, 6, 8, 10, 12, 14};
        int[] round = {0};
        runHarvestTest(helper, "kelp_small", Direction.NORTH, ARENA_BUILDER, Items.KELP, 2 * kelpColumns.length,
                (level, b, f) -> {
                    for (int x : kelpColumns) level.setBlockAndUpdate(FarmPlan.toWorld(b, f, new BlockPos(x, 3, 2)), Blocks.KELP.defaultBlockState());
                    round[0] = 1;
                },
                (level, b, f) -> {
                    for (int x : kelpColumns) {
                        BlockPos base = FarmPlan.toWorld(b, f, new BlockPos(x, 2, 2));
                        BlockPos grow = FarmPlan.toWorld(b, f, new BlockPos(x, 3, 2));
                        if (!level.getBlockState(base).is(Blocks.KELP)) throw new GameTestAssertException("base de kelp perdida en x=" + x + ": " + level.getBlockState(base));
                        if (!level.getFluidState(grow).isSource() || level.getBlockState(grow).is(Blocks.KELP)) {
                            throw new GameTestAssertException("sin cosechar o sin agua en x=" + x + ": " + level.getBlockState(grow));
                        }
                    }
                    if (round[0] == 1) { // segunda ronda
                        round[0] = 2;
                        for (int x : kelpColumns) level.setBlockAndUpdate(FarmPlan.toWorld(b, f, new BlockPos(x, 3, 2)), Blocks.KELP.defaultBlockState());
                        throw new GameTestAssertException("segunda ronda");
                    }
                },
                new BlockPos(15, 2, 1));
    }

    // ------------------------------------------------------------------ bambú

    @GameTest(template = ARENA, batch = "bamboo", timeoutTicks = 2400)
    public void bambooFarmHarvestsIntoChest(GameTestHelper helper) {
        int columns = 12, blocks = 9; // se cosechan de y3 a y11
        runHarvestTest(helper, "bamboo_medium", Direction.NORTH, ARENA_BUILDER, Items.BAMBOO, columns * blocks * 9 / 10,
                (level, b, f) -> {
                    for (int y = 3; y <= 11; y++) {
                        for (int x = 0; x < columns; x++) {
                            level.setBlockAndUpdate(FarmPlan.toWorld(b, f, new BlockPos(x, y, 2)), Blocks.BAMBOO.defaultBlockState());
                        }
                    }
                },
                (level, b, f) -> {
                    for (int x = 0; x < columns; x++) {
                        if (!level.getBlockState(FarmPlan.toWorld(b, f, new BlockPos(x, 2, 2))).is(Blocks.BAMBOO)) throw new GameTestAssertException("base perdida en x=" + x);
                        if (!level.getBlockState(FarmPlan.toWorld(b, f, new BlockPos(x, 3, 2))).isAir()) throw new GameTestAssertException("sin cosechar en x=" + x);
                    }
                },
                new BlockPos(12, 0, 2));
    }

    // ------------------------------------------------------------------ pollo

    /** Se aceleran la puesta (eggTime) y el crecimiento (edad) para no esperar 20 minutos. */
    @GameTest(template = ARENA, batch = "chicken", timeoutTicks = 4000)
    public void chickenFarmCooksChickens(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos builder = helper.absolutePos(ARENA_BUILDER);
        placeBuilder(level, builder, "chicken_small", Direction.NORTH, true);
        BlockPos chest = FarmPlan.toWorld(builder, Direction.NORTH, new BlockPos(8, 0, 1));
        AABB area = new AABB(builder).inflate(16);
        helper.succeedWhen(() -> {
            if (level.getBlockState(builder).is(ModContent.FARM_BUILDER)) throw new GameTestAssertException("construyendo: " + status(level, builder));
            List<Chicken> chickens = level.getEntitiesOfClass(Chicken.class, area);
            for (Chicken c : chickens) {
                if (c.isBaby()) c.setAge(0);           // crece ya: debería tocar la lava
                else if (c.eggTime > 20) c.eggTime = 20; // pone ya
            }
            int cooked = countIn(level, chest, Items.COOKED_CHICKEN);
            if (cooked < 1) throw new GameTestAssertException("sin pollo asado (gallinas: " + chickens.size() + ")");
            FarmBuilder.LOGGER.info("[GameTest] chicken: {} pollos asados", cooked);
        });
    }

    // ------------------------------------------------------------------ hierro

    /**
     * Ciclo completo de la granja de hierro: de noche los aldeanos tienen que dormir en sus camas (es requisito para
     * pedir gólems); de día, al ver al zombi, piden un gólem, que cae a la lava y deja hierro en el cofre.
     */
    @GameTest(template = ARENA, batch = "iron", timeoutTicks = 12000)
    public void ironFarmVillagersSleepThenGolemDropsIron(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        BlockPos builder = helper.absolutePos(ARENA_BUILDER);
        placeBuilder(level, builder, "iron_small", Direction.NORTH, true);
        BlockPos chest = FarmPlan.toWorld(builder, Direction.NORTH, new BlockPos(10, 0, 9));
        AABB area = new AABB(builder).inflate(30);
        int[] phase = {0};
        helper.succeedWhen(() -> {
            if (level.getBlockState(builder).is(ModContent.FARM_BUILDER)) throw new GameTestAssertException("construyendo: " + status(level, builder)
                    + " | " + dump(level, builder, 8, 22, 10, 8, 23, 10, 8, 24, 10, 8, 25, 10));
            List<Villager> villagers = level.getEntitiesOfClass(Villager.class, area);
            if (villagers.size() != 3) helper.fail("hay " + villagers.size() + " aldeanos (deberían ser 3)");
            if (phase[0] == 0) {
                level.setDayTime(13000); // noche
                phase[0] = 1;
            }
            long slept = villagers.stream().filter(v -> v.getBrain().hasMemoryValue(MemoryModuleType.LAST_SLEPT)).count();
            if (phase[0] == 1) {
                long homes = villagers.stream().filter(v -> v.getBrain().hasMemoryValue(MemoryModuleType.HOME)).count();
                if (slept < 3) throw new GameTestAssertException("de noche: " + homes + "/3 con cama, " + slept + "/3 han dormido");
                level.setDayTime(1000); // día
                phase[0] = 2;
                FarmBuilder.LOGGER.info("[GameTest] iron: los 3 aldeanos han dormido");
            }
            int iron = countIn(level, chest, Items.IRON_INGOT);
            if (iron < 1) {
                long scared = villagers.stream().filter(v -> v.getBrain().hasMemoryValue(MemoryModuleType.NEAREST_HOSTILE)).count();
                int golems = level.getEntitiesOfClass(IronGolem.class, area).size();
                throw new GameTestAssertException("de día: " + scared + "/3 asustados, gólems vivos: " + golems + ", hierro: 0");
            }
            FarmBuilder.LOGGER.info("[GameTest] iron: {} lingotes en el cofre", iron);
        });
    }

    // ------------------------------------------------------------------ oro / enderman / torre

    @GameTest(template = ARENA, batch = "gold", timeoutTicks = 4000)
    public void goldFarmLuresAndKillsZombifiedPiglins(GameTestHelper helper) {
        mobFarmTest(helper, "gold_small", new BlockPos(11, 0, 9), 28 + 1, 17, List.of(EntityType.ZOMBIFIED_PIGLIN), 6,
                List.of(Items.ROTTEN_FLESH, Items.GOLD_NUGGET, Items.GOLDEN_SWORD));
    }

    @GameTest(template = ARENA, batch = "enderman", timeoutTicks = 4000)
    public void endermanFarmLuresAndKillsEndermen(GameTestHelper helper) {
        helper.getLevel().setDayTime(18000); // de día se teletransportarían bajo el sol
        mobFarmTest(helper, "enderman_small", new BlockPos(11, 0, 9), 46 + 1, 17, List.of(EntityType.ENDERMAN), 10,
                List.of(Items.ENDER_PEARL));
    }

    @GameTest(template = ARENA, batch = "mob_tower", timeoutTicks = 8000)
    public void mobTowerDropsAndKillsMobs(GameTestHelper helper) {
        mobFarmTest(helper, "mob_tower_small", new BlockPos(10, 0, 9), 30 + 4, 16,
                List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.CREEPER, EntityType.WITCH, EntityType.ZOMBIE, EntityType.SKELETON), 6,
                List.of(Items.ROTTEN_FLESH, Items.BONE, Items.ARROW, Items.GUNPOWDER, Items.REDSTONE, Items.GLOWSTONE_DUST, Items.SUGAR,
                        Items.STICK, Items.GLASS_BOTTLE, Items.SPIDER_EYE));
    }

    /**
     * Genera mobs en las esquinas de la plataforma (y = altura de los pies) y espera a que todos mueran en la granja
     * y llegue algún botín al cofre.
     */
    private static void mobFarmTest(GameTestHelper helper, String farm, BlockPos chestLocal, int feetY, int platform,
                                    List<EntityType<? extends Mob>> types, int count, List<Item> loot) {
        mobFarmTest(helper, farm, chestLocal, feetY, platform, types, count, loot, 0);
    }

    /** @param maxAlive supervivientes aceptados (los endermans se teletransportan al azar al recibir daño). */
    private static void mobFarmTest(GameTestHelper helper, String farm, BlockPos chestLocal, int feetY, int platform,
                                    List<EntityType<? extends Mob>> types, int count, List<Item> loot, int maxAlive) {
        ServerLevel level = helper.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        BlockPos builder = helper.absolutePos(ARENA_BUILDER);
        placeBuilder(level, builder, farm, Direction.NORTH, true);
        BlockPos chest = FarmPlan.toWorld(builder, Direction.NORTH, chestLocal);
        List<Mob> mobs = new ArrayList<>();
        String[] miteDeath = {null};
        helper.onEachTick(() -> {
            if (miteDeath[0] != null || !farm.startsWith("enderman")) return;
            for (var mite : level.getEntitiesOfClass(net.minecraft.world.entity.monster.Endermite.class, new AABB(builder).inflate(64), e -> true)) {
                if (mite.isDeadOrDying() && mite.getLastDamageSource() != null) {
                    var src = mite.getLastDamageSource();
                    miteDeath[0] = src.getMsgId() + " por " + (src.getEntity() == null ? "nadie" : src.getEntity().getType().toShortString())
                            + String.format(java.util.Locale.ROOT, " en (%.1f,%.1f,%.1f)", mite.getX() - builder.getX(), mite.getY() - builder.getY(), mite.getZ() - builder.getZ());
                    FarmBuilder.LOGGER.info("[GameTest] endermite muerto: {}", miteDeath[0]);
                }
            }
        });
        helper.succeedWhen(() -> {
            if (miteDeath[0] != null) helper.fail("el endermite cebo ha muerto: " + miteDeath[0]);
            if (level.getBlockState(builder).is(ModContent.FARM_BUILDER)) throw new GameTestAssertException("construyendo: " + status(level, builder));
            if (mobs.isEmpty()) {
                int[][] spots = {{1, 2}, {platform - 2, 2}, {1, platform - 1}, {platform - 2, platform - 1}, {platform / 2, 2}, {1, platform / 2}};
                for (int i = 0; i < count; i++) {
                    int[] s = spots[i % spots.length];
                    Mob mob = types.get(i % types.size()).create(level);
                    BlockPos p = FarmPlan.toWorld(builder, Direction.NORTH, new BlockPos(s[0], feetY, s[1]));
                    mob.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
                    mob.setPersistenceRequired();
                    level.addFreshEntity(mob);
                    mobs.add(mob);
                }
                throw new GameTestAssertException("mobs generados");
            }
            long alive = mobs.stream().filter(Mob::isAlive).count();
            int items = 0;
            for (Item item : loot) items += countIn(level, chest, item);
            if (alive > maxAlive || items == 0) {
                StringBuilder where = new StringBuilder();
                mobs.stream().filter(Mob::isAlive).forEach(m -> where.append(String.format(java.util.Locale.ROOT, "%s(%.1f,%.1f,%.1f hp%.0f en %s) ",
                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath(),
                        m.getX() - builder.getX(), m.getY() - builder.getY(), m.getZ() - builder.getZ(), m.getHealth(),
                        net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(m.blockPosition().below()).getBlock()).getPath())));
                String extra = farm.startsWith("mob_tower") ? dump(level, builder, 3, 31, 9, 6, 31, 9, 7, 31, 9, 8, 31, 9, 8, 30, 9, 8, 29, 9, 8, 15, 9, 8, 2, 9, 8, 1, 9, 2, 31, 1, 2, 31, 2, 2, 31, 3) : "";
                throw new GameTestAssertException(farm + ": vivos " + alive + "/" + mobs.size() + " " + where + "botín en el cofre " + items + " | " + extra);
            }
            if (farm.startsWith("gold") && !level.getBlockState(FarmPlan.toWorld(builder, Direction.NORTH, new BlockPos(8, 31, 9))).is(Blocks.TURTLE_EGG)) {
                helper.fail("el huevo de tortuga cebo se ha roto");
            }
            if (farm.startsWith("enderman")) {
                // El cebo tiene que seguir vivo: si un enderman atascado lo matara, la granja dejaría de funcionar.
                var mites = level.getEntitiesOfClass(net.minecraft.world.entity.monster.Endermite.class, new AABB(builder).inflate(64));
                if (mites.isEmpty() || !mites.get(0).isAlive()) helper.fail("el endermite cebo ha muerto");
                if (mites.get(0).getVehicle() == null) helper.fail("el endermite ha salido de la vagoneta");
                FarmBuilder.LOGGER.info("[GameTest] enderman: el endermite sigue vivo en su vagoneta (vida {})", mites.get(0).getHealth());
            }
            FarmBuilder.LOGGER.info("[GameTest] {}: {}/{} mobs muertos, {} objetos de botín en el cofre", farm, mobs.size() - alive, mobs.size(), items);
        });
    }

    // ------------------------------------------------------------------ aldeanos: cultivos con granjero

    @GameTest(template = BIG, batch = "villager_carrots", timeoutTicks = 6000)
    public void farmerHarvestsCarrotsIntoChest(GameTestHelper helper) {
        villagerCropTest(helper, "villager_carrots_small", Blocks.CARROTS, Items.CARROT, 20);
    }

    @GameTest(template = BIG, batch = "villager_wheat", timeoutTicks = 6000)
    public void farmerHarvestsWheatIntoChest(GameTestHelper helper) {
        villagerCropTest(helper, "villager_wheat_small", Blocks.WHEAT, Items.WHEAT, 10);
    }

    /** Cultivos maduros de golpe; de día (horario de trabajo) el granjero cosecha y la cosecha tiene que llegar al cofre. */
    private static void villagerCropTest(GameTestHelper helper, String farm, Block crop, Item product, int expected) {
        ServerLevel level = helper.getLevel();
        BlockPos builder = helper.absolutePos(new BlockPos(1, 1, 9));
        placeBuilder(level, builder, farm, Direction.NORTH, true);
        BlockPos chest = FarmPlan.toWorld(builder, Direction.NORTH, new BlockPos(5, 0, 1));
        boolean[] ripe = {false};
        helper.succeedWhen(() -> {
            if (level.getBlockState(builder).is(ModContent.FARM_BUILDER)) throw new GameTestAssertException("construyendo: " + status(level, builder));
            level.setDayTime(3000); // trabajo
            if (!ripe[0]) {
                ripe[0] = true;
                for (int x = 0; x < 5; x++) for (int z = 1; z <= 5; z++) {
                    BlockPos p = FarmPlan.toWorld(builder, Direction.NORTH, new BlockPos(x, 2, z));
                    if (level.getBlockState(p).getBlock() instanceof net.minecraft.world.level.block.CropBlock c) level.setBlockAndUpdate(p, c.getStateForAge(c.getMaxAge()));
                }
                throw new GameTestAssertException("cultivos maduros");
            }
            int got = countIn(level, chest, product);
            if (got < expected) {
                StringBuilder farmers = new StringBuilder();
                for (Villager v : level.getEntitiesOfClass(Villager.class, new AABB(builder).inflate(12))) {
                    farmers.append(v.getVillagerData().getProfession()).append(" trabajo=").append(v.getBrain().hasMemoryValue(MemoryModuleType.JOB_SITE))
                            .append(" inv=");
                    for (int i = 0; i < v.getInventory().getContainerSize(); i++) {
                        ItemStack st = v.getInventory().getItem(i);
                        if (!st.isEmpty()) farmers.append(st.getCount()).append(st.getItem().toString().replace("minecraft:", "")).append(',');
                    }
                    farmers.append(' ');
                }
                throw new GameTestAssertException("en el cofre hay " + got + "/" + expected + " de " + product + "; " + farmers);
            }
            FarmBuilder.LOGGER.info("[GameTest] {}: {} de {} en el cofre", farm, got, product);
        });
    }

    // ------------------------------------------------------------------ aldeanos: criadero

    /**
     * Ciclo completo: los adultos (con comida) crían si hay cama libre; el bebé sale por el hueco de 1 bloque al corral de
     * abajo; esa noche, al no poder llegar a su cama, la suelta (para que el criadero siga).
     */
    @GameTest(template = ARENA, batch = "villager_breeder", timeoutTicks = 24000)
    public void breederBabyLeavesAndFreesItsBed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos builder = helper.absolutePos(ARENA_BUILDER);
        placeBuilder(level, builder, "villager_breeder_medium", Direction.NORTH, true);
        AABB area = new AABB(builder).inflate(20);
        int[] phase = {0};
        Villager[] baby = {null};
        helper.succeedWhen(() -> {
            if (level.getBlockState(builder).is(ModContent.FARM_BUILDER)) throw new GameTestAssertException("construyendo: " + status(level, builder));
            List<Villager> all = level.getEntitiesOfClass(Villager.class, area);
            if (phase[0] == 0) { // comida para los dos que crían
                for (Villager v : all) {
                    if (v.getVillagerData().getProfession() != net.minecraft.world.entity.npc.VillagerProfession.FARMER) v.getInventory().addItem(new ItemStack(Items.BREAD, 3));
                }
                phase[0] = 1;
            }
            if (phase[0] == 1) {
                level.setDayTime(1000); // tiempo libre: es cuando crían
                baby[0] = all.stream().filter(Villager::isBaby).findFirst().orElse(null);
                long homes = all.stream().filter(v -> v.getBrain().hasMemoryValue(MemoryModuleType.HOME)).count();
                if (baby[0] == null) throw new GameTestAssertException("sin bebé todavía (" + all.size() + " aldeanos, " + homes + " con cama)");
                phase[0] = 2;
                FarmBuilder.LOGGER.info("[GameTest] breeder: ha nacido un bebé (cama: {})", baby[0].getBrain().getMemory(MemoryModuleType.HOME).map(g -> "sí").orElse("no"));
            }
            BlockPos local = new BlockPos((int) Math.floor(baby[0].getX()) - builder.getX(), (int) Math.floor(baby[0].getY()) - builder.getY(), 0);
            if (phase[0] == 2) {
                level.setDayTime(1000);
                if (level.getGameTime() % 1000 == 0) {
                    FarmBuilder.LOGGER.info("[GameTest] breeder diag: bebé en ({},{},{}) actividad={} | {}",
                            String.format(java.util.Locale.ROOT, "%.1f", baby[0].getX() - builder.getX()),
                            String.format(java.util.Locale.ROOT, "%.1f", baby[0].getY() - builder.getY()),
                            String.format(java.util.Locale.ROOT, "%.1f", builder.getZ() - baby[0].getZ() - 1),
                            baby[0].getBrain().getActiveNonCoreActivity().map(Object::toString).orElse("?"),
                            dump(level, builder, 1, 3, 6, 1, 4, 6, 9, 4, 6));
                }
                if (local.getY() > 1) throw new GameTestAssertException("el bebé sigue en el recinto (y=" + local.getY() + ")");
                phase[0] = 3;
                FarmBuilder.LOGGER.info("[GameTest] breeder: el bebé ha salido al corral");
            }
            level.setDayTime(14000); // noche
            if (baby[0].getBrain().hasMemoryValue(MemoryModuleType.HOME)) throw new GameTestAssertException("de noche: el bebé aún no ha soltado su cama");
            if (local.getY() > 1) helper.fail("el bebé ha vuelto al recinto");
            FarmBuilder.LOGGER.info("[GameTest] breeder: el bebé ha soltado su cama; el criadero puede seguir");
        });
    }

    // ------------------------------------------------------------------ supervivencia: consumo de materiales

    /**
     * Supervivencia: el minion construye la granja con lo que hay en el cofre de obra, gasta exactamente la lista de
     * materiales (el cubo de agua no se gasta) y desaparece al terminar.
     */
    @GameTest(template = BIG, batch = "survival", timeoutTicks = 12000)
    public void survivalMinionBuildsFromBuildChest(GameTestHelper helper) {
        survivalBuild(helper, new BlockPos(1, 1, 7), "sugar_cane_small", 1);
    }

    /** Mediana: trabajan dos minions a la vez y el resultado es el mismo (materiales exactos, granja completa). */
    @GameTest(template = ARENA, batch = "survival_medium", timeoutTicks = 12000)
    public void survivalMediumUsesTwoMinions(GameTestHelper helper) {
        survivalBuild(helper, ARENA_BUILDER, "sugar_cane_medium", 2);
    }

    /** Una granja de datapack (mediana) construida en supervivencia por dos minions. */
    @GameTest(template = BIG, batch = "survival_datapack", timeoutTicks = 12000)
    public void survivalDatapackFarmUsesTwoMinions(GameTestHelper helper) {
        survivalBuild(helper, new BlockPos(1, 1, 7), CUSTOM_FARM + "_medium", 2);
    }

    private void survivalBuild(GameTestHelper helper, BlockPos builderLocal, String templateId, int expectedMinions) {
        ServerLevel level = helper.getLevel();
        BlockPos builder = helper.absolutePos(builderLocal);
        FarmTemplate template = FarmTemplates.get(templateId);
        if (template == null) helper.fail("no existe la granja " + templateId);

        BlockPos chestPos = builder.west();
        level.setBlockAndUpdate(chestPos, ModContent.BUILD_CHEST.defaultBlockState());
        Container chest = (Container) level.getBlockEntity(chestPos);
        int slot = 0;
        for (Map.Entry<Item, Integer> e : FarmPlan.billOfMaterials(template).entrySet()) {
            int left = e.getValue();
            int max = new ItemStack(e.getKey()).getMaxStackSize();
            while (left > 0) {
                int n = Math.min(left, max);
                if (slot >= chest.getContainerSize()) helper.fail("la lista de materiales no cabe en el cofre de obra");
                chest.setItem(slot++, new ItemStack(e.getKey(), n));
                left -= n;
            }
        }

        placeBuilder(level, builder, templateId, Direction.NORTH, false);
        int[] maxMinions = {0};
        int[] maxFlying = {0};
        long start = level.getGameTime();
        AABB area = new AABB(builder).inflate(40);
        helper.onEachTick(() -> {
            List<MinionEntity> minions = level.getEntitiesOfClass(MinionEntity.class, area, m -> builder.equals(m.builderPos()));
            maxMinions[0] = Math.max(maxMinions[0], minions.size());
            maxFlying[0] = Math.max(maxFlying[0], (int) minions.stream().filter(MinionEntity::isBusy).count());
        });
        helper.succeedWhen(() -> {
            if (level.getBlockState(builder).is(ModContent.FARM_BUILDER)) {
                throw new GameTestAssertException("construyendo: " + status(level, builder) + " | " + dump(level, builder, 1, 1, 1, 2, 1, 1, 1, 2, 1));
            }
            if (maxMinions[0] != expectedMinions) helper.fail("minions: " + maxMinions[0] + " (se esperaban " + expectedMinions + ")");
            if (expectedMinions > 1 && maxFlying[0] < 2) helper.fail("los minions no han trabajado a la vez");
            if (!level.getEntitiesOfClass(MinionEntity.class, area, m -> builder.equals(m.builderPos())).isEmpty()) throw new GameTestAssertException("los minions aún no se han ido");
            int left = 0, waterBuckets = 0;
            StringBuilder leftovers = new StringBuilder();
            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack st = chest.getItem(i);
                if (st.is(Items.WATER_BUCKET)) waterBuckets += st.getCount();
                else if (!st.isEmpty()) { left += st.getCount(); leftovers.append(st.getCount()).append("x ").append(st.getItem()).append(' '); }
            }
            if (left != 0) helper.fail("sobran " + left + " materiales: " + leftovers);
            if (waterBuckets != 1) helper.fail("el cubo de agua no debería gastarse (cubos de agua: " + waterBuckets + ")");
            int wrong = 0;
            for (Map.Entry<BlockPos, net.minecraft.world.level.block.state.BlockState> e : template.blocks().entrySet()) {
                if (!level.getBlockState(FarmPlan.toWorld(builder, Direction.NORTH, e.getKey())).is(e.getValue().getBlock())) wrong++;
            }
            if (wrong > 0) helper.fail(wrong + " bloques no coinciden con la plantilla");
            FarmBuilder.LOGGER.info("[GameTest] supervivencia {}: {} minion(s), hasta {} volando a la vez, {} ticks; materiales exactos",
                    templateId, maxMinions[0], maxFlying[0], level.getGameTime() - start);
        });
    }

    // ------------------------------------------------------------------ granjas de datapacks

    /** La del datapack de pruebas (src/gametest/resources/data/farmbuilder-gametest/farmbuilder/farms). */
    private static final String CUSTOM_FARM = "farmbuilder-gametest:manual_cane";

    /** La granja del datapack aparece en el catálogo y se construye girada (mirando al este) como las incluidas. */
    @GameTest(template = BIG, batch = "datapack", timeoutTicks = 2000)
    public void datapackFarmIsLoadedAndBuilds(GameTestHelper helper) {
        FarmTemplates.FarmType type = FarmTemplates.type(CUSTOM_FARM);
        if (type == null) helper.fail("la granja del datapack no se ha cargado");
        if (!type.isCustom() || !type.sizes().equals(List.of("small", "medium"))) helper.fail("tipo mal leído: " + type.sizes());
        if (!FarmTemplates.displayName(CUSTOM_FARM + "_small").getString().contains("Caña manual")) helper.fail("nombre mal leído");
        ServerLevel level = helper.getLevel();
        BlockPos builder = helper.absolutePos(new BlockPos(2, 1, 2));
        placeBuilder(level, builder, CUSTOM_FARM + "_small", Direction.EAST, true);
        helper.succeedWhen(() -> {
            if (level.getBlockState(builder).is(ModContent.FARM_BUILDER)) throw new GameTestAssertException("construyendo: " + status(level, builder));
            // Columna 1, capa 2, fila 1 = caña; columna 2, capa 1, fila 1 = agua (coordenadas de la plantilla, giradas al este).
            if (!level.getBlockState(FarmPlan.toWorld(builder, Direction.EAST, new BlockPos(1, 2, 1))).is(Blocks.SUGAR_CANE)) helper.fail("falta la caña");
            if (!level.getBlockState(FarmPlan.toWorld(builder, Direction.EAST, new BlockPos(2, 1, 1))).is(Blocks.WATER)) helper.fail("falta el agua");
            if (!level.getBlockState(FarmPlan.toWorld(builder, Direction.EAST, new BlockPos(0, 0, 0))).is(Blocks.STONE_BRICKS)) helper.fail("falta el borde");
            FarmBuilder.LOGGER.info("[GameTest] datapack: {} cargada y construida mirando al este", CUSTOM_FARM);
        });
    }

    /** El lector rechaza con un mensaje claro los JSON mal hechos o con bloques prohibidos. */
    @GameTest(template = EMPTY_STRUCTURE, batch = "datapack_errors")
    public void invalidDatapackFarmsAreRejected(GameTestHelper helper) {
        String ok = "{\"name\":\"x\",\"sizes\":{\"small\":{\"palette\":{\"#\":\"%s\"},\"layers\":[[\"#\"]]}}}";
        String[][] bad = {
                {String.format(ok, "minecraft:command_block"), "no permitido"},
                {String.format(ok, "minecraft:bedrock"), "no permitido"},
                {String.format(ok, "minecraft:spawner"), "no permitido"},
                {String.format(ok, "minecraft:no_existe"), "no válido"},
                {"{\"sizes\":{}}", "name"},
                {"{\"name\":\"x\",\"sizes\":{\"huge\":{}}}", "tamaño"},
                {"{\"name\":\"x\",\"sizes\":{\"small\":{\"palette\":{\"#\":\"minecraft:stone\"},\"layers\":[[\"#X\"]]}}}", "paleta"},
                {"{\"name\":\"x\",\"sizes\":{\"small\":{\"origin\":[0,0,-2],\"palette\":{\"#\":\"minecraft:stone\"},\"layers\":[[\"#\"]]}}}", "detrás"},
        };
        for (String[] c : bad) {
            try {
                FarmJson.parse("test:bad", JsonParser.parseString(c[0]).getAsJsonObject());
                helper.fail("debería rechazarse: " + c[0]);
            } catch (IllegalArgumentException e) {
                if (!e.getMessage().contains(c[1])) helper.fail("mensaje inesperado para " + c[0] + ": " + e.getMessage());
            }
        }
        // Y uno correcto: estados con propiedades, entidades y origen.
        FarmTemplates.FarmType t = FarmJson.parse("test:good", JsonParser.parseString(
                "{\"name\":\"Buena\",\"dimension\":\"nether\",\"sizes\":{\"large\":{\"origin\":[-1,0,0],"
                        + "\"palette\":{\"H\":\"minecraft:hopper[facing=east]\"},\"layers\":[[\"H.H\"]],"
                        + "\"entities\":[{\"pos\":[1,0,0],\"kind\":\"zombie\"}]}}}").getAsJsonObject());
        FarmTemplate tpl = t.factory().apply("large");
        if (!t.dimension().equals("nether") || tpl.blocks().size() != 2 || tpl.entities().size() != 1 || tpl.min().getX() != -1) {
            helper.fail("granja correcta mal leída");
        }
        if (FarmTemplates.workers("test:good_large") != 3) helper.fail("las grandes llevan 3 minions");
        helper.succeed();
    }

    // ------------------------------------------------------------------ utilidades

    @FunctionalInterface
    private interface FarmAction {
        void run(ServerLevel level, BlockPos builder, Direction facing);
    }

    /** Volcado de bloques/fluidos en posiciones locales, para diagnosticar fallos. */
    private static String dump(ServerLevel level, BlockPos builder, int... xyz) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i + 2 < xyz.length; i += 3) {
            BlockPos w = FarmPlan.toWorld(builder, Direction.NORTH, new BlockPos(xyz[i], xyz[i + 1], xyz[i + 2]));
            var st = level.getBlockState(w);
            sb.append(String.format(java.util.Locale.ROOT, "[%d,%d,%d]=%s%s ", xyz[i], xyz[i + 1], xyz[i + 2],
                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath(),
                    st.getFluidState().isEmpty() ? "" : "~" + st.getFluidState().getAmount()));
        }
        return sb.toString();
    }

    private static String status(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FarmBuilderBlockEntity be ? be.statusMessage().getString() : "?";
    }

    private static int countIn(ServerLevel level, BlockPos pos, Item item) {
        Container box = HopperBlockEntity.getContainerAt(level, pos);
        if (box == null) throw new GameTestAssertException("no hay cofre de salida en " + pos);
        return box.countItem(item);
    }

    private static void placeBuilder(ServerLevel level, BlockPos pos, String farm, Direction facing, boolean creative) {
        level.setBlockAndUpdate(pos, ModContent.FARM_BUILDER.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof FarmBuilderBlockEntity be)) throw new GameTestAssertException("sin block entity");
        be.configure(farm, facing, creative);
    }

    private static void runHarvestTest(GameTestHelper helper, String farm, Direction facing, BlockPos builderRel,
                                       Item product, int expected, FarmAction grow, FarmAction checkHarvested, BlockPos chestLocal) {
        ServerLevel level = helper.getLevel();
        BlockPos builder = helper.absolutePos(builderRel);
        placeBuilder(level, builder, farm, facing, true);
        BlockPos chest = FarmPlan.toWorld(builder, facing, chestLocal);
        boolean[] grown = {false};

        helper.succeedWhen(() -> {
            if (level.getBlockState(builder).is(ModContent.FARM_BUILDER)) throw new GameTestAssertException("construyendo " + farm + ": " + status(level, builder));
            if (!grown[0]) {
                grown[0] = true;
                grow.run(level, builder, facing);
                throw new GameTestAssertException("esperando la cosecha");
            }
            checkHarvested.run(level, builder, facing);
            int count = countIn(level, chest, product);
            if (count < expected) {
                StringBuilder items = new StringBuilder();
                level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new AABB(builder).inflate(32)).stream().limit(8)
                        .forEach(e -> items.append(String.format(java.util.Locale.ROOT, "%s(%.1f,%.1f,%.1f) ", e.getItem().getItem(),
                                e.getX() - builder.getX(), e.getY() - builder.getY(), e.getZ() - builder.getZ())));
                throw new GameTestAssertException("en el cofre hay " + count + "/" + expected + " de " + product + "; objetos sueltos: " + items
                        + (farm.startsWith("kelp") ? " | " + dump(level, builder, 0, 3, 2, 0, 3, 1, 0, 2, 1, 1, 3, 2) : ""));
            }
            FarmBuilder.LOGGER.info("[GameTest] {} ({}): {} unidades de {} en el cofre", farm, facing, count, product);
        });
    }
}
