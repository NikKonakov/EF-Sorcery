package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import com.sorcery.epicfightsorcery.testui.Testers;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Trickster's special out of a run in the Zone (the author, Dec 28): he picks one enemy, goes down into a low stance with a hand on the floor and charges for
 * long, so that this enemy has time to get ready. Then he is gone. On his way three images of him stay behind and fall apart, and right in front of the enemy he is
 * there again, takes one long step and strikes from the floor up. It is for that one enemy alone: everybody else he goes past. The blow can be blocked, parried and
 * dodged, and when it lands it is the next Black Flash.
 * <p>
 * With nobody to pick, without Focus and outside the Zone the key gives the leaps it always gives. When the picked one dies in the stance, the next one is picked,
 * and with nobody left he stands up and nothing is taken. What it shares with the other moves of the Zone is in {@link ZoneForm}.
 * <p>
 * Server only, but for the questions of the client at its end; how he is moved is in {@link ShadowWay}, the times are in {@link ZoneShadowRules}.
 */
public final class ZoneShadow extends ZoneForm {

    /** Testers without this move. */
    private static final Testers OFF_FOR_TEST = new Testers();

    /** The last step and the blow come after the way. */
    private static final float UNTIL_THE_BLOW = 0.70F;
    /** The back foot in the stance, seen from him, and how wide the floor breaks under it as he pushes off. */
    private static final double FOOT_BEHIND = 0.5;
    private static final double PUSH_BREAKS = 1.0;
    /** Whom he has picked may get so many times further away than he could be picked from. */
    private static final double GETS_AWAY = 1.5;
    private static final float STANDS_UP_SECONDS = 0.25F;

    private boolean pushedOff;
    private boolean strikes;

    private ZoneShadow() {
        super(SpecialPhases.ZONE_SHADOW, UNTIL_THE_BLOW, ZoneShadowRules.LEAP_STILL_RUNS, SorcerySpecials.ZONE_SHADOW);
    }

    /** For {@code testui/TestSwitch}. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        OFF_FOR_TEST.toggle(player);
    }

    /** Would the leap out of a run be this one now, if it had Focus? */
    static boolean comes(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        return !isOffForTest(player) && isInALongEnoughZone(player, SpecialPhases.ZONE_SHADOW, UNTIL_THE_BLOW) && ShadowWay.whom(patch).isPresent();
    }

    /** The form of this special, when it is this one, or can still become it with Focus pressed right after the special key. */
    static Optional<StrengthenedForm> of(ServerPlayerPatch patch, SpecialCast cast) {
        return cast.move == SpecialMove.CHASE_START && cast.outOfARun && comes(patch) ? Optional.of(new ZoneShadow()) : Optional.empty();
    }

    @Override
    String words() {
        return "he picks one enemy and is gone, in place of the leap";
    }

