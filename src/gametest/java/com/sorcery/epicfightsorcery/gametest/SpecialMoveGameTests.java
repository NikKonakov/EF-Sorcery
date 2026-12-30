package com.sorcery.epicfightsorcery.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock;
import com.sorcery.epicfightsorcery.combat.fist.PhasedClip;
import com.sorcery.epicfightsorcery.combat.fist.RunUp;
import com.sorcery.epicfightsorcery.combat.guard.CeGuardSkill;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.rules.WhipAnimation;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.FollowUps;
import com.sorcery.epicfightsorcery.combat.special.MissAnimation;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialForms;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.BracedSpecials;
import com.sorcery.epicfightsorcery.registry.PlainSpecials;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Keyframe;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.IdentifierProvider;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightMobEffects;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * GameTests of the special moves ({@code combat/special/SpecialMoves}). They run in the real dedicated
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

    /** No move with its second clip and the endlag after a miss is longer than this. */
    static final int MORE_TICKS_THAN_ANY_MOVE = 100;

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();

    /**
     * Where the moves are tried: near the middle of the world, because Epic Fight's hit boxes are
     * off by up to a block in the far-away test rooms ({@code StyleHitGameTests}). Another place
     * than there, so that no zombie of the one test stands in the way of the other.
     */
    static final Vec3 FIELD = new Vec3(40.5, 100.0, 40.5);
    /**
     * Over the field, where no test builds. Tests of one batch share the field, and one may have its floor there just now: whoever asks what a key gives in the
     * air stands here, or the answer goes by which tests run beside it, and that differs from computer to computer.
     */
    static final Vec3 HIGH_OVER_THE_FIELD = FIELD.add(0.0, 60.0, 0.0);

    static ServerPlayer sorcerer(GameTestHelper helper, String name, FightingStyle style) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryData data = SorceryPlayers.get(player);
        TestPlayers.forgetTheTestBefore(player);
        TestPlayers.ordinaryPlay(player);
        data.reset();
        data.awaken();
        TestPlayers.hasHisSkills(player);
        // At Lag, Base has three of its specials. That has tests of its own (SkillTreeGameTests).
        data.setStyleStep(StyleStep.ECHO);
        data.setFightingStyle(style);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        // Yaw 0 looks along +z.
        player.moveTo(FIELD.x, FIELD.y, FIELD.z, 0.0F, 0.0F);
        // His look goes by his head, and a special of an earlier test may have left that turned.
        player.setYHeadRot(0.0F);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch != null) {
            // A special to the side may have left his body turned.
            patch.setModelYRot(0.0F, false);
        }
        player.setOnGround(true);
        player.setSprinting(false);
        ChunkPos field = new ChunkPos(BlockPos.containing(FIELD));
        helper.getLevel().setChunkForced(field.x, field.z, true);
        helper.getLevel().getChunk(field.x, field.z);
        // A test that fails leaves its mob here, and the next ones would fail over it. Whoever dodges leaves something too: the thing by
        // which Epic Fight sees that a blow would have met him. It is a living entity, stands there for six ticks and pushes others away.
        helper.getLevel().getEntitiesOfClass(LivingEntity.class, new AABB(FIELD, FIELD).inflate(7.0, 8.0, 15.0), left -> !(left instanceof Player))
            .forEach(LivingEntity::discard);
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

    /**
     * No stand-in is moved by his clips. So whom the Trickster goes round stands where that one would be, seen from him, when the kick
     * arrives: straight behind the place he starts from, on whichever side he goes round.
     */
    static <T extends Mob> T putBeforeTheSideKick(GameTestHelper helper, EntityType<T> type) {
        return put(helper, type, -SpecialPaths.BEHIND_THE_ENEMY);
    }

    /** So for every special: whoever is this far ahead of him, or stands where its way would have left that one. */
    static <T extends Mob> T putBefore(GameTestHelper helper, EntityType<T> type, SpecialMove move, double ahead) {
        if (move == SpecialMove.CHASE_ROUND) {
            return putBeforeTheSideKick(helper, type);
        }
        T mob = put(helper, type, move == SpecialMove.BACK_KICK ? 0.76 : ahead);
        if (move == SpecialMove.BACK_KICK) {
            // The roll to the right ends beside him, and the leg comes back at him from there.
            mob.setPos(mob.position().add(0.70, 0.0, 0.0));
        }
        return mob;
    }

    /**
     * A clip that turns his body turns the view of a player too ({@code client/RoundCamera}). Nobody does that for a stand-in, and once he is free
     * his body would go back to where he looks. Call it after each tick of the patch.
     */
    static void looksWhereHeTurns(ServerPlayerPatch patch) {
        if (TurnRound.hasTurned(patch)) {
            patch.getOriginal().setYRot(patch.getYRot());
        }
    }

    /** He faces so that the sweep to this side ends with him looking along +z. */
    static void facesForTheSweep(ServerPlayerPatch patch, boolean left) {
        float yaw = left ? -BracedSpecials.SWEEP_TURNS : BracedSpecials.SWEEP_TURNS;
        patch.getOriginal().setYRot(yaw);
        patch.setModelYRot(yaw, false);
        patch.preTick();
    }

    /** Blocks to his side and ahead, seen the way of this yaw. */
    private static Vec3 seenFrom(float yaw, boolean left, double aside, double ahead) {
        Vec3 way = SpecialPaths.ahead(yaw);
        return way.scale(ahead).add(new Vec3(-way.z, 0.0, way.x).scale(left ? -aside : aside));
    }

    static boolean plays(LivingEntityPatch<?> patch, AnimationAccessor<? extends StaticAnimation> clip) {
        // The server's "no clip" has no name.
        return clip.registryName().equals(patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName());
    }

    /** The same for a move out of a run: this drawing, or the one for somebody near. */
    static boolean runsWith(LivingEntityPatch<?> patch, AnimationAccessor<SpecialAnimation> clip, SpecialPhases phases) {
        return plays(patch, clip) || SpecialClips.nearOf(phases).stream().anyMatch(near -> plays(patch, near));
    }

    /** The same for a special as a press begins it. With somebody near, the push and the moves out of a run have a clip of their own. */
    static boolean begins(LivingEntityPatch<?> patch, SpecialMove move) {
        return plays(patch, SpecialClips.firstOf(move)) || SpecialClips.nearOf(move.phases()).stream().anyMatch(near -> plays(patch, near)) || move == SpecialMove.TWO_HAND_PUSH && plays(patch, SorcerySpecials.TWO_HAND_PUSH_NEAR);
    }

    /** As if every blow met somebody: a ram of the Powerhouse's that hits nobody ends in its own pose and not in a roll. */
    static <T> T withoutTheRoll(Supplier<T> what) {
        double before = SorceryConfig.STYLE.bracedRamMissSeconds.get();
        SorceryConfig.STYLE.bracedRamMissSeconds.set(0.0);
        try {
            return what.get();
        } finally {
            SorceryConfig.STYLE.bracedRamMissSeconds.set(before);
        }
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
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void theSpecialIsSentAgainAfterARespawn(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        TestPlayers.ordinaryPlay(player);
        SorceryPlayers.get(player).awaken();
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.DIVERGENT);
        SpecialSlot.settle(player);
        helper.assertTrue(!SpecialSlot.settle(player), "the slot is not settled");
        ServerPlayer reborn = player.server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
        helper.assertTrue(SpecialSlot.settle(reborn), "nothing is sent after a respawn");
        helper.succeed();
    }

    /** What the key gives each style as it stands. */
    private static final Map<FightingStyle, SpecialMove> STANDING = Map.of(FightingStyle.DIVERGENT, SpecialMove.TWO_HAND_PUSH, FightingStyle.STEP_IN, SpecialMove.FINAL_BLOW,
        FightingStyle.BRACED, SpecialMove.GROUND_BLOW, FightingStyle.FOLDING, SpecialMove.CHASE_TOP);
    /** And out of a jump. */
    private static final Map<FightingStyle, SpecialMove> IN_THE_AIR = Map.of(FightingStyle.DIVERGENT, SpecialMove.AXE_KICK, FightingStyle.STEP_IN, SpecialMove.AIR_KICK,
        FightingStyle.BRACED, SpecialMove.AIR_LARIAT, FightingStyle.FOLDING, SpecialMove.CHASE_STOMP);

    /** The slot shows the move a press would begin, on the ground and in the air. */
    @GameTest(template = "empty")
    public static void theSlotShowsTheMoveAPressWouldBegin(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_special_icon", FightingStyle.DIVERGENT);
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = patchOf(helper, player);
        player.setPos(HIGH_OVER_THE_FIELD);
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            player.setOnGround(true);
            showsAndGives(helper, patch, style.id() + " standing", STANDING.get(style));
            // Taken away on the tab "Specials" of the test menu, the key gives nothing there, and nothing else in its place.
            SpecialForms.Cell cell = new SpecialForms.Cell(STANDING.get(style), SpecialCard.Form.ORDINARY);
            SpecialForms.flip(player, cell);
            helper.assertTrue(SpecialPress.moveNow(patch).isEmpty(), style.id() + " standing: switched off, the key gives " + SpecialPress.moveNow(patch));
            SpecialForms.flip(player, cell);
            player.setOnGround(false);
            showsAndGives(helper, patch, style.id() + " in the air", IN_THE_AIR.get(style));
        }
        player.setOnGround(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(SpecialPress.moveShown(patch, ChaseRules.Held.NONE).isEmpty(), "with a sword in hand the slot still shows a special of the bare hands");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        data.reset();
        helper.succeed();
    }

    private static void showsAndGives(GameTestHelper helper, ServerPlayerPatch patch, String who, SpecialMove move) {
        Optional<SpecialMove> shown = SpecialPress.moveShown(patch, ChaseRules.Held.NONE);
        Optional<SpecialMove> given = SpecialPress.moveNow(patch);
        helper.assertTrue(shown.equals(Optional.of(move)) && given.equals(shown), who + " shows " + shown + ", a press gives " + given + ", it should be " + move);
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
            SpecialMove expected = STANDING.get(style);
            // The clip of the style before is over by now.
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
                patch.preTick();
            }
            SkillContainer slot = patch.getSkill(SkillSlots.WEAPON_INNATE);
            helper.assertTrue(slot.requestCasting(patch, new CompoundTag()), style.id() + ": Epic Fight refused the press");
            helper.assertTrue(plays(patch, SpecialClips.firstOf(expected)), style.id() + " does not play " + expected);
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

    /** The clips that lift the player. */
    private static List<AnimationAccessor<SpecialAnimation>> liftingClips() {
        List<AnimationAccessor<SpecialAnimation>> clips = new ArrayList<>(List.of(SorcerySpecials.DROPKICK, SorcerySpecials.CHASE_START,
            SorcerySpecials.CHASE_FORWARD, SorcerySpecials.CHASE_UP, SorcerySpecials.CHASE_DOWN, SorcerySpecials.CHASE_OFF,
            SorcerySpecials.CHASE_HEADBUTT, SorcerySpecials.CHASE_STOMP, SorcerySpecials.CHASE_STORM,
            SorcerySpecials.CHASE_STORM_HOP, SorcerySpecials.CHASE_OFF_FAR, SorcerySpecials.RISING_UPPERCUT, SorcerySpecials.AIR_KICK,
            SorcerySpecials.ELBOW_DROP, SorcerySpecials.ELBOW_DROP_SHORT, SorcerySpecials.ELBOW_DROP_TURNED, SorcerySpecials.ELBOW_STOMP,
            SorcerySpecials.AIR_LARIAT, SorcerySpecials.CHASE_RUN_OVER, SorcerySpecials.CHASE_STOMP_FAR, SorcerySpecials.CHASE_NEXT,
            SorcerySpecials.CHASE_RUN));
        // Their drawings for somebody near, too.
        clips.addAll(SpecialClips.nearOf(SpecialPhases.DROPKICK));
        clips.addAll(SpecialClips.nearOf(SpecialPhases.CHASE_RUN));
        return clips;
    }

    static List<AnimationAccessor<SpecialAnimation>> everySpecialClip() {
        List<AnimationAccessor<SpecialAnimation>> clips = new ArrayList<>(List.of(SorcerySpecials.TWO_HAND_PUSH, SorcerySpecials.TWO_HAND_PUSH_NEAR,
            SorcerySpecials.FLYING_KICK, SorcerySpecials.AXE_KICK, SorcerySpecials.RETURN_BLOW, SorcerySpecials.RETURN_BLOW_AFTER_THE_CATCH,
            SorcerySpecials.GUARD_CRASH, SorcerySpecials.FINAL_BLOW, SorcerySpecials.SLIDE, SorcerySpecials.SLIDE_KICK, SorcerySpecials.GROUND_BLOW,
            SorcerySpecials.GROUND_WAVE, SorcerySpecials.DROPKICK_CHASE, SorcerySpecials.HAMMER,
            SorcerySpecials.SHOULDER_SHOVE, SorcerySpecials.SIDE_SWEEP_RIGHT, SorcerySpecials.SIDE_SWEEP_LEFT, SorcerySpecials.BRACE_ANSWER_STRIKE,
            SorcerySpecials.CHASE_ROUND_RIGHT, SorcerySpecials.CHASE_ROUND_LEFT,
            SorcerySpecials.CHASE_LOW, SorcerySpecials.CHASE_RUSH, SorcerySpecials.CHASE_TOP, SorcerySpecials.CHASE_TOP_TRAVELS,
            SorcerySpecials.COUNTER_ANSWER, SorcerySpecials.COUNTER_LUNGE, SorcerySpecials.COUNTER_BEHIND_HOOK, SorcerySpecials.ZONE_BLOW, SorcerySpecials.ZONE_SHADOW_BLOW,
            SorcerySpecials.ZONE_ROLLER_BLOW, SorcerySpecials.ZONE_BREACH_BLOW,
            SorcerySpecials.KNEE_UP, SorcerySpecials.KNEE_BLOWS));
        for (SpecialPhases phases : SpecialPhases.values()) {
            clips.addAll(SpecialClips.nearOf(phases));
        }
        for (boolean toTheLeft : new boolean[] {false, true}) {
            clips.add(SpecialClips.sideOf(SpecialMove.LIVER_BLOW, toTheLeft).kick());
            clips.add(SpecialClips.sideOf(SpecialMove.CARTWHEEL_KICK, toTheLeft).kick());
            clips.add(SpecialClips.sideOf(SpecialMove.BACK_KICK, toTheLeft).kick());
            clips.add(SpecialClips.afterADodge(SpecialMove.BACK_KICK, toTheLeft).orElseThrow());
        }
        liftingClips().stream().filter(clip -> !clips.contains(clip)).forEach(clips::add);
        // Whatever else SorcerySpecials names, so that no clip is forgotten here.
        for (Field field : SorcerySpecials.class.getFields()) {
            try {
                if (field.get(null) instanceof AnimationAccessor<?> named && named.get() instanceof SpecialAnimation clip && !clips.contains(named)) {
                    clips.add(clip.getAccessor());
                }
            } catch (IllegalAccessException impossible) {
                throw new IllegalStateException(impossible);
            }
        }
        return clips;
    }

    /** Each clip was loaded, holds its strikes in order, and only the dropkick, the Powerhouse's specials in the air, the Trickster's leaps and the Brawler's two in the air may lift the player. */
    @GameTest(template = "empty")
    public static void everySpecialFitsIntoItsClip(GameTestHelper helper) {
        ServerPlayerPatch patch = patchOf(helper, sorcerer(helper, "sorcery_test_fits", FightingStyle.DIVERGENT));
        List<AnimationAccessor<SpecialAnimation>> lifting = liftingClips();
        for (AnimationAccessor<SpecialAnimation> accessor : everySpecialClip()) {
            SpecialAnimation clip = accessor.get();
            float before = 0.0F;
            for (Phase strike : clip.phases) {
                helper.assertTrue(before <= strike.preDelay && strike.preDelay < strike.contact && strike.contact < strike.recovery
                        && strike.recovery <= clip.getTotalTime() + 0.001F,
                    accessor.registryName() + ": hit from " + strike.preDelay + " to " + strike.contact + " s, next from "
                        + strike.recovery + " s, but the clip is " + clip.getTotalTime() + " s long");
                before = strike.contact;
            }
            // Or he would wait for an end of the way back that no picture has.
            float over = clip.clock(patch).drawn().next();
            helper.assertTrue(before <= over && over <= clip.getTotalTime() + 0.001F,
                accessor.registryName() + ": the way back is over at " + over + " s, but the clip is " + clip.getTotalTime() + " s long");
            helper.assertTrue(clip.getProperty(ActionAnimationProperty.MOVE_VERTICAL).orElse(false) == lifting.contains(accessor),
                accessor.registryName() + " moves the player up or down");
        }
        // Epic Fight's own knockdown file was found a second time.
        helper.assertTrue(SorcerySpecials.THROWN.get().getTotalTime() > 1.0F,
            "Epic Fight's knockdown clip was not found");
        helper.succeed();
    }

    // =====================================================================
    // The moves
    // =====================================================================

    /** Two jabs that leave him where he stands, then the straight: he folds over it and goes a little way back, wherever he looked. */
    @GameTest(template = "empty")
    public static void returnBlowHitsThreeTimesAndTheLastOneFoldsHim(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_return_blow", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        // Facing him, with its side to him, and a little to the right of where he looks.
        for (float[] zombieStands : new float[][] {{0.0F, 180.0F}, {0.0F, 90.0F}, {-0.3F, 180.0F}}) {
            Mob zombie = put(helper, EntityType.ZOMBIE, 1.1);
            zombie.moveTo(FIELD.x + zombieStands[0], FIELD.y, zombie.getZ(), zombieStands[1], 0.0F);
            List<Float> losses = new ArrayList<>();
            float[] health = {zombie.getHealth()};
            Vec3[] pushed = {Vec3.ZERO, Vec3.ZERO, Vec3.ZERO};
            boolean[] folds = {false, false, false};
            LivingEntityPatch<?> hurt = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
            play(patch, SpecialMove.RETURN_BLOW, time -> {
                if (zombie.getHealth() < health[0]) {
                    pushed[Math.min(losses.size(), 2)] = zombie.getDeltaMovement();
                    folds[Math.min(losses.size(), 2)] = plays(hurt, SorcerySpecials.BENT_OVER);
                    losses.add(health[0] - zombie.getHealth());
                    health[0] = zombie.getHealth();
                }
            });
            zombie.discard();
            boolean back = pushed[2].z > 0.05 && pushed[2].horizontalDistance() < 0.3;
            boolean held = Math.max(pushed[0].horizontalDistance(), pushed[1].horizontalDistance()) < 0.05;
            if (losses.size() != 3 || !(losses.get(2) > losses.get(0)) || !back || !held || folds[0] || folds[1] || !folds[2]) {
                wrong.add("zombie at " + zombieStands[0] + ", turned " + zombieStands[1] + ": lost " + losses + ", pushed " + List.of(pushed)
                    + ", folded " + Arrays.toString(folds));
            }
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Only the third blow kills; the two jabs leave half a heart. */
    @GameTest(template = "empty")
    public static void onlyTheLastBlowOfReturnBlowKills(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_return_kills", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob zombie = put(helper, EntityType.ZOMBIE, 1.1);
        zombie.setHealth(1.5F);
        List<Float> losses = lossesOf(patch, SpecialMove.RETURN_BLOW, zombie);
        boolean dead = zombie.isDeadOrDying();
        zombie.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(dead && losses.size() == 3 && losses.get(2) > 0.99F, "dead: " + dead + ", lost " + losses);
        helper.succeed();
    }

    /** He steps with every blow, but never into the one he hits. */
    @GameTest(template = "empty")
    public static void returnBlowEndsInFrontOfTheEnemy(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_return_way", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        float end = SorcerySpecials.RETURN_BLOW.get().getTotalTime();
        float alone = wayOf(patch, SorcerySpecials.RETURN_BLOW, end);
        Mob zombie = put(helper, EntityType.ZOMBIE, 1.5);
        float near = wayOf(patch, SorcerySpecials.RETURN_BLOW, end);
        zombie.setPos(FIELD.x, FIELD.y, FIELD.z + 0.8);
        float close = wayOf(patch, SorcerySpecials.RETURN_BLOW, end);
        zombie.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(alone > 1.0F, "alone he goes " + alone);
        helper.assertTrue(near > 0.4F && near < 0.6F, "with somebody 1.5 blocks away he goes " + near);
        helper.assertTrue(Math.abs(close) < 0.01F, "with somebody right there he goes " + close);
        helper.succeed();
    }

    /** The hit before has pushed the enemy away: the first step goes after him, and he still ends in front of him. */
    @GameTest(template = "empty")
    public static void returnBlowGoesAfterWhoeverWasPushedAway(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_return_after", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        float end = SorcerySpecials.RETURN_BLOW.get().getTotalTime();
        List<String> wrong = new ArrayList<>();
        for (double distance : new double[] {1.8, 2.5, 3.5}) {
            Mob zombie = put(helper, EntityType.ZOMBIE, distance);
            double gap = distance - wayOf(patch, SorcerySpecials.RETURN_BLOW, end);
            double atTheFirstBlow = distance - wayOf(patch, SorcerySpecials.RETURN_BLOW, 0.70F);
            zombie.discard();
            if (gap < 0.85 || gap > 1.05 || atTheFirstBlow > 1.3) {
                wrong.add("at " + distance + " the first jab comes from " + atTheFirstBlow + " away, and he ends " + gap + " in front of it");
            }
        }
        // Nobody goes after a cow.
        Mob cow = put(helper, EntityType.COW, 3.5);
        float past = wayOf(patch, SorcerySpecials.RETURN_BLOW, end);
        cow.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty() && past < 1.4F, String.join("; ", wrong) + ", after a cow he goes " + past);
        helper.succeed();
    }

    /** With somebody right there he takes one step, else three. Everybody in front of him is pushed once and keeps his feet; the one behind him is not. */
    @GameTest(template = "empty")
    public static void thePushMovesEverybodyInFrontOfHim(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_push", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        boolean[] oneStep = {false, false};
        play(patch, SpecialMove.TWO_HAND_PUSH, time -> oneStep[0] |= plays(patch, SorcerySpecials.TWO_HAND_PUSH_NEAR));
        // Ahead, a little to each side, and behind him.
        double[][] places = {{0.0, 1.2}, {0.9, 1.0}, {-0.9, 1.0}, {0.0, -1.1}};
        List<Mob> crowd = new ArrayList<>();
        for (double[] place : places) {
            Mob zombie = put(helper, EntityType.ZOMBIE, 1.2);
            zombie.setPos(FIELD.x + place[0], FIELD.y, FIELD.z + place[1]);
            crowd.add(zombie);
        }
        float before = crowd.getFirst().getHealth();
        double[] farthest = new double[places.length];
        play(patch, SpecialMove.TWO_HAND_PUSH, time -> {
            oneStep[1] |= plays(patch, SorcerySpecials.TWO_HAND_PUSH_NEAR);
            for (int index = 0; index < farthest.length; index++) {
                farthest[index] = Math.max(farthest[index], crowd.get(index).getDeltaMovement().horizontalDistance());
            }
        });
        for (int index = 0; index < places.length; index++) {
            boolean ahead = places[index][1] > 0.0;
            Mob zombie = crowd.get(index);
            if (ahead != zombie.getHealth() < before || ahead != farthest[index] > 0.5 || Stuns.isKnockedDown(zombie)) {
                wrong.add("the one at " + Arrays.toString(places[index]) + " lost " + (before - zombie.getHealth()) + ", pushed " + farthest[index]
                    + ", lies " + Stuns.isKnockedDown(zombie));
            }
            zombie.discard();
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(!oneStep[0] && oneStep[1], "one step with nobody there: " + oneStep[0] + ", with somebody: " + oneStep[1]);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The author: "it needs a bigger hit box". 1.8 blocks from where he stamps to the edge of a body, straight ahead and halfway to the side, a small
     * slime too; and whoever he comes to stand beside. Nobody behind him. With an enemy beside the line he takes the one step, or he would run past him.
     */
    @GameTest(template = "empty")
    public static void thePushReachesFurtherAndBesideHim(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_push_reach", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        record Place(EntityType<? extends Mob> type, double aside, double ahead, boolean pushed) {}
        for (Place place : List.of(new Place(EntityType.ZOMBIE, 0.0, 2.0, true), new Place(EntityType.ZOMBIE, 1.45, 1.45, true), new Place(EntityType.ZOMBIE, -1.45, 1.45, true),
                new Place(EntityType.SLIME, 0.0, 2.0, true), new Place(EntityType.SLIME, 1.3, 0.4, true), new Place(EntityType.ZOMBIE, -1.4, -0.3, true),
                new Place(EntityType.ZOMBIE, 0.0, 2.4, false), new Place(EntityType.ZOMBIE, 0.0, -0.8, false), new Place(EntityType.ZOMBIE, 1.9, 0.0, false))) {
            Mob mob = put(helper, place.type, 1.2);
            if (mob instanceof Slime slime) {
                slime.setSize(1, true);
            }
            mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
            mob.setHealth(100.0F);
            mob.setPos(FIELD.x + place.aside, FIELD.y, FIELD.z + place.ahead);
            play(patch, SpecialMove.TWO_HAND_PUSH, time -> { });
            if (mob.getHealth() < 100.0F != place.pushed) {
                wrong.add(place + " has " + mob.getHealth() + " health left");
            }
            mob.discard();
        }
        for (double ahead : new double[] {1.5, 2.9}) {
            Mob beside = put(helper, EntityType.ZOMBIE, 1.2);
            beside.setPos(FIELD.x + 1.3, FIELD.y, FIELD.z + ahead);
            boolean[] oneStep = {false};
            play(patch, SpecialMove.TWO_HAND_PUSH, time -> oneStep[0] |= plays(patch, SorcerySpecials.TWO_HAND_PUSH_NEAR));
            beside.discard();
            if (oneStep[0] != ahead < 2.0) {
                wrong.add("somebody beside the line and " + ahead + " ahead: one step " + oneStep[0]);
            }
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theRaisedForearmsStopABlowFromTheFrontOnly(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_return_block", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob front = put(helper, EntityType.ZOMBIE, 1.2);
        Mob back = put(helper, EntityType.ZOMBIE, -1.2);
        // Nobody has asked Epic Fight about a hit on a stand-in player that lands: only whether it is stopped is told apart here. What
        // comes after the block is the second part, in which nothing gets at him (UntouchableGameTests).
        boolean[] stopped = {false, true};
        play(patch, SpecialMove.RETURN_BLOW, time -> {
            if (time > 0.25 && time < 0.35) {
                // The second blow is as heavy as the whole health bar: big enough for the CE Guard feat, had a guard stopped it.
                stopped[0] = isStopped(patch, front) && isStopped(patch, front, player.getMaxHealth());
                stopped[1] = isStopped(patch, back);
            }
        });
        front.discard();
        back.discard();
        boolean openedCeGuard = SorceryPlayers.get(player).hasCeStep(CeStep.CE_GUARD);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(!openedCeGuard, "a blow stopped by a special's forearms opened CE Guard, which only a guard's block may");
        helper.assertTrue(stopped[0], "a blow from the front came through the raised forearms");
        helper.assertTrue(!stopped[1], "a blow from behind was stopped");
        helper.succeed();
    }

    /** Asks Epic Fight's "damage is coming" hook, the place where a guard says no. */
    static boolean isStopped(ServerPlayerPatch patch, Mob attacker) {
        return isStopped(patch, attacker, 3.0F);
    }

    private static boolean isStopped(ServerPlayerPatch patch, Mob attacker, float damage) {
        var event = new yesman.epicfight.api.event.types.entity.TakeDamageEvent.Income(patch,
            attacker.damageSources().mobAttack(attacker), damage);
        yesman.epicfight.api.event.EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.postWithListener(event, patch.getEventListener());
        return event.isCanceled();
    }

    /** Asks as Epic Fight does before every stun. */
    static boolean stunsHim(ServerPlayerPatch patch) {
        return stunsHim(patch, yesman.epicfight.world.damagesource.StunType.SHORT);
    }

    static boolean stunsHim(ServerPlayerPatch patch, yesman.epicfight.world.damagesource.StunType kind) {
        var event = new yesman.epicfight.api.event.types.entity.StunnedEvent(null, patch, kind);
        yesman.epicfight.api.event.EpicFightEventHooks.Entity.ON_STUNNED.postWithListener(event, patch.getEventListener());
        return !event.isCanceled();
    }

    /**
     * Whoever stands under the heel gets the kick alone, whoever stands next to him the floor. With nobody under it the floor still
     * hurts him, but the kick has missed and costs the player half a heart, only never the last one.
     */
    @GameTest(template = "empty")
    public static void theAxeKickSplashesAndAMissHurtsHimself(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_axe_kick", FightingStyle.DIVERGENT);
        player.getAbilities().invulnerable = false;
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob under = put(helper, EntityType.ZOMBIE, 0.8);
        Mob beside = put(helper, EntityType.ZOMBIE, 0.8);
        beside.setPos(FIELD.x + 1.7, FIELD.y, FIELD.z + 0.8);
        float full = under.getHealth();
        boolean[] missed = {false, false, false};
        player.setHealth(10.0F);
        play(patch, SpecialMove.AXE_KICK, time -> missed[0] |= plays(patch, SorcerySpecials.AXE_KICK_MISS));
        float kicked = full - under.getHealth();
        float splashed = full - beside.getHealth();
        float after = player.getHealth();
        boolean lies = Stuns.isKnockedDown(under) && !Stuns.isKnockedDown(beside);
        under.discard();
        beside.discard();
        // Far enough aside that he does not go up to it, and near enough for the splash.
        Mob alone = put(helper, EntityType.ZOMBIE, 0.8);
        alone.setPos(FIELD.x + 1.7, FIELD.y, FIELD.z + 0.8);
        play(patch, SpecialMove.AXE_KICK, time -> missed[1] |= plays(patch, SorcerySpecials.AXE_KICK_MISS));
        float floor = full - alone.getHealth();
        float paid = after - player.getHealth();
        alone.discard();
        player.setHealth(1.0F);
        play(patch, SpecialMove.AXE_KICK, time -> missed[2] |= plays(patch, SorcerySpecials.AXE_KICK_MISS));
        float last = player.getHealth();
        player.setHealth(player.getMaxHealth());
        SorceryPlayers.get(player).reset();
        helper.assertTrue(!missed[0] && after == 10.0F && kicked > 0.0F && splashed > 0.0F && splashed < 0.6F * kicked && lies,
            "the kick took " + kicked + ", the floor " + splashed + ", lies " + lies + ", missed " + missed[0] + ", health " + after);
        helper.assertTrue(missed[1] && floor > 0.0F && Math.abs(paid - 1.0F) < 0.01F, "past him: missed " + missed[1] + ", the floor took " + floor + ", it cost " + paid);
        helper.assertTrue(missed[2] && last == 1.0F, "with half a heart he has " + last + " left");
        helper.succeed();
    }

    /**
     * A slime touched him in the middle of the kick out of a run, he was thrown back, and the kick went past. Now: in the
     * run before the jump anybody stops him. From the jump on nobody stops or pushes him, and a blow still costs its damage. When the kick
     * has landed, nothing hurts him while its picture stands, and nobody stops him until he is free. A kick that went past leaves him open.
     */
    @GameTest(template = "empty")
    public static void aTouchDoesNotTakeTheKickOutOfARunOffItsLine(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean somebodyThere : new boolean[] {true, false}) {
            ServerPlayer player = sorcerer(helper, "sorcery_test_kick_and_slime", FightingStyle.DIVERGENT);
            ServerPlayerPatch patch = patchOf(helper, player);
            player.getAbilities().invulnerable = false;
            Mob zombie = put(helper, EntityType.ZOMBIE, somebodyThere ? 1.1 : -6.0);
            zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            zombie.setHealth(200.0F);
            List<Integer> firm = new ArrayList<>();
            List<Integer> stands = new ArrayList<>();
            List<Integer> unhurt = new ArrayList<>();
            int[] tick = {0};
            int[] landed = {-1};
            play(patch, SpecialMove.FLYING_KICK, time -> {
                if (landed[0] < 0 && zombie.getHealth() < 200.0F) {
                    landed[0] = tick[0];
                }
                if (!patch.tryHurt(player.damageSources().generic(), 1.0F).resultType.dealtDamage()) {
                    unhurt.add(tick[0]);
                }
                if (!stunsHim(patch)) {
                    firm.add(tick[0]);
                }
                // A slime's touch pushes with this strength and stuns nobody.
                Vec3 speed = player.getDeltaMovement();
                player.knockback(0.4, 0.0, 1.0);
                if (player.getDeltaMovement().equals(speed)) {
                    stands.add(tick[0]);
                }
                player.setDeltaMovement(speed);
                tick[0]++;
            });
            zombie.discard();
            SorceryPlayers.get(player).reset();
            boolean inARow = !firm.isEmpty() && firm.getLast() - firm.getFirst() == firm.size() - 1 && stands.equals(firm)
                && firm.getLast() < MORE_TICKS_THAN_ANY_MOVE - 1;
            boolean asMeant;
            if (somebodyThere) {
                // The picture of the kick stands for a third of a second, and after it he needs about as long to be free.
                boolean picture = !unhurt.isEmpty() && unhurt.getFirst() >= landed[0] && unhurt.getLast() - unhurt.getFirst() == unhurt.size() - 1
                    && unhurt.size() >= 3 && unhurt.size() <= 14;
                asMeant = landed[0] > 0 && inARow && picture && firm.contains(landed[0] - 1) && firm.containsAll(unhurt) && firm.getLast() > unhurt.getLast();
            } else {
                // The run before the jump lasts three quarters of a second, the flight four tenths.
                asMeant = landed[0] < 0 && inARow && unhurt.isEmpty() && firm.getFirst() >= 5 && firm.size() >= 4 && firm.size() <= 14;
            }
            if (!asMeant) {
                wrong.add((somebodyThere ? "a zombie in the way" : "nobody there") + ": no stun in the ticks " + firm + ", no push in " + stands
                    + ", no damage in " + unhurt + ", landed in " + landed[0]);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** One heavy kick for the one in the way: he flies and lies. With nobody there the player rolls on through the air. */
    @GameTest(template = "empty")
    public static void theFlyingKickThrowsHimOrGoesPast(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_flying_kick", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob zombie = put(helper, EntityType.ZOMBIE, 1.1);
        boolean[] missed = {false, false};
        boolean[] lies = {false};
        List<Float> losses = new ArrayList<>();
        float[] health = {zombie.getHealth()};
        play(patch, SpecialMove.FLYING_KICK, time -> {
            missed[0] |= plays(patch, SorcerySpecials.FLYING_KICK_MISS);
            lies[0] |= Stuns.isKnockedDown(zombie);
            if (zombie.getHealth() < health[0]) {
                losses.add(health[0] - zombie.getHealth());
                health[0] = zombie.getHealth();
            }
        });
        zombie.discard();
        play(patch, SpecialMove.FLYING_KICK, time -> missed[1] |= plays(patch, SorcerySpecials.FLYING_KICK_MISS));
        SorceryPlayers.get(player).reset();
        helper.assertTrue(losses.size() == 1 && lies[0] && !missed[0], "with a zombie there: hits " + losses + ", lies " + lies[0] + ", missed " + missed[0]);
        helper.assertTrue(missed[1], "with nobody there the ending of the miss does not play");
        helper.succeed();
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
            if (time < PlainSpecials.CRASH_THROWS && losses.size() == 1) {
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

    /**
     * While he charges he can be hurt, but the attack cannot be broken off. From the press until the blow has gone
     * past no blow stuns or pushes him, and each one costs him its damage; after a miss he can be stunned like anybody. A blow that
     * has landed is not broken off either, until he is free again ({@code combat/special/Protection}). Nothing hurts him only while the picture of
     * his own heavy hit stands, and never before it.
     */
    @GameTest(template = "empty")
    public static void nothingBreaksFinalBlowOff(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double away : new double[] {1.2, 6.0}) {
            ServerPlayer player = sorcerer(helper, "sorcery_test_hyper_armor", FightingStyle.STEP_IN);
            ServerPlayerPatch patch = patchOf(helper, player);
            Mob zombie = put(helper, EntityType.ZOMBIE, away);
            zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            zombie.setHealth(200.0F);
            List<Integer> firm = new ArrayList<>();
            List<Integer> stands = new ArrayList<>();
            int[] tick = {0};
            int[] landed = {-1};
            List<Integer> unhurt = new ArrayList<>();
            boolean[] stopped = {false, false};
            play(patch, SpecialMove.FINAL_BLOW, time -> {
                if (landed[0] < 0 && zombie.getHealth() < 200.0F) {
                    landed[0] = tick[0];
                }
                if (!stunsHim(patch)) {
                    firm.add(tick[0]);
                }
                Vec3 speed = player.getDeltaMovement();
                player.knockback(1.0, 0.0, 1.0);
                if (player.getDeltaMovement().equals(speed)) {
                    stands.add(tick[0]);
                }
                player.setDeltaMovement(speed);
                if (isStopped(patch, zombie)) {
                    unhurt.add(tick[0]);
                }
                if (tick[0] == 20) {
                    // The way our own stuns go, for example those of another Sorcerer's special.
                    stopped[0] = Stuns.apply(player, 0.5F);
                    float health = player.getHealth();
                    player.setHealth(0.0F);
                    stopped[1] = !stunsHim(patch);
                    player.setHealth(health);
                }
                tick[0]++;
            });
            float lost = 200.0F - zombie.getHealth();
            zombie.discard();
            SorceryPlayers.get(player).reset();
            // The wind-up lasts two seconds, and the window of the blow is short. After a hit come its picture and the way to the pose: under a second.
            boolean inARow = !firm.isEmpty() && firm.getLast() == firm.size() - 1 && stands.equals(firm);
            boolean asLong = inARow && (away > 2.0 ? firm.size() >= 38 && firm.size() <= 48
                : landed[0] >= 38 && landed[0] <= 48 && firm.size() > landed[0] && firm.size() <= landed[0] + 30);
            boolean lands = away > 2.0 ? landed[0] < 0 : lost > 6.0F;
            // A blow at him costs its damage in every tick but those of the picture, which begins when his own blow has landed.
            boolean onlyInThePicture = unhurt.isEmpty() || landed[0] >= 0 && unhurt.getFirst() >= landed[0]
                && unhurt.getLast() - unhurt.getFirst() == unhurt.size() - 1 && unhurt.size() <= UntouchableGameTests.PICTURE_AT_MOST;
            if (!asLong || !lands || !onlyInThePicture || stopped[0] || stopped[1]) {
                wrong.add("a zombie " + away + " blocks away: no stun in the ticks " + firm + ", no push in " + stands + ", landed in " + landed[0] + " for " + lost
                    + ", a blow at him was stopped in " + unhurt + ", our own stun worked " + stopped[0] + ", he stood dead " + stopped[1]);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Blocks ahead that the clip carries this player until then, worked out from where he and the others stand now. */
    static float wayOf(ServerPlayerPatch patch, AnimationAccessor<? extends ActionAnimation> clip, float until) {
        return -placeOf(patch, clip, until).z;
    }

    /** Where the clip has carried this player by then, counted from where he began. In a loaded clip "forward" is minus z. */
    static Vec3f placeOf(ServerPlayerPatch patch, AnimationAccessor<? extends ActionAnimation> clip, float until) {
        TransformSheet way = new TransformSheet();
        clip.get().getProperty(ActionAnimationProperty.COORD_SET_BEGIN).orElseThrow().set(clip.get(), patch, way);
        return way.getInterpolatedTranslation(until);
    }

    /** Nobody aims at the zombie here. After a series it stands so near that the lunge as drawn would go through it. */
    @GameTest(template = "empty")
    public static void finalBlowEndsInFrontOfWhoeverStandsThere(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_final_blow_way", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = patchOf(helper, player);
        patch.preTick();
        float end = SorcerySpecials.FINAL_BLOW.get().getTotalTime();
        float open = wayOf(patch, SorcerySpecials.FINAL_BLOW, end);
        float windsUp = SorcerySpecials.FINAL_BLOW.get().clock(patch).drawn().loads();
        List<String> wrong = new ArrayList<>();
        // A burst of nearly two blocks, as drawn.
        if (open < 1.8F) {
            wrong.add("with nobody there he goes only " + open);
        }
        for (double distance : new double[] {0.9, 1.5, 2.5}) {
            Mob zombie = put(helper, EntityType.ZOMBIE, distance);
            float way = wayOf(patch, SorcerySpecials.FINAL_BLOW, end);
            float back = -wayOf(patch, SorcerySpecials.FINAL_BLOW, windsUp);
            zombie.discard();
            // The half step back of the wind-up is the same in front of everybody, so there is always a way to burst.
            if (Math.abs(back - 0.44F) > 0.02F) {
                wrong.add("at " + distance + " blocks he winds up " + back + " blocks back");
            }
            // An arm's length is left between them, and he does not end behind where he began.
            if (way < -0.01F || way > Math.max(0.0, distance - 1.1) + 0.01) {
                wrong.add("at " + distance + " blocks he goes " + way);
            }
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The burst goes neither over an edge nor through a wall, and with a floor under him it goes as far as drawn. */
    @GameTest(template = "empty")
    public static void finalBlowStopsAtEdgesAndWalls(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_final_blow_edge", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = patchOf(helper, player);
        runway(helper, Blocks.STONE, 6, null);
        double free = follow(patch, SpecialMove.FINAL_BLOW, SorcerySpecials.FINAL_BLOW, 0.0F).end();
        runway(helper, Blocks.AIR, 6, null);
        runway(helper, Blocks.STONE, 0, null);
        double edge = follow(patch, SpecialMove.FINAL_BLOW, SorcerySpecials.FINAL_BLOW, 0.0F).end();
        runway(helper, Blocks.AIR, 0, null);
        runway(helper, Blocks.STONE, 6, 2);
        double wall = follow(patch, SpecialMove.FINAL_BLOW, SorcerySpecials.FINAL_BLOW, 0.0F).end();
        runway(helper, Blocks.AIR, 6, 2);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(free > 1.75 && free < 2.0, "with nothing in the way he goes " + free);
        // The last floor block ends half a block ahead, and his feet are 0.3 to each side.
        helper.assertTrue(edge < 0.85, "with an edge half a block ahead he ends at " + edge);
        helper.assertTrue(wall > 1.0 && wall < 1.25, "with a wall 1.5 blocks ahead he ends at " + wall);
        helper.succeed();
    }

    /**
     * Where a stand-in begins a long way: at the edge of the chunk that is kept loaded, and four blocks beside the place of
     * the other tests. A mob left there by one that takes a few ticks stood in the way now and then.
     */
    static final Vec3 RUNWAY = FIELD.add(-4.0, 0.0, -7.0);

    /** Stone under the runway up to this many blocks ahead, and a wall there if wanted; air takes both away again. */
    static void runway(GameTestHelper helper, Block floor, int blocks, @Nullable Integer wallAt) {
        BlockPos start = BlockPos.containing(RUNWAY).below();
        for (int side = -2; side <= 2; side++) {
            for (int ahead = -2; ahead <= blocks; ahead++) {
                helper.getLevel().setBlockAndUpdate(start.offset(side, 0, ahead), floor.defaultBlockState());
            }
            for (int up = 1; wallAt != null && up <= 3; up++) {
                helper.getLevel().setBlockAndUpdate(start.offset(side, up, wallAt), floor.defaultBlockState());
            }
        }
    }

    /**
     * The clips out of a sprint whose way is measured, with the number of blocks their attack goes at least.
     */
    private enum Running {
        KICK(SpecialMove.FLYING_KICK, SorcerySpecials.FLYING_KICK, 4.8),
        SLIDE(SpecialMove.SLIDE, SorcerySpecials.SLIDE, 9.2),
        RAM(SpecialMove.GUARD_CRASH, SorcerySpecials.GUARD_CRASH, 7.5),
        DROPKICK(SpecialMove.DROPKICK, SorcerySpecials.DROPKICK, 5.6),
        LEAP(SpecialMove.CHASE_START, SorcerySpecials.CHASE_RUN, 4.9);

        private final SpecialMove move;
        private final AnimationAccessor<SpecialAnimation> clip;
        private final double least;

        Running(SpecialMove move, AnimationAccessor<SpecialAnimation> clip, double least) {
            this.move = move;
            this.clip = clip;
            this.least = least;
        }

        private FightingStyle style() {
            return switch (this) {
                case SLIDE -> FightingStyle.STEP_IN;
                case KICK, RAM -> FightingStyle.DIVERGENT;
                case DROPKICK -> FightingStyle.BRACED;
                case LEAP -> FightingStyle.FOLDING;
            };
        }
    }

    /**
     * How far he was after each tick of the move, the blend into it included.
     *
     * @param takesOff the first tick in which he is past the run-up; it is part run-up, part attack
     * @param closes   the first tick after the end of the attack, or the last one when another clip has followed
     * @param opens    the first tick in which the hit window is open
     * @param meets    the first tick with somebody hit; -1 = nobody was
     * @param times    seconds in the clip after each tick; 0 while he blends into it
     * @param brakes   for a drawing for somebody near, in which he brakes on one foot, gathers and jumps: its moments; null for every other
     * @param drawn    the way in the clip
     */
    private record Way(List<Double> places, int takesOff, int closes, int opens, int meets, List<Float> times, @Nullable RunUp.Brakes brakes, TransformSheet drawn) {
        private double step(int tick) {
            return places.get(tick) - (tick == 0 ? 0.0 : places.get(tick - 1));
        }

        private double end() {
            return places.get(places.size() - 1);
        }

        private double afterTheRunUp() {
            return places.get(Math.max(0, takesOff - 1));
        }
    }

    /**
     * Plays a move out of a sprint and moves the stand-in along it, by the clip's own rules for the way, as the player's
     * client does.
     */
    private static Way run(ServerPlayerPatch patch, Running running) {
        return run(patch, running, () -> { });
    }

    /** @param afterEachTick what the others do in every tick, after him */
    private static Way run(ServerPlayerPatch patch, Running running, Runnable afterEachTick) {
        ServerPlayer player = patch.getOriginal();
        SorceryPlayers.get(player).setFightingStyle(running.style());
        if (running == Running.LEAP) {
            player.setSprinting(true);
            for (int tick = 0; tick <= SpecialRules.SPRINT_TICKS; tick++) {
                patch.preTick();
                patch.preTickServer();
            }
        }
        return follow(patch, running.move, running.clip, 0.0F, afterEachTick);
    }

    /** The same for any move. The places are counted along the runway; with a yaw of 180 he has his back to it. */
    private static Way follow(ServerPlayerPatch patch, SpecialMove move, AnimationAccessor<SpecialAnimation> accessor, float yaw) {
        return follow(patch, move, accessor, yaw, () -> { });
    }

    private static Way follow(ServerPlayerPatch patch, SpecialMove move, AnimationAccessor<SpecialAnimation> accessor, float yaw,
                              Runnable afterEachTick) {
        return withItsWays(accessor, move == SpecialMove.CHASE_START ? SpecialPhases.CHASE_RUN : move.phases(),
            () -> walk(patch, move, accessor.get(), yaw, afterEachTick));
    }

    /** As {@link #withItsWayIfLifted}, for a clip and its drawings for somebody near: each of them may lift him. */
    static <T> T withItsWays(AnimationAccessor<SpecialAnimation> clip, SpecialPhases phases, Supplier<T> what) {
        Supplier<T> does = what;
        for (AnimationAccessor<SpecialAnimation> near : SpecialClips.nearOf(phases)) {
            Supplier<T> before = does;
            does = () -> withItsWayIfLifted(near, before);
        }
        return withItsWayIfLifted(clip, does);
    }

    /** As {@link #withItsWay}, for any clip: only one that lifts him has a track for its way. */
    static <T> T withItsWayIfLifted(AnimationAccessor<SpecialAnimation> clip, Supplier<T> what) {
        return clip.get().getProperty(ActionAnimationProperty.MOVE_VERTICAL).orElse(false) ? withItsWay(clip, what) : what.get();
    }

    /** Does something while the clip has its way, which a dedicated server leaves out: here it is read from the clip's file. */
    static <T> T withItsWay(AnimationAccessor<SpecialAnimation> clip, Supplier<T> what) {
        clip.get().addProperty(ActionAnimationProperty.COORD, wayInTheFile(clip));
        try {
            return what.get();
        } finally {
            clip.get().removeProperty(ActionAnimationProperty.COORD);
        }
    }

    /** Moves a stand-in along the way of the clip he plays, as the player's own client does. One object for one way. */
    static final class Traveller {
        private double falls = -0.05;
        private DynamicAnimation begun;

        /** Call it once after each tick of the patch. */
        void go(ServerPlayerPatch patch, ActionAnimation clip) {
            ServerPlayer player = patch.getOriginal();
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
            DynamicAnimation now = playing.getAnimation().get();
            if (now != begun) {
                begun = now;
                if (now == clip) {
                    // Epic Fight notes the place where a clip begins only on the side that moves him (ActionAnimation.begin).
                    patch.getAnimator().getVariables().put(ActionAnimation.BEGINNING_LOCATION, clip.getAccessor(), player.position());
                }
            }
            TransformSheet way = new TransformSheet();
            // The ending of a miss has no rule for its way: it goes as drawn.
            clip.getProperty(ActionAnimationProperty.COORD_SET_TICK).orElse(MoveCoordFunctions.RAW_COORD).set(now, patch, way);
            // A clip that says nothing about its way stays where it is.
            Vec3f step = clip.getProperty(ActionAnimationProperty.COORD_GET)
                .map(get -> get.get(now, patch, way, playing.getPrevElapsedTime(), playing.getElapsedTime())).orElseGet(Vec3f::new);
            // The drawing lifts him, and the game's gravity brings him down. While he is lifted Epic Fight gives back
            // what gravity takes in this tick (ActionAnimation.getCoordVector).
            if (step.y > 0.0F) {
                falls = Math.min(0.0, falls + 0.08);
            }
            // In a time without gravity the drawing alone lifts and lowers him.
            boolean floats = clip.getProperty(ActionAnimationProperty.NO_GRAVITY_TIME)
                .filter(times -> times.isTimeInPairs(now.isLinkAnimation() ? 0.0F : playing.getElapsedTime())).isPresent();
            falls = floats ? 0.0 : falls;
            player.move(MoverType.SELF, new Vec3(step.x, floats ? step.y : Math.max(0.0, step.y) + falls, step.z));
            falls = player.onGround() || floats ? 0.0 : (falls - 0.08) * 0.98;
        }
    }

    private static Way walk(ServerPlayerPatch patch, SpecialMove move, SpecialAnimation usual, float yaw, Runnable afterEachTick) {
        ServerPlayer player = patch.getOriginal();
        player.setPos(RUNWAY);
        player.setOnGround(true);
        // Epic Fight turns the body to where the player looks as soon as it may.
        player.setYRot(yaw);
        patch.setModelYRot(yaw, false);
        patch.preTick();
        SpecialMoves.start(patch, move);
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        SpecialAnimation clip = playing.getRealAnimation().get() instanceof SpecialAnimation begun ? begun : usual;
        List<Double> places = new ArrayList<>();
        List<Float> times = new ArrayList<>();
        int takesOff = -1;
        int closes = -1;
        int opens = -1;
        int meets = -1;
        Traveller traveller = new Traveller();
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
            patch.preTick();
            DynamicAnimation now = playing.getAnimation().get();
            if (playing.getRealAnimation().get() == clip) {
                if (!now.isLinkAnimation() && takesOff < 0 && playing.getElapsedTime() > clip.clock(patch).drawn().loads()) {
                    takesOff = places.size();
                }
                if (!now.isLinkAnimation() && closes < 0 && playing.getElapsedTime() >= clip.clock(patch).drawn().closes()) {
                    closes = places.size();
                }
                if (!now.isLinkAnimation() && opens < 0 && playing.getElapsedTime() >= clip.phases[0].preDelay) {
                    opens = places.size();
                }
                if (meets < 0 && !patch.getCurrentlyActuallyHitEntities().isEmpty()) {
                    meets = places.size();
                }
                traveller.go(patch, clip);
                places.add(player.getZ() - RUNWAY.z);
                times.add(now.isLinkAnimation() ? 0.0F : playing.getElapsedTime());
            }
            // On a server the kick after the slide reaches the player a little later than the touch. Until then he must not
            // slide on through the enemy.
            if (move != SpecialMove.SLIDE || tick % 4 == 3) {
                SpecialMoves.tick(patch);
            }
            afterEachTick.run();
        }
        player.setSprinting(false);
        int last = places.size() - 1;
        return new Way(places, takesOff < 0 ? last : takesOff, closes < 0 ? last : closes, opens, meets, times, clip.brakes(), clip.getCoord());
    }

    /** The track "Coord" of a clip's file: rows of a matrix with z up, whose last column is the place. */
    private static TransformSheet wayInTheFile(AnimationAccessor<SpecialAnimation> clip) {
        // Not its name: two clips may have one drawing.
        String file = "/assets/" + EpicFightSorcery.MOD_ID + "/" + clip.get().getLocation().getPath();
        try (InputStream stream = SpecialMoveGameTests.class.getResourceAsStream(file)) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(stream, file), StandardCharsets.UTF_8)).getAsJsonObject();
            for (JsonElement element : json.getAsJsonArray("animation")) {
                JsonObject track = element.getAsJsonObject();
                if (track.get("name").getAsString().equals("Coord")) {
                    List<Keyframe> keys = new ArrayList<>();
                    for (int key = 0; key < track.getAsJsonArray("time").size(); key++) {
                        JsonArray matrix = track.getAsJsonArray("transform").get(key).getAsJsonArray();
                        keys.add(new Keyframe(track.getAsJsonArray("time").get(key).getAsFloat(), JointTransform.translation(
                            new Vec3f(matrix.get(3).getAsFloat(), matrix.get(11).getAsFloat(), -matrix.get(7).getAsFloat()))));
                    }
                    return new TransformSheet(keys);
                }
            }
        } catch (IOException problem) {
            throw new UncheckedIOException(problem);
        }
        throw new IllegalStateException(file + " has no way of its own");
    }

    /** In every whole tick of the run-up he goes about as far as in a sprint, 0.28 blocks; before the slide he runs faster and faster. */
    private static void checkTheSteps(Way way, String what, List<String> wrong) {
        for (int tick = 1; tick < way.takesOff(); tick++) {
            double step = way.places().get(tick) - way.places().get(tick - 1);
            if (step < 0.2 || step > 0.41) {
                wrong.add(what + " goes " + step + " in tick " + tick + " of the wind-up");
            }
        }
    }

    /** As far as {@link Running} says for each of them, and at most a good block further, and nobody stands still while the wind-up plays. */
    @GameTest(template = "empty")
    public static void aSpecialOutOfASprintGoesFarAndNeverStandsInTheWindUp(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_far", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        runway(helper, Blocks.STONE, 18, null);
        for (Running running : Running.values()) {
            Way way = run(patch, running);
            checkTheSteps(way, running.toString(), wrong);
            // The take-off lies inside a tick, which counts as attack here.
            double attack = way.places().get(way.closes()) - way.afterTheRunUp();
            if (attack < running.least || attack > running.least + 1.2) {
                wrong.add(running + " goes " + attack + " after the wind-up, all in all " + way.end());
            }
        }
        runway(helper, Blocks.AIR, 18, null);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Wherever somebody stands on the long way, he is met and nobody runs through him, neither in the wind-up nor after it. */
    @GameTest(template = "empty")
    public static void aSpecialOutOfASprintMeetsWhoeverIsInTheWay(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_meets", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        runway(helper, Blocks.STONE, 18, null);
        for (Running running : Running.values()) {
            for (double distance : new double[] {1.0, 2.0, 3.0, 3.48, 3.88, 4.0, 4.58, 5.0, 5.18, 5.58, 5.78, 6.0, 6.18, 6.22, 6.38, 7.0, 8.0, 8.58, 9.5}) {
                if (running == Running.LEAP && distance > 9.0) {
                    // The Trickster takes off earlier than the others, so he gets less than nine blocks far, his foot included.
                    continue;
                }
                Mob zombie = put(helper, EntityType.ZOMBIE, 0.0);
                zombie.setPos(RUNWAY.x, RUNWAY.y, RUNWAY.z + distance);
                float before = zombie.getHealth();
                Way way = run(patch, running);
                if (zombie.getHealth() >= before || way.afterTheRunUp() > Math.max(0.05, distance - 0.6)) {
                    wrong.add(running + " with one " + distance + " blocks away: after the wind-up he is at " + way.afterTheRunUp()
                        + ", it lost " + (before - zombie.getHealth()));
                }
                // His sole stays at the shin. All others go on through the place where the enemy stood.
                if (running == Running.SLIDE && way.end() > Math.max(0.06, distance - 0.9)) {
                    wrong.add("the slide goes on to " + way.end() + " with one " + distance + " blocks away");
                }
                zombie.discard();
            }
        }
        runway(helper, Blocks.AIR, 18, null);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The Trickster's leap out of a run meets whoever is low or a block beside his way, as his hit out of a run does ({@code StyleHitGameTests}). */
    @GameTest(template = "empty")
    public static void theLeapOutOfARunMeetsWhoeverIsLowOrBesideHim(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_wide_leap", FightingStyle.FOLDING);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        runway(helper, Blocks.STONE, 18, null);
        for (EntityType<? extends Mob> type : List.of(EntityType.ZOMBIE, EntityType.SPIDER, EntityType.SILVERFISH)) {
            for (double ahead : new double[] {3.0, 5.0, 7.0}) {
                for (double beside : new double[] {0.0, 0.5, -0.5, 1.0, -1.0}) {
                    Mob mob = put(helper, type, 0.0);
                    mob.setPos(RUNWAY.add(beside, 0.0, ahead));
                    run(patch, Running.LEAP);
                    if (mob.getHealth() >= mob.getMaxHealth()) {
                        wrong.add(type.toShortString() + " " + ahead + " ahead and " + beside + " beside");
                    }
                    mob.discard();
                }
            }
        }
        runway(helper, Blocks.AIR, 18, null);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), "missed: " + String.join("; ", wrong));
        helper.succeed();
    }

    /** Down a hill he flies on: the floor is far below him only because he was lifted. */
    @GameTest(template = "empty")
    public static void theDropkickFliesDownAHill(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_hill", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        // Level for the run-up, then one block down for every two ahead.
        BlockPos start = BlockPos.containing(RUNWAY).below();
        List<BlockPos> hill = new ArrayList<>();
        for (int side = -2; side <= 2; side++) {
            for (int ahead = -2; ahead <= 18; ahead++) {
                hill.add(start.offset(side, -Math.max(0, ahead - 4) / 2, ahead));
            }
        }
        hill.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
        Way way = run(patch, Running.DROPKICK);
        double attack = way.places().get(way.closes()) - way.afterTheRunUp();
        hill.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
        SorceryPlayers.get(player).reset();
        // An edge deeper than 2.5 blocks still stops him, so on a hill this steep he may lose the last two ticks.
        helper.assertTrue(attack > 4.6, "down a hill he goes " + attack + " blocks after the take-off");
        helper.succeed();
    }

    /**
     * The attacks out of a run shuffled their feet, then burst forward; the ram struck before one saw
     * it, and the dropkick and the Trickster's leap hung in the air on the spot. Now the way is one curve of speed, with somebody near too, and
     * the enemy is hit as the forearms or the soles arrive. And the author: "the frames of the run-up must not be skipped", so the blow comes
     * after the whole wind-up of the settings, however near he is.
     */
    @GameTest(template = "empty")
    public static void aChargeIsOneCurveOfSpeedAndHitsWithTheLimb(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_charge", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        runway(helper, Blocks.STONE, 18, null);
        for (Running running : Running.values()) {
            checkTheCharge(helper, patch, running, wrong);
        }
        runway(helper, Blocks.AIR, 18, null);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Two moves have two moments after a hit: what goes on with the fight comes first, everything else when he has landed. After
     * the Trickster's leap out of a run it is the next leap, after the kick of the Brawler's slide the next hit, a dodge and a block.
     */
    @GameTest(template = "empty")
    public static void theFightGoesOnBeforeTheLandingIsOver(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        runway(helper, Blocks.STONE, 18, null);
        for (Running running : List.of(Running.LEAP, Running.SLIDE)) {
            boolean leap = running == Running.LEAP;
            ServerPlayer player = sorcerer(helper, "sorcery_test_goes_on", running.style());
            ServerPlayerPatch patch = patchOf(helper, player);
            SorcererSkills.settle(player);
            SpecialSlot.settle(player);
            player.setData(SorceryAttachments.CHASE, new ChaseState());
            // Another leap has to be paid.
            SorceryData data = SorceryPlayers.get(player);
            data.setStyleStep(StyleStep.MASTERY);
            data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
            data.setFocus(1.0F);
            // The slide with energy is another move: from Mastery on he sprints through the enemy.
            TestPlayers.letTheEnergyKeyGo(player);
            FocusCharge.setKeyHeld(player, leap);
            Mob husk = DropkickChaseGameTests.husk(helper, 5.0);
            int[] since = {0};
            // Ticks after the attack until each of them may begin: the special key, a dodge or a block, a hit, a step.
            int[] first = {0, 0, 0, 0};
            float[] later = {0.0F};
            float[] impact = {0.0F};
            run(patch, running, () -> {
                AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
                if (!(playing.getAnimation().get() instanceof SpecialAnimation clip) || !leap && !plays(patch, SorcerySpecials.SLIDE_KICK)
                        || playing.getElapsedTime() < clip.phases[clip.phases.length - 1].contact) {
                    return;
                }
                since[0]++;
                later[0] = clip.clock(patch).endlag();
                impact[0] = later[0] - clip.clock(patch).withImpact(0.0F).endlag();
                EntityState state = patch.getEntityState();
                boolean[] may = {patch.getSkill(SkillSlots.WEAPON_INNATE).getSkill().isExecutableState(patch) && SpecialPress.mayFollow(patch),
                    state.canUseSkill(), state.canBasicAttack(), !state.movementLocked()};
                for (int what = 0; what < may.length; what++) {
                    first[what] = first[what] == 0 && may[what] ? since[0] : first[what];
                }
            });
            SpecialPhases phases = leap ? SpecialPhases.CHASE_RUN : SpecialPhases.SLIDE;
            double early = impact[0] + SorceryConfig.SPECIAL.goesOnSeconds(phases);
            double[] meant = leap ? new double[] {early, later[0], later[0], later[0]} : new double[] {later[0], early, early, later[0]};
            for (int what = 0; what < meant.length; what++) {
                if (first[what] == 0 || Math.abs(first[what] - meant[what] / TICK) > 2.0) {
                    wrong.add(running + ": special, dodge, hit and step came after " + Arrays.toString(first) + " ticks, meant were the seconds " + Arrays.toString(meant));
                    break;
                }
            }
            husk.discard();
            TestPlayers.letTheEnergyKeyGo(player);
            DivergentFist.forgetAfterDeath(player);
            player.setData(SorceryAttachments.CHASE, new ChaseState());
            data.reset();
        }
        runway(helper, Blocks.AIR, 18, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** As fast as a zombie walks towards a player, in blocks per tick. */
    static final double ZOMBIE_WALKS = 0.115;

    /** Somebody who walks towards the player, who stands or runs before him on the runway, until he is near enough to strike or is hit. */
    static final class Walker {
        final Mob mob;
        private final ServerPlayer player;

        Walker(GameTestHelper helper, ServerPlayer player, double ahead) {
            this.player = player;
            this.mob = put(helper, EntityType.ZOMBIE, 0.0);
            // He is on his way already when the attack begins.
            mob.setPos(RUNWAY.add(0.0, 0.0, ahead + ZOMBIE_WALKS));
            mob.setOldPosAndRot();
            mob.setPos(RUNWAY.add(0.0, 0.0, ahead));
        }

        void walks() {
            mob.setOldPosAndRot();
            if (mob.getHealth() >= mob.getMaxHealth() && mob.getZ() - player.getZ() > 1.0) {
                mob.setPos(mob.position().add(0.0, 0.0, -ZOMBIE_WALKS));
            }
        }
    }

    /**
     * A zombie walks towards the player, and with the room measured to where it stood he braked to nothing
     * and then burst forward. He never does, from the distance on at which there is room for a run at all; nearer
     * he gathers on the spot, and he never bursts forward.
     */
    @GameTest(template = "empty")
    public static void aChargeAtSomebodyWhoWalksTowardsHimNeverStands(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_charge_walking", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        runway(helper, Blocks.STONE, 18, null);
        for (Running running : Running.values()) {
            for (double distance : new double[] {4.2, 5.5, 6.5, 8.0, 9.0}) {
                Walker walker = new Walker(helper, player, distance);
                player.setPos(RUNWAY);
                Way way = run(patch, running, walker::walks);
                walker.mob.discard();
                String what = running + " with one walking from " + distance + " blocks away: " + way;
                if (way.meets() < way.opens()) {
                    wrong.add("does not hit him, " + what);
                }
                if (way.brakes() != null) {
                    // Up to the blow he comes two blocks nearer, and from 4.2 on that leaves less room than the drawing takes.
                    checkTheBraking(way, distance > 5.0, what, wrong);
                    continue;
                }
                double before = 0.28;
                for (int tick = 0; tick < way.opens(); tick++) {
                    double step = way.places().get(tick) - (tick == 0 ? 0.0 : way.places().get(tick - 1));
                    if (step < (distance >= 8.0 ? 0.05 : -0.001) || step - before > 0.085) {
                        wrong.add("goes " + step + " after " + before + " in tick " + tick + ", " + what);
                    }
                    before = step;
                }
            }
        }
        runway(helper, Blocks.AIR, 18, null);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void checkTheCharge(GameTestHelper helper, ServerPlayerPatch patch, Running running, List<String> wrong) {
        // Nothing is left out in it: from the press to the first moment in which the limb can hit.
        PhaseClock clock = running.clip.get().clock(patch);
        double windUp = clock.secondsUntil(clock.drawn().strikes());
        if (Math.abs(windUp - clock.wanted().windUp()) > 0.03) {
            wrong.add(running + ": the wind-up is " + windUp + " seconds and not " + clock.wanted().windUp());
        }
        int opens = (int) Math.ceil(clock.secondsUntil(running.clip.get().phases[0].preDelay) * 20.0 - 0.001) - 1;
        for (double ahead : new double[] {1.5, 2.0, 3.0, 4.0, 5.0, 6.5, 8.0}) {
            if (PutAside.is(running.move) && (ahead < 3.0 || ahead > 6.5)) {
                continue; // No key gives it, so nobody has drawn it for somebody so near, and its run-up ends short of somebody so far.
            }
            Mob zombie = put(helper, EntityType.ZOMBIE, 0.0);
            zombie.setPos(RUNWAY.x, RUNWAY.y, RUNWAY.z + ahead);
            Way way = run(patch, running);
            zombie.discard();
            String what = running + " with one " + ahead + " blocks away: " + way;
            LOGGER.info("{}, the limb is out in tick {} of {}", what, way.opens(), opens);
            if (Math.abs(way.opens() - opens) > 1) {
                wrong.add("opens too early or too late, not in tick " + opens + ", " + what);
            }
            if (way.meets() < way.opens() || way.meets() > way.opens() + 2) {
                wrong.add("hits before or after the limb arrives, " + what);
            }
            if ((way.brakes() != null) != SpecialClips.nearOf(running == Running.LEAP ? SpecialPhases.CHASE_RUN : running.move.phases(), ahead).isPresent()) {
                wrong.add("it is the wrong drawing for that distance, " + what);
            }
            if (way.brakes() != null) {
                checkTheBraking(way, ahead >= 2.0, what, wrong);
                continue;
            }
            // With less he gathers nearly on the spot.
            boolean hasRoom = ahead >= 6.0;
            double before = 0.28;
            // The sole stays at the shin, so there the slide is over.
            int goesOnTo = running == Running.SLIDE ? way.opens() : Math.min(way.closes(), way.places().size());
            for (int tick = 0; tick < goesOnTo; tick++) {
                double step = way.places().get(tick) - (tick == 0 ? 0.0 : way.places().get(tick - 1));
                // Nobody bursts forward. Up to the hit he brakes hard only without room; after it he may lose speed.
                boolean brakes = tick < way.opens() && before - step > (hasRoom ? 0.04 : 0.26);
                if (step - before > 0.085 || brakes || step < (hasRoom ? 0.08 : -0.001)) {
                    wrong.add("goes " + step + " after " + before + " in tick " + tick + ", " + what);
                }
                before = step;
            }
        }
    }

    /**
     * A drawing in which he brakes: as long as a foot stands he goes exactly as drawn, or it would slip, and off it every tick up to the blow takes him
     * equally far, because in the air nobody gets faster.
     *
     * @param hasRoom nearer than about two blocks there is less room than the drawing takes, and the foot does slip
     */
    private static void checkTheBraking(Way way, boolean hasRoom, String what, List<String> wrong) {
        double leaps = way.step(way.opens() - 1);
        for (int tick = 1; tick < way.opens(); tick++) {
            float from = way.times().get(tick - 1);
            float to = way.times().get(tick);
            double step = way.step(tick);
            double wanted = way.drawn().getInterpolatedTranslation(from).z - way.drawn().getInterpolatedTranslation(to).z;
            if (from > 0.0F && from >= way.brakes().lands() && to <= way.brakes().leaves() && Math.abs(step - wanted) > (hasRoom ? 0.01 : 0.12)) {
                wrong.add("goes " + step + " and not " + wanted + " in tick " + tick + " while a foot stands, " + what);
            }
            if (from >= way.brakes().leaves() && (Math.abs(step - leaps) > 0.03 || step < 0.02)) {
                wrong.add("goes " + step + " in tick " + tick + " of the leap and then " + leaps + ", " + what);
            }
        }
    }

    /** An enemy who dies of the kick is no longer in the way. In the air nothing makes the player faster for that. */
    @GameTest(template = "empty")
    public static void aKickThatKillsDoesNotMakeHimFaster(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_killed_in_the_air", FightingStyle.FOLDING);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        runway(helper, Blocks.STONE, 18, null);
        for (Running running : List.of(Running.LEAP, Running.DROPKICK)) {
            for (double distance : new double[] {4.0, 6.5, 7.5}) {
                Mob zombie = put(helper, EntityType.ZOMBIE, 0.0);
                zombie.setPos(RUNWAY.x, RUNWAY.y, RUNWAY.z + distance);
                zombie.setHealth(1.0F);
                Way way = run(patch, running);
                boolean killed = zombie.isDeadOrDying();
                zombie.discard();
                double fastest = 0.0;
                for (int tick = way.opens(); tick <= Math.min(way.closes(), way.places().size() - 1); tick++) {
                    double before = way.places().get(tick - 1) - way.places().get(tick - 2);
                    fastest = Math.max(fastest, way.places().get(tick) - way.places().get(tick - 1) - before);
                }
                if (!killed || fastest > 0.03) {
                    wrong.add(running + " at " + distance + " blocks: killed " + killed + ", faster by " + fastest + ", " + way);
                }
            }
        }
        runway(helper, Blocks.AIR, 18, null);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Whoever misses out of a sprint loses his balance, and that is forward, because he was going there. */
    @GameTest(template = "empty")
    public static void aMissOutOfASprintGoesOnForward(GameTestHelper helper) {
        for (AnimationAccessor<MissAnimation> miss : List.of(SorcerySpecials.FLYING_KICK_MISS, SorcerySpecials.GUARD_CRASH_MISS, SorcerySpecials.DROPKICK_MISS,
                SorcerySpecials.CHASE_RUN_MISS, SorcerySpecials.SLIDE_MISS)) {
            TransformSheet way = miss.get().getCoord();
            float end = miss.get().getTotalTime();
            float ahead = way.getInterpolatedTranslation(0.0F).z - way.getInterpolatedTranslation(end).z;
            float aside = 0.0F;
            for (float time = 0.0F; time <= end; time += TICK) {
                aside = Math.max(aside, Math.abs(way.getInterpolatedTranslation(time).x - way.getInterpolatedTranslation(0.0F).x));
            }
            // The dropkick's is the longest: he flies past, crashes and rolls.
            float most = miss == SorcerySpecials.DROPKICK_MISS ? 6.5F : 4.8F;
            helper.assertTrue(ahead > 2.0F && ahead < most && aside < 0.1F, miss.registryName() + " goes " + ahead + " ahead and " + aside + " aside");
        }
        helper.succeed();
    }

    /** He flies higher than before; his feet must not go over a wolf or a baby zombie. */
    @GameTest(template = "empty")
    public static void theDropkickMeetsSmallMobsToo(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_small", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        runway(helper, Blocks.STONE, 18, null);
        for (EntityType<? extends Mob> type : List.of(EntityType.ZOMBIE, EntityType.WOLF, EntityType.PIG, EntityType.SPIDER)) {
            for (double distance : new double[] {2.5, 5.0, 8.0, 10.0}) {
                Mob mob = put(helper, type, 0.0);
                if (type == EntityType.ZOMBIE) {
                    mob.setBaby(true);
                }
                mob.setPos(RUNWAY.x, RUNWAY.y, RUNWAY.z + distance);
                float before = mob.getHealth();
                Way way = run(patch, Running.DROPKICK);
                if (mob.getHealth() >= before) {
                    wrong.add(type.toShortString() + " " + distance + " blocks away, " + mob.getBbHeight() + " high; he went " + way);
                }
                mob.discard();
            }
        }
        runway(helper, Blocks.AIR, 18, null);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), "The dropkick goes over: " + String.join("; ", wrong));
        helper.succeed();
    }

    /** No longer way over an edge or through a wall, in the wind-up and after it. */
    @GameTest(template = "empty")
    public static void aSpecialOutOfASprintStopsAtEdgesAndWalls(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_edges", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        for (Running running : Running.values()) {
            for (int at : new int[] {2, 6}) {
                // The last floor block, and in the second round a wall standing on the block after it.
                runway(helper, Blocks.STONE, at, null);
                double end = run(patch, running).end();
                // The block he starts on reaches half a block ahead, and his feet are 0.3 to each side.
                if (end > at + 0.85 || end < at - 0.5) {
                    wrong.add(running + " with the edge at " + (at + 0.5) + " ends at " + end);
                }
                runway(helper, Blocks.AIR, at, null);
                runway(helper, Blocks.STONE, 18, at);
                end = run(patch, running).end();
                if (end > at - 0.75 || end < at - 1.4) {
                    wrong.add(running + " with the wall at " + (at - 0.5) + " ends at " + end);
                }
                runway(helper, Blocks.AIR, 18, at);
            }
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Off the enemy he gets well away, as in an attack with a retreat. Backwards an edge or a wall stops him as well. */
    @GameTest(template = "empty")
    public static void offTheEnemyHeGetsFarAwayAndStopsAtEdgesAndWalls(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_retreat", FightingStyle.FOLDING);
        ServerPlayerPatch patch = patchOf(helper, player);
        runway(helper, Blocks.STONE, 8, null);
        double free = follow(patch, SpecialMove.CHASE_OFF, SorcerySpecials.CHASE_OFF, 180.0F).end();
        runway(helper, Blocks.AIR, 8, null);
        runway(helper, Blocks.STONE, 2, null);
        double edge = follow(patch, SpecialMove.CHASE_OFF, SorcerySpecials.CHASE_OFF, 180.0F).end();
        runway(helper, Blocks.AIR, 2, null);
        runway(helper, Blocks.STONE, 8, 3);
        double wall = follow(patch, SpecialMove.CHASE_OFF, SorcerySpecials.CHASE_OFF, 180.0F).end();
        runway(helper, Blocks.AIR, 8, 3);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(free > 3.7 && free < 4.3, "with nothing behind him he ends " + free + " blocks back");
        // As in the test above: the last floor block ends half a block further, and his feet are 0.3 to each side.
        helper.assertTrue(edge > 1.5 && edge < 2.85, "with an edge 2.5 blocks behind him he ends at " + edge);
        helper.assertTrue(wall > 1.6 && wall < 2.25, "with a wall 2.5 blocks behind him he ends at " + wall);
        helper.succeed();
    }

    /** A wave that runs on by itself asks from its own middle: a wall beside the player is no matter, one before the enemy is. */
    @GameTest(template = "empty")
    public static void aWaveLooksFromItsOwnMiddle(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_wave_sight", FightingStyle.BRACED);
        Mob zombie = put(helper, EntityType.ZOMBIE, 4.0);
        Vec3 middle = player.position().add(0.0, 0.0, 2.5);
        BlockPos wall = BlockPos.containing(player.position().add(0.0, 0.0, 1.5));
        List<String> wrong = new ArrayList<>();
        for (boolean atHisSide : new boolean[] {true, false}) {
            BlockPos lower = atHisSide ? wall : wall.offset(0, 0, 1);
            Vec3 from = atHisSide ? middle : player.position();
            for (int side = -2; side <= 2; side++) {
                for (int up = 0; up < 3; up++) {
                    helper.getLevel().setBlockAndUpdate(lower.offset(side, up, 0), Blocks.STONE.defaultBlockState());
                }
            }
            boolean touched = FloorWave.touchedFromTheMiddle(player, from, 5.0).contains(zombie);
            if (touched != atHisSide) {
                wrong.add("wall " + (atHisSide ? "beside the player" : "before the enemy") + ": touched " + touched);
            }
            for (int side = -2; side <= 2; side++) {
                for (int up = 0; up < 3; up++) {
                    helper.getLevel().setBlockAndUpdate(lower.offset(side, up, 0), Blocks.AIR.defaultBlockState());
                }
            }
        }
        zombie.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The one under the fists falls, the enemy beside him feels the splash, and a villager does not. */
    @GameTest(template = "empty")
    public static void theGroundBlowHitsUnderTheFistsAndAround(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_ground_blow", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        Mob zombie = put(helper, EntityType.ZOMBIE, 1.4);
        Mob beside = put(helper, EntityType.HUSK, 2.8);
        Mob villager = put(helper, EntityType.VILLAGER, 2.4);
        float besideBefore = beside.getHealth();
        float villagerBefore = villager.getHealth();
        float energyBefore = data.getCursedEnergy();
        float[] energyOfOne = {-1.0F};
        List<Float> losses = new ArrayList<>();
        float[] health = {zombie.getHealth()};
        boolean[] waved = {false};
        play(patch, SpecialMove.GROUND_BLOW, time -> {
            waved[0] |= plays(patch, SorcerySpecials.GROUND_WAVE);
            if (zombie.getHealth() < health[0]) {
                losses.add(health[0] - zombie.getHealth());
                health[0] = zombie.getHealth();
            }
        });
        boolean down = zombie.isDeadOrDying() || Stuns.isKnockedDown(zombie);
        float besideLost = besideBefore - beside.getHealth();
        float villagerLost = villagerBefore - villager.getHealth();
        float energyOfBoth = data.getCursedEnergy() - energyBefore;
        beside.discard();
        villager.discard();
        zombie.discard();
        // The same blow at the zombie alone gives as much cursed energy.
        data.setCursedEnergy(energyBefore);
        Mob alone = put(helper, EntityType.ZOMBIE, 1.4);
        play(patch, SpecialMove.GROUND_BLOW, time -> { });
        energyOfOne[0] = data.getCursedEnergy() - energyBefore;
        alone.discard();
        data.reset();
        helper.assertTrue(losses.size() == 1 && losses.get(0) > 6.0F, "the blow took " + losses);
        helper.assertTrue(down, "it stands after the blow");
        helper.assertTrue(besideLost > 0.0F && besideLost < losses.get(0), "the husk beside it lost " + besideLost);
        helper.assertTrue(villagerLost == 0.0F, "the splash hurt a villager: " + villagerLost);
        helper.assertTrue(!waved[0], "a plain blow sent a wave");
        helper.assertTrue(energyOfOne[0] > 0.0F && Math.abs(energyOfBoth - energyOfOne[0]) < 0.001F,
            "two enemies gave " + energyOfBoth + " cursed energy, one gives " + energyOfOne[0]);
        helper.succeed();
    }

    /** The camera may turn while he falls into the blow; it stays where the body faces. */
    @GameTest(template = "empty")
    public static void theGroundBlowStaysInFrontOfTheBody(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_turned_camera", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob ahead = put(helper, EntityType.SPIDER, 1.4);
        Mob behind = put(helper, EntityType.SPIDER, -1.8);
        float aheadBefore = ahead.getHealth();
        float behindBefore = behind.getHealth();
        play(patch, SpecialMove.GROUND_BLOW, time -> {
            if (time > 0.92) {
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

    /**
     * With Focus: who stands outside the plain splash is reached by the wave that he tears out, once, and pushed
     * away. When a stun ends his movement before that, no wave comes, and nothing is taken.
     */
    @GameTest(template = "empty")
    public static void aGroundBlowWithFocusSendsAWaveUnlessHeIsStopped(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_wave", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.MASTERY);
        List<String> wrong = new ArrayList<>();
        float leaves = SorcerySpecials.GROUND_WAVE.get().phases[0].contact;
        // Never, before he has torn it out, and when it already runs by itself.
        for (float stopsAt : new float[] {Float.POSITIVE_INFINITY, 0.1F, leaves + 0.06F}) {
            boolean stopped = stopsAt < leaves;
            data.setFocus(1.0F);
            Mob near = put(helper, EntityType.ZOMBIE, 1.4);
            near.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            near.setHealth(200.0F);
            // The fists land 0.7 blocks ahead of him: 5.6 from there, where the widest splash ends at 5 and the wave at 7.
            Mob far = put(helper, EntityType.HUSK, 6.6);
            List<Float> losses = new ArrayList<>();
            float[] health = {far.getHealth()};
            boolean[] waved = {false};
            play(patch, SpecialMove.GROUND_BLOW, time -> {
                boolean tearing = plays(patch, SorcerySpecials.GROUND_WAVE);
                waved[0] |= tearing;
                if (tearing && time > stopsAt) {
                    patch.playAnimationInstantly(Animations.BIPED_HIT_LONG);
                }
                if (far.getHealth() < health[0]) {
                    losses.add(health[0] - far.getHealth());
                    health[0] = far.getHealth();
                }
            });
            double push = far.getDeltaMovement().z;
            near.discard();
            far.discard();
            float focus = data.getFocus();
            int impacts = DivergentFist.waiting(player);
            if (!waved[0] || losses.size() != (stopped ? 0 : 1) || !stopped && !(push > 0.1) || !TestPlayers.paid(focus, stopped ? 0 : 3) || impacts != 0) {
                wrong.add("stopped at " + stopsAt + ": second movement " + waved[0] + ", the husk lost " + losses + ", push " + push + ", Focus " + focus
                    + ", late impacts " + impacts);
            }
        }
        // Nobody in reach: he does not tear anything out.
        data.setFocus(1.0F);
        boolean[] waved = {false};
        play(patch, SpecialMove.GROUND_BLOW, time -> waved[0] |= plays(patch, SorcerySpecials.GROUND_WAVE));
        if (waved[0] || data.getFocus() < 0.998F) {
            wrong.add("a wave for nobody " + waved[0] + ", Focus " + data.getFocus());
        }
        data.reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * On the server a falling player is still above the floor when his elbow meets it on his own screen. The cracks
     * and the splash have to be on the floor all the same.
     */
    @GameTest(template = "empty")
    public static void aBlowFromTheAirFindsTheFloor(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_floor", FightingStyle.BRACED);
        Vec3 floor = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        helper.setBlock(new BlockPos(1, 0, 1), Blocks.STONE);
        player.moveTo(floor.x, floor.y + 1.4, floor.z, 0.0F, 0.0F);
        Vec3 found = FloorWave.floorUnder(player, player.position(), 3.0).orElse(null);
        boolean cracks = found != null && FloorWave.crack(player, found, 3.0);
        boolean stonesFly = SpecialFx.lastSent() != null && SpecialFx.lastSent().moment() == FxMoment.FLOOR_BURSTS;
        SpecialFxPayload shown = SpecialFx.lastSent();
        FloorWave.crack(player, floor, 1.0);
        boolean cracksInTheAir = FloorWave.crack(player, player.position(), 3.0);
        boolean onlyThen = SpecialFx.lastSent() == shown;
        SorceryPlayers.get(player).reset();
        helper.assertTrue(found != null && Math.abs(found.y - floor.y) < 0.001 && cracks && !cracksInTheAir,
            "floor " + found + ", expected at " + floor.y + ", cracks " + cracks + ", in the air " + cracksInTheAir);
        helper.assertTrue(stonesFly && onlyThen, "stones fly out of a wide crack " + stonesFly + ", and only out of that " + onlyThen);
        helper.succeed();
    }

    /** Hit in the back by a heavy blow he turns round to the player as he falls: the fall is drawn over backwards, and he flies away from the blow. */
    @GameTest(template = "empty")
    public static void whoeverAHeavyBlowHitsInTheBackFallsAwayFromIt(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_hit_in_the_back", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.FLYING_KICK, SpecialMove.FINAL_BLOW)) {
            SorceryPlayers.get(player).setFightingStyle(move == SpecialMove.FINAL_BLOW ? FightingStyle.STEP_IN : FightingStyle.DIVERGENT);
            Mob zombie = put(helper, EntityType.ZOMBIE, 1.0);
            zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            zombie.setHealth(200.0F);
            zombie.setYRot(player.getYRot());
            zombie.setYHeadRot(player.getYRot());
            List<Float> losses = lossesOf(patch, move, zombie);
            boolean down = Stuns.isKnockedDown(zombie);
            double towards = SpecialPaths.ahead(zombie.getYRot()).dot(player.position().subtract(zombie.position()).normalize());
            zombie.discard();
            if (losses.isEmpty() || !down || towards < 0.99) {
                wrong.add(move + ": lost " + losses + ", knocked down " + down + ", looks towards him " + towards);
            }
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A shield helps against whoever stands before it, and not against one behind. */
    @GameTest(template = "empty")
    public static void aBlockCountsOnlyTowardsTheFront(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_round_a_block", FightingStyle.STEP_IN);
        Mob zombie = put(helper, EntityType.ZOMBIE, 1.5);
        zombie.setNoAi(true);
        List<String> wrong = new ArrayList<>();
        for (boolean shield : new boolean[] {false, true}) {
            if (shield) {
                zombie.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
                zombie.startUsingItem(InteractionHand.OFF_HAND);
                // A shield protects from the sixth tick on.
                for (int tick = 0; tick < 6; tick++) {
                    zombie.tick();
                }
            }
            for (boolean looksAtHim : new boolean[] {false, true}) {
                float yaw = player.getYRot() + (looksAtHim ? 180.0F : 0.0F);
                zombie.setYRot(yaw);
                zombie.setYHeadRot(yaw);
                boolean helps = SpecialBlows.isGuardingAgainst(zombie, player);
                if (zombie.isBlocking() != shield || helps != (shield && looksAtHim)) {
                    wrong.add("with a shield " + shield + " that is up " + zombie.isBlocking() + ", looks at him " + looksAtHim + ": helps " + helps);
                }
            }
        }
        zombie.discard();
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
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

    /** Between two hits of the series the key gives the shoulder; before a hit and without one it gives the blow on the ground. */
    @GameTest(template = "empty")
    public static void aHitOfTheSeriesOpensTheSpecialAfterIt(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_after_a_hit", FightingStyle.BRACED);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        SpecialSlot.settle(player);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob zombie = put(helper, EntityType.ZOMBIE, 0.9);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        zombie.setHealth(200.0F);
        SpecialMove before = SpecialPress.moveNow(patch).orElse(null);
        AnimationAccessor<ComboAttackAnimation> hit = SorceryStyleHits.of(FightingStyle.BRACED).combo().getFirst();
        patch.preTick();
        patch.playAnimationInstantly(hit);
        SkillContainer slot = patch.getSkill(SkillSlots.WEAPON_INNATE);
        boolean pressed = false;
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE && !pressed && plays(patch, hit); tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
            pressed = zombie.getHealth() < 200.0F && slot.requestCasting(patch, new CompoundTag());
        }
        boolean shoves = plays(patch, SorcerySpecials.SHOULDER_SHOVE);
        SpecialMove after = SpecialPress.moveNow(patch).orElse(null);
        zombie.discard();
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        SorceryPlayers.get(player).reset();
        helper.assertTrue(before == SpecialMove.GROUND_BLOW && pressed && shoves, "before a hit " + before + ", after it pressed " + pressed + ", shoves " + shoves);
        helper.assertTrue(after == SpecialMove.GROUND_BLOW, "one hit opened a second special: " + after);
        helper.succeed();
    }

    /**
     * The author: "Brawler has no special in the middle of the combo." Every style, every hit before the last that lands, with no key, with "left" and
     * with "right": the special key, pressed in every tick from the swing on, gives a special. Which one is asked elsewhere. The log says how many ticks after
     * the contact: so long the player's client has to hear of the hit. What it does when that comes later stands in {@code SpecialRulesTest}.
     */
    @GameTest(template = "empty")
    public static void everyHitInTheSeriesThatLandedGivesASpecial(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        List<String> measured = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            List<AnimationAccessor<ComboAttackAnimation>> series = SorceryStyleHits.of(style).combo();
            for (AnimationAccessor<ComboAttackAnimation> hit : series.subList(0, series.size() - 1)) {
                for (ChaseRules.Held held : List.of(ChaseRules.Held.NONE, ChaseRules.Held.LEFT, ChaseRules.Held.RIGHT)) {
                    ServerPlayer player = sorcerer(helper, "sorcery_test_in_the_series", style);
                    player.setData(SorceryAttachments.CHASE, new ChaseState());
                    player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
                    SpecialSlot.settle(player);
                    ServerPlayerPatch patch = patchOf(helper, player);
                    patch.setStamina(patch.getMaxStamina());
                    Mob zombie = ChaseGameTests.toughZombie(helper);
                    float before = zombie.getHealth();
                    patch.preTick();
                    patch.playAnimationInstantly(hit);
                    int landed = -1;
                    int begins = -1;
                    for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE && plays(patch, hit) && begins < 0; tick++) {
                        patch.preTick();
                        SpecialMoves.tick(patch);
                        landed = landed < 0 && zombie.getHealth() < before ? tick : landed;
                        begins = plays(patch, hit) && ChaseGameTests.press(patch, held) && SpecialMoves.moveRunning(player).isPresent() ? tick : begins;
                    }
                    String what = hit.registryName().getPath() + " with " + held + ": landed in tick " + landed + ", a special in tick " + begins;
                    measured.add(what);
                    if (landed < 0 || begins < landed) {
                        wrong.add(what);
                    }
                    zombie.discard();
                    // Out of the special again, or the next hit of this stand-in would begin in the middle of it.
                    for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
                        patch.preTick();
                        SpecialMoves.tick(patch);
                    }
                    player.setData(SorceryAttachments.CHASE, new ChaseState());
                    SorceryPlayers.get(player).reset();
                }
            }
        }
        LOGGER.info("The special key in a series: {}", String.join("; ", measured));
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** In the open he flies back on his feet. With a wall right behind him he is stunned there for about two seconds. */
    @GameTest(template = "empty")
    public static void theShoulderShovesAwayAndAWallStuns(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_shove", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        for (boolean wall : new boolean[] {false, true}) {
            // He stands with his back against it: nobody is moved here between the ticks.
            BlockPos behind = BlockPos.containing(FIELD.x, FIELD.y, FIELD.z + 1.5);
            for (int up = 0; up < 2; up++) {
                helper.getLevel().setBlockAndUpdate(behind.above(up), (wall ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            }
            Mob zombie = put(helper, EntityType.ZOMBIE, 1.2);
            List<Float> losses = lossesOf(patch, SpecialMove.SHOULDER_SHOVE, zombie);
            int stunned = HoldStun.stunLeft(zombie);
            double push = zombie.getDeltaMovement().z;
            if (losses.size() != 1 || Stuns.isKnockedDown(zombie) || wall && stunned < 34
                    || !wall && (Math.abs(stunned - longerStun()) > 2 || !(push > 0.5) || !shakes(zombie))) {
                wrong.add("wall " + wall + ": took " + losses + ", down " + Stuns.isKnockedDown(zombie) + ", stunned for " + stunned + " ticks, push " + push);
            }
            zombie.discard();
            for (int up = 0; up < 2; up++) {
                helper.getLevel().setBlockAndUpdate(behind.above(up), Blocks.AIR.defaultBlockState());
            }
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Ticks for which the shove and the side sweep stun: longer than the other staggers. */
    private static int longerStun() {
        return (int) Math.round(SorceryConfig.SPECIAL.powerhouseStunSeconds.get() * 20.0);
    }

    /** Is he in the stagger that lasts exactly as long as his stun? */
    private static boolean shakes(Mob zombie) {
        return plays(EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class), SorceryStyleHits.SHAKEN);
    }

    /** Seven around him: the six on the way of the arm are hit once each and all go to the side it goes to. The one behind him is not hit. */
    @GameTest(template = "empty")
    public static void theSweepHitsEverybodyAtItsSide(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_sweep", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        // Degrees from the way he has turned, to the side of the blow, and blocks away.
        double[][] places = {{0, 1.3}, {30, 1.9}, {50, 1.3}, {75, 2.2}, {95, 1.4}, {118, 1.8}, {180, 1.3}, {-80, 1.4}, {60, 3.4}};
        for (boolean left : new boolean[] {false, true}) {
            List<Mob> crowd = new ArrayList<>();
            for (double[] place : places) {
                // He looks along +z, so his left is +x.
                double angle = Math.toRadians(place[0]);
                Mob zombie = put(helper, EntityType.ZOMBIE, Math.cos(angle) * place[1]);
                zombie.setPos(FIELD.x + Math.sin(angle) * place[1] * (left ? 1.0 : -1.0), FIELD.y, zombie.getZ());
                crowd.add(zombie);
            }
            facesForTheSweep(patch, left);
            SpecialMoves.start(patch, SpecialMove.SIDE_SWEEP, left);
            boolean side = plays(patch, left ? SorcerySpecials.SIDE_SWEEP_LEFT : SorcerySpecials.SIDE_SWEEP_RIGHT);
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
                patch.preTick();
                SpecialMoves.tick(patch);
            }
            float once = crowd.getFirst().getMaxHealth() - crowd.getFirst().getHealth();
            for (int index = 0; index < places.length; index++) {
                Mob zombie = crowd.get(index);
                boolean inTheWay = index < 6;
                float lost = zombie.getMaxHealth() - zombie.getHealth();
                double aside = zombie.getDeltaMovement().x * (left ? 1.0 : -1.0);
                double ahead = zombie.getDeltaMovement().z;
                if (inTheWay ? !(lost > 0.0F) || Math.abs(lost - once) > 0.01F || !(aside > 0.2) || Math.abs(ahead) > 0.05 : lost > 0.0F) {
                    wrong.add((left ? "left, " : "right, ") + places[index][0] + " degrees: lost " + lost + ", goes aside with " + aside + ", ahead with " + ahead);
                }
                zombie.discard();
            }
            if (!side) {
                wrong.add("the wrong clip for " + (left ? "left" : "right"));
            }
            // Nobody there: each side has its own ending.
            boolean[] round = {false};
            SpecialMoves.start(patch, SpecialMove.SIDE_SWEEP, left);
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
                patch.preTick();
                SpecialMoves.tick(patch);
                round[0] |= plays(patch, left ? SorcerySpecials.SIDE_SWEEP_LEFT_MISS : SorcerySpecials.SIDE_SWEEP_RIGHT_MISS);
            }
            if (!round[0]) {
                wrong.add("no ending of its own for a miss to the " + (left ? "left" : "right"));
            }
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Four in the way of the arm, one of them right behind another: over the floor each of them goes about three blocks to that side
     * and looks against his way, and nobody is left ahead of him. The same with each of them alone. A wall there stops them all, and
     * stuns nobody for longer.
     */
    @GameTest(template = "empty")
    public static void theSweepThrowsTheCrowdToOneSide(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_sweep_side", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        // Blocks to the side of the blow, and blocks ahead, seen the way he has turned then.
        double[][] all = {{0.0, 1.2}, {0.0, 2.0}, {1.0, 1.0}, {1.4, 0.0}};
        BlockPos floor = BlockPos.containing(FIELD).below();
        for (boolean left : new boolean[] {false, true}) {
            // First the crowd, without a wall and with one, then one after the other alone.
            for (int round = 0; round < 2 + all.length; round++) {
                boolean wall = round == 1;
                double[][] places = round < 2 ? all : new double[][] {all[round - 2]};
                double side = left ? 1.0 : -1.0;
                List<BlockPos> built = new ArrayList<>();
                BlockPos.betweenClosed(floor.offset(-8, 0, -3), floor.offset(8, 0, 5)).forEach(pos -> built.add(pos.immutable()));
                if (wall) {
                    int column = left ? 3 : -3;
                    BlockPos.betweenClosed(floor.offset(column, 1, -3), floor.offset(column, 2, 5)).forEach(pos -> built.add(pos.immutable()));
                }
                built.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
                List<Mob> crowd = new ArrayList<>();
                for (double[] place : places) {
                    Mob zombie = put(helper, EntityType.ZOMBIE, place[1]);
                    zombie.setPos(FIELD.x + place[0] * side, FIELD.y, zombie.getZ());
                    // Nothing has pressed him onto the floor yet, and in the air a push carries him half as far again.
                    zombie.setOnGround(true);
                    crowd.add(zombie);
                }
                facesForTheSweep(patch, left);
                SpecialMoves.start(patch, SpecialMove.SIDE_SWEEP, left);
                for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
                    patch.preTick();
                    SpecialMoves.tick(patch);
                }
                for (int index = 0; index < places.length; index++) {
                    Mob zombie = crowd.get(index);
                    double looks = Vec3.directionFromRotation(0.0F, zombie.getYRot()).x * side;
                    int stunned = HoldStun.stunLeft(zombie);
                    // Nobody is moved here between the ticks, so the push is played out now.
                    for (int tick = 0; tick < 30; tick++) {
                        zombie.travel(Vec3.ZERO);
                    }
                    double aside = (zombie.getX() - FIELD.x) * side;
                    double gone = aside - places[index][0];
                    double ahead = zombie.getZ() - FIELD.z - places[index][1];
                    boolean longer = Math.abs(stunned - longerStun()) <= 2 && shakes(zombie);
                    boolean right = longer && wall ? gone > 0.5 && aside < 2.5 : longer && gone > 2.0 && gone < 4.5;
                    if (!right || Math.abs(ahead) > 0.3 || !(looks < -0.9)) {
                        wrong.add((left ? "left" : "right") + ", round " + round + ", number " + index + ": went " + gone + " aside to " + aside
                            + " and " + ahead + " ahead, looks " + looks + ", stunned for " + stunned);
                    }
                    zombie.discard();
                }
                built.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            }
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * After a hit of the series: the one in front of him is only shoved aside, stays on his feet and stunned, and
     * the series goes on with its third hit, which finds him without a turn. The one beside him flies off. A second sweep
     * in the same series does the same once more.
     */
    @GameTest(template = "empty")
    public static void theSweepAfterAHitGoesOnWithTheSeries(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean left : new boolean[] {false, true}) {
            double side = left ? 1.0 : -1.0;
            ServerPlayer player = beforeTheSeriesWithASweep(helper, "sorcery_test_sweep_series", left);
            ServerPlayerPatch patch = patchOf(helper, player);
            List<BlockPos> floor = new ArrayList<>();
            BlockPos under = BlockPos.containing(FIELD).below();
            BlockPos.betweenClosed(under.offset(-8, 0, -3), under.offset(8, 0, 6)).forEach(pos -> floor.add(pos.immutable()));
            floor.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
            Mob near = put(helper, EntityType.ZOMBIE, 0.0);
            near.setPos(FIELD.add(seenFrom(player.getYRot(), left, 0.0, 1.2)));
            Mob beside = put(helper, EntityType.ZOMBIE, 0.1);
            beside.setPos(FIELD.x + 2.6 * side, FIELD.y, beside.getZ());
            List<Mob> crowd = List.of(near, beside);
            for (Mob zombie : crowd) {
                zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
                zombie.setHealth(400.0F);
            }
            List<AnimationAccessor<? extends AttackAnimation>> hits = List.copyOf(SorceryStyleHits.of(FightingStyle.BRACED).combo());
            String first = missOfTheNextHit(patch, hits.get(0), near, () -> tickWith(patch, crowd));
            double nearStood = near.getX();
            double besideStood = beside.getX();
            SpecialMoves.start(patch, SpecialMove.SIDE_SWEEP, left);
            // The stand-in is moved by no clip: he goes the big step of the drawing here.
            Vec3 stepped = FIELD.add(seenFrom(0.0F, left, 1.2, -0.25));
            player.setPos(stepped);
            // Shoved to the player's left he whips to his own right.
            AnimationAccessor<WhipAnimation> whirl = left ? SorceryStyleHits.WHIRLED_TO_HIS_RIGHT : SorceryStyleHits.WHIRLED_TO_HIS_LEFT;
            boolean[] whirled = {false};
            String second = missOfTheNextHit(patch, hits.get(SeriesSpecialGameTests.HALF_A_SERIES), near, () -> {
                tickWith(patch, crowd);
                whirled[0] |= plays(EpicFightCapabilities.getEntityPatch(near, LivingEntityPatch.class), whirl) && HoldStun.stunLeft(near) >= longerStun() - 2;
            });
            double nearWent = (near.getX() - nearStood) * side;
            double besideWent = (beside.getX() - besideStood) * side;
            boolean stands = !Stuns.isKnockedDown(near) && !Stuns.isKnockedDown(beside);
            near.setPos(player.position().add(0.0, 0.0, 1.2));
            SpecialMoves.start(patch, SpecialMove.SIDE_SWEEP, left);
            // And once more round him.
            player.setPos(stepped.add(seenFrom(left ? BracedSpecials.SWEEP_TURNS : -BracedSpecials.SWEEP_TURNS, left, 1.2, -0.25)));
            String third = missOfTheNextHit(patch, hits.get(SeriesSpecialGameTests.HALF_A_SERIES), near, () -> tickWith(patch, crowd));
            if (!first.isEmpty() || !second.isEmpty() || !third.isEmpty() || nearWent < 0.2 || nearWent > 1.3 || besideWent < 2.0 || !stands
                    || !whirled[0]) {
                wrong.add((left ? "left" : "right") + ": first hit [" + first + "], second after the sweep [" + second + "], the near one went " + nearWent
                    + ", whirled aside " + whirled[0] + ", the one beside " + besideWent + ", on their feet " + stands + ", third after a second sweep [" + third + "]");
            }
            crowd.forEach(Mob::discard);
            floor.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            player.setData(SorceryAttachments.CHASE, new ChaseState());
            SorceryPlayers.get(player).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A Powerhouse about to begin his series, turned so that the sweep in it leaves him looking along +z. */
    private static ServerPlayer beforeTheSeriesWithASweep(GameTestHelper helper, String name, boolean left) {
        ServerPlayer player = sorcerer(helper, name, FightingStyle.BRACED);
        beginsHisSeries(patchOf(helper, player), left);
        return player;
    }

    static void beginsHisSeries(ServerPlayerPatch patch, boolean left) {
        ServerPlayer player = patch.getOriginal();
        SorcererSkills.settle(player);
        SkillContainer punches = patch.getSkill(SkillSlots.COMBO_ATTACKS);
        if (punches.getSkill() == null) {
            punches.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
        }
        punches.getDataManager().setData(EpicFightSkillDataKeys.COMBO_COUNTER, 0);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        facesForTheSweep(patch, left);
    }

    /**
     * Four on the way of the arm: whoever his last hit was about stays near him, though another one stands nearer, and
     * the next hit finds him. The three others go clearly further than after a sweep out of a dodge, two of them right past him, and
     * that neither moves him on nor takes him off his feet. When the arm does not reach that one, the nearest stays.
     */
    @GameTest(template = "empty")
    public static void theSweepLeavesWhomHeStruckLast(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        BlockPos under = BlockPos.containing(FIELD).below();
        for (int round = 0; round < 4; round++) {
            boolean left = round % 2 == 0;
            boolean outOfReach = round >= 2;
            double side = left ? 1.0 : -1.0;
            ServerPlayer player = beforeTheSeriesWithASweep(helper, "sorcery_test_sweep_whom", left);
            ServerPlayerPatch patch = patchOf(helper, player);
            List<BlockPos> floor = new ArrayList<>();
            BlockPos.betweenClosed(under.offset(-10, 0, -3), under.offset(10, 0, 6)).forEach(pos -> floor.add(pos.immutable()));
            floor.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
            // Blocks to the side of the blow, and blocks ahead, seen the way he has turned then: whom he strikes first, the nearest, two more.
            double[][] places = {outOfReach ? new double[] {-0.6, -1.6} : new double[] {1.13, 1.13}, {0.45, 0.75}, {0.5, 1.5}, {2.6, 0.1}};
            List<Mob> crowd = new ArrayList<>(List.of(DropkickChaseGameTests.husk(helper, 0.0)));
            Mob struck = crowd.getFirst();
            struck.setPos(FIELD.add(seenFrom(player.getYRot(), left, 0.0, 1.2)));
            Runnable tick = () -> {
                patch.preTick();
                looksWhereHeTurns(patch);
                SpecialMoves.tick(patch);
                crowd.forEach(DropkickChaseGameTests::tick);
            };
            List<AnimationAccessor<? extends AttackAnimation>> hits = List.copyOf(SorceryStyleHits.of(FightingStyle.BRACED).combo());
            String first = missOfTheNextHit(patch, hits.get(0), struck, tick);
            while (crowd.size() < places.length) {
                crowd.add(DropkickChaseGameTests.husk(helper, 0.0));
            }
            for (int index = 0; index < places.length; index++) {
                crowd.get(index).setPos(FIELD.add(places[index][0] * side, 0.0, places[index][1]));
                crowd.get(index).setDeltaMovement(Vec3.ZERO);
            }
            Mob stays = crowd.get(outOfReach ? 1 : 0);
            float unhurt = struck.getHealth();
            SpecialMoves.start(patch, SpecialMove.SIDE_SWEEP, left);
            // The stand-in is moved by no clip: he goes the big step of the drawing here.
            player.setPos(FIELD.add(seenFrom(0.0F, left, 1.2, -0.25)));
            Vec3[] ends = new Vec3[places.length];
            boolean[] fell = {false};
            String second = missOfTheNextHit(patch, hits.get(SeriesSpecialGameTests.HALF_A_SERIES), stays, () -> {
                tick.run();
                if (plays(patch, left ? SorcerySpecials.SIDE_SWEEP_LEFT : SorcerySpecials.SIDE_SWEEP_RIGHT)) {
                    for (int index = 0; index < places.length; index++) {
                        ends[index] = crowd.get(index).position();
                    }
                }
                fell[0] |= Stuns.isKnockedDown(stays);
            });
            StringBuilder went = new StringBuilder();
            boolean right = first.isEmpty() && second.isEmpty() && !fell[0] && ends[0] != null;
            for (int index = 0; index < places.length && ends[index] != null; index++) {
                double aside = (ends[index].x - FIELD.x) * side - places[index][0];
                double ahead = ends[index].z - FIELD.z - places[index][1];
                went.append(String.format(Locale.ROOT, " number %d %.2f aside, %.2f ahead;", index, aside, ahead));
                if (crowd.get(index) == stays) {
                    right &= aside > 0.2 && aside < 1.5 && Math.abs(ahead) < 0.35;
                } else if (index == 0) {
                    right &= Math.abs(aside) < 0.5 && struck.getHealth() == unhurt;
                } else {
                    right &= aside > 3.8 && aside < 7.0;
                }
            }
            if (!right) {
                wrong.add((left ? "left" : "right") + (outOfReach ? ", out of reach" : "") + ": first hit [" + first + "], second [" + second + "], fell " + fell[0]
                    + ", went" + went);
            }
            crowd.forEach(Mob::discard);
            floor.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            player.setData(SorceryAttachments.CHASE, new ChaseState());
            SorceryPlayers.get(player).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The Powerhouse's series takes the body of whoever it meets along (the author: "no impact is felt"): half a block to his left,
     * back to the right, half a block away, and the last one onto his knees. None of that takes him out of reach of the next
     * hit, or out of the stun, and a wall at each side of him changes nothing but the way he can go.
     */
    @GameTest(template = "empty")
    public static void thePowerhousesSeriesTakesHimAlongAndStillMeetsHim(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean walls : new boolean[] {false, true}) {
            ServerPlayer player = sorcerer(helper, "sorcery_test_series_whips", FightingStyle.BRACED);
            ServerPlayerPatch patch = patchOf(helper, player);
            SorcererSkills.settle(player);
            SkillContainer punches = patch.getSkill(SkillSlots.COMBO_ATTACKS);
            if (punches.getSkill() == null) {
                punches.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
            }
            punches.getDataManager().setData(EpicFightSkillDataKeys.COMBO_COUNTER, 0);
            patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
            patch.preTick();
            BlockPos under = BlockPos.containing(FIELD).below();
            List<BlockPos> built = new ArrayList<>();
            BlockPos.betweenClosed(under.offset(-4, 0, -3), under.offset(4, 0, 6)).forEach(pos -> built.add(pos.immutable()));
            for (int side : walls ? new int[] {-1, 1} : new int[0]) {
                BlockPos.betweenClosed(under.offset(side, 1, 1), under.offset(side, 3, 3)).forEach(pos -> built.add(pos.immutable()));
            }
            built.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
            Mob zombie = put(helper, EntityType.ZOMBIE, 1.2);
            zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
            zombie.setHealth(400.0F);
            zombie.setYRot(180.0F);
            zombie.setYBodyRot(180.0F);
            LivingEntityPatch<?> his = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
            Runnable tick = () -> {
                tickWith(patch, List.of(zombie));
                his.preTick();
            };
            List<String> faults = new ArrayList<>();
            // He looks at the player: his left is where x gets smaller. The last one lets the push take him away.
            double[] left = {0.5, -0.5, 0.0, 0.0};
            List<AnimationAccessor<ComboAttackAnimation>> series = SorceryStyleHits.of(FightingStyle.BRACED).combo();
            for (int hit = 0; hit < series.size(); hit++) {
                String missed = missOfTheNextHit(patch, series.get(hit), zombie, tick);
                Vec3 struck = zombie.position();
                boolean whips = plays(his, SorceryStyleHits.whipOf(series.get(hit)).orElseThrow());
                for (int ticks = 0; ticks < 6; ticks++) {
                    tick.run();
                }
                Vec3 went = zombie.position().subtract(struck);
                // Between the walls he has a fifth of a block to each side.
                boolean asDrawn = walls ? Math.abs(zombie.getX() - FIELD.x) < 0.25 : -went.x * Math.signum(left[hit]) >= Math.abs(left[hit]) / 2.0;
                if (!missed.isEmpty() || !whips || !asDrawn || hit == 2 && went.z < 0.2 || hit == 3 && went.z < 0.8) {
                    faults.add("hit " + (hit + 1) + " [" + missed + "], whips " + whips + ", went " + went);
                }
            }
            if (!faults.isEmpty()) {
                wrong.add((walls ? "between walls: " : "in the open: ") + faults);
            }
            zombie.discard();
            built.forEach(pos -> helper.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
            SorceryPlayers.get(player).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Presses for the next ordinary hit until it may begin. Empty when it was this one and has hurt him, who was still stunned when it began; else what went wrong. */
    static String missOfTheNextHit(ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit, Mob target, Runnable tick) {
        boolean waited = false;
        boolean begins = false;
        for (int ticks = 0; ticks < MORE_TICKS_THAN_ANY_MOVE && !begins; ticks++) {
            // The game presses a real player onto the floor in every tick. A stand-in would count as in the air, and get the hit in the air.
            patch.getOriginal().setOnGround(true);
            begins = patch.getSkill(SkillSlots.COMBO_ATTACKS).requestCasting(patch, new CompoundTag());
            if (!begins) {
                waited = true;
                tick.run();
            }
        }
        int stunned = HoldStun.stunLeft(target);
        if (!begins || !plays(patch, hit) || waited && stunned <= 0) {
            return "began " + begins + ", plays " + patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName() + ", he is stunned for " + stunned;
        }
        float before = target.getHealth();
        for (int ticks = 0; ticks < MORE_TICKS_THAN_ANY_MOVE && plays(patch, hit) && target.getHealth() >= before; ticks++) {
            tick.run();
        }
        return target.getHealth() < before ? "" : "went past him: he stands at " + target.position().subtract(patch.getOriginal().position());
    }

    /** One tick of the player, and the push of the last blow carries each of these on over the floor. */
    private static void tickWith(ServerPlayerPatch patch, List<Mob> crowd) {
        patch.preTick();
        looksWhereHeTurns(patch);
        SpecialMoves.tick(patch);
        crowd.forEach(mob -> mob.travel(Vec3.ZERO));
    }

    /**
     * Braced he answers the first blow from the front, and harder than the shoulder. A blow from behind or before he has set
     * himself is not answered, and when nobody strikes he is free again with all of his Focus.
     */
    @GameTest(template = "empty")
    public static void bracedHeAnswersOneBlowFromTheFront(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_brace", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        List<String> wrong = new ArrayList<>();
        Mob shoved = put(helper, EntityType.ZOMBIE, 1.2);
        float shove = lossesOf(patch, SpecialMove.SHOULDER_SHOVE, shoved).stream().reduce(0.0F, Float::sum);
        shoved.discard();

        // When the blow comes in the clip, from how many blocks ahead, and whether it is answered.
        double[][] blows = {{0.5, 1.4, 1}, {1.1, 1.4, 1}, {0.1, 1.4, 0}, {0.5, -1.4, 0}, {9.0, 1.4, 0}};
        for (double[] blow : blows) {
            Mob zombie = put(helper, EntityType.ZOMBIE, blow[1]);
            zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            zombie.setHealth(200.0F);
            data.setFocus(0.5F);
            boolean[] struck = {false, false};
            int[] answers = {0};
            int[] ticks = {0};
            int[] freeAfter = {0};
            boolean[] answering = {false};
            play(patch, SpecialMove.BRACE_ANSWER, time -> {
                ticks[0]++;
                boolean braces = plays(patch, SorcerySpecials.BRACE);
                if (braces && !struck[0] && time >= blow[0]) {
                    struck[0] = true;
                    struck[1] = isStopped(patch, zombie);
                } else if (answering[0] && time > 0.2) {
                    // One more while he winds up: it starts nothing anew.
                    isStopped(patch, zombie);
                }
                boolean answersNow = plays(patch, SorcerySpecials.BRACE_ANSWER_STRIKE);
                answers[0] += answersNow && !answering[0] ? 1 : 0;
                answering[0] = answersNow;
                freeAfter[0] = freeAfter[0] == 0 && patch.getEntityState().canUseSkill() ? ticks[0] : freeAfter[0];
            });
            float lost = 200.0F - zombie.getHealth();
            boolean answered = blow[2] > 0.0;
            // The last one of them never comes: it is the case in which nobody strikes.
            boolean right = answered ? answers[0] == 1 && lost >= 2.0F * shove - 0.01F
                : struck[0] == blow[0] < 5.0 && answers[0] == 0 && lost == 0.0F && data.getFocus() == 0.5F && freeAfter[0] > 0 && freeAfter[0] <= 40;
            if (!right || struck[1]) {
                wrong.add("a blow at " + blow[0] + " s from " + blow[1] + ": " + answers[0] + " answers, " + lost + " damage against " + shove
                    + " of the shoulder, stopped " + struck[1] + ", free after " + freeAfter[0] + " ticks, Focus " + data.getFocus());
            }
            zombie.discard();
        }
        data.reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Thrown again as soon as he is up, he would never get to strike: the second throw in a row only makes him stagger. */
    @GameTest(template = "empty")
    public static void aSecondThrowInARowOnlyStaggers(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        throwsOnlyEverySecondTime(helper, FightingStyle.BRACED, SpecialMove.DROPKICK, 1.5, wrong);
        // The heavy blow throws him later than the others, but by the same rule.
        throwsOnlyEverySecondTime(helper, FightingStyle.STEP_IN, SpecialMove.FINAL_BLOW, 0.5, wrong);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void throwsOnlyEverySecondTime(GameTestHelper helper, FightingStyle style, SpecialMove move, double pushes, List<String> wrong) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_throw_twice", style);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob zombie = put(helper, EntityType.ZOMBIE, 1.0);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        zombie.setHealth(200.0F);
        LivingEntityPatch<?> thrown = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
        // The third time he has had a blow of his own in between, so it throws him again.
        for (boolean falls : new boolean[] {true, false, true}) {
            float before = zombie.getHealth();
            play(patch, move, time -> { });
            if (Stuns.isKnockedDown(zombie) != falls || !(zombie.getHealth() < before) || !(zombie.getDeltaMovement().z > pushes)) {
                wrong.add(move + ", expected a fall " + falls + ": lies " + Stuns.isKnockedDown(zombie) + ", lost " + (before - zombie.getHealth())
                    + ", push " + zombie.getDeltaMovement().z);
            }
            // He is up again and stands where he stood.
            thrown.playAnimationInstantly(Animations.BIPED_HIT_SHORT);
            thrown.preTick();
            zombie.setDeltaMovement(Vec3.ZERO);
            zombie.setPos(FIELD.x, FIELD.y, FIELD.z + 1.0);
            if (!falls) {
                zombie.getData(SorceryAttachments.HOLD_RULES).acted(zombie.level().getGameTime());
            }
        }
        zombie.discard();
        SorceryPlayers.get(player).reset();
    }

    /** From Rhythm on a special breaks into other clips, but the hit out of a sprint opens nothing at once. */
    @GameTest(template = "empty")
    public static void aSpecialWaitsAfterASprintHitAtEveryStep(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_sprint_special", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = patchOf(helper, player);
        SorceryPlayers.get(player).setStyleStep(StyleStep.RHYTHM);
        List<String> wrong = new ArrayList<>();
        patch.preTick();
        patch.playAnimationInstantly(SorceryStyleHits.of(FightingStyle.STEP_IN).sprint());
        patch.preTick();
        boolean freeAtLast = false;
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE && !freeAtLast; tick++) {
            boolean busy = patch.getEntityState().inaction() && !BlowPause.hasBegun(patch);
            boolean follows = SpecialPress.mayFollow(patch);
            if (follows == busy) {
                wrong.add("tick " + tick + ": busy " + busy + ", a special may follow " + follows);
            }
            freeAtLast = follows && tick > 5;
            patch.preTick();
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty() && freeAtLast, "free at last: " + freeAtLast + "; " + String.join("; ", wrong));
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
        helper.assertTrue(Math.abs(waitedAt - 0.42F) < 0.01F && unhurt, "it waited at " + waitedAt + " s, zombie unhurt: " + unhurt);
        // Eight blocks add 2.0 to the damage of 2.0, which is also the most.
        float plain = 3.75F * SorceryConfig.styleModifiers(FightingStyle.BRACED).fistDamage() * 2.0F;
        helper.assertTrue(lost > plain * 1.4F, "after a fall of 8 blocks it took " + lost + ", a drop without a fall takes about " + plain);
        helper.succeed();
    }

    // =====================================================================
    // The phases and the block
    // =====================================================================

    /** The server's clock, seconds of one tick. */
    private static final float TICK = 0.05F;
    /** The author's rule: every attack freezes in its struck pose for half a second at least. */
    private static final float SHORTEST_POSE = 0.5F;

    /**
     * Plays a special once and names what is wrong with its ending.
     *
     * @param far the brace strikes only after a blow: it comes from him, who stands too far away to be hit himself
     */
    private static String faultsOfTheEnding(ServerPlayerPatch patch, SpecialMove move, BlowOutcome expected, @Nullable Mob far) {
        int[] windUp = {0};
        int[] untilItLands = {0};
        int[] stood = {0};
        int[] endlag = {0};
        boolean[] freeInThePose = {false};
        boolean[] over = {false};
        SpecialAnimation[] struck = {null};
        float[] named = {0.0F};
        String[] ending = {""};
        ServerPlayer player = patch.getOriginal();
        play(patch, move, time -> {
            if (far != null && struck[0] == null && time > 0.4) {
                isStopped(patch, far);
            }
            if (over[0] || !(patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof PhasedClip clip)) {
                return;
            }
            if (clip instanceof SpecialAnimation special && special != struck[0]) {
                // The kick after a slide is the blow that counts.
                struck[0] = special;
                untilItLands[0] = 0;
                stood[0] = 0;
                endlag[0] = 0;
            }
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
            ending[0] = playing.getRealAnimation().registryName().getPath();
            named[0] = clip.clock(patch).endlag();
            float moved = playing.getElapsedTime() - playing.getPrevElapsedTime();
            boolean stands = moved > 0.0F && moved < 0.0005F;
            windUp[0] += struck[0] != null && (playing.getAnimation().get().isLinkAnimation() || time < clip.clock(patch).drawn().strikes()) ? 1 : 0;
            untilItLands[0] += clip == struck[0] && (playing.getAnimation().get().isLinkAnimation() || time < struck[0].phases[0].contact) ? 1 : 0;
            boolean attackIsOver = clip instanceof MissAnimation || time >= struck[0].phases[struck[0].phases.length - 1].contact;
            EntityState state = patch.getEntityState();
            boolean free = state.canBasicAttack() || state.canUseSkill();
            stood[0] += stands ? 1 : 0;
            endlag[0] += attackIsOver && !free ? 1 : 0;
            freeInThePose[0] |= stands && state.canUseSkill() && (state.canBasicAttack() || move == SpecialMove.RISING_UPPERCUT);
            // On the way back after a hit he is no longer asked: he could have gone on before.
            over[0] = stood[0] > 0 && free && !stands;
        });
        List<String> faults = new ArrayList<>();
        BlowOutcome outcome = player.getData(SorceryAttachments.SPECIAL_OUTCOME);
        if (outcome != expected) {
            faults.add("came to " + outcome);
        }
        // He stands on the floor here, so his storm of kicks begins with the hop.
        SpecialPhases phases = move == SpecialMove.CHASE_STORM ? SpecialPhases.CHASE_STORM_HOP : move.phases();
        // The drop begins in its middle, because here he has not fallen far.
        float wanted = move == SpecialMove.ELBOW_DROP ? struck[0].clock(patch).wanted().windUp() : SorceryConfig.SPECIAL.lengths(phases).windUp()
            - (SpecialClips.firstOf(move).get() instanceof SpecialAnimation first ? SpecialMoves.shorterWindUp(patch, first) : 0.0F);
        if (Math.abs(windUp[0] * TICK - wanted) > 2.0F * TICK + 0.001F) {
            faults.add("wind-up " + windUp[0] * TICK + " s, not " + wanted);
        }
        // For so long an enemy is held who waits for this blow.
        int held = HoldStun.ticksToContact(patch, struck[0]);
        if (Math.abs(untilItLands[0] - held) > 2) {
            faults.add("lands after " + untilItLands[0] + " ticks, not " + held);
        }
        // Only an ending in which he loses his balance has no pose: it moves all the time.
        boolean staggersOn = expected == BlowOutcome.MISSED && (move == SpecialMove.GUARD_CRASH || move == SpecialMove.DROPKICK
            || move == SpecialMove.SLIDE || move == SpecialMove.HAMMER || move.isLeap() && move != SpecialMove.CHASE_OFF
            || move == SpecialMove.SHOULDER_SHOVE || move == SpecialMove.SIDE_SWEEP || move == SpecialMove.BRACE_ANSWER || move == SpecialMove.CARTWHEEL_KICK || move == SpecialMove.LIVER_BLOW || move == SpecialMove.KNEE_UP
            || move == SpecialMove.RISING_UPPERCUT || move == SpecialMove.AIR_KICK || move == SpecialMove.TWO_HAND_PUSH || move == SpecialMove.FLYING_KICK
            || move == SpecialMove.AXE_KICK || move == SpecialMove.BACK_KICK || move == SpecialMove.AIR_LARIAT);
        if (staggersOn ? stood[0] > 0 : stood[0] * TICK < SHORTEST_POSE - 0.001F) {
            faults.add("stood for " + stood[0] * TICK + " s");
        }
        // The kick of the slide lets the next hit in before he has landed.
        float early = move == SpecialMove.SLIDE && expected == BlowOutcome.HIT
            ? struck[0].clock(patch).withImpact(0.0F).endlag() - SorceryConfig.SPECIAL.goesOnSeconds(phases) : 0.0F;
        named[0] -= early;
        if (Math.abs(endlag[0] * TICK - named[0]) > 2.0F * TICK + 0.001F) {
            faults.add("endlag " + endlag[0] * TICK + " s, not " + named[0]);
        }
        // The clip must not shorten the punishment. It may lengthen it: he has to come to his feet and stand for half a second.
        float punishment = SorceryConfig.SPECIAL.lengths(phases).endlag(expected) - early;
        if (endlag[0] * TICK < punishment - 2.0F * TICK - 0.001F) {
            faults.add("endlag " + endlag[0] * TICK + " s, the config says " + punishment);
        }
        // What he begins behind the held picture nobody sees.
        float picture = expected != BlowOutcome.HIT ? 0.0F : player.getData(SorceryAttachments.LAST_HIT_STOP).map(HitStop.LastHitStop::seconds).orElse(0.0F);
        if (endlag[0] * TICK < picture - 2.0F * TICK - 0.001F) {
            faults.add("free after " + endlag[0] * TICK + " s, and the picture is held for " + picture);
        }
        if (freeInThePose[0] != (expected == BlowOutcome.HIT)) {
            faults.add("free in the pose: " + freeInThePose[0]);
        }
        return faults.isEmpty() ? "" : move + ", " + expected + ", " + ending[0] + ": " + String.join(", ", faults);
    }

    /**
     * The wind-up is as long as the config says. Whatever a special comes to, he is seen standing in the struck pose for half a second at least. After a
     * miss or a block he can do nothing until the endlag of the config is over; after a hit he is free while he still stands.
     */
    @GameTest(template = "empty")
    public static void everySpecialStandsForHalfASecondAndOnlyAHitFreesHimInThePose(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : SpecialMove.values()) {
            if (move == SpecialMove.COUNTER_BARRAGE || move == SpecialMove.ANSWER_STANCE) {
                continue; // They begin with a stance and strike only when somebody struck at him: CounterGameTests, AnswerStanceGameTests.
            }
            ServerPlayer player = sorcerer(helper, "sorcery_test_special_phases", styleOf(move));
            ServerPlayerPatch patch = patchOf(helper, player);
            Mob far = move == SpecialMove.BRACE_ANSWER ? put(helper, EntityType.ZOMBIE, 6.0) : null;
            String missed = faultsOfTheEnding(patch, move, BlowOutcome.MISSED, far);
            Mob zombie = putBefore(helper, EntityType.ZOMBIE, move, 0.8);
            zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            zombie.setHealth(200.0F);
            String hit = faultsOfTheEnding(patch, move, BlowOutcome.HIT, far);
            zombie.discard();
            Mob blocker = putBefore(helper, EntityType.ZOMBIE, move, 0.8);
            blocksEverything(blocker);
            String blocked = faultsOfTheEnding(patch, move, BlowOutcome.BLOCKED, far);
            blocker.discard();
            if (far != null) {
                far.discard();
            }
            DivergentFist.forgetAfterDeath(player);
            player.setData(SorceryAttachments.CHASE, new ChaseState());
            SorceryPlayers.get(player).reset();
            wrong.addAll(Stream.of(missed, hit, blocked).filter(fault -> !fault.isEmpty()).toList());
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Answers every blow the way Epic Fight's guard does. No stand-in player can be hit for real. */
    static void blocksEverything(Mob mob) {
        EpicFightCapabilities.getEntityPatch(mob, LivingEntityPatch.class).getEventListener()
            .registerEvent(EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME, event -> {
                event.cancel();
                event.setResult(AttackResult.ResultType.BLOCKED);
            }, IdentifierProvider.constant("epicfight_sorcery:test_blocker"));
    }

    /** Whoever blocks the slide stops it: he is not kicked, and the Brawler sits in front of him. */
    @GameTest(template = "empty")
    public static void aBlockedSlideGivesNoKick(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_slide_blocked", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob blocker = put(helper, EntityType.ZOMBIE, 0.8);
        blocksEverything(blocker);
        boolean[] kicked = {false};
        play(patch, SpecialMove.SLIDE, time -> kicked[0] |= plays(patch, SorcerySpecials.SLIDE_KICK));
        blocker.discard();
        SorceryPlayers.get(player).reset();
        BlowOutcome outcome = player.getData(SorceryAttachments.SPECIAL_OUTCOME);
        helper.assertTrue(!kicked[0] && outcome == BlowOutcome.BLOCKED, "kicked " + kicked[0] + ", came to " + outcome);
        helper.succeed();
    }

    static FightingStyle styleOf(SpecialMove move) {
        return move.isLeap() ? FightingStyle.FOLDING : Arrays.stream(FightingStyle.values())
            .filter(style -> Arrays.stream(SpecialRules.Situation.values()).anyMatch(now -> SpecialRules.pick(style, now).filter(move::equals).isPresent())
                || FollowUps.gives(style, move))
            // Guard Crash is put aside: no key gives it now, and it is the Base's.
            .findFirst().orElse(FightingStyle.DIVERGENT);
    }

    /** The blows that a block does not stop, of those that {@link #theHeaviestBlowsGoThroughABlock} strikes. */
    private static final Set<SpecialHit> THROUGH_A_BLOCK = EnumSet.of(SpecialHit.AXE_KICK, SpecialHit.FINAL_BLOW, SpecialHit.KNEE_UP, SpecialHit.RISING_UPPERCUT,
        SpecialHit.COUNTER_LAST, SpecialHit.GROUND_BLOW, SpecialHit.DROPKICK, SpecialHit.DROPKICK_CHASE, SpecialHit.HAMMER, SpecialHit.BRACE_ANSWER, SpecialHit.CHASE_ROUND,
        SpecialHit.CHASE_HEADBUTT, SpecialHit.CHASE_STOMP, SpecialHit.CHASE_TOP);
    /** What it costs to block the others, in punches. Those that are not here cost as much as one. */
    private static final Map<SpecialHit, Double> COSTS_THE_BLOCKER = Map.of(SpecialHit.TWO_HAND_PUSH, 1.5, SpecialHit.RETURN_STRAIGHT, 1.5, SpecialHit.CRASH_RAM, 1.5,
        SpecialHit.SHOULDER_SHOVE, 1.5, SpecialHit.BACK_KICK, 1.25, SpecialHit.AIR_KICK, 2.0, SpecialHit.ELBOW_DROP, 2.0, SpecialHit.AIR_LARIAT, 2.0);

    /** A block stops an ordinary special, and the harder ones cost more stamina; it does not stop the heaviest. */
    @GameTest(template = "empty")
    public static void theHeaviestBlowsGoThroughABlock(GameTestHelper helper) {
        ServerPlayer blocker = sorcerer(helper, "sorcery_test_blocker", FightingStyle.DIVERGENT);
        ServerPlayerPatch guard = patchOf(helper, blocker);
        SorceryData data = SorceryPlayers.get(blocker);
        data.unlockCeStep(CeStep.CE_GUARD);
        SorcererSkills.settle(blocker);
        blocker.getAbilities().invulnerable = false;
        guard.toEpicFightMode(false);
        guard.preTick();
        ServerPlayer attacker = sorcerer(helper, "sorcery_test_block_breaker", FightingStyle.STEP_IN);
        attacker.moveTo(FIELD.x, FIELD.y, FIELD.z + 1.2, 180.0F, 0.0F);
        ServerPlayerPatch striker = patchOf(helper, attacker);
        List<String> wrong = new ArrayList<>();
        List<AnimationAccessor<SpecialAnimation>> clips = List.of(SorcerySpecials.TWO_HAND_PUSH, SorcerySpecials.FLYING_KICK, SorcerySpecials.AXE_KICK, SorcerySpecials.RETURN_BLOW,
            SorcerySpecials.GUARD_CRASH, SorcerySpecials.FINAL_BLOW,
            SorcerySpecials.SLIDE, SorcerySpecials.GROUND_BLOW, SorcerySpecials.DROPKICK, SorcerySpecials.DROPKICK_CHASE, SorcerySpecials.HAMMER,
            SorcerySpecials.ELBOW_DROP, SorcerySpecials.AIR_LARIAT, SorcerySpecials.SHOULDER_SHOVE, SorcerySpecials.SIDE_SWEEP_RIGHT, SorcerySpecials.BRACE_ANSWER_STRIKE,
            SorcerySpecials.CHASE_FORWARD,
            SorcerySpecials.CHASE_HEADBUTT, SorcerySpecials.CHASE_STOMP, SorcerySpecials.CHASE_TOP, SpecialClips.sideOf(SpecialMove.CARTWHEEL_KICK, false).kick(),
            SpecialClips.sideOf(SpecialMove.LIVER_BLOW, false).kick(), SorcerySpecials.KNEE_UP, SorcerySpecials.AIR_KICK,
            SpecialClips.sideOf(SpecialMove.BACK_KICK, false).kick(), SpecialClips.sideOf(SpecialMove.CHASE_ROUND, false).kick(), SorcerySpecials.RISING_UPPERCUT,
            SorcerySpecials.COUNTER_ANSWER);
        Set<SpecialHit> through = EnumSet.noneOf(SpecialHit.class);
        AnimationAccessor<ComboAttackAnimation> punch = SorceryStyleHits.of(FightingStyle.STEP_IN).combo().get(0);
        float punched = punch.get().getEpicFightDamageSource(striker, blocker, punch.get().phases[0]).calculateImpact();
        for (AnimationAccessor<SpecialAnimation> accessor : clips) {
            SpecialAnimation clip = accessor.get();
            striker.playAnimationInstantly(accessor);
            Phase strike = clip.phases[clip.phases.length - 1];
            SpecialHit hit = clip.hitOf(strike);
            data.setFocus(0.5F);
            guard.setStamina(guard.getMaxStamina());
            CeGuardSkill.announce(blocker, true);
            boolean up = guard.getSkill(SkillSlots.GUARD).requestHold(guard, null) && guard.isHoldingAny();
            EpicFightDamageSource source = clip.getEpicFightDamageSource(striker, blocker, strike);
            boolean stopped = !guard.tryHurt(source, 3.0F).resultType.dealtDamage();
            guard.resetHolding();
            if (!up || stopped == THROUGH_A_BLOCK.contains(hit)) {
                wrong.add(hit.key() + ": guard up " + up + ", stopped " + stopped);
            }
            if (!stopped) {
                through.add(hit);
            }
            // Epic Fight takes the impact of a blow as the price of blocking it.
            float costs = source.calculateImpact() / punched;
            if (Math.abs(costs - COSTS_THE_BLOCKER.getOrDefault(hit, 1.0)) > 0.01) {
                wrong.add(hit.key() + ": a block of it costs " + costs + " times that of a punch");
            }
        }
        if (!through.equals(THROUGH_A_BLOCK)) {
            wrong.add("through a block go " + through);
        }
        data.reset();
        SorcererSkills.settle(blocker);
        SorceryPlayers.get(attacker).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // The Focus
    // =====================================================================

    /**
     * One blow meets two, and the nearer one dies of it, so no impact can follow for him: the Focus goes back, and the other one gets it. Nothing holds
     * these two, so the push does not become its strengthened form.
     */
    @GameTest(template = "empty")
    public static void whoeverDiesOfTheBlowLeavesTheFocusToTheNextOne(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_special_focus_back", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.MASTERY);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        data.setFocus(1.0F);
        Mob weak = put(helper, EntityType.ZOMBIE, 1.0);
        weak.setHealth(1.0F);
        Mob other = put(helper, EntityType.HUSK, 1.4);
        for (Mob mob : List.of(weak, other)) {
            mob.addEffect(new MobEffectInstance(EpicFightMobEffects.STUN_IMMUNITY, 200));
        }
        float before = other.getHealth();
        play(patch, SpecialMove.TWO_HAND_PUSH, time -> { });
        int waiting = DivergentFist.waiting(player);
        DivergentFist.forgetAfterDeath(player);
        boolean both = weak.isDeadOrDying() && other.isAlive() && other.getHealth() < before;
        weak.discard();
        other.discard();
        data.reset();
        helper.assertTrue(both, "the push did not kill the weak one and hurt the other");
        helper.assertTrue(waiting == 1, waiting + " impacts are on their way");
        helper.succeed();
    }

    /**
     * The author's rule: every special with cursed energy belongs to Mastery, without exception. Before it a full
     * Focus and the energy key change nothing about the special of any style, and a press waits for the next blow. At Mastery
     * the special takes its cells of the Focus and has its energy in a part of its own, so no late impact follows.
     */
    @GameTest(template = "empty")
    public static void onlyAtMasteryASpecialCarriesEnergy(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayer player = sorcerer(helper, "sorcery_test_special_energy", style);
            ServerPlayerPatch patch = patchOf(helper, player);
            SorceryData data = SorceryPlayers.get(player);
            SpecialMove move = SpecialRules.pick(style, SpecialRules.Situation.STANDING).orElseThrow();
            for (StyleStep step : StyleStep.values()) {
                player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
                player.setData(SorceryAttachments.CHASE, new ChaseState());
                data.setStyleStep(step);
                data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
                data.setFocus(1.0F);
                TestPlayers.letTheEnergyKeyGo(player);
                // One short press.
                FocusCharge.setKeyHeld(player, true);
                FocusCharge.setKeyHeld(player, false);
                Mob zombie = put(helper, EntityType.ZOMBIE, move.isLeap() ? 0.8 : style == FightingStyle.BRACED ? 1.4 : 1.2);
                zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
                zombie.setHealth(400.0F);
                play(patch, move, time -> { });
                boolean hit = zombie.getHealth() < 400.0F;
                int impacts = DivergentFist.waiting(player);
                float left = data.getFocus();
                boolean waits = FocusCharge.asksEnergy(player);
                DivergentFist.forgetAfterDeath(player);
                zombie.discard();
                boolean energy = step.isAtLeast(StyleStep.MASTERY);
                int cells = energy ? SpecialCard.of(move).focusCells() : 0;
                if (!hit || impacts != 0 || !TestPlayers.paid(left, cells) || energy && cells == 0 || waits == energy) {
                    wrong.add(move.id() + " at " + step.id() + ": hit " + hit + ", impacts " + impacts + ", Focus left " + left + ", the press waits " + waits);
                }
            }
            player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
            player.setData(SorceryAttachments.CHASE, new ChaseState());
            data.reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
