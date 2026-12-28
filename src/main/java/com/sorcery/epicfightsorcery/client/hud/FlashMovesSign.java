package com.sorcery.epicfightsorcery.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sorcery.epicfightsorcery.book.BookMove;
import com.sorcery.epicfightsorcery.client.FlashReady;
import com.sorcery.epicfightsorcery.client.HeldKeys;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.client.ui.FlashSign;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.defense.StyleDefense;
import com.sorcery.epicfightsorcery.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.flash.FlashForesight;
import com.sorcery.epicfightsorcery.flash.FlashMove;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import com.sorcery.epicfightsorcery.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.special.SpecialIcons;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialPress;
import com.sorcery.epicfightsorcery.special.ZoneGlide;
import com.sorcery.epicfightsorcery.special.ZoneShadow;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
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
 * Each of them needs Focus, but for the answers out of a stance. A line whose move has too little of it is dark, its mark too, and as long as
 * that is so for every special that needs it a line over them says what is missing: the gauge runs down meanwhile. Dark too is the line of a move
 * whose blow would land only after the gauge is over.
 * <p>
 * In the Zone the Brawler's glide has a line of its own over them, lit while he runs and the key gives it, and that line is there also before the next
 * Black Flash is ready: nothing on the screen had said that the key gives another move there.
 * <p>
 * It is a narrow column at the right edge, and a name that is too long for it goes on in the next line (the author, playing:
 * the text has to wrap and stand at the right, "so that it does not cover half the screen"). It takes a fifth of the picture's
 * width at most.
 * <p>
 * A part of the interface like the bars: the player can move, size and hide it on F7.
 */
public final class FlashMovesSign {
    private FlashMovesSign() {}

    /** A tester can take the list away to see the corner without it. */
    public static final ClientSwitch SHOWN = ClientSwitch.of("flashmoves", "Flash moves",
        "While the gauge of Black Flash is full, the list of the moves that would be one, over the special's icon");

    /** Tunes how large a move's icon is beside its name, and how high a line with a name of one line is. */
    private static final int ICON = 10;
    private static final int LINE = 13;
    /** Tunes how wide a name may be before it goes on in the next line: "Rising Uppercut" is two lines, "Final Blow" one. In a small window less, but never under the narrow one. */
    private static final int NAME_WIDTH = 72;
    private static final int NAME_WIDTH_NARROW = 48;
    /** Tunes how much of the picture's width the list may take: a fifth. */
    private static final int SHARE_OF_SCREEN = 5;
    /** Tunes the room over and under the lines of a name. */
    private static final int NAME_EDGE = 2;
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
    /** A line with too little Focus. */
    private static final int NAME_DARK = 0xFF6E6E78;
    /** Tunes how much of an icon is left on a line that is not lit. */
    private static final float DIM = 0.55F;

    /** Everything on a line but the name: the room at both ends, the mark, the icon. */
    private static final int BESIDE_THE_NAME = 2 * EDGE + FlashSign.WIDTH + MARK_GAP + ICON + NAME_GAP;

    /**
     * @param move     the special of this line; null for the last hit of the series
     * @param isNotice it is no move: it says that the Focus is missing
     */
    private record Row(@Nullable SpecialMove move, Component name, boolean isNotice) {
        Row(@Nullable SpecialMove move, Component name) {
            this(move, name, false);
        }
    }

    static void register() {
        UiBuilder.element("flash_moves")
            .name("ui.epicfight_sorcery.flash_moves")
            .size(FlashMovesSign::size)
            .place(UiPlace.bottomRight(FROM_RIGHT, FROM_BOTTOM))
            .shownWhen(() -> isThere() || changedByTheZone() != null)
            .above(VanillaGuiLayers.HOTBAR)
            .stepsAsideForF3()
            .draw(FlashMovesSign::draw)
            .register();
    }

    /** The special out of a run that is another one in the Zone ({@link ZoneGlide}, {@link ZoneShadow}); null when his is not, or outside the Zone. */
    @Nullable
    private static SpecialMove changedByTheZone() {
        LocalPlayer player = Minecraft.getInstance().player;
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (player == null || patch == null || !SHOWN.isOn() || SpecialPress.styleInHand(patch).isEmpty()) {
            return null;
        }
        return ZoneGlide.isShown(player) ? SpecialMove.SLIDE : ZoneShadow.isShown(player) ? SpecialMove.CHASE_START : null;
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
        SpecialMove inTheZone = changedByTheZone();
        if (inTheZone != null) {
            // On this list these two mean what the Zone makes of them: outside it they are none.
            rows.add(new Row(inTheZone, Component.translatable("ui.epicfight_sorcery.flash_moves." + (inTheZone == SpecialMove.SLIDE ? "zone_glide" : "zone_shadow"))));
            if (!isThere()) {
                return rows;
            }
        }
        FightingStyle style = style();
        // Under the name the special's slot shows: the answer stance is a second way into Return Blow, named once.
        List<SpecialMove> specials = Arrays.stream(SpecialMove.values()).filter(move -> FlashMove.leadsToOne(move, style)).map(SpecialMove::strikesAs).distinct().toList();
        if (isThere() && specials.stream().filter(move -> !move.waitsForABlow()).noneMatch(FlashMovesSign::hasFocusFor)) {
            rows.add(new Row(null, Component.translatable("ui.epicfight_sorcery.flash_moves.needs_focus"), true));
        }
        for (SpecialMove move : specials) {
            // Push Off itself is never one: the long rush after it is, and that takes the energy key.
            String key = move == SpecialMove.CHASE_OFF ? "ui.epicfight_sorcery.flash_moves.long_rush" : BookMove.nameKey(move.id());
            rows.add(new Row(move, I18n.exists(key) ? Component.translatable(key) : Component.literal(move.words())));
        }
        rows.add(new Row(null, Component.translatable("ui.epicfight_sorcery.flash_moves.series_end")));
        return rows;
    }

