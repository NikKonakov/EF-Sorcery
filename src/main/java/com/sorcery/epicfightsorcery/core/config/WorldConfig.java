package com.sorcery.epicfightsorcery.core.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Cursed mobs, the hints at later versions, and the awakening. Sections {@code cursedMob}, {@code hints} and {@code awakening}.
 * Read a value as {@code SorceryConfig.WORLD.name.get()}, only while a world is running.
 */
public final class WorldConfig {
    // ---- cursed mobs ----
    public final ModConfigSpec.DoubleValue cursedMobChanceWorld;
    public final ModConfigSpec.DoubleValue cursedMobChanceStructures;
    public final ModConfigSpec.DoubleValue cursedMobHealthMultiplier;
    public final ModConfigSpec.DoubleValue cursedMobDamageMultiplier;
    public final ModConfigSpec.DoubleValue cursedMobSpeedMultiplier;
    /** Id of the status effect every Cursed mob carries, or an empty text for none. */
    public final ModConfigSpec.ConfigValue<String> cursedMobBuffEffect;
    /** Level of that effect, counted from 0: 0 = level I, 1 = level II. */
    public final ModConfigSpec.IntValue cursedMobBuffAmplifier;

    // ---- the training dummies of the test menu ----
    public final ModConfigSpec.DoubleValue dummyBackAfterSeconds;
    public final ModConfigSpec.DoubleValue dummyShotEverySeconds;

    // ---- hints at the future (not in the design doc) ----
    public final ModConfigSpec.BooleanValue hintsEnabled;
    public final ModConfigSpec.DoubleValue hintsLastWordsChance;

    // ---- awakening (milestone M5; not in the design doc's key list yet) ----
    // What the reinforced fist adds is in the profiles (DamageKey).
    public final ModConfigSpec.DoubleValue awakeningHpFraction;
    public final ModConfigSpec.DoubleValue refusedRelicSeconds;

    WorldConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("Cursed mobs: rare cursed versions of vanilla hostile mobs.").push("cursedMob");
        cursedMobChanceWorld = file.track(builder
            .comment("Chance (0 to 1) that a zombie, husk, skeleton or spider spawning naturally in the open world is its cursed variant.",
                "0.005 = 1 in 200. Target: the first one after 1 to 2 hours. Playtest value: first guess.")
            .defineInRange("chanceWorld", 0.005, 0.0, 1.0));
        cursedMobChanceStructures = file.track(builder
            .comment("The same chance for mobs from a monster spawner and for natural spawns inside the structures of the tag",
                "epicfight_sorcery:cursed_grounds (mineshafts by default). The chance is rolled for every single mob, and every",
                "Cursed mob drops a relic: 0.2 already puts a Cursed mob into more than half of all spawner bursts of four.",
                "The design doc wants Cursed mobs 'close to guaranteed' in such places; step 8.1 tunes this in the playtest.",
                "Playtest value: first guess.")
            .defineInRange("chanceStructures", 0.2, 0.0, 1.0));
        cursedMobHealthMultiplier = file.track(builder
            .comment("Max health of a Cursed mob compared with the vanilla mob. 2.0 = double health. Playtest value: first guess.")
            .defineInRange("healthMultiplier", 2.0, 1.0, 100.0));
        cursedMobDamageMultiplier = file.track(builder
            .comment("Attack damage of a Cursed mob compared with the vanilla mob. Playtest value: first guess.")
            .defineInRange("damageMultiplier", 1.5, 1.0, 100.0));
        cursedMobSpeedMultiplier = file.track(builder
            .comment("Movement speed of a Cursed mob compared with the vanilla mob. Playtest value: first guess.")
            .defineInRange("speedMultiplier", 1.1, 1.0, 3.0));
        cursedMobBuffEffect = file.track(builder
            .comment("Status effect every Cursed mob carries for its whole life, as an id like minecraft:resistance. Leave empty for no effect.")
            .define("buffEffect", "minecraft:resistance"));
        cursedMobBuffAmplifier = file.track(builder
            .comment("Level of that effect, counted from 0: 0 = level I, 1 = level II.")
            .defineInRange("buffAmplifier", 0, 0, 255));
        builder.pop();

        builder.comment("The training dummies of /sorcery dummy and the test menu. Nothing here changes a real fight.").push("dummy");
        dummyBackAfterSeconds = file.track(builder
            .comment("A dummy that can be thrown is back at the place where it was made once nobody has hit it for this many seconds.",
                "It waits until it lies still: it never vanishes out of a flight or a stun.")
            .defineInRange("backAfterSeconds", 5.0, 1.0, 30.0));
        dummyShotEverySeconds = file.track(builder
            .comment("The dummy that shoots lets an arrow go every this many seconds.")
            .defineInRange("shotEverySeconds", 2.0, 0.5, 10.0));
        builder.pop();

        // The player reads these texts, so they do not say what the two are for: that would give the hint away.
        builder.comment("Small mysteries: a line a dying Cursed mob says, and a black lightning on the book's Style page.",
            "They change nothing in the game.").push("hints");
        hintsEnabled = file.track(builder.comment("Both on or off.").define("enabled", true));
        hintsLastWordsChance = file.track(builder
            .comment("Chance (0 to 1) that a Cursed mob you kill says a line. 0.5 = every second one. After one has spoken none does for ten minutes.",
                "Playtest value: first guess.")
            .defineInRange("lastWordsChance", 0.5, 0.0, 1.0));
        builder.pop();

        builder.comment("Awakening: how a Human becomes a Sorcerer.").push("awakening");
        awakeningHpFraction = file.track(builder
            .comment("After eating a relic, the awakening kill must happen at or below this share of max health. 0.5 = half.")
            .defineInRange("hpFraction", 0.5, 0.0, 1.0));
        refusedRelicSeconds = file.track(builder
            .comment("Seconds until a relic that did nothing, for example for a Sorcerer, can be eaten again. Without a rest a held use button would repeat the sound and the message.")
            .defineInRange("refusedRelicSeconds", 3.0, 0.5, 60.0));
        builder.pop();
    }
}
