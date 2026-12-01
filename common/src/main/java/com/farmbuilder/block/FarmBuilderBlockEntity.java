package com.farmbuilder.block;

import com.farmbuilder.ModContent;
import com.farmbuilder.entity.MinionEntity;
import com.farmbuilder.farm.FarmPlan;
import com.farmbuilder.farm.FarmTemplate;
import com.farmbuilder.farm.FarmTemplates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Estado de una obra: qué granja, hacia dónde, en qué paso va y si es gratis (asignada en creativo).
 * Supervivencia: un minion lleva cada bloque desde el cofre de obra y lo coloca. Creativo: instantáneo.
 * Solo guarda el índice del paso: el plan se recalcula de forma determinista al cargar el chunk.
 * El cliente recibe granja, orientación, paso y estado para dibujar la vista previa fantasma y el letrero.
 */
public class FarmBuilderBlockEntity extends BlockEntity {
    /** Espera antes de reintentar si faltan materiales o hay un bloqueo. */
    private static final int WAIT_DELAY = 20;
    /** Pasos sin trabajo (aire que no hay que despejar...) que se pueden saltar en un mismo tick. */
    private static final int MAX_SKIPS_PER_TICK = 512;
    /** Cada cuántos pasos se avisa al cliente del progreso (para la vista previa). */
    private static final int SYNC_EVERY = 8;

