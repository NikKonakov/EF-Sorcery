package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fist.KeptClick;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import javax.annotation.Nullable;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;

/**
 * A click for the next punch that came while a ground hit of the mod still runs: how long it is kept
 * ({@link KeptClick}), and when nobody wants it any more. Asked by {@code mixin/client/ControlEngineMixin},
 * on the client's main thread only.
 */
public final class EarlyPunch {
    private EarlyPunch() {}

    /**
     * The click that is kept right now.
     *
     * @param player    whose it is; after a death there is a new player object
     * @param hit       the hit it was made in
     * @param untilTick the last tick of the player's own clock in which it is worth something. Epic Fight
     *                  counts only while no screen is open and the player is in battle mode.
     */
    private record Kept(LocalPlayer player, ResourceLocation hit, int untilTick) {}

    @Nullable
    private static Kept kept;

    /**
     * Epic Fight has just noted a key that came too early.
     *
     * @param punch           true for the attack key
     * @param epicFightsTicks how long Epic Fight is about to keep it; the answer in every other case: another
     *                        key, a weapon, a sprint or air attack, a special, no attack at all. After the last hit of a
     *                        series the click is dropped
     */
    public static int ticksToKeep(@Nullable LocalPlayerPatch patch, boolean punch, int epicFightsTicks) {
        kept = null;
        if (!punch || patch == null) {
            return epicFightsTicks;
        }
        AnimationPlayer playing = patch.getClientAnimator().getPlayerFor(null);
        // "Real animation": while Epic Fight blends into a clip, this is the clip it blends into.
        if (!(playing.getRealAnimation().get() instanceof AttackAnimation hit)
                || !SorceryStyleHits.isGroundHit(playing.getRealAnimation())
                    && !SorceryDefense.isAnswer(playing.getRealAnimation().registryName())) {
            return epicFightsTicks;
        }
        // The last hit of a series costs him time, and a click in it must not begin a new series by itself when that is over.
        if (SorceryStyleHits.endsASeries(playing.getRealAnimation()) && SorceryConfig.STYLE_SERIES_ENDLAG_SECONDS.get() > 0.0) {
            return 0;
        }
        DynamicAnimation running = playing.getAnimation().get();
        float next = hit.phases[0].recovery;
        // The blend has a clock of its own; the hit begins when it is over.
        float left = running.isLinkAnimation()
            ? running.getTotalTime() - playing.getElapsedTime() + next
            : next - playing.getElapsedTime();
        int ticks = KeptClick.ticks(left, running.getPlaySpeed(patch, running), epicFightsTicks);
        kept = new Kept(patch.getOriginal(), playing.getRealAnimation().registryName(), patch.getOriginal().tickCount + ticks);
        return ticks;
    }

    /**
     * Has the kept click become pointless? True once, when a blow, a dodge or a special has ended the hit it
     * was made in, or when its time ran out behind an open screen, outside battle mode or by a death.
     */
    public static boolean isPointless(@Nullable LocalPlayerPatch patch) {
        if (kept == null || patch == null) {
            return false;
        }
        LocalPlayer player = patch.getOriginal();
        boolean stillInTheHit = kept.hit().equals(patch.getClientAnimator().getPlayerFor(null).getRealAnimation().registryName());
        // Walking replaces the hit's clip from "next" on. Then a punch is allowed, and that is what the click is for.
        boolean interrupted = !stillInTheHit && !patch.getEntityState().canBasicAttack();
        if (kept.player() == player && player.tickCount <= kept.untilTick() && !interrupted) {
            return false;
        }
        kept = null;
        return true;
    }
}
