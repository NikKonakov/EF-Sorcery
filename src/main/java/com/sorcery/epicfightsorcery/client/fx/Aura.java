package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Round whom the aura of cursed energy is seen: everybody who winds up his stance ({@code SorceryView.inStance}). Whoever comes
 * into view in the middle of it is seen with it too. When the stance is complete the server says so, and all of it runs into
 * his fists. What it looks like is {@link WeightlessAura}.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class Aura {

    /** Nobody further away than this many blocks has one. */
    private static final double FARTHEST = 48.0;
    /** Beyond this distance, and for the others in a crowd, fewer blocks are enough. */
    private static final double NEAR = 16.0;
    /** So many auras are drawn in full at once. */
    private static final int IN_FULL = 3;

    /** The auras that are seen now, by the player's network id. */
    private static final Map<Integer, WeightlessAura> SEEN = new HashMap<>();

    public Aura() {
        NeoForge.EVENT_BUS.addListener(Aura::onClientTick);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            SEEN.clear();
            return;
        }
        SEEN.values().removeIf(WeightlessAura::isGone);
        for (AbstractClientPlayer player : level.players()) {
            double distance = player.distanceToSqr(minecraft.player);
            if (!isOn(player) || SEEN.containsKey(player.getId()) || distance > FARTHEST * FARTHEST) {
                continue;
            }
            WeightlessAura aura = new WeightlessAura(player, distance < NEAR * NEAR && SEEN.size() < IN_FULL);
            if (DrawnEffects.start(aura, 0.0F)) {
                SEEN.put(player.getId(), aura);
            }
        }
    }

    static boolean isOn(AbstractClientPlayer player) {
        return !player.isRemoved() && player.isAlive() && player.level() == Minecraft.getInstance().level
            && SorceryPlayers.view(player).inStance() && EffectSwitches.AURA.isOn();
    }

    /** The stance of this player is complete. */
    static void gathers(int playerId) {
        WeightlessAura aura = SEEN.get(playerId);
        if (aura != null) {
            aura.gather();
        }
    }
}
