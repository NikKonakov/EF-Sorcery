package com.sorcery.epicfightsorcery.testui;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.cemoves.CeGuard;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.defense.PerfectDodges;
import com.sorcery.epicfightsorcery.defense.SideDodges;
import com.sorcery.epicfightsorcery.defense.ZoneAtOnce;
import com.sorcery.epicfightsorcery.energy.AirPushes;
import com.sorcery.epicfightsorcery.energy.CursedJumpFall;
import com.sorcery.epicfightsorcery.energy.JumpAtEnemy;
import com.sorcery.epicfightsorcery.energy.CursedRun;
import com.sorcery.epicfightsorcery.energy.EnergySkill;
import com.sorcery.epicfightsorcery.energy.QuickLegs;
import com.sorcery.epicfightsorcery.energy.Rebound;
import com.sorcery.epicfightsorcery.energy.Rubble;
import com.sorcery.epicfightsorcery.energy.StartedSkills;
import com.sorcery.epicfightsorcery.fist.RamFromAfar;
import com.sorcery.epicfightsorcery.fist.RunAim;
import com.sorcery.epicfightsorcery.flash.FlashGauge;
import com.sorcery.epicfightsorcery.flash.FlashStep;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.flash.ZoneForTest;
import com.sorcery.epicfightsorcery.hint.LastWords;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.AnswerStance;
import com.sorcery.epicfightsorcery.special.BlackFlash;
import com.sorcery.epicfightsorcery.special.FlashCheck;
import com.sorcery.epicfightsorcery.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.special.KneeBlows;
import com.sorcery.epicfightsorcery.special.LatePress;
import com.sorcery.epicfightsorcery.special.LeapsGoOn;
import com.sorcery.epicfightsorcery.special.RunEndings;
import com.sorcery.epicfightsorcery.special.SeriesAnew;
import com.sorcery.epicfightsorcery.special.Strengthened;
import com.sorcery.epicfightsorcery.special.TornApart;
import com.sorcery.epicfightsorcery.special.WhenFocusCounts;
import com.sorcery.epicfightsorcery.special.ZoneForm;
import com.sorcery.epicfightsorcery.special.ZoneGlide;
import com.sorcery.epicfightsorcery.special.ZoneShadow;
import com.sorcery.epicfightsorcery.technique.TimedHit;
import com.sorcery.epicfightsorcery.weapon.StyleWithWeapon;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;

/**
 * The switches for testing that the server keeps for a player. Each has a word after
 * {@code /sorcery test} ({@code command/TestCommand}) and a button in the test menu on F7
 * ({@code client/testui/TestTools}), and both take their words from here.
 * <p>
 * <b>A new switch is one value here and one button there</b> (everything in the
 * menu can be typed too). The feature keeps the switch itself and does not ask this
 * class. A tool of the tester starts off. A part of the game starts as every player has it, and a tester takes it away or tries it;
 * {@link #isChanged} knows the difference, and with test mode off everything is as usual again. The values travel as their place in
 * the list, so a new one goes to the end.
 */
public enum TestSwitch {

