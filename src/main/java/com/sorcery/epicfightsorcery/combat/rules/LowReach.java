package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * One place for every blow of the bare hands that asks a hit box: ordinary hits, counters and specials reach down to the floor
 * ({@link LowReachRules}), and no clip says anything about it. Epic Fight's boxes hang on the limbs and cannot be stretched downwards, so for the
 * one question "who is in the box?" the low bodies near him are as high as he is ({@code mixin/AttackPhaseMixin}). Everything after that
 * question, above all whether he can see whom he hits, asks the real bodies again.
 * <p>
 * The blows that find their enemy without a box ({@code combat/special/SpecialAims}) have always counted whoever is low.
 */
public final class LowReach {
    private LowReach() {}

    /** Further away no limb and no box of the mod reaches. */
    private static final double NEAR = 6.0;
    /** In a jump the floor is so far under him at most; higher up he hits what is as high as he is. */
    private static final double JUMP = 1.5;

    /** Server. Whom the box of this attack meets, asked with the low ones counted. @param found the question itself */
    public static <T> T counted(LivingEntityPatch<?> patch, AttackAnimation attack, Supplier<T> found) {
        if (!(patch.getOriginal() instanceof ServerPlayer player) || !EpicFightSorcery.MOD_ID.equals(attack.getRegistryName().getNamespace())) {
            return found.get();
        }
        Map<LivingEntity, AABB> bodies = new IdentityHashMap<>();
        try {
            double floor = player.onGround() ? player.getY() : FloorWave.floorUnder(player, player.position(), JUMP).map(Vec3::y).orElse(player.getY());
            double head = player.getY() + player.getBbHeight();
            List<LivingEntity> near = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(NEAR),
                other -> other != player && other.isAlive() && other.getBoundingBox().maxY < head);
            for (LivingEntity other : near) {
                AABB body = other.getBoundingBox();
                double top = LowReachRules.top(floor, head, SorceryConfig.STYLE.hitsDownTo.get(), body.minY, body.maxY, ceilingOver(other, body, head));
                if (top > body.maxY) {
                    bodies.put(other, body);
                    other.setBoundingBox(body.setMaxY(top));
                }
            }
            return found.get();
        } finally {
            bodies.forEach(LivingEntity::setBoundingBox);
        }
    }

    private static double ceilingOver(LivingEntity other, AABB body, double upTo) {
        Vec3 top = new Vec3(other.getX(), body.maxY, other.getZ());
        HitResult block = other.level().clip(new ClipContext(top, new Vec3(top.x, upTo, top.z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, other));
        return block.getType() == HitResult.Type.MISS ? Double.POSITIVE_INFINITY : block.getLocation().y;
    }
}
