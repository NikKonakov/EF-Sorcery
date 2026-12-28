package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Decides when the aura answers what a player does: as the Focus is called, as a special with Focus begins and as a skill of cursed
 * energy with a wind-up begins. An ordinary special takes no energy and has none. What it looks like is {@link LiftedBlocks}.
 * <p>
 * The same use is answered once a second at most, and a Focus that comes back while its key is held is not called: a sign that is always
 * there says nothing. So the server says when the Focus is called and when a skill begins; a special is seen by its own state.
 */
final class AuraInMoves {
    private AuraInMoves() {}

    private static final double FARTHEST = 48.0;
    private static final long AT_MOST_EVERY = 20;

    /** What this client saw of one player. */
    private static final class Seen {
        private EnergyShown energy;
        /** The clip his last special with Focus was in; -1 = none. */
        private int special = -1;
        private final Map<LiftedBlocks.Use, Long> answered = new EnumMap<>(LiftedBlocks.Use.class);
        private final Map<LiftedBlocks.Use, LiftedBlocks> shown = new EnumMap<>(LiftedBlocks.Use.class);

        /** Whoever comes into view in the middle of a special has not begun it now. */
        private Seen(AbstractClientPlayer player) {
            energy = SorceryPlayers.view(player).energy();
        }
    }

    /** By network id. Whoever is no longer in sight falls out. */
    private static final Map<Integer, Seen> SEEN = new HashMap<>();

    static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            SEEN.clear();
            return;
        }
        SEEN.keySet().removeIf(id -> level.getEntity(id) == null);
        for (AbstractClientPlayer player : level.players()) {
            Seen seen = SEEN.computeIfAbsent(player.getId(), id -> new Seen(player));
            seen.shown.values().removeIf(LiftedBlocks::isOver);
            EnergyShown before = seen.energy;
            seen.energy = SorceryPlayers.view(player).energy();
            if (seen.energy != EnergyShown.SPECIAL) {
                seen.special = -1;
                continue;
            }
            // One special can follow another in the same tick, and then the state stays the same: the next blow is another clip.
            int clip = strikesIn(player);
            boolean another = clip != -1 && clip != seen.special && seen.special != -1;
            seen.special = clip == -1 ? seen.special : clip;
            LiftedBlocks last = seen.shown.get(LiftedBlocks.Use.SPECIAL);
            if (before != EnergyShown.SPECIAL || another && (last == null || !last.isOnItsWay())) {
                begins(player, LiftedBlocks.Use.SPECIAL);
            }
        }
    }

    /** The clip of the special he is in, or -1. */
    private static int strikesIn(AbstractClientPlayer player) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        return patch != null && patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof SpecialAnimation special ? special.getId() : -1;
    }

    /** He begins to use his energy for this. */
    static void begins(@Nullable Entity somebody, LiftedBlocks.Use use) {
        AbstractClientPlayer viewer = Minecraft.getInstance().player;
        if (viewer == null || !(somebody instanceof AbstractClientPlayer player)) {
            return;
        }
        Seen seen = SEEN.computeIfAbsent(player.getId(), id -> new Seen(player));
        long now = player.level().getGameTime();
        if (!EffectSwitches.AURA_IN_MOVES.isOn() || SorceryPlayers.view(player).inStance() || player.distanceToSqr(viewer) > FARTHEST * FARTHEST
                || now - seen.answered.getOrDefault(use, Long.MIN_VALUE / 2) < AT_MOST_EVERY) {
            return;
        }
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        LiftedBlocks blocks = patch == null ? null : new LiftedBlocks(player, patch, use, player == viewer);
        if (blocks != null && DrawnEffects.start(blocks, 0.0F)) {
            seen.answered.put(use, now);
            seen.shown.put(use, blocks);
        }
    }

    /** A blow of this one has met somebody. */
    static void hits(@Nullable Entity attacker) {
        Seen seen = attacker == null ? null : SEEN.get(attacker.getId());
        LiftedBlocks special = seen == null ? null : seen.shown.get(LiftedBlocks.Use.SPECIAL);
        if (special != null) {
            special.hits();
        }
    }

    /** The Focus is still on its way into the fists of this player: they do not burn yet. */
    static boolean keepsTheFireBack(AbstractClientPlayer player) {
        Seen seen = SEEN.get(player.getId());
        LiftedBlocks focus = seen == null ? null : seen.shown.get(LiftedBlocks.Use.FOCUS);
        return focus != null && focus.keepsTheFireBack();
    }

    /** The world is left. */
    static void forgetAll() {
        SEEN.clear();
    }
}
