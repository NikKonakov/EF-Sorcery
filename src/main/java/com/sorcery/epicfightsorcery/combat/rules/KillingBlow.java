package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlowRules.Throw;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Server. The closing blow of a special, or the last hit of a series, has killed: the body flies further than the same blow throws a living enemy,
 * and falls. The rules are in {@link KillingBlowRules}. A living enemy never comes here, and no other hit does.
 * <p>
 * The blow is noted while its damage is dealt, and the flight begins at the end of the same tick ({@link #tick}): the game lets him die only
 * after the damage, and what he drops then lies where he died. A blow with weight waits for the end of its impact and calls {@link #throwDead}
 * itself ({@code combat/special/HeavyImpact}).
 */
public final class KillingBlow {
    private KillingBlow() {}

    /** Below this speed he lies. */
    private static final double LIES = 0.01;
    /** Nearer to the floor than this he stands on it. */
    private static final double STANDS = 0.05;
    /** So far down the floor is looked for. */
    private static final double DEPTH = 8.0;

    /**
     * Whom a blow has just killed.
     *
     * @param from where the push comes from
     * @param push {@code pushBlocks} of the blow
     * @param lift and its {@code liftBlocks}
     */
    private record Killed(LivingEntity target, Vec3 from, float push, float lift, Throw way) {}

    /** The body of a mob whose own death takes every push away: it is moved here, as the game moves a body that is pushed. */
    private static final class Carried {
        private final LivingEntity body;
        private Vec3 speed;
        /** Kept here: with no speed of its own the body is told in every tick that it stands on nothing. */
        private boolean onTheFloor;

        private Carried(LivingEntity body, Vec3 speed) {
            this.body = body;
            this.speed = speed;
            this.onTheFloor = body.onGround();
        }

        private boolean goesOn() {
            if (body.isRemoved() || !body.isDeadOrDying()) {
                return false;
            }
            double keeps = onTheFloor ? FightingStyleRules.GROUND_SLIDE_KEEP : 0.91;
            body.setDeltaMovement(Vec3.ZERO);
            body.move(MoverType.SELF, speed);
            body.hurtMarked = true;
            onTheFloor = body.onGround();
            double falls = onTheFloor ? 0.0 : speed.y;
            speed = new Vec3(speed.x * keeps, (falls - body.getGravity()) * 0.98, speed.z * keeps);
            return !onTheFloor || speed.horizontalDistance() > LIES;
        }
    }

    /** What this player's blows have killed, the bodies on their way and those that may fly into others, kept at the player ({@code SorceryAttachments.KILLING_BLOWS}). */
    public static final class State {
        private final List<Killed> killed = new ArrayList<>();
        private final List<Carried> carried = new ArrayList<>();
        private final List<FlyingBody> flying = new ArrayList<>();
    }

    /** The damage of such a blow is known, and it has left nothing of him. */
    public static void notes(ServerPlayer player, LivingEntity target, Vec3 from, float push, float lift, Throw way) {
        player.getData(SorceryAttachments.KILLING_BLOWS).killed.add(new Killed(target, from, push, lift, way));
    }

    /** Once a tick, after the player's blows of this tick. */
    public static void tick(ServerPlayer player) {
        State state = player.getData(SorceryAttachments.KILLING_BLOWS);
        state.carried.removeIf(body -> !body.goesOn());
        state.flying.removeIf(body -> !body.goesOn(player));
        for (Killed one : state.killed) {
            // Something may have saved him in the last moment.
            if (one.target.isDeadOrDying() && !one.target.isRemoved() && one.target.level() == player.level()) {
                fallsAt(one.target, one.from);
                throwDead(player, one.target, one.from, one.push, one.lift, one.way);
            }
        }
        state.killed.clear();
    }

    /** Epic Fight's death takes every push away; this one is the same fall without that. He looks to where the blow came from, and falls over backwards. */
    private static void fallsAt(LivingEntity target, Vec3 from) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class);
        if (patch != null && diesLikeAHuman(patch) && SorceryConfig.STYLE.killingBlowTimes.get() > 0.0) {
            patch.playAnimationSynchronized(SorcerySpecials.DIES_THROWN_AT_ONCE, 0.0F);
            if (!(target instanceof Player)) {
                target.lookAt(EntityAnchorArgument.Anchor.FEET, from);
            }
        }
    }

    /**
     * Does he die as Epic Fight lets a human die? Then the mod's own falls fit his body. Whoever holds something in his hand has no death of his own any
     * more, and Epic Fight takes that of a human.
     */
    public static boolean diesLikeAHuman(LivingEntityPatch<?> patch) {
        AssetAccessor<? extends StaticAnimation> own = patch.getAnimator().getLivingAnimation(LivingMotions.DEATH, Animations.BIPED_DEATH);
        return own != null && Animations.BIPED_DEATH.registryName().equals(own.registryName());
    }

    /**
     * The flight itself. Weight and resistance count as in every push ({@link Pushes}), but whoever is lighter than a zombie goes as far as one: he is
     * thrown further already by being dead.
     */
    public static void throwDead(ServerPlayer player, LivingEntity target, Vec3 from, float push, float lift, Throw way) {
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        float times = SorceryConfig.STYLE.killingBlowTimes.get().floatValue();
        if (patch == null || !(times > 0.0F) || target.getType().is(Tags.EntityTypes.BOSSES)) {
            return;
        }
        double gravity = target.getGravity();
        float blocks = KillingBlowRules.blocks(KillingBlowRules.flies(push, FightingStyleRules.liftSpeed(lift, gravity), gravity), times, way);
        double up = FightingStyleRules.liftSpeed(Math.max(lift, way.liftBlocks()), gravity)
            * Math.min(1.0, FightingStyleRules.REFERENCE_WEIGHT / Math.max(1.0F, patch.getWeight()))
            * (1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        double above = target.onGround() ? 0.0
            : FloorWave.floorUnder(player, target.position(), DEPTH).map(floor -> target.getY() - floor.y).orElse(DEPTH);
        if (above < STANDS) {
            // The moment he dies the game may count him as in the air. Without the floor's brake in the first tick he would fly half as far again.
            above = 0.0;
            target.setOnGround(true);
        }
        target.setDeltaMovement(Vec3.ZERO);
        patch.knockBackEntity(from, Pushes.strengthNear(patch, KillingBlowRules.pushFor(blocks, up, gravity, above)));
        target.setDeltaMovement(target.getDeltaMovement().with(Direction.Axis.Y, up));
        target.hurtMarked = true;
        if (patch instanceof LivingEntityPatch<?> animated && !diesLikeAHuman(animated)) {
            player.getData(SorceryAttachments.KILLING_BLOWS).carried.add(new Carried(target, target.getDeltaMovement()));
            target.setDeltaMovement(Vec3.ZERO);
        }
        FlyingBody flying = FlyingBody.of(player, target);
        if (flying != null) {
            player.getData(SorceryAttachments.KILLING_BLOWS).flying.add(flying);
        }
        FightLog.note(player, String.format(Locale.ROOT, "That was the end of %s: thrown about %.1f blocks.", target.getName().getString(), blocks));
    }
}
