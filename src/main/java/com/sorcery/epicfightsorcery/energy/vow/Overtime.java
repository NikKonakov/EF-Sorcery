package com.sorcery.epicfightsorcery.energy.vow;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The Ancient Vow of Overtime. He begins every fight with a part of his strength, and has more than all of it against one enemy alone or once the fight has
 * become long. Among many his skills cost more.
 */
public final class Overtime {
    private Overtime() {}

    private static final int TICKS_PER_SECOND = 20;

    /** Called by {@link VowDamage#register}. */
    static void register() {
        NeoForge.EVENT_BUS.addListener(Overtime::afterPlayerTick);
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_INCOME.registerEvent(Overtime::beforeAGuardIsAsked);
        TestPanelSources.register((player, panel) -> {
            if (isKept(player)) {
                panel.section("Overtime")
                    .row("Fight lasts", NumberText.oneDecimal(clock(player).ticks() / (float) TICKS_PER_SECOND) + " s")
                    .row("His strength", switch (phase(player)) {
                        case SEALED -> "held back";
                        case PLAIN -> "as usual";
                        case OPEN -> "overtime";
                    } + ", x" + power(player));
            }
        });
    }

    private static boolean isKept(Player player) {
        return AncientVows.keeps(player, AncientVow.OVERTIME);
    }

    private static OvertimeClock clock(ServerPlayer player) {
        return player.getData(SorceryAttachments.OVERTIME);
    }

    /** Asked only for somebody who keeps the vow. */
    static OvertimeClock.Phase phase(ServerPlayer player) {
        return clock(player).phase(ticks(SorceryConfig.VOWS.overtimeSealedSeconds.get()), ticks(SorceryConfig.VOWS.overtimeLateSeconds.get()));
    }

    private static int ticks(double seconds) {
        return (int) Math.round(seconds * TICKS_PER_SECOND);
    }

    private static void afterPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && isKept(player)) {
            fights(player, CombatTracker.isInCombat(player), CombatTracker.opponents(player));
        }
    }

    /** One tick of his. GameTests call it too, because their players do not tick. */
    public static void fights(ServerPlayer player, boolean inCombat, int opponents) {
        boolean wasOpen = phase(player) == OvertimeClock.Phase.OPEN;
        clock(player).tick(inCombat, opponents);
        if (!wasOpen && phase(player) == OvertimeClock.Phase.OPEN) {
            player.displayClientMessage(Component.translatable("message.epicfight_sorcery.overtime"), true);
            FightLog.note(player, "Overtime: his strength is free, x" + power(player) + ".");
        }
    }

    /** Server. How many times as much his blows and skills hurt now. */
    static float power(ServerPlayer player) {
        if (!isKept(player)) {
            return 1.0F;
        }
        return switch (phase(player)) {
            case SEALED -> SorceryConfig.VOWS.overtimeSealedPower.get().floatValue();
            case PLAIN -> 1.0F;
            case OPEN -> SorceryConfig.VOWS.overtimePower.get().floatValue();
        };
    }

    /** Server. How many times as much his blows give to the gauge of Black Flash, and how many times as hard they press on a guard. Holding back costs neither. */
    public static float overtimeOnly(ServerPlayer player) {
        return Math.max(1.0F, power(player));
    }

    /** The impact is what a guard pays its stamina by. Without a guard it would make the stun longer, which the vow does not promise. */
    private static void beforeAGuardIsAsked(DealDamageEvent.Income event) {
        if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player && isKept(player) && !DivergentFist.isStriking()
                && MeleeHits.isBlowOf(event.getDamageSource(), player)
                && EpicFightCapabilities.getEntityPatch(event.getTarget(), PlayerPatch.class) instanceof PlayerPatch<?> guarding
                && guarding.getHoldingSkill() instanceof GuardSkill) {
            event.getDamageSource().attachImpactModifier(ValueModifier.multiplier(overtimeOnly(player)));
        }
    }

    /** Both sides, on a client for its own player. What a skill with this price costs him now. */
    public static float priceFor(Player player, float price) {
        return isKept(player) && opponents(player) >= SorceryConfig.VOWS.overtimeCrowd.get()
            ? CeModel.underAVow(price, SorceryConfig.VOWS.overtimeCrowdPrice.get().floatValue()) : price;
    }

    private static int opponents(Player player) {
        return player instanceof ServerPlayer serverPlayer ? CombatTracker.opponents(serverPlayer)
            : SorceryPlayers.view(player).own().map(SorceryView.Own::opponents).orElse(0);
    }
}
