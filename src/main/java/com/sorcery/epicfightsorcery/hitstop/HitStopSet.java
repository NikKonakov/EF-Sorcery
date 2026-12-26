package com.sorcery.epicfightsorcery.hitstop;

import java.util.EnumMap;
import java.util.Map;

/**
 * Three ladders for how long the picture stands still, to be compared in the game (the author, 2026-12-26: "in
 * general the freeze frames have to be longer for the more serious attacks", then "longer still", with several
 * sets to try in the test build). Choosing one, with {@code /sorcery test freeze} or in the test menu on F7,
 * writes its numbers into the settings of the section {@code hitStop}; nothing else knows of the sets.
 * <p>
 * The hits of a series before the last one are the same in all of them, or a series would stick.
 * <p>
 * <b>Only until the author is sure of his choice</b> ({@link #START}). Then its numbers stay the defaults, and this class goes, with its
 * command and its buttons.
 */
public enum HitStopSet {
    /** The build before that day. The damage of the specials is worked out for these lengths ({@code SpecialRulesTest}). */
    SHORT("short", 0.08, 0.08, 0.09, 0.22, 0.24, 0.32),
    MEDIUM("medium", 0.15, 0.15, 0.15, 0.30, 0.35, 0.45),
    LONG("long", 0.22, 0.22, 0.22, 0.45, 0.55, 0.70);

    /** What the settings begin with: the author's choice of Dec 26, after playing. */
    public static final HitStopSet START = MEDIUM;

    private final String word;
    private final Map<HitKind, Double> seconds = new EnumMap<>(HitKind.class);

    HitStopSet(String word, double sprint, double air, double last, double special, double heavy, double heaviest) {
        this.word = word;
        seconds.put(HitKind.SPRINT, sprint);
        seconds.put(HitKind.AIR, air);
        seconds.put(HitKind.LAST, last);
        seconds.put(HitKind.SPECIAL, special);
        seconds.put(HitKind.HEAVY, heavy);
        seconds.put(HitKind.HEAVIEST, heaviest);
    }

    /** What is typed after {@code /sorcery test freeze}. */
    public String word() {
        return word;
    }

    /** The lengths this set decides about, in seconds. Every other kind of hit keeps its own. */
    public Map<HitKind, Double> seconds() {
        return Map.copyOf(seconds);
    }

    /** Seconds of a kind that is in the set. */
    public double seconds(HitKind kind) {
        return seconds.get(kind);
    }
}
