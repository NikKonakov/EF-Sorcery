package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.StyleSpecialSkill;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.SkillConsumeEvent;
import yesman.epicfight.registry.entries.EpicFightAttributes;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What a Sorcerer has of Epic Fight's stamina beyond the bar everybody has: a longer one with each step of the style ladder, half prices in the
 * Zone, and what a parry and a Black Flash give back.
 * <p>
 * It exists so that these stand in one place. A block, a dash, a dodge and a special all pay through the same event of Epic Fight, so a rule about
 * every price belongs here and not into each of them; what one move costs stays with that move.
 */
public final class Stamina {
    private Stamina() {}

    private static final ResourceLocation LONGER_BAR = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "stamina_of_the_step");

    /** Epic Fight runs listeners with a higher number first: the style's price of a block and the cursed energy that pays it are decided by then. */
    private static final int AFTER_EVERY_OTHER_PRICE = -10;

    /** Called once from the mod constructor. */
    public static void init() {
        EpicFightEventHooks.Player.CONSUME_SKILL.registerEvent(Stamina::pays, AFTER_EVERY_OTHER_PRICE);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                fitsTheBar(player);
            }
        });
    }

    /**
     * Both sides: the client asks this event too, to know whether a dodge may begin, and has to come to the same answer.
     * A special takes what is there when that is less than its price, so that a series does not stop in the middle. Whether it may begin with so
     * little is asked before ({@code combat/special/SpecialPress}).
     */
    private static void pays(SkillConsumeEvent event) {
        if (event.getResourceType() != Skill.Resource.STAMINA || !(event.getEntityPatch() instanceof PlayerPatch<?> patch)) {
            return;
        }
        float price = event.getAmount() * priceFactor(patch.getOriginal());
        event.setAmount(event.getSkill() instanceof StyleSpecialSkill ? Math.min(price, patch.getStamina()) : price);
    }

    /** Any side. What every price in stamina is multiplied by for him now: less than 1 in the Zone. */
    public static float priceFactor(Player player) {
        return SorceryPlayers.view(player).zone().isOn() ? SorceryConfig.FLASH.zoneStaminaCostFactor.get().floatValue() : 1.0F;
    }

    /** Server. How much longer his bar should be than Epic Fight's own, by his step of the style ladder and the balance profile. */
    public static double fromTheStep(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        return data.isSorcerer() ? SorceryConfig.DIVERGENT.extraStamina(data.getStyleStep()) : 0.0;
    }

    /** Server, every tick. Public for the GameTests, whose players do not tick. */
    public static void fitsTheBar(ServerPlayer player) {
        AttributeInstance bar = player.getAttribute(EpicFightAttributes.MAX_STAMINA);
        if (bar == null) {
            return;
        }
        double more = fromTheStep(player);
        AttributeModifier now = bar.getModifier(LONGER_BAR);
        if (more == (now == null ? 0.0 : now.amount())) {
            return;
        }
        bar.removeModifier(LONGER_BAR);
        if (more != 0.0) {
            // Transient: the game does not save it, so nothing of it is left when the mod is taken out.
            bar.addTransientModifier(new AttributeModifier(LONGER_BAR, more, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /** Server. So much more, up to a full bar. */
    public static void give(ServerPlayer player, float amount) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch != null && amount > 0.0F) {
            patch.setStamina(patch.getStamina() + amount);
        }
    }

    /** Server. A Black Flash has landed: the bar is full again. */
    public static void refill(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch != null) {
            patch.setStamina(patch.getMaxStamina());
        }
    }
}
