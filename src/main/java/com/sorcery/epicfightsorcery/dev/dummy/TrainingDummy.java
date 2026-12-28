package com.sorcery.epicfightsorcery.dev.dummy;

import com.sorcery.epicfightsorcery.combat.divergent.DelayedQueue;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The training dummy: a target that stands still, never fights back and, in its first kind, never dies, so that one
 * combo move or Divergent Fist's second impact can be tested alone.
 * It is a testing tool. Only an operator can make one, with
 * {@code /sorcery dummy}; nothing in the game spawns it.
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
 * <b>The dummy that can die</b> (the steps
 * of the style ladder are earned by kills, and a dummy that never dies cannot show that).
 * {@code /sorcery dummy mortal} makes a husk with a husk's ordinary health that is not
 * healed, and {@code /sorcery dummy cursed} the same as a Cursed husk, the kind of mob the
 * step Mastery asks for. Such a dummy still stands still and never attacks. Three things make
 * it useful for the ladder:
 * <ul>
 *   <li>a player's hit on it opens a real fight with it ({@code CombatTracker}), although it
 *       never attacked, so hits and kills on it count for the steps like those on a mob that
 *       fights back. Without debug mode nothing else in the mod treats a mob that way; with it,
 *       every mob ({@code combat/rules/CombatTracker});</li>
 *   <li>it drops nothing when it dies;</li>
 *   <li>a moment after its death a new one stands at the same place
 *       ({@link #RESPAWN_TICKS}), until it is removed with {@code /sorcery dummy remove}.
 *       The list of dummies that are due to come back is not saved: one that was dead when the
 *       world was closed stays away.</li>
 * </ul>
 * <p>
 * <b>The dummy that flies</b> (the author: "a dummy for debugging that can be thrown"). Each of the three can be made so. It
 * is a husk with its body left to the game: gravity and every push move it, so a throw, a launch and a fall can be tried on
 * it. What it lacks is a will: it has no goals, no enemy and no speed of its own, the way the server tests make a mob that
 * stands. Once nobody has hit it for a while it is back at the place where it was made, at once and not on foot (the
 * author: "when it is not touched, it teleports to the place where it was spawned"; the time is the setting
 * {@code dummy.backAfterSeconds}, a row of the test menu).
 * <p>
 * <b>The dummy that shoots</b> (the author: "a dummy that can shoot forward"). It never dies and never leaves its place, and
 * an ordinary arrow leaves it straight ahead at an even pace (the setting {@code dummy.shotEverySeconds}, a row of the test
 * menu): for the parry of an arrow, the Ricochet, the step aside and an answer to a shooter. Stunned, it does not shoot.
 * <p>
 * <b>The word over its head.</b> While a dummy of any kind is in a stun or lies knocked down, its name says so in red (the
 * author: "an indicator on top, whether it is in a stagger or not"). The name is what every player sees over a mob, also in
 * third person.
 * <p>
 * A hit on a dummy is a line of the fight log like a hit on any other target
 * ({@code dev/fightlog/FightLog}); the dummy adds one line of its own, how long a stun lasted
 * ({@link StunTimer}). Everything here runs on the server.
 */
public final class TrainingDummy {
    private TrainingDummy() {}

    /** The entity tag that marks a husk as a training dummy. Also usable in selectors: {@code @e[tag=...]}. */
    public static final String TAG = "epicfight_sorcery.training_dummy";

    /** The second tag of a dummy that can die. It has {@link #TAG} too. */
    public static final String MORTAL_TAG = "epicfight_sorcery.training_dummy.mortal";

    /** The tag of a dummy that can be thrown. It has {@link #TAG} too, and {@link #MORTAL_TAG} when it can die. */
    public static final String FLIES_TAG = "epicfight_sorcery.training_dummy.flies";

    /** The tag of the dummy that shoots. It has {@link #TAG} too. */
    public static final String SHOOTER_TAG = "epicfight_sorcery.training_dummy.shooter";

    /** Tunes the speed of its arrow, as a skeleton's bow gives it. */
    private static final float SHOT_SPEED = 1.6F;

    /**
     * How long after its death a dummy that can die stands at its place again: 1.5 seconds,
     * so that the kills the style ladder asks for can follow one another.
     */
    public static final int RESPAWN_TICKS = 30;

    /** The dummies of {@code /sorcery dummy}. */
    public enum Kind {
        /** Never dies: for combos, stuns and damage numbers. */
        ENDLESS("Training dummy"),
        /** A husk's ordinary health, dies, comes back: for the steps that are earned by hits and kills. */
        MORTAL("Mortal dummy"),
        /** The same as a Cursed husk: for the step that asks for the kill of a Cursed mob. */
        CURSED("Cursed dummy"),
        /** Never dies and shoots straight ahead: for everything that answers an arrow. */
        SHOOTER("Shooting dummy");

        private final String shownName;

        Kind(String shownName) {
            this.shownName = shownName;
        }

        /** The name over the dummy's head. */
        public String shownName() {
            return shownName;
        }

        /** True for the dummies that can die. */
        public boolean mortal() {
            return this == MORTAL || this == CURSED;
        }
    }

    /** A dummy that died and is due to come back: where, facing which way, and which kind. */
    private record Respawn(ResourceKey<Level> dimension, Vec3 feet, float yaw, Kind kind, boolean flies) {}

    /**
     * The dummies that are due to come back, by the server's tick count. Used from the server
     * thread only; emptied when the server stops, so nothing crosses into the next world.
     */
    private static final DelayedQueue<Respawn> RESPAWNS = new DelayedQueue<>();

    /** How far in front of the player a dummy appears, in blocks: close enough to punch after one step. */
    private static final double SPAWN_DISTANCE = 2.5D;

    /** The highest value Minecraft accepts for the max health attribute. */
    private static final double HEALTH = 1024.0D;

    /** What one dummy has to tell, and to whom: the player who hit it last. */
    private static final class Watch {
        final StunTimer stun = new StunTimer();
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

    /** For how many ticks nobody has hit a dummy that flies and is away from its place. */
    private static final Map<Husk, Integer> UNTOUCHED = new WeakHashMap<>();

    /** What the name of each dummy says now: the name is set again only when that changes. */
    private static final Map<Husk, Helpless> SAID = new WeakHashMap<>();

    /** What a dummy's name says beside its kind. */
    public enum Helpless {
        NO(""), STUNNED(": STUNNED"), KNOCKED_DOWN(": KNOCKED DOWN");

        private final String words;

        Helpless(String words) {
            this.words = words;
        }
    }

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(TrainingDummy::afterDamage);
        gameBus.addListener(TrainingDummy::beforeTick);
        // The dummy that can die.
        gameBus.addListener(TrainingDummy::beforeDamage);
        gameBus.addListener(TrainingDummy::onDeath);
        gameBus.addListener(TrainingDummy::onDrops);
        gameBus.addListener(TrainingDummy::onExperienceDrop);
        gameBus.addListener(TrainingDummy::onServerTick);
        gameBus.addListener(TrainingDummy::onServerStopped);
    }

    /** True for a husk that {@link #spawn} made, also after a reload of the world. */
    public static boolean isDummy(Entity entity) {
        return entity instanceof Husk && entity.getTags().contains(TAG);
    }

    /** True for a dummy that can die, of either kind, also after a reload of the world. */
    public static boolean isMortal(Entity entity) {
        return isDummy(entity) && entity.getTags().contains(MORTAL_TAG);
    }

    /** True for a dummy that can be thrown, also after a reload of the world. */
    public static boolean flies(Entity entity) {
        return isDummy(entity) && entity.getTags().contains(FLIES_TAG);
    }

    /** True for the dummy that shoots, also after a reload of the world. */
    public static boolean shoots(Entity entity) {
        return isDummy(entity) && entity.getTags().contains(SHOOTER_TAG);
    }

    /** Which dummy this is, by what is saved with it. */
    public static Kind kindOf(Husk dummy) {
        return shoots(dummy) ? Kind.SHOOTER : !isMortal(dummy) ? Kind.ENDLESS : dummy.getType() == SorceryEntities.CURSED_HUSK.get() ? Kind.CURSED : Kind.MORTAL;
    }

    /** Puts a dummy 2.5 blocks in front of the player, at the height of the player's feet, facing the player. */
    public static Husk spawnInFrontOf(ServerPlayer player, Kind kind) {
        return spawnInFrontOf(player, kind, false);
    }

    /** @param flies it can be thrown, see {@link #spawn(ServerLevel, Vec3, float, Kind, boolean)} */
    public static Husk spawnInFrontOf(ServerPlayer player, Kind kind, boolean flies) {
        // xRot 0: only the direction the player faces counts, not whether they look up or down.
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        return spawn(player.serverLevel(), player.position().add(ahead.scale(SPAWN_DISTANCE)), player.getYRot() + 180.0F, kind, flies);
    }

    /** Makes the dummy that never dies; see {@link #spawn(ServerLevel, Vec3, float, Kind)}. */
    public static Husk spawn(ServerLevel level, Vec3 feet, float yaw) {
        return spawn(level, feet, yaw, Kind.ENDLESS);
    }

    /**
     * Makes a dummy.
     *
     * @param feet where its feet are. A dummy does not fall, so over a hole it hangs in the air.
     * @param yaw  the direction it faces, in degrees, as in the F3 screen
     * @param kind which of the dummies
     * @return the dummy, or null if the level refused the entity
     */
    public static Husk spawn(ServerLevel level, Vec3 feet, float yaw, Kind kind) {
        return spawn(level, feet, yaw, kind, false);
    }

    /**
     * The same, also for a dummy that can be thrown.
     *
     * @param flies gravity and every push move it, and it comes back to {@code feet}. Not for the one that shoots: it stays.
     */
    public static Husk spawn(ServerLevel level, Vec3 feet, float yaw, Kind kind, boolean flies) {
        // A Cursed husk is a husk too (world/entity/CursedHusk), so everything below fits both.
        Husk dummy = kind == Kind.CURSED ? SorceryEntities.CURSED_HUSK.get().create(level) : EntityType.HUSK.create(level);
        if (dummy == null) {
            return null;
        }
        // finalizeSpawn is not called on purpose: it is what rolls a baby, armor or a weapon.
        dummy.moveTo(feet.x, feet.y, feet.z, yaw, 0.0F);
        dummy.setYHeadRot(yaw);
        dummy.setYBodyRot(yaw);
        dummy.setBaby(false);
        if (flies && kind != Kind.SHOOTER) {
            // Its body is the game's: a mob without AI is moved by nothing. Its will is taken away in every tick (hasNoWill).
            dummy.addTag(FLIES_TAG);
            AttributeInstance speed = dummy.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.setBaseValue(0.0D);
            }
        } else {
            dummy.setNoAi(true);
        }
        if (kind == Kind.SHOOTER) {
            dummy.addTag(SHOOTER_TAG);
        }
        // Without this a monster far from every player is removed after a while.
        dummy.setPersistenceRequired();
        dummy.setCanPickUpLoot(false);
        dummy.setSilent(true);
        dummy.setCustomName(nameOf(kind, Helpless.NO));
        dummy.setCustomNameVisible(true);
        dummy.addTag(TAG);
        if (kind.mortal()) {
            // Its health stays what the entity type gives it: 20 for a husk.
            dummy.addTag(MORTAL_TAG);
        } else {
            AttributeInstance maxHealth = dummy.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.setBaseValue(HEALTH);
            }
        }
        dummy.setHealth(dummy.getMaxHealth());
        if (!level.addFreshEntity(dummy)) {
            return null;
        }
        ANCHORS.put(dummy, feet);
        return dummy;
    }

    /**
     * Removes every dummy whose feet are within {@code radius} blocks of {@code centre}, and
     * calls off every dummy that died there and is due to come back.
     *
     * @return how many were removed or called off
     */
    public static int removeNear(ServerLevel level, Vec3 centre, double radius) {
        List<Husk> found = level.getEntitiesOfClass(Husk.class,
            AABB.ofSize(centre, radius * 2.0D, radius * 2.0D, radius * 2.0D), TrainingDummy::isDummy);
        int removed = 0;
        for (Husk dummy : found) {
            WATCHES.remove(dummy);
            ANCHORS.remove(dummy);
            UNTOUCHED.remove(dummy);
            SAID.remove(dummy);
            if (dummy.isAlive()) {
                // A dead one is counted below, as the dummy that will not come back.
                removed++;
            }
            // discard() takes the entity out of the world with no death animation and no drops.
            dummy.discard();
        }
        AABB box = AABB.ofSize(centre, radius * 2.0D, radius * 2.0D, radius * 2.0D);
        removed += RESPAWNS.removeIf(respawn -> respawn.dimension().equals(level.dimension()) && box.contains(respawn.feet()));
        return removed;
    }

    // =====================================================================
    // The dummy that can die
    // =====================================================================

    /**
     * A player is about to hit a dummy that can die: the fight with it opens, or goes on. The
     * dummy never attacks, so without this no hit and no kill on it would count for anything.
     */
    private static void beforeDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer attacker && isMortal(event.getEntity())) {
            CombatTracker.fightWithDummy(attacker, event.getEntity());
        }
    }

    /** A dummy that can die has died: a new one is due at its place in {@link #RESPAWN_TICKS}. */
    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Husk dummy) || !isMortal(dummy) || !(dummy.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 feet = ANCHORS.getOrDefault(dummy, dummy.position());
        RESPAWNS.add(new Respawn(level.dimension(), feet, dummy.getYRot(), kindOf(dummy), flies(dummy)),
            level.getServer().getTickCount() + (long) RESPAWN_TICKS);
    }

    /** A dummy drops nothing: a place where one is killed again and again must not fill with rotten flesh. */
    private static void onDrops(LivingDropsEvent event) {
        if (isDummy(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** And no experience, for the same reason. */
    private static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (isDummy(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        if (!RESPAWNS.isEmpty()) {
            runRespawns(event.getServer(), event.getServer().getTickCount());
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        RESPAWNS.removeIf(respawn -> true);
    }

    /**
     * Puts back every dummy whose time has come by the server tick {@code tick}. Public so that
     * a GameTest can let the wait "pass".
     *
     * @return how many dummies stand again
     */
    public static int runRespawns(MinecraftServer server, long tick) {
        int back = 0;
        for (Respawn respawn : RESPAWNS.takeDue(tick)) {
            ServerLevel level = server.getLevel(respawn.dimension());
            // On Peaceful the game would remove the new dummy at once.
            if (level != null && level.getDifficulty() != Difficulty.PEACEFUL
                    && spawn(level, respawn.feet(), respawn.yaw(), respawn.kind(), respawn.flies()) != null) {
                back++;
            }
        }
        return back;
    }

    /** How many dummies are due to come back. For tests and the command's answer. */
    public static int respawnsWaiting() {
        return RESPAWNS.size();
    }

    /**
     * A hit has taken health from some entity. For a dummy, the attacker is remembered: the
     * line about the stun's length goes to that player's fight log. The hit itself is logged
     * where every hit is ({@code energy/focus/HitReport}, {@code combat/divergent/DivergentFist}).
     */
    private static void afterDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Husk dummy) || !isDummy(dummy)) {
            return;
        }
        // The time until it is back counts from the last blow.
        UNTOUCHED.remove(dummy);
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            WATCHES.computeIfAbsent(dummy, key -> new Watch()).lastAttacker = attacker.getUUID();
        }
    }

    /** The start of a dummy's tick: back to full health and to its place, and a line when a stun has ended. */
    private static void beforeTick(EntityTickEvent.Pre event) {
        // The event runs for every entity on both sides; nearly always it ends at this line.
        if (!(event.getEntity() instanceof Husk dummy) || dummy.level().isClientSide() || !isDummy(dummy)) {
            return;
        }
        if (dummy.isAlive() && dummy.getHealth() < dummy.getMaxHealth() && !isMortal(dummy)) {
            dummy.setHealth(dummy.getMaxHealth());
        }
        boolean stunned = isStunned(dummy);
        boolean lies = Stuns.isKnockedDown(dummy);
        says(dummy, lies ? Helpless.KNOCKED_DOWN : stunned ? Helpless.STUNNED : Helpless.NO);
        Vec3 anchor = ANCHORS.computeIfAbsent(dummy, key -> key.position());
        // 0.0025 is 0.05 blocks squared: smaller drifts are not worth a teleport packet.
        boolean away = dummy.position().distanceToSqr(anchor) > 0.0025D;
        if (flies(dummy)) {
            hasNoWill(dummy);
            // Back only after it was left alone for a while: where a throw ends is looked at, and a series on it goes on there.
            // Never out of a flight, a stun or a fall on its back: it waits until it stands or lies still.
            int untouched = away ? UNTOUCHED.merge(dummy, 1, Integer::sum) : 0;
            if (!away) {
                UNTOUCHED.remove(dummy);
            } else if (untouched >= ticks(SorceryConfig.WORLD.dummyBackAfterSeconds) && !stunned && !lies && dummy.onGround()) {
                UNTOUCHED.remove(dummy);
                dummy.teleportTo(anchor.x, anchor.y, anchor.z);
                dummy.setDeltaMovement(Vec3.ZERO);
            }
        } else if (!stunned && away) {
            dummy.teleportTo(anchor.x, anchor.y, anchor.z);
        }
        // Not in its first tick: whoever made it stands in front of it and has one pace of time to step aside.
        if (shoots(dummy) && !stunned && dummy.isAlive() && dummy.tickCount > 0
                && dummy.tickCount % ticks(SorceryConfig.WORLD.dummyShotEverySeconds) == 0) {
            shoot(dummy);
        }
        Watch watch = WATCHES.get(dummy);
        if (watch == null) {
            // Never hit and not stunned: nothing to count, and no entry is made for it.
            return;
        }
        watch.stun.tick(stunned).ifPresent(ticks -> {
            ServerPlayer attacker = watch.lastAttacker == null || dummy.getServer() == null
                ? null : dummy.getServer().getPlayerList().getPlayer(watch.lastAttacker);
            if (attacker != null) {
                FightLog.add(attacker, FightLogText.stunEnded(kindOf(dummy).shownName(), ticks),
                    ticks + " ticks. Stuns that follow each other without a gap are counted as one.");
            }
        });
    }

    /**
     * A dummy that flies does nothing by itself. Epic Fight gives every husk its fighting goals when it joins the world, and a
     * reload of the world gives it the game's own again, so they are taken away whenever there are any.
     */
    private static void hasNoWill(Husk dummy) {
        if (!dummy.goalSelector.getAvailableGoals().isEmpty()) {
            dummy.goalSelector.removeAllGoals(goal -> true);
        }
        if (!dummy.targetSelector.getAvailableGoals().isEmpty()) {
            dummy.targetSelector.removeAllGoals(goal -> true);
        }
        if (dummy.getTarget() != null) {
            dummy.setTarget(null);
        }
    }

    /** An ordinary arrow straight ahead, from the height of its eyes. Nobody can pick it up: a place where it shoots for minutes must not hand out arrows. */
    private static void shoot(Husk dummy) {
        Arrow arrow = new Arrow(dummy.level(), dummy, new ItemStack(Items.ARROW), null);
        arrow.shootFromRotation(dummy, 0.0F, dummy.getYHeadRot(), 0.0F, SHOT_SPEED, 0.0F);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        dummy.level().addFreshEntity(arrow);
    }

    /** A setting in seconds as whole ticks, one at least. */
    private static int ticks(ModConfigSpec.DoubleValue seconds) {
        return Math.max(1, (int) Math.round(seconds.get() * 20.0D));
    }

    /** The name over its head: its kind, and in red that it is stunned or down for as long as it is. Set only when that changes. */
    private static void says(Husk dummy, Helpless now) {
        if (SAID.get(dummy) == now) {
            return;
        }
        SAID.put(dummy, now);
        dummy.setCustomName(nameOf(kindOf(dummy), now));
    }

    /** What stands over a dummy's head. Public for the server tests. */
    public static Component nameOf(Kind kind, Helpless now) {
        return now == Helpless.NO ? Component.literal(kind.shownName()) : Component.literal(kind.shownName() + now.words).withStyle(ChatFormatting.RED);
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
