package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.dev.testui.EnemyState.Kind;
import com.sorcery.epicfightsorcery.dev.testui.EnemyState;
import com.sorcery.epicfightsorcery.dev.testui.EnemyWatch;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * GameTests of the window "Enemy": the server names what an enemy does,
 * counts his stuns, and chooses the right one of several. How the window looks is the author's check.
 * <p>
 * They stand high above the other tests, whose mobs are then too far away to be chosen.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EnemyStatusGameTests {
    private EnemyStatusGameTests() {}

    private static final double HEIGHT = 60.0;

    /**
     * For creatures that stand far apart: near the middle of the world, where every chunk is loaded, and higher than the fields of the other tests. Beside a
     * test's own blocks the next chunk is loaded only by chance, by where the number of tests happens to put it, and nobody sees a creature in one that is not.
     */
    private static final Vec3 WIDE_PLACE = new Vec3(-20.5, 220.0, 0.5);

    private static Vec3 place(GameTestHelper helper, double ahead) {
        return helper.absoluteVec(new Vec3(1.5, HEIGHT, 0.5)).add(0.0, 0.0, ahead);
    }

    /** A player who looks along +z and has the window switched on. */
    private static ServerPlayer watcher(GameTestHelper helper, String name) {
        ServerPlayer player = TestPlayers.standIn(helper, name);
        Vec3 here = place(helper, 0.0);
        player.moveTo(here.x, here.y, here.z, 0.0F, 0.0F);
        if (!TestSwitch.ENEMY_STATUS.isOn(player)) {
            TestSwitch.ENEMY_STATUS.flip(player);
        }
        return player;
    }

    private static Zombie zombie(GameTestHelper helper, double ahead) {
        return zombie(helper, ahead, 0.0);
    }

    /**
     * A husk, because the sun does not burn it up here. Only over the test's own three blocks is it sure to be ticked: the next
     * chunk may begin behind them, and there the stun of a husk stands still.
     */
    private static Zombie zombie(GameTestHelper helper, double ahead, double higher) {
        return zombieAt(helper, place(helper, ahead).add(0.0, higher, 0.0));
    }

    private static Zombie zombieAt(GameTestHelper helper, Vec3 there) {
        Zombie zombie = EntityType.HUSK.create(helper.getLevel());
        helper.assertTrue(zombie != null, "no zombie could be made");
        zombie.moveTo(there.x, there.y, there.z, 0.0F, 0.0F);
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        helper.assertTrue(helper.getLevel().addFreshEntity(zombie), "the zombie could not be put into the world");
        return zombie;
    }

    private static LivingEntityPatch<?> patchOf(Zombie zombie) {
        return EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
    }

    /** What the client is sent. */
    private static EnemyState sent(ServerPlayer player) {
        return TestPanelSources.snapshot(player).enemy();
    }

    private static void done(GameTestHelper helper, ServerPlayer player, Zombie... zombies) {
        for (Zombie zombie : zombies) {
            zombie.discard();
        }
        if (player != null) {
            TestSwitch.ENEMY_STATUS.flip(player);
        }
        helper.succeed();
    }

    /** Everything an enemy can do or suffer has its own name while it lasts, and he is free after it. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void everyStateOfAnEnemyHasItsName(GameTestHelper helper) {
        Kind[] expected = {Kind.FREE, Kind.STUNNED, Kind.KNOCKED_DOWN, Kind.GUARD_BROKEN, Kind.ATTACKING, Kind.BLOCKING};
        Zombie[] zombies = new Zombie[expected.length];
        List<Set<Kind>> seen = new ArrayList<>();
        for (int i = 0; i < expected.length; i++) {
            zombies[i] = zombie(helper, 1.0, 3.0 * i);
            seen.add(EnumSet.noneOf(Kind.class));
        }
        zombies[5].setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        // Asked for before the clock runs: the game does not allow a new "each tick" from inside a delayed step.
        helper.onEachTick(() -> {
            for (int i = 0; i < zombies.length; i++) {
                seen.get(i).add(EnemyWatch.kindOf(zombies[i]));
            }
        });
        // A moment later, when Epic Fight has given each its animations.
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(Stuns.apply(zombies[1], 0.8F), "the zombie could not be stunned");
            helper.assertTrue(Stuns.knockDown(zombies[2]), "the zombie could not be knocked down");
            patchOf(zombies[3]).playAnimationSynchronized(Animations.BIPED_COMMON_NEUTRALIZED, 0.0F);
            patchOf(zombies[4]).playAnimationSynchronized(Animations.ZOMBIE_ATTACK1, 0.0F);
            zombies[5].startUsingItem(InteractionHand.OFF_HAND);
        });
        helper.runAfterDelay(100, () -> {
            for (int i = 0; i < expected.length; i++) {
                helper.assertTrue(seen.get(i).contains(expected[i]), "a zombie who should be " + expected[i] + " was only " + seen.get(i));
                if (expected[i] != Kind.BLOCKING) {
                    helper.assertTrue(EnemyWatch.kindOf(zombies[i]) == Kind.FREE, "a zombie who was " + expected[i] + " did not get free");
                }
            }
            helper.assertTrue(seen.get(0).equals(EnumSet.of(Kind.FREE)), "a zombie to whom nothing happened was " + seen.get(0));
            done(helper, null, zombies);
        });
    }

    /** A stun of a few ticks: the time left while it lasts, then its length for a moment, then nothing more. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aShortStunIsStillToldWhenItIsOver(GameTestHelper helper) {
        ServerPlayer player = watcher(helper, "sorcery_enemy_short");
        Zombie zombie = zombie(helper, 2.0);
        helper.onEachTick(() -> EnemyWatch.tick(player));
        helper.runAfterDelay(5, () -> {
            EnemyState before = sent(player);
            helper.assertTrue(before.isSomebody() && before.kind() == Kind.FREE && before.lastTicks() == 0, "before the stun: " + before);
            helper.assertTrue(Stuns.apply(zombie, 0.4F), "the zombie could not be stunned");
        });
        helper.runAfterDelay(8, () -> {
            EnemyState now = sent(player);
            helper.assertTrue(now.kind() == Kind.STUNNED && now.ticksLeft() >= 3 && now.ticksLeft() <= 7, "in the stun of 8 ticks: " + now);
        });
        helper.runAfterDelay(20, () -> {
            EnemyState after = sent(player);
            helper.assertTrue(after.kind() == Kind.FREE && after.ticksLeft() == 0 && after.lastKind() == Kind.STUNNED
                && Math.abs(after.lastTicks() - 8) <= 2, "after the stun of 8 ticks: " + after);
        });
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(sent(player).lastTicks() == 0, "the stun is told for ever: " + sent(player));
            done(helper, player, zombie);
        });
    }

    /** The one he looks at wins over the one he hit, that one over the nearest, and nobody further than 16 blocks counts. */
    @GameTest(template = "empty", timeoutTicks = 100)
    public static void whoeverIsLookedAtOrWasHitComesBeforeTheNearest(GameTestHelper helper) {
        ServerPlayer player = watcher(helper, "sorcery_enemy_choice");
        player.setPos(WIDE_PLACE);
        Zombie behind = zombieAt(helper, WIDE_PLACE.add(0.0, 0.0, -3.0));
        Zombie ahead = zombieAt(helper, WIDE_PLACE.add(0.0, 0.0, 7.0));
        Zombie farBehind = zombieAt(helper, WIDE_PLACE.add(0.0, 0.0, -20.0));
        behind.setHealth(11.0F);
        ahead.setHealth(12.0F);
        farBehind.setHealth(13.0F);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(healthAfterALook(player, 0.0F) == 12.0F, "the zombie he looks at is not the one: " + sent(player));
            // Sideways nobody stands.
            helper.assertTrue(healthAfterALook(player, 90.0F) == 11.0F, "looking at nobody, the nearest is not the one: " + sent(player));
            ahead.setLastHurtByMob(player);
            helper.assertTrue(healthAfterALook(player, 90.0F) == 12.0F, "the one he hit is not the one: " + sent(player));
            helper.assertTrue(healthAfterALook(player, 180.0F) == 11.0F, "the one he looks at does not win over the one he hit: " + sent(player));
            ahead.discard();
            behind.discard();
            healthAfterALook(player, 180.0F);
            helper.assertTrue(sent(player) == EnemyState.NOBODY, "a zombie 20 blocks away counts: " + sent(player));
            TestSwitch.ENEMY_STATUS.flip(player);
            helper.assertTrue(sent(player) == null, "with the window switched off the client is still told about an enemy");
            TestSwitch.ENEMY_STATUS.flip(player);
            done(helper, player, farBehind);
        });
    }

    private static float healthAfterALook(ServerPlayer player, float yaw) {
        player.setYRot(yaw);
        EnemyWatch.tick(player);
        return sent(player).health();
    }
}
