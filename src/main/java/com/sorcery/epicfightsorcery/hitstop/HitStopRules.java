package com.sorcery.epicfightsorcery.hitstop;

import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import java.util.EnumMap;
import java.util.Map;

/**
 * The numbers of the hit-stop: how long a hit holds the picture of the two fighters. Plain Java
 * with no Minecraft import, proven by {@code HitStopRulesTest}. The game side is {@link HitStop}.
 */
public final class HitStopRules {
    private HitStopRules() {}

    /** No hold is longer than this, whatever the config multiplies: a longer one would look like a frozen game. */
    public static final float MAX_SECONDS = 1.0F;

    /** A hold shorter than this is less than one picture at 60 pictures a second. It is not sent at all. */
    public static final float MIN_SECONDS = 0.015F;

    /**
     * The hit-stop numbers of the config as plain values.
     *
     * @param enabled      {@code hitStop.enabled}
     * @param strength     {@code hitStop.strength}, a multiplier on every hold
     * @param seconds      the hold of each kind of hit; a kind that is missing holds nothing
     * @param chargedExtra {@code hitStop.chargedExtraSeconds}, added when the hit spends Focus
     */
    public record Tuning(boolean enabled, float strength, Map<HitKind, Float> seconds, float chargedExtra) {
        public Tuning {
            EnumMap<HitKind, Float> copy = new EnumMap<>(HitKind.class);
            copy.putAll(seconds);
            seconds = copy;
        }
    }

    /**
     * How long this hit holds the picture, in seconds; 0 for not at all.
     *
     * @param charged       the hit spent Focus
     * @param styleStrength the multiplier of the fighting style the hit was made in; 1 for a weapon. A heavy special
     *                      has a length of its own and does not ask for it: the clip that waits for it does not either
     */
    public static float seconds(HitKind kind, boolean charged, float styleStrength, Tuning tuning) {
        if (kind == null || !tuning.enabled()) {
            return 0.0F;
        }
        float base = tuning.seconds().getOrDefault(kind, 0.0F);
        if (!(base > 0.0F)) {
            // 0 in the config switches this kind of hit off, also when it is charged.
            return 0.0F;
        }
        float seconds = (base + (charged ? Math.max(0.0F, tuning.chargedExtra()) : 0.0F))
            * Math.max(0.0F, tuning.strength()) * (kind == HitKind.HEAVY ? 1.0F : Math.max(0.0F, styleStrength));
        return seconds < MIN_SECONDS ? 0.0F : Math.min(seconds, MAX_SECONDS);
    }

    /**
     * Which kind of hit the clip at {@code index} of a weapon's combo list is. Epic Fight's lists
     * end with the sprint attack and the air attack ({@link FightingStyleRules#slotOf}); an
     * attack that is in no list (index -1) is a special move.
     */
    public static HitKind kindOf(int index, int comboListSize) {
        FightingStyleRules.HitSlot slot = FightingStyleRules.slotOf(index, comboListSize);
        if (slot == null) {
            return HitKind.SPECIAL;
        }
        return switch (slot) {
            case AIR -> HitKind.AIR;
            case DASH -> HitKind.SPRINT;
            case GROUND -> index == FightingStyleRules.finisherIndex(comboListSize) ? HitKind.LAST : HitKind.COMBO;
        };
    }

    /**
     * The kind of one strike of a clip that holds several. Only the last strike has the weight of
     * the whole move; the ones before it count as combo hits. A flurry of five blows would
     * otherwise stand still for most of its length.
     *
     * @param strike  which strike of the clip landed, counted from 0
     * @param strikes how many the clip has
     */
    public static HitKind ofStrike(HitKind clip, int strike, int strikes) {
        return strike < strikes - 1 ? HitKind.COMBO : clip;
    }

    /**
     * How long the picture takes to catch up with the game after a hold: a little more than half
     * of the hold, never so short that it jerks and never so long that it swims.
     */
    public static float catchUpSeconds(float holdSeconds) {
        return Math.max(0.05F, Math.min(0.15F, holdSeconds * 0.6F));
    }

    /**
     * Seconds of a heavy hit in which the target's picture still moves: he has just begun to fold over, and held at
     * once he would stand there as if nothing had touched him.
     */
    public static final float FOLDS_WITHIN = 0.10F;

    /** The shudder of a body a heavy hit holds: blocks to and fro at the start, and how often in a second. */
    private static final float SHUDDERS = 0.035F;
    private static final float SHUDDERS_A_SECOND = 12.5F;

    /**
     * How far the held body is from its place, in blocks. It dies out within the hold.
     *
     * @param since seconds since the hold began
     * @param hold  its whole length in seconds
     */
    public static float shudder(float since, float hold) {
        if (!(since >= 0.0F && since < hold)) {
            return 0.0F;
        }
        return (float) (SHUDDERS * Math.cos(2.0 * Math.PI * SHUDDERS_A_SECOND * since) * Math.pow(1.0F - since / hold, 1.3));
    }
}
