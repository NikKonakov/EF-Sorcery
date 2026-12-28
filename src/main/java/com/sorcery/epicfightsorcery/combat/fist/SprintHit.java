package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Moments;
import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Start;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.DashAttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.EntityState.StateFactor;
import yesman.epicfight.api.animation.types.LinkAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.utils.datastructure.ParameterizedHashMap;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * The hit out of a sprint of a bare-hand fighting style. It closes the distance and opens no series at once:
 * an enemy sees it coming, and after the contact the next hit and the next
 * step wait ({@code style.sprint} in the config). A dodge and a block may follow right after the contact, as after
 * Epic Fight's own, and so may the Trickster's leap when the hit has landed. Any other special waits like the next hit.
 */
public class SprintHit extends DashAttackAnimation implements PhasedClip {

    private final Start start;
    private final float stands;
    private final float next;
    private final Supplier<Float> windUp;
    @Nullable
    private RunUp run;
    private float steersUntil;
    private Function<ServerPlayerPatch, Optional<? extends AnimationAccessor<? extends StaticAnimation>>> miss = patch -> Optional.empty();
    @Nullable
    private Supplier<Double> blockDamage;

    /**
     * @param stands seconds in the clip at which he stands in the struck pose
     * @param next   the way back is over
     * @param windUp seconds from the click until the hit can land; asked while the clip plays, because it is a config value
     * @param strike its {@code antic} is the moment up to which the wind-up may be shown slowly, its
     *               {@code recovery} is {@link PhasedClip#opensAt}
     */
    public SprintHit(float blend, AnimationAccessor<DashAttackAnimation> accessor, float stands, float next,
                     Supplier<Float> windUp, Phase strike) {
        super(blend, accessor, Armatures.BIPED, strike);
        this.start = Start.AT_ONCE.blendedIn(blend);
        this.stands = stands;
        this.next = next;
        this.windUp = windUp;
        PhasedClip.hold(this, strike.antic, stands, true, null);
    }

    /** For a clip drawn as one charge: its way, and with somebody near a later beginning. */
    public SprintHit goes(RunUp way) {
        this.run = way;
        this.addProperty(ActionAnimationProperty.COORD_SET_BEGIN, way.begins());
        this.addProperty(ActionAnimationProperty.COORD_SET_TICK, way.way());
        return this;
    }

    /**
     * For a hit that goes on in another clip after a miss: his ending, or a second try. That one begins when the hit window
     * closes and nobody was met.
     *
     * @param ending asked at that moment; empty = he comes to stand in the pose of the blow, as after a hit
     */
    public SprintHit missesInto(Function<ServerPlayerPatch, Optional<? extends AnimationAccessor<? extends StaticAnimation>>> ending) {
        this.miss = ending;
        return this;
    }

    /**
     * Up to this moment his body follows the player's look, as it does in a run, unless he aims at somebody ({@link RunAim}). Epic Fight fixes it
     * a tenth of a second after the press, and whoever stepped aside meanwhile was missed.
     *
     * @param seconds in the clip; the push off the floor for the blow
     */
    public SprintHit steersUntil(float seconds) {
        this.steersUntil = seconds;
        return this;
    }

    /**
     * What it costs whoever blocks it, in place of Epic Fight's own number.
     *
     * @param punches as many times what blocking an ordinary punch costs; asked at every hit, because it is a config value
     */
    public SprintHit costsABlock(Supplier<Double> punches) {
        this.blockDamage = punches;
        // Else Epic Fight's 1.4 for every attack out of a sprint would come on top.
        this.addProperty(AttackPhaseProperty.IMPACT_MODIFIER, ValueModifier.multiplier(1.0F));
        return this;
    }

    @Override
    public EpicFightDamageSource getEpicFightDamageSource(LivingEntityPatch<?> patch, Entity target, Phase phase) {
        EpicFightDamageSource source = super.getEpicFightDamageSource(patch, target, phase);
        if (this.blockDamage != null) {
            // An ordinary punch has this impact.
            source.attachImpactModifier(ValueModifier.multiplier(SorceryAnimations.COMBO_IMPACT_MULTIPLIER * this.blockDamage.get().floatValue()));
        }
        return source;
    }

    /** Seconds from now on until he can do something again after he has met somebody. */
    public float secondsUntilFree(LivingEntityPatch<?> patch) {
        PhaseClock clock = clock(patch);
        float now = patch.getAnimator().getPlayerFor(getAccessor()).getElapsedTime();
        return clock.secondsBetween(Math.min(now, clock.drawn().closes()), clock.drawn().closes()) + clock.endlag();
    }

    @Override
    public void tick(LivingEntityPatch<?> patch) {
        aims(patch);
        super.tick(patch);
        // The hits of this tick are dealt by now.
        if (patch instanceof ServerPlayerPatch player && windowHasJustClosed(player) && player.getCurrentlyAttackTriedEntities().isEmpty()) {
            this.miss.apply(player).ifPresent(ending -> {
                player.playAnimationInstantly(ending);
                FightLog.note(player.getOriginal(), "The hit out of a sprint met nobody.");
            });
        }
    }

    /** While he blends into the clip he turns already. */
    @Override
    public void linkTick(LivingEntityPatch<?> patch, AssetAccessor<? extends DynamicAnimation> link) {
        aims(patch);
        super.linkTick(patch, link);
    }

    /** Before the way of this tick, which goes where the body faces. */
    private void aims(LivingEntityPatch<?> patch) {
        if (this.run != null) {
            PhaseClock clock = clock(patch);
            float strikes = clock.drawn().strikes();
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(getAccessor());
            float now = playing.getAnimation().get().isLinkAnimation() ? clock.drawn().start().enters() : playing.getElapsedTime();
            RunAim.turns(patch, getAccessor(), clock.secondsBetween(Math.min(now, strikes), strikes), clock.secondsUntil(strikes));
        }
    }

