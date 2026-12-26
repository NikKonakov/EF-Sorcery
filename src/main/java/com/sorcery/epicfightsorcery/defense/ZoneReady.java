package com.sorcery.epicfightsorcery.defense;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * What the player's screen says of the Zone ({@link GuardZone}; the author, Dec 26: the interface has to show when it is there). The
 * server decides and tells his client ({@code special/ChasePayload}), so no sign promises what the key would not do.
 *
 * @param since     ticks since the guard has stopped the blow he can answer; only while {@link #isThere}
 * @param left      ticks for which the special key is the Zone; 0 = it does nothing
 * @param restSince ticks since the last Zone began
 * @param restLeft  ticks until it has rested; below 0 it has been ready for so long
 */
public record ZoneReady(double since, double left, double restSince, double restLeft) {

    /** Does the special key give the Zone now? */
    public boolean isThere() {
        return this.left > 0.0;
    }

    public boolean rests() {
        return this.restLeft > 0.0;
    }

    /**
     * On the player's own client. Empty when the special key is not about the Zone: with the guard down, after a parry, where it is the
     * counter, with a weapon in hand, for a Human. The
     * Zone itself takes the guard down, and until it lands it is still what the key has given.
     */
    public static Optional<ZoneReady> of(PlayerPatch<?> patch, float partialTick) {
        boolean guards = patch.getHoldingSkill() instanceof GuardSkill;
        if (!guards && !GuardZone.isOnItsWay(patch) || StyleDodgeSkill.styleOf(patch).isEmpty()) {
            return Optional.empty();
        }
        Player player = patch.getOriginal();
        DefenseState state = StyleDefense.stateOf(player);
        long now = player.level().getGameTime();
        if (state.counterTicksLeft(now) > 0) {
            return Optional.empty();
        }
        // As the server asks in StyleDefense.onTheSpecialKey.
        int ticks = guards && player.onGround() && !player.isPassenger() ? state.zoneTicksLeft(now) : 0;
        return Optional.of(of(ticks, SorceryConfig.STYLE_BLOCK_ANSWER_SECONDS.get().floatValue(), state.zoneRestLeft(now),
            SorceryConfig.STYLE_ZONE_REST_SECONDS.get().floatValue(), partialTick));
    }

    static ZoneReady of(int ticksLeft, float seconds, int restTicksLeft, float restSeconds, float partialTick) {
        double left = ticksLeft == 0 ? 0.0 : ticksLeft - partialTick;
        double restLeft = restTicksLeft - partialTick;
        return new ZoneReady(Math.max(0.0, seconds * 20.0 - left), left, Math.max(0.0, restSeconds * 20.0 - restLeft), restLeft);
    }
}
