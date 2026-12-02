package com.farmbuilder.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Convierte una plantilla en una lista ordenada de pasos para una posición y orientación concretas:
 * 1) despejar la caja de arriba abajo, 2) colocar bloques macizos de abajo arriba,
 * 3) colocar bloques frágiles (agua, plantas, redstone, raíles) de abajo arriba, 4) entidades.
 */
public final class FarmPlan {
    public enum Kind { CLEAR, PLACE, ENTITY }

    public record Step(Kind kind, BlockPos pos, BlockState target, FarmTemplate.EntityKind entity) {}

    public enum Outcome { SKIPPED, DONE, WAITING }

    public record Result(Outcome outcome, Component message) {
        static final Result SKIPPED = new Result(Outcome.SKIPPED, null);
        static final Result DONE = new Result(Outcome.DONE, null);
        static Result waiting(Component message) { return new Result(Outcome.WAITING, message); }
    }

    /** Dureza máxima que el constructor puede romper (la piedra es 1.5, el hierro 5, la obsidiana 50). */
    private static final float MAX_CLEAR_HARDNESS = 5.0f;

    private FarmPlan() {}

    // ---------------------------------------------------------------- geometría

    public static BlockPos toWorld(BlockPos builderPos, Direction facing, BlockPos local) {
        Direction right = facing.getClockWise();
        return builderPos.relative(facing, local.getZ() + 1).relative(right, local.getX()).above(local.getY());
    }

    public static Rotation rotationFor(Direction facing) {
        return switch (facing) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** Esquinas mínima y máxima (en el mundo) de la caja que ocupa la granja. */
    public static BlockPos[] worldBounds(FarmTemplate t, BlockPos builderPos, Direction facing) {
        BlockPos a = toWorld(builderPos, facing, t.min());
        BlockPos b = toWorld(builderPos, facing, t.max());
        return new BlockPos[] {
                new BlockPos(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ())),
                new BlockPos(Math.max(a.getX(), b.getX()), Math.max(a.getY(), b.getY()), Math.max(a.getZ(), b.getZ()))
        };
    }

    // ---------------------------------------------------------------- plan

    public static List<Step> create(FarmTemplate t, BlockPos builderPos, Direction facing) {
        Rotation rot = rotationFor(facing);
        List<Step> clear = new ArrayList<>();
        List<Step> solid = new ArrayList<>();
        List<Step> fragile = new ArrayList<>();

        for (int y = t.max().getY(); y >= t.min().getY(); y--) {
            for (int z = t.min().getZ(); z <= t.max().getZ(); z++) {
                for (int x = t.min().getX(); x <= t.max().getX(); x++) {
                    BlockPos local = new BlockPos(x, y, z);
                    BlockPos world = toWorld(builderPos, facing, local);
                    BlockState target = t.blocks().get(local);
                    if (target != null) target = target.rotate(rot);
                    clear.add(new Step(Kind.CLEAR, world, target, null));
                    if (target != null) {
                        (isFragile(target) ? fragile : solid).add(new Step(Kind.PLACE, world, target, null));
                    }
                }
            }
        }
        // De abajo arriba; a igual altura, el agua antes que lo que depende de ella.
        Comparator<Step> bottomUp = Comparator.comparingInt((Step s) -> s.pos().getY())
                .thenComparingInt(s -> s.target().getBlock() instanceof LiquidBlock ? 0 : 1);
        solid.sort(bottomUp);
        fragile.sort(bottomUp);

        List<Step> steps = new ArrayList<>(clear);
        steps.addAll(solid);
        steps.addAll(fragile);
        for (FarmTemplate.EntityPlacement e : t.entities()) {
            steps.add(new Step(Kind.ENTITY, toWorld(builderPos, facing, e.local()), null, e.kind()));
        }
        return steps;
    }

    /**
     * Bloques que necesitan algo debajo o al lado (agua, plantas, redstone, raíles, carteles...): se colocan después de
     * todos los macizos. Los carteles cuentan como "sólidos" en 1.21 (forceSolidOn), así que también se mira si tienen
     * colisión: si no, el constructor intentaba colocar un cartel antes que la pared que lo sostiene y se quedaba esperando.
     */
    private static boolean isFragile(BlockState s) {
        return s.getBlock() instanceof LiquidBlock || !s.isSolid() || s.is(Blocks.FARMLAND)
                || s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    /** Primera posición de la caja que el constructor no podría despejar, o null si se puede construir. */
    public static BlockPos findObstruction(Level level, FarmTemplate t, BlockPos builderPos, Direction facing) {
        for (BlockPos local : BlockPos.betweenClosed(t.min(), t.max())) {
            BlockPos world = toWorld(builderPos, facing, local);
            if (!level.isInWorldBounds(world)) return world.immutable();
            if (!canClear(level, world, level.getBlockState(world))) return world.immutable();
        }
        return null;
    }

    public static boolean canClear(Level level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.canBeReplaced()) return true;
        if (state.hasBlockEntity()) return false; // nunca destruimos cofres, hornos, etc. del jugador
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0 && hardness <= MAX_CLEAR_HARDNESS;
    }

