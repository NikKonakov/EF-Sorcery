package com.sorcery.epicfightsorcery.world.item;

import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The Cursed Relic: the drop of a Cursed mob and step 2 of the awakening.
 * <p>
 * It is a food that can always be eaten, but it only works once per player.
 * A Human who eats the first one is marked as "has eaten a relic". A Sorcerer,
 * or a Human who already ate one, keeps the relic: it is not used up, so it
 * is never wasted.
 * <p>
 * The decision is made on the server when the eating animation ends, from
 * the player's saved Sorcery data. The client never changes the stack by
 * itself; the server's result reaches it through the normal inventory update.
 */
public class CursedRelicItem extends Item {

    /**
     * Tunes how long a refused relic cannot be used again, in ticks (20 ticks = 1 second).
     * Without it, holding the use button as a Sorcerer repeats the eating animation, its sound
     * and the message for as long as the button is held. Vanilla sends cooldowns to the client.
     */
    private static final int REFUSED_COOLDOWN_TICKS = 60;

    public CursedRelicItem(Properties properties) {
        super(properties);
    }

    /** The grey line under the item's name. It tells a new player what the relic is for. */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents,
            TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable("item.epicfight_sorcery.cursed_relic.tooltip")
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) {
            // Client side, or a mob that picked the relic up: change nothing.
            return stack;
        }

        SorceryData data = SorceryPlayers.get(player);
        RelicOutcome outcome = RelicOutcome.decide(data.isSorcerer(), data.hasEatenRelic());
        // "true" sends the text to the action bar, above the hotbar, instead of the chat.
        player.displayClientMessage(Component.translatable(outcome.messageKey()), true);

        if (outcome != RelicOutcome.ACCEPTED) {
            // The relic stays whole.
            player.getCooldowns().addCooldown(this, REFUSED_COOLDOWN_TICKS);
            return stack;
        }

        data.setRelicEaten(true);
        // The relic's permanent reserve of cursed energy (step 2.4): the pool is filled to it now
        // and creeps back to it later, once the player is a Sorcerer.
        CursedEnergy.fillToReserve(player);
        // The vanilla food code plays the sound and uses up one relic.
        return super.finishUsingItem(stack, level, entity);
    }
}
