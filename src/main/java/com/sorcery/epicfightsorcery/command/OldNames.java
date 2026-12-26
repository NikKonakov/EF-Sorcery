package com.sorcery.epicfightsorcery.command;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.CommandEvent;

/**
 * An old {@code /sorcery} name does nothing any more and answers with the new one, until v0.1 is
 * released (the author's new scheme of 2026-12-25). Delete this class then.
 * <p>
 * The old names are not registered as commands: Minecraft would offer them while typing, and the
 * list would be as long as before. {@link CommandEvent} sees a typed line before it runs, also
 * one that no command fits.
 * <p>
 * One kind of old name goes on working: the names of the fighting styles in saves ("/sorcery style todo"). They run
 * the line with the new word, and like the others they are not offered while typing ({@link #newStyle}).
 */
public final class OldNames {
    private OldNames() {}

    /** What was typed after "/sorcery", and what is typed now. The rest of the line stays. A longer name stands before a shorter one. */
    private static final Map<String, String> RENAMED = new LinkedHashMap<>();
    /** The same for a name with no new one: a sentence that says where the thing is now. */
    private static final Map<String, String> GONE = new LinkedHashMap<>();

    static {
        RENAMED.put("melee divergent", "style base");
        RENAMED.put("melee", "style");
        RENAMED.put("style divergent", "style base");
        RENAMED.put("energy focus", "focus");
        RENAMED.put("feats grant", "trial");
        RENAMED.put("debug dummy", "dummy");
        RENAMED.put("debug steps", "test goals");
        RENAMED.put("debug voice", "test voices");
        RENAMED.put("debug crack", "test lightning");
        RENAMED.put("debug on", "test");
        RENAMED.put("debug", "test");
        GONE.put("feats revoke", "A trial can no longer be taken back alone. /sorcery stats reset starts the player over.");
    }

    /** Listener for the game event bus: every line that is typed passes here before it runs, but not the lines inside a function or after "execute ... run". */
    public static void onCommand(CommandEvent event) {
        CommandSourceStack source = event.getParseResults().getContext().getSource();
        if (!source.hasPermission(Commands.LEVEL_GAMEMASTERS)) {
            return;
        }
        answer(event.getParseResults().getReader().getString(), SorceryCommand.debugIsRegistered()).ifPresent(text -> {
            source.sendFailure(Component.literal(text));
            event.setCanceled(true);
        });
        String line = event.getParseResults().getReader().getString();
        String now = newStyle(line);
        if (!event.isCanceled() && !now.equals(line)) {
            event.setParseResults(source.getServer().getCommands().getDispatcher().parse(now.startsWith("/") ? now.substring(1) : now, source));
        }
    }

    /** The same line with the style's word of today in place of its name in saves: "sorcery style todo" is "sorcery style powerhouse". */
    static String newStyle(String line) {
        for (FightingStyle style : FightingStyle.values()) {
            String old = "sorcery style " + style.id();
            if (startsWith(line.startsWith("/") ? line.substring(1) : line, old)) {
                return line.replaceFirst(old, "sorcery style " + style.commandWord());
            }
        }
        return line;
    }

    /**
     * What to answer to this line, or empty when it holds no old name.
     *
     * @param forTesting whether the words for testing exist here: without them their old names have no new one
     */
    static Optional<String> answer(String line, boolean forTesting) {
        String typed = line.startsWith("/") ? line.substring(1) : line;
        if (!typed.startsWith("sorcery ")) {
            return Optional.empty();
        }
        String words = typed.substring("sorcery ".length()).strip();
        if (!forTesting && startsWith(words, "debug")) {
            return Optional.empty();
        }
        for (Map.Entry<String, String> gone : GONE.entrySet()) {
            if (startsWith(words, gone.getKey())) {
                return Optional.of(gone.getValue());
            }
        }
        for (Map.Entry<String, String> renamed : RENAMED.entrySet()) {
            if (startsWith(words, renamed.getKey())) {
                return Optional.of("The command has a new name: "
                    + newStyle("/sorcery " + renamed.getValue() + words.substring(renamed.getKey().length())));
            }
        }
        return Optional.empty();
    }

    /** Whole words only: "melee" is not the start of "meleeing". */
    private static boolean startsWith(String words, String name) {
        return words.equals(name) || words.startsWith(name + " ");
    }
}
