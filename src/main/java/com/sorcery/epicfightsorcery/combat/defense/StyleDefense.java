package com.sorcery.epicfightsorcery.combat.defense;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Kept;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Opening;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.Chasing;
import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.config.StyleConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.BlowSounds;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.energy.skills.AfterimageFeint;
import com.sorcery.epicfightsorcery.energy.skills.Outburst;
import com.sorcery.epicfightsorcery.energy.skills.OutburstForm;
import com.sorcery.epicfightsorcery.energy.skills.QuickLegs;
import com.sorcery.epicfightsorcery.energy.skills.StoredPulse;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.DodgeAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.EventContext;
import yesman.epicfight.api.event.types.entity.DodgeEvent;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.event.types.player.ComboAttackEvent;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.api.event.types.player.SkillConsumeEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.registry.entries.EpicFightMobEffects;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * How the four bare-hand fighting styles defend themselves, on the server (the author's pick, sets 1, 3, 5
 * and 7). The clips are in {@code registry/SorceryDefense}, the numbers in {@link DefenseNumbers}, the key in
 * {@link StyleDodgeSkill}. What is here:
 * <ul>
 *   <li><b>For every style:</b> what a block costs, and the <b>answer</b> to a blow that was stopped. What
 *       a key gives then:
 *       <ul>
 *         <li>after a <b>block</b>, with the guard still up and only for a moment ({@code style.answerAfterBlockSeconds}): the attack key the <b>Punish</b>, a quick
 *             light blow, and the guard stays ({@link GuardPunish}); the special key the <b>Zone</b>, a small sweep all round him
 *             ({@link GuardZone}). One of the two for one blow. Without a blow both keys do nothing and the guard stays: whoever wants
 *             out of it lets go of its key, and a click is the series as always;</li>
 *         <li>after a <b>parry</b> the Punish comes by itself. From its landing on the attack key begins the series, and the special key is the
 *             <b>counter</b> of the style;</li>
 *         <li>after a <b>dodge</b> or a dash that a blow has missed or met in vain, the attack key is that counter. It takes the place of
 *             one punch of the series, which goes on after it where it was.</li>
 *       </ul></li>
 *   <li><b>For every style, the perfect dodge:</b> a dodge at the last moment gives back what it cost ({@link PerfectDodges}).</li>
 *   <li><b>Plain, shield and answer:</b> his guard stays up during the dash.</li>
 *   <li><b>Step-in, always at the enemy:</b> he walks on behind the guard, he has two dodges aside
 *       ({@link SideDodges}), and no dodge breaks the series. The start of his dash is protected,
 *       and it has to come back; under the foot that pushes him off the floor breaks, which is only a picture.</li>
 *   <li><b>Braced, the rock:</b> after a block he shoves away whoever stands in front of him. No blow stops his dash,
 *       and it shoves people aside.</li>
 *   <li><b>Folding, out of reach:</b> a blocked blow takes him back with it, his dash goes round the enemy, and after a
 *       blow that missed him the special key leaps him back at whoever struck.</li>
 * </ul>
 * Nobody is held, caught or lifted by any of it. Server thread only.
 */
public final class StyleDefense {
    private StyleDefense() {}

    /** Before {@code combat/guard/CeGuard}, which pays a block out of the Focus: it has to see the style's price. */
    private static final int BEFORE_THE_FOCUS_PAYS = 10;
    /** Epic Fight's guard listens at 1 and has decided by then. */
    private static final int AFTER_THE_GUARD = -100;

    /** Braced, as drawn: how far from him the arms push somebody after a block, and the shoulder in the dash. */
    private static final double SHOVE_REACH = 2.6;
    private static final double BARGE_REACH = 1.6;
    /** Folding's dash: so far from his middle he brushes somebody, half a block beside his body; and so far he comes in a tick. */
    private static final double BRUSHES = 0.8;
    private static final double RUNS_AHEAD = 0.7;
    /** Step-in, as drawn: where his rear foot stands when the dash begins, in blocks from his middle. */
    private static final double PUSHES_OFF_BEHIND = 0.45;
    private static final double PUSHES_OFF_RIGHT = 0.35;
    /** A Punish meets whoever stands less than about 70 degrees from where he looks, as cosine. */
    private static final double PUNISHES_AHEAD = 0.35;
    /** A shot from further round than 30 degrees, as sine, comes from the side. */
    private static final double AIMED_FROM_THE_SIDE = 0.5;
    /** Blocks from his middle at which a shot from ahead counts as one on that side. */
    private static final double BESIDE_HIS_MIDDLE = 0.1;
    /** Blocks in a tick. Behind his guard he walks faster than that, and standing he does not move at all. */
    private static final double WALKS_ASIDE = 0.02;

    /** Under this name travels with a press, how many ticks ago the key went down ({@code client/KeyDownTime}). Missing = just now. */
    public static final String TICKS_AGO = "sorcery_ticks_ago";

