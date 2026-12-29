package com.sorcery.epicfightsorcery.client.hitstop;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.fx.StyleHits;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopPayload;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopRules;
import com.sorcery.epicfightsorcery.combat.hitstop.HoldTimeline;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.client.animation.ClientAnimator;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The client's half of the hit-stop ({@code combat/hitstop/HitStop} is the server's): it holds the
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
 * After a hit of the mod's own styles both wait until the attacker's clip shows the struck picture: the box at the fist
 * touches a body before the arm is stretched ({@code combat/fist/StruckPicture}). Until then the target already gives way, but
 * stays in his place, so that the fist arrives in him and not behind him.
 * <p>
 * The effect of the blow begins together with the hold ({@code client/fx/StyleHits}).
 * <p>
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

    /** Seconds of a hold that is over before it is seen: only its way back is. */
    private static final float LETS_GO = 0.001F;

    /**
     * One entity whose picture is held. The pose is null for an entity that Epic Fight does not animate.
     *
     * @param bodyYaw   where its body faced at the hit
     * @param shudders  the way in which the held body shudders, one block long; null = it stands still
     */
    private record Held(LivingEntity entity, HoldTimeline time, @Nullable Pose pose, float bodyYaw, Vec3 position, @Nullable Vec3 shudders) {}

    /**
     * A hold that waits for the attacker's clip.
     *
     * @param target   null when this client does not know him
     * @param position where the target was drawn at the touch
     * @param since    the moment the message was read, in ticks like {@link #ticks}
     */
    private record Waiting(HitStopPayload asked, @Nullable LivingEntity target, Vec3 position, double since) {

        /** The impact of a heavy hit keeps him in his place in the game itself, and a hold of 0 milliseconds holds nobody. */
        private boolean holdsInPlace(LivingEntity entity) {
            return entity == target && !asked.heavy() && asked.milliseconds() > 0;
        }
    }

    /** The target of a heavy hit, who folds over first and is held from {@code from} on (in ticks, like {@link #ticks}). */
    private record Folding(int entityId, float seconds, double from, Vec3 shudders) {}

    /** The held entities by their network id. Nearly always empty, and never more than the fighters of the last second. */
    private static final Map<Integer, Held> HELD = new HashMap<>();

    /** Holds the server asked for since the last picture. */
    private static final List<HitStopPayload> ASKED = new ArrayList<>();

    /** Holds whose blow has touched but not arrived: for a tenth of a second at most, and a little more on a server with delay. */
    private static final List<Waiting> WAITING = new ArrayList<>();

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
        if (ASKED.isEmpty() && WAITING.isEmpty() && FOLDING.isEmpty()) {
            return;
        }
        List<HitStopPayload> asked = List.copyOf(ASKED);
        ASKED.clear();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            WAITING.clear();
            FOLDING.clear();
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double now = ticks + partialTick;
        for (HitStopPayload payload : asked) {
            // Another clip may be on already: the slide's touch goes over into the kick at once. Then nothing is left to wait for.
            if (payload.from().isAtOnce() || clipTime(minecraft.level.getEntity(payload.attackerId()), payload.from().clip(), partialTick) < 0.0F) {
                begin(minecraft.level, payload, now, now, partialTick);
            } else {
                LivingEntity target = minecraft.level.getEntity(payload.targetId()) instanceof LivingEntity living ? living : null;
                WAITING.add(new Waiting(payload, target, target == null ? Vec3.ZERO
                    : target.getPosition(partialTick).add(shift(target, now, partialTick)), now));
            }
        }
        WAITING.removeIf(waiting -> {
            HitStopPayload payload = waiting.asked();
            float clipTime = clipTime(minecraft.level.getEntity(payload.attackerId()), payload.from().clip(), partialTick);
            HitStopRules.Wait wait = HitStopRules.waits(clipTime >= 0.0F, clipTime, payload.from().seconds(),
                (float) ((now - waiting.since()) / TICKS_PER_SECOND));
            if (wait == HitStopRules.Wait.IS_OVER) {
                begin(minecraft.level, payload, waiting.since(), now, partialTick);
            } else if (wait == HitStopRules.Wait.BROKEN_OFF && waiting.target() != null) {
                // It has landed all the same.
                drawBlow(minecraft.level, payload, 0.0F, now, partialTick);
                if (waiting.holdsInPlace(waiting.target())) {
                    // No hold, but he goes to where the game has him in a few pictures and not in one.
                    hold(waiting.target(), LETS_GO, partialTick, null);
                }
            }
            return wait != HitStopRules.Wait.GOES_ON;
        });
        FOLDING.removeIf(folding -> {
            boolean folded = folding.from() <= now;
            if (folded) {
                hold(minecraft.level.getEntity(folding.entityId()), folding.seconds(), partialTick, folding.shudders());
            }
            return folded;
        });
    }

    /** @param touched the moment of the touch, from which a heavy hit's target folds over; he is let go together with the attacker */
    private static void begin(Level level, HitStopPayload payload, double touched, double now, float partialTick) {
        Entity attacker = level.getEntity(payload.attackerId());
        Entity target = level.getEntity(payload.targetId());
        // Before he is held: from then on he is drawn somewhere else.
        drawBlow(level, payload, payload.seconds(), now, partialTick);
        if (payload.holdsHim()) {
            hold(attacker, payload.seconds(), partialTick, null);
        }
        if (payload.heavy()) {
            double folded = Math.max(now, touched + HitStopRules.FOLDS_WITHIN * TICKS_PER_SECOND);
            FOLDING.add(new Folding(payload.targetId(), payload.seconds() - (float) ((folded - now) / TICKS_PER_SECOND), folded, between(attacker, target)));
        } else {
            hold(target, payload.seconds(), partialTick, null);
        }
    }

    /**
     * The effect stands where the target is seen. In the game itself he may be on his way already.
     *
     * @param held for how many seconds the two stand: 0 when the attacker's clip was broken off
     */
    private static void drawBlow(Level level, HitStopPayload payload, float held, double now, float partialTick) {
        Entity target = level.getEntity(payload.targetId());
        if (target != null) {
            Vec3 shift = target instanceof LivingEntity living ? shift(living, now, partialTick) : Vec3.ZERO;
            if (payload.look().kind() == HitKind.BLACK_FLASH && !payload.heavy()) {
                // With an ordinary attack it is heard when the arm is there. The thunder of a special comes from the server ({@code combat/special/BlackFlash}).
                level.playLocalSound(target.getX(), target.getY(), target.getZ(), SorcerySounds.FLASH_HIT.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
            }
            StyleHits.landed(payload, held, level.getEntity(payload.attackerId()), target, target.getPosition(partialTick).add(shift), partialTick);
        }
    }

    /** The picture of this clip that is on the screen, in seconds on its timeline; less than 0 when the entity is not in it. */
    private static float clipTime(@Nullable Entity attacker, int clip, float partialTick) {
        LivingEntityPatch<?> patch = attacker == null ? null : EpicFightCapabilities.getEntityPatch(attacker, LivingEntityPatch.class);
        if (patch == null) {
            return -1.0F;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (playing.getRealAnimation().get().getId() != clip) {
            return -1.0F;
        }
        // While he still blends into it, the clip has not begun.
        return playing.getAnimation().get().isLinkAnimation() ? 0.0F : Mth.lerp(partialTick, playing.getPrevElapsedTime(), playing.getElapsedTime());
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
        Vec3 position = living.getPosition(partialTick).add(shift(living, now, partialTick));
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
        // The Trickster's body turns by 122 degrees or half a circle within one tick while he goes round an enemy,
        // and his clip turns the picture back (TurnRound). The held picture has to be turned back as well.
        // Nobody's body turns as fast in any other way: Epic Fight locks it during an attack.
        float turned = Mth.wrapDegrees(animator.getEntityPatch().getYRot() - held.bodyYaw());
        if (Math.abs(turned) > TURNED_ROUND_DEGREES || TurnRound.hasTurned(animator.getEntityPatch())) {
            TurnRound.turnBack(shown, animator.getEntityPatch(), turned);
        }
        return share >= 1.0F ? shown : Pose.interpolatePose(live, shown, share);
    }

    private static void beforeEntityDrawn(RenderLivingEvent.Pre<?, ?> event) {
        if (HELD.isEmpty() && WAITING.isEmpty()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        Vec3 shift = shift(entity, ticks + event.getPartialTick(), event.getPartialTick());
        if (shift != Vec3.ZERO) {
            // Not undone here: the entity's shadow and hitbox are drawn after it with the same
            // shift, and Minecraft drops the whole matrix once the entity is done.
            event.getPoseStack().translate(shift.x, shift.y, shift.z);
        }
    }

    /** Where this entity is seen standing: a held one is drawn in his old place although a blow has moved him on already. */
    public static Vec3 shownAt(Entity entity, float partialTick) {
        Vec3 real = entity.getPosition(partialTick);
        return entity instanceof LivingEntity living ? real.add(shift(living, ticks + partialTick, partialTick)) : real;
    }

    /** How far from its real place an entity is drawn, in blocks; {@link Vec3#ZERO} for not at all. */
    private static Vec3 shift(LivingEntity entity, double now, float partialTick) {
        if (entity == Minecraft.getInstance().getCameraEntity() || entity.isPassenger()) {
            return Vec3.ZERO;
        }
        for (Waiting waiting : WAITING) {
            if (waiting.holdsInPlace(entity)) {
                Vec3 away = waiting.position().subtract(entity.getPosition(partialTick));
                return away.lengthSqr() > FARTHEST_HOLD_BLOCKS * FARTHEST_HOLD_BLOCKS ? Vec3.ZERO : away;
            }
        }
        Held held = heldOf(entity);
        if (held == null) {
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
        WAITING.clear();
        FOLDING.clear();
    }
}
