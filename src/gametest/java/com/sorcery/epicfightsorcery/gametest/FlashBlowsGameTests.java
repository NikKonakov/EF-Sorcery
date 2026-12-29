package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.StrengthenedRules;
import com.sorcery.epicfightsorcery.combat.special.WhenFocusCounts;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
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
    /** Seconds in a stance, while it listens. */
    private static final float WAITS = 0.60F;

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
        return plays(fight, special, enemy, () -> {});
    }

    private static Hurts plays(FormFight fight, SpecialMove special, Mob enemy, Runnable eachTick) {
        return Hurts.of(enemy, hurts -> fight.starts(special).goesOn(FormFight.TICKS + AFTERWARDS, tick -> {
            DivergentFist.tickWaiting(fight.player, fight.player.level().getGameTime());
            hurts.tickIsOver();
            eachTick.run();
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

    /**
     * Without Focus a full gauge gives the plain special, which has no energy, and the gauge stays full. With the switch of the test menu off the gauge
     * alone is enough, as it once was.
     */
    @GameTest(template = "empty")
    public static void withoutFocusItIsThePlainSpecialAndTheGaugeStaysFull(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Move move : MOVES) {
            for (boolean asked : new boolean[] {true, false}) {
                FormFight fight = fight(helper, move.style()).withAFullGauge();
                SorceryPlayers.get(fight.player).setFocus(0.0F);
                if (!asked) {
                    TestSwitch.FLASH_FOCUS.flip(fight.player);
                }
                Mob husk = fight.with(EntityType.HUSK, move.ahead(), 0.0);
                Hurts hurts = plays(fight, move.special(), husk);
                float gauge = SorceryPlayers.get(fight.player).getFlow();
                if (!asked) {
                    TestSwitch.FLASH_FOCUS.flip(fight.player);
                }
                boolean plain = hurts.energies() == 0 && husk.getHealth() < husk.getMaxHealth() && gauge >= 1.0F && !husk.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
                fight.isOver(move.special() + ", Focus asked for " + asked + ": " + hurts + ", gauge " + gauge, asked ? plain : hurts.isOneBlackFlash() && gauge < 0.5F, wrong);
            }
        }
        FormFight.done(helper, wrong);
    }

    /** The answer to a blow he has waited for is one without Focus too: Base's stance, the Brawler's and the Powerhouse's. The energy comes with its last blow. */
    @GameTest(template = "empty")
    public static void theAnswerOutOfAStanceNeedsNoFocus(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Map<FightingStyle, SpecialMove> stances = Map.of(FightingStyle.DIVERGENT, SpecialMove.ANSWER_STANCE, FightingStyle.STEP_IN, SpecialMove.COUNTER_BARRAGE,
            FightingStyle.BRACED, SpecialMove.BRACE_ANSWER);
        stances.forEach((style, stance) -> {
            FormFight fight = fight(helper, style).withAFullGauge();
            // A stand-in cannot be hurt for real, but what is asked before the damage is asked all the same.
            fight.player.getAbilities().invulnerable = false;
            SorceryPlayers.get(fight.player).setFocus(0.0F);
            Mob husk = fight.with(EntityType.HUSK, 1.2, 0.0);
            boolean[] struck = {false};
            Hurts hurts = plays(fight, stance, husk, () -> {
                if (!struck[0] && CounterGameTests.timeIn(fight.patch) >= WAITS) {
                    struck[0] = true;
                    CounterGameTests.hits(fight.patch, husk);
                }
            });
            float gauge = SorceryPlayers.get(fight.player).getFlow();
            fight.isOver(stance + ": " + hurts + ", gauge " + gauge, struck[0] && hurts.isOneBlackFlash() && gauge < 0.5F && fight.impacts() == 0, wrong);
        });
        FormFight.done(helper, wrong);
    }

    /** The energy key pressed together with the special: the Focus comes a moment later ({@code strengthened.focusWindUpSeconds}), and each of them still waits longer with its blow. */
    @GameTest(template = "empty")
    public static void focusPressedWithTheSpecialIsThereBeforeItsBlow(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Move move : MOVES) {
            FormFight fight = fight(helper, move.style()).withAFullGauge();
            TestPlayers.letTheEnergyKeyGo(fight.player);
            SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.25);
            FocusCharge.setKeyHeld(fight.player, true);
            Hurts hurts = plays(fight, move.special(), fight.with(EntityType.HUSK, move.ahead(), 0.0));
            SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
            fight.isOver(move.special() + ": " + hurts + ", gauge " + SorceryPlayers.get(fight.player).getFlow(), hurts.isOneBlackFlash() && fight.impacts() == 0 && fight.focus() == 1.0F, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /**
     * Focus pressed before the blow makes it a Black Flash. Pressed when it has landed it brings the second hook, and with the switch of the test menu off that
     * is none. How it is with the switch on, {@code CartwheelGameTests} shows, where he goes round the enemy.
     */
    @GameTest(template = "empty")
    public static void focusPressedAfterTheBlowBringsNoBlackFlash(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean after : new boolean[] {false, true}) {
            FormFight fight = fight(helper, FightingStyle.STEP_IN).withAFullGauge();
            TestPlayers.letTheEnergyKeyGo(fight.player);
            TestSwitch.SECOND_HOOK.flip(fight.player);
            Mob husk = fight.with(EntityType.HUSK, 1.0, 0.0);
            boolean[] pressed = {false};
            fight.starts(SpecialMove.LIVER_BLOW).goesOn(FormFight.TICKS, tick -> {
                if (!pressed[0] && (after ? husk.getHealth() < husk.getMaxHealth() : tick == 2)) {
                    pressed[0] = true;
                    FocusCharge.setKeyHeld(fight.player, true);
                }
            });
            TestSwitch.SECOND_HOOK.flip(fight.player);
            float gauge = SorceryPlayers.get(fight.player).getFlow();
            boolean marked = husk.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
            boolean right = after ? !marked && gauge >= 1.0F && fight.focus() < 0.999F : marked && gauge < 0.5F && fight.focus() == 1.0F;
            fight.isOver("pressed after the blow " + after + ": a Black Flash " + marked + ", gauge " + gauge, pressed[0] && right, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /**
     * The Focus needs a quarter of a second to come. In a move that takes it until its blow lands, a press in that last quarter counts for the Black Flash
     * all the same, up to the tick before the blow. In the tick after it there is none.
     */
    @GameTest(template = "empty")
    public static void focusPressedJustBeforeTheBlowIsNotTooLateForTheBlackFlash(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        int asked = 0;
        try {
            for (Move move : MOVES) {
                if (WhenFocusCounts.kindOf(move.special()) == StrengthenedRules.Kind.SLOW) {
                    continue;
                }
                asked++;
                int lands = flashesAt(helper, move, 1, wrong);
                if (lands < 3) {
                    wrong.add(move.special() + ": pressed at its beginning it lands in tick " + lands);
                    continue;
                }
                for (int before = Math.min(LAST_QUARTER, lands - 1); before >= 2; before--) {
                    if (flashesAt(helper, move, lands - before, wrong) == 0) {
                        wrong.add(move.special() + ", pressed " + before + " ticks before its blow in tick " + lands + ": no Black Flash");
                    }
                }
                int after = flashesAt(helper, move, lands, wrong);
                if (after != 0) {
                    wrong.add(move.special() + ", pressed after its blow: a Black Flash in tick " + after);
                }
            }
        } finally {
            SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
        }
        // Return Blow, Liver Blow, Hammer, Headbutt and Roundhouse take Focus until their blow, however long they are wound up.
        if (asked < 5) {
            wrong.add("only " + asked + " specials take Focus until their blow");
        }
        FormFight.done(helper, wrong);
    }

    /** Ticks: a little more than the Focus needs to come. */
    private static final int LAST_QUARTER = 6;

    /** The energy key goes down at the end of this tick of the special. @return the tick in which it is a Black Flash; 0 when it is none, and then the gauge has to be full still */
    private static int flashesAt(GameTestHelper helper, Move move, int pressedIn, List<String> wrong) {
        FormFight fight = fight(helper, move.style()).withAFullGauge();
        TestPlayers.asShipped(fight.player);
        TestPlayers.letTheEnergyKeyGo(fight.player);
        // This is about the first blow of each.
        TestSwitch.SECOND_HOOK.flip(fight.player);
        Mob husk = fight.with(EntityType.HUSK, move.ahead(), 0.0);
        int[] flash = {0};
        fight.starts(move.special()).goesOn(FormFight.TICKS, tick -> {
            if (tick == pressedIn) {
                FocusCharge.setKeyHeld(fight.player, true);
            }
            if (flash[0] == 0 && SorceryPlayers.get(fight.player).getFlow() < 0.5F) {
                flash[0] = tick;
            }
        });
        TestSwitch.SECOND_HOOK.flip(fight.player);
        float gauge = SorceryPlayers.get(fight.player).getFlow();
        boolean marked = husk.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
        // A Black Flash leaves the Focus alone.
        fight.isOver(move.special() + ", pressed in tick " + pressedIn + ": a Black Flash in tick " + flash[0] + ", marked " + marked + ", gauge " + gauge,
            flash[0] == 0 ? !marked && gauge >= 1.0F : marked && fight.focus() == 1.0F, wrong);
        return flash[0];
    }

    /** The very first one is not known before it lands, so its blow may have taken Focus for a second impact already: it comes back. A golem, whom no new part holds, is the one with whom it is so. */
    @GameTest(template = "empty")
    public static void theFirstOneWithFocusHasNoSecondImpact(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (EntityType<? extends Mob> type : List.of(EntityType.HUSK, EntityType.IRON_GOLEM)) {
            for (SpecialMove special : List.of(SpecialMove.LIVER_BLOW, SpecialMove.FINAL_BLOW)) {
                FormFight fight = fight(helper, FightingStyle.STEP_IN);
                fight.patch.toEpicFightMode(false);
                TestSwitch.FIRST_FLASH.flip(fight.player);
                Hurts hurts = plays(fight, special, fight.with(type, 1.0, 0.0));
                fight.isOver(special + " at " + type.toShortString() + ", the first Black Flash: " + hurts + ", focus " + fight.focus(),
                    hurts.isOneBlackFlash() && fight.impacts() == 0 && fight.focus() == 1.0F, wrong);
            }
        }
        FormFight.done(helper, wrong);
    }
}
