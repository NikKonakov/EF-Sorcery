package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Base style's special out of a run in the Zone (the author took it from the film, Dec 28): he crosses his forearms before him and runs straight at the enemy.
 * While he runs, blows and shots from the front end at the forearms; from the side and from behind they hurt him, but do not stop him. In front of the first one on
 * the line, or at the end of the way, he opens his guard and strikes with the right fist, which is the next Black Flash: a quarter of a second in which nothing
 * covers him. It is his move against one who shoots or strikes first.
 * <p>
 * With Focus the key gives the flying kick of everywhere. What it shares with the other moves of the Zone is in {@link ZoneForm}. The blows are stopped in
 * {@link SpecialProtection}, the way is {@link SpecialPaths#runsInTheZone}, the times are in {@link ZoneBreachRules}.
 */
public final class ZoneBreach extends ZoneForm {

    /** Blocks to the enemy's middle at which the blow takes over. In the blow he goes on for as long as it takes to be at him. */
    private static final double STRIKES_FROM = 2.45;

    private boolean strikes;

    ZoneBreach() {
        super(ZoneMove.BREACH, SorcerySpecials.ZONE_BREACH);
    }

    /** Both sides, for the violet on his forearms. Does he run behind them now, as far as this side has come in his clip? */
    public static boolean isBehindHisForearms(LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return playing != null && !playing.getAnimation().get().isLinkAnimation() && playing.getRealAnimation().get() == SorcerySpecials.ZONE_BREACH.get()
            && playing.getElapsedTime() >= ZoneBreachRules.SETS_OUT;
    }

    @Override
    String words() {
        return "a run behind the forearms and a fist in place of the flying kick";
    }

    @Override
    boolean coversTheFront() {
        return !stands && !strikes;
    }

    @Override
    void goesOn(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        if (stands) {
            if (time < ZoneBreachRules.SETS_OUT - 0.001F) {
                return;
            }
            hasStood(player);
        }
        if (strikes) {
            return;
        }
        boolean atHim = SpecialPaths.whoIsAhead(player, patch.getYRot(), STRIKES_FROM).filter(there -> there.blocks() <= STRIKES_FROM).isPresent();
        boolean isHeldUp = isHeldUp(player, cast);
        boolean atTheEnd = time >= ZoneBreachRules.STRIKES_AT_LAST - 0.001F;
        if (atHim || isHeldUp || atTheEnd) {
            strikes = true;
            cast.tookOff = player.position();
            // The blow begins with the last pictures of the run; from an earlier one the body needs a moment.
            plays(patch, cast, SorcerySpecials.ZONE_BREACH_BLOW, atTheEnd ? null : 0.0F);
            FightLog.note(player, (atHim ? "He is at somebody" : isHeldUp ? "Something holds him up" : "Nobody was in the way") + ": the guard opens for the fist.");
        }
    }
}
