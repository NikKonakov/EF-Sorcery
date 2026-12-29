package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.rules.Airborne;
import com.sorcery.epicfightsorcery.combat.rules.AirborneState;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The author: "When the player is struck and thrown back, he did not start a jump, but the attack out of a jump is used."
 * Whoever a blow threw off the floor strikes from the ground until he lands ({@link Airborne}); whoever left it by himself
 * strikes out of the air, as before.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "throwngametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class ThrownGameTests {
    private ThrownGameTests() {}

    private static final double FLOOR = 100.0;
    /** How high a blow or a jump has him after its first tick. */
    private static final double UP = 0.42;
    /** Long enough for Epic Fight to call it a run. */
    private static final int RUNS = 12;

    private static ServerPlayerPatch fighter(GameTestHelper helper, FightingStyle style) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_thrown");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        SorceryPlayers.get(player).setStyleStep(StyleStep.ECHO); // At Lag, Base has no special from standing.
        data.setFightingStyle(style);
        player.moveTo(8.5, FLOOR, 8.5, 0.0F, 0.0F);
        player.setSprinting(false);
        player.setDeltaMovement(Vec3.ZERO);
        player.setData(SorceryAttachments.AIRBORNE, new AirborneState());
        player.hurtTime = 0;
        player.setOnGround(true);
        // A stand-in has no ticks of its own, so he is looked at here.
        Airborne.isThrown(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        SkillContainer punches = patch.getSkill(SkillSlots.COMBO_ATTACKS);
        if (punches.getSkill() == null) {
            punches.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
        }
        // Each case begins a series of its own.
        punches.getDataManager().setData(EpicFightSkillDataKeys.COMBO_COUNTER, 0);
        patch.toEpicFightMode(false);
        patch.playAnimationInstantly(Animations.BIPED_IDLE);
        patch.preTick();
        return patch;
    }

    /** Red from this blow: the same call by which a client learns that it was struck. A stand-in cannot be hurt. */
    private static void struck(ServerPlayer player, DamageSource blow) {
        player.handleDamageEvent(blow);
    }

    private static void leavesTheFloor(ServerPlayer player, double by) {
        player.setPos(player.getX(), player.getY() + by, player.getZ());
        player.setOnGround(false);
        Airborne.isThrown(player);
    }

    private static void lands(ServerPlayer player) {
        player.setPos(player.getX(), FLOOR, player.getZ());
        player.setOnGround(true);
        Airborne.isThrown(player);
    }

    /** What comes of a click, and what the special key would give, each written down when it is not as it should be. */
    private static void expect(ServerPlayerPatch patch, FightingStyle style, boolean fromTheGround, String when, List<String> wrong) {
        SorceryStyleHits.Hits hits = SorceryStyleHits.of(style);
        SpecialMove special = SpecialPress.moveNow(patch).orElse(null);
        SpecialMove right = SpecialRules.pick(style, fromTheGround ? Situation.STANDING : Situation.AIR).orElse(null);
        if (special != right) {
            wrong.add(style.id() + ", " + when + ": the special is " + special + " and not " + right);
        }
        boolean struck = patch.getSkill(SkillSlots.COMBO_ATTACKS).requestCasting(patch, new CompoundTag());
        String plays = String.valueOf(patch.getServerAnimator().animationPlayer.getRealAnimation().registryName());
        String hit = String.valueOf((fromTheGround ? hits.combo().getFirst() : hits.inEpicFightsOrder()[hits.inEpicFightsOrder().length - 1]).registryName());
        if (!struck || !plays.equals(hit)) {
            wrong.add(style.id() + ", " + when + ": a click gives " + (struck ? plays : "nothing") + " and not " + hit);
        }
    }

    private static void succeed(GameTestHelper helper, List<String> wrong) {
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Stone under his feet, or air again. */
    private static void floor(GameTestHelper helper, Block block) {
        BlockPos under = BlockPos.containing(8.5, FLOOR, 8.5).below();
        BlockPos.betweenClosed(under.offset(-1, 0, -1), under.offset(1, 0, 1)).forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, block.defaultBlockState()));
    }

    /** Thrown back by a mob, thrown up by an explosion, and thrown in the middle of a run: the ground's hit and the ground's special. */
    @GameTest(template = "empty")
    public static void whoeverABlowThrewStrikesFromTheGround(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        floor(helper, Blocks.STONE);
        Husk husk = EntityType.HUSK.create(helper.getLevel());
        for (FightingStyle style : FightingStyle.values()) {
            for (String by : List.of("a mob", "an explosion", "a mob, running", "a mob, over an edge")) {
                ServerPlayerPatch patch = fighter(helper, style);
                ServerPlayer player = patch.getOriginal();
                if (by.endsWith("running")) {
                    player.setSprinting(true);
                    for (int tick = 0; tick < RUNS; tick++) {
                        patch.preTickServer();
                    }
                }
                struck(player, by.equals("an explosion") ? player.damageSources().explosion(null, null) : player.damageSources().mobAttack(husk));
                leavesTheFloor(player, by.endsWith("edge") ? -0.08 : UP);
                expect(patch, style, true, "thrown by " + by, wrong);
            }
        }
        floor(helper, Blocks.AIR);
        succeed(helper, wrong);
    }

    /**
     * Whom an enemy has thrown up gets the special he asks for when he lands, and nothing in the flight. As high in a jump of his own he
     * gets the special of the air at once.
     */
    @GameTest(template = "empty")
    public static void highUpInTheThrowTheSpecialWaitsForTheLanding(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Husk husk = EntityType.HUSK.create(helper.getLevel());
        floor(helper, Blocks.STONE);
        for (FightingStyle style : FightingStyle.values()) {
            for (boolean thrown : List.of(true, false)) {
                ServerPlayerPatch patch = fighter(helper, style);
                ServerPlayer player = patch.getOriginal();
                SpecialSlot.settle(player);
                if (thrown) {
                    struck(player, player.damageSources().mobAttack(husk));
                }
                leavesTheFloor(player, UP);
                leavesTheFloor(player, 1.0);
                SpecialMove inTheAir = SpecialPress.moveNow(patch).orElse(null);
                boolean waits = SpecialPress.waitsForTheLanding(patch);
                boolean begins = thrown && ChaseGameTests.press(patch);
                lands(player);
                boolean stillWaits = SpecialPress.waitsForTheLanding(patch);
                boolean lands = !thrown || ChaseGameTests.press(patch) && SpecialMoves.moveRunning(player).equals(SpecialRules.pick(style, Situation.STANDING));
                if (waits != thrown || begins || stillWaits || !lands || inTheAir != (thrown ? null : SpecialRules.pick(style, Situation.AIR).orElseThrow())) {
                    wrong.add(style.id() + (thrown ? " thrown up" : " in his own jump") + ": in the air " + inTheAir + ", waits " + waits + ", begins there " + begins
                        + ", after the landing it waits " + stillWaits + " and begins " + lands);
                }
                SpecialCooldowns.clear(player);
                player.setData(SorceryAttachments.CHASE, new ChaseState());
                player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
            }
        }
        floor(helper, Blocks.AIR);
        succeed(helper, wrong);
    }

    /** A jump, a jump in which he is struck, a step over an edge, a jump while he burns, and the jump after a throw has ended. */
    @GameTest(template = "empty")
    public static void whoeverLeftTheFloorByHimselfStrikesOutOfTheAir(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Husk husk = EntityType.HUSK.create(helper.getLevel());
        for (FightingStyle style : FightingStyle.values()) {
            for (String how : List.of("jumped", "struck in his jump", "walked over an edge", "jumped while he burns", "jumped after the landing")) {
                ServerPlayerPatch patch = fighter(helper, style);
                ServerPlayer player = patch.getOriginal();
                switch (how) {
                    case "jumped while he burns" -> struck(player, player.damageSources().onFire());
                    case "jumped after the landing" -> {
                        struck(player, player.damageSources().mobAttack(husk));
                        leavesTheFloor(player, UP);
                        lands(player);
                    }
                    default -> { }
                }
                leavesTheFloor(player, how.equals("walked over an edge") ? -UP : UP);
                if (how.equals("struck in his jump")) {
                    struck(player, player.damageSources().mobAttack(husk));
                }
                expect(patch, style, false, how, wrong);
            }
        }
        succeed(helper, wrong);
    }

    /** After the throw he goes on where he was: the second click in the same flight, or after it, is the second hit and no hit out of a run. */
    @GameTest(template = "empty")
    public static void theHitInTheFlightCountsInTheSeries(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Husk husk = EntityType.HUSK.create(helper.getLevel());
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, style);
            ServerPlayer player = patch.getOriginal();
            struck(player, player.damageSources().mobAttack(husk));
            leavesTheFloor(player, UP);
            SkillContainer punches = patch.getSkill(SkillSlots.COMBO_ATTACKS);
            boolean first = punches.requestCasting(patch, new CompoundTag());
            lands(player);
            boolean second = false;
            for (int tick = 0; tick < 40 && !second; tick++) {
                patch.preTickServer();
                patch.preTick();
                second = punches.requestCasting(patch, new CompoundTag());
            }
            String plays = String.valueOf(patch.getServerAnimator().animationPlayer.getRealAnimation().registryName());
            if (!first || !second || !plays.equals(String.valueOf(SorceryStyleHits.of(style).combo().get(1).registryName()))) {
                wrong.add(style.id() + ": first " + first + ", then " + plays);
            }
        }
        succeed(helper, wrong);
    }

    /** The same with a real blow at a real player: the server itself knows him to be thrown, a tick later still, and no more after the landing. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void aRealBlowThrowsARealPlayer(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryPlayers.get(player).awaken();
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));
        double floor = player.getY();
        player.setOnGround(true);
        helper.runAfterDelay(RealEventGameTests.SPAWN_PROTECTION_TICKS, () -> {
            player.setOnGround(true);
            helper.assertTrue(!Airborne.isThrown(player), "thrown before anything has struck him");
            husk.doHurtTarget(player);
            helper.assertTrue(player.hurtTime > 0, "the husk's hit did no damage");
            helper.runAfterDelay(1, () -> {
                // His client answers the blow: he is off the floor.
                player.setPos(player.getX(), floor + UP, player.getZ());
                player.setOnGround(false);
                helper.assertTrue(Airborne.isThrown(player), "struck and off the floor, and he counts as jumping");
                helper.runAfterDelay(3, () -> {
                    helper.assertTrue(Airborne.isThrown(player), "forgotten in the flight");
                    player.setPos(player.getX(), floor, player.getZ());
                    player.setOnGround(true);
                    helper.assertTrue(!Airborne.isThrown(player), "he has landed, and he is still thrown");
                    player.setPos(player.getX(), floor + UP, player.getZ());
                    player.setOnGround(false);
                    helper.assertTrue(!Airborne.isThrown(player), "the jump after the landing counts as thrown");
                    husk.discard();
                    helper.succeed();
                });
            });
        });
    }
}
