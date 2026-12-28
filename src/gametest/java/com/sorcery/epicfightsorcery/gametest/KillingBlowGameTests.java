package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.put;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.rules.HeldStill;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlow;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlowRules;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the killing blow ({@code combat/rules/KillingBlow}): whoever dies of the closing blow of a special or of the last hit of a
 * series flies further and lies on the floor before his body is gone. A living enemy is thrown as before.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KillingBlowGameTests {
    private KillingBlowGameTests() {}

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TICKS = SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE;
    private static final int RUNWAY_BLOCKS = 14;
    /** Half a block for the first tick, in which Epic Fight's own death still moves him, and for a floor that is not quite even in numbers. */
    private static final double ABOUT = 0.5;

    /** A blow, the way of a real one. @param normal blocks it throws a living zombie, by the settings */
    private record Blow(String name, FightingStyle style, double ahead, double normal, KillingBlowRules.Throw way, Consumer<ServerPlayerPatch> begins) {

        private static Blow of(SpecialMove move, SpecialHit hit, double ahead) {
            double normal = KillingBlowRules.flies(SorceryConfig.SPECIAL.push(hit), FightingStyleRules.liftSpeed(SorceryConfig.SPECIAL.lift(hit), 0.08), 0.08);
            return new Blow(move.id(), hit.style(), ahead, normal, hit.whenItKills(), patch -> SpecialMoves.start(patch, move));
        }

        private static Blow lastHitOf(FightingStyle style) {
            return new Blow(style.id() + ", last hit", style, 1.2, SorceryConfig.STYLE.finisher(style).knockbackBlocks(),
                FightingStyleRules.lastHitBends(style) ? KillingBlowRules.Throw.INTO_THE_BODY : KillingBlowRules.Throw.AHEAD,
                patch -> patch.playAnimationSynchronized(SorceryStyleHits.of(style).combo().getLast(), 0.0F));
        }

        private double wanted() {
            return KillingBlowRules.blocks(normal, SorceryConfig.STYLE.killingBlowTimes.get().floatValue(), way);
        }
    }

    /**
     * @param hit     the blow has taken health
     * @param flew    blocks from where he was hit to where he lies, or stood last
     * @param up      the highest he was
     * @param lies    he was on the floor and lay still at the end
     * @param dropped blocks from where he was hit to what he has dropped; -1 = nothing
     */
    private record Seen(boolean hit, double flew, double up, boolean lies, double dropped) {}

    private static Seen strike(GameTestHelper helper, Blow blow, EntityType<? extends Mob> type, boolean kills) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_killing_blow", blow.style);
        ServerPlayerPatch patch = patchOf(helper, player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SpecialCooldowns.clear(player);
        player.setPos(RUNWAY);
        patch.setModelYRot(0.0F, false);
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        patch.preTick();
        Mob enemy = put(helper, type, 0.0);
        if (!kills) {
            // Not for the others: whoever Epic Fight does not know weighs as much as he has health.
            enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        }
        enemy.setHealth(kills ? 0.2F : 400.0F);
        // What another test has left lying near.
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(RUNWAY, RUNWAY).inflate(24.0)).forEach(ItemEntity::discard);
        // He does not walk, and he has something that he always drops.
        enemy.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        // Nor does a silverfish slip into the stone under it.
        enemy.goalSelector.removeAllGoals(goal -> true);
        enemy.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND));
        enemy.setGuaranteedDrop(EquipmentSlot.MAINHAND);
        enemy.setPos(RUNWAY.add(0.0, 0.0, blow.ahead));
        enemy.setOnGround(true);
        float health = enemy.getHealth();
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        Vec3 stood = null;
        double up = 0.0;
        boolean lies = false;
        blow.begins.accept(patch);
        for (int tick = 0; tick < TICKS && !enemy.isRemoved(); tick++) {
            Vec3 before = enemy.position();
            patch.preTick();
            if (patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof ActionAnimation clip) {
                traveller.go(patch, clip);
            }
            SpecialMoves.tick(patch);
            stood = stood == null && enemy.getHealth() < health ? before : stood;
            tick(enemy);
            if (stood != null) {
                up = Math.max(up, enemy.getY() - stood.y);
                lies = enemy.onGround() && enemy.position().subtract(before).horizontalDistance() < 0.02;
            }
        }
        double dropped = -1.0;
        if (stood != null) {
            for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(stood, stood).inflate(12.0))) {
                dropped = Math.max(dropped, item.position().subtract(stood).horizontalDistance());
                item.discard();
            }
        }
        double flew = stood == null ? 0.0 : enemy.position().subtract(stood).horizontalDistance();
        enemy.discard();
        DivergentFist.forgetAfterDeath(player);
        SpecialCooldowns.clear(player);
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
        return new Seen(stood != null, flew, up, lies, dropped);
    }

    private static void measure(GameTestHelper helper, List<Blow> blows, List<EntityType<? extends Mob>> types) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, RUNWAY_BLOCKS, null);
        for (Blow blow : blows) {
            for (EntityType<? extends Mob> type : types) {
                Seen dead = strike(helper, blow, type, true);
                LOGGER.info("{} kills a {}: {}, wanted {} blocks", blow.name, type.toShortString(), dead, blow.wanted());
                if (!dead.hit || Math.abs(dead.flew - blow.wanted()) > ABOUT + blow.wanted() * 0.15 || dead.up < 0.15 || !dead.lies || dead.dropped < 0.0 || dead.dropped > 1.0) {
                    wrong.add(blow.name + " kills a " + type.toShortString() + ": " + dead + ", wanted " + blow.wanted() + " blocks");
                }
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, RUNWAY_BLOCKS, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** One special of each style whose blow leaves a living enemy on his feet. Those with weight are in {@link HeavyImpactGameTests}. */
    @GameTest(template = "empty")
    public static void whoeverDiesOfASpecialFliesFurtherAndLies(GameTestHelper helper) {
        measure(helper, List.of(Blow.of(SpecialMove.TWO_HAND_PUSH, SpecialHit.TWO_HAND_PUSH, 1.6), Blow.of(SpecialMove.KNEE_UP, SpecialHit.KNEE_UP, 1.0),
            Blow.of(SpecialMove.LIVER_BLOW, SpecialHit.LIVER_BLOW, 1.0), Blow.of(SpecialMove.SHOULDER_SHOVE, SpecialHit.SHOULDER_SHOVE, 1.4),
            Blow.of(SpecialMove.CHASE_FORWARD, SpecialHit.CHASE_FORWARD, 2.0)), List.of(EntityType.HUSK));
    }

    /** The last hits of the four series. */
    @GameTest(template = "empty")
    public static void whoeverDiesOfALastHitFliesFurtherAndLies(GameTestHelper helper) {
        List<Blow> blows = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            blows.add(Blow.lastHitOf(style));
        }
        measure(helper, blows, List.of(EntityType.HUSK));
    }

    /** A creeper dies its own death, and a silverfish has no clip at all: both are only pushed. */
    @GameTest(template = "empty")
    public static void whoeverHasNoHumansBodyFliesToo(GameTestHelper helper) {
        measure(helper, List.of(Blow.of(SpecialMove.TWO_HAND_PUSH, SpecialHit.TWO_HAND_PUSH, 1.6)), List.of(EntityType.CREEPER, EntityType.SILVERFISH));
    }

    /**
     * Not only the one he strikes, but everybody whom the blows before have left half a heart. The first two blows of Return Blow
     * have spared two husks at his sides and one behind a wall, and a healthy one stands there too. When the last blow lands ahead of him, the two die
     * in the same tick and fly away from him. When it meets nobody, they live.
     */
    @GameTest(template = "empty")
    public static void theLastBlowTakesEverybodyItHasSpared(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, RUNWAY_BLOCKS, null);
        for (boolean lands : new boolean[] {true, false}) {
            ServerPlayer player = sorcerer(helper, "sorcery_test_takes_along", FightingStyle.DIVERGENT);
            ServerPlayerPatch patch = patchOf(helper, player);
            SpecialCooldowns.clear(player);
            player.setPos(RUNWAY);
            Mob ahead = husk(helper, 0.0, lands ? 1.1 : 9.0);
            // Far enough aside that no fist finds them, nor the one he draws back.
            Mob right = husk(helper, -2.2, 0.4);
            Mob left = husk(helper, 2.2, 0.4);
            Mob healthy = husk(helper, 0.2, -1.5);
            Mob hidden = husk(helper, -2.6, -1.6);
            List<BlockPos> wall = List.of(BlockPos.containing(RUNWAY.add(-1.6, 0.0, -1.0)), BlockPos.containing(RUNWAY.add(-1.6, 1.0, -1.0)),
                BlockPos.containing(RUNWAY.add(-1.6, 0.0, -2.0)), BlockPos.containing(RUNWAY.add(-1.6, 1.0, -2.0)));
            wall.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
            List<Mob> spared = List.of(right, left, hidden);
            spared.forEach(mob -> mob.setHealth(1.5F));
            boolean[] struck = {false};
            int[] tick = {0};
            int[] last = {-1};
            int[] died = {-1, -1};
            float[] health = {ahead.getHealth()};
            int[] blows = {0};
            SpecialMoveGameTests.play(patch, SpecialMove.RETURN_BLOW, time -> {
                if (!struck[0]) {
                    struck[0] = true;
                    SpecialAnimation clip = SorcerySpecials.RETURN_BLOW.get();
                    SpecialBlows.during(patch, SpecialHit.RETURN_RIGHT_JAB, () -> spared.forEach(mob ->
                        patch.attack(clip.getEpicFightDamageSource(patch, mob, clip.phases[0]), mob, InteractionHand.MAIN_HAND)));
                }
                if (ahead.getHealth() < health[0]) {
                    health[0] = ahead.getHealth();
                    last[0] = ++blows[0] == 3 ? tick[0] : last[0];
                }
                died[0] = died[0] < 0 && right.isDeadOrDying() ? tick[0] : died[0];
                died[1] = died[1] < 0 && left.isDeadOrDying() ? tick[0] : died[1];
                tick[0]++;
                tick(right);
                tick(left);
            });
            double wentRight = right.position().subtract(RUNWAY.add(-2.2, 0.0, 0.4)).horizontalDistance();
            double wentLeft = left.position().subtract(RUNWAY.add(2.2, 0.0, 0.4)).horizontalDistance();
            boolean asMeant = lands ? last[0] >= 0 && died[0] == last[0] && died[1] == last[0] && wentRight > 1.0 && wentLeft > 1.0
                : died[0] < 0 && died[1] < 0 && right.getHealth() <= 1.0F;
            String seen = "the last blow lands in tick " + last[0] + ", the two at his sides die in " + died[0] + " and " + died[1] + " and fly " + wentRight + " and "
                + wentLeft + " blocks, behind the wall " + hidden.getHealth() + " health, the healthy one " + healthy.getHealth();
            LOGGER.info("Return Blow with somebody ahead {}: {}", lands, seen);
            if (!asMeant || hidden.isDeadOrDying() || healthy.getHealth() < healthy.getMaxHealth()) {
                wrong.add("somebody ahead " + lands + ": " + seen);
            }
            List.of(ahead, right, left, healthy, hidden).forEach(Mob::discard);
            wall.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            SpecialCooldowns.clear(player);
            SorceryPlayers.get(player).reset();
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, RUNWAY_BLOCKS, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Whoever the Brawler kills knocks down the enemies his body flies into. A husk into three slimes, a husk into two husks, and a slime
     * into two husks, which splits where it lands. Nobody loses health, a cow in the way and a husk beside it stay as they are, and out of a blow of the
     * Powerhouse nobody falls.
     */
    @GameTest(template = "empty")
    public static void whoeverTheBrawlerKillsKnocksOthersDown(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, RUNWAY_BLOCKS, null);
        for (FightingStyle style : List.of(FightingStyle.STEP_IN, FightingStyle.BRACED)) {
            for (String crowd : List.of("a husk into slimes", "a husk into husks", "a slime into husks")) {
                ServerPlayer player = sorcerer(helper, "sorcery_test_flying_body", style);
                player.setPos(RUNWAY);
                Mob body = crowd.startsWith("a slime") ? slime(helper, 0.0, 1.2) : husk(helper, 0.0, 1.2);
                List<Mob> inTheWay = crowd.endsWith("slimes") ? List.of(slime(helper, 0.0, 2.6), slime(helper, 0.5, 3.6), slime(helper, -0.5, 3.8))
                    : List.of(husk(helper, 0.1, 2.6), husk(helper, -0.2, 3.7));
                Mob beside = husk(helper, 1.9, 3.0);
                Mob cow = put(helper, EntityType.COW, 0.0);
                cow.goalSelector.removeAllGoals(goal -> true);
                cow.setPos(RUNWAY.add(-0.3, 0.0, 5.6));
                List<Mob> all = new ArrayList<>(inTheWay);
                all.addAll(List.of(beside, cow));
                List<Vec3> stood = all.stream().map(Mob::position).toList();
                List<Float> health = all.stream().map(Mob::getHealth).toList();
                boolean[] fell = new boolean[all.size()];
                body.kill();
                KillingBlow.notes(player, body, RUNWAY, 3.5F, 0.3F, KillingBlowRules.Throw.AHEAD);
                double landed = 0.0;
                for (int tick = 0; tick < 40; tick++) {
                    KillingBlow.tick(player);
                    for (int one = 0; one < all.size(); one++) {
                        fell[one] |= Stuns.isKnockedDown(all.get(one)) || HeldStill.isHeld(all.get(one));
                    }
                    if (!body.isRemoved()) {
                        tick(body);
                        landed = body.getZ() - RUNWAY.z;
                    }
                    all.forEach(KillingBlowGameTests::tick);
                }
                double childrenAt = helper.getLevel().getEntitiesOfClass(Slime.class, new AABB(RUNWAY, RUNWAY).inflate(24.0), slime -> !all.contains(slime)).stream()
                    .mapToDouble(slime -> slime.getZ() - RUNWAY.z).average().orElse(-1.0);
                StringBuilder seen = new StringBuilder(crowd + " by " + style.id() + ": the body landed " + landed + " ahead, small slimes at " + childrenAt);
                boolean right = landed > 4.0 && (childrenAt < 0.0 ? !(body instanceof Slime) : Math.abs(childrenAt - landed) < 1.0);
                for (int one = 0; one < all.size(); one++) {
                    double went = all.get(one).getZ() - stood.get(one).z;
                    boolean should = style == FightingStyle.STEP_IN && one < inTheWay.size();
                    right &= fell[one] == should && all.get(one).getHealth() == health.get(one) && (should ? went > 0.2 && went < 2.0 : Math.abs(went) < 0.6);
                    seen.append("; ").append(all.get(one).getType().toShortString()).append(" fell ").append(fell[one]).append(", went ").append(went);
                }
                LOGGER.info("{}", seen);
                if (!right) {
                    wrong.add(seen.toString());
                }
                all.forEach(Mob::discard);
                helper.getLevel().getEntitiesOfClass(Slime.class, new AABB(RUNWAY, RUNWAY).inflate(24.0)).forEach(Slime::discard);
                body.discard();
                SorceryPlayers.get(player).reset();
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, RUNWAY_BLOCKS, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void tick(Mob mob) {
        EventHooks.fireEntityTickPre(mob);
        mob.tick();
        EventHooks.fireEntityTickPost(mob);
    }

    /** A middle one that does not hop, so many blocks to the left of the player and ahead of him. */
    private static Mob slime(GameTestHelper helper, double beside, double ahead) {
        Slime slime = put(helper, EntityType.SLIME, 0.0);
        slime.setSize(2, true);
        slime.goalSelector.removeAllGoals(goal -> true);
        slime.setPos(RUNWAY.add(beside, 0.0, ahead));
        slime.setOnGround(true);
        return slime;
    }

    /** One who does not walk and has health enough, so many blocks to the left of the player and ahead of him. */
    private static Mob husk(GameTestHelper helper, double beside, double ahead) {
        Mob husk = put(helper, EntityType.HUSK, 0.0);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        husk.setHealth(200.0F);
        husk.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        husk.setPos(RUNWAY.add(beside, 0.0, ahead));
        husk.setOnGround(true);
        return husk;
    }

    /** Nothing changes for a living enemy, and an ordinary hit that kills throws nobody. */
    @GameTest(template = "empty")
    public static void theLivingAndTheOrdinaryHitsStayAsTheyWere(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, RUNWAY_BLOCKS, null);
        List<String> wrong = new ArrayList<>();
        for (Blow blow : List.of(Blow.of(SpecialMove.SHOULDER_SHOVE, SpecialHit.SHOULDER_SHOVE, 1.4), Blow.lastHitOf(FightingStyle.DIVERGENT), Blow.lastHitOf(FightingStyle.STEP_IN))) {
            Seen alive = strike(helper, blow, EntityType.HUSK, false);
            LOGGER.info("{} at a living husk: {}, the settings say {} blocks", blow.name, alive, blow.normal);
            if (!alive.hit || Math.abs(alive.flew - blow.normal) > ABOUT || alive.up > 0.1 || alive.dropped >= 0.0) {
                wrong.add(blow.name + " at a living husk: " + alive + ", the settings say " + blow.normal + " blocks");
            }
        }
        for (FightingStyle style : FightingStyle.values()) {
            Seen first = strike(helper, new Blow("first hit", style, 1.0, 0.0, KillingBlowRules.Throw.AHEAD,
                patch -> patch.playAnimationSynchronized(SorceryStyleHits.of(style).combo().getFirst(), 0.0F)), EntityType.HUSK, true);
            LOGGER.info("{}, first hit, kills: {}", style.id(), first);
            if (!first.hit || first.flew > 1.3 || first.up > 0.1) {
                wrong.add(style.id() + ", the first hit kills: " + first);
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, RUNWAY_BLOCKS, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
