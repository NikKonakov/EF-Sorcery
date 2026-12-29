package com.sorcery.epicfightsorcery.client.ui;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The words of the buttons a grid was given, under the id of their tab; "" stands for what is there on every tab. Read
 * from its rows and not from the screen, because some rows ask the running game whether they are there.
 */
public final class GridButtons {
    private GridButtons() {}

    public static Map<String, Set<String>> words(ButtonGrid grid) throws ReflectiveOperationException {
        Map<String, Set<String>> words = grid.tabIds().stream().collect(Collectors.toMap(id -> id, id -> Set.of()));
        for (Object tab : list(grid, "tabs")) {
            words.put((String) ask(tab, "id"), wordsOf((List<?>) ask(tab, "rows")));
        }
        words.put("", wordsOf(list(grid, "rows")));
        return words;
    }

    private static Set<String> wordsOf(List<?> rows) throws ReflectiveOperationException {
        Set<String> words = new java.util.TreeSet<>();
        for (Object row : rows) {
            for (Object button : (List<?>) ask(row, "buttons")) {
                words.add(((ButtonGrid.Button) button).words());
            }
        }
        return words;
    }

    private static List<?> list(ButtonGrid grid, String name) throws ReflectiveOperationException {
        var field = ButtonGrid.class.getDeclaredField(name);
        field.setAccessible(true);
        return (List<?>) field.get(grid);
    }

    private static Object ask(Object owner, String name) throws ReflectiveOperationException {
        Method method = owner.getClass().getDeclaredMethod(name);
        method.setAccessible(true);
        return method.invoke(owner);
    }
}
