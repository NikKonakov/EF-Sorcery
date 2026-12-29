package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * One strong blow of each style ({@link FrameBlow}) shows a hard picture for an instant as it lands: the two fighters in ink on paper, in the tones of
 * the style, with a jagged edge round the place of the blow. The rest of the screen stays as it is, so it is much weaker than a Black Flash
 * ({@link BlackFlashView}), whose picture fills the screen.
 * <p>
 * Only the two fighters see it. The game's setting against lightning flashes takes it away.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class ImpactFrame {

    /** @param from in the seconds of {@link BlackFlashView#now} */
    private record Shown(FrameBlow blow, Entity attacker, Entity target, Vec3 place, double from) {}

    @Nullable private static ShaderInstance shader;
    private static boolean hasDrawn;
    @Nullable private static Shown shown;

    public ImpactFrame(IEventBus modBus) {
        modBus.addListener((RegisterShadersEvent event) -> PictureShader.register(event, "impact_frame", loaded -> {
            shader = loaded;
            hasDrawn = false;
        }));
        // Before the effects of this mod, as the dark picture of a Black Flash: the picture of the hit stands on it in its own colours.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, ImpactFrame::onRenderLevel);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            shown = null;
            hasDrawn = false;
        });
    }

    /** This blow, which is no Black Flash, has landed. Nothing happens when it has no such picture. */
    static void begins(SpecialHit hit, Entity attacker, Entity target, Vec3 place, float partialTick) {
        Entity viewer = Minecraft.getInstance().player;
        if (EffectSwitches.IMPACT_FRAMES.isOn() && BlackFlashView.showsHardPictures() && !BlackFlashView.isGrey() && (viewer == attacker || viewer == target)) {
            FrameBlow.of(hit).ifPresent(blow -> shown = new Shown(blow, attacker, target, place, BlackFlashView.now(partialTick)));
        }
    }

    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || shader == null) {
            return;
        }
        if (!hasDrawn) {
            // A graphics card may prepare a shader only when something is first drawn with it, and the game stands still for that long: see BlackFlashView.
            BlackFlashView.nobodyIn(shader);
            shader.safeGetUniform("Reach").set(0.0F);
            PictureShader.change(shader, true);
            hasDrawn = true;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (shown == null || shown.target().level() != Minecraft.getInstance().level || BlackFlashView.now(partialTick) - shown.from() >= FrameBlow.LASTS) {
            shown = null;
            return;
        }
        double before = BlackFlashView.placeOf(shader, event, partialTick, shown.attacker(), shown.target(), shown.place());
        if (before <= 0.0) {
            return; // It is behind the eyes.
        }
        shader.safeGetUniform("Reach").set((float) FrameBlow.reach(before, event.getProjectionMatrix().m11()));
        shader.safeGetUniform("Luck").set((float) (shown.from() * 20.0 % 64.0));
        tone("Paper", shown.blow().paper());
        tone("Ink", shown.blow().ink());
        PictureShader.change(shader, true);
    }

    private static void tone(String name, int color) {
        BlackFlashView.set(shader.safeGetUniform(name), (color >> 16 & 0xFF) / 255.0, (color >> 8 & 0xFF) / 255.0, (color & 0xFF) / 255.0);
    }
}
