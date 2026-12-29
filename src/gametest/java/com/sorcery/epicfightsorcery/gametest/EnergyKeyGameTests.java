package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The energy key and a special move: a special asks the key when it begins.
 * Without the key it is plain however full the Focus is, and letting the key go after the beginning changes
 * nothing. With too little in the Focus, and when its blow meets nobody, nothing is taken. That only Mastery gives energy
 * to a special at all is checked by {@code SpecialMoveGameTests.onlyAtMasteryASpecialCarriesEnergy}.
 * <p>
 * What a press is, is checked by {@code EnergyKeyTest}; the key and real punches are in
 * {@code RealEventGameTests}, the Trickster's leaps in {@code ChaseGameTests}.
 * <p>
 * The first Focus of a new Sorcerer, the gift, has its test here too.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EnergyKeyGameTests {
    private EnergyKeyGameTests() {}

    private static final float CLOSE = 0.001F;

    /**
     * One special at a zombie in reach, or at nobody. Says what is wrong with the Focus and the impacts afterwards.
     *
     * @param least the Focus afterwards is at least this
     * @param most  and at most this
     */
    private static void special(GameTestHelper helper, ServerPlayerPatch patch, List<String> wrong, String what, float focus,
                                boolean somebodyThere, boolean letGoAfterTheBeginning, float least, float most, int impactsAfter) {
        ServerPlayer player = patch.getOriginal();
        SorceryData data = SorceryPlayers.get(player);
        // The clock of the world stands still, and two blows of one tick fill the Focus once.
        FocusGain.blowIsOver(player);
        data.setFocus(focus);
        Mob zombie = somebodyThere ? SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2) : null;
        SpecialMoveGameTests.play(patch, SpecialMove.RETURN_BLOW, time -> {
            if (letGoAfterTheBeginning) {
                TestPlayers.letTheEnergyKeyGo(player);
            }
        });
        int impacts = DivergentFist.waiting(player);
        if (impacts != impactsAfter || data.getFocus() < least - CLOSE || data.getFocus() > most + CLOSE) {
            wrong.add(what + ": " + impacts + " impacts on their way and not " + impactsAfter + ", Focus " + data.getFocus()
                + " and not " + least + (most > least ? " to " + most : ""));
        }
        // Also forgets that an impact was sent in this tick: the clock of the world stands still within a test.
        DivergentFist.forgetAfterDeath(player);
        if (zombie != null) {
            zombie.discard();
        }
    }

    @GameTest(template = "empty")
    public static void aSpecialAsksTheEnergyKeyWhenItBegins(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_key_special", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        // At Mastery a special with energy takes two of the six cells, and with fewer one for its late impact.
        data.setStyleStep(StyleStep.MASTERY);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        List<String> wrong = new ArrayList<>();

        TestPlayers.letTheEnergyKeyGo(player);
        special(helper, patch, wrong, "a full Focus and no key", 1.0F, true, false, 1.0F, 1.0F, 0);

        FocusCharge.setKeyHeld(player, true);
        special(helper, patch, wrong, "the key at the beginning, let go at once: each blow lands again", 1.0F, true, true, 4.0F / 6.0F, 4.0F / 6.0F, 3);

        FocusCharge.setKeyHeld(player, true);
        // Nothing is taken. The special stays plain, and a plain special may fill the Focus like one blow.
        float little = 0.1F;
        special(helper, patch, wrong, "the key and too little Focus", little, true, false, little,
            little + SorceryConfig.ENERGY.focusGainTuning().blow(), 0);

        special(helper, patch, wrong, "the key and nobody in reach", 1.0F, false, false, 1.0F, 1.0F, 0);

        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        data.reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The first Focus of a new Sorcerer is a gift (the new rules of the Focus, section 8): full, and it does not
     * drain until a blow takes from it. After that a Focus drains as it always did.
     */
    @GameTest(template = "empty")
    public static void theFirstFocusIsAGiftUntilABlowTakesIt(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_first_focus");
        SorceryData data = SorceryPlayers.get(player);
        data.reset();
        long now = helper.getLevel().getGameTime();
        int tenMinutes = 10 * 60 * 20;

        // As the awakening, the book and the command do it.
        helper.assertTrue(data.awaken(), "a Human who awakens did not become a Sorcerer by it");
        FocusCharge.firstFocus(player);
        helper.assertTrue(data.getFocus() == 1.0F && data.hasFocusGift(), "a new Sorcerer has a Focus of " + data.getFocus());
        FocusCharge.leakAfterHold(player, tenMinutes, now + tenMinutes);
        helper.assertTrue(data.getFocus() == 1.0F, "ten minutes later the first Focus is " + data.getFocus());
        helper.assertTrue(!data.awaken(), "a Sorcerer became one a second time, which would give the first Focus again");

        // The first blow with energy. A new Sorcerer is at Lag, where the Focus has two cells and a punch takes one.
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        // The punch has landed: only now is its second impact on its way, as in the game, where the hit follows the plan.
        DivergentFist.landed(player, zombie, 1.0F);
        helper.assertTrue(data.getFocus() == 0.5F && DivergentFist.waiting(player) == 1,
            "the blow with the first Focus left " + data.getFocus() + " and sent " + DivergentFist.waiting(player) + " impacts");
        helper.assertTrue(!data.hasFocusGift(), "the first Focus is still a gift after a blow took it");

        // From now on a full Focus drains as usual.
        data.setFocus(1.0F);
        FocusCharge.heldFromNow(player);
        FocusCharge.leakAfterHold(player, tenMinutes, now + tenMinutes);
        helper.assertTrue(data.getFocus() < 1.0F, "a Focus that is no gift did not drain in ten minutes");

        DivergentFist.forgetAfterDeath(player);
        zombie.discard();
        data.reset();
        helper.succeed();
    }
}
