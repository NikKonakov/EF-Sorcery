package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.SpecialProtection;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.skills.SkillTrials;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.Rubble;
import com.sorcery.epicfightsorcery.energy.skills.RubbleForm;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import com.sorcery.epicfightsorcery.world.entity.RubbleStone;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Rubble ({@code energy/skills/Rubble}): who gets it and when, what it costs, that a blow breaks it off, and what the stone does. A stand-in is moved
 * by nobody and stands in the air, so how it looks, and whether the stone lies in the hands, is the author's check in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RubbleGameTests {
    private RubbleGameTests() {}

    private static final float CLOSE = 0.01F;
    private static final int MORE_TICKS_THAN_THE_MOVE = 140;

    private static float energy(ServerPlayer player) {
        return SorceryPlayers.get(player).getCursedEnergy();
    }

    private static ServerPlayerPatch lifter(GameTestHelper helper, FightingStyle style, float shareOfTheBar) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_rubble", style);
        ServerPlayer player = patch.getOriginal();
        SkillTrials.forget(player, EnergySkill.RUBBLE_CHUNK);
        player.removeData(SorceryAttachments.RUBBLE_IN_HIS_HANDS);
        SorceryPlayers.get(player).setCursedEnergy(shareOfTheBar * SorceryConfig.ceTuning().capacity());
        SkillKey.setHeld(player, true);
        return patch;
    }

    private static void leave(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        RubbleStone stone = Rubble.inHisHands(player);
        if (stone != null) {
            stone.discard();
        }
        player.removeData(SorceryAttachments.RUBBLE_IN_HIS_HANDS);
        SkillTrials.forget(player, EnergySkill.RUBBLE_CHUNK);
        SkillKey.setHeld(player, false);
        DefenseGameTests.leave(patch);
    }

    private static boolean lifts(ServerPlayerPatch patch, RubbleForm form) {
        return SpecialMoveGameTests.plays(patch, SorceryBodyClips.rubble(form));
    }

    /** Runs the move until the stone is torn out. @return it, or null when none came */
    private static RubbleStone tornOut(ServerPlayerPatch patch) {
        for (int tick = 0; tick < MORE_TICKS_THAN_THE_MOVE && Rubble.inHisHands(patch.getOriginal()) == null; tick++) {
            patch.preTick();
        }
        return Rubble.inHisHands(patch.getOriginal());
    }

    /** From standing, with the skill key on and energy for it, three styles get it. The Trickster, the key up and an empty bar get the plain special. */
    @GameTest(template = "empty")
    public static void threeStylesTearAStoneOutFromStanding(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (boolean[] which : new boolean[][] {{true, true}, {true, false}, {false, true}}) {
                ServerPlayerPatch patch = lifter(helper, style, which[1] ? 1.0F : 0.0F);
                SkillKey.setHeld(patch.getOriginal(), which[0]);
                boolean pressed = DefenseGameTests.specialKey(patch);
                boolean came = lifts(patch, RubbleForm.BLOCK);
                if (!pressed || came != (which[0] && which[1] && style != FightingStyle.FOLDING)) {
                    wrong.add(style.id() + ", key " + which[0] + ", energy " + which[1] + ": pressed " + pressed + ", the Rubble came " + came);
                }
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Both forms, the second one with the switch of the test menu: nothing is paid until the charge begins, and then the price of the form. The
     * stone leaves his hands, meets the husk he looks at, six blocks away, hurts him by no more than its number, and leaves him staggering on his feet.
     */
    @GameTest(template = "empty")
    public static void theStoneIsChargedThrownAndHits(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (RubbleForm form : RubbleForm.values()) {
            ServerPlayerPatch patch = lifter(helper, FightingStyle.STEP_IN, 1.0F);
            ServerPlayer player = patch.getOriginal();
            if (form == RubbleForm.CHUNK && !TestSwitch.RUBBLE_CHUNK.flip(player)) {
                wrong.add("the switch did not give him the chunk");
            }
            Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, 6.0);
            husk.setNoAi(true);
            husk.setNoGravity(true);
            Mob villager = SpecialMoveGameTests.put(helper, EntityType.VILLAGER, 6.0);
            villager.setPos(villager.getX() + 2.2, villager.getY(), villager.getZ());
            float full = energy(player);
            boolean began = DefenseGameTests.specialKey(patch) && lifts(patch, form);
            RubbleStone stone = tornOut(patch);
            boolean freeAtFirst = energy(player) == full;
            if (!began || stone == null || stone.form() != form) {
                wrong.add(form + ": began " + began + ", stone " + stone);
                husk.discard();
                villager.discard();
                leave(patch);
                continue;
            }
            int ticks = 0;
            while (stone.stage() != RubbleStone.Stage.FLYING && !stone.isRemoved() && ticks++ < MORE_TICKS_THAN_THE_MOVE) {
                patch.preTick();
            }
            float paid = full - energy(player);
            float price = EnergySkill.RUBBLE.price() * full * (form == RubbleForm.CHUNK ? SorceryConfig.ENERGY_SKILLS.rubbleChunkPriceTimes.get().floatValue() : 1.0F);
            boolean flies = stone.stage() == RubbleStone.Stage.FLYING && Rubble.inHisHands(player) == null;
            float before = husk.getHealth();
            for (int tick = 0; tick < MORE_TICKS_THAN_THE_MOVE && !stone.isRemoved(); tick++) {
                stone.tick();
            }
            float lost = before - husk.getHealth();
            float most = SorceryConfig.BALANCE.damage(form.damage());
            boolean staggers = !husk.isAlive() || TrainingDummy.isStunned(husk);
            if (!freeAtFirst || Math.abs(paid - price) > CLOSE || !flies || !(lost > 0.0F && lost <= most + CLOSE) || !staggers
                    || villager.getHealth() < villager.getMaxHealth()) {
                wrong.add(form + ": free until the charge " + freeAtFirst + ", paid " + paid + " of " + price + ", flies " + flies + ", the husk lost " + lost
                    + " of " + most + ", staggers " + staggers + ", the villager beside him has " + villager.getHealth());
            }
            husk.discard();
            villager.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * A blow that hurts him breaks it off and the stone falls on whoever struck: he is stunned and loses nothing. From farther away it only falls to pieces. Fire
     * does not break it off. Broken off before the charge it has cost nothing.
     */
    @GameTest(template = "empty")
    public static void aBlowBreaksItOff(GameTestHelper helper) {
        ServerPlayerPatch patch = lifter(helper, FightingStyle.BRACED, 1.0F);
        ServerPlayer player = patch.getOriginal();
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
        float full = energy(player);
        DefenseGameTests.specialKey(patch);
        RubbleStone stone = tornOut(patch);
        CommonHooks.onLivingDamagePost(player, new DamageContainer(player.damageSources().onFire(), 1.0F));
        boolean fireLeavesIt = stone != null && !stone.isRemoved() && lifts(patch, RubbleForm.BLOCK);
        CommonHooks.onLivingDamagePost(player, new DamageContainer(player.damageSources().mobAttack(zombie), 1.0F));
        boolean over = stone != null && stone.isRemoved() && !lifts(patch, RubbleForm.BLOCK) && Rubble.inHisHands(player) == null;
        boolean free = energy(player) == full;
        boolean onHim = TrainingDummy.isStunned(zombie) && zombie.getHealth() == zombie.getMaxHealth();
        zombie.discard();
        leave(patch);

        ServerPlayerPatch again = lifter(helper, FightingStyle.BRACED, 1.0F);
        Mob far = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, SorceryConfig.ENERGY_SKILLS.rubbleDropReach.get() + 1.0);
        DefenseGameTests.specialKey(again);
        RubbleStone second = tornOut(again);
        CommonHooks.onLivingDamagePost(again.getOriginal(), new DamageContainer(player.damageSources().mobAttack(far), 1.0F));
        boolean notFromFar = second != null && second.isRemoved() && !TrainingDummy.isStunned(far);
        far.discard();
        leave(again);
        helper.assertTrue(fireLeavesIt && over && free && onHim && notFromFar, "fire leaves it: " + fireLeavesIt + ", a blow breaks it off: " + over + ", nothing paid: " + free
            + ", it stuns whoever struck and does not hurt him: " + onHim + ", not from far: " + notFromFar);
        helper.succeed();
    }

    /**
     * The big chunk: until the energy goes in a blow breaks it off like the small stone, and from then on it hurts him and he throws all the same.
     * Nothing protects the small stone at any time.
     */
    @GameTest(template = "empty")
    public static void onceChargedNoBlowStopsTheBigChunk(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (RubbleForm form : RubbleForm.values()) {
            for (boolean early : new boolean[] {true, false}) {
                ServerPlayerPatch patch = lifter(helper, FightingStyle.BRACED, 1.0F);
                ServerPlayer player = patch.getOriginal();
                if (form == RubbleForm.CHUNK && !TestSwitch.RUBBLE_CHUNK.flip(player)) {
                    wrong.add("the switch did not give him the chunk");
                }
                Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
                float full = energy(player);
                DefenseGameTests.specialKey(patch);
                RubbleStone stone = tornOut(patch);
                for (int tick = 0; tick < MORE_TICKS_THAN_THE_MOVE && !early && energy(player) == full; tick++) {
                    patch.preTick();
                }
                // The tick in which the energy goes in may be the one before the protection begins.
                patch.preTick();
                boolean meant = form == RubbleForm.CHUNK && !early;
                boolean protectedNow = SpecialProtection.cannotBeBrokenOff(player);
                CommonHooks.onLivingDamagePost(player, new DamageContainer(player.damageSources().mobAttack(zombie), 1.0F));
                boolean goesOn = stone != null && !stone.isRemoved() && lifts(patch, form);
                if (stone == null || protectedNow != meant || goesOn != meant) {
                    wrong.add(form + (early ? " before" : " after") + " the charge: protected " + protectedNow + ", goes on after a blow " + goesOn);
                }
                zombie.discard();
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A raised guard that stops a plain blow does not stop the stone. */
    @GameTest(template = "empty")
    public static void noGuardStopsTheStone(GameTestHelper helper) {
        ServerPlayerPatch patch = lifter(helper, FightingStyle.DIVERGENT, 1.0F);
        ServerPlayer player = patch.getOriginal();
        DefenseGameTests.specialKey(patch);
        RubbleStone stone = tornOut(patch);
        ServerPlayerPatch blocker = DefenseGameTests.fighter(helper, "sorcery_rubble_blocker", FightingStyle.DIVERGENT);
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
        DefenseGameTests.raiseGuardForAPlainBlock(helper, blocker);
        boolean stopsABlow = !blocker.tryHurt(blocker.getOriginal().damageSources().mobAttack(zombie), 3.0F).resultType.dealtDamage();
        if (stone != null) {
            // It comes from the front, where the guard counts.
            stone.setPos(blocker.getOriginal().position().add(0.0, 1.0, 2.0));
        }
        boolean stopsTheStone = stone != null && !blocker.tryHurt(Rubble.source(stone, player), 3.0F).resultType.dealtDamage();
        zombie.discard();
        DefenseGameTests.leave(blocker);
        leave(patch);
        helper.assertTrue(stone != null && stopsABlow && !stopsTheStone, "stone " + stone + ", the guard stops a blow: " + stopsABlow + ", the stone: " + stopsTheStone);
        helper.succeed();
    }
}
