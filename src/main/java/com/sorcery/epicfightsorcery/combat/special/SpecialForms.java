package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.special.SpecialCard.Form;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * For the tab "Specials" of the test menu: one form of one special taken away for one tester, so that he can play the others alone. Which
 * forms there are is said by {@link SpecialCard#forms}, so a new special has its cells here by itself.
 * <p>
 * The server decides. The tester's own client is told with the test panel, so that its slot shows what the key really gives. Nobody else
 * has a form switched off, and without test mode nobody has.
 */
public final class SpecialForms {
    private SpecialForms() {}

    /** One form of one special, as one cell of the menu. */
    public record Cell(SpecialMove move, Form form) {
        /** What is typed after {@code /sorcery test}. It is also what is written down with the player ({@code dev/testui/KeptSwitches}). */
        public String word() {
            return "form " + this.move.id() + " " + this.form.word();
        }
    }

    /** By the player's id, so a death changes nothing. */
    private static final Map<UUID, Set<Cell>> OFF = new HashMap<>();

    /** Every cell there is: the forms of every special that is not put aside. */
    public static List<Cell> all() {
        return SpecialCard.all().stream().filter(card -> !PutAside.is(card.move()))
            .flatMap(card -> card.forms().stream().map(form -> new Cell(card.move(), form))).toList();
    }

    public static Optional<Cell> byWord(String word) {
        return all().stream().filter(cell -> cell.word().equals(word)).findFirst();
    }

    /** Is this form taken away from him? Both sides: a client knows it of its own player only. */
    public static boolean isOff(Player player, SpecialMove move, Form form) {
        Cell cell = new Cell(move, form);
        return player.level().isClientSide() ? player.getData(SorceryAttachments.CLIENT_TEST_PANEL).formsOff().contains(cell.word())
            : OFF.getOrDefault(player.getUUID(), Set.of()).contains(cell);
    }

    /** Server. One press of the cell. @return whether he has this form now */
    public static boolean flip(ServerPlayer player, Cell cell) {
        Set<Cell> off = OFF.computeIfAbsent(player.getUUID(), id -> new LinkedHashSet<>());
        boolean hasItNow = off.remove(cell);
        if (!hasItNow) {
            off.add(cell);
        }
        return hasItNow;
    }

    /** Server. The words of the forms he does not have. */
    public static List<String> wordsOff(ServerPlayer player) {
        return OFF.getOrDefault(player.getUUID(), Set.of()).stream().map(Cell::word).toList();
    }

    /** Server. He has every form again. */
    public static void allBack(ServerPlayer player) {
        OFF.remove(player.getUUID());
    }
}
