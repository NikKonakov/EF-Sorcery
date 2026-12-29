package com.sorcery.epicfightsorcery.client.fx;

import javax.annotation.Nullable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A blow that he has parried, with no cursed energy: a small gold star where the arm met it, and a gold blade the way the arm leads it off.
 * One that goes past him has the star beside him, where he stood, and sparks that fly on.
 */
final class ParriedBlow implements DrawnEffect {

    private static final double LASTS = 0.45;
    /** In this time the clip of the parry has reached this client, and with it which arm it is. */
    private static final double ARM_IS_KNOWN = 0.05;
    private static final double HIS_BODY = 0.4;
    private static final double BESIDE_HIM = 0.5;
    /** How high it goes past him, as a share of his height. */
    private static final double SLIPS_PAST_AT = 0.7;

    private final LivingEntity player;
    private final LivingEntityPatch<?> patch;
    private final Vec3 ahead;
    private final RandomSource random;
    private final boolean slipsPast;
    /** 1 = his right arm, -1 = the left one. */
    private int side;
    private boolean arrived;
    @Nullable private GuardPieces.Lead lead;
    private Vec3 from = Vec3.ZERO;

    static void at(@Nullable Entity player, @Nullable Entity attacker, boolean slipsPast, int seed) {
        LivingEntityPatch<?> patch = player == null || !EffectSwitches.PLAIN_PARRY.isOn() ? null : EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        if (patch != null) {
            DrawnEffects.start(new ParriedBlow(patch, attacker, slipsPast, RandomSource.create(seed)), 0.0F);
        }
    }

    private ParriedBlow(LivingEntityPatch<?> patch, @Nullable Entity attacker, boolean slipsPast, RandomSource random) {
        this.player = patch.getOriginal();
        this.patch = patch;
        this.ahead = BlockedBlow.towards(player, attacker);
        this.random = random;
        this.slipsPast = slipsPast;
        if (slipsPast) {
            this.arrived = true;
            this.from = player.position().add(ahead.scale(0.3)).add(0.0, SLIPS_PAST_AT * player.getBbHeight(), 0.0);
            this.lead = new GuardPieces.Lead(ahead.scale(-1.0), 0.0, 0.0, 0.1, 9, 5.0, 0.35, random);
        }
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (!DrawnEffects.isThere(player) || seconds >= LASTS) {
            return false;
        }
        if (!arrived) {
            String clip = patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName().getPath();
            side = clip.endsWith("_l") ? -1 : 1;
            // From far he waves it aside, or knocks it away.
            arrived = clip.contains("parry") || clip.contains("wave") || clip.contains("knock") || seconds >= ARM_IS_KNOWN;
            Pose pose = patch.getAnimator().getPose(partialTick);
            Vec3 fist = LimbPlace.seen(patch, pose, side > 0 ? "Hand_R" : "Hand_L", new Vec3(0.0, LimbPlace.FIST, 0.0), partialTick);
            Vec3 aside = GuardPieces.toTheRight(ahead).scale(side);
            Vec3 met = fist.add(aside.scale(0.10)).add(ahead.scale(0.10)).add(0.0, 0.13, 0.0);
            Vec3 middle = player.getPosition(partialTick).add(0.0, player.getBbHeight() * 0.6, 0.0);
            boolean isHidden = !LimbPlace.isHisOwnView(player) && brush.isBefore(middle, met, HIS_BODY);
            from = isHidden ? met.add(aside.scale(BESIDE_HIM)) : met;
            lead = lead == null || arrived ? new GuardPieces.Lead(aside.scale(0.95).add(ahead.scale(0.10)).add(0.0, -0.16, 0.0).normalize(), 1.12, 0.155, 0.22, 16, 6.5, 0.5, random) : lead;
        }
        GuardPieces.star(brush, from, slipsPast ? 0.20 : 0.30, slipsPast ? GuardPieces.STAR_BESIDE : GuardPieces.STAR, seconds);
        lead.draw(brush, from, seconds);
        return true;
    }
}
