package com.sorcery.epicfightsorcery.combat.flash;

/**
 * Client. The Black Flash that is about to land, as the game of one of the two fighters knows it ({@link FlashComingPayload}). Kept on his own
 * player ({@code SorceryAttachments.FLASH_COMING}). It ends by the time of the world, so nothing has to end it.
 *
 * @param attackerId the network id of the fighter
 * @param targetId   the network id of the enemy
 * @param from       the game time at which it became known
 * @param landsAt    the game time at which it can land at the earliest
 * @param heldUntil  until then the feet of the enemy stand
 */
public record FlashComing(int attackerId, int targetId, long from, long landsAt, long heldUntil) {
    public static final FlashComing NONE = new FlashComing(-1, -1, 0L, Long.MIN_VALUE, Long.MIN_VALUE);

    /** What this message says, heard now. */
    public static FlashComing of(FlashComingPayload said, long now) {
        return said.ticks() <= 0 ? NONE : new FlashComing(said.attackerId(), said.targetId(), now, now + said.ticks(), now + said.heldFor());
    }

    /** Is there still something to see before the blow? */
    public boolean isComing(long now) {
        return now < landsAt;
    }

    /** Do the feet of the one with this id stand now? */
    public boolean holds(int id, long now) {
        return id == targetId && now < heldUntil;
    }
}
