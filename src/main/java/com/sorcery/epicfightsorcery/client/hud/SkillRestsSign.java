package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSign;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import com.sorcery.epicfightsorcery.combat.cooldown.Cooldown;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import java.lang.ref.WeakReference;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The skills of cursed energy that rest after a use, as a row of four plain windows over the energy display (the author,
 * playing: "icons for every skill, showing how long it is on cooldown"; of two drawings he took the row that is always
 * there). A window is in the energy's color while its skill can come, dim with the seconds over it while the skill rests,
 * pale for a moment when the rest is over, and gray while the skill is not his or his energy is too little.
 * <p>
 * Only the skills with a rest of their own have a window. The cursed dash and the cursed dodges rest as the plain ones do,
 * which the strokes on the stamina's plate say ({@link DodgeMarks}); the other skills are paid for each use and never rest.
 * <p>
 * It decides nothing: every skill is decided on the server. A window asks the one list of rests ({@link Cooldown}), which the server
 * tells this client, so with "No cooldowns" on no window rests.
 * <p>
 * Whether a skill is his goes by the server's settings and by what a tester has switched for himself alone, which the server tells
 * this client too ({@code combat/cooldown/CooldownsPayload}).
 * <p>
 * A part of the interface like the bars: the player can move, size and hide it on F7.
 */
public final class SkillRestsSign {
    private SkillRestsSign() {}

    /** A tester can take the row away to see the corner without it. */
    public static final ClientSwitch SHOWN = ClientSwitch.of("skillrests", "Skill rests",
        "The row of windows over the energy display: which energy skills rest, and for how many seconds");

    /** Tunes how large a window is with its edge, and the gap to the next one. The sign in it is 12 pixels. */
    private static final int WINDOW = 18;
    private static final int GAP = 2;
    private static final int SIGN_AT = 3;
    /** The line of the seconds over a window that rests. */
    private static final int ABOVE = 9;
    /** Tunes how far it stands from the hotbar, and over the lower edge: clear of the tallest look of the energy display. */
    private static final int FROM_HOTBAR = 3;
    private static final int FROM_BOTTOM = 50;

    private static final int GROUND = 0xEB120C1C;
    private static final int NUMBER_GROUND = 0xD7120C1C;
    private static final int NUMBER = 0xFFFFF6E0;
    /** What lies over the part of a window that is still to rest. */
    private static final int SHADE = 0x69000000;
    /** What fills a window for the moment in which its skill is back. */
    private static final int PALE = 0x96E6DCFF;

    /** The colors of a window's edge and of its sign, for each thing it says. */
    private enum Paint {
        READY(0xFF8C6EE6, 0xFFDCCEFF), RESTS(0xFF4A3E70, 0xFF9484C4), BACK(0xFFFFFFFF, 0xFFFFFFFF), NOT_POSSIBLE(0xFF55504E, 0xFF867E7A);

        private final int edge;
        private final int sign;

        Paint(int edge, int sign) {
            this.edge = edge;
            this.sign = sign;
        }

        static Paint of(SkillWindow.State state) {
            return switch (state) {
                case READY -> READY;
                case RESTS -> RESTS;
                case BACK -> BACK;
                case NOT_POSSIBLE -> NOT_POSSIBLE;
            };
        }
    }

    /** The four windows, from the left: which rest each one shows, whether its skill can come, and how its sign is cut. */
    private enum Skill {
        /** Two arrow heads forward. */
        SPRINT(Cooldown.CURSED_SPRINT,
            player -> isPossible(EnergySkill.CURSED_SPRINT, player),
            "............",
            ".#...#......",
            ".##..##.....",
            "..##..##....",
            "...##..##...",
            "....##..##..",
            "....##..##..",
            "...##..##...",
            "..##..##....",
            ".##..##.....",
            ".#...#......",
            "............"),
        /** A burst to all sides. It rests with the Zone, whose place it takes. */
        OUTBURST(Cooldown.OUTBURST, player -> isPossible(EnergySkill.OUTBURST, player),
            ".....##.....",
            ".....##.....",
            ".#........#.",
            "..#..##..#..",
            "....####....",
            "##.######.##",
            "##.######.##",
            "....####....",
            "..#..##..#..",
            ".#........#.",
            ".....##.....",
            ".....##....."),
        /** A chain that has snapped between two of its links. */
        BREAK_FREE(Cooldown.BREAK_FREE, player -> isPossible(EnergySkill.BREAK_FREE, player),
            "............",
            ".....##.....",
            "............",
            ".###....###.",
            "#...#..#...#",
            "#...#..#...#",
            "#...#..#...#",
            ".###....###.",
            "............",
            ".....##.....",
            "............",
            "............"),
        /** An hourglass. */
        BORROWED_TIME(Cooldown.BORROWED_TIME, player -> isPossible(EnergySkill.BORROWED_TIME, player),
            ".##########.",
            ".#........#.",
            "..#.####.#..",
            "...#.##.#...",
            "....#..#....",
            ".....##.....",
            ".....##.....",
            "....#..#....",
            "...#....#...",
            "..#..##..#..",
            ".#.######.#.",
            ".##########."),
        /** A ring on the ground, and he in it. */
        WARDING_RING(Cooldown.WARDING_RING, player -> isPossible(EnergySkill.WARDING_RING, player),
            "............",
            ".....##.....",
            ".....##.....",
            "....####....",
            "..#.####.#..",
            ".#..####..#.",
            "#....##....#",
            "#....##....#",
            ".#........#.",
            "..########..",
            "............",
            "............"),
        /** An arrow up out of a row of cells. */
        ENERGY_SURGE(Cooldown.ENERGY_SURGE, player -> isPossible(EnergySkill.ENERGY_SURGE, player),
            "............",
            ".....##.....",
            "....####....",
            "...######...",
            ".....##.....",
            ".....##.....",
            "............",
            "..########..",
            "..#..#..##..",
            "..#..#..##..",
            "..########..",
            "............"),
        /** He stands, and it runs away from him on both sides. */
        CURSED_PRESENCE(Cooldown.CURSED_PRESENCE, player -> isPossible(EnergySkill.CURSED_PRESENCE, player),
            "............",
            ".....##.....",
            ".....##.....",
            "#..######..#",
            ".#...##...#.",
            "#....##....#",
            ".#..#..#..#.",
            "#...#..#...#",
            "............",
            "..########..",
            ".#........#.",
            "............"),
        /** A body with hoops round it. */
        CURSED_SHROUD(Cooldown.CURSED_SHROUD, player -> isPossible(EnergySkill.CURSED_SHROUD, player),
            "............",
            "....###.....",
            "...#####....",
            "##..###..##.",
            "..#######...",
            "....###.....",
            "##.#####.##.",
            "..#######...",
            "....#.#.....",
            "##..#.#..##.",
            "..#######...",
            "............"),
        /** He, and the outline he leaves. */
        AFTERIMAGE_FEINT(Cooldown.AFTERIMAGE_FEINT, player -> isPossible(EnergySkill.AFTERIMAGE_FEINT, player),
            "............",
            "..##....##..",
            ".#..#..####.",
            ".#..#..####.",
            "..##....##..",
            ".#..#..####.",
            "#....##.##.#",
            ".#..#...##..",
            ".#..#...##..",
            ".#..#..#..#.",
            ".#..#..#..#.",
            "............");

