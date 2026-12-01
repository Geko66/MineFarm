package com.farmbuilder.farm.design;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.ObserverBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RedstoneSide;

/**
 * Estados de bloque usados por los diseños. Todos los diseños se escriben mirando al NORTE:
 * x local = ESTE, z local = NORTE (+z local es Direction.NORTH), y = arriba. "SOUTH" apunta hacia el constructor.
 */
public final class Parts {
    private Parts() {}

    public static BlockState wall() { return Blocks.STONE_BRICKS.defaultBlockState(); }
    public static BlockState glass() { return Blocks.GLASS.defaultBlockState(); }
    public static BlockState water() { return Blocks.WATER.defaultBlockState(); }
    public static BlockState lava() { return Blocks.LAVA.defaultBlockState(); }
    public static BlockState of(Block block) { return block.defaultBlockState(); }

    public static BlockState piston(Direction facing) {
        return Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, facing);
    }

    /** FACING = hacia dónde mira la cara detectora; la señal sale por la cara opuesta. */
    public static BlockState observer(Direction facing) {
        return Blocks.OBSERVER.defaultBlockState().setValue(ObserverBlock.FACING, facing);
    }

    public static BlockState hopper(Direction facing) {
        return Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing);
    }

    public static BlockState chest(Direction facing) {
        return Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
    }

    public static BlockState dispenser(Direction facing) {
        return Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, facing);
    }

    public static BlockState wireEastWest() {
        return Blocks.REDSTONE_WIRE.defaultBlockState()
                .setValue(RedStoneWireBlock.EAST, RedstoneSide.SIDE)
                .setValue(RedStoneWireBlock.WEST, RedstoneSide.SIDE)
                .setValue(RedStoneWireBlock.NORTH, RedstoneSide.NONE)
                .setValue(RedStoneWireBlock.SOUTH, RedstoneSide.NONE);
    }

    /** Redstone en cruz: alimenta los cuatro lados (sirve suelta, sin conectarse a otras). */
    public static BlockState wireCross() {
        return Blocks.REDSTONE_WIRE.defaultBlockState()
                .setValue(RedStoneWireBlock.EAST, RedstoneSide.SIDE)
                .setValue(RedStoneWireBlock.WEST, RedstoneSide.SIDE)
                .setValue(RedStoneWireBlock.NORTH, RedstoneSide.SIDE)
                .setValue(RedStoneWireBlock.SOUTH, RedstoneSide.SIDE);
    }

    /**
     * Trampilla abierta pegada al lado OPUESTO a {@code outward}. Los mobs creen que una trampilla abierta es suelo
     * ("truco de la trampilla"), caminan hacia ella y caen por el hueco.
     */
    public static BlockState openTrapdoor(Direction outward) {
        return Blocks.OAK_TRAPDOOR.defaultBlockState()
                .setValue(TrapDoorBlock.FACING, outward)
                .setValue(TrapDoorBlock.OPEN, true)
                .setValue(TrapDoorBlock.HALF, Half.BOTTOM);
    }

    /** Cartel de pared que mira hacia {@code facing} (queda colgado del bloque opuesto). Sostiene lava encima. */
    public static BlockState wallSign(Direction facing) {
        return Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, facing);
    }

    public static BlockState bed(Direction facing, BedPart part) {
        return Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, facing).setValue(BedBlock.PART, part);
    }
}
