package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.special.ChaseState;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * How often one Black Flash hurts whom it meets: the blow, and in the same tick its energy, once. No second impact of the same blow comes a second
 * later, though he struck with Focus. A move that is drawn as several blows keeps them; the energy comes with the one that is the Black Flash.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FlashBlowsGameTests {
    private FlashBlowsGameTests() {}

    /** Longer than a second impact waits. */
    private static final int AFTERWARDS = 40;

    /** What hurts one enemy, one line for each tick in which something does. */
    static final class Hurts {
        private final List<int[]> ticks = new ArrayList<>();
        private int[] now = {0, 0};

        void tickIsOver() {
            if (now[0] + now[1] > 0) {
                ticks.add(now);
                now = new int[] {0, 0};
            }
        }

        /** The energy has come once, together with one blow. */
        boolean isOneBlackFlash() {
            return ticks.stream().mapToInt(tick -> tick[1]).sum() == 1 && ticks.stream().anyMatch(tick -> tick[0] == 1 && tick[1] == 1);
        }

        int energies() {
            return ticks.stream().mapToInt(tick -> tick[1]).sum() + now[1];
        }

        @Override
        public String toString() {
            return String.join(", ", ticks.stream().map(tick -> tick[0] + " blows with " + tick[1] + " energies").toList());
        }

        /** Listens while {@code moment} runs. */
        static Hurts of(LivingEntity enemy, Consumer<Hurts> moment) {
            Hurts hurts = new Hurts();
            Consumer<LivingDamageEvent.Post> ear = event -> {
                if (event.getEntity() == enemy && event.getNewDamage() > 0.0F) {
                    hurts.now[event.getSource().is(DivergentFist.DAMAGE_TYPE) ? 1 : 0]++;
                }
            };
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDamageEvent.Post.class, ear);
            try {
                moment.accept(hurts);
            } finally {
                NeoForge.EVENT_BUS.unregister(ear);
            }
            return hurts;
        }
    }

    /** A special that can be one, and how far ahead the enemy stands. */
    private record Move(FightingStyle style, SpecialMove special, double ahead) {}

    private static final List<Move> MOVES = List.of(
        new Move(FightingStyle.DIVERGENT, SpecialMove.RETURN_BLOW, 1.0), new Move(FightingStyle.DIVERGENT, SpecialMove.FLYING_KICK, 1.0),
        new Move(FightingStyle.STEP_IN, SpecialMove.LIVER_BLOW, 1.0), new Move(FightingStyle.STEP_IN, SpecialMove.FINAL_BLOW, 1.0),
        new Move(FightingStyle.BRACED, SpecialMove.HAMMER, 1.2), new Move(FightingStyle.BRACED, SpecialMove.DROPKICK, 1.0),
        new Move(FightingStyle.FOLDING, SpecialMove.CHASE_HEADBUTT, 0.8), new Move(FightingStyle.FOLDING, SpecialMove.CHASE_ROUND, -SpecialPaths.BEHIND_THE_ENEMY));

    private static FormFight fight(GameTestHelper helper, FightingStyle style) {
        FormFight fight = new FormFight(helper, "sorcery_test_flash_blows", style);
        fight.player.setData(SorceryAttachments.CHASE, new ChaseState());
        return fight;
    }

    private static Hurts plays(FormFight fight, SpecialMove special, Mob enemy) {
        return Hurts.of(enemy, hurts -> fight.starts(special).goesOn(FormFight.TICKS + AFTERWARDS, tick -> {
            DivergentFist.tickWaiting(fight.player, fight.player.level().getGameTime());
            hurts.tickIsOver();
            // What begins by itself after it is another blow.
        }, () -> SpecialMoveGameTests.plays(fight.patch, SorcerySpecials.DROPKICK_CHASE)
            || SpecialMoveGameTests.plays(fight.patch, SorceryStyleHits.of(SorceryPlayers.get(fight.player).getFightingStyle()).combo().getFirst())));
    }

    @GameTest(template = "empty")
    public static void theEnergyOfASpecialComesOnceWithItsBlow(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Move move : MOVES) {
            FormFight fight = fight(helper, move.style()).withAFullGauge();
            Hurts hurts = plays(fight, move.special(), fight.with(EntityType.HUSK, move.ahead(), 0.0));
            fight.isOver(move.special() + ": " + hurts + ", gauge " + SorceryPlayers.get(fight.player).getFlow(), hurts.isOneBlackFlash() && fight.impacts() == 0, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** The very first one is not known before it lands, so its blow has taken Focus for a second impact already: it comes back. */
    @GameTest(template = "empty")
    public static void theFirstOneWithFocusHasNoSecondImpact(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        FormFight fight = fight(helper, FightingStyle.STEP_IN);
        fight.patch.toEpicFightMode(false);
        TestSwitch.FIRST_FLASH.flip(fight.player);
        Hurts hurts = plays(fight, SpecialMove.LIVER_BLOW, fight.with(EntityType.HUSK, 1.0, 0.0));
        fight.isOver("the first Black Flash: " + hurts, hurts.isOneBlackFlash() && fight.impacts() == 0 && fight.focus() == 1.0F, wrong);
        FormFight.done(helper, wrong);
    }
}
