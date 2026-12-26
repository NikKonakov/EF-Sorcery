package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What one special becomes with Focus: the same move, and a new part. One object for each special that begins, so what it has to remember is in its
 * fields. The forms of a style stand together in one file ({@link BaseForms}, {@link BrawlerForms}); {@link Strengthened} is the only one who calls them.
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
    /** The energy key was on in the tick before: only a new press can strengthen a special that runs already. */
    boolean keyWasOn;
    /** Game time at which the special began. A short press that waits keeps the key on, so a second one shows only by its time. */
    long beganAt;
    /** The clip of the part this form has added, as long as {@link SpecialCast.Part#NEW} plays. */
    @Nullable AnimationAccessor<? extends StaticAnimation> clip;

    /** Is the energy of this special in the new part, and not in the blow? */
    final boolean carriesTheEnergy() {
        return on && !stepsBack;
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

    /** Focus was pressed only now, in the middle of the move, and it is still in time. */
    void isPressedLate(ServerPlayerPatch patch, SpecialCast cast) {}

    /** Every tick of the clip, after the blows of this tick. */
    void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {}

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
     * What this special takes from the Focus at this step, 0 to 1: the same as one with a late second impact, and nothing of what its own blow has
     * filled. 0 when the Focus holds too little by now.
     */
    static float price(ServerPlayer player, SpecialCast cast) {
        SorceryData data = SorceryPlayers.get(player);
        return DivergentFistRules.planSpecial(data.getStyleStep(), Math.max(0.0F, data.getFocus() - cast.focusGained), true, true,
            SorceryConfig.divergentTuning()).focusSpent();
    }

    /** Takes so much of the Focus, now that the new part comes. @return what was there to take */
    static float pays(ServerPlayer player, SpecialCast cast, float share) {
        float paid = FocusCharge.takes(player, share);
        cast.focusSpent |= paid > 0.0F;
        return paid;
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

    static double lateSeconds() {
        return SorceryConfig.STRENGTHENED.lateSeconds.get();
    }

    static long now(ServerPlayer player) {
        return player.level().getGameTime();
    }
}
