package com.sorcery.epicfightsorcery.fightlog;

import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** Asks Epic Fight which attack a player is in, so the fight log can say "by which attack". */
public final class AttackClip {
    private AttackClip() {}

    /**
     * The short name of the attack clip the player is in, for example "divergent_fist_auto_2";
     * empty when the player is in no attack clip (a vanilla punch outside battle mode).
     * <p>
     * Epic Fight's "animator" of an entity knows the clip that is playing. Between two clips it
     * plays a short blend, a "link animation"; {@code getRealAnimation} of the blend is the clip
     * it leads to. This is only a line for a tester, so anything unexpected ends as "not known".
     */
    public static String shortNameOf(ServerPlayer attacker) {
        try {
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(attacker, LivingEntityPatch.class);
            if (patch == null) {
                return "";
            }
            Animator animator = patch.getAnimator();
            DynamicAnimation playing = animator.getPlayerFor(null).getAnimation().get();
            if (!(playing.getRealAnimation().get() instanceof AttackAnimation)) {
                return "";
            }
            String path = playing.getRealAnimation().registryName().getPath();
            return path.substring(path.lastIndexOf('/') + 1);
        } catch (RuntimeException notKnown) {
            return "";
        }
    }
}
