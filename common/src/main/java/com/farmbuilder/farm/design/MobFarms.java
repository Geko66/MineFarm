package com.farmbuilder.farm.design;

import com.farmbuilder.farm.FarmTemplate;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import static com.farmbuilder.farm.design.Parts.*;

/** Granjas de mobs: hierro, oro (piglins zombis), endermans y torre de monstruos. */
public final class MobFarms {
    private MobFarms() {}

    // ---------------------------------------------------------------- hierro

    /** Separación entre módulos: así los aldeanos de un módulo no detectan los gólems de otro (16 bloques). */
    public static final int IRON_SPACING = 32;

    public static FarmTemplate iron(String id, int modules) {
        FarmTemplate.Builder b = FarmTemplate.builder(id);
        int[][] origins = switch (modules) {
            case 1 -> new int[][]{{0, 1}};
            case 2 -> new int[][]{{0, 1}, {IRON_SPACING, 1}};
            default -> new int[][]{{0, 1}, {IRON_SPACING, 1}, {0, 1 + IRON_SPACING}, {IRON_SPACING, 1 + IRON_SPACING}};
        };
        for (int[] o : origins) ironModule(b, o[0], o[1]);
        return b.build();
    }

    /*
     * Un módulo (comprobado en el código de 1.21.1):
     *  - 3 aldeanos sobre camas (y21). Un aldeano solo pide gólem si ha dormido en el último día (LAST_SLEPT) y
     *    ve un zombi a ≤8 bloques; hacen falta 3 a ≤10 bloques. Lo intentan cada 100 ticks mientras tienen miedo.
     *  - El zombi está entre vallas: miden 1,5, así que la línea de visión pasa por encima, pero no se pueden saltar.
 *    De noche una persiana (detector de luz invertido + pistón pegajoso) corta esa línea para que puedan dormir.
     *    Techo opaco sobre el zombi (no se quema) con cristal encima (no aparecen gólems ahí).
     *  - El gólem aparece a ±8 bloques en horizontal y ±6 en vertical de un aldeano, encima de un bloque que no sea
     *    cristal. La única superficie válida es la plataforma de 18×18 (y16), cuyo borde de agua lo empuja al hueco
     *    central de 2×2. El agua llega justo hasta el hueco (7 bloques) y no cae por él.
     *  - Cae a la cámara (los gólems no reciben daño por caída), donde muere en la lava sostenida por carteles (y3).
     *    La cámara está a más de 16 bloques de los aldeanos: no bloquea el siguiente gólem.
     */
    private static void ironModule(FarmTemplate.Builder b, int ox, int oz) {
        BlockState wall = wall(), glass = glass();
        int cx = ox + 8, cz = oz + 8; // hueco: cx..cx+1, cz..cz+1

        b.fill(cx - 1, 0, cz - 1, cx + 2, 0, cz + 2, wall);
        b.set(cx, 0, cz, hopper(Direction.EAST));
        b.set(cx + 1, 0, cz, hopper(Direction.EAST));
        b.set(cx, 0, cz + 1, hopper(Direction.SOUTH));
        b.set(cx + 1, 0, cz + 1, hopper(Direction.SOUTH));
        b.set(cx + 2, 0, cz, chest(Direction.EAST));

        b.ring(cx - 1, cz - 1, cx + 2, cz + 2, 1, 15, wall);
        b.set(cx + 2, 1, cz, glass);
        b.set(cx, 2, cz, wallSign(Direction.EAST));
        b.set(cx, 2, cz + 1, wallSign(Direction.EAST));
        b.set(cx + 1, 2, cz, wallSign(Direction.WEST));
        b.set(cx + 1, 2, cz + 1, wallSign(Direction.WEST));
        b.fill(cx, 3, cz, cx + 1, 3, cz + 1, lava());

        b.fill(ox, 16, oz, ox + 17, 16, oz + 17, wall);
        b.air(cx, 16, cz, cx + 1, 16, cz + 1);
        b.ring(ox - 1, oz - 1, ox + 18, oz + 18, 17, 17, glass);
        borderWater(b, ox, oz, ox + 17, oz + 17, 17);
        fillCorners(b, ox, oz, ox + 17, oz + 17, 17, 19, glass); // cristal: ahí no aparecen gólems

        int x1 = cx - 3, x2 = cx + 3, z1 = cz - 2, z2 = cz + 3;
        b.fill(x1, 20, z1, x2, 20, z2, glass);
        b.fill(x1, 21, z1, x2, 21, z2, of(Blocks.OAK_FENCE));
        for (int x = cx - 2; x <= cx + 2; x += 2) {
            b.set(x, 21, cz - 1, bed(Direction.NORTH, BedPart.FOOT));
            b.set(x, 21, cz, bed(Direction.NORTH, BedPart.HEAD));
            b.entity(x, 22, cz - 1, FarmTemplate.EntityKind.VILLAGER);
        }
        b.air(cx, 21, cz + 2, cx, 21, cz + 2);
        b.entity(cx, 21, cz + 2, FarmTemplate.EntityKind.ZOMBIE);
        b.air(x1, 22, z1, x2, 23, z2);
        b.fill(x1, 24, z1, x2, 24, z2, glass);
        b.set(cx, 24, cz + 2, wall);
        b.set(cx, 25, cz + 2, glass);
        // Persiana nocturna: con el pánico activo los aldeanos nunca se acuestan (el pánico se reactiva cada tick y
        // manda sobre el descanso), y sin dormir no piden gólems. De noche, un detector de luz invertido activa un pistón
        // pegajoso que baja un bloque a (cx, 22, cz+1) y corta la línea de visión con el zombi; de día lo retira.
        b.set(cx, 23, cz + 1, wall);
        // Los otros tres lados del zombi, tapados siempre a la altura de los ojos: así la única vista es por el sur, que
        // la persiana cierra de noche. (En las pruebas, un aldeano en la cabecera lo veía en diagonal y no dormía.)
        b.set(cx - 1, 22, cz + 2, wall);
        b.set(cx + 1, 22, cz + 2, wall);
        b.set(cx, 22, cz + 3, wall);
        b.set(cx, 24, cz + 1, of(Blocks.STICKY_PISTON).setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, Direction.DOWN));
        b.set(cx, 25, cz + 1, of(Blocks.DAYLIGHT_DETECTOR).setValue(net.minecraft.world.level.block.DaylightDetectorBlock.INVERTED, true));
        b.set(cx, 26, cz + 1, glass); // encima del detector: ahí no puede aparecer un gólem
    }

    /**
     * Fuentes de agua en el borde de un rectángulo, SIN las 2 primeras de cada esquina. Si dos bordes de fuentes se tocan
     * en una esquina, la casilla de dentro tiene dos fuentes al lado y se convierte en fuente (agua infinita); eso se
     * propaga en cascada, toda la capa acaba siendo fuente y el agua cae por el pozo (amortigua la caída: lo vimos en
     * las pruebas). Las esquinas se mojan igual con agua que fluye.
     */
    private static void borderWater(FarmTemplate.Builder b, int x1, int z1, int x2, int z2, int y) {
        for (int x = x1 + 2; x <= x2 - 2; x++) { b.set(x, y, z1, water()); b.set(x, y, z2, water()); }
        for (int z = z1 + 2; z <= z2 - 2; z++) { b.set(x1, y, z, water()); b.set(x2, y, z, water()); }
    }

    /**
     * Rellena las esquinas de 2×2 sin fuente: sin esto el agua forma ahí un remanso (nivel más bajo que todo lo de
     * alrededor) que empuja a los mobs hacia la esquina en vez de hacia el pozo (pasaba en las pruebas).
     */
    private static void fillCorners(FarmTemplate.Builder b, int x1, int z1, int x2, int z2, int y1, int y2, BlockState state) {
        b.fill(x1, y1, z1, x1 + 1, y2, z1 + 1, state);
        b.fill(x2 - 1, y1, z1, x2, y2, z1 + 1, state);
        b.fill(x1, y1, z2 - 1, x1 + 1, y2, z2, state);
        b.fill(x2 - 1, y1, z2 - 1, x2, y2, z2, state);
    }

    // ---------------------------------------------------------------- plataforma con cebo (oro / enderman)

    /*
     * Plataforma cuadrada de lado n con un poste central rodeado de un anillo de 2 de ancho de huecos con trampillas
     * abiertas. Los mobs van a por el cebo de lo alto del poste, creen que las trampillas son suelo y caen por el pozo de
     * 5×5 hasta morir sobre las tolvas. Con un anillo de 1 se quedaban de pie sobre el borde de una trampilla. El cebo está ALTO para que nadie lo alcance desde el borde del anillo
     * (en las pruebas, con el cebo a ras de suelo, un enderman mataba al endermite). Valla alrededor de la plataforma.
     */
    private static void baitPlatform(FarmTemplate.Builder b, int n, int p, BlockState floor, BlockState fence, BlockState post, int postHeight) {
        BlockState wall = wall();
        int c = (n - 1) / 2, cz = 1 + (n - 1) / 2;

        // Fondo: 5×5 tolvas hacia el cofre.
        b.fill(c - 3, 0, cz - 3, c + 3, 0, cz + 3, wall);
        for (int z = cz - 2; z <= cz + 2; z++) {
            for (int x = c - 2; x <= c + 1; x++) b.set(x, 0, z, hopper(Direction.EAST));
            b.set(c + 2, 0, z, hopper(z < cz ? Direction.NORTH : z > cz ? Direction.SOUTH : Direction.EAST));
        }
        b.set(c + 3, 0, cz, chest(Direction.EAST));
        b.ring(c - 3, cz - 3, c + 3, cz + 3, 1, p - 1, wall);
        b.set(c + 3, 1, cz, glass());

        b.fill(0, p, 1, n - 1, p, n, floor);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                boolean outer = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                Direction outward = (outer ? Math.abs(dx) == 2 : dx != 0)
                        ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.NORTH : Direction.SOUTH);
                // Anillo exterior: trampilla pegada al suelo de fuera. Anillo interior: pegada al poste. Así el camino
                // hacia el cebo sigue (no se paran) y no hay borde alcanzable mientras caen.
                b.set(c + dx, p, cz + dz, openTrapdoor(outer ? outward.getOpposite() : outward));
            }
        }
        b.fill(c, p, cz, c, p + postHeight - 1, cz, post);
        b.ring(-1, 0, n, n + 1, p + 1, p + 1, fence);
    }

    /*
     * Oro (Nether). Bloques de magma: solo dejan aparecer mobs inmunes al fuego (piglins zombis).
     * Cebo: huevo de tortuga; los piglins zombis van a por él desde 24 bloques en horizontal y 3 en vertical.
     * Caída de 28 bloques: más de 20 de daño (tienen 20 de vida).
     */
    public static FarmTemplate gold(String id, int n) {
        FarmTemplate.Builder b = FarmTemplate.builder(id);
        int p = 28;
        // Huevo en p+3: un piglin solo lo rompe a menos de 1,14 desde el bloque de su cabeza (desde el anillo queda a
        // 1,41), y lo sigue detectando (busca hasta 3 bloques en vertical).
        baitPlatform(b, n, p, of(Blocks.MAGMA_BLOCK), of(Blocks.NETHER_BRICK_FENCE), of(Blocks.NETHER_BRICK_FENCE), 3);
        int c = (n - 1) / 2, cz = 1 + (n - 1) / 2;
        b.set(c, p + 3, cz, of(Blocks.TURTLE_EGG));
        return b.build();
    }

    /*
     * Endermans (End). Cebo: endermite en una vagoneta (los endermans lo atacan a la vista, hasta 64 bloques).
     * Caída de 46 bloques: tienen 40 de vida, y si sobreviven a una caída se teletransportan.
     */
    public static FarmTemplate enderman(String id, int n) {
        FarmTemplate.Builder b = FarmTemplate.builder(id);
        int p = 46;
        // Columna de 5 bloques con raíl encima: el endermite queda a p+5, por encima del enderman (2,9 de alto), que no
        // lo alcanza pero lo sigue viendo (busca objetivos hasta 4 bloques en vertical). Sin raíl, la vagoneta se caía.
        baitPlatform(b, n, p, wall(), of(Blocks.OAK_FENCE), wall(), 5);
        int c = (n - 1) / 2, cz = 1 + (n - 1) / 2;
        b.set(c, p + 5, cz, of(Blocks.RAIL));
        b.entity(c, p + 5, cz, FarmTemplate.EntityKind.ENDERMITE_CART);
        return b.build();
    }

    // ---------------------------------------------------------------- torre de monstruos (Overworld)

    /*
     * Capas oscuras de 18×18 (6 de alto). Suelo de aparición (y+3) con franjas de 1 de ancho y huecos de 2 de ancho con
     * trampillas abiertas: los mobs pasean, pisan la "trampilla" y caen al piso de agua (y+1). El agua sale de los bordes y
     * llega justo hasta el pozo central de 2×2 sin caer por él. 2 de alto: no caben endermans; franjas de 1: no caben arañas.
     * La capa más baja está a 30 bloques del suelo: la caída mata a todo lo que aparece (las brujas tienen 26 de vida).
     * Losas encima del techo: ahí no aparecen mobs.
     */
    public static FarmTemplate mobTower(String id, int layers) {
        BlockState wall = wall();
        int base = 30;
        FarmTemplate.Builder b = FarmTemplate.builder(id);

        b.fill(7, 0, 8, 10, 0, 11, wall);
        b.set(8, 0, 9, hopper(Direction.EAST));
        b.set(9, 0, 9, hopper(Direction.EAST));
        b.set(8, 0, 10, hopper(Direction.SOUTH));
        b.set(9, 0, 10, hopper(Direction.SOUTH));
        b.set(10, 0, 9, chest(Direction.EAST));
        b.ring(7, 8, 10, 11, 1, base - 1, wall);
        b.set(10, 1, 9, glass());

        for (int i = 0; i < layers; i++) {
            int l = base + 6 * i;
            b.fill(-1, l, 0, 18, l, 19, wall);
            b.air(8, l, 9, 9, l, 10);
            b.ring(-1, 0, 18, 19, l + 1, l + 5, wall);
            borderWater(b, 0, 1, 17, 18, l + 1);
            fillCorners(b, 0, 1, 17, 18, l + 1, l + 2, wall);
            for (int x = 0; x <= 17; x++) {
                for (int z = 1; z <= 18; z++) {
                    if (x >= 8 && x <= 9 && z >= 9 && z <= 10) continue; // pozo
                    // Franjas de suelo de 1 de ancho y huecos de 2 con trampillas pegadas a la franja: una araña (1,4 de
                    // ancho) no cabe al aparecer, porque chocaría con las trampillas o con la pared.
                    int k = x % 3;
                    if (k == 1) b.set(x, l + 3, z, openTrapdoor(Direction.EAST));
                    else if (k == 2) b.set(x, l + 3, z, openTrapdoor(Direction.WEST));
                    else b.set(x, l + 3, z, wall);
                }
            }
        }
        int top = base + 6 * layers;
        b.fill(-1, top, 0, 18, top, 19, wall);
        b.fill(-1, top + 1, 0, 18, top + 1, 19, of(Blocks.STONE_BRICK_SLAB));
        return b.build();
    }
}
