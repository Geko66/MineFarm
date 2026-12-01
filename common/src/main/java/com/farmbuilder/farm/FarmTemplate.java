package com.farmbuilder.farm;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Plantilla de granja en coordenadas locales, escrita mirando al NORTE:
 * x = derecha (este), y = arriba, z = hacia delante (norte). El constructor queda en (0, 0, -1).
 * Las posiciones de la caja que no tienen bloque asignado deben quedar vacías (se despejan).
 */
public final class FarmTemplate {
    public record EntityPlacement(BlockPos local, EntityKind kind) {}

    public enum EntityKind { VILLAGER, ZOMBIE, CHICKEN, ENDERMITE_CART, FARMER, FARMER_CARROTS, FARMER_POTATOES, FARMER_WHEAT }

    private final String id;
    private final Map<BlockPos, BlockState> blocks;
    private final List<EntityPlacement> entities;
    private final BlockPos min;
    private final BlockPos max;

    private FarmTemplate(String id, Map<BlockPos, BlockState> blocks, List<EntityPlacement> entities, BlockPos min, BlockPos max) {
        this.id = id;
        this.blocks = Collections.unmodifiableMap(blocks);
        this.entities = List.copyOf(entities);
        this.min = min;
        this.max = max;
    }

    public String id() { return id; }
    public Map<BlockPos, BlockState> blocks() { return blocks; }
    public List<EntityPlacement> entities() { return entities; }
    public BlockPos min() { return min; }
    public BlockPos max() { return max; }

    public int sizeX() { return max.getX() - min.getX() + 1; }
    public int sizeY() { return max.getY() - min.getY() + 1; }
    public int sizeZ() { return max.getZ() - min.getZ() + 1; }

    public static Builder builder(String id) { return new Builder(id); }

    public static final class Builder {
        private final String id;
        private final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        private final List<EntityPlacement> entities = new ArrayList<>();
        private int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        private int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        private Builder(String id) { this.id = id; }

        private void include(int x, int y, int z) {
            minX = Math.min(minX, x); minY = Math.min(minY, y); minZ = Math.min(minZ, z);
            maxX = Math.max(maxX, x); maxY = Math.max(maxY, y); maxZ = Math.max(maxZ, z);
        }

        public Builder set(int x, int y, int z, BlockState state) {
            include(x, y, z);
            blocks.put(new BlockPos(x, y, z), state);
            return this;
        }

        public Builder fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                    for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
                        set(x, y, z, state);
            return this;
        }

        /** Perímetro (anillo) de un rectángulo, de y1 a y2. */
        public Builder ring(int x1, int z1, int x2, int z2, int y1, int y2, BlockState state) {
            for (int y = y1; y <= y2; y++) {
                for (int x = x1; x <= x2; x++) { set(x, y, z1, state); set(x, y, z2, state); }
                for (int z = z1; z <= z2; z++) { set(x1, y, z, state); set(x2, y, z, state); }
            }
            return this;
        }

        /** Marca un volumen que debe quedar vacío (espacio de crecimiento, paso de objetos...). */
        public Builder air(int x1, int y1, int z1, int x2, int y2, int z2) {
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++)
                    for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
                        include(x, y, z);
                        blocks.remove(new BlockPos(x, y, z));
                    }
            return this;
        }

        public Builder entity(int x, int y, int z, EntityKind kind) {
            include(x, y, z);
            entities.add(new EntityPlacement(new BlockPos(x, y, z), kind));
            return this;
        }

        public FarmTemplate build() {
            return new FarmTemplate(id, blocks, entities, new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ));
        }
    }
}
