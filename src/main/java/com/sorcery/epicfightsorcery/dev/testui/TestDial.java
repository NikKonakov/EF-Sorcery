package com.sorcery.epicfightsorcery.dev.testui;

import com.sorcery.epicfightsorcery.combat.hitstop.HitStopSet;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The numbers a tester sets while he plays: the tab "Config" of the test menu on F7 and {@code /sorcery test set}
 * (tabs, "for example Set, Config"). Each stands for one or more settings of the mod's config file, all of them read anew
 * whenever they are needed, so a change counts at once; it is written into the file and is still there after a restart.
 * <p>
 * No damage here: that is the balance profile's, and its turn comes later.
 * <p>
 * A new one is a value here and nothing else: the word, the row and its hint come from it.
 */
public enum TestDial {
    /** The styles rest for different times, so this one is the multiplier on all of them. */
    DODGE_REST("rest", "Dodge rest", "How long a dash and a dodge need to come back, from the next one on. All four styles change together, each keeps its own share",
        Unit.TIMES, () -> List.of(SorceryConfig.STYLE.dodgeRestTimes), 0.0, 2.0, 0.1),
    SPECIAL_COOLDOWN("cooldown", "Special cooldown", "How long until the same special may be used again. Counts for one that waits already",
        Unit.SECONDS, () -> List.copyOf(SorceryConfig.SPECIAL.cooldowns.values()), 0.0, 30.0, 1.0),
    HIT_STUN("stun", "Stun after a hit", "How long an ordinary hit holds a mob. Specials keep their own stun",
        Unit.SECONDS, () -> List.of(SorceryConfig.DIVERGENT.holdAfterHitSeconds), 0.0, 2.0, 0.1),
    HIT_BOX("hitbox", "Hit box size", "How far round the fist or the foot an ordinary hit meets somebody, in every style. F3 + B shows the boxes. Of the specials only the Lariat follows",
        Unit.TIMES, () -> List.of(SorceryConfig.STYLE.hitBoxTimes), 0.75, 1.5, 0.05),
    TRICKSTER_BESIDE("beside", "Trickster, beside", "How far beside your line of sight all four hits of the Trickster's series still meet somebody. His steps end beside him. 0 = he walks past, as before",
        Unit.BLOCKS, () -> List.of(SorceryConfig.STYLE.foldingMeetsBeside), 0.0, 1.2, 0.1),
    THROW("throw", "Throw distance", "How far the last hit of a series, the Zone and every special send an enemy",
        Unit.TIMES, SorceryConfig::throwDistances, 0.0, 2.0, 0.1),
    LARIAT("lariat", "Lariat flight", "How far the Powerhouse flies in his Lariat. Before this wind-up it was 2.3 blocks",
        Unit.BLOCKS, () -> List.of(SorceryConfig.SPECIAL.lariatBlocks), 1.0, 5.0, 0.1),
    RUN_MISS("runmiss", "Miss out of a run", "How much longer you stand open when your special out of a run meets nobody. 0 = as before: 1.4 seconds, the Trickster 0.9. Only with the new endings",
        Unit.SECONDS, () -> List.of(SorceryConfig.SPECIAL.runMissLongerSeconds), 0.0, 1.0, 0.1),
    BLOCK_ANSWER("window", "Punish, Zone time", "How long after a blocked blow a press gives the Punish or the Zone",
        Unit.SECONDS, () -> List.of(SorceryConfig.STYLE.blockAnswerSeconds), 0.0, 1.0, 0.05),
    PARRY("parry", "Parry time", "A blow that lands this soon after you press block is parried. Longer = you may press earlier. The Ricochet of an arrow has this time too",
        Unit.SECONDS, () -> List.of(SorceryConfig.GUARD.parryWindowSeconds), 0.05, 1.0, 0.05),
    PARRY_SHOTS("parryshots", "Parry time, arrows", "The same for arrows and everything thrown, without the skill key. Too early = the arm still blocks it, for stamina. 0 = no parry of arrows",
        Unit.SECONDS, () -> List.of(SorceryConfig.GUARD.shotsParryWindowSeconds), 0.0, 1.0, 0.05),
    BLOCK_ENERGY("blockenergy", "Energy for blocks", "How much cursed energy a block with the skill key takes for each point of stamina it would have cost. Lower = the energy lasts longer",
        Unit.COUNT, () -> List.of(SorceryConfig.GUARD.energyPerStamina), 1.0, 20.0, 0.5),
    DODGE_SPEED("dodgespeed", "Cursed dodge speed", "How fast a dodge to the left or right, straight or forward and aside, is with the skill key. x1 = 1.7 times as fast as the plain one. Part of the cursed dash",
        Unit.TIMES, () -> List.of(SorceryConfig.ENERGY_SKILLS.quickLegsDodgeSpeed), 0.6, 1.6, 0.1),
    RUN_WAIT("runwait", "Cursed sprint waits", "How long you hold the skill key before the cursed sprint begins. With 0 it begins at once, and a cursed dash on the run is paid on top of it",
        Unit.SECONDS, () -> List.of(SorceryConfig.ENERGY_SKILLS.cursedRunWaitSeconds), 0.0, 1.0, 0.05),
    RUN_SPEED("runspeed", "Cursed sprint speed", "How fast the cursed sprint is. x1 is 1.4 times a plain run, 1.25 times for Powerhouse.",
        Unit.TIMES, () -> List.of(SorceryConfig.ENERGY_SKILLS.cursedRunSpeed, SorceryConfig.ENERGY_SKILLS.cursedRunSpeedBraced), 0.8, 1.6, 0.1),
    RUN_WAY("runway", "Cursed sprint distance", "How far one cursed sprint takes you at most. Jumps count too. 16 blocks = about two seconds on level ground",
        Unit.BLOCKS, () -> List.of(SorceryConfig.ENERGY_SKILLS.cursedRunBlocks), 4.0, 64.0, 2.0),
    RUN_REST("runrest", "Cursed sprint rest", "How long after a cursed sprint until the next one",
        Unit.SECONDS, () -> List.of(SorceryConfig.ENERGY_SKILLS.cursedRunRestSeconds), 0.0, 20.0, 1.0),
    DEBT_PAUSE("debtpause", "Borrowed time, same enemy", "How often one enemy can add a blow to the debt of Borrowed time. 1 s = at most one a second, however often he strikes. 0 = every blow counts",
        Unit.SECONDS, () -> List.of(SorceryConfig.ENERGY_SKILLS.borrowedTimeSameEnemySeconds), 0.0, 3.0, 0.25),
    FOCUS_COMES("focuscomes", "Focus wind-up", "How long after the press of the energy key a special becomes the strengthened one. A blue aura shows it. 0 = at once. The timed hit does not wait",
        Unit.SECONDS, () -> List.of(SorceryConfig.STRENGTHENED.focusWindUpSeconds), 0.0, 1.0, 0.05),
    GLIDE_WIND_UP("glidewindup", "Zone glide, wind-up", "The Brawler's special out of a run in the Zone: how long from the press until he bursts forward. Only the stance gets longer or shorter",
        Unit.SECONDS, () -> List.of(SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_GLIDE)), 0.9, 2.0, 0.1),
    GLIDE_BLOCKS("glideblocks", "Zone glide, how far", "How far the glide takes him when nobody is in the way. It always lasts as long, so further is faster too. 10 = as before Dec 28",
        Unit.BLOCKS, () -> List.of(SorceryConfig.STRENGTHENED.glideBlocks), 5.0, 24.0, 1.0),
    GLIDE_TURNS("glideturns", "Zone glide, turning", "How fast he turns to where you look while he glides, in degrees a tick. 4 = a quarter circle in a bit more than a second. 0 = straight ahead",
        Unit.DEGREES, () -> List.of(SorceryConfig.STRENGTHENED.glideTurnsDegrees), 0.0, 20.0, 1.0),
    SHADOW_WIND_UP("shadowwindup", "Zone shadow, wind-up", "The Trickster's special out of a run in the Zone: how long from the press until he is gone. Only the stance gets longer or shorter. Longer = the enemy has more time to get ready",
        Unit.SECONDS, () -> List.of(SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_SHADOW)), 1.0, 5.0, 0.25),
    SHADOW_BLOCKS("shadowblocks", "Zone shadow, how far", "How far away an enemy may stand for the Trickster to pick him in the Zone",
        Unit.BLOCKS, () -> List.of(SorceryConfig.STRENGTHENED.zoneShadowBlocks), 4.0, 24.0, 1.0),
    ROLLER_WIND_UP("rollerwindup", "Zone roller, wind-up", "The Powerhouse's special out of a run in the Zone: how long from the press until he runs. Only the stance behind the shoulder gets longer or shorter",
        Unit.SECONDS, () -> List.of(SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_ROLLER)), 0.7, 2.5, 0.1),
    ROLLER_BLOCKS("rollerblocks", "Zone roller, how far", "How far he runs behind his shoulder and pushes everybody ahead of him. It always lasts as long, so further is faster too",
        Unit.BLOCKS, () -> List.of(SorceryConfig.STRENGTHENED.zoneRollerBlocks), 3.0, 16.0, 1.0),
    BREACH_WIND_UP("breachwindup", "Zone breach, wind-up", "The Base style's special out of a run in the Zone: how long from the press until he runs. Only the stance behind the forearms gets longer or shorter",
        Unit.SECONDS, () -> List.of(SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_BREACH)), 0.6, 2.5, 0.1),
    BREACH_BLOCKS("breachblocks", "Zone breach, how far", "How far he runs behind his forearms when nobody is in the way. It always lasts as long, so further is faster too",
        Unit.BLOCKS, () -> List.of(SorceryConfig.STRENGTHENED.zoneBreachBlocks), 3.0, 16.0, 1.0),
    LATE_COSTS("latecosts", "Late Focus costs", "How many cells more Focus costs when it is pressed after the blow has met somebody, for what follows it. In every style",
        Unit.COUNT, () -> List.of(SorceryConfig.STRENGTHENED.lateCostsCells), 0.0, 4.0, 1.0),
    SLOW_FROM("slowfrom", "Slow special from", "A special that is wound up for so long takes Focus only at its start. Shorter ones, and all in the middle of a series, take it until the blow lands",
        Unit.SECONDS, () -> List.of(SorceryConfig.STRENGTHENED.slowFromSeconds), 0.0, 3.0, 0.1),
    FOCUS_START("focusstart", "Focus at the start", "How long a slow special takes Focus once it runs. x1 = the first third of its wind-up. Never less than a quarter of a second",
        Unit.TIMES, () -> List.of(SorceryConfig.STRENGTHENED.startShare), 0.0, 3.0, 0.25),
    JUMP_LOWEST("jumplow", "Cursed jump, lowest", "How high the cursed jump goes when you let go at once. A plain jump is one and a quarter",
        Unit.BLOCKS, () -> List.of(SorceryConfig.ENERGY_SKILLS.cursedJumpLowestBlocks), 1.5, 15.0, 0.5),
    JUMP_HIGHEST("jumphigh", "Cursed jump, highest", "How high the cursed jump goes with a full charge",
        Unit.BLOCKS, () -> List.of(SorceryConfig.ENERGY_SKILLS.cursedJumpHighestBlocks), 1.5, 15.0, 0.5),
    JUMP_AHEAD("jumpahead", "Cursed jump distance", "How far ahead the cursed jump takes you by itself. x1 = one and a half blocks with a full charge, x3 = four and a half. Holding forward adds about three, sprinting about four",
        Unit.TIMES, () -> List.of(SorceryConfig.ENERGY_SKILLS.cursedJumpAhead), 0.0, 5.0, 0.5),
    JUMP_CHARGE("jumpcharge", "Cursed jump charge", "How long until the charge is full, counted from the moment you are down in the crouch. That is half a second after the press",
        Unit.SECONDS, () -> List.of(SorceryConfig.ENERGY_SKILLS.cursedJumpFullSeconds), 0.2, 3.0, 0.1),
    JUMP_PRICE("jumpprice", "Cursed jump price", "How much energy the cursed jump takes. x1 = 25 for a full charge, 10 for the shortest",
        Unit.TIMES, () -> List.of(SorceryConfig.ENERGY_SKILLS.cursedJumpPrice.points()), 0.0, 2.0, 0.1),
    PUSH_COUNT("pushes", "Air pushes, how many", "How many times you can push yourself off the air in one jump. Part of the cursed jump",
        Unit.COUNT, () -> List.of(SorceryConfig.ENERGY_SKILLS.airPushesMost), 0.0, 5.0, 1.0),
    PUSH_HEIGHT("pushhigh", "Air push height", "How much higher one push off the air takes you. A plain jump is one and a quarter",
        Unit.BLOCKS, () -> List.of(SorceryConfig.ENERGY_SKILLS.airPushBlocks), 0.4, 4.0, 0.2),
    PUSH_PRICE("pushprice", "Air push price", "How much energy one push off the air takes. x1 = 10",
        Unit.TIMES, () -> List.of(SorceryConfig.ENERGY_SKILLS.airPushPrice.points()), 0.0, 3.0, 0.25),
    AIM_BLOCKS("aimblocks", "Jump at an enemy, from", "How far away an enemy above you may stand for the cursed jump to take you to him",
        Unit.BLOCKS, () -> List.of(SorceryConfig.ENERGY_SKILLS.jumpAtEnemyBlocks), 2.0, 12.0, 0.5),
    AIM_WIDTH("aimwidth", "Jump at an enemy, aim", "How near to the crosshair he has to be. x1 = about a body's width at five blocks, to either side",
        Unit.TIMES, () -> List.of(SorceryConfig.ENERGY_SKILLS.jumpAtEnemyDegrees), 0.25, 3.0, 0.25),
    TIMED_HIT("timed", "Timed hit time", "How long after the fist touches a tap of the energy key still makes a timed hit. Step Mastery only",
        Unit.SECONDS, () -> List.of(SorceryConfig.TIMED_HIT.tapSeconds), 0.0, 0.5, 0.05),
    ZONE_SIZE("zone", "Zone size", "How far round you the Zone reaches",
        Unit.BLOCKS, () -> List.of(SorceryConfig.STYLE.zoneReach), 1.0, 6.0, 0.5),
    FLASH_FREEZE("flashfreeze", "Black Flash freeze", "How long you and the enemy stand still at a Black Flash, the first one and every further one. The row Freeze is for all other hits",
        Unit.SECONDS, () -> List.of(SorceryConfig.HIT_STOP.blackFlashSeconds()), 0.4, 2.0, 0.2),
    ZONE_REST("zonerest", "Next in the Zone", "In the Zone: how long after a Black Flash until the next one is ready, in the balance profile in use. The bolts in the corners grow meanwhile",
        Unit.SECONDS, () -> List.of(SorceryConfig.BALANCE.setting(ProfileNumber.ZONE_NEXT_FLASH)), 0.0, 6.0, 0.5),
    ZONE_LENGTH("zonelength", "Flash Zone length", "How long the Zone after a Black Flash lasts, from the next Black Flash on. x1 is 7, 10 or 14 seconds: the harder the special, the longer",
        Unit.TIMES, () -> List.of(SorceryConfig.FLASH.seriesZoneSeconds, SorceryConfig.FLASH.defenceZoneSeconds, SorceryConfig.FLASH.bigZoneSeconds), 0.4, 3.0, 0.2),
    DUMMY_BACK("dummyback", "Dummy comes back", "A dummy that can be thrown (Set, row Dummy, Flies) is back at its place once nobody has hit it for this long",
        Unit.SECONDS, () -> List.of(SorceryConfig.WORLD.dummyBackAfterSeconds), 1.0, 30.0, 1.0),
    DUMMY_SHOTS("dummyshots", "Dummy shot pace", "The dummy that shoots lets an arrow go this often",
        Unit.SECONDS, () -> List.of(SorceryConfig.WORLD.dummyShotEverySeconds), 0.5, 10.0, 0.5);

    /** Typed in place of a number, it gives back the mod's own. */
    public static final String USUAL = "usual";

    /** What the number counts. */
    private enum Unit {
        SECONDS(" s"), BLOCKS(" blocks"), DEGREES(" degrees"), COUNT(""),
        /** How many times the usual number, for settings that differ from each other. */
        TIMES("");

        private final String after;

        Unit(String after) {
            this.after = after;
        }
    }

    /** Two numbers this close are the same one: a factor comes back from the file with a rounding. */
    private static final double SAME = 1.0E-4;

    private final String word;
    private final String shownName;
    private final String effect;
    private final Unit unit;
    private final Supplier<List<ModConfigSpec.DoubleValue>> settings;
    private final double min;
    private final double max;
    private final double step;

    TestDial(String word, String shownName, String effect, Unit unit, Supplier<List<ModConfigSpec.DoubleValue>> settings, double min, double max, double step) {
        this.word = word;
        this.shownName = shownName;
        this.effect = effect;
        this.unit = unit;
        this.settings = settings;
        this.min = min;
        this.max = max;
        this.step = step;
    }

    /** What is typed after {@code /sorcery test set}. */
    public String word() {
        return this.word;
    }

    public String shownName() {
        return this.shownName;
    }

    /** What it means, in one or two sentences without the last full stop. */
    public String effect() {
        return this.effect;
    }

    public double min() {
        return this.min;
    }

    public double max() {
        return this.max;
    }

    public double step() {
        return this.step;
    }

    /** The settings behind it. */
    public List<ModConfigSpec.DoubleValue> settings() {
        return this.settings.get();
    }

    /** The number it has when nobody changed anything. */
    public double usual() {
        return this.unit == Unit.TIMES ? 1.0 : this.settings().getFirst().getDefault();
    }

    /** The number now. When the settings behind it differ from each other, it is that of the first one. */
    public double number() {
        for (ModConfigSpec.DoubleValue setting : this.settings()) {
            if (this.unit != Unit.TIMES || setting.getDefault() > 0.0) {
                return this.numberOf(setting);
            }
        }
        return this.usual();
    }

    private double numberOf(ModConfigSpec.DoubleValue setting) {
        return this.unit == Unit.TIMES ? setting.get() / setting.getDefault() : setting.get();
    }

    /** Whether every setting behind it has the number of the mod. */
    public boolean isUsual() {
        return this.settings().stream().allMatch(TestDial::isUsual);
    }

    static boolean isUsual(ModConfigSpec.DoubleValue setting) {
        return Math.abs(setting.get() - setting.getDefault()) < SAME;
    }

    /** Writes the number into all its settings and into the file. */
    public void set(double number) {
        this.put(number);
        SorceryConfig.SPEC.save();
    }

    /** The same without the file. Public for the GameTests. */
    public void put(double number) {
        double inside = Math.max(this.min, Math.min(this.max, number));
        for (ModConfigSpec.DoubleValue setting : this.settings()) {
            // Through a text of four digits, so that the file has 2.4 and not 2.4000000000000004.
            setting.set(this.unit == Unit.TIMES ? Math.round(inside * setting.getDefault() * 10000.0) / 10000.0 : inside);
        }
    }

    public void setUsual() {
        this.settings().forEach(setting -> setting.set(setting.getDefault()));
        SorceryConfig.SPEC.save();
    }

    /** All of them, the freeze at a hit and the lengths of the dash and the hit out of a run, as the mod has them. */
    public static void setAllUsual() {
        for (TestDial each : values()) {
            each.settings().forEach(setting -> setting.set(setting.getDefault()));
        }
        RunLengths.USUAL.put();
        // Writes the file.
        SorceryConfig.useHitStopSet(HitStopSet.START);
    }

    /** Whether there is anything to give back. */
    public static boolean areAllUsual() {
        for (TestDial each : values()) {
            if (!each.isUsual()) {
                return false;
            }
        }
        return RunLengths.now().filter(RunLengths.USUAL::equals).isPresent()
            && SorceryConfig.HIT_STOP.hitStopSet().filter(HitStopSet.START::equals).isPresent();
    }

    /**
     * A number of this dial as a player reads it.
     *
     * @param style whose rest is told for the rests, which differ from style to style
     */
    public String words(double number, FightingStyle style) {
        if (this == DODGE_REST) {
            return NumberText.oneDecimal((float) (number * SorceryConfig.STYLE.defense(style).dashRestSeconds())) + Unit.SECONDS.after;
        }
        String shown = this.step >= 1.0 ? String.valueOf(Math.round(number)) : this.step < 0.1 ? NumberText.twoDecimals((float) number) : NumberText.oneDecimal((float) number);
        return this.unit == Unit.TIMES ? "x" + shown : shown + this.unit.after;
    }

    /**
     * Everything that is not as the mod has it, as plain text, for the tester to hand on: first the dials in words, then every
     * changed setting of the file under its own name, also one that no dial stands for, or that is only left from an older build.
     */
    public static String changed(FightingStyle style) {
        List<String> lines = new ArrayList<>();
        SorceryConfig.HIT_STOP.hitStopSet().ifPresentOrElse(set -> {
            if (set != HitStopSet.START) {
                lines.add("Freeze: " + set.word() + " (usual " + HitStopSet.START.word() + ")");
            }
        }, () -> lines.add("Freeze: numbers of your own"));
        for (TestDial each : values()) {
            if (!each.isUsual()) {
                lines.add(each.shownName + ": " + each.words(each.number(), style) + " (usual " + each.words(each.usual(), style) + ")");
            }
        }
        List<String> settings = new ArrayList<>();
        for (ModConfigSpec.ConfigValue<?> each : SorceryConfig.all()) {
            boolean usual = each instanceof ModConfigSpec.DoubleValue number ? isUsual(number) : each.get().equals(each.getDefault());
            if (!usual) {
                settings.add(SorceryConfig.keyOf(each) + " = " + each.get() + " (usual " + each.getDefault() + ")");
            }
        }
        if (settings.isEmpty()) {
            return "Epic Fight: Sorcery: every number is as usual.";
        }
        lines.addFirst("Epic Fight: Sorcery, changed numbers");
        lines.add("");
        lines.add("In the config file:");
        lines.addAll(settings);
        return String.join("\n", lines);
    }
}
