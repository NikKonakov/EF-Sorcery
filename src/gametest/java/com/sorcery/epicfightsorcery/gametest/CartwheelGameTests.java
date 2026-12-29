package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.rules.HoldRules;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.KneeBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.combat.special.SpecialProtection;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.combat.special.StyleSpecialSkill;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.BracedSpecials;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.StunType;

/**
 * GameTests of the specials to a side: the Brawler slips the blow, and his hook goes under the ribs; Base rolls aside
 * and kicks backwards out of both hands. The Brawler's knee, which goes on with a series as the hook does, is played by the same stand-in. The Brawler's cartwheel has no key: here it is begun without one. The player's way and the ticks of the enemy are played
 * here one after the other, as in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CartwheelGameTests {

    private CartwheelGameTests() {
    }

    private static final int NEVER = -1;
    /** Six blocks of floor to every side of it lie in the chunks round the one that is kept loaded. */
    private static final Vec3 PLACE = SpecialMoveGameTests.RUNWAY.add(4.0, 0.0, 5.0);
    private static final int WIDE = 6;
    private static final int LONG = 8;

    /** Stone under him, up to this many blocks to his right and left; air takes it away again. */
    private static void floor(GameTestHelper helper, Block block, int toTheSide) {
        BlockPos middle = BlockPos.containing(PLACE).below();
        for (int side = -toTheSide; side <= toTheSide; side++) {
            for (int ahead = -3; ahead <= LONG; ahead++) {
                helper.getLevel().setBlockAndUpdate(middle.offset(side, 0, ahead), block.defaultBlockState());
            }
        }
    }

    /** A wall three blocks high along the way he looks, this many blocks beside him in the direction of the x-axis. */
    private static void wall(GameTestHelper helper, Block block, int side) {
        BlockPos middle = BlockPos.containing(PLACE);
        for (int ahead = -3; ahead <= LONG; ahead++) {
            for (int up = 0; up < 3; up++) {
                helper.getLevel().setBlockAndUpdate(middle.offset(side, up, ahead), block.defaultBlockState());
            }
        }
    }

    /** Which of the two, with its style. */
    private enum Kick {
        LIVER_BLOW(FightingStyle.STEP_IN, SpecialMove.LIVER_BLOW),
        /** Straight ahead; the side means nothing. */
        KNEE_UP(FightingStyle.STEP_IN, SpecialMove.KNEE_UP),
        CARTWHEEL(FightingStyle.STEP_IN, SpecialMove.CARTWHEEL_KICK),
        BACK_KICK(FightingStyle.DIVERGENT, SpecialMove.BACK_KICK),
        SIDE_SWEEP(FightingStyle.BRACED, SpecialMove.SIDE_SWEEP);

        private final FightingStyle style;
        private final SpecialMove move;

        Kick(FightingStyle style, SpecialMove move) {
            this.style = style;
            this.move = move;
        }

        private SpecialClips.Side clips(boolean toTheLeft) {
            return this == KNEE_UP ? new SpecialClips.Side(SorcerySpecials.KNEE_UP, SpecialClips.missOf(move, false, false).orElseThrow())
                : SpecialClips.sideOf(move, toTheLeft);
        }
    }

    /** One such kick, tick by tick. */
    private static final class Wheel {
        private final ServerPlayer player;
        private final ServerPlayerPatch patch;
        private final Kick kick;
        private final boolean toTheLeft;
        private final SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        /** Nobody when it meets the air. */
        private final Mob enemy;
        private final LivingEntityPatch<?> hurt;
        private final Vec3 stood;
        private int blows;
        private int kicked = NEVER;
        /** Where he was then, seen from where the enemy stood. */
        private Vec3 struckFrom = Vec3.ZERO;
        /** The way his body faced when it had turned in the clip, and by how many degrees that was past the enemy; none while it has not. */
        private Float turnedTo;
        private double looksPast;
        private boolean missed;
        private boolean tippedOver;
        private boolean folded;
        private boolean arched;
        private boolean knockedDown;
        private double lowest = PLACE.y;
        private double widest;
        /** What the last ordinary hit was like, for the message. */
        private String lastHit = "";

        /** @param away blocks in front of him; nobody when it is null */
        private Wheel(GameTestHelper helper, boolean toTheLeft, Double away) {
            this(helper, Kick.CARTWHEEL, toTheLeft, away);
        }

        private Wheel(GameTestHelper helper, Kick kick, boolean toTheLeft, Double away) {
            this.kick = kick;
            this.toTheLeft = toTheLeft;
            this.player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_" + kick.move.id(), kick.style);
            this.patch = SpecialMoveGameTests.patchOf(helper, player);
            DivergentFist.forgetAfterDeath(player);
            player.setPos(PLACE);
            patch.setModelYRot(0.0F, false);
            patch.preTick();
            this.enemy = away == null ? null : SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.0);
            if (enemy != null) {
                enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
                enemy.setHealth(400.0F);
                enemy.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
                // Without a will of his own: once he is up again he could step at the player, and the way he flew would be wrong.
                enemy.goalSelector.removeAllGoals(goal -> true);
                enemy.targetSelector.removeAllGoals(goal -> true);
                enemy.setPos(PLACE.add(0.0, 0.0, away));
                enemy.setYRot(180.0F);
                enemy.setYBodyRot(180.0F);
                enemy.setYHeadRot(180.0F);
                enemy.setOnGround(true);
            }
            this.hurt = enemy == null ? null : EpicFightCapabilities.getEntityPatch(enemy, LivingEntityPatch.class);
            this.stood = enemy == null ? PLACE : enemy.position();
        }

        /** Everything a special with energy needs. The stand-in holds the energy key already. */
        private Wheel withEnergy(StyleStep step) {
            SorceryData data = SorceryPlayers.get(player);
            data.setStyleStep(step);
            data.setFocus(1.0F);
            return this;
        }

        private Wheel play() {
            return play(tick -> { });
        }

        /** @param eachTick hears the number of the tick after the player's part of it */
        private Wheel play(Consumer<Integer> eachTick) {
            // The way of the Brawler's moves is in a track that a dedicated server does not load; that of the others is in the body's own.
            if (kick == Kick.KNEE_UP) {
                return SpecialMoveGameTests.withItsWay(SorcerySpecials.KNEE_UP, () -> SpecialMoveGameTests.withItsWay(SorcerySpecials.KNEE_BLOWS, () -> goThrough(eachTick)));
            }
            return kick.style == FightingStyle.STEP_IN ? SpecialMoveGameTests.withItsWay(kick.clips(toTheLeft).kick(), () -> goThrough(eachTick))
                : goThrough(eachTick);
        }

        private Wheel goThrough(Consumer<Integer> eachTick) {
            begin();
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
                oneTick(tick, eachTick);
            }
            return this;
        }

        private void begin() {
            blows = 0;
            kicked = NEVER;
            SpecialMoves.start(patch, kick.move, toTheLeft);
        }

        private void oneTick(int tick, Consumer<Integer> eachTick) {
            SpecialClips.Side clips = kick.clips(toTheLeft);
            List<AnimationAccessor<? extends ActionAnimation>> his = kick == Kick.KNEE_UP ? List.of(clips.kick(), clips.miss().clip(), SorcerySpecials.KNEE_BLOWS)
                : List.of(clips.kick(), clips.miss().clip());
            float health = enemy == null ? 0.0F : enemy.getHealth();
            patch.preTick();
            if (TurnRound.hasTurned(patch) && turnedTo == null) {
                turnedTo = patch.getYRot();
                looksPast = enemy == null ? 0.0 : Math.abs(Mth.wrapDegrees(TurnRound.yawTo(player.position(), enemy.position()) - turnedTo));
            }
            SpecialMoveGameTests.looksWhereHeTurns(patch);
            for (AnimationAccessor<? extends ActionAnimation> clip : his) {
                if (SpecialMoveGameTests.plays(patch, clip)) {
                    traveller.go(patch, clip.get());
                    break;
                }
            }
            SpecialMoves.tick(patch);
            missed |= SpecialMoveGameTests.plays(patch, clips.miss().clip());
            lowest = Math.min(lowest, player.getY());
            widest = Math.max(widest, went());
            eachTick.accept(tick);
            if (enemy != null && !enemy.isRemoved()) {
                look(tick, health);
            }
        }

        /** He can punch, and this ordinary hit is the next, counted from 0. */
        private Wheel inASeries(int next) {
            SorcererSkills.settle(player);
            SkillContainer punches = patch.getSkill(SkillSlots.COMBO_ATTACKS);
            if (punches.getSkill() == null) {
                punches.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
            }
            punches.getDataManager().setData(EpicFightSkillDataKeys.COMBO_COUNTER, next);
            player.setData(SorceryAttachments.CHASE, new ChaseState());
            patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
            patch.preTick();
            return this;
        }

        /**
         * The game presses a real player onto the floor in every tick. Between two steps of a stand-in it takes him for somebody in the air,
         * and then a press would give him the hit or the special in the air.
         */
        private void standsOnTheFloor() {
            player.setOnGround(!player.level().noCollision(player, player.getBoundingBox().move(0.0, -0.1, 0.0)));
        }

        /** Asks for an ordinary hit in every tick until it may begin. True when it was this one of the series and has hurt the enemy; his pause has begun then. */
        private boolean hits(int index) {
            AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.STEP_IN).combo().get(index);
            boolean begins = false;
            int waited = 0;
            for (; waited < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && !begins; waited++) {
                standsOnTheFloor();
                begins = patch.getSkill(SkillSlots.COMBO_ATTACKS).requestCasting(patch, new CompoundTag());
                if (!begins) {
                    oneTick(waited, none -> { });
                }
            }
            lastHit = String.format(Locale.ROOT, "hit %d: begins %s after %d ticks as %s, the enemy %.2f ahead and %.2f aside", index + 1, begins, waited,
                patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName(), enemy.getZ() - player.getZ(), enemy.getX() - player.getX());
            if (!begins || !SpecialMoveGameTests.plays(patch, hit)) {
                return false;
            }
            float before = enemy.getHealth();
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && SpecialMoveGameTests.plays(patch, hit) && !BlowPause.hasBegun(patch); tick++) {
                oneTick(tick, none -> { });
            }
            return enemy.getHealth() < before;
        }

        /** Right in front of him, as near as an ordinary hit reaches. */
        private boolean standsInFrontOfHim() {
            Vec3 there = enemy.position().subtract(player.position());
            Vec3 ahead = Vec3.directionFromRotation(0.0F, patch.getYRot());
            double far = there.dot(ahead);
            return far > 0.5 && far < 2.0 && there.subtract(ahead.scale(far)).horizontalDistance() < 0.7;
        }

        private void look(int tick, float health) {
            if (enemy.getHealth() < health) {
                blows++;
                struckFrom = kicked == NEVER ? player.position().subtract(stood) : struckFrom;
                kicked = kicked == NEVER ? tick : kicked;
            }
            // To the player's left it is his own right, because he looks at the player.
            tippedOver |= SpecialMoveGameTests.plays(hurt, toTheLeft ? SorcerySpecials.KICKED_OVER_RIGHT : SorcerySpecials.KICKED_OVER_LEFT);
            folded |= SpecialMoveGameTests.plays(hurt, kick == Kick.KNEE_UP ? SorcerySpecials.REELS_FROM_THE_KNEE : SorcerySpecials.FOLDED_OVER_THE_HOOK);
            arched |= SpecialMoveGameTests.plays(hurt, SorcerySpecials.KICKED_IN_THE_BACK) || SpecialMoveGameTests.plays(hurt, SorcerySpecials.KICKED_IN_THE_BACK_LONG);
            knockedDown |= Stuns.isKnockedDown(enemy);
            EventHooks.fireEntityTickPre(enemy);
            enemy.tick();
            EventHooks.fireEntityTickPost(enemy);
        }

        /** Blocks to the side he wheels to. He looks along +z, so his left is +x. */
        private double toHisSide(Vec3 way) {
            return toTheLeft ? way.x : -way.x;
        }

        private double went() {
            return toHisSide(player.position().subtract(PLACE));
        }

        private Vec3 flew() {
            return enemy.position().subtract(stood);
        }

        /** Degrees round the enemy at the blow, from where he stood before: 90 = straight beside him. */
        private double round() {
            return Math.toDegrees(Math.atan2(toHisSide(struckFrom), -struckFrom.z));
        }

        /** Degrees between the way the enemy went and straight ahead, to the side away from the player. */
        private double flewAside() {
            return Math.toDegrees(Math.atan2(-toHisSide(flew()), flew().z));
        }

        private BlowOutcome outcome() {
            return player.getData(SorceryAttachments.SPECIAL_OUTCOME);
        }

        private float focus() {
            return SorceryPlayers.get(player).getFocus();
        }

        /** He holds a shield up in front of him and looks at the player. */
        private Wheel behindAShield() {
            Vec3 place = enemy.position();
            enemy.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            enemy.startUsingItem(InteractionHand.OFF_HAND);
            // A shield protects from the sixth tick on.
            for (int tick = 0; tick < 6; tick++) {
                enemy.tick();
            }
            enemy.setPos(place);
            enemy.setDeltaMovement(Vec3.ZERO);
            enemy.setYRot(180.0F);
            enemy.setYHeadRot(180.0F);
            return this;
        }

        private void leave() {
            if (enemy != null) {
                enemy.discard();
            }
            CartwheelGameTests.leave(player);
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "%s to the %s: went %.2f to the side, at most %.2f, and %.2f ahead, %d blows, kicked in tick %d, came to %s, miss clip %s, "
                    + "enemy went %.2f to that side and %.2f ahead, tipped over %s, folded %s, down %s, Focus %.2f, struck from %.2f to the side and %.2f ahead of the enemy: "
                    + "%.0f degrees round, his body turned to %s and %.0f degrees past him",
                kick, toTheLeft ? "left" : "right", went(), widest, player.getZ() - PLACE.z, blows, kicked, outcome(), missed,
                enemy == null ? 0.0 : toHisSide(flew()), enemy == null ? 0.0 : flew().z, tippedOver, folded, knockedDown, focus(),
                toHisSide(struckFrom), struckFrom.z, round(), turnedTo, looksPast);
        }
    }

    private static void leave(ServerPlayer player) {
        DivergentFist.forgetAfterDeath(player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
    }

    private static void check(boolean right, Wheel wheel, List<String> wrong) {
        if (!right) {
            wrong.add(wheel.toString());
        }
        wheel.leave();
    }

    private static void succeed(GameTestHelper helper, List<String> wrong) {
        floor(helper, Blocks.AIR, WIDE);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // Which key gives it
    // =====================================================================

    /** In the series the side keys give it, from standing not: there it is Final Blow; with "sneak" he waits for a blow, out of a run the slide, and in the air the air kick. */
    @GameTest(template = "empty")
    public static void aSideKeyGivesTheLiverBlowOnlyInTheSeries(GameTestHelper helper) {
        floor(helper, Blocks.AIR, WIDE); // Over a floor he would be too low for the air kick.
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_side_key", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        for (Held held : Held.values()) {
            SpecialMove expected = held == Held.SNEAK ? SpecialMove.COUNTER_BARRAGE : SpecialMove.FINAL_BLOW;
            Optional<SpecialMove> standing = SpecialPress.moveNow(patch, held);
            player.setOnGround(false);
            Optional<SpecialMove> inTheAir = SpecialPress.moveNow(patch, held);
            player.setOnGround(true);
            if (!standing.equals(Optional.of(expected)) || !inTheAir.equals(Optional.of(SpecialMove.AIR_KICK))) {
                wrong.add(held + " held: standing " + standing + ", in the air " + inTheAir);
            }
        }
        player.setSprinting(true);
        for (int tick = 0; tick <= SpecialRules.SPRINT_TICKS; tick++) {
            patch.preTick();
            patch.preTickServer();
        }
        for (Held held : Held.values()) {
            Optional<SpecialMove> running = SpecialPress.moveNow(patch, held);
            if (!running.equals(Optional.of(SpecialMove.SLIDE))) {
                wrong.add(held + " held: running " + running);
            }
        }
        player.setSprinting(false);
        leave(player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** After a hit of the ground combo, from the pause on, the press goes the way of a real one, and he slips to the side of the key. */
    @GameTest(template = "empty")
    public static void itFollowsAHitThatLandedToTheSideOfTheKey(GameTestHelper helper) {
        followsAHit(helper, Kick.LIVER_BLOW);
    }

    /** Base's roll too. It takes its stamina, and without any the key does nothing. */
    @GameTest(template = "empty")
    public static void theBackKickFollowsAHitAndCostsStamina(GameTestHelper helper) {
        followsAHit(helper, Kick.BACK_KICK);
    }

    private static void followsAHit(GameTestHelper helper, Kick kick) {
        List<String> wrong = new ArrayList<>();
        SeriesSpecialGameTests.floor(helper, Blocks.STONE);
        for (Held held : List.of(Held.LEFT, Held.RIGHT)) {
            ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_follows_" + kick.move.id(), kick.style);
            TestPlayers.weighsLikeAPlayer(player);
            ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
            SpecialSlot.settle(player);
            Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, 1.2);
            float before = husk.getHealth();
            AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(kick.style).combo().get(0);
            patch.preTick();
            patch.playAnimationInstantly(hit);
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && !BlowPause.hasBegun(patch); tick++) {
                patch.preTick();
                SpecialMoves.tick(patch);
            }
            boolean landed = husk.getHealth() < before;
            CompoundTag arguments = new CompoundTag();
            arguments.putInt(StyleSpecialSkill.HELD, held.ordinal());
            float price = kick == Kick.BACK_KICK ? patch.getModifiedStaminaConsume(SorceryConfig.SPECIAL.backKickStamina.get().floatValue()) : 0.0F;
            patch.setStamina(price / 2.0F);
            boolean withTooLittle = SpecialPress.moveNow(patch, held).isPresent();
            patch.setStamina(patch.getMaxStamina());
            float full = patch.getStamina();
            boolean begins = patch.getSkill(SkillSlots.WEAPON_INNATE).requestCasting(patch, arguments);
            boolean thatSide = SpecialMoveGameTests.plays(patch, kick.clips(held == Held.LEFT).kick());
            float paid = full - patch.getStamina();
            husk.discard();
            leave(player);
            if (!landed || !begins || !thatSide || withTooLittle != (kick != Kick.BACK_KICK) || Math.abs(paid - price) > 0.001F) {
                wrong.add(held + " held: the hit landed " + landed + ", the press was taken " + begins + ", goes to that side " + thatSide
                    + ", with too little stamina " + withTooLittle + ", paid " + paid + " of " + price);
            }
        }
        SeriesSpecialGameTests.floor(helper, Blocks.AIR);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A press of the special key, the way of a real one. */
    private static boolean press(Wheel wheel, Held held) {
        CompoundTag arguments = new CompoundTag();
        arguments.putInt(StyleSpecialSkill.HELD, held.ordinal());
        return wheel.patch.getSkill(SkillSlots.WEAPON_INNATE).requestCasting(wheel.patch, arguments);
    }

    /**
     * Final Blow comes from neutral only, or it breaks the series. After a hit that met nobody the key does nothing, to a
     * side neither, because there is nobody to go round: his hit stands, the next one is still the second, and the press is gone. When the pause is over the key gives Final Blow.
     */
    @GameTest(template = "empty")
    public static void finalBlowComesFromNeutralOnly(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.STEP_IN).combo().getFirst();
        Wheel wheel = new Wheel(helper, false, 5.0).inASeries(0);
        SpecialSlot.settle(wheel.player);
        boolean landed = wheel.hits(0);
        Optional<SpecialMove> inThePause = SpecialPress.moveNow(wheel.patch);
        Optional<SpecialMove> toTheSide = SpecialPress.moveNow(wheel.patch, Held.LEFT);
        boolean taken = press(wheel, Held.NONE);
        int next = wheel.patch.getSkill(SkillSlots.COMBO_ATTACKS).getDataManager().getDataValue(EpicFightSkillDataKeys.COMBO_COUNTER);
        boolean stands = SpecialMoveGameTests.plays(wheel.patch, hit);
        if (landed || inThePause.isPresent() || toTheSide.isPresent() || taken || next != 1 || !stands) {
            wrong.add("in the pause: the hit landed " + landed + ", the key gives " + inThePause + ", with left " + toTheSide + ", the press was taken "
                + taken + ", the next hit is " + next + ", he still stands in the hit " + stands);
        }
        for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && SpecialPress.moveNow(wheel.patch).isEmpty(); tick++) {
            wheel.oneTick(tick, none -> { });
        }
        Optional<SpecialMove> afterIt = SpecialPress.moveNow(wheel.patch);
        boolean begins = press(wheel, Held.NONE) && SpecialMoveGameTests.plays(wheel.patch, SorcerySpecials.FINAL_BLOW);
        if (!begins) {
            wrong.add("after the pause the key gives " + afterIt + ", and it does not begin");
        }
        wheel.leave();
        succeed(helper, wrong);
    }

    /**
     * Inside a series that a liver blow has gone on with, the key gives nothing in the blow's own pause, and to a side it waits after the next hit
     * for the cooldown ({@code SpecialCooldownGameTests}).
     */
    @GameTest(template = "empty")
    public static void theSecondPressInTheSeriesGivesNothing(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.withItsWay(SpecialClips.sideOf(SpecialMove.LIVER_BLOW, false).kick(), () -> {
            Wheel wheel = new Wheel(helper, Kick.LIVER_BLOW, false, 1.2).inASeries(0);
            SpecialSlot.settle(wheel.player);
            boolean first = wheel.hits(0);
            wheel.begin();
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && !BlowPause.hasBegun(wheel.patch); tick++) {
                wheel.oneTick(tick, none -> { });
            }
            wheel.standsOnTheFloor();
            Optional<SpecialMove> inTheBlow = SpecialPress.moveNow(wheel.patch).or(() -> SpecialPress.moveNow(wheel.patch, Held.RIGHT));
            boolean taken = press(wheel, Held.NONE) || press(wheel, Held.RIGHT);
            boolean second = wheel.hits(0);
            Optional<SpecialMove> afterTheSecond = SpecialPress.moveNow(wheel.patch, Held.RIGHT);
            taken |= press(wheel, Held.RIGHT);
            if (!first || inTheBlow.isPresent() || !second || afterTheSecond.isPresent() || taken) {
                wrong.add("the hits landed " + first + " and " + second + ", in the liver blow the key gives " + inTheBlow + ", after the second hit "
                    + afterTheSecond + ", a press was taken " + taken);
            }
            wheel.leave();
            return null;
        });
        succeed(helper, wrong);
    }

    // =====================================================================
    // The liver blow
    // =====================================================================

    /**
     * After an ordinary hit before the last: the enemy doubles up right in front of him, and the next ordinary
     * hit is the first of the series once more ({@code combat/special/SeriesAnew}) and finds him. So it is with a second liver blow in the same series: how often he may use it is the
     * business of its cooldown alone, which this test goes round.
     */
    @GameTest(template = "empty")
    public static void afterAHitTheSeriesGoesOn(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            SpecialMoveGameTests.withItsWay(SpecialClips.sideOf(SpecialMove.LIVER_BLOW, toTheLeft).kick(), () -> {
                Wheel wheel = new Wheel(helper, Kick.LIVER_BLOW, toTheLeft, 1.2).inASeries(0);
                boolean first = wheel.hits(0);
                wheel.begin();
                boolean second = wheel.hits(0);
                boolean inFront = wheel.standsInFrontOfHim();
                String after = wheel.toString();
                wheel.goThrough(tick -> { });
                boolean onHisFeet = wheel.folded && !wheel.knockedDown;
                if (!first || !second || !inFront || !onHisFeet || wheel.blows != 1) {
                    wrong.add("the first hit landed " + first + ", the second after the liver blow " + second + ", the enemy in front " + inFront
                        + ", on his feet after both " + onHisFeet + ", " + wheel.lastHit + " (" + after + "), the second liver blow: " + wheel);
                }
                wheel.leave();
                return null;
            });
        }
        succeed(helper, wrong);
    }

    /**
     * To the side he goes round somebody, and with nobody in reach the key gives the special without a direction. So it is too when
     * that one is too wide, or beside him is a wall or no floor.
     */
    @GameTest(template = "empty")
    public static void withNobodyToGoRoundTheKeyGivesTheKnee(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Held held : List.of(Held.LEFT, Held.RIGHT)) {
            // He looks along +z, so his left is +x.
            int side = held == Held.LEFT ? 1 : -1;
            for (String now : List.of("near", "far", "wide", "wall", "no floor")) {
                floor(helper, Blocks.STONE, WIDE);
                Wheel wheel = new Wheel(helper, Kick.LIVER_BLOW, side > 0, 1.2).inASeries(0);
                SpecialSlot.settle(wheel.player);
                boolean landed = wheel.hits(0);
                wheel.standsOnTheFloor();
                Mob there = wheel.enemy;
                switch (now) {
                    case "far" -> there.setPos(PLACE.add(0.0, 0.0, 2.4));
                    case "wide" -> {
                        there.discard();
                        there = SpecialMoveGameTests.put(helper, EntityType.RAVAGER, 0.0);
                        there.setNoAi(true);
                        there.setPos(PLACE.add(0.0, 0.0, 1.7));
                    }
                    case "wall" -> wall(helper, Blocks.STONE, side);
                    case "no floor" -> {
                        floor(helper, Blocks.AIR, WIDE);
                        floor(helper, Blocks.STONE, 0);
                    }
                    default -> there.setPos(PLACE.add(0.0, 0.0, 1.2));
                }
                Optional<SpecialMove> given = SpecialPress.moveNow(wheel.patch, held);
                SpecialMove expected = now.equals("near") ? SpecialMove.LIVER_BLOW : SpecialMove.KNEE_UP;
                if (!landed || !given.equals(Optional.of(expected))) {
                    wrong.add(held + ", " + now + ": the hit landed " + landed + ", the key gives " + given);
                }
                there.discard();
                wall(helper, Blocks.AIR, side);
                wheel.leave();
            }
        }
        succeed(helper, wrong);
    }

    /** Nobody hits him after that: he is stunned about as long as the player needs for the next hit, and then free by himself. */
    @GameTest(template = "empty")
    public static void theStaggerAfterThatEndsByItself(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        int impact = Math.round(SorceryConfig.HIT_STOP.impactSeconds(SpecialHit.LIVER_BLOW) * 20.0F);
        for (boolean toTheLeft : new boolean[] {false, true}) {
            Wheel wheel = new Wheel(helper, Kick.LIVER_BLOW, toTheLeft, 1.2).inASeries(0);
            boolean first = wheel.hits(0);
            int[] stunned = new int[1];
            wheel.play(tick -> stunned[0] += wheel.kicked != NEVER && wheel.hurt.isStunned() ? 1 : 0);
            boolean right = first && wheel.blows == 1 && wheel.folded && stunned[0] >= 10 + impact && stunned[0] <= 30 + impact && !wheel.hurt.isStunned()
                && wheel.standsInFrontOfHim();
            check(right, wheel, wrong);
            if (!right) {
                wrong.add("first hit " + first + ", stunned for " + stunned[0] + " ticks after the blow");
            }
        }
        succeed(helper, wrong);
    }

    /** After the last hit of the series, and with energy from Mastery on, where he hooks twice, it folds him too, and never throws. */
    @GameTest(template = "empty")
    public static void afterTheLastHitAndWithEnergyHeStaysOnHisFeetToo(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean last : new boolean[] {false, true}) {
            int hit = last ? 3 : 0;
            Wheel wheel = new Wheel(helper, Kick.LIVER_BLOW, false, last ? 0.9 : 1.2).inASeries(hit);
            boolean landed = wheel.hits(hit);
            if (last) {
                // It knocks him a block back, and in the game the player goes after his fist; the stand-in has stayed where he was.
                wheel.enemy.setPos(PLACE.add(0.0, 0.0, 1.2));
            } else {
                wheel.withEnergy(StyleStep.MASTERY);
            }
            wheel.play();
            check(landed && wheel.blows == (last ? 1 : 2) && wheel.folded && !wheel.knockedDown, wheel, wrong);
            if (!landed) {
                wrong.add("hit " + (hit + 1) + " has not landed");
            }
        }
        succeed(helper, wrong);
    }

    /** What a player does with the energy key from the hit of his series to the special. */
    private enum KeyPlay {
        /** Down all the time. */
        HELD(true),
        /** A tap at the touch, which is the timed hit, and another just before the special key. */
        TAPS_AGAIN_BEFORE_IT(true),
        /** The same, and the other one when the special has begun. */
        TAPS_AGAIN_IN_IT(true),
        /** Only the tap at the touch: it has gone into the hit, so the special is ordinary. */
        TAPS_ONCE(false);

        private final boolean brings;

        KeyPlay(boolean brings) {
            this.brings = brings;
        }
    }

    /** Ticks between the beginning of the special and the tap in it. */
    private static final int TAPS_LATE = 3;

    private static void taps(ServerPlayer player) {
        FocusCharge.setKeyHeld(player, true);
        FocusCharge.setKeyHeld(player, false);
    }

    /**
     * The whole way of a player: a hit of the series, then the special key with a side key, and the energy key held or tapped. With a full gauge that is a
     * Black Flash after every hit and to both sides, but for a special that has got no press of its own.
     */
    @GameTest(template = "empty")
    public static void withFocusInTheSeriesItIsABlackFlash(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.25);
        try {
            for (KeyPlay play : KeyPlay.values()) {
                for (int hit = 0; hit < 4; hit++) {
                    flashesInTheSeries(helper, play, hit, Held.LEFT, wrong);
                    flashesInTheSeries(helper, play, hit, Held.RIGHT, wrong);
                }
            }
        } finally {
            SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
        }
        succeed(helper, wrong);
    }

    private static void flashesInTheSeries(GameTestHelper helper, KeyPlay play, int hit, Held side, List<String> wrong) {
        boolean toTheLeft = side == Held.LEFT;
        SpecialMoveGameTests.withItsWay(SpecialClips.sideOf(SpecialMove.LIVER_BLOW, toTheLeft).kick(), () -> {
            Wheel wheel = new Wheel(helper, Kick.LIVER_BLOW, toTheLeft, hit == 3 ? 0.9 : 1.2).withEnergy(StyleStep.BLACK_FLASH);
            // Making the stand-in has switched the wind-up of the Focus off.
            SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.25);
            wheel.patch.toEpicFightMode(false);
            wheel.inASeries(hit);
            SorceryData data = SorceryPlayers.get(wheel.player);
            SpecialSlot.settle(wheel.player);
            if (play != KeyPlay.HELD) {
                TestPlayers.letTheEnergyKeyGo(wheel.player);
            }
            boolean landed = wheel.hits(hit);
            float before = data.getFocus();
            if (play != KeyPlay.HELD) {
                taps(wheel.player);
            }
            boolean timed = play == KeyPlay.HELD || data.getFocus() < before && !FocusCharge.asksEnergy(wheel.player);
            // The hit has moved him, and in the game the player goes after his fist.
            wheel.enemy.setPos(PLACE.add(0.0, 0.0, 1.2));
            FlashGauge.forget(wheel.player);
            data.setFlow(1.0F);
            FlashGauge.tick(wheel.player);
            FlashGauge.tick(wheel.player);
            float focus = data.getFocus();
            if (play == KeyPlay.TAPS_AGAIN_BEFORE_IT) {
                taps(wheel.player);
            }
            int began = NEVER;
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
                wheel.standsOnTheFloor();
                if (began == NEVER && press(wheel, side)) {
                    began = tick;
                }
                if (play == KeyPlay.TAPS_AGAIN_IN_IT && began != NEVER && tick == began + TAPS_LATE) {
                    taps(wheel.player);
                }
                wheel.oneTick(tick, none -> { });
            }
            boolean flash = wheel.enemy.hasEffect(SorceryEffects.BLACK_FLASH_MARK) && data.getFlow() < 0.5F;
            boolean plain = !wheel.enemy.hasEffect(SorceryEffects.BLACK_FLASH_MARK) && data.getFlow() >= 1.0F;
            // Neither of the two takes anything from the Focus.
            if (!landed || !timed || began == NEVER || !(play.brings ? flash : plain) || data.getFocus() < focus) {
                wrong.add(play + ", hit " + (hit + 1) + " landed " + landed + ", timed " + timed + ", " + side + " begins at " + began + ", a Black Flash " + flash
                    + ", gauge " + data.getFlow() + ", Focus " + focus + " and then " + data.getFocus() + ", " + wheel);
            }
            wheel.patch.toVanillaMode(false);
            FlashGauge.forget(wheel.player);
            wheel.leave();
            return null;
        });
    }

    /**
     * To both sides: somebody right in front of him, a step away, and as far as he goes after him. The hook comes from straight beside him, he gives way along
     * the new line by about half a block, and the player's body has turned to him.
     */
    @GameTest(template = "empty")
    public static void theLiverBlowFoldsHimOnTheSpot(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            for (double away : new double[] {0.9, 1.3, 1.7}) {
                Wheel wheel = new Wheel(helper, Kick.LIVER_BLOW, toTheLeft, away).play();
                double flew = wheel.flew().horizontalDistance();
                check(wheel.blows == 1 && wheel.outcome() == BlowOutcome.HIT && wheel.folded && !wheel.knockedDown && !wheel.missed
                    && flew > 0.2 && flew < 1.0 && Math.abs(wheel.flewAside() - 90.0) < 25.0
                    && Math.abs(wheel.round() - 90.0) < 20.0 && wheel.turnedTo != null && wheel.looksPast < 5.0, wheel, wrong);
            }
        }
        succeed(helper, wrong);
    }

    /** In a game alone the player of the server and the one of the client have the same id, so they are equal. Each remembers his own way round all the same. */
    @GameTest(template = "empty")
    public static void whoGoesRoundIsNotTakenForAnotherWithHisId(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        Wheel wheel = new Wheel(helper, Kick.LIVER_BLOW, false, 1.3).play();
        ServerPlayer other = TestPlayers.standIn(helper, "sorcery_same_id");
        int id = other.getId();
        other.setId(wheel.player.getId());
        boolean areEqual = other.equals(wheel.player);
        boolean his = TurnRound.whereHeIs(wheel.player, 1.0F).isPresent();
        boolean theOthers = TurnRound.whereHeIs(other, 1.0F).isPresent();
        other.setId(id);
        wheel.leave();
        floor(helper, Blocks.AIR, WIDE);
        helper.assertTrue(areEqual && his && !theOthers, "equal " + areEqual + ", he goes round somebody " + his + ", the other does " + theOthers);
        helper.succeed();
    }

    /** A block stops it, and whoever is out of reach or behind him is not met; the Focus stays. He does not walk off an edge beside or before him. */
    @GameTest(template = "empty")
    public static void aBlockStopsTheLiverBlowAndNobodyThereIsAMiss(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            floor(helper, Blocks.STONE, WIDE);
            Wheel blocked = new Wheel(helper, Kick.LIVER_BLOW, toTheLeft, 1.2).withEnergy(StyleStep.MASTERY);
            SpecialMoveGameTests.blocksEverything(blocked.enemy);
            blocked.play();
            check(blocked.blows == 0 && blocked.outcome() == BlowOutcome.BLOCKED && !blocked.folded && !blocked.missed && blocked.focus() > 0.999F, blocked, wrong);
            for (Double away : new Double[] {null, 3.5, -1.2}) {
                Wheel wheel = new Wheel(helper, Kick.LIVER_BLOW, toTheLeft, away).withEnergy(StyleStep.MASTERY).play();
                check(wheel.blows == 0 && wheel.outcome() == BlowOutcome.MISSED && wheel.missed && wheel.focus() > 0.999F, wheel, wrong);
            }
            floor(helper, Blocks.AIR, WIDE);
            helper.getLevel().setBlockAndUpdate(BlockPos.containing(PLACE).below(), Blocks.STONE.defaultBlockState());
            Wheel onOneBlock = new Wheel(helper, Kick.LIVER_BLOW, toTheLeft, null).play();
            check(onOneBlock.lowest > PLACE.y - 0.2, onOneBlock, wrong);
        }
        succeed(helper, wrong);
    }

    // =====================================================================
    // The knee
    // =====================================================================

    /**
     * Out of a hit before the last that landed, without a key to the side or back. Out of one that a shield has stopped with every key. The last
     * hit of the series opens nothing when it is stopped.
     */
    @GameTest(template = "empty")
    public static void theKneeFollowsAHitThatLandedAndOneThatWasStopped(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (int hit : new int[] {0, 2, 3}) {
            for (boolean blocks : new boolean[] {false, true}) {
                for (Held held : Held.values()) {
                    if (hit == 3 && !blocks) {
                        continue;
                    }
                    Wheel wheel = new Wheel(helper, Kick.KNEE_UP, false, 1.0).inASeries(hit);
                    SpecialSlot.settle(wheel.player);
                    if (blocks) {
                        wheel.behindAShield();
                    }
                    boolean hurt = wheel.hits(hit);
                    boolean knee = SpecialPress.moveNow(wheel.patch, held).equals(Optional.of(SpecialMove.KNEE_UP));
                    boolean wanted = hit < 3 && (blocks || held == Held.NONE || held == Held.BACK);
                    if (hurt == blocks || knee != wanted) {
                        wrong.add("hit " + (hit + 1) + (blocks ? " stopped, " : ", ") + held + ": hurt him " + hurt + ", the knee " + knee + " (" + wheel.lastHit + ")");
                    }
                    wheel.leave();
                }
            }
        }
        succeed(helper, wrong);
    }

    /** His shield goes down or his head flies back, he keeps his feet, and the next ordinary hit is the first of the series once more and finds him. */
    @GameTest(template = "empty")
    public static void theKneeOpensAGuardAndTheSeriesGoesOn(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean blocks : new boolean[] {false, true}) {
            SpecialMoveGameTests.withItsWay(SorcerySpecials.KNEE_UP, () -> {
                Wheel wheel = new Wheel(helper, Kick.KNEE_UP, false, 1.0).inASeries(0);
                if (blocks) {
                    wheel.behindAShield();
                }
                boolean first = wheel.hits(0);
                float before = wheel.enemy.getHealth();
                wheel.begin();
                boolean second = wheel.hits(0);
                boolean right = first != blocks && second && before > wheel.enemy.getHealth() && wheel.outcome() == BlowOutcome.HIT && !wheel.enemy.isBlocking()
                    && wheel.folded != blocks && !wheel.knockedDown && wheel.standsInFrontOfHim();
                check(right, wheel, wrong);
                if (!right) {
                    wrong.add((blocks ? "behind a shield" : "without a shield") + ": the first hit hurt him " + first + ", the second " + second + ", " + wheel.lastHit);
                }
                return null;
            });
        }
        succeed(helper, wrong);
    }

    /** Near, a step away, and somebody who is not as high as the knee. Nobody there, out of reach or behind him: the lunge of the miss, and the Focus stays. */
    @GameTest(template = "empty")
    public static void whomTheKneeMeets(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (double away : new double[] {0.9, 1.3, 1.7}) {
            Wheel wheel = new Wheel(helper, Kick.KNEE_UP, false, away).play();
            check(wheel.blows == 1 && wheel.outcome() == BlowOutcome.HIT && wheel.folded && !wheel.knockedDown && !wheel.missed
                && wheel.flew().horizontalDistance() < 1.0, wheel, wrong);
        }
        for (Double away : new Double[] {null, 3.5, -1.2}) {
            Wheel wheel = new Wheel(helper, Kick.KNEE_UP, false, away).withEnergy(StyleStep.MASTERY).play();
            check(wheel.blows == 0 && wheel.outcome() == BlowOutcome.MISSED && wheel.missed && wheel.focus() > 0.999F, wheel, wrong);
        }
        Wheel low = new Wheel(helper, Kick.KNEE_UP, false, null);
        Mob silverfish = SpecialMoveGameTests.put(helper, EntityType.SILVERFISH, 0.0);
        silverfish.setPos(PLACE.add(0.0, 0.0, 1.0));
        float before = silverfish.getHealth();
        low.play();
        if (silverfish.getHealth() >= before) {
            wrong.add("a silverfish was not met: " + low);
        }
        silverfish.discard();
        low.leave();
        succeed(helper, wrong);
    }

    /**
     * Whoever has been held for as long as anybody may be gets no stun, and with it nothing takes the game's own push of a hit away. After the knee and the
     * hook the series goes on, so he stays in reach all the same.
     */
    @GameTest(template = "empty")
    public static void whoeverCannotBeStunnedStaysInReachToo(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        int most = (int) Math.round(SorceryConfig.DIVERGENT.holdMostInARowSeconds.get() * 20.0);
        List<String> wrong = new ArrayList<>();
        for (Kick kick : List.of(Kick.LIVER_BLOW, Kick.KNEE_UP)) {
            Wheel wheel = new Wheel(helper, kick, false, 1.0);
            long now = helper.getLevel().getGameTime();
            wheel.enemy.getData(SorceryAttachments.HOLD_RULES).contact(now - most, new UUID(0L, 1L), most, new HoldRules.Limits(most, 200));
            boolean hisTurn = HoldStun.mustGetHisTurn(wheel.enemy);
            wheel.play();
            check(hisTurn && wheel.blows == 1 && !wheel.folded && !wheel.knockedDown && wheel.flew().length() < 0.5, wheel, wrong);
        }
        succeed(helper, wrong);
    }

    /**
     * The same with Focus, for the three blows after the knee. Whoever has been held as long as anybody may be gets the knee with its late impact in their
     * place. Shortly before that he gets either the knee alone, and nothing is taken, or all four, and no push of the game's own sends him off between them.
     */
    @GameTest(template = "empty")
    public static void theThreeBlowsKeepTheLimitOfAHold(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        int most = (int) Math.round(SorceryConfig.DIVERGENT.holdMostInARowSeconds.get() * 20.0);
        List<String> wrong = new ArrayList<>();
        for (int left : new int[] {0, 10, 24, 30, 40}) {
            Wheel wheel = new Wheel(helper, Kick.KNEE_UP, false, 1.0).withEnergy(StyleStep.MASTERY);
            long now = helper.getLevel().getGameTime();
            wheel.enemy.getData(SorceryAttachments.HOLD_RULES).contact(now - most + left, new UUID(0L, 1L), most - left, new HoldRules.Limits(most, 200));
            wheel.play();
            int impacts = DivergentFist.waiting(wheel.player);
            boolean alone = wheel.blows == 1 && wheel.focus() > 0.999F;
            boolean all = wheel.blows == 4 && wheel.focus() < 0.002F;
            boolean impact = wheel.blows == 1 && wheel.focus() < 0.002F && impacts == 1;
            // With nothing left it is his turn; with two seconds there is time for all of them.
            boolean right = (left == 0 ? impact : (left == 40 ? all : alone || all) && impacts == 0) && !wheel.knockedDown && wheel.flew().length() < 2.0;
            check(right, wheel, wrong);
            if (!right) {
                wrong.add("with " + left + " ticks left, impacts on their way: " + impacts);
            }
        }
        succeed(helper, wrong);
    }

    // =====================================================================
    // The cartwheel, put aside
    // =====================================================================

    /** Both sides: he ends beside the place where he stood, and the enemy tips over and flies about three blocks, to that side and ahead. */
    @GameTest(template = "empty")
    public static void theCartwheelThrowsHimTheWayItGoes(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            for (double away : new double[] {0.9, 1.6}) {
                Wheel wheel = new Wheel(helper, toTheLeft, away).play();
                Vec3 flew = wheel.flew();
                check(wheel.blows == 1 && wheel.outcome() == BlowOutcome.HIT && wheel.tippedOver && wheel.knockedDown && !wheel.missed
                    && wheel.went() > 1.3 && wheel.went() < 2.2 && wheel.toHisSide(flew) > flew.z && flew.z > 0.8
                    && Math.abs(flew.horizontalDistance() - 3.0) < 0.6, wheel, wrong);
            }
        }
        succeed(helper, wrong);
    }

    /** Whoever blocks stays on his feet, shoved a little aside with his guard up. With energy too, and the Focus stays. */
    @GameTest(template = "empty")
    public static void aBlockStopsTheCartwheel(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            for (StyleStep step : List.of(StyleStep.LAG, StyleStep.MASTERY)) {
                Wheel wheel = new Wheel(helper, toTheLeft, 1.2).withEnergy(step);
                SpecialMoveGameTests.blocksEverything(wheel.enemy);
                wheel.play();
                Vec3 flew = wheel.flew();
                check(wheel.blows == 0 && wheel.outcome() == BlowOutcome.BLOCKED && !wheel.tippedOver && !wheel.knockedDown
                    && !wheel.missed && wheel.focus() > 0.999F && wheel.toHisSide(flew) > 0.1 && flew.horizontalDistance() < 2.5, wheel, wrong);
            }
        }
        succeed(helper, wrong);
    }

    /** Nobody there, somebody out of reach, and somebody behind him: the ending of a miss, and the Focus stays. */
    @GameTest(template = "empty")
    public static void aCartwheelThatMeetsNobodyEndsInTheMiss(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            for (Double away : new Double[] {null, 3.5, -1.2}) {
                Wheel wheel = new Wheel(helper, toTheLeft, away).withEnergy(StyleStep.MASTERY).play();
                check(wheel.blows == 0 && wheel.outcome() == BlowOutcome.MISSED && wheel.missed && wheel.focus() > 0.999F
                    && wheel.went() > 1.3, wheel, wrong);
            }
        }
        succeed(helper, wrong);
    }

    /** A wall beside him holds him up, an edge too, and he kicks all the same. */
    @GameTest(template = "empty")
    public static void theCartwheelStopsAtWallsAndEdges(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            int side = toTheLeft ? 1 : -1;
            floor(helper, Blocks.STONE, WIDE);
            wall(helper, Blocks.STONE, side);
            Wheel atTheWall = new Wheel(helper, toTheLeft, 1.2).play();
            // Half a block to the wall, and half of that is his own body.
            check(atTheWall.blows == 1 && atTheWall.went() < 0.3, atTheWall, wrong);
            wall(helper, Blocks.AIR, side);

            floor(helper, Blocks.AIR, WIDE);
            floor(helper, Blocks.STONE, 0);
            Wheel atTheEdge = new Wheel(helper, toTheLeft, 1.2).play();
            check(atTheEdge.blows == 1 && atTheEdge.went() < 0.85 && atTheEdge.lowest > PLACE.y - 0.2, atTheEdge, wrong);
        }
        succeed(helper, wrong);
    }

    /** While he slips, no blow finds him: the first fifth of a second. Before the fist or the leg arrives he can be hit again. */
    @GameTest(template = "empty")
    public static void theBeginningSlipsABlow(GameTestHelper helper) {
        slipsABlow(helper, Kick.CARTWHEEL);
    }

    @GameTest(template = "empty")
    public static void onlyTheSlipOfTheLiverBlowSlipsABlow(GameTestHelper helper) {
        slipsABlow(helper, Kick.LIVER_BLOW);
    }

    private static void slipsABlow(GameTestHelper helper, Kick kick) {
        floor(helper, Blocks.STONE, WIDE);
        List<Integer> safe = new ArrayList<>();
        Wheel wheel = new Wheel(helper, kick, false, 1.2);
        wheel.play(tick -> {
            if (wheel.patch.getEntityState().attackResult(wheel.player.damageSources().mobAttack(wheel.enemy)) != AttackResult.ResultType.SUCCESS) {
                safe.add(tick);
            }
        });
        boolean right = safe.size() >= 3 && safe.size() <= 6 && safe.getLast() < wheel.kicked;
        List<String> wrong = new ArrayList<>();
        check(right, wheel, wrong);
        if (!right) {
            wrong.add("safe in the ticks " + safe);
        }
        succeed(helper, wrong);
    }

    // =====================================================================
    // The back kick
    // =====================================================================

    /** Both sides: he rolls a block out of the line, comes back at him from there, and the enemy flies away from him along that line, also one a step further off. */
    @GameTest(template = "empty")
    public static void theBackKickThrowsHimAwayFromTheSide(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            for (double away : new double[] {0.9, 1.3, 2.2}) {
                Wheel wheel = new Wheel(helper, Kick.BACK_KICK, toTheLeft, away).play();
                double flew = wheel.flew().horizontalDistance();
                check(wheel.blows == 1 && wheel.outcome() == BlowOutcome.HIT && wheel.knockedDown && !wheel.missed && wheel.widest > 0.9
                    && flew > 2.5 && flew < 6.0 && Math.abs(wheel.flewAside() - 45.0) < 15.0
                    && Math.abs(wheel.round() - 45.0) < 15.0 && wheel.turnedTo != null && wheel.looksPast < 15.0, wheel, wrong);
            }
        }
        succeed(helper, wrong);
    }

    /** A block stops it, and whoever is out of reach or behind him is not met. */
    @GameTest(template = "empty")
    public static void aBlockStopsTheBackKickAndNobodyThereIsAMiss(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            Wheel blocked = new Wheel(helper, Kick.BACK_KICK, toTheLeft, 1.2);
            SpecialMoveGameTests.blocksEverything(blocked.enemy);
            blocked.play();
            check(blocked.blows == 0 && blocked.outcome() == BlowOutcome.BLOCKED && !blocked.knockedDown && !blocked.missed, blocked, wrong);
            for (Double away : new Double[] {null, 3.6, -1.2}) {
                Wheel wheel = new Wheel(helper, Kick.BACK_KICK, toTheLeft, away).play();
                check(wheel.blows == 0 && wheel.outcome() == BlowOutcome.MISSED && wheel.missed, wheel, wrong);
            }
        }
        succeed(helper, wrong);
    }

    /** No blow finds him while he rolls, and any does once his hands are on the floor. */
    @GameTest(template = "empty")
    public static void onlyTheRollOfTheBackKickSlipsABlow(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<Integer> safe = new ArrayList<>();
        Wheel wheel = new Wheel(helper, Kick.BACK_KICK, false, 1.2);
        wheel.play(tick -> {
            if (wheel.patch.getEntityState().attackResult(wheel.player.damageSources().mobAttack(wheel.enemy)) != AttackResult.ResultType.SUCCESS) {
                safe.add(tick);
            }
        });
        boolean right = safe.size() >= 5 && safe.size() <= 9 && safe.getLast() < wheel.kicked - 1;
        List<String> wrong = new ArrayList<>();
        check(right, wheel, wrong);
        if (!right) {
            wrong.add("safe in the ticks " + safe);
        }
        succeed(helper, wrong);
    }

    // =====================================================================
    // The side sweep. Who is hit and where they fly: SpecialMoveGameTests
    // =====================================================================

    /** One big step takes him round whoever stands in front of him: further round one who is near, and the body turns by as much as the drawing. */
    @GameTest(template = "empty")
    public static void theSweepComesFromBesideTheEnemy(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean toTheLeft : new boolean[] {false, true}) {
            for (Double away : new Double[] {0.9, 1.5, 2.0, null}) {
                Wheel wheel = new Wheel(helper, Kick.SIDE_SWEEP, toTheLeft, away).play();
                boolean turned = wheel.turnedTo != null && Math.abs(wheel.turnedTo - (toTheLeft ? BracedSpecials.SWEEP_TURNS : -BracedSpecials.SWEEP_TURNS)) < 1.0F;
                check(turned && wheel.widest > 0.8 && (away == null ? wheel.missed
                    : wheel.blows == 1 && !wheel.missed && wheel.round() > 25.0 && wheel.round() < 75.0), wheel, wrong);
            }
        }
        succeed(helper, wrong);
    }

    // =====================================================================
    // With energy
    // =====================================================================

    /**
     * The same blow at every step. From Mastery on, with the key held, the Focus goes: the hook comes a second time and meets his back. After the knee
     * three blows follow, without a series that could go on too.
     */
    @GameTest(template = "empty")
    public static void fromMasteryOnTheLiverBlowAndTheKneeCarryTheFocus(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (Kick kick : List.of(Kick.LIVER_BLOW, Kick.KNEE_UP)) {
            for (StyleStep step : StyleStep.values()) {
                Wheel wheel = new Wheel(helper, kick, false, 1.2).withEnergy(step).play();
                int impacts = DivergentFist.waiting(wheel.player);
                boolean spent = step.isAtLeast(StyleStep.MASTERY);
                boolean twice = spent && kick == Kick.LIVER_BLOW;
                boolean right = wheel.blows == (twice ? 2 : spent ? 4 : 1) && wheel.folded && wheel.arched == twice && (spent ? wheel.focus() < 0.002F : wheel.focus() > 0.999F)
                    && impacts == 0;
                check(right, wheel, wrong);
                if (!right) {
                    wrong.add("at " + step + ", impacts on their way: " + impacts);
                }
            }
        }
        succeed(helper, wrong);
    }

    /**
     * With the gauge full before he begins, the one hook is the Black Flash. When the first hook has filled it, the second one is. The energy key is held
     * all the time, and the Focus stays in both.
     */
    @GameTest(template = "empty")
    public static void theBlackFlashLandsOnTheRightHook(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (boolean before : new boolean[] {true, false}) {
            Wheel wheel = new Wheel(helper, Kick.LIVER_BLOW, false, 1.2).withEnergy(StyleStep.BLACK_FLASH);
            wheel.patch.toEpicFightMode(false);
            FlashGauge.forget(wheel.player);
            if (before) {
                fillTheGauge(wheel.player);
            }
            int[] blows = {0};
            int[] flashAt = {0};
            float[] health = {400.0F};
            float[] focus = {0.0F};
            wheel.play(tick -> {
                if (wheel.enemy.getHealth() < health[0]) {
                    health[0] = wheel.enemy.getHealth();
                    blows[0]++;
                    if (SorceryPlayers.get(wheel.player).getFlow() < 0.5F && (before || blows[0] > 1) && flashAt[0] == 0) {
                        flashAt[0] = blows[0];
                        focus[0] = wheel.focus();
                    } else if (!before && blows[0] == 1) {
                        fillTheGauge(wheel.player);
                    }
                }
            });
            boolean marked = wheel.enemy.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
            int impacts = DivergentFist.waiting(wheel.player);
            wheel.patch.toVanillaMode(false);
            FlashGauge.forget(wheel.player);
            boolean right = marked && flashAt[0] == (before ? 1 : 2) && blows[0] == flashAt[0] && focus[0] > 0.998F && impacts == 0;
            check(right, wheel, wrong);
            if (!right) {
                wrong.add("gauge full before " + before + ": a Black Flash " + marked + " at hook " + flashAt[0] + " of " + blows[0] + ", Focus then " + focus[0]
                    + ", late impacts " + impacts);
            }
        }
        succeed(helper, wrong);
    }

    /**
     * The gauge is full, and Focus is pressed only when the first hook has landed: the second one comes, is the Black Flash and takes the Focus. With the switch
     * of the test menu off it takes the Focus too and is an ordinary hook, and the gauge stays full. Without a full gauge it is ordinary as well.
     */
    @GameTest(template = "empty")
    public static void focusAfterTheFirstHookMakesTheSecondTheBlackFlash(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        for (String how : List.of("as usual", "switched off", "gauge not full")) {
            Wheel wheel = new Wheel(helper, Kick.LIVER_BLOW, false, 1.2).withEnergy(StyleStep.BLACK_FLASH);
            TestPlayers.letTheEnergyKeyGo(wheel.player);
            wheel.patch.toEpicFightMode(false);
            FlashGauge.forget(wheel.player);
            boolean isFull = !how.equals("gauge not full");
            boolean isOff = how.equals("switched off");
            if (isFull) {
                fillTheGauge(wheel.player);
            } else {
                SorceryPlayers.get(wheel.player).setFlow(0.0F);
            }
            if (isOff) {
                TestSwitch.SECOND_HOOK.flip(wheel.player);
            }
            int[] blows = {0};
            float[] health = {wheel.enemy.getHealth()};
            boolean[] marked = {false, false};
            wheel.play(tick -> {
                if (wheel.enemy.getHealth() < health[0]) {
                    health[0] = wheel.enemy.getHealth();
                    blows[0]++;
                    if (blows[0] <= 2) {
                        marked[blows[0] - 1] = wheel.enemy.hasEffect(SorceryEffects.BLACK_FLASH_MARK) || isFull && SorceryPlayers.get(wheel.player).getFlow() < 0.5F;
                    }
                    if (blows[0] == 1) {
                        FocusCharge.setKeyHeld(wheel.player, true);
                    }
                }
            });
            float gauge = SorceryPlayers.get(wheel.player).getFlow();
            float focus = wheel.focus();
            int impacts = DivergentFist.waiting(wheel.player);
            if (isOff) {
                TestSwitch.SECOND_HOOK.flip(wheel.player);
            }
            wheel.patch.toVanillaMode(false);
            FlashGauge.forget(wheel.player);
            boolean flashes = isFull && !isOff;
            boolean right = blows[0] == 2 && !marked[0] && marked[1] == flashes && focus < 0.5F && impacts == 0 && (!isFull || flashes == gauge < 0.5F);
            check(right, wheel, wrong);
            if (!right) {
                wrong.add(how + ": " + blows[0] + " hooks, a Black Flash with the first " + marked[0] + ", with the second " + marked[1] + ", gauge " + gauge
                    + ", Focus " + focus + ", late impacts " + impacts);
            }
        }
        succeed(helper, wrong);
    }

    /** Full, and locked before the next blow. */
    private static void fillTheGauge(ServerPlayer player) {
        SorceryPlayers.get(player).setFlow(1.0F);
        FlashGauge.tick(player);
        FlashGauge.tick(player);
    }

    /**
     * Out of a hit of the series: the knee, three blows, and the next hit of the series finds him standing in front. Light blows stun the Brawler as ever after that. The first two never
     * kill: whom they have left half a heart dies of the last one.
     */
    @GameTest(template = "empty")
    public static void theKneeWithFocusGoesOnWithThreeBlows(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.withItsWay(SorcerySpecials.KNEE_UP, () -> SpecialMoveGameTests.withItsWay(SorcerySpecials.KNEE_BLOWS, () -> {
            for (boolean asLightAsAZombie : new boolean[] {false, true}) {
                Wheel wheel = new Wheel(helper, Kick.KNEE_UP, false, 1.0).inASeries(0);
                if (asLightAsAZombie) {
                    // What he weighs goes by his health, and the pushes of the three by his weight. He is not to die of them.
                    wheel.enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20.0);
                    wheel.enemy.setHealth(20.0F);
                    wheel.enemy.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1000, 3));
                }
                boolean first = wheel.hits(0);
                wheel.withEnergy(StyleStep.MASTERY);
                wheel.begin();
                boolean second = wheel.hits(0);
                boolean stands = wheel.standsInFrontOfHim();
                boolean steady = SpecialProtection.isSteady(wheel.player);
                int impacts = DivergentFist.waiting(wheel.player);
                // The knee, the three and the hit after them.
                boolean right = first && second && wheel.blows == 5 && !wheel.knockedDown && stands && !steady && impacts == 0 && wheel.focus() < 0.3F;
                check(right, wheel, wrong);
                if (!right) {
                    wrong.add("light " + asLightAsAZombie + ": the hits " + first + " and " + second + ", " + wheel.blows + " blows, down " + wheel.knockedDown + ", in front of him " + stands
                        + ", steady " + steady + ", late impacts " + impacts + ", " + wheel.lastHit);
                }
            }

            Wheel last = new Wheel(helper, Kick.KNEE_UP, false, 1.0).inASeries(0);
            boolean landed = last.hits(0);
            last.withEnergy(StyleStep.MASTERY);
            boolean[] weak = {false};
            float[] diedAt = {-1.0F};
            last.play(tick -> {
                if (!weak[0] && last.blows == 1) {
                    weak[0] = true;
                    last.enemy.setHealth(1.2F);
                }
                if (diedAt[0] < 0.0F && last.enemy.isDeadOrDying()) {
                    diedAt[0] = last.patch.getAnimator().getPlayerFor(null).getElapsedTime();
                }
            });
            boolean ofTheLast = weak[0] && diedAt[0] > 0.7F && diedAt[0] < 0.95F;
            check(landed && ofTheLast, last, wrong);
            if (!landed || !ofTheLast) {
                wrong.add("with half a heart left: the hit " + landed + ", weak " + weak[0] + ", died at " + diedAt[0] + " of the three blows");
            }
            return null;
        }));
        succeed(helper, wrong);
    }

    /** The older form, kept in the test menu: from the knee with Focus to the end of the series a light blow does not stun him, one that throws him does. Afterwards any blow does. */
    @GameTest(template = "empty")
    public static void theKneeWithFocusKeepsHimSteadyUntilTheSeriesIsOver(GameTestHelper helper) {
        floor(helper, Blocks.STONE, WIDE);
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.withItsWay(SorcerySpecials.KNEE_UP, () -> {
            Wheel wheel = new Wheel(helper, Kick.KNEE_UP, false, 1.0).inASeries(0);
            boolean first = wheel.hits(0);
            boolean stunnedBefore = SpecialMoveGameTests.stunsHim(wheel.patch);
            wheel.withEnergy(StyleStep.MASTERY);
            KneeBlows.toggleForTest(wheel.player);
            wheel.begin();
            boolean second = wheel.hits(0);
            boolean steady = SpecialProtection.isSteady(wheel.player) && !SpecialMoveGameTests.stunsHim(wheel.patch);
            boolean thrown = SpecialMoveGameTests.stunsHim(wheel.patch, StunType.KNOCKDOWN);
            // He does nothing more, and the series is over with the pause of that hit.
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
                wheel.oneTick(tick, none -> { });
            }
            KneeBlows.toggleForTest(wheel.player);
            boolean over = !SpecialProtection.isSteady(wheel.player) && SpecialMoveGameTests.stunsHim(wheel.patch);
            int impacts = DivergentFist.waiting(wheel.player);
            boolean right = first && second && stunnedBefore && steady && thrown && over && impacts == 0 && wheel.focus() < 0.3F;
            check(right, wheel, wrong);
            if (!right) {
                wrong.add("the hits " + first + " and " + second + ", a light blow stuns him before " + stunnedBefore + ", steady after " + steady + ", a throw comes through "
                    + thrown + ", over in the end " + over + ", late impacts " + impacts);
            }
            return null;
        });
        succeed(helper, wrong);
    }
}
