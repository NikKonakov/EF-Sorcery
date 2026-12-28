package com.sorcery.epicfightsorcery.combat.flash;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * The mark a Black Flash leaves on whom it met: slower and weaker for a while. It makes up for the flight, which takes the enemy out of
 * reach. An effect like the game's own, so it is saved, runs out by itself and milk takes it away. Its two numbers come from the
 * settings at the moment it begins, which is why it does not use the game's fixed list of modifiers.
 */
public final class FlashMark extends MobEffect {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "black_flash_mark");
    private static final int COLOR = 0x8A0F1C;

    public FlashMark() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    @Override
    public void addAttributeModifiers(AttributeMap attributes, int amplifier) {
        super.addAttributeModifiers(attributes, amplifier);
        StrikeTuning tuning = SorceryConfig.FLASH.strikeTuning();
        takes(attributes, Attributes.MOVEMENT_SPEED, FlashStrike.markedSpeed(tuning));
        takes(attributes, Attributes.ATTACK_DAMAGE, FlashStrike.markedDamage(tuning));
    }

    @Override
    public void removeAttributeModifiers(AttributeMap attributes) {
        super.removeAttributeModifiers(attributes);
        for (Holder<Attribute> each : List.of(Attributes.MOVEMENT_SPEED, Attributes.ATTACK_DAMAGE)) {
            AttributeInstance value = attributes.getInstance(each);
            if (value != null) {
                value.removeModifier(ID);
            }
        }
    }

    /** @param left the share of the value that is left; a mob that has no such value keeps none */
    private static void takes(AttributeMap attributes, Holder<Attribute> which, float left) {
        AttributeInstance value = attributes.getInstance(which);
        if (value != null) {
            value.removeModifier(ID);
            value.addPermanentModifier(new AttributeModifier(ID, left - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }
}
