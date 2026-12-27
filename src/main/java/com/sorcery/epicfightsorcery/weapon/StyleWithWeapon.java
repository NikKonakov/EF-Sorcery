package com.sorcery.epicfightsorcery.weapon;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryWeaponHits;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * Puts the series of a fighting style on a weapon the style knows ({@link OwnWeapons}). {@code mixin/WeaponCapabilityMixin} asks it
 * for two of Epic Fight's answers about a weapon: which ordinary hits it has, and how its owner stands.
 * <p>
 * Everything else stays the weapon's own: damage, speed, reach, sounds, the block, and Epic Fight's hits out of a sprint and in the air.
 */
public final class StyleWithWeapon {
    private StyleWithWeapon() {}

    /** The series this fighter's weapon has in his style; empty for a Human, a mob, a foreign weapon and bare hands. */
    public static Optional<SorceryWeaponHits.Series> seriesOf(LivingEntityPatch<?> patch) {
        // The cheap question first: a style with no weapon of its own needs no look at the hands.
        return patch.getOriginal() instanceof Player player
            ? SorceryPlayers.fightingStyleInUse(player).filter(style -> !OwnWeapons.of(style).isEmpty())
                .flatMap(style -> HeldKind.of(patch).filter(kind -> OwnWeapons.isOwn(style, kind)).flatMap(kind -> SorceryWeaponHits.of(style, kind)))
            : Optional.empty();
    }

    /**
     * The hits of a weapon with the ground combo of the style in the place of Epic Fight's. Epic Fight reads the list by position: the
     * last two are the hit out of a sprint and the one in the air.
     *
     * @return the same list when there is nothing to change
     */
    @Nullable
    public static List<AnimationAccessor<? extends AttackAnimation>> hits(CapabilityItem weapon, LivingEntityPatch<?> patch,
                                                                          @Nullable List<AnimationAccessor<? extends AttackAnimation>> epicFights) {
        if (epicFights == null || epicFights.size() < 2 || patch.getHoldingItemCapability(InteractionHand.MAIN_HAND) != weapon) {
            return epicFights;
        }
        return seriesOf(patch).map(series -> {
            List<AnimationAccessor<? extends AttackAnimation>> hits = new ArrayList<>(series.combo());
            hits.addAll(epicFights.subList(epicFights.size() - 2, epicFights.size()));
            return hits;
        }).orElse(epicFights);
    }

    /** The stance the series begins in. Asked for both hands, because Epic Fight lets the clips of the left one win. */
    public static Map<LivingMotion, AnimationAccessor<? extends StaticAnimation>> stance(
            LivingEntityPatch<?> patch, Map<LivingMotion, AnimationAccessor<? extends StaticAnimation>> epicFights) {
        return seriesOf(patch).map(series -> {
            Map<LivingMotion, AnimationAccessor<? extends StaticAnimation>> motions = new HashMap<>(epicFights);
            motions.put(LivingMotions.IDLE, series.stance());
            return motions;
        }).orElse(epicFights);
    }
}
