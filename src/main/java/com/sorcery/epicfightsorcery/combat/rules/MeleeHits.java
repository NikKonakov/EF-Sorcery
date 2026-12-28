package com.sorcery.epicfightsorcery.combat.rules;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * Whose blow was it, and which one of the combo? Every rule about a player's hit asks here.
 * <p>
 * Damage names two entities. The causing one is responsible: for an arrow, the archer. The
 * direct one touched the target: for an arrow, the arrow. In a blow both are the attacker.
 * <p>
 * A rule that needs Epic Fight's side of a hit (the clip, the hand, the stun) listens in two places,
 * and each blow is answered in one of them only:
 * <ul>
 *   <li>in battle mode through Epic Fight's "deliver damage" hooks: {@link #epicFightAttacker};</li>
 *   <li>outside it through NeoForge's damage events: {@link #vanillaAttacker}, which answers null for
 *       a battle mode blow, because that one passes NeoForge's events too.</li>
 * </ul>
 * A rule that needs no more than "whose blow" asks {@link #isBlowOf} in NeoForge's event and has both
 * ({@code progress/awakening/Reinforcement}).
 */
public final class MeleeHits {
    private MeleeHits() {}

    /**
     * True for a punch or a swing of this player, in battle mode or outside it. False for an
     * arrow or a thrown trident, for thorns, for the second impact and for what a skill of cursed energy
     * hurts with: those have a damage type of their own.
     */
    public static boolean isBlowOf(DamageSource source, Player player) {
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == player;
    }

    /**
     * The player whose blow it was, or null. Epic Fight posts its hooks also for the arrows and tridents of a
     * player, and for damage in his name that is no blow, like that of the {@code energy/skills/JumpAtEnemy}.
     */
    @Nullable
    public static ServerPlayer epicFightAttacker(DealDamageEvent event) {
        return event.getEntityPatch().getOriginal() instanceof ServerPlayer player
            && isBlowOf(event.getDamageSource(), player) ? player : null;
    }

    /**
     * The player behind a vanilla punch or swing, or null for any other damage. An attack of
     * battle mode answers null: it has Epic Fight's own damage class and comes the other way.
     */
    @Nullable
    public static ServerPlayer vanillaAttacker(DamageSource source) {
        return !(source instanceof EpicFightDamageSource) && source.getEntity() instanceof ServerPlayer player
            && isBlowOf(source, player) ? player : null;
    }

    /** The place of a clip in a weapon's combo list, counted from 0, or -1 when it is not in the list. */
    public static int placeInCombo(@Nullable AssetAccessor<? extends StaticAnimation> clip,
                                   @Nullable List<AnimationAccessor<? extends AttackAnimation>> combo) {
        for (int index = 0; clip != null && combo != null && index < combo.size(); index++) {
            // By name: Epic Fight may hand out more than one accessor object for one clip.
            if (combo.get(index).registryName().equals(clip.registryName())) {
                return index;
            }
        }
        return -1;
    }
}
