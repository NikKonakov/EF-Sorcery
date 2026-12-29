package com.sorcery.epicfightsorcery.core.data;

/**
 * What everybody sees of a player's cursed jump, beside the clip ({@code energy/skills/CursedJump}). Worked out on the server and sent in {@link SorceryView}.
 *
 * @param pushesLeft    in the air: how many pushes off the air he could make now. 0 on the ground, and when his energy does not pay for one
 * @param aimsAt        the id of the enemy he will jump at, or flies at; {@link #NOBODY} for a jump to a place
 * @param chargedBefore seconds he had charged when his body went over into the crouch it is in now. 0 in the first one
 */
public record JumpShown(int pushesLeft, int aimsAt, float chargedBefore) {

    public static final int NOBODY = -1;
    public static final JumpShown NONE = new JumpShown(0, NOBODY, 0.0F);
}
