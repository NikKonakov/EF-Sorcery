package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the 24 ordinary hits of the fighting styles ({@link SorceryStyleHits}). They run
 * in the real dedicated server of the "server-start" check and prove that every hit reaches Epic
 * Fight and lands once where it should. How a hit looks is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "stylehitgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class StyleHitGameTests {

    private StyleHitGameTests() {
    }

    /** One game tick in seconds. A window that opens between two ticks is seen at the next one. */
    private static final float TICK = 0.05F;

    /** No clip is longer than 1.3 seconds; the slowest style plays them at 0.85. */
    private static final int MORE_TICKS_THAN_ANY_CLIP = 40;

    /** A Sorcerer with empty hands who stands in for a player, as in {@link FightRulesGameTests}. */
    private static ServerPlayer sorcerer(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryData data = SorceryPlayers.get(player);
        data.reset();
        data.awaken();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        return player;
    }

    private static List<AnimationAccessor<? extends AttackAnimation>> hitsOf(ServerPlayerPatch patch) {
        return patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
    }

    /**
     * Epic Fight is asked which hits an empty hand has. In every style it answers with that
     * style's four combo hits, its sprint attack and its air attack, in this order, and no hit is
     * used twice.
     */
    @GameTest(template = "empty")
    public static void everyStyleFightsWithItsOwnSixHits(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_six_hits");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");

        Set<ResourceLocation> seen = new HashSet<>();
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            List<AnimationAccessor<? extends AttackAnimation>> hits = hitsOf(patch);
            SorceryStyleHits.Hits own = SorceryStyleHits.of(style);
            helper.assertTrue(own.combo().size() == FightingStyleRules.GROUND_COMBO_HITS,
                "the ground combo of the style " + style.id() + " has " + own.combo().size() + " hits");
            helper.assertTrue(hits.equals(List.of(own.inEpicFightsOrder())),
                "Epic Fight does not get the hits of the style " + style.id() + ", but " + hits);
            for (AnimationAccessor<? extends AttackAnimation> hit : hits) {
                helper.assertTrue(seen.add(hit.registryName()), "the hit " + hit.registryName() + " is used twice");
            }
            helper.assertTrue(FightingStyleRules.slotOf(hits.indexOf(own.sprint()), hits.size()) == FightingStyleRules.HitSlot.DASH
                    && FightingStyleRules.slotOf(hits.indexOf(own.air()), hits.size()) == FightingStyleRules.HitSlot.AIR,
                "the sprint or air attack of the style " + style.id() + " is in the wrong place of the list");
        }

        data.reset();
        helper.succeed();
    }

    /**
     * Every clip was loaded and holds its whole strike: the window opens before it closes, and the
     * next hit may start after that and before the clip ends. And no clip may move the player up;
     * jump and fall are the game's.
     */
    @GameTest(template = "empty")
    public static void everyHitFitsIntoItsClipAndLiftsNobody(GameTestHelper helper) {
        for (FightingStyle style : FightingStyle.values()) {
            for (AnimationAccessor<? extends AttackAnimation> hit : SorceryStyleHits.of(style).inEpicFightsOrder()) {
                AttackAnimation clip = hit.get();
                helper.assertTrue(clip.phases.length == 1, hit.registryName() + " has " + clip.phases.length + " strikes, not one");
                AttackAnimation.Phase strike = clip.phases[0];
                helper.assertTrue(0.0F < strike.preDelay && strike.preDelay < strike.contact && strike.contact < strike.recovery
                        && strike.recovery < clip.getTotalTime(),
                    hit.registryName() + ": hit from " + strike.preDelay + " to " + strike.contact + " s, next hit from "
                        + strike.recovery + " s, but the clip is " + clip.getTotalTime() + " s long");
                helper.assertTrue(!clip.getProperty(ActionAnimationProperty.MOVE_VERTICAL).orElse(false)
                        && clip.getProperty(ActionAnimationProperty.COORD).isEmpty(),
                    hit.registryName() + " can move the player up");
            }
        }
        helper.succeed();
    }

    /**
     * Each of the 24 is really played, tick by tick, as Epic Fight's server plays it. A zombie 1.2
     * blocks in front loses health exactly once, while the window is open; one 2.3 blocks in front
     * loses none. The player stays where he stands, because his own client moves him and a stand-in
     * player has none, so the steps in the clips are not part of this. A kick with the box on the
     * knee instead of the foot would miss at 1.2.
     * <p>
     * It cannot tell whether the window fits the drawing: it compares Epic Fight with the numbers
     * {@link SorceryStyleHits} gave it. That is measured on the clips and seen in game.
     */
    @GameTest(template = "empty")
    public static void everyHitLandsOnceAndOnlyOnWhoIsInReach(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_hits_land");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");

        // All 24 are tried before the test fails, so that one run names every hit that is wrong.
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            for (AnimationAccessor<? extends AttackAnimation> hit : hitsOf(patch)) {
                AttackAnimation.Phase strike = hit.get().phases[0];
                List<Float> near = playAndCount(helper, player, patch, hit, 1, 1.2);
                if (near.size() != 1) {
                    wrong.add(hit.registryName().getPath() + " hurt a zombie 1.2 blocks away " + near.size() + " times: " + near + diag(helper, player, patch, hit));
                } else if (near.get(0) < strike.preDelay || near.get(0) > strike.contact + TICK) {
                    wrong.add(hit.registryName().getPath() + " hit at " + near.get(0) + " s, the window is " + strike.preDelay + " to " + strike.contact + " s");
                }
                List<Float> far = playAndCount(helper, player, patch, hit, 2, 2.3);
                if (!far.isEmpty()) {
                    wrong.add(hit.registryName().getPath() + " hurt a zombie 2.3 blocks away at " + far);
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));

        data.reset();
        helper.succeed();
    }

    // DIAG-BEGIN
    private static String diag(GameTestHelper helper, ServerPlayer player, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        StringBuilder out = new StringBuilder(" {");
        for (double d : new double[] {0.7, 0.8, 0.9, 1.0, 1.1}) {
            out.append(d).append(':').append(playAndCount(helper, player, patch, hit, 1, d)).append(' ');
        }
        var strike = hit.get().phases[0];
        for (var pair : strike.getColliders()) {
            for (float t : new float[] {strike.preDelay, 0.15F, 0.2F, strike.contact}) {
                var m = patch.getArmature().getBoundTransformFor(hit.get().getPoseByTime(patch, t, 1.0F), pair.getFirst());
                out.append(pair.getFirst().getName()).append('@').append(t).append(String.format(java.util.Locale.ROOT,
                    " pos %.2f %.2f %.2f yaxis %.2f %.2f %.2f; ", m.m30, m.m31, m.m32, m.m10, m.m11, m.m12));
            }
            out.append(pair.getSecond());
        }
        var model = patch.getModelMatrix(1.0F);
        return out.append(String.format(java.util.Locale.ROOT, " model x %.2f %.2f %.2f z %.2f %.2f %.2f}", model.m00, model.m01, model.m02, model.m20, model.m21, model.m22)).toString();
    }
    // DIAG-END

    /**
     * Plays a hit from start to end at a fresh zombie. Returns the clip time of every loss of health.
     * Player and zombie both have to stand inside the 3 blocks of the test room: its walls would stop
     * a hit, and a test of "too far" would then pass for the wrong reason.
     *
     * @param row the zombie's place in the room along the player's look, 0 to 2
     */
    private static List<Float> playAndCount(GameTestHelper helper, ServerPlayer player, ServerPlayerPatch patch,
                                            AnimationAccessor<? extends AttackAnimation> hit, int row, double distance) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, row));
        // Yaw 0 looks along +z.
        Vec3 stand = zombie.position().add(0.0, 0.0, -distance);
        player.moveTo(stand.x, stand.y, stand.z, 0.0F, 0.0F);
        // Epic Fight remembers where the player was a tick ago and looks for targets along the way from there.
        patch.preTick();

        List<Float> losses = new ArrayList<>();
        float health = zombie.getHealth();
        AnimationPlayer playing = patch.getServerAnimator().animationPlayer;
        patch.playAnimationInstantly(hit);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && hit.registryName().equals(playing.getRealAnimation().registryName()); tick++) {
            float clipTime = playing.getElapsedTime();
            if (zombie.getHealth() < health) {
                health = zombie.getHealth();
                losses.add(clipTime);
            }
            patch.preTick();
        }
        zombie.discard();
        return losses;
    }
}
