package com.farmbuilder.entity;

import com.farmbuilder.block.FarmBuilderBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Minion constructor: una criatura pequeña que vuela (atraviesa bloques) desde el cofre de obra hasta cada bloque de la
 * granja con el material en la mano, y avisa al constructor al llegar para que lo coloque. No se guarda con el mundo:
 * si se descarga, el constructor saca otro.
 */
public class MinionEntity extends Entity {
    private static final EntityDataAccessor<ItemStack> CARRIED = SynchedEntityData.defineId(MinionEntity.class, EntityDataSerializers.ITEM_STACK);
    /** Bloques por tick. */
    private static final double SPEED = 0.7;

    @Nullable private BlockPos builderPos;
    @Nullable private Vec3 target;
    private boolean arrivedNotified;

    public MinionEntity(EntityType<? extends MinionEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public void bindTo(BlockPos builderPos) {
        this.builderPos = builderPos;
    }

    /** Vuela hasta encima de {@code pos} con {@code carried} en la mano. */
    public void flyTo(BlockPos pos, ItemStack carried) {
        this.target = Vec3.atCenterOf(pos).add(0, 0.6, 0);
        this.arrivedNotified = false;
        this.entityData.set(CARRIED, carried.copyWithCount(1));
    }

    /** Constructor al que pertenece (null en el cliente). */
    @Nullable
    public BlockPos builderPos() {
        return builderPos;
    }

    public boolean isBusy() {
        return target != null;
    }

    public void drop() {
        this.target = null;
        this.entityData.set(CARRIED, ItemStack.EMPTY);
    }

    public ItemStack carried() {
        return entityData.get(CARRIED);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CARRIED, ItemStack.EMPTY);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (builderPos == null || !(level.getBlockEntity(builderPos) instanceof FarmBuilderBlockEntity builder)) {
            level.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 6, 0.2, 0.2, 0.2, 0.02);
            discard();
            return;
        }
        Vec3 goal = target != null ? target : Vec3.atCenterOf(builderPos).add(0, 1.4 + 0.15 * Math.sin(tickCount * 0.2), 0);
        Vec3 delta = goal.subtract(position());
        double dist = delta.length();
        Vec3 step = dist <= SPEED ? delta : delta.scale(SPEED / dist);
        setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
        if (step.horizontalDistanceSqr() > 1e-4) setYRot((float) Math.toDegrees(Math.atan2(-step.x, step.z)));
        if (target != null && dist <= SPEED && !arrivedNotified) {
            arrivedNotified = true;
            builder.onMinionArrived(this);
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
