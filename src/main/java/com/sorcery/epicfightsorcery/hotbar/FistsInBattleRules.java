package com.sorcery.epicfightsorcery.hotbar;

import com.sorcery.epicfightsorcery.data.StyleStep;

/**
 * When battle mode takes the empty slot for a Sorcerer, and when it gives the item back, as plain
 * rules ({@code client/FistsInBattle}). Plain Java, proven by {@code FistsInBattleRulesTest}.
 */
public final class FistsInBattleRules {
    private FistsInBattleRules() {}

    /** What happens with the hand now. */
    public enum Step {
        NONE,
        TAKE_FISTS,
        /** It should change and cannot yet: he eats, or Epic Fight locks the held item. Asked again next tick. */
        WAIT,
        GIVE_BACK
    }

    /**
     * Does the hand leave what it holds for the fists? Before Rhythm always: until then a Sorcerer grows by his
     * fists alone. From Rhythm on a weapon stays, and only what he does not fight with goes (the author, Dec 26).
     */
    public static boolean leavesTheItem(StyleStep step, boolean weapon) {
        return !weapon || !step.isAtLeast(StyleStep.RHYTHM);
    }

    /**
     * Battle mode begins.
     *
     * @param wanted he may have the empty slot, does not have it yet, and leaves what he holds ({@link #leavesTheItem})
     * @param free   the item in the hand may change right now
     */
    public static Step onEnter(boolean wanted, boolean free) {
        if (!wanted) {
            return Step.NONE;
        }
        return free ? Step.TAKE_FISTS : Step.WAIT;
    }

    /**
     * Any later moment. What he chooses himself is never touched: a slot he went to in the fight stays,
     * and so do fists he took with the key or the wheel.
     *
     * @param inBattle  is battle mode on?
     * @param forBattle the empty slot is chosen, and battle mode chose it
     * @param waiting   {@link #onEnter} had to wait, and he has selected nothing else since
     */
    public static Step onTick(boolean inBattle, boolean forBattle, boolean waiting, boolean wanted, boolean free) {
        if (inBattle) {
            return waiting ? onEnter(wanted, free) : Step.NONE;
        }
        if (!forBattle) {
            return Step.NONE;
        }
        return free ? Step.GIVE_BACK : Step.WAIT;
    }
}
