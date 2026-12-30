package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.energy.focus.CeCost;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The price of one skill of cursed energy in the config file: {@code <skill>PricePoints}, and for the few that also cost a part of
 * the bar {@code <skill>PriceShare}. Asked anew each time, so that a change in the menu counts at once.
 *
 * @param share null for a skill that costs points alone
 */
public record EnergyPrice(ModConfigSpec.DoubleValue points, @Nullable ModConfigSpec.DoubleValue share) implements Supplier<CeCost> {
    /** Call it only while a world is running. */
    @Override
    public CeCost get() {
        return new CeCost(this.points.get().floatValue(), ConfigFile.number(this.share, 0.0F));
    }
}