    /** Called once from the mod constructor. */
    public static void init() {
        EpicFightEventHooks.Player.CONSUME_SKILL.registerEvent(StyleDefense::blockCosts, BEFORE_THE_FOCUS_PAYS);
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(StyleDefense::aKeyWentDown);
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(StyleDodgeSkill::refusesWhoRests);
        EpicFightEventHooks.Player.COMBO_ATTACK.registerEvent(StyleDefense::beforePunch);
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerEvent(StyleDefense::duringAStep);
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerContextAwareEvent(
            StyleDefense::afterTheGuard, "epicfight_sorcery:style_defense", AFTER_THE_GUARD);
        EpicFightEventHooks.Entity.ON_DODGE.registerEvent(StyleDefense::blowHitTheOldPlace);
        TestPanelSources.register(StyleDefense::panelRows);
        PerfectDodges.init();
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
                event.setAmount(event.getAmount() * SorceryConfig.STYLE.defense(style).blockCost()));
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
                    FightingStyleRules.pushStrength(SorceryConfig.STYLE.foldingGiveWayBlocks.get().floatValue(), FightingStyleRules.REFERENCE_WEIGHT));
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
                SpecialEffects.push(enemy, SorceryConfig.STYLE.bracedShoveBlocks.get().floatValue(), player.position());
                FightLog.note(player, "The block shoved " + enemy.getName().getString() + " away.");
            }
        }
    }

    private static int shoveRest() {
        return Math.round(SorceryConfig.STYLE.bracedShoveRestSeconds.get().floatValue() * 20.0F);
    }

    private static List<LivingEntity> opponentsWithin(ServerPlayer player, double reach) {
        return player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(reach, 0.5, reach),
            other -> other != player && other.isAlive() && BlowTargets.isEnemy(player, other)
                && other.position().distanceTo(player.position()) <= reach + other.getBbWidth() / 2.0);
    }

    // =====================================================================
    // The answer
    // =====================================================================

    private static void open(ServerPlayerPatch patch, Opening by) {
        ServerPlayer player = patch.getOriginal();
        if (by == Opening.BLOCK) {
            stateOf(player).openAfterABlock(now(player), SorceryConfig.STYLE.blockAnswerSeconds.get().floatValue(), player.connection.latency());
        } else {
            stateOf(player).open(now(player), Math.round(SorceryConfig.STYLE.answerSeconds.get().floatValue() * 20.0F), by);
        }
        Chasing.tellOfTheCounter(player);
    }

    /** Server. Something else has begun, a special or a dodge: nothing answers the last blow any more. */
    public static void close(ServerPlayer player) {
        stateOf(player).close();
        Chasing.tellOfTheCounter(player);
    }

    /** For how many ticks from now on the special key of this player is the counter of his style; 0 = it is not. */
    public static int counterTicksLeft(Player player) {
        return stateOf(player).counterTicksLeft(now(player));
    }

    /** Server. For how many ticks from now on his screen may say that the special key is the Zone; 0 = it is not. */
    public static int zoneTicksLeft(Player player) {
        int ticks = stateOf(player).zoneTicksLeft(now(player));
        // For a tester with "Zone at once", and for whoever has the Instant pulse ready, the key is the Zone without a blow: his screen is told so without one.
        return ticks == 0 && (ZoneAtOnce.isOnForTest(player) || pulsesWithoutABlow(player)) ? ZoneAtOnce.shownTicks(now(player)) : ticks;
    }

    /** Server. His guard is up and has stopped nothing: would the special key still give him a Zone, because of the energy in it ({@link Outburst#needsNoBlow})? */
    private static boolean pulsesWithoutABlow(Player player) {
        return player instanceof ServerPlayer fighter && stateOf(player).mayZone(now(player)) && isGuarding(fighter) && Outburst.needsNoBlow(fighter);
    }

    private static boolean isGuarding(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        return patch != null && patch.getHoldingSkill() instanceof GuardSkill;
    }

    /** Server. Is there cursed energy in the Zone he began last, and what does it make of it? Empty for a plain one. */
    public static Optional<OutburstForm> outburst(Player player) {
        return stateOf(player).outburst();
    }

    /** Server. The Zone of this player is landing: is it an Outburst that nobody was shown yet? True once for each. */
    static boolean outburstLands(ServerPlayer player) {
        return stateOf(player).outburstLands();
    }

    /** Server. For how many ticks from now on the Zone rests; 0 = it does not. */
    public static int zoneRestLeft(Player player) {
        return Math.max(0, stateOf(player).zoneRestLeft(now(player)));
    }

    /** Server, for {@code combat/cooldown/Cooldown}, as the five below. */
    public static Rest zoneRest(Player player) {
        return hasState(player) ? stateOf(player).zoneRest() : Rest.OVER;
    }

    public static void endZoneRest(ServerPlayer player) {
        stateOf(player).zoneHasRested();
    }

    /** Both sides. For Folding the dash uses up what his dodges use up, so it is {@link #dodgeRest} there. */
    public static Rest dashRest(Player player) {
        return hasState(player) ? stateOf(player).dashRest() : Rest.OVER;
    }

    /** Both sides. Of the dodges that are missing, the one that comes back next. */
    public static Rest dodgeRest(Player player) {
        return hasState(player) ? stateOf(player).nextDodge(now(player)) : Rest.OVER;
    }

    /** His client counts this rest itself, so it is told with the packet with which a perfect dodge gives a move back; it does nothing but end the rests. */
    public static void endDashRest(ServerPlayer player) {
        stateOf(player).comesBack(false, true);
        PacketDistributor.sendToPlayer(player, new PerfectDodgePayload(false, true));
    }

    /** The same for the dodges. A pair stays a pair: while its second move may still follow nothing comes back, or his next move would be a first one again. */
    public static void endDodgeRests(ServerPlayer player) {
        if (!stateOf(player).maySecond(now(player))) {
            stateOf(player).comesBack(true, false);
            PacketDistributor.sendToPlayer(player, new PerfectDodgePayload(true, false));
        }
    }

    /** Asked first where many are asked, so that nothing is made for a player who never dodged. */
    private static boolean hasState(Player player) {
        return player.hasData(SorceryAttachments.DEFENSE_STATE);
    }

    /** The player's own client hears the same from the server ({@code combat/special/ChasePayload}). */
    public static void hears(Player player, int counterTicks, int zoneTicks, int zoneRestTicks) {
        stateOf(player).hears(now(player), counterTicks, zoneTicks, zoneRestTicks);
    }

    /** The player's own client sends a click out of the raised guard ({@code client/KeyDownTime}). */
    public static void clicksInTheBlock(Player player) {
        stateOf(player).clicksInTheBlock();
    }

    /** Server. Epic Fight has a press in hand: remembers when the key went down, for the attack key and the special key. */
    private static void aKeyWentDown(SkillCastEvent event) {
        if (event.getPlayerPatch() instanceof ServerPlayerPatch patch && event.getArguments() != null
                && (event.getSkillContainer().getSlot() == SkillSlots.COMBO_ATTACKS || event.getSkillContainer().getSlot() == SkillSlots.WEAPON_INNATE)) {
            ServerPlayer player = patch.getOriginal();
            stateOf(player).pressed(now(player) - Math.max(0, event.getArguments().getInt(TICKS_AGO)));
        }
    }

    /** Epic Fight is about to choose the next punch. Where this press is an answer, or nothing at all, that comes in its place. */
    private static void beforePunch(ComboAttackEvent event) {
        ServerPlayerPatch patch = event.getPlayerPatch();
        ServerPlayer player = patch.getOriginal();
        Optional<FightingStyle> style = StyleDodgeSkill.styleOf(patch);
        if (style.isEmpty() || !player.onGround() || player.isPassenger()) {
            return;
        }
        DefenseState state = stateOf(player);
        Opening opening = state.answeredByThePress().orElse(null);
        if (opening == Opening.DODGE || opening == Opening.DASH_BLOCK) {
            event.cancel();
            answer(patch, SorceryDefense.of(style.get()).answer(), "counter", after(opening));
        } else if (opening == Opening.PARRY) {
            if (isAPunishComing(patch, style.get())) {
                event.cancel();
                state.keep(Kept.ATTACK);
                return;
            }
            close(player);
            // The Punish was the prick, and now the series begins.
            patch.getSkill(SkillSlots.COMBO_ATTACKS).getDataManager().setData(EpicFightSkillDataKeys.COMBO_COUNTER, 0);
        } else if (patch.getHoldingSkill() instanceof GuardSkill) {
            event.cancel();
            if (opening == Opening.BLOCK) {
                punishOnAClick(patch, style.get());
            }
        } else if (opening == Opening.BLOCK) {
            close(player); // He has let go of the guard: this is the way out, and an ordinary hit.
        }
    }

    /**
     * Both sides. Does the special key belong to the defence now and not to the specials? With the guard up always: there it is the Zone or
     * nothing, and never a special that takes the guard down. After a parry too, as long as the counter is open.
     */
    public static boolean takesTheSpecialKey(PlayerPatch<?> patch) {
        return StyleDodgeSkill.styleOf(patch).isPresent()
            && (patch.getHoldingSkill() instanceof GuardSkill || patch.getOriginal().onGround() && counterTicksLeft(patch.getOriginal()) > 0);
    }

    /**
     * Server. He has pressed the special key, and it belongs to the defence.
     *
     * @param begins what Epic Fight does when a skill begins: it takes the guard down and tells his client
     */
    public static void onTheSpecialKey(ServerPlayerPatch patch, Runnable begins) {
        ServerPlayer player = patch.getOriginal();
        DefenseState state = stateOf(player);
        FightingStyle style = StyleDodgeSkill.styleOf(patch).orElseThrow();
        Opening opening = state.answeredByThePress().orElse(null);
        if (!player.onGround() || player.isPassenger()) {
            return;
        }
        // A tester's switch: no blow before the Zone and no rest after it.
        boolean atOnce = ZoneAtOnce.isOnForTest(player);
        if (opening == Opening.PARRY) {
            if (isAPunishComing(patch, style)) {
                state.keep(Kept.SPECIAL);
                return;
            }
            begins.run();
            answer(patch, SorceryDefense.of(style).answer(), "counter", after(opening));
        } else if (patch.getHoldingSkill() instanceof GuardSkill
                && (atOnce || state.mayZone(now(player)) && (opening == Opening.BLOCK || Outburst.needsNoBlow(player)))) {
            begins.run();
            // With the skill key on and enough in the bar it is an Outburst: the same sweep, further, and they fall.
            Optional<OutburstForm> outburst = Outburst.takes(player);
            int rest = atOnce ? 0 : outburst.map(OutburstForm::restTicks).orElseGet(() -> Math.round(SorceryConfig.STYLE.zoneRestSeconds.get().floatValue() * 20.0F));
            state.zoneBegins(now(player), rest, outburst);
            answer(patch, SorceryDefense.of(style).zone(), outburst.map(form -> form.skill().shownName()).orElse("Zone"),
                opening == Opening.BLOCK ? after(opening) : atOnce ? "at once, for a test" : "without a blow");
            if (outburst.isPresent()) {
                SpecialFx.skillBegins(player);
                EnergyVoice.flaresUp(player);
            }
        }
    }

    private static String after(Opening opening) {
        return "after " + opening.words();
    }

    /** @param how what the fight log says of the way it came, such as "after a block" */
    private static void answer(ServerPlayerPatch patch, AnimationAccessor<? extends StaticAnimation> clip, String what, String how) {
        ServerPlayer player = patch.getOriginal();
        close(player);
        patch.playAnimationSynchronized(clip, 0.0F);
        // As after Epic Fight's own punch out of a run: the next one starts from standing.
        player.setSprinting(false);
        patch.resetSprintTickCount();
        patch.updateEntityState();
        FightLog.note(player, "The " + what + ", " + how + ".");
    }

    // =====================================================================
    // The Punish: an answer that keeps the guard up
    // =====================================================================

    /** He clicks with the guard up. One Punish for one blocked blow, and never a second before the first has landed. */
    private static void punishOnAClick(ServerPlayerPatch patch, FightingStyle style) {
        DefenseState state = stateOf(patch.getOriginal());
        boolean onItsWay = !state.isPunishingByItself() && GuardPunish.playedBy(patch).filter(punish -> !punish.hasLanded(patch)).isPresent();
        float stamina = SorceryConfig.STYLE.punishStamina.get().floatValue();
        if (onItsWay
                || stamina > 0.0F && !patch.consumeForSkill(EpicFightSkills.COMBO_ATTACKS.get(), Skill.Resource.STAMINA, stamina)) {
            return;
        }
        state.punished();
        // One answer for one blow: his screen must not offer the Zone any longer.
        Chasing.tellOfTheCounter(patch.getOriginal());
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
     * can reach, so never after an arrow. Then the parry does not push him, and the Punish neither: it is the prick that begins the series, so
     * he has to stay in reach.
     */
    public static boolean parryPunishes(ServerPlayerPatch patch, Entity attacker) {
        ServerPlayer player = patch.getOriginal();
        boolean follows = SorceryConfig.STYLE.punishAfterParry.get() && StyleDodgeSkill.styleOf(patch).isPresent()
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
            noPunishIsComing(patch);
            return;
        }
        stateOf(player).punishesByItself();
        punish(patch, style.get(), SpecialPaths.yawTo(player, enemy.get()));
        FightLog.note(player, "The parry punishes " + enemy.get().getName().getString() + " by itself.");
    }

    /** From the parry until its Punish has landed: that one always comes, and whatever he presses follows it. Any other clip ends this. */
    private static boolean isAPunishComing(ServerPlayerPatch patch, FightingStyle style) {
        DefenseState state = stateOf(patch.getOriginal());
        if (state.parried().isEmpty()) {
            return false;
        }
        return state.isPunishingByItself() ? GuardPunish.playedBy(patch).filter(punish -> !punish.hasLanded(patch)).isPresent()
            : SorceryDefense.of(style).parries().stream().anyMatch(clip -> SpecialMoves.isPlaying(patch, clip.registryName().toString()));
    }

    /** It has landed, or it does not come after all: now what he pressed until then. */
    private static void noPunishIsComing(ServerPlayerPatch patch) {
        switch (stateOf(patch.getOriginal()).noPunishIsComing()) {
            case ATTACK -> patch.getSkill(SkillSlots.COMBO_ATTACKS).requestCasting(patch, new CompoundTag());
            case SPECIAL -> patch.getSkill(SkillSlots.WEAPON_INNATE).requestCasting(patch, new CompoundTag());
            case NOTHING -> { }
        }
    }

    /**
     * What it looks like when bare hands stop something from far. In a block he waves it aside with one arm. Parried,
     * each style has its own way: the plain one and Step-in dodge aside by themselves, Braced knocks it away and does not move. Folding always
     * gets out of its line. Empty for whoever stands near, and with a weapon.
     */
    public static Optional<AnimationAccessor<? extends StaticAnimation>> stopsFromFar(ServerPlayerPatch patch, Entity offender, boolean parried) {
        ServerPlayer player = patch.getOriginal();
        Optional<FightingStyle> style = StyleDodgeSkill.styleOf(patch);
        if (style.isEmpty() || offender instanceof LivingEntity enemy && canPunish(player, enemy)) {
            return Optional.empty();
        }
        DefenseState state = stateOf(player);
        SorceryDefense.Clips clips = SorceryDefense.of(style.get());
        Optional<Boolean> lowOnTheRight = style.get() == FightingStyle.FOLDING ? isLow(patch, clips) : Optional.empty();
        // Still down on one side he goes straight over to the other.
        state.meetsAShot(lowOnTheRight.map(right -> right ? 1.0 : -1.0).orElseGet(() -> onHisRight(patch, offender)));
        boolean onTheRight = state.isShotOnTheRight();
        if (lowOnTheRight.isPresent()) {
            return Optional.of(clips.secondWave(onTheRight));
        }
        if (!parried || style.get() == FightingStyle.FOLDING) {
            return Optional.of(clips.wave(onTheRight));
        }
        if (style.get() == FightingStyle.BRACED) {
            return Optional.of(clips.secondWave(onTheRight));
        }
        if (offender instanceof Projectile && dodgesShots(style.get()) && mayDodgeAside(patch, style.get(), onTheRight)) {
            return Optional.of(SorceryDefense.of(style.get()).step(dodgesTo(patch, onTheRight)));
        }
        return Optional.of(clips.wave(onTheRight));
    }

    /** Server. He meets this shot with an arm: with the right one? It is that of the side the shot comes to; straight at him, the other one than last time. */
    public static boolean isMetOnTheRight(ServerPlayerPatch patch, Projectile shot) {
        DefenseState state = stateOf(patch.getOriginal());
        state.meetsAShot(onHisRight(patch, shot));
        return state.isShotOnTheRight();
    }

    /** Does this style parry a shot with a dodge? */
    public static boolean dodgesShots(FightingStyle style) {
        return SorceryConfig.GUARD.shotsParryDodges.get() && (style == FightingStyle.DIVERGENT || style == FightingStyle.STEP_IN);
    }

    /**
     * Is his style the one whose parry of what comes from far is drawn as getting out of its line, with no arm in its way? Then that parry
     * is heard as a dodge, not as a blow that meets an arm.
     */
    public static boolean getsOutOfTheLine(ServerPlayerPatch patch) {
        return StyleDodgeSkill.styleOf(patch).filter(FightingStyle.FOLDING::equals).isPresent();
    }

    /** Does he get out of the way of a shot, so that it flies on past him? Otherwise his arm meets it. */
    public static boolean letsTheShotPass(ServerPlayerPatch patch) {
        return getsOutOfTheLine(patch) || stepOf(patch).isPresent();
    }

    /** How clearly it is on his right, from -1 to 1: where it comes from, and for a shot from ahead on which side of his middle it would hit. */
    private static double onHisRight(ServerPlayerPatch patch, Entity offender) {
        ServerPlayer player = patch.getOriginal();
        Vec3 right = toTheRight(patch.getYRot());
        // A shot may already be so close that its place says nothing.
        Vec3 from = offender instanceof Projectile shot ? shot.getDeltaMovement().scale(-1.0) : offender.position().subtract(player.position());
        double comesFrom = from.multiply(1.0, 0.0, 1.0).normalize().dot(right);
        if (Math.abs(comesFrom) > AIMED_FROM_THE_SIDE || !(offender instanceof Projectile)) {
            return comesFrom;
        }
        Vec3 way = offender.getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize();
        Vec3 to = player.position().subtract(offender.position()).multiply(1.0, 0.0, 1.0);
        Vec3 nearest = way.scale(to.dot(way)).subtract(to);
        return Math.clamp(nearest.dot(right) / BESIDE_HIS_MIDDLE / 2.0, -1.0, 1.0);
    }

    /** The way of his own dodge out of a shot: where he is walking to, else away from the shot. */
    private static DefenseMove dodgesTo(ServerPlayerPatch patch, boolean shotOnTheRight) {
        // The server does not hear of the keys, only how he moves.
        double walks = patch.getOriginal().getKnownMovement().dot(toTheRight(patch.getYRot()));
        boolean toTheRight = Math.abs(walks) > WALKS_ASIDE ? walks > 0.0 : !shotOnTheRight;
        return toTheRight ? DefenseMove.RIGHT : DefenseMove.LEFT;
    }

    /** Nobody asked him whether he wants that dodge, so it never takes him against a wall, over an edge or into lava. */
    private static boolean mayDodgeAside(ServerPlayerPatch patch, FightingStyle style, boolean shotOnTheRight) {
        ServerPlayer player = patch.getOriginal();
        DefenseMove move = dodgesTo(patch, shotOnTheRight);
        double blocks = SorceryConfig.STYLE.defense(style).blocks(move);
        Vec3 way = toTheRight(patch.getYRot()).scale(move == DefenseMove.RIGHT ? blocks : -blocks);
        return player.onGround() && !player.isPassenger() && SpecialPaths.isSafe(player, way.scale(0.5)) && SpecialPaths.isSafe(player, way);
    }

    /** Folding: is he down on one side out of the line of a shot, or on the way there? Then true if his other side, that of the next shot, is the right. */
    private static Optional<Boolean> isLow(ServerPlayerPatch patch, SorceryDefense.Clips clips) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (playing.isEnd() || playing.getElapsedTime() > SorceryDefense.LOW_UNTIL) {
            return Optional.empty();
        }
        ResourceLocation clip = playing.getRealAnimation().registryName();
        for (boolean shotOnTheRight : new boolean[] {true, false}) {
            // Asked this way round: Epic Fight's empty clip has no name.
            if (clips.wave(shotOnTheRight).registryName().equals(clip) || clips.secondWave(shotOnTheRight).registryName().equals(clip)) {
                return Optional.of(!shotOnTheRight);
            }
        }
        return Optional.empty();
    }

    /** One block to the right of somebody who faces this way. */
    public static Vec3 toTheRight(float yaw) {
        return SpecialPaths.ahead(yaw + 90.0F);
    }

    /** Was the last shot he has stopped on his right? */
    public static boolean isShotOnTheRight(ServerPlayer player) {
        return stateOf(player).isShotOnTheRight();
    }

    /** Whom he has parried and may punish for it, if that one is still there. */
    private static Optional<LivingEntity> parriedBy(ServerPlayer player) {
        OptionalInt id = stateOf(player).parried();
        return id.isPresent() && player.level().getEntity(id.getAsInt()) instanceof LivingEntity enemy && canPunish(player, enemy)
            ? Optional.of(enemy) : Optional.empty();
    }

    /** Server. Is the Punish he is in the one that follows a parry by itself? */
    public static boolean isPunishingByItself(ServerPlayer player) {
        return stateOf(player).isPunishingByItself();
    }

    private static boolean canPunish(ServerPlayer player, LivingEntity enemy) {
        return enemy.isAlive() && FloorWave.isWithin(player.position(), enemy, SorceryConfig.STYLE.punishReach.get());
    }

    /** The fist is there. After a parry it meets that attacker and nobody else, otherwise the first one in front of him. Called by the clip. */
    static void punishLands(ServerPlayerPatch patch, GuardPunish punish) {
        ServerPlayer player = patch.getOriginal();
        boolean ofAParry = stateOf(player).isPunishingByItself();
        Optional<LivingEntity> enemy = ofAParry ? parriedBy(player)
            : FloorWave.inFrontOf(player, player.position(), patch.getYRot(), SorceryConfig.STYLE.punishReach.get(), PUNISHES_AHEAD).stream().findFirst();
        patch.removeHurtEntities();
        enemy.ifPresent(met ->
            FloorWave.hit(patch, punish.blow(patch), met, BlowSounds.hit(punish.style(), HitKind.COMBO)));
        StoredPulse.bursts(patch);
        if (ofAParry) {
            noPunishIsComing(patch);
        }
    }

    // =====================================================================
    // The dash and the dodges
    // =====================================================================

    /**
     * The clip of a move. The first dash always goes straight and ends in front of whoever stands in the way. Folding's second one goes round
     * him, if he is not too big and there is room behind him; with nobody there, straight on.
     * A dodge on the slant turns him to the enemy he looks at; where that way is not free it is the dodge aside.
     *
     * @param second it is the second of a pair
     * @param yaw    the way his body faces in it
     * @param mayBeQuick false for a dodge the server starts itself and that is paid for already: the cursed dash is not asked
     */
    static AnimationAccessor<DefenseStep> clipOf(ServerPlayerPatch patch, FightingStyle style, DefenseMove move, boolean second, float yaw, boolean mayBeQuick) {
        boolean goesRound = second && move == DefenseMove.DASH
            && SpecialPaths.mayGoRound(patch.getOriginal(), yaw, false, DefensePaths::isInTheWay);
        if (goesRound) {
            return SorceryDefense.dashRound();
        }
        if (second) {
            return SorceryDefense.second(move);
        }
        SorceryDefense.Clips clips = SorceryDefense.of(style);
        DefenseMove goes = SideDodges.wayOf(style, move, stateOf(patch.getOriginal()).missing(now(patch.getOriginal())));
        if (!goes.isSlant()) {
            // With the skill key on and the price in the bar the dash is the quick one.
            if (mayBeQuick && goes == DefenseMove.DASH && QuickLegs.takes(patch.getOriginal())) {
                return SorceryDefense.quickDash(style);
            }
            // So is the dodge aside, and the one past the enemy below. The one back is not.
            return mayBeQuick && goes.side() != 0 && QuickLegs.takesDodge(patch.getOriginal()) ? SorceryDefense.quickDodge(style, goes)
                : clips.step(goes);
        }
        boolean quick = mayBeQuick && QuickLegs.takesDodge(patch.getOriginal());
        double blocks = SorceryConfig.STYLE.defense(style).blocks(move);
        Vec3 way = SpecialPaths.ahead(yaw).scale(blocks).add(toTheRight(yaw).scale(blocks * move.side()));
        if (!SpecialPaths.isWayFree(patch.getOriginal(), way)) {
            return quick ? SorceryDefense.quickDodge(style, move.withoutSlant()) : clips.step(move.withoutSlant());
        }
        if (SpecialPaths.whomHeGoesRound(patch.getOriginal(), yaw).isPresent()) {
            return quick ? SorceryDefense.quickSlantTo(style, move) : clips.slantTo(move);
        }
        return quick ? SorceryDefense.quickDodge(style, move) : clips.step(move);
    }

    /**
     * Both sides: Folding's double dodge (the author: "that will be his trait: he is very mobile"). For a moment
     * after a dash or dodge the next one is a second, other move. {@link StyleConfig#foldingSecondWindow} says how long.
     */
    static boolean maySecond(PlayerPatch<?> patch, FightingStyle style) {
        return style == FightingStyle.FOLDING && stateOf(patch.getOriginal()).maySecond(now(patch.getOriginal()));
    }

    /**
     * Both sides: may he begin this move, as far as his rest goes? A dodge that is used up comes back after
     * {@link DefenseNumbers#dodgeRestSeconds}, the dash after {@link DefenseNumbers#dashRestSeconds}. Folding's dash
     * and his dodges are one stock: after the first move he waits, unless the second of the pair follows at once.
     */
    static boolean hasRested(PlayerPatch<?> patch, FightingStyle style, DefenseMove move) {
        DefenseState state = stateOf(patch.getOriginal());
        long now = now(patch.getOriginal());
        return move == DefenseMove.DASH && dashRestsAlone(style) ? state.mayDash(now)
            : SideDodges.mayDodge(style, move, state.missing(now), dodgesInStock(style));
    }

    /** How many dodges he has before the first one has to come back. Two for Step-in, who circles his enemy: the second only aside ({@link SideDodges}). */
    static int dodgesInStock(FightingStyle style) {
        return style == FightingStyle.STEP_IN ? SorceryConfig.STYLE.stepInSideDodges.get() : 1;
    }

    /** Is the rest after a dash only for the dash? For Folding it is not: his dash uses up what his dodges use up. */
    static boolean dashRestsAlone(FightingStyle style) {
        return style != FightingStyle.FOLDING;
    }

    /** Both sides: this dash or dodge has just been let through. Its rest counts from when he is free again. */
    static void moveBegins(PlayerPatch<?> patch, FightingStyle style, DefenseMove move, boolean second) {
        DefenseState state = stateOf(patch.getOriginal());
        long now = now(patch.getOriginal());
        double free = DefenseStep.BLEND + (second ? SorceryDefense.second(move) : SorceryDefense.of(style).step(move)).get().free();
        if (second) {
            state.secondBegins();
        } else {
            double window = style == FightingStyle.FOLDING ? SorceryConfig.STYLE.foldingSecondWindow.get() : 0.0;
            state.begins(now, window > 0.0 ? now + Math.round((free + window) * 20.0) : Long.MIN_VALUE);
        }
        long overAt = now + Math.round(free * 20.0);
        float rest = SorceryConfig.STYLE.restSeconds(style, move);
        if (move == DefenseMove.DASH && dashRestsAlone(style)) {
            state.usesDashUp(overAt, rest);
        } else {
            state.usesDodgeUp(overAt, rest);
        }
    }

    /** Both sides: between the two moves of a pair he can be hit. Seconds in the clip from which its protection holds. */
    static float protectedFrom(LivingEntityPatch<?> patch) {
        return patch instanceof PlayerPatch<?> player && stateOf(player.getOriginal()).inSecond()
            ? SorceryConfig.STYLE.foldingSecondOpen.get().floatValue() : 0.0F;
    }

    /** Do his legs wait after a dodge although a movement key is held ({@link DefenseStep#holdsTheLegsAt})? For {@code client/LegsInThePause}. */
    public static boolean holdsTheLegs(LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return !playing.getAnimation().get().isLinkAnimation() && stepOf(patch).filter(step -> step.holdsTheLegsAt(playing.getElapsedTime())).isPresent();
    }

    /** The dash or dodge this player is in, or blends into. */
    private static Optional<DefenseStep> stepOf(LivingEntityPatch<?> patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return !playing.isEnd() && playing.getRealAnimation().get() instanceof DefenseStep step ? Optional.of(step) : Optional.empty();
    }

    /** Both sides, called by the clip when it begins. */
    static void sideBegins(Player player, DefenseStep step) {
        stateOf(player).stepBegins(now(player), step.move().side(), Math.round((step.free() + SorceryConfig.SPECIAL.afterDodgeSeconds.get().floatValue()) * 20.0F));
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

    /** Both sides. A Black Flash of his has landed: his dash and his dodges are back. */
    public static void restsAreOver(Player player) {
        stateOf(player).restsAreOver();
    }

    /** Server. Has he stopped a blow and can still answer it? */
    public static boolean hasAnAnswer(Player player) {
        return stateOf(player).isOpen(now(player));
    }

    /** Called by the clip when it begins. */
    static void stepBegins(ServerPlayerPatch patch, DefenseStep step) {
        // Of the blows this dash or dodge slips, the first fills the Focus.
        FocusGain.dodgeBegins(patch.getOriginal());
        PerfectDodges.moveBegins(patch.getOriginal());
        if (counterTicksLeft(patch.getOriginal()) > 0) {
            close(patch.getOriginal()); // The special out of the dodge is the one of the dodge.
        }
        if (step.move() == DefenseMove.BACK) {
            AfterimageFeint.backDodgeBegins(patch.getOriginal());
        }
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
        FloorWave.crackUnderAFoot(patch.getOriginal(), foot, SorceryConfig.STYLE.stepInDashCrackBlocks.get());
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
                SpecialEffects.push(enemy, SorceryConfig.STYLE.bracedBargeBlocks.get().floatValue(), enemy.position().subtract(aside));
                FightLog.note(player, "The dash pushed " + enemy.getName().getString() + " aside.");
            }
        }
    }

    /**
     * Folding runs through a crowd: every small enemy he brushes is off his feet for a moment and slides out of the way, without damage
     * and once in a dash. Called by the clip, every tick of the way.
     */
    public static void runsDown(ServerPlayerPatch patch, DefenseStep dash) {
        float seconds = SorceryConfig.STYLE.foldingRunDownSeconds.get().floatValue();
        if (seconds <= 0.0F) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        for (LivingEntity enemy : opponentsWithin(player, RUNS_AHEAD + BRUSHES)) {
            Vec3 to = enemy.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
            // From where he is to where he will be a tick later.
            Vec3 nearest = ahead.scale(Mth.clamp(to.dot(ahead), 0.0, RUNS_AHEAD));
            if (SpecialPaths.isSmall(enemy) && to.distanceTo(nearest) <= BRUSHES + enemy.getBbWidth() / 2.0
                    && stateOf(player).mayShove(enemy.getId(), now(player), Math.round(dash.free() * 20.0F))) {
                HoldStun.offHisFeet(player, enemy, seconds);
                SpecialEffects.push(enemy, SorceryConfig.STYLE.foldingRunDownPushBlocks.get().floatValue(), enemy.position().subtract(right.scale(to.dot(right) < 0.0 ? -1.0 : 1.0)));
                player.serverLevel().sendParticles(ParticleTypes.POOF, enemy.getX(), enemy.getY() + 0.1, enemy.getZ(), 4, 0.2, 0.05, 0.2, 0.02);
                FightLog.note(player, "The dash knocked " + enemy.getName().getString() + " over.");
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
            FightLog.add(player, "Dodged " + source.getEntity().getName().getString(), "The next punch is the counter.");
        }
        open(patch, Opening.DODGE);
        FocusGain.dodged(player, source.getEntity());
        if (step.style() == FightingStyle.FOLDING && step.move().isDodge() && source.getEntity() instanceof LivingEntity striker) {
            Chasing.dodged(player, step.getRegistryName(), striker);
        }
        PerfectDodges.blowWentPast(patch, step, source, secondsIn(patch));
    }

    /** How long the dash or dodge he is in has run, in seconds of its clip; 0 while he still blends into it. */
    private static float secondsIn(ServerPlayerPatch patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime();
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
        DefenseNumbers numbers = SorceryConfig.STYLE.defense(style.get());
        DefenseState state = stateOf(player);
        panel.section("Block, dash, dodge")
            .row("Open for an answer", state.opening(now(player)).map(by -> "yes, to " + by.words()).orElse("no"))
            .row("Zone", state.mayZone(now(player)) ? "ready, after a blocked blow" : state.outburst().map(form -> "rests after: " + form.skill().shownName()).orElse("rests"))
            .row("Block", String.format(Locale.ROOT, "costs x%.2f, walks at %.0f%%", numbers.blockCost(), numbers.guardWalk() * 100.0F))
            .row("Dash / dodge", String.format(Locale.ROOT, "%.1f / %.1f stamina, protected %.2f / %.2f s", numbers.dashStamina(),
                numbers.dodgeStamina(), numbers.dashProtectedSeconds(), numbers.dodgeProtectedSeconds()))
            .row("Dodges left", DodgesLeft.of(patch, 0.0F).map(dodges -> dodges.left() + " of " + dodges.most()
                + (dodges.allBack() ? "" : String.format(Locale.ROOT, ", the next one in %.1f s", dodges.next().seconds()))).orElse("-"))
            .row("Rest of a dash / dodge", String.format(Locale.ROOT, "%.1f / %.1f s", SorceryConfig.STYLE.restSeconds(style.get(), DefenseMove.DASH),
                SorceryConfig.STYLE.restSeconds(style.get(), DefenseMove.BACK)));
    }
}
