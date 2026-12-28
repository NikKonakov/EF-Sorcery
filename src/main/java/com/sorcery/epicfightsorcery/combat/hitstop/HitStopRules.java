package com.sorcery.epicfightsorcery.combat.hitstop;

import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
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

    /** A Black Flash alone may stand longer: it is rare, and its own picture says why everything stands. */
    public static final float MAX_BLACK_FLASH_SECONDS = 2.0F;

    /** A hold shorter than this is less than one picture at 60 pictures a second, so nobody is held. */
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
     * @param styleStrength the multiplier of the fighting style the hit was made in; 1 for a weapon. A special does not
     *                      ask for it: with it a special of one style would be held longer than a heavier one of another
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
            * Math.max(0.0F, tuning.strength()) * (isSpecial(kind) ? 1.0F : Math.max(0.0F, styleStrength));
        float special = tuning.seconds().getOrDefault(HitKind.SPECIAL, 0.0F) * Math.max(0.0F, tuning.strength());
        if (isOrdinary(kind) && special > 0.0F) {
            // However heavy a style's own hits are, none is held longer than a special.
            seconds = Math.min(seconds, special);
        }
        return seconds < MIN_SECONDS ? 0.0F : Math.min(seconds, longest(kind));
    }

    /** The longest hold a hit of this kind can have, in seconds. */
    public static float longest(HitKind kind) {
        return kind == HitKind.BLACK_FLASH ? MAX_BLACK_FLASH_SECONDS : MAX_SECONDS;
    }

    private static boolean isOrdinary(HitKind kind) {
        return kind == HitKind.COMBO || kind == HitKind.SPRINT || kind == HitKind.AIR || kind == HitKind.LAST;
    }

    private static boolean isSpecial(HitKind kind) {
        return kind == HitKind.SPECIAL || kind == HitKind.HEAVY || kind == HitKind.HEAVIEST;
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
     * Seconds after the touch of a heavy hit in which the target's picture still moves: he has just begun to fold over, and held at
     * once he would stand there as if nothing had touched him.
     */
    public static final float FOLDS_WITHIN = 0.10F;

    /**
     * Real seconds after the message in which the hold begins at the latest, if the clip is still running: a clip that
     * stands still for some other reason must not keep it back.
     */
    public static final float WAITS_AT_MOST = 0.25F;

    /** What a hold does that waits for a picture of the attacker's clip. */
    public enum Wait { GOES_ON, IS_OVER, BROKEN_OFF }

    /**
     * Does a hold still wait? Only the clip's own time is asked, on the screen that shows it, so a delay on a server
     * makes no difference.
     *
     * @param isPlaying the attacker is in that clip now
     * @param clipTime  the picture on the screen, in seconds on the clip's timeline
     * @param picture   the one to hold
     * @param waited    real seconds since the message
     */
    public static Wait waits(boolean isPlaying, float clipTime, float picture, float waited) {
        if (!isPlaying) {
            // Something has broken the blow off, and there is no struck pose any more.
            return Wait.BROKEN_OFF;
        }
        return clipTime >= picture || waited >= WAITS_AT_MOST ? Wait.IS_OVER : Wait.GOES_ON;
    }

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
