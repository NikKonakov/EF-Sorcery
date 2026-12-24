package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.fx.SpecialFx;
import com.sorcery.epicfightsorcery.fx.SpecialFxPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import org.joml.Vector3f;

/**
 * Draws the moments the server tells about ({@code fx/SpecialFx}). The one place that decides what
 * they look like; until the author has picked real effects it uses vanilla particles.
 * <p>
 * Everything here runs on the game's main client thread. {@code dist = Dist.CLIENT} makes NeoForge
 * load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SpecialFxClient {

    /** Small violet dots: red, green and blue from 0 to 1, then the size. */
    private static final ParticleOptions VIOLET = new DustParticleOptions(new Vector3f(0.58F, 0.25F, 1.0F), 0.8F);

    public SpecialFxClient() {
        SpecialFx.onClient(SpecialFxClient::draw);
    }

    private static void draw(SpecialFxPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return; // The player is leaving the world.
        }
        switch (payload.moment()) {
            case FOCUS_FILLED -> sparksOnTheForearms(level, payload);
        }
    }

    /**
     * Violet sparks along both raised forearms, more of them for more energy. The arms of a clip are
     * not asked for: the point is the one all effects at the fists use, and the two arms are taken to
     * stand a little to the left and right of it.
     */
    private static void sparksOnTheForearms(ClientLevel level, SpecialFxPayload payload) {
        RandomSource random = RandomSource.create(payload.seed());
        int sparks = 6 + Math.round(14 * payload.strength());
        for (int i = 0; i < 2 * sparks; i++) {
            double side = i % 2 == 0 ? 1.0 : -1.0;
            double out = side * (0.12 + 0.12 * random.nextDouble());
            double x = payload.x() - payload.dirZ() * out;
            double y = payload.y() + 0.15 + 0.4 * random.nextDouble();
            double z = payload.z() + payload.dirX() * out;
            // On each arm every third one is vanilla's purple sparkle, which rises; the dots stay on the arm.
            level.addParticle(i / 2 % 3 == 0 ? ParticleTypes.WITCH : VIOLET, x, y, z,
                -payload.dirZ() * side * 0.3, 0.1, payload.dirX() * side * 0.3);
        }
    }
}
