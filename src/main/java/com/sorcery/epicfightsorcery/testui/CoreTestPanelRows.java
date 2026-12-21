package com.sorcery.epicfightsorcery.testui;

import com.sorcery.epicfightsorcery.ce.BufferCharge;
import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.CeTuning;
import com.sorcery.epicfightsorcery.ce.HitReport;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The rows of the test panel for what the mod tracked when the panel was made: the player's
 * path, cursed energy, the Buffer, the last hit, Epic Fight's own numbers, the hidden meters
 * and the test switches. A later feature adds its own group from its own package with
 * {@link TestPanelSources#register}; it does not edit this class.
 * <p>
 * Every row is read from the class that owns the value, with the same calls
 * {@code /sorcery inspect} makes. Names are short and plain on purpose: the panel is read in
 * the middle of a fight.
 * <p>
 * Left out on purpose: the config values (about eighty; {@code /sorcery config} lists them),
 * the names of the feats (the panel shows how many; {@code /sorcery inspect} names them), and
 * anything about other players or mobs.
 */
final class CoreTestPanelRows {
    private CoreTestPanelRows() {}

    static void register() {
        TestPanelSources.register(CoreTestPanelRows::player);
        TestPanelSources.register(CoreTestPanelRows::cursedEnergy);
        TestPanelSources.register(CoreTestPanelRows::buffer);
        TestPanelSources.register(CoreTestPanelRows::lastHit);
        TestPanelSources.register(CoreTestPanelRows::epicFight);
        TestPanelSources.register(CoreTestPanelRows::hiddenMeters);
        TestPanelSources.register(CoreTestPanelRows::switches);
    }

    private static void player(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        List<String> steps = new ArrayList<>();
        for (CeStep step : data.getCeSteps()) {
            steps.add(step.id());
        }
        panel.section("Player")
            .row("Path", data.getPath().id() + (data.hasChosenPath() ? ", chosen in the book" : ", no book choice yet"))
            .row("Relic eaten", yesNo(data.hasEatenRelic()))
            .row("Technique stage", data.getTechniqueStage().id())
            .row("CE steps", steps.isEmpty() ? "none" : String.join(", ", steps))
            .row("Feats", String.valueOf(data.getFeats().size()))
            .row("Book has news (!)", yesNo(data.hasUnseenProgress()));
    }

    private static void cursedEnergy(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            // A Human has no cursed energy; an empty group would only take room.
            return;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        int opponents = CombatTracker.opponents(player);
        String inCombat = "no";
        if (opponents > 0) {
            inCombat = "yes, " + opponents + (opponents == 1 ? " mob" : " mobs");
        } else if (CombatTracker.isInCombat(player)) {
            // No open fight: a mob they were fighting just died, or one that is after them is still near.
            inCombat = "yes, winding down";
        }
        panel.section("Cursed energy")
            .row("CE", oneDecimal(data.getCursedEnergy()) + " / " + oneDecimal(SorceryConfig.CE_CAPACITY.get().floatValue()))
            .row("Reserve", oneDecimal(CeModel.reserveOf(true, data.hasEatenRelic(), tuning)))
            .row("Armor", player.getArmorValue() + " points, CE strength x"
                + twoDecimals(CeModel.armorStrength(player.getArmorValue(), tuning)))
            .row("In combat", inCombat);
    }

    private static void buffer(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        panel.section("Buffer")
            .row("Buffer", percent(data.getBuffer()))
            .row("Charge key", BufferCharge.isCharging(player) ? "held" : "up")
            .row("Stance wind-up", BufferCharge.isInStanceWindup(player) ? percent(BufferCharge.stanceProgress(player)) : "no");
    }

    private static void lastHit(ServerPlayer player, TestPanel.Builder panel) {
        HitReport.LastHit hit = HitReport.lastHit(player);
        if (hit == null) {
            panel.section("Last hit").row("Hit", "none yet");
            return;
        }
        float secondsAgo = Math.max(0L, player.level().getGameTime() - hit.gameTime()) / 20.0F;
        panel.section("Last hit")
            .row("Hit", oneDecimal(hit.damage()) + " damage to " + hit.targetName() + ", " + oneDecimal(secondsAgo) + " s ago")
            .row("Charge", hit.charged()
                ? "Buffer " + percent(hit.bufferSpent()) + " spent, +" + oneDecimal(hit.extraDamage()) + " damage"
                : "not charged")
            .row("CE from it", oneDecimal(hit.ceBefore()) + " -> " + oneDecimal(hit.ceAfter()));
    }

    private static void epicFight(ServerPlayer player, TestPanel.Builder panel) {
        panel.section("Epic Fight")
            .row("Health", oneDecimal(player.getHealth()) + " / " + oneDecimal(player.getMaxHealth()));
        // Null for a player Epic Fight has not set up yet, for example in the first tick after joining.
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null) {
            panel.row("Epic Fight", "not ready for this player yet");
            return;
        }
        panel.row("Battle mode", patch.isEpicFightMode() ? "on" : "off")
            .row("Stamina", oneDecimal(patch.getStamina()) + " / " + oneDecimal(patch.getMaxStamina()))
            .row("Attack speed", twoDecimals(patch.getAttackSpeed(InteractionHand.MAIN_HAND)));
    }

    private static void hiddenMeters(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        List<String> minutes = new ArrayList<>();
        for (TechniqueStage stage : TechniqueStage.values()) {
            if (data.getCombatTicks(stage) > 0) {
                minutes.add(stage.id() + " " + oneDecimal(data.getCombatMinutes(stage)));
            }
        }
        panel.section("Hidden meters")
            .row("Flow", percent(data.getFlow()))
            .row("Spark", percent(data.getSpark()))
            .row("Zone", data.isInZone()
                ? oneDecimal(data.getZoneTicksLeft() / 20.0F) + " s left, chains " + data.getZoneChains()
                : "not active")
            .row("Combat minutes", minutes.isEmpty() ? "none yet" : String.join(", ", minutes));
    }

    private static void switches(ServerPlayer player, TestPanel.Builder panel) {
        panel.section("Test switches")
            .row("Chat line per hit", player.getData(SorceryAttachments.DEBUG_HITS) ? "on" : "off (/sorcery debug hits)");
    }

    private static String yesNo(boolean value) {
        return value ? "yes" : "no";
    }

    private static String oneDecimal(float value) {
        // Locale.ROOT keeps the decimal point a point on every computer.
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String twoDecimals(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String percent(float fraction) {
        return Math.round(Math.max(0.0F, Math.min(1.0F, fraction)) * 100.0F) + "%";
    }
}
