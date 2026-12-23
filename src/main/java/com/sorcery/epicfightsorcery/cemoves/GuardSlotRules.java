package com.sorcery.epicfightsorcery.cemoves;

/**
 * Who has which skill in Epic Fight's guard slot, as a plain rule. {@link SorcererGuardSkill}
 * carries it out.
 * <p>
 * A Sorcerer's guard slot always holds CE Guard, and nothing else can be put there (the author's
 * request of Dec 23). A Human never holds CE Guard and uses Epic Fight's menu as it is. What a
 * player had in the slot before is remembered, and comes back with the Human path.
 */
public final class GuardSlotRules {
    private GuardSlotRules() {}

    /** What has to happen to the slot now. */
    public enum Step {
        /** The slot is right. */
        NOTHING,
        /** Put CE Guard in; the slot is empty, so there is nothing to remember. */
        GIVE,
        /** Remember the skill that is there, then put CE Guard in. */
        REMEMBER_AND_GIVE,
        /** Take CE Guard out and put the remembered skill back, if there is one. */
        GIVE_BACK
    }

    /**
     * @param sorcerer     the player is on the Sorcerer path
     * @param slotEmpty    no skill is in the slot
     * @param holdsCeGuard the skill in the slot is CE Guard
     */
    public static Step next(boolean sorcerer, boolean slotEmpty, boolean holdsCeGuard) {
        if (sorcerer) {
            if (holdsCeGuard) {
                return Step.NOTHING;
            }
            return slotEmpty ? Step.GIVE : Step.REMEMBER_AND_GIVE;
        }
        return holdsCeGuard ? Step.GIVE_BACK : Step.NOTHING;
    }

    /**
     * True when a change of a skill slot must be refused: CE Guard is in the guard slot and
     * something else, or nothing, is to take its place. The other way round too: CE Guard does
     * not take the place of another guard skill, or a command would cost a Human theirs.
     * <p>
     * The rule asks what the slot holds and not which path the player is on, because Epic Fight
     * also fills the slots while a save is being read, when the path may not be known yet. An
     * empty slot is open; {@link #next} puts it right within a second.
     *
     * @param guardSlot     the slot is the guard slot
     * @param empty         it holds nothing now
     * @param holdsCeGuard  it holds CE Guard now
     * @param nextIsCeGuard the new skill is CE Guard (Epic Fight also puts a skill in again to reload it)
     * @param ownChange     the mod itself is changing the slot
     */
    public static boolean refuses(boolean guardSlot, boolean empty, boolean holdsCeGuard, boolean nextIsCeGuard, boolean ownChange) {
        return guardSlot && !empty && !ownChange && holdsCeGuard != nextIsCeGuard;
    }
}
