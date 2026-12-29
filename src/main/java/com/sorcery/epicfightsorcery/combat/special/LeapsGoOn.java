package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * With the energy key on, the next leap of the Trickster's chase comes by itself once the leap before it has landed (the author: whoever has pressed Focus
 * "does not have to confirm that he wants to go on attacking"). It is the leap that the special key would give at that moment, with the same price and the
 * same rest. The key let go, a dodge, a block or a hit holds it back. After the kick from behind and the headbutt he has two ways to go on, so there he
 * chooses, and after the push-off it is the long rush that comes ({@link TricksterForms.RushesBack}).
 * <p>
 * Server only. Switched off, every leap waits for the special key.
 */
public final class LeapsGoOn {
    private LeapsGoOn() {}

    /**
     * So many ticks later than he could do something else: a dodge or a block that he has pressed in the leap comes first. The time of his connection
     * comes on top, up to {@link #MOST_TICKS} in all, because his own game sends such a press only once he is free.
     */
    private static final int GIVES_WAY_TICKS = 2;
    private static final int MOST_TICKS = 5;
    private static final int MILLIS_IN_A_TICK = 50;
    /** Blocks. Whoever the leap has met and who is further away by now is not leapt after. */
    private static final double STILL_NEAR = 5.0;

    /** Testers who press for every leap. */
    private static final Testers OFF_FOR_TEST = new Testers();

    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    static boolean isOnFor(ServerPlayer player) {
        return SorceryConfig.STRENGTHENED.leapsGoOn.get() && !isOffForTest(player)
            && !SpecialForms.isOff(player, SpecialMove.CHASE_FORWARD, SpecialCard.Form.WITH_FOCUS);
    }

    public static void toggleForTest(ServerPlayer player) {
        switchForTest(player, isOffForTest(player));
    }

    /** Public for the GameTests, most of which press for each leap. */
    public static void switchForTest(ServerPlayer player, boolean on) {
        OFF_FOR_TEST.set(player, !on);
    }

    /** Every tick of a special, after everything that this tick has brought. */
    static void tick(ServerPlayerPatch patch, SpecialCast cast) {
        ServerPlayer player = patch.getOriginal();
        // The Zone's own form is a whole move and not the first of three leaps: the next one wants a press.
        if (!cast.inTheChase || cast.form instanceof ZoneForm || cast.hits == 0 || cast.part == SpecialCast.Part.OVER || !isOnFor(player)) {
            return;
        }
        LivingEntity met = patch.getCurrentlyActuallyHitEntities().stream().filter(LivingEntity::isAlive).findFirst().orElse(null);
        cast.met = met != null ? met : cast.met;
        LivingEntity enemy = whom(player, cast);
        boolean oneWaits = enemy != null && Chasing.of(player).leapWaitingForEnergy().filter(leap -> SpecialCooldowns.isReady(player, leap)).isPresent();
        if (cast.goesOnToo && oneWaits) {
            cast.goesOnToo = false;
            if (!FocusCharge.asksEnergy(player)) {
                cast.keptPress = LatePress.at(player);
                FocusCharge.keepsThePress(player);
            }
        }
        if (oneWaits && !cast.saidTooLittle) {
            cast.saidTooLittle = SpecialCharge.tellsOfTooLittle(player, SpecialCharge.needed(player, SpecialMove.CHASE_FORWARD), 0.0F);
        }
        Optional<SpecialMove> next = enemy == null || !SpecialCharge.aLeapCarriesEnergy(player) || FocusCharge.ticksUntilTheFocusComes(player) > 0 || !mayLeap(patch) ? Optional.empty()
            : Chasing.nextLeap(patch, ChaseRules.Held.NONE).filter(leap -> !SpecialForms.isOff(player, leap, SpecialCard.Form.ORDINARY));
        if (next.isEmpty()) {
            cast.couldGoOnFor = 0;
        } else if (++cast.couldGoOnFor > givesWayFor(player)) {
            FightLog.note(player, "The energy key is on: the next leap follows by itself.");
            SpecialMoves.start(patch, next.get());
            // He may have looked elsewhere in the meantime.
            patch.setModelYRot(SpecialPaths.yawTo(player, enemy), true);
        }
    }

    /** No leap has followed this one: the tap that was kept for it is gone, or it would pay for his next punch. A key that is down, and a new press, stay. */
    static void isOver(ServerPlayer player, SpecialCast cast) {
        if (cast.keptPress != StrengthenedRules.NEVER && cast.keptPress == LatePress.at(player)) {
            FocusCharge.dropsThePress(player);
        }
        cast.keptPress = StrengthenedRules.NEVER;
    }

    /** As with a press: he still lands after a leap that has hit, and the next one may begin already. */
    private static boolean mayLeap(ServerPlayerPatch patch) {
        return patch.getEntityState().canUseSkill() || SpecialPress.leapsOn(patch);
    }

    /** Whom the next leap is for: the next enemy after a kill, or whom this leap has met. Null: he chooses himself. */
    @Nullable
    private static LivingEntity whom(ServerPlayer player, SpecialCast cast) {
        ChaseState chase = Chasing.of(player);
        // The long rush is what follows a push-off, and nothing comes after that. When the kick has killed, the next enemy waits instead.
        boolean isAPushOff = cast.move == SpecialMove.CHASE_OFF && !cast.flipsFar && chase.nextEnemy().isPresent();
        if (!isAPushOff && !ChaseRules.goesOnByItself(cast.move)) {
            return null;
        }
        if (chase.nextEnemy().isPresent()) {
            return player.level().getEntity(chase.nextEnemy().getAsInt()) instanceof LivingEntity next && next.isAlive() ? next : null;
        }
        boolean near = cast.met != null && cast.met.isAlive() && cast.met.level() == player.level()
            && cast.met.distanceTo(player) <= STILL_NEAR && player.hasLineOfSight(cast.met);
        return near ? cast.met : null;
    }

    private static int givesWayFor(ServerPlayer player) {
        int wayThere = player.connection == null ? 0 : Mth.positiveCeilDiv(Math.max(0, player.connection.latency()), MILLIS_IN_A_TICK);
        return Math.min(MOST_TICKS, GIVES_WAY_TICKS + wayThere);
    }
}
