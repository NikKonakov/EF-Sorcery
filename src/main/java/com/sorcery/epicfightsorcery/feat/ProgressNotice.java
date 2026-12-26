package com.sorcery.epicfightsorcery.feat;

import com.sorcery.epicfightsorcery.book.BookText;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tells a player, in a way that cannot be missed, that they have gained something new: a step
 * of the cursed energy track or a stage of the technique ladder (asked for by the author after
 * the play-test of milestone M2, where the small toast alone was not enough).
 * <p>
 * Two things, both sent by the server with vanilla's own means, so the client needs no code:
 * <ul>
 *   <li>a title in the middle of the screen: the name of what was gained in large letters,
 *       and under it what kind of thing it is;</li>
 *   <li>one line in the chat, which stays readable after the title has faded.</li>
 * </ul>
 * It is a prototype: plain vanilla text, no art, no sound of its own. The toast and its sound
 * come on top for a feat.
 * <p>
 * Who calls it: {@link FeatGrants} for every feat. Code that opens a step or a stage through a
 * feat needs to do nothing. Code that gives progress in another way calls {@link #show}.
 */
public final class ProgressNotice {
    private ProgressNotice() {}

    /** How long the title fades in, stays and fades out, in ticks (20 ticks = 1 second). */
    private static final int TITLE_FADE_IN_TICKS = 10;
    private static final int TITLE_STAY_TICKS = 70;
    private static final int TITLE_FADE_OUT_TICKS = 20;

    /**
     * A feat was granted just now: says what it opened, a CE step or a technique stage. The feat has a
     * name of its own since December 2026, after what the player did; the toast shows that one.
     */
    public static void featEarned(ServerPlayer player, Feat feat) {
        Component name = Component.translatable(feat.nameKey());
        Component kind = Component.translatable("notice.epicfight_sorcery.feat");
        if (feat.stage().isPresent()) {
            name = Component.translatable(BookText.nameKey(feat.stage().get()));
            kind = Component.translatable("notice.epicfight_sorcery.stage");
        } else if (feat.ceStep().isPresent()) {
            name = Component.translatable(BookText.nameKey(feat.ceStep().get()));
            kind = Component.translatable("notice.epicfight_sorcery.ce_step");
        }
        show(player, name, kind);
    }

    /**
     * Shows the title and writes the chat line.
     *
     * @param name what was gained, for example "Spark"; shown large
     * @param kind what kind of thing it is, for example "New technique stage"; shown under it
     */
    public static void show(ServerPlayer player, Component name, Component kind) {
        show(player, name, kind, Component.translatable("notice.epicfight_sorcery.chat", kind, name));
    }

    /**
     * The same with words of its own for the chat.
     *
     * @param title shown large
     * @param line  shown under it; one short line, the game does not break it
     */
    public static void show(ServerPlayer player, Component title, Component line, Component chat) {
        // The timing packet goes first so that it applies to this title.
        player.connection.send(new ClientboundSetTitlesAnimationPacket(
            TITLE_FADE_IN_TICKS, TITLE_STAY_TICKS, TITLE_FADE_OUT_TICKS));
        player.connection.send(new ClientboundSetSubtitleTextPacket(line));
        player.connection.send(new ClientboundSetTitleTextPacket(title.copy().withStyle(ChatFormatting.GOLD)));

        player.sendSystemMessage(chat.copy().withStyle(ChatFormatting.GOLD));
    }
}
