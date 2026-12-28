package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryWeaponHits;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * How somebody vanishes, on the server: the Brawler out of a run ({@link VanishingForms.SprintsThrough}) and out of his stance
 * ({@link VanishingForms.AnswersAShot}), the Trickster with two daggers ({@code weapon/RushBehind}) and in the Zone ({@link ZoneShadow}, who has a way of his own). For a tenth of a second nobody sees or hits him, and he comes out behind an enemy. Where that can be is asked
 * here. What the player's own view does meanwhile is in {@code client/VanishView}.
 */
public final class Vanishing {
    private Vanishing() {}

    /** Seconds for which he is gone. */
    public static final float IS_GONE_FOR = 0.100F;
    /** In the clip after it: so long the others see nothing of him yet. */
    private static final float ARRIVES = 0.130F;
    /** For so long whom he is after can do nothing: until the uppercut or the lunge reaches him, and a little longer. */
    private static final float HOLDS_HIM = 0.60F;

    /** He looks for the way in steps of this many blocks. */
    private static final double STEP = 0.5;
    private static final double CLIMBS = 1.0;
    /** A drop deeper than this ends the way, and he stops a block before it. */
    private static final double DROP = 3.0;
    /** Blocks to each side of his body in which somebody is on the way. */
    private static final double BESIDE_HIM = 0.5;

    /** Is this player gone right now? The clients do not draw him then. */
    public static boolean isGone(LivingEntityPatch<?> patch) {
        return SpecialMoves.isPlaying(patch, SorcerySpecials.SPRINT_GONE.registryName().toString())
            || SpecialMoves.isPlaying(patch, SorceryWeaponHits.DAGGERS_GONE.registryName().toString()) || ZoneShadow.isGone(patch);
    }

    /** Client. Has he only just come out? For everybody but himself he still glides to the new place in that moment, and that is not to be seen. */
    public static boolean isStillOnHisWay(LivingEntityPatch<?> patch) {
        return (isBehindTheEnemy(patch) || SpecialMoves.isPlaying(patch, SorcerySpecials.ZONE_SHADOW_BLOW.registryName().toString())) && patch.getAnimator().getPlayerFor(null).getElapsedTime() < ARRIVES;
    }

    /** Has he come out behind the enemy? Then the player's view turns to that one. */
    public static boolean isBehindTheEnemy(LivingEntityPatch<?> patch) {
        return SpecialMoves.isPlaying(patch, SorcerySpecials.SPRINT_BEHIND.registryName().toString())
            || SpecialMoves.isPlaying(patch, SorcerySpecials.COUNTER_LUNGE.registryName().toString())
            || SpecialMoves.isPlaying(patch, SorcerySpecials.COUNTER_BEHIND_HOOK.registryName().toString())
            || isBehindWithDaggers(patch);
    }

    /** Is it the Trickster with his two daggers who has come out there? Whether the view turns then is a setting of its own. */
    public static boolean isBehindWithDaggers(LivingEntityPatch<?> patch) {
        return SpecialMoves.isPlaying(patch, SorceryWeaponHits.DAGGERS_BEHIND.registryName().toString());
    }

    /** The rush of the two daggers costs no cursed energy, so it shows nothing violet. */
    public static boolean isWithoutEnergy(LivingEntityPatch<?> patch) {
        return SpecialMoves.isPlaying(patch, SorceryWeaponHits.DAGGERS_GONE.registryName().toString()) || isBehindWithDaggers(patch);
    }

    static boolean isThere(ServerPlayer player, @Nullable LivingEntity enemy) {
        return enemy != null && enemy.isAlive() && enemy.level() == player.level();
    }

    /**
     * He is taken to this place at once, and is not drawn until everybody's picture of him has got there as well. The clip in which he is gone is played by
     * whoever calls this.
     */
    public static void takesHimTo(ServerPlayer player, LivingEntity enemy, Vec3 place) {
        HoldStun.halfABlow(player, enemy, HOLDS_HIM);
        Stuns.staggerNear(enemy, HOLDS_HIM);
        player.setPos(place);
        // Where he looks stays with his own mouse: only the place is sent.
        player.connection.teleport(place.x, place.y, place.z, player.getYRot(), player.getXRot(), RelativeMovement.ROTATION);
        // The others hear of it in the next tick and not in the one after it, so his picture is there when he is seen again.
        player.hasImpulse = true;
        player.resetFallDistance();
    }

    // =====================================================================
    // The way
    // =====================================================================

    /** How far he can go, and who is the first enemy on it. */
    record Way(Vec3 end, @Nullable LivingEntity enemy) {}

