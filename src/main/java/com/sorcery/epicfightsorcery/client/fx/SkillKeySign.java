package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.data.EnergyShown;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The skill key is on and his bar holds the price of a skill: both forearms are violet and small blocks rise from them. While the
 * Focus burns on his fists as well, the skin stays blue and only the blocks are violet, so that both can be read.
 */
final class SkillKeySign implements DrawnEffect {

    private static final double FARTHEST = 48.0;
    private static final double COMES = 0.12;
    private static final double GOES = 0.10;
    private static final int PICTURES_A_SECOND = 20;
    private static final int BLOCKS_AN_ARM = 5;
    /** So many times a second a block runs from the elbow to the fist. */
    private static final double RUNS = 1.6;
    private static final double BLOCK = 0.055;
    /** From the middle of the forearm. */
    private static final double BESIDE = 0.17;
    private static final double SMALLER_IN_FIRST_PERSON = 0.6;

    /** Who has the sign now, by network id. */
    private static final Set<Integer> SEEN = new HashSet<>();

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    private double strength;
    private float last;

    private SkillKeySign(AbstractClientPlayer player, LivingEntityPatch<?> patch) {
        this.player = player;
        this.patch = patch;
    }

    static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            SEEN.clear();
            return;
        }
        for (AbstractClientPlayer player : level.players()) {
            if (!isOn(player) || SEEN.contains(player.getId()) || player.distanceToSqr(minecraft.player) > FARTHEST * FARTHEST) {
                continue;
            }
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
            if (patch != null && DrawnEffects.start(new SkillKeySign(player, patch), 0.0F)) {
                SEEN.add(player.getId());
            }
        }
    }

    private static boolean isOn(AbstractClientPlayer player) {
        return EffectSwitches.SKILL_KEY.isOn() && SorceryPlayers.view(player).skillKey();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        boolean there = DrawnEffects.isThere(player);
        strength = Mth.clamp(strength + (there && isOn(player) ? passed / COMES : -passed / GOES), 0.0, 1.0);
        if (!there || strength <= 0.0 && !isOn(player)) {
            SEEN.remove(player.getId());
            return false;
        }
        if (VanishView.isUnseen(patch) || BlackFlashView.hidesEnergy(player, partialTick)) {
            return true;
        }
        Pose pose = patch.getAnimator().getPose(partialTick);
        boolean ownEyes = LimbPlace.isHisOwnView(player);
        boolean focusBurns = EffectSwitches.FIRE.isOn() && SorceryPlayers.view(player).energy() != EnergyShown.NONE;
        for (Limb arm : Limb.FISTS) {
            if (!ownEyes && !focusBurns) {
                LimbCoat.draw(brush, patch, pose, arm.lower(), arm.length(), true, (int) (seconds * PICTURES_A_SECOND), strength, partialTick);
            }
            for (int i = 0; i < BLOCKS_AN_ARM; i++) {
                double runs = seconds * RUNS + (double) i / BLOCKS_AN_ARM;
                double way = runs % 1.0;
                double angle = i * 2.4 + 1.1 * (int) runs;
                double size = BLOCK * strength * Math.min(1.0, way * 5.0) * Math.min(1.0, (1.0 - way) * 3.0) * (ownEyes ? SMALLER_IN_FIRST_PERSON : 1.0);
                if (size > 0.006) {
                    Vec3 place = LimbPlace.seen(patch, pose, arm.lower(), new Vec3(BESIDE * Math.cos(angle), 0.02 + 0.30 * way, BESIDE * Math.sin(angle)), partialTick);
                    brush.block(place.add(0.0, 0.10 * way * way, 0.0), size, new Quaternionf().rotationXYZ(seconds * 5.0F + i, i, 0.0F), EffectColors.CURSED_ENERGY);
                }
            }
        }
        return true;
    }
}
