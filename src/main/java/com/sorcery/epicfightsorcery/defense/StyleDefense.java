package com.sorcery.epicfightsorcery.defense;

import com.sorcery.epicfightsorcery.ce.FocusGain;
import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.combat.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import com.sorcery.epicfightsorcery.special.Chasing;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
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
 *   <li><b>For every style:</b> what a block costs, and the <b>answer</b>: after a blow that was blocked, parried or
 *       dodged the next punch is a counter of the style's own. It takes the place of one punch of the series, which
 *       goes on after it where it was.</li>
 *   <li><b>Plain, shield and answer:</b> his guard stays up during the dash.</li>
 *   <li><b>Step-in, always at the enemy:</b> all in numbers and clips: he walks on behind the guard, his dodge aside
 *       is a wide step that takes him forward too, and no dodge breaks the series. Under the foot that pushes him off
 *       into the dash the floor cracks; that is only a picture.</li>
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
            open(patch, event.isParried() ? "a parry" : "a block");
            if (style == FightingStyle.FOLDING && !event.isParried()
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

    private static void open(ServerPlayerPatch patch, String why) {
        ServerPlayer player = patch.getOriginal();
        stateOf(player).open(now(player), Math.round(SorceryConfig.STYLE_ANSWER_SECONDS.get().floatValue() * 20.0F), why);
    }

    /** Epic Fight is about to choose the next punch. While the answer is open, the counter is played in its place. */
    private static void beforePunch(ComboAttackEvent event) {
        ServerPlayerPatch patch = event.getPlayerPatch();
        ServerPlayer player = patch.getOriginal();
        DefenseState state = stateOf(player);
        Optional<FightingStyle> style = StyleDodgeSkill.styleOf(patch);
        if (style.isEmpty() || !state.isOpen(now(player)) || !player.onGround() || player.isPassenger()) {
            return;
        }
        state.close();
        event.cancel();
        patch.playAnimationSynchronized(SorceryDefense.of(style.get()).answer(), 0.0F);
        // As after Epic Fight's own punch out of a run: the next one starts from standing.
        player.setSprinting(false);
        patch.resetSprintTickCount();
        patch.updateEntityState();
        FightLog.note(player, "The punch is the answer to " + state.why() + ".");
    }

    // =====================================================================
    // The dash and the dodges
    // =====================================================================

    /** The clip of a move. Folding goes round an enemy who stands in this way and is not too big; with nobody there, straight on. */
    static AnimationAccessor<DefenseStep> clipOf(ServerPlayerPatch patch, FightingStyle style, DefenseMove move, float yaw) {
        boolean goesRound = style == FightingStyle.FOLDING && move == DefenseMove.DASH
            && SpecialPaths.mayGoRound(patch.getOriginal(), yaw, false);
        return goesRound ? SorceryDefense.dashRound() : SorceryDefense.of(style).step(move);
    }

    /** Some styles cannot dodge again at once ({@link DefenseNumbers#dodgeRestSeconds}). */
    static boolean mayDodge(PlayerPatch<?> patch, FightingStyle style) {
        return stateOf(patch.getOriginal()).mayDodge(now(patch.getOriginal()), SorceryConfig.defense(style).dodgeRestSeconds());
    }

    static void dodgeBegins(ServerPlayerPatch patch) {
        stateOf(patch.getOriginal()).dodged(now(patch.getOriginal()));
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
                    open(patch, "a blow blocked in the dash");
                    FightLog.add(patch.getOriginal(), "Dash blocked " + attacker.getName().getString(),
                        "Base keeps its guard up during the dash, at no cost.");
                }
            } else if (step.protectsAt(time) && isDodgeable(event.getDamageSource())) {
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
        open(patch, "a dodge");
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
            .row("Next punch", state.isOpen(now(player)) ? "the answer to " + state.why() : "as usual")
            .row("Block", String.format(Locale.ROOT, "costs x%.2f, walks at %.0f%%", numbers.blockCost(), numbers.guardWalk() * 100.0F))
            .row("Dash / dodge", String.format(Locale.ROOT, "%.1f / %.1f stamina, protected %.2f / %.2f s", numbers.dashStamina(),
                numbers.dodgeStamina(), numbers.dashProtectedSeconds(), numbers.dodgeProtectedSeconds()))
            .row("Next dodge", state.mayDodge(now(player), numbers.dodgeRestSeconds()) ? "at once" : "in a moment");
    }
}
