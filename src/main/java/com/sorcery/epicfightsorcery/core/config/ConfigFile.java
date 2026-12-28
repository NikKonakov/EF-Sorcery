package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.fist.BlowPauseRules;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The config file while it is written down: the sections ({@link BalanceConfig} and the others) add their values one after
 * the other, and this keeps the list of all of them. Only {@link SorceryConfig} makes one.
 */
final class ConfigFile {

    /** Before the name of a section on the settings screen, where the last word of its key would not say enough. */
    static final String MENU_NAME = "epicfight_sorcery.configuration.";

    private final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
    private final List<ModConfigSpec.ConfigValue<?>> all = new ArrayList<>();

    /** {@code push("armor")} opens a section, so the next key is written as armor.freePoints; {@code pop()} closes it. In the file a section looks like [armor]. */
    ModConfigSpec.Builder builder() {
        return builder;
    }

    /** Every value so far, in file order. */
    List<ModConfigSpec.ConfigValue<?>> all() {
        return Collections.unmodifiableList(all);
    }

    /** Remembers a value in the list of all and hands it back, so a field can be defined in one statement. */
    <V extends ModConfigSpec.ConfigValue<?>> V track(V value) {
        all.add(value);
        return value;
    }

    /** Defines the length of one phase of a move. */
    ModConfigSpec.DoubleValue seconds(String key, float seconds) {
        return seconds(key, seconds, BlowPauseRules.LONGEST);
    }

    ModConfigSpec.DoubleValue seconds(String key, float seconds, double longest) {
        return track(builder.defineInRange(key, asWritten(seconds), 0.0, longest));
    }

    /** 0.6F as 0.6 and not as 0.6000000238418579, which the file and the settings screen would show. */
    static double asWritten(float number) {
        return Double.parseDouble(Float.toString(number));
    }

    /** The number of a value, or this one where a blow or a move has no such value. */
    static float number(@Nullable ModConfigSpec.DoubleValue value, float withoutOne) {
        return value == null ? withoutOne : value.get().floatValue();
    }

    /** Checks one entry of a list of ids: it must be text that is a valid id like {@code minecraft:end/root}. */
    static boolean isResourceLocation(Object element) {
        return element instanceof String text && ResourceLocation.tryParse(text) != null;
    }
}
