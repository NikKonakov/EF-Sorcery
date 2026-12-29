package com.sorcery.epicfightsorcery.energy.skills;

import java.util.Objects;
import javax.annotation.Nullable;

/**
 * What one player has started with the skill key and what goes on without it ({@link StartedSkills}): the guard he feeds, the blow that is to pierce, and when the
 * key was on last. Plain Java, no Minecraft. Kept on the server.
 */
final class StartedSkillState {

    private static final long NEVER = Long.MIN_VALUE;

    private long keyOnAt = NEVER;
    private boolean feedsHisGuard;
    @Nullable
    private Object blow;
    private boolean blendsIntoIt;
    private float played;
    private boolean pierces;

    /** The guard goes up: only the key of this moment counts for it, or one that comes on later. */
    void guardGoesUp(boolean keyOn) {
        this.feedsHisGuard = keyOn;
    }

    /**
     * Once a tick, and as the key goes down.
     *
     * @param holdsHisGuard his guard is up
     * @param nowBlow       the clip of the blow he is in or goes over into; null when it is none
     * @param blends        he is still going over into it
     * @param seconds       played of what plays now, the way over or the clip
     */
    void tick(long now, boolean keyOn, boolean holdsHisGuard, @Nullable Object nowBlow, boolean blends, float seconds) {
        if (keyOn) {
            this.keyOnAt = now;
        }
        this.feedsHisGuard = holdsHisGuard && (this.feedsHisGuard || keyOn);
        // The clip begins at 0 again after the way over into it, and that is the same blow.
        boolean isAnother = !Objects.equals(nowBlow, this.blow) || blends && !this.blendsIntoIt || blends == this.blendsIntoIt && seconds < this.played;
        this.pierces = nowBlow != null && (keyOn || this.pierces && !isAnother);
        this.blow = nowBlow;
        this.blendsIntoIt = blends;
        this.played = seconds;
    }

    boolean feedsHisGuard() {
        return this.feedsHisGuard;
    }

    /** @param nowBlow the clip of the blow that lands */
    boolean pierces(@Nullable Object nowBlow) {
        return this.pierces && Objects.equals(nowBlow, this.blow);
    }

    boolean wasTheKeyOn(long now, int withinTicks) {
        return this.keyOnAt != NEVER && now - this.keyOnAt <= withinTicks;
    }

    /** Nothing is remembered that anybody would still ask for. */
    boolean isOver(long now, int withinTicks) {
        return !this.feedsHisGuard && !this.pierces && !wasTheKeyOn(now, withinTicks);
    }
}
