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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Estado de una obra: qué granja, hacia dónde, en qué paso va y si es gratis (asignada en creativo).
 * Supervivencia: los minions (1, 2 o 3 según el tamaño) llevan cada bloque desde el cofre de obra y lo colocan.
 * Vuelan a la vez, pero los pasos se ejecutan siempre en el orden del plan: el que llega antes espera a los anteriores.
 * Creativo: instantáneo.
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
    /** Pasos por delante del actual que pueden estar en marcha a la vez (en vuelo o pendientes de revisar). */
    private static final int MAX_AHEAD = 64;

    /** Paso en marcha: un minion volando hacia él, o null si no hacía falta volar (se revisa al llegarle el turno). */
    private static final class Job {
        final int index;
        @Nullable final MinionEntity minion;
        boolean arrived;

        Job(int index, @Nullable MinionEntity minion) {
            this.index = index;
            this.minion = minion;
        }

        boolean ready() {
            return minion == null || arrived;
        }
    }

    private String templateId = "";
    private Direction facing = Direction.NORTH;
    private boolean creative;
    private int step;
    private int cooldown;
    @Nullable private Component status;
    @Nullable private List<FarmPlan.Step> plan;
    private final List<UUID> minionIds = new ArrayList<>();
    /** Pasos en marcha, en orden: el primero es siempre {@code step}. No se guarda: al cargar se sigue desde {@code step}. */
    private final ArrayDeque<Job> jobs = new ArrayDeque<>();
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
        this.jobs.clear();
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
        List<MinionEntity> minions = minions(level);
        for (Job j : jobs) {
            if (j.minion != null && !j.minion.isAlive()) { // se ha descargado o ha desaparecido: se repite desde step
                recallAll();
                break;
            }
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        runReady(level);
        if (cooldown == 0) dispatch(level, minions);
    }

    /** Minions que trabajan en esta obra según el tamaño de la granja. */
    public int workers() {
        return FarmTemplates.workers(templateId);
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

    /**
     * Ejecuta, en orden, los pasos en marcha cuyo minion ya ha llegado (o que no necesitaban minion). Aquí se cobra el
     * material. Si un paso no se puede hacer, se avisa, se cancela todo lo que estaba en marcha y se espera.
     */
    private void runReady(ServerLevel level) {
        while (!jobs.isEmpty() && jobs.peekFirst().ready()) {
            Job j = jobs.peekFirst();
            FarmPlan.Step s = plan.get(j.index);
            FarmPlan.Result r = FarmPlan.execute(level, worldPosition, s, false);
            if (r.outcome() == FarmPlan.Outcome.WAITING) {
                setStatus(r.message());
                cooldown = WAIT_DELAY;
                recallAll();
                return;
            }
            jobs.pollFirst();
            if (j.minion != null) {
                if (r.outcome() == FarmPlan.Outcome.DONE) effects(level, s);
                j.minion.drop(); // queda libre y sale desde donde está hacia su siguiente bloque
            }
            step++;
            progressChanged();
        }
    }

    /** Reparte pasos a los minions libres mirando hacia delante en el plan. */
    private void dispatch(ServerLevel level, List<MinionEntity> minions) {
        int skips = 0;
        while (jobs.size() < MAX_AHEAD) {
            int index = step + jobs.size();
            if (index >= plan.size()) break;
            FarmPlan.Step s = plan.get(index);
            if (s.kind() == FarmPlan.Kind.ENTITY) { // los mobs los trae el jugador; solo cuando todo lo anterior está hecho
                if (!jobs.isEmpty()) break;
                FarmPlan.Result r = FarmPlan.execute(level, worldPosition, s, false);
                if (r.outcome() == FarmPlan.Outcome.WAITING) {
                    setStatus(r.message());
                    cooldown = WAIT_DELAY;
                    return;
                }
                step++;
                progressChanged();
                continue;
            }
            FarmPlan.Result r = FarmPlan.check(level, worldPosition, s, false, reserved());
            if (r.outcome() == FarmPlan.Outcome.SKIPPED) {
                if (jobs.isEmpty()) step++;
                else jobs.addLast(new Job(index, null)); // se vuelve a mirar cuando le toque, por si algo ha cambiado
                if (++skips >= MAX_SKIPS_PER_TICK) break;
                continue;
            }
            if (r.outcome() == FarmPlan.Outcome.WAITING) {
                // Puede depender de un paso anterior aún en vuelo (la caña necesita el barro): se espera a que acaben.
                // Si no hay nada en marcha, el motivo es real (faltan materiales, algo bloquea...).
                if (jobs.isEmpty()) {
                    setStatus(r.message());
                    cooldown = WAIT_DELAY;
                }
                break;
            }
            MinionEntity free = freeMinion(minions);
            if (free == null) break;
            setStatus(null);
            free.flyTo(s.pos(), carriedFor(s));
            jobs.addLast(new Job(index, free));
        }
        if (skips > 0) progressChanged();
        if (step >= plan.size() && jobs.isEmpty()) finish(level);
    }

    /** Un minion ha llegado: si le toca, se ejecuta su paso; si no, espera encima a que acaben los anteriores. */
    public void onMinionArrived(MinionEntity minion) {
        if (!(level instanceof ServerLevel serverLevel) || plan == null) return;
        for (Job j : jobs) if (j.minion == minion) j.arrived = true;
        if (cooldown > 0) return;
        runReady(serverLevel);
        if (cooldown == 0 && plan != null) dispatch(serverLevel, minions(serverLevel));
    }

    private static void effects(ServerLevel level, FarmPlan.Step s) {
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, s.pos().getX() + 0.5, s.pos().getY() + 0.7, s.pos().getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0);
        if (s.kind() == FarmPlan.Kind.PLACE && level.random.nextInt(3) == 0) {
            level.playSound(null, s.pos(), SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 0.4f, 1.3f);
        }
    }

    /** Material que llevan en la mano los minions en vuelo: aún no se ha sacado del cofre. */
    private Map<Item, Integer> reserved() {
        Map<Item, Integer> map = new HashMap<>();
        for (Job j : jobs) {
            FarmPlan.Step s = plan.get(j.index);
            if (j.minion == null || s.kind() != FarmPlan.Kind.PLACE) continue;
            ItemStack need = FarmPlan.requiredItem(s.target());
            if (!need.isEmpty()) map.merge(need.getItem(), 1, Integer::sum);
        }
        return map;
    }

    @Nullable
    private MinionEntity freeMinion(List<MinionEntity> minions) {
        outer:
        for (MinionEntity m : minions) {
            if (m.isBusy()) continue;
            for (Job j : jobs) if (j.minion == m) continue outer;
            return m;
        }
        return null;
    }

    /** Cancela todo lo que estaba en marcha: los minions sueltan lo que llevan y vuelven. Aún no se había cobrado nada. */
    private void recallAll() {
        for (Job j : jobs) if (j.minion != null && j.minion.isAlive()) j.minion.drop();
        jobs.clear();
    }

    private static ItemStack carriedFor(FarmPlan.Step s) {
        if (s.kind() == FarmPlan.Kind.CLEAR) return new ItemStack(Items.IRON_PICKAXE);
        if (s.target().is(Blocks.WATER)) return new ItemStack(Items.WATER_BUCKET);
        ItemStack need = FarmPlan.requiredItem(s.target());
        return need.isEmpty() ? new ItemStack(s.target().getBlock().asItem()) : need;
    }

    /** Los minions de esta obra; saca los que falten (al empezar, o si alguno se ha descargado). */
    private List<MinionEntity> minions(ServerLevel level) {
        List<MinionEntity> list = new ArrayList<>();
        minionIds.removeIf(id -> {
            if (level.getEntity(id) instanceof MinionEntity m && m.isAlive()) {
                list.add(m);
                return false;
            }
            return true;
        });
        while (list.size() < workers()) {
            MinionEntity m = ModContent.MINION.create(level);
            double angle = list.size() * 2.1;
            m.moveTo(worldPosition.getX() + 0.5 + 0.4 * Math.cos(angle), worldPosition.getY() + 1.4,
                    worldPosition.getZ() + 0.5 + 0.4 * Math.sin(angle), 0, 0);
            m.bindTo(worldPosition);
            level.addFreshEntity(m);
            level.sendParticles(ParticleTypes.CLOUD, m.getX(), m.getY(), m.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
            minionIds.add(m.getUUID());
            list.add(m);
        }
        return list;
    }

    private void finish(ServerLevel level) {
        BlockPos pos = worldPosition;
        Component farmName = FarmTemplates.displayName(templateId);
        for (UUID id : minionIds) if (level.getEntity(id) instanceof Entity m) m.discard();
        minionIds.clear();
        jobs.clear();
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
        jobs.clear();
    }
}
