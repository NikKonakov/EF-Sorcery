package com.sorcery.epicfightsorcery.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.book.BookMove;
import com.sorcery.epicfightsorcery.client.HeldKeys;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.client.ui.FlashSign;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.defense.StyleDefense;
import com.sorcery.epicfightsorcery.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.flash.FlashMove;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import com.sorcery.epicfightsorcery.special.SpecialIcons;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialPress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Which of his moves can be a Black Flash: a list with their names, over the special's icon, while his gauge is full and locked
 * (the author, playing: "I do not see which attacks can deliver it and which cannot"; of two drawings he took the list with
 * names). In the Zone it is there whenever the next one is ready.
 * <p>
 * The lines are the specials of his style that lead to one ({@link FlashMove#leadsToOne}, the list the book has too) and the
 * last hit of his series, which is one when its energy is timed. Each has the mod's mark for such a move ({@link FlashSign}).
 * The line whose move the special key gives at this moment is lit; the last hit's line while that hit is going on. It is a
 * sign beside the gauge and replaces nothing of it.
 * <p>
 * A part of the interface like the bars: the player can move, size and hide it on F7.
 */
public final class FlashMovesSign {
    private FlashMovesSign() {}

    /** A tester can take the list away to see the corner without it. */
    public static final ClientSwitch SHOWN = ClientSwitch.of("flashmoves", "Flash moves",
        "While the gauge of Black Flash is full, the list of the moves that would be one, over the special's icon");

    /** Tunes how large a move's icon is beside its name, and how high a line is. */
    private static final int ICON = 10;
    private static final int LINE = 13;
    /** Tunes the room at both ends of a line, and between an icon and its name. */
    private static final int EDGE = 3;
    private static final int NAME_GAP = 4;
    /** Tunes how far over the lower edge it stands: over the special's icon, the row of the moves that wait and the plate of the dodges. */
    private static final int FROM_BOTTOM = 108;
    private static final int FROM_RIGHT = 2;
    /** Tunes the room between the mark and the move's icon. */
    private static final int MARK_GAP = 2;
    private static final int GROUND = 0xD7120C1C;
    private static final int NAME = 0xFFFFFFFF;
    private static final int NAME_DIM = 0xFFB8B8C0;
    /** Tunes how much of an icon is left on a line that is not lit. */
    private static final float DIM = 0.55F;

    /** @param move the special of this line; null for the last hit of the series */
    private record Row(@Nullable SpecialMove move, Component name) {}

    static void register() {
        UiBuilder.element("flash_moves")
            .name("ui.epicfight_sorcery.flash_moves")
            .size(screen -> size())
            .place(UiPlace.bottomRight(FROM_RIGHT, FROM_BOTTOM))
            .shownWhen(FlashMovesSign::isThere)
            .above(VanillaGuiLayers.HOTBAR)
            .stepsAsideForF3()
            .draw(FlashMovesSign::draw)
            .register();
    }

    /** His gauge is full and locked, and he fights with the bare hands of a style. */
    private static boolean isThere() {
        LocalPlayer player = Minecraft.getInstance().player;
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        return player != null && patch != null && SHOWN.isOn() && SpecialPress.styleInHand(patch).isPresent()
            && SorceryPlayers.view(player).flash().isLocked(player.level().getGameTime());
    }

    private static FightingStyle style() {
        LocalPlayer player = Minecraft.getInstance().player;
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        FightingStyle chosen = player == null ? FightingStyle.DEFAULT : SorceryPlayers.view(player).fightingStyle();
        return patch == null ? chosen : SpecialPress.styleInHand(patch).orElse(chosen);
    }

    private static List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        FightingStyle style = style();
        // Under the name the special's slot shows: the answer stance is a second way into Return Blow, named once.
        List<SpecialMove> specials = Arrays.stream(SpecialMove.values()).filter(move -> FlashMove.leadsToOne(move, style)).map(SpecialMove::strikesAs).distinct().toList();
        for (SpecialMove move : specials) {
            // Push Off itself is never one: the long rush after it is, and that takes the energy key.
            String key = move == SpecialMove.CHASE_OFF ? "ui.epicfight_sorcery.flash_moves.long_rush" : BookMove.nameKey(move.id());
            rows.add(new Row(move, I18n.exists(key) ? Component.translatable(key) : Component.literal(move.words())));
        }
        rows.add(new Row(null, Component.translatable("ui.epicfight_sorcery.flash_moves.series_end")));
        return rows;
    }

    private static UiSize size() {
        Font font = Minecraft.getInstance().font;
        List<Row> rows = rows();
        int widest = rows.stream().mapToInt(row -> font.width(row.name())).max().orElse(0);
        return new UiSize(2 * EDGE + FlashSign.WIDTH + MARK_GAP + ICON + NAME_GAP + widest, rows.size() * LINE);
    }

    private static void draw(GuiGraphics graphics, UiSize size) {
        Font font = Minecraft.getInstance().font;
        List<Row> rows = rows();
        // On F7 it is drawn as a sample also while the gauge is not full: the first line is lit then, to show both.
        boolean sample = !isThere();
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int top = i * LINE;
            boolean lit = sample ? i == 0 : patch != null && isLit(row, patch);
            if (lit) {
                graphics.fill(0, top, size.width(), top + LINE, GROUND);
            }
            // The mod's one mark for a move that can be a Black Flash, as on the Moves page of the book.
            FlashSign.draw(graphics, EDGE, top + (LINE - FlashSign.HEIGHT) / 2, true);
            int icon = EDGE + FlashSign.WIDTH + MARK_GAP;
            drawIcon(graphics, row, icon, top + (LINE - ICON) / 2, lit);
            graphics.drawString(font, row.name(), icon + ICON + NAME_GAP, top + (LINE - font.lineHeight) / 2 + 1, lit ? NAME : NAME_DIM, true);
        }
    }

    /** The move's own icon; for the last hit of the series the flame of the energy display, because its energy has to be timed. */
    private static void drawIcon(GuiGraphics graphics, Row row, int x, int y, boolean lit) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (!lit) {
            graphics.setColor(DIM, DIM, DIM, DIM);
        }
        if (row.move() != null) {
            graphics.blit(SpecialIcons.of(row.move()), x, y, ICON, ICON, 0.0F, 0.0F, 1, 1, 1, 1);
        } else {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0.0F);
            float small = ICON / 12.0F;
            graphics.pose().scale(small, small, 1.0F);
            HudSigns.ENERGY.draw(graphics, 0, 0);
            graphics.pose().popPose();
        }
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /** A special: the key gives it now. The last hit of the series: he is in it, and a tap of the energy key in time makes it one. */
    private static boolean isLit(Row row, LocalPlayerPatch patch) {
        if (row.move() == null) {
            return FightingStyleEffects.isInTheLastHit(patch);
        }
        ChaseRules.Held held = HeldKeys.now();
        return !StyleDefense.takesTheSpecialKey(patch) && SpecialPress.moveNow(patch, held).isPresent()
            && SpecialPress.moveShown(patch, held).map(SpecialMove::strikesAs).filter(row.move()::equals).isPresent();
    }
}