    // ---------------------------------------------------------------- ejecución

    /**
     * Comprueba un paso SIN hacer nada: SKIPPED si no hay trabajo (ya está hecho), WAITING con el motivo si aún no se
     * puede, DONE si está listo. Lo usa el minion: solo vuela cuando el paso está listo, y lo ejecuta al llegar.
     */
    public static Result check(ServerLevel level, BlockPos builderPos, Step step, boolean free) {
        return check(level, builderPos, step, free, Map.of());
    }

    /**
     * Igual, descontando lo que llevan en la mano otros minions que aún no han llegado ({@code reserved}): si el cofre
     * tiene 2 bloques y dos minions ya van con uno cada uno, un tercero no sale.
     */
    public static Result check(ServerLevel level, BlockPos builderPos, Step step, boolean free, Map<Item, Integer> reserved) {
        BlockState current = level.getBlockState(step.pos());
        switch (step.kind()) {
            case CLEAR -> {
                if (current.isAir() || current == step.target()) return Result.SKIPPED;
                if (!canClear(level, step.pos(), current)) {
                    return Result.waiting(Component.translatable("farmbuilder.status.blocked", current.getBlock().getName(),
                            step.pos().getX(), step.pos().getY(), step.pos().getZ()));
                }
                return Result.DONE;
            }
            case PLACE -> {
                if (current == step.target()) return Result.SKIPPED;
                if (current.is(step.target().getBlock()) && current.getBlock() instanceof CrossCollisionBlock) return Result.SKIPPED;
                if (!current.isAir() && !current.canBeReplaced() && !canClear(level, step.pos(), current)) {
                    return Result.waiting(Component.translatable("farmbuilder.status.blocked", current.getBlock().getName(),
                            step.pos().getX(), step.pos().getY(), step.pos().getZ()));
                }
                if (!step.target().canSurvive(level, step.pos())) {
                    return Result.waiting(Component.translatable("farmbuilder.status.support", step.target().getBlock().getName(),
                            step.pos().getX(), step.pos().getY(), step.pos().getZ()));
                }
                if (!free) {
                    if (step.target().is(Blocks.WATER)) {
                        if (!has(level, builderPos, Items.WATER_BUCKET)) {
                            return Result.waiting(Component.translatable("farmbuilder.status.missing", new ItemStack(Items.WATER_BUCKET).getHoverName()));
                        }
                    } else {
                        ItemStack need = requiredItem(step.target());
                        if (!need.isEmpty() && count(level, builderPos, need.getItem()) - reserved.getOrDefault(need.getItem(), 0) < 1) {
                            return Result.waiting(Component.translatable("farmbuilder.status.missing", need.getHoverName()));
                        }
                    }
                }
                return Result.DONE;
            }
            default -> {
                return Result.DONE;
            }
        }
    }

    public static Result execute(ServerLevel level, BlockPos builderPos, Step step, boolean free) {
        return switch (step.kind()) {
            case CLEAR -> clear(level, step);
            case PLACE -> place(level, builderPos, step, free);
            case ENTITY -> spawn(level, builderPos, step, free);
        };
    }

