package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import com.sorcery.epicfightsorcery.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.special.SpecialCast;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialSlot;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.DoubleConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the special moves ({@code special/SpecialMoves}). They run in the real dedicated
 * server of the "server-start" check and play each move tick by tick, as Epic Fight's server does.
 * <p>
 * What they cannot see: the way a move travels, because the player's own client moves the player
 * and a stand-in has none, and how it looks. That is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpecialMoveGameTests {

    private SpecialMoveGameTests() {
    }

    /** No move with its second clip is longer than this. */
    private static final int MORE_TICKS_THAN_ANY_MOVE = 60;

    /**
     * Where the moves are tried: near the middle of the world, because Epic Fight's hit boxes are
     * off by up to a block in the far-away test rooms ({@code StyleHitGameTests}). Another place
     * than there, so that no zombie of the one test stands in the way of the other.
     */
    private static final Vec3 FIELD = new Vec3(40.5, 100.0, 40.5);

    static ServerPlayer sorcerer(GameTestHelper helper, String name, FightingStyle style) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryData data = SorceryPlayers.get(player);
        data.reset();
        data.awaken();
        data.setFightingStyle(style);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        // Yaw 0 looks along +z.
        player.moveTo(FIELD.x, FIELD.y, FIELD.z, 0.0F, 0.0F);
        player.setOnGround(true);
        player.setSprinting(false);
        ChunkPos field = new ChunkPos(BlockPos.containing(FIELD));
        helper.getLevel().setChunkForced(field.x, field.z, true);
        helper.getLevel().getChunk(field.x, field.z);
        return player;
    }

    static ServerPlayerPatch patchOf(GameTestHelper helper, ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        return patch;
    }

    static <T extends Mob> T put(GameTestHelper helper, EntityType<T> type, double ahead) {
        T mob = type.create(helper.getLevel());
        helper.assertTrue(mob != null, "no " + type + " could be made");
        mob.setPos(FIELD.x, FIELD.y, FIELD.z + ahead);
        helper.assertTrue(helper.getLevel().addFreshEntity(mob), "the mob could not be put into the world");
        return mob;
    }

    static boolean plays(LivingEntityPatch<?> patch, AnimationAccessor<? extends StaticAnimation> clip) {
        // The server's "no clip" has no name.
        return clip.registryName().equals(patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName());
    }

    /** Begins a move and plays it to its end; {@code eachTick} hears the time in the clip that is playing. */
    static void play(ServerPlayerPatch patch, SpecialMove move, DoubleConsumer eachTick) {
        // Epic Fight remembers where the player was a tick ago and looks for targets along the way from there.
        patch.preTick();
        SpecialMoves.start(patch, move);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
            eachTick.accept(patch.getAnimator().getPlayerFor(null).getElapsedTime());
        }
    }

    /** Plays the move at these mobs and returns every loss of health of the first one. */
    private static List<Float> lossesOf(ServerPlayerPatch patch, SpecialMove move, LivingEntity target) {
        List<Float> losses = new ArrayList<>();
        float[] health = {target.getHealth()};
        play(patch, move, time -> {
            if (target.getHealth() < health[0]) {
                losses.add(health[0] - target.getHealth());
                health[0] = target.getHealth();
            }
        });
        return losses;
    }

    // =====================================================================
    // The key
    // =====================================================================

    /** The slot for the weapon's skill holds the special for all four styles, and for nobody else. */
    @GameTest(template = "empty")
    public static void onlyASorcerersBareHandsHaveTheSpecialInTheSlot(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_special_slot", FightingStyle.DIVERGENT);
        SorceryData data = SorceryPlayers.get(player);
        SkillContainer slot = patchOf(helper, player).getSkill(SkillSlots.WEAPON_INNATE);
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            SpecialSlot.settle(player);
            helper.assertTrue(slot.getSkill() == SorcerySkills.STYLE_SPECIAL.get() && !slot.isDisabled(),
                style.id() + " has " + slot.getSkill() + " in the slot, disabled: " + slot.isDisabled());
        }
        data.setFightingStyle(FightingStyle.BRACED);
        SpecialSlot.settle(player);
        helper.assertTrue(!SpecialSlot.settle(player), "a slot that is right is changed again");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        SpecialSlot.settle(player);
        helper.assertTrue(slot.getSkill() != SorcerySkills.STYLE_SPECIAL.get(), "a sword keeps the special of the bare hands");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        data.reset();
        SpecialSlot.settle(player);
        helper.assertTrue(slot.getSkill() != SorcerySkills.STYLE_SPECIAL.get(), "a Human has a special");
        helper.succeed();
    }

    /** After a death the client's slot is empty, whatever the server's says: it has to be sent again. */
    @GameTest(template = "empty")
    public static void theSpecialIsSentAgainAfterARespawn(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_special_respawn", FightingStyle.DIVERGENT);
        SpecialSlot.settle(player);
        helper.assertTrue(!SpecialSlot.settle(player), "the slot is not settled");
        SpecialSlot.sendAgain(player);
        helper.assertTrue(SpecialSlot.settle(player), "nothing is sent after a respawn");
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /** The slot shows the move a press would begin; in the air, where most styles have none, the one from standing. */
    @GameTest(template = "empty")
    public static void theSlotShowsTheMoveAPressWouldBegin(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_special_icon", FightingStyle.DIVERGENT);
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = patchOf(helper, player);
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            player.setOnGround(true);
            SpecialMove standing = SpecialMoves.moveNow(patch).orElse(null);
            helper.assertTrue(standing != null && SpecialMoves.moveShown(patch, ChaseRules.Held.NONE).orElse(null) == standing,
                style.id() + " standing shows " + SpecialMoves.moveShown(patch, ChaseRules.Held.NONE) + ", a press gives " + standing);
            player.setOnGround(false);
            SpecialMove inTheAir = SpecialMoves.moveNow(patch).orElse(standing);
            helper.assertTrue(SpecialMoves.moveShown(patch, ChaseRules.Held.NONE).orElse(null) == inTheAir,
                style.id() + " in the air shows " + SpecialMoves.moveShown(patch, ChaseRules.Held.NONE) + " and not " + inTheAir);
        }
        player.setOnGround(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(SpecialMoves.moveShown(patch, ChaseRules.Held.NONE).isEmpty(), "with a sword in hand the slot still shows a special of the bare hands");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        data.reset();
        helper.succeed();
    }

    /** The press goes the way of a real one: Epic Fight asks the skill, and the right clip begins. */
    @GameTest(template = "empty")
    public static void aPressBeginsTheMoveThatFits(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_special_press", FightingStyle.DIVERGENT);
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = patchOf(helper, player);
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            SpecialSlot.settle(player);
            SpecialMove expected = SpecialMoves.moveNow(patch).orElse(null);
            helper.assertTrue(expected != null, style.id() + " has no move on the ground");
            // The clip of the style before is over by now.
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
                patch.preTick();
            }
            SkillContainer slot = patch.getSkill(SkillSlots.WEAPON_INNATE);
            helper.assertTrue(slot.requestCasting(patch, new CompoundTag()), style.id() + ": Epic Fight refused the press");
            helper.assertTrue(plays(patch, SorcerySpecials.of(expected)), style.id() + " does not play " + expected);
            // In the middle of the move a second press does nothing, at Lag.
            patch.preTick();
            helper.assertTrue(!slot.requestCasting(patch, new CompoundTag()), style.id() + ": a special can be broken off with a special");
        }
        data.reset();
        helper.succeed();
    }

    // =====================================================================
    // The clips
    // =====================================================================

    /** Each clip was loaded, holds its strikes in order, and only the dropkick and Mahito's leaps may lift the player. */
    @GameTest(template = "empty")
    public static void everySpecialFitsIntoItsClip(GameTestHelper helper) {
        List<AnimationAccessor<SpecialAnimation>> lifting = List.of(SorcerySpecials.DROPKICK, SorcerySpecials.CHASE_START,
            SorcerySpecials.CHASE_FORWARD, SorcerySpecials.CHASE_UP, SorcerySpecials.CHASE_DOWN, SorcerySpecials.CHASE_OFF);
        List<AnimationAccessor<SpecialAnimation>> clips = new ArrayList<>(List.of(SorcerySpecials.RETURN_BLOW, SorcerySpecials.GUARD_CRASH,
            SorcerySpecials.FINAL_BLOW, SorcerySpecials.SLIDE, SorcerySpecials.SLIDE_KICK, SorcerySpecials.LIFT_SLAM,
            SorcerySpecials.SMASH, SorcerySpecials.ELBOW_DROP, SorcerySpecials.CHASE_ROUND_RIGHT, SorcerySpecials.CHASE_ROUND_LEFT,
            SorcerySpecials.CHASE_LOW));
        clips.addAll(lifting);
        for (AnimationAccessor<SpecialAnimation> accessor : clips) {
            SpecialAnimation clip = accessor.get();
            float before = 0.0F;
            for (Phase strike : clip.phases) {
                helper.assertTrue(before <= strike.preDelay && strike.preDelay < strike.contact && strike.contact < strike.recovery
                        && strike.recovery <= clip.getTotalTime() + 0.001F,
                    accessor.registryName() + ": hit from " + strike.preDelay + " to " + strike.contact + " s, next from "
                        + strike.recovery + " s, but the clip is " + clip.getTotalTime() + " s long");
                before = strike.contact;
            }
            helper.assertTrue(clip.getProperty(ActionAnimationProperty.MOVE_VERTICAL).orElse(false) == lifting.contains(accessor),
                accessor.registryName() + " moves the player up or down");
        }
        // The pair of the lift has to be equally long, and Epic Fight's own knockdown file was found twice.
        helper.assertTrue(SorcerySpecials.LIFT_SLAM.get().getTotalTime() == SorcerySpecials.LIFT_SLAM_TARGET.get().getTotalTime(),
            "the clips of the lift are not equally long");
        helper.assertTrue(SorcerySpecials.THROWN.get().getTotalTime() > 1.0F && SorcerySpecials.STANDS_UP.get().getTotalTime() > 1.55F,
            "Epic Fight's knockdown clip was not found");
        helper.succeed();
    }

    // =====================================================================
    // The moves
    // =====================================================================

    @GameTest(template = "empty")
    public static void returnBlowHitsTwiceAndTheSecondOnePushes(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_return_blow", FightingStyle.DIVERGENT);
        Mob zombie = put(helper, EntityType.ZOMBIE, 1.2);
        List<Float> losses = lossesOf(patchOf(helper, player), SpecialMove.RETURN_BLOW, zombie);
        double push = zombie.getDeltaMovement().z;
        zombie.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(losses.size() == 2, "Return Blow took health " + losses.size() + " times: " + losses);
        helper.assertTrue(losses.get(0) > losses.get(1), "the second punch is the heavier one: " + losses);
        helper.assertTrue(push > 0.1, "the zombie was not pushed away, but " + push);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theRaisedForearmsStopABlowFromTheFrontOnly(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_return_block", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob front = put(helper, EntityType.ZOMBIE, 1.2);
        Mob back = put(helper, EntityType.ZOMBIE, -1.2);
        // Nobody has asked Epic Fight about a hit on a stand-in player that lands: only whether it is stopped is told apart here.
        boolean[] stopped = {false, true, true};
        play(patch, SpecialMove.RETURN_BLOW, time -> {
            if (time > 0.25 && time < 0.35) {
                // The second blow is as heavy as the whole health bar: big enough for the CE Guard feat, had a guard stopped it.
                stopped[0] = isStopped(patch, front) && isStopped(patch, front, player.getMaxHealth());
                stopped[1] = isStopped(patch, back);
            } else if (time > 0.60 && time < 0.70) {
                stopped[2] = isStopped(patch, front);
            }
        });
        front.discard();
        back.discard();
        boolean openedCeGuard = SorceryPlayers.get(player).hasCeStep(CeStep.CE_GUARD);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(!openedCeGuard, "a blow stopped by a special's forearms opened CE Guard, which only a guard's block may");
        helper.assertTrue(stopped[0], "a blow from the front came through the raised forearms");
        helper.assertTrue(!stopped[1], "a blow from behind was stopped");
        helper.assertTrue(!stopped[2], "a blow was stopped with the arms down");
        helper.succeed();
    }

    /** Asks Epic Fight's "damage is coming" hook, the place where a guard says no. */
    private static boolean isStopped(ServerPlayerPatch patch, Mob attacker) {
        return isStopped(patch, attacker, 3.0F);
    }

    private static boolean isStopped(ServerPlayerPatch patch, Mob attacker, float damage) {
        var event = new yesman.epicfight.api.event.types.entity.TakeDamageEvent.Income(patch,
            attacker.damageSources().mobAttack(attacker), damage);
        yesman.epicfight.api.event.EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.postWithListener(event, patch.getEventListener());
        return event.isCanceled();
    }

    /** One collision; the enemy goes along on the forearms, then flies. With nobody there he stumbles. */
    @GameTest(template = "empty")
    public static void guardCrashCarriesAndThrowsOrStumbles(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_guard_crash", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob zombie = put(helper, EntityType.ZOMBIE, 0.9);
        boolean[] stumbled = {false, false};
        double[] carriedTo = {0.0};
        double[] push = {0.0};
        List<Float> losses = new ArrayList<>();
        float[] health = {zombie.getHealth()};
        play(patch, SpecialMove.GUARD_CRASH, time -> {
            stumbled[0] |= plays(patch, SorcerySpecials.GUARD_CRASH_MISS);
            if (time < SorcerySpecials.CRASH_THROWS && losses.size() == 1) {
                carriedTo[0] = Math.max(carriedTo[0], zombie.getZ() - player.getZ());
            }
            push[0] = Math.max(push[0], zombie.getDeltaMovement().z);
            if (zombie.getHealth() < health[0]) {
                losses.add(health[0] - zombie.getHealth());
                health[0] = zombie.getHealth();
            }
        });
        zombie.discard();
        play(patch, SpecialMove.GUARD_CRASH, time -> stumbled[1] |= plays(patch, SorcerySpecials.GUARD_CRASH_MISS));
        SorceryPlayers.get(player).reset();
        helper.assertTrue(losses.size() == 1 && !stumbled[0], "with a zombie there: hits " + losses + ", stumbled: " + stumbled[0]);
        helper.assertTrue(Math.abs(carriedTo[0] - 1.2) < 0.02, "it was carried " + carriedTo[0] + " blocks ahead");
        helper.assertTrue(push[0] > 1.0, "it was not thrown, push " + push[0]);
        helper.assertTrue(stumbled[1], "with nobody there he does not stumble");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void finalBlowIsOneHeavyHit(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_final_blow", FightingStyle.STEP_IN);
        Mob zombie = put(helper, EntityType.ZOMBIE, 1.2);
        List<Float> losses = lossesOf(patchOf(helper, player), SpecialMove.FINAL_BLOW, zombie);
        zombie.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(losses.size() == 1 && losses.get(0) > 6.0F, "Final Blow took " + losses);
        helper.succeed();
    }

    /** The touch, then the kick at the same one and at nobody else. With nobody there only the slide plays. */
    @GameTest(template = "empty")
    public static void theSlideKicksWhomItTouched(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_slide", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob zombie = put(helper, EntityType.ZOMBIE, 0.8);
        Mob other = put(helper, EntityType.HUSK, 1.0);
        float otherBefore = other.getHealth();
        List<Float> losses = lossesOf(patch, SpecialMove.SLIDE, zombie);
        boolean down = plays(EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class), SorcerySpecials.THROWN);
        double push = zombie.getDeltaMovement().z;
        float otherLost = otherBefore - other.getHealth();
        zombie.discard();
        other.discard();
        boolean[] kicked = {false};
        play(patch, SpecialMove.SLIDE, time -> kicked[0] |= plays(patch, SorcerySpecials.SLIDE_KICK));
        SorceryPlayers.get(player).reset();
        helper.assertTrue(losses.size() == 2 && losses.get(0) < losses.get(1), "the zombie lost " + losses);
        helper.assertTrue(otherLost == 0.0F, "the one behind it lost " + otherLost);
        helper.assertTrue(down && push > 0.5, "the kick did not throw it: knocked down " + down + ", push " + push);
        helper.assertTrue(!kicked[0], "he kicks although he touched nobody");
        helper.succeed();
    }

    /** A zombie goes up and down; the enemy beside it feels the wave, and a villager does not. */
    @GameTest(template = "empty")
    public static void aZombieIsLiftedAndSlammed(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_lift", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob zombie = put(helper, EntityType.ZOMBIE, 1.4);
        Mob beside = put(helper, EntityType.HUSK, 2.8);
        Mob villager = put(helper, EntityType.VILLAGER, 2.4);
        float besideBefore = beside.getHealth();
        float villagerBefore = villager.getHealth();
        LivingEntityPatch<?> held = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
        boolean[] lifted = {false};
        List<Float> losses = new ArrayList<>();
        float[] health = {zombie.getHealth()};
        double[] gripAt = {0.0};
        play(patch, SpecialMove.LIFT_SLAM, time -> {
            if (!lifted[0] && plays(patch, SorcerySpecials.LIFT_SLAM)) {
                lifted[0] = plays(held, SorcerySpecials.LIFT_SLAM_TARGET);
                gripAt[0] = zombie.getZ() - player.getZ();
            }
            if (zombie.getHealth() < health[0]) {
                losses.add(health[0] - zombie.getHealth());
                health[0] = zombie.getHealth();
            }
        });
        boolean stillDown = zombie.isDeadOrDying() || Stuns.isKnockedDown(zombie);
        float besideLost = besideBefore - beside.getHealth();
        float villagerLost = villagerBefore - villager.getHealth();
        zombie.discard();
        beside.discard();
        villager.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(lifted[0], "the zombie was not lifted");
        helper.assertTrue(Math.abs(gripAt[0] - 0.72) < 0.01, "it was held " + gripAt[0] + " blocks ahead");
        helper.assertTrue(losses.size() == 1 && losses.get(0) > 6.0F, "the slam took " + losses);
        helper.assertTrue(stillDown, "it stands after the slam");
        helper.assertTrue(besideLost > 0.0F && besideLost < losses.get(0), "the husk beside it lost " + besideLost);
        helper.assertTrue(villagerLost == 0.0F, "the wave hurt a villager: " + villagerLost);
        helper.succeed();
    }

    /** The camera may turn while the arms are busy; the blow stays where the body faces. */
    @GameTest(template = "empty")
    public static void theSlamStaysInFrontOfTheBody(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_turned_camera", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob ahead = put(helper, EntityType.SPIDER, 1.6);
        Mob behind = put(helper, EntityType.SPIDER, -1.6);
        float aheadBefore = ahead.getHealth();
        float behindBefore = behind.getHealth();
        play(patch, SpecialMove.LIFT_SLAM, time -> {
            if (plays(patch, SorcerySpecials.SMASH) && time > 0.2) {
                player.setYRot(180.0F);
            }
        });
        float aheadLost = aheadBefore - ahead.getHealth();
        float behindLost = behindBefore - behind.getHealth();
        ahead.discard();
        behind.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(aheadLost > behindLost * 1.5F, "ahead lost " + aheadLost + ", behind lost " + behindLost);
        helper.succeed();
    }

    /** A spider has no body to lift: both fists hit the floor, and the spider under them. */
    @GameTest(template = "empty")
    public static void whoCannotBeLiftedGetsBothFists(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_smash", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob spider = put(helper, EntityType.SPIDER, 1.6);
        boolean[] smashed = {false};
        float before = spider.getHealth();
        play(patch, SpecialMove.LIFT_SLAM, time -> smashed[0] |= plays(patch, SorcerySpecials.SMASH));
        float lost = before - spider.getHealth();
        spider.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(smashed[0] && lost > 5.0F, "smash played: " + smashed[0] + ", the spider lost " + lost);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theDropkickThrowsFar(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_dropkick", FightingStyle.BRACED);
        Mob zombie = put(helper, EntityType.ZOMBIE, 1.0);
        List<Float> losses = lossesOf(patchOf(helper, player), SpecialMove.DROPKICK, zombie);
        boolean down = Stuns.isKnockedDown(zombie);
        double push = zombie.getDeltaMovement().z;
        zombie.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(losses.size() == 1, "the dropkick took " + losses);
        helper.assertTrue(down && push > 1.5, "knocked down: " + down + ", push " + push);
        helper.succeed();
    }

    /** The clip waits with the elbow raised while he is high, and goes on when the floor is there. */
    @GameTest(template = "empty")
    public static void theElbowWaitsForTheFloor(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_elbow", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob zombie = put(helper, EntityType.ZOMBIE, 0.7);
        float before = zombie.getHealth();
        player.setOnGround(false);
        player.setPos(FIELD.x, FIELD.y + 8.0, FIELD.z);
        patch.preTick();
        SpecialMoves.start(patch, SpecialMove.ELBOW_DROP);
        for (int tick = 0; tick < 30; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
        float waitedAt = patch.getAnimator().getPlayerFor(null).getElapsedTime();
        boolean unhurt = zombie.getHealth() == before;
        player.setPos(FIELD.x, FIELD.y, FIELD.z);
        player.setOnGround(true);
        for (int tick = 0; tick < 10; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
        float lost = before - zombie.getHealth();
        zombie.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(Math.abs(waitedAt - 0.45F) < 0.01F && unhurt, "it waited at " + waitedAt + " s, zombie unhurt: " + unhurt);
        // Eight blocks add 2.0 to the damage of 2.0, which is also the most.
        float plain = 3.75F * SorceryConfig.styleModifiers(FightingStyle.BRACED).fistDamage() * 2.0F;
        helper.assertTrue(lost > plain * 1.4F, "after a fall of 8 blocks it took " + lost + ", a drop without a fall takes about " + plain);
        helper.succeed();
    }

    // =====================================================================
    // The Focus
    // =====================================================================

    /** The first blow kills, so no impact can follow it: the Focus goes back, and the second blow carries it. */
    @GameTest(template = "empty")
    public static void aKillWithTheFirstBlowLeavesTheFocusToTheSecond(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_special_focus_back", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.RHYTHM);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        data.setFocus(1.0F);
        Mob weak = put(helper, EntityType.ZOMBIE, 1.2);
        weak.setHealth(1.0F);
        Mob[] second = {null};
        play(patch, SpecialMove.RETURN_BLOW, time -> {
            if (second[0] == null && weak.isDeadOrDying()) {
                weak.discard();
                second[0] = put(helper, EntityType.HUSK, 1.2);
            }
        });
        int waiting = DivergentFist.waiting(player);
        DivergentFist.forgetAfterDeath(player);
        boolean there = second[0] != null;
        if (there) {
            second[0].discard();
        }
        data.reset();
        helper.assertTrue(there, "the first blow did not kill");
        helper.assertTrue(waiting == 1, waiting + " impacts are on their way");
        helper.succeed();
    }

    /** Two blows, one impact: a special sends its energy once, from Rhythm on all of it. */
    @GameTest(template = "empty")
    public static void aSpecialSendsOneImpactWithItsShare(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_special_focus", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        for (StyleStep step : List.of(StyleStep.ECHO, StyleStep.RHYTHM)) {
            data.setStyleStep(step);
            data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
            data.setFocus(1.0F);
            Mob zombie = put(helper, EntityType.ZOMBIE, 1.2);
            play(patch, SpecialMove.RETURN_BLOW, time -> { });
            int waiting = DivergentFist.waiting(player);
            float left = data.getFocus();
            DivergentFist.forgetAfterDeath(player);
            zombie.discard();
            helper.assertTrue(waiting == 1, step.id() + ": " + waiting + " impacts are on their way");
            helper.assertTrue(Math.abs(left - (step == StyleStep.ECHO ? 0.5F : 0.0F)) < 0.001F, step.id() + ": the Focus left is " + left);
        }
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        data.reset();
        helper.succeed();
    }
}
