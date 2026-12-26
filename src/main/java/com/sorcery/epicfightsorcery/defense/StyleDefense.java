package com.sorcery.epicfightsorcery.defense;

import com.sorcery.epicfightsorcery.ce.FocusGain;
import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.combat.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.defense.DefenseState.Opening;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.hitstop.HitKind;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.sound.BlowSounds;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import com.sorcery.epicfightsorcery.special.Chasing;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.DodgeAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.EventContext;
import yesman.epicfight.api.event.types.entity.DodgeEvent;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.event.types.player.ComboAttackEvent;
import yesman.epicfight.api.event.types.player.SkillConsumeEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.registry.entries.EpicFightMobEffects;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * How the four bare-hand fighting styles defend themselves, on the server (the author's pick of Dec 24, sets 1, 3, 5
 * and 7). The clips are in {@code registry/SorceryDefense}, the numbers in {@link DefenseNumbers}, the key in
 * {@link StyleDodgeSkill}. What is here:
 * <ul>
 *   <li><b>For every style:</b> what a block costs, and the <b>answer</b>: after a blow that was parried or
 *       dodged the next punch is a counter of the style's own. It takes the place of one punch of the series, which
 *       goes on after it where it was. After a block there are two others (the author, Dec 26): with the guard still
 *       up the <b>Punish</b>, a quick light blow, and the guard stays ({@link GuardPunish}); with the guard let go the
 *       <b>Zone</b>, a small sweep around him ({@link GuardZone}). After a parry the Punish comes by itself.</li>
 *   <li><b>Plain, shield and answer:</b> his guard stays up during the dash.</li>
 *   <li><b>Step-in, always at the enemy:</b> all in numbers and clips: he walks on behind the guard, his dodge aside
 *       is a wide step that takes him forward too, and no dodge breaks the series. His dash is the strongest single one
 *       and has to come back; under the foot that pushes him off the floor breaks, which is only a picture.</li>
 *   <li><b>Braced, the rock:</b> after a block he shoves away whoever stands in front of him. No blow stops his dash,
 *       and it shoves people aside.</li>
 *   <li><b>Folding, out of reach:</b> a blocked blow takes him back with it, his dash goes round the enemy, and after a
 *       blow that missed him the special key leaps him back at whoever struck.</li>
 * </ul>
 * Nobody is held, caught or lifted by any of it (the author, Dec 24). Server thread only.
 */
public final class StyleDefense {
    private StyleDefense() {}

    /** Before {@code cemoves/CeGuard}, which pays a block out of the Focus: it has to see the style's price. */
    private static final int BEFORE_THE_FOCUS_PAYS = 10;
    /** Epic Fight's guard listens at 1 and has decided by then. */
    private static final int AFTER_THE_GUARD = -100;

    /** Braced, as drawn: how far from him the arms push somebody after a block, and the shoulder in the dash. */
    private static final double SHOVE_REACH = 2.6;
    private static final double BARGE_REACH = 1.6;
    /** Step-in, as drawn: where his rear foot stands when the dash begins, in blocks from his middle. */
    private static final double PUSHES_OFF_BEHIND = 0.45;
    private static final double PUSHES_OFF_RIGHT = 0.35;
    /** A Punish meets whoever stands less than about 70 degrees from where he looks, as cosine. */
    private static final double PUNISHES_AHEAD = 0.35;

    /** Called once from the mod constructor. */
    public static void init() {
        EpicFightEventHooks.Player.CONSUME_SKILL.registerEvent(StyleDefense::blockCosts, BEFORE_THE_FOCUS_PAYS);
        EpicFightEventHooks.Player.COMBO_ATTACK.registerEvent(StyleDefense::beforePunch);
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerEvent(StyleDefense::duringAStep);
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerContextAwareEvent(
            StyleDefense::afterTheGuard, "epicfight_sorcery:style_defense", AFTER_THE_GUARD);
        EpicFightEventHooks.Entity.ON_DODGE.registerEvent(StyleDefense::blowHitTheOldPlace);
        TestPanelSources.register(StyleDefense::panelRows);
    }

    static DefenseState stateOf(Player player) {
        return player.getData(SorceryAttachments.DEFENSE_STATE);
    }

