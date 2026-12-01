package com.farmbuilder.block;

import com.farmbuilder.ModContent;
import com.farmbuilder.farm.FarmPlan;
import com.farmbuilder.farm.FarmTemplate;
import com.farmbuilder.farm.FarmTemplates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Estado de una obra: qué granja, hacia dónde, en qué paso va y si es gratis (colocada en creativo).
 * Solo guarda el índice del paso: el plan se recalcula de forma determinista al cargar el chunk.
 */
public class FarmBuilderBlockEntity extends BlockEntity {
    /** Ticks entre acciones en supervivencia (5 bloques/segundo). */
    private static final int ACTION_DELAY = 4;
    /** Espera antes de reintentar si faltan materiales o hay un bloqueo. */
    private static final int WAIT_DELAY = 20;
    /** Pasos sin trabajo (aire que no hay que despejar...) que se pueden saltar en un mismo tick. */
    private static final int MAX_SKIPS_PER_TICK = 512;

    private String templateId = "";
    private Direction facing = Direction.NORTH;
    private boolean creative;
    private int step;
    private int cooldown;
    private Component status;
    private List<FarmPlan.Step> plan;

    public FarmBuilderBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.FARM_BUILDER_BE, pos, state);
    }

    public void configure(String templateId, Direction facing, boolean creative) {
        this.templateId = templateId;
        this.facing = facing;
        this.creative = creative;
        this.step = 0;
        this.cooldown = 0;
        this.plan = null;
        this.status = null;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FarmBuilderBlockEntity be) {
        if (level instanceof ServerLevel serverLevel) be.tick(serverLevel);
    }

    private void tick(ServerLevel level) {
        FarmTemplate template = FarmTemplates.get(templateId);
        if (template == null) return;
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        if (plan == null) plan = FarmPlan.create(template, worldPosition, facing);

        int skips = 0;
        while (step < plan.size()) {
            FarmPlan.Result result = FarmPlan.execute(level, worldPosition, plan.get(step), creative);
            switch (result.outcome()) {
                case SKIPPED -> {
                    step++;
                    if (++skips >= MAX_SKIPS_PER_TICK) {
                        setChanged();
                        return;
                    }
                }
                case DONE -> {
                    step++;
                    status = null;
                    cooldown = creative ? 0 : ACTION_DELAY;
                    setChanged();
                    return;
                }
                case WAITING -> {
                    status = result.message();
                    cooldown = WAIT_DELAY;
                    return;
                }
            }
        }
        finish(level);
    }

    private void finish(ServerLevel level) {
        BlockPos pos = worldPosition;
        Component farmName = FarmTemplates.displayName(templateId);
        boolean refund = !creative;
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        if (refund) Block.popResource(level, pos, new ItemStack(ModContent.FARM_BUILDER_ITEM));
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(pos, 48)) {
                player.displayClientMessage(Component.translatable("farmbuilder.msg.done", farmName), false);
            }
        }
    }

    /** Paso actual del plan (para pruebas y diagnóstico). */
    public int currentStep() {
        return step;
    }

    public Component statusMessage() {
        Component farmName = FarmTemplates.displayName(templateId);
        if (status != null) return Component.translatable("farmbuilder.status.waiting", farmName, status);
        int total = plan != null ? plan.size() : 0;
        int percent = total == 0 ? 0 : Math.min(100, step * 100 / total);
        return Component.translatable("farmbuilder.status.progress", farmName, percent);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Template", templateId);
        tag.putString("Facing", facing.getName());
        tag.putBoolean("Creative", creative);
        tag.putInt("Step", step);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        templateId = tag.getString("Template");
        Direction d = Direction.byName(tag.getString("Facing"));
        facing = d == null || d.getAxis().isVertical() ? Direction.NORTH : d;
        creative = tag.getBoolean("Creative");
        step = Math.max(0, tag.getInt("Step"));
        plan = null;
    }
}
