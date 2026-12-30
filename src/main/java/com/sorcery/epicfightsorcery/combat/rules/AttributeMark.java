package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.Map;
import java.util.function.DoubleSupplier;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/**
 * A mark on a body that leaves it only a share of some of its values for a while, such as how fast it walks. An effect like the game's own, so it is
 * saved, runs out by itself and milk takes it away. The shares come from the settings at the moment it begins, which is why it does not use the
 * game's fixed list of modifiers.
 */
public abstract class AttributeMark extends MobEffect {
    private final ResourceLocation id;
    private final Map<Holder<Attribute>, DoubleSupplier> left;

    /**
     * @param name the path of its id, under which its modifiers are kept on the body
     * @param left for each value the share that is left: 0.65 takes a good third away
     */
    protected AttributeMark(String name, int color, Map<Holder<Attribute>, DoubleSupplier> left) {
        super(MobEffectCategory.HARMFUL, color);
        this.id = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, name);
        this.left = left;
    }

    @Override
    public void addAttributeModifiers(AttributeMap attributes, int amplifier) {
        super.addAttributeModifiers(attributes, amplifier);
        this.left.forEach((which, share) -> {
            AttributeInstance value = attributes.getInstance(which);
            if (value != null) { // A mob that has no such value keeps none.
                value.removeModifier(this.id);
                value.addPermanentModifier(new AttributeModifier(this.id, share.getAsDouble() - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        });
    }

    @Override
    public void removeAttributeModifiers(AttributeMap attributes) {
        super.removeAttributeModifiers(attributes);
        this.left.keySet().forEach(which -> {
            AttributeInstance value = attributes.getInstance(which);
            if (value != null) {
                value.removeModifier(this.id);
            }
        });
    }

    /**
     * Both sides: the share of this value the mark leaves him, 1 for a body without it. A client is never told the effects of others,
     * but it is told the modifiers of their values, so those are asked.
     */
    protected final double leftOf(LivingEntity body, Holder<Attribute> which) {
        AttributeInstance value = body.getAttribute(which);
        AttributeModifier taken = value == null ? null : value.getModifier(this.id);
        return taken == null ? 1.0 : 1.0 + taken.amount();
    }
}