    /** The book shows the goal of every step of the style ladder (plan decision 4.8). A normal client is told the next goal only. */
    ALL_GOALS("goals", "Every goal in the book", "The book shows the goal of every step of the style",
        player -> player.getData(SorceryAttachments.SHOW_ALL_STYLE_GOALS), player -> {
            player.setData(SorceryAttachments.SHOW_ALL_STYLE_GOALS, !player.getData(SorceryAttachments.SHOW_ALL_STYLE_GOALS));
            // The book reads the flag from the player data's packet, so send that packet again.
            SorceryPlayers.syncToAll(player);
        }),
    /** Every Cursed mob the player kills says a line. */
    VOICES("voices", "The voice of every Cursed mob", "Every Cursed mob you kill says a line",
        LastWords::isAlways, LastWords::toggleAlways),
    /** The window "Enemy" says what the enemy the player fights does right now, and whether he is stunned ({@link EnemyWatch}). */
    ENEMY_STATUS("enemy", "The enemy window", "A window says whether the enemy you fight is stunned",
        player -> player.getData(SorceryAttachments.ENEMY_STATUS),
        player -> player.setData(SorceryAttachments.ENEMY_STATUS, !player.getData(SorceryAttachments.ENEMY_STATUS))),
    ENDLESS_FOCUS("focus", Endless.Meter.FOCUS, "The Focus is always full. A blow takes energy only with the energy key, as always"),
    ENDLESS_ENERGY("energy", Endless.Meter.ENERGY, "Cursed energy is always full"),
    ENDLESS_STAMINA("stamina", Endless.Meter.STAMINA, "Epic Fight's stamina is always full. A dash and a dodge still have to come back"),
    ENDLESS_HEALTH("health", Endless.Meter.HEALTH, "No blow kills you, and your health is full again at once"),
    /** The specials that prolong a combo can be used again at once, and so can the dash and the dodges ({@link RestsOffForTest}). */
    NO_COOLDOWNS("cooldowns", "No cooldowns", "Nothing has to wait: specials, dash, dodges and the skills of cursed energy are ready again at once. Stamina and energy are the row Endless",
        SpecialCooldowns::isOffForTest, SpecialCooldowns::toggleForTest),
    ENDLESS_FOOD("food", Endless.Meter.FOOD, "You never get hungry. A full stomach also heals you quickly, as always"),
    /** The Rebound, which is off in the game until a player can choose his skills ({@code energy/SkillTrials}). */
    REBOUND("rebound", EnergySkill.REBOUND, "A wall sends back whom your blow threw, for cursed energy. Off in the game until skills can be chosen"),
    /** Borrowed time, off in the game for the same reason. */
    BORROWED_TIME("borrowed", EnergySkill.BORROWED_TIME,
        "A blow that would kill you leaves you a moment to earn your life back. Off in the game until skills can be chosen"),
    // The skills of the skill key. Every Sorcerer has them but the Redirect, and a tester takes one away to feel the fight without it.
    OUTBURST("outburst", EnergySkill.OUTBURST, "With the skill key the Zone out of the block reaches further, and everybody falls"),
    THORNS("thorns", EnergySkill.THORNS, "With the skill key a blow you block or parry gives a part of itself back to whoever struck"),
    BREAK_FREE("free", EnergySkill.BREAK_FREE, "The dodge key in a stun or on the floor puts you back into the fight, for cursed energy"),
    QUICK_LEGS("legs", EnergySkill.QUICK_LEGS, "With the skill key a dash goes farther and is over sooner"),
    QUICK_DODGES("quickdodge", "Cursed dodges", "With the skill key a dodge to the left or right, straight or forward and aside, is over sooner, so you can strike back sooner",
        QuickLegs::hasQuickDodges, QuickLegs::turnDodgesForTest, QuickLegs::areDodgesTurnedForTest),
    CURSED_RUN("sprint", "Cursed sprint", "Run and hold the skill key for a moment: you are faster for sixteen blocks. Key and dodge key right after it are the cursed dash instead",
        CursedRun::isOn, CursedRun::turnForTest, CursedRun::isTurnedForTest),
    REDIRECT("redirect", EnergySkill.REDIRECT, "With the skill key a parry leads the blow into the enemy beside the attacker. An idea that is kept, off in the game"),
    TIMED_HIT("timed", "Timed hit", "On the step Mastery a tap of the energy key as the fist lands puts the energy in at once",
        player -> !TimedHit.isOffForTest(player), TimedHit::toggleForTest, TimedHit::isOffForTest),
    BLACK_FLASH("flash", "Black Flash", "On the step Black Flash good fighting fills the gauge, and with a full one certain specials are a Black Flash",
        player -> !FlashGauge.isOffForTest(player), FlashGauge::toggleForTest, FlashGauge::isOffForTest),
    ENDLESS_FLASH("gauge", Endless.Meter.BLACK_FLASH, "The gauge of Black Flash is always full, so with Focus every special that can be one is one. On the step Black Flash, in battle mode"),
    STRENGTHENED("strengthened", "Strengthened specials", "From Mastery on a special with the energy key gets a new part. Off: the late second impact, as before",
        player -> !Strengthened.isOffForTest(player), Strengthened::toggleForTest, Strengthened::isOffForTest),
    LEAPS_GO_ON("leapson", "Leaps go on", "While the energy key is on, the Trickster's next leap comes by itself. Off: the special key asks for each leap",
        player -> !LeapsGoOn.isOffForTest(player), LeapsGoOn::toggleForTest, LeapsGoOn::isOffForTest),
    LATE_PRESS("late", "Focus in a special", "Focus pressed when a special runs already still counts until its blow. Off: only a press before it",
        player -> !LatePress.isOffForTest(player), LatePress::toggleForTest, LatePress::isOffForTest),
    WHEN_FOCUS_COUNTS("kinds", "Focus by the move", "Pressed in a special: a slow move takes Focus only at its start, a quick one until its blow, and after a blow only a follow-up comes. Off: every special until its blow",
        player -> !WhenFocusCounts.isOffForTest(player), WhenFocusCounts::toggleForTest, WhenFocusCounts::isOffForTest),
    PERFECT_DODGE("perfect", "Perfect dodge", "A dash or dodge at the last moment gives back its stamina and does not have to come back",
        player -> !PerfectDodges.isOffForTest(player), PerfectDodges::toggleForTest, PerfectDodges::isOffForTest),
    ZONE("zone", "The Zone", "A Black Flash opens the Zone: harder blows, strengthened attacks for free, and the next Black Flash is soon ready",
        player -> !Zone.isOffForTest(player), Zone::toggleForTest, Zone::isOffForTest),
    ZONE_REST("zonerest", "Zone: ready by itself", "In the Zone the next Black Flash is ready after a short rest: the bolts in the corners grow back by themselves. Off: blows have to fill the gauge",
        player -> !Zone.isFilledByBlowsForTest(player), Zone::toggleRestForTest, Zone::isFilledByBlowsForTest),
    ZONE_MOVES("zonemoves", "Zone: new moves add more", "A further Black Flash lengthens the Zone: with a move that is new in it by a whole Zone of that move, with a repeated one by half. Off: always by half",
        player -> !Zone.areMovesAlikeForTest(player), Zone::toggleMovesForTest, Zone::areMovesAlikeForTest),
    SERIES_FLASH("seriesflash", "Black Flash at the end", "With a full gauge the last hit of a series is a Black Flash when you tap the energy key as the fist lands. Off: only certain specials are",
        player -> !BlackFlash.isSeriesEndOffForTest(player), BlackFlash::toggleSeriesEndForTest, BlackFlash::isSeriesEndOffForTest),
    FLASH_FOCUS("flashfocus", "Black Flash needs Focus", "A special is a Black Flash only with the energy key on and enough Focus for it. It takes nothing from the Focus. The answer out of a stance needs none. Off: a full gauge alone is enough",
        player -> !BlackFlash.comesWithoutFocusForTest(player), BlackFlash::toggleFocusForTest, BlackFlash::comesWithoutFocusForTest),
    FLASH_CHECK("flashcheck", "Feet before the flash", "In the Zone the feet of the enemy in front of you stand for a moment before a Black Flash. He can still block, dodge and strike. Off: he can walk off",
        player -> !FlashCheck.isOffForTest(player), FlashCheck::toggleForTest, FlashCheck::isOffForTest),
    FIRST_FLASH("firstflash", "First flash", "On the step Mastery the next special with Focus that can be one, or the next timed hit, is the first Black Flash",
        FlashStep::isNextForTest, FlashStep::toggleNextForTest),
    PIERCE("pierce", EnergySkill.PIERCE, "With the skill key an ordinary attack also scratches the enemies beside the one it hits"),
    RUBBLE("rubble", EnergySkill.RUBBLE, "With the skill key the special from standing tears a stone out of the ground and throws it. Not for the Trickster"),
    CURSED_JUMP("jump", EnergySkill.CURSED_JUMP, "With the skill key hold the jump key: you charge, and jump high when you let go. A tap is the plain jump"),
    RUBBLE_CHUNK("chunk", "The big chunk", "The Rubble is its strengthened form, a chunk of two by two blocks. Off: one block",
        Rubble::isChunkForTest, Rubble::toggleChunkForTest),
    RICOCHET("ricochet", EnergySkill.RICOCHET, "With the skill key a parried arrow flies into the nearest enemy"),
    ANSWER_STANCE("stance", "Answer stance", "Sneaking and with the special key Base waits for a blow, stops it and answers it. Off: the key gives what it gives without sneaking",
        player -> !AnswerStance.isOffForTest(player), AnswerStance::toggleForTest, AnswerStance::isOffForTest),
    BLOCK_ENERGY("blockpay", "Energy for the block", "With the skill key cursed energy pays for a blow you block, and stamina only for what is left. Off: stamina pays for every block",
        player -> !CeGuard.isOffForTest(player), CeGuard::toggleForTest, CeGuard::isOffForTest),
    RUN_AIM("aim", "Run hit aims", "The ordinary hit out of a run turns to the enemy in front of you, the one nearest to your crosshair. Off: it goes where you look",
        player -> !RunAim.isOffForTest(player), RunAim::toggleForTest, RunAim::isOffForTest),
    RAM_FROM_AFAR("ram", "Ram only from afar", "With an enemy nearer than two and a half blocks the Powerhouse's key gives his ordinary hit out of a run too. Off: the ram at every distance",
        player -> !RamFromAfar.isOffForTest(player), RamFromAfar::toggleForTest, RamFromAfar::isOffForTest),
    SIDE_DODGES("side", "Brawler dodges aside", "The Brawler's second dodge goes only to the side, and the one aside straight. Off: both in any direction, and the one aside a little forward too",
        player -> !SideDodges.isOffForTest(player), SideDodges::toggleForTest, SideDodges::isOffForTest),
    SHOT_FLASH("shotflash", "Black Flash at a shooter", "With Focus and a full gauge the Brawler's answer to a shot is a Black Flash: a left hook in the face. Off: the long lunge, and the gauge stays full",
        player -> !BlackFlash.isShotOffForTest(player), BlackFlash::toggleShotForTest, BlackFlash::isShotOffForTest),
    WEAPON_STYLES("weapons", "Weapon styles", "With a weapon of his style a Sorcerer has the series and the stance of that style. Off in the game: every weapon fights as Epic Fight has it",
        StyleWithWeapon::isOnForTest, StyleWithWeapon::toggleForTest),
    KNEE_BLOWS("knee", "Knee and three blows", "With Focus three quick blows follow the Brawler's knee and keep the enemy there. Off: light blows do not break him off until the series is over",
        player -> !KneeBlows.isOffForTest(player), KneeBlows::toggleForTest, KneeBlows::isOffForTest),
    SOFT_LANDING("softlanding", "Soft landing", "The height of your own cursed jump does not hurt when you come down. A fall to a lower place still does. Off: it hurts as any fall",
        CursedJumpFall::isOn, CursedJumpFall::turnForTest, CursedJumpFall::isTurnedForTest),
    ZONE_GLIDE("glide", "Zone glide", "In the Zone, without Focus, the Brawler's special out of a run is a stance and a long glide, and its blow is the next Black Flash when that is ready. With Focus, or off: the slide or the vanishing sprint, as outside the Zone",
        player -> !ZoneGlide.isOffForTest(player), ZoneGlide::toggleForTest, ZoneGlide::isOffForTest),
    ZONE_WAITS("glidezone", "Zone waits in the stance", "While the Brawler or the Trickster charges for his special of the Zone, that loses no time. A stance that is broken off gives nothing. Off: the time runs",
        player -> !ZoneForm.doesTheClockRunForTest(player), ZoneForm::toggleClockForTest, ZoneForm::doesTheClockRunForTest),
    RUN_ENDINGS("endings", "New endings of the run", "After a special out of a run he catches himself low and stands up once, and a miss leaves him open longer. Off: the somersault, the hop and the roll of before, with their shorter miss",
        player -> !RunEndings.areAsBeforeForTest(player), RunEndings::toggleForTest, RunEndings::areAsBeforeForTest),
    AIR_PUSHES("airpushes", "Air pushes", "In the air, after a jump of your own, the jump key with the skill key pushes you off the air, after a cursed jump the jump key alone: once with each leg. A blow that hurts takes them. Off: one jump is one jump",
        AirPushes::isOn, AirPushes::turnForTest, AirPushes::isTurnedForTest),
    PUSH_STOPS_FALL("pushfall", "Push stops a fall", "On: a push off the air takes away the fall before it. Off, as in the game: the blocks below the place you jumped from still hurt",
        CursedJumpFall::isStoppedByAPush, CursedJumpFall::turnPushForTest, CursedJumpFall::isPushTurnedForTest),
    JUMP_AT_ENEMY("jumpatenemy", "Jump at an enemy", "With an enemy above you at the crosshair the cursed jump takes you to him, and you strike once. Off: it only takes you up",
        JumpAtEnemy::isOn, JumpAtEnemy::turnForTest, JumpAtEnemy::isTurnedForTest),
    STANCE_IN_FIGHT("fightstance", "Stance in a fight", "He gets into his stance each time you enter battle mode, also in the middle of a fight, where it gives and costs nothing. Off: in a fight only when it has Focus to give",
        player -> !FocusCharge.isStanceHiddenInAFightForTest(player), FocusCharge::toggleStanceInAFightForTest, FocusCharge::isStanceHiddenInAFightForTest),
    SERIES_ANEW("seriesanew", "Series from the start", "After a special that goes on with your series the series begins again with its first hit. Off: the hit comes that would have come without it",
        player -> !SeriesAnew.isOffForTest(player), SeriesAnew::toggleForTest, SeriesAnew::isOffForTest),
    SECOND_HOOK("secondhook", "Black Flash with the second hook", "Focus pressed after the Brawler's Liver Blow brings the second hook, and with a full gauge that one is a Black Flash and takes the Focus. Off: it is an ordinary hook, and the gauge stays full",
        player -> !BlackFlash.isSecondHookOffForTest(player), BlackFlash::toggleSecondHookForTest, BlackFlash::isSecondHookOffForTest),
    TORN_APART("torn", "Tiny mobs are torn", "The Brawler's uppercut and Final Blow with Focus leave a tiny mob half a heart, and the kick in the air or the burst tears it apart. Off: it dies of the first blow, and nothing follows",
        player -> !TornApart.isOffForTest(player), TornApart::toggleForTest, TornApart::isOffForTest),
    /** The sweep out of the block, which the config calls "zone" too. */
    ZONE_AT_ONCE("zonenow", "Zone out of the block at once", "With the guard up the special key gives the Zone at once: no blocked blow before it and no rest "
        + "after it. With the skill key the Outburst comes the same way. Off: only right after a blocked blow, and it rests",
        ZoneAtOnce::isOnForTest, ZoneAtOnce::toggleForTest),
    /** The state after a Black Flash. */
    ZONE_ENDLESS("zoneendless", "Zone without end", "You are in the Zone without a Black Flash, it does not end, and the next Black Flash is always "
        + "ready. A special still needs Focus to be one, but for the moves of the Zone. Off: a Black Flash opens it, and it runs out",
        ZoneForTest::isOn, ZoneForTest::toggle),
    ZONE_SHADOW("shadow", "Zone shadow", "In the Zone, without Focus, the Trickster's special out of a run picks one enemy, charges in a low stance, is gone and strikes right in front of him: the next Black Flash when that is ready. With Focus, or off: the leap, as outside the Zone",
        player -> !ZoneShadow.isOffForTest(player), ZoneShadow::toggleForTest, ZoneShadow::isOffForTest),
        + "ready. A special still needs Focus to be one. Off: a Black Flash opens it, and it runs out",
        ZoneForTest::isOn, ZoneForTest::toggle),
    STARTED_GO_ON("goeson", "Started skills go on", "The skill key only starts a skill: the sprint runs its way, the jump waits for the jump key alone, and one press feeds the block until it comes down. Off: the key has to be held all the while",
        StartedSkills::isOn, StartedSkills::turnForTest, StartedSkills::isTurnedForTest),
    REBOUND_OFF_WALL("offwall", "Rebound: off the wall", "The wall holds an enemy for a moment, then he flies straight away from it, and no wall sends him back again before he has stood for a second. Off: back the way he came, at once. Needs the Rebound",
        Rebound::isOffTheWall, Rebound::turnForTest, Rebound::isTurnedForTest);

    /** The meters that never run out, in the order a player reads them. */
    public static final List<TestSwitch> ENDLESS = List.of(ENDLESS_FOCUS, ENDLESS_ENERGY, ENDLESS_STAMINA, ENDLESS_HEALTH, ENDLESS_FOOD, ENDLESS_FLASH);

    private final String word;
    private final String shownName;
    private final String effect;
    private final Predicate<ServerPlayer> state;
    private final Consumer<ServerPlayer> toggle;
    private final Predicate<ServerPlayer> changed;

    TestSwitch(String word, String shownName, String effect, Predicate<ServerPlayer> state, Consumer<ServerPlayer> toggle, Predicate<ServerPlayer> changed) {
        this.word = word;
        this.shownName = shownName;
        this.effect = effect;
        this.state = state;
        this.toggle = toggle;
        this.changed = changed;
    }

    /** A tool of the tester: off for everybody else. */
    TestSwitch(String word, String shownName, String effect, Predicate<ServerPlayer> state, Consumer<ServerPlayer> toggle) {
        this(word, shownName, effect, state, toggle, state);
    }

    TestSwitch(String word, EnergySkill skill, String effect) {
        this(word, skill.shownName(), effect, skill::isOnFor, skill::turn, skill::isTurned);
    }

    TestSwitch(String word, Endless.Meter meter, String effect) {
        this(word, meter.shownName(), effect, player -> Endless.isOn(player, meter), player -> Endless.toggle(player, meter));
    }

    /** What is typed after {@code /sorcery test}. */
    public String word() {
        return this.word;
    }

    /** What it is, as the start of the sentence "... is on". */
    public String shownName() {
        return this.shownName;
    }

    /** What it does while it is on, in one sentence without a full stop. */
    public String effect() {
        return this.effect;
    }

    public boolean isOn(ServerPlayer player) {
        return this.state.test(player);
    }

    /** Whether it is not as an ordinary player of this server has it. */
    public boolean isChanged(ServerPlayer player) {
        return this.changed.test(player);
    }

    /** Switches it for this player. @return whether it is on now */
    public boolean flip(ServerPlayer player) {
        this.toggle.accept(player);
        return this.isOn(player);
    }

    /** All switches of a player in one number, one bit for each: the client lights its buttons by it. */
    static long allOf(ServerPlayer player) {
        long bits = 0L;
        for (TestSwitch each : values()) {
            if (each.isOn(player)) {
                bits |= each.bit();
            }
        }
        return bits;
    }

    /** The switches of a player that are not as usual, one bit for each: the client shows by it that something is switched. */
    static long changedOf(ServerPlayer player) {
        long bits = 0;
        for (TestSwitch each : values()) {
            if (each.isChanged(player)) {
                bits |= each.bit();
            }
        }
        return bits;
    }

    /** Whether it is not as usual in what the server sent last. */
    public boolean isChangedIn(TestPanel.Snapshot snapshot) {
        return (snapshot.changed() & this.bit()) != 0;
    }

    /** Whether it is on in what the server sent last. */
    public boolean isOnIn(TestPanel.Snapshot snapshot) {
        return (snapshot.switches() & this.bit()) != 0;
    }

    /** There are more than 32 of them, so an int is too small. */
    private long bit() {
        if (this.ordinal() >= Long.SIZE) {
            // One number carries a bit for each switch. A further one would silently share the bit of the first.
            throw new IllegalStateException("There are more test switches than one number has bits: " + this);
        }
        return 1L << this.ordinal();
    }
}
