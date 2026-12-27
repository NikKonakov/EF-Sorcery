package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.CursedRun;
import com.sorcery.epicfightsorcery.energy.EnergySkill;
import com.sorcery.epicfightsorcery.energy.QuickLegs;
import com.sorcery.epicfightsorcery.energy.SkillKey;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the cursed sprint ({@code energy/CursedRun}): when it comes, how fast and how long it is, and what ends it. A stand-in player does not tick,
 * so each tick is done by hand. That it looks and feels like a run shows only in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "cursedrungametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class CursedRunGameTests {
    private CursedRunGameTests() {}

    private static final double CLOSE = 0.001;

    /** Somebody who runs with a full bar and has the run in the place of the quick dash. The skill key is up. */
    private static ServerPlayerPatch runner(GameTestHelper helper, FightingStyle style) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_cursed_run", style);
        ServerPlayer player = patch.getOriginal();
        player.removeData(SorceryAttachments.CURSED_RUN);
        if (!CursedRun.isChosen(player)) {
            TestSwitch.CURSED_RUN.flip(player);
        }
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        SkillKey.setHeld(player, false);
        player.setOnGround(true);
        player.setSprinting(true);
        return patch;
    }

    /** Lets a run that still goes on end, and leaves the player as he was. */
    private static void leave(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        SkillKey.setHeld(player, false);
        CursedRun.tick(player);
        player.setSprinting(false);
        player.removeData(SorceryAttachments.CURSED_RUN);
        DefenseGameTests.leave(patch);
    }

    private static void ticks(ServerPlayer player, int count) {
        for (int tick = 0; tick < count; tick++) {
            CursedRun.tick(player);
        }
    }

    private static int inTicks(double seconds) {
        return (int) Math.round(seconds * 20.0);
    }

    /** Every style: paid once, faster by the setting for its time, then a rest, and the key has to come up before the next. The quick dash does not come with it. */
    @GameTest(template = "empty")
    public static void whoRunsWithTheSkillKeyIsFasterForAWhile(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.QUICK_LEGS.price() * full;
        int lasts = inTicks(SorceryConfig.ENERGY_SKILLS.cursedRunSeconds.get());
        int rests = inTicks(SorceryConfig.ENERGY_SKILLS.cursedRunRestSeconds.get());
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = runner(helper, style);
            ServerPlayer player = patch.getOriginal();
            double plain = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            ticks(player, 5);
            boolean notWithoutTheKey = !CursedRun.isRunning(player);
            SkillKey.setHeld(player, true);
            boolean noDash = !QuickLegs.takes(player);
            ticks(player, 1);
            boolean begins = CursedRun.isRunning(player);
            double faster = player.getAttributeValue(Attributes.MOVEMENT_SPEED) / plain;
            ticks(player, lasts - 1);
            boolean stillRuns = CursedRun.isRunning(player);
            float paid = full - SorceryPlayers.get(player).getCursedEnergy();
            ticks(player, 1);
            boolean over = !CursedRun.isRunning(player) && player.getAttributeValue(Attributes.MOVEMENT_SPEED) == plain;
            ticks(player, rests + 5);
            boolean notWithTheSamePress = !CursedRun.isRunning(player);
            SkillKey.setHeld(player, false);
            ticks(player, 1);
            SkillKey.setHeld(player, true);
            ticks(player, 1);
            boolean again = CursedRun.isRunning(player);
            // Its key comes up: over, and with the key down again it rests.
            SkillKey.setHeld(player, false);
            ticks(player, 1);
            boolean endsWithTheKey = !CursedRun.isRunning(player);
            SkillKey.setHeld(player, true);
            ticks(player, rests - 1);
            boolean restsNow = !CursedRun.isRunning(player);
            ticks(player, 1);
            boolean rested = CursedRun.isRunning(player);
            if (!notWithoutTheKey || !noDash || !begins || Math.abs(faster - CursedRun.timesAsFast(style)) > CLOSE || !stillRuns || Math.abs(paid - price) > 0.01F || !over
                    || !notWithTheSamePress || !again || !endsWithTheKey || !restsNow || !rested) {
                wrong.add(style.id() + ": not without the key " + notWithoutTheKey + ", no quick dash " + noDash + ", begins " + begins + ", faster by " + faster + ", still runs " + stillRuns
                    + ", paid " + paid + " of " + price + ", over in time " + over + ", not with the same press " + notWithTheSamePress + ", again " + again
                    + ", ends with the key " + endsWithTheKey + ", rests " + restsNow + ", is rested " + rested);
            }
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A blow that hurts him, his own blow, a raised guard and standing still end it at once; right after a blow and with too little energy none begins, nor with the form switched off. */
    @GameTest(template = "empty")
    public static void theFirstBlowEndsTheCursedRun(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Map<String, Consumer<ServerPlayerPatch>> ends = new LinkedHashMap<>();
        ends.put("a blow that hurts him", patch -> {
            Mob zombie = DefenseGameTests.toughZombie(helper, 1.2);
            CommonHooks.onLivingDamagePost(patch.getOriginal(), new DamageContainer(patch.getOriginal().damageSources().mobAttack(zombie), 2.0F));
            zombie.discard();
        });
        ends.put("his own blow", patch -> {
            patch.playAnimationInstantly(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch).get(0));
            patch.preTick();
        });
        ends.put("a raised guard", patch -> CeGuardGameTests.raiseGuard(helper, patch.getOriginal()));
        ends.put("standing still", patch -> patch.getOriginal().setSprinting(false));
        ends.forEach((what, happens) -> {
            ServerPlayerPatch patch = runner(helper, FightingStyle.STEP_IN);
            ServerPlayer player = patch.getOriginal();
            SkillKey.setHeld(player, true);
            ticks(player, 2);
            boolean ran = CursedRun.isRunning(player);
            happens.accept(patch);
            ticks(player, 1);
            boolean over = !CursedRun.isRunning(player);
            boolean his = CursedRun.isBlowOutOfIt(player);
            if (!ran || !over || his != (what.equals("his own blow") || what.equals("a raised guard"))) {
                wrong.add(what + ": ran " + ran + ", over " + over + ", takes the place of a Pierce " + his);
            }
            leave(patch);
        });

        ServerPlayerPatch patch = runner(helper, FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        ends.get("a blow that hurts him").accept(patch);
        SkillKey.setHeld(player, true);
        int calm = inTicks(SorceryConfig.ENERGY_SKILLS.cursedRunCalmSeconds.get());
        ticks(player, calm - 1);
        boolean tooSoon = CursedRun.isRunning(player);
        ticks(player, 1);
        boolean later = CursedRun.isRunning(player);
        leave(patch);
        if (tooSoon || !later) {
            wrong.add("after a blow: too soon " + tooSoon + ", and after " + calm + " ticks " + later);
        }

        patch = runner(helper, FightingStyle.STEP_IN);
        SorceryPlayers.get(player).setCursedEnergy(EnergySkill.QUICK_LEGS.price() * SorceryConfig.ceTuning().capacity() / 2.0F);
        SkillKey.setHeld(player, true);
        ticks(player, 3);
        boolean poor = CursedRun.isRunning(player);
        leave(patch);

        patch = runner(helper, FightingStyle.STEP_IN);
        TestSwitch.CURSED_RUN.flip(player);
        SkillKey.setHeld(player, true);
        ticks(player, 3);
        boolean other = CursedRun.isRunning(player);
        boolean dash = QuickLegs.takes(player);
        leave(patch);
        if (poor || other || !dash) {
            wrong.add("with too little energy " + poor + ", with the other form " + other + ", which is the quick dash " + dash);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.assertTrue(!Zone.isIn(player), "the stand-in was in the Zone, so this test says nothing");
        helper.succeed();
    }
}
