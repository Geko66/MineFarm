package com.farmbuilder.farm.design;

import com.farmbuilder.farm.FarmTemplate;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.farmbuilder.farm.design.Parts.*;

/** Granjas de cultivos con observador + pistón. Todas escalan por número de columnas. */
public final class CropFarms {
    private CropFarms() {}

    // ---------------------------------------------------------------- caña de azúcar

    /*
     * n columnas de caña. Corte transversal (z):
     *  z0 muro frontal
     *  z1 canal de agua (todo fuentes) en y2 sobre tolvas: recoge lo que cae al agua
     *  z2 barro (y2) + caña (y3..y5); debajo del barro, cadena de tolvas (y1) hasta el cofre. El barro mide 14/16:
     *     las tolvas recogen A TRAVÉS de él lo que cae encima (solo con agua llegaba el 57 %)
     *  z3 pistón en y4 que rompe el 2.o bloque; observador en y5 que mira el 3.o
     *  z4 redstone en y5 sobre un bloque macizo: el observador la alimenta y ella activa el pistón por el bloque de debajo
     * El observador vigila otra altura distinta a la de la cabeza del pistón: no se forma un reloj.
     */
    public static FarmTemplate sugarCane(String id, int n) {
        BlockState wall = wall(), glass = glass();
        int e = n; // primera columna después de la caña
        FarmTemplate.Builder b = FarmTemplate.builder(id);

        b.fill(-1, 0, 0, e + 1, 0, 4, wall);

        b.fill(-1, 1, 0, e + 1, 1, 4, wall);
        b.fill(0, 1, 1, n - 1, 1, 1, hopper(Direction.NORTH)); // bajo el canal → cadena
        b.fill(0, 1, 2, e, 1, 2, hopper(Direction.EAST));      // bajo el barro → cofre
        b.set(e + 1, 1, 2, chest(Direction.EAST));

        b.fill(-1, 2, 0, e + 1, 2, 0, wall);
        b.set(-1, 2, 1, wall);
        b.fill(0, 2, 1, n - 1, 2, 1, water());
        b.fill(e, 2, 1, e + 1, 2, 1, wall);
        b.set(-1, 2, 2, wall);
        b.fill(0, 2, 2, n - 1, 2, 2, of(Blocks.MUD));
        b.set(e, 2, 2, wall);
        b.set(e + 1, 2, 2, glass); // cristal: deja abrir el cofre de debajo
        b.fill(-1, 2, 3, e + 1, 2, 4, wall);

        b.fill(-1, 3, 0, e + 1, 3, 0, wall);
        b.set(-1, 3, 1, glass);
        b.air(0, 3, 1, n - 1, 3, 1);
        b.fill(e, 3, 1, e + 1, 3, 1, glass);
        b.set(-1, 3, 2, glass);
        b.fill(0, 3, 2, n - 1, 3, 2, of(Blocks.SUGAR_CANE));
        b.fill(e, 3, 2, e + 1, 3, 2, glass);
        b.fill(-1, 3, 3, e + 1, 3, 4, wall);

        b.fill(-1, 4, 0, e + 1, 4, 0, glass);
        b.fill(-1, 4, 1, -1, 4, 2, glass);
        b.air(0, 4, 1, n - 1, 4, 2);
        b.fill(e, 4, 1, e + 1, 4, 2, glass);
        b.set(-1, 4, 3, wall);
        b.fill(0, 4, 3, n - 1, 4, 3, piston(Direction.SOUTH));
        b.fill(e, 4, 3, e + 1, 4, 3, wall);
        b.fill(-1, 4, 4, e + 1, 4, 4, wall);

        // Borde de cristal un bloque más alto: sin él, alguna caña salía despedida y se quedaba encima del de y4.
        b.fill(-1, 5, 0, e + 1, 5, 0, glass);
        b.fill(-1, 5, 1, -1, 5, 2, glass);
        b.fill(e, 5, 1, e + 1, 5, 2, glass);
        b.air(0, 5, 2, n - 1, 5, 2);
        b.fill(0, 5, 3, n - 1, 5, 3, observer(Direction.SOUTH));
        b.fill(0, 5, 4, n - 1, 5, 4, wireEastWest());
        return b.build();
    }

    // ---------------------------------------------------------------- sandía / calabaza

    /*
     * n tallos. Corte transversal (z):
     *  z1 agua (hidrata) + linterna marina encima (luz para el tallo)
     *  z2 tierra de cultivo + tallo + observador encima mirando el TALLO (pasa a "unido" al salir el fruto)
     *  z3 barro donde crece el fruto, pistón encima mirando abajo
     *  y1 tolvas bajo el barro y bajo la tierra de cultivo (15/16) → cofre
     * Señal: observador → bloque macizo encima → redstone sobre el pistón. La cabeza del pistón no toca el tallo: sin reloj.
     */
    public static FarmTemplate stemFarm(String id, Block stem, int n) {
        BlockState wall = wall(), glass = glass();
        int e = n;
        FarmTemplate.Builder b = FarmTemplate.builder(id);

        b.fill(-1, 0, 0, e, 0, 4, wall);

        b.fill(-1, 1, 0, e, 1, 4, wall);
        b.fill(0, 1, 3, n - 1, 1, 3, hopper(Direction.EAST));
        b.fill(0, 1, 2, n - 1, 1, 2, hopper(Direction.NORTH));
        b.set(e, 1, 3, chest(Direction.EAST));

        b.fill(-1, 2, 0, e, 2, 4, wall);
        b.fill(0, 2, 1, n - 1, 2, 1, water());
        b.fill(0, 2, 2, n - 1, 2, 2, of(Blocks.FARMLAND));
        b.fill(0, 2, 3, n - 1, 2, 3, of(Blocks.MUD));
        b.set(e, 2, 3, glass);

        b.fill(-1, 3, 0, e, 3, 0, wall);
        b.fill(-1, 3, 1, e, 3, 1, wall);
        b.fill(0, 3, 1, n - 1, 3, 1, of(Blocks.SEA_LANTERN));
        b.set(-1, 3, 2, wall);
        b.fill(0, 3, 2, n - 1, 3, 2, stem.defaultBlockState());
        b.set(e, 3, 2, wall);
        b.set(-1, 3, 3, glass);
        b.air(0, 3, 3, n - 1, 3, 3);
        b.set(e, 3, 3, glass);
        b.fill(-1, 3, 4, e, 3, 4, glass);

        b.fill(0, 4, 2, n - 1, 4, 2, observer(Direction.DOWN));
        b.fill(0, 4, 3, n - 1, 4, 3, piston(Direction.DOWN));

        b.fill(0, 5, 2, n - 1, 5, 2, wall);
        b.fill(0, 5, 3, n - 1, 5, 3, wireEastWest());
        return b.build();
    }