    private static Result clear(ServerLevel level, Step step) {
        BlockState current = level.getBlockState(step.pos());
        if (current.isAir() || current == step.target()) return Result.SKIPPED;
        if (!canClear(level, step.pos(), current)) {
            return Result.waiting(Component.translatable("farmbuilder.status.blocked", current.getBlock().getName(),
                    step.pos().getX(), step.pos().getY(), step.pos().getZ()));
        }
        if (current.getBlock() instanceof LiquidBlock) {
            level.setBlock(step.pos(), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        } else {
            level.destroyBlock(step.pos(), true);
        }
        return Result.DONE;
    }

    private static Result place(ServerLevel level, BlockPos builderPos, Step step, boolean free) {
        BlockState current = level.getBlockState(step.pos());
        if (current == step.target()) return Result.SKIPPED;
        if (current.is(step.target().getBlock()) && current.getBlock() instanceof CrossCollisionBlock) return Result.SKIPPED;
        if (!current.isAir() && !current.canBeReplaced()) {
            // Algo ha aparecido en el hueco desde que se despejó (arena caída, un bloque del jugador...).
            // Se despeja y se coloca en la misma acción.
            Result cleared = clear(level, new Step(Kind.CLEAR, step.pos(), null, null));
            if (cleared.outcome() == Outcome.WAITING) return cleared;
        }
        if (!step.target().canSurvive(level, step.pos())) {
            // P. ej. la caña antes de que el agua haya fluido hasta su columna: se rompería al colocarla.
            return Result.waiting(Component.translatable("farmbuilder.status.support", step.target().getBlock().getName(),
                    step.pos().getX(), step.pos().getY(), step.pos().getZ()));
        }
        if (!free) {
            if (step.target().is(Blocks.WATER)) {
                // El agua es renovable (fuente infinita): basta con tener un cubo de agua, no se gasta.
                if (!has(level, builderPos, Items.WATER_BUCKET)) {
                    return Result.waiting(Component.translatable("farmbuilder.status.missing", new ItemStack(Items.WATER_BUCKET).getHoverName()));
                }
            } else {
                ItemStack need = requiredItem(step.target());
                if (!need.isEmpty() && !consume(level, builderPos, need.getItem())) {
                    return Result.waiting(Component.translatable("farmbuilder.status.missing", need.getHoverName()));
                }
            }
        }
        BlockState state = step.target();
        if (state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof WallBlock) {
            // Vallas, paneles y barrotes: se conectan con lo que ya hay al lado. Si no, quedaría un poste suelto
            // por el que se podría colar un mob.
            state = Block.updateFromNeighbourShapes(state, level, step.pos());
        }
        level.setBlock(step.pos(), state, Block.UPDATE_ALL);
        return Result.DONE;
    }

    private static Result spawn(ServerLevel level, BlockPos builderPos, Step step, boolean free) {
        return FarmEntities.place(level, builderPos, step.pos(), step.entity(), free);
    }

    // ---------------------------------------------------------------- materiales

    /** Objeto que se gasta al colocar un bloque (vacío si es gratis). El agua no se gasta: ver {@link #place}. */
    public static ItemStack requiredItem(BlockState state) {
        if (state.is(Blocks.WATER)) return ItemStack.EMPTY;
        if (state.is(Blocks.LAVA)) return new ItemStack(Items.LAVA_BUCKET);
        if (state.is(Blocks.FARMLAND)) return new ItemStack(Items.DIRT);
        // Una cama son dos bloques y un solo objeto: solo cuesta la mitad de los pies.
        if (state.getBlock() instanceof BedBlock && state.getValue(BedBlock.PART) == BedPart.HEAD) return ItemStack.EMPTY;
        Item item = state.getBlock().asItem();
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** Lista de materiales de una plantilla, en orden de aparición. */
    public static Map<Item, Integer> billOfMaterials(FarmTemplate t) {
        Map<Item, Integer> bill = new LinkedHashMap<>();
        boolean water = false;
        for (BlockState s : t.blocks().values()) {
            if (s.is(Blocks.WATER)) water = true;
            ItemStack need = requiredItem(s);
            if (!need.isEmpty()) bill.merge(need.getItem(), 1, Integer::sum);
        }
        if (water) bill.put(Items.WATER_BUCKET, 1); // no se gasta
        for (FarmTemplate.EntityPlacement e : t.entities()) {
            for (ItemStack cost : FarmEntities.cost(e.kind())) bill.merge(cost.getItem(), cost.getCount(), Integer::sum);
        }
        return bill;
    }

    /** Mobs que hay que traer (o que se generan en creativo), por tipo. */
    public static Map<FarmTemplate.EntityKind, Integer> mobsNeeded(FarmTemplate t) {
        Map<FarmTemplate.EntityKind, Integer> mobs = new LinkedHashMap<>();
        for (FarmTemplate.EntityPlacement e : t.entities()) mobs.merge(e.kind(), 1, Integer::sum);
        return mobs;
    }

    /** Unidades de {@code item} en los contenedores pegados al constructor. */
    static int count(Level level, BlockPos builderPos, Item item) {
        int n = 0;
        for (Direction d : Direction.values()) {
            Container c = HopperBlockEntity.getContainerAt(level, builderPos.relative(d));
            if (c != null) n += c.countItem(item);
        }
        return n;
    }

    static boolean has(Level level, BlockPos builderPos, Item item) {
        for (Direction d : Direction.values()) {
            Container c = HopperBlockEntity.getContainerAt(level, builderPos.relative(d));
            if (c != null && c.hasAnyOf(java.util.Set.of(item))) return true;
        }
        return false;
    }

    /** Saca una unidad de {@code item} de cualquier contenedor pegado al constructor. Un cubo lleno deja un cubo vacío. */
    static boolean consume(Level level, BlockPos builderPos, Item item) {
        for (Direction d : Direction.values()) {
            Container c = HopperBlockEntity.getContainerAt(level, builderPos.relative(d));
            if (c == null) continue;
            for (int i = 0; i < c.getContainerSize(); i++) {
                ItemStack stack = c.getItem(i);
                if (!stack.is(item)) continue;
                if (item == Items.WATER_BUCKET || item == Items.LAVA_BUCKET) {
                    c.setItem(i, new ItemStack(Items.BUCKET));
                } else {
                    c.removeItem(i, 1);
                }
                c.setChanged();
                return true;
            }
        }
        return false;
    }
}
