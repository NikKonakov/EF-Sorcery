package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.flash.FirstFlash;
import com.sorcery.epicfightsorcery.combat.flash.FirstFlashTuning;
import com.sorcery.epicfightsorcery.combat.flash.FlashTuning;
import com.sorcery.epicfightsorcery.combat.flash.StrikeTuning;
import com.sorcery.epicfightsorcery.combat.flash.ZoneTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Black Flash: the gauge that good fighting fills, the blow, the Zone after it, and how the first one comes. Section {@code blackFlash}.
 * Read the numbers through {@link #gaugeTuning}, {@link #strikeTuning}, {@link #zoneTuning} and {@link #stepTuning}, only while a world is running.
 * <p>
 * A number that nothing in the game feeds yet has no line here: it keeps the start value of {@link FlashTuning#START} or {@link StrikeTuning#START} until
 * its part is built (the pieces of the answer to a shot, a wall in the way of the flight).
 */
public final class FlashConfig {
    public final ModConfigSpec.DoubleValue piecesToFull;
    public final ModConfigSpec.DoubleValue pieceHit;
    public final ModConfigSpec.DoubleValue pieceSpecial;
    public final ModConfigSpec.DoubleValue pieceDefence;
    public final ModConfigSpec.DoubleValue pieceChain;
    public final ModConfigSpec.DoubleValue chainWindowSeconds;
    public final ModConfigSpec.DoubleValue repeatShare;
    public final ModConfigSpec.IntValue memory;
    public final ModConfigSpec.DoubleValue lossPerHealthShare;
    public final ModConfigSpec.DoubleValue graceSeconds;
    public final ModConfigSpec.DoubleValue drainSeconds;
    public final ModConfigSpec.DoubleValue lockSeconds;
    public final ModConfigSpec.DoubleValue afterLock;
    public final ModConfigSpec.BooleanValue lockedAgainstDamage;
    public final ModConfigSpec.DoubleValue pieceTimedHit;
    public final ModConfigSpec.DoubleValue pieceShotAnswer;
    public final ModConfigSpec.BooleanValue lockFreesDeliveringMoves;
    // ---- the blow itself ----
    public final ModConfigSpec.DoubleValue extraHits;
    public final ModConfigSpec.DoubleValue enderDamageFactor;
    public final ModConfigSpec.DoubleValue nearFlightBlocks;
    public final ModConfigSpec.DoubleValue extraFlightBlocks;
    public final ModConfigSpec.DoubleValue maxFlightBlocks;
    public final ModConfigSpec.DoubleValue longRushFlightBlocks;
    public final ModConfigSpec.DoubleValue heavySlideBlocks;
    public final ModConfigSpec.DoubleValue recoverySeconds;
    public final ModConfigSpec.DoubleValue wallRecoverySeconds;
    public final ModConfigSpec.DoubleValue longRushRecoveryTimes;
    public final ModConfigSpec.DoubleValue markSeconds;
    public final ModConfigSpec.DoubleValue markSlower;
    public final ModConfigSpec.DoubleValue markWeaker;
    public final ModConfigSpec.DoubleValue markBossShare;
    public final ModConfigSpec.DoubleValue crackBlocks;
    public final ModConfigSpec.DoubleValue flightHeightBlocks;
    public final ModConfigSpec.DoubleValue followsWithinBlocks;
    // ---- the Zone after it ----
    public final ModConfigSpec.DoubleValue seriesZoneSeconds;
    public final ModConfigSpec.DoubleValue defenceZoneSeconds;
    public final ModConfigSpec.DoubleValue bigZoneSeconds;
    public final ModConfigSpec.DoubleValue nextShare;
    public final ModConfigSpec.DoubleValue newMoveShare;
    public final ModConfigSpec.IntValue maxFlashes;
    public final ModConfigSpec.DoubleValue damageFactor;
    public final ModConfigSpec.BooleanValue strengthenedFree;
    public final ModConfigSpec.DoubleValue nextFlashRestSeconds;
    public final ModConfigSpec.DoubleValue gaugeFactor;
    public final ModConfigSpec.DoubleValue secondsLostPerBlow;
    public final ModConfigSpec.DoubleValue sleepShare;
    // ---- the first one, which opens the step ----
    public final ModConfigSpec.EnumValue<FirstFlash.Carrier> carrier;
    public final ModConfigSpec.DoubleValue gapSeconds;
    public final ModConfigSpec.DoubleValue risePerTry;
    public final ModConfigSpec.IntValue certainAt;
    public final ModConfigSpec.DoubleValue sameBlowShare;
    public final ModConfigSpec.BooleanValue opensZone;

    FlashConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("Black Flash. All numbers are plain start values; the balance stage replaces them.").push("blackFlash");
        builder.comment("The gauge of Black Flash: bare-hand blows that land fill it, a blow he takes lowers it, and a full gauge is locked for a while.",
            "It counts from the step Black Flash on, in Epic Fight's battle mode, and is empty again when he leaves that mode or dies.").push("gauge");
        piecesToFull = file.track(builder
            .comment("How many pieces make a full gauge. With 12, twelve different ordinary attacks that land fill it.")
            .defineInRange("piecesToFull", start(FlashTuning.START.piecesToFull()), 1.0, 1000.0));
        pieceHit = file.track(builder
            .comment("Pieces for an ordinary attack that lands. One swing counts once, however many enemies it meets.")
            .defineInRange("pieceHit", start(FlashTuning.START.pieceHit()), 0.0, 1000.0));
        pieceSpecial = file.track(builder
            .comment("Pieces for a special that lands. A special counts once, however many blows it has.")
            .defineInRange("pieceSpecial", start(FlashTuning.START.pieceSpecial()), 0.0, 1000.0));
        pieceDefence = file.track(builder
            .comment("Pieces for a parry, and for a blow he slipped with a dash or a dodge (once for each dodge).",
                "It is the same parry and the same dodge that fill the Focus: with focus.gain.parry or focus.gain.dodge at 0,",
                "or with guard.parry.chargesFocus off, that one gives nothing here either.")
            .defineInRange("pieceDefence", start(FlashTuning.START.pieceDefence()), 0.0, 1000.0));
        pieceChain = file.track(builder
            .comment("Pieces on top for a special that follows an ordinary attack of his within chainWindowSeconds.")
            .defineInRange("pieceChain", start(FlashTuning.START.pieceChain()), 0.0, 1000.0));
        chainWindowSeconds = file.track(builder
            .comment("How long after an ordinary attack that landed a special still counts as taken out of the series.",
                "The pause after a blow and the wind-up of a special fit into 1.5 seconds.")
            .defineInRange("chainWindowSeconds", start(FlashTuning.START.chainWindowSeconds()), 0.0, 60.0));
        repeatShare = file.track(builder
            .comment("The share of its pieces a blow gives that was among his last blows (memory). 0.33 = a third.",
                "A parry and a dodged blow are never \"the same again\": they depend on the enemy.")
            .defineInRange("repeatShare", start(FlashTuning.START.repeatShare()), 0.0, 1.0));
        memory = file.track(builder
            .comment("How many of his last blows count as \"the same again\". More than a series is long,",
                "or one series repeated would always be new. 0 = every blow is always new.")
            .defineInRange("memory", FlashTuning.START.memory(), 0, 100));
        lossPerHealthShare = file.track(builder
            .comment("Gauge lost per share of his full health that one blow of somebody takes.",
                "1.8 means a blow worth a third of his hearts costs 60% of the gauge. Fire, poison and a fall take nothing.")
            .defineInRange("lossPerHealthShare", start(FlashTuning.START.lossPerHealthShare()), 0.0, 100.0));
        graceSeconds = file.track(builder
            .comment("Seconds without a blow that lands, a parry or a dodged blow before the gauge begins to drain.")
            .defineInRange("graceSeconds", start(FlashTuning.START.graceSeconds()), 0.0, 600.0));
        drainSeconds = file.track(builder
            .comment("Seconds a full gauge needs to drain to nothing once it drains, in steps of one second. 0 = it never drains.")
            .defineInRange("drainSeconds", start(FlashTuning.START.drainSeconds()), 0.0, 600.0));
        lockSeconds = file.track(builder
            .comment("Seconds a gauge that has just filled is locked: time does not lower it. 0 = no lock.")
            .defineInRange("lockSeconds", start(FlashTuning.START.lockSeconds()), 0.0, 600.0));
        afterLock = file.track(builder
            .comment("What is left of the gauge when the lock ends unused. 0.5 = half. Never all of it: it would lock again for ever.")
            .defineInRange("afterLock", start(FlashTuning.START.afterLock()), 0.0, 0.95));
        lockedAgainstDamage = file.track(builder
            .comment("On: a blow he takes does not lower a locked gauge either. Off: only time cannot lower it.")
            .define("lockedAgainstDamage", FlashTuning.START.lockedAgainstDamage()));
        pieceTimedHit = file.track(builder
            .comment("Pieces for an ordinary attack whose energy was timed (section timedHit). They are not added to pieceHit: they take its place.")
            .defineInRange("pieceTimedHit", start(FlashTuning.START.pieceTimedHit()), 0.0, 1000.0));
        pieceShotAnswer = file.track(builder
            .comment("Pieces for the answer to a shot that lands, the hardest thing to bring about.")
            .defineInRange("pieceShotAnswer", start(FlashTuning.START.pieceShotAnswer()), 0.0, 1000.0));
        lockFreesDeliveringMoves = file.track(builder
            .comment("On: when the gauge locks, the specials that deliver a Black Flash are ready again, whatever cooldown they had left.",
                "Some rest longer than a full gauge is locked, and nothing on the screen would say why no Black Flash can come.")
            .define("lockFreesDeliveringMoves", true));
        builder.pop();

        builder.comment("The blow itself. While the gauge is locked, the next delivering special with Focus that takes health is a Black Flash. By what that special is for:",
            "one that ends a series throws him far and hurts more; one in the middle of a series keeps him near, and the attack key goes after him;",
            "one that opens a fight breaks the ground, and the next blow comes by itself. How long the picture stands is hitStop.blackFlashStopSeconds.").push("strike");
        extraHits = file.track(builder
            .comment("The cursed energy that lands with the fist on top of the blow's own damage, in plain punches of the style.")
            .defineInRange("extraHits", start(StrikeTuning.START.extraHits()), 0.0, 1000.0));
        enderDamageFactor = file.track(builder
            .comment("A special that ends a series carries this many times that energy.")
            .defineInRange("enderDamageFactor", start(StrikeTuning.START.enderDamageFactor()), 1.0, 100.0));
        nearFlightBlocks = file.track(builder
            .comment("How far a special in the middle of a series sends him: near enough to go on. Nobody goes where the fighter could not follow.")
            .defineInRange("nearFlightBlocks", start(StrikeTuning.START.nearFlightBlocks()), 0.0, 5.0));
        extraFlightBlocks = file.track(builder
            .comment("How many blocks further than its own push a special that ends a series throws him.")
            .defineInRange("extraFlightBlocks", start(StrikeTuning.START.extraFlightBlocks()), 0.0, 20.0));
        maxFlightBlocks = file.track(builder
            .comment("But never further than this.")
            .defineInRange("maxFlightBlocks", start(StrikeTuning.START.maxFlightBlocks()), 0.0, 20.0));
        longRushFlightBlocks = file.track(builder
            .comment("The Trickster's long rush throws him so far, the furthest of all.")
            .defineInRange("longRushFlightBlocks", start(StrikeTuning.START.longRushFlightBlocks()), 0.0, 20.0));
        heavySlideBlocks = file.track(builder
            .comment("How far a body slides that does not fly: a boss, a golem, a ravager.")
            .defineInRange("heavySlideBlocks", start(StrikeTuning.START.heavySlideBlocks()), 0.0, 20.0));
        recoverySeconds = file.track(builder
            .comment("After the picture he stands without defence for at least so long, when he is not thrown. The attack key goes after him in that time.",
                "Somebody who is thrown lies as long as after every other throw.")
            .defineInRange("recoverySeconds", start(StrikeTuning.START.recoverySeconds()), 0.0, 4.0));
        wallRecoverySeconds = file.track(builder
            .comment("The same when a wall has stopped his flight.")
            .defineInRange("wallRecoverySeconds", start(StrikeTuning.START.wallRecoverySeconds()), 0.0, 10.0));
        longRushRecoveryTimes = file.track(builder
            .comment("After the Trickster's long rush both last this many times as long. 1.0 = no longer.")
            .defineInRange("longRushRecoveryTimes", start(StrikeTuning.START.longRushFactor()), 1.0, 5.0));
        markSeconds = file.track(builder
            .comment("The mark: for so many seconds after that he is slower and weaker. 0 = no mark.")
            .defineInRange("markSeconds", start(StrikeTuning.START.markSeconds()), 0.0, 600.0));
        markSlower = file.track(builder
            .comment("The share of his speed the mark takes.")
            .defineInRange("markSlower", start(StrikeTuning.START.markSlower()), 0.0, 1.0));
        markWeaker = file.track(builder
            .comment("The share of his blows' damage the mark takes.")
            .defineInRange("markWeaker", start(StrikeTuning.START.markWeaker()), 0.0, 1.0));
        markBossShare = file.track(builder
            .comment("The share of that time a boss carries the mark.")
            .defineInRange("markBossShare", start(StrikeTuning.START.markBossShare()), 0.0, 1.0));
        crackBlocks = file.track(builder
            .comment("Blocks around the enemy in which the ground breaks after a special that opens a fight. Only a picture: it hurts nobody and no block changes. 0 = none.")
            .defineInRange("crackBlocks", 2.5, 0.0, 8.0));
        flightHeightBlocks = file.track(builder
            .comment("How high the far flight lifts him off his feet. How far he flies stays the same.")
            .defineInRange("flightHeightBlocks", 0.6, 0.1, 3.0));
        followsWithinBlocks = file.track(builder
            .comment("After a special in the middle of a series the attack key goes after him by itself, up to this many blocks to the edge of his body.",
                "Nearer than 2.2 it is the ordinary hit, which reaches him anyway. 0 = he is never followed.")
            .defineInRange("followsWithinBlocks", 5.0, 0.0, 16.0));
        builder.pop();

        builder.comment("The Zone, the state after a Black Flash. It begins when the picture moves again. It protects from nothing.",
            "Death and leaving battle mode end it; the end of a fight does not.").push("zone");
        seriesZoneSeconds = file.track(builder
            .comment("Seconds of the Zone that a special out of a series opens.")
            .defineInRange("seriesZoneSeconds", start(ZoneTuning.START.shortSeconds()), 0.0, 600.0));
        defenceZoneSeconds = file.track(builder
            .comment("The same for a special out of his defence.")
            .defineInRange("defenceZoneSeconds", start(ZoneTuning.START.middleSeconds()), 0.0, 600.0));
        bigZoneSeconds = file.track(builder
            .comment("The same for the one big special of his style, the hardest to land.")
            .defineInRange("bigZoneSeconds", start(ZoneTuning.START.longSeconds()), 0.0, 600.0));
        nextShare = file.track(builder
            .comment("A further Black Flash in the Zone adds this share of the Zone its special would open, when that special has landed one in this Zone before.")
            .defineInRange("nextShare", start(ZoneTuning.START.nextShare()), 0.0, 10.0));
        newMoveShare = file.track(builder
            .comment("The same when that special has landed none in this Zone yet. The end of a series counts as one move.")
            .defineInRange("newMoveShare", start(ZoneTuning.START.newShare()), 0.0, 10.0));
        maxFlashes = file.track(builder
            .comment("How many Black Flashes one Zone can hold, the one that opens it counted. After the last one the gauge takes nothing until the Zone is over.")
            .defineInRange("maxFlashes", ZoneTuning.START.maxFlashes(), 1, 100));
        damageFactor = file.track(builder
            .comment("What the damage of every bare-hand blow in battle mode is multiplied by. The second impact is not: it is worth its Focus.")
            .defineInRange("damageFactor", start(ZoneTuning.START.damageFactor()), 0.0, 100.0));
        strengthenedFree = file.track(builder
            .comment("On: an ordinary attack with the energy key costs no Focus and works with an empty one. A special with it still takes the whole Focus.")
            .define("strengthenedFree", true));
        nextFlashRestSeconds = file.track(builder
            .comment("In the Zone the gauge fills by itself: so many seconds after a Black Flash the next one is ready, and stays so until the Zone ends.",
                "The clock stands with the picture. 0 = ready at once.")
            .defineInRange("nextFlashRestSeconds", start(FlashTuning.START.zoneRestSeconds()), 0.0, 60.0));
        gaugeFactor = file.track(builder
            .comment("How many times faster blows fill the gauge in the Zone, for a tester who has switched the rest off.")
            .defineInRange("gaugeFactor", start(FlashTuning.START.zoneFactor()), 0.0, 100.0));
        secondsLostPerBlow = file.track(builder
            .comment("Seconds a blow that hurts him takes from the Zone. Fire, poison and a fall take nothing.")
            .defineInRange("secondsLostPerBlow", start(ZoneTuning.START.secondsLostPerBlow()), 0.0, 600.0));
        sleepShare = file.track(builder
            .comment("After the Zone the gauge takes nothing for this share of the time the Zone has lasted. 0 = it takes at once.")
            .defineInRange("sleepShare", start(ZoneTuning.START.sleepShare()), 0.0, 10.0));
        builder.pop();

        builder.comment("The first Black Flash. It comes by itself, by chance, and opens the step after Mastery. Later ones ask the gauge and no chance.").push("step");
        carrier = file.track(builder
            .comment("Which blows can be it: TIMED_HIT, an ordinary attack with a timed hit; DELIVERING_MOVE, a special that delivers later ones; or EITHER.")
            .defineEnum("carrier", FirstFlashTuning.START.carrier()));
        gapSeconds = file.track(builder
            .comment("After a try that counted, the next counts only after so many seconds of real fighting. So it cannot be rushed.")
            .defineInRange("gapSeconds", start(FirstFlashTuning.START.gapSeconds()), 0.0, 3600.0));
        risePerTry = file.track(builder
            .comment("The chance of the first try, and what every try that was none adds to it. 0.01 = one in a hundred.")
            .defineInRange("risePerTry", start(FirstFlashTuning.START.risePerTry()), 0.0, 1.0));
        certainAt = file.track(builder
            .comment("The try with this number is certain.")
            .defineInRange("certainAt", FirstFlashTuning.START.certainAt(), 1, 10000));
        sameBlowShare = file.track(builder
            .comment("The same kind of blow as at the last try raises the chance by this share only.")
            .defineInRange("sameBlowShare", start(FirstFlashTuning.START.sameBlowShare()), 0.0, 1.0));
        opensZone = file.track(builder
            .comment("On: the first one opens the Zone like every later one.")
            .define("opensZone", FirstFlashTuning.START.opensZone()));
        builder.pop();
        builder.pop();
    }

    /** The numbers of the gauge as plain values, for {@code combat/flash/FlashModel}. Call it only while a world is running. */
    public FlashTuning gaugeTuning() {
        return new FlashTuning(
            piecesToFull.get().floatValue(),
            pieceHit.get().floatValue(),
            pieceSpecial.get().floatValue(),
            pieceDefence.get().floatValue(),
            pieceTimedHit.get().floatValue(),
            pieceShotAnswer.get().floatValue(),
            pieceChain.get().floatValue(),
            repeatShare.get().floatValue(),
            memory.get(),
            lossPerHealthShare.get().floatValue(),
            graceSeconds.get().floatValue(),
            drainSeconds.get().floatValue(),
            lockSeconds.get().floatValue(),
            afterLock.get().floatValue(),
            lockedAgainstDamage.get(),
            gaugeFactor.get().floatValue(),
            nextFlashRestSeconds.get().floatValue(),
            chainWindowSeconds.get().floatValue());
    }

    /** The numbers of the blow as plain values, for {@code combat/flash/FlashStrike}. Call it only while a world is running. */
    public StrikeTuning strikeTuning() {
        return new StrikeTuning(
            extraHits.get().floatValue(),
            enderDamageFactor.get().floatValue(),
            nearFlightBlocks.get().floatValue(),
            extraFlightBlocks.get().floatValue(),
            maxFlightBlocks.get().floatValue(),
            longRushFlightBlocks.get().floatValue(),
            heavySlideBlocks.get().floatValue(),
            longRushRecoveryTimes.get().floatValue(),
            recoverySeconds.get().floatValue(),
            wallRecoverySeconds.get().floatValue(),
            markSeconds.get().floatValue(),
            markSlower.get().floatValue(),
            markWeaker.get().floatValue(),
            markBossShare.get().floatValue());
    }

    /** The numbers of the Zone as plain values, for {@code combat/flash/ZoneModel}. Call it only while a world is running. */
    public ZoneTuning zoneTuning() {
        return new ZoneTuning(
            seriesZoneSeconds.get().floatValue(),
            defenceZoneSeconds.get().floatValue(),
            bigZoneSeconds.get().floatValue(),
            nextShare.get().floatValue(),
            newMoveShare.get().floatValue(),
            maxFlashes.get(),
            damageFactor.get().floatValue(),
            secondsLostPerBlow.get().floatValue(),
            sleepShare.get().floatValue());
    }

    /** The numbers of the first one as plain values, for {@code combat/flash/FirstFlash}. Call it only while a world is running. */
    public FirstFlashTuning stepTuning() {
        return new FirstFlashTuning(carrier.get(), risePerTry.get().floatValue(), certainAt.get(), gapSeconds.get().floatValue(),
            sameBlowShare.get().floatValue(), opensZone.get());
    }

    /** A start value as the file shows it: 0.33 and not 0.33000001311302185. */
    private static double start(float number) {
        return ConfigFile.asWritten(number);
    }
}
