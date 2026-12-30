package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What the specials become with Focus ({@code combat/special/StrengthenedForm}). Section {@code strengthened}. From which step on they may carry energy at all is
 * {@code special.energyFrom}, and how late something comes by itself is {@code divergent.impactDelaySeconds}.
 * Read a value as {@code SorceryConfig.STRENGTHENED.name.get()}, only while a world is running.
 */
public final class StrengthenedConfig {
    public final ModConfigSpec.DoubleValue focusWindUpSeconds;
    public final ModConfigSpec.DoubleValue lateCostsCells;
    public final ModConfigSpec.DoubleValue lateSeconds;
    public final ModConfigSpec.DoubleValue slowFromSeconds;
    public final ModConfigSpec.DoubleValue startShare;
    public final ModConfigSpec.DoubleValue pushStaysSeconds;
    public final ModConfigSpec.DoubleValue returnJabShare;

    public final ModConfigSpec.DoubleValue burstBlocks;
    public final ModConfigSpec.DoubleValue burstWideBlocks;
    public final ModConfigSpec.DoubleValue tornUpToHealth;
    public final ModConfigSpec.DoubleValue roomAboveBlocks;
    public final ModConfigSpec.DoubleValue lungeBlocks;
    public final ModConfigSpec.DoubleValue lungeClimbsBlocks;
    public final ModConfigSpec.DoubleValue vanishBlocks;
    public final ModConfigSpec.BooleanValue vanishTurnsView;
    public final ModConfigSpec.DoubleValue glideBlocks;
    public final ModConfigSpec.DoubleValue glideTurnsDegrees;
    public final ModConfigSpec.DoubleValue shotBlocks;
    public final ModConfigSpec.DoubleValue stanceWaitsSeconds;

    public final ModConfigSpec.DoubleValue throwUpBlocks;
    public final ModConfigSpec.DoubleValue heapBlocks;
    public final ModConfigSpec.DoubleValue shotCrackBlocks;
    public final ModConfigSpec.DoubleValue geyserSeconds;
    public final ModConfigSpec.DoubleValue craterBlocks;

    public final ModConfigSpec.DoubleValue topFindsBlocks;
    public final ModConfigSpec.DoubleValue topPullsBlocks;
    public final ModConfigSpec.DoubleValue longLeapBlocks;
    public final ModConfigSpec.DoubleValue zoneShadowBlocks;
    public final ModConfigSpec.DoubleValue zoneRollerBlocks;
    public final ModConfigSpec.DoubleValue zoneBreachBlocks;
    public final ModConfigSpec.DoubleValue farStompBlocks;
    public final ModConfigSpec.DoubleValue farStompHopBlocks;
    public final ModConfigSpec.BooleanValue leapsGoOn;
    public final ModConfigSpec.DoubleValue nextEnemyBlocks;
    public final ModConfigSpec.DoubleValue nextEnemySeconds;
    public final ModConfigSpec.IntValue nextEnemyLeaps;

    StrengthenedConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();
        builder.comment("Specials with Focus: the same move, and a new part. All of these are first guesses; nobody has played them yet.").push("strengthened");
        focusWindUpSeconds = file.track(builder
            .comment("Seconds from a press of the energy key until the Focus is there for a special. A special that begins sooner becomes the strengthened one",
                "only then, and one that looks different from the start waits for it. 0 = at once. A blow and the timed hit do not wait,",
                "and with a full gauge the Focus is never later than the blow that is a Black Flash.")
            .defineInRange("focusWindUpSeconds", 0.25, 0.0, 1.0));
        lateCostsCells = file.track(builder
            .comment("Focus pressed after a blow has met somebody, for what follows it, costs so many cells more than before it, in every style. The energy is",
                "worth no more for it: he pays for knowing that he has hit. 0 = the usual price.")
            .defineInRange("lateCostsCells", 1.0, 0.0, 4.0));
        slowFromSeconds = file.track(builder
            .comment("Focus pressed when the special runs already. A move that is wound up for so many seconds is slow: it takes Focus only at its start. A shorter one,",
                "and every one that comes in the middle of a series, takes it until its blow lands. Moves with a follow-up are neither.")
            .defineInRange("slowFromSeconds", 0.7, 0.0, 3.0));
        startShare = file.track(builder
            .comment("The start of a slow move: this part of its wind-up, and never less than a quarter of a second. 1 = until its blow.")
            .defineInRange("startShare", 0.33, 0.0, 1.0));
        lateSeconds = file.track(builder
            .comment("Focus may still be pressed so many seconds after the blow of a special that something follows with Focus.",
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
        tornUpToHealth = file.track(builder
            .comment("The Brawler's Rising Uppercut and Final Blow: a mob that has no more health than this at its best, not a wounded one, is left half a heart by the",
                "first blow, and the kick in the air or the burst tears it apart. 4 = small and middle slimes, chickens, rabbits. 0 = nobody.")
            .defineInRange("tornUpToHealth", 4.0, 0.0, 40.0));
        roomAboveBlocks = file.track(builder
            .comment("A part high in the air needs so many free blocks above: the kick after the Brawler's Rising Uppercut above both of them,",
                "the Powerhouse's jump onto a head, in place of his lariat, above that head, and the Trickster's long leap above himself.",
                "With less room the ordinary special comes, with the late second impact.")
            .defineInRange("roomAboveBlocks", 3.0, 0.0, 6.0));
        lungeBlocks = file.track(builder
            .comment("The Brawler's Air Kick: once he has landed he lunges after the enemy he has kicked when that one is no further away than this.",
                "Further away none follows, and nothing is taken.")
            .defineInRange("lungeBlocks", 7.0, 1.0, 12.0));
        lungeClimbsBlocks = file.track(builder
            .comment("The same lunge: it goes up over a step of so many blocks, and after an enemy who stands no higher than this. 0.6 = what everybody walks up.")
            .defineInRange("lungeClimbsBlocks", 2.0, 0.6, 3.0));
        vanishBlocks = file.track(builder
            .comment("The Brawler's special out of a run: he runs about four and a half blocks, is gone, and comes out behind the first enemy who is no further away",
                "from there than this. With nobody there the slide comes.")
            .defineInRange("vanishBlocks", 10.0, 2.0, 24.0));
        vanishTurnsView = file.track(builder
            .comment("When the Brawler comes out behind an enemy, the player's view turns to that enemy in a quarter of a second. Off: it stays where it was.")
            .define("vanishTurnsView", true));
        glideBlocks = file.track(builder
            .comment("In the Zone that special without Focus is a stance and a glide. The glide takes him so far when nobody is in the way, and always in the same time.")
            .defineInRange("glideBlocks", 15.0, 5.0, 24.0));
        glideTurnsDegrees = file.track(builder
            .comment("While he glides he turns to where the player looks by at most",
                "so many degrees in a tick, and there are twenty ticks in a second. 0 = straight ahead.")
            .defineInRange("glideTurnsDegrees", 4.0, 0.0, 45.0));
        shotBlocks = file.track(builder
            .comment("The Brawler's Counter Barrage: he goes to whoever has shot at him in the stance when that one is no further away than this.",
                "Further away he only lets the shot go past, and nothing is taken.")
            .defineInRange("shotBlocks", 12.0, 3.0, 24.0));
        stanceWaitsSeconds = file.track(builder
            .comment("With Focus the Brawler waits in that stance, and the Powerhouse braced, for so many seconds longer than without.")
            .defineInRange("stanceWaitsSeconds", 1.5, 0.0, 5.0));
        throwUpBlocks = file.track(builder
            .comment("The Powerhouse's Elbow Drop and the stone after his Hammer: the floor throws them so many blocks up. From more than three the landing hurts them too.")
            .defineInRange("throwUpBlocks", 2.2, 0.0, 8.0));
        heapBlocks = file.track(builder
            .comment("The Powerhouse's Side Sweep: he rakes everybody it has passed into a heap that lies so many blocks in front of him.")
            .defineInRange("heapBlocks", 1.3, 0.8, 4.0));
        shotCrackBlocks = file.track(builder
            .comment("The Powerhouse braced: the crack in the floor gets to whoever has shot at him when that one is no further away than this.",
                "Further away the shot hits him, he does not answer, and nothing is taken.")
            .defineInRange("shotCrackBlocks", 12.0, 3.0, 24.0));
        geyserSeconds = file.track(builder
            .comment("The Powerhouse's Hammer: so many seconds after his fists the stone shoots up out of the crater.")
            .defineInRange("geyserSeconds", 0.6, 0.0, 3.0));
        craterBlocks = file.track(builder
            .comment("How far from the middle of the crater it takes enemies along.")
            .defineInRange("craterBlocks", 2.0, 0.5, 8.0));
        topFindsBlocks = file.track(builder
            .comment("The Trickster's Spinning Top: it travels when an enemy is no further ahead of him than this. With nobody there it spins on the spot,",
                "with the late second impact.")
            .defineInRange("topFindsBlocks", 6.0, 1.0, 12.0));
        topPullsBlocks = file.track(builder
            .comment("The same top, as it travels: every turn drags whom it meets up to so many blocks towards the player, so that the last kick finds him too. 0 = he stays where he is.")
            .defineInRange("topPullsBlocks", 1.5, 0.0, 4.0));
        longLeapBlocks = file.track(builder
            .comment("The Trickster's leap out of a run: over the first ones onto the enemy he looks at, who is no further away than this.",
                "Whom the ordinary leap reaches as well gets the ordinary one.")
            .defineInRange("longLeapBlocks", 12.0, 4.0, 20.0));
        zoneShadowBlocks = file.track(builder
            .comment("The Trickster's special out of a run in the Zone: he picks one enemy who is no further away than this, charges, is gone and strikes right in front of",
                "him. With nobody there he leaps as outside the Zone.")
            .defineInRange("zoneShadowBlocks", 16.0, 4.0, 24.0));
        zoneRollerBlocks = file.track(builder
            .comment("The Powerhouse's special out of a run in the Zone: he runs so far behind his shoulder, always in the same time, and pushes everybody he meets ahead of him.")
            .defineInRange("zoneRollerBlocks", 6.0, 3.0, 16.0));
        zoneBreachBlocks = file.track(builder
            .comment("The Base style's special out of a run in the Zone: he runs so far behind his forearms when nobody is in the way, always in the same time.")
            .defineInRange("zoneBreachBlocks", 6.6, 3.0, 16.0));
        farStompBlocks = file.track(builder
            .comment("The Trickster's Ground Stomp: he comes down where he looks, no further away than this.")
            .defineInRange("farStompBlocks", 6.0, 2.0, 12.0));
        farStompHopBlocks = file.track(builder
            .comment("How high he hops for that. A fall from there does not hurt him.")
            .defineInRange("farStompHopBlocks", 2.5, 0.5, 6.0));
        leapsGoOn = file.track(builder
            .comment("While the energy key is on, the Trickster's next leap comes by itself once the one before has landed. false = the special key asks for each.")
            .define("leapsGoOn", true));
        nextEnemyBlocks = file.track(builder
            .comment("When the Trickster has killed an enemy, his leap goes on to the nearest other one, no further away than this.")
            .defineInRange("nextEnemyBlocks", 6.0, 1.0, 12.0));
        nextEnemySeconds = file.track(builder
            .comment("For so long after the kill, or until the blow that killed is over, whichever is later.")
            .defineInRange("nextEnemySeconds", 0.6, 0.1, 3.0));
        nextEnemyLeaps = file.track(builder
            .comment("Leaps in one chase, however many enemies die in it. 0 = he never goes on to the next one.")
            .defineInRange("nextEnemyLeaps", 5, 0, 20));
        builder.pop();
    }

    /** {@link #focusWindUpSeconds} in ticks. */
    public int focusComesTicks() {
        return (int) Math.round(focusWindUpSeconds.get() * CeTuning.TICKS_PER_SECOND);
    }
}
