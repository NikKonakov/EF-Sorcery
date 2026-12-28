package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.JumpShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.sound.BlowSounds;
import com.sorcery.epicfightsorcery.energy.skills.JumpAtEnemyRules.Flight;
import com.sorcery.epicfightsorcery.energy.skills.JumpAtEnemyRules.Place;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.damagesource.StunType;

/**
 * The {@link CursedJump} at an enemy who stands higher (the author, Dec 27: it "does the same work as the front dash", with a small attack ahead, and it has to show
 * whether he only jumps or jumps at the enemy). While he charges, the one nearest to the crosshair is meant, if this charge lifts him so high; he lets go, flies there
 * and strikes once. Whoever looks away or lets go before the charge is enough only jumps.
 * <p>
 * It closes the way up to somebody and nothing more: the blow is worth one plain punch, a guard stops it, it takes no Focus and is no Black Flash, and there are no
 * pushes off the air after it. He flies to the place where the enemy stood as his feet left the ground, so whoever walks on in time is missed.
 */
public final class JumpAtEnemy {
    private JumpAtEnemy() {}

    /** The type of its damage. Public for the GameTests. */
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "cursed_jump"));

    private static final TriedForm FORM = new TriedForm(() -> SorceryConfig.ENERGY_SKILLS.jumpAtEnemyOn.get());

    /** He comes down so far in front of the enemy's body, in blocks: his fist reaches it from there. */
    private static final double STANDS_OFF = 0.8;
    private static final double FIST_REACHES = 1.4;
    /** The fist meets nobody whose feet are so much higher or lower than his own. */
    private static final double SAME_HEIGHT = 1.2;
    /** Whom he has once he does not lose by a small turn of the head: the angle is so many times as wide for him. */
    private static final double KEEPS_HIM = 1.5;
    /** Ticks from the start of the blow to its fist, with those in which the body goes over into it. */
    private static final int BLOW_LEADS = Math.round((CursedJumpAnimation.GOES_OVER + CursedJumpAnimation.FIST_MEETS) * 20.0F);
    /** What the blocks he brushes past take from the room he needs. */
    private static final double BRUSHES = 1.0E-3;
    /** Where the enemy stood at an edge there is no floor in front of him: the blow carries him on, in blocks a tick. */
    private static final double GOES_ON = 0.3;
    private static final double NO_FLOOR_FROM = 0.7;

    /** Server. Is it switched on for him? */
    public static boolean isOn(ServerPlayer player) {
        return FORM.isOn(player);
    }

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isTurnedForTest(ServerPlayer player) {
        return FORM.isTurned(player);
    }

    public static void turnForTest(ServerPlayer player) {
        FORM.turn(player);
    }

    // =====================================================================
    // Whom he means
    // =====================================================================

    /**
     * Server, in each tick of the charge: turns his body to the enemy he would jump at now, or back.
     *
     * @param highest how high the jump goes if he lets go now, in blocks
     * @param charged seconds of the charge until now
     */
    static void looksForOne(ServerPlayerPatch patch, CursedJumpState state, double highest, float charged) {
        int now = whom(patch.getOriginal(), highest, state);
        if (now == state.aimsAt()) {
            return;
        }
        boolean turns = now == JumpShown.NOBODY || state.aimsAt() == JumpShown.NOBODY;
        state.aimsAt(now, turns ? charged : state.chargedBefore());
        if (turns) {
            patch.playAnimationSynchronized(now == JumpShown.NOBODY ? SorceryBodyClips.JUMP_CHARGE_ON : SorceryBodyClips.JUMP_CHARGE_AIMED, 0.0F);
        }
    }

    /** The last look, as he lets go: he may have charged on for a moment since the one before, or have looked away. */
    static void isDecided(ServerPlayer player, CursedJumpState state, double highest) {
        state.aimsAt(whom(player, highest, state), state.chargedBefore());
    }

    private static int whom(ServerPlayer player, double highest, CursedJumpState state) {
        return whom(player, highest, state.aimsAt()).map(LivingEntity::getId).orElse(JumpShown.NOBODY);
    }

    /**
     * Server. The enemy he would jump at now. Public for the GameTests.
     *
     * @param before the id of the one he had, who is kept a little longer
     */
    public static Optional<LivingEntity> whom(ServerPlayer player, double highest, int before) {
        if (!isOn(player)) {
            return Optional.empty();
        }
        double blocks = SorceryConfig.ENERGY_SKILLS.jumpAtEnemyBlocks.get();
        AABB above = player.getBoundingBox().inflate(blocks + 1.0, 0.0, blocks + 1.0).expandTowards(0.0, highest, 0.0);
        return player.level().getEntitiesOfClass(LivingEntity.class, above, other -> mayBeMeant(player, other, highest, blocks, other.getId() == before))
            .stream().max(Comparator.comparingDouble(other -> cosine(player, other)))
            .filter(other -> way(player, other, highest).isPresent());
    }

    private static boolean mayBeMeant(ServerPlayer player, LivingEntity other, double highest, double blocks, boolean isTheOneBefore) {
        double higher = other.getY() - player.getY();
        return other.isAlive() && BlowTargets.isMeant(player, other)
            && higher >= SorceryConfig.ENERGY_SKILLS.jumpAtEnemyHigherBy.get() && higher <= highest
            && other.position().subtract(player.position()).horizontalDistance() <= blocks
            && JumpAtEnemyRules.isLookedAt(cosine(player, other), SorceryConfig.ENERGY_SKILLS.jumpAtEnemyDegrees.get() * (isTheOneBefore ? KEEPS_HIM : 1.0))
            // An aim at somebody unseen would give him away.
            && !other.isInvisibleTo(player) && player.hasLineOfSight(other);
    }

    private static double cosine(ServerPlayer player, LivingEntity other) {
        return player.getLookAngle().dot(other.getBoundingBox().getCenter().subtract(player.getEyePosition()).normalize());
    }

    // =====================================================================
    // The flight
    // =====================================================================

    /** The flattest way through the air to him on which nothing stands. */
    private static Optional<Flight> way(ServerPlayer player, LivingEntity enemy, double highest) {
        Vec3 to = enemy.position().subtract(player.position());
        double away = Math.max(0.0, to.horizontalDistance() - enemy.getBbWidth() / 2.0 - STANDS_OFF);
        Vec3 ahead = to.multiply(1.0, 0.0, 1.0).normalize();
        double floor = floorUnder(player);
        return JumpAtEnemyRules.flights(away, to.y, highest, floor).stream().filter(flight -> isFree(player, flight, ahead, floor)).findFirst();
    }

    private static double floorUnder(ServerPlayer player) {
        BlockPos under = player.getOnPos();
        return player.level().getBlockState(under).getFriction(player.level(), under, player);
    }

    private static boolean isFree(ServerPlayer player, Flight flight, Vec3 ahead, double floor) {
        // He charges in a crouch of the clip only, so he is as tall as ever.
        AABB stands = player.getBoundingBox().deflate(BRUSHES);
        AABB before = stands;
        for (int tick = 1; tick <= flight.ticks(); tick++) {
            Place place = JumpAtEnemyRules.after(flight, tick, floor);
            AABB now = stands.move(ahead.x * place.ahead(), place.up(), ahead.z * place.ahead());
            // The game moves a body up first and then ahead, so the corner between the two has to be free too.
            if (!player.level().noCollision(player, now) || !player.level().noCollision(player, before.move(0.0, now.minY - before.minY, 0.0))) {
                return false;
            }
            before = now;
        }
        return true;
    }

    /**
     * Server. His feet leave the ground: the speed that takes him to the enemy he means, or nothing when that one is gone or the way is not free any more.
     */
    static Optional<Vec3> leaves(ServerPlayerPatch patch, CursedJumpState state, double highest) {
        ServerPlayer player = patch.getOriginal();
        Optional<LivingEntity> enemy = enemy(player, state).filter(other -> other.getY() - player.getY() <= highest);
        Optional<Flight> way = enemy.flatMap(other -> way(player, other, highest));
        if (way.isEmpty()) {
            return Optional.empty();
        }
        Flight flight = way.get();
        float yaw = SpecialPaths.yawTo(player, enemy.get());
        patch.setModelYRot(yaw, true);
        state.fliesAtHim(flight.ticks());
        state.leaves(player.getY(), flight.height());
        FightLog.note(player, "Cursed jump at " + enemy.get().getName().getString() + ".");
        return Optional.of(SpecialPaths.ahead(yaw).scale(flight.ahead()).add(0.0, flight.up(), 0.0));
    }

    private static Optional<LivingEntity> enemy(ServerPlayer player, CursedJumpState state) {
        return player.level().getEntity(state.aimsAt()) instanceof LivingEntity other && other.isAlive() ? Optional.of(other) : Optional.empty();
    }

    /** Server, in each tick of the flight. @return whether the blow begins now; whom it meets shows when the fist is there */
    static boolean arrives(ServerPlayerPatch patch, CursedJumpState state) {
        if (!state.isNearlyThere(BLOW_LEADS)) {
            return false;
        }
        patch.playAnimationSynchronized(SorceryBodyClips.JUMP_AT_ENEMY_BLOW, 0.0F);
        patch.playSound(BlowSounds.swing(style(patch.getOriginal()), HitKind.COMBO), 0.0F, 0.0F);
        return true;
    }

    // =====================================================================
    // The blow
    // =====================================================================

    /** The fist is there. Called by the clip. */
    public static void strikes(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        CursedJumpState state = CursedJump.state(player);
        Optional<LivingEntity> enemy = enemy(player, state).filter(other -> reaches(player, other));
        state.ends();
        // Landed or not, he goes on to where the enemy stood, when there is no floor in front of that place.
        if (FloorWave.floorUnder(player, player.position(), NO_FLOOR_FROM).isEmpty()) {
            player.setDeltaMovement(SpecialPaths.ahead(patch.getYRot()).scale(GOES_ON));
            player.hasImpulse = true;
            CursedJump.tellHisClient(player);
        }
        if (enemy.isEmpty() || !hits(player, enemy.get())) {
            FightLog.note(player, "Cursed jump: the blow meets nobody.");
        }
    }

    private static boolean reaches(ServerPlayer player, LivingEntity other) {
        Vec3 to = other.position().subtract(player.position());
        return FloorWave.distance(player.position(), other) <= FIST_REACHES && Math.abs(to.y) <= SAME_HEIGHT && player.hasLineOfSight(other);
    }

    /** One plain punch of his style, that a guard stops, and a step back. @return whether it hurt */
    private static boolean hits(ServerPlayer player, LivingEntity enemy) {
        FightingStyle style = style(player);
        if (!Prick.hurts(source(player), enemy, SorceryConfig.BALANCE.plainPunch(style) * SorceryConfig.ENERGY_SKILLS.jumpAtEnemyPunches.get().floatValue())) {
            return false;
        }
        player.level().playSound(null, enemy.getX(), enemy.getY(), enemy.getZ(), BlowSounds.hit(style, HitKind.COMBO), enemy.getSoundSource(), 1.0F, 1.0F);
        HitStop.play(player, enemy, HitKind.COMBO, false);
        if (enemy.isAlive()) {
            Stuns.stagger(enemy, SorceryConfig.ENERGY_SKILLS.jumpAtEnemyStunSeconds.get().floatValue());
            SpecialEffects.push(enemy, SorceryConfig.ENERGY_SKILLS.jumpAtEnemyPushBlocks.get().floatValue(), player.position());
        }
        return true;
    }

    /** No blow of the bare hands to the rest of the mod: it fills no Focus and takes none. Public for the GameTests. */
    public static EpicFightDamageSource source(ServerPlayer player) {
        return new EpicFightDamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE), player, player, player.position())
            .setStunType(StunType.NONE);
    }

    private static FightingStyle style(ServerPlayer player) {
        return SorceryPlayers.get(player).getFightingStyle();
    }
}
