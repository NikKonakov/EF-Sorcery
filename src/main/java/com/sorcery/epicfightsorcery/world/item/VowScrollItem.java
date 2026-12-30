package com.sorcery.epicfightsorcery.world.item;

import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The scroll of an {@link AncientVow}. A right click reads it, and it is used up: the vow is known for good. Whoever cannot read it, or knows the vow, keeps it.
 */
public class VowScrollItem extends Item {
    private static final String TEXTS = "item.epicfight_sorcery.vow_scroll.";

    private final AncientVow vow;

    public VowScrollItem(Properties properties, AncientVow vow) {
        super(properties);
        this.vow = vow;
    }

    /** The id the scroll of a vow is registered with, and the name of all its files. */
    public static String idOf(AncientVow vow) {
        return "scroll_of_" + vow.id();
    }

    /** What the vow gives in violet and what it takes in red, so that nobody has to read it to find out. */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Component.translatable(this.vow.nameKey() + ".gift").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltipComponents.add(Component.translatable(this.vow.nameKey() + ".sacrifice").withStyle(ChatFormatting.RED));
        tooltipComponents.add(Component.translatable(TEXTS + "how").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer reader) {
            boolean isNew = AncientVows.finds(reader, this.vow);
            String answer = !SorceryPlayers.isSorcerer(reader) ? "no_sorcerer" : !isNew ? "known" : AncientVows.of(reader).keeps(this.vow) ? "kept" : "learned";
            reader.displayClientMessage(Component.translatable(TEXTS + answer, Component.translatable(this.vow.nameKey())), true);
            if (isNew) {
                stack.consume(1, reader);
                level.playSound(null, reader.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.7F);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
