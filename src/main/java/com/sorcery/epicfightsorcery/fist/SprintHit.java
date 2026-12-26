package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Moments;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Start;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.special.MissAnimation;
import java.util.Optional;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.DashAttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.EntityState.StateFactor;
import yesman.epicfight.api.animation.types.LinkAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.utils.datastructure.ParameterizedHashMap;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The hit out of a sprint of a bare-hand fighting style. It closes the distance and opens no series at once
 * (the author's rule of 2026-12-24): an enemy sees it coming, and after the contact the next hit and the next
 * step wait ({@code style.sprint} in the config). A dodge and a block may follow right after the contact, as after
 * Epic Fight's own, and so may Mahito's leap when the hit has landed. Any other special waits like the next hit.
 */
public class SprintHit extends DashAttackAnimation implements PhasedClip {

    private final Start start;
    private final float stands;
    private final float next;
    private final Supplier<Float> windUp;
    @Nullable
    private RunUp run;
    private Supplier<Optional<AnimationAccessor<MissAnimation>>> miss = Optional::empty;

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
     * For a hit that has a clip of its own for a miss. That one goes on when the hit window closes and nobody was met.
     *
     * @param ending asked at that moment; empty = he comes to stand in the pose of the blow, as after a hit
     */
    public SprintHit missesInto(Supplier<Optional<AnimationAccessor<MissAnimation>>> ending) {
        this.miss = ending;
        return this;
    }

    @Override
    public void tick(LivingEntityPatch<?> patch) {
        super.tick(patch);
        // The hits of this tick are dealt by now.
        if (patch instanceof ServerPlayerPatch player && windowHasJustClosed(player) && player.getCurrentlyAttackTriedEntities().isEmpty()) {
            this.miss.get().ifPresent(ending -> {
                player.playAnimationInstantly(ending);
                FightLog.note(player.getOriginal(), "The hit out of a sprint met nobody.");
            });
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
                SprintStartPayload.tell(player.getOriginal(), this.run.leavesOut(patch, wholeClock()));
            }
            float leftOut = patch.getOriginal() instanceof Player player ? player.getData(SorceryAttachments.SPRINT_LEFT_OUT) : 0.0F;
            patch.getAnimator().getVariables().put(RunUp.LEFT_OUT, getAccessor(), leftOut);
        }
        super.begin(patch);
        // Heard when he sets off and not when the fist is already there, as Epic Fight's rush was: it warns the enemy.
        if (patch instanceof ServerPlayerPatch player) {
            player.playSound(SorcerySounds.SWING_RUSH.get(), 0.0F, 0.0F);
        }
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

    /** With nothing left out at the beginning. */
    private PhaseClock wholeClock() {
        Phase strike = this.phases[0];
        float rest = SorceryConfig.STYLE_SPRINT_NEXT_HIT_SECONDS.get().floatValue();
        // It is the same whether it lands or not, so it is never asked what it has come to.
        return new PhaseClock(new Moments(this.start, strike.antic, strike.preDelay, strike.contact, this.stands, this.next),
            new Lengths(this.windUp.get(), strike.contact - strike.preDelay, rest, rest, rest),
            BlowOutcome.HIT, SorceryConfig.STYLE_HIT_PAUSE_SECONDS.get().floatValue());
    }

    @Override
    public ParameterizedHashMap<StateFactor<?>> getStatesMap(LivingEntityPatch<?> patch, float time) {
        return super.getStatesMap(patch, clock(patch).askedAt(time, PhasedClip.opensAt(this.stands)));
    }

    @Override
    public <T> T getState(StateFactor<T> factor, LivingEntityPatch<?> patch, float time) {
        return super.getState(factor, patch, clock(patch).askedAt(time, PhasedClip.opensAt(this.stands)));
    }
}
