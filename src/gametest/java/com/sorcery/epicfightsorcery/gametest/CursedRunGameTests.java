package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.skills.CursedRun;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.QuickLegs;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.ArrayList;
import java.util.Arrays;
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
 * GameTests of the cursed sprint ({@code energy/skills/CursedRun}): when it comes, how fast it is and how far it goes, and what ends it. A stand-in player does not tick
 * or move, so each tick and each step is done by hand. That it looks and feels like a run shows only in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "cursedrungametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class CursedRunGameTests {
    private CursedRunGameTests() {}

    private static final double CLOSE = 0.001;

    /** Somebody who runs with a full bar and has the cursed sprint. The skill key is up. */
    private static ServerPlayerPatch runner(GameTestHelper helper, FightingStyle style) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_cursed_run", style);
        ServerPlayer player = patch.getOriginal();
        player.removeData(SorceryAttachments.CURSED_RUN);
        if (!CursedRun.isOn(player)) {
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
        player.setSprinting(false);
        CursedRun.tick(player);
        player.removeData(SorceryAttachments.CURSED_RUN);
        DefenseGameTests.leave(patch);
    }

    private static void ticks(ServerPlayer player, int count) {
        for (int tick = 0; tick < count; tick++) {
            CursedRun.tick(player);
        }
    }

    /** So many ticks with the key down until he sprints. */
    private static int untilItBegins() {
        return inTicks(SorceryConfig.ENERGY_SKILLS.cursedRunWaitSeconds.get()) + 1;
    }

    /** So many ticks of a run in which he covers this way each time. To and fro, because every block counts and the place for a test is small. */
    private static void runs(ServerPlayer player, int count, double blocksATick) {
        for (int tick = 0; tick < count; tick++) {
            player.setPos(player.getX() + (tick % 2 == 0 ? blocksATick : -blocksATick), player.getY(), player.getZ());
            CursedRun.tick(player);
        }
    }

    private static int inTicks(double seconds) {
        return (int) Math.round(seconds * 20.0);
    }

    /** Every style: paid once, faster by the setting for its way, then a rest, and the key has to come up before the next. */
    @GameTest(template = "empty")
    public static void whoRunsWithTheSkillKeyIsFasterForSomeBlocks(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.QUICK_LEGS.price() * full;
        double step = SorceryConfig.ENERGY_SKILLS.cursedRunBlocks.get() / 40.0;
        int rests = inTicks(SorceryConfig.ENERGY_SKILLS.cursedRunRestSeconds.get());
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = runner(helper, style);
            ServerPlayer player = patch.getOriginal();
            // The Powerhouse is the slowest in the cursed sprint too.
            double set = (style == FightingStyle.BRACED ? SorceryConfig.ENERGY_SKILLS.cursedRunSpeedBraced : SorceryConfig.ENERGY_SKILLS.cursedRunSpeed).get();
            double plain = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            ticks(player, 5);
            boolean notWithoutTheKey = !CursedRun.isRunning(player);
            SkillKey.setHeld(player, true);
            ticks(player, untilItBegins());
            boolean begins = CursedRun.isRunning(player);
            double faster = player.getAttributeValue(Attributes.MOVEMENT_SPEED) / plain;
            runs(player, 39, step);
            boolean stillRuns = CursedRun.isRunning(player);
            float paid = full - SorceryPlayers.get(player).getCursedEnergy();
            runs(player, 1, 1.1 * step);
            boolean over = !CursedRun.isRunning(player) && player.getAttributeValue(Attributes.MOVEMENT_SPEED) == plain;
            ticks(player, rests + 5);
            boolean notWithTheSamePress = !CursedRun.isRunning(player);
            SkillKey.setHeld(player, false);
            ticks(player, 1);
            SkillKey.setHeld(player, true);
            ticks(player, untilItBegins());
            boolean again = CursedRun.isRunning(player);
            // Its key comes up and goes down again: it runs on. He lets the run go: over, and with the key still down it rests.
            SkillKey.setHeld(player, false);
            ticks(player, 5);
            SkillKey.setHeld(player, true);
            ticks(player, 5);
            boolean goesOn = CursedRun.isRunning(player);
            player.setSprinting(false);
            ticks(player, 1);
            boolean endsWithTheRun = !CursedRun.isRunning(player);
            player.setSprinting(true);
            ticks(player, rests - 1);
            boolean restsNow = !CursedRun.isRunning(player);
            ticks(player, 1);
            boolean rested = CursedRun.isRunning(player);
            if (!notWithoutTheKey || !begins || Math.abs(faster - set) > CLOSE || !stillRuns || Math.abs(paid - price) > 0.01F || !over
                    || !notWithTheSamePress || !again || !goesOn || !endsWithTheRun || !restsNow || !rested) {
                wrong.add(style.id() + ": not without the key " + notWithoutTheKey + ", begins " + begins + ", faster by " + faster + " of " + set + ", still runs " + stillRuns
                    + ", paid " + paid + " of " + price + ", over at the end of its way " + over + ", not with the same press " + notWithTheSamePress + ", again " + again
                    + ", goes on without the key " + goesOn + ", ends with the run " + endsWithTheRun + ", rests " + restsNow + ", is rested " + rested);
            }
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** With "Started skills go on" off the key has to be held all the way. */
    @GameTest(template = "empty")
    public static void switchedBackTheCursedRunEndsWithItsKey(GameTestHelper helper) {
        ServerPlayerPatch patch = runner(helper, FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        TestSwitch.STARTED_GO_ON.flip(player);
        SkillKey.setHeld(player, true);
        ticks(player, untilItBegins());
        boolean runs = CursedRun.isRunning(player);
        SkillKey.setHeld(player, false);
        ticks(player, 1);
        boolean over = !CursedRun.isRunning(player);
        TestSwitch.STARTED_GO_ON.flip(player);
        leave(patch);
        helper.assertTrue(runs && over, "he ran " + runs + ", and it was over with the key " + over);
        helper.succeed();
    }

    /**
     * The author: no either-or between the sprint and the quick dash. All of it is on from the start. The key and the dash right after it are the
     * quick dash for one price, also when he holds the key on; the key held brings the sprint; the dash and the dodge aside come out of the
     * sprint too. Each has its own price, and each is switched off by itself.
     */
    @GameTest(template = "empty")
    public static void theQuickDashAndTheSprintAreThereTogether(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.QUICK_LEGS.price() * full;
        List<TestSwitch> parts = List.of(TestSwitch.QUICK_LEGS, TestSwitch.QUICK_DODGES, TestSwitch.CURSED_RUN);
        for (TestSwitch off : Arrays.asList(null, TestSwitch.QUICK_LEGS, TestSwitch.QUICK_DODGES, TestSwitch.CURSED_RUN)) {
            boolean dashOn = off != TestSwitch.QUICK_LEGS;
            boolean dodgeOn = off != TestSwitch.QUICK_DODGES;
            boolean sprintOn = off != TestSwitch.CURSED_RUN;
            ServerPlayerPatch patch = runner(helper, FightingStyle.STEP_IN);
            ServerPlayer player = patch.getOriginal();
            boolean allOn = parts.stream().allMatch(part -> part.isOn(player));
            if (off != null) {
                off.flip(player);
            }
            // The key and at once the dash.
            SkillKey.setHeld(player, true);
            ticks(player, 1);
            boolean notYet = !CursedRun.isRunning(player);
            boolean dash = QuickLegs.takes(player);
            ticks(player, 2 * untilItBegins());
            // Without the quick dash the press is still free, so the sprint comes of it.
            boolean onePress = CursedRun.isRunning(player) == (sprintOn && !dashOn);
            float forOnePress = full - SorceryPlayers.get(player).getCursedEnergy();
            SkillKey.setHeld(player, false);
            // A sprint goes on without its key: he lets the run go.
            player.setSprinting(false);
            ticks(player, 1);
            player.setSprinting(true);
            player.removeData(SorceryAttachments.CURSED_RUN);
            SorceryPlayers.get(player).setCursedEnergy(full);
            // The key held, and then the dash and the dodge.
            SkillKey.setHeld(player, true);
            ticks(player, untilItBegins());
            boolean sprint = CursedRun.isRunning(player);
            boolean dashOutOfIt = QuickLegs.takes(player);
            boolean dodgeOutOfIt = QuickLegs.takesDodge(player);
            float together = full - SorceryPlayers.get(player).getCursedEnergy();
            if (off != null) {
                off.flip(player);
            }
            leave(patch);
            float expected = price * ((sprintOn ? 1 : 0) + (dashOn ? 1 : 0) + (dodgeOn ? 1 : 0));
            if (!allOn || !notYet || dash != dashOn || !onePress || sprint != sprintOn || dashOutOfIt != dashOn || dodgeOutOfIt != dodgeOn
                    || Math.abs(forOnePress - (dashOn || sprintOn ? price : 0.0F)) > 0.01F || Math.abs(together - expected) > 0.01F) {
                wrong.add("without " + off + ": all on before " + allOn + ", no sprint at once " + notYet + ", dash " + dash + ", one press brings one thing " + onePress + " for " + forOnePress
                    + "; key held: sprint " + sprint + ", then dash " + dashOutOfIt + ", dodge " + dodgeOutOfIt + ", all for " + together + " of " + expected);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The author: "if he jumps, perhaps this distance will not be counted". The way through the air counts like the way over the floor, the way
     * up does not count, and slow ground takes no part of it: it lasts as long as he needs for it.
     */
    @GameTest(template = "empty")
    public static void theWayOfTheCursedRunCountsInAJumpToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double way = SorceryConfig.ENERGY_SKILLS.cursedRunBlocks.get();
        for (boolean jumps : new boolean[] {false, true}) {
            ServerPlayerPatch patch = runner(helper, FightingStyle.STEP_IN);
            ServerPlayer player = patch.getOriginal();
            double floor = player.getY();
            SkillKey.setHeld(player, true);
            ticks(player, untilItBegins());
            if (jumps) {
                player.setOnGround(false);
                player.setPos(player.getX(), floor + 1.2, player.getZ());
            }
            runs(player, 20, way / 40.0);
            // Half of it is gone. Now he hardly moves, for ten seconds.
            runs(player, 200, way / 4000.0);
            player.setPos(player.getX(), floor, player.getZ());
            runs(player, 17, way / 40.0);
            boolean stillRuns = CursedRun.isRunning(player);
            runs(player, 2, way / 40.0);
            boolean over = !CursedRun.isRunning(player);
            player.setOnGround(true);
            leave(patch);
            if (!stillRuns || !over) {
                wrong.add((jumps ? "in the air" : "on the floor") + ": still runs before the end of its way " + stillRuns + ", over after it " + over);
            }
        }
        ServerPlayerPatch patch = runner(helper, FightingStyle.STEP_IN);
        patch.getOriginal().setOnGround(false);
        SkillKey.setHeld(patch.getOriginal(), true);
        ticks(patch.getOriginal(), untilItBegins() + 1);
        boolean outOfTheAir = CursedRun.isRunning(patch.getOriginal());
        patch.getOriginal().setOnGround(true);
        leave(patch);
        helper.assertTrue(wrong.isEmpty() && !outOfTheAir, String.join("; ", wrong) + "; begins in the air: " + outOfTheAir);
        helper.succeed();
    }

    /** Only the blow with which he breaks the run off takes the place of a Pierce: the same clip played again later is another blow. */
    @GameTest(template = "empty")
    public static void theSameBlowLaterIsNotOutOfTheRun(GameTestHelper helper) {
        ServerPlayerPatch patch = runner(helper, FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        SkillKey.setHeld(player, true);
        ticks(player, untilItBegins());
        boolean ran = CursedRun.isRunning(player);
        strikes(patch, 0);
        boolean first = CursedRun.isBlowOutOfIt(player);
        strikes(patch, 1);
        boolean next = CursedRun.isBlowOutOfIt(player);
        strikes(patch, 0);
        boolean again = CursedRun.isBlowOutOfIt(player);
        leave(patch);
        helper.assertTrue(ran && first && !next && !again,
            "ran " + ran + ", out of the run: his first blow " + first + ", the next one " + next + ", the first clip again " + again);
        helper.succeed();
    }

    /** The blow at this place of his combo, and one tick. */
    private static void strikes(ServerPlayerPatch patch, int place) {
        patch.playAnimationInstantly(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch).get(place));
        patch.preTick();
        ticks(patch.getOriginal(), 1);
    }

    /** A blow that hurts him, his own blow, a raised guard and standing still end it at once; right after a blow and with too little energy none begins, nor with it switched off. */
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
        ends.put("his blow with the key pressed anew", patch -> {
            SkillKey.setHeld(patch.getOriginal(), false);
            ticks(patch.getOriginal(), 1);
            SkillKey.setHeld(patch.getOriginal(), true);
            ticks(patch.getOriginal(), 1);
            ends.get("his own blow").accept(patch);
        });
        ends.put("a raised guard", patch -> CeGuardGameTests.raiseGuard(helper, patch.getOriginal()));
        ends.put("standing still", patch -> patch.getOriginal().setSprinting(false));
        ends.forEach((what, happens) -> {
            ServerPlayerPatch patch = runner(helper, FightingStyle.STEP_IN);
            ServerPlayer player = patch.getOriginal();
            SkillKey.setHeld(player, true);
            ticks(player, untilItBegins());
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
        ticks(player, untilItBegins() + 2);
        boolean poor = CursedRun.isRunning(player);
        leave(patch);

        patch = runner(helper, FightingStyle.STEP_IN);
        TestSwitch.CURSED_RUN.flip(player);
        SkillKey.setHeld(player, true);
        ticks(player, untilItBegins() + 2);
        boolean other = CursedRun.isRunning(player);
        leave(patch);
        if (poor || other) {
            wrong.add("with too little energy " + poor + ", with it switched off " + other);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.assertTrue(!Zone.isIn(player), "the stand-in was in the Zone, so this test says nothing");
        helper.succeed();
    }
}