    private boolean windowHasJustClosed(ServerPlayerPatch patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(getAccessor());
        float closes = this.phases[0].contact;
        return playing != null && playing.getPrevElapsedTime() < closes && playing.getElapsedTime() >= closes;
    }

    @Override
    public void begin(LivingEntityPatch<?> patch) {
        if (this.run != null) {
            if (patch instanceof ServerPlayerPatch player) {
                // A clip that goes on where another one stopped keeps its direction.
                Optional<LivingEntity> enemy = this.start.blend() > 0.0F ? RunAim.picks(player.getOriginal(), this.run.reach(wholeClock())) : Optional.empty();
                float yaw = enemy.map(there -> TurnRound.yawTo(player.getOriginal().position(), there.position())).orElseGet(patch::getYRot);
                SprintStartPayload.tell(player.getOriginal(), this.run.leavesOut(patch, yaw, wholeClock()), enemy.map(Entity::getId).orElse(RunAim.NOBODY));
            }
            RunAim.begins(patch, getAccessor());
            float leftOut = patch.getOriginal() instanceof Player player ? player.getData(SorceryAttachments.SPRINT_LEFT_OUT) : 0.0F;
            patch.getAnimator().getVariables().put(RunUp.LEFT_OUT, getAccessor(), leftOut);
        }
        super.begin(patch);
        // Heard when he sets off and not when the fist is already there, as Epic Fight's rush was: it warns the enemy. A clip
        // that goes on where another one stopped has been heard already.
        if (this.start.blend() > 0.0F && patch instanceof ServerPlayerPatch player) {
            player.playSound(SorcerySounds.SWING_RUSH.get(), 0.0F, 0.0F);
        }
    }

    /** Server, before the clip begins: is somebody so near that it would begin at the last of its later beginnings? */
    boolean wouldBeginLatest(ServerPlayerPatch patch) {
        if (this.run == null || this.run.later().isEmpty()) {
            return false;
        }
        float yaw = RunAim.whomItGoesAt(patch.getOriginal(), this.run.reach(wholeClock()))
            .map(there -> TurnRound.yawTo(patch.getOriginal().position(), there.position())).orElseGet(patch::getYRot);
        return this.run.leavesOut(patch, yaw, wholeClock()) == this.run.later().getFirst().skips();
    }

    /** Epic Fight writes "begin later" as a negative blend. */
    @Override
    public void setLinkAnimation(AssetAccessor<? extends DynamicAnimation> from, Pose startPose, boolean isOnSameLayer, float blend,
                                 LivingEntityPatch<?> patch, LinkAnimation link) {
        float leftOut = leftOut(patch);
        super.setLinkAnimation(from, startPose, isOnSameLayer, leftOut > 0.0F ? -leftOut : blend, patch, link);
    }

    private float leftOut(LivingEntityPatch<?> patch) {
        return this.run == null ? 0.0F : patch.getAnimator().getVariables().getOrDefault(RunUp.LEFT_OUT, getAccessor());
    }

    @Override
    public PhaseClock clock(LivingEntityPatch<?> patch) {
        return this.run == null ? wholeClock() : this.run.clock(wholeClock(), leftOut(patch));
    }

    /** Blocks from the press to the end of the blow with nobody in the way; 0 when he has no run of his own. */
    public float blocksOfItsRun(LivingEntityPatch<?> patch) {
        return this.run == null ? 0.0F : this.run.blocks(clock(patch));
    }

    /** With nothing left out at the beginning. */
    private PhaseClock wholeClock() {
        Phase strike = this.phases[0];
        float rest = SorceryConfig.STYLE.sprintNextHitSeconds.get().floatValue();
        // It is the same whether it lands or not, so it is never asked what it has come to.
        return new PhaseClock(new Moments(this.start, strike.antic, strike.preDelay, strike.contact, this.stands, this.next),
            new Lengths(this.windUp.get(), strike.contact - strike.preDelay, rest, rest, rest),
            BlowOutcome.HIT, SorceryConfig.STYLE.hitPauseSeconds.get().floatValue());
    }

    @Override
    public ParameterizedHashMap<StateFactor<?>> getStatesMap(LivingEntityPatch<?> patch, float time) {
        ParameterizedHashMap<StateFactor<?>> states = super.getStatesMap(patch, clock(patch).askedAt(time, PhasedClip.opensAt(this.stands)));
        // Epic Fight makes this map anew for every question.
        if (isHeldByTheAim(patch, time)) {
            states.put(EntityState.TURNING_LOCKED, true);
        } else if (time < this.steersUntil) {
            states.remove(EntityState.TURNING_LOCKED);
        }
        return states;
    }

    /** While he aims the body does not follow the look, from the first picture on. */
    private boolean isHeldByTheAim(LivingEntityPatch<?> patch, float time) {
        return this.run != null && time < this.phases[0].preDelay && RunAim.isAiming(patch, getAccessor());
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getState(StateFactor<T> factor, LivingEntityPatch<?> patch, float time) {
        if (factor == EntityState.TURNING_LOCKED && isHeldByTheAim(patch, time)) {
            return (T) Boolean.TRUE;
        }
        return factor == EntityState.TURNING_LOCKED && time < this.steersUntil ? factor.defaultValue()
            : super.getState(factor, patch, clock(patch).askedAt(time, PhasedClip.opensAt(this.stands)));
    }
}