    private static long now(Player player) {
        return player.level().getGameTime();
    }

    // =====================================================================
    // The block
    // =====================================================================

    /** A guard is about to take stamina for a blocked blow. Raising it costs 0, and 0 stays 0. */
    private static void blockCosts(SkillConsumeEvent event) {
        if (event.getEntityPatch() instanceof ServerPlayerPatch patch && event.getSkill() instanceof GuardSkill guard
                && event.getResourceType() == Skill.Resource.STAMINA && patch.isHoldingSkill(guard)) {
            StyleDodgeSkill.styleOf(patch).ifPresent(style ->
                event.setAmount(event.getAmount() * SorceryConfig.defense(style).blockCost()));
        }
    }

    /** Epic Fight's guard has had its say. A guard that broke stops the blow too, but then the player staggers. */
    private static void afterTheGuard(TakeDamageEvent.Income event, EventContext context) {
        if (event.getResult() != AttackResult.ResultType.BLOCKED || ForearmBlock.stopped(event)
                || !(event.getEntityPatch() instanceof ServerPlayerPatch patch)
                || !(patch.getHoldingSkill() instanceof GuardSkill) || patch.getEntityState().hurt()) {
            return;
        }
        StyleDodgeSkill.styleOf(patch).ifPresent(style -> {
            open(patch, event.isParried() ? Opening.PARRY : Opening.BLOCK);
            // In a Punish he keeps his feet: no recoil plays that skids.
            if (style == FightingStyle.FOLDING && !event.isParried() && GuardPunish.playedBy(patch).isEmpty()
                    && event.getDamageSource().getDirectEntity() instanceof LivingEntity attacker) {
                // The clip skids back on both soles; this is the way it goes.
                patch.knockBackEntity(attacker.position(),
                    FightingStyleRules.pushStrength(SorceryConfig.STYLE_MAHITO_GIVE_WAY_BLOCKS.get().floatValue(), FightingStyleRules.REFERENCE_WEIGHT));
            }
        });
    }

    /** Braced: the arms come forward after a blocked blow. Called by the recoil's clip at that moment. */
    public static void shove(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        for (LivingEntity enemy : opponentsWithin(player, SHOVE_REACH)) {
            if (enemy.position().subtract(player.position()).dot(ahead) > 0.0
                    && stateOf(player).mayShove(enemy.getId(), now(player), shoveRest())) {
                SpecialMoves.push(enemy, SorceryConfig.STYLE_TODO_SHOVE_BLOCKS.get().floatValue(), player.position());
                FightLog.note(player, "The block shoved " + enemy.getName().getString() + " away.");
            }
        }
    }

    private static int shoveRest() {
        return Math.round(SorceryConfig.STYLE_TODO_SHOVE_REST_SECONDS.get().floatValue() * 20.0F);
    }

