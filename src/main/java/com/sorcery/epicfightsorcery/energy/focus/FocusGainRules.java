package com.sorcery.epicfightsorcery.energy.focus;

/**
 * What good fighting gives the Focus, as plain arithmetic (the author: "fought well,
 * gathered Focus, struck with Focus").
 * <p>
 * Every good action gives a piece of the bar: a blow that lands, a parry, a blow he slipped, a block. Whoever
 * attacked and defended within the last few seconds gets each piece doubled, whoever only defends a quarter
 * of it. Two moments are remembered for that, the last blow that landed and the last defence, and nothing else.
 * <p>
 * No Minecraft import and no game state: {@code FocusGainRulesTest} proves every rule without starting the
 * game. {@link FocusGain} connects the rules to the game and says who counts as an opponent.
 * <p>
 * The Focus and every piece are shares of a full bar, 0 to 1.
 */
public final class FocusGainRules {
    private FocusGainRules() {}

    /** The good actions. */
    public enum Action {
        BLOW("blow"),
        PARRY("parry"),
        DODGE("dodge"),
        BLOCK("block");

        private final String words;

        Action(String words) {
            this.words = words;
        }

        /** For the fight log. */
        public String words() {
            return this.words;
        }

        boolean isDefence() {
            return this != BLOW;
        }
    }

    /** What the last seconds did to a piece. */
    public enum Mix {
        /** A blow with no defence before it. */
        PLAIN,
        /** He attacked and defended within the time of the mix. */
        MIXED,
        /** A defence with no blow before it. */
        DEFENCE_ONLY
    }

    /**
     * The numbers, copied out of the config ({@code SorceryConfig.ENERGY.focusGainTuning()}); a unit test builds one by hand.
     *
     * @param blow        {@code focus.gain.blowCells}: the cells for a blow that lands
     * @param parry       {@code focus.gain.parryCells}
     * @param dodge       {@code focus.gain.dodgeCells}: for a blow he slipped
     * @param block       {@code focus.gain.blockCells}: for the first blow on a raised guard
     * @param weaponShare {@code focus.gain.weaponShare}: the part of {@code blowCells} a blow with a weapon gives
     * @param mixTicks    {@code focus.gain.mixSeconds} in game ticks
     * @param mixed       {@code focus.gain.mixed}: the factor after attack and defence
     * @param defenceOnly {@code focus.gain.defenceOnly}: the factor for a defence with no blow before it
     */
    public record Tuning(float blow, float parry, float dodge, float block, float weaponShare, int mixTicks,
                         float mixed, float defenceOnly) {

        float pieceOf(Action action) {
            return atLeastZero(switch (action) {
                case BLOW -> blow;
                case PARRY -> parry;
                case DODGE -> dodge;
                case BLOCK -> block;
            });
        }
    }

    /**
     * What one action gives.
     *
     * @param amount how many cells the Focus grows by, before the factor of the balance profile; 0 when the action does not count
     * @param mix    what the last seconds did to it
     */
    public record Gain(float amount, Mix mix) {
        static final Gain NOTHING = new Gain(0.0F, Mix.PLAIN);

        public boolean isDoubled() {
            return mix == Mix.MIXED;
        }
    }

    /**
     * One player's last seconds. {@link FocusGain} keeps one for each player; it is not saved, so a player who
     * comes back starts with no mix.
     */
    public static final class Memory {
        private static final long NEVER = Long.MIN_VALUE;

        private long lastBlow = NEVER;
        private long lastDefence = NEVER;
        /** A blow on the guard that is up now has been counted. */
        private boolean blockCounted;
        /** A blow slipped in the dodge that runs now has been counted. */
        private boolean dodgeCounted;

        /** The guard goes up: its first blocked blow counts again. */
        public void guardRaised() {
            blockCounted = false;
        }

        /** A dodge begins: the first blow it slips counts again. */
        public void dodgeBegins() {
            dodgeCounted = false;
        }

        /** Is the mix running at this moment? For whatever shows it. */
        public boolean isMixing(long now, Tuning tuning) {
            return within(lastBlow, now, tuning.mixTicks()) && within(lastDefence, now, tuning.mixTicks());
        }

        /** How many ticks the mix still runs: until the older of the two, the blow and the defence, is too long ago. 0 when it does not run. */
        public int mixTicksLeft(long now, Tuning tuning) {
            if (!isMixing(now, tuning)) {
                return 0;
            }
            return (int) Math.max(0L, tuning.mixTicks() - (now - Math.min(lastBlow, lastDefence)));
        }
    }

    /**
     * A good action has happened: what does it give? The memory is brought up to date.
     * <p>
     * A blow asks whether there was a defence in the time of the mix, a defence whether a blow landed in it.
     * Of the blows on one raised guard only the first counts, and of the blows slipped in one dodge too:
     * standing behind the guard is no fight. Those that do not count leave the memory as it is.
     *
     * @param weapon the blow was made with a weapon and not with a fist; means nothing for a defence
     * @param now    the level's game time in ticks
     */
    public static Gain gain(Action action, boolean weapon, Memory memory, long now, Tuning tuning) {
        if (action == Action.BLOCK) {
            if (memory.blockCounted) {
                return Gain.NOTHING;
            }
            memory.blockCounted = true;
        }
        if (action == Action.DODGE) {
            if (memory.dodgeCounted) {
                return Gain.NOTHING;
            }
            memory.dodgeCounted = true;
        }
        float piece = tuning.pieceOf(action);
        Mix mix;
        if (action.isDefence()) {
            mix = within(memory.lastBlow, now, tuning.mixTicks()) ? Mix.MIXED : Mix.DEFENCE_ONLY;
            memory.lastDefence = now;
        } else {
            mix = within(memory.lastDefence, now, tuning.mixTicks()) ? Mix.MIXED : Mix.PLAIN;
            memory.lastBlow = now;
            if (weapon) {
                piece *= clamp01(tuning.weaponShare());
            }
        }
        float factor = switch (mix) {
            case PLAIN -> 1.0F;
            case MIXED -> atLeastZero(tuning.mixed());
            case DEFENCE_ONLY -> atLeastZero(tuning.defenceOnly());
        };
        return new Gain(piece * factor, mix);
    }

    /** The Focus after it grew by a share of the bar: one full bar at most, so nobody can store it. */
    public static float after(float focus, float share) {
        return Math.min(1.0F, clamp01(focus) + atLeastZero(share));
    }

    /** Did it happen at most {@code ticks} ago? Never for a clock that was set back. */
    private static boolean within(long then, long now, int ticks) {
        return then != Memory.NEVER && now >= then && now - then <= ticks;
    }

    /** Never negative; NaN counts as 0. */
    private static float atLeastZero(float value) {
        return value > 0.0F ? value : 0.0F;
    }

    private static float clamp01(float value) {
        return value > 0.0F ? Math.min(1.0F, value) : 0.0F;
    }
}
