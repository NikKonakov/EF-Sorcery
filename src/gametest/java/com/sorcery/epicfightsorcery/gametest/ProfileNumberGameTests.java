package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.progress.awakening.Reinforcement;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.utils.math.ValueModifier;

/**
 * What a balance profile changes beside the damage, in a running game. The profile is one for the whole world, so every
 * test puts it back before its tick ends.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProfileNumberGameTests {
    private ProfileNumberGameTests() {}

    /** Runs something while the world uses this profile. */
    static void with(BalanceProfile profile, Runnable run) {
        BalanceProfile before = SorceryConfig.BALANCE.profile();
        SorceryConfig.BALANCE.useProfile(profile);
        try {
            run.run();
        } finally {
            SorceryConfig.BALANCE.useProfile(before);
        }
    }

    /** Runs something while the profile in use has this number. */
    static void with(ProfileNumber number, double value, Runnable run) {
        String key = "profile." + SorceryConfig.BALANCE.profile().id() + "." + number.path();
        ModConfigSpec.DoubleValue setting = (ModConfigSpec.DoubleValue) SorceryConfig.all().stream()
            .filter(one -> SorceryConfig.keyOf(one).equals(key)).findFirst().orElseThrow();
        double before = setting.get();
        setting.set(value);
        try {
            run.run();
        } finally {
            setting.set(before);
        }
    }

    /** The size of the bar, the reserve and every price follow the profile at once: a plain price is as many points as before, a burst also takes its share of the longer bar. */
    @GameTest(template = "empty")
    public static void anotherProfileChangesTheBarAndThePrices(GameTestHelper helper) {
        with(BalanceProfile.BALANCED, () -> {
            expect(helper, "the reserve", CeModel.reserveOf(true, false, SorceryConfig.ceTuning()), 30.0F);
            expect(helper, "an air push", EnergySkill.AIR_PUSHES.price(), 10.0F);
            expect(helper, "Breaking free", EnergySkill.BREAK_FREE.price(), 30.0F);
        });
        with(BalanceProfile.CANON, () -> {
            expect(helper, "the reserve in Canon", CeModel.reserveOf(true, false, SorceryConfig.ceTuning()), 42.0F);
            expect(helper, "an air push in Canon", EnergySkill.AIR_PUSHES.price(), 5.5F);
            expect(helper, "Breaking free in Canon", EnergySkill.BREAK_FREE.price(), 18.7F);
        });
        helper.succeed();
    }

    /** The same fist is worth more with every step of the ladder, and at each step more in Canon: a real hit follows. */
    @GameTest(template = "empty")
    public static void theSameFistGrowsWithTheSteps(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_steps", FightingStyle.DIVERGENT);
        SorceryData data = SorceryPlayers.get(player);
        for (BalanceProfile profile : BalanceProfile.values()) {
            with(profile, () -> {
                float before = 0.0F;
                for (StyleStep step : StyleStep.values()) {
                    data.setStyleStep(step);
                    float fist = ValueModifier.calculator().attach(Reinforcement.fistModifier(player)).getResult(1.0F);
                    float expected = 3.75F * (float) profile.number(ProfileNumber.punchAt(step));
                    expect(helper, profile.id() + ": a fist at " + step.id(), fist, expected);
                    helper.assertTrue(fist > before, profile.id() + ": the fist at " + step.id() + " is no stronger than before");
                    before = fist;
                }
            });
        }
        data.reset();
        helper.succeed();
    }

    /** What somebody does to a Sorcerer is multiplied; what the world does to him, and what a Human takes, is not. */
    @GameTest(template = "empty")
    public static void onlyWhatSomebodyDoesToASorcererFollowsTheProfile(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_taken", FightingStyle.DIVERGENT);
        Mob zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        DamageSource blow = player.damageSources().mobAttack(zombie);
        DamageSource fall = player.damageSources().fall();
        with(ProfileNumber.DAMAGE_TAKEN, 0.5, () -> {
            expect(helper, "a blow on a Sorcerer", taken(player, blow), 2.0F);
            expect(helper, "a fall of a Sorcerer", taken(player, fall), 4.0F);
            SorceryPlayers.get(player).reset();
            expect(helper, "a blow on a Human", taken(player, blow), 4.0F);
        });
        zombie.discard();
        helper.succeed();
    }

    /** What is left of four points before his armor. Asked past {@code hurt}: Minecraft lets nobody hurt a player who has just joined. */
    private static float taken(ServerPlayer player, DamageSource source) {
        DamageContainer damage = new DamageContainer(source, 4.0F);
        CommonHooks.onEntityIncomingDamage(player, damage);
        return damage.getNewDamage();
    }

    /** The rest of a special and the moments he has to hit. */
    @GameTest(template = "empty")
    public static void theRestAndTheMomentsFollowTheProfile(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_rests", FightingStyle.DIVERGENT);
        SpecialMove move = SpecialCooldown.MOVES.getFirst();
        double usual = SorceryConfig.SPECIAL.cooldownSeconds(move);
        with(ProfileNumber.COOLDOWN, 0.5, () -> {
            SpecialCooldowns.begins(player, move);
            int ticks = SpecialCooldowns.of(player, move).map(SpecialCooldown::ticks).orElse(0);
            expect(helper, "the rest of " + move + " in ticks", ticks, Math.round(usual * 0.5 * 20.0));
            SpecialCooldowns.clear(player);
        });
        float dodge = SorceryConfig.PERFECT_DODGE.tuning().lastMomentSeconds();
        with(ProfileNumber.TIMING_WINDOW, 2.0 * SorceryConfig.BALANCE.number(ProfileNumber.TIMING_WINDOW), () ->
            expect(helper, "the moment of a perfect dodge", SorceryConfig.PERFECT_DODGE.tuning().lastMomentSeconds(), 2.0F * dodge));
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /** "/sorcery config profile flasher" is the author's word for Canon, and nothing else has to know it. */
    @GameTest(template = "empty")
    public static void theCommandKnowsTheWordFlasher(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        with(BalanceProfile.BALANCED, () -> {
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "sorcery config profile flasher");
            helper.assertTrue(SorceryConfig.BALANCE.profile() == BalanceProfile.CANON, "after \"flasher\" the profile is " + SorceryConfig.BALANCE.profile());
        });
        helper.succeed();
    }

    static void expect(GameTestHelper helper, String what, float is, float wanted) {
        helper.assertTrue(Math.abs(is - wanted) < 0.01F, what + " is " + is + ", expected " + wanted);
    }
}
