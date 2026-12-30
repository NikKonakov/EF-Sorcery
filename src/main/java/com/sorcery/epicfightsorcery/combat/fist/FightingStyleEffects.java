package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlow;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlowRules;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.combat.rules.Pushes;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.energy.skills.Implosion;
import com.sorcery.epicfightsorcery.energy.skills.Outburst;
import com.sorcery.epicfightsorcery.energy.skills.OutburstForm;
import com.sorcery.epicfightsorcery.energy.skills.RiskVow;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.event.types.entity.ModifyAttackSpeedEvent;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.damagesource.StunType;

/**
 * Connects the numbers of a fighting style to the game ({@link FightingStyleRules} has the
 * rules, the config section {@code style} and the damage of the balance profile the numbers).
 * <p>
 * Four places:
 * <ol>
 *   <li><b>Attack speed.</b> Epic Fight asks for the attack speed of a weapon through its hook
 *       {@code MODIFY_ATTACK_SPEED} and names the weapon's capability. When that capability is
 *       a Sorcerer's fists, the speed is multiplied. The hook runs on the server and on
 *       clients, because both play the clip; the style and the config are known on both.</li>
 *   <li><b>Fist damage.</b> When a Sorcerer's own punch is about to deal its damage, the whole
 *       hit is multiplied: the fist and Reinforcement's bonus, by the style's number and by the
 *       number of this very hit ({@link OrdinaryHit}, {@code core/config/DamageKey}). A
 *       punch reaches the mod on one of two roads. In battle mode it is Epic Fight's "deliver
 *       damage" hook, where the multiplier is attached to the damage itself; Epic Fight works
 *       such modifiers out as (damage + everything added) x everything multiplied, whatever
 *       order the listeners ran in. Outside battle mode it is NeoForge's damage event, where
 *       this class runs late on purpose, after the Focus has added its part.
 *       <p>
 *       Not Epic Fight's base-damage hook: that one runs for every damage a player causes and
 *       does not say which, so the multiplier would reach thorns and a thrown trident too. The
 *       hooks used here name the damage.</li>
 *   <li><b>The second impact.</b> {@code combat/divergent/DivergentFist.strike} asks
 *       {@link #impactDamage} for its damage.</li>
 *   <li><b>The last hit of the ground combo</b> stuns and pushes the target by the style's own
 *       numbers ({@link FightingStyleRules.Finisher}). Before the hit deals its damage, Epic
 *       Fight's own stun for that hit is switched off; after the damage is known, the style's
 *       stun and push are applied, if the hit took health. See {@link #finish}. The counter after a
 *       parry or a dodge goes the same way with numbers of its own ({@code combat/defense/DefenseNumbers}), and the Zone with its push alone.</li>
 * </ol>
 * The default style starts with multipliers of 1, so its damage and speed are what they were before styles existed.
 */
public final class FightingStyleEffects {
    private FightingStyleEffects() {}

    /** What a finisher did to its target. */
    public record Finished(boolean stunned, float pushStrength) {
        /** Nothing happened. */
        public static final Finished NOTHING = new Finished(false, 0.0F);
    }

    /**
     * A last hit of the combo, a counter or a late ram that is on its way: noted before the damage, used right after it.
     * Epic Fight calls the two hooks one after the other inside the same hit, so one slot is
     * enough. Server thread only.
     */
    private record Pending(ServerPlayer attacker, LivingEntity target, FightingStyle style,
                           FightingStyleRules.Finisher finisher, Reaction reaction, Kind kind, long gameTime) {}

    /** How hard a push over so many blocks is for his weight ({@link Pushes}). */
    @FunctionalInterface
    private interface Force {
        float of(HurtableEntityPatch<?> target, float blocks);
    }

