package com.sorcery.epicfightsorcery.effects.moments;

import com.sorcery.epicfightsorcery.energy.focus.ChargeEffects;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Tells every client near what a move, mostly one with cursed energy, has just done, so that it can be drawn:
 * one method for each {@link FxMoment}. A rule calls it once, after it is done, with the values it
 * has used. What it looks like is decided in {@code client/fx/SpecialFxClient}.
 */
public final class SpecialFx {
    private SpecialFx() {}

    /** What a client draws for a moment. Set by the client-only code; on a dedicated server nobody sets it. */
    private static volatile Consumer<SpecialFxPayload> clientSide = payload -> {};

    /** So many moments are kept for tests: more than any move sends. */
    private static final int KEEPS = 64;
    /** The moments that were sent last, to anybody, the newest first. Only GameTests read them: their players have no client that could answer. */
    private static final Deque<SpecialFxPayload> LAST_SENT = new ArrayDeque<>();

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(SpecialFxPayload.TYPE, SpecialFxPayload.STREAM_CODEC, SpecialFx::onPayload);
    }

    /** Runs on the client. It names no client-only class, so a dedicated server can load it. */
    private static void onPayload(SpecialFxPayload payload, IPayloadContext context) {
        clientSide.accept(payload);
    }

    /** Called once by the client-only code: how a moment is drawn. */
    public static void onClient(Consumer<SpecialFxPayload> handler) {
        clientSide = handler;
    }

    // =====================================================================
    // The moments
    // =====================================================================

    /**
     * Server. A parry has filled this player's Focus.
     *
     * @param clip   the recoil that plays, or empty when the weapon has none
     * @param filled how much the Focus grew, 0 to 1. Nothing is sent for 0
     */
    public static void focusFilled(ServerPlayer player, Optional<ResourceLocation> clip, float filled) {
        if (!(filled > 0.0F) || ChargeEffects.hidden(player)) {
            return;
        }
        Vec3 fists = ChargeEffects.fists(player);
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        send(player, new SpecialFxPayload(FxMoment.FOCUS_FILLED, FxShape.NONE, player.getId(), clip, 0, List.of(),
            fists.x, fists.y, fists.z, (float) ahead.x, (float) ahead.y, (float) ahead.z, 0.0F, 0.0F, 0.0F, filled, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** Server. The stance is complete: the energy round this player runs into his fists. */
    public static void energyGathered(ServerPlayer player) {
        ofTheBody(player, FxMoment.ENERGY_GATHERED, 0);
    }

    /** Server. Cursed energy bursts out of both his fists. */
    public static void energyBreaksOut(ServerPlayer player) {
        ofTheBody(player, FxMoment.ENERGY_BREAKS_OUT, 0);
    }

    /** Server. This player has reached a new step. */
    public static void newStep(ServerPlayer player) {
        ofTheBody(player, FxMoment.NEW_STEP, 0);
    }

    /** Server. The hold of this player's Black Flash is over and the struck enemy flies far: black clots stay behind him. */
    public static void flashThrows(ServerPlayer player, Entity struck) {
        aboutAnother(player, struck, FxMoment.FLASH_THROWS, 0);
    }

    /** Server. The blow of a Black Flash has thrown somebody else too: he leaves a thinner trail. The number of the blow, 1, tells the two apart. */
    public static void flashThrowsAnother(ServerPlayer player, Entity thrown) {
        aboutOthers(player, List.of(thrown), FxMoment.FLASH_THROWS, Vec3.ZERO, 1, 0.0F, 0);
    }

    /** Server. The hold is over and the struck enemy is too heavy to fly. @param way of the blow, one block long and level */
    public static void flashStaysIn(ServerPlayer player, Entity struck, Vec3 way) {
        aboutOthers(player, List.of(struck), FxMoment.FLASH_STAYS_IN, way, 0, 0.0F, 0);
    }

    /** Server. The hold is over and the struck body cannot move at all: the energy goes on behind it for so many blocks. */
    public static void flashGoesThrough(ServerPlayer player, Entity struck, Vec3 way, double blocks) {
        send(player, new SpecialFxPayload(FxMoment.FLASH_GOES_THROUGH, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(struck.getId()),
            struck.getX(), struck.getY(), struck.getZ(), (float) way.x, (float) way.y, (float) way.z, (float) blocks, 0.0F, 0.0F, 0.0F, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /**
     * Server. The hold is over and all the energy goes into the ground under the struck enemy, who is not thrown.
     *
     * @param floor  the place on the floor
     * @param blocks how far round it the ground breaks
     */
    public static void flashBreaksTheGround(ServerPlayer player, Vec3 floor, double blocks) {
        send(player, new SpecialFxPayload(FxMoment.FLASH_BREAKS_GROUND, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
            floor.x, floor.y, floor.z, 0.0F, 0.0F, 0.0F, (float) blocks, 0.0F, 0.0F, 0.0F, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** Server. The struck enemy carries the mark of the Black Flash for so many ticks; asked again, the longer one counts. 0 = he carries none. */
    public static void flashMarks(ServerPlayer player, Entity struck, int ticks) {
        aboutAnother(player, struck, FxMoment.FLASH_MARKS, ticks);
    }

    /** Server. This player has dodged a blow of this enemy at the last moment. */
    public static void dodgedInTime(ServerPlayer player, Entity striker) {
        if (!ChargeEffects.hidden(player)) {
            aboutAnother(player, striker, FxMoment.DODGED_IN_TIME, 0);
        }
    }

    /**
     * Server. The energy of this player's blow bursts out of somebody's back.
     *
     * @param place his middle
     * @param way   where it goes, level and one block long
     * @param reach how far, in blocks
     * @param wide  how wide it is there; at him it is one block wide
     */
    public static void burstsThrough(ServerPlayer player, Vec3 place, Vec3 way, double reach, double wide) {
        send(player, new SpecialFxPayload(FxMoment.BURSTS_THROUGH, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
            place.x, place.y, place.z, (float) way.x, (float) way.y, (float) way.z, (float) reach, 1.0F, (float) wide, 0.0F, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** Server. This player has called the Focus for what he does next. */
    public static void focusCalled(ServerPlayer player) {
        ofTheBody(player, FxMoment.FOCUS_CALLED, 0);
    }

    /** Server. A skill of cursed energy with a wind-up begins. Call it after its clip was started. */
    public static void skillBegins(ServerPlayer player) {
        ofTheBody(player, FxMoment.SKILL_BEGINS, 0);
    }

    /**
     * Server. An Outburst of this player lands now.
     *
     * @param met   everybody it meets
     * @param reach blocks from him to its edge
     */
    public static void outburst(ServerPlayer player, List<? extends Entity> met, double reach) {
        send(player, new SpecialFxPayload(FxMoment.OUTBURST, FxShape.NONE, player.getId(), Optional.empty(), 0, met.stream().map(Entity::getId).toList(),
            player.getX(), player.getY(), player.getZ(), 0.0F, 0.0F, 0.0F, (float) reach, 0.0F, 0.0F, 0.0F, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /**
     * Server. An Implosion of this player lands now.
     *
     * @param met   everybody it meets
     * @param heap  where it pulls them to
     * @param reach blocks from him to its edge
     */
    public static void pullsTogether(ServerPlayer player, List<? extends Entity> met, Vec3 heap, double reach) {
        send(player, new SpecialFxPayload(FxMoment.PULLED_TOGETHER, FxShape.NONE, player.getId(), Optional.empty(), 0, met.stream().map(Entity::getId).toList(),
            heap.x, heap.y, heap.z, 0.0F, 0.0F, 0.0F, (float) reach, 0.0F, 0.0F, 0.0F, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** Server. This player goes through bodies from now on, for a moment. */
    public static void slipsAway(ServerPlayer player) {
        ofTheBody(player, FxMoment.SLIPS_AWAY, 0);
    }

    /** Server. The thorns in this player's guard have hurt whoever struck it. */
    public static void thorns(ServerPlayer player, Entity attacker) {
        if (!ChargeEffects.hidden(player)) {
            aboutAnother(player, attacker, FxMoment.THORNS, 0);
        }
    }

    /** Server. This player has broken free, and no blow stuns him for so many ticks. */
    public static void brokeFree(ServerPlayer player, int ticks) {
        ofTheBody(player, FxMoment.BROKE_FREE, ticks);
    }

    /** Server. The dash of this player that begins now is the quick one. */
    public static void quickLegs(ServerPlayer player) {
        ofTheBody(player, FxMoment.QUICK_LEGS, 0);
    }

    /** Server. The same energy in his legs, but it carries him up: until he is on the ground again. The clip of the jump cannot tell the clients that ({@code client/fx/QuickLegsLook}). */
    public static void leapsUp(ServerPlayer player) {
        ofTheBody(player, FxMoment.QUICK_LEGS, new Vec3(0.0, 1.0, 0.0), 0);
    }

    /** Server. The sole of one leg has met the air and throws him up ({@code energy/skills/AirPushes}). */
    public static void pushesOffTheAir(ServerPlayer player, boolean withTheRightLeg) {
        ofTheBody(player, FxMoment.AIR_PUSH, withTheRightLeg ? 0 : 1, Vec3.ZERO, 0);
    }

    /** Server. A parry of this player has led the blow of one enemy into another, and those two fight each other for so many ticks. */
    public static void blowLedAway(ServerPlayer player, Entity striker, Entity other, int ticks) {
        if (!ChargeEffects.hidden(player)) {
            aboutOthers(player, List.of(striker, other), FxMoment.BLOW_LED_AWAY, Vec3.ZERO, 0, 0.0F, ticks);
        }
    }

    /** Server. A wall sends somebody back to this player. @param flew the way he went into it, level and one block long */
    public static void cameBack(ServerPlayer player, Entity target, Vec3 flew) {
        aboutOthers(player, List.of(target), FxMoment.CAME_BACK, flew, 0, 0.0F, 0);
    }

    /** Server. The same in the open, where a seal in the air stands for the wall. */
    public static void sealThrowsBack(ServerPlayer player, Entity target, Vec3 flew) {
        aboutOthers(player, List.of(target), FxMoment.SEAL_THROWS_BACK, flew, 0, 0.0F, 0);
    }

    /** Server. A wall holds somebody this player threw at it, for so many ticks. */
    public static void pinnedToWall(ServerPlayer player, Entity target, Vec3 flew, int ticks) {
        aboutOthers(player, List.of(target), FxMoment.PINNED_TO_WALL, flew, 0, 0.0F, ticks);
    }

    /** Server. A blow of this player went through one enemy and scratched these beside him. */
    public static void pierced(ServerPlayer player, Entity target, List<? extends Entity> scratched) {
        if (!ChargeEffects.hidden(player)) {
            List<Entity> all = new ArrayList<>(scratched);
            all.addFirst(target);
            aboutOthers(player, all, FxMoment.PIERCED, Vec3.ZERO, 0, 0.0F, 0);
        }
    }

    /**
     * Server. A parry of this player turns a shot round at his arm.
     *
     * @param enemy into whom it will fly
     * @param arm   where it turns round
     * @param goes  the way to that enemy, one block long
     * @param speed with which it will fly there, in blocks a tick
     */
    public static void shotTurnsRound(ServerPlayer player, Entity shot, Entity enemy, Vec3 arm, Vec3 goes, double speed) {
        if (!ChargeEffects.hidden(player)) {
            send(player, new SpecialFxPayload(FxMoment.SHOT_TURNS_ROUND, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(shot.getId(), enemy.getId()),
                arm.x, arm.y, arm.z, (float) goes.x, (float) goes.y, (float) goes.z, (float) speed, 0.0F, 0.0F, 0.0F, 0,
                player.level().getGameTime(), player.getRandom().nextInt()));
        }
    }

    /**
     * Server. This player owes somebody so many blows for his life; 0 = the debt is paid.
     *
     * @param creditor himself when the one he owes is not in this world
     * @param bar   how much of his bar is left, 0 to 1
     * @param ticks until it is empty
     */
    public static void owesBlows(ServerPlayer player, Entity creditor, int blows, float bar, int ticks) {
        aboutOthers(player, List.of(creditor), FxMoment.OWES_BLOWS, Vec3.ZERO, blows, bar, ticks);
    }

    /** Server. The raised arms of this player have stopped a blow. @param energyPaid cursed energy has paid for it, or some of it */
    public static void blowBlocked(ServerPlayer player, Entity attacker, boolean energyPaid) {
        if (!ChargeEffects.hidden(player)) {
            aboutOthers(player, List.of(attacker), FxMoment.BLOW_BLOCKED, Vec3.ZERO, 0, energyPaid ? 1.0F : 0.0F, 0);
        }
    }

    /** Server. This player has parried a blow. @param slipsPast he got out of its line, and no arm met it */
    public static void blowParried(ServerPlayer player, Entity attacker, boolean slipsPast) {
        if (!ChargeEffects.hidden(player)) {
            aboutOthers(player, List.of(attacker), FxMoment.BLOW_PARRIED, Vec3.ZERO, 0, slipsPast ? 1.0F : 0.0F, 0);
        }
    }

    /**
     * Server. This player has stopped a shot.
     *
     * @param place where his arm meets it
     * @param goes  where it is sent; {@link Vec3#ZERO} = he gets out of its way
     */
    public static void shotStopped(ServerPlayer player, Entity shot, boolean parried, Vec3 place, Vec3 goes) {
        if (!ChargeEffects.hidden(player)) {
            Vec3 way = goes.normalize();
            send(player, new SpecialFxPayload(FxMoment.SHOT_STOPPED, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(shot.getId()),
                place.x, place.y, place.z, (float) way.x, (float) way.y, (float) way.z, 0.0F, 0.0F, 0.0F, parried ? 1.0F : 0.0F, 0,
                player.level().getGameTime(), player.getRandom().nextInt()));
        }
    }

    /**
     * Server. A blow of this player tears a tiny mob apart. Send it while the mob is still in the world: a client draws the pieces from the mob it knows.
     *
     * @param way  of the blow, one block long
     * @param foot the foot has met him, and not the fist
     */
    public static void tornApart(ServerPlayer player, Entity target, Vec3 way, boolean foot) {
        aboutOthers(player, List.of(target), FxMoment.TORN_APART, way, foot ? 1 : 0, 0.0F, 0);
    }

    /** Server. He winds up for a heavy special. @param clip the one that plays @param ticks until the blow begins */
    public static void windsUp(ServerPlayer player, ResourceLocation clip, int ticks) {
        ofItsClip(player, FxMoment.WINDS_UP, FxShape.NONE, clip, 0.0F, ticks);
    }

    /**
     * Server. The blow of a special begins. Sent for a miss too: the air is torn all the same.
     *
     * @param lands how far the dust goes where he comes down after a leap, in blocks; 0 for none
     */
    public static void blowGoes(ServerPlayer player, ResourceLocation clip, FxShape shape, float lands) {
        ofItsClip(player, FxMoment.BLOW_GOES, shape, clip, lands, 0);
    }

    private static void ofItsClip(ServerPlayer player, FxMoment moment, FxShape shape, ResourceLocation clip, float reach, int ticks) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        send(player, new SpecialFxPayload(moment, shape, player.getId(), Optional.of(clip), 0, List.of(),
            player.getX(), player.getY(), player.getZ(), (float) ahead.x, (float) ahead.y, (float) ahead.z, reach, 0.0F, 0.0F, 0.0F, ticks,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** Server. A blow of this player throws somebody far. @param ticks until he tears off */
    public static void isThrown(ServerPlayer player, Entity target, int ticks) {
        aboutAnother(player, target, FxMoment.IS_THROWN, ticks);
    }

    /** Server. A wall has stopped somebody whom this player has sent into it. @param place on its face @param away from the wall, one block long */
    public static void hitsWall(ServerPlayer player, Entity target, Vec3 place, Vec3 away) {
        send(player, new SpecialFxPayload(FxMoment.HITS_WALL, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(target.getId()),
            place.x, place.y, place.z, (float) away.x, (float) away.y, (float) away.z, 0.0F, 0.0F, 0.0F, 0.0F, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** Server. He drives somebody before him. @param ticks until he lets go of him */
    public static void drivesAhead(ServerPlayer player, Entity target, int ticks) {
        aboutAnother(player, target, FxMoment.DRIVES_AHEAD, ticks);
    }

    /** Server. He has waited for this one's blow, and it has come. @param goesPast it does not meet him */
    public static void wasReady(ServerPlayer player, Entity attacker, boolean goesPast) {
        aboutOthers(player, List.of(attacker), FxMoment.WAS_READY, Vec3.ZERO, goesPast ? 1 : 0, 0.0F, 0);
    }

    /** Server. A parried shot stops at his arm and waits at his shoulder. @param ticks until it falls apart by itself */
    public static void shotKept(ServerPlayer player, Entity shot, Vec3 arm, int ticks) {
        ofShots(player, List.of(shot), FxMoment.SHOT_KEPT, arm, Vec3.ZERO, ticks);
    }

    /** Server. The shot that waited flies off with his blow. @param goes its way, one block long */
    public static void keptShotGoes(ServerPlayer player, Entity shot, Vec3 from, Vec3 goes) {
        ofShots(player, List.of(shot), FxMoment.KEPT_SHOT_GOES, from, goes, 0);
    }

    /** Server. A shot that turned round at his arm has split: these fly beside it. */
    public static void shotScatters(ServerPlayer player, List<? extends Entity> needles, Vec3 from) {
        ofShots(player, needles, FxMoment.SHOT_SCATTERS, from, Vec3.ZERO, 0);
    }

    /** Server. This player has drawn a ring on the ground. @param ticks how long it lies there */
    public static void ringDrawn(ServerPlayer player, Vec3 middle, float reach, int ticks) {
        ofARing(player, FxMoment.RING_DRAWN, middle, Vec3.ZERO, reach, ticks);
    }

    /** Server. His ring has parried. @param out the way out of it there, one block long */
    public static void ringParries(ServerPlayer player, Vec3 at, Vec3 out) {
        ofARing(player, FxMoment.RING_PARRIES, at, out, 0.0F, 0);
    }

    private static void ofARing(ServerPlayer player, FxMoment moment, Vec3 place, Vec3 way, float reach, int ticks) {
        if (!ChargeEffects.hidden(player)) {
            send(player, new SpecialFxPayload(moment, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
                place.x, place.y, place.z, (float) way.x, (float) way.y, (float) way.z, reach, 0.0F, 0.0F, 0.0F, ticks,
                player.level().getGameTime(), player.getRandom().nextInt()));
        }
    }

    /** Server. The Cursed shroud lies round him. @param ticks how long; 0 = it gave way to another skill */
    public static void shrouded(ServerPlayer player, int ticks) {
        ofTheBody(player, FxMoment.SHROUDED, ticks);
    }

    /** Server. He senses these, the nearest first, and which way the nearest Cursed mob is. Only his own game hears of it. */
    public static void senses(ServerPlayer player, List<? extends Entity> seen, Optional<? extends Entity> cursed, int ticks) {
        Vec3 place = cursed.map(mob -> mob.getBoundingBox().getCenter()).orElse(player.position());
        SpecialFxPayload payload = new SpecialFxPayload(FxMoment.SENSES, FxShape.NONE, player.getId(), Optional.empty(), 0, seen.stream().map(Entity::getId).toList(),
            place.x, place.y, place.z, 0.0F, 0.0F, 0.0F, cursed.map(mob -> Math.max(1.0F, mob.distanceTo(player))).orElse(0.0F), 0.0F, 0.0F, 0.0F, ticks,
            player.level().getGameTime(), player.getRandom().nextInt());
        keep(payload);
        PacketDistributor.sendToPlayer(player, payload);
    }

    private static void ofShots(ServerPlayer player, List<? extends Entity> shots, FxMoment moment, Vec3 place, Vec3 way, int ticks) {
        if (!ChargeEffects.hidden(player)) {
            send(player, new SpecialFxPayload(moment, FxShape.NONE, player.getId(), Optional.empty(), 0, shots.stream().map(Entity::getId).toList(),
                place.x, place.y, place.z, (float) way.x, (float) way.y, (float) way.z, 0.0F, 0.0F, 0.0F, 0.0F, ticks,
                player.level().getGameTime(), player.getRandom().nextInt()));
        }
    }

    /** Server. The guard of this player has kept a part of this one's blow. */
    public static void blowKept(ServerPlayer player, Entity attacker) {
        aboutAnother(player, attacker, FxMoment.BLOW_KEPT, 0);
    }

    /** Server. What the guard of this player had kept bursts out ahead. @param wide blocks across at the far end */
    public static void pulseBursts(ServerPlayer player, float yaw, double reach, double wide) {
        Vec3 way = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 chest = player.position().add(0.0, player.getBbHeight() * 0.62, 0.0).add(way.scale(0.5));
        send(player, new SpecialFxPayload(FxMoment.PULSE_BURSTS, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
            chest.x, chest.y, chest.z, (float) way.x, (float) way.y, (float) way.z, (float) reach, 1.0F, (float) wide, 0.0F, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** Server. This one has struck the guard of this player and is slow from now on. */
    public static void isSlowed(ServerPlayer player, Entity attacker) {
        aboutAnother(player, attacker, FxMoment.IS_SLOWED, 0);
    }

    /** Server. A blow of this player wears down the guard and goes past the armor of this one. */
    public static void isCrushed(ServerPlayer player, Entity target) {
        aboutAnother(player, target, FxMoment.IS_CRUSHED, 0);
    }

    /** Server. The fist of this player grows and meets this one out of its reach. */
    public static void fistGrows(ServerPlayer player, Entity target) {
        aboutAnother(player, target, FxMoment.FIST_GROWS, 0);
    }

    private static void aboutAnother(ServerPlayer player, Entity other, FxMoment moment, int ticks) {
        aboutOthers(player, List.of(other), moment, Vec3.ZERO, 0, 0.0F, ticks);
    }

    /** A moment of one or more others. The place is that of the first of them. */
    private static void aboutOthers(ServerPlayer player, List<Entity> others, FxMoment moment, Vec3 way, int blow, float strength, int ticks) {
        Entity first = others.getFirst();
        send(player, new SpecialFxPayload(moment, FxShape.NONE, player.getId(), Optional.empty(), blow, others.stream().map(Entity::getId).toList(),
            first.getX(), first.getY(), first.getZ(), (float) way.x, (float) way.y, (float) way.z, 0.0F, 0.0F, 0.0F, strength, ticks,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** A moment that needs no place: it happens at his own body, and where his fists are each client knows better. */
    private static void ofTheBody(ServerPlayer player, FxMoment moment, int ticks) {
        ofTheBody(player, moment, Vec3.ZERO, ticks);
    }

    /** @param way where it takes him, as a vector of length 1 */
    private static void ofTheBody(ServerPlayer player, FxMoment moment, Vec3 way, int ticks) {
        ofTheBody(player, moment, 0, way, ticks);
    }

    private static void ofTheBody(ServerPlayer player, FxMoment moment, int blow, Vec3 way, int ticks) {
        if (!ChargeEffects.hidden(player)) {
            send(player, new SpecialFxPayload(moment, FxShape.NONE, player.getId(), Optional.empty(), blow, List.of(),
                player.getX(), player.getY(), player.getZ(), (float) way.x, (float) way.y, (float) way.z, 0.0F, 0.0F, 0.0F, 0.0F, ticks,
                player.level().getGameTime(), player.getRandom().nextInt()));
        }
    }

    /**
     * Server. The floor cracks under one foot. For anything bigger there is {@code combat/rules/FloorWave.crack}: Epic Fight's own
     * cracks are never smaller than four or five blocks.
     *
     * @param inTheFloor a place inside the block under the foot
     * @param blocks     how many blocks crack, the nearest first. Nothing is sent for 0
     */
    public static void floorCracked(ServerPlayer player, Vec3 inTheFloor, int blocks) {
        if (blocks > 0) {
            send(player, new SpecialFxPayload(FxMoment.FLOOR_CRACKED, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
                inTheFloor.x, inTheFloor.y, inTheFloor.z, 0.0F, 0.0F, 0.0F, blocks, 0.0F, 0.0F, 0.0F, 0,
                player.level().getGameTime(), player.getRandom().nextInt()));
        }
    }

    /**
     * Server. Stones fly out of a wide crack. Sent before the cracks themselves, because those put a stand-in block in the place of the real one.
     *
     * @param inTheFloor a place inside the block under the middle
     * @param reach      how far the cracks go, in blocks
     */
    public static void floorBursts(ServerPlayer player, Vec3 inTheFloor, double reach) {
        send(player, new SpecialFxPayload(FxMoment.FLOOR_BURSTS, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
            inTheFloor.x, inTheFloor.y, inTheFloor.z, 0.0F, 0.0F, 0.0F, (float) reach, 0.0F, 0.0F, 0.0F, 0,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** Server. A wave of cursed energy runs over the floor. @param ticks until it is at its edge */
    public static void energyRunsOut(ServerPlayer player, Vec3 middle, double reach, int ticks) {
        onTheFloor(player, FxMoment.ENERGY_RUNS_OUT, middle, reach, ticks);
    }

    /** Server. He leaves an image where he stands, for as long as this decoy is there ({@code energy/skills/AfterimageFeint}). */
    public static void leavesAnImage(ServerPlayer player, Entity decoy) {
        aboutAnother(player, decoy, FxMoment.LEAVES_AN_IMAGE, 0);
    }

    /** Server. Something of a move stays at a place: its edge is seen for so many ticks. */
    public static void energyStands(ServerPlayer player, Vec3 middle, double radius, int ticks) {
        onTheFloor(player, FxMoment.ENERGY_STANDS, middle, radius, ticks);
    }

    /** Server. He has landed, and the ground round him is a mire for so many ticks. */
    public static void groundTurnsHeavy(ServerPlayer player, double reach, int ticks) {
        onTheFloor(player, FxMoment.MIRE, player.position(), reach, ticks);
    }

    private static void onTheFloor(ServerPlayer player, FxMoment moment, Vec3 middle, double reach, int ticks) {
        send(player, new SpecialFxPayload(moment, FxShape.NONE, player.getId(), Optional.empty(), 0, List.of(),
            middle.x, middle.y, middle.z, 0.0F, 0.0F, 0.0F, (float) reach, 0.0F, 0.0F, 0.0F, ticks,
            player.level().getGameTime(), player.getRandom().nextInt()));
    }

    /** "Tracking" = the players whose client knows this player, normally everyone who can see them. "AndSelf" adds the player. */
    private static void send(ServerPlayer player, SpecialFxPayload payload) {
        keep(payload);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, payload);
    }

    private static void keep(SpecialFxPayload payload) {
        LAST_SENT.addFirst(payload);
        if (LAST_SENT.size() > KEEPS) {
            LAST_SENT.removeLast();
        }
    }

    /** For tests. Null when nothing was sent since the game started. */
    @Nullable
    public static SpecialFxPayload lastSent() {
        return LAST_SENT.peekFirst();
    }

    /** For tests. What was sent after this one, the oldest first; everything that is kept when it is null or too long ago. */
    public static List<SpecialFxPayload> sentSince(@Nullable SpecialFxPayload before) {
        List<SpecialFxPayload> since = new ArrayList<>();
        for (SpecialFxPayload sent : LAST_SENT) {
            if (sent == before) {
                break;
            }
            since.addFirst(sent);
        }
        return since;
    }
}