    /** Return Blow comes out of the answer stance too, and then without Focus: as long as the key gives the stance, its line is about that. */
    @Nullable
    private static SpecialMove moveOf(Row row, @Nullable LocalPlayerPatch patch) {
        return row.move() == null || patch == null ? row.move()
            : SpecialPress.moveShown(patch, HeldKeys.now()).filter(move -> move.strikesAs() == row.move()).orElse(row.move());
    }

    /** These two stand on the list only for what the Zone makes of them without Focus. The line goes dark while a press gives the strengthened special. */
    private static boolean isOfTheZone(@Nullable SpecialMove move) {
        return move == SpecialMove.SLIDE || move == SpecialMove.CHASE_START;
    }

    private static boolean hasFocusFor(@Nullable SpecialMove move) {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && FlashReady.hasFocusFor(player, move);
    }

    /**
     * With enough Focus a press now would make this one a Black Flash. The slot of the specials asks the same for its frame ({@link FlashForesight#isPromised}). While
     * he is in a special only the Focus counts: that one was pressed in time.
     */
    private static boolean isReady(@Nullable SpecialMove move, @Nullable LocalPlayerPatch patch) {
        if (patch == null || !hasFocusFor(move)) {
            return false;
        }
        LocalPlayer player = patch.getOriginal();
        return patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof SpecialAnimation
            || FlashForesight.isPromised(SorceryPlayers.view(player).flash(), player.level().getGameTime(), move, style(), SorceryConfig.SPECIAL::lengths);
    }

    /** As wide as its widest line of a name, and no wider than its share of the picture. */
    private static UiSize size(UiSize screen) {
        Font font = Minecraft.getInstance().font;
        int room = Math.clamp(screen.width() / SHARE_OF_SCREEN - BESIDE_THE_NAME, NAME_WIDTH_NARROW, NAME_WIDTH);
        int widest = 0;
        int height = 0;
        for (Row row : rows()) {
            List<FormattedCharSequence> lines = font.split(row.name(), room);
            widest = Math.max(widest, lines.stream().mapToInt(font::width).max().orElse(0));
            height += heightOf(lines.size(), font);
        }
        return new UiSize(BESIDE_THE_NAME + widest, height);
    }

    private static int heightOf(int lines, Font font) {
        return Math.max(LINE, lines * font.lineHeight + 2 * NAME_EDGE);
    }

    private static void draw(GuiGraphics graphics, UiSize size) {
        Font font = Minecraft.getInstance().font;
        List<Row> rows = rows();
        // On F7 it is drawn as a sample also while the gauge is not full: the first line is lit then, to show both.
        boolean sample = !isThere() && changedByTheZone() == null;
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        // The names break where they broke when the size was taken: no line of a name is wider than the room left here.
        int room = size.width() - BESIDE_THE_NAME;
        int top = 0;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            List<FormattedCharSequence> lines = font.split(row.name(), room);
            int height = heightOf(lines.size(), font);
            boolean ready = sample || row.isNotice() || (isOfTheZone(row.move()) ? patch != null && !FlashReady.isStrengthenedNow(patch.getOriginal(), row.move()) : isReady(moveOf(row, patch), patch));
            boolean lit = sample ? i == 0 : ready && !row.isNotice() && patch != null && isLit(row, patch);
            if (lit) {
                graphics.fill(0, top, size.width(), top + height, GROUND);
            }
            // The mod's one mark for a move that can be a Black Flash, as on the Moves page of the book. Mark and icon stand beside the name's first line.
            if (!row.isNotice()) {
                FlashSign.draw(graphics, EDGE, top + (LINE - FlashSign.HEIGHT) / 2, ready && (sample || isThere()));
            }
            int icon = EDGE + FlashSign.WIDTH + MARK_GAP;
            drawIcon(graphics, row, icon, top + (LINE - ICON) / 2, lit || row.isNotice());
            int text = top + (lines.size() == 1 ? (LINE - font.lineHeight) / 2 + 1 : NAME_EDGE + 1);
            for (FormattedCharSequence line : lines) {
                graphics.drawString(font, line, icon + ICON + NAME_GAP, text, lit || row.isNotice() ? NAME : ready ? NAME_DIM : NAME_DARK, true);
                text += font.lineHeight;
            }
            top += height;
        }
    }

    private static ResourceLocation iconOf(SpecialMove move) {
        return switch (move) {
            case SLIDE -> SpecialIcons.zoneGlide();
            case CHASE_START -> SpecialIcons.zoneShadow();
            default -> SpecialIcons.of(move);
        };
    }

    /** The move's own icon; for the last hit of the series the flame of the energy display, because its energy has to be timed. */
    private static void drawIcon(GuiGraphics graphics, Row row, int x, int y, boolean lit) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (!lit) {
            graphics.setColor(DIM, DIM, DIM, DIM);
        }
        if (row.move() != null) {
            graphics.blit(iconOf(row.move()), x, y, ICON, ICON, 0.0F, 0.0F, 1, 1, 1, 1);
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
        return !StyleDefense.takesTheSpecialKey(patch) && (!isOfTheZone(row.move()) || FlashReady.iconInTheZone(patch.getOriginal(), row.move()).isPresent()) && SpecialPress.moveNow(patch, held).isPresent()
            && SpecialPress.moveShown(patch, held).map(SpecialMove::strikesAs).filter(row.move()::equals).isPresent();
    }
}
