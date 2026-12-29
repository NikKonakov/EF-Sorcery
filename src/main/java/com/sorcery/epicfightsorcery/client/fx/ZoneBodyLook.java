package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSign;
import com.sorcery.epicfightsorcery.combat.flash.ZoneLook;
import com.sorcery.epicfightsorcery.combat.flash.ZoneLookPayload;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * How the player chooses what his Zone looks like on his body: a small picture that is there only while F7 is open, with the same two
 * arrows as every part of the interface that has several looks. So the choice is kept where the others are, and needs no screen of its own.
 */
final class ZoneBodyLook {
    private ZoneBodyLook() {}

    private static final String ELEMENT = "zone_body";
    private static final int WIDTH = 23;
    private static final int HEIGHT = 22;
    private static final int TIMES = 2;

    /** Somebody from behind, under every picture. */
    private static final String[] FIGURE = {
        ".......................", ".......................", ".......................", ".........sssss.........", ".........sssss.........", ".........sssss.........",
        ".........sssss.........", ".......ccccccccc.......", ".......ccccccccc.......", ".......ccccccccc.......", ".......ccccccccc.......", ".......ccccccccc.......",
        ".......ccccccccc.......", ".......ss.ppp.ss.......", ".........ppppp.........", ".........ppppp.........", ".........ppppp.........", ".........pp.pp.........",
        ".........pp.pp.........", ".........pp.pp.........", ".........pp.pp.........", "......................."};
    private static final Map<Character, Integer> COLORS = Map.of('s', 0xFF8C6E5A, 'c', 0xFF3C4254, 'p', 0xFF2A2E3C, 'k', 0xFF08040A, 'r', 0xFFD0142C, 'w', 0xFFFFE9E2);
    private static final Map<ZoneLook, String[]> PICTURES = new HashMap<>();

    static {
        PICTURES.put(ZoneLook.SPIKES, new String[] {
            "..r.................r..", "..rr...............rr..", "...rk.............kr...", "...rkr...........rkr...", "....rkr.........rkr....", "....rkkr.......rkkr....",
            "r....rkkr.....rkkr....r", "rrr...rkkr...rkkr...rrr", ".rkkrr.rkkr.rkkr.rrkkr.", "..rrkkkrrkkrkkrrkkkrr..", "....rrkkkkkkkkkkkrr....", "......rrkkkkkkkrr......",
            "....rrkkkrrrrrkkkrr....", "..rrkkrr.......rrkkrr..", ".rrrr.............rrrr."});
        PICTURES.put(ZoneLook.BALLS, new String[] {
            "..........rrr..........", ".....rrrrrkkkrrrrr.....", "....rkkkr.rrr.rkkkr....", "....rkkkr.....rkkkr....", ".....rrr.......rrr.....", "....r.............r....",
            "..rrr.............rrr..", ".rkkkr...........rkkkr.", ".rkkkr...........rkkkr.", "..rrr.............rrr..", "...r...............r...", "...rr.............rr...",
            "....rkkr.......rkkr....", "....rkkr.......rkkr....", ".....rr.........rr.....", ".......rr.rrr.rr.......", ".........rkkkr.........", "..........rrr.........."});
        PICTURES.put(ZoneLook.TAILS, new String[] {
            ".......................", ".rr.................rr.", ".rkr...............rkr.", "..rkr.............rkr..", "..rkkr...........rkkr..", "...rkkr.........rkkr...",
            "...rkkr.........rkkr...", "rr..rkkr.......rkkr..rr", "rkr.rkkr.......rkkr.rkr", ".rkkrrkkr.....rkkrrkkr.", "..rkkkrkkr...rkkrkkkr..", "...rrkkkkkr.rkkkkkrr...",
            ".....rrkkkkkkkkkrr.....", ".......rrkkkkkrr.......", ".........rrrrr........."});
        PICTURES.put(ZoneLook.RINGS, new String[] {
            ".......................", ".......................", ".......................", ".......................", ".......................", ".......................",
            ".......................", ".......................", ".....rkkr.....rkkr.....", ".......................", ".....rkkr.....rkkr.....", ".......................",
            ".....rkkr.....rkkr.....", "......................."});
        PICTURES.put(ZoneLook.BOLTS, new String[] {
            "...r...............r...", "...rr.............rr...", "....rr...........rr....", ".....rr.........rr.....", "....rr...........rr....", ".....rr.........rr.....",
            "rr....rr.......rr....rr", ".rrr...rr.....rr...rrr.", "...rrr..rr...rr..rrr...", "..rrr.rr.rr.rr.rr.rrr..", "....rrr.rrrrrrr.rrr....", "......rrrrrrrrrrr......",
            "...rrrr..rr.rr..rrrr...", ".rrr...............rrr."});
    }

    /** The body the server was told the choice for. */
    private static WeakReference<LocalPlayer> told = new WeakReference<>(null);
    private static ZoneLook toldLook = ZoneLook.SPIKES;

    static void register() {
        UiBuilder builder = UiBuilder.element(ELEMENT).name("ui.epicfight_sorcery.zone_body");
        for (ZoneLook look : ZoneLook.values()) {
            UiSign figure = UiSign.ofPixels(COLORS, FIGURE);
            UiSign zone = UiSign.ofPixels(COLORS, PICTURES.get(look));
            builder.look(look.id(), "ui.epicfight_sorcery.zone_body.look." + look.id(), WIDTH * TIMES, HEIGHT * TIMES, (graphics, element) -> {
                graphics.pose().pushPose();
                graphics.pose().scale(TIMES, TIMES, 1.0F);
                figure.draw(graphics, 0, 0);
                zone.draw(graphics, 0, 0);
                graphics.pose().popPose();
            });
        }
        // At the right edge at half height, where nothing of the game or of the mod stands. Outside of F7 there is nothing to see.
        builder.place((screen, element) -> new UiPlace.Corner(screen.width() - element.width() - 4, (screen.height() - element.height()) / 2)).shownWhen(() -> false).register();
    }

    static ZoneLook chosen() {
        return ZoneLook.of(HudPositions.look(ELEMENT));
    }

    /** The server knows nothing of a new body, after a death or in a new world, so it is told again for each. */
    static void onClientTick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        if (told.get() != player) {
            told = new WeakReference<>(player);
            toldLook = ZoneLook.SPIKES;
        }
        if (chosen() != toldLook) {
            toldLook = chosen();
            PacketDistributor.sendToServer(new ZoneLookPayload(toldLook));
        }
    }
}
