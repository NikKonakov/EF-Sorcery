package com.sorcery.epicfightsorcery.combat.divergent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * A waiting list of things that happen at a later game tick. Divergent Fist uses one per player
 * for its second impacts, which land about a second after the fist (roadmap step 3.2), and the
 * training dummy that can die uses one for the dummies that are due to come back
 * ({@code dev/dummy/TrainingDummy}).
 * <p>
 * Minecraft has no "run this in 20 ticks" for game logic, so the mod keeps the list itself and
 * asks it every tick what is due. Plain Java with no Minecraft import, so
 * {@code DelayedQueueTest} can prove it. It is used from the server thread only.
 *
 * @param <T> what is waiting
 */
public final class DelayedQueue<T> {

    /** One waiting thing and the game time it is due at. */
    private record Entry<T>(T item, long dueTime) {}

    private final List<Entry<T>> entries = new ArrayList<>();

    /** Puts an item on the list. It is handed out by the first {@link #takeDue} at or after {@code dueTime}. */
    public void add(T item, long dueTime) {
        entries.add(new Entry<>(item, dueTime));
    }

    /**
     * Takes every item whose time has come off the list and returns them, oldest first. An item
     * is handed out once. A skipped tick loses nothing: the item comes out on the next call.
     */
    public List<T> takeDue(long now) {
        List<T> due = new ArrayList<>();
        // An Iterator is the safe way to remove from a list while walking through it.
        for (Iterator<Entry<T>> iterator = entries.iterator(); iterator.hasNext(); ) {
            Entry<T> entry = iterator.next();
            if (entry.dueTime() <= now) {
                due.add(entry.item());
                iterator.remove();
            }
        }
        return due;
    }

    /** Every item the test says yes to comes so many ticks later: for something whose clock stands for a while. The others keep their time. */
    public void postpone(Predicate<T> test, long ticks) {
        entries.replaceAll(entry -> test.test(entry.item()) ? new Entry<>(entry.item(), entry.dueTime() + ticks) : entry);
    }

    /** The game time at which the next item is due, or -1 when nothing is waiting. Only shown; no rule asks for it. */
    public long nextDue() {
        long next = -1L;
        for (Entry<T> entry : entries) {
            if (next < 0L || entry.dueTime() < next) {
                next = entry.dueTime();
            }
        }
        return next;
    }

    /**
     * Takes out every entry the test says yes to, whatever its time, for example the entries
     * of something that is called off.
     *
     * @return how many entries were taken out
     */
    public int removeIf(Predicate<T> test) {
        int before = entries.size();
        entries.removeIf(entry -> test.test(entry.item()));
        return before - entries.size();
    }

    /**
     * Takes the oldest entry the test says yes to off the list, whatever its time, and hands it out: for something
     * that is to happen now and not when it was due, such as the energy of a timed hit.
     */
    public Optional<T> takeFirst(Predicate<T> test) {
        for (Iterator<Entry<T>> iterator = entries.iterator(); iterator.hasNext(); ) {
            Entry<T> entry = iterator.next();
            if (test.test(entry.item())) {
                iterator.remove();
                return Optional.of(entry.item());
            }
        }
        return Optional.empty();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public int size() {
        return entries.size();
    }
}