    /** Which blow brings a stun and a push of the style's own. */
    private enum Kind {
        LAST_HIT("Last hit", "Last hit of the combo"),
        COUNTER("Counter", "Counter"),
        /** The sweep out of a block. It stuns like a punch, for a time of its own ({@link HoldStun}), and pushes. */
        ZONE("Zone", "Zone"),
        /** The same sweep with cursed energy in it ({@link Outburst}): whoever it meets is thrown on his back, and further. */
        OUTBURST("Outburst", "Outburst"),
        /** With energy in it too, but it pulls them to his fists and stuns them there ({@link Implosion}). */
        IMPLOSION("Implosion", "Implosion"),
        /** The Powerhouse's ram that meets somebody late ({@link SorceryStyleHits#RAM_DRAG}). */
        LATE_RAM("Late ram", "Ram that came late");

        private final String word;
        private final String words;

        Kind(String word, String words) {
            this.word = word;
            this.words = words;
        }

        /** The Zone in any of its forms: an answer to a block and no hit of a series. */
        private boolean isZone() {
            return this == ZONE || this.hasEnergy();
        }

        private boolean hasEnergy() {
            return this == OUTBURST || this == IMPLOSION;
        }
    }

    private static Kind zoneOf(ServerPlayer player) {
        return StyleDefense.outburst(player).map(form -> form == OutburstForm.IMPLOSION ? Kind.IMPLOSION : Kind.OUTBURST).orElse(Kind.ZONE);
    }

    /** How the target takes the stun of a finisher: he flinches, bends over, or goes the way of the blow ({@link Stuns}). */
    @FunctionalInterface
    public interface Reaction {
        /** False when he could not be stunned. */
        boolean stun(LivingEntity target, float seconds);
    }

    @Nullable
    private static Pending pending;

    /**
     * What the last hit of a ground combo last did, for the test panel. Nothing in the rules
     * reads it. Kept in {@code SorceryAttachments.LAST_FINISHER}.
     *
     * @param targetName   what was hit
     * @param stunned      the style's stun was applied
     * @param stunSeconds  the stun the style asks for, from the config
     * @param pushStrength the knockback strength that was applied, 0 for none
     * @param gameTime     the level's game time of the hit
     */
    public record LastFinisher(String targetName, boolean stunned, float stunSeconds, float pushStrength, long gameTime) {}

