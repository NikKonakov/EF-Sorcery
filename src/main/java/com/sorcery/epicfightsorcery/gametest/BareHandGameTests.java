package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.fist.SorcererFist;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * GameTests of the bare-hand moveset (roadmap step 3.1) and of the fighting styles built on it. They run inside the real dedicated
 * server of the "server-start" check, like the ones in {@link SorceryGameTests}, which explains
 * how such a test works.
 * <p>
 * These are the tests that prove the mixin: they ask Epic Fight's own object for a player what
 * the player holds, the question the mixin answers. If the mixin were not woven into Epic Fight,
 * or the preset could not be built in a running server, they fail. They do not prove how the
 * moves look or that a click starts the combo; that is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "barehandgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class BareHandGameTests {

    private BareHandGameTests() {
    }

    /** A stand-in player with fresh Sorcery data and empty hands, as in {@link FightRulesGameTests}. */
    private static ServerPlayer testPlayer(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryPlayers.get(player).reset();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        return player;
    }

    /**
     * A Sorcerer's empty main hand is the Divergent Fist weapon for Epic Fight, with its combo and
     * its stance; a Human's is not; a sword stays a sword; the off hand is never swapped.
     */
    @GameTest(template = "empty")
    public static void aSorcerersEmptyMainHandHoldsTheDivergentFistMoveset(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_bare_hand");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");

        // A Human: Epic Fight's own "nothing in the hand".
        helper.assertTrue(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).isEmpty(),
            "a Human's empty hand is no longer Epic Fight's empty hand");

        data.awaken();
        CapabilityItem fist = SorcererFist.capability(FightingStyle.DIVERGENT);
        helper.assertTrue(fist != null, "the Divergent Fist preset could not be built in a running server");
        CapabilityItem held = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND);
        helper.assertTrue(held == fist, "the mixin did not give a Sorcerer's empty main hand the Divergent Fist capability");
        helper.assertTrue(held.getWeaponCategory() == CapabilityItem.WeaponCategories.FIST,
            "the bare-hand capability is not in the fist category, so the charged hit and the guard would not know it");

        // The combo Epic Fight would play: three hits, the dash attack, the air attack.
        List<AnimationAccessor<? extends AttackAnimation>> combo = held.getAutoAttackMotion(patch);
        helper.assertTrue(combo != null && combo.size() == 5, "the bare-hand combo does not have five entries");
        helper.assertTrue(combo.get(0).equals(SorceryAnimations.DIVERGENT_FIST_AUTO_1),
            "the first hit of the bare-hand combo is not the Divergent Fist jab");
        helper.assertTrue(combo.get(3).equals(SorceryAnimations.DIVERGENT_FIST_DASH),
            "the dash attack of the bare-hand combo is not the Divergent Fist dash");
        // The standing clip Epic Fight sends to the clients.
        helper.assertTrue(SorceryAnimations.DIVERGENT_FIST_IDLE.equals(
                held.getLivingMotionModifier(patch, InteractionHand.MAIN_HAND).get(LivingMotions.IDLE)),
            "the bare-hand capability does not bring the Divergent Fist stance");

        // The off hand is left alone.
        helper.assertTrue(patch.getHoldingItemCapability(InteractionHand.OFF_HAND).isEmpty(),
            "the empty off hand was swapped too");

        // An item Epic Fight has no weapon data for counts as an empty hand.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
        helper.assertTrue(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND) == fist,
            "a Sorcerer with a torch in hand does not use the Divergent Fist moves");

        // A real weapon keeps its own moves.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        CapabilityItem sword = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND);
        helper.assertTrue(sword != fist && !sword.isEmpty(), "a sword in a Sorcerer's hand lost its own moves");

        // Back to a Human with empty hands: Epic Fight's own answer again.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        data.reset();
        helper.assertTrue(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).isEmpty(),
            "the Divergent Fist moves stayed on a player who is a Human again");
        helper.succeed();
    }

    /**
     * Each fighting style gives the empty hand its own capability, whose ground combo differs
     * from the Divergent Fist one in exactly the hit the rule names, with the delivered study
     * clip in that place; the style's numbers come from the loaded config.
     */
    @GameTest(template = "empty")
    public static void everyFightingStyleSwapsItsOneHitOfTheCombo(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_styles");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();

        List<AnimationAccessor<? extends AttackAnimation>> plain =
            SorcererFist.capability(FightingStyle.DIVERGENT).getAutoAttackMotion(patch);
        Map<FightingStyle, AnimationAccessor<? extends AttackAnimation>> ownClip = Map.of(
            FightingStyle.STEP_IN, SorceryAnimations.LAB_STEP_IN_CROSS,
            FightingStyle.BRACED, SorceryAnimations.LAB_BRACED_SWEEP,
            FightingStyle.FOLDING, SorceryAnimations.LAB_FOLDING_REACH);

        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            CapabilityItem held = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND);
            helper.assertTrue(held == SorcererFist.capability(style) && held != null,
                "the empty hand of a Sorcerer in the style " + style.id() + " does not hold that style's capability");
            helper.assertTrue(SorcererFist.styleOf(held).equals(Optional.of(style)),
                "the capability of the style " + style.id() + " is not recognised as that style's");
            helper.assertTrue(held.getWeaponCategory() == CapabilityItem.WeaponCategories.FIST,
                "the style " + style.id() + " is not in the fist category");

            List<AnimationAccessor<? extends AttackAnimation>> combo = held.getAutoAttackMotion(patch);
            helper.assertTrue(combo != null && combo.size() == plain.size(),
                "the combo of the style " + style.id() + " has another length than the Divergent Fist combo");
            int swapped = FightingStyleRules.swappedComboHit(style);
            for (int hit = 0; hit < combo.size(); hit++) {
                if (hit == swapped) {
                    helper.assertTrue(combo.get(hit).equals(ownClip.get(style)),
                        "hit " + (hit + 1) + " of the style " + style.id() + " is not its own clip");
                } else {
                    helper.assertTrue(combo.get(hit).equals(plain.get(hit)),
                        "hit " + (hit + 1) + " of the style " + style.id() + " differs from the Divergent Fist combo");
                }
            }

            FightingStyleRules.Modifiers modifiers = SorceryConfig.styleModifiers(style);
            helper.assertTrue(Math.abs(FightingStyleEffects.impactDamage(player, 4.0F) - 4.0F * modifiers.impactDamage()) < 0.0001F,
                "the second impact of the style " + style.id() + " does not use style." + style.id() + ".impactDamage");
        }
        helper.assertTrue(SorceryConfig.styleModifiers(FightingStyle.DIVERGENT).isPlain(), "the default style changes a number");
        helper.assertTrue(SorceryConfig.styleModifiers(FightingStyle.STEP_IN).attackSpeed()
                == SorceryConfig.STYLE_ITADORI_ATTACK_SPEED.get().floatValue(),
            "style.itadori.attackSpeed did not reach the style's numbers");

        // A Human has no style in use, whatever is saved.
        data.reset();
        data.setFightingStyle(FightingStyle.BRACED);
        helper.assertTrue(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).isEmpty(),
            "a Human with a saved style got a Sorcerer's bare-hand moves");
        helper.assertTrue(FightingStyleEffects.impactDamage(player, 4.0F) == 4.0F, "a Human's style changed the second impact");

        data.reset();
        helper.succeed();
    }
}
