package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.fist.OrdinaryHit;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.book.StyleStrengths;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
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
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.DashAttackAnimation;
import yesman.epicfight.api.collider.Collider;
import yesman.epicfight.network.server.SPCreateTerrainFracture;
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

    /** No clip is longer than 1.3 seconds; the slowest style plays them at 0.85, and a hit ends in a pause of half a second. */
    private static final int MORE_TICKS_THAN_ANY_CLIP = 60;

    /** Where the hits are tried: the middle of the world, high in the air, with no block near. */
    private static final Vec3 FIELD = new Vec3(8.5, 100.0, 8.5);

    /** A Sorcerer with empty hands who stands in for a player, as in {@link FightRulesGameTests}. */
    private static ServerPlayer sorcerer(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryData data = SorceryPlayers.get(player);
        TestPlayers.forgetTheTestBefore(player);
        TestPlayers.ordinaryPlay(player);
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
     * window of the one before it closes, and not earlier. Only the last hit keeps the player longer. The Powerhouse's fists first go on
     * through the enemy for about a tenth of a second.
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
                boolean waits = index == combo.size() - 1 || style == FightingStyle.BRACED;
                helper.assertTrue(!early && then != waits, combo.get(index).registryName() + ": next punch before the window closes: "
                    + early + ", right after it: " + then);
                helper.assertTrue(index == combo.size() - 1 || hit.getState(patch, closes + 0.11F).canBasicAttack(),
                    combo.get(index).registryName() + " does not let the next punch begin a tenth of a second after the window");
                helper.assertTrue(SorceryStyleHits.isGroundHit(combo.get(index)), combo.get(index).registryName() + " is not known as a ground hit");
            }
            helper.assertTrue(!SorceryStyleHits.isGroundHit(SorceryStyleHits.of(style).sprint()), "the sprint attack counts as a ground hit");
        }
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /**
     * The bars of the window where a style is chosen hold two things by hand that the clips decide: how long a hit of the
     * series takes, and how many enemies it meets. A blend, the time until the next hit may start, and the wait for the next tick.
     */
    @GameTest(template = "empty")
    public static void theBarsOfTheStylesFollowTheClips(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            float speed = SorceryConfig.styleModifiers(style).attackSpeed();
            double seconds = 0.0;
            Iterator<Integer> enemies = StyleStrengths.enemiesOfTheSeries(style).iterator();
            for (AnimationAccessor<ComboAttackAnimation> hit : SorceryStyleHits.of(style).combo()) {
                ComboAttackAnimation clip = hit.get();
                seconds += Math.ceil((clip.getTransitionTime() + clip.phases[0].recovery) / speed / TICK - 0.001) * TICK / FightingStyleRules.GROUND_COMBO_HITS;
                boolean meetsMore = clip.phases[0].getProperty(AttackPhaseProperty.MAX_STRIKES_MODIFIER).isPresent();
                if (meetsMore != enemies.next() > 1) {
                    wrong.add(hit.registryName().getPath() + " meets more than one enemy: " + meetsMore);
                }
            }
            if (Math.abs(seconds - StyleStrengths.secondsPerHit(style)) > 0.03) {
                wrong.add("a hit of " + style.id() + " takes " + seconds + " s, the bars count with " + StyleStrengths.secondsPerHit(style));
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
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
     * One press, one blow (the author: "one attack and one strong attack"). With energy each of the 24 hurts its enemy once with the fist and once
     * more with the energy that comes a second later, and never oftener.
     */
    @GameTest(template = "empty")
    public static void withEnergyEveryHitHurtsOnceAndItsEnergyOnce(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_one_press");
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.ECHO);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        patch.toEpicFightMode(false);

        ChunkPos field = new ChunkPos(BlockPos.containing(FIELD));
        helper.getLevel().setChunkForced(field.x, field.z, true);
        helper.getLevel().getChunk(field.x, field.z);
        long energyIsDue = helper.getLevel().getGameTime() + DivergentFistRules.delayTicks(SorceryConfig.divergentTuning());

        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            for (AnimationAccessor<? extends AttackAnimation> hit : hitsOf(patch)) {
                DivergentFist.forgetAfterDeath(player);
                data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
                data.setFocus(1.0F);
                float[] left = {0.0F};
                int[] late = {0, 0};
                List<Float> fist = playAndCount(helper, player, patch, hit, needsHimClose(style, hit) ? 0.8 : 1.2, zombie -> {
                    left[0] = zombie.getHealth();
                    late[0] = DivergentFist.runDue(player, energyIsDue);
                    late[1] = zombie.getHealth() < left[0] ? 1 : 0;
                });
                if (fist.size() != 1 || late[0] != 1 || late[1] != 1) {
                    wrong.add(hit.registryName().getPath() + ": the fist hurt " + fist.size() + " times, the energy came " + late[0] + " times and hurt " + late[1]);
                }
            }
        }
        helper.getLevel().setChunkForced(field.x, field.z, false);
        DivergentFist.forgetAfterDeath(player);
        data.reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The size of the hit boxes, a number of the test menu: larger, each of the 24 meets somebody further ahead, smaller, nobody so far,
     * and behind his back a larger one meets nobody whom the box as drawn does not meet. At 1 it is the very box as drawn. Asked is
     * the question of Epic Fight itself, "who is in the box?", with zombies in a row ahead of him and in one behind him.
     */
    @GameTest(template = "empty")
    public static void aLargerHitBoxReachesFurtherButNotBehindHim(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_hit_box_size");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        ChunkPos field = new ChunkPos(BlockPos.containing(FIELD));
        helper.getLevel().setChunkForced(field.x, field.z, true);
        helper.getLevel().getChunk(field.x, field.z);
        double before = SorceryConfig.STYLE.hitBoxTimes.get();
        List<Mob> row = new ArrayList<>();
        List<String> wrong = new ArrayList<>();
        try {
            for (double away = 0.6; away < 3.0; away += 0.05) {
                row.add(put(helper, EntityType.ZOMBIE, new Vec3(0.0, 0.0, away)));
                row.add(put(helper, EntityType.ZOMBIE, new Vec3(0.0, 0.0, -away)));
            }
            player.moveTo(FIELD.x, FIELD.y, FIELD.z, 0.0F, 0.0F);
            patch.preTick();
            for (FightingStyle style : FightingStyle.values()) {
                data.setFightingStyle(style);
                for (AnimationAccessor<? extends AttackAnimation> hit : hitsOf(patch)) {
                    double[] ahead = new double[3];
                    double[] behind = new double[3];
                    double[] sizes = {0.75, 1.0, 1.5};
                    for (int size = 0; size < sizes.length; size++) {
                        SorceryConfig.STYLE.hitBoxTimes.set(sizes[size]);
                        for (Entity met : inTheBox(patch, hit.get())) {
                            double away = met.getZ() - player.getZ();
                            ahead[size] = Math.max(ahead[size], away);
                            behind[size] = Math.max(behind[size], -away);
                        }
                    }
                    if (!(ahead[0] < ahead[1] && ahead[1] < ahead[2] && ahead[2] < ahead[1] + 0.8) || behind[2] > behind[1]) {
                        wrong.add(hit.registryName().getPath() + " at 0.75, 1 and 1.5 reaches " + Arrays.toString(ahead) + " ahead and " + Arrays.toString(behind) + " behind him");
                    }
                    SorceryConfig.STYLE.hitBoxTimes.set(1.0);
                    for (AttackAnimation.JointColliderPair limb : hit.get().phases[0].colliders) {
                        Collider drawn = limb.getSecond();
                        SorceryConfig.STYLE.hitBoxTimes.set(1.25);
                        boolean changes = limb.getSecond() != drawn;
                        SorceryConfig.STYLE.hitBoxTimes.set(1.0);
                        if (!changes || limb.getSecond() != drawn) {
                            wrong.add(hit.registryName().getPath() + " has not the box as drawn at 1, or the same one at 1.25");
                        }
                    }
                }
            }
        } finally {
            SorceryConfig.STYLE.hitBoxTimes.set(before);
            row.forEach(Entity::discard);
            helper.getLevel().setChunkForced(field.x, field.z, false);
            data.reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Everybody whom the box of this hit meets in its window, tick by tick, however many it may hurt. The player stands still. */
    private static Set<Entity> inTheBox(ServerPlayerPatch patch, AttackAnimation hit) {
        AttackAnimation.Phase strike = hit.phases[0];
        Set<Entity> met = new HashSet<>();
        for (float from = strike.preDelay; from < strike.contact; from += TICK) {
            met.addAll(strike.getCollidingEntities(patch, hit, from, Math.min(from + TICK, strike.contact), 1.0F));
        }
        return met;
    }

    /**
     * The Powerhouse is slow, so his fists have the biggest boxes. Every ground hit of his and his air attack hurt two
     * zombies who stand side by side in front of him; of the other styles' ground hits only the wide swing of the
     * plain style does. Nobody behind his back is hurt, and nobody behind a wall. The sprint attack is not part of this.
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
                boolean isWide = style == FightingStyle.BRACED || hit == SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().get(2);
                if (sideBySide != (isWide ? 2 : 1)) {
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

    /**
     * The third hit of the plain style goes from his left to his right through three, and a fourth is left alone. The kick
     * after it stops at the first, although others stand beside him; it meets who stands half a block to either side.
     */
    @GameTest(template = "empty")
    public static void theWideSwingOfThePlainStyleHurtsThree(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_wide_swing");
        SorceryData data = SorceryPlayers.get(player);
        data.setFightingStyle(FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        ChunkPos field = new ChunkPos(BlockPos.containing(FIELD));
        helper.getLevel().setChunkForced(field.x, field.z, true);
        helper.getLevel().getChunk(field.x, field.z);
        List<AnimationAccessor<ComboAttackAnimation>> series = SorceryStyleHits.of(FightingStyle.DIVERGENT).combo();
        Vec3 left = new Vec3(1.0, 0.0, 0.6);
        Vec3 ahead = new Vec3(0.0, 0.0, 1.2);
        Vec3 right = new Vec3(-0.9, 0.0, 0.7);

        int three = hurt(helper, player, patch, series.get(2), left, ahead, right);
        int four = hurt(helper, player, patch, series.get(2), left, ahead, right, new Vec3(0.4, 0.0, 1.2));
        int behind = hurt(helper, player, patch, series.get(2), new Vec3(0.0, 0.0, -1.1));
        int kicked = hurt(helper, player, patch, series.get(3), left, ahead, right);
        int toTheLeft = hurt(helper, player, patch, series.get(3), new Vec3(0.5, 0.0, 1.2));
        int toTheRight = hurt(helper, player, patch, series.get(3), new Vec3(-0.5, 0.0, 1.2));

        helper.getLevel().setChunkForced(field.x, field.z, false);
        data.reset();
        helper.assertTrue(three == 3 && four == 3 && behind == 0, "the swing hurt " + three + " of three, " + four + " of four and " + behind + " behind his back");
        helper.assertTrue(kicked == 1 && toTheLeft == 1 && toTheRight == 1,
            "the kick hurt " + kicked + " of three, " + toTheLeft + " half a block to the left and " + toTheRight + " to the right");
        helper.succeed();
    }

    /** Plays a hit from start to end with zombies at these places, seen from the player. How many lost health? */
    private static int hurt(GameTestHelper helper, ServerPlayer player, ServerPlayerPatch patch,
                            AnimationAccessor<? extends AttackAnimation> hit, Vec3... places) {
        List<Mob> zombies = new ArrayList<>();
        for (Vec3 place : places) {
            zombies.add(put(helper, EntityType.ZOMBIE, place));
        }
        swing(player, patch, hit);
        return (int) zombies.stream().filter(zombie -> lostBy(zombie) > 0.0F).count();
    }

    /**
     * What is asked of a hit out of a sprint.
     *
     * @param opens    seconds in the clip at which the hit window opens
     * @param arrives  the limb is there
     * @param standOff blocks to the enemy's middle then
     * @param goes     blocks he goes with nobody there, at least, up to his furthest point; half a block more at most. The
     *                 Powerhouse then pushes himself back up off his front foot
     * @param standing how far away somebody stands
     * @param walking  from how far away a zombie walks towards him
     */
    private record Charge(FightingStyle style, double opens, double arrives, double standOff, double goes, double[] standing, double[] walking) {}

    /**
     * The author of all four: he shuffled his feet and then burst forward, too fast and not far enough. He runs on
     * from the click, with somebody near too, hits as the limb arrives, and stops at an edge and at a wall.
     */
    @GameTest(template = "empty")
    public static void everyHitOutOfASprintIsOneCharge(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_charge", FightingStyle.BRACED);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        double[] standing = {2.4, 3.0, 3.28, 3.6, 3.88, 4.2, 4.58, 5.2};
        for (Charge charge : List.of(
                new Charge(FightingStyle.DIVERGENT, 0.59, 0.64, 1.20, 4.0, standing, new double[] {3.8, 4.6, 5.4}),
                new Charge(FightingStyle.STEP_IN, 0.59, 0.64, 1.20, 4.0, standing, new double[] {3.8, 4.6, 5.4}),
                new Charge(FightingStyle.BRACED, 0.39, 0.44, 1.10, 3.0, new double[] {1.6, 2.0, 2.4, 3.0, 3.6}, new double[] {2.6, 3.5, 4.5}),
                new Charge(FightingStyle.FOLDING, 0.59, 0.64, 0.72, 4.0, new double[] {2.0, 2.5, 2.78, 3.1, 3.38, 3.8, 4.08, 4.8}, new double[] {3.2, 4.2, 5.2}))) {
            SorceryPlayers.get(player).setFightingStyle(charge.style());
            List<String> faults = new ArrayList<>();
            SpecialMoveGameTests.runway(helper, Blocks.STONE, 8, null);
            SpecialMoveGameTests.withoutTheRoll(() -> {
                checkTheWay(helper, patch, charge, faults);
                SpecialMoveGameTests.runway(helper, Blocks.AIR, 8, null);
                checkTheEnds(helper, patch, charge, faults);
                return null;
            });
            faults.forEach(fault -> wrong.add(charge.style().id() + ": " + fault));
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Degrees he looks down at a silverfish that is a few steps away; Epic Fight bends the chest as far as it ever does from 30 on. */
    private static final float LOOKS_DOWN_AT_IT = 40.0F;

    /**
     * A fist out of a run passed over a silverfish, however he looked at it. With a look down
     * the chest bends as in the series, and the hit of Base, of the Brawler and of the Powerhouse meets a silverfish and a small
     * slime. The Trickster's knee does not hang at the chest: {@link #theKneeOutOfARunMeetsWhoeverIsLowBesideHimOrWalks}.
     */
    @GameTest(template = "empty")
    public static void aHitOutOfASprintMeetsALowMobHeLooksDownAt(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_charge_low", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 8, null);
        SpecialMoveGameTests.withoutTheRoll(() -> {
            for (FightingStyle style : List.of(FightingStyle.DIVERGENT, FightingStyle.STEP_IN, FightingStyle.BRACED)) {
                SorceryPlayers.get(player).setFightingStyle(style);
                for (EntityType<? extends Mob> low : List.of(EntityType.SILVERFISH, EntityType.SLIME)) {
                    Mob mob = SpecialMoveGameTests.put(helper, low, 0.0);
                    if (mob instanceof Slime slime) {
                        // The smallest one, half a block high.
                        slime.setSize(1, true);
                    }
                    mob.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, style == FightingStyle.BRACED ? 2.4 : 3.0));
                    player.setXRot(LOOKS_DOWN_AT_IT);
                    List<Double> places = charge(patch, style, null);
                    boolean met = mob.getHealth() < mob.getMaxHealth();
                    mob.discard();
                    if (!met) {
                        wrong.add(style.id() + ": the hit out of a sprint passed over a " + low.toShortString() + ", he went " + places);
                    }
                }
            }
            return null;
        });
        player.setXRot(0.0F);
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 8, null);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The Trickster's hit out of a run "is often hard to hit the enemy with". The knee alone passed over everything
     * low and beside somebody a block from his line, and he could not turn after one who walked across. Nobody has to look down for it.
     */
    @GameTest(template = "empty")
    public static void theKneeOutOfARunMeetsWhoeverIsLowBesideHimOrWalks(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_wide_knee", FightingStyle.FOLDING);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        // The knee and his own steering alone: with no reach for it he does not turn to anybody by himself (RunAimGameTests).
        double aims = SorceryConfig.STYLE.sprintAimBlocks.get();
        SorceryConfig.STYLE.sprintAimBlocks.set(0.0);
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 8, null);
        for (EntityType<? extends Mob> type : List.of(EntityType.ZOMBIE, EntityType.SLIME, EntityType.SPIDER, EntityType.SILVERFISH)) {
            for (double ahead : new double[] {3.0, 4.6}) {
                for (double beside : new double[] {0.0, 0.5, -0.5, 1.0, -1.0}) {
                    if (!kneeMeets(helper, patch, type, new Vec3(beside, 0.0, ahead), Vec3.ZERO)) {
                        wrong.add(type.toShortString() + " " + ahead + " ahead and " + beside + " beside");
                    }
                }
                for (double walks : new double[] {MOB_WALKS, -MOB_WALKS}) {
                    if (!kneeMeets(helper, patch, type, new Vec3(0.0, 0.0, ahead), new Vec3(walks, 0.0, 0.0))) {
                        wrong.add(type.toShortString() + " from " + ahead + " blocks away, walking across, " + walks);
                    }
                }
                if (!kneeMeets(helper, patch, type, new Vec3(0.0, 0.0, ahead), new Vec3(0.0, 0.0, -MOB_WALKS))) {
                    wrong.add(type.toShortString() + " from " + ahead + " blocks away, walking towards him");
                }
            }
        }
        boolean farAside = kneeMeets(helper, patch, EntityType.ZOMBIE, new Vec3(2.0, 0.0, 3.0), Vec3.ZERO);
        SorceryConfig.STYLE.sprintAimBlocks.set(aims);
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 8, null);
        player.setYRot(0.0F);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), "missed: " + String.join("; ", wrong));
        helper.assertTrue(!farAside, "it also meets a zombie two blocks beside his way");
        helper.succeed();
    }

    /** Blocks a tick: a zombie who has seen somebody. */
    static final double MOB_WALKS = 0.115;

    /** @param walks blocks it goes in every tick; the player keeps his eyes on it then */
    private static boolean kneeMeets(GameTestHelper helper, ServerPlayerPatch patch, EntityType<? extends Mob> type, Vec3 place, Vec3 walks) {
        ServerPlayer player = patch.getOriginal();
        player.setYRot(0.0F);
        Mob mob = SpecialMoveGameTests.put(helper, type, 0.0);
        if (mob instanceof Slime slime) {
            slime.setSize(1, true);
        }
        mob.setNoAi(true);
        mob.setPos(SpecialMoveGameTests.RUNWAY.add(place).subtract(walks));
        charge(patch, FightingStyle.FOLDING, clipTime -> {
            if (mob.getHealth() < mob.getMaxHealth()) {
                return;
            }
            mob.setOldPosAndRot();
            mob.setPos(mob.position().add(walks));
            if (walks.lengthSqr() > 0.0) {
                player.setYRot(TurnRound.yawTo(player.position(), mob.position()));
            }
        });
        boolean met = mob.getHealth() < mob.getMaxHealth();
        mob.discard();
        return met;
    }

    /**
     * The ram has stages. It lunges, then he fights for his balance and drags himself on, and if that meets
     * nobody either he rolls over his shoulder and lies open. A wall or an edge ends it after the lunge, and whoever he hits, or
     * blocks with a shield, stops him in the lunge.
     */
    @GameTest(template = "empty")
    public static void aRamThatMeetsNobodyDragsHimOnAndBecomesARoll(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_ram_roll", FightingStyle.BRACED);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 12, null);
        Ram open = ram(patch, () -> { });
        // He drags himself on for 1.9 blocks. The stand-in is not moved in the tick in which the next clip takes over.
        if (open.dragged() < 1.4 || open.dragged() > 2.2 || open.rolled() < 2.6 || open.rolled() > 3.8
                || Math.abs(open.busy() - SorceryConfig.STYLE.bracedRamMissSeconds.get()) > 0.11) {
            wrong.add("with nobody there " + open);
        }
        for (boolean shield : new boolean[] {false, true}) {
            Mob husk = stands(helper, 2.4);
            if (shield) {
                DropkickChaseGameTests.raisesAShield(helper, husk, 2.4);
            }
            Ram met = ram(patch, () -> { });
            husk.discard();
            if (met.dragged() >= 0.0 || met.rolled() >= 0.0) {
                wrong.add("with somebody there, shield " + shield + ", " + met);
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 12, null);
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 4, null);
        Ram edge = ram(patch, () -> { });
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 4, null);
        // The last floor block ends half a block further, and his feet are 0.3 to each side.
        if (edge.dragged() >= 0.0 || edge.rolled() < 0.0 || edge.ends() > 4.85) {
            wrong.add("with an edge at 4.5 " + edge);
        }
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 8, 4);
        Ram wall = ram(patch, () -> { });
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 8, 4);
        if (wall.dragged() >= 0.0 || wall.rolled() < 0.0 || wall.ends() > 3.25) {
            wrong.add("with a wall at 3.5 " + wall);
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Whoever the ram meets at once gets all of it, and whoever it meets late gets less, on his body and on his
     * block. The first stuns him as every hit out of a sprint, the second only as long as the Powerhouse is busy himself.
     */
    @GameTest(template = "empty")
    public static void aRamThatComesLateIsWeak(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_ram_late", FightingStyle.BRACED);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 12, null);
        float[] lost = {0.0F, 0.0F};
        for (int late = 0; late < 2; late++) {
            Mob husk = stands(helper, late == 0 ? 3.2 : 5.2);
            boolean[] thrown = {false};
            int[] stunned = {-1};
            double[] push = {0.0};
            Ram ram = ram(patch, () -> {
                if (stunned[0] < 0 && husk.getHealth() < husk.getMaxHealth()) {
                    thrown[0] = Stuns.isKnockedDown(husk);
                    stunned[0] = HoldStun.stunLeft(husk);
                    push[0] = husk.getDeltaMovement().z;
                }
            });
            lost[late] = lostBy(husk);
            int stands = (int) Math.round(SorceryConfig.STYLE.sprintOf(FightingStyle.BRACED).stun().get() * 20.0);
            boolean asItShould = late == 0 ? !thrown[0] && ram.dragged() < 0.0 && Math.abs(stunned[0] - stands) <= 2
                : !thrown[0] && ram.dragged() > 0.5 && push[0] > 0.1 && stunned[0] > 8 && Math.abs(stunned[0] - ram.waits()) <= 2;
            if (!asItShould || ram.rolled() >= 0.0) {
                wrong.add((late == 0 ? "at once: " : "late: ") + ram + ", thrown " + thrown[0] + ", stunned for " + stunned[0] + " ticks, pushed " + push[0]);
            }
        }
        double share = SorceryConfig.BALANCE.damage(DamageKey.RAM_LATE) / SorceryConfig.BALANCE.damage(DamageKey.of(FightingStyle.BRACED, OrdinaryHit.SPRINT));
        if (Math.abs(lost[1] / lost[0] - share) > 0.03) {
            wrong.add("the late one takes " + lost[1] + ", the other one " + lost[0]);
        }
        // What a guard has to pay is the impact.
        Mob blocks = stands(helper, 2.0);
        float punch = impact(patch, SorceryStyleHits.of(FightingStyle.BRACED).combo().getFirst().get(), blocks);
        float ram = impact(patch, SorceryStyleHits.of(FightingStyle.BRACED).sprint().get(), blocks) / punch;
        float drag = impact(patch, SorceryStyleHits.RAM_DRAG.get(), blocks) / punch;
        blocks.discard();
        if (Math.abs(ram - SorceryConfig.STYLE.bracedRamBlockDamage.get()) > 0.01 || Math.abs(drag - SorceryConfig.STYLE.bracedRamLateBlockDamage.get()) > 0.01) {
            wrong.add("to block it costs as much as " + ram + " punches, and late " + drag);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 12, null);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static float impact(ServerPlayerPatch patch, AttackAnimation clip, Mob target) {
        return clip.getEpicFightDamageSource(patch, target, clip.phases[0]).calculateImpact();
    }

    /** Somebody who stays where he is, so many blocks along the runway. */
    private static Mob stands(GameTestHelper helper, double ahead) {
        Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.0);
        husk.goalSelector.removeAllGoals(goal -> true);
        husk.targetSelector.removeAllGoals(goal -> true);
        husk.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, ahead));
        return husk;
    }

    /**
     * A ram from the press until he can punch again.
     *
     * @param dragged blocks he dragged himself on; -1 = he did not
     * @param rolled  blocks of the roll; -1 = there was none
     * @param busy    seconds of the roll in which he could not punch
     * @param waits   ticks in which he could not punch after the drag had met somebody
     * @param ends    how far along the runway he is at the end
     */
    private record Ram(double dragged, double rolled, double busy, int waits, double ends) {}

    private static Ram ram(ServerPlayerPatch patch, Runnable eachTick) {
        charge(patch, FightingStyle.BRACED, clipTime -> eachTick.run());
        int[] waits = {0};
        double dragged = goesOn(patch, SorceryStyleHits.RAM_DRAG, () -> {
            eachTick.run();
            waits[0] += patch.getCurrentlyAttackTriedEntities().isEmpty() || patch.getEntityState().canBasicAttack() ? 0 : 1;
        });
        int[] busy = {0};
        double rolled = goesOn(patch, SorceryStyleHits.RAM_MISS, () -> busy[0] += patch.getEntityState().canBasicAttack() ? 0 : 1);
        return new Ram(dragged, rolled, busy[0] / 20.0, waits[0], patch.getOriginal().getZ() - SpecialMoveGameTests.RUNWAY.z);
    }

    /** Plays this clip to its end, if it is the one he is in. How far did it carry him? -1 when he is in another one. */
    private static double goesOn(ServerPlayerPatch patch, AnimationAccessor<? extends ActionAnimation> clip, Runnable eachTick) {
        if (!SpecialMoveGameTests.plays(patch, clip)) {
            return -1.0;
        }
        double from = patch.getOriginal().getZ();
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && SpecialMoveGameTests.plays(patch, clip); tick++) {
            eachTick.run();
            patch.preTick();
            if (SpecialMoveGameTests.plays(patch, clip)) {
                traveller.go(patch, clip.get());
            }
        }
        return patch.getOriginal().getZ() - from;
    }

    /** With nobody there, at somebody who stands, and at somebody who walks towards him. */
    private static void checkTheWay(GameTestHelper helper, ServerPlayerPatch patch, Charge charge, List<String> wrong) {
        ServerPlayer player = patch.getOriginal();
        List<Double> alone = charge(patch, charge.style(), null);
        double furthest = Collections.max(alone);
        if (furthest < charge.goes() || furthest > charge.goes() + 0.5 || alone.getLast() < furthest - 0.5 || alone.getFirst() < 0.2) {
            wrong.add("with nobody there he goes " + alone);
        }
        for (double distance : charge.standing()) {
            Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 0.0);
            zombie.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, distance));
            double[] hit = {-1.0, 0.0};
            List<Double> places = charge(patch, charge.style(), clipTime -> {
                if (hit[0] < 0.0 && zombie.getHealth() < zombie.getMaxHealth()) {
                    hit[0] = clipTime;
                    hit[1] = player.getZ() - SpecialMoveGameTests.RUNWAY.z;
                }
            });
            zombie.discard();
            String what = "one " + distance + " blocks away: hit at " + hit[0] + " s, he was at " + hit[1] + ", went " + places;
            if (hit[0] < charge.opens() - 0.01 || hit[0] > charge.arrives() + 0.06 || hit[1] > distance - charge.standOff() + 0.3) {
                wrong.add("the limb does not meet, " + what);
            }
            if (!isOneCurve(places, distance - charge.standOff(), 0.03)) {
                wrong.add("he bursts forward or stands, " + what);
            }
        }
        // One who walks towards him: he never brakes to nothing and bursts forward then.
        for (double distance : charge.walking()) {
            player.setPos(SpecialMoveGameTests.RUNWAY);
            SpecialMoveGameTests.Walker walker = new SpecialMoveGameTests.Walker(helper, player, distance);
            List<Double> places = charge(patch, charge.style(), clipTime -> walker.walks());
            boolean met = walker.mob.getHealth() < walker.mob.getMaxHealth();
            double stood = walker.mob.getZ() - SpecialMoveGameTests.RUNWAY.z;
            walker.mob.discard();
            if (!met || !isOneCurve(places, stood - charge.standOff(), 0.04)) {
                wrong.add("one who walks from " + distance + " blocks away: went " + places + ", at last at " + stood + ", hit " + met);
            }
        }
    }

    /** In no tick before {@code until} he stands or gets much faster at once. A sprint goes 0.28 blocks in a tick. */
    private static boolean isOneCurve(List<Double> places, double until, double slowest) {
        double before = 0.28;
        for (int tick = 0; tick < places.size() && places.get(tick) < until; tick++) {
            double step = places.get(tick) - (tick == 0 ? 0.0 : places.get(tick - 1));
            if (step - before > 0.085 || step < slowest) {
                return false;
            }
            before = step;
        }
        return true;
    }

    /** An edge and a wall, both a block and a half ahead. */
    private static void checkTheEnds(GameTestHelper helper, ServerPlayerPatch patch, Charge charge, List<String> wrong) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 1, null);
        double edge = charge(patch, charge.style(), null).getLast();
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 1, null);
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 8, 2);
        double wall = charge(patch, charge.style(), null).getLast();
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 8, 2);
        // The last floor block ends half a block further, and his feet are 0.3 to each side.
        if (edge < 0.5 || edge > 1.85 || wall < 0.6 || wall > 1.25) {
            wrong.add("with an edge at 1.5 he ends at " + edge + ", with a wall at 1.5 at " + wall);
        }
    }

    /** Plays the hit out of a sprint along the runway. Answers how far he was after each tick; {@code eachTick} hears the clip's time. */
    static List<Double> charge(ServerPlayerPatch patch, FightingStyle style, @Nullable DoubleConsumer eachTick) {
        AnimationAccessor<DashAttackAnimation> hit = SorceryStyleHits.of(style).sprint();
        ServerPlayer player = patch.getOriginal();
        player.setPos(SpecialMoveGameTests.RUNWAY);
        player.setOnGround(true);
        patch.setModelYRot(0.0F, false);
        patch.preTick();
        patch.playAnimationSynchronized(hit, 0.0F);
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        List<Double> places = new ArrayList<>();
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && SpecialMoveGameTests.plays(patch, hit); tick++) {
            patch.preTick();
            if (!SpecialMoveGameTests.plays(patch, hit)) {
                break;
            }
            if (eachTick != null) {
                eachTick.accept(playing.getAnimation().get().isLinkAnimation() ? 0.0 : playing.getElapsedTime());
            }
            traveller.go(patch, hit.get());
            places.add(player.getZ() - SpecialMoveGameTests.RUNWAY.z);
        }
        return places;
    }

    /**
     * The Trickster's four hits in a row at somebody who stands beside his line of sight (the author: "if the enemy is clearly to the left, it is quite
     * easy to miss"). All four meet him, to the left and to the right. With the setting at 0 the steps carry him past, and somebody further
     * aside than the setting says does not stop him.
     */
    @GameTest(template = "empty")
    public static void theTricksterDoesNotWalkPastWhoStandsBesideHim(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_beside", FightingStyle.FOLDING);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        double before = SorceryConfig.STYLE.foldingMeetsBeside.get();
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 12, null);
        try {
            for (double ahead : new double[] {1.0, 1.5}) {
                for (double aside : new double[] {0.8, 0.0, -0.8}) {
                    SorceryConfig.STYLE.foldingMeetsBeside.set(0.9);
                    for (boolean looksAtHim : new boolean[] {false, true}) {
                        String met = series(helper, patch, aside, ahead, looksAtHim);
                        if (!met.equals("1111")) {
                            wrong.add(aside + " to the left and " + ahead + " ahead, his target " + looksAtHim + ", the four hits met him " + met);
                        }
                    }
                    SorceryConfig.STYLE.foldingMeetsBeside.set(0.0);
                    String without = series(helper, patch, aside, ahead, false);
                    if (aside != 0.0 && without.endsWith("11")) {
                        wrong.add("switched off, " + aside + " to the left and " + ahead + " ahead they met him " + without);
                    }
                }
                SorceryConfig.STYLE.foldingMeetsBeside.set(0.9);
                String far = series(helper, patch, 1.35, ahead, false);
                if (far.endsWith("1") || far.charAt(2) == '1') {
                    wrong.add("too far aside, 1.35 to the left and " + ahead + " ahead, they met him " + far);
                }
            }
        } finally {
            SorceryConfig.STYLE.foldingMeetsBeside.set(before);
            SpecialMoveGameTests.runway(helper, Blocks.AIR, 12, null);
            SorceryPlayers.get(player).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Plays the Trickster's series along the runway, each hit as soon as the window of the one before has closed. A 1 for every hit that hurt him, a 0 for the others. */
    private static String series(GameTestHelper helper, ServerPlayerPatch patch, double left, double ahead, boolean looksAtHim) {
        ServerPlayer player = patch.getOriginal();
        Vec3 place = SpecialMoveGameTests.RUNWAY.add(left, 0.0, ahead);
        Mob husk = stands(helper, ahead);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        husk.setHealth(1000.0F);
        player.setPos(SpecialMoveGameTests.RUNWAY);
        player.setOnGround(true);
        patch.setModelYRot(0.0F, false);
        // Epic Fight tells the server whom the player has looked at, and keeps that one for a while.
        patch.setAttackTarget(looksAtHim ? husk : null);
        StringBuilder met = new StringBuilder();
        for (AnimationAccessor<ComboAttackAnimation> hit : SorceryStyleHits.of(FightingStyle.FOLDING).combo()) {
            // A blow moves him: he stands where he stood again.
            husk.setPos(place);
            float health = husk.getHealth();
            patch.preTick();
            patch.playAnimationSynchronized(hit, 0.0F);
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
            SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
            float closes = hit.get().phases[0].contact + TICK;
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && SpecialMoveGameTests.plays(patch, hit)
                    && (playing.getAnimation().get().isLinkAnimation() || playing.getElapsedTime() < closes); tick++) {
                patch.preTick();
                if (SpecialMoveGameTests.plays(patch, hit)) {
                    traveller.go(patch, hit.get());
                }
            }
            met.append(husk.getHealth() < health ? '1' : '0');
        }
        patch.setAttackTarget(null);
        husk.discard();
        return met.toString();
    }

    /**
     * The last ground hit of Braced splashes over the floor. The zombie the fist meets gets the whole hit; the
     * husk beside it, out of the fist's reach, a small part of it and not the push of the last hit; a villager
     * gets nothing. Over the open air there is no splash. One swing takes one share of the Focus, although the
     * husk is hurt a tick later, and a swing whose splash alone touches somebody takes none.
     */
    @GameTest(template = "empty")
    public static void theLastHitOfBracedSplashesOverTheFloor(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_splash");
        SorceryData data = SorceryPlayers.get(player);
        data.setFightingStyle(FightingStyle.BRACED);
        data.setStyleStep(StyleStep.ECHO);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        ServerLevel level = helper.getLevel();
        ChunkPos field = new ChunkPos(BlockPos.containing(FIELD));
        level.setChunkForced(field.x, field.z, true);
        level.getChunk(field.x, field.z);
        BlockPos stand = BlockPos.containing(FIELD).below();
        List<BlockPos> floor = BlockPos.betweenClosedStream(stand.offset(-3, 0, -2), stand.offset(3, 0, 4)).map(BlockPos::immutable).toList();
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.BRACED).combo().getLast();

        floor.forEach(block -> level.setBlockAndUpdate(block, Blocks.STONE.defaultBlockState()));
        data.setFocus(1.0F);
        Mob target = put(helper, EntityType.ZOMBIE, new Vec3(0.0, 0.0, 1.2));
        Mob beside = put(helper, EntityType.HUSK, new Vec3(-1.65, 0.0, 1.2));
        Mob villager = put(helper, EntityType.VILLAGER, new Vec3(1.65, 0.0, 1.2));
        swing(player, patch, hit);
        float targetLost = lostBy(target);
        float besideLost = lostBy(beside);
        float villagerLost = lostBy(villager);
        double push = beside.getDeltaMovement().horizontalDistance();
        float focusAfterBoth = data.getFocus();

        data.setFocus(1.0F);
        Mob alone = put(helper, EntityType.HUSK, new Vec3(-1.65, 0.0, 1.2));
        swing(player, patch, hit);
        float aloneLost = lostBy(alone);
        float focusAfterSplash = data.getFocus();

        // The splash has a damage of its own in the balance profile, and the one of the hit it belongs to does not touch it.
        float[] byItsNumber = {0.0F};
        DamageConfigGameTests.with(Map.of(DamageKey.LAST_HIT_SPLASH, 0.8, DamageKey.of(FightingStyle.BRACED, OrdinaryHit.HIT_4), 3.0), () -> {
            Mob bare = DamageConfigGameTests.withoutArmor(put(helper, EntityType.HUSK, new Vec3(-1.65, 0.0, 1.2)));
            swing(player, patch, hit);
            byItsNumber[0] = lostBy(bare);
        });
        float expected = 0.8F * (1.0F + SorceryConfig.BALANCE.damage(DamageKey.FIST_BONUS)) * SorceryConfig.BALANCE.damage(DamageKey.FIST_MULTIPLIER)
            * SorceryConfig.BALANCE.damage(DamageKey.everyBlow(FightingStyle.BRACED));

        floor.forEach(block -> level.setBlockAndUpdate(block, Blocks.AIR.defaultBlockState()));
        Mob overTheAir = put(helper, EntityType.HUSK, new Vec3(-1.65, 0.0, 1.2));
        swing(player, patch, hit);
        float airLost = lostBy(overTheAir);

        level.setChunkForced(field.x, field.z, false);
        data.reset();
        helper.assertTrue(besideLost > 0.0F && besideLost < targetLost / 2.0F, "the fist took " + targetLost + ", the splash " + besideLost);
        helper.assertTrue(Math.abs(byItsNumber[0] - expected) < 0.002F, "the splash at 0.8 punches took " + byItsNumber[0] + ", expected " + expected);
        helper.assertTrue(push < 0.05, "the splash pushed the husk: " + push);
        helper.assertTrue(villagerLost == 0.0F, "the splash hurt a villager: " + villagerLost);
        helper.assertTrue(Math.abs(focusAfterBoth - 0.75F) < 0.001F, "one swing at Echo left a Focus of " + focusAfterBoth);
        helper.assertTrue(aloneLost > 0.0F && focusAfterSplash == 1.0F, "a splash alone took " + aloneLost + " and left a Focus of " + focusAfterSplash);
        helper.assertTrue(airLost == 0.0F, "a splash without a floor took " + airLost);
        helper.succeed();
    }

    /**
     * Braced's attack in the air cracks the floor once: not while he is still in the air, but when he lands, or, when he
     * is down before his fists, when they are. Over a hole nothing cracks, and nothing on the floor breaks.
     */
    @GameTest(template = "empty")
    public static void theAirAttackOfBracedCracksTheFloorWhenHeIsDown(GameTestHelper helper) {
        // A joined player, because only a client is told of the cracks.
        ServerPlayer player = TestPlayers.join(helper);
        SorceryPlayers.get(player).awaken();
        List<BlockPos> floor = BlockPos.betweenClosedStream(0, 0, 0, 2, 0, 2).map(BlockPos::immutable).toList();
        floor.forEach(block -> helper.setBlock(block, Blocks.STONE));
        BlockPos torch = new BlockPos(0, 1, 0);
        helper.setBlock(torch, Blocks.TORCH);
        // The server tells a client only about chunks it has sent.
        helper.runAfterDelay(20, () -> {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            helper.assertTrue(patch != null, "Epic Fight made no player object for the player");
            helper.assertTrue(helper.getLevel().getChunkSource().chunkMap.getPlayers(player.chunkPosition(), false).contains(player),
                "the server has not sent him the chunk he stands in");
            SorceryPlayers.get(player).setFightingStyle(FightingStyle.BRACED);
            AnimationAccessor<? extends AttackAnimation> hammer = SorceryStyleHits.of(FightingStyle.BRACED).air();

            int inTheAir = cracksOf(player, patch, hammer, false);
            int landed = cracksUntilItEnds(player, patch, hammer);
            int downBefore = cracksOf(player, patch, hammer, true);
            int ofAnotherStyle = cracksOf(player, patch, SorceryStyleHits.of(FightingStyle.STEP_IN).air(), true);
            // The foot that brakes Final Blow cracks it too, whether somebody is hit or not.
            int ofFinalBlow = cracksOf(player, patch, SorcerySpecials.FINAL_BLOW, true);
            boolean whole = floor.stream().allMatch(block -> helper.getBlockState(block).is(Blocks.STONE)) && helper.getBlockState(torch).is(Blocks.TORCH);
            floor.forEach(block -> helper.setBlock(block, Blocks.AIR));
            int overAHole = cracksOf(player, patch, hammer, true);

            helper.assertTrue(inTheAir == 0 && landed == 1, "in the air " + inTheAir + " times, when he landed " + landed
                + ", down before his fists " + downBefore);
            helper.assertTrue(downBefore == 1, "down before his fists: " + downBefore + " times");
            helper.assertTrue(ofAnotherStyle == 0, "Step-in's attack in the air: " + ofAnotherStyle + " times");
            helper.assertTrue(ofFinalBlow == 1, "Final Blow: " + ofFinalBlow + " times");
            helper.assertTrue(overAHole == 0, "over a hole " + overAHole + " times");
            helper.assertTrue(whole, "the cracks broke a block");
            helper.succeed();
        });
    }

    /** Begins this hit and plays it to its end; in the air he hangs in the struck pose instead. How often did the floor crack? */
    private static int cracksOf(ServerPlayer player, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit, boolean onTheFloor) {
        player.setOnGround(onTheFloor);
        patch.playAnimationInstantly(hit);
        return countCracks(player, patch, hit);
    }

    /** He lands in the struck pose. */
    private static int cracksUntilItEnds(ServerPlayer player, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        player.setOnGround(true);
        return countCracks(player, patch, hit);
    }

    private static int countCracks(ServerPlayer player, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        TestPlayers.forgetReceived(player);
        AnimationPlayer playing = patch.getServerAnimator().animationPlayer;
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && hit.registryName().equals(playing.getRealAnimation().registryName()); tick++) {
            patch.preTick();
        }
        return TestPlayers.received(player, SPCreateTerrainFracture.class).size();
    }

    /**
     * The wide sweep of Braced meets one zombie and, a tick later, a second one. Both are hurt, but it is one
     * swing: one share of the Focus is spent. When the first one lies on
     * the floor, which Epic Fight takes for a blocked hit, the Focus goes into the second.
     */
    @GameTest(template = "empty")
    public static void aSwingThatMeetsTwoCountsOnce(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_two_in_a_swing");
        SorceryData data = SorceryPlayers.get(player);
        data.setFightingStyle(FightingStyle.BRACED);
        data.setStyleStep(StyleStep.ECHO);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        patch.toEpicFightMode(false);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        ServerLevel level = helper.getLevel();
        ChunkPos field = new ChunkPos(BlockPos.containing(FIELD));
        level.setChunkForced(field.x, field.z, true);
        level.getChunk(field.x, field.z);
        AnimationAccessor<? extends AttackAnimation> sweep = SorceryStyleHits.of(FightingStyle.BRACED).combo().get(1);
        // The right fist sweeps from his right (-x) to his left.
        Vec3 right = new Vec3(-0.6, 0.0, 0.8);
        Vec3 left = new Vec3(1.0, 0.0, 0.8);

        data.setFocus(1.0F);
        Mob first = put(helper, EntityType.ZOMBIE, right);
        Mob second = put(helper, EntityType.ZOMBIE, left);
        for (Mob mob : List.of(first, second)) {
            player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(mob.getUUID());
        }
        swing(player, patch, sweep);
        float firstLost = lostBy(first);
        float secondLost = lostBy(second);
        float focusLeft = data.getFocus();

        data.setFocus(1.0F);
        Mob lying = put(helper, EntityType.ZOMBIE, right);
        Mob standing = put(helper, EntityType.ZOMBIE, left);
        Stuns.knockDown(lying);
        swing(player, patch, sweep);
        float lyingLost = lostBy(lying);
        float standingLost = lostBy(standing);
        float focusLeftThen = data.getFocus();

        level.setChunkForced(field.x, field.z, false);
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        data.reset();
        helper.assertTrue(firstLost > 0.0F && secondLost > 0.0F, "the first lost " + firstLost + ", the second " + secondLost);
        helper.assertTrue(Math.abs(focusLeft - 0.75F) < 0.001F, "the Focus left is " + focusLeft);
        helper.assertTrue(lyingLost == 0.0F && standingLost > 0.0F && Math.abs(focusLeftThen - 0.75F) < 0.001F,
            "beside one on the floor, who lost " + lyingLost + ": the other lost " + standingLost + ", the Focus left is " + focusLeftThen);
        helper.succeed();
    }

    /** Puts a mob at this place, seen from the player, who looks along +z. */
    private static Mob put(GameTestHelper helper, EntityType<? extends Mob> type, Vec3 place) {
        Mob mob = type.create(helper.getLevel());
        helper.assertTrue(mob != null, "no " + type + " could be made");
        mob.setPos(FIELD.add(place));
        helper.assertTrue(helper.getLevel().addFreshEntity(mob), "the mob could not be put into the world");
        return mob;
    }

    /** The health this fresh mob has lost. Takes it out of the world. */
    private static float lostBy(Mob mob) {
        mob.discard();
        return mob.getMaxHealth() - mob.getHealth();
    }

    /** Plays a hit from start to end at whoever stands there. */
    private static void swing(ServerPlayer player, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        swing(player, patch, hit, () -> { });
    }

    private static void swing(ServerPlayer player, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit, Runnable afterTick) {
        player.moveTo(FIELD.x, FIELD.y, FIELD.z, 0.0F, 0.0F);
        // Epic Fight remembers where the player was a tick ago and looks for targets along the way from there.
        patch.preTick();
        AnimationPlayer playing = patch.getServerAnimator().animationPlayer;
        patch.playAnimationInstantly(hit);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && hit.registryName().equals(playing.getRealAnimation().registryName()); tick++) {
            patch.preTick();
            // The world's clock stands still inside a test. In the game a tick has passed, so what counts "in
            // the same tick" must not help here.
            OncePerSwing.aTickPasses(player);
            afterTick.run();
        }
        // The second impact is not looked at.
        DivergentFist.forgetAfterDeath(player);
    }

    /** The Trickster's knee and his kick in the air: they reach an enemy at 1.2 blocks only with the way he runs or flies. */
    private static boolean needsHimClose(FightingStyle style, AnimationAccessor<? extends AttackAnimation> hit) {
        SorceryStyleHits.Hits own = SorceryStyleHits.of(style);
        return style == FightingStyle.FOLDING && (hit == own.sprint() || hit == own.air());
    }

    /** Plays a hit from start to end at a fresh zombie. Returns the clip time of every loss of health. */
    private static List<Float> playAndCount(GameTestHelper helper, ServerPlayer player, ServerPlayerPatch patch,
                                            AnimationAccessor<? extends AttackAnimation> hit, double distance) {
        return playAndCount(helper, player, patch, hit, distance, zombie -> { });
    }

    /** @param atTheEnd what is asked of the zombie when the hit is over */
    private static List<Float> playAndCount(GameTestHelper helper, ServerPlayer player, ServerPlayerPatch patch,
                                            AnimationAccessor<? extends AttackAnimation> hit, double distance, Consumer<Zombie> atTheEnd) {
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
        atTheEnd.accept(zombie);
        zombie.discard();
        return losses;
    }
}
