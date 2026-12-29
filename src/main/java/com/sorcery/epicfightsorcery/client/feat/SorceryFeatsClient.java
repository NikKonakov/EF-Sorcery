package com.sorcery.epicfightsorcery.client.feat;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.progress.feat.FeatNetwork;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/**
 * Client-only entry point for feats: it tells the "feat earned" packet to show a toast.
 * <p>
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client, after the
 * main {@link EpicFightSorcery} class. A dedicated server never sees it or {@link FeatToast}.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorceryFeatsClient {

    public SorceryFeatsClient() {
        FeatNetwork.setClientAnnouncer(FeatToast::show);
    }
}
