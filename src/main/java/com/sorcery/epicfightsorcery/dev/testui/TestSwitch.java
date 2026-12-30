package com.sorcery.epicfightsorcery.dev.testui;

import com.sorcery.epicfightsorcery.combat.defense.PerfectDodges;
import com.sorcery.epicfightsorcery.combat.defense.ZoneAtOnce;
import com.sorcery.epicfightsorcery.combat.divergent.TimedHit;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashStep;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.flash.ZoneForTest;
import com.sorcery.epicfightsorcery.combat.guard.CeGuard;
import com.sorcery.epicfightsorcery.combat.special.AnswerStance;
import com.sorcery.epicfightsorcery.combat.special.BlackFlash;
import com.sorcery.epicfightsorcery.combat.special.FlashCheck;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.Strengthened;
import com.sorcery.epicfightsorcery.combat.special.ZoneForm;
import com.sorcery.epicfightsorcery.combat.weapon.StyleWithWeapon;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.skills.CursedJumpFall;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.Rebound;
import com.sorcery.epicfightsorcery.energy.skills.Rubble;
import com.sorcery.epicfightsorcery.energy.skills.StartedSkills;
import com.sorcery.epicfightsorcery.progress.hint.LastWords;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import com.sorcery.epicfightsorcery.progress.tree.SkillTreeChanges;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerPlayer;

/**
 * The switches for testing that the server keeps for a player. Each has a word after
 * {@code /sorcery test} ({@code core/command/TestCommand}) and a button in the test menu on F7
 * ({@code client/testui/TestTools}), and both take their words from here.
 * <p>
 * <b>A new switch is one value here and one button there</b> (everything in the
 * menu can be typed too). The feature keeps the switch itself and does not ask this
 * class. A tool of the tester starts off. A part of the game starts as every player has it, and a tester takes it away or tries it;
 * {@link #isChanged} knows the difference, and with test mode off everything is as usual again.
 */
public enum TestSwitch {

