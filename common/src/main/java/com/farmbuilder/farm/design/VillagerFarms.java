package com.farmbuilder.farm.design;

import com.farmbuilder.farm.FarmTemplate;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;

import static com.farmbuilder.farm.design.Parts.*;

/**
 * Granjas con aldeanos (mecánicas comprobadas en el código de 1.21.1):
 *  - el granjero cosecha lo que tiene a ≤1 bloque y pasea a ≤4 bloques de su compostador (puesto de trabajo);
 *  - recoge todo lo que quiere (comida y semillas) a ≤1 bloque si le cabe en el inventario (8 huecos);
 *  - el compostador le deja siempre al menos 10 semillas;
 *  - para criar hace falta una cama LIBRE alcanzable por los padres; el bebé se queda esa cama;
 *  - de noche, quien no puede llegar a su cama durante 1.200 ticks la suelta (SetWalkTargetFromBlockMemory).
 */
public final class VillagerFarms {
    private VillagerFarms() {}

    /** Separación entre campos: cada granjero tiene su compostador y su valla. */
    private static final int FIELD_SPACING = 9;

    /*
     * Campo de 5×5 alrededor del compostador (centro), con una losa con agua en una esquina (hidrata los 5×5), sobre
     * tolvas: la tierra de cultivo mide 15/16 y las tolvas recogen a través de ella. El granjero llega con 7 huecos de
     * su inventario ocupados por 1 pan cada uno y el octavo con la semilla: solo puede recoger lo justo para replantar,
     * y todo lo demás cae a las tolvas. Vallas a la altura del granjero (1,5: no se pueden saltar) y faroles encima.
     */
    public static FarmTemplate crops(String id, Block crop, FarmTemplate.EntityKind farmer, int fields) {
        FarmTemplate.Builder b = FarmTemplate.builder(id);
        for (int i = 0; i < fields; i++) cropField(b, i * FIELD_SPACING, crop, farmer);
        return b.build();
    }

    private static void cropField(FarmTemplate.Builder b, int ox, Block crop, FarmTemplate.EntityKind farmer) {
        BlockState wall = wall(), glass = glass();
        // y0: tolvas bajo todo el campo → cofre
        b.fill(ox - 1, 0, 0, ox + 5, 0, 6, wall);
        for (int x = 0; x < 5; x++) {
            b.set(ox + x, 0, 1, hopper(Direction.EAST));
            for (int z = 2; z <= 5; z++) b.set(ox + x, 0, z, hopper(Direction.SOUTH));
        }
        b.set(ox + 5, 0, 1, chest(Direction.EAST));
        // y1: campo
        b.ring(ox - 1, 0, ox + 5, 6, 1, 1, wall);
        b.set(ox + 5, 1, 1, glass); // deja abrir el cofre de debajo
        b.fill(ox, 1, 1, ox + 4, 1, 5, of(Blocks.FARMLAND));
        b.set(ox, 1, 1, of(Blocks.STONE_BRICK_SLAB).setValue(SlabBlock.WATERLOGGED, true));
        b.set(ox + 2, 1, 3, of(Blocks.COMPOSTER));
        // y2: cultivos y valla
        for (int x = 0; x < 5; x++) {
            for (int z = 1; z <= 5; z++) {
                if ((x == 0 && z == 1) || (x == 2 && z == 3)) continue;
                b.set(ox + x, 2, z, crop.defaultBlockState());
            }
        }
        b.ring(ox - 1, 0, ox + 5, 6, 2, 2, of(Blocks.OAK_FENCE));
        // y3: faroles en las esquinas (luz: no aparecen monstruos dentro)
        for (int[] c : new int[][]{{ox - 1, 0}, {ox + 5, 0}, {ox - 1, 6}, {ox + 5, 6}}) b.set(c[0], 3, c[1], of(Blocks.LANTERN));
        b.entity(ox + 1, 2, 4, farmer);
    }

    /*
     * Criadero. Recinto elevado (se anda en y3): campo de zanahorias 5×5 con granjero y compostador, pasillo y 6 camas
     * (3 para los adultos + 3 libres para bebés). El granjero reparte comida a los otros dos cuando le sobra (≥24 puntos)
     * y ellos crían si hay cama libre.
     * Todo el borde del recinto es un hueco con una losa superior encima: queda 1,5 de alto libre. Un bebé (0,975) que pise
     * cualquier borde cae 2 bloques al foso que rodea el recinto y no puede volver; un adulto (1,95) no cabe. Esa noche,
     * al no poder llegar a su cama durante un minuto, el bebé la suelta y el criadero sigue.
     * (En las pruebas, con un solo hueco o una zanja, el bebé casi nunca daba con la salida: pasa el rato en las camas.)
     */
    public static FarmTemplate breeder(String id) {
        BlockState wall = wall();
        BlockState topSlab = of(Blocks.STONE_BRICK_SLAB).setValue(SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP);
        FarmTemplate.Builder b = FarmTemplate.builder(id);

        // Foso (se anda en y1) con valla por fuera.
        b.fill(-2, 0, 0, 12, 0, 13, wall);
        b.ring(-2, 0, 12, 13, 1, 1, of(Blocks.OAK_FENCE));
        for (int[] c : new int[][]{{-2, 0}, {12, 0}, {-2, 13}, {12, 13}}) b.set(c[0], 2, c[1], of(Blocks.LANTERN));

        // Recinto: base maciza x1..9, z3..10, hasta y2; interior x2..8, z4..9.
        b.fill(1, 1, 3, 9, 2, 10, wall);
        b.fill(2, 2, 4, 6, 2, 8, of(Blocks.FARMLAND));
        // Losa con agua dentro del campo, rodeada de tierra de cultivo: en una esquina tocaba el borde abierto y el agua
        // se salía al foso. Desde aquí hidrata los 5×5 (alcance 4).
        b.set(4, 2, 5, of(Blocks.STONE_BRICK_SLAB).setValue(SlabBlock.WATERLOGGED, true));
        b.set(4, 2, 6, of(Blocks.COMPOSTER));
        for (int x = 2; x <= 6; x++) {
            for (int z = 4; z <= 8; z++) {
                if ((x == 4 && z == 5) || (x == 4 && z == 6)) continue;
                b.set(x, 3, z, of(Blocks.CARROTS));
            }
        }
        for (int z = 4; z <= 9; z++) { // 6 camas, la cabecera al este
            b.set(7, 3, z, bed(Direction.EAST, BedPart.FOOT));
            b.set(8, 3, z, bed(Direction.EAST, BedPart.HEAD));
        }
        // Borde: hueco hasta el foso, con losa superior a y4 (1,5 libre) y faroles en las esquinas.
        b.ring(1, 3, 9, 10, 4, 4, topSlab);
        for (int x = 1; x <= 9; x++) { b.air(x, 1, 3, x, 3, 3); b.air(x, 1, 10, x, 3, 10); }
        for (int z = 3; z <= 10; z++) { b.air(1, 1, z, 1, 3, z); b.air(9, 1, z, 9, 3, z); }
        for (int[] c : new int[][]{{1, 3}, {9, 3}, {1, 10}, {9, 10}}) b.set(c[0], 5, c[1], of(Blocks.LANTERN));

        b.entity(3, 3, 7, FarmTemplate.EntityKind.FARMER);
        b.entity(3, 3, 5, FarmTemplate.EntityKind.VILLAGER);
        b.entity(5, 3, 5, FarmTemplate.EntityKind.VILLAGER);
        return b.build();
    }
}
