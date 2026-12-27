package com.sorcery.epicfightsorcery.defense;

import com.sorcery.epicfightsorcery.combat.MeleeHits;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.energy.QuickLegs;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fx.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * The perfect dodge in the running game ({@link PerfectDodgeRules} has the rules). {@link StyleDefense} tells it of every blow that
 * went past a dash or a dodge. When that dodge was made at the last moment, the stamina of the move comes back and its rest is over,
 * on the server and, by {@link PerfectDodgePayload}, on the player's own client. A blow of the player that lands frees the next one
 * ({@link PerfectDodgeLimit}).
 * <p>
 * Nothing announces it before: the dodge looks and costs as ever until the blow has gone past. {@code /sorcery test perfect}
 * ({@link #toggleForTest}) switches it off for one player, to compare.
 */
public final class PerfectDodges {
    private PerfectDodges() {}

    /** Called by {@link StyleDefense#init}. */
    static void init() {
        // Epic Fight posts this on the server after an attack of its battle mode has dealt its damage.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(PerfectDodges::afterHitDealt);
        NeoForge.EVENT_BUS.addListener(PerfectDodges::onClone);
        TestPanelSources.register(PerfectDodges::panelRows);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(PerfectDodgePayload.TYPE, PerfectDodgePayload.STREAM_CODEC, PerfectDodges::onPayload);
    }

    /** Client: the rests his own game counts are over too. No client-only class is used, so a dedicated server may load this. */
    private static void onPayload(PerfectDodgePayload payload, IPayloadContext context) {
        StyleDefense.stateOf(context.player()).comesBack(payload.dodges(), payload.dash());
    }

    private static PerfectDodgeLimit limitOf(ServerPlayer player) {
        return player.getData(SorceryAttachments.PERFECT_DODGE);
    }

    private static long now(ServerPlayer player) {
        return player.level().getGameTime();
    }

    /** Server. The clip of a dash or a dodge of this player begins. */
    static void moveBegins(ServerPlayer player) {
        limitOf(player).moveBegins();
    }

    /** Server, before that: so much stamina was taken from him for it. */
    static void pays(ServerPlayer player, float stamina) {
        limitOf(player).pays(stamina);
    }

    /** Server, right after that: his own key began it. @param withEnergy he broke free with it, and no stamina was taken */
    static void isPressed(ServerPlayer player, boolean withEnergy) {
        limitOf(player).isPressed(withEnergy);
    }

    /**
     * Server. A blow that would have hit this player went past, because of the dash or dodge he is in.
     *
     * @param timeInTheClip how far its clip had run; 0 while he still blends into it
     */
    static void blowWentPast(ServerPlayerPatch patch, DefenseStep step, DamageSource source, float timeInTheClip) {
        if (wentPast(patch, step, kindOf(source), timeInTheClip) && source.getEntity() != null) {
            SpecialFx.dodgedInTime(patch.getOriginal(), source.getEntity());
        }
    }

    /**
     * The same, with the kind of blow already known. Public for the GameTests, which have no enemy in the middle of a swing.
     * <p>
     * Only while blows really miss him: Epic Fight's mark at the place he left also tells of a blow that reaches him too. So the dash of
     * Base, which blocks, and that of the Powerhouse, which takes the blows, are never a perfect dodge. The cursed energy of a quick dash
     * or of breaking free does not come back.
     *
     * @return whether it was a perfect dodge and gave back what the move cost
     */
    public static boolean wentPast(ServerPlayerPatch patch, DefenseStep step, PerfectDodgeRules.Blow blow, float timeInTheClip) {
        ServerPlayer player = patch.getOriginal();
        PerfectDodgeRules.Tuning tuning = SorceryConfig.PERFECT_DODGE.tuning();
        PerfectDodgeLimit limit = limitOf(player);
        FightingStyle style = step.style();
        float speed = step == SorceryDefense.quickDash(style).get() ? QuickLegs.faster() : 1.0F;
        float sinceItBegan = timeInTheClip > 0.0F ? DefenseStep.BLEND + timeInTheClip / speed : 0.0F;
        if (limit.isOffForTest() || !limit.isHisOwn() || limit.gaveBackInThisMove() || !PerfectDodgeRules.counts(blow) || !step.protectsAt(patch, timeInTheClip)
                || !PerfectDodgeRules.isInTime(style, sinceItBegan, tuning)) {
            return false;
        }
        if (!limit.isFree(now(player))) {
            FightLog.note(player, "A dodge in time, but nothing comes back: the perfect dodge before it still waits for a blow of your own.");
            return false;
        }
        DefenseState state = StyleDefense.stateOf(player);
        PerfectDodgeRules.Back back = PerfectDodgeRules.comesBack(step.move(), StyleDefense.dashRestsAlone(style), limit.paid());
        patch.setStamina(Math.min(patch.getMaxStamina(), patch.getStamina() + back.stamina()));
        state.comesBack(back.dodges(), back.dash());
        // As the rest of every dash and dodge: it counts from when he is free again.
        float untilFree = Math.max(0.0F, step.free() - timeInTheClip);
        limit.gaveBack(now(player), Math.round((untilFree + SorceryConfig.STYLE.restSeconds(style, step.move())) * 20.0F), tuning.oneForOne());
        PacketDistributor.sendToPlayer(player, new PerfectDodgePayload(back.dodges(), back.dash()));
        FightLog.add(player, "Perfect dodge", String.format(Locale.ROOT, "%.1f stamina and the %s came back. The blow came %.2f s into the move.",
            back.stamina(), back.dash() ? "dash" : "dodges", sinceItBegan));
        return true;
    }

    /**
     * What this damage is. A blow comes out of an attack clip of Epic Fight, from the one who strikes himself: a swing the player
     * could see. A slime's touch, thorns and the bite of a creature Epic Fight does not animate are plain damage of the game.
     */
    private static PerfectDodgeRules.Blow kindOf(DamageSource source) {
        if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            return PerfectDodgeRules.Blow.SHOT;
        }
        boolean struck = source instanceof EpicFightDamageSource && source.getDirectEntity() instanceof LivingEntity
            && source.getDirectEntity() == source.getEntity();
        return struck ? PerfectDodgeRules.Blow.HAND : PerfectDodgeRules.Blow.TOUCH;
    }

    /** A blow of the player has dealt damage: the next perfect dodge is free again. */
    private static void afterHitDealt(DealDamageEvent.Post event) {
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        if (player != null && event.getModifiedDamage() > 0.0F) {
            limitOf(player).blowLanded();
        }
    }

    /** Server. Has this player switched the perfect dodge off, to compare? */
    public static boolean isOffForTest(ServerPlayer player) {
        // Asked with hasData first, so that the question alone makes nothing.
        return player.hasData(SorceryAttachments.PERFECT_DODGE) && limitOf(player).isOffForTest();
    }

    /** {@code /sorcery test perfect}: a dodge in time gives this player nothing back. */
    public static void toggleForTest(ServerPlayer player) {
        boolean off = !isOffForTest(player);
        limitOf(player).setOffForTest(off);
        FightLog.add(player, off ? "Perfect dodge: off" : "Perfect dodge: on", "");
    }

    /** A new player object, after a death or on the way out of the End, keeps the test switch. */
    private static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer before && event.getEntity() instanceof ServerPlayer player && isOffForTest(before)) {
            limitOf(player).setOffForTest(true);
        }
    }

    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        Optional<FightingStyle> style = patch == null ? Optional.empty() : StyleDodgeSkill.styleOf(patch);
        if (style.isEmpty()) {
            return;
        }
        PerfectDodgeRules.Tuning tuning = SorceryConfig.PERFECT_DODGE.tuning();
        int waits = limitOf(player).ticksUntilFree(now(player));
        panel.section("Perfect dodge")
            .row("Switched", !tuning.on() ? "off in the settings" : isOffForTest(player) ? "off for this test" : "on")
            .row("The blow has to come within", String.format(Locale.ROOT, "%.2f s of the move", PerfectDodgeRules.windowSeconds(style.get(), tuning)))
            .row("The next one", waits == 0 ? "is free" : String.format(Locale.ROOT, "needs a blow of yours, or %.1f s", waits / 20.0F));
    }
}