    /**
     * Straight ahead over the floor, up and down steps of a block. A wall ends the way, and so does a drop, water or lava. Somebody is on it
     * when his body is at most half a block beside the player's own.
     */
    static Way lookAhead(ServerPlayer player, float yaw, double blocks) {
        Vec3 step = SpecialPaths.ahead(yaw).scale(STEP);
        Vec3 here = player.position();
        Vec3 before = here;
        for (double gone = STEP; gone <= blocks + 0.001; gone += STEP) {
            Vec3 next = standsAt(player, here.add(step), CLIMBS, DROP).orElse(null);
            if (next == null) {
                return new Way(isFreeAt(player, here.add(step)) ? before : here, null);
            }
            Optional<LivingEntity> met = player.level().getEntitiesOfClass(LivingEntity.class,
                    bodyAt(player, next).inflate(BESIDE_HIM, 0.3, BESIDE_HIM), other -> other != player && isMeant(player, other)).stream()
                .min(Comparator.comparingDouble(other -> other.distanceToSqr(player)));
            if (met.isPresent()) {
                return new Way(here, met.get());
            }
            before = here;
            here = next;
        }
        return new Way(here, null);
    }

    /** Monsters, whoever is after him, and players he may hurt. Villagers, pets and cattle he runs past. */
    static boolean isMeant(ServerPlayer player, LivingEntity other) {
        return other.isAlive() && other.isPickable() && (FloorWave.isEnemyOf(player, other) || other instanceof Player enemy && !enemy.isCreative() && player.canHarmPlayer(enemy));
    }

    /** Behind the enemy, as he runs; when there is no room or no floor, beside him, and at last in front of him. */
    static Optional<Vec3> placeAt(ServerPlayer player, LivingEntity enemy, float yaw) {
        return placeAt(player, enemy, yaw, VanishRules.FROM_THE_ENEMY);
    }

    /** The same so many blocks from the middle of an enemy as wide as a player. */
    public static Optional<Vec3> placeAt(ServerPlayer player, LivingEntity enemy, float yaw, double blocks) {
        double away = VanishRules.fromTheMiddle(blocks, enemy.getBbWidth());
        return VanishRules.PLACES_ROUND_HIM.stream().map(degrees -> enemy.position().add(SpecialPaths.ahead(yaw + degrees).scale(away)))
            .flatMap(place -> standsAt(player, place, CLIMBS, CLIMBS).stream()).filter(place -> nothingBetween(enemy, place)).findFirst();
    }

    /**
     * To strike whoever shot: far enough behind him, or as far as there is room, else beside him. The step is over free floor.
     *
     * @param places {@link VanishRules#PLACES_FOR_A_LUNGE} or {@link VanishRules#PLACES_FOR_A_HOOK}
     */
    static Optional<Vec3> placeToStrikeFrom(List<VanishRules.Place> places, ServerPlayer player, LivingEntity enemy) {
        float yaw = SpecialPaths.yawTo(player, enemy);
        return places.stream().map(place -> enemy.position().add(SpecialPaths.ahead(yaw + place.degrees())
                .scale(VanishRules.fromTheMiddle(place.blocks(), enemy.getBbWidth()))))
            .flatMap(place -> standsAt(player, place, CLIMBS, CLIMBS).stream()).filter(place -> nothingBetween(enemy, place)).findFirst();
    }

    static boolean nothingBetween(LivingEntity enemy, Vec3 place) {
        return enemy.level().clip(new ClipContext(enemy.getEyePosition(), place.add(0.0, enemy.getEyeHeight(), 0.0), ClipContext.Block.COLLIDER,
            ClipContext.Fluid.NONE, enemy)).getType() == HitResult.Type.MISS;
    }

    /** The floor at this place with room for his body on it, and no water or lava. Empty when there is none. */
    private static Optional<Vec3> standsAt(ServerPlayer player, Vec3 place, double up, double down) {
        return FloorWave.floorUnder(player, place, down)
            .filter(floor -> isFreeAt(player, floor))
            .or(() -> FloorWave.floorUnder(player, place.add(0.0, up, 0.0), up).filter(floor -> isFreeAt(player, floor)))
            .filter(floor -> player.level().getFluidState(BlockPos.containing(floor.add(0.0, 0.1, 0.0))).isEmpty());
    }

    private static boolean isFreeAt(ServerPlayer player, Vec3 place) {
        return player.level().noCollision(player, bodyAt(player, place).deflate(0.001));
    }

    private static AABB bodyAt(ServerPlayer player, Vec3 place) {
        return player.getDimensions(player.getPose()).makeBoundingBox(place);
    }
}
