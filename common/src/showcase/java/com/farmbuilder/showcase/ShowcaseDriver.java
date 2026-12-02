package com.farmbuilder.showcase;

import com.farmbuilder.FarmBuilder;
import com.farmbuilder.ModContent;
import com.farmbuilder.block.FarmBuilderBlockEntity;
import com.farmbuilder.farm.FarmEntities;
import com.farmbuilder.farm.FarmPlan;
import com.farmbuilder.farm.FarmTemplate;
import com.farmbuilder.farm.FarmTemplates;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Escaparate para la documentación (solo desarrollo; común a Fabric y NeoForge). Al abrirse el cliente:
 * crea un mundo plano en creativo, construye cada granja con el propio constructor, la deja "viva" (cultivos maduros,
 * frutos...), congela el tiempo, levanta al lado una copia cortada por la mitad para enseñar el mecanismo, y hace dos
 * capturas por granja (exterior y corte). Exporta también tamaño, producción, materiales y mobs a farms.json.
 */
public class ShowcaseDriver {
    /** Tipo y tamaño de cada granja que se fotografía. */
    private static final String[][] FARMS = {
            {"sugar_cane", "small"}, {"melon", "small"}, {"pumpkin", "small"}, {"kelp", "small"}, {"bamboo", "medium"},
            {"chicken", "small"}, {"villager_carrots", "small"}, {"villager_wheat", "small"}, {"villager_breeder", "medium"},
            {"iron", "small"}, {"mob_tower", "small"}, {"gold", "small"}, {"enderman", "small"}};
    private static final int SPACING = 48;
    private static final int CUT_OFFSET = 80; // las copias cortadas, al norte
    private static final int SETTLE_TICKS = 420; // el minion de la demo trabaja este rato antes de congelar
    private static final String MINION_FARM = "sugar_cane_medium";

    private enum Phase { WAIT_TITLE, WAIT_WORLD, BUILDING, SETTLING, SHOOTING, BOOK, DONE }

    private record Shot(String file, Vec3 eye, Vec3 target) {}

    private Phase phase = Phase.WAIT_TITLE;
    private int ticks;
    private int groundY;
    private final List<BlockPos> builders = new ArrayList<>();
    private final List<Shot> shots = new ArrayList<>();
    private int shotIndex;
    private BlockPos previewBuilder, minionBuilder;

