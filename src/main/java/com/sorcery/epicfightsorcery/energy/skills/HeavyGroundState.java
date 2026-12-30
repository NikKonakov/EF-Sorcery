package com.sorcery.epicfightsorcery.energy.skills;

import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** What the {@link HeavyGround} keeps of one player on the server: how high he was in the air, and the ground he has made heavy. */
public final class HeavyGroundState {

    /** @param until the game time at which it is gone */
    record Mire(ResourceKey<Level> dimension, Vec3 middle, double reach, long until) {}

    private boolean isInTheAir;
    private double highest;
    private Optional<Mire> mire = Optional.empty();

    /**
     * Once a tick. The game's own count of a fall ends with every push off the air and is none in creative mode, so the height is measured here.
     *
     * @param caught water, a ladder, a mount or wings: from there the way down counts anew
     * @return blocks he has come down in this very tick's landing; 0 = he has not landed
     */
    public double landsFrom(double y, boolean onGround, boolean caught) {
        if (caught) {
            this.isInTheAir = false;
            return 0.0;
        }
        if (!onGround) {
            this.highest = this.isInTheAir ? Math.max(this.highest, y) : y;
            this.isInTheAir = true;
            return 0.0;
        }
        boolean lands = this.isInTheAir;
        this.isInTheAir = false;
        return lands ? Math.max(0.0, this.highest - y) : 0.0;
    }

    Optional<Mire> mire() {
        return this.mire;
    }

    void lies(Mire made) {
        this.mire = Optional.of(made);
    }

    void isGone() {
        this.mire = Optional.empty();
    }
}