    private String templateId = "";
    private Direction facing = Direction.NORTH;
    private boolean creative;
    private int step;
    private int cooldown;
    @Nullable private Component status;
    @Nullable private List<FarmPlan.Step> plan;
    @Nullable private UUID minionId;
    private int lastSyncedStep = -1;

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
        sync();
    }

    public boolean hasFarm() {
        return FarmTemplates.get(templateId) != null;
    }

    public boolean isStarted() {
        return step > 0;
    }

    public String templateId() {
        return templateId;
    }

    public Direction facing() {
        return facing;
    }

    /** Paso actual del plan (para pruebas, diagnóstico y la vista previa). */
    public int currentStep() {
        return step;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FarmBuilderBlockEntity be) {
        if (level instanceof ServerLevel serverLevel) be.tick(serverLevel);
    }

    private void tick(ServerLevel level) {
        FarmTemplate template = FarmTemplates.get(templateId);
        if (template == null) return;
        if (plan == null) plan = FarmPlan.create(template, worldPosition, facing);
        if (creative) {
            tickInstant(level);
            return;
        }
        MinionEntity minion = minion(level);
        if (minion.isBusy()) return; // volando hacia un bloque
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        dispatchNext(level, minion);
    }

    /** Creativo: un paso por tick, sin minion. */
    private void tickInstant(ServerLevel level) {
        int skips = 0;
        while (step < plan.size()) {
            FarmPlan.Result result = FarmPlan.execute(level, worldPosition, plan.get(step), true);
            switch (result.outcome()) {
                case SKIPPED -> {
                    step++;
                    if (++skips >= MAX_SKIPS_PER_TICK) {
                        progressChanged();
                        return;
                    }
                }
                case DONE -> {
                    step++;
                    setStatus(null);
                    progressChanged();
                    return;
                }
                case WAITING -> {
                    setStatus(result.message());
                    return;
                }
            }
        }
        finish(level);
    }

    /** Busca el siguiente paso con trabajo y, si está listo, manda al minion. */
    private void dispatchNext(ServerLevel level, MinionEntity minion) {
        int skips = 0;
        while (step < plan.size()) {
            FarmPlan.Step s = plan.get(step);
            if (s.kind() == FarmPlan.Kind.ENTITY) { // los mobs los trae el jugador: no hace falta volar
                FarmPlan.Result r = FarmPlan.execute(level, worldPosition, s, false);
                if (r.outcome() == FarmPlan.Outcome.WAITING) {
                    setStatus(r.message());
                    cooldown = WAIT_DELAY;
                    minion.drop();
                    return;
                }
                step++;
                progressChanged();
                continue;
            }
            FarmPlan.Result r = FarmPlan.check(level, worldPosition, s, false);
            switch (r.outcome()) {
                case SKIPPED -> {
                    step++;
                    if (++skips >= MAX_SKIPS_PER_TICK) {
                        progressChanged();
                        minion.drop();
                        return;
                    }
                }
                case WAITING -> {
                    setStatus(r.message());
                    cooldown = WAIT_DELAY;
                    minion.drop();
                    return;
                }
                case DONE -> {
                    setStatus(null);
                    minion.flyTo(s.pos(), carriedFor(s));
                    return;
                }
            }
        }
        finish(level);
    }

    /** El minion ha llegado: se ejecuta el paso (ahí se cobra el material) y se le manda al siguiente. */
    public void onMinionArrived(MinionEntity minion) {
        if (!(level instanceof ServerLevel serverLevel) || plan == null || step >= plan.size()) return;
        FarmPlan.Step s = plan.get(step);
        FarmPlan.Result r = FarmPlan.execute(serverLevel, worldPosition, s, false);
        if (r.outcome() == FarmPlan.Outcome.WAITING) {
            setStatus(r.message());
            cooldown = WAIT_DELAY;
            minion.drop();
            return;
        }
        if (r.outcome() == FarmPlan.Outcome.DONE) {
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, s.pos().getX() + 0.5, s.pos().getY() + 0.7, s.pos().getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0);
            if (s.kind() == FarmPlan.Kind.PLACE && step % 3 == 0) {
                serverLevel.playSound(null, s.pos(), SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.4f, 1.3f);
            }
        }
        step++;
        progressChanged();
        dispatchNext(serverLevel, minion);
    }

    private static ItemStack carriedFor(FarmPlan.Step s) {
        if (s.kind() == FarmPlan.Kind.CLEAR) return new ItemStack(Items.IRON_PICKAXE);
        if (s.target().is(Blocks.WATER)) return new ItemStack(Items.WATER_BUCKET);
        ItemStack need = FarmPlan.requiredItem(s.target());
        return need.isEmpty() ? new ItemStack(s.target().getBlock().asItem()) : need;
    }

    private MinionEntity minion(ServerLevel level) {
        if (minionId != null && level.getEntity(minionId) instanceof MinionEntity m && m.isAlive()) return m;
        MinionEntity m = ModContent.MINION.create(level);
        m.moveTo(worldPosition.getX() + 0.5, worldPosition.getY() + 1.4, worldPosition.getZ() + 0.5, 0, 0);
        m.bindTo(worldPosition);
        level.addFreshEntity(m);
        level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY(), m.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
        minionId = m.getUUID();
        return m;
    }

    private void finish(ServerLevel level) {
        BlockPos pos = worldPosition;
        Component farmName = FarmTemplates.displayName(templateId);
        if (minionId != null && level.getEntity(minionId) instanceof Entity m) m.discard();
        boolean refund = !creative;
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        if (refund) Block.popResource(level, pos, new ItemStack(ModContent.FARM_BUILDER_ITEM));
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(pos, 48)) {
                player.displayClientMessage(Component.translatable("farmbuilder.msg.done", farmName), false);
            }
        }
    }

    public Component statusMessage() {
        if (!hasFarm()) return Component.translatable("farmbuilder.status.no_farm");
        Component farmName = FarmTemplates.displayName(templateId);
        if (status != null) return Component.translatable("farmbuilder.status.waiting", farmName, status);
        int total = plan != null ? plan.size() : FarmPlan.create(FarmTemplates.get(templateId), worldPosition, facing).size();
        int percent = total == 0 ? 0 : Math.min(100, step * 100 / total);
        return Component.translatable("farmbuilder.status.progress", farmName, percent);
    }

    // ------------------------------------------------------------------ sincronización con el cliente

    private void setStatus(@Nullable Component newStatus) {
        boolean changed = newStatus == null ? status != null : !newStatus.equals(status);
        status = newStatus;
        if (changed) sync();
    }

    private void progressChanged() {
        setChanged();
        if (step - lastSyncedStep >= SYNC_EVERY) sync();
    }

    private void sync() {
        lastSyncedStep = step;
        if (level != null && !level.isClientSide) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        if (status != null) tag.putString("Status", Component.Serializer.toJson(status, registries));
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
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
        status = tag.contains("Status") ? Component.Serializer.fromJson(tag.getString("Status"), registries) : null;
        plan = null;
    }
}
