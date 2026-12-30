package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.FlashMark;
import com.sorcery.epicfightsorcery.energy.skills.HeavyGround;
import com.sorcery.epicfightsorcery.energy.skills.PhantomSlip;
import com.sorcery.epicfightsorcery.energy.skills.ShockSlow;
import com.sorcery.epicfightsorcery.energy.skills.SkyHang;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's effects, in the game's sense of the word: what hangs on somebody for a time, like poison. */
public final class SorceryEffects {
    private SorceryEffects() {}

    public static final DeferredRegister<MobEffect> REGISTRY = DeferredRegister.create(Registries.MOB_EFFECT, EpicFightSorcery.MOD_ID);

    /** {@code epicfight_sorcery:black_flash_mark}: whoever a Black Flash has met is slower and weaker for a while. */
    public static final DeferredHolder<MobEffect, FlashMark> BLACK_FLASH_MARK = REGISTRY.register("black_flash_mark", FlashMark::new);

    /** {@code epicfight_sorcery:shock_slow}: whoever struck a guard with the Shock slow walks and strikes slower for a while. */
    public static final DeferredHolder<MobEffect, ShockSlow> SHOCK_SLOW = REGISTRY.register("shock_slow", ShockSlow::new);

    /** {@code epicfight_sorcery:phantom_slip}: whoever broke free with the Phantom slip goes through bodies for a moment. */
    public static final DeferredHolder<MobEffect, PhantomSlip> PHANTOM_SLIP = REGISTRY.register("phantom_slip", PhantomSlip::new);

    /** {@code epicfight_sorcery:sky_hang}: a blow in the air has taken the weight from this body for a moment. */
    public static final DeferredHolder<MobEffect, SkyHang> SKY_HANG = REGISTRY.register("sky_hang", SkyHang::new);

    /** {@code epicfight_sorcery:heavy_ground}: whoever stands in the mire of a player walks slower and cannot jump. */
    public static final DeferredHolder<MobEffect, HeavyGround> HEAVY_GROUND = REGISTRY.register("heavy_ground", HeavyGround::new);
}