    /** The style's rows on the test panel ({@code dev/testui/TestPanelSources}), for a player whose bare hands use a style. */
    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        Optional<FightingStyle> inUse = SorceryPlayers.fightingStyleInUse(player);
        if (inUse.isEmpty()) {
            return;
        }
        FightingStyle style = inUse.get();
        FightingStyleRules.Modifiers numbers = SorceryConfig.styleModifiers(style);
        FightingStyleRules.Finisher finisher = SorceryConfig.STYLE.finisher(style);
        String last = "none yet";
        LastFinisher done = player.getData(SorceryAttachments.LAST_FINISHER).orElse(null);
        if (done != null) {
            float secondsAgo = Math.max(0L, player.level().getGameTime() - done.gameTime()) / 20.0F;
            last = String.format(Locale.ROOT, "%s: %s, %s, %.1f s ago", done.targetName(),
                done.stunned() ? String.format(Locale.ROOT, "stun %.1f s", done.stunSeconds()) : "no stun",
                done.pushStrength() > 0.0F ? "pushed" : "not pushed", secondsAgo);
        }
        panel.section("Fighting style")
            .row("Style", style.shownName())
            .row("Attack speed", String.format(Locale.ROOT, "x%.2f", numbers.attackSpeed()))
            .row("Fist damage", String.format(Locale.ROOT, "x%.2f", numbers.fistDamage()))
            .row("2nd impact damage", String.format(Locale.ROOT, "x%.2f", numbers.impactDamage()))
            .row("Last hit of a combo", finisher.isNone() ? "nothing extra"
                : String.format(Locale.ROOT, "stun %.1f s, push %.1f blocks", finisher.stunSeconds(), finisher.knockbackBlocks()))
            .row("Last time it landed", last);
    }

    /** Called once from the mod constructor. */
    public static void init() {
        // The style's own group on the test panel. The panel only reads; nothing here depends on it.
        TestPanelSources.register(FightingStyleEffects::panelRows);
        EpicFightEventHooks.Entity.MODIFY_ATTACK_SPEED.registerEvent(FightingStyleEffects::onModifyAttackSpeed);
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(FightingStyleEffects::beforeHitDealt);
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(FightingStyleEffects::afterHitDealt);
        // LOW = after Reinforcement and Epic Fight's own listener, and before the charged Focus (LOWEST) adds its damage.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, FightingStyleEffects::beforeVanillaHitDealt);
    }

    /** Both sides. Fires whenever Epic Fight works out how fast a weapon swings. */
    private static void onModifyAttackSpeed(ModifyAttackSpeedEvent event) {
        Optional<FightingStyle> style = SorcererFist.styleOf(event.getItemCapability());
        if (style.isEmpty()) {
            return;
        }
        FightingStyleRules.Modifiers modifiers = SorceryConfig.styleModifiers(style.get());
        if (!modifiers.isPlain()) {
            event.setAttackSpeed(FightingStyleRules.attackSpeed(event.getAttackSpeed(), modifiers));
        }
        if (event.getEntityPatch().getOriginal() instanceof Player player) {
            event.setAttackSpeed(event.getAttackSpeed() * RiskVow.handsFaster(player));
        }
    }

    /**
     * The style of this player's fists, when their main hand swings them right now. Empty for a
     * Human, for a weapon in the main hand, and when the main hand is empty but a weapon in the
     * off hand does the swinging (Epic Fight calls that mirror mode).
     */
    public static Optional<FightingStyle> fistStyleOf(@Nullable LivingEntityPatch<?> patch) {
        if (patch == null || patch.isMirrorMode()) {
            return Optional.empty();
        }
        return SorcererFist.styleOf(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND));
    }

    /**
     * Server, battle mode. A Sorcerer's own attack is about to deal damage: multiply a fist hit
     * by the style's number and, when it is an ordinary hit, by that hit's own. If it is the last hit of the ground combo or a counter, take over its stun.
     */
    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        pending = null;
        if (!(event.getEntityPatch().getOriginal() instanceof ServerPlayer player) || DivergentFist.isStriking()) {
            return;
        }
        EpicFightDamageSource source = event.getDamageSource();
        if (!MeleeHits.isBlowOf(source, player)) {
            return;
        }
        LivingEntityPatch<?> patch = event.getEntityPatch();
        Optional<FightingStyle> style = fistStyleOf(patch);
        if (style.isEmpty()) {
            return;
        }
        FightingStyleRules.Modifiers modifiers = SorceryConfig.styleModifiers(style.get());
        if (modifiers.fistDamage() != 1.0F) {
            // attachDamageModifier is the way to change damage here (AGENTS.md, known traps).
            source.attachDamageModifier(ValueModifier.multiplier(modifiers.fistDamage()));
        }

        Optional<OrdinaryHit> outsideTheSeries = source.getAnimation() == null ? Optional.empty() : SorceryDefense.blowOf(source.getAnimation().registryName());
        Kind kind = outsideTheSeries.map(hit -> hit == OrdinaryHit.COUNTER ? Kind.COUNTER
                : hit != OrdinaryHit.ZONE ? null : zoneOf(player))
            .orElseGet(() -> isLastGroundHit(patch, source.getAnimation()) ? Kind.LAST_HIT : null);
        if (SorceryStyleHits.isLateRam(source.getAnimation()) && source.getAnimation().get() instanceof SprintHit drag) {
            source.attachDamageModifier(ValueModifier.multiplier(SorceryConfig.BALANCE.damage(DamageKey.RAM_LATE)));
            // He keeps him no longer than he is busy himself, or to come late would be the better choice.
            FightingStyleRules.Finisher pushed = new FightingStyleRules.Finisher(drag.secondsUntilFree(patch),
                SorceryConfig.STYLE.bracedRamLatePushBlocks.get().floatValue());
            source.setStunType(StunType.NONE);
            pending = new Pending(player, event.getTarget(), style.get(), pushed,
                (target, seconds) -> Stuns.whip(target, seconds, SorceryStyleHits.SHAKEN), Kind.LATE_RAM, player.level().getGameTime());
            return;
        }
        // A splash comes with the clip of the last hit and has a number of its own. A special is in no list: SpecialAnimation has its number.
        if (!HitSplash.isStriking()) {
            Optional<OrdinaryHit> hit = outsideTheSeries.or(() -> ordinaryHit(patch, source.getAnimation()));
            hit.map(which -> SorceryConfig.BALANCE.damage(DamageKey.of(style.get(), which))).filter(damage -> damage != 1.0F)
                .ifPresent(damage -> source.attachDamageModifier(ValueModifier.multiplier(damage)));
        }
        if (kind == null || HitSplash.isStriking()) {
            return;
        }
        FightingStyleRules.Finisher finisher = switch (kind) {
            case COUNTER -> SorceryConfig.STYLE.defense(style.get()).answer();
            case ZONE -> new FightingStyleRules.Finisher(0.0F, SorceryConfig.STYLE.zonePushBlocks.get().floatValue());
            case OUTBURST -> Outburst.finisher();
            case IMPLOSION -> Implosion.finisher(event.getTarget(), Implosion.heap(player));
            default -> SorceryConfig.STYLE.finisher(style.get());
        };
        if (finisher.isNone()) {
            return;
        }
        if (finisher.stuns()) {
            // Epic Fight would stun for its own time right after this hook and, a moment later,
            // the style's stun would start the flinch a second time. NONE = no stun from the clip.
            source.setStunType(StunType.NONE);
        }
        pending = new Pending(player, event.getTarget(), style.get(), finisher,
            kind == Kind.LAST_HIT ? reactionTo(style.get(), source.getAnimation()) : kind == Kind.OUTBURST ? Outburst::fells : Stuns::apply,
            kind, player.level().getGameTime());
    }

    private static Reaction reactionTo(FightingStyle style, @Nullable AnimationAccessor<? extends StaticAnimation> lastHit) {
        if (FightingStyleRules.lastHitBends(style)) {
            return Stuns::bendOver;
        }
        return SorceryStyleHits.whipOf(lastHit).<Reaction>map(whip -> (target, seconds) -> Stuns.whip(target, seconds, whip)).orElse(Stuns::apply);
    }

    /** Server, battle mode. The damage of the hit is known: apply the finisher that was noted for it. */
    private static void afterHitDealt(DealDamageEvent.Post event) {
        Pending noted = pending;
        pending = null;
        if (noted == null || event.getEntityPatch().getOriginal() != noted.attacker() || event.getTarget() != noted.target()
            || noted.attacker().level().getGameTime() != noted.gameTime()) {
            return;
        }
        // In the "post" event this is the final damage, after the target's armor. A hit that
        // took nothing (blocked, absorbed) does not stun or push, as with every Epic Fight hit.
        if (!(event.getModifiedDamage() > 0.0F)) {
            return;
        }
        Vec3 from = event.getDamageSource().getInitialPosition();
        if (!noted.target().isAlive()) {
            if (noted.kind() == Kind.LAST_HIT) {
                KillingBlow.notes(noted.attacker(), noted.target(), from != null ? from : noted.attacker().position(), noted.finisher().knockbackBlocks(), 0.0F,
                    FightingStyleRules.lastHitBends(noted.style()) ? KillingBlowRules.Throw.INTO_THE_BODY : KillingBlowRules.Throw.AHEAD);
            }
            return;
        }
        FightingStyleRules.Finisher finisher = noted.finisher();
        // Whoever an Outburst throws down lies as long as his fall is drawn, and an Implosion has a stun of its own: no hold of a series is asked for them.
        if (finisher.stuns() && noted.kind() != Kind.LATE_RAM && !noted.kind().hasEnergy()) {
            float held = HoldStun.beforeLastHit(noted.attacker(), noted.target());
            finisher = new FightingStyleRules.Finisher(Math.max(finisher.stunSeconds(), held), finisher.knockbackBlocks());
        }
        if (noted.kind().hasEnergy()) {
            Outburst.energyHurts(noted.attacker(), noted.target());
            if (!noted.target().isAlive()) {
                return;
            }
        }
        boolean pulled = noted.kind() == Kind.IMPLOSION;
        Vec3 pushedFrom = pulled ? Implosion.pushedFrom(noted.target(), Implosion.heap(noted.attacker())) : from != null ? from : noted.attacker().position();
        // Whoever is pulled to a place must not fly past it, however light he is.
        Finished done = finish(noted.target(), finisher, noted.reaction(), pushedFrom, pulled ? Pushes::strengthNear : Pushes::strength);
        if (noted.kind() == Kind.COUNTER) {
            HoldStun.seriesOver(noted.target()); // A counter is no hit of the series: no special may prolong its stun.
        } else if (!noted.kind().isZone()) {
            HoldStun.afterLastHit(noted.attacker(), noted.target()); // A Zone ends no series: he may go on with the first hit of one.
        }
        // Remembered for the test panel; the rules are done with this hit.
        noted.attacker().setData(SorceryAttachments.LAST_FINISHER, Optional.of(new LastFinisher(
            noted.target().getName().getString(), done.stunned(), finisher.stunSeconds(), done.pushStrength(),
            noted.attacker().level().getGameTime())));
        if (FightLog.reaches(noted.attacker())) {
            boolean pushed = done.pushStrength() > 0.0F;
            FightLog.add(noted.attacker(),
                FightLogText.finisher(noted.kind().word, noted.target().getName().getString(), finisher.stuns(), done.stunned(),
                    finisher.stunSeconds(), finisher.pushes(), pushed, finisher.knockbackBlocks()),
                FightingStyleText.finished(noted.kind().words, noted.style(), finisher, done.stunned(), pushed,
                    TrainingDummy.isDummy(noted.target())));
        }
    }

    /**
     * Server, outside battle mode. A plain vanilla punch has no combo and so no last hit, but
     * the style's damage number applies to it like to any fist hit.
     */
    private static void beforeVanillaHitDealt(LivingDamageEvent.Pre event) {
        ServerPlayer player = MeleeHits.vanillaAttacker(event.getSource());
        if (player == null) {
            return;
        }
        Optional<FightingStyle> style = fistStyleOf(EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class));
        if (style.isEmpty()) {
            return;
        }
        float multiplier = SorceryConfig.styleModifiers(style.get()).fistDamage();
        if (multiplier != 1.0F) {
            event.setNewDamage(event.getNewDamage() * multiplier);
        }
    }

    /**
     * The combo list the attacker's main hand uses. It is asked from the weapon's capability, so it is right for every
     * style and for a combo of any length. Empty for a mob.
     */
    private static List<AnimationAccessor<? extends AttackAnimation>> comboOf(LivingEntityPatch<?> patch) {
        if (!(patch instanceof PlayerPatch<?> playerPatch)) {
            return List.of();
        }
        CapabilityItem fists = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND);
        return fists.getAutoAttackMotion(playerPatch);
    }

    /** Both sides. Is the blow he is in right now the last ground hit of his series? */
    public static boolean isInTheLastHit(PlayerPatch<?> patch) {
        List<AnimationAccessor<? extends AttackAnimation>> combo = comboOf(patch);
        int place = MeleeHits.placeInCombo(patch.getAnimator().getPlayerFor(null).getRealAnimation(), combo);
        return place >= 0 && place == FightingStyleRules.finisherIndex(combo.size());
    }

    /** Is this clip the last ground hit of that combo ({@link FightingStyleRules#finisherIndex})? */
    private static boolean isLastGroundHit(LivingEntityPatch<?> patch, @Nullable AnimationAccessor<? extends StaticAnimation> clip) {
        List<AnimationAccessor<? extends AttackAnimation>> combo = comboOf(patch);
        int place = MeleeHits.placeInCombo(clip, combo);
        return place >= 0 && place == FightingStyleRules.finisherIndex(combo.size());
    }

    /** Which ordinary hit is this clip, one of the series or one outside it, such as the counter? Empty for a special and any other clip. */
    public static Optional<OrdinaryHit> ordinaryHitOf(LivingEntityPatch<?> patch, @Nullable AnimationAccessor<? extends StaticAnimation> clip) {
        if (clip == null || fistStyleOf(patch).isEmpty()) {
            return Optional.empty();
        }
        return SorceryDefense.blowOf(clip.registryName()).or(() -> ordinaryHit(patch, clip));
    }

    /** Which ordinary hit of that combo is this clip? Empty for a special and any other clip. */
    private static Optional<OrdinaryHit> ordinaryHit(LivingEntityPatch<?> patch, @Nullable AnimationAccessor<? extends StaticAnimation> clip) {
        List<AnimationAccessor<? extends AttackAnimation>> combo = comboOf(patch);
        return OrdinaryHit.at(MeleeHits.placeInCombo(clip, combo), combo.size());
    }

    /**
     * Applies a finisher to a target: the stun first, then the push away from {@code from}.
     * Public so that a GameTest can call it with a plain mob.
     * <p>
     * The order matters. Epic Fight's stun stops the target where it stands and cancels vanilla
     * knockback for the rest of the tick; the push is then given through Epic Fight's own
     * method, which sets the target sliding. The push comes with the stun: when the style sets a
     * stun and the target cannot be stunned (stun immunity, or a kind of entity Epic Fight does
     * not animate), it is not pushed either. One who was held up to the limit and must get his turn
     * ({@link HoldStun#mustGetHisTurn}) is only pushed. A style with no stun of its own (0 seconds) pushes
     * on top of whatever Epic Fight did for the clip.
     *
     * @param reaction how he takes the stun
     * @param from     where the push comes from, normally the attacker's position
     */
    public static Finished finish(LivingEntity target, FightingStyleRules.Finisher finisher, Reaction reaction, Vec3 from) {
        return finish(target, finisher, reaction, from, Pushes::strength);
    }

    private static Finished finish(LivingEntity target, FightingStyleRules.Finisher finisher, Reaction reaction, Vec3 from, Force force) {
        boolean stunned = false;
        if (finisher.stuns()) {
            stunned = reaction.stun(target, finisher.stunSeconds());
            if (!stunned && !HoldStun.mustGetHisTurn(target)) {
                return Finished.NOTHING;
            }
        }
        float strength = 0.0F;
        if (finisher.pushes()) {
            HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
            if (patch != null) {
                strength = force.of(patch, finisher.knockbackBlocks());
                // Takes the target's knockback resistance off by itself.
                patch.knockBackEntity(from, strength);
            }
        }
        return new Finished(stunned, strength);
    }

    /**
     * The damage of the technique's second impact for this player: the base damage times the
     * multiplier of the style they fight in. A player with no style in use gets the base damage.
     */
    public static float impactDamage(Player player, float baseDamage) {
        Optional<FightingStyle> style = SorceryPlayers.fightingStyleInUse(player);
        if (style.isEmpty()) {
            return Math.max(0.0F, baseDamage);
        }
        return FightingStyleRules.impactDamage(baseDamage, SorceryConfig.styleModifiers(style.get()));
    }
}
