package com.sorcery.epicfightsorcery.world.entity;

import com.sorcery.epicfightsorcery.energy.skills.AfterimageFeint;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What enemies go for after an Afterimage feint ({@link AfterimageFeint}). It has to be a living entity, because a mob can have no other target. Nothing of it
 * is drawn: the picture that stands there is an image of the player ({@code client/fx/Afterimage}), which falls apart when this entity is gone.
 * <p>
 * It can be struck and not hurt: every blow on it is a miss, so nobody gains anything from it.
 */
public class AfterimageDecoy extends LivingEntity {

    /** Server: whose image it is. */
    @Nullable
    private ServerPlayer owner;
    /** Server: the mobs that took it for him. They get him back as their target. */
    private List<Mob> lured = List.of();
    private int ticksLeft;

    public AfterimageDecoy(EntityType<? extends AfterimageDecoy> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    /** Server. It stands where he stands; whoever calls this puts it into the world. */
    public void standsFor(ServerPlayer player, int ticks) {
        this.owner = player;
        this.ticksLeft = ticks;
        this.moveTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0.0F);
        this.setYHeadRot(player.getYRot());
    }

    /** Server. These go for it now. */
    public void lures(List<Mob> mobs) {
        this.lured = List.copyOf(mobs);
    }

    @Nullable
    public ServerPlayer owner() {
        return this.owner;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && --this.ticksLeft <= 0) {
            this.goesAway();
        }
    }

    /** Server. It is gone, and whoever still went for it sees the player again. */
    public void goesAway() {
        if (this.owner != null && this.owner.isAlive() && this.owner.level() == this.level()) {
            for (Mob mob : this.lured) {
                if (mob.isAlive() && mob.getTarget() == this) {
                    AfterimageFeint.aimsAt(mob, this.owner);
                }
            }
        }
        this.discard();
    }

    /** Always a miss. A blow of somebody else than the player bursts the image. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (!this.level().isClientSide && !this.isRemoved() && this.owner != null && attacker != null && attacker != this.owner) {
            AfterimageFeint.isStruck(this, this.owner);
        }
        return false;
    }

    /** For the game's own question and for Epic Fight's: his blows and what follows a target by itself pass it over. */
    @Override
    public boolean isAlliedTo(Entity other) {
        return other == this.owner || super.isAlliedTo(other);
    }

    /** Or his crosshair would stop at his own image. */
    @Override
    public boolean isPickable() {
        return false;
    }

    /** By default only what the crosshair can pick is met by arrows. His own fly through it ({@link AfterimageFeint#register}). */
    @Override
    public boolean canBeHitByProjectile() {
        return this.isAlive();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
