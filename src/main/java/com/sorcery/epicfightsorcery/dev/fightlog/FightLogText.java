package com.sorcery.epicfightsorcery.dev.fightlog;

import static com.sorcery.epicfightsorcery.core.text.NumberText.inSeconds;
import static com.sorcery.epicfightsorcery.core.text.NumberText.oneDecimal;
import static com.sorcery.epicfightsorcery.core.text.NumberText.percent;
import static com.sorcery.epicfightsorcery.core.text.NumberText.twoDecimals;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The words of the fight log (the author: "which damage was dealt, by
 * which attack, and who got which effect"). One short line per event, made to be read in the
 * middle of a fight, so a line says one thing and stays under about 60 letters.
 * <p>
 * The longer explanation of the same event, with every number behind it, goes into the log's
 * file only; those sentences are written by the feature the event belongs to
 * ({@code combat/divergent/DivergentFistText}, {@code combat/fist/FightingStyleText},
 * {@code combat/guard/GuardDebugText}).
 * <p>
 * The lines are for testing, so they are plain English and not in the language file. Plain
 * Java with no Minecraft import, so {@code FightLogTextTest} can read every line without a game.
 */
public final class FightLogText {
    private FightLogText() {}

    /** "auto_2", "auto2" or "series_2" in a clip's name: the number of the hit in the combo. */
    private static final Pattern COMBO_HIT = Pattern.compile("(auto|series)_?(\\d+)");
    private static final Pattern DASH = Pattern.compile("(^|_)dash(_|$)");
    private static final Pattern AIR = Pattern.compile("(^|_)air(_?slash)?(_|$)");
    /** The mark of a move drawn a second time, as in "slide_kick_kip", or with a wind-up of its own, as in "slide_rush",
     * "guard_ram_charge" and "dropkick_drive". */
    private static final Pattern SECOND_DRAWING = Pattern.compile("(_(long|far|rush|kip|charge|impact|leap|drive|near))+$");
    /** The style's own word at the front of its clips, as in "planted_b_dropkick". */
    private static final Pattern STYLE = Pattern.compile("^(divergent_fist|compact|planted|loose)_b_");
    /** The Trickster's leaps, as in "chase_b_low_circle". */
    private static final Pattern LEAP = Pattern.compile("^chase_b_");

    /**
     * A name for an attack that a reader does not have to decode: "Punch 2" for
     * {@code fist_auto2}, "Attack 1" for {@code sword_auto1}, "Dash attack",
     * "Air attack", "Dropkick". A clip that fits none of these keeps its own name with spaces, and a hit
     * with no attack clip (a vanilla punch outside battle mode) is simply a "Hit". The clip's
     * exact name is in the file.
     *
     * @param clip the short name of the attack clip, the part after the last slash; may be empty or null
     */
    public static String moveName(String clip) {
        if (clip == null || clip.isBlank()) {
            return "Hit";
        }
        String name = clip.toLowerCase(Locale.ROOT);
        Matcher comboHit = COMBO_HIT.matcher(name);
        if (comboHit.find()) {
            // The clips of a "series" are not all punches.
            boolean isPunch = name.contains("fist") && comboHit.group(1).equals("auto");
            return (isPunch ? "Punch " : "Attack ") + comboHit.group(2);
        }
        if (DASH.matcher(name).find()) {
            return "Dash attack";
        }
        if (AIR.matcher(name).find()) {
            return "Air attack";
        }
        // "_far", "_near" and the others mark a second drawing of a move; its name is the same.
        String move = LEAP.matcher(SECOND_DRAWING.matcher(name).replaceFirst("")).replaceFirst("leap_");
        String words = STYLE.matcher(move).replaceFirst("").replace('_', ' ').trim();
        return words.isEmpty() ? "Hit" : Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    /**
     * A melee hit of the player landed.
     *
     * @param move        the attack's readable name, from {@link #moveName}
     * @param damage      the final damage, after the target's armor
     * @param charged     the hit spent Focus
     * @param extraDamage the damage the Focus added, 0 when it added none
     * @param focusSpent  the share of the Focus the hit spent, 0 to 1
     */
    public static String hit(String move, float damage, String target, boolean charged, float extraDamage, float focusSpent) {
        String line = move + ": " + oneDecimal(damage) + " to " + target;
        if (!charged) {
            return line;
        }
        return extraDamage > 0.0F
            ? line + " (+" + oneDecimal(extraDamage) + " from Focus " + percent(focusSpent) + "%)"
            : line + " (Focus " + percent(focusSpent) + "% spent)";
    }

    /** A hit reached the player. */
    public static String taken(String attacker, float damage) {
        return attacker + " hit you: " + oneDecimal(damage);
    }

    /** Divergent Fist fired on a punch: its second impact is on its way. */
    public static String techniqueFires(float focusSpent, int delayTicks) {
        return "Divergent Fist: impact in " + seconds(delayTicks) + " s, Focus " + percent(focusSpent) + "% spent";
    }

    /** A charged punch did not fire Divergent Fist because the Focus was below what the step needs. */
    public static String techniqueFocusTooLow(float focus, float focusNeeded) {
        return "Divergent Fist did not fire: Focus " + percent(focus) + "%, needs " + percent(focusNeeded) + "%";
    }

    /** The punch that fired Divergent Fist dealt no damage, or killed the target: nothing follows, and the Focus goes back. */
    public static String techniqueNoImpact(boolean punchKilled) {
        return punchKilled
            ? "Divergent Fist: the punch killed the target, Focus kept"
            : "Divergent Fist: the punch dealt no damage, Focus kept";
    }

    /**
     * A kill counted toward the next step of the style ladder.
     *
     * @param next      the step it counts toward
     * @param count     how many of the kills are done now
     * @param goal      how many the step asks for
     * @param onlyDebug what would have stopped it in ordinary play, when debug mode was the only
     *                  reason it counted; empty when it counts for every player
     */
    public static String killCounts(StyleStep next, int count, int goal, String onlyDebug) {
        return "Kill counts for " + stepName(next) + ", " + count + " of " + goal
            + (onlyDebug.isEmpty() ? "" : ", only by debug mode (" + onlyDebug + ")");
    }

    /**
     * A kill with a special counted toward Rhythm.
     *
     * @param special   the special's name as a tester reads it
     * @param done      kills with this special now
     * @param each      kills one special needs
     * @param all       the kills of all specials that count, now
     * @param goal      how many Rhythm asks for in all
     * @param onlyDebug as for {@link #killCounts}
     */
    public static String specialKillCounts(String special, int done, int each, int all, int goal, String onlyDebug) {
        return "Kill counts for " + stepName(StyleStep.RHYTHM) + ": " + special + " " + done + " of " + each + ", " + all + " of " + goal + " in all"
            + (onlyDebug.isEmpty() ? "" : ", only by debug mode (" + onlyDebug + ")");
    }

    /** A step of the style ladder has opened: the line right after the kill that did it. */
    public static String stepOpened(StyleStep step) {
        return stepName(step) + " is open";
    }

    /** A kill did not count toward the next step. Without this line it looks like a bug. */
    public static String killDoesNotCount(StyleStep next, String why) {
        return "Kill does not count for " + stepName(next) + ": " + why;
    }

    /** "Echo" for {@code echo}: the fight log is English, like the test panel. */
    private static String stepName(StyleStep step) {
        return step.id().substring(0, 1).toUpperCase(Locale.ROOT) + step.id().substring(1);
    }

    /**
     * The second impact could not be delivered.
     *
     * @param focusKept the target died or left during the wait and the Focus went back; false
     *                  when nothing came back (the player died, or it is not known which)
     */
    public static String secondImpactLost(boolean focusKept) {
        return focusKept ? "Second impact lost: the target is gone, Focus kept"
            : "Second impact lost: the target is gone, or you died";
    }

    /**
     * Divergent Fist's second impact landed.
     *
     * @param dealt           the damage that got through
     * @param stunSeconds     how long the stun lasts, used when {@code stunned}
     * @param ticksSincePunch game ticks since the punch that fired it; negative when not known
     */
    public static String secondImpact(String target, float dealt, boolean stunned, float stunSeconds, boolean killed,
                                      long ticksSincePunch) {
        String effect = killed ? "killed" : stunned ? "stun " + oneDecimal(stunSeconds) + " s" : "no stun";
        return "Second impact: " + oneDecimal(dealt) + " to " + target + ", " + effect
            + (ticksSincePunch < 0L ? "" : ", " + seconds(ticksSincePunch) + " s after punch");
    }

    /**
     * The timed hit of Mastery: the key went down as the fist touched, and the energy landed with it.
     *
     * @param ticksFromTouch game ticks from the touch to the tap; 0 for a tap in the tick of the touch or just before it
     */
    public static String timedHit(String target, float dealt, boolean killed, long ticksFromTouch) {
        return "Timed hit: " + oneDecimal(dealt) + " to " + target + (killed ? ", killed" : "")
            + (ticksFromTouch <= 0L ? ", tap at the touch" : ", tap " + hundredths(ticksFromTouch) + " s after the touch");
    }

    /**
     * A tap of the energy key that missed the window of the timed hit. It is how a tester learns the rhythm of a
     * blow without a bar on the screen.
     *
     * @param early    the key went down before the window; false for after it
     * @param ticksOff by how many game ticks
     */
    public static String timedHitMissed(boolean early, long ticksOff) {
        return "Timed hit missed: tap " + hundredths(ticksOff) + " s too " + (early ? "early" : "late");
    }

    /**
     * A tap that was inside the window and still no timed hit: the key had gone down a moment before and timed
     * nothing (the pause after a miss, {@code timedHit.missSeconds}).
     *
     * @param ticksSince game ticks from that press to this tap
     * @param waitTicks  the length of the pause in game ticks
     */
    public static String timedHitHeldOff(long ticksSince, long waitTicks) {
        return "Timed hit held off: key pressed " + hundredths(ticksSince) + " s before, wait " + hundredths(waitTicks) + " s";
    }

    /** The second impact reached the target and took nothing from it. */
    public static String secondImpactStopped(String target, float planned) {
        return "Second impact stopped: " + target + " took none of " + oneDecimal(planned);
    }

    /**
     * The last hit of a combo or a counter landed and the fighting style's stun and push were tried.
     *
     * @param blow        "Last hit" or "Counter"
     * @param styleStuns  the style has a stun of its own for this hit; when false the clip's own stun stands
     * @param stunned     the style's stun was applied
     * @param stunSeconds its length
     * @param stylePushes the style pushes the target
     * @param pushed      the push was applied
     * @param pushBlocks  how far the style pushes, in blocks
     */
    public static String finisher(String blow, String target, boolean styleStuns, boolean stunned, float stunSeconds,
                                  boolean stylePushes, boolean pushed, float pushBlocks) {
        StringBuilder line = new StringBuilder(blow).append(": ").append(target);
        if (styleStuns) {
            if (!stunned) {
                return line.append(" cannot be stunned, no push").toString();
            }
            line.append(" stunned ").append(oneDecimal(stunSeconds)).append(" s");
        } else {
            line.append(" takes the clip's stun");
        }
        if (stylePushes) {
            line.append(pushed ? ", pushed " + oneDecimal(pushBlocks) + " blocks" : ", no push on this target");
        }
        return line.toString();
    }

    /**
     * A block was paid for.
     *
     * @param cost        the block's price in stamina
     * @param energyBefore the cursed energy before the block, as a share of the full bar
     * @param energyAfter  and after it
     */
    public static String blockPaid(float cost, float energyBefore, float energyAfter) {
        String start = "Block cost " + oneDecimal(cost) + " stamina, ";
        return energyBefore > energyAfter
            ? start + "energy paid " + percent(energyBefore - energyAfter) + "%"
            : start + "stamina paid all";
    }

    /**
     * The guard stopped a hit.
     *
     * @param noParry why it was a block and not a parry, in a few words; empty when there is nothing to say
     */
    public static String blocked(String attacker, float damage, String noParry) {
        String line = "Blocked " + attacker + ": " + oneDecimal(damage);
        return noParry.isEmpty() ? line : line + ", no parry: " + noParry;
    }

    /**
     * The guard parried a hit.
     *
     * @param ticksHeld how long the guard had been up; negative when not known
     */
    public static String parried(String attacker, float damage, int ticksHeld) {
        String line = "PARRIED " + attacker + ": " + oneDecimal(damage);
        return ticksHeld < 0 ? line : line + ", " + seconds(ticksHeld) + " s into the block";
    }

    /** A parry has filled the Focus; both shares are 0 to 1. */
    public static String parryFilled(float focusBefore, float focusAfter) {
        return "Parry: Focus " + percent(focusBefore) + "% -> " + percent(focusAfter) + "%";
    }

    /** A stun of the training dummy is over. */
    public static String stunEnded(String target, int ticks) {
        return target + ": stun ended after " + seconds(ticks) + " s";
    }

    /**
     * What the player's own values are at the moment a line is written, for the file: cursed
     * energy, the Focus in percent, the step of the style ladder, the fighting style and the world's
     * balance profile.
     */
    public static String state(float cursedEnergy, float focus, String step, String style, String profile) {
        return "now: ce=" + oneDecimal(cursedEnergy) + " focus=" + percent(focus) + "% step=" + step + " style=" + style
            + " profile=" + profile;
    }

    /**
     * One line of the log's file: the clock, the level's game time, whose line it is, what the
     * screen showed (empty for a line the screen does not show), then the details.
     */
    public static String fileLine(String clock, long gameTime, String player, String shown, String detail) {
        StringBuilder line = new StringBuilder(clock).append(" t=").append(gameTime).append(' ').append(oneLine(player));
        if (shown != null && !shown.isEmpty()) {
            line.append(" | ").append(oneLine(shown));
        }
        if (detail != null && !detail.isEmpty()) {
            line.append(" | ").append(oneLine(detail));
        }
        return line.toString();
    }

    /** A mob's name can be anything a player typed on a name tag; a line break in it must not split a line of the file. */
    private static String oneLine(String text) {
        return text == null ? "" : text.replace('\r', ' ').replace('\n', ' ');
    }

    private static String seconds(long ticks) {
        // A game tick is 1/20 of a second.
        return oneDecimal(inSeconds(ticks));
    }

    /** The same to the hundredth, for a time a tester corrects his hand by: one tick is 0.05. */
    private static String hundredths(long ticks) {
        return twoDecimals(inSeconds(ticks));
    }
}
