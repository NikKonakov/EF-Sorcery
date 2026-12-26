package com.sorcery.epicfightsorcery.feat;

import com.sorcery.epicfightsorcery.book.BookText;
import com.sorcery.epicfightsorcery.fist.StyleLadder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tells a player, in a way that cannot be missed, that they have gained something new: a step
 * of the cursed energy track or a stage of the technique ladder (asked for by the author after
 * the play-test of milestone M2, where the small toast alone was not enough).
 * <p>
 * It is a title in the middle of the screen, sent by the server with vanilla's own means, so the
 * client needs no code: the name of what was gained in large letters, and under it what it gives.
 * <p>
 * It is told once (the author's request of 2026-12-26; before that a toast and a line in the chat
 * said the same): whoever misses it finds the "!" on the book. A trial that opens nothing has the
 * toast in place of the title.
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

    /** A feat was granted just now: says which CE step or technique stage it opened. For one that opens nothing the toast is enough. */
    public static void featEarned(ServerPlayer player, Feat feat) {
        if (feat.stage().isPresent()) {
            show(player, Component.translatable(BookText.nameKey(feat.stage().get())), Component.translatable("notice.epicfight_sorcery.stage"));
        } else if (feat.ceStep().isPresent()) {
            show(player, Component.translatable(BookText.nameKey(feat.ceStep().get())), Component.translatable("notice.epicfight_sorcery.ce_step"));
        }
    }

    /** Does a title tell of this, a feat or a step of the style ladder? Then the client only plays the sound and shows no toast. */
    public static boolean hasTitle(ResourceLocation earned) {
        return StyleLadder.stepOf(earned).isPresent()
            || Feats.byId(earned).filter(feat -> feat.stage().isPresent() || feat.ceStep().isPresent()).isPresent();
    }

    /**
     * Shows the title.
     *
     * @param title shown large
     * @param line  shown under it; one short line, the game does not break it
     */
    public static void show(ServerPlayer player, Component title, Component line) {
        // The timing packet goes first so that it applies to this title.
        player.connection.send(new ClientboundSetTitlesAnimationPacket(
            TITLE_FADE_IN_TICKS, TITLE_STAY_TICKS, TITLE_FADE_OUT_TICKS));
        player.connection.send(new ClientboundSetSubtitleTextPacket(line));
        player.connection.send(new ClientboundSetTitleTextPacket(title.copy().withStyle(ChatFormatting.GOLD)));
    }
}
