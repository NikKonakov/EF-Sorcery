package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.BodySettles;
import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock;
import com.sorcery.epicfightsorcery.combat.fist.PhasedClip;
import com.sorcery.epicfightsorcery.combat.fist.RunUp;
import com.sorcery.epicfightsorcery.combat.flash.FlashImpact;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.effects.sound.BlowSounds;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryParticles;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.PlaybackSpeedModifier;
import yesman.epicfight.api.animation.property.AnimationProperty.PoseModifier;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.property.MoveCoordFunctions;
import yesman.epicfight.api.animation.property.MoveCoordFunctions.MoveCoordGetter;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.DodgeAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.EntityState.StateFactor;
import yesman.epicfight.api.animation.types.LinkAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.utils.TimePairList;
import yesman.epicfight.api.utils.datastructure.ParameterizedHashMap;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.damagesource.EpicFightDamageTypeTags;
import yesman.epicfight.world.damagesource.StunType;

/**
 * The clip of a special move. Epic Fight's own attack clip, with these differences:
 * <ul>
 *   <li>Each strike of the clip (Epic Fight calls it a "phase") is a {@link SpecialHit}: its damage
 *       comes from the config at the moment of the hit, and what it does to the enemy is done by
 *       {@link SpecialMoves}, not by Epic Fight's stun.</li>
 *   <li>Its {@link Aim} says who is hit: whoever the limb touches, as in every attack, or for a
 *       blow on the ground whoever stands near the spot.</li>
 *   <li>It runs on a {@link PhaseClock}: wind-up, attack and endlag last as long as the config says, and the
 *       endlag depends on what the blow has come to. Attack speed changes none of that.</li>
 *   <li>Nothing else starts before the endlag is over: a dodge out of the middle of a dropkick would leave
 *       the player in the air. After a hit he is soon free and can break the struck pose off. Two moves let what goes on with the
 *       fight in a moment before that ({@link GoesOn}).</li>
 *   <li>After a heavy blow ({@link SpecialHit#isHeavy}) that has hit, and after every Black Flash, it waits as long as the enemy is held. After every other one that has hit he is not
 *       free before the held picture moves again.</li>
 *   <li>It also hurts an enemy who lies on the ground. Epic Fight's tag for that is "finisher".</li>
 * </ul>
 */
public class SpecialAnimation extends AttackAnimation implements PhasedClip {

    /** Finds and hits the targets in place of the clip's limbs. Runs on the server in every tick of the hit window. */
    @FunctionalInterface
    public interface Aim {
        void strike(ServerPlayerPatch player, SpecialAnimation clip, Phase phase);
    }

    private final SpecialTiming timing;
    private final List<SpecialHit> hits;
    @Nullable
    private final Aim aim;
    @Nullable
    private RunUp run;
    private boolean movedByCode;
    private boolean hyperArmor;
    @Nullable
    private Untouchable untouchable;
    @Nullable private SideAfterDodge.Later later;
    private boolean givesWayToTheGuard;
    @Nullable private GoesOn goesOn;
    @Nullable private RunEndings.Before before;

    /**
     * @param timing where wind-up, attack and struck pose lie in the clip
     * @param hits   what each phase is, in order
     * @param aim    null = whoever the limb touches
     * @param phases the strikes; the last one's {@code recovery} is {@link SpecialTiming#opens}
     */
    public SpecialAnimation(float blend, AnimationAccessor<? extends SpecialAnimation> accessor, SpecialTiming timing,
                            List<SpecialHit> hits, @Nullable Aim aim, Phase... phases) {
        this(blend, accessor, timing, hits, aim, null, phases);
    }

