package com.sorcery.epicfightsorcery.dev.testui;

import com.sorcery.epicfightsorcery.combat.special.SpecialForms;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * What a tester switched is still so when he comes back into the world (the author: "when I am in test mode and leave the
 * world, the settings have to be kept, of course").
 * <p>
 * Nearly every {@link TestSwitch} keeps its state where its feature keeps it, in the server's memory of the player, and that
 * is gone when he leaves. So the words of the switches that are not as usual are written down with the player
 * ({@code SorceryAttachments.TEST_SWITCHES}), and each of them is pressed again when he is back. A new switch needs nothing
 * for this: it is asked like every other. A death and the way back from the End make a new entity too; most features carry
 * their switch over themselves there, and the few that do not get it back the same way.
 * <p>
 * The list is written with the panel, a few times a second, and once more as he leaves: a switch can also change by itself,
 * like the first flash once it has happened. Test mode off gives every switch back and forgets the list
 * ({@link TestUi#setOn}), and a built jar never reads or writes it.
 */
public final class KeptSwitches {
    private KeptSwitches() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(KeptSwitches::onLoggedIn);
        NeoForge.EVENT_BUS.addListener(KeptSwitches::onLoggedOut);
        NeoForge.EVENT_BUS.addListener(KeptSwitches::onRespawn);
    }

    /** Server: writes down which switches are not as usual, when that is another list than before. Public for the server tests. */
    public static void remember(ServerPlayer player) {
        List<String> changed = changed(player);
        if (changed.isEmpty()) {
            // Nothing stays written for a player with every switch as usual, and nothing is made for one who never pressed any.
            if (player.hasData(SorceryAttachments.TEST_SWITCHES)) {
                forget(player);
            }
        } else if (!player.hasData(SorceryAttachments.TEST_SWITCHES) || !player.getData(SorceryAttachments.TEST_SWITCHES).equals(changed)) {
            player.setData(SorceryAttachments.TEST_SWITCHES, changed);
        }
    }

    static void forget(ServerPlayer player) {
        player.removeData(SorceryAttachments.TEST_SWITCHES);
    }

    /** Server: presses every switch again that was written down and is as usual now. A word no switch has any more is passed over. */
    public static void giveBack(ServerPlayer player) {
        if (!TestUi.shows(player) || !player.hasData(SorceryAttachments.TEST_SWITCHES)) {
            return;
        }
        for (String word : TestUiRules.toSwitchAgain(player.getData(SorceryAttachments.TEST_SWITCHES), changed(player))) {
            for (TestSwitch each : TestSwitch.values()) {
                if (each.word().equals(word)) {
                    each.flip(player);
                }
            }
            SpecialForms.byWord(word).ifPresent(cell -> SpecialForms.flip(player, cell));
        }
    }

    private static List<String> changed(ServerPlayer player) {
        Stream<String> switches = Arrays.stream(TestSwitch.values()).filter(each -> each.isChanged(player)).map(TestSwitch::word);
        return Stream.concat(switches, SpecialForms.wordsOff(player).stream()).toList();
    }

    private static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            giveBack(player);
        }
    }

    /** A press in the last moment before he leaves, also in a paused world that no longer ticks, is written down too: this comes before the save. */
    private static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && TestUi.shows(player)) {
            remember(player);
        }
    }

    /** After a death and after the way back from the End the player is a new entity, with only what is saved. */
    private static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            giveBack(player);
        }
    }
}
