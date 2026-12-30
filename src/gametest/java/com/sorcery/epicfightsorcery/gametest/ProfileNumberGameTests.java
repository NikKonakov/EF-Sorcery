package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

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

    static void expect(GameTestHelper helper, String what, float is, float wanted) {
        helper.assertTrue(Math.abs(is - wanted) < 0.01F, what + " is " + is + ", expected " + wanted);
    }
}