    /** @param waits slows the clip down where it has to wait for something, for example for the floor; null = never */
    public SpecialAnimation(float blend, AnimationAccessor<? extends SpecialAnimation> accessor, SpecialTiming timing,
                            List<SpecialHit> hits, @Nullable Aim aim, @Nullable PlaybackSpeedModifier waits, Phase... phases) {
        super(blend, accessor, Armatures.BIPED, phases);
        this.timing = timing.blendedIn(blend);
        this.hits = hits;
        this.aim = aim;
        for (Phase phase : phases) {
            phase.addProperty(AttackPhaseProperty.STUN_TYPE, StunType.NONE)
                .addProperty(AttackPhaseProperty.SOURCE_TAG, Set.of(EpicFightDamageTypeTags.FINISHER))
                .addProperty(AttackPhaseProperty.PARTICLE, SorceryParticles.DRAWN_BLOW)
                .addProperty(AttackPhaseProperty.HIT_SOUND, EpicFightSounds.BLUNT_HIT_HARD.get());
        }
        // Epic Fight allows skills again as soon as the hit window closes. Here the endlag comes first.
        for (Phase phase : phases) {
            this.stateSpectrumBlueprint.newTimePair(phase.contact, phase.recovery).addState(EntityState.SKILL_EXECUTABLE, false);
        }
        // Jump and fall are the game's, not the clip's: nobody is lifted by a drawing.
        this.addProperty(ActionAnimationProperty.MOVE_VERTICAL, false);
        PhasedClip.hold(this, phases[0].antic, timing.stands(), timing.onHisFeet(), waits);
    }

    /** The leaps of the Trickster. Whoever misses has a clip of his own ({@link MissAnimation}), and there he may lose his balance. */
    @Override
    public boolean endsInALanding() {
        return hits.getLast().isOutOfALeap();
    }

    /** The blows of the special he is in; empty when he is in none. Both sides. */
    public static List<SpecialHit> hitsRunning(LivingEntityPatch<?> patch) {
        return patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof SpecialAnimation special ? special.hits : List.of();
    }

    @Override
    public PhaseClock clock(LivingEntityPatch<?> patch) {
        return clock(patch, patch.getAnimator().getVariables().getOrDefault(RunUp.LEFT_OUT, getAccessor()));
    }

    private PhaseClock clock(LivingEntityPatch<?> patch, float leftOut) {
        PhaseClock whole = timing.clock(patch);
        FlashImpact flash = flashImpact(patch);
        if (flash.isThere()) {
            // It is longer than any other. Whoever hears of it when the attack is over is held all the same.
            whole = whole.withImpact(flash.seconds(), flash.heardAt());
        } else if (hits.getLast().isHeavy()) {
            whole = whole.withImpact(SorceryConfig.HIT_STOP.impactSeconds(hits.getLast()));
        } else {
            whole = whole.freeAfterThePicture(pictureSeconds(patch));
        }
        if (later != null && leftOut == later.skips()) {
            return whole.begunLater(leftOut, timing.shareOfTheWindUp(leftOut));
        }
        return whole;
    }

    /** Both sides. How the clip waits when its last blow was a Black Flash ({@link BlackFlash}). */
    private static FlashImpact flashImpact(LivingEntityPatch<?> patch) {
        return patch.getOriginal() instanceof Player player ? player.getData(SorceryAttachments.SPECIAL_FLASH_IMPACT) : FlashImpact.NONE;
    }

    /** The moment of the clip at which its attack is over: there the impact begins. */
    float attackIsOverAt() {
        return timing.closes();
    }

    /** Real seconds the picture is held when the (last) blow of this clip hits. */
    float pictureSeconds(LivingEntityPatch<?> patch) {
        return SorceryConfig.HIT_STOP.hitStopSeconds(kindOf(hits.getLast()), styleOf(patch).map(SorceryConfig.STYLE::hitStopStrength).orElse(1.0F));
    }

    /**
     * Real seconds by which he is free later after a hit than the config says, because the picture is still held. 0 for a heavy blow: its impact is a
     * part of the move.
     */
    public float waitsForThePicture(LivingEntityPatch<?> patch) {
        return hits.getLast().isHeavy() ? 0.0F : Math.max(0.0F, pictureSeconds(patch) - timing.clock(patch).wanted().endlagHit());
    }

    /** Epic Fight writes "begin later" as a negative blend, and sends it with the clip. */
    @Override
    public void setLinkAnimation(AssetAccessor<? extends DynamicAnimation> from, Pose startPose, boolean isOnSameLayer, float blend,
                                 LivingEntityPatch<?> patch, LinkAnimation link) {
        patch.getAnimator().getVariables().put(RunUp.LEFT_OUT, getAccessor(), Math.max(0.0F, -blend));
        super.setLinkAnimation(from, startPose, isOnSameLayer, blend, patch, link);
    }

