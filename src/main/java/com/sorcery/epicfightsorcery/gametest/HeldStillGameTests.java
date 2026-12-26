package com.sorcery.epicfightsorcery.gametest;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.HeldStill;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.special.ChaseState;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the hold for whoever Epic Fight does not animate ({@code combat/HeldStill}): the specials with more than one blow against
 * slimes (the author plays against them, Dec 26), and that the hold always ends. The slide has its own in {@link SlideGameTests}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HeldStillGameTests {

    private HeldStillGameTests() {
    }

    private static final Logger LOGGER = LogUtils.getLogger();

    /** So long a hold takes in the tests below, in seconds and in ticks with what is added for safety. */
    private static final float HELD = 0.5F;
    private static final int HELD_AT_MOST = 13;

    /** @param blows how many it has, all of them meant for the same enemy */
    private record Case(FightingStyle style, SpecialMove move, int blows) {}

    /** A slime as light as in the game: its health is its size squared, and Epic Fight weighs by that. */
    private static Slime slime(GameTestHelper helper, int size, double ahead) {
        Slime slime = SpecialMoveGameTests.put(helper, EntityType.SLIME, ahead);
        slime.setSize(size, true);
        slime.setYRot(180.0F);
        slime.setOnGround(true);
        return slime;
    }

    private static void tick(Mob mob) {
        EventHooks.fireEntityTickPre(mob);
        mob.tick();
        EventHooks.fireEntityTickPost(mob);
    }

    private static void floor(GameTestHelper helper, Block block) {
        BlockPos middle = BlockPos.containing(SpecialMoveGameTests.FIELD).below();
        BlockPos.betweenClosed(middle.offset(-4, 0, -4), middle.offset(4, 0, 6)).forEach(place -> helper.getLevel().setBlockAndUpdate(place, block.defaultBlockState()));
    }

    /** All blows of a special meet a slime that hops about by itself, a small one and a middle one, and it dies of the last one alone. */
    @GameTest(template = "empty")
    public static void everyBlowOfASpecialMeetsASlime(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        floor(helper, Blocks.STONE);
        for (Case tried : List.of(new Case(FightingStyle.DIVERGENT, SpecialMove.RETURN_BLOW, 3), new Case(FightingStyle.STEP_IN, SpecialMove.COUNTER_BARRAGE, 19),
                new Case(FightingStyle.BRACED, SpecialMove.BRACE_ANSWER, 1), new Case(FightingStyle.FOLDING, SpecialMove.CHASE_STORM, 8),
                new Case(FightingStyle.FOLDING, SpecialMove.CHASE_TOP, 6))) {
            for (int size : new int[] {1, 2}) {
                ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_slimes", tried.style());
                ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
                player.getAbilities().invulnerable = false;
                Slime slime = slime(helper, size, 1.1);
                float[] health = {slime.getHealth()};
                int[] landed = {0};
                int[] diedOf = {0};
                double[] furthest = {0.0};
                boolean[] struck = {false};
                Vec3 stood = slime.position();
                SpecialMoveGameTests.play(patch, tried.move(), time -> {
                    boolean waits = SpecialMoveGameTests.plays(patch, SorcerySpecials.BRACE) || SorcerySpecials.COUNTER_STANCES.stream()
                        .anyMatch(stance -> SpecialMoveGameTests.plays(patch, stance));
                    if (!struck[0] && waits && time >= 0.5) {
                        struck[0] = true;
                        patch.tryHurt(slime.damageSources().mobAttack(slime), 1.0F);
                    }
                    if (slime.getHealth() < health[0]) {
                        landed[0]++;
                        health[0] = slime.getHealth();
                    }
                    diedOf[0] = diedOf[0] == 0 && slime.isDeadOrDying() ? landed[0] : diedOf[0];
                    // It hops from the first blow on: until then it stands, or it would not be there when the first one comes.
                    if (landed[0] > 0 && !slime.isRemoved()) {
                        tick(slime);
                        furthest[0] = Math.max(furthest[0], slime.isDeadOrDying() ? 0.0 : slime.position().subtract(stood).horizontalDistance());
                    }
                });
                if (landed[0] != tried.blows() || diedOf[0] != tried.blows() && slime.isDeadOrDying()) {
                    wrong.add(tried.move() + " at size " + size + ": " + landed[0] + " of " + tried.blows() + " blows landed, it died of number " + diedOf[0]
                        + ", went " + furthest[0] + " blocks before");
                }
                helper.getLevel().getEntitiesOfClass(Slime.class, new AABB(BlockPos.containing(SpecialMoveGameTests.FIELD)).inflate(60.0)).forEach(Slime::discard);
                player.setData(SorceryAttachments.CHASE, new ChaseState());
                SorceryPlayers.get(player).reset();
            }
        }
        floor(helper, Blocks.AIR);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Held, it does not hop, walk, or fly from a push of somebody else, and in the air it only falls. Then it is free, also when the
     * second blow never comes, and at once when the last one has landed. A chicken is held the same way; a golem, a zombie and a
     * player are not.
     */
    @GameTest(template = "empty")
    public static void theHoldStopsEveryMovementAndAlwaysEnds(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_held_still", FightingStyle.STEP_IN);
        List<String> wrong = new ArrayList<>();
        floor(helper, Blocks.STONE);
        for (EntityType<? extends Mob> type : List.of(EntityType.SLIME, EntityType.CHICKEN)) {
            Mob mob = type == EntityType.SLIME ? slime(helper, 1, 2.0) : SpecialMoveGameTests.put(helper, type, 2.0);
            mob.setPos(mob.position().add(0.0, 0.6, 0.0));
            mob.setDeltaMovement(0.2, 0.4, 0.2);
            HoldStun.halfABlow(player, mob, HELD);
            Vec3 stood = mob.position();
            double aside = 0.0;
            double up = 0.0;
            int held = 0;
            while (HeldStill.isHeld(mob) && held < 100) {
                mob.knockback(1.0, 0.0, 1.0);
                tick(mob);
                held++;
                aside = Math.max(aside, mob.position().subtract(stood).horizontalDistance());
                up = Math.max(up, mob.getY() - stood.y);
            }
            boolean down = mob.onGround();
            mob.knockback(1.0, 0.0, 1.0);
            boolean pushedAgain = mob.getDeltaMovement().horizontalDistance() > 0.1;
            HoldStun.halfABlow(player, mob, HELD);
            boolean heldAgain = HeldStill.isHeld(mob);
            HoldStun.seriesOver(mob);
            if (held < 10 || held > HELD_AT_MOST || aside > 0.05 || up > 0.01 || !down || !pushedAgain || !heldAgain || HeldStill.isHeld(mob)) {
                wrong.add(type.toShortString() + ": held for " + held + " ticks, went " + aside + " aside and " + up + " up, fell down " + down + ", can be pushed after it "
                    + pushedAgain + ", held again " + heldAgain + ", held after the last blow " + HeldStill.isHeld(mob));
            }
            mob.discard();
        }
        for (EntityType<? extends Mob> type : List.of(EntityType.IRON_GOLEM, EntityType.ZOMBIE)) {
            Mob mob = SpecialMoveGameTests.put(helper, type, 2.0);
            HoldStun.halfABlow(player, mob, HELD);
            if (HeldStill.isHeld(mob)) {
                wrong.add("a " + type.toShortString() + " has a hold of his own and got this one");
            }
            mob.discard();
        }
        HoldStun.halfABlow(player, player, HELD);
        if (HeldStill.isHeld(player)) {
            wrong.add("a player was held");
        }
        floor(helper, Blocks.AIR);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Whatever throws, the light ones start at most one and a half times as fast as a zombie, and so they slide as much further. */
    @GameTest(template = "empty")
    public static void nobodyLightFliesOutOfSight(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        // A zombie weighs a little more than the weight that counts, and up to a twentieth of a push may not move it.
        double most = SorceryConfig.STYLE_LIGHT_FLY_TIMES.get() * 1.2;
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_light_throw", style);
            ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
            Vec3 from = player.position();
            Map<String, Consumer<Mob>> throwing = new LinkedHashMap<>();
            throwing.put("a push of two blocks", mob -> SpecialMoves.push(mob, 2.0F, from));
            throwing.put("the last hit", mob -> FightingStyleEffects.finish(mob, new FightingStyleRules.Finisher(0.0F, 2.0F), Stuns::apply, from));
            throwing.put("the hit in the air", mob -> mob.hurt(patch.getDamageSource(SorceryStyleHits.of(style).air(), InteractionHand.MAIN_HAND), 0.1F));
            throwing.put("the hit out of a run", mob -> mob.hurt(patch.getDamageSource(SorceryStyleHits.of(style).sprint(), InteractionHand.MAIN_HAND), 0.1F));
            throwing.forEach((what, blow) -> {
                double zombie = speedAfter(SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.0), blow);
                for (EntityType<? extends Mob> light : List.of(EntityType.SLIME, EntityType.SILVERFISH, EntityType.CHICKEN)) {
                    double speed = speedAfter(light == EntityType.SLIME ? slime(helper, 1, 1.0) : SpecialMoveGameTests.put(helper, light, 1.0), blow);
                    LOGGER.info("{}, {}: a zombie starts with {}, {} with {}", style.id(), what, zombie, light.toShortString(), speed);
                    if (speed > zombie * most + 0.05) {
                        wrong.add(style.id() + ", " + what + ": a zombie starts with " + zombie + ", " + light.toShortString() + " with " + speed);
                    }
                }
            });
            SorceryPlayers.get(player).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static double speedAfter(Mob mob, Consumer<Mob> blow) {
        mob.setDeltaMovement(Vec3.ZERO);
        blow.accept(mob);
        double speed = mob.getDeltaMovement().horizontalDistance();
        mob.discard();
        return speed;
    }

    /** A blow after which the attack goes on moves a small slime no further than a zombie; Epic Fight would send it twenty times as far. */
    @GameTest(template = "empty")
    public static void aLeapDoesNotSendASmallSlimeOutOfReach(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_light", FightingStyle.FOLDING);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        double[] speeds = new double[2];
        for (int which = 0; which < 2; which++) {
            Mob mob = which == 0 ? SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.0) : slime(helper, 1, 1.0);
            int index = which;
            float before = mob.getHealth();
            SpecialMoveGameTests.play(patch, SpecialMove.CHASE_STORM, time -> {
                if (mob.getHealth() < before && speeds[index] == 0.0) {
                    speeds[index] = mob.getDeltaMovement().horizontalDistance();
                }
            });
            mob.discard();
            player.setData(SorceryAttachments.CHASE, new ChaseState());
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(speeds[0] > 0.0 && Math.abs(speeds[0] - speeds[1]) < 0.02, "the first kick of the storm moves a zombie with " + speeds[0]
            + " and a small slime with " + speeds[1]);
        helper.succeed();
    }
}
