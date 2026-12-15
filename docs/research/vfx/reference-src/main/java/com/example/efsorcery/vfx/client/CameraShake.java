package com.example.efsorcery.vfx.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * "Trauma" camera shake: add trauma on impact, it decays every tick,
 * and the shake strength is trauma squared, so small hits barely move the camera.
 * Respects the vanilla accessibility slider "Distortion Effects".
 */
public final class CameraShake {
    private static float trauma;
    private static float roll; // one-off tilt that springs back, used for the victim's Black Flash

    private CameraShake() {}

    public static void add(float amount) {
        trauma = Math.min(1.0F, trauma + amount);
    }

    /** A single sideways tilt in degrees that eases back to level over about half a second. */
    public static void kick(float degrees) {
        roll = degrees;
    }

    static void tick() {
        trauma = Math.max(0.0F, trauma - 0.06F);
        roll *= 0.7F;
        if (Math.abs(roll) < 0.05F) roll = 0.0F;
    }

    static void clear() {
        trauma = 0.0F;
        roll = 0.0F;
    }

    static void apply(ViewportEvent.ComputeCameraAngles event) {
        if (trauma <= 0.0F && roll == 0.0F) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float scale = mc.options.screenEffectScale().get().floatValue();
        if (scale <= 0.0F) return;
        event.setRoll(event.getRoll() + roll * scale);
        if (trauma <= 0.0F) return;

        float shake = trauma * trauma * scale;
        double t = (mc.level.getGameTime() + event.getPartialTick()) * 1.9;
        // Three cheap pseudo-noise waves with different frequencies.
        float yaw = (float) (Math.sin(t * 1.0) + Math.sin(t * 2.3 + 1.7) * 0.5);
        float pitch = (float) (Math.sin(t * 1.3 + 4.1) + Math.sin(t * 2.9) * 0.5);
        float roll = (float) (Math.sin(t * 0.7 + 2.2));

        event.setYaw(event.getYaw() + yaw * 3.0F * shake);
        event.setPitch(event.getPitch() + pitch * 3.0F * shake);
        event.setRoll(event.getRoll() + roll * 4.0F * shake);
    }

    /** Shake that falls off with distance from the event. 0 beyond maxDistance. */
    public static void addAt(double distance, float amount, double maxDistance) {
        if (distance >= maxDistance) return;
        add(amount * (float) Mth.clamp(1.0 - distance / maxDistance, 0.0, 1.0));
    }
}
