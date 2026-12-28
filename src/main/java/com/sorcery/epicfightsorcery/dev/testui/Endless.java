package com.sorcery.epicfightsorcery.dev.testui;

import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.food.FoodConstants;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Meters that never run out, for a tester. Each is a
 * {@link TestSwitch} of its own.
 * <p>
 * A meter is filled again in every tick of the player, after whatever took from it. So every rule
 * runs as in a real fight and takes its price: a blow with energy still needs the energy key, and
 * a hit taken still counts as one. No rule asks this class anything.
 * <p>
 * It works only in debug mode. It is not saved here; a tester has it again in his next world like every switch
 * ({@link KeptSwitches}, the author: "the settings have to be kept"). A switch forgotten from yesterday would make today's
 * test of a fight worthless, so while one is on a red sign says so ({@code client/testui/TestSignHud}).
 */
public final class Endless {
    private Endless() {}

    public enum Meter {
        FOCUS("Endless Focus"),
        ENERGY("Endless cursed energy"),
        STAMINA("Endless stamina"),
        HEALTH("Endless health"),
        FOOD("Endless food"),
        BLACK_FLASH("Endless Black Flash gauge");

        private final String shownName;

        Meter(String shownName) {
            this.shownName = shownName;
        }

        String shownName() {
            return shownName;
        }
    }

    /** Called once, from {@link TestUi#init}. */
    static void init() {
        NeoForge.EVENT_BUS.addListener(Endless::onClone);
        // HIGHEST: before every rule that takes the event for a real death.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, Endless::onDeath);
    }

    static boolean isOn(ServerPlayer player, Meter meter) {
        // Asked with hasData first, so that nothing is made for a player who never used it.
        return player.hasData(SorceryAttachments.ENDLESS) && player.getData(SorceryAttachments.ENDLESS).contains(meter);
    }

    static void toggle(ServerPlayer player, Meter meter) {
        Set<Meter> on = player.getData(SorceryAttachments.ENDLESS);
        boolean now = !on.remove(meter) && on.add(meter);
        // The log's numbers from here on are those of a player who never runs out.
        FightLog.add(player, meter.shownName() + (now ? " is on" : " is off"), "");
    }

    /** Server, every tick of a player in debug mode. */
    static void fill(ServerPlayer player) {
        if (!player.hasData(SorceryAttachments.ENDLESS)) {
            return;
        }
        SorceryData data = SorceryPlayers.get(player);
        // A Human has neither, and gets neither.
        if (data.isSorcerer()) {
            if (isOn(player, Meter.FOCUS)) {
                data.setFocus(1.0F);
                FocusCharge.heldFromNow(player);
            }
            if (isOn(player, Meter.ENERGY)) {
                data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
            }
            if (isOn(player, Meter.BLACK_FLASH)) {
                FlashGauge.fill(player);
            }
        }
        if (isOn(player, Meter.STAMINA)) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch != null && patch.getStamina() < patch.getMaxStamina()) {
                patch.setStamina(patch.getMaxStamina());
            }
        }
        if (isOn(player, Meter.HEALTH) && player.isAlive() && player.getHealth() < player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        if (isOn(player, Meter.FOOD)) {
            // The saturation is never more than the hunger bar, as after a meal.
            player.getFoodData().setFoodLevel(FoodConstants.MAX_FOOD);
            player.getFoodData().setSaturation(FoodConstants.MAX_SATURATION);
        }
    }

    /** One blow can be larger than all of the health. The void and {@code /kill} still kill, as in creative mode. */
    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isOn(player, Meter.HEALTH) && TestUi.shows(player)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            player.setHealth(player.getMaxHealth());
        }
    }

    /** A new player object, after a death or on the way out of the End, keeps the switches. */
    private static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer before && event.getEntity() instanceof ServerPlayer player
                && before.hasData(SorceryAttachments.ENDLESS)) {
            player.setData(SorceryAttachments.ENDLESS, before.getData(SorceryAttachments.ENDLESS));
        }
    }
}
