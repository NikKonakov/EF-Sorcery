package com.sorcery.epicfightsorcery.cemoves;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The words of the guard check ({@code /sorcery debug guard}) and of the line of the fight log's files it switches
 * on. Plain Java with no Minecraft or Epic Fight types, so a unit test can read every sentence.
 * {@link GuardDebug} collects the facts in the running game and hands them over.
 */
public final class GuardDebugText {
    private GuardDebugText() {}

    private static final String OK = "[ok] ";
    private static final String NO = "[NO] ";

    /**
     * The answer of {@code /sorcery debug guard}: can this player raise a guard right now, and
     * will CE Guard pay for the block. Lines 1 to 3 are what Epic Fight needs for any block,
     * lines 4 to 6 are what CE Guard needs on top.
     *
     * @param guardSkillId the id of the skill in Epic Fight's guard slot, or null when it is empty
     * @param held what the main hand holds, in words ("nothing", "Bread")
     * @param handProblem null when the guard can be held with what is in the hands; otherwise
     *        the reason it cannot, as a short sentence
     */
    public static List<String> checklist(String playerName, boolean battleMode, String guardSkillId, String held,
            String handProblem, boolean sorcerer, boolean ceGuardOpen, float focus) {
        List<String> lines = new ArrayList<>();
        lines.add("Guard check for " + playerName);

        lines.add(battleMode
            ? OK + "1. Battle mode: on"
            : NO + "1. Battle mode: off. Press R (Epic Fight's switch mode key).");

        boolean hasSkill = guardSkillId != null;
        lines.add(hasSkill
            ? OK + "2. Guard skill: " + guardSkillId
            : NO + "2. Guard skill: none. A Sorcerer gets it within a second. A Human learns it from a skill book,"
                + " or type /epicfight skill add @s guard epicfight:guard");

        boolean handFine;
        if (!hasSkill) {
            handFine = false;
            lines.add("     3. In the hand: " + held + ". Checked once you have the Guard skill.");
        } else if (handProblem == null) {
            handFine = true;
            lines.add(OK + "3. In the hand: " + held + ". Can guard.");
        } else {
            handFine = false;
            lines.add(NO + "3. In the hand: " + held + ". " + handProblem);
        }

        lines.add(battleMode && hasSkill && handFine
            ? "=> You can block: hold the right mouse button and face the attacker."
            : "=> You cannot block yet. Fix the lines marked [NO].");

        lines.add(sorcerer
            ? OK + "4. Path: Sorcerer"
            : NO + "4. Path: Human. CE Guard is for Sorcerers: /sorcery path sorcerer");
        lines.add(ceGuardOpen
            ? OK + "5. CE Guard step: open"
            : NO + "5. CE Guard step: not open. Earn the feat, or type /sorcery feats grant ce_guard");
        boolean hasFocus = focus > 0.0F;
        lines.add(hasFocus
            ? OK + "6. Focus: " + percent(focus)
            : NO + "6. Focus: 0%, nothing to pay with. Type /sorcery energy focus 100");

        lines.add(sorcerer && ceGuardOpen && hasFocus
            ? "=> CE Guard will pay for the next block from the Focus."
            : "=> CE Guard will not pay for a block yet. Stamina pays.");
        return lines;
    }

    /**
     * One line of the fight log's file for a block that cost stamina: who paid how much.
     *
     * @param cost the stamina Epic Fight asked for the block
     * @param focusBefore the Focus before the block, 0 to 1
     * @param focusAfter the Focus after it
     * @param staminaLeftToPay what the stamina bar still pays
     */
    public static String payment(boolean sorcerer, boolean ceGuardOpen, float cost, float focusBefore,
            float focusAfter, float staminaLeftToPay) {
        String start = "Block cost " + twoDecimals(cost) + " stamina. ";
        if (!sorcerer) {
            return start + "A Human has no CE Guard: stamina pays all of it.";
        }
        if (!ceGuardOpen) {
            return start + "CE Guard is not open yet: stamina pays all of it.";
        }
        if (!(focusBefore > 0.0F)) {
            return start + "CE Guard: the Focus is empty, stamina pays all of it.";
        }
        return start + "CE Guard: the Focus paid " + twoDecimals(cost - staminaLeftToPay)
            + " (Focus " + percent(focusBefore) + " -> " + percent(focusAfter) + "), stamina pays "
            + twoDecimals(staminaLeftToPay) + ".";
    }

    /**
     * One line of the fight log's file for a hit the guard stopped, with what it means for the CE Guard feat.
     *
     * @param hadCeGuard CE Guard was already open before this hit
     * @param earnedNow this hit earned the feat
     * @param featThreshold the damage a hit must be above to earn the feat
     */
    public static String blocked(String attacker, float damage, boolean sorcerer, boolean hadCeGuard,
            boolean earnedNow, float featThreshold) {
        String start = "Blocked " + oneDecimal(damage) + " damage from " + attacker + ".";
        if (!sorcerer || hadCeGuard) {
            return start;
        }
        if (earnedNow) {
            return start + " The CE Guard feat is earned: CE Guard is open now.";
        }
        return start + " No feat: it needs a hit above " + oneDecimal(featThreshold)
            + " from a hostile mob, outside creative mode and peaceful difficulty.";
    }

    /**
     * One line of the fight log's file for a press of the guard key that reached the server.
     *
     * @param handCanGuard Epic Fight accepts what is held for a guard
     * @param stateAllows the player's state allows a skill (battle mode, on the ground, not stunned)
     */
    public static String guardKey(boolean handCanGuard, boolean stateAllows) {
        if (handCanGuard && stateAllows) {
            return "Guard raised.";
        }
        if (!handCanGuard) {
            return "Guard key pressed, but what you hold cannot guard.";
        }
        return "Guard key pressed, but you cannot guard right now (in the air, stunned or busy).";
    }

    static String percent(float fraction) {
        return Math.round(fraction * 100.0F) + "%";
    }

    private static String oneDecimal(float value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String twoDecimals(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }
}