    @Override
    boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return super.isInTime(player, cast, beforeTheLastBlow) && patch != null && ShadowWay.whom(patch).isPresent();
    }

    @Override
    void begins(ServerPlayerPatch patch, SpecialCast cast) {
        ShadowWay.whom(patch).ifPresent(enemy -> {
            picks(patch, cast, enemy);
            cast.turnsTo = enemy;
        });
    }

    private static void picks(ServerPlayerPatch patch, SpecialCast cast, LivingEntity enemy) {
        cast.target = enemy;
        LongLeap.tellsWhom(patch, SorcerySpecials.ZONE_SHADOW, enemy);
        FightLog.note(patch.getOriginal(), "He has picked " + enemy.getName().getString() + ".");
    }

    @Override
    void goesOn(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        if (stands) {
            if (!canStillGoTo(player, cast.target) && !picksAnother(patch, cast)) {
                return;
            }
            if (!pushedOff && time >= ZoneShadowRules.PUSHES_OFF - 0.001F) {
                pushedOff = true;
                FloorWave.crack(player, player.position().subtract(SpecialPaths.ahead(patch.getYRot()).scale(FOOT_BEHIND)), PUSH_BREAKS);
            }
            if (time >= ZoneShadowRules.GONE - 0.001F) {
                hasStood(player);
                goesOnWith(patch, cast, SorcerySpecials.ZONE_SHADOW_GONE);
                FightLog.note(player, "Gone.");
            }
        } else if (!strikes && time >= ZoneShadowRules.IS_GONE_FOR - 0.001F) {
            strikes = true;
            // He may have come from another side by now.
            patch.setModelYRot(SpecialPaths.yawTo(player, cast.target), true);
            goesOnWith(patch, cast, SorcerySpecials.ZONE_SHADOW_BLOW);
            FightLog.note(player, "There again: the last step and the blow.");
        }
    }

    /** Each clip begins with the picture in which the one before it has ended. */
    private void goesOnWith(ServerPlayerPatch patch, SpecialCast cast, AnimationAccessor<? extends StaticAnimation> next) {
        LongLeap.tellsWhom(patch, next, cast.target);
        plays(patch, cast, next, null);
    }

    private static boolean canStillGoTo(ServerPlayer player, @Nullable LivingEntity enemy) {
        return Vanishing.isThere(player, enemy) && enemy.position().subtract(player.position()).horizontalDistance() <= GETS_AWAY * SorceryConfig.STRENGTHENED.zoneShadowBlocks.get();
    }

    /** Whom he has picked is dead or far away. @return false when nobody else is there: he stands up */
    private boolean picksAnother(ServerPlayerPatch patch, SpecialCast cast) {
        LivingEntity next = ShadowWay.whom(patch).orElse(null);
        if (next != null) {
            picks(patch, cast, next);
            return true;
        }
        ServerPlayer player = patch.getOriginal();
        hasStood(player);
        strikes = true;
        patch.playAnimationSynchronized(Animations.BIPED_IDLE, STANDS_UP_SECONDS);
        FightLog.note(player, "Nobody is left to go to: he stands up, and nothing is taken.");
        return false;
    }

    // =====================================================================
    // For the client
    // =====================================================================

    /** The player's own client, for what the screen says: a press on the run with Focus would be this one, when somebody is there to be picked. */
    public static boolean isShown(Player player) {
        return isShown(player, FightingStyle.FOLDING, TestSwitch.ZONE_SHADOW, SpecialPhases.ZONE_SHADOW, UNTIL_THE_BLOW);
    }

    /** The same, and somebody is there. */
    public static boolean isShownWithSomebody(Player player) {
        LivingEntityPatch<?> patch = isShown(player) ? EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class) : null;
        return patch != null && ShadowWay.whom(patch).isPresent();
    }

    /** Is he on his way right now, and not one of the three times there for a blink? */
    static boolean isGone(LivingEntityPatch<?> patch) {
        return isOnHisWay(patch) && !ZoneShadowRules.isSeen(timeOf(patch))
            || SpecialMoves.isPlaying(patch, SorcerySpecials.ZONE_SHADOW.registryName().toString()) && timeOf(patch) >= ZoneShadowRules.GONE;
    }

    /** Is he on his way, seen or not? Then the images he leaves stand there for longer. */
    public static boolean isOnHisWay(LivingEntityPatch<?> patch) {
        return SpecialMoves.isPlaying(patch, SorcerySpecials.ZONE_SHADOW_GONE.registryName().toString());
    }

    private static float timeOf(LivingEntityPatch<?> patch) {
        return patch.getAnimator().getPlayerFor(null).getElapsedTime();
    }

    /** Whom he has picked, from the pick until the clip of the blow is over; null when he is in none of this. */
    @Nullable
    public static LivingEntity picked(LivingEntityPatch<?> patch) {
        return Stream.of(SorcerySpecials.ZONE_SHADOW, SorcerySpecials.ZONE_SHADOW_GONE, SorcerySpecials.ZONE_SHADOW_BLOW)
            .filter(clip -> SpecialMoves.isPlaying(patch, clip.registryName().toString())).findFirst()
            .map(clip -> ShadowWay.target(patch, clip)).orElse(null);
    }

    /** Does the fist of it meet somebody already, or has it? */
    public static boolean hasStruck(LivingEntityPatch<?> patch) {
        return SpecialMoves.isPlaying(patch, SorcerySpecials.ZONE_SHADOW_BLOW.registryName().toString()) && timeOf(patch) >= ZoneShadowRules.STRUCK;
    }
}