    // ---------------------------------------------------------------- kelp

    /*
     * n plantas de kelp en las columnas pares (las impares son agua). Corte (z):
     *  z0 muro · z1 fila de agua (y3) sobre tolvas (y2), tapada por arriba · z2 kelp (base y2, crece a y3, techo en y4) ·
     *  z3 observador (y2) que mira la BASE y pistón (y3) que corta · z4 bloque (y2) + redstone en cruz (y3).
     * La base pasa de "cabeza" a "tallo" cuando el kelp crece: el observador lo nota y el pistón corta lo de encima.
     * Al cortar, la base vuelve a ser cabeza con una edad al azar de 0 a 24: nunca se atasca en la edad máxima.
     * El pistón empuja lo cortado a la fila de agua de z1; el techo lo retiene ahí y las tolvas de debajo lo recogen.
     * (Una corriente por encima no sirve: el agua que fluye sobre agua no se extiende a los lados.)
     * El hueco que deja la cabeza del pistón se rellena solo: tiene al lado dos fuentes (z1 y la columna de agua).
     */
    public static FarmTemplate kelp(String id, int n) {
        BlockState wall = wall(), glass = glass();
        int w = 2 * n - 1; // columnas 0..w-1
        FarmTemplate.Builder b = FarmTemplate.builder(id);

        b.fill(-1, 0, 0, w, 4, 5, wall); // bloque macizo; luego se vacía lo necesario
        for (int x = 0; x < w; x++) {
            b.set(x, 2, 1, hopper(Direction.EAST));
            b.set(x, 3, 1, water());
            if (x % 2 == 0) {
                b.set(x, 2, 2, of(Blocks.KELP));
                b.set(x, 3, 2, water());
                b.set(x, 2, 3, observer(Direction.SOUTH));
                b.set(x, 3, 3, piston(Direction.SOUTH));
                b.set(x, 3, 4, wireCross());
            } else {
                b.set(x, 2, 2, water());
                b.set(x, 3, 2, water());
            }
        }
        b.set(w, 2, 1, chest(Direction.EAST));
        b.set(w, 3, 1, glass);
        return b.build();
    }

    // ---------------------------------------------------------------- bambú

    /*
     * n columnas. Corte (z): z0 cristal · z1 barro (recoge lo que cae) · z2 bambú sobre barro · z3 pistón (y3) y
     * torre de observadores. El observador de arriba (y11) mira el bambú; los de debajo miran hacia arriba y se pasan
     * el pulso hasta el último, que alimenta el pistón. El pistón rompe el 2.o bloque y cae todo lo de encima.
     * A 10 de alto siempre llega: el bambú solo puede dejar de crecer a partir de 11.
     */
    public static FarmTemplate bamboo(String id, int n) {
        BlockState wall = wall(), glass = glass();
        int top = 11;
        FarmTemplate.Builder b = FarmTemplate.builder(id);

        b.fill(-1, 0, 0, n, 0, 4, wall);
        b.fill(0, 0, 1, n - 1, 0, 1, hopper(Direction.NORTH));
        b.fill(0, 0, 2, n - 1, 0, 2, hopper(Direction.EAST));
        b.set(n, 0, 2, chest(Direction.EAST));

        b.fill(-1, 1, 0, n, 1, 4, wall);
        b.fill(0, 1, 1, n - 1, 1, 2, of(Blocks.MUD));
        b.set(n, 1, 2, glass);

        b.fill(-1, 2, 0, n, top + 1, 0, glass);
        b.fill(-1, 2, 1, -1, top + 1, 2, glass);
        b.fill(n, 2, 1, n, top + 1, 2, glass);
        b.air(0, 2, 1, n - 1, top + 1, 2);
        b.fill(0, 2, 2, n - 1, 2, 2, of(Blocks.BAMBOO));
        b.fill(-1, 2, 3, n, 2, 3, wall);
        b.fill(0, 3, 3, n - 1, 3, 3, piston(Direction.SOUTH));
        b.fill(0, 4, 3, n - 1, top - 1, 3, observer(Direction.UP));
        b.fill(0, top, 3, n - 1, top, 3, observer(Direction.SOUTH));
        b.fill(-1, 3, 3, -1, top, 3, wall);
        b.fill(n, 3, 3, n, top, 3, wall);
        return b.build();
    }
}
