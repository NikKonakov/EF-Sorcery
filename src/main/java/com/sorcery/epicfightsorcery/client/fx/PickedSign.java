package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.special.ZoneShadow;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Whom the Trickster has picked in the Zone ({@link ZoneShadow}): a small black triangle with a red edge over that one's head, from the pick until the fist lands. Only
 * the player himself sees it. Far away it gets no smaller in the picture.
 */
final class PickedSign implements DrawnEffect {

    private static final double OVER_THE_HEAD = 0.12;
    private static final double COMES = 0.12;
    /** Half as wide, in blocks; and at least so much of the distance to the camera. */
    private static final double HALF_WIDE = 0.14;
    private static final double LEAST = 0.014;
    /** How high it is, how wide its edge, and where the black one begins, all as parts of half the width. */
    private static final double HIGH = 1.55;
    private static final double INNER = 0.62;
    private static final double INNER_TOP = 0.20;
    private static final double NEARER = 0.01;

    @Nullable private static PickedSign seen;

    private final LivingEntity enemy;

    private PickedSign(LivingEntity enemy) {
        this.enemy = enemy;
    }

    static void onClientTick() {
        LivingEntity enemy = picked();
        if (enemy != null && (seen == null || seen.enemy != enemy)) {
            PickedSign sign = new PickedSign(enemy);
            if (DrawnEffects.start(sign, 0.0F)) {
                seen = sign;
            }
        }
    }

    /** The world is left. */
    static void forgetAll() {
        seen = null;
    }

    @Nullable
    private static LivingEntity picked() {
        LocalPlayer player = Minecraft.getInstance().player;
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        return player == null || patch == null || patch.getOriginal() != player || !EffectSwitches.PICKED.isOn() || ZoneShadow.hasStruck(patch) ? null : ZoneShadow.picked(patch);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (seen != this || picked() != enemy || !DrawnEffects.isThere(enemy)) {
            seen = seen == this ? null : seen;
            return false;
        }
        Vec3 head = enemy.getPosition(partialTick).add(0.0, enemy.getBbHeight() + OVER_THE_HEAD, 0.0);
        // It drops onto him from a little higher up.
        double comes = Math.min(1.0, seconds / COMES);
        double half = Math.max(HALF_WIDE, LEAST * brush.distanceTo(head)) * (2.0 - comes);
        Vec3 up = new Vec3(0.0, half * HIGH, 0.0);
        Vec3 top = head.add(up);
        brush.strip(List.of(top, head), new double[] {2.0 * half, 0.0}, EffectColors.BLACK_FLASH.at(2), 0.0);
        Vec3 innerTop = top.subtract(up.scale(INNER_TOP));
        brush.strip(List.of(innerTop, innerTop.subtract(up.scale(INNER))), new double[] {2.0 * half * INNER, 0.0}, EffectColors.BLACK_FLASH.at(0), NEARER);
        return true;
    }
}
