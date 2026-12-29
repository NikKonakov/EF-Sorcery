package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Decides which limbs of a player burn with the Focus, for every player this client sees: both fists, low, while the next blow
 * carries energy; then only the hand or the foot that strikes, until the blow is over. What it looks like is
 * {@link BurningLimbs}.
 * <p>
 * The server says whether there is energy to be seen ({@link EnergyShown}). It does not say in which limb: that is in the clip,
 * which every client plays by itself.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class LimbFire {

    /** Nobody further away than this many blocks burns: it could hardly be seen. */
    private static final double FARTHEST = 48.0;
    /** The limb burns on for so many seconds after the end of the hit window, while the fighters are held. */
    private static final float BURNS_AFTER = 0.30F;

    /** Whoever burns now, by network id. */
    private static final Set<Integer> BURNING = new HashSet<>();

    public LimbFire() {
        NeoForge.EVENT_BUS.addListener(LimbFire::onClientTick);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            BURNING.clear();
            return;
        }
        for (AbstractClientPlayer player : level.players()) {
            if (SorceryPlayers.view(player).energy() == EnergyShown.NONE || BURNING.contains(player.getId())
                || player.distanceToSqr(minecraft.player) > FARTHEST * FARTHEST || !EffectSwitches.FIRE.isOn()) {
                continue;
            }
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
            if (patch != null && DrawnEffects.start(new BurningLimbs(player, patch), 0.0F)) {
                BURNING.add(player.getId());
            }
        }
    }

    /** The fire of this player has gone out. */
    static void isOut(AbstractClientPlayer player) {
        BURNING.remove(player.getId());
    }

    /**
     * What burns in the picture that is being drawn.
     *
     * @param limbs which of them; empty = nothing, the fire goes out
     * @param blow  the hand or foot that strikes and not the two fists that wait
     */
    record Burns(Set<Limb> limbs, boolean blow, boolean special) {
        private static final Burns NOTHING = new Burns(Set.of(), false, false);

        /** Outside a blow: the fists wait for the next one, if that carries energy. */
        private static Burns waiting(AbstractClientPlayer player, EnergyShown shown) {
            return shown == EnergyShown.NEXT_BLOW && !AuraInMoves.keepsTheFireBack(player) ? new Burns(Limb.FISTS, false, false) : NOTHING;
        }
    }

    /** Follows one player through his clips: a blow that began with energy burns to its end, also when the Focus is spent by then. */
    static final class Follower {
        private int litClip = -1;
        private boolean litAsSpecial;

        /** This blow burns no longer, and does not catch fire again. */
        Burns goesOut() {
            litClip = -1;
            return Burns.NOTHING;
        }

        Burns now(AbstractClientPlayer player, LivingEntityPatch<?> patch) {
            EnergyShown shown = player.isRemoved() || !player.isAlive() || player.level() != Minecraft.getInstance().level || !EffectSwitches.FIRE.isOn() ? EnergyShown.NONE : SorceryPlayers.view(player).energy();
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
            StaticAnimation clip = playing.getRealAnimation().get();
            if (VanishView.isUnseen(patch)) {
                litClip = -1;
                return Burns.NOTHING;
            }
            if (!(clip instanceof AttackAnimation attack)) {
                litClip = -1;
                return Burns.waiting(player, shown);
            }
            // While he still blends into the clip, it has not begun.
            boolean blendsIn = playing.getAnimation().get().isLinkAnimation();
            if (blendsIn) {
                litClip = -1; // The same clip once more is another blow.
            }
            float seconds = blendsIn ? 0.0F : playing.getElapsedTime();
            AttackAnimation.Phase strike = attack.getPhaseByTime(seconds);
            if (shown != EnergyShown.NONE && seconds < strike.contact) {
                litClip = attack.getId();
                litAsSpecial = shown == EnergyShown.SPECIAL;
            }
            // Between two blows of one special it goes on: the next limb catches fire while the last one still burns down.
            if (litClip != attack.getId() || seconds > attack.phases[attack.phases.length - 1].contact + BURNS_AFTER) {
                return Burns.waiting(player, shown);
            }
            if (!litAsSpecial && AuraInMoves.keepsTheFireBack(player)) {
                return Burns.NOTHING; // Called in the wind-up: the blocks of its aura bring the fire.
            }
            return new Burns(LimbPlace.thatStrike(strike.colliders).stream().map(Limb::of)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Limb.class))), true, litAsSpecial);
        }
    }
}
