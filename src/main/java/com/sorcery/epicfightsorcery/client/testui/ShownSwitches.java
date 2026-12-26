package com.sorcery.epicfightsorcery.client.testui;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.fist.PauseBalance;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The test UI's side of {@link ClientSwitch}, the switches for what the client draws: it says when test mode is on, and it is
 * their command, {@code /sorcery test show <word>}. Development run only; in a built jar nothing here is set up and every switch
 * is as a player has it.
 */
final class ShownSwitches {

    private ShownSwitches() {}

    /**
     * Tunes for how many client ticks without test mode a switch still counts: longer than the client waits for the server's
     * word after a respawn or a portal, so that something a tester took away does not show for a moment there.
     */
    private static final int WAITS_TICKS = 60;
    private static int ticksWithoutTestMode = WAITS_TICKS + 1;

    static void setUp() {
        ClientSwitch.testModeIs(new ClientSwitch.TestMode() {
            @Override
            public boolean counts() {
                return ticksWithoutTestMode <= WAITS_TICKS;
            }

            @Override
            public String problem() {
                return TestTools.noCommands();
            }

            @Override
            public void start() {
                TestPanelHud.askFor();
            }
        });
        PauseBalance.worksWhen(TestTools.BALANCE::isOn);
        NeoForge.EVENT_BUS.addListener(ShownSwitches::onClientTick);
        NeoForge.EVENT_BUS.addListener(ShownSwitches::registerCommand);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) {
            // Another world starts without the last one's test mode.
            ticksWithoutTestMode = WAITS_TICKS + 1;
        } else if (TestPanelHud.isOn()) {
            ticksWithoutTestMode = 0;
        } else if (ticksWithoutTestMode <= WAITS_TICKS) {
            ticksWithoutTestMode++;
        }
    }

    /**
     * One command for all of them. The word is looked up when it is typed and not when the command is built, because a feature
     * may declare its switch later than that. A client command, as in {@code client/dig/BattleDig}: every other word after
     * {@code /sorcery test} still reaches the server.
     */
    private static void registerCommand(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sorcery")
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("test")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("show")
                    .then(Commands.argument("what", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(ClientSwitch.words(), builder))
                        .executes(context -> typed(context.getSource(), StringArgumentType.getString(context, "what")))))));
    }

    private static int typed(CommandSourceStack source, String word) {
        ClientSwitch which = ClientSwitch.named(word);
        if (which == null) {
            source.sendFailure(Component.literal("Nothing of that name can be shown or hidden. There is: " + String.join(", ", ClientSwitch.words()) + "."));
            return 0;
        }
        boolean was = which.isOn();
        which.flip();
        // Said from what was asked for: a switch counts a moment later, when test mode has come on.
        source.sendSuccess(() -> Component.literal(which.shownName() + (was ? ": off." : ": on.")), false);
        return 1;
    }
}