        private final Cooldown rest;
        private final Predicate<LocalPlayer> possible;
        private final Map<Paint, UiSign> signs = new EnumMap<>(Paint.class);

        Skill(Cooldown rest, Predicate<LocalPlayer> possible, String... rows) {
            this.rest = rest;
            this.possible = possible;
            for (Paint paint : Paint.values()) {
                this.signs.put(paint, UiSign.ofPixels(Map.of('#', paint.sign), rows));
            }
        }
    }

    private static final Skill[] SKILLS = Skill.values();
    private static final int WIDTH = SKILLS.length * WINDOW + (SKILLS.length - 1) * GAP;

    /** What each window has seen of its rest, and whose rests those are: another player object begins anew, as after a death or in another world. */
    private static final Map<Skill, SkillWindow.Clock> CLOCKS = new EnumMap<>(Skill.class);
    private static WeakReference<LocalPlayer> seenOf = new WeakReference<>(null);

    static void register() {
        UiBuilder.element("skill_rests")
            .name("ui.epicfight_sorcery.skill_rests")
            .size(WIDTH, ABOVE + WINDOW)
            // Its right edge at the hotbar's left end, where the energy display stands too.
            .place((screen, element) -> new UiPlace.Corner(
                screen.width() / 2 - CeHudLayout.HOTBAR_HALF_WIDTH - FROM_HOTBAR - element.width(), screen.height() - element.height() - FROM_BOTTOM))
            .shownWhen(SkillRestsSign::isThere)
            .above(VanillaGuiLayers.HOTBAR)
            .stepsAsideForF3()
            .draw(SkillRestsSign::draw)
            .register();
    }

    /** For a Sorcerer who has a hotbar to stand beside. */
    private static boolean isThere() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && SHOWN.isOn() && !player.isSpectator() && SorceryPlayers.view(player).isSorcerer();
    }

    private static boolean isPossible(EnergySkill skill, LocalPlayer player) {
        return skill.has(player) && skill.seemsPayable(player);
    }

    private static void draw(GuiGraphics graphics, UiSize size) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (seenOf.get() != player) {
            CLOCKS.clear();
            seenOf = new WeakReference<>(player);
        }
        long now = player.level().getGameTime();
        Font font = Minecraft.getInstance().font;
        for (int i = 0; i < SKILLS.length; i++) {
            Skill skill = SKILLS[i];
            Rest rest = skill.rest.of(player);
            SkillWindow window = CLOCKS.computeIfAbsent(skill, key -> new SkillWindow.Clock()).seen(now, rest.from(), rest.until(), skill.possible.test(player));
            drawWindow(graphics, font, skill, window, i * (WINDOW + GAP), ABOVE);
        }
    }

    private static void drawWindow(GuiGraphics graphics, Font font, Skill skill, SkillWindow window, int x, int y) {
        Paint paint = Paint.of(window.state());
        graphics.fill(x, y, x + WINDOW, y + WINDOW, GROUND);
        graphics.renderOutline(x, y, WINDOW, WINDOW, paint.edge);
        if (window.state() == SkillWindow.State.BACK) {
            graphics.fill(x + 1, y + 1, x + WINDOW - 1, y + WINDOW - 1, PALE);
        }
        skill.signs.get(paint).draw(graphics, x + SIGN_AT, y + SIGN_AT);
        if (window.state() != SkillWindow.State.RESTS) {
            return;
        }
        // The dark part sinks as the rest goes by, as on an item of the game that waits.
        int inside = WINDOW - 2;
        int covered = Math.max(1, Math.round(inside * window.shade()));
        graphics.fill(x + 1, y + WINDOW - 1 - covered, x + WINDOW - 1, y + WINDOW - 1, SHADE);
        // The seconds stand over the window and not on it, so that the sign still says which skill it is.
        String number = SkillWindow.number(window.left());
        graphics.fill(x, y - ABOVE, x + WINDOW, y, NUMBER_GROUND);
        graphics.drawString(font, number, x + (WINDOW - font.width(number) + 1) / 2, y - ABOVE + 1, NUMBER, false);
    }
}
