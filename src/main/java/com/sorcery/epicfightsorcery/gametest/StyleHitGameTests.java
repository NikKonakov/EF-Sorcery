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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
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

    /** Where the hits are tried: the middle of the world, high in the air, with no block near. */
    private static final Vec3 FIELD = new Vec3(8.5, 100.0, 8.5);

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
     * next hit may start from then on and before the clip ends. And no clip may move the player up;
     * jump and fall are the game's.
     */
    @GameTest(template = "empty")
    public static void everyHitFitsIntoItsClipAndLiftsNobody(GameTestHelper helper) {
        for (FightingStyle style : FightingStyle.values()) {
            for (AnimationAccessor<? extends AttackAnimation> hit : SorceryStyleHits.of(style).inEpicFightsOrder()) {
                AttackAnimation clip = hit.get();
                helper.assertTrue(clip.phases.length == 1, hit.registryName() + " has " + clip.phases.length + " strikes, not one");
                AttackAnimation.Phase strike = clip.phases[0];
                helper.assertTrue(0.0F < strike.preDelay && strike.preDelay < strike.contact && strike.contact <= strike.recovery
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
     * The ground combo flows: in every style Epic Fight takes the next punch from the moment the hit
     * window of the one before it closes, and not earlier. Only the last hit keeps the player longer.
     */
    @GameTest(template = "empty")
    public static void theNextHitMayStartAsSoonAsTheWindowCloses(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_series_flows");
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        for (FightingStyle style : FightingStyle.values()) {
            List<AnimationAccessor<ComboAttackAnimation>> combo = SorceryStyleHits.of(style).combo();
            for (int index = 0; index < combo.size(); index++) {
                ComboAttackAnimation hit = combo.get(index).get();
                float closes = hit.phases[0].contact;
                boolean early = hit.getState(patch, closes - 0.01F).canBasicAttack();
                boolean then = hit.getState(patch, closes + 0.01F).canBasicAttack();
                boolean last = index == combo.size() - 1;
                helper.assertTrue(!early && then != last, combo.get(index).registryName() + ": next punch before the window closes: "
                    + early + ", right after it: " + then);
                helper.assertTrue(SorceryStyleHits.isGroundHit(combo.get(index)), combo.get(index).registryName() + " is not known as a ground hit");
            }
            helper.assertTrue(!SorceryStyleHits.isGroundHit(SorceryStyleHits.of(style).sprint()), "the sprint attack counts as a ground hit");
        }
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /**
     * Each of the 24 is really played, tick by tick, as Epic Fight's server plays it. A zombie 1.2
     * blocks in front (0.8 for the two shortest) loses health exactly once, while the window is
     * open; one 2.3 blocks in front loses none. The player stays where he stands, because his own client moves him and a stand-in
     * player has none, so the steps in the clips are not part of this. A kick with the box on the
     * knee instead of the foot would miss at 1.2.
     * <p>
     * It does not happen in the test room but in the middle of the world. The server puts the rooms
     * up to 15 million blocks away, and Epic Fight works out its hit boxes in floats, which are off
     * by up to a block there: the same kick lands in one run and misses in the next.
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

        ChunkPos field = new ChunkPos(BlockPos.containing(FIELD));
        helper.getLevel().setChunkForced(field.x, field.z, true);
        helper.getLevel().getChunk(field.x, field.z);

        // All 24 are tried before the test fails, so that one run names every hit that is wrong.
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            for (AnimationAccessor<? extends AttackAnimation> hit : hitsOf(patch)) {
                AttackAnimation.Phase strike = hit.get().phases[0];
                double close = needsHimClose(style, hit) ? 0.8 : 1.2;
                List<Float> near = playAndCount(helper, player, patch, hit, close);
                if (near.size() != 1) {
                    wrong.add(hit.registryName().getPath() + " hurt a zombie " + close + " blocks away " + near.size() + " times: " + near);
                } else if (near.get(0) < strike.preDelay || near.get(0) > strike.contact + TICK) {
                    wrong.add(hit.registryName().getPath() + " hit at " + near.get(0) + " s, the window is " + strike.preDelay + " to " + strike.contact + " s");
                }
                List<Float> far = playAndCount(helper, player, patch, hit, 2.3);
                if (!far.isEmpty()) {
                    wrong.add(hit.registryName().getPath() + " hurt a zombie 2.3 blocks away at " + far);
                }
            }
        }
        helper.getLevel().setChunkForced(field.x, field.z, false);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));

        data.reset();
        helper.succeed();
    }

    /**
     * Todo is slow, so his fists have the biggest boxes. Every ground hit of his and his air attack hurt two
     * zombies who stand side by side in front of him; of the other styles' ground hits none hurts more than
     * one. Nobody behind his back is hurt, and nobody behind a wall. The sprint attack is not part of this.
     */
    @GameTest(template = "empty")
    public static void bracedHitsWideButNotBehindHimOrThroughAWall(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_braced_is_wide");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        ServerLevel level = helper.getLevel();
        ChunkPos field = new ChunkPos(BlockPos.containing(FIELD));
        level.setChunkForced(field.x, field.z, true);
        level.getChunk(field.x, field.z);
        // Five blocks wide and three high, half a block to one and a half blocks in front of him.
        BlockPos stand = BlockPos.containing(FIELD);
        List<BlockPos> wall = BlockPos.betweenClosedStream(stand.offset(-2, 0, 1), stand.offset(2, 2, 1)).map(BlockPos::immutable).toList();

        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            SorceryStyleHits.Hits own = SorceryStyleHits.of(style);
            for (AnimationAccessor<? extends AttackAnimation> hit : hitsOf(patch)) {
                if (hit == own.sprint() || style != FightingStyle.BRACED && hit == own.air()) {
                    continue;
                }
                String name = hit.registryName().getPath();
                int sideBySide = hurt(helper, player, patch, hit, new Vec3(-0.5, 0.0, 1.2), new Vec3(0.5, 0.0, 1.2));
                if (sideBySide != (style == FightingStyle.BRACED ? 2 : 1)) {
                    wrong.add(name + " hurt " + sideBySide + " of two zombies side by side");
                }
                if (style != FightingStyle.BRACED) {
                    continue;
                }
                if (hurt(helper, player, patch, hit, new Vec3(0.0, 0.0, -1.0)) != 0) {
                    wrong.add(name + " hurt a zombie behind his back");
                }
                Vec3 behindTheWall = new Vec3(0.0, 0.0, 1.8);
                if (hurt(helper, player, patch, hit, behindTheWall) != 1) {
                    wrong.add(name + " does not reach 1.8 blocks");
                }
                wall.forEach(block -> level.setBlockAndUpdate(block, Blocks.STONE.defaultBlockState()));
                int through = hurt(helper, player, patch, hit, behindTheWall);
                wall.forEach(block -> level.setBlockAndUpdate(block, Blocks.AIR.defaultBlockState()));
                if (through != 0) {
                    wrong.add(name + " hurt a zombie through a wall");
                }
            }
        }
        level.setChunkForced(field.x, field.z, false);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        data.reset();
        helper.succeed();
    }

    /** Plays a hit from start to end with zombies at these places, seen from the player, who looks along +z. How many lost health? */
    private static int hurt(GameTestHelper helper, ServerPlayer player, ServerPlayerPatch patch,
                            AnimationAccessor<? extends AttackAnimation> hit, Vec3... places) {
        List<Zombie> zombies = new ArrayList<>();
        for (Vec3 place : places) {
            Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
            helper.assertTrue(zombie != null, "no zombie could be made");
            zombie.setPos(FIELD.add(place));
            helper.assertTrue(helper.getLevel().addFreshEntity(zombie), "the zombie could not be put into the world");
            zombies.add(zombie);
        }
        player.moveTo(FIELD.x, FIELD.y, FIELD.z, 0.0F, 0.0F);
        patch.preTick();
        AnimationPlayer playing = patch.getServerAnimator().animationPlayer;
        patch.playAnimationInstantly(hit);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && hit.registryName().equals(playing.getRealAnimation().registryName()); tick++) {
            patch.preTick();
        }
        int hurt = (int) zombies.stream().filter(zombie -> zombie.getHealth() < zombie.getMaxHealth()).count();
        zombies.forEach(Zombie::discard);
        return hurt;
    }

    /** Mahito's knee and his kick in the air: they reach an enemy at 1.2 blocks only with the way he runs or flies. */
    private static boolean needsHimClose(FightingStyle style, AnimationAccessor<? extends AttackAnimation> hit) {
        SorceryStyleHits.Hits own = SorceryStyleHits.of(style);
        return style == FightingStyle.FOLDING && (hit == own.sprint() || hit == own.air());
    }

    /** Plays a hit from start to end at a fresh zombie. Returns the clip time of every loss of health. */
    private static List<Float> playAndCount(GameTestHelper helper, ServerPlayer player, ServerPlayerPatch patch,
                                            AnimationAccessor<? extends AttackAnimation> hit, double distance) {
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        helper.assertTrue(zombie != null, "no zombie could be made");
        zombie.setPos(FIELD);
        helper.assertTrue(helper.getLevel().addFreshEntity(zombie), "the zombie could not be put into the world");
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