    /** Lo llama cada cargador al final de cada tick del cliente. */
    public void tick(Minecraft mc) {
        ticks++;
        // Un menú abierto (pausa al perder el foco, etc.) congela el mundo de un jugador: se cierra.
        if (phase != Phase.WAIT_TITLE && phase != Phase.WAIT_WORLD && phase != Phase.BOOK && phase != Phase.DONE && mc.level != null && mc.screen != null) {
            mc.setScreen(null);
        }
        switch (phase) {
            case WAIT_TITLE -> {
                if (mc.screen instanceof TitleScreen) createWorld(mc);
                else if (ticks > 200 && mc.level == null && mc.screen != null) mc.setScreen(new TitleScreen());
            }
            case WAIT_WORLD -> {
                if (mc.level != null && mc.player != null && mc.getSingleplayerServer() != null && ticks > 40) {
                    MinecraftServer server = mc.getSingleplayerServer();
                    // Un mundo de un jugador se pausa al abrirse un menú (p. ej. al perder el foco la ventana) y las obras
                    // se paran. Abierto a LAN nunca se pausa.
                    mc.options.pauseOnLostFocus = false;
                    mc.getSingleplayerServer().publishServer(GameType.CREATIVE, true, net.minecraft.util.HttpUtil.getAvailablePort());
                    server.execute(() -> setUp(server));
                    phase = Phase.BUILDING;
                    ticks = 0;
                }
            }
            case BUILDING -> {
                MinecraftServer server = mc.getSingleplayerServer();
                if (ticks % 20 == 0 && server != null) {
                    server.execute(() -> {
                        ServerLevel level = server.overworld();
                        boolean busy = builders.stream().anyMatch(p -> level.getBlockState(p).is(ModContent.FARM_BUILDER));
                        if (!busy || ticks > 12000) {
                            FarmBuilder.LOGGER.info("[Showcase] obras terminadas ({} ticks)", ticks);
                            phase = Phase.SETTLING;
                            ticks = 0;
                        }
                    });
                }
            }
            case SETTLING -> {
                if (ticks == 1) {
                    MinecraftServer server = mc.getSingleplayerServer();
                    server.execute(() -> startMinionDemo(server.overworld()));
                }
                if (ticks == SETTLE_TICKS) {
                    MinecraftServer server = mc.getSingleplayerServer();
                    server.execute(() -> {
                        server.tickRateManager().setFrozen(true); // nada se mueve: ni agua, ni pistones, ni mobs
                        dressUpAndCut(server.overworld());
                        writeData(mc, server);
                    });
                    mc.options.hideGui = true;
                    phase = Phase.SHOOTING;
                    ticks = 0;
                    shotIndex = 0;
                }
            }
            case SHOOTING -> shoot(mc);
            case BOOK -> {
                // Menú del libro de granjas, con la granja de hierro elegida.
                MinecraftServer server = mc.getSingleplayerServer();
                if (ticks == 1) {
                    ItemStack book = new ItemStack(ModContent.FARM_BOOK);
                    com.farmbuilder.item.FarmBookItem.select(book, "iron", "small");
                    mc.setScreen(new com.farmbuilder.client.FarmBookScreen(book));
                    // Prueba de red: el jugador tiene un libro en la mano en el servidor...
                    server.execute(() -> server.getPlayerList().getPlayers().get(0)
                            .setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModContent.FARM_BOOK)));
                }
                if (ticks == 20) {
                    // ...el cliente manda la elección por el mismo camino que el botón "Elegir"...
                    com.farmbuilder.Platform.sendToServer.accept(new com.farmbuilder.network.SelectFarmPayload("gold", "medium"));
                }
                if (ticks == 50) {
                    // ...y el servidor tiene que haberla guardado en el libro.
                    server.execute(() -> {
                        String got = com.farmbuilder.item.FarmBookItem.selectedTemplate(
                                server.getPlayerList().getPlayers().get(0).getItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND));
                        if ("gold_medium".equals(got)) FarmBuilder.LOGGER.info("[Showcase] red OK: el servidor guardó gold_medium en el libro");
                        else FarmBuilder.LOGGER.error("[Showcase] red FALLO: el libro tiene {}", got);
                    });
                }
                if (ticks == 60) Screenshot.grab(mc.gameDirectory, "libro_de_granjas.png", mc.getMainRenderTarget(), msg -> {});
                if (ticks == 70) {
                    mc.setScreen(null);
                    phase = Phase.DONE;
                    ticks = 0;
                }
            }
            case DONE -> {
                if (ticks == 40) mc.stop();
            }
        }
    }

    // ------------------------------------------------------------------ mundo

    private void createWorld(Minecraft mc) {
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        String name = "showcase-" + System.currentTimeMillis();
        LevelSettings settings = new LevelSettings(name, GameType.CREATIVE, false, Difficulty.EASY, true, rules, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(name, settings, new WorldOptions(0L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                mc.screen);
        phase = Phase.WAIT_WORLD;
        ticks = 0;
    }

    /** En el hilo del servidor: hora, constructores y cámaras. */
    private void setUp(MinecraftServer server) {
        ServerLevel level = server.overworld();
        level.setDayTime(5000);
        level.setWeatherParameters(24000, 0, false, false);
        groundY = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0);
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        player.setGameMode(GameType.SPECTATOR);

        // Las granjas lejos del jugador no se simulan: se fuerzan los chunks de todas (y de sus copias cortadas).
        for (int cx = -10; cx <= (FARMS.length * SPACING) / 16 + 2; cx++) {
            for (int cz = -(CUT_OFFSET + 64) / 16; cz <= 2; cz++) level.setChunkForced(cx, cz, true);
        }
        for (int i = 0; i < FARMS.length; i++) {
            String id = FarmTemplates.templateId(FARMS[i][0], FARMS[i][1]);
            BlockPos builder = new BlockPos(i * SPACING, groundY, 0);
            level.setBlockAndUpdate(builder, ModContent.FARM_BUILDER.defaultBlockState());
            if (level.getBlockEntity(builder) instanceof FarmBuilderBlockEntity be) be.configure(id, Direction.NORTH, true);
            builders.add(builder);
        }
        // Demostraciones de supervivencia (no cuentan para esperar a las obras):
        //  - vista previa: constructor con granja asignada y sin materiales (fantasma + letrero de lo que falta);
        //  - minion: empieza al acabar las obras (startMinionDemo) y se congela a medio construir.
        previewBuilder = new BlockPos(-60, groundY, 0);
        level.setBlockAndUpdate(previewBuilder, ModContent.FARM_BUILDER.defaultBlockState());
        if (level.getBlockEntity(previewBuilder) instanceof FarmBuilderBlockEntity be) be.configure("melon_small", Direction.NORTH, false);
        FarmBuilder.LOGGER.info("[Showcase] {} granjas en obras (suelo en y={})", FARMS.length, groundY);
    }

    // ------------------------------------------------------------------ decorado y cortes

    private void dressUpAndCut(ServerLevel level) {
        for (int i = 0; i < FARMS.length; i++) {
            String id = FarmTemplates.templateId(FARMS[i][0], FARMS[i][1]);
            FarmTemplate t = FarmTemplates.get(id);
            BlockPos builder = builders.get(i);
            BlockPos cutBuilder = builder.north(CUT_OFFSET);
            buildCut(level, t, cutBuilder);
            dressUp(level, t, FARMS[i][0], builder);
            dressUp(level, t, FARMS[i][0], cutBuilder);
            planShots(FARMS[i][0] + "_" + FARMS[i][1], t, builder, cutBuilder);
        }
        // Vista previa y minion.
        demoShot("vista_previa", FarmTemplates.get("melon_small"), previewBuilder, 0.55);
        demoShot("minion_construyendo", FarmTemplates.get(MINION_FARM), minionBuilder, 0.6);
        // Vista general de todas las granjas.
        double midX = (FARMS.length - 1) * SPACING / 2.0;
        shots.add(new Shot("00_todas", new Vec3(midX, groundY + 90, 95), new Vec3(midX, groundY + 5, -20)));
    }

    /** Constructor en supervivencia con el cofre de obra lleno: el minion empieza a construir. */
    private void startMinionDemo(ServerLevel level) {
        minionBuilder = new BlockPos(-150, groundY, 0);
        level.setBlockAndUpdate(minionBuilder, ModContent.FARM_BUILDER.defaultBlockState());
        if (level.getBlockEntity(minionBuilder) instanceof FarmBuilderBlockEntity be) be.configure(MINION_FARM, Direction.NORTH, false);
        BlockPos chestPos = minionBuilder.west();
        level.setBlockAndUpdate(chestPos, ModContent.BUILD_CHEST.defaultBlockState());
        if (level.getBlockEntity(chestPos) instanceof net.minecraft.world.Container chest) {
            int slot = 0;
            for (Map.Entry<Item, Integer> e : FarmPlan.billOfMaterials(FarmTemplates.get(MINION_FARM)).entrySet()) {
                int left = e.getValue(), max = new ItemStack(e.getKey()).getMaxStackSize();
                while (left > 0 && slot < chest.getContainerSize()) {
                    int n = Math.min(left, max);
                    chest.setItem(slot++, new ItemStack(e.getKey(), n));
                    left -= n;
                }
            }
        }
    }

    /** Copia con la mitad este quitada (x local > mitad): se ve el interior desde el este. */
    private static void buildCut(ServerLevel level, FarmTemplate t, BlockPos builder) {
        int mid = (t.min().getX() + t.max().getX()) / 2;
        for (FarmPlan.Step step : FarmPlan.create(t, builder, Direction.NORTH)) {
            int localX = step.pos().getX() - builder.getX();
            if (localX > mid) continue;
            if (step.kind() == FarmPlan.Kind.PLACE) level.setBlock(step.pos(), step.target(), Block.UPDATE_ALL);
            else if (step.kind() == FarmPlan.Kind.ENTITY) FarmPlan.execute(level, builder, step, true);
        }
    }

    /** Cultivos a medio crecer o maduros, frutos, caña, bambú y kelp crecidos: como se verían jugando. */
    private static void dressUp(ServerLevel level, FarmTemplate t, String type, BlockPos builder) {
        var random = level.random;
        for (BlockPos local : BlockPos.betweenClosed(t.min(), t.max())) {
            BlockPos p = FarmPlan.toWorld(builder, Direction.NORTH, local);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof CropBlock crop) {
                level.setBlock(p, crop.getStateForAge(random.nextInt(crop.getMaxAge() + 1)), Block.UPDATE_CLIENTS);
            } else if (s.getBlock() instanceof StemBlock && (type.equals("melon") || type.equals("pumpkin"))) {
                BlockPos fruitPos = p.north(); // el fruto crece hacia z+1 local = norte
                if (random.nextBoolean() && level.getBlockState(fruitPos).isAir()) {
                    Block fruit = type.equals("melon") ? Blocks.MELON : Blocks.PUMPKIN;
                    Block attached = type.equals("melon") ? Blocks.ATTACHED_MELON_STEM : Blocks.ATTACHED_PUMPKIN_STEM;
                    level.setBlock(fruitPos, fruit.defaultBlockState(), Block.UPDATE_CLIENTS);
                    level.setBlock(p, attached.defaultBlockState().setValue(AttachedStemBlock.FACING, Direction.NORTH), Block.UPDATE_CLIENTS);
                } else {
                    level.setBlock(p, s.setValue(StemBlock.AGE, 7), Block.UPDATE_CLIENTS);
                }
            } else if (s.is(Blocks.SUGAR_CANE) && level.getBlockState(p.below()).is(Blocks.MUD) && random.nextInt(3) > 0) {
                level.setBlock(p.above(), Blocks.SUGAR_CANE.defaultBlockState(), Block.UPDATE_CLIENTS);
            } else if (s.is(Blocks.BAMBOO) && level.getBlockState(p.below()).is(Blocks.MUD)) {
                int h = 2 + random.nextInt(8);
                for (int k = 1; k <= h && level.getBlockState(p.above(k)).isAir(); k++) {
                    level.setBlock(p.above(k), Blocks.BAMBOO.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            } else if (s.is(Blocks.KELP) && level.getBlockState(p.below()).isSolid() && random.nextBoolean()) {
                level.setBlock(p, Blocks.KELP_PLANT.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(p.above(), Blocks.KELP.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    // ------------------------------------------------------------------ cámaras

    private void planShots(String name, FarmTemplate t, BlockPos builder, BlockPos cutBuilder) {
        BlockPos[] box = FarmPlan.worldBounds(t, builder, Direction.NORTH);
        Vec3 min = Vec3.atLowerCornerOf(box[0]), max = Vec3.atLowerCornerOf(box[1]).add(1, 1, 1);
        Vec3 center = min.add(max).scale(0.5);
        double size = Math.max(max.x - min.x, Math.max(max.y - min.y, max.z - min.z));
        // Exterior: desde el sureste y un poco elevada (el sur es el lado del constructor).
        Vec3 dir = new Vec3(0.75, 0.6, 1.0).normalize();
        shots.add(new Shot(name + "_exterior", center.add(dir.scale(size * 0.85 + 4)), center));
        // Corte: desde el este, mirando la cara cortada.
        BlockPos[] cbox = FarmPlan.worldBounds(t, cutBuilder, Direction.NORTH);
        Vec3 cmin = Vec3.atLowerCornerOf(cbox[0]), cmax = Vec3.atLowerCornerOf(cbox[1]).add(1, 1, 1);
        Vec3 ccenter = cmin.add(cmax).scale(0.5);
        double csize = Math.max(cmax.y - cmin.y, cmax.z - cmin.z);
        Vec3 cdir = new Vec3(1.0, 0.3, 0.2).normalize();
        shots.add(new Shot(name + "_corte", ccenter.add(cdir.scale(csize * 0.85 + 4)), ccenter));
    }

    /** Plano de una demostración: desde el sureste, encuadrando el constructor y la granja. */
    private void demoShot(String name, FarmTemplate t, BlockPos builder, double zoom) {
        BlockPos[] box = FarmPlan.worldBounds(t, builder, Direction.NORTH);
        Vec3 min = Vec3.atLowerCornerOf(box[0]), max = Vec3.atLowerCornerOf(box[1]).add(1, 1, 1);
        Vec3 center = min.add(max).scale(0.5).add(0, -(max.y - min.y) * 0.15, 3);
        double size = Math.max(max.x - min.x, Math.max(max.y - min.y, max.z - min.z));
        Vec3 dir = new Vec3(0.6, 0.45, 1.0).normalize();
        shots.add(new Shot(name, center.add(dir.scale(size * zoom + 5)), center));
    }

    private void shoot(Minecraft mc) {
        if (shotIndex >= shots.size()) {
            FarmBuilder.LOGGER.info("[Showcase] {} capturas hechas", shots.size());
            phase = Phase.BOOK;
            ticks = 0;
            return;
        }
        Shot shot = shots.get(shotIndex);
        if (ticks == 1) {
            MinecraftServer server = mc.getSingleplayerServer();
            server.execute(() -> {
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                Vec3 d = shot.target().subtract(shot.eye());
                float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
                float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
                player.teleportTo(server.overworld(), shot.eye().x, shot.eye().y - player.getEyeHeight(), shot.eye().z, yaw, pitch);
            });
        }
        int wait = shotIndex == 0 ? 200 : 100; // que carguen los chunks y se dibujen
        if (ticks == wait) {
            Screenshot.grab(mc.gameDirectory, shot.file() + ".png", mc.getMainRenderTarget(), msg -> {});
        }
        if (ticks > wait + 5) {
            shotIndex++;
            ticks = 0;
        }
    }

    // ------------------------------------------------------------------ datos para la documentación

    private void writeData(Minecraft mc, MinecraftServer server) {
        JsonArray farms = new JsonArray();
        for (FarmTemplates.FarmType type : FarmTemplates.types()) {
            for (String size : type.sizes()) {
                String id = FarmTemplates.templateId(type.id(), size);
                FarmTemplate t = FarmTemplates.get(id);
                JsonObject o = new JsonObject();
                o.addProperty("id", id);
                o.addProperty("type", type.id());
                o.addProperty("size", size);
                o.addProperty("dimension", type.dimension());
                o.addProperty("name", FarmTemplates.displayName(id).getString());
                o.addProperty("farm", Component.translatable("farmbuilder.farm." + type.id()).getString());
                o.addProperty("sizeName", Component.translatable("farmbuilder.size." + size).getString());
                o.addProperty("rate", Component.translatable("farmbuilder.rate." + id).getString());
                o.addProperty("where", Component.translatable("farmbuilder.where." + type.id()).getString());
                o.addProperty("dims", t.sizeX() + " × " + t.sizeY() + " × " + t.sizeZ());
                o.addProperty("blueprint", new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .get(FarmBuilder.id("blueprint_" + type.id()))).getHoverName().getString());
                JsonArray materials = new JsonArray();
                for (Map.Entry<Item, Integer> e : FarmPlan.billOfMaterials(t).entrySet()) {
                    JsonObject m = new JsonObject();
                    m.addProperty("item", new ItemStack(e.getKey()).getHoverName().getString());
                    m.addProperty("count", e.getValue());
                    materials.add(m);
                }
                o.add("materials", materials);
                JsonArray mobs = new JsonArray();
                for (Map.Entry<FarmTemplate.EntityKind, Integer> e : FarmPlan.mobsNeeded(t).entrySet()) {
                    JsonObject m = new JsonObject();
                    m.addProperty("mob", FarmEntities.describe(e.getKey()).getString());
                    m.addProperty("count", e.getValue());
                    mobs.add(m);
                }
                o.add("mobs", mobs);
                farms.add(o);
            }
        }
        Path out = mc.gameDirectory.toPath().resolve("farms.json");
        try {
            Files.writeString(out, new GsonBuilder().setPrettyPrinting().create().toJson(farms), StandardCharsets.UTF_8);
            FarmBuilder.LOGGER.info("[Showcase] datos escritos en {}", out);
        } catch (IOException e) {
            FarmBuilder.LOGGER.error("[Showcase] no se pudo escribir farms.json", e);
        }
    }
}
