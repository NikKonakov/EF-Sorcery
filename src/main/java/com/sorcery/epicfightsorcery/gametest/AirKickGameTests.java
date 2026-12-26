package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.special.SpecialCast;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageTypeTags;

/**
 * GameTests of Itadori's two specials off the floor: the uppercut after the last hit, and the kick in the air. How they look and how he travels is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AirKickGameTests {

    private AirKickGameTests() {
    }

    private static final float HEALTH = 400.0F;
    /** Seconds in the clip of the uppercut: he is still up. */
    private static final float BEFORE_HE_IS_DOWN = 1.00F;

    /** @param rises blocks a tick the enemy goes up with when the picture of the first blow is no longer held, and {@code pushed} over the ground after the last blow */
    private record Seen(int blows, double rises, double pushed, boolean kicked, boolean down, float focus) {}

    /** Plays the move without the energy key. The stand-in player and the enemy have no ticks of their own. */
    private static Seen play(GameTestHelper helper, SpecialMove move) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_air_kick", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.MASTERY);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        data.setFocus(1.0F);
        TestPlayers.letTheEnergyKeyGo(player);
        FocusCharge.setKeyHeld(player, false);
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.0);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        zombie.setHealth(HEALTH);
        int[] blows = {0};
        double[] rises = {0.0};
        double[] pushed = {0.0};
        boolean[] kicked = {false};
        float[] health = {HEALTH};
        SpecialMoveGameTests.play(patch, move, time -> {
            kicked[0] |= SpecialMoveGameTests.plays(patch, SorcerySpecials.AIR_KICK);
            if (zombie.getHealth() < health[0]) {
                health[0] = zombie.getHealth();
                blows[0]++;
            }
            if (blows[0] == 1) {
                rises[0] = Math.max(rises[0], zombie.getDeltaMovement().y);
            }
            pushed[0] = Math.max(pushed[0], zombie.getDeltaMovement().horizontalDistance());
        });
        Seen seen = new Seen(blows[0], rises[0], pushed[0], kicked[0], Stuns.isKnockedDown(zombie), data.getFocus());
        zombie.discard();
        DivergentFist.forgetAfterDeath(player);
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        data.reset();
        return seen;
    }

    /** An ordinary uppercut is one blow that sends him up, and the Focus stays. */
    @GameTest(template = "empty")
    public static void theUppercutSendsTheEnemyUp(GameTestHelper helper) {
        Seen seen = play(helper, SpecialMove.RISING_UPPERCUT);
        helper.assertTrue(seen.blows() == 1 && seen.down() && !seen.kicked() && seen.focus() == 1.0F, seen.toString());
        helper.assertTrue(seen.rises() > 0.5, "he goes up with " + seen.rises() + " blocks a tick");
        helper.succeed();
    }

    /** The author, Dec 26: a freeze frame when the fist touches. He is held with his head thrown back, and flies when that is over. */
    @GameTest(template = "empty")
    public static void theUppercutHoldsTheEnemyBeforeHeFlies(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_uppercut_freeze", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.0);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        zombie.setHealth(HEALTH);
        LivingEntityPatch<?> struck = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
        int[] since = {-1};
        int[] fliesAfter = {-1};
        boolean[] headBack = {false};
        SpecialMoveGameTests.play(patch, SpecialMove.RISING_UPPERCUT, time -> {
            since[0] += since[0] >= 0 || zombie.getHealth() < HEALTH ? 1 : 0;
            headBack[0] |= since[0] == 0 && SpecialMoveGameTests.plays(struck, SorcerySpecials.THROWN_UP);
            if (since[0] >= 0 && fliesAfter[0] < 0 && zombie.getDeltaMovement().y > 0.3) {
                fliesAfter[0] = since[0];
            }
        });
        int impact = Math.round(SorceryConfig.HIT_STOP.impactSeconds(SpecialHit.RISING_UPPERCUT) * 20.0F);
        zombie.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(headBack[0], "his head is not thrown back");
        helper.assertTrue(fliesAfter[0] >= impact - 1 && fliesAfter[0] <= impact + 4, "he flies " + fliesAfter[0] + " ticks after the touch, the impact has " + impact);
        helper.succeed();
    }

    /** The author, Dec 25: at the top of an ordinary uppercut there is no free second blow. He may do something else, a dodge for example. */
    @GameTest(template = "empty")
    public static void noOtherBlowFollowsAtTheTopOfTheUppercut(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_uppercut_top", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.0);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        zombie.setHealth(HEALTH);
        boolean[] free = {false};
        boolean[] strikes = {false};
        SpecialMoveGameTests.play(patch, SpecialMove.RISING_UPPERCUT, time -> {
            if (SpecialMoveGameTests.plays(patch, SorcerySpecials.RISING_UPPERCUT) && time < BEFORE_HE_IS_DOWN && patch.getEntityState().canUseSkill()) {
                free[0] = true;
                strikes[0] |= patch.getEntityState().canBasicAttack();
            }
        });
        zombie.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(free[0], "he is never free at the top");
        helper.assertTrue(!strikes[0], "he may punch at the top");
        helper.succeed();
    }

    /** As the special in the air it is one blow that throws. How far, the next test measures. */
    @GameTest(template = "empty")
    public static void theKickThrowsWhoeverItMeets(GameTestHelper helper) {
        Seen seen = play(helper, SpecialMove.AIR_KICK);
        helper.assertTrue(seen.blows() == 1 && seen.down() && seen.pushed() > 0.5, seen.toString());
        helper.succeed();
    }

    /** The author, Dec 26: out of a plain jump a shield stops it, and whoever holds it keeps his feet. Thrown up he cannot hold it off. */
    @GameTest(template = "empty")
    public static void aShieldStopsTheKickButNotInTheAir(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 16, null);
        for (boolean thrownUp : new boolean[] {false, true}) {
            ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_air_kick_shield", FightingStyle.STEP_IN);
            ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
            player.setPos(SpecialMoveGameTests.RUNWAY);
            Mob husk = DropkickChaseGameTests.husk(helper, 1.0);
            DropkickChaseGameTests.raisesAShield(helper, husk, 1.0);
            if (thrownUp) {
                Stuns.knockDown(husk);
                husk.setNoGravity(true);
                husk.setOnGround(false);
                husk.setDeltaMovement(Vec3.ZERO);
                husk.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.5, 1.0));
            }
            boolean passes = SorcerySpecials.AIR_KICK.get().getEpicFightDamageSource(patch, husk, SorcerySpecials.AIR_KICK.get().phases[0])
                .is(EpicFightDamageTypeTags.GUARD_PUNCTURE);
            SpecialMoveGameTests.play(patch, SpecialMove.AIR_KICK, time -> { });
            boolean hurt = husk.getHealth() < husk.getMaxHealth();
            BlowOutcome outcome = player.getData(SorceryAttachments.SPECIAL_OUTCOME);
            if (passes != thrownUp || hurt != thrownUp || Stuns.isKnockedDown(husk) != thrownUp || outcome != (thrownUp ? BlowOutcome.HIT : BlowOutcome.BLOCKED)) {
                wrong.add((thrownUp ? "thrown up" : "on the floor") + ": passes " + passes + ", hurt " + hurt + ", down " + Stuns.isKnockedDown(husk) + ", came to " + outcome);
            }
            husk.discard();
            DivergentFist.forgetAfterDeath(player);
            player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
            SorceryPlayers.get(player).reset();
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 16, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The author, Dec 25: five to six blocks and not twelve, so that he can catch up. On the floor and out of the air. */
    @GameTest(template = "empty")
    public static void theKickThrowsFiveOrSixBlocks(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 16, null);
        for (double height : new double[] {0.0, 1.5, 2.5, 3.3}) {
            double flew = flightFrom(helper, height);
            if (flew < 4.7 || flew > 6.3) {
                wrong.add(String.format(Locale.ROOT, "%.2f blocks from a height of %.1f", flew, height));
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 16, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Kicks a husk at this height over the floor, plays its ticks too, and measures how far away it comes to lie. */
    private static double flightFrom(GameTestHelper helper, double height) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_air_kick_way", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        player.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, height, 0.0));
        // A husk does not burn in the sun, and this one does not walk. Until the kick it hangs there.
        Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.0);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        husk.setHealth(HEALTH);
        husk.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        husk.setPos(player.position().add(0.0, 0.0, 1.0));
        husk.setOnGround(height == 0.0);
        husk.setNoGravity(height > 0.0);
        double stood = husk.getZ();
        SpecialMoveGameTests.play(patch, SpecialMove.AIR_KICK, time -> {
            if (husk.getHealth() < HEALTH) {
                husk.setNoGravity(false);
            }
            EventHooks.fireEntityTickPre(husk);
            husk.tick();
            EventHooks.fireEntityTickPost(husk);
        });
        double flew = husk.getZ() - stood;
        husk.discard();
        DivergentFist.forgetAfterDeath(player);
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
        return flew;
    }
}
