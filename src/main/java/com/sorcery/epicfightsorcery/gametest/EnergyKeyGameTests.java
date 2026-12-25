package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialCast;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The energy key and a special move (the new rules of the Focus, Dec 25): a special asks the key when it begins.
 * Without the key it is plain however full the Focus is, and letting the key go after the beginning changes
 * nothing. With too little in the Focus, and when its blow meets nobody, nothing is taken.
 * <p>
 * What a press is, is checked by {@code EnergyKeyTest}; the key and real punches are in
 * {@code RealEventGameTests}, Mahito's leaps in {@code ChaseGameTests}.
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
        // At Echo a blow with energy takes half of a full Focus, and needs that half.
        data.setStyleStep(StyleStep.ECHO);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        List<String> wrong = new ArrayList<>();

        TestPlayers.letTheEnergyKeyGo(player);
        special(helper, patch, wrong, "a full Focus and no key", 1.0F, true, false, 1.0F, 1.0F, 0);

        FocusCharge.setKeyHeld(player, true);
        special(helper, patch, wrong, "the key at the beginning, let go at once", 1.0F, true, true, 0.5F, 0.5F, 1);

        FocusCharge.setKeyHeld(player, true);
        // Nothing is taken. The special stays plain, and a plain special may fill the Focus like one blow.
        float little = 0.3F;
        special(helper, patch, wrong, "the key and too little Focus", little, true, false, little,
            little + SorceryConfig.focusGainTuning().blow(), 0);

        special(helper, patch, wrong, "the key and nobody in reach", 1.0F, false, false, 1.0F, 1.0F, 0);

        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        data.reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