    /** All skills of the skill tree, more than his points allow. It writes his saved tree, so it stays when test mode goes off and is not pressed again at the next login. */
    WHOLE_TREE("tree", "Whole skill tree", "On: every skill of the skill tree that is built. Off: the tree is empty and the first reshuffle is free",
        SkillTreeChanges::hasTheWhole, SkillTreeChanges::turnTheWhole, player -> false),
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
    // A skill switched here is given or taken in spite of the skill tree ({@code energy/skills/SkillTrials}), until the switch is pressed again.
    REBOUND("rebound", EnergySkill.REBOUND, "A wall sends back whom your blow threw, for cursed energy. Without the switch it is a skill of the tree"),
    BORROWED_TIME("borrowed", EnergySkill.BORROWED_TIME,
        "A blow that would kill you leaves you a moment to earn your life back. Without the switch it is a skill of the tree"),
    OUTBURST("outburst", EnergySkill.OUTBURST, "With the skill key the Zone out of the block reaches further, and everybody falls"),
    THORNS("thorns", EnergySkill.THORNS, "With the skill key a blow you block or parry gives a part of itself back to whoever struck"),
    STORED_PULSE("pulse", EnergySkill.STORED_PULSE, "A variation of the Thorns, which have to be on: the guard keeps a part of every blow and lets all of it burst out ahead as it comes down"),
    SHOCK_SLOW("shock", EnergySkill.SHOCK_SLOW, "A variation of the Thorns, which have to be on: whoever strikes your guard walks and strikes slower for a while and is not hurt"),
    BREAK_FREE("free", EnergySkill.BREAK_FREE, "The dodge key in a stun or on the floor puts you back into the fight, for cursed energy"),
    QUICK_LEGS("legs", EnergySkill.CURSED_DASH_FORWARD, "With the skill key a dash goes farther and is over sooner"),
    QUICK_DODGES("quickdodge", EnergySkill.CURSED_SIDE_DODGES, "With the skill key a dodge to the left or right, straight or forward and aside, is over sooner, so you can strike back sooner"),
    CURSED_RUN("sprint", EnergySkill.CURSED_SPRINT, "Run and hold the skill key for a moment: you are faster for sixteen blocks. Key and dodge key right after it are the cursed dash instead"),
    REDIRECT("redirect", EnergySkill.REDIRECT, "With the skill key a parry leads the blow into the enemy beside the attacker. In the tree a variation of the Ricochet"),
    TIMED_HIT("timed", "Timed hit", "On the step Mastery a tap of the energy key as the fist lands puts the energy in at once",
        player -> !TimedHit.isOffForTest(player), TimedHit::toggleForTest, TimedHit::isOffForTest),
    BLACK_FLASH("flash", "Black Flash", "On the step Black Flash good fighting fills the gauge, and with a full one certain specials are a Black Flash",
        player -> !FlashGauge.isOffForTest(player), FlashGauge::toggleForTest, FlashGauge::isOffForTest),
    ENDLESS_FLASH("gauge", Endless.Meter.BLACK_FLASH, "The gauge of Black Flash is always full, so with Focus every special that can be one is one. On the step Black Flash, in battle mode"),
    STRENGTHENED("strengthened", "Strengthened specials", "From Mastery on a special with the energy key gets a new part. Off: the late second impact, as before",
        player -> !Strengthened.isOffForTest(player), Strengthened::toggleForTest, Strengthened::isOffForTest),
    PERFECT_DODGE("perfect", "Perfect dodge", "A dash or dodge at the last moment gives back its stamina and does not have to come back",
        player -> !PerfectDodges.isOffForTest(player), PerfectDodges::toggleForTest, PerfectDodges::isOffForTest),
    ZONE("zone", "The Zone", "A Black Flash opens the Zone: harder blows, strengthened attacks for free, and the next Black Flash is soon ready",
        player -> !Zone.isOffForTest(player), Zone::toggleForTest, Zone::isOffForTest),
    SERIES_FLASH("seriesflash", "Black Flash at the end", "With a full gauge the last hit of a series is a Black Flash when you tap the energy key as the fist lands. Off: only certain specials are",
        player -> !BlackFlash.isSeriesEndOffForTest(player), BlackFlash::toggleSeriesEndForTest, BlackFlash::isSeriesEndOffForTest),
    FLASH_CHECK("flashcheck", "Feet before the flash", "In the Zone the feet of the enemy in front of you stand for a moment before a Black Flash. He can still block, dodge and strike. Off: he can walk off",
        player -> !FlashCheck.isOffForTest(player), FlashCheck::toggleForTest, FlashCheck::isOffForTest),
    FIRST_FLASH("firstflash", "First flash", "On the step Mastery the next special with Focus that can be one, or the next timed hit, is the first Black Flash",
        FlashStep::isNextForTest, FlashStep::toggleNextForTest),
    PIERCE("pierce", EnergySkill.PIERCE, "With the skill key an ordinary attack also scratches the enemies beside the one it hits"),
    CRUSHING_TOUCH("crush", EnergySkill.CRUSHING_TOUCH, "A variation of the Pierce, which has to be on: the blow wears down a guard or a shield and goes past half of the armor"),
    PHANTOM_REACH("phantom", EnergySkill.PHANTOM_REACH, "A variation of the Pierce, which has to be on: a blow that would meet nobody meets the enemy straight ahead"),
    IMPLOSION("implosion", EnergySkill.IMPLOSION, "A variation of the Outburst, which has to be on: it pulls everybody into a heap in front of you"),
    INSTANT_PULSE("instant", EnergySkill.INSTANT_PULSE, "A variation of the Outburst, which has to be on: with the skill key the special key in the guard needs no blow before"),
    BLAST_ESCAPE("blast", EnergySkill.BLAST_ESCAPE, "A variation of breaking free, which has to be on: a wave throws the enemies round you back"),
    PHANTOM_SLIP("slip", EnergySkill.PHANTOM_SLIP, "A variation of breaking free, which has to be on: for a moment you go through bodies"),
    PHANTOM_WALL("seal", EnergySkill.PHANTOM_WALL, "A variation of Rebound, which has to be on: in the open a seal in the air sends the thrown enemy back"),
    WALL_CRUSH("wallcrush", EnergySkill.WALL_CRUSH, "A variation of Rebound, which has to be on: a wall holds the thrown enemy for two seconds and hurts him once more"),
    ANY_BLOOD_PAYS("anyblood", EnergySkill.ANY_BLOOD_PAYS, "A variation of Borrowed time, which has to be on: blasts and magic give you time too, and blows on any enemy pay"),
    DEBTORS_FURY("fury", EnergySkill.DEBTORS_FURY, "A variation of Borrowed time, which has to be on: the time runs out twice as fast, and until then you strike harder and never tire"),
    ARROW_CATCH("catch", EnergySkill.ARROW_CATCH, "A variation of Ricochet, which has to be on: a parried shot waits at your shoulder, and your next blow sends it through any guard"),
    SCATTER("scatter", EnergySkill.SCATTER, "A variation of Ricochet, which has to be on: a parried shot flies back as three needles"),
    WARDING_RING("ring", EnergySkill.WARDING_RING, "With the skill key sneak and press the special: a ring on the ground parries the first blow or shot from any side and keeps poison off you"),
    ENERGY_SURGE("surge", EnergySkill.ENERGY_SURGE, "With the skill key tap the energy key: 25 cursed energy become a cell of Focus"),
    SURGE_BACK("surgeback", EnergySkill.SURGE_BACK, "The tap of the Energy surge burns the whole Focus and gives cursed energy for it"),
    CURSED_PRESENCE("presence", EnergySkill.CURSED_PRESENCE, "Stand still with the skill key and hold the energy key: creepers near you lose their fuse, weak mobs stumble back"),
    CURSED_SHROUD("shroud", EnergySkill.CURSED_SHROUD, "Press the sneak key with the skill key on: for a moment blasts and magic do a quarter and nothing moves you"),
    CURSED_SENSE("sense", EnergySkill.CURSED_SENSE, "Tap the skill key twice: outlines of everybody near through walls, and a thorn that points to the nearest Cursed mob"),
    SURFACE_STRIDE("stride", EnergySkill.SURFACE_STRIDE, "Sprint over water with the skill key on: it carries you, and lava for one hop"),
    WALL_VAULT("vault", EnergySkill.WALL_VAULT, "In the air beside a wall press the jump key with the skill key on: a kick off it, over an enemy too. Your first blow then throws one down"),
    SKY_HANG("hang", EnergySkill.SKY_HANG, "Strike in the air with the skill key on: you and an enemy in the air do not fall for half a second, three times"),
    HEAVY_GROUND("mire", EnergySkill.HEAVY_GROUND, "Land from more than a block and a half with the skill key on: enemies on that ground walk half as fast and cannot jump"),
    LIVING_BOMB("bomb", EnergySkill.LIVING_BOMB, "Throw an enemy with a blow that gives a second impact, the skill key on: everybody round him staggers when it comes"),
    AFTERIMAGE_FEINT("feint", EnergySkill.AFTERIMAGE_FEINT, "Dodge back with the skill key on: your image stays, mobs go for it, and whoever strikes it staggers"),
    AIR_MASTER("airmaster", EnergySkill.AIR_MASTER, "A third push off the air in one jump, and each takes you farther ahead"),
    RISK_VOW("vow", EnergySkill.RISK_VOW, "With little health your skills cost half and your bare hands are faster"),
    NO_GUARD_VOW("noguard", EnergySkill.NO_GUARD_VOW, "In place of the Risk vow: you cannot block, and blows and dodges fill Black Flash, Focus and energy faster"),
    STILL_CORE("stillcore", "Still Core", "Your reserve is far deeper and Focus never leaks away. Hits fill half as much energy",
        player -> AncientVows.keeps(player, AncientVow.STILL_CORE), player -> AncientVows.turnForTest(player, AncientVow.STILL_CORE), player -> false),
    ASH_AND_BLOOD("ash", "Ash and Blood", "Without energy your health pays for a skill, which makes your skills stronger for a moment. Food does not heal in a fight",
        player -> AncientVows.keeps(player, AncientVow.ASH_AND_BLOOD), player -> AncientVows.turnForTest(player, AncientVow.ASH_AND_BLOOD), player -> false),
    WEIGHTLESSNESS("weightless", "Weightless", "No fall damage, two free pushes off the air and stronger blows there. On the ground you fly farther and blocks cost more",
        player -> AncientVows.keeps(player, AncientVow.WEIGHTLESSNESS), player -> AncientVows.turnForTest(player, AncientVow.WEIGHTLESSNESS), player -> false),
    BLIND_SIGHT("blindsight", "Blind Sight", "You see near enemies move through walls, have longer to parry, and your counters hit harder. You see 20 blocks far and throw no Rubble",
        player -> AncientVows.keeps(player, AncientVow.BLIND_SIGHT), player -> AncientVows.turnForTest(player, AncientVow.BLIND_SIGHT), player -> false),
    OVERTIME("overtime", "Overtime", "You start a fight weak and get stronger after 15 seconds against one enemy, after 45 against several. Among three your skills cost more",
        player -> AncientVows.keeps(player, AncientVow.OVERTIME), player -> AncientVows.turnForTest(player, AncientVow.OVERTIME), player -> false),
    CRUSHING_TIDE("tide", "Crushing Tide", "You fight in water as on land, and a blow with Focus goes through a guard. Shorter dodges, no Cursed Sprint",
        player -> AncientVows.keeps(player, AncientVow.CRUSHING_TIDE), player -> AncientVows.turnForTest(player, AncientVow.CRUSHING_TIDE), player -> false),
    RUBBLE("rubble", EnergySkill.RUBBLE, "With the skill key the special from standing tears a stone out of the ground and throws it. Not for the Trickster"),
    CURSED_JUMP("jump", EnergySkill.CURSED_JUMP, "With the skill key hold the jump key: you charge, and jump high when you let go. A tap is the plain jump"),
    RUBBLE_CHUNK("chunk", EnergySkill.RUBBLE_CHUNK, "The Rubble is its strengthened form, a chunk of two by two blocks. Off: one block"),
    RICOCHET("ricochet", EnergySkill.RICOCHET, "With the skill key a parried arrow flies into the nearest enemy"),
    ANSWER_STANCE("stance", "Answer stance", "Sneaking and with the special key Base waits for a blow, stops it and answers it. Off: the key gives what it gives without sneaking",
        player -> !AnswerStance.isOffForTest(player), AnswerStance::toggleForTest, AnswerStance::isOffForTest),
    BLOCK_ENERGY("blockpay", "Energy for the block", "With the skill key cursed energy pays for a blow you block, and stamina only for what is left. Off: stamina pays for every block",
        player -> !CeGuard.isOffForTest(player), CeGuard::toggleForTest, CeGuard::isOffForTest),
    WEAPON_STYLES("weapons", "Weapon styles", "With a weapon of his style a Sorcerer has the series and the stance of that style. Off in the game: every weapon fights as Epic Fight has it",
        StyleWithWeapon::isOnForTest, StyleWithWeapon::toggleForTest),
    SOFT_LANDING("softlanding", "Soft landing", "The height of your own cursed jump does not hurt when you come down. A fall to a lower place still does. Off: it hurts as any fall",
        CursedJumpFall::isOn, CursedJumpFall::turnForTest, CursedJumpFall::isTurnedForTest),
    ZONE_SPECIALS("glide", "Zone specials", "In the Zone, without Focus, the special out of a run is another one in every style, and its blow is the next Black Flash when that is ready. "
        + "Base: a run behind the forearms, which stop blows and shots from the front, and a fist. Brawler: a stance and a long glide. Trickster: he picks one enemy, is gone and strikes in front of him. Powerhouse: he pushes all he meets ahead of him and throws them with both fists. "
        + "With Focus, or off: the special of everywhere",
        player -> !ZoneForm.isOffForTest(player), ZoneForm::toggleForTest, ZoneForm::isOffForTest),
    ZONE_WAITS("glidezone", "Zone waits in the stance", "While he charges for his Zone special, that loses no time. A stance that is broken off gives nothing. Off: the time runs",
        player -> !ZoneForm.doesTheClockRunForTest(player), ZoneForm::toggleClockForTest, ZoneForm::doesTheClockRunForTest),
    AIR_PUSHES("airpushes", EnergySkill.AIR_PUSHES, "In the air, after a jump of your own, the jump key with the skill key pushes you off the air, after a cursed jump the jump key alone: once with each leg. A blow that hurts takes them. Off: one jump is one jump"),
    PUSH_STOPS_FALL("pushfall", "Push stops a fall", "On: a push off the air takes away the fall before it. Off, as in the game: the blocks below the place you jumped from still hurt",
        CursedJumpFall::isStoppedByAPush, CursedJumpFall::turnPushForTest, CursedJumpFall::isPushTurnedForTest),
    JUMP_AT_ENEMY("jumpatenemy", EnergySkill.JUMP_AT_ENEMY, "With an enemy above you at the crosshair the cursed jump takes you to him, and you strike once. Off: it only takes you up"),
    STANCE_IN_FIGHT("fightstance", "Stance in a fight", "He gets into his stance each time you enter battle mode, also in the middle of a fight, where it gives and costs nothing. Off: in a fight only when it has Focus to give",
        player -> !FocusCharge.isStanceHiddenInAFightForTest(player), FocusCharge::toggleStanceInAFightForTest, FocusCharge::isStanceHiddenInAFightForTest),
    /** The sweep out of the block, which the config calls "zone" too. */
    ZONE_AT_ONCE("zonenow", "Zone out of the block at once", "With the guard up the special key gives the Zone at once: no blocked blow before it and no rest "
        + "after it. With the skill key the Outburst comes the same way. Off: only right after a blocked blow, and it rests",
        ZoneAtOnce::isOnForTest, ZoneAtOnce::toggleForTest),
    /** The state after a Black Flash. */
    ZONE_ENDLESS("zoneendless", "Zone without end", "You are in the Zone without a Black Flash, it does not end, and the next Black Flash is always "
        + "ready. A special still needs Focus to be one, but for the Zone specials. Off: a Black Flash opens it, and it runs out",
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

    /** The switches that are on for a player: the client lights its buttons by it. */
    static Set<TestSwitch> allOf(ServerPlayer player) {
        return those(each -> each.isOn(player));
    }

    /** The switches of a player that are not as usual: the client shows by it that something is switched. */
    static Set<TestSwitch> changedOf(ServerPlayer player) {
        return those(each -> each.isChanged(player));
    }

    private static Set<TestSwitch> those(Predicate<TestSwitch> wanted) {
        return Arrays.stream(values()).filter(wanted).collect(Collectors.toCollection(() -> EnumSet.noneOf(TestSwitch.class)));
    }

    /** Whether it is not as usual in what the server sent last. */
    public boolean isChangedIn(TestPanel.Snapshot snapshot) {
        return snapshot.changed().contains(this);
    }

    /** Whether it is on in what the server sent last. */
    public boolean isOnIn(TestPanel.Snapshot snapshot) {
        return snapshot.switches().contains(this);
    }
}