    @Override
    public ParameterizedHashMap<StateFactor<?>> getStatesMap(LivingEntityPatch<?> patch, float time) {
        ParameterizedHashMap<StateFactor<?>> states = super.getStatesMap(patch, clock(patch).askedAt(time, timing.opens()));
        if (beganAfterADodge(patch)) {
            states.remove(EntityState.ATTACK_RESULT);
            states.remove(EntityState.PROJECTILE_IMPACT_RESULT);
        }
        if (goesOnAt(patch, time) == GoesOn.SERIES) {
            // Without a word from the clip Epic Fight allows both.
            states.remove(EntityState.COMBO_ATTACKS_DOABLE);
            states.remove(EntityState.SKILL_EXECUTABLE);
        }
        return states;
    }

    @Override
    public <T> T getState(StateFactor<T> factor, LivingEntityPatch<?> patch, float time) {
        boolean protection = factor == EntityState.ATTACK_RESULT || factor == EntityState.PROJECTILE_IMPACT_RESULT;
        boolean goesOnWithTheSeries = (factor == EntityState.COMBO_ATTACKS_DOABLE || factor == EntityState.SKILL_EXECUTABLE) && goesOnAt(patch, time) == GoesOn.SERIES;
        return protection && beganAfterADodge(patch) || goesOnWithTheSeries ? factor.defaultValue() : super.getState(factor, patch, clock(patch).askedAt(time, timing.opens()));
    }

