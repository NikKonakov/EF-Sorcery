package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Phantom slip, a variation of {@link BreakFree}: for a moment he goes through the bodies round him and they through him, so nobody can hold him in a
 * corner by standing there. Blows still meet him.
 * <p>
 * It is an effect and not a value of the mod because a push is worked out twice: the server moves the mobs away from him, and his own client moves him
 * away from the mobs. The game tells his client of an effect by itself. {@code mixin/LivingEntityMixin} asks {@link #isOn}.
 */
public final class PhantomSlip extends MobEffect {
    private static final int COLOR = 0x7A3CE0;

    public PhantomSlip() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }

    /** Both sides. Does he go through others now? */
    public static boolean isOn(LivingEntity body) {
        // Whoever has no effect at all is asked most: a mob asks for everybody near it in every tick.
        return !body.getActiveEffects().isEmpty() && body.hasEffect(SorceryEffects.PHANTOM_SLIP);
    }
}