    private static List<LivingEntity> opponentsWithin(ServerPlayer player, double reach) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach, 0.5, reach),
            other -> other != player && other.isAlive() && FloorWave.isEnemyOf(player, other)
                && other.position().distanceTo(player.position()) <= reach + other.getBbWidth() / 2.0);
    }

    // =====================================================================
    // The answer
    // =====================================================================

    private static void open(ServerPlayerPatch patch, Opening by) {
        ServerPlayer player = patch.getOriginal();
        stateOf(player).open(now(player), Math.round(SorceryConfig.STYLE_ANSWER_SECONDS.get().floatValue() * 20.0F), by);
    }

    /** Epic Fight is about to choose the next punch. While the answer is open, the counter or the Zone is played in its place. */
    private static void beforePunch(ComboAttackEvent event) {
        ServerPlayerPatch patch = event.getPlayerPatch();
        ServerPlayer player = patch.getOriginal();
        DefenseState state = stateOf(player);
        Optional<FightingStyle> style = StyleDodgeSkill.styleOf(patch);
        if (style.isEmpty() || !player.onGround() || player.isPassenger()) {
            return;
        }
        Optional<Opening> opening = state.opening(now(player));
        if (patch.getHoldingSkill() instanceof GuardSkill && opening.filter(by -> by != Opening.BLOCK).isEmpty()) {
            if (opening.isPresent() || state.hasJustPunished(now(player))) {
                event.cancel();
                punishOnAClick(patch, style.get(), opening.isPresent());
            }
            return;
        }
        if (opening.isEmpty()) {
            return;
        }
        state.close();
        event.cancel();
        boolean outOfABlock = opening.get() == Opening.BLOCK || opening.get() == Opening.DASH_BLOCK;
        SorceryDefense.Clips clips = SorceryDefense.of(style.get());
        patch.playAnimationSynchronized(outOfABlock ? clips.zone() : clips.answer(), 0.0F);
        // As after Epic Fight's own punch out of a run: the next one starts from standing.
        player.setSprinting(false);
        patch.resetSprintTickCount();
        patch.updateEntityState();
        FightLog.note(player, "The punch is the " + (outOfABlock ? "Zone after " : "counter after ") + opening.get().words() + ".");
    }

    // =====================================================================
    // The Punish: an answer that keeps the guard up
    // =====================================================================

    /** He clicks with the guard up. One Punish for one blocked blow, and never a second before the first has landed. */
    private static void punishOnAClick(ServerPlayerPatch patch, FightingStyle style, boolean mayPunish) {
        DefenseState state = stateOf(patch.getOriginal());
        boolean onItsWay = !state.isPunishingByItself() && GuardPunish.playedBy(patch).filter(punish -> !punish.hasLanded(patch)).isPresent();
        float stamina = SorceryConfig.STYLE_PUNISH_STAMINA.get().floatValue();
        if (!mayPunish || onItsWay
                || stamina > 0.0F && !patch.consumeForSkill(EpicFightSkills.COMBO_ATTACKS.get(), Skill.Resource.STAMINA, stamina)) {
            return;
        }
        state.punished();
        punish(patch, style, patch.getOriginal().getYRot());
        FightLog.note(patch.getOriginal(), "The punch is a Punish: the guard stays up.");
    }

    private static void punish(ServerPlayerPatch patch, FightingStyle style, float yaw) {
        patch.playAnimationSynchronized(SorceryDefense.of(style).punish(), 0.0F);
        patch.setModelYRot(yaw, true);
        patch.updateEntityState();
        patch.playSound(BlowSounds.swing(style, HitKind.COMBO), 0.0F, 0.0F);
    }

    /**
     * A parry is about to stagger this attacker. Will the Punish follow by itself? Only with bare hands, and only at somebody the fist
     * can reach, so never after an arrow. Then the push of the parry waits for the Punish, or he would be out of its reach.
     */
    public static boolean parryPunishes(ServerPlayerPatch patch, Entity attacker) {
        ServerPlayer player = patch.getOriginal();
        boolean follows = SorceryConfig.STYLE_PUNISH_AFTER_PARRY.get() && StyleDodgeSkill.styleOf(patch).isPresent()
            && player.onGround() && !player.isPassenger() && attacker instanceof LivingEntity enemy && canPunish(player, enemy);
        stateOf(player).parried(follows ? OptionalInt.of(attacker.getId()) : OptionalInt.empty());
        return follows;
    }

    /**
     * The arm of the parry is out: from here it goes over into the Punish, also when he only tapped the block key and has let go of it.
     * Called by the parry's clip, so whatever else he did in the meantime has ended this already.
     */
    public static void afterTheParry(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        Optional<LivingEntity> enemy = parriedBy(player);
        Optional<FightingStyle> style = StyleDodgeSkill.styleOf(patch);
        if (enemy.isEmpty() || style.isEmpty()) {
            return;
        }
        stateOf(player).punishesByItself();
        punish(patch, style.get(), SpecialPaths.yawTo(player, enemy.get()));
        // A special may take its place, as it may take the place of the parry's own clip.
        SpecialMoves.afterParry(player, SorceryDefense.of(style.get()).punish().registryName());
        FightLog.note(player, "The parry punishes " + enemy.get().getName().getString() + " by itself.");
    }

    /** Whom he has parried and may punish for it, if that one is still there. */
    private static Optional<LivingEntity> parriedBy(ServerPlayer player) {
        OptionalInt id = stateOf(player).parried();
        return id.isPresent() && player.level().getEntity(id.getAsInt()) instanceof LivingEntity enemy && canPunish(player, enemy)
            ? Optional.of(enemy) : Optional.empty();
    }

    private static boolean canPunish(ServerPlayer player, LivingEntity enemy) {
        return enemy.isAlive() && FloorWave.isWithin(player.position(), enemy, SorceryConfig.STYLE_PUNISH_REACH.get());
    }

    /** The fist is there. After a parry it meets that attacker and nobody else, otherwise the first one in front of him. Called by the clip. */
    static void punishLands(ServerPlayerPatch patch, GuardPunish punish) {
        ServerPlayer player = patch.getOriginal();
        boolean ofAParry = stateOf(player).isPunishingByItself();
        Optional<LivingEntity> enemy = ofAParry ? parriedBy(player)
            : FloorWave.inFrontOf(player, player.position(), patch.getYRot(), SorceryConfig.STYLE_PUNISH_REACH.get(), PUNISHES_AHEAD).stream().findFirst();
        stateOf(player).parried(OptionalInt.empty());
        patch.removeHurtEntities();
        enemy.ifPresent(met -> {
            FloorWave.hit(patch, punish.blow(patch), met, BlowSounds.hit(punish.style(), HitKind.COMBO), EpicFightParticles.HIT_BLUNT.get());
            if (ofAParry && met.isAlive()) {
                SpecialMoves.push(met, SorceryConfig.GUARD_PARRY_PUSH_BLOCKS.get().floatValue(), player.position());
            }
        });
    }

    // =====================================================================
    // The dash and the dodges
    // =====================================================================

    /**
     * The clip of a move. Folding goes round an enemy who stands in this way and is not too big; with nobody there, straight on.
     *
     * @param second it is the second of a pair
     */
    static AnimationAccessor<DefenseStep> clipOf(ServerPlayerPatch patch, FightingStyle style, DefenseMove move, boolean second, float yaw) {
        boolean goesRound = style == FightingStyle.FOLDING && move == DefenseMove.DASH
            && SpecialPaths.mayGoRound(patch.getOriginal(), yaw, false);
        return goesRound ? SorceryDefense.dashRound() : second ? SorceryDefense.second(move) : SorceryDefense.of(style).step(move);
    }

    /**
     * Both sides: Folding's double dodge (the author, Dec 26: "that will be his trait: he is very mobile"). For a moment
     * after a dash or dodge the next one is a second, other move. {@link SorceryConfig#STYLE_MAHITO_SECOND_WINDOW} says how long.
     */
    static boolean maySecond(PlayerPatch<?> patch, FightingStyle style) {
        return style == FightingStyle.FOLDING && stateOf(patch.getOriginal()).maySecond(now(patch.getOriginal()));
    }

    /**
     * Both sides: may he begin this move, as far as his rest goes? A dodge that is used up comes back after
     * {@link DefenseNumbers#dodgeRestSeconds}, Step-in's dash after {@link DefenseNumbers#dashRestSeconds}, and after a pair Folding can neither dash nor dodge for longer.
     */
    static boolean hasRested(PlayerPatch<?> patch, FightingStyle style, DefenseMove move) {
        DefenseState state = stateOf(patch.getOriginal());
        long now = now(patch.getOriginal());
        if (move == DefenseMove.DASH && state.dashNext(now, 0.0F, SorceryConfig.defense(style).dashRestSeconds()) < 1.0F) {
            return false;
        }
        return state.hasRestedFromAPair(now) && state.missing(now, restAfter(style, move)) < dodgesInStock(style);
    }

    /** How many dodges he has before the first one has to come back. Two for Step-in, who circles his enemy (the author, Dec 26). */
    static int dodgesInStock(FightingStyle style) {
        return style == FightingStyle.STEP_IN ? SorceryConfig.STYLE_ITADORI_SIDE_DODGES.get() : 1;
    }

    /** Seconds until the dodge that this move uses up comes back; 0 = it uses none up. That is so for every dash, and for Step-in's dodge back. */
    private static float restAfter(FightingStyle style, DefenseMove move) {
        boolean usesOneUp = style == FightingStyle.STEP_IN ? move == DefenseMove.LEFT || move == DefenseMove.RIGHT : move.isDodge();
        return usesOneUp ? SorceryConfig.defense(style).dodgeRestSeconds() : 0.0F;
    }

    /** Both sides: this dash or dodge has just been let through. */
    static void moveBegins(PlayerPatch<?> patch, FightingStyle style, DefenseMove move, boolean second) {
        DefenseState state = stateOf(patch.getOriginal());
        long now = now(patch.getOriginal());
        if (second) {
            state.secondBegins(now, SorceryConfig.STYLE_MAHITO_PAIR_REST.get().floatValue());
            return;
        }
        if (move == DefenseMove.DASH) {
            state.dashBegins(now, SorceryConfig.defense(style).dashRestSeconds());
        }
        double window = style == FightingStyle.FOLDING ? SorceryConfig.STYLE_MAHITO_SECOND_WINDOW.get() : 0.0;
        double free = DefenseStep.BLEND + SorceryDefense.of(style).step(move).get().free();
        state.begins(now, restAfter(style, move), window > 0.0 ? now + Math.round((free + window) * 20.0) : Long.MIN_VALUE);
    }

    /** Both sides: between the two moves of a pair he can be hit. Seconds in the clip from which its protection holds. */
    static float protectedFrom(LivingEntityPatch<?> patch) {
        return patch instanceof PlayerPatch<?> player && stateOf(player.getOriginal()).inSecond()
            ? SorceryConfig.STYLE_MAHITO_SECOND_OPEN.get().floatValue() : 0.0F;
    }

    /** The dash or dodge this player is in, or blends into. */
    private static Optional<DefenseStep> stepOf(LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return !playing.isEnd() && playing.getRealAnimation().get() instanceof DefenseStep step ? Optional.of(step) : Optional.empty();
    }

    /** Both sides, called by the clip when it begins. */
    static void sideBegins(Player player, DefenseStep step) {
        int side = step.move() == DefenseMove.LEFT ? -1 : step.move() == DefenseMove.RIGHT ? 1 : 0;
        stateOf(player).stepBegins(now(player), side, Math.round((step.free() + SorceryConfig.SPECIAL_AFTER_DODGE_SECONDS.get().floatValue()) * 20.0F));
    }

    /** Both sides. The side he is dodging to, or has a moment ago; {@code NONE} when there is none. */
    public static ChaseRules.Held sideJustDodgedTo(Player player) {
        int side = stateOf(player).sideJustDodgedTo(now(player));
        return side == 0 ? ChaseRules.Held.NONE : side < 0 ? ChaseRules.Held.LEFT : ChaseRules.Held.RIGHT;
    }

    /** The special out of that dodge has begun: one for one dodge. */
    public static void dodgeIsAnswered(Player player) {
        stateOf(player).stepBegins(now(player), 0, 0);
    }

    /** Called by the clip when it begins. */
    static void stepBegins(ServerPlayerPatch patch, DefenseStep step) {
        // Of the blows this dash or dodge slips, the first fills the Focus.
        FocusGain.dodgeBegins(patch.getOriginal());
        if (step.style() == FightingStyle.BRACED && step.move() == DefenseMove.DASH) {
            // Blows hurt him, but none stops him until he is free again. Without particles and without an icon.
            patch.getOriginal().addEffect(new MobEffectInstance(EpicFightMobEffects.STUN_IMMUNITY, Math.round(step.free() * 20.0F) + 1, 0, false, false, false));
        }
    }

    /** Step-in: the rear foot has pushed him off so hard that the floor cracks under it. Called by the dash's clip, at its first picture. */
    public static void pushesOff(ServerPlayerPatch patch) {
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        Vec3 foot = patch.getOriginal().position().subtract(ahead.scale(PUSHES_OFF_BEHIND)).add(right.scale(PUSHES_OFF_RIGHT));
        FloorWave.crackUnderAFoot(patch.getOriginal(), foot, SorceryConfig.STYLE_ITADORI_DASH_CRACK_BLOCKS.get());
    }

    /** Braced: whoever stands in the way of the shoulder is pushed to the side he stands on. Called by the clip, every tick of the run. */
    public static void barge(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        for (LivingEntity enemy : opponentsWithin(player, BARGE_REACH)) {
            Vec3 to = enemy.position().subtract(player.position());
            if (to.dot(ahead) > 0.0 && stateOf(player).mayShove(enemy.getId(), now(player), shoveRest())) {
                Vec3 aside = right.scale(to.dot(right) < 0.0 ? -1.0 : 1.0);
                SpecialMoves.push(enemy, SorceryConfig.STYLE_TODO_BARGE_BLOCKS.get().floatValue(), enemy.position().subtract(aside));
                FightLog.note(player, "The dash pushed " + enemy.getName().getString() + " aside.");
            }
        }
    }

    /** A blow is about to reach a player who is in a dash or a dodge. */
    private static void duringAStep(TakeDamageEvent.Income event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch)) {
            return;
        }
        stepOf(patch).ifPresent(step -> {
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
            float time = playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime();
            if (step.style() == FightingStyle.DIVERGENT && step.move() == DefenseMove.DASH && time < step.free()) {
                LivingEntity attacker = ForearmBlock.stop(patch, event);
                if (attacker != null) {
                    HoldStun.afterBlock(patch.getOriginal(), attacker);
                    open(patch, Opening.DASH_BLOCK);
                    FightLog.add(patch.getOriginal(), "Dash blocked " + attacker.getName().getString(),
                        "Base keeps its guard up during the dash, at no cost.");
                }
            } else if (step.protectsAt(patch, time) && isDodgeable(event.getDamageSource())) {
                missed(patch, step, event.getDamageSource());
            }
        });
    }

    /** Would Epic Fight's own dodge let this one miss? An explosion or magic it does not. */
    private static boolean isDodgeable(DamageSource source) {
        return DodgeAnimation.DODGEABLE_SOURCE_VALIDATOR.apply(source) == AttackResult.ResultType.MISSED;
    }

    /** Epic Fight leaves a mark where a dodge began, for the first moment of it, and tells when a blow meets that. */
    private static void blowHitTheOldPlace(DodgeEvent event) {
        if (event.getEntityPatch() instanceof ServerPlayerPatch patch) {
            stepOf(patch).ifPresent(step -> missed(patch, step, event.getDamageSource()));
        }
    }

    /** A blow that would have hit him went past: the answer is open, and for Folding the way back at that enemy. */
    private static void missed(ServerPlayerPatch patch, DefenseStep step, DamageSource source) {
        ServerPlayer player = patch.getOriginal();
        if (!stateOf(player).isOpen(now(player)) && source.getEntity() != null) {
            FightLog.add(player, "Dodged " + source.getEntity().getName().getString(), "The next punch is the answer.");
        }
        open(patch, Opening.DODGE);
        FocusGain.dodged(player, source.getEntity());
        if (step.style() == FightingStyle.FOLDING && step.move().isDodge() && source.getEntity() instanceof LivingEntity striker) {
            Chasing.dodged(player, step.getRegistryName(), striker);
        }
    }

    // =====================================================================
    // The test panel
    // =====================================================================

    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        Optional<FightingStyle> style = patch == null ? Optional.empty() : StyleDodgeSkill.styleOf(patch);
        if (style.isEmpty()) {
            return;
        }
        DefenseNumbers numbers = SorceryConfig.defense(style.get());
        DefenseState state = stateOf(player);
        panel.section("Block, dash, dodge")
            .row("Next punch", state.opening(now(player)).map(by -> "the answer to " + by.words()).orElse("as usual"))
            .row("Block", String.format(Locale.ROOT, "costs x%.2f, walks at %.0f%%", numbers.blockCost(), numbers.guardWalk() * 100.0F))
            .row("Dash / dodge", String.format(Locale.ROOT, "%.1f / %.1f stamina, protected %.2f / %.2f s", numbers.dashStamina(),
                numbers.dodgeStamina(), numbers.dashProtectedSeconds(), numbers.dodgeProtectedSeconds()))
            .row("Dodges left", DodgesLeft.of(patch, 0.0F).map(dodges -> dodges.left() + " of " + dodges.most()).orElse("-"));
    }
}
