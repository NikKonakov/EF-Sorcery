package com.example.efsorcery.vfx.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * One looping music stem whose volume glides toward a target every tick.
 * Plays on the MUSIC channel, so the player's Music slider applies automatically.
 */
public class LayerSound extends AbstractTickableSoundInstance {
    private static final float FADE_PER_TICK = 0.05F; // about 1 second from 0 to full

    private float target;

    public LayerSound(SoundEvent event) {
        super(event, SoundSource.MUSIC, RandomSource.create());
        this.looping = true;
        this.delay = 0;
        this.relative = true;                         // plays "in your head", not at a position
        this.attenuation = SoundInstance.Attenuation.NONE;
        this.volume = 0.0F;
    }

    public void setTarget(float target) {
        this.target = target;
    }

    public boolean isSilent() {
        return this.volume <= 0.001F && this.target <= 0.0F;
    }

    public void kill() {
        this.stop();
    }

    @Override
    public void tick() {
        if (this.volume < this.target) {
            this.volume = Math.min(this.target, this.volume + FADE_PER_TICK);
        } else if (this.volume > this.target) {
            this.volume = Math.max(this.target, this.volume - FADE_PER_TICK);
        }
    }

    @Override
    public boolean canStartSilent() {
        return true; // start at volume 0 and fade in
    }
}
