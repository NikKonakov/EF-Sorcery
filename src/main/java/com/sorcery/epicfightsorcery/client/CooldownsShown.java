package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.client.book.CooldownArt;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import java.util.ArrayList;
import java.util.List;

/**
 * Which specials the screen shows as waiting. {@code SpecialCooldowns} forgets one in the tick in which it is over; here it stays
 * a moment longer, so that its chains can tear. No Minecraft classes.
 */
final class CooldownsShown {

    /**
     * One move as it is drawn in this frame.
     *
     * @param since ticks since its cooldown began, with the part of a tick of this frame
     * @param left  ticks until it is over; below zero it has been over for so long
     */
    record Cooling(SpecialMove move, double since, double left) {

        boolean waits() {
            return this.left > 0.0;
        }
    }

    /** @param end the tick in which it was over, or will be */
    private record Seen(SpecialCooldown cooldown, long end) {}

    private List<Seen> seen = List.of();

    /** For another player object: after a death, in another world or dimension. */
    void forget() {
        this.seen = List.of();
    }

    /**
     * Asked in every frame.
     *
     * @param waiting the cooldowns that run, the one that was used first at the front
     * @param now     the game time of the level, in which they count
     * @return the newest first
     */
    List<Cooling> show(List<SpecialCooldown> waiting, long now, float partialTick) {
        List<Seen> next = new ArrayList<>();
        for (SpecialCooldown one : waiting.reversed()) {
            next.add(new Seen(one, one.begunAt() + one.ticks()));
        }
        for (Seen old : this.seen) {
            // It ran out, or it was ended early, by a switch of the test tools or by another style: then now.
            long end = Math.min(old.end(), now);
            if (waiting.stream().noneMatch(one -> one.move() == old.cooldown().move()) && now - end < CooldownArt.OVER) {
                next.add(new Seen(old.cooldown(), end));
            }
        }
        this.seen = List.copyOf(next);
        return this.seen.stream().map(one -> new Cooling(one.cooldown().move(),
            now - one.cooldown().begunAt() + partialTick, one.end() - now - partialTick)).toList();
    }
}
