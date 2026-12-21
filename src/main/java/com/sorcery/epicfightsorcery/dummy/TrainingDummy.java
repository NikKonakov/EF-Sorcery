package com.sorcery.epicfightsorcery.dummy;

import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import yesman.epicfight.api.animation.Animator;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The training dummy: a target that stands still, never fights back and never dies, so that one
 * combo move or Divergent Fist's second impact can be tested alone (asked for by the author on
 * 2026-12-21). It is a testing tool. Only an operator can make one, with
 * {@code /sorcery debug dummy}; nothing in the game spawns it.
 * <p>
 * The dummy is a vanilla husk and not a new kind of entity, for three reasons. Epic Fight
 * already animates a husk, so it flinches and is stunned like a real opponent. A husk does not
 * burn in daylight. And a new entity type would need a renderer, a spawn egg and data files
 * that a testing tool is not worth. What makes a husk a dummy:
 * <ul>
 *   <li>the tag {@link #TAG}, which Minecraft saves with the entity, so a dummy is still a
 *       dummy after the world is reloaded;</li>
 *   <li>vanilla's "NoAI" switch: it does not walk, look around or attack, and a mob without AI
 *       is also never moved by knockback or gravity. A flinch animation that moves it is undone
 *       when the stun ends, see {@link #ANCHORS};</li>
 *   <li>1024 health, the most Minecraft allows, put back to full at the start of every tick.
 *       Its health is not raised in the middle of a hit on purpose: {@code DivergentFist}
 *       measures the health a second impact took to decide whether it landed.</li>
 * </ul>
 * Its stun values are left as they are. In particular it gets no knockback resistance, because
 * Epic Fight shortens the stun of a hit by that attribute (VanillaEntityEventHooks.java:309),
 * and a dummy that shrugs off stuns would lie about the move being tested.
 * <p>
 * On Peaceful difficulty Minecraft removes every monster, a dummy too; the command refuses to
 * make one there.
 * <p>
 * Everything here runs on the server. The words come from {@link TrainingDummyLog}.
 */
public final class TrainingDummy {
    private TrainingDummy() {}

    /** The entity tag that marks a husk as a training dummy. Also usable in selectors: {@code @e[tag=...]}. */
    public static final String TAG = "epicfight_sorcery.training_dummy";

    /** How far in front of the player a dummy appears, in blocks: close enough to punch after one step. */
    private static final double SPAWN_DISTANCE = 2.5D;

    /** The highest value Minecraft accepts for the max health attribute. */
    private static final double HEALTH = 1024.0D;

    /** What one dummy has to tell, and to whom: the player who hit it last. */
    private static final class Watch {
        final TrainingDummyLog log = new TrainingDummyLog();
        UUID lastAttacker;
    }

    /**
     * One entry per dummy that a player has hit. Used from the server thread only. A
     * WeakHashMap forgets a dummy by itself once the entity object is gone.
     */
    private static final Map<Husk, Watch> WATCHES = new WeakHashMap<>();

    /**
     * Where each dummy stands. A dummy without AI is not moved by knockback or gravity, but some
     * of Epic Fight's flinch animations (the long stun, the knockdown) move the entity directly.
     * When such a stun is over the dummy is put back here. Not saved: after a reload a dummy's
     * place is wherever it stands when it is first ticked.
     */
    private static final Map<Husk, Vec3> ANCHORS = new WeakHashMap<>();

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(TrainingDummy::afterDamage);
        gameBus.addListener(TrainingDummy::beforeTick);
    }

    /** True for a husk that {@link #spawn} made, also after a reload of the world. */
    public static boolean isDummy(Entity entity) {
        return entity instanceof Husk && entity.getTags().contains(TAG);
    }

    /** Puts a dummy 2.5 blocks in front of the player, at the height of the player's feet, facing the player. */
    public static Husk spawnInFrontOf(ServerPlayer player) {
        // xRot 0: only the direction the player faces counts, not whether they look up or down.
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        return spawn(player.serverLevel(), player.position().add(ahead.scale(SPAWN_DISTANCE)), player.getYRot() + 180.0F);
    }

    /**
     * Makes a dummy.
     *
     * @param feet where its feet are. A dummy does not fall, so over a hole it hangs in the air.
     * @param yaw  the direction it faces, in degrees, as in the F3 screen
     * @return the dummy, or null if the level refused the entity
     */
    public static Husk spawn(ServerLevel level, Vec3 feet, float yaw) {
        Husk dummy = EntityType.HUSK.create(level);
        if (dummy == null) {
            return null;
        }
        // finalizeSpawn is not called on purpose: it is what rolls a baby, armor or a weapon.
        dummy.moveTo(feet.x, feet.y, feet.z, yaw, 0.0F);
        dummy.setYHeadRot(yaw);
        dummy.setYBodyRot(yaw);
        dummy.setBaby(false);
        dummy.setNoAi(true);
        // Without this a monster far from every player is removed after a while.
        dummy.setPersistenceRequired();
        dummy.setCanPickUpLoot(false);
        dummy.setSilent(true);
        dummy.setCustomName(Component.literal("Training dummy"));
        dummy.setCustomNameVisible(true);
        dummy.addTag(TAG);
        AttributeInstance maxHealth = dummy.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(HEALTH);
        }
        dummy.setHealth(dummy.getMaxHealth());
        if (!level.addFreshEntity(dummy)) {
            return null;
        }
        ANCHORS.put(dummy, feet);
        return dummy;
    }

    /**
     * Removes every dummy whose feet are within {@code radius} blocks of {@code centre}.
     *
     * @return how many were removed
     */
    public static int removeNear(ServerLevel level, Vec3 centre, double radius) {
        List<Husk> found = level.getEntitiesOfClass(Husk.class,
            AABB.ofSize(centre, radius * 2.0D, radius * 2.0D, radius * 2.0D), TrainingDummy::isDummy);
        for (Husk dummy : found) {
            WATCHES.remove(dummy);
            ANCHORS.remove(dummy);
            // discard() takes the entity out of the world with no death animation and no drops.
            dummy.discard();
        }
        return found.size();
    }

    /** A hit has taken health from some entity. For a dummy, the attacker gets a chat line. */
    private static void afterDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Husk dummy) || !isDummy(dummy)) {
            return;
        }
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker)) {
            return;
        }
        Watch watch = WATCHES.computeIfAbsent(dummy, key -> new Watch());
        watch.lastAttacker = attacker.getUUID();
        float damage = event.getNewDamage();
        String line;
        if (source.is(DivergentFist.DAMAGE_TYPE)) {
            line = watch.log.secondImpact(damage, DivergentFist.ticksSincePunchOfThisImpact());
        } else {
            // The short name of the damage type's id: "player_attack" for a punch or an Epic Fight attack.
            String type = source.typeHolder().unwrapKey().map(key -> key.location().getPath()).orElse("unknown");
            line = watch.log.hit(damage, type, moveOf(attacker));
        }
        attacker.sendSystemMessage(Component.literal(line));
    }

    /**
     * The short name of the attack clip the player is in, for example "divergent_fist_auto_2";
     * empty when the player is in no attack clip (a vanilla punch outside battle mode).
     * <p>
     * Epic Fight's "animator" of an entity knows the clip that is playing. Between two clips it
     * plays a short blend, a "link animation"; {@code getRealAnimation} of the blend is the clip
     * it leads to. This is only a line for a tester, so anything unexpected ends as "not known".
     */
    private static String moveOf(ServerPlayer attacker) {
        try {
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(attacker, LivingEntityPatch.class);
            if (patch == null) {
                return "";
            }
            Animator animator = patch.getAnimator();
            DynamicAnimation playing = animator.getPlayerFor(null).getAnimation().get();
            if (!(playing.getRealAnimation().get() instanceof AttackAnimation)) {
                return "";
            }
            String path = playing.getRealAnimation().registryName().getPath();
            return path.substring(path.lastIndexOf('/') + 1);
        } catch (RuntimeException notKnown) {
            return "";
        }
    }

    /** The start of a dummy's tick: back to full health and to its place, and a line when a stun has ended. */
    private static void beforeTick(EntityTickEvent.Pre event) {
        // The event runs for every entity on both sides; nearly always it ends at this line.
        if (!(event.getEntity() instanceof Husk dummy) || dummy.level().isClientSide() || !isDummy(dummy)) {
            return;
        }
        if (dummy.isAlive() && dummy.getHealth() < dummy.getMaxHealth()) {
            dummy.setHealth(dummy.getMaxHealth());
        }
        boolean stunned = isStunned(dummy);
        Vec3 anchor = ANCHORS.computeIfAbsent(dummy, key -> key.position());
        // 0.0025 is 0.05 blocks squared: smaller drifts are not worth a teleport packet.
        if (!stunned && dummy.position().distanceToSqr(anchor) > 0.0025D) {
            dummy.teleportTo(anchor.x, anchor.y, anchor.z);
        }
        Watch watch = WATCHES.get(dummy);
        if (watch == null) {
            // Never hit and not stunned: nothing to count, and no entry is made for it.
            return;
        }
        watch.log.tick(stunned).ifPresent(line -> {
            ServerPlayer attacker = watch.lastAttacker == null || dummy.getServer() == null
                ? null : dummy.getServer().getPlayerList().getPlayer(watch.lastAttacker);
            if (attacker != null) {
                attacker.sendSystemMessage(Component.literal(line));
            }
        });
    }

    /**
     * True while Epic Fight holds the entity in a hit animation, which is what a stun is: Epic
     * Fight keeps a "patch" object next to every entity it animates, and the patch's state says
     * "hurt" for as long as the flinch plays and the mob can do nothing.
     */
    public static boolean isStunned(Entity entity) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(entity, LivingEntityPatch.class);
        return patch != null && patch.getEntityState() != null && patch.getEntityState().hurt();
    }
}
