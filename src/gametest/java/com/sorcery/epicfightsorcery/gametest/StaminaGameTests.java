package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.ProfileNumberGameTests.expect;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.rules.Stamina;
import com.sorcery.epicfightsorcery.combat.special.BlackFlash;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import java.util.List;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of what a Sorcerer pays in stamina and what gives it back ({@code combat/rules/Stamina}): the bar grows with the steps, a special begins
 * with a little, the Focus pays in its place, and a parry and a Black Flash fill the bar.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StaminaGameTests {
    private StaminaGameTests() {}

    /** What Epic Fight gives everybody. */
    private static final float ORDINARY_BAR = 15.0F;
    private static final SpecialMove PLAIN = SpecialMove.TWO_HAND_PUSH;

    @GameTest(template = "empty")
    public static void theBarGrowsWithTheSteps(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_stamina_bar", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        ProfileNumberGameTests.with(BalanceProfile.BALANCED, () -> {
            float[] bars = {15.0F, 16.0F, 17.5F, 19.0F, 20.0F};
            for (StyleStep step : StyleStep.values()) {
                data.setStyleStep(step);
                Stamina.fitsTheBar(player);
                expect(helper, "the bar at " + step.id(), patch.getMaxStamina(), bars[step.ordinal()]);
            }
        });
        ProfileNumberGameTests.with(BalanceProfile.CANON, () -> {
            Stamina.fitsTheBar(player);
            expect(helper, "the bar at the last step in Canon", patch.getMaxStamina(), 25.0F);
        });
        data.reset();
        Stamina.fitsTheBar(player);
        expect(helper, "the bar of a Human", patch.getMaxStamina(), ORDINARY_BAR);
        helper.succeed();
    }

    /** A special that costs more than is left takes the rest and still begins; with next to nothing it does not. */
    @GameTest(template = "empty")
    public static void aLittleStaminaIsEnoughForASpecial(GameTestHelper helper) {
        FormFight fight = withoutFocus(helper, "sorcery_test_stamina_little");
        float enough = SorceryConfig.SPECIAL.minStaminaToStart.get().floatValue();
        helper.assertTrue(SpecialPress.staminaFor(fight.patch, PLAIN) > enough, "the special costs no more than it needs to begin");
        fight.patch.setStamina(enough * 0.9F);
        helper.assertTrue(SpecialPress.moveNow(fight.patch).isEmpty(), "with " + fight.patch.getStamina() + " stamina a special begins");
        fight.patch.setStamina(enough);
        float paid = paidForAPress(helper, fight);
        expect(helper, "what a special takes from the last of the bar", paid, enough);
        StrengthenedGameTests.leave(fight.player);
        helper.succeed();
    }

    /** With the key down and enough Focus, a special takes no stamina and begins with an empty bar as well. */
    @GameTest(template = "empty")
    public static void whatTheFocusPaysCostsNoStamina(GameTestHelper helper) {
        FormFight fight = ready(helper, "sorcery_test_stamina_focus");
        fight.patch.setStamina(0.0F);
        expect(helper, "a special with Focus", paidForAPress(helper, fight), 0.0F);
        helper.assertTrue(SorceryPlayers.get(fight.player).getFocus() < 1.0F || SpecialPress.staminaFor(fight.patch, PLAIN) == 0.0F, "nothing paid for it");
        StrengthenedGameTests.leave(fight.player);
        helper.succeed();
    }

    /** Called for in the middle of a special that began without it, the Focus pays after all: the stamina comes back. */
    @GameTest(template = "empty")
    public static void aFocusThatComesLaterGivesTheStaminaBack(GameTestHelper helper) {
        FormFight fight = ready(helper, "sorcery_test_stamina_late");
        TestPlayers.letTheEnergyKeyGo(fight.player);
        fight.with(EntityType.HUSK, 1.2, 0.0);
        fight.patch.setStamina(fight.patch.getMaxStamina());
        expect(helper, "a special without Focus", paidForAPress(helper, fight), SpecialPress.staminaFor(fight.patch, PLAIN));
        FocusCharge.setKeyHeld(fight.player, true);
        fight.goesOn(FormFight.TICKS, tick -> { });
        expect(helper, "the bar after the Focus came", fight.patch.getStamina(), fight.patch.getMaxStamina());
        StrengthenedGameTests.leave(fight.player);
        FormFight.done(helper, List.of());
    }

    @GameTest(template = "empty")
    public static void aParryGivesStaminaBack(GameTestHelper helper) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_test_stamina_parry", FightingStyle.DIVERGENT);
        Mob zombie = DefenseGameTests.toughZombie(helper, 1.4);
        patch.setStamina(5.0F);
        CeGuardGameTests.raiseGuard(helper, patch.getOriginal());
        DefenseGameTests.blow(patch, zombie);
        expect(helper, "the stamina after a parry", patch.getStamina(), 5.0F + SorceryConfig.GUARD.parryStaminaRestore.get().floatValue());
        zombie.discard();
        DefenseGameTests.leave(patch);
        helper.succeed();
    }

    /** A Black Flash of the fist fills the bar, and in the Zone it opens, everything costs half. */
    @GameTest(template = "empty")
    public static void aBlackFlashFillsTheBarAndTheZoneHalvesThePrices(GameTestHelper helper) {
        FormFight fight = withoutFocus(helper, "sorcery_test_stamina_flash");
        SorceryPlayers.get(fight.player).setStyleStep(StyleStep.BLACK_FLASH);
        Mob husk = fight.with(EntityType.HUSK, 1.2, 0.0);
        float dodge = StyleDodgeSkill.dodgePrice(fight.patch);
        fight.patch.setStamina(1.0F);
        BlackFlash.landsWithTheFist(fight.player, husk, false, false);
        expect(helper, "the bar after a Black Flash", fight.patch.getStamina(), fight.patch.getMaxStamina());

        Zone.flashLanded(fight.player, Optional.empty(), 0.0F);
        Zone.tick(fight.player);
        helper.assertTrue(Zone.isIn(fight.player), "no Zone");
        float half = SorceryConfig.FLASH.zoneStaminaCostFactor.get().floatValue();
        expect(helper, "the factor of every price in the Zone", Stamina.priceFactor(fight.player), half);
        expect(helper, "a dodge in the Zone", StyleDodgeSkill.dodgePrice(fight.patch), dodge * half);
        StrengthenedGameTests.leave(fight.player);
        helper.succeed();
    }

    /** With a full Focus and the energy key down. A stand-in without a weight would pay nothing: Epic Fight multiplies by it. */
    private static FormFight ready(GameTestHelper helper, String name) {
        FormFight fight = new FormFight(helper, name, FightingStyle.DIVERGENT);
        TestPlayers.weighsLikeAPlayer(fight.player);
        return fight;
    }

    /** Ready for a special, with the energy key up and nothing in the Focus. */
    private static FormFight withoutFocus(GameTestHelper helper, String name) {
        FormFight fight = ready(helper, name);
        TestPlayers.letTheEnergyKeyGo(fight.player);
        SorceryPlayers.get(fight.player).setFocus(0.0F);
        fight.patch.setStamina(fight.patch.getMaxStamina());
        return fight;
    }

    /** The special key, the way of a real press. @return the stamina it took */
    private static float paidForAPress(GameTestHelper helper, FormFight fight) {
        float before = fight.patch.getStamina();
        helper.assertTrue(DefenseGameTests.specialKey(fight.patch), "the press was not taken");
        return before - fight.patch.getStamina();
    }
}
