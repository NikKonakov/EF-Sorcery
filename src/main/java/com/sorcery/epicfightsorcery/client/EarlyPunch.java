package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.combat.defense.DefenseStep;
import com.sorcery.epicfightsorcery.combat.fist.KeptClick;
import com.sorcery.epicfightsorcery.combat.fist.SeriesEnd;
import com.sorcery.epicfightsorcery.combat.special.Chasing;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import javax.annotation.Nullable;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.SkillSlot;
import yesman.epicfight.skill.SkillSlots;

/**
 * A click for the next punch that came while a ground hit of the mod still runs, or a special in the middle of a series: how long it
 * is kept ({@link KeptClick}), and when nobody wants it any more. Asked by {@code mixin/client/ControlEngineMixin},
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

    /** The world is left ({@link KeyDownTime}). The player who made the click would keep that whole world in memory. */
    static void forget() {
        kept = null;
    }

    /**
     * Epic Fight has just noted a key that came too early.
     *
     * @param key             what the key is for
     * @param epicFightsTicks how long Epic Fight is about to keep it; the answer in every other case: another
     *                        key, a weapon, a sprint or air attack, no attack at all. In a special every key is kept as much longer as
     *                        the held picture lets him wait, and the special key in a dodge to the side until he is free. After the last hit of a series the
     *                        click is dropped
     */
    public static int ticksToKeep(@Nullable LocalPlayerPatch patch, SkillSlot key, int epicFightsTicks) {
        kept = null;
        if (patch == null) {
            return epicFightsTicks;
        }
        AnimationPlayer playing = patch.getClientAnimator().getPlayerFor(null);
        if (playing.getRealAnimation().get() instanceof SpecialAnimation special) {
            return KeptClick.longerBy(special.waitsForThePicture(patch), epicFightsTicks);
        }
        if (key == SkillSlots.WEAPON_INNATE && playing.getRealAnimation().get() instanceof DefenseStep dodge && dodge.move().side() != 0) {
            return KeptClick.ticks(dodge.free() - (playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime()), dodge.pace(), epicFightsTicks);
        }
        if (key != SkillSlots.COMBO_ATTACKS) {
            return epicFightsTicks;
        }
        // The last hit of a series costs him time, and a click in it must not begin a new series by itself when that is over.
        if (playing.getRealAnimation().get() instanceof SeriesEnd && SorceryConfig.STYLE.seriesEndlagSeconds.get() > 0.0) {
            return 0;
        }
        // "Real animation": while Epic Fight blends into a clip, this is the clip it blends into.
        if (!(playing.getRealAnimation().get() instanceof AttackAnimation hit)
                || !SorceryStyleHits.isGroundHit(playing.getRealAnimation())
                    && !SorceryDefense.isAnswer(playing.getRealAnimation().registryName())) {
            return epicFightsTicks;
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
     * Before Epic Fight counts its note down, once a tick. In a special after which the series goes on, a click for the next hit waits until he is free,
     * and so does the special key when it gives him another special there. Which special it is makes no difference: the
     * server says that the series goes on ({@code combat/special/ChasePayload}), so a click before the hit has Epic Fight's own time until then.
     * And the special key of somebody whom a blow has thrown up waits until he lands.
     *
     * @param slot      what the noted key is for; null when no key is noted
     * @param ticksLeft of the note
     * @return the ticks it has left now; 0 lets go of it
     */
    public static int ticksLeft(@Nullable LocalPlayerPatch patch, @Nullable SkillSlot slot, int ticksLeft) {
        if (isPointless(patch)) {
            // At 0 Epic Fight drops the note by itself in this tick.
            return 0;
        }
        if (patch != null && slot == SkillSlots.WEAPON_INNATE && SpecialPress.waitsForTheLanding(patch)) {
            return KeptClick.untilHeLands(ticksLeft);
        }
        boolean waits = patch != null && Chasing.isInASpecialOfTheSeries(patch)
            && (slot == SkillSlots.COMBO_ATTACKS || slot == SkillSlots.WEAPON_INNATE && SpecialPress.moveNow(patch, HeldKeys.now()).isPresent());
        return waits ? KeptClick.waits(ticksLeft) : ticksLeft;
    }

    /**
     * Has the kept click become pointless? True once, when a blow, a dodge or a special has ended the hit it
     * was made in, or when its time ran out behind an open screen, outside battle mode or by a death.
     */
    private static boolean isPointless(@Nullable LocalPlayerPatch patch) {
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
