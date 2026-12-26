package com.sorcery.epicfightsorcery.registry;

import yesman.epicfight.api.animation.LivingMotion;

/**
 * Names for what a player is doing, beside Epic Fight's own ("idle", "walk", ...): the scenes he plays when he stands
 * still for a while ({@link SorceryIdleScenes}) and his entries into the stance ({@link SorceryEntries}). A name must be unique across the whole modpack, hence "SORCERY_".
 * <p>
 * Registered in {@code EpicFightSorcery}, one class per mod and kind, so every further motion belongs here.
 */
public enum SorceryLivingMotions implements LivingMotion {

    SORCERY_IDLE_VARIATION_1,
    SORCERY_IDLE_VARIATION_2,
    SORCERY_AFK_IN,
    SORCERY_AFK_LOOP,
    SORCERY_AFK_1,
    SORCERY_AFK_2,
    SORCERY_AFK_OUT,
    SORCERY_ENTER_1,
    SORCERY_ENTER_2,
    SORCERY_ENTER_AFTER_A_STEP,
    ;

    final int id;

    SorceryLivingMotions() {
        this.id = LivingMotion.ENUM_MANAGER.assign(this);
    }

    @Override
    public int universalOrdinal() {
        return this.id;
    }
}
