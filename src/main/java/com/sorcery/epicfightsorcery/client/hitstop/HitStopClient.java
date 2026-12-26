package com.sorcery.epicfightsorcery.client.hitstop;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.hitstop.HitStop;
import com.sorcery.epicfightsorcery.hitstop.HitStopPayload;
import com.sorcery.epicfightsorcery.hitstop.HitStopRules;
import com.sorcery.epicfightsorcery.hitstop.HoldTimeline;
import com.sorcery.epicfightsorcery.special.TurnRound;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.client.animation.ClientAnimator;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The client's half of the hit-stop ({@code hitstop/HitStop} is the server's): it holds the
 * picture of an entity for a moment and then lets it catch up with the game.
 * <p>
 * Two things are held:
 * <ul>
 *   <li><b>The pose.</b> Epic Fight asks its animator for the pose of an entity each time it
 *       draws one. The mixin {@code mixin/client/ClientAnimatorMixin} passes that answer through
 *       {@link #shownPose}, which gives back the held pose instead. The animator's own clock is
 *       never touched.</li>
 *   <li><b>The place.</b> A target that is knocked away hangs where it was hit and then flies.
 *       The camera's own entity is never held in place: the camera moves with it, and its body
 *       would lag behind the camera. The direction a body faces is not held either: Epic Fight turns
 *       the whole model outside the pose.</li>
 * </ul>
 * After a heavy hit the target is held a moment later, folded over, and its held picture shudders.
 * <p>
 * Everything here runs on the game's main client thread. {@code dist = Dist.CLIENT} makes
 * NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class HitStopClient {

    /** An entity further than this from where it was hit was teleported, not knocked away. It is not held in place. */
    private static final double FARTHEST_HOLD_BLOCKS = 8.0;

    /** A body that has turned further than this since the hit has turned round in its clip: see {@link #shownPose}. */
    private static final float TURNED_ROUND_DEGREES = 100.0F;

    private static final double TICKS_PER_SECOND = 20.0;

    /**
     * One entity whose picture is held. The pose is null for an entity that Epic Fight does not animate.
     *
     * @param bodyYaw   where its body faced at the hit
     * @param shudders  the way in which the held body shudders, one block long; null = it stands still
     */
    private record Held(LivingEntity entity, HoldTimeline time, @Nullable Pose pose, float bodyYaw, Vec3 position, @Nullable Vec3 shudders) {}

    /** The target of a heavy hit, who folds over first and is held from {@code from} on (in ticks, like {@link #ticks}). */
    private record Folding(int entityId, float seconds, double from, Vec3 shudders) {}

    /** The held entities by their network id. Nearly always empty, and never more than the fighters of the last second. */
    private static final Map<Integer, Held> HELD = new HashMap<>();

    /** Holds the server asked for since the last picture. */
    private static final List<HitStopPayload> ASKED = new ArrayList<>();

    /** Targets of heavy hits who are still folding over: for a tenth of a second after the hit. */
    private static final List<Folding> FOLDING = new ArrayList<>();

    /** Client ticks while the game was not paused. The level's own time will not do: the server corrects it, also backward. */
    private static long ticks;

    public HitStopClient() {
        HitStop.onClient(ASKED::add);
        NeoForge.EVENT_BUS.addListener(HitStopClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(HitStopClient::beforeFrame);
        // HIGHEST: Epic Fight draws the entity inside this same event and then cancels it, so the
        // shift has to be made before Epic Fight's listener runs.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, HitStopClient::beforeEntityDrawn);
        NeoForge.EVENT_BUS.addListener(HitStopClient::onLoggingOut);
    }

    /** "Pre", so that what is worked out inside the tick, such as a weapon's trail, has the same time as the picture after it. */
    private static void onClientTick(ClientTickEvent.Pre event) {
        if (!Minecraft.getInstance().isPaused()) {
            ticks++;
        }
        if (!HELD.isEmpty()) {
            HELD.values().removeIf(held -> held.time().isOver(ticks) || held.entity().isRemoved());
        }
    }

    /**
     * Just before a picture is drawn: start what the server asked for. Here and not when the
     * packet arrives, because only here is the exact moment between two ticks known, and with it
     * the pose the player is about to see.
     */
    private static void beforeFrame(RenderFrameEvent.Pre event) {
        if (ASKED.isEmpty() && FOLDING.isEmpty()) {
            return;
        }
        List<HitStopPayload> asked = List.copyOf(ASKED);
        ASKED.clear();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            FOLDING.clear();
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = ticks + partialTick;
        for (HitStopPayload payload : asked) {
            if (payload.attackerId() != HitStopPayload.NOBODY) {
                hold(minecraft.level.getEntity(payload.attackerId()), payload.seconds(), partialTick, null);
            }
            if (payload.heavy()) {
                FOLDING.add(new Folding(payload.targetId(), payload.seconds() - HitStopRules.FOLDS_WITHIN,
                    now + HitStopRules.FOLDS_WITHIN * TICKS_PER_SECOND,
                    between(minecraft.level.getEntity(payload.attackerId()), minecraft.level.getEntity(payload.targetId()))));
            } else {
                hold(minecraft.level.getEntity(payload.targetId()), payload.seconds(), partialTick, null);
            }
        }
        FOLDING.removeIf(folding -> {
            boolean folded = folding.from() <= now;
            if (folded) {
                hold(minecraft.level.getEntity(folding.entityId()), folding.seconds(), partialTick, folding.shudders());
            }
            return folded;
        });
    }

    /** The way from one to the other, one block long; any way when it is not known. */
    private static Vec3 between(@Nullable Entity attacker, @Nullable Entity target) {
        Vec3 way = attacker == null || target == null ? Vec3.ZERO : target.position().subtract(attacker.position()).multiply(1.0, 0.0, 1.0).normalize();
        return way == Vec3.ZERO ? new Vec3(1.0, 0.0, 0.0) : way;
    }

    private static void hold(@Nullable Entity entity, float seconds, float partialTick, @Nullable Vec3 shudders) {
        if (!(entity instanceof LivingEntity living) || !(seconds > 0.0F)) {
            return;
        }
        double now = ticks + partialTick;
        Held before = heldOf(living);
        if (before != null && before.time().isHolding(now)) {
            before.time().alsoHold(now, seconds);
            return;
        }
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(living, LivingEntityPatch.class);
        Pose pose = null;
        if (patch != null && patch.getAnimator() instanceof ClientAnimator animator) {
            // The pose on the screen right now. When an earlier hold is still catching up, the
            // mixin has it in this answer already, so the picture never jumps.
            pose = copyOf(animator.getPose(partialTick));
        }
        Vec3 position = living.getPosition(partialTick).add(shift(living, before, now, partialTick));
        HELD.put(living.getId(), new Held(living, new HoldTimeline(now, seconds), pose, patch == null ? 0.0F : patch.getYRot(), position, shudders));
    }

    /**
     * Called by the mixin for every pose Epic Fight works out: the pose to show in its place.
     *
     * @param live        the pose the running animation has
     * @param partialTick how far the picture is between the last tick and the next, 0 to 1
     */
    public static Pose shownPose(ClientAnimator animator, Pose live, float partialTick) {
        // This runs for every animated entity in every picture; nearly always it ends here.
        if (HELD.isEmpty() || animator.getEntityPatch() == null) {
            return live;
        }
        Held held = heldOf(animator.getEntityPatch().getOriginal());
        if (held == null || held.pose() == null) {
            return live;
        }
        float share = held.time().heldShare(ticks + partialTick);
        if (share <= 0.0F) {
            return live;
        }
        // Always a fresh copy: some of Epic Fight's renderers change the pose they are given.
        Pose shown = copyOf(held.pose());
        // Mahito's body turns by 122 degrees or half a circle within one tick while he goes round an enemy,
        // and his clip turns the picture back (TurnRound). The held picture has to be turned back as well.
        // Nobody's body turns as fast in any other way: Epic Fight locks it during an attack.
        float turned = Mth.wrapDegrees(animator.getEntityPatch().getYRot() - held.bodyYaw());
        if (Math.abs(turned) > TURNED_ROUND_DEGREES) {
            TurnRound.turnBack(shown, animator.getEntityPatch(), turned);
        }
        return share >= 1.0F ? shown : Pose.interpolatePose(live, shown, share);
    }

    private static void beforeEntityDrawn(RenderLivingEvent.Pre<?, ?> event) {
        if (HELD.isEmpty()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        Vec3 shift = shift(entity, heldOf(entity), ticks + event.getPartialTick(), event.getPartialTick());
        if (shift != Vec3.ZERO) {
            // Not undone here: the entity's shadow and hitbox are drawn after it with the same
            // shift, and Minecraft drops the whole matrix once the entity is done.
            event.getPoseStack().translate(shift.x, shift.y, shift.z);
        }
    }

    /** How far from its real place an entity is drawn, in blocks; {@link Vec3#ZERO} for not at all. */
    private static Vec3 shift(LivingEntity entity, @Nullable Held held, double now, float partialTick) {
        if (held == null || entity == Minecraft.getInstance().getCameraEntity() || entity.isPassenger()) {
            return Vec3.ZERO;
        }
        float share = held.time().heldShare(now);
        Vec3 away = held.position().subtract(entity.getPosition(partialTick));
        if (share <= 0.0F || away.lengthSqr() > FARTHEST_HOLD_BLOCKS * FARTHEST_HOLD_BLOCKS) {
            return Vec3.ZERO;
        }
        Vec3 shift = away.scale(share);
        return held.shudders() == null ? shift : shift.add(held.shudders().scale(held.time().shudder(now)));
    }

    /** The hold of exactly this entity object. A respawned player has the old one's id and is not held. */
    @Nullable
    private static Held heldOf(@Nullable Entity entity) {
        if (entity == null) {
            return null;
        }
        Held held = HELD.get(entity.getId());
        return held != null && held.entity() == entity ? held : null;
    }

    private static Pose copyOf(Pose pose) {
        Pose copy = new Pose();
        pose.forEachEnabledTransforms((joint, transform) -> copy.putJointData(joint, transform.copy()));
        return copy;
    }

    /** Leaving a world: its entities are gone, and network ids start over in the next one. */
    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        HELD.clear();
        ASKED.clear();
        FOLDING.clear();
    }
}
