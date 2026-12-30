package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Cursed Presence: he stands still, holds the skill key and the energy key, and his energy presses outward. It hurts nobody. A creeper near him
 * loses its fuse, and weak mobs stumble back. It is for the moment a fight comes too close, not for winning it.
 */
public final class CursedPresence {
    private CursedPresence() {}

    /** So far above or below him it still reaches, in blocks. */
    private static final double HIGH = 3.0;
    /** Slower than this is standing still, in blocks a tick. */
    private static final double STILL = 0.01;
    /** How long the wave is seen to run over the ground. */
    private static final int SHOWN_TICKS = 12;

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player && FocusCharge.isKeyHeld(player)) {
                look(player, FocusCharge.ticksSinceKeyDown(player));
            }
        });
        NeoForge.EVENT_BUS.addListener((EntityTickEvent.Pre event) -> {
            if (event.getEntity() instanceof Creeper creeper && !creeper.level().isClientSide()) {
                keepsQuiet(creeper);
            }
        });
    }

    /** Server, once a tick while the energy key is down. Public for the GameTests. @param ticksDown for how long it is */
    public static void look(ServerPlayer player, long ticksDown) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch != null && ticksDown >= EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.cursedPresenceHoldSeconds.get()) && comes(patch)) {
            begins(player);
        }
    }

    private static boolean comes(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        return EnergyRules.comes(EnergySkill.CURSED_PRESENCE.has(player), SkillKey.isOn(player), EnergySkill.CURSED_PRESENCE.canPay(player))
            && rest(player) == Rest.OVER && player.getKnownMovement().horizontalDistance() < STILL
            && SpecialPress.styleInHand(patch).isPresent() && SpecialPress.standsFree(patch);
    }

    private static void begins(ServerPlayer player) {
        if (!EnergySkill.CURSED_PRESENCE.pay(player)) {
            return;
        }
        long now = player.level().getGameTime();
        double reach = SorceryConfig.ENERGY_SKILLS.cursedPresenceReach.get();
        float seconds = SorceryConfig.ENERGY_SKILLS.cursedPresenceSeconds.get().floatValue();
        player.setData(SorceryAttachments.PRESENCE_AT, now);
        // The press has done its work: the next blow is not to take the Focus because of it.
        FocusCharge.pressTurnedOutATimedHit(player);
        SpecialFx.energyRunsOut(player, player.position(), reach, SHOWN_TICKS);
        EnergyVoice.flaresUp(player);
        int hushed = 0;
        int back = 0;
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(reach, HIGH, reach),
                mob -> mob.isAlive() && mob.position().subtract(player.position()).horizontalDistance() <= reach && BlowTargets.isEnemy(player, mob))) {
            if (mob instanceof Creeper creeper) {
                creeper.setData(SorceryAttachments.HUSHED_UNTIL, now + EnergyRules.ticks(seconds));
                keepsQuiet(creeper);
                hushed++;
            }
            if (mob.getMaxHealth() <= SorceryConfig.ENERGY_SKILLS.cursedPresenceMostHealth.get() && Stuns.stagger(mob, seconds)) {
                SpecialEffects.push(mob, SorceryConfig.ENERGY_SKILLS.cursedPresenceBlocks.get().floatValue(), player.position());
                back++;
            }
        }
        FightLog.add(player, "Cursed presence: " + back + " stumble back", "Creepers without a fuse: " + hushed + ". It does no damage.");
    }

    /**
     * A creeper adds its swell direction to its fuse in every tick, and its goal sets the direction to "on" again and again. So it is turned round
     * before each tick, and the fuse burns backwards. One lit with flint and steel sets it inside its own tick and cannot be stopped.
     */
    private static void keepsQuiet(Creeper creeper) {
        if (creeper.hasData(SorceryAttachments.HUSHED_UNTIL)) {
            if (creeper.level().getGameTime() < creeper.getData(SorceryAttachments.HUSHED_UNTIL)) {
                creeper.setSwellDir(-1);
            } else {
                creeper.removeData(SorceryAttachments.HUSHED_UNTIL);
            }
        }
    }

    /** Server, for {@code combat/cooldown/Cooldown}. */
    public static Rest rest(Player player) {
        return player.hasData(SorceryAttachments.PRESENCE_AT) ? EnergyRules.rest(player.level().getGameTime(), player.getData(SorceryAttachments.PRESENCE_AT),
            EnergyRules.ticks(SorceryConfig.BALANCE.rest(SorceryConfig.ENERGY_SKILLS.cursedPresenceRestSeconds.get()))) : Rest.OVER;
    }

    /** Server, for {@code combat/cooldown/Cooldown}. */
    public static void endRest(ServerPlayer player) {
        player.removeData(SorceryAttachments.PRESENCE_AT);
    }
}
