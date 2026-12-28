package com.sorcery.epicfightsorcery.energy.skills;

/**
 * One player's skill key on the server (the author: "a second key", not the energy key that puts the Focus into a
 * blow). It has one meaning: "this move is the skill of cursed energy". Held while a Zone, a dash, a block or a parry begins,
 * or at any time in an attack, the move is the Outburst, the cursed dash, Thorns, the Ricochet, the Redirect or Pierce; up, every move is plain and the violet bar keeps what it has.
 * <p>
 * There is no short press that waits: nothing on the screen would show it. With {@code energyKey.toggle}, the setting for
 * whoever cannot hold a key and press another at the same time, a press turns the skills on and the next press turns them off.
 * <p>
 * Plain Java without a Minecraft import. Kept in {@code SorceryAttachments.SKILL_KEY}: unsaved, so after a death or a relog
 * the key counts as up until the client says otherwise. {@link SkillKey} tells it what the client says.
 */
public final class SkillKeyState {
    private boolean held;
    /** Only with the switch: on until the next press. */
    private boolean latched;

    /**
     * The key went down.
     *
     * @param toggle {@code energyKey.toggle}
     * @return are the skills on after this press? False only for the press that turns the switch off
     */
    public boolean down(boolean toggle) {
        held = true;
        latched = toggle && !latched;
        return !toggle || latched;
    }

    /** The key came up. The switch stays as it is. */
    public void up() {
        held = false;
    }

    /** Is a move that begins now the skill? */
    public boolean isOn(boolean toggle) {
        return toggle ? latched : held;
    }

    public boolean isHeld() {
        return held;
    }
}
