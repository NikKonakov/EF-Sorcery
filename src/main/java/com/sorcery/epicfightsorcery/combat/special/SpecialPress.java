package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.combat.fist.SeriesEnd;
import com.sorcery.epicfightsorcery.combat.fist.SorcererFist;
import com.sorcery.epicfightsorcery.combat.fist.SprintHit;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.rules.Airborne;
import com.sorcery.epicfightsorcery.combat.rules.Stamina;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.energy.vow.CrushingTide;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.Arrays;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What the special key would give right now: which move fits what he does, whether it may begin, and what it costs. Both
 * sides ask here, the slot and the press alike. The choice itself is {@link SpecialRules}, plain Java; this class tells it
 * what the player is doing. {@link SpecialMoves} then runs the move.
 */
public final class SpecialPress {
    private SpecialPress() {}

    /** Epic Fight's number for the part of an attack in which its hit window has closed. */
    private static final int AFTER_THE_BLOW = 3;

    // =====================================================================
    // Which move, and may it start? Both sides ask.
    // =====================================================================

    /** The style of the bare hands that swing right now; empty for a Human and for a weapon in either hand. */
    public static Optional<FightingStyle> styleInHand(PlayerPatch<?> patch) {
        return patch.isMirrorMode() ? Optional.empty()
            : SorcererFist.styleOf(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND));
    }

    /**
     * Whether that hand is really empty. A block, a torch or shears in it swing as fists too (roadmap row 3.1), but
     * they are there to work with: the left button goes on digging with them ({@code client/dig/BattleDig}).
     */
    public static boolean hasBareFists(PlayerPatch<?> patch) {
        return patch.getOriginal().getMainHandItem().isEmpty() && styleInHand(patch).isPresent();
    }

    /** The special the key would give now without a movement key, whether or not the player is free to start it. */
    public static Optional<SpecialMove> moveNow(PlayerPatch<?> patch) {
        return moveNow(patch, ChaseRules.Held.NONE);
    }

    /** The same with this movement key held. */
    public static Optional<SpecialMove> moveNow(PlayerPatch<?> patch, ChaseRules.Held held) {
        // While his own picture stands a special would meet somebody whom nothing can hurt.
        return moveAsked(patch, held).filter(move -> SpecialCooldowns.isReady(patch.getOriginal(), move) && !FlashHold.isHeld(patch.getOriginal()));
    }

    /** The special this movement key asks for now, also when its cooldown is not over. Then the key gives nothing, and no other special in its place. */
    private static Optional<SpecialMove> moveAsked(PlayerPatch<?> patch, ChaseRules.Held pressed) {
        ChaseRules.Held held = keyAtHisStep(patch, AnswerStance.keyThatCounts(patch.getOriginal(), pressed));
        Optional<SpecialMove> afterADodge = SideAfterDodge.of(patch, held).map(SideAfterDodge.Aim::move);
        if (afterADodge.isPresent()) {
            return afterADodge.filter(move -> !SpecialForms.isOff(patch.getOriginal(), move, SpecialCard.Form.ORDINARY));
        }
        SpecialRules.Situation situation = situation(patch);
        if (situation.isInTheAir() && SpecialMoves.isPlaying(patch, SorcerySpecials.RISING_UPPERCUT.registryName().toString())) {
            return Optional.empty(); // The kick at the top belongs to the strengthened uppercut, which comes with a later step.
        }
        // A hit has just landed: what follows it in this style. In the air only the leaps of the chase do.
        Optional<SpecialMove> followUp = situation == SpecialRules.Situation.NONE ? Optional.empty()
            : Chasing.next(patch, held).filter(move -> move.isLeap() || !situation.isInTheAir());
        return (followUp.isPresent() ? followUp
            : styleInHand(patch).flatMap(style -> SpecialRules.pick(style, situation, held, Chasing.isInASeries(patch), move -> canBegin(patch, move, held)))
                .filter(move -> isOpen(patch, move))
                .filter(move -> !SpecialRules.onlyFromNeutral(move) || !Chasing.isInASeries(patch)))
            .filter(move -> hasStaminaFor(patch, move) && !SpecialForms.isOff(patch.getOriginal(), move, SpecialCard.Form.ORDINARY));
    }

    /** Has he this special at his step of the style ladder ({@link SpecialRules#isOpen})? */
    static boolean isOpen(PlayerPatch<?> patch, SpecialMove move) {
        return styleInHand(patch).filter(style -> SpecialRules.isOpen(style, SorceryPlayers.view(patch.getOriginal()).styleStep(), move)).isPresent();
    }

    static ChaseRules.Held keyAtHisStep(PlayerPatch<?> patch, ChaseRules.Held held) {
        return styleInHand(patch).map(style -> SpecialRules.keyAt(style, SorceryPlayers.view(patch.getOriginal()).styleStep(), held)).orElse(held);
    }

    /** From standing: may the move that belongs to this movement key begin, or does the key give the one without a key ({@link SpecialRules#pick})? */
    private static boolean canBegin(PlayerPatch<?> patch, SpecialMove move, ChaseRules.Held held) {
        return canBeginNow(patch, move) && Chasing.hasTheWay(patch, move, held);
    }

    /** Is its cooldown over, and is there stamina for it? */
    static boolean canBeginNow(PlayerPatch<?> patch, SpecialMove move) {
        return SpecialCooldowns.isReady(patch.getOriginal(), move) && hasStaminaFor(patch, move);
    }

    /** A little is enough: a special takes what is there ({@link Stamina}), so that a series does not stop in the middle. */
    private static boolean hasStaminaFor(PlayerPatch<?> patch, SpecialMove move) {
        return patch.hasStamina(Math.min(staminaFor(patch, move), SorceryConfig.SPECIAL.minStaminaToStart.get().floatValue()));
    }

    /**
     * Does the Focus pay for it? His client does not ask whether he has called for the Focus, so it may show a special for which the server then
     * finds no stamina, and never hides one that he can do.
     */
    private static boolean focusPaysFor(PlayerPatch<?> patch, SpecialMove move) {
        if (patch.getOriginal() instanceof ServerPlayer player) {
            return SpecialCharge.carriesEnergy(player, move);
        }
        SorceryView view = SorceryPlayers.view(patch.getOriginal());
        return SpecialRules.carriesEnergy(true, view.styleStep(), SorceryConfig.SPECIAL.energyFrom(), view.own().map(SorceryView.Own::focus).orElse(0.0F),
            SpecialCharge.priceBefore(view.styleStep(), move, false));
    }

    /**
     * Both sides. Is this press gone, or does Epic Fight keep it for 8 ticks and try again? The rules are in {@link SpecialRules#isGone}.
     * A press for a special that waits for its cooldown is also heard by whoever pressed ({@link #tellsItIsNotReady}).
     */
    static void forgetsAPressForNothing(SkillCastEvent event) {
        if (!(event.getSkillContainer().getSkill() instanceof StyleSpecialSkill) || event.getArguments() == null
                || StyleDefense.takesTheSpecialKey(event.getPlayerPatch())) {
            return;
        }
        PlayerPatch<?> patch = event.getPlayerPatch();
        ChaseRules.Held held = ChaseRules.Held.read(event.getArguments().getInt(StyleSpecialSkill.HELD));
        // What the key gives now has to wait, or what it will give once the hit he is in has landed.
        boolean waits = moveAsked(patch, held).filter(move -> !SpecialCooldowns.isReady(patch.getOriginal(), move)).isPresent()
            || patch.getEntityState().getLevel() < AFTER_THE_BLOW && Chasing.willHaveToWait(patch, held);
        tellsItIsNotReady(patch, waits);
        if (SpecialRules.isGone(patch.isLogicalClient(), waits,
                patch.getEntityState().canUseSkill() && moveNow(patch, held).isEmpty() && Chasing.isInASeries(patch))) {
            event.cancel();
        }
    }

    /** The tick of his own life at which the player of this client last heard that a special is not ready. Only his own presses are counted here. */
    private static int notReadyHeardAt = Integer.MIN_VALUE;

    /**
     * The player's own client. He pressed for a special that waits, or early for one that will have to: two dull knocks, for him alone, where the
     * cooldown is what keeps the special from beginning ({@link SpecialRules#tellsItIsNotReady}). The client plays it, because only it sees every press: one that gives nothing is
     * never sent to the server. No client-only class is used, so a dedicated server may load this.
     */
    private static void tellsItIsNotReady(PlayerPatch<?> patch, boolean waits) {
        Player player = patch.getOriginal();
        if (!player.isLocalPlayer()) {
            return;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        // Out of the landing of a leap the next leap may begin, so there the cooldown alone is in its way.
        boolean inASpecial = !playing.isEnd() && playing.getRealAnimation().get() instanceof SpecialAnimation
            && goesOnNow(patch) != GoesOn.LEAP && !patch.getEntityState().canUseSkill();
        boolean free = !FlashHold.isHeld(player) && !waitsForTheLanding(patch)
            && (patch.getEntityState().canUseSkill() || patch.getEntityState().getLevel() > 0);
        // A new player object, after a death or in another world, counts its ticks from the start again.
        long since = notReadyHeardAt == Integer.MIN_VALUE ? -1 : (long) player.tickCount - notReadyHeardAt;
        if (SpecialRules.tellsItIsNotReady(waits, inASpecial, free, since, Math.round(SorceryConfig.SPECIAL.notReadySoundSeconds.get() * 20.0))) {
            notReadyHeardAt = player.tickCount;
            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), SorcerySounds.SPECIAL_NOT_READY.get(), player.getSoundSource(), 1.0F, 1.0F, false);
        }
    }

    /**
     * What this move costs him in stamina, before the Zone ({@link Stamina#priceFactor}); 0 when the Focus pays, and in creative mode, where Epic
     * Fight takes none for a dodge either. As for a dodge, heavy armor makes it dearer. Public for the GameTests.
     */
    public static float staminaFor(PlayerPatch<?> patch, SpecialMove move) {
        if (patch.getOriginal().isCreative() || focusPaysFor(patch, move)) {
            return 0.0F;
        }
        float price = patch instanceof ServerPlayerPatch server && ZoneForm.changes(server, move) ? SorceryConfig.SPECIAL.staminaInTheZone.get().floatValue()
            : SorceryConfig.SPECIAL.staminaOf(move);
        return patch.getModifiedStaminaConsume(price * SorceryConfig.BALANCE.number(ProfileNumber.SPECIAL_STAMINA_FACTOR));
    }

    /** The special whose icon the slot shows ({@link SpecialRules#shown}), also while it waits for its cooldown; empty for a Human and with a weapon in hand. */
    public static Optional<SpecialMove> moveShown(PlayerPatch<?> patch, ChaseRules.Held held) {
        return styleInHand(patch).flatMap(style -> SpecialRules.shown(style, SorceryPlayers.view(patch.getOriginal()).styleStep(), moveAsked(patch, held)));
    }

    /**
     * Both sides. Right after the last hit of a series he can do nothing ({@link SeriesEnd}), but for one thing: the special
     * that follows it, when it has landed, or the kick from behind, when a shield has stopped it. Whichever movement key is held.
     */
    public static boolean endsTheSeries(PlayerPatch<?> patch) {
        // Not while the blow itself is still going on.
        return patch.getEntityState().getLevel() == AFTER_THE_BLOW && BlowPause.isInEndlag(patch)
            && Arrays.stream(ChaseRules.Held.values()).anyMatch(held -> followsTheHit(patch, held));
    }

    /** The hit that has just landed has opened a special for this key, and that one does not have to wait. */
    private static boolean followsTheHit(PlayerPatch<?> patch, ChaseRules.Held held) {
        return Chasing.next(patch, held).filter(move -> SpecialCooldowns.isReady(patch.getOriginal(), move)).isPresent();
    }

    /** True when the punch, dodge or other clip the player is in lets a special follow, whichever movement key is held. */
    public static boolean mayFollow(PlayerPatch<?> patch) {
        return Arrays.stream(ChaseRules.Held.values()).anyMatch(held -> mayFollow(patch, held));
    }

    /** The same with this movement key held: out of a hit that a shield stopped, only the kick from behind comes at once. */
    static boolean mayFollow(PlayerPatch<?> patch, ChaseRules.Held held) {
        GoesOn early = goesOnNow(patch);
        if (early != null) {
            return early == GoesOn.LEAP && Chasing.nextLeap(patch, held).isPresent();
        }
        if (BlowPause.isInEndlag(patch) && !followsTheHit(patch, held)) {
            return false;
        }
        // The pause after a hit is there to decide in: a special may end the series out of it, at every step.
        boolean inAction = patch.getEntityState().inaction() && !BlowPause.hasBegun(patch);
        // A hit out of a sprint opens no series at once: only the leap follows it, also from Rhythm on.
        boolean closesTheDistance = inAction && patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof SprintHit;
        return Chasing.nextLeap(patch, held).isPresent() || !closesTheDistance && SpecialRules.mayFollow(SorceryPlayers.view(patch.getOriginal()).styleStep(),
            inAction);
    }

    /** Both sides. He still lands after a special that has hit: what may he begin already? Null for nothing, and when he is free or in no such move. */
    @Nullable
    private static GoesOn goesOnNow(PlayerPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return !playing.isEnd() && playing.getAnimation().get() instanceof SpecialAnimation clip ? clip.goesOnAt(patch, playing.getElapsedTime()) : null;
    }

    /** Both sides. He still lands after a leap that has hit, and the next one may begin already, with one of the movement keys. */
    public static boolean leapsOn(PlayerPatch<?> patch) {
        return goesOnNow(patch) == GoesOn.LEAP && mayFollow(patch);
    }

    /**
     * Both sides. A blow has thrown him up or over an edge, and he is not down again: the special key gives nothing, and a press
     * is kept until he lands ({@code client/EarlyPunch}). Out of a small hop it begins at once, or every push would cost him his answer.
     */
    public static boolean waitsForTheLanding(PlayerPatch<?> patch) {
        Player player = patch.getOriginal();
        return player.isAlive() && !player.isInWater() && !player.isInLava() && !player.onClimbable() && isInTheThrow(player);
    }

    private static boolean isInTheThrow(Player player) {
        if (player.onGround() || !Airborne.isThrown(player)) {
            return false;
        }
        // His own client knows how fast he still rises, so there the throw counts from its first moment.
        double rises = player.isLocalPlayer() ? Math.max(0.0, player.getDeltaMovement().y) : 0.0;
        return SpecialRules.stillRises(rises) > SpecialRules.SMALL_HOP_BLOCKS
            || player.level().noCollision(player, player.getBoundingBox().move(0.0, -SpecialRules.SMALL_HOP_BLOCKS, 0.0));
    }

    /**
     * Both sides. He stands or walks on dry ground with empty hands, in no move and in no series: a long move of the skill key may begin in
     * place of the special ({@code energy/skills/Rubble}).
     */
    public static boolean standsFree(PlayerPatch<?> patch) {
        return hasBareFists(patch) && situation(patch) == SpecialRules.Situation.STANDING && !patch.getOriginal().isInWater()
            && !patch.getEntityState().inaction() && !Chasing.isInASeries(patch);
    }

    static SpecialRules.Situation situation(PlayerPatch<?> patch) {
        Player player = patch.getOriginal();
        boolean fightsInWater = CrushingTide.fightsInWater(player);
        boolean canAct = player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isFallFlying()
            && !player.getAbilities().flying && (!player.isSwimming() || fightsInWater) && !player.isInLava() && !player.onClimbable()
            && (player.onGround() || !player.isInWater() || fightsInWater);
        if (canAct && isInTheThrow(player)) {
            return SpecialRules.Situation.NONE;
        }
        // Thrown off the floor by a blow he has not jumped, and he does not run either.
        boolean thrown = Airborne.isThrown(player);
        // The water carries him as a floor does.
        boolean floorNear = player.onGround() || thrown || fightsInWater
            || !player.level().noCollision(player, player.getBoundingBox().move(0.0, -SpecialRules.AIR_FROM_BLOCKS, 0.0));
        return SpecialRules.situation(canAct, floorNear, player.isSprinting() && !thrown ? sprintTicks(patch) : 0, player.fallDistance);
    }

    /**
     * For how many ticks the player has been sprinting. Epic Fight counts them on the server only:
     * on a client its count is always 0, so the player's own client keeps one itself. That one does
     * not begin anew when a special starts, which nobody sees: the move plays longer than
     * {@link SpecialRules#SPRINT_TICKS}.
     */
    private static int sprintTicks(PlayerPatch<?> patch) {
        return patch.isLogicalClient() ? patch.getOriginal().getData(SorceryAttachments.CLIENT_SPRINT_TICKS) : patch.getSprintTickCount();
    }
}
