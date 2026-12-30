package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.play;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;
import static com.sorcery.epicfightsorcery.gametest.StrengthenedGameTests.leave;
import static com.sorcery.epicfightsorcery.gametest.StrengthenedGameTests.tough;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What the Brawler's specials become with Focus at Mastery: the new part comes, the Focus goes into it, and where it cannot come nothing is taken. The two
 * that go on with a series, Liver Blow and Rising Knee, are in {@link CartwheelGameTests}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BrawlerFormGameTests {
    private BrawlerFormGameTests() {}

    private static final float CLOSE = 0.002F;
    private static final int LONG = 16;

    private static ServerPlayer ready(GameTestHelper helper, String name) {
        return StrengthenedGameTests.ready(helper, name, FightingStyle.STEP_IN);
    }

    // =====================================================================
    // Final Blow
    // =====================================================================

    /**
     * He whom the fist has met folds and never falls. As late as a second impact it hurts him once more and fells the one behind him, who gets his share;
     * whoever stands far beside that line is not touched.
     */
    @GameTest(template = "empty")
    public static void theFinalBlowBurstsThroughHim(GameTestHelper helper) {
        ServerPlayer player = ready(helper, "sorcery_test_burst");
        Mob met = tough(helper, EntityType.HUSK, 1.2, 0.0);
        Mob behind = tough(helper, EntityType.HUSK, 3.4, 0.4);
        Mob beside = tough(helper, EntityType.HUSK, 2.4, 3.0);
        int[] ticks = {0, 0, 0};
        float[] afterTheFist = {0.0F};
        boolean[] fell = {false, false};
        play(patchOf(helper, player), SpecialMove.FINAL_BLOW, time -> {
            ticks[0]++;
            if (ticks[1] == 0 && met.getHealth() < 400.0F) {
                ticks[1] = ticks[0];
                afterTheFist[0] = met.getHealth();
            } else if (ticks[1] > 0 && ticks[2] == 0 && met.getHealth() < afterTheFist[0]) {
                ticks[2] = ticks[0];
                fell[1] = Stuns.isKnockedDown(behind);
            }
            fell[0] |= Stuns.isKnockedDown(met);
        });
        float metLost = afterTheFist[0] - met.getHealth();
        float behindLost = 400.0F - behind.getHealth();
        float besideLost = 400.0F - beside.getHealth();
        float share = (float) SorceryConfig.BALANCE.damage(DamageKey.BURST_OTHERS_SHARE);
        float focus = SorceryPlayers.get(player).getFocus();
        int impacts = DivergentFist.waiting(player);
        leave(player, met, behind, beside);
        helper.assertTrue(ticks[1] > 0 && Math.abs(ticks[2] - ticks[1] - SorceryConfig.DIVERGENT.delaySeconds.get() * 20.0) <= 2.0,
            "the fist met him at tick " + ticks[1] + ", the burst came at " + ticks[2]);
        helper.assertTrue(!fell[0] && fell[1], "he fell " + fell[0] + ", the one behind him " + fell[1]);
        helper.assertTrue(behindLost > 0.0F && Math.abs(behindLost - share * metLost) < 0.05F && besideLost == 0.0F,
            "he lost " + metLost + ", the one behind " + behindLost + ", the one beside " + besideLost);
        helper.assertTrue(TestPlayers.paid(focus, 4) && impacts == 0, "Focus " + focus + ", late impacts on top " + impacts);
        helper.succeed();
    }

    /** He is gone before the burst: with somebody behind him it still comes, with nobody the Focus comes back. */
    @GameTest(template = "empty")
    public static void withNobodyLeftTheBurstGivesTheFocusBack(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean another : new boolean[] {false, true}) {
            ServerPlayer player = ready(helper, "sorcery_test_burst_nobody");
            Mob met = tough(helper, EntityType.HUSK, 1.2, 0.0);
            Mob behind = another ? tough(helper, EntityType.HUSK, 3.0, 0.0) : null;
            play(patchOf(helper, player), SpecialMove.FINAL_BLOW, time -> {
                if (met.getHealth() < 400.0F) {
                    met.discard();
                }
            });
            float focus = SorceryPlayers.get(player).getFocus();
            boolean hurt = behind != null && behind.getHealth() < 400.0F;
            if (hurt != another || (another ? !TestPlayers.paid(focus, 4) : focus < 1.0F - CLOSE)) {
                wrong.add("another one behind him " + another + ": hurt " + hurt + ", Focus " + focus);
            }
            leave(player);
            if (behind != null) {
                behind.discard();
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** With a full gauge the fist is the Black Flash: no burst follows it, nobody behind him is hurt, and the Focus stays. */
    @GameTest(template = "empty")
    public static void withAFullGaugeTheFinalBlowIsTheBlackFlash(GameTestHelper helper) {
        ServerPlayer player = ready(helper, "sorcery_test_final_flash");
        SorceryPlayers.get(player).setStyleStep(StyleStep.BLACK_FLASH);
        ServerPlayerPatch patch = patchOf(helper, player);
        patch.toEpicFightMode(false);
        FlashGauge.forget(player);
        SorceryPlayers.get(player).setFlow(1.0F);
        FlashGauge.tick(player);
        FlashGauge.tick(player);
        Mob met = tough(helper, EntityType.HUSK, 1.2, 0.0);
        Mob behind = tough(helper, EntityType.HUSK, 3.4, 0.4);
        int[] blows = {0};
        float[] health = {400.0F};
        play(patch, SpecialMove.FINAL_BLOW, time -> {
            if (met.getHealth() < health[0]) {
                health[0] = met.getHealth();
                blows[0]++;
            }
        });
        boolean marked = met.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
        float focus = SorceryPlayers.get(player).getFocus();
        float behindLost = 400.0F - behind.getHealth();
        int impacts = DivergentFist.waiting(player);
        patch.toVanillaMode(false);
        FlashGauge.forget(player);
        leave(player, met, behind);
        helper.assertTrue(marked && blows[0] == 1 && focus > 1.0F - CLOSE && behindLost == 0.0F && impacts == 0, "a Black Flash " + marked + ", " + blows[0]
            + " blows, Focus " + focus + ", the one behind lost " + behindLost + ", late impacts " + impacts);
        helper.succeed();
    }

    /** Nothing folds or lifts a golem: the ordinary special and the late second impact. */
    @GameTest(template = "empty")
    public static void againstAGolemTheLateImpactComes(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.FINAL_BLOW, SpecialMove.RISING_UPPERCUT, SpecialMove.KNEE_UP)) {
            ServerPlayer player = ready(helper, "sorcery_test_golem_brawler");
            Mob golem = tough(helper, EntityType.IRON_GOLEM, 1.3, 0.0);
            play(patchOf(helper, player), move, time -> { });
            if (DivergentFist.waiting(player) != 1 || !TestPlayers.paid(SorceryPlayers.get(player).getFocus(), 1)) {
                wrong.add(move.id() + ": " + DivergentFist.waiting(player) + " late impacts, Focus " + SorceryPlayers.get(player).getFocus());
            }
            leave(player, golem);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // Rising Uppercut and Air Kick: both of them move
    // =====================================================================

    /** What came of one of them, played with the ways of both fighters. @param down the second blow has felled him @param gone nothing is left of him */
    /**
     * @param height blocks by which the player stands higher in the end
     * @param climbs how high a step he can walk up then
     */
    private record Seen(int blows, boolean second, boolean down, float focus, int impacts, boolean gone, double height, float climbs) {}

    /**
     * @param next the clip of the new part
     * @param late Focus is pressed only when the first blow has landed
     * @param from blocks over the floor in which he begins
     */
    private static Seen onTheRunway(GameTestHelper helper, SpecialMove move, AnimationAccessor<SpecialAnimation> first, AnimationAccessor<SpecialAnimation> next,
                                    boolean late, double from, EntityType<? extends Mob> type) {
        return onTheRunway(helper, move, first, next, late, from, type, mob -> { });
    }

    private static Seen onTheRunway(GameTestHelper helper, SpecialMove move, AnimationAccessor<SpecialAnimation> first, AnimationAccessor<SpecialAnimation> next,
                                    boolean late, double from, EntityType<? extends Mob> type, Consumer<Mob> before) {
        return onTheRunway(helper, move, first, next, late, from, type, before, mob -> { });
    }

    /**
     * @param before what is done to the enemy before anything begins
     * @param struck what is done to him once the first blow has met him
     */
    private static Seen onTheRunway(GameTestHelper helper, SpecialMove move, AnimationAccessor<SpecialAnimation> first, AnimationAccessor<SpecialAnimation> next,
                                    boolean late, double from, EntityType<? extends Mob> type, Consumer<Mob> before, Consumer<Mob> struck) {
        ServerPlayer player = ready(helper, "sorcery_test_" + move.id() + "_focus");
        ServerPlayerPatch patch = patchOf(helper, player);
        if (late) {
            TestPlayers.letTheEnergyKeyGo(player);
        }
        player.setPos(RUNWAY.add(0.0, from, 0.0));
        player.setOnGround(from == 0.0);
        Mob mob = tough(helper, type, 0.0, 0.0);
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.targetSelector.removeAllGoals(goal -> true);
        before.accept(mob);
        mob.setPos(RUNWAY.add(0.0, 0.0, 1.1));
        mob.setOnGround(true);
        // Only the blows are to be counted, and not the fall after them.
        mob.getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(20.0);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        int[] blows = {0};
        float[] health = {mob.getHealth()};
        boolean[] second = {false};
        boolean[] down = {false};
        SpecialMoveGameTests.withItsWay(first, () -> SpecialMoveGameTests.withItsWay(next, () -> {
            patch.preTick();
            SpecialMoves.start(patch, move);
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
                patch.preTick();
                for (AnimationAccessor<SpecialAnimation> clip : List.of(first, next)) {
                    if (plays(patch, clip)) {
                        traveller.go(patch, clip.get());
                        break;
                    }
                }
                player.setOnGround(!player.level().noCollision(player, player.getBoundingBox().move(0.0, -0.05, 0.0)));
                SpecialMoves.tick(patch);
                second[0] |= plays(patch, next);
                if (mob.getHealth() < health[0]) {
                    blows[0]++;
                    health[0] = mob.getHealth();
                    if (blows[0] == 1) {
                        struck.accept(mob);
                    }
                }
                if (late && blows[0] > 0) {
                    FocusCharge.setKeyHeld(player, true);
                }
                down[0] |= blows[0] > 1 && Stuns.isKnockedDown(mob);
                if (!mob.isRemoved()) {
                    DropkickChaseGameTests.tick(mob);
                }
            }
            return null;
        }));
        Seen seen = new Seen(blows[0], second[0], down[0], SorceryPlayers.get(player).getFocus(), DivergentFist.waiting(player), mob.isRemoved(),
            player.getY() - RUNWAY.y, player.maxUpStep());
        leave(player, mob);
        return seen;
    }

    /** Both are in the air, and the kick comes by itself. Under a low ceiling the ordinary uppercut comes and sends its late impact. */
    @GameTest(template = "empty")
    public static void theKickFollowsAtTheTopOfTheUppercut(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        for (boolean late : new boolean[] {false, true}) {
            Seen seen = onTheRunway(helper, SpecialMove.RISING_UPPERCUT, SorcerySpecials.RISING_UPPERCUT, SorcerySpecials.AIR_KICK, late, 0.0, EntityType.HUSK);
            if (seen.blows() != 2 || !seen.second() || !TestPlayers.paid(seen.focus(), late ? 3 : 2) || seen.impacts() != 0) {
                wrong.add("late " + late + ": " + seen);
            }
        }
        ceiling(helper, Blocks.STONE);
        Seen low = onTheRunway(helper, SpecialMove.RISING_UPPERCUT, SorcerySpecials.RISING_UPPERCUT, SorcerySpecials.AIR_KICK, false, 0.0, EntityType.HUSK);
        ceiling(helper, Blocks.AIR);
        if (low.blows() != 1 || low.second() || !TestPlayers.paid(low.focus(), 1) || low.impacts() != 1) {
            wrong.add("under a ceiling: " + low);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LONG, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A slime has no flinch and flies all the same: the kick meets it in the air, whatever its size, also with a late press. */
    @GameTest(template = "empty")
    public static void theKickFollowsASlimeToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        for (int size : new int[] {1, 4}) {
            for (boolean late : new boolean[] {false, true}) {
                Seen seen = onTheRunway(helper, SpecialMove.RISING_UPPERCUT, SorcerySpecials.RISING_UPPERCUT, SorcerySpecials.AIR_KICK, late, 0.0, EntityType.SLIME, mob -> {
                    ((Slime) mob).setSize(size, false);
                    // Epic Fight weighs a slime by its health: with more it would be too heavy to fly.
                    mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20.0);
                    mob.setHealth(20.0F);
                    mob.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2000, 3));
                });
                if (seen.blows() != 2 || !seen.second() || !TestPlayers.paid(seen.focus(), late ? 3 : 2) || seen.impacts() != 0 || seen.gone()) {
                    wrong.add("size " + size + ", late " + late + ": " + seen);
                }
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LONG, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The uppercut alone would kill it. It lives until the kick, and that leaves nothing of it. */
    @GameTest(template = "empty")
    public static void aTinyMobIsTornByTheKick(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        for (int size : new int[] {0, 1, 2}) {
            Seen seen = onTheRunway(helper, SpecialMove.RISING_UPPERCUT, SorcerySpecials.RISING_UPPERCUT, SorcerySpecials.AIR_KICK, false, 0.0,
                size == 0 ? EntityType.CHICKEN : EntityType.SLIME, mob -> tiny(mob, size));
            if (seen.blows() != 2 || !seen.second() || !seen.gone() || !TestPlayers.paid(seen.focus(), 2)) {
                wrong.add((size == 0 ? "a chicken" : "a slime of size " + size) + ": " + seen);
            }
            noSlimes(helper, RUNWAY);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LONG, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A tiny one stands in front of somebody bigger: the fist tears it, and the uppercut with its kick is for the other one. */
    @GameTest(template = "empty")
    public static void theUppercutIsNotSpentOnATinyMob(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        List<Mob> small = new ArrayList<>();
        Seen seen = onTheRunway(helper, SpecialMove.RISING_UPPERCUT, SorcerySpecials.RISING_UPPERCUT, SorcerySpecials.AIR_KICK, false, 0.0, EntityType.HUSK, mob -> {
            Mob slime = SpecialMoveGameTests.put(helper, EntityType.SLIME, 0.7);
            tiny(slime, 1);
            slime.setPos(RUNWAY.add(0.0, 0.0, 0.7));
            small.add(slime);
        });
        boolean torn = small.getFirst().isRemoved() && small.getFirst().isDeadOrDying();
        noSlimes(helper, RUNWAY);
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LONG, null);
        helper.assertTrue(torn && seen.blows() == 2 && seen.second() && TestPlayers.paid(seen.focus(), 2) && seen.impacts() == 0, "the tiny one torn " + torn + "; the other one: " + seen);
        helper.succeed();
    }

    /** It hangs on the fist until the burst, which tears it and fells the one behind. */
    @GameTest(template = "empty")
    public static void theBurstTearsATinyMobAndGoesOn(GameTestHelper helper) {
        ServerPlayer player = ready(helper, "sorcery_test_torn");
        Mob met = SpecialMoveGameTests.put(helper, EntityType.SLIME, 1.2);
        tiny(met, 2);
        Mob behind = tough(helper, EntityType.HUSK, 3.4, 0.4);
        int[] ticks = {0, 0, 0};
        boolean[] fell = {false};
        play(patchOf(helper, player), SpecialMove.FINAL_BLOW, time -> {
            ticks[0]++;
            ticks[1] = ticks[1] == 0 && met.getHealth() < 4.0F ? ticks[0] : ticks[1];
            ticks[2] = ticks[2] == 0 && met.isDeadOrDying() ? ticks[0] : ticks[2];
            fell[0] |= Stuns.isKnockedDown(behind);
        });
        boolean waited = Math.abs(ticks[2] - ticks[1] - SorceryConfig.DIVERGENT.delaySeconds.get() * 20.0) <= 2.0;
        float focus = SorceryPlayers.get(player).getFocus();
        boolean gone = met.isRemoved();
        leave(player, met, behind);
        noSlimes(helper, SpecialMoveGameTests.FIELD);
        helper.assertTrue(ticks[1] != 0 && waited && gone && fell[0] && TestPlayers.paid(focus, 4),
            "the fist at tick " + ticks[1] + ", its death at " + ticks[2] + ", gone " + gone + ", the one behind fell " + fell[0] + ", Focus " + focus);
        helper.succeed();
    }

    /** @param size of a slime; 0 for a mob that is tiny by itself, whose health {@code tough} has raised */
    private static void tiny(Mob mob, int size) {
        if (mob instanceof Slime slime) {
            slime.setSize(size, true);
        } else {
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(4.0);
            mob.setHealth(4.0F);
        }
        mob.setYRot(180.0F);
        mob.setOnGround(true);
    }

    /** The stand-in with whom {@link #onTheRunway} plays the uppercut. */
    private static void noSlimes(GameTestHelper helper, Vec3 place) {
        helper.getLevel().getEntitiesOfClass(Slime.class, new AABB(BlockPos.containing(place)).inflate(30.0)).forEach(Slime::discard);
    }

    /** Three blocks over the floor of the runway: room to stand, and no room to rise. */
    private static void ceiling(GameTestHelper helper, Block block) {
        BlockPos start = BlockPos.containing(RUNWAY).above(3);
        for (BlockPos place : BlockPos.betweenClosed(start.offset(-2, 0, -2), start.offset(2, 0, 4))) {
            helper.getLevel().setBlockAndUpdate(place, block.defaultBlockState());
        }
    }

    /** Out of a jump: the kick, the landing, the lunge, and both fists meet him, also a child, whom an ordinary kick takes further than any lunge goes; a golem too, who has not moved. Whoever has flown too far is left alone. */
    @GameTest(template = "empty")
    public static void heLungesAfterWhomTheAirKickHasSentOff(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        for (EntityType<? extends Mob> type : List.of(EntityType.HUSK, EntityType.IRON_GOLEM)) {
            for (boolean late : new boolean[] {false, true}) {
                Seen seen = onTheRunway(helper, SpecialMove.AIR_KICK, SorcerySpecials.AIR_KICK, SorcerySpecials.AIR_KICK_LUNGE, late, 1.0, type);
                if (seen.blows() != 2 || !seen.second() || !TestPlayers.paid(seen.focus(), late ? 3 : 2) || seen.impacts() != 0 || seen.down() != (type == EntityType.HUSK)) {
                    wrong.add(String.format(Locale.ROOT, "%s, late %s: %s", type, late, seen));
                }
            }
        }
        for (boolean late : new boolean[] {false, true}) {
            Seen child = onTheRunway(helper, SpecialMove.AIR_KICK, SorcerySpecials.AIR_KICK, SorcerySpecials.AIR_KICK_LUNGE, late, 1.0, EntityType.HUSK, mob -> mob.setBaby(true));
            if (child.blows() != 2 || !child.second() || !TestPlayers.paid(child.focus(), late ? 3 : 2)) {
                wrong.add("a child, late " + late + ": " + child);
            }
        }
        double before = SorceryConfig.STRENGTHENED.lungeBlocks.get();
        SorceryConfig.STRENGTHENED.lungeBlocks.set(1.0);
        try {
            Seen far = onTheRunway(helper, SpecialMove.AIR_KICK, SorcerySpecials.AIR_KICK, SorcerySpecials.AIR_KICK_LUNGE, false, 1.0, EntityType.HUSK);
            if (far.blows() != 1 || far.second() || far.focus() < 1.0F - CLOSE || far.impacts() != 0) {
                wrong.add("too far away: " + far);
            }
        } finally {
            SorceryConfig.STRENGTHENED.lungeBlocks.set(before);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LONG, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The floor of the runway from three blocks ahead on, so many blocks higher. */
    private static void step(GameTestHelper helper, Block block, int high) {
        BlockPos start = BlockPos.containing(RUNWAY);
        for (BlockPos place : BlockPos.betweenClosed(start.offset(-2, 0, 3), start.offset(2, high - 1, LONG))) {
            helper.getLevel().setBlockAndUpdate(place, block.defaultBlockState());
        }
    }

    /** The enemy has come down on a step. Up to two blocks the Brawler goes up after him, a higher one ends it; and his own step is as low as before when it is over. */
    @GameTest(template = "empty")
    public static void theLungeGoesUpAStep(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (int high = 1; high <= 3; high++) {
            int onIt = high;
            SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
            step(helper, Blocks.STONE, high);
            Seen seen = onTheRunway(helper, SpecialMove.AIR_KICK, SorcerySpecials.AIR_KICK, SorcerySpecials.AIR_KICK_LUNGE, false, 1.0, EntityType.HUSK, mob -> { },
                mob -> {
                    // The kick still sends him about four blocks on from here, far enough from the edge to be seen from below.
                    mob.setPos(RUNWAY.add(0.0, onIt, 2.9));
                    mob.setDeltaMovement(Vec3.ZERO);
                });
            step(helper, Blocks.AIR, high);
            boolean right = high <= 2 ? seen.blows() == 2 && seen.second() && seen.height() > high - 0.1 && TestPlayers.paid(seen.focus(), 2)
                : seen.blows() == 1 && !seen.second() && seen.height() < 0.1 && seen.focus() > 1.0F - CLOSE;
            if (!right || seen.climbs() > 1.0F) {
                wrong.add(high + " blocks: " + seen);
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LONG, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Three blows out of the knee, also when Focus is pressed only after it, and he keeps his feet. A golem has the knee alone, and a late press takes nothing then. */
    @GameTest(template = "empty")
    public static void threeBlowsFollowTheKnee(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LONG, null);
        for (boolean late : new boolean[] {false, true}) {
            Seen seen = onTheRunway(helper, SpecialMove.KNEE_UP, SorcerySpecials.KNEE_UP, SorcerySpecials.KNEE_BLOWS, late, 0.0, EntityType.HUSK);
            if (seen.blows() != 4 || !seen.second() || seen.down() || !TestPlayers.paid(seen.focus(), late ? 3 : 2) || seen.impacts() != 0) {
                wrong.add("late " + late + ": " + seen);
            }
        }
        Seen golem = onTheRunway(helper, SpecialMove.KNEE_UP, SorcerySpecials.KNEE_UP, SorcerySpecials.KNEE_BLOWS, true, 0.0, EntityType.IRON_GOLEM);
        if (golem.blows() != 1 || golem.second() || golem.focus() < 1.0F - CLOSE || golem.impacts() != 0) {
            wrong.add("a golem, late: " + golem);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LONG, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void withNobodyThereNothingIsTaken(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.FINAL_BLOW, SpecialMove.KNEE_UP, SpecialMove.RISING_UPPERCUT, SpecialMove.LIVER_BLOW, SpecialMove.AIR_KICK)) {
            ServerPlayer player = ready(helper, "sorcery_test_brawler_nobody");
            boolean[] began = {false};
            play(patchOf(helper, player), move, time -> began[0] |= SpecialMoves.moveRunning(player).equals(Optional.of(move)));
            if (!began[0] || SorceryPlayers.get(player).getFocus() < 1.0F - CLOSE || DivergentFist.waiting(player) != 0) {
                wrong.add(move.id() + ": began " + began[0] + ", Focus " + SorceryPlayers.get(player).getFocus());
            }
            leave(player);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
