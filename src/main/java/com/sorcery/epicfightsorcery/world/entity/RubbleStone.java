package com.sorcery.epicfightsorcery.world.entity;

import com.sorcery.epicfightsorcery.energy.skills.Rubble;
import com.sorcery.epicfightsorcery.energy.skills.RubbleForm;
import com.sorcery.epicfightsorcery.energy.skills.RubbleRules;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The stone of the Rubble ({@link Rubble}): a copy of the ground, from the moment it is torn out until it breaks. The ground keeps its blocks.
 * Its position is its middle. In his hands it is drawn where the clip has it ({@code client/fx/RubbleStoneRenderer}); from the throw on it flies by
 * itself, on both sides alike. What it does to whom it meets is decided in {@link Rubble}.
 * <p>
 * {@link #stage} is what an effect on the stone asks: each side sees it change.
 */
public class RubbleStone extends Entity {

    /** What becomes of it, in this order. The values travel as their place in the list. */
    public enum Stage {
        /** Torn out and carried, with nothing in it but stone. */
        TORN,
        /** Over his head: the cursed energy goes in. */
        CHARGED,
        FLYING;

        private static final Stage[] ALL = values();
    }

    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(RubbleStone.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockState> GROUND = SynchedEntityData.defineId(RubbleStone.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Boolean> IS_CHUNK = SynchedEntityData.defineId(RubbleStone.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> STAGE = SynchedEntityData.defineId(RubbleStone.class, EntityDataSerializers.BYTE);

    private static final double TICKS_PER_SECOND = 20.0;
    private static final double GRAVITY_IN_A_TICK = RubbleRules.GRAVITY / (TICKS_PER_SECOND * TICKS_PER_SECOND);
    /** It breaks in the air after this long: it fell into the void, or nothing is loaded there. */
    private static final int LONGEST_FLIGHT = 200;

    /** Server: who tore it out. Kept as himself and not by his number, because a player who has left has none. */
    @Nullable
    private ServerPlayer thrower;
    private int flightTicks;
    private double flown;
    /** Whom it has met already: whoever a dodge saved is not asked again in the next tick. */
    private final Set<LivingEntity> tried = new HashSet<>();

    public RubbleStone(EntityType<? extends RubbleStone> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** Server. It comes out of the ground for him; whoever calls this puts it into the world. */
    public void isTornOutBy(ServerPlayer player, RubbleForm form, BlockState ground) {
        this.thrower = player;
        this.entityData.set(OWNER, player.getId());
        this.entityData.set(GROUND, ground);
        this.entityData.set(IS_CHUNK, form == RubbleForm.CHUNK);
        this.followsHim(player);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, 0);
        builder.define(GROUND, Blocks.STONE.defaultBlockState());
        builder.define(IS_CHUNK, false);
        builder.define(STAGE, (byte) 0);
    }

    @Nullable
    public ServerPlayer thrower() {
        return this.thrower;
    }

    /** Who carries it or has thrown it, as this side knows him. */
    @Nullable
    public Entity owner() {
        return this.thrower != null ? this.thrower : this.level().getEntity(this.entityData.get(OWNER));
    }

    public BlockState ground() {
        return this.entityData.get(GROUND);
    }

    public RubbleForm form() {
        return this.entityData.get(IS_CHUNK) ? RubbleForm.CHUNK : RubbleForm.BLOCK;
    }

    public Stage stage() {
        return Stage.ALL[Math.floorMod(this.entityData.get(STAGE), Stage.ALL.length)];
    }

    /** Server. */
    public void charges() {
        this.entityData.set(STAGE, (byte) Stage.CHARGED.ordinal());
    }

    /** Server. It leaves his hands. @param motion blocks a tick */
    public void flies(Vec3 from, Vec3 motion, float yaw) {
        this.entityData.set(STAGE, (byte) Stage.FLYING.ordinal());
        this.moveTo(from.x, from.y, from.z, yaw, 0.0F);
        // The first tick falls only half: so the ticks lie on the arc that was worked out for it.
        this.setDeltaMovement(motion.subtract(0.0, GRAVITY_IN_A_TICK / 2.0, 0.0));
        // Sent at once, and not when its turn comes.
        this.hasImpulse = true;
    }

    /** Seconds since it left his hands. @param partialTick the part of the running tick that is over */
    public float flightSeconds(float partialTick) {
        return (float) ((this.flightTicks + partialTick) / TICKS_PER_SECOND);
    }

    /** Blocks since it left his hands. */
    public double flown() {
        return this.flown;
    }

    public boolean hasTried(LivingEntity other) {
        return this.tried.contains(other);
    }

    public void tries(LivingEntity other) {
        this.tried.add(other);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.stage() != Stage.FLYING) {
            if (this.level().isClientSide() || Rubble.isInHisHands(this)) {
                this.followsHim(this.owner());
            } else {
                Rubble.crumbles(this);
            }
            return;
        }
        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        if (!this.level().isClientSide() && (!Rubble.fliesOn(this, from, from.add(motion)) || this.flightTicks > LONGEST_FLIGHT)) {
            this.discard();
            return;
        }
        this.setPos(from.add(motion));
        this.setDeltaMovement(motion.subtract(0.0, GRAVITY_IN_A_TICK, 0.0));
        this.flown += motion.length();
        this.flightTicks++;
    }

    /** About where he has it: only for the light on it and for who is told of it. The picture asks the clip. */
    private void followsHim(@Nullable Entity owner) {
        if (owner != null) {
            this.setPos(owner.getX(), owner.getY() + owner.getBbHeight(), owner.getZ());
        }
    }

    /** It is never saved: a stone without the move that carries it means nothing. */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    /** Running water does not carry it off its way. */
    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    /** Nothing hurts it. */
    @Override
    public boolean isAttackable() {
        return false;
    }
}
