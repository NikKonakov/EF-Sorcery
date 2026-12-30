package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.fist.PhasedClip;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What one special becomes with Focus: the same move, and a new part. One object for each special that begins, so what it has to remember is in its
 * fields. The forms of a style stand together in one file ({@link BaseForms}, {@link BrawlerForms}, {@link PowerhouseForms}, {@link TricksterForms}); {@link Strengthened} is the only one
 * who calls them.
 * <ul>
 *   <li>The energy is in the new part. No late second impact comes on top of it.</li>
 *   <li>It takes the Focus only when the new part really comes ({@link #pays}).</li>
 *   <li>Where the new part would do nothing, as with a golem that nothing holds, the form steps back ({@link #stepsBack}): then the special is
 *       ordinary and sends the late second impact for the usual price.</li>
 *   <li>Focus may be pressed until the ordinary and the strengthened form part ({@link #isInTime}).</li>
 * </ul>
 */
abstract class StrengthenedForm {

    /** The player wants it, and there was enough Focus when he said so. */
    boolean on;
    /** It would do nothing here. */
    boolean stepsBack;
    /** Focus was pressed in the middle of the move, and not before it. */
    boolean pressedLate;
    /** The clip of the part this form has added, as long as {@link SpecialCast.Part#NEW} plays. */
    @Nullable AnimationAccessor<? extends StaticAnimation> clip;

    /** Game time at which its blow has met whom the new part is about. From then on that can be called for half a second. {@link StrengthenedRules#NEVER} before. */
    long landedAt = StrengthenedRules.NEVER;

    /** Ticks until the Focus of a press in this moment would be there; 0 once it has come. {@link #isInTime} is asked for then. */
    int comesIn;
    private static final float TICK = 0.05F;

    /** The game time then. */
    final long whenItComes(ServerPlayer player) {
        return now(player) + this.comesIn;
    }

    /** The time in the clip then, in seconds. */
    final float timeWhenItComes(ServerPlayer player, SpecialCast cast) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return patch == null ? Float.MAX_VALUE : SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast)) + this.comesIn * TICK;
    }

    /** Its new part may still be called for a while after the blow, so a blow that comes before the Focus does no harm. */
    boolean waitsAfterTheBlow() {
        return false;
    }

    /** Can what follows its blow be called for as long as {@link #isInTime} says, and not for half a second as everywhere else? */
    boolean endsByItself() {
        return false;
    }

    /** Blocks that the blow throws him, whatever he weighs and wherever he is, so that the new part finds him; 0 = as without Focus. */
    float throwsSoFar(LivingEntity target) {
        return 0.0F;
    }

    /** Is the energy of this special in the new part, and not in the blow? */
    final boolean carriesTheEnergy() {
        return on && !stepsBack;
    }

    /** The cells of the Focus that the new part takes: what stands on the card of the move. A move that pays in several goes says what one of them costs. */
    int cells(SpecialCast cast) {
        return SpecialCard.of(cast.move).focusCells();
    }

    /**
     * What the Focus has to hold, 0 to 1, for a press in the middle of the special to bring the new part.
     *
     * @param afterTheBlow the press comes when the blow has met somebody
     */
    float needs(ServerPlayer player, SpecialCast cast, boolean afterTheBlow) {
        return SpecialCharge.ofTheNewPart(player, cast.move, afterTheBlow || LatePress.isLate(cast));
    }

    /** The special begins, and nothing of it is seen yet: a form that looks different from the first picture on takes over here. */
    void takesOver(ServerPlayerPatch patch, SpecialCast cast) {}

    /** Has the part begun that a press may still change? Asked while the clip has not reached its last blow yet, or later by the forms that allow it. */
    boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
        return beforeTheLastBlow;
    }

    /**
     * Would the new part do nothing to him, as to a golem that nothing holds or throws? Asked just before the blow takes his health: then the form
     * steps back, and the blow carries the energy as it does without a form.
     */
    boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
        return false;
    }

    /** Does this blow pass a raised guard that would stop it without Focus? Asked by whether the player wants the form, also when it steps back for this enemy. */
    boolean goesThroughAGuard(SpecialHit hit) {
        return false;
    }

    /**
     * A blow is about to come down on the floor: how many blocks further does its splash reach with this form? Asked with Focus only, and before
     * {@link #meets}, because it decides whom that finds.
     *
     * @param radius blocks it reaches without
     */
    double widens(ServerPlayer player, SpecialCast cast, Vec3 middle, double radius) {
        return 0.0;
    }

    /**
     * The blow is about to land.
     *
     * @param there  whom it will meet, enemies first and the nearest first
     * @param middle where it comes down; the player's place for a blow that does not go into the floor
     * @param radius blocks from there within which it reaches somebody
     */
    void meets(ServerPlayer player, SpecialCast cast, List<LivingEntity> there, Vec3 middle, double radius) {}

    /**
     * The blow has hurt him, and he lives.
     *
     * @param blockBroken it went through his raised guard
     * @return true when the form has done to him what the blow does; false for the ordinary stun and push
     */
    boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
        return false;
    }

    /** Real seconds from now until the new part reaches whoever the blow has just met, so that he waits for it; 0 when it does not come after him. */
    float untilTheNewPart(ServerPlayerPatch patch, SpecialCast cast, float time) {
        return 0.0F;
    }

    /** Is this tiny mob to live until the new part, which tears it apart ({@link TornApart})? Asked before a blow, and only true for the one the form is about. */
    boolean wantsToTear(SpecialCast cast, LivingEntity target) {
        return false;
    }

    /** The blow has met nobody. Does the new part come all the same, for somebody it can reach? Then no ending of a miss begins. */
    boolean goesOnAfterAMiss(ServerPlayer player) {
        return false;
    }

    /** Does it keep all it meets near him? Then the series can go on after it, whoever stood in front of him before. */
    boolean keepsThemNear() {
        return false;
    }

    /** The part of every blow that whoever else stands in front of him gets, in a move that is meant for one ({@link SpecialAims#kickInAStorm}); 0 for nobody else. */
    float shareOfTheOthers() {
        return 0.0F;
    }

    /** The clip of its new part has come to its blow: one of those that meet nobody themselves ({@link SpecialAims#tearOutTheWave}, {@link DrivenDown}). */
    void strikes(ServerPlayerPatch patch, SpecialCast cast) {}

    /** Focus was pressed only now, in the middle of the move, and it is still in time. */
    void isPressedLate(ServerPlayerPatch patch, SpecialCast cast) {}

    /** Every tick of the clip, after the blows of this tick. */
    void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {}

    /** No clip of it plays any more: it is over, or something has broken it off. */
    void isOver(ServerPlayer player, SpecialCast cast) {}

    /** Is its blow a Black Flash at a full gauge although it has no energy? Only the Zone specials ({@link ZoneForm}). */
    boolean isABlackFlashWithoutFocus() {
        return false;
    }

    /** Has its new part nothing to do with the blow of this move that could be a Black Flash? Then it comes with a full gauge too. */
    boolean comesBesideABlackFlash() {
        return false;
    }

    /** So many blocks of a fall do not hurt him in this move. */
    double safeFall() {
        return 0.0;
    }

    /** Does he still wait in his stance, though the clip that plays does not say so? */
    boolean waitsOn(float time) {
        return false;
    }

    /** Something shot at him is about to hit. @return true when the form lets it go past */
    boolean lets(ServerPlayerPatch patch, SpecialCast cast, DamageSource shot) {
        return false;
    }

    /** Are his forearms up before him, so that blows and shots from the front end there ({@link SpecialProtection})? */
    boolean coversTheFront() {
        return false;
    }

    /** What was shot has hit him, and he stands there as if nothing had: he will answer it. */
    boolean standsFirm() {
        return false;
    }

    /** Is its new part over a hit already when it begins? It decides how soon he is free. An attack of its own has to hit first. */
    boolean hasHit() {
        return !(clip.get() instanceof SpecialAnimation);
    }

    /** For {@link #protection}: the blow has hit, and this is the rest of the move. */
    final Protection restOfTheMove(ServerPlayerPatch patch, float time) {
        return clip.get() instanceof PhasedClip rest && !rest.clock(patch).isFree(time) ? Protection.CANNOT_BE_BROKEN_OFF : Protection.NONE;
    }

    /** What gets at him in a new part whose clip is no attack; an attack has the rule of every special ({@link Protection#at}). */
    Protection protection(ServerPlayerPatch patch, float time) {
        return Protection.NONE;
    }

    /**
     * The new part comes: this clip plays from here on.
     *
     * @param blend seconds of blending on top of the clip's own; null = none at all, because its first picture is the one he is in
     */
    final void plays(ServerPlayerPatch patch, SpecialCast cast, AnimationAccessor<? extends StaticAnimation> next, @Nullable Float blend) {
        clip = next;
        cast.next(SpecialCast.Part.NEW);
        if (blend == null) {
            patch.playAnimationInstantly(next);
        } else {
            patch.playAnimationSynchronized(next, blend);
        }
        // The list still holds whom the blow before has met, until a strike of this clip begins.
        patch.removeHurtEntities();
    }

    /**
     * What this special takes from the Focus at this step, 0 to 1 ({@link SpecialCharge#needed}), and nothing of what its own blow has filled.
     * 0 when the Focus holds too little by now.
     */
    static float price(ServerPlayer player, SpecialCast cast) {
        float price = SpecialCharge.needed(player, cast);
        return SpecialRules.holds(Math.max(0.0F, SorceryPlayers.get(player).getFocus() - cast.focusGained), price) ? price : 0.0F;
    }

    /**
     * Takes so much of the Focus, now that the new part comes.
     *
     * @return what the energy is worth: what was there to take, but without what a late press costs more ({@link LatePress#worth})
     */
    static float pays(ServerPlayer player, SpecialCast cast, float share) {
        float paid = FocusCharge.takes(player, share);
        cast.focusSpent |= paid > 0.0F;
        if (paid > 0.0F && !cast.voiceHeard) {
            cast.voiceHeard = true;
            EnergyVoice.goesIntoASpecial(player);
        }
        return LatePress.worth(cast, paid);
    }

    /** What was paid for did not come. */
    static void givesBack(ServerPlayer player, float paid, String why) {
        float back = DivergentFist.giveFocusBack(player, paid);
        FightLog.note(player, String.format(Locale.ROOT, "%s Focus given back: %.0f%%.", why, back * 100.0F));
    }

    /** The ticks of the divergent delay: what comes by itself after a blow comes as late as the second impact of a punch. */
    static int delay() {
        return DivergentFistRules.delayTicks(SorceryConfig.divergentTuning());
    }

    static double lateSeconds(SpecialCast cast) {
        return WhenFocusCounts.lateSeconds(cast);
    }

    static long now(ServerPlayer player) {
        return player.level().getGameTime();
    }
}
