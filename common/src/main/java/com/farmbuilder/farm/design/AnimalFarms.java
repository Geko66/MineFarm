package com.farmbuilder.farm.design;

import com.farmbuilder.farm.FarmTemplate;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.farmbuilder.farm.design.Parts.*;

/** Granjas de animales. */
public final class AnimalFarms {
    private AnimalFarms() {}

    /*
     * Asador automático de pollo. Corte en planta:
     *  corral de gallinas (2 filas) sobre tolvas: los huevos caen en las tolvas → dispensador.
     *  Un reloj de dos observadores enfrentados dispara el dispensador sin parar: lanza los huevos al criadero.
     *  Criadero: losas inferiores (y1) con lava encima (y2). Los pollitos (0,35 de alto) caben en el medio bloque libre;
     *  al crecer (0,7) tocan la lava, mueren asados y el pollo asado y las plumas caen a las tolvas de debajo de las losas.
     */
    public static FarmTemplate chicken(String id, int hens) {
        BlockState wall = wall(), glass = glass();
        int w = hens / 2;        // el corral tiene 2 filas
        int n0 = w + 1, n1 = w + 3; // criadero
        FarmTemplate.Builder b = FarmTemplate.builder(id);

        b.fill(-1, 0, 0, w + 4, 0, 4, wall);
        b.fill(n0, 0, 1, n1, 0, 1, hopper(Direction.EAST));
        b.set(w + 4, 0, 1, chest(Direction.EAST));

        b.fill(-1, 1, 0, w + 4, 1, 4, wall);
        b.fill(0, 1, 2, w - 1, 1, 2, hopper(Direction.SOUTH));
        b.fill(0, 1, 1, w - 1, 1, 1, hopper(Direction.EAST));
        b.set(w, 1, 1, dispenser(Direction.EAST));
        b.set(w, 1, 2, observer(Direction.NORTH)); // su salida (atrás) da al dispensador
        b.set(w, 1, 3, observer(Direction.SOUTH)); // se miran el uno al otro: reloj
        b.fill(n0, 1, 1, n1, 1, 1, of(Blocks.STONE_BRICK_SLAB));
        b.set(w + 4, 1, 1, glass);

        // corral (y2-y3) con cristal y techo en y4
        b.ring(-1, 0, w, 3, 2, 3, glass);
        b.air(0, 2, 1, w - 1, 3, 2);
        b.fill(-1, 4, 0, w, 4, 3, glass);
        // criadero: lava en y2 contenida y tapada
        b.fill(w, 2, 0, w + 4, 3, 2, wall);
        b.fill(n0, 2, 1, n1, 2, 1, lava());
        for (int x = 0; x < w; x++) {
            b.entity(x, 2, 1, FarmTemplate.EntityKind.CHICKEN);
            b.entity(x, 2, 2, FarmTemplate.EntityKind.CHICKEN);
        }
        return b.build();
    }
}
