package com.sorcery.epicfightsorcery.effects.sound;

import com.sorcery.epicfightsorcery.combat.stance.Footfalls;
import com.sorcery.epicfightsorcery.registry.SorceryFightingStyles;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * Who treads in the clips of a fighting style. There the step is heard when the drawn foot comes down
 * ({@code client/StyleStepSounds}), and the game's own step, one for every 1.67 blocks of way, is silent
 * ({@code mixin/PlayerStepMixin}): never both.
 * <p>
 * Out of battle mode, with a weapon, sneaking, on a ladder and in water the game's step stays. So it does while an attack
 * carries him.
 */
public final class StyleSteps {
    private StyleSteps() {}

    public static boolean replaceTheGamesStep(Player player) {
        PlayerPatch<?> patch = EpicFightCapabilities.getPlayerPatch(player);
        if (patch == null || !patch.isEpicFightMode() || player.isInWater() || player.onClimbable()) {
            return false;
        }
        if (player.level().isClientSide()) {
            return footfallsOf(patch) != null;
        }
        // The server sends the step to the others who are near, and does not know which clip they see. It knows the style on his hands.
        return !player.isCrouching() && !patch.getEntityState().inaction()
            && SorceryFightingStyles.isStyleStance(patch.getAnimator().getLivingAnimation(LivingMotions.IDLE, null));
    }

    /** Client only. Null while he plays no walk and no run of a style. While Epic Fight blends into one it is that one already. */
    @Nullable
    public static Footfalls footfallsOf(PlayerPatch<?> patch) {
        AssetAccessor<? extends StaticAnimation> clip = patch.getAnimator().getPlayerFor(null).getRealAnimation();
        return clip == null || clip.registryName() == null || !SorceryFightingStyles.isStyleGait(clip) ? null : Footfalls.of(clip.registryName().getPath());
    }
}