    /** Makes it a move out of a sprint: he runs on in the wind-up, and the attack has a distance of its own. */
    public SpecialAnimation outOfASprint(RunUp way) {
        this.run = way;
        this.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way.begins());
        this.addProperty(ActionAnimationProperty.COORD_SET_TICK, way.way());
        return this;
    }

    /**
     * His way is worked out by code and not drawn, up and down too, and nothing pulls him to the floor meanwhile. The clip only
     * moves his body around the place where he is.
     *
     * @param way   the step of one tick, in blocks of the world
     * @param until seconds in the clip; after that the game's gravity has him back
     */
    public SpecialAnimation movedBy(MoveCoordGetter way, float until) {
        this.movedByCode = true;
        this.addProperty(ActionAnimationProperty.MOVE_VERTICAL, true);
        this.addProperty(ActionAnimationProperty.NO_GRAVITY_TIME, TimePairList.create(0.0F, until));
        this.addProperty(ActionAnimationProperty.REMOVE_DELTA_MOVEMENT, true);
        this.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, MoveCoordFunctions.RAW_COORD);
        this.addProperty(ActionAnimationProperty.COORD_SET_TICK, null);
        this.addProperty(ActionAnimationProperty.COORD_GET, way);
        return this;
    }

    /** Epic Fight takes hips that rise in a clip with {@code MOVE_VERTICAL} for the way up and leaves them where they were. Here they are the drawing. */
    @Override
    public void correctRootJoint(DynamicAnimation animation, Pose pose, LivingEntityPatch<?> patch, float time, float partialTicks) {
        if (!movedByCode) {
            super.correctRootJoint(animation, pose, patch, time, partialTicks);
            return;
        }
        Vec3f at = pose.orElseEmpty("Root").translation();
        OpenMatrix4f rest = patch.getArmature().searchJointByName("Root").getLocalTransform().removeTranslation();
        Vec3f height = OpenMatrix4f.transform3v(rest, at, null);
        height.x = 0.0F;
        height.z = 0.0F;
        OpenMatrix4f.transform3v(OpenMatrix4f.invert(rest, null), height, height);
        at.x = height.x;
        at.y = height.y;
        at.z = height.z;
    }

    /**
     * Hyper armor, as in For Honor: from the press until its last blow has landed or gone past, whoever strikes him
     * hurts him and breaks nothing off. No stun, no push, only his shoulders give for a moment ({@link SpecialProtection#cannotBeBrokenOff}).
     * Every other special has that only from the beginning of its attack ({@link Protection}). After a miss he can be stunned like anybody.
     */
    private SpecialAnimation withHyperArmor() {
        this.hyperArmor = true;
        PoseModifier drawn = getProperty(StaticAnimationProperty.POSE_MODIFIER).orElse(null);
        addProperty(StaticAnimationProperty.POSE_MODIFIER, (playing, pose, patch, time, partialTicks) -> {
            if (drawn != null) {
                drawn.modify(playing, pose, patch, time, partialTicks);
            }
            int left = patch.getOriginal().hurtTime;
            // Only the picture: the server asks the same pose where the fist is.
            if (left > 0 && patch.isLogicalClient() && hasHyperArmorAt(playing.isLinkAnimation() ? 0.0F : time)) {
                BodySettles.leanOn(pose, SpecialRules.shouldersGive((patch.getOriginal().hurtDuration - left + partialTicks) / 20.0F));
            }
        });
        return this;
    }

    /** It may also follow a dodge to its side, and then it begins later ({@link SideAfterDodge}). Call it last: it takes over the way of the clip. */
    public SpecialAnimation mayFollowADodge(SideAfterDodge.Later begins) {
        this.later = begins;
        this.addProperty(ActionAnimationProperty.COORD_SET_TICK, SideAfterDodge.way(begins, getProperty(ActionAnimationProperty.COORD_SET_TICK).orElse(null)));
        return this;
    }

    /** Null when it never does. */
    @Nullable
    SideAfterDodge.Later later() {
        return later;
    }

    /** Both sides. Did it begin later this time, because it followed a dodge? The dodge was the way aside, so nothing protects him any more. */
    public boolean beganAfterADodge(LivingEntityPatch<?> patch) {
        return later != null && patch.getAnimator().getVariables().getOrDefault(RunUp.LEFT_OUT, getAccessor()) == later.skips();
    }

    /**
     * What the card of its move says protects him in this clip: nothing gets at him in a part of it ({@link SpecialCard.Cover}, found by the last blow of
     * the clip), and for an armored move no hit breaks it off. Fails for a card that says neither, so the clip and the card cannot part.
     */
    public SpecialAnimation protectedAsOnTheCardOf(SpecialMove move) {
        SpecialCard card = SpecialCard.of(move);
        this.untouchable = card.cover(hits.getLast()).orElse(null);
        if (untouchable == null && !card.armored()) {
            throw new IllegalStateException("The card of " + move.id() + " protects nobody in the clip of " + hits.getLast());
        }
        return card.armored() ? withHyperArmor() : this;
    }

    /** Null when all of it can be broken off. Public for the GameTest over the whole table. */
    @Nullable
    public Untouchable untouchable() {
        return untouchable;
    }

    boolean isUntouchableAt(float time, Untouchable.State state) {
        return untouchable != null && untouchable.holdsAt(time, phases[phases.length - 1].contact, state);
    }

    /** The moments of this clip that the one rule of what gets at him asks for ({@link Protection}). */
    Protection.Clip forProtection(LivingEntityPatch<?> patch) {
        Phase last = phases[phases.length - 1];
        return new Protection.Clip(timing.strikes(), last.contact, Math.max(last.contact, clock(patch).goesOnAt()),
            hits.getLast().isHeavy() || flashImpact(patch).isThere(), hyperArmor);
    }

    /** After a hit: is the attack over, and can he do something again? */
    boolean isFreeAt(LivingEntityPatch<?> patch, float time) {
        return time >= phases[phases.length - 1].contact && clock(patch).isFree(time);
    }

    /**
     * Its last part has been drawn anew, and a tester can see it as it was ({@link RunEndings}).
     *
     * @param clip  the drawing of before
     * @param from  seconds in this clip from which the two differ
     * @param later by so many seconds everything comes later here than there
     */
    public SpecialAnimation endedBefore(AnimationAccessor<? extends StaticAnimation> clip, float from, float later) {
        this.before = new RunEndings.Before(clip, from, later);
        return this;
    }

    @Override
    public Pose getPoseByTime(LivingEntityPatch<?> patch, float time, float partialTicks) {
        Pose drawnBefore = before == null ? null : before.pictureFor(this, patch, time, partialTicks);
        return drawnBefore != null ? drawnBefore : super.getPoseByTime(patch, time, partialTicks);
    }

    /** After a hit this comes a moment before everything else. */
    public SpecialAnimation goesOnWith(GoesOn what) {
        this.goesOn = what;
        return this;
    }

    /** Both sides. He is not free yet: what may he begin already at this moment of the clip? Null for nothing, and once he is free. */
    @Nullable
    GoesOn goesOnAt(LivingEntityPatch<?> patch, float time) {
        if (goesOn == null) {
            return null;
        }
        PhaseClock clock = clock(patch);
        // As with the endlag: what begins behind the held picture nobody sees.
        float after = Math.max(SorceryConfig.SPECIAL.goesOnSeconds(timing.phases()), hits.getLast().isHeavy() || flashImpact(patch).isThere() ? 0.0F : pictureSeconds(patch));
        return !clock.isFree(time) && clock.isPast(time, after) ? goesOn : null;
    }

    /** Is this the blow the clip ends with? */
    boolean endsWith(SpecialHit hit) {
        return hits.getLast() == hit;
    }

    /**
     * The player himself may break the wind-up off with the block key, or he has pressed a slow special and can only stand
     * there until it is over. Up to a moment before the attack begins ({@code special.finalBlowBreakOffSeconds}); after that the blow comes.
     */
    public SpecialAnimation givesWayToTheGuard() {
        this.givesWayToTheGuard = true;
        return this;
    }

    /** Both sides. Would the block key break it off at this moment of the clip? */
    boolean givesWayToTheGuardAt(LivingEntityPatch<?> patch, float time) {
        return givesWayToTheGuard && time >= 0.0F && time < timing.strikes()
            && clock(patch).secondsBetween(time, timing.strikes()) > SorceryConfig.SPECIAL.finalBlowBreakOffSeconds.get() - 0.001;
    }

    /** Is he past stopping at this moment of the clip, as long as the blow has not landed? */
    boolean hasHyperArmorAt(float time) {
        return hyperArmor && time >= 0.0F && time < phases[phases.length - 1].contact;
    }

    /** Between these two moments of the clip no blow and no shot finds him, as in Epic Fight's own dodge. */
    public SpecialAnimation slipsBlows(float from, float until) {
        this.stateSpectrumBlueprint.newTimePair(from, until)
            .addState(EntityState.ATTACK_RESULT, DodgeAnimation.DODGEABLE_SOURCE_VALIDATOR)
            .addState(EntityState.PROJECTILE_IMPACT_RESULT, DodgeAnimation.IGNORE_ALL_PROJECTILES);
        return this;
    }

    /** Up to this moment of the clip his body goes on turning to where the player looks, and his way with it. */
    public SpecialAnimation steersUntil(float time) {
        this.stateSpectrumBlueprint.removeState(EntityState.TURNING_LOCKED);
        this.stateSpectrumBlueprint.newTimePair(time, timing.opens()).addState(EntityState.TURNING_LOCKED, true);
        return this;
    }

    /** No ordinary hit before this moment of the clip, also when he is free for everything else. */
    public void givesNoPunchUntil(float time) {
        this.stateSpectrumBlueprint.newTimePair(0.0F, time).addState(EntityState.COMBO_ATTACKS_DOABLE, false);
    }

    /** Blocks from the press to the end of the attack for a move out of a sprint, 0 for every other one. */
    public float blocksOfItsRun(LivingEntityPatch<?> patch) {
        return run == null ? 0.0F : run.blocks(clock(patch));
    }

    /** The moments in which he brakes for somebody near; null for a drawing in which he does not. */
    @Nullable
    public RunUp.Brakes brakes() {
        return run == null ? null : run.brakes();
    }

    /** Server, at the press. The room for the run-up ({@link RunUp#blocksAtTheBlow}); infinite for a move without one. */
    double roomForItsRun(LivingEntityPatch<?> patch) {
        return run == null ? Double.POSITIVE_INFINITY : run.blocksAtTheBlow(patch, clock(patch, 0.0F));
    }

    /** Server, at the press. Seconds at the beginning of the clip that are left out this time. */
    float leavesOut() {
        // A clip that leaves something out says so in its timing. A run-up is never cut.
        return timing.start().skips();
    }

    /**
     * Real seconds by which the blow comes earlier than {@link #clock} says when so much is left out at the beginning; 0
     * once the clock knows of it.
     */
    float comesEarlier(LivingEntityPatch<?> patch, float leavesOut) {
        PhaseClock now = clock(patch);
        PhaseClock then = clock(patch, leavesOut);
        return now.drawn().start().skips() > 0.0F ? 0.0F
            : then.drawn().start().skips() > 0.0F ? now.secondsUntil(timing.strikes()) - then.secondsUntil(timing.strikes())
            : now.secondsBetween(0.0F, leavesOut);
    }

    /** Which blow this phase is. */
    public SpecialHit hitOf(Phase phase) {
        for (int index = 0; index < phases.length; index++) {
            if (phases[index] == phase) {
                return hits.get(index);
            }
        }
        return hits.get(hits.size() - 1);
    }

    /** Where this phase stands among those with the same blow: 0 for the first of them, 1 for the last. */
    float placeInItsRow(Phase phase) {
        SpecialHit hit = hitOf(phase);
        int before = 0;
        int all = 0;
        boolean met = false;
        for (int index = 0; index < phases.length; index++) {
            met |= phases[index] == phase;
            if (hits.get(index) == hit) {
                all++;
                before += met ? 0 : 1;
            }
        }
        return all > 1 ? before / (all - 1.0F) : 0.0F;
    }

    /** Real seconds from this time in the clip until its next blow has landed at the latest; 0 when no other one comes. */
    float untilNextBlow(LivingEntityPatch<?> patch, float time) {
        int next = getPhaseOrderByTime(time) + 1;
        return next < phases.length ? clock(patch).secondsBetween(time, phases[next].contact) : 0.0F;
    }

    /** How long the picture is held when the blow that is landing hits: which kind of the hit-stop's list it is. */
    public HitKind hitStopKind() {
        return kindOf(SpecialBlows.hitOfBlow().orElse(hits.get(0)));
    }

    private static HitKind kindOf(SpecialHit hit) {
        return switch (hit) {
            // These only lead into the next blow.
            case SLIDE_TOUCH, RETURN_RIGHT_JAB, RETURN_LEFT_JAB, CHASE_STORM_KICK, CHASE_TOP_KICK, ELBOW_STOMP, COUNTER_PUNCH, KNEE_HOOK, KNEE_FIST_DOWN -> HitKind.COMBO;
            // The enemy rides on the forearms right after the hit; a long hold would hide that.
            case CRASH_RAM -> HitKind.SPRINT;
            // The next leap follows at once. The last one of a chase counts as a full special (HitStop asks).
            case CHASE_START, CHASE_FORWARD, CHASE_UP, CHASE_DOWN, CHASE_ROUND, CHASE_OFF, CHASE_LOW -> HitKind.SPRINT;
            // It meets several, one after the other, and must not stop at each of them.
            case SIDE_SWEEP -> HitKind.SPRINT;
            default -> hit.isHeavy() ? hit.impact() : HitKind.SPECIAL;
        };
    }

    /**
     * The sound of the player's fighting style, or of this one blow. Asked for the blow that is landing: the splash of a blow on the
     * floor can reach many at once, so for each of them it sounds like a light one.
     */
    @Override
    public SoundEvent getHitSound(LivingEntityPatch<?> patch, Phase phase) {
        SpecialHit hit = SpecialBlows.hitOfBlow().orElse(hitOf(phase));
        HitKind kind = hit.isSplash() ? HitKind.COMBO : kindOf(hit);
        return styleOf(patch)
            .map(style -> LandingSound.own(hit).orElseGet(() -> BlowSounds.hit(style, kind)))
            .orElseGet(() -> super.getHitSound(patch, phase));
    }

    /**
     * The same for the swing, where the clip does not name one of its own. The first swing of a clip that tells its blow is heard earlier,
     * when the blow begins ({@link WindUpSound}), so there is none here.
     */
    @Override
    protected SoundEvent getSwingSound(LivingEntityPatch<?> patch, Phase phase) {
        if (phase == phases[0] && tellsItsBlow() && patch.getOriginal() instanceof ServerPlayer player && SpecialMoves.isUnderWayWith(player, this)) {
            return SoundEvents.EMPTY;
        }
        return phase.getProperty(AttackPhaseProperty.SWING_SOUND).or(() ->
                styleOf(patch).map(style -> BlowSounds.swing(style, kindOf(hitOf(phase)))))
            .orElseGet(() -> super.getSwingSound(patch, phase));
    }

    /** Has it a wind-up of its own, and a blow after it? Not a clip that goes on in the middle of a move, nor one that cannot fail. */
    boolean tellsItsBlow() {
        return timing.strikes() > 0.0F && timing.phases().canFail();
    }

    /** What is heard when its blow begins: the swing the clip names, else one by the weight of its first blow, and by whether that is a kick. */
    SoundEvent soundOfTheBlow() {
        SpecialHit first = hits.getFirst();
        return phases[0].getProperty(AttackPhaseProperty.SWING_SOUND)
            .orElseGet(() -> BlowContact.isAKick(first) ? BlowSounds.legBegins(BlowContact.tearsTheAir(first)) : BlowSounds.begins(BlowContact.tearsTheAir(first)));
    }

    /** Seconds in the clip at which the attack begins. */
    float strikesAt() {
        return timing.strikes();
    }

    /** Real seconds from the press until then. @param leavesOut seconds left out at the beginning this time */
    float wholeWindUp(LivingEntityPatch<?> patch, float leavesOut) {
        return clock(patch).secondsUntil(timing.strikes()) - comesEarlier(patch, leavesOut);
    }

    /**
     * What is left of it at this moment.
     *
     * @param leavesOut seconds left out at the beginning this time
     * @param time      seconds in the clip, 0 while the body still blends into it
     */
    float secondsUntilItStrikes(LivingEntityPatch<?> patch, float leavesOut, float time) {
        return secondsUntil(patch, comesEarlier(patch, leavesOut), time, timing.strikes());
    }

    /**
     * Real seconds until a later moment of the clip.
     *
     * @param earlier real seconds by which all of it comes earlier this time ({@link #comesEarlier})
     * @param time    seconds in the clip, 0 while the body still blends into it
     */
    float secondsUntil(LivingEntityPatch<?> patch, float earlier, float time, float moment) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return playing.getAnimation().get().isLinkAnimation()
            ? clock(patch).secondsUntil(moment) - earlier - playing.getElapsedTime()
            : clock(patch).secondsBetween(time, moment);
    }

    /** Empty for whoever plays the clip by command and is no Sorcerer. */
    private static Optional<FightingStyle> styleOf(LivingEntityPatch<?> patch) {
        return patch.getOriginal() instanceof Player player ? SorceryPlayers.fightingStyleInUse(player) : Optional.empty();
    }

    @Override
    protected void hurtCollidingEntities(LivingEntityPatch<?> patch, float prevElapsedTime, float elapsedTime,
                                         EntityState prevState, EntityState state, Phase phase) {
        if (!(patch instanceof ServerPlayerPatch player)) {
            return;
        }
        if (aim != null) {
            aim.strike(player, this, phase);
            return;
        }
        SpecialBlows.during(player, hitOf(phase), () ->
            super.hurtCollidingEntities(patch, prevElapsedTime, elapsedTime, prevState, state, phase));
    }

    /**
     * The damage of the blow and what it does to a block, asked for each target. Epic Fight's guard, and CE
     * Guard with it, takes the "impact" of a blow as the price of blocking it; a blow with the tag "guard
     * puncture" it does not stop at all.
     */
    @Override
    public EpicFightDamageSource getEpicFightDamageSource(LivingEntityPatch<?> patch, Entity target, Phase phase) {
        EpicFightDamageSource source = super.getEpicFightDamageSource(patch, target, phase)
            .attachDamageModifier(ValueModifier.multiplier(SpecialBlows.damageOfBlow(target)));
        if (HitSplash.isStriking()) {
            return source; // As light as that of an ordinary hit: a block stops it, and it has a number of its own.
        }
        // The splash of a blow on the ground is a blow of its own, in the same phase.
        SpecialHit hit = SpecialBlows.hitOfBlow().orElse(hitOf(phase));
        // The setting is a multiple of an ordinary punch, and that one has this impact.
        source.attachImpactModifier(ValueModifier.multiplier(SorceryAnimations.COMBO_IMPACT_MULTIPLIER * SorceryConfig.SPECIAL.blockDamage(hit)));
        if (SpecialBlows.goesThroughAGuard(hit, target)) {
            source.addRuntimeTag(EpicFightDamageTypeTags.GUARD_PUNCTURE);
            // The same for a plain shield, which asks Minecraft's own tag.
            source.addRuntimeTag(DamageTypeTags.BYPASSES_SHIELD);
        }
        return source;
    }
}
