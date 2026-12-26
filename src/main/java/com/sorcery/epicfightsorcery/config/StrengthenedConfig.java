package com.sorcery.epicfightsorcery.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What the specials become with Focus ({@code special/StrengthenedForm}). Section {@code strengthened}. From which step on they may carry energy at all is
 * {@code special.energyFrom}, and how late something comes by itself is {@code divergent.impactDelaySeconds}.
 * Read a value as {@code SorceryConfig.STRENGTHENED.name.get()}, only while a world is running.
 */
public final class StrengthenedConfig {
    public final ModConfigSpec.DoubleValue lateSeconds;
    public final ModConfigSpec.DoubleValue pushStaysSeconds;
    public final ModConfigSpec.DoubleValue returnJabShare;

    public final ModConfigSpec.DoubleValue burstBlocks;
    public final ModConfigSpec.DoubleValue burstWideBlocks;
    public final ModConfigSpec.DoubleValue roomAboveBlocks;
    public final ModConfigSpec.DoubleValue lungeBlocks;
    public final ModConfigSpec.DoubleValue vanishBlocks;
    public final ModConfigSpec.BooleanValue vanishTurnsView;
    public final ModConfigSpec.DoubleValue shotBlocks;
    public final ModConfigSpec.DoubleValue stanceWaitsSeconds;

    public final ModConfigSpec.DoubleValue throwUpBlocks;
    public final ModConfigSpec.DoubleValue heapBlocks;
    public final ModConfigSpec.DoubleValue shotCrackBlocks;
    public final ModConfigSpec.DoubleValue craterSeconds;
    public final ModConfigSpec.DoubleValue craterBlocks;
    public final ModConfigSpec.IntValue craterSlowness;

    StrengthenedConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();
        builder.comment("Specials with Focus: the same move, and a new part. All of these are first guesses; nobody has played them yet.").push("strengthened");
        lateSeconds = file.track(builder
            .comment("Focus may still be pressed so many seconds after the blow of a special whose new part comes later than the blow.",
                "0 = only until it lands.")
            .defineInRange("lateSeconds", 0.5, 0.0, 3.0));
        pushStaysSeconds = file.track(builder
            .comment("Base's push with both hands: the one enemy who stays is bent over until Base can act again, and so many seconds more. The next hit takes the hold over.",
                "No single hold is longer than divergent.hold.longestAnswerSeconds, whatever stands here.")
            .defineInRange("pushStaysSeconds", 1.5, 0.0, 3.0));
        returnJabShare = file.track(builder
            .comment("Base's Return Blow: the part of the price that each of the two jabs takes when it lands, and that its echo carries. The last blow gets the rest.")
            .defineInRange("returnJabShare", 0.25, 0.0, 0.5));
        burstBlocks = file.track(builder
            .comment("The Brawler's Final Blow: the energy bursts out of the enemy's back and reaches so many blocks behind him.")
            .defineInRange("burstBlocks", 5.0, 0.0, 12.0));
        burstWideBlocks = file.track(builder
            .comment("How wide it is at its far end. At the enemy it is one block wide.")
            .defineInRange("burstWideBlocks", 4.0, 1.0, 12.0));
        roomAboveBlocks = file.track(builder
            .comment("A part high in the air needs so many free blocks above: the kick after the Brawler's Rising Uppercut above both of them,",
                "the Powerhouse's jump onto a head, in place of his lariat, above that head.",
                "With less room the ordinary special comes, with the late second impact.")
            .defineInRange("roomAboveBlocks", 3.0, 0.0, 6.0));
        lungeBlocks = file.track(builder
            .comment("The Brawler's Air Kick: once he has landed he lunges after the enemy he has kicked when that one is no further away than this.",
                "Further away none follows, and nothing is taken.")
            .defineInRange("lungeBlocks", 7.0, 1.0, 12.0));
        vanishBlocks = file.track(builder
            .comment("The Brawler's special out of a run: he runs about four and a half blocks, is gone, and comes out behind the first enemy who is no further away",
                "from there than this. With nobody there the slide comes.")
            .defineInRange("vanishBlocks", 10.0, 2.0, 24.0));
        vanishTurnsView = file.track(builder
            .comment("When the Brawler comes out behind an enemy, the player's view turns to that enemy in a quarter of a second. Off: it stays where it was.")
            .define("vanishTurnsView", true));
        shotBlocks = file.track(builder
            .comment("The Brawler's Counter Barrage: he goes to whoever has shot at him in the stance when that one is no further away than this.",
                "Further away he only lets the shot go past, and nothing is taken.")
            .defineInRange("shotBlocks", 12.0, 3.0, 24.0));
        stanceWaitsSeconds = file.track(builder
            .comment("With Focus the Brawler waits in that stance, and the Powerhouse braced, for so many seconds longer than without.")
            .defineInRange("stanceWaitsSeconds", 1.5, 0.0, 5.0));
        throwUpBlocks = file.track(builder
            .comment("The Powerhouse's Elbow Drop: the floor throws everybody around him so many blocks up. From more than three the landing hurts them too.")
            .defineInRange("throwUpBlocks", 2.2, 0.0, 8.0));
        heapBlocks = file.track(builder
            .comment("The Powerhouse's Side Sweep: he rakes everybody it has passed into a heap that lies so many blocks in front of him.")
            .defineInRange("heapBlocks", 1.3, 0.8, 4.0));
        shotCrackBlocks = file.track(builder
            .comment("The Powerhouse braced: the crack in the floor gets to whoever has shot at him when that one is no further away than this.",
                "Further away the shot hits him, he does not answer, and nothing is taken.")
            .defineInRange("shotCrackBlocks", 12.0, 3.0, 24.0));
        craterSeconds = file.track(builder
            .comment("The Powerhouse's Hammer: the crater stays for so many seconds.")
            .defineInRange("craterSeconds", 4.0, 0.5, 20.0));
        craterBlocks = file.track(builder
            .comment("How far from its middle enemies are slow in it.")
            .defineInRange("craterBlocks", 2.0, 0.5, 8.0));
        craterSlowness = file.track(builder
            .comment("The level of the slowness in it. Each one takes 15 % of the speed.")
            .defineInRange("craterSlowness", 3, 1, 6));
        builder.pop();
    }
}
