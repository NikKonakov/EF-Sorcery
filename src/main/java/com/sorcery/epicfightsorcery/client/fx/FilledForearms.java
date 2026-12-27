package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A parry has moved cursed energy into the Focus: small violet blocks rise from both raised forearms, more of them for more energy.
 * They are the blocks of the skill key ({@link SkillKeySign}), but they come once and are gone.
 */
final class FilledForearms implements DrawnEffect {

    private static final int FEWEST = 3;
    private static final int MORE_WHEN_FULL = 7;
    private static final double LASTS = 0.40;
    private static final double LATEST = 0.12;
    private static final double RISES = 0.38;
    private static final double BESIDE = 0.17;
    private static final double SMALLER_IN_FIRST_PERSON = 0.6;

    /**
     * One block.
     *
     * @param along the forearm: 0 at the elbow, 1 at the knuckles
     * @param angle round the forearm
     * @param late  seconds after the parry
     */
    private record Rising(Limb arm, double along, double angle, double late, double size) {}

    private final LivingEntity player;
    private final LivingEntityPatch<?> patch;
    private final List<Rising> blocks = new ArrayList<>();

    private FilledForearms(LivingEntityPatch<?> patch, float strength, RandomSource random) {
        this.player = patch.getOriginal();
        this.patch = patch;
        for (int i = FlyingPiece.asMany(FEWEST + Math.round(MORE_WHEN_FULL * strength)); i > 0; i--) {
            for (Limb arm : Limb.FISTS) {
                blocks.add(new Rising(arm, 0.1 + 0.9 * random.nextDouble(), i * 2.4, LATEST * random.nextDouble(), 0.05 + 0.035 * random.nextDouble()));
            }
        }
    }

    /** At this player, or at nobody when the client does not know him any more. */
    static void at(@Nullable Entity player, float strength, int seed) {
        LivingEntityPatch<?> patch = player == null || !EffectSwitches.AURA_IN_MOVES.isOn() ? null : EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        if (patch != null) {
            DrawnEffects.start(new FilledForearms(patch, strength, RandomSource.create(seed)), 0.0F);
        }
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (!DrawnEffects.isThere(player) || seconds >= LASTS + LATEST) {
            return false;
        }
        if (VanishView.isUnseen(patch) || BlackFlashView.hidesEnergy(player, partialTick)) {
            return true;
        }
        Pose pose = patch.getAnimator().getPose(partialTick);
        double large = LimbPlace.isHisOwnView(player) ? SMALLER_IN_FIRST_PERSON : 1.0;
        for (Rising block : blocks) {
            double age = (seconds - block.late()) / LASTS;
            if (age <= 0.0 || age >= 1.0) {
                continue;
            }
            Vec3 beside = new Vec3(BESIDE * Math.cos(block.angle()), RISES * age, BESIDE * Math.sin(block.angle()));
            double size = block.size() * large * Mth.clamp(age * 6.0, 0.0, 1.0) * Math.min(1.0, (1.0 - age) * 2.0);
            brush.block(block.arm().at(patch, pose, block.along(), partialTick).add(beside), size,
                new Quaternionf().rotationXYZ(seconds * 5.0F + (float) block.angle(), (float) block.angle(), 0.0F), EffectColors.CURSED_ENERGY);
        }
        return true;
    }
}
