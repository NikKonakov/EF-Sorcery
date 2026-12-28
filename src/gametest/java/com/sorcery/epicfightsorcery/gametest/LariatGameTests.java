package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.put;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.runway;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** The Powerhouse's lariat, his special out of a jump. The stand-in goes the way his own client would take him, and the enemies move too. */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LariatGameTests {
    private LariatGameTests() {}

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int LENGTH = 12;
    private static final int TICKS = 60;
    private static final float HEALTH = 400.0F;
    /** Blocks he goes when nobody shortens his flight, and with the step that catches him, a little less than drawn. */
    private static final double WAY_IN_THE_AIR = 3.6;
    private static final double STEP_AFTER_IT = 0.5;

    /**
     * What came of it.
     *
     * @param hits   how often each of the enemies lost health
     * @param fell   which of them turned over the arm
     * @param slid   how many blocks further ahead each of them lay at the end
     * @param down   the first tick with the floor under his feet; -1 = never
     * @param struck the tick of the first hit
     * @param went   blocks ahead at the end
     * @param died   somebody did not live through it
     */
    private record Seen(List<Integer> hits, List<Boolean> fell, List<Double> slid, boolean missed, int down, int struck, double went, boolean died) {}

    /** A husk so many blocks ahead and to the player's right, who goes nowhere by himself. */
    private record Husk(double ahead, double right, float health) {

        private Husk(double ahead, double right) {
            this(ahead, right, HEALTH);
        }

        private Mob stands(GameTestHelper helper) {
            Mob mob = put(helper, EntityType.HUSK, 0.0);
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
            mob.setHealth(health);
            mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
            mob.goalSelector.removeAllGoals(goal -> true);
            mob.targetSelector.removeAllGoals(goal -> true);
            // Yaw 0 looks along +z, and then his right is -x.
            mob.setPos(RUNWAY.add(-right, 0.0, ahead));
            mob.setOnGround(true);
            return mob;
        }
    }

    private static Seen play(GameTestHelper helper, double height, Husk... there) {
        return play(helper, height, 0, there);
    }

    /**
     * @param height of his feet above the floor when he presses the key
     * @param behind so many ticks later than on his own screen the server hears where he is
     */
    private static Seen play(GameTestHelper helper, double height, int behind, Husk... there) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_lariat", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        // Only now: the stand-in clears the place of mobs when he comes.
        List<Mob> enemies = Arrays.stream(there).map(husk -> husk.stands(helper)).toList();
        player.setPos(RUNWAY.add(0.0, height, 0.0));
        player.setYRot(0.0F);
        patch.setModelYRot(0.0F, false);
        player.setOnGround(false);
        player.resetFallDistance();
        patch.preTick();
        List<Double> stood = enemies.stream().map(Mob::getZ).toList();
        int[] hits = new int[enemies.size()];
        boolean[] fell = new boolean[enemies.size()];
        boolean missed = false;
        int down = -1;
        int struck = -1;
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        // Where he is on his own screen, tick by tick.
        List<Vec3> ways = new ArrayList<>(List.of(player.position()));
        SpecialMoves.start(patch, SpecialMove.AIR_LARIAT);
        for (int tick = 1; tick <= TICKS; tick++) {
            List<Float> health = enemies.stream().map(Mob::getHealth).toList();
            player.setPos(ways.get(Math.max(0, ways.size() - 1 - behind)));
            Vec3 seenAt = player.position();
            patch.preTick();
            player.setPos(ways.getLast());
            double before = player.getY();
            if (patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof ActionAnimation clip) {
                traveller.go(patch, clip);
            }
            // The game counts a fall on the player's own client, and he has none here.
            player.fallDistance = player.onGround() ? 0.0F : player.fallDistance + (float) Math.max(0.0, before - player.getY());
            down = down < 0 && player.getY() - RUNWAY.y < 0.01 ? tick : down;
            missed |= plays(patch, SorcerySpecials.AIR_LARIAT_MISS);
            ways.add(player.position());
            if (behind > 0) {
                player.setPos(seenAt);
            }
            SpecialMoves.tick(patch);
            for (int at = 0; at < enemies.size(); at++) {
                Mob enemy = enemies.get(at);
                if (enemy.getHealth() < health.get(at)) {
                    hits[at]++;
                    struck = struck < 0 ? tick : struck;
                }
                LivingEntityPatch<?> seen = EpicFightCapabilities.getEntityPatch(enemy, LivingEntityPatch.class);
                fell[at] |= seen != null && (plays(seen, SorcerySpecials.FLIPPED) && Stuns.isKnockedDown(enemy) || plays(seen, SorcerySpecials.DIES_FLIPPED));
                if (!enemy.isRemoved()) {
                    DropkickChaseGameTests.tick(enemy);
                }
            }
        }
        List<Integer> times = new ArrayList<>();
        List<Boolean> falls = new ArrayList<>();
        List<Double> slid = new ArrayList<>();
        boolean died = false;
        for (int at = 0; at < enemies.size(); at++) {
            times.add(hits[at]);
            falls.add(fell[at]);
            slid.add(enemies.get(at).getZ() - stood.get(at));
            died |= enemies.get(at).isDeadOrDying();
            enemies.get(at).discard();
        }
        Seen seen = new Seen(times, falls, slid, missed, down, struck, ways.getLast().z - RUNWAY.z, died);
        player.resetFallDistance();
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
        return seen;
    }

    private static void expect(List<String> wrong, String what, Seen seen, boolean asItShouldBe) {
        LOGGER.info("Lariat, {}: {}", what, seen);
        if (!asItShouldBe) {
            wrong.add(what + ": " + seen);
        }
    }

    private static void done(GameTestHelper helper, List<String> wrong) {
        runway(helper, Blocks.AIR, LENGTH, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Right after the jump, at its top and out of a fall: he meets a husk wherever that one stands, and is on his feet soon after. */
    @GameTest(template = "empty")
    public static void theArmMeetsWhoeverIsAheadFromEveryHeight(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        List<String> wrong = new ArrayList<>();
        for (double height : new double[] {0.4, 1.2, 2.5, 3.8}) {
            for (double ahead : new double[] {0.8, 1.6, 2.4, 3.6, 4.3}) {
                Seen seen = play(helper, height, new Husk(ahead, 0.0));
                expect(wrong, "from " + height + ", a husk " + ahead + " ahead", seen, seen.hits.getFirst() == 1 && seen.fell.getFirst() && !seen.missed
                    && seen.down > 0 && seen.down >= seen.struck && seen.down <= 31 && seen.went > 0.25 * WAY_IN_THE_AIR + STEP_AFTER_IT && seen.slid.getFirst() > 0.7 && seen.slid.getFirst() < 2.5);
            }
        }
        done(helper, wrong);
    }

    /**
     * The area of the arm, larger than it, because it is hard to land: a block to each side of where he aims, near and further on, and as far as the arm on
     * his own screen comes. The server hears of his way some ticks late, and that must not cost him the last block. Just outside nobody is met.
     */
    @GameTest(template = "empty")
    public static void theArmMeetsALittleBesideAndBeyondIt(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        List<String> wrong = new ArrayList<>();
        for (int behind : new int[] {1, 2}) {
            for (Husk met : List.of(new Husk(3.6, -1.0), new Husk(3.6, 1.1), new Husk(1.0, -1.0), new Husk(1.0, 1.0), new Husk(4.8, 0.0), new Husk(4.7, -0.7), new Husk(4.7, 0.7))) {
                Seen seen = play(helper, 1.2, behind, met);
                expect(wrong, behind + " ticks behind, " + met, seen, seen.hits.getFirst() == 1 && !seen.missed);
            }
            for (Husk passed : List.of(new Husk(3.6, -1.7), new Husk(3.6, 1.7), new Husk(5.6, 0.0), new Husk(-0.8, 0.0))) {
                Seen seen = play(helper, 1.2, behind, passed);
                expect(wrong, behind + " ticks behind, outside, " + passed, seen, seen.hits.getFirst() == 0 && seen.missed);
            }
        }
        done(helper, wrong);
    }

    /** Two beside each other go down, and each of them once. Not whoever stands a good block to his left, and nobody behind him. */
    @GameTest(template = "empty")
    public static void everybodyInFrontOfHimGoesDown(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        List<String> wrong = new ArrayList<>();
        Seen seen = play(helper, 1.2, new Husk(3.6, 0.0), new Husk(3.7, 0.8), new Husk(3.6, -1.5), new Husk(-1.0, 0.0));
        expect(wrong, "two in front, one far to his left, one behind", seen, seen.hits.equals(List.of(1, 1, 0, 0)) && seen.fell.equals(List.of(true, true, false, false)));
        done(helper, wrong);
    }

    /** With nobody there he flies four blocks and goes down on one knee; and whoever it kills turns over the arm too. */
    @GameTest(template = "empty")
    public static void aMissTakesHimToHisKneeAndADeadOneTurnsOverToo(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        List<String> wrong = new ArrayList<>();
        Seen alone = play(helper, 1.2);
        expect(wrong, "nobody there", alone, alone.missed && alone.went > 3.9 && alone.went < 4.9 && alone.down > 0);
        Seen killed = play(helper, 1.2, new Husk(2.0, 0.0, 1.0F));
        expect(wrong, "a weak husk", killed, killed.died && killed.fell.getFirst() && !killed.missed);
        done(helper, wrong);
    }

    /** Out of a jump the key gives the lariat, and after half a second of falling the elbow. */
    @GameTest(template = "empty")
    public static void afterALongFallTheKeyGivesTheElbow(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_lariat_key", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        player.setPos(new Vec3(player.getX(), player.getY() + 3.0, player.getZ()));
        player.setOnGround(false);
        player.fallDistance = 3.9F;
        Optional<SpecialMove> before = SpecialPress.moveNow(patch);
        player.fallDistance = 4.0F;
        Optional<SpecialMove> after = SpecialPress.moveNow(patch);
        player.resetFallDistance();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(before.equals(Optional.of(SpecialMove.AIR_LARIAT)) && after.equals(Optional.of(SpecialMove.ELBOW_DROP)),
            "before four blocks " + before + ", after them " + after);
        helper.succeed();
    }
}
