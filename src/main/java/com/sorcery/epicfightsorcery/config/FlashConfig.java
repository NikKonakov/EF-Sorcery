package com.sorcery.epicfightsorcery.config;

import com.sorcery.epicfightsorcery.flash.FlashTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Black Flash: the gauge that good fighting fills. Section {@code blackFlash}.
 * Read the numbers through {@link #gaugeTuning}, only while a world is running.
 * <p>
 * A number that nothing in the game feeds yet has no line here: it keeps the start value of {@link FlashTuning#START} until
 * its part is built (the pieces of a timed hit and of the answer to a shot, the factor of the Zone).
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

    FlashConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("Black Flash. All numbers are plain start values; the balance stage replaces them.").push("blackFlash");
        builder.comment("The gauge of Black Flash: bare-hand blows that land fill it, a blow he takes lowers it, and a full gauge is locked for a while.",
            "It counts from the step Mastery on, in Epic Fight's battle mode, and is empty again when he leaves that mode or dies.").push("gauge");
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
        builder.pop();
        builder.pop();
    }

    /** The numbers of the gauge as plain values, for {@code flash/FlashModel}. Call it only while a world is running. */
    public FlashTuning gaugeTuning() {
        FlashTuning start = FlashTuning.START;
        return new FlashTuning(
            piecesToFull.get().floatValue(),
            pieceHit.get().floatValue(),
            pieceSpecial.get().floatValue(),
            pieceDefence.get().floatValue(),
            start.pieceTimedHit(),
            start.pieceShotAnswer(),
            pieceChain.get().floatValue(),
            repeatShare.get().floatValue(),
            memory.get(),
            lossPerHealthShare.get().floatValue(),
            graceSeconds.get().floatValue(),
            drainSeconds.get().floatValue(),
            lockSeconds.get().floatValue(),
            afterLock.get().floatValue(),
            lockedAgainstDamage.get(),
            start.zoneFactor(),
            chainWindowSeconds.get().floatValue());
    }

    /** A start value as the file shows it: 0.33 and not 0.33000001311302185. */
    private static double start(float number) {
        return ConfigFile.asWritten(number);
    }
}
