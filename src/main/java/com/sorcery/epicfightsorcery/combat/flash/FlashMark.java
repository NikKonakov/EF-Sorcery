package com.sorcery.epicfightsorcery.combat.flash;

import com.sorcery.epicfightsorcery.combat.rules.AttributeMark;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.Map;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * The mark a Black Flash leaves on whom it met: slower and weaker for a while. It makes up for the flight, which takes the enemy out of
 * reach.
 */
public final class FlashMark extends AttributeMark {
    private static final int COLOR = 0x8A0F1C;

    public FlashMark() {
        super("black_flash_mark", COLOR, Map.of(
            Attributes.MOVEMENT_SPEED, () -> FlashStrike.markedSpeed(SorceryConfig.FLASH.strikeTuning()),
            Attributes.ATTACK_DAMAGE, () -> FlashStrike.markedDamage(SorceryConfig.FLASH.strikeTuning())));
    }
}
