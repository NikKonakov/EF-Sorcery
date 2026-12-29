package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.FlashComing;
import com.sorcery.epicfightsorcery.combat.flash.FlashComingPayload;
import com.sorcery.epicfightsorcery.combat.flash.FlashForesight;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * A look ahead, a moment before a blow that would be a Black Flash ({@link FlashForesight}): is somebody there whom it can reach?
 * <ul>
 *   <li>Nobody: nothing happens, and the special goes on. When it meets nobody it is a miss like any other, and the gauge stays full.</li>
 *   <li>Somebody: the two fighters are told, so that what is seen before a Black Flash begins only when one can come.</li>
 *   <li>Somebody, and the fighter is in the Zone: the feet of the enemy stand as well until the blow has passed. He can still block, dodge and
 *       strike. The way into the Zone has to be earned without that help.</li>
 * </ul>
 * It decides nothing about the blow: that one lands or misses by its own hit box, and whoever runs into it later still gets the Black Flash.
 */
public final class FlashCheck {
    private FlashCheck() {}

    private static final ResourceLocation FEET_STAND = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "flash_holds_the_feet");
    private static final List<Holder<Attribute>> STEP_AND_JUMP = List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH);
    /** Blocks ahead of the place where he will stand at the blow, up to the middle of the enemy: the length of an arm and what he goes further than drawn. */
    private static final double ARM = 2.2;
    /** Whom the move has chosen may be so far off; he is on his way to him. */
    private static final double CHOSEN = 3.5;

    /**
     * Server. What the look ahead of a special has found.
     *
     * @param part   the part of the special whose blow it is
     * @param passes seconds in its clip after which the blow can land no more
     */
    record Seen(LivingEntity target, SpecialCast.Part part, float passes) {}

    /** Called by {@link SpecialMoves#init}. */
    static void init() {
        NeoForge.EVENT_BUS.addListener(FlashCheck::afterHisTick);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(FlashComingPayload.TYPE, FlashComingPayload.STREAM_CODEC, FlashCheck::onComing);
    }

    /** Client. No client-only class is used, so a dedicated server may load this. */
    private static void onComing(FlashComingPayload payload, IPayloadContext context) {
        context.player().setData(SorceryAttachments.FLASH_COMING, FlashComing.of(payload, context.player().level().getGameTime()));
    }

    /** Client, for {@code client/LegsInThePause}: is he the one whose feet stand? */
    public static boolean holdsHisFeet(Player player) {
        return player.hasData(SorceryAttachments.FLASH_COMING)
            && player.getData(SorceryAttachments.FLASH_COMING).holds(player.getId(), player.level().getGameTime());
    }

    // =====================================================================
    // The look ahead
    // =====================================================================

    /**
     * Server, in every tick of a special.
     *
     * @param time seconds in the clip that plays, 0 while he still blends into it
     */
    static void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        if (cast.foreseen != null) {
            if (!cast.foreseenIsOver && (cast.flash != null || cast.part != cast.foreseen.part() || time > cast.foreseen.passes())) {
                isOver(player, cast);
            }
            return;
        }
        if (cast.flash != null || cast.part == SpecialCast.Part.MISSED || !Strengthened.hasEnergyForABlackFlash(player, cast) || !(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip)) {
            return;
        }
        Phase blow = BlackFlash.blowThatDelivers(player, clip).orElse(null);
        if (blow == null || clip.hitOf(blow) == SpecialHit.COUNTER_SHOT && !cast.hooksTheShooter) {
            // The long lunge at a shooter is the same kind of blow, and never a Black Flash.
            return;
        }
        float seconds = clip.secondsUntil(patch, SpecialMoves.shorterWindUp(patch, clip), time, blow.preDelay);
        if (!FlashForesight.asks(seconds) || !BlackFlash.staysReadyFor(player, FlashForesight.ticks(seconds))) {
            return;
        }
        LivingEntity target = whoIsThere(patch, cast, clip, time, blow);
        if (target == null || !mayBeShown(player, target)) {
            return;
        }
        cast.foreseen = new Seen(target, cast.part, blow.contact);
        int held = Zone.isIn(player) && !isOffForTest(player) && canBeHeld(target) ? FlashForesight.holdTicks(seconds, clip.clock(patch).secondsBetween(blow.preDelay, blow.contact)) : 0;
        if (held > 0) {
            holdsTheFeet(target, held);
        }
        tells(player, target, FlashForesight.ticks(seconds), held);
        FightLog.note(player, "Black Flash: " + target.getName().getString() + " is in reach" + (held > 0 ? ", and in the Zone his feet stand." : "."));
    }

    /** Server. The special has landed, missed or ended, or he has broken it off. */
    static void isOver(ServerPlayer player, SpecialCast cast) {
        if (cast.foreseen == null || cast.foreseenIsOver) {
            return;
        }
        LivingEntity target = cast.foreseen.target();
        cast.foreseenIsOver = true;
        letsGo(target);
        if (cast.flash == null) {
            tells(player, target, 0, 0);
        }
    }

    /** Whom the blow would reach if he stood still from now on; null for nobody. */
    @Nullable
    private static LivingEntity whoIsThere(ServerPlayerPatch patch, SpecialCast cast, SpecialAnimation clip, float time, Phase blow) {
        ServerPlayer player = patch.getOriginal();
        if (cast.target != null && cast.target.isAlive() && cast.target.level() == player.level() && cast.target.distanceTo(player) <= CHOSEN) {
            return player.hasLineOfSight(cast.target) ? cast.target : null;
        }
        if (cast.move == SpecialMove.CHASE_ROUND) {
            // He is on his way round the enemy and looks past him.
            return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(ARM),
                    other -> other.isAlive() && other.isPickable() && BlowTargets.mayHurt(player, other) && player.hasLineOfSight(other))
                .stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
        }
        double way = cast.part == SpecialCast.Part.RUSH ? SpecialAims.RUSH_FINDS : ARM + Math.max(0.0, SpecialPaths.drawn(clip, time, blow.preDelay));
        return SpecialPaths.whoTakesTheBlow(player, patch.getYRot(), way).map(SpecialPaths.Ahead::who).filter(player::hasLineOfSight).orElse(null);
    }

    /** What is seen before the blow must not tell of somebody he cannot see. */
    private static boolean mayBeShown(ServerPlayer player, LivingEntity other) {
        return !(other instanceof ArmorStand) && !other.isInvisible() && BlowTargets.mayHurt(player, other);
    }

    private static void tells(ServerPlayer player, LivingEntity target, int ticks, int heldFor) {
        FlashComingPayload said = new FlashComingPayload(player.getId(), target.getId(), ticks, heldFor);
        for (ServerPlayer one : target instanceof ServerPlayer other ? List.of(player, other) : List.of(player)) {
            if (one.connection != null) {
                PacketDistributor.sendToPlayer(one, said);
            }
        }
    }

    // =====================================================================
    // The feet
    // =====================================================================

    /** Somebody big does not give way to a fist, whoever is in the air has no foot on the floor, and whoever rides stands on none of his own. */
    private static boolean canBeHeld(LivingEntity target) {
        return !BlackFlash.isTooHeavy(target) && target.onGround() && !target.isPassenger();
    }

    /**
     * Neither a step nor a jump for so long. A player's own game moves him, so there his keys are held back ({@code client/LegsInThePause}), which
     * leaves his view as it is.
     */
    private static void holdsTheFeet(LivingEntity target, int ticks) {
        if (target instanceof Player) {
            return;
        }
        target.setData(SorceryAttachments.FEET_HELD_UNTIL, target.level().getGameTime() + ticks);
        for (Holder<Attribute> each : STEP_AND_JUMP) {
            AttributeInstance value = target.getAttribute(each);
            if (value != null) {
                value.removeModifier(FEET_STAND);
                // "Transient": the game does not save it.
                value.addTransientModifier(new AttributeModifier(FEET_STAND, -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    private static void letsGo(LivingEntity target) {
        if (!target.hasData(SorceryAttachments.FEET_HELD_UNTIL)) {
            return;
        }
        target.removeData(SorceryAttachments.FEET_HELD_UNTIL);
        for (Holder<Attribute> each : STEP_AND_JUMP) {
            AttributeInstance value = target.getAttribute(each);
            if (value != null) {
                value.removeModifier(FEET_STAND);
            }
        }
    }

    /** Server. He is free by the clock too, whatever has become of the fighter. */
    private static void afterHisTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity target && !target.level().isClientSide() && target.hasData(SorceryAttachments.FEET_HELD_UNTIL)
                && target.level().getGameTime() >= target.getData(SorceryAttachments.FEET_HELD_UNTIL)) {
            letsGo(target);
        }
    }

    // =====================================================================
    // For tests
    // =====================================================================

    /** Server. Whom the special that runs has seen before its blow. Public for the GameTests. */
    public static Optional<LivingEntity> seenBy(ServerPlayer player) {
        return Optional.ofNullable(SpecialMoves.castOf(player).foreseen).map(Seen::target);
    }

    /** Server. Do the feet of this mob stand? Public for the GameTests. */
    public static boolean holdsTheFeetOf(LivingEntity target) {
        return target.hasData(SorceryAttachments.FEET_HELD_UNTIL);
    }

    /** Server. Does this player hold nobody's feet in the Zone, to test? */
    public static boolean isOffForTest(ServerPlayer player) {
        return player.hasData(SorceryAttachments.NO_FLASH_CHECK_FOR_TEST) && player.getData(SorceryAttachments.NO_FLASH_CHECK_FOR_TEST);
    }

    /** {@code /sorcery test flashcheck}. */
    public static void toggleForTest(ServerPlayer player) {
        boolean off = !isOffForTest(player);
        player.setData(SorceryAttachments.NO_FLASH_CHECK_FOR_TEST, off);
        FightLog.add(player, off ? "The feet of the enemy before a Black Flash in the Zone: free" : "The feet of the enemy before a Black Flash in the Zone: held", "");
    }
}
