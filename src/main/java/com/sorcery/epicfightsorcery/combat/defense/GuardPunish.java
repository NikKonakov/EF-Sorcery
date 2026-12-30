package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Optional;
import net.minecraft.world.InteractionHand;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.property.AnimationEvent;
import yesman.epicfight.api.animation.property.AnimationEvent.InTimeEvent;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.GuardAnimation;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.damagesource.StunType;

/**
 * The Punish: a quick, light blow to the body out of the raised guard. When it comes and whom it meets is
 * decided in {@link StyleDefense}.
 * <p>
 * It is a clip of the guard and no attack of Epic Fight's, because every attack of Epic Fight's drops the guard when it begins. So it
 * strikes by itself at the one moment the fist is there, and it asks who stands in front of him, not what the fist touches. He may
 * act out of it from its first moment on; walking and turning wait until it is over.
 */
public final class GuardPunish extends GuardAnimation {
    private static final float BLEND = 0.05F;

    private final FightingStyle style;
    private final float lands;

    /** @param lands seconds on the clip's own timeline at which the fist is there */
    public GuardPunish(AnimationAccessor<GuardPunish> clip, FightingStyle style, float lands) {
        super(BLEND, clip, Armatures.BIPED);
        this.style = style;
        this.lands = lands;
        this.removeState(EntityState.COMBO_ATTACKS_DOABLE);
        this.addEvents(InTimeEvent.create(lands, (AnimationEvent.E0) (patch, self, params) -> {
            if (patch instanceof ServerPlayerPatch player) {
                StyleDefense.punishLands(player, this);
            }
        }, AnimationEvent.Side.SERVER));
    }

    public FightingStyle style() {
        return style;
    }

    /** The blow for one target. It carries no damage of its own: that is {@code combat/fist/OrdinaryHit.PUNISH}. */
    public EpicFightDamageSource blow(ServerPlayerPatch patch) {
        EpicFightDamageSource source = patch.getDamageSource(this.getAccessor(), InteractionHand.MAIN_HAND);
        source.setStunType(StunType.HOLD);
        source.setInitialPosition(patch.getOriginal().position());
        return source;
    }

    /** Both sides. The Punish this player is in, or blends into. */
    public static Optional<GuardPunish> playedBy(LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return !playing.isEnd() && playing.getRealAnimation().get() instanceof GuardPunish punish ? Optional.of(punish) : Optional.empty();
    }

    /** Server. Is he in a Punish whose fist has still to land? */
    public static boolean isOnItsWay(LivingEntityPatch<?> patch) {
        return playedBy(patch).filter(punish -> !punish.hasLanded(patch)).isPresent();
    }

    /** Has its fist been there already? Only while it plays. */
    boolean hasLanded(LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return !playing.getAnimation().get().isLinkAnimation() && playing.getElapsedTime() >= lands;
    }
}
