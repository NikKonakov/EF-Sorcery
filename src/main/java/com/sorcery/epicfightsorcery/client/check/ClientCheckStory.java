package com.sorcery.epicfightsorcery.client.check;

import com.mojang.blaze3d.platform.InputConstants;
import com.sorcery.epicfightsorcery.client.SkillKeyClient;
import com.sorcery.epicfightsorcery.client.book.BookKeys;
import com.sorcery.epicfightsorcery.client.book.SorceryBookScreen;
import com.sorcery.epicfightsorcery.client.charge.ChargeKey;
import com.sorcery.epicfightsorcery.client.fx.Afterimage;
import com.sorcery.epicfightsorcery.client.fx.BlackFlashView;
import com.sorcery.epicfightsorcery.client.fx.QuickLegsLook;
import com.sorcery.epicfightsorcery.client.fx.SpendingFlash;
import com.sorcery.epicfightsorcery.client.fx.TornMob;
import com.sorcery.epicfightsorcery.client.testui.TestUiClient;
import com.sorcery.epicfightsorcery.client.ui.ArrangeScreen;
import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiKeys;
import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.combat.defense.DefenseStep;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.combat.special.ZoneBreachRules;
import com.sorcery.epicfightsorcery.combat.special.ZoneGlideRules;
import com.sorcery.epicfightsorcery.combat.special.ZoneRollerRules;
import com.sorcery.epicfightsorcery.combat.special.ZoneShadowRules;
import com.sorcery.epicfightsorcery.combat.weapon.WeaponKind;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import com.sorcery.epicfightsorcery.energy.skills.CursedRun;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryWeaponHits;
import com.sorcery.epicfightsorcery.world.entity.RubbleStone;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.StreamSupport;
import javax.annotation.Nullable;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * What {@link ClientCheck} does: a flat world, a Sorcerer, a blow and a special with Focus in every style, a Black Flash, the signs at the
 * edge of the screen, every tab of the test menu and every page of the book, and the series of each style with its weapons. A new thing that is drawn gets its lines here.
 * <p>
 * The keys are pressed as a player presses them, and the enemy is one that stands still, so the pictures of two runs can be compared.
 */
final class ClientCheckStory {

    private static final String WORLD = "client-check";
    private static final int SECOND = 20;
    /** A flat world has its grass here. */
    private static final String FEET = "0.5 -60 0.5";
    /** In reach of every first hit. He does not walk and lives through everything. */
    private static final String ENEMY = "summon epicfight_sorcery:cursed_husk 0.5 -60 %s {NoAI:1b,Rotation:[180f,0f],PersistenceRequired:1b,"
        + "attributes:[{id:\"minecraft:generic.max_health\",base:500}],Health:500f}";
    /** He can be thrown. He appears far away and loses his will there, before he is set in front of the fighter: a mob without the switch NoAI would strike him first. */
    private static final String FREE_ENEMY = "summon epicfight_sorcery:cursed_husk 0.5 -60 %s {Rotation:[180f,0f],PersistenceRequired:1b,"
        + "attributes:[{id:\"minecraft:generic.max_health\",base:500},{id:\"minecraft:generic.movement_speed\",base:0}],Health:500f}";
    /** With at most four health. The number is that of a slime with an edge of one block. */
    private static final String TINY = "summon minecraft:%s 0.5 -60 %s {NoAI:1b,Rotation:[180f,0f],PersistenceRequired:1b,Size:1}";
    /** Blocks from the fighter at which a thrown one is in the air. */
    private static final double FLIES = 4.0;
    /** The enemy here never strikes by himself. */
    private static final String HE_STRIKES = "damage @s 2 minecraft:mob_attack by @e[type=epicfight_sorcery:cursed_husk,limit=1]";
    private static final float LOOKS_DOWN = 5.0F;
    /** Blocks a tick. A walk is about 0.1. */
    private static final double STANDS_STILL = 0.03;
    private static final double NEAR = 2.1;
    /** He walks while he holds the key for the special, and would stand in the enemy otherwise. */
    private static final double A_WALK_AWAY = 4.9;
    private static final double A_RUN_AWAY = 9.5;
    /** Then the special key gives what it gives on the run, and the slot shows it. */
    private static final int UNTIL_HE_RUNS = SpecialRules.SPRINT_TICKS + 3;
    /** The run before the stance and most of the way that he glides. */
    private static final double A_GLIDE_AWAY = 14.5;
    /** Room for the run-in and for his way with three images on it. */
    private static final double A_SHADOW_AWAY = 13.0;
    /** The run before the stance, and somebody whom he meets half on his way. */
    private static final double A_ROLLER_AWAY = 8.9;
    /** The same, and nearly all of his way. */
    private static final double A_BREACH_AWAY = 12.4;
    /** The Trickster comes down where he looks, and with a level view that is so far away. */
    private static final double A_LEAP_AWAY = 6.5;
    /** Nearer than this the Powerhouse jumps onto a head with Focus. */
    private static final double A_LARIAT_AWAY = 3.9;
    /** The last enemy, and the slimes that a flat world is made with: they come after him and have killed him once. */
    private static final String CLEAR = "kill @e[type=!minecraft:player]";
    /** The attack key held for so long is the special. */
    private static final int LONG_PRESS = 14;
    /** Seconds in the clip of the three blows after the knee at which one of them has just landed. */
    private static final List<Float> KNEE_BLOWS_AT = List.of(0.22F, 0.52F, 0.80F);
    private static final int BOOK_TABS = 4;
    /** On the page of the skill tree, from the corner of its button "Confirm": the first skill of Attack and of Mobility. */
    private static final List<Integer> TREE_DRAFT_X = List.of(-158, 22);
    private static final int TREE_FIRST_ROW_UP = 135;
    /** Counted among the buttons of the book: after the tabs come the views of the Style page. */
    private static final int STYLE_TAB = 2;
    private static final List<Integer> STYLE_VIEWS = List.of(BOOK_TABS + 1, BOOK_TABS + 2);

    private static final KeyMapping ATTACK = EpicFightInputAction.ATTACK.keyMapping();
    private static final Minecraft GAME = Minecraft.getInstance();

    private final ClientCheck check;
    /** The health of the enemy when a blow began. */
    private float healthBefore;
    private float zoneBefore;
    @Nullable private SpecialFxPayload shownBefore;

    private ClientCheckStory(ClientCheck check) {
        this.check = check;
    }

    static void write(ClientCheck check) {
        ClientCheckStory story = new ClientCheckStory(check);
        story.world();
        story.stance();
        for (FightingStyle style : FightingStyle.values()) {
            story.fightsAs(style);
        }
        story.timedHit();
        story.kneeAndThreeBlows();
        story.tears();
        story.answerStance();
        story.vanishes();
        story.guards();
        story.placesOfTheCamera();
        story.skillsOfTheEnergy();
        story.blackFlash();
        story.moves();
        story.edgeOfTheScreen();
        story.testMenu();
        story.book();
        story.skillTree();
        story.movesInTheBook();
        story.weapons();
    }

    private void world() {
        check.until("the first screen", 60 * SECOND, () -> GAME.screen != null);
        check.pause(SECOND);
        check.picture("first-screen");
        check.run("a new flat world", () -> {
            GAME.options.pauseOnLostFocus = false;
            GAME.options.renderDistance().set(4);
            GAME.options.guiScale().set(2);
            GAME.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            GAME.getTutorial().setStep(TutorialSteps.NONE);
            // They would lie over the fight.
            HudPositions.setHidden(HudSpots.PANEL, true);
            HudPositions.setHidden(HudSpots.LOG, true);
            GAME.createWorldOpenFlows().createFreshLevel(WORLD,
                new LevelSettings(WORLD, GameType.SURVIVAL, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(0L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                GAME.screen);
        });
        check.until("the world", 120 * SECOND, () -> GAME.player != null && GAME.level != null && GAME.screen == null);
        for (String rule : List.of("sendCommandFeedback", "naturalRegeneration", "doMobLoot", "doMobSpawning", "doDaylightCycle", "doWeatherCycle")) {
            check.command("gamerule " + rule + " false");
        }
        check.command("time set noon");
        stands(0);
        check.command("sorcery path sorcerer");
        check.command("sorcery stage mastery");
        check.command("sorcery test tree");
        for (String endless : List.of("focus", "energy", "stamina", "cooldowns")) {
            check.command("sorcery test " + endless);
        }
        check.command("sorcery test camera");
        check.pause(3 * SECOND);
    }

    private void stance() {
        check.run("battle mode", () -> {
            LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
            if (patch != null && patch.isEpicFightMode()) {
                patch.toVanillaMode(true);
            }
        });
        check.pause(SECOND);
        check.tap(EpicFightInputAction.SWITCH_MODE.keyMapping());
        check.pause(SECOND);
        check.pictures("stance");
        check.until("battle mode", SECOND, () -> {
            LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
            return patch != null && patch.isEpicFightMode();
        });
        check.pause(3 * SECOND);
    }

    private void fightsAs(FightingStyle style) {
        String name = style.commandWord();
        check.command("sorcery style " + name);
        check.until("he fights as " + name, SECOND, () -> SorceryPlayers.view(GAME.player).fightingStyle() == style);
        meets();
        check.pictures(name + "-stands");
        check.hold(ChargeKey.CHARGE);
        check.pause(SECOND / 2);
        check.pictures(name + "-focus-in-the-fists");
        blow(name + "-blow-with-focus");
        check.letGo(ChargeKey.CHARGE);
        meets();
        blow(name + "-blow");
        for (KeyMapping way : List.of(GAME.options.keyUp, GAME.options.keyLeft, GAME.options.keyShift)) {
            meets(way == GAME.options.keyUp ? A_WALK_AWAY : NEAR);
            check.hold(ChargeKey.CHARGE);
            specialOnAWay(name + "-special-" + way.getName().replace("key.", ""), way);
            check.letGo(ChargeKey.CHARGE);
        }
        outOfARun(name + "-special-run");
        outOfAJump(name + "-special-air", style == FightingStyle.FOLDING ? A_LEAP_AWAY : NEAR);
        if (style == FightingStyle.BRACED) {
            outOfAJump(name + "-lariat", A_LARIAT_AWAY);
        }
        meets();
        check.hold(ChargeKey.CHARGE);
        special(name + "-special", 4 * SECOND);
        check.letGo(ChargeKey.CHARGE);
        check.pause(3 * SECOND);
    }

    private void blow(String name) {
        check.run("remembers his health", this::remember);
        check.tap(ATTACK);
        check.until("the hit of " + name, 3 * SECOND, this::isStruck);
        burst(name);
        check.pause(SECOND);
    }

    /** Most effects are at their strongest between the first and the fifth tick. */
    private void burst(String name) {
        check.picture(name + "-0");
        check.pause(1);
        check.pictures(name + "-1");
        check.pause(2);
        check.picture(name + "-2");
    }

    /** With a key for the way the special is another one. Some of them go past the enemy who stands so near, so none has to hit. */
    private void specialOnAWay(String name, KeyMapping way) {
        check.run("remembers his health", this::remember);
        check.hold(way);
        check.pause(2);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
        check.letGo(way);
        aSpecialComes(name);
        check.waits(2 * SECOND, this::isStruck);
        burst(name);
        check.pause(SECOND);
    }

    /** He starts far away, so that he runs when the special begins. */
    private void outOfARun(String name) {
        meets(A_RUN_AWAY);
        check.hold(ChargeKey.CHARGE);
        check.hold(GAME.options.keyUp);
        check.hold(GAME.options.keySprint);
        check.pause(6);
        check.letGo(GAME.options.keySprint);
        specialOnAWay(name, GAME.options.keyUp);
        check.letGo(ChargeKey.CHARGE);
        check.pause(SECOND);
    }

    private void outOfAJump(String name, double where) {
        meets(where);
        check.hold(ChargeKey.CHARGE);
        check.run("remembers his health", this::remember);
        check.tap(GAME.options.keyJump);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
        aSpecialComes(name);
        check.waits(2 * SECOND, this::isStruck);
        burst(name);
        check.letGo(ChargeKey.CHARGE);
        check.pause(2 * SECOND);
    }

    /** For one that need not hit: the keys have given a special at all. The server is in this game too. */
    private void aSpecialComes(String name) {
        check.until("a special comes: " + name, SECOND,
            () -> SpecialMoves.moveRunning(GAME.getSingleplayerServer().getPlayerList().getPlayer(GAME.player.getUUID())).isPresent());
    }

    /** The energy key right after an ordinary blow has landed. */
    private void timedHit() {
        check.command("sorcery style " + FightingStyle.DIVERGENT.commandWord());
        meets();
        check.run("remembers his health", this::remember);
        check.tap(ATTACK);
        check.until("the hit of timed-hit", 3 * SECOND, this::isStruck);
        check.tap(ChargeKey.CHARGE);
        burst("timed-hit");
        check.pause(2 * SECOND);
    }

    /** Out of the Brawler's series: the knee with Focus, and the three blows that follow it at the same enemy. */
    private void kneeAndThreeBlows() {
        check.command("sorcery style " + FightingStyle.STEP_IN.commandWord());
        meets();
        check.run("remembers his health", this::remember);
        check.tap(ATTACK);
        check.until("the first hit of the series", 3 * SECOND, this::isStruck);
        check.hold(ChargeKey.CHARGE);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
        for (int blow = 1; blow <= KNEE_BLOWS_AT.size(); blow++) {
            float at = KNEE_BLOWS_AT.get(blow - 1);
            check.until("blow " + blow + " after the knee", 2 * SECOND, () -> isAt(SorcerySpecials.KNEE_BLOWS, at));
            check.pictures("knee-blow-" + blow);
        }
        check.letGo(ChargeKey.CHARGE);
        check.pause(2 * SECOND);
    }

    /** Tiny mobs that the Brawler's fist and his kick with Focus go through. What is seen lasts a second, so the ticks are slow while it does. */
    private void tears() {
        check.command("sorcery style " + FightingStyle.STEP_IN.commandWord());
        for (String mob : List.of("slime", "chicken")) {
            standsBefore(mob, NEAR);
            check.hold(ChargeKey.CHARGE);
            check.hold(ATTACK);
            check.pause(LONG_PRESS);
            check.letGo(ATTACK);
            // The wind-up is long, and nothing is to be seen of the tearing in it.
            check.pause(SECOND);
            comesApart("torn-" + mob, false);
        }
        standsBefore("slime", A_RUN_AWAY);
        // One without a will of his own cannot be thrown, and the kick comes only when he is in the air.
        check.command("data merge entity @e[type=minecraft:slime,limit=1] {NoAI:0b}");
        onTheServer("he has no will of his own", player -> player.level()
            .getEntitiesOfClass(Slime.class, player.getBoundingBox().inflate(2.0 * A_RUN_AWAY)).forEach(Slime::removeFreeWill));
        check.command("tp @e[type=minecraft:slime,limit=1] 0.5 -60 " + A_RUN_AWAY + " 180 0");
        check.pause(5);
        check.hold(ChargeKey.CHARGE);
        check.hold(GAME.options.keyUp);
        check.hold(GAME.options.keySprint);
        check.pause(12);
        check.letGo(GAME.options.keySprint);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
        check.letGo(GAME.options.keyUp);
        comesApart("torn-by-the-kick", true);
    }

    private void standsBefore(String mob, double where) {
        check.command(CLEAR);
        check.pause(2 * SECOND);
        stands(0);
        check.command(TINY.formatted(mob, where));
        check.pause(SECOND);
    }

    private void comesApart(String name, boolean foot) {
        check.command("tick rate 5");
        check.pictureOf(name + "-slit", 4 * SECOND, () -> TornMob.isSeen(foot));
        check.pictures(name + "-opens");
        check.pause(2);
        check.pictures(name + "-in-halves");
        check.pause(4);
        check.pictures(name + "-in-pieces");
        check.command("tick rate 20");
        check.letGo(ChargeKey.CHARGE);
        check.pause(2 * SECOND);
    }

    /** Base waits behind his forearms, the enemy strikes, and the three blows follow by themselves. */
    private void answerStance() {
        meets();
        check.run("remembers his health", this::remember);
        check.hold(GAME.options.keyShift);
        check.pause(2);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
        check.letGo(GAME.options.keyShift);
        check.pictures("answer-stance-waits");
        check.command(HE_STRIKES);
        check.pause(2);
        check.pictures("answer-stance-catches");
        check.until("the hit of answer-stance", 2 * SECOND, this::isStruck);
        burst("answer-stance");
        check.pause(2 * SECOND);
    }

    /** The Brawler runs at an enemy and is gone. His image stands for a moment only, so the ticks are slow while it does. */
    private void vanishes() {
        check.command("sorcery style " + FightingStyle.STEP_IN.commandWord());
        meets(A_RUN_AWAY);
        check.hold(ChargeKey.CHARGE);
        check.hold(GAME.options.keyUp);
        check.hold(GAME.options.keySprint);
        check.pause(12);
        check.letGo(GAME.options.keySprint);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
        check.letGo(GAME.options.keyUp);
        check.command("tick rate 4");
        check.pictureOf("afterimage", 2 * SECOND, Afterimage::isSeen);
        check.pictures("afterimage-later");
        check.command("tick rate 20");
        check.letGo(ChargeKey.CHARGE);
        check.pause(2 * SECOND);
    }

    /** A blow and an arrow into the block and into a parry, without cursed energy. Powerhouse meets an arrow with the arm, the Brawler gets out of its way. */
    private void guards() {
        check.command("sorcery style " + FightingStyle.BRACED.commandWord());
        meets();
        blocks("plain-block", HE_STRIKES, 2);
        parries("plain-parry", HE_STRIKES, 0);
        meets(ARCHER);
        blocks("arrow-blocked", HIS_ARROW, 6);
        parries("arrow-parried", HIS_ARROW, 4);
        check.command("sorcery style " + FightingStyle.STEP_IN.commandWord());
        meets(ARCHER);
        parries("arrow-passes", HIS_ARROW, 4);
        check.command("sorcery style " + FightingStyle.FOLDING.commandWord());
        meets(ARCHER);
        parries("arrow-passes-the-trickster", HIS_ARROW, 4);
        check.command("sorcery style " + FightingStyle.DIVERGENT.commandWord());
    }

    private void blocks(String name, String attack, int comesIn) {
        check.hold(EpicFightInputAction.GUARD.keyMapping());
        check.pause(SECOND);
        check.command(attack);
        check.pause(comesIn);
        stops(name);
    }

    /** @param pressedAfter ticks: an arrow is on its way longer than the time in which it is parried */
    private void parries(String name, String attack, int pressedAfter) {
        check.run("remembers what was shown last", () -> shownBefore = SpecialFx.lastSent());
        if (pressedAfter > 0) {
            check.command(attack);
            check.pause(pressedAfter);
        }
        check.hold(EpicFightInputAction.GUARD.keyMapping());
        if (pressedAfter == 0) {
            check.pause(2);
            check.command(attack);
        }
        // The server is in this game too.
        check.until("a parry and no block: " + name, 8, () -> {
            SpecialFxPayload shown = SpecialFx.lastSent();
            return shown != shownBefore && (shown.moment() == FxMoment.BLOW_PARRIED || shown.moment() == FxMoment.FOCUS_FILLED
                || shown.moment() == FxMoment.SHOT_STOPPED && shown.strength() > 0.0F);
        });
        stops(name);
    }

    private void stops(String name) {
        burst(name);
        check.letGo(EpicFightInputAction.GUARD.keyMapping());
        check.pause(2 * SECOND);
    }

    private void placesOfTheCamera() {
        for (String place : List.of("close", "high", "shoulder")) {
            check.command("sorcery test camera " + place);
            meets();
            check.hold(ChargeKey.CHARGE);
            blow("camera-" + place);
            check.letGo(ChargeKey.CHARGE);
        }
    }

    // =====================================================================
    // The skills of the violet bar: with the skill key held
    // =====================================================================

    /** In reach beside the enemy. */
    private static final String BESIDE_HIM = "summon epicfight_sorcery:cursed_husk 1.9 -60 2.9 {NoAI:1b,Rotation:[180f,0f],PersistenceRequired:1b}";
    private static final double A_THROW_AWAY = 8.0;
    private static final double FLOOR = -60.0;
    private static final double A_HIGH_JUMP = 5.6;
    /** So high the lowest one takes him at least. */
    private static final double A_LOW_JUMP = 2.6;
    private static final double OFF_THE_FLOOR = 0.3;
    /** Higher than a plain jump, and higher than a plain jump with one push off the air. */
    private static final double ONE_PUSH_UP = 1.8;
    private static final double TWO_PUSHES_UP = 2.8;
    /** A ledge three blocks high, and an enemy on it. */
    private static final String A_LEDGE = "fill -2 -60 4 3 -58 9 minecraft:%s";
    private static final double ON_THE_LEDGE = 2.9;
    /** Still well below him: near the top the blow begins, which is another clip. */
    private static final double ON_HIS_WAY_UP = 1.0;
    private static final double ENEMY_ON_IT = 5.5;
    private static final float LOOKS_UP_AT_HIM = -25.0F;
    /** Blocks a tick downwards at which Epic Fight takes him for somebody who falls. */
    private static final double A_FAST_FALL = 0.45;
    /** Higher than any jump without energy. */
    private static final double A_PLAIN_JUMP = 1.4;
    /** Where the quick dash has to take him from the middle of the first block: the plain one ends before the fifth. */
    private static final double A_LONG_DASH = 6.0;
    /** An archer who does not shoot; the helmet is for the sun. The arrow is his, so the parry sends it back to him. */
    private static final String ARCHER = "summon minecraft:skeleton 0.5 -60 9.5 {NoAI:1b,Rotation:[180f,0f],PersistenceRequired:1b,UUID:[I;0,0,0,7],"
        + "ArmorItems:[{},{},{},{id:\"minecraft:iron_helmet\",count:1}],HandItems:[{id:\"minecraft:bow\",count:1},{}],"
        + "attributes:[{id:\"minecraft:generic.max_health\",base:500}],Health:500f}";
    private static final String HIS_ARROW = "summon minecraft:arrow 0.5 -58.6 8.5 {Motion:[0.0,0.05,-1.4],Owner:[I;0,0,0,7]}";

    private void skillsOfTheEnergy() {
        check.command("sorcery style " + FightingStyle.DIVERGENT.commandWord());
        spendingIsSeen();
        energyBlock();
        cursedJump();
        airPushes();
        jumpAtEnemy();
        pierce();
        rubble("rubble");
        check.command("sorcery test chunk");
        rubble("big-chunk");
        check.command("sorcery test chunk");
        ricochet();
    }

    /** The moment of spending: his body is blue as a special takes the Focus, then comes the violet line, and a skill has the line alone. It is short, so the ticks are slow. */
    private void spendingIsSeen() {
        meets();
        check.hold(ChargeKey.CHARGE);
        check.pause(SECOND / 2);
        check.command("tick rate 4");
        check.hold(ATTACK);
        check.pictureOf("spending-focus-lights-him", 2 * SECOND, SpendingFlash::isBodySeen);
        check.pictureOf("spending-line-of-a-special", SECOND, () -> SpendingFlash.isLineSeen() && !SpendingFlash.isBodySeen());
        check.letGo(ATTACK);
        check.command("tick rate 20");
        check.pause(3 * SECOND);
        check.until("his next blow carries the Focus", 2 * SECOND, () -> SorceryPlayers.view(GAME.player).energy() == EnergyShown.NEXT_BLOW);
        check.tap(ATTACK);
        check.waits(SECOND, SpendingFlash::isBodySeen);
        check.run("an ordinary attack with Focus does not light him", () -> {
            if (SpendingFlash.isBodySeen()) {
                check.problem("his body is blue in an ordinary attack");
            }
        });
        check.letGo(ChargeKey.CHARGE);
        check.pause(2 * SECOND);
        stands(0);
        check.hold(SkillKeyClient.KEY);
        check.hold(GAME.options.keyUp);
        check.pause(2);
        check.command("tick rate 4");
        check.pause(2);
        check.tap(EpicFightInputAction.DODGE.keyMapping());
        check.pictureOf("spending-line-of-a-dash", 2 * SECOND, SpendingFlash::isLineSeen);
        check.command("tick rate 20");
        check.letGo(GAME.options.keyUp);
        check.letGo(SkillKeyClient.KEY);
        check.pause(2 * SECOND);
    }

    /** The wall stands before his guard, and a blow knocks some of it out. While the key is only held his arms are plain. */
    private void energyBlock() {
        meets();
        check.hold(SkillKeyClient.KEY);
        check.pause(SECOND);
        check.pictures("skill-key-held");
        check.hold(EpicFightInputAction.GUARD.keyMapping());
        check.pause(4);
        // One press feeds the guard until it comes down.
        check.letGo(SkillKeyClient.KEY);
        check.pause(SECOND);
        check.pictures("energy-wall");
        check.command(HE_STRIKES);
        check.pause(2);
        burst("energy-wall-holds");
        check.letGo(EpicFightInputAction.GUARD.keyMapping());
        check.pause(2 * SECOND);
    }

    /** Charged to the full, high in the air and back on the floor. */
    private void cursedJump() {
        meets(A_THROW_AWAY);
        check.hold(SkillKeyClient.KEY);
        check.hold(GAME.options.keyJump);
        check.until("the cursed jump charges", SECOND, () -> CursedJump.isCharging(EpicFightCapabilities.getCachedLocalPlayerPatch()));
        // The jump key alone goes on with it.
        check.letGo(SkillKeyClient.KEY);
        check.pictures("cursed-jump-heels");
        check.pictureOf("cursed-jump-legs-fill", 2 * SECOND, () -> CursedJump.chargeShown(EpicFightCapabilities.getCachedLocalPlayerPatch(), 1.0F) > 0.5);
        check.pause(SECOND);
        check.pictures("cursed-jump-charged");
        check.letGo(GAME.options.keyJump);
        check.until("the cursed jump is as high as its charge", 2 * SECOND, () -> GAME.player.getY() > FLOOR + A_HIGH_JUMP);
        check.pictures("cursed-jump-high");
        check.until("the cursed jump lands", 3 * SECOND, () -> GAME.player.onGround());
        check.pause(3);
        check.pictures("cursed-jump-lands");
        check.pause(2 * SECOND);
        cursedJumpOutOfASprint();
    }

    /** Out of a sprint and with the movement key held all the way: in the air and in the fall he keeps the body of the jump and does not run there. */
    private void cursedJumpOutOfASprint() {
        stands(0);
        check.hold(GAME.options.keyUp);
        check.hold(GAME.options.keySprint);
        check.pause(6);
        check.hold(SkillKeyClient.KEY);
        check.hold(GAME.options.keyJump);
        check.until("he charges out of a sprint", SECOND, () -> CursedJump.isCharging(EpicFightCapabilities.getCachedLocalPlayerPatch()));
        // Slow ticks: a picture takes some frames, and the whole fall only half a second.
        check.command("tick rate 4");
        check.letGo(GAME.options.keyJump);
        check.until("let go at once he goes the lowest jump", 2 * SECOND, () -> GAME.player.getY() > FLOOR + A_LOW_JUMP);
        check.until("with the movement key held he keeps the body of the jump", 1, () -> CursedJump.isInTheAir(EpicFightCapabilities.getCachedLocalPlayerPatch()));
        check.pictures("cursed-jump-keeps-its-pose");
        check.until("he falls out of it", 2 * SECOND, () -> GAME.player.getDeltaMovement().y < -A_FAST_FALL);
        check.until("in the fall he still keeps it", 1, () -> CursedJump.isInTheAir(EpicFightCapabilities.getCachedLocalPlayerPatch()));
        check.pictures("cursed-jump-falls");
        check.until("he is down", 3 * SECOND, () -> GAME.player.onGround());
        check.command("tick rate 20");
        check.letGo(GAME.options.keySprint);
        check.letGo(GAME.options.keyUp);
        check.letGo(SkillKeyClient.KEY);
        check.pause(2 * SECOND);
    }

    private static boolean plays(AnimationAccessor<? extends StaticAnimation> clip) {
        return SpecialMoves.isPlaying(EpicFightCapabilities.getCachedLocalPlayerPatch(), clip.registryName().toString());
    }

    /** A plain jump and two pushes off the air, one with each leg, with the real keys: a new press of the jump key each time. */
    private void airPushes() {
        stands(0);
        // The Air master has a third push, and both legs have shown theirs by then.
        check.command("sorcery test airmaster");
        // Whoever was teleported hangs in the air for a tick, and nobody jumps there.
        check.pause(SECOND / 2);
        check.hold(SkillKeyClient.KEY);
        // Slow ticks: a picture takes some frames.
        check.command("tick rate 5");
        check.tap(GAME.options.keyJump);
        check.until("a tap with the skill key is the plain jump", SECOND / 2, () -> !GAME.player.onGround() && GAME.player.getY() > FLOOR + OFF_THE_FLOOR);
        check.until("two pushes are left in the plain jump", SECOND / 4, () -> !GAME.player.onGround() && CursedJump.pushesLeft(GAME.player) == 2);
        check.pictureOf("air-push-both-shoes-lit", SECOND, () -> true);
        check.until("the plain jump is over its top", SECOND, () -> GAME.player.getDeltaMovement().y < 0.0);
        check.hold(GAME.options.keyJump);
        check.until("the first push", SECOND, () -> plays(SorceryBodyClips.AIR_PUSH_RIGHT) && GAME.player.getDeltaMovement().y > 0.2);
        check.pictures("air-push-right-leg");
        check.letGo(GAME.options.keyJump);
        check.until("the first push lifts him, and one is left", SECOND, () -> GAME.player.getY() > FLOOR + ONE_PUSH_UP && CursedJump.pushesLeft(GAME.player) == 1);
        check.hold(GAME.options.keyJump);
        check.until("the second push", SECOND, () -> plays(SorceryBodyClips.AIR_PUSH_LEFT) && GAME.player.getDeltaMovement().y > 0.2);
        check.pictures("air-push-left-leg");
        check.letGo(GAME.options.keyJump);
        check.until("the second push lifts him higher, and none is left", SECOND, () -> GAME.player.getY() > FLOOR + TWO_PUSHES_UP && CursedJump.pushesLeft(GAME.player) == 0);
        check.until("he is down again", 3 * SECOND, () -> GAME.player.onGround());
        check.command("tick rate 20");
        check.letGo(SkillKeyClient.KEY);
        check.pause(2 * SECOND);
    }

    /** With an enemy on a ledge at the crosshair the cursed jump takes him there, and he strikes once. */
    private void jumpAtEnemy() {
        check.command(A_LEDGE.formatted("stone"));
        meets(ENEMY.formatted(ENEMY_ON_IT).replace(" -60 ", " -57 "));
        check.command("tp @s " + FEET + " 0 " + LOOKS_UP_AT_HIM);
        check.run("looks up at him", () -> EpicFightCameraAPI.getInstance().setCameraRotations(LOOKS_UP_AT_HIM, 0.0F, true));
        check.run("remembers his health", this::remember);
        check.hold(SkillKeyClient.KEY);
        check.hold(GAME.options.keyJump);
        check.until("he means the enemy on the ledge", 2 * SECOND, () -> CursedJump.aimsAt(GAME.player) != null && plays(SorceryBodyClips.JUMP_CHARGE_AIMED));
        check.pause(SECOND / 2);
        check.pictures("jump-at-enemy-charged");
        check.command("tick rate 5");
        check.letGo(GAME.options.keyJump);
        check.until("he flies at him", SECOND, () -> plays(SorceryBodyClips.JUMP_AT_ENEMY) && GAME.player.getY() > FLOOR + ON_HIS_WAY_UP);
        check.pictures("jump-at-enemy-flies");
        check.until("his fist meets him", 2 * SECOND, this::isStruck);
        check.pictures("jump-at-enemy-strikes");
        check.until("he stands on the ledge", SECOND, () -> GAME.player.onGround() && GAME.player.getY() > FLOOR + ON_THE_LEDGE);
        check.command("tick rate 20");
        check.letGo(SkillKeyClient.KEY);
        check.pause(SECOND);
        stands(0);
        check.command(CLEAR);
        check.command(A_LEDGE.formatted("air"));
        check.pause(SECOND);
    }

    private void pierce() {
        meets();
        check.command(BESIDE_HIM);
        check.pause(SECOND);
        check.hold(SkillKeyClient.KEY);
        blow("pierce");
        check.letGo(SkillKeyClient.KEY);
        check.pause(SECOND);
    }

    /** Out of the ground, over his head, through the air and into the enemy. */
    private void rubble(String name) {
        meets(A_THROW_AWAY);
        check.run("remembers his health", this::remember);
        check.hold(SkillKeyClient.KEY);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
        check.until(name + " comes out of the ground", 3 * SECOND, () -> stone(RubbleStone.Stage.TORN));
        check.pause(4);
        check.pictures(name + "-torn-out");
        check.until(name + " is charged", 3 * SECOND, () -> stone(RubbleStone.Stage.CHARGED));
        check.pause(SECOND / 2);
        check.pictures(name + "-charged");
        check.until(name + " flies", 3 * SECOND, () -> stone(RubbleStone.Stage.FLYING));
        check.pause(3);
        check.pictures(name + "-flies");
        check.until("the hit of " + name, 2 * SECOND, this::isStruck);
        burst(name);
        check.letGo(SkillKeyClient.KEY);
        check.pause(2 * SECOND);
    }

    private static boolean stone(RubbleStone.Stage stage) {
        return StreamSupport.stream(GAME.level.entitiesForRendering().spliterator(), false).anyMatch(entity -> entity instanceof RubbleStone stone && stone.stage() == stage);
    }

    private void ricochet() {
        meets(ARCHER);
        check.run("remembers his health", this::remember);
        check.hold(SkillKeyClient.KEY);
        check.pause(3);
        check.command(HIS_ARROW);
        check.pause(1);
        check.hold(EpicFightInputAction.GUARD.keyMapping());
        check.pause(5);
        burst("ricochet");
        check.until("the hit of ricochet", 2 * SECOND, this::isStruck);
        check.pictures("ricochet-hits");
        check.letGo(EpicFightInputAction.GUARD.keyMapping());
        check.letGo(SkillKeyClient.KEY);
        check.pause(SECOND);
    }

    /** The special key, and pictures from the moment it lands. */
    private void special(String name, int mostTicks) {
        check.run("remembers his health", this::remember);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
        check.until("the hit of " + name, mostTicks, this::isStruck);
        burst(name);
        check.pause(SECOND / 2);
        check.pictures(name + "-later");
    }

    private void meets() {
        meets(NEAR);
    }

    /** Both on their places, the enemy unhurt. @param where he stands in front of him */
    private void meets(double where) {
        meets(ENEMY.formatted(where));
    }

    private void meets(String enemy) {
        check.command(CLEAR);
        check.command("effect give @s minecraft:instant_health 1 5");
        check.pause(2 * SECOND);
        stands(0);
        check.command(enemy);
        check.until("the enemy", 3 * SECOND, () -> enemy() != null);
        check.pause(SECOND);
    }

    /** Epic Fight's camera has a turn of its own, which no teleport changes, and he follows it: after a move that goes round somebody it would stay. */
    private void stands(int yaw) {
        check.command("tp @s " + FEET + " " + yaw + " " + LOOKS_DOWN);
        check.run("the camera behind him", () -> EpicFightCameraAPI.getInstance().setCameraRotations(LOOKS_DOWN, yaw, true));
    }

    @Nullable
    private static LivingEntity enemy() {
        return StreamSupport.stream(GAME.level.entitiesForRendering().spliterator(), false)
            .filter(entity -> entity instanceof Monster && entity.isAlive()).map(LivingEntity.class::cast).findFirst().orElse(null);
    }

    private void remember() {
        LivingEntity enemy = enemy();
        healthBefore = enemy == null ? 0.0F : enemy.getHealth();
    }

    private boolean isStruck() {
        LivingEntity enemy = enemy();
        return enemy != null && enemy.getHealth() < healthBefore;
    }

    /** The Brawler's blow from standing is one, with a full gauge, and he is in the Zone after it. */
    private void blackFlash() {
        check.command("sorcery style " + FightingStyle.STEP_IN.commandWord());
        check.command("sorcery stage black_flash");
        check.until("the dark picture was drawn once before the first Black Flash", 1, BlackFlashView::isReady);
        check.command("sorcery test gauge");
        meets();
        check.pause(SECOND);
        check.picture("gauge-is-full");
        check.hold(ChargeKey.CHARGE);
        special("black-flash", 6 * SECOND);
        check.letGo(ChargeKey.CHARGE);
        check.until("the Zone", 3 * SECOND, () -> SorceryPlayers.view(GAME.player).inZone());
        check.pause(SECOND);
        check.pictures("zone");
        meets();
        check.run("remembers the Zone", () -> zoneBefore = secondsOfTheZone());
        check.hold(ChargeKey.CHARGE);
        special("black-flash-in-the-zone", 6 * SECOND);
        check.letGo(ChargeKey.CHARGE);
        check.until("the longer Zone after a second Black Flash", 3 * SECOND, () -> secondsOfTheZone() > zoneBefore);
        blackFlashThrows();
        // That was the last one of this Zone. The gauge sleeps now, and only the edge of the screen and what he wears on his back say that the Zone goes on.
        check.pause(SECOND);
        check.pictures("zone-without-a-gauge");
        newZone();
        meets();
        blackFlashAtOneWhoStays("black-flash-goes-through");
        meetsFree(FREE_ENEMY.formatted(A_RUN_AWAY));
        check.command("attribute @e[type=epicfight_sorcery:cursed_husk,limit=1] minecraft:generic.knockback_resistance base set 1");
        blackFlashAtOneWhoStays("black-flash-stays-in");
        newZone();
        blackFlashAtAShooter();
        zoneGlide();
        check.command("sorcery test gauge");
        // In the Zone the next Black Flash is ready by itself after a rest: then the special's slot is broken open and the stamps of its keys are bright.
        nextBlackFlashIsReady();
        check.pause(5);
        check.picture("flash-moves");
        nearDeathInTheZone();
        check.until("the last second of the Zone", 40 * SECOND, () -> secondsOfTheZone() < 1.2F);
        check.picture("zone-wire-breaks");
        check.until("the end of the Zone", 40 * SECOND, () -> !SorceryPlayers.view(GAME.player).inZone());
        zoneShadow();
        zoneRoller();
        zoneBreach();
        check.command("sorcery test camera");
        check.command(CLEAR);
    }

    /** One Zone holds only a few Black Flashes (the balance profile says how many): this one ends, and the next Black Flash opens another. */
    private void newZone() {
        check.command("sorcery test zone");
        check.command("sorcery test zone");
    }

    /** The red of his heart and the wire of the Zone at the same edge. */
    private void nearDeathInTheZone() {
        check.command(CLEAR);
        check.command("damage @s 15 minecraft:generic");
        check.pause(SECOND);
        check.command("damage @s 3 minecraft:generic");
        check.pause(SECOND);
        heartBeats("near-death-in-the-zone");
        check.command("effect give @s minecraft:instant_health 1 5");
    }

    private static float secondsOfTheZone() {
        return SorceryPlayers.view(GAME.player).zone().secondsLeft(GAME.level.getGameTime());
    }

    /** Once more, at an enemy who can be thrown: all others here have no will of their own, and such a body is never moved by a blow. */
    private void blackFlashThrows() {
        meetsFree(FREE_ENEMY.formatted(A_RUN_AWAY));
        beginsABlackFlash();
        // Each spark stands for three ticks only: so the ticks are slow until the last one is seen. The first of the two is the one on paper. No ring is to be seen at the crosshair.
        check.command("tick rate 4");
        check.pictureOf("black-flash-spark-on-paper", 6 * SECOND, BlackFlashView::isOnPaper);
        check.pictureOf("black-flash-last-spark", SECOND, BlackFlashView::isOnBlack);
        check.command("tick rate 20");
        check.until("the hit of black-flash-throws", 6 * SECOND, this::isStruck);
        check.letGo(ChargeKey.CHARGE);
        check.until("his flight", 4 * SECOND, () -> enemy() == null || enemy().distanceTo(GAME.player) > FLIES);
        check.pictures("black-flash-throws");
        check.pause(SECOND / 2);
        check.pictures("black-flash-throws-later");
    }

    /** And at two whom it does not throw: a body that nothing moves, such as the training dummy, and one that is too heavy. */
    private void blackFlashAtOneWhoStays(String name) {
        beginsABlackFlash();
        check.until("the hit of " + name, 6 * SECOND, this::isStruck);
        check.letGo(ChargeKey.CHARGE);
        check.until("the picture stands", SECOND, BlackFlashView::isGrey);
        check.until("the picture moves again", 4 * SECOND, () -> !BlackFlashView.isGrey());
        check.pictures(name);
        check.pause(SECOND / 2);
        check.pictures(name + "-later");
    }

    /** The Brawler waits in his stance, the arrow comes, and he is behind whoever shot. */
    private void blackFlashAtAShooter() {
        meets(ARCHER);
        check.hold(ChargeKey.CHARGE);
        check.run("remembers his health", this::remember);
        check.hold(GAME.options.keyShift);
        check.pause(2);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
        check.letGo(GAME.options.keyShift);
        check.command(HIS_ARROW);
        check.until("the hit of black-flash-at-a-shooter", 3 * SECOND, this::isStruck);
        burst("black-flash-at-a-shooter");
        check.letGo(ChargeKey.CHARGE);
        check.pause(3 * SECOND);
    }

    private void nextBlackFlashIsReady() {
        check.until("the next Black Flash is ready in the Zone", 6 * SECOND, () -> SorceryPlayers.view(GAME.player).flash().isLocked(GAME.level.getGameTime()));
    }

    /** Still in the Zone, the Brawler's special out of a run: he stands and charges, bursts forward and glides, and his fist is the next Black Flash. */
    private void zoneGlide() {
        nextBlackFlashIsReady();
        meets(A_GLIDE_AWAY);
        check.run("remembers his health", this::remember);
        check.hold(GAME.options.keyUp);
        check.hold(GAME.options.keySprint);
        check.pause(UNTIL_HE_RUNS);
        // The slot and the list at the right say that the key gives the glide now.
        check.picture("zone-glide-is-shown");
        check.letGo(GAME.options.keySprint);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
        check.until("the stance before the glide", 2 * SECOND, () -> isAt(SorcerySpecials.ZONE_GLIDE, ZoneGlideRules.STANDS_FROM));
        check.letGo(GAME.options.keyUp);
        check.pictures("zone-glide-stands");
        check.until("the glide", 3 * SECOND, () -> isAt(SorcerySpecials.ZONE_GLIDE, ZoneGlideRules.BURSTS + 0.1F));
        check.pictures("zone-glide-glides");
        check.until("the hit of zone-glide", 3 * SECOND, this::isStruck);
        burst("zone-glide-strikes");
        check.pause(3 * SECOND);
    }

    /** A Zone of its own for this style, somebody so far away, and a press of the special key at the end of a run, without Focus. @param name of the pictures */
    private void specialOfTheZone(String name, FightingStyle style, double away) {
        newZone();
        check.command("sorcery test gauge");
        meets();
        check.hold(ChargeKey.CHARGE);
        special("black-flash-before-" + name, 6 * SECOND);
        check.letGo(ChargeKey.CHARGE);
        check.until("the Zone for " + name, 3 * SECOND, () -> SorceryPlayers.view(GAME.player).inZone());
        check.command("sorcery test gauge");
        check.command("sorcery style " + style.commandWord());
        meets(away);
        check.run("remembers his health", this::remember);
        check.hold(GAME.options.keyUp);
        check.hold(GAME.options.keySprint);
        check.pause(UNTIL_HE_RUNS);
        check.picture(name + "-is-shown");
        check.letGo(GAME.options.keySprint);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
    }

    private void isStruckByTheZonesSpecial(String name, int within) {
        check.until("the hit of " + name, within, this::isStruck);
        burst(name + "-strikes");
        check.pause(3 * SECOND);
        check.command("sorcery style " + FightingStyle.STEP_IN.commandWord());
    }

    /** The Trickster picks the enemy, charges with a hand on the floor, is gone, leaves his images and strikes. */
    private void zoneShadow() {
        specialOfTheZone("zone-shadow", FightingStyle.FOLDING, A_SHADOW_AWAY);
        check.until("the stance of the shadow", 2 * SECOND, () -> isAt(SorcerySpecials.ZONE_SHADOW, ZoneShadowRules.STANCE.from()));
        check.letGo(GAME.options.keyUp);
        // The sign over the enemy is to be seen in it.
        check.pictures("zone-shadow-stands");
        check.until("he is gone", 4 * SECOND, () -> isAt(SorcerySpecials.ZONE_SHADOW_GONE, 0.3F));
        check.pictures("zone-shadow-on-his-way");
        isStruckByTheZonesSpecial("zone-shadow", 2 * SECOND);
    }

    /** The Powerhouse stamps, runs with the enemy on his shoulder and throws him with both fists. */
    private void zoneRoller() {
        specialOfTheZone("zone-roller", FightingStyle.BRACED, A_ROLLER_AWAY);
        check.until("the stance behind the shoulder", 2 * SECOND, () -> isAt(SorcerySpecials.ZONE_ROLLER, ZoneRollerRules.STANCE.from()));
        check.letGo(GAME.options.keyUp);
        check.pictures("zone-roller-stands");
        check.until("he pushes", 3 * SECOND, () -> isAt(SorcerySpecials.ZONE_ROLLER, ZoneRollerRules.STRIKES_AT_LAST - 0.2F));
        check.pictures("zone-roller-pushes");
        isStruckByTheZonesSpecial("zone-roller", 2 * SECOND);
    }

    /** The Base style runs behind his forearms, violet blocks on them, and opens his guard for the fist. */
    private void zoneBreach() {
        specialOfTheZone("zone-breach", FightingStyle.DIVERGENT, A_BREACH_AWAY);
        check.until("the stance behind the forearms", 2 * SECOND, () -> isAt(SorcerySpecials.ZONE_BREACH, ZoneBreachRules.STANCE.from()));
        check.letGo(GAME.options.keyUp);
        check.pictures("zone-breach-stands");
        check.until("he runs behind them", 3 * SECOND, () -> isAt(SorcerySpecials.ZONE_BREACH, ZoneBreachRules.SETS_OUT + 0.25F));
        check.pictures("zone-breach-runs");
        isStruckByTheZonesSpecial("zone-breach", 2 * SECOND);
    }

    private void meetsFree(String enemy) {
        meets(enemy);
        onTheServer("he has no will of his own", player -> player.level()
            .getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(2.0 * A_RUN_AWAY)).forEach(Husk::removeFreeWill));
        check.command("tp @e[type=epicfight_sorcery:cursed_husk,limit=1] 0.5 -60 " + NEAR + " 180 0");
        check.pause(5);
    }

    private void beginsABlackFlash() {
        check.hold(ChargeKey.CHARGE);
        check.run("remembers his health", this::remember);
        check.hold(ATTACK);
        check.pause(LONG_PRESS);
        check.letGo(ATTACK);
    }

    private void moves() {
        check.hold(GAME.options.keyUp);
        check.pause(SECOND);
        check.until("he walks", 1, () -> isOnHisWay() && !GAME.player.isSprinting());
        check.pictures("walks");
        check.hold(GAME.options.keySprint);
        check.pause(2 * SECOND);
        check.until("he runs", 1, () -> isOnHisWay() && GAME.player.isSprinting());
        check.pictures("runs");
        check.letGo(GAME.options.keySprint);
        check.letGo(GAME.options.keyUp);
        check.pause(SECOND);
        check.tap(EpicFightInputAction.DODGE.keyMapping());
        check.pause(3);
        check.until("he dodges, and it is a plain one", SECOND, () -> stepNow() instanceof DefenseStep step && !step.isQuick());
        check.pictures("dodges");
        check.pause(2 * SECOND);
        quickDodge();
        quickDodgeToTheRight();
        quickDodgeOnTheSlant();
        quickDash();
        quickDashOnTheRun();
        cursedSprint();
        perfectDodge();
    }

    private static boolean isOnHisWay() {
        return GAME.player.getDeltaMovement().horizontalDistance() > STANDS_STILL;
    }

    /** With the skill key a dodge aside: he is gone for a blink, and his image stays. As he is there again, his legs are violet and the bright line is round him. The ticks are slow while it does. */
    private void quickDodge() {
        check.hold(SkillKeyClient.KEY);
        check.hold(GAME.options.keyLeft);
        check.pause(2);
        check.command("tick rate 4");
        check.pause(2);
        check.tap(EpicFightInputAction.DODGE.keyMapping());
        check.pictureOf("quick-dodge", 2 * SECOND, Afterimage::isSeen);
        check.pictureOf("quick-dodge-there-again", 2 * SECOND, SpendingFlash::isLineSeen);
        check.pictures("quick-dodge-later");
        check.command("tick rate 20");
        check.letGo(GAME.options.keyLeft);
        check.letGo(SkillKeyClient.KEY);
        check.pause(2 * SECOND);
    }

    private void quickDodgeToTheRight() {
        check.hold(SkillKeyClient.KEY);
        check.hold(GAME.options.keyRight);
        check.pause(2);
        check.tap(EpicFightInputAction.DODGE.keyMapping());
        check.until("a quick dodge to the right", SECOND, () -> isInAQuick(DefenseMove.RIGHT));
        check.letGo(GAME.options.keyRight);
        check.letGo(SkillKeyClient.KEY);
        check.pause(2 * SECOND);
    }

    /** With the skill key, forward and aside: the quick one on the slant, to both sides. Back and aside is the dodge back, and that one is plain. */
    private void quickDodgeOnTheSlant() {
        for (KeyMapping aside : List.of(GAME.options.keyLeft, GAME.options.keyRight)) {
            DefenseMove slant = aside == GAME.options.keyLeft ? DefenseMove.SLANT_LEFT : DefenseMove.SLANT_RIGHT;
            stands(0);
            check.pause(2);
            check.hold(SkillKeyClient.KEY);
            check.hold(GAME.options.keyUp);
            check.hold(aside);
            check.pause(2);
            check.tap(EpicFightInputAction.DODGE.keyMapping());
            check.until("a quick dodge: " + slant, SECOND, () -> isInAQuick(slant));
            check.letGo(GAME.options.keyUp);
            check.letGo(aside);
            check.letGo(SkillKeyClient.KEY);
            check.pause(2 * SECOND);
        }
        check.hold(SkillKeyClient.KEY);
        check.hold(GAME.options.keyDown);
        check.hold(GAME.options.keyLeft);
        check.pause(2);
        check.tap(EpicFightInputAction.DODGE.keyMapping());
        check.until("back and aside is the plain dodge back", SECOND, () -> stepNow() instanceof DefenseStep step && step.move() == DefenseMove.BACK && !step.isQuick());
        check.letGo(GAME.options.keyDown);
        check.letGo(GAME.options.keyLeft);
        check.letGo(SkillKeyClient.KEY);
        check.pause(2 * SECOND);
    }

    /** With the skill key a dash: violet legs, and more than half as far again as the plain one with nobody in the way. */
    private void quickDash() {
        stands(0);
        check.pause(2);
        check.hold(SkillKeyClient.KEY);
        check.hold(GAME.options.keyUp);
        check.pause(2);
        check.tap(EpicFightInputAction.DODGE.keyMapping());
        check.pictureOf("quick-dash", SECOND, () -> isInAQuick(DefenseMove.DASH));
        check.pictures("quick-dash-goes");
        check.letGo(GAME.options.keyUp);
        check.pause(SECOND);
        check.until("the quick dash is farther than a plain one", SECOND, () -> GAME.player.getZ() > A_LONG_DASH);
        check.letGo(SkillKeyClient.KEY);
        check.pause(2 * SECOND);
    }

    /** He runs, presses the skill key and at once the dodge key, and holds the skill key on: the quick dash, no cursed sprint, and one price. His energy is not endless here. */
    private void quickDashOnTheRun() {
        stands(0);
        check.command("sorcery test energy");
        check.hold(GAME.options.keyUp);
        check.hold(GAME.options.keySprint);
        check.pause(SECOND);
        check.hold(SkillKeyClient.KEY);
        check.pause(1);
        check.tap(EpicFightInputAction.DODGE.keyMapping());
        check.until("a quick dash comes while he runs", SECOND, () -> isInAQuick(DefenseMove.DASH));
        check.pause(SECOND);
        check.until("the skill key and the dash cost one price, and no cursed sprint came with them", 1, () -> !CursedRun.isRunning(GAME.player)
            && SorceryPlayers.view(GAME.player).cursedEnergy() > SorceryConfig.ceTuning().capacity() - 1.5F * EnergySkill.CURSED_DASH_FORWARD.price());
        check.letGo(GAME.options.keySprint);
        check.letGo(GAME.options.keyUp);
        check.letGo(SkillKeyClient.KEY);
        check.command("sorcery test energy");
        check.pause(2 * SECOND);
    }

    /** He runs and holds the skill key: the cursed sprint. Out of it the cursed jump, and out of the next one the quick dash. */
    private void cursedSprint() {
        // The story is long and he never eats: with three drumsticks left the game itself forbids him to run.
        check.command("effect give @s minecraft:saturation 1 19");
        stands(0);
        check.hold(GAME.options.keyUp);
        check.hold(GAME.options.keySprint);
        check.pause(SECOND);
        check.hold(SkillKeyClient.KEY);
        check.until("the cursed sprint begins", SECOND, () -> CursedRun.isRunning(GAME.player));
        check.letGo(SkillKeyClient.KEY);
        check.pause(SECOND / 2);
        check.until("the cursed sprint goes on without its key", 1, () -> CursedRun.isRunning(GAME.player));
        check.pictures("cursed-sprint");
        check.hold(SkillKeyClient.KEY);
        // Out of the sprint into the jump, with the movement key still down: the trail has to go with him.
        check.hold(GAME.options.keyJump);
        check.until("the cursed jump charges out of a sprint", SECOND, () -> CursedJump.isCharging(EpicFightCapabilities.getCachedLocalPlayerPatch()));
        check.pause(SECOND / 2);
        check.letGo(GAME.options.keyJump);
        check.pictureOf("cursed-jump-out-of-a-sprint", 2 * SECOND, () -> GAME.player.getY() > FLOOR + A_PLAIN_JUMP && QuickLegsLook.isTrailSeen());
        check.until("he has landed", 3 * SECOND, () -> GAME.player.onGround());
        check.letGo(SkillKeyClient.KEY);
        check.pause(10 * SECOND);
        stands(0);
        check.hold(SkillKeyClient.KEY);
        check.until("the cursed sprint begins once more", SECOND, () -> CursedRun.isRunning(GAME.player) && QuickLegsLook.isTrailSeen());
        check.pictures("cursed-sprint-again");
        check.tap(EpicFightInputAction.DODGE.keyMapping());
        check.until("a quick dash comes out of the cursed sprint", SECOND, () -> isInAQuick(DefenseMove.DASH));
        check.letGo(GAME.options.keySprint);
        check.letGo(GAME.options.keyUp);
        check.letGo(SkillKeyClient.KEY);
        check.pause(2 * SECOND);
    }

    private static boolean isInAQuick(DefenseMove move) {
        return stepNow() instanceof DefenseStep step && step.isQuick() && step.move() == move;
    }

    /** Does he play this clip, and has it come so far? */
    private static boolean isAt(AnimationAccessor<?> clip, float seconds) {
        return stepNow() == clip.get() && EpicFightCapabilities.getCachedLocalPlayerPatch().getAnimator().getPlayerFor(null).getElapsedTime() >= seconds;
    }

    private static DynamicAnimation stepNow() {
        return EpicFightCapabilities.getCachedLocalPlayerPatch().getAnimator().getPlayerFor(null).getRealAnimation().get();
    }

    /** The enemy here never strikes, so the server is told that his blow has gone past. */
    private void perfectDodge() {
        meets();
        check.hold(GAME.options.keyLeft);
        check.pause(2);
        check.tap(EpicFightInputAction.DODGE.keyMapping());
        check.pause(4);
        onTheServer("a blow goes past",
            player -> SpecialFx.dodgedInTime(player, player.level().getEntitiesOfClass(Husk.class, player.getBoundingBox().inflate(A_RUN_AWAY)).getFirst()));
        check.letGo(GAME.options.keyLeft);
        check.pause(2);
        burst("perfect-dodge");
        check.pause(2);
        check.pictures("perfect-dodge-later");
        check.pause(2 * SECOND);
    }

    private void onTheServer(String name, Consumer<ServerPlayer> does) {
        check.run(name, () -> GAME.getSingleplayerServer().execute(
            () -> does.accept(GAME.getSingleplayerServer().getPlayerList().getPlayer(GAME.player.getUUID()))));
    }

    private void edgeOfTheScreen() {
        onTheServer("a new step", SpecialFx::newStep);
        check.pause(6);
        check.pictures("new-step");
        check.pause(2 * SECOND);
        meets();
        stands(90); // Now the enemy is at his left side.
        check.pause(5);
        check.command(HE_STRIKES);
        check.pause(3);
        check.until("the blow from the side hurts him", SECOND / 2, () -> GAME.player.hurtTime > 0);
        check.picture("side-of-a-blow");
        check.command("time set midnight");
        check.pause(SECOND);
        check.hold(ChargeKey.CHARGE);
        check.pause(SECOND / 2);
        check.pictures("night");
        check.letGo(ChargeKey.CHARGE);
        check.command("time set noon");
        check.command(CLEAR);
        check.pause(2 * SECOND);
        check.command("sorcery test energy");
        check.command("sorcery energy 0");
        check.pause(8);
        check.until("his energy is gone", 1, () -> SorceryPlayers.view(GAME.player).cursedEnergy() < 0.1F * SorceryConfig.ceTuning().capacity());
        check.picture("energy-is-gone");
        check.command("sorcery test energy");
        check.pause(2 * SECOND);
        check.command("effect give @s minecraft:instant_health 1 5");
        check.pause(SECOND);
        check.command("damage @s 15 minecraft:generic");
        check.pause(SECOND);
        heartBeats("low-health");
        check.command("damage @s 3 minecraft:generic");
        check.until("nearly no health", SECOND, () -> GAME.player.getHealth() < GAME.player.getMaxHealth() * 0.15F);
        check.pause(SECOND);
        heartBeats("near-death");
        check.command("effect give @s minecraft:instant_health 1 5");
        check.pause(2 * SECOND);
    }

    /** Between two beats there is little to be seen, so one of these meets a beat. */
    private void heartBeats(String name) {
        for (int i = 0; i < 3; i++) {
            check.picture(name + "-" + i);
            check.pause(3);
        }
    }

    private void testMenu() {
        check.tap(UiKeys.ARRANGE);
        opens(ArrangeScreen.class);
        for (String tab : TestUiClient.testTabs()) {
            check.run("the tab " + tab, () -> TestUiClient.openTestTab(tab));
            check.pause(5);
            check.until("the screen of the test menu", 1, () -> GAME.screen instanceof ArrangeScreen);
            check.picture("f7-" + tab);
        }
        // Its three views, on the tab with the most signs: signs beside the words, words alone, signs alone.
        check.run("the tab effects", () -> TestUiClient.openTestTab("effects"));
        for (String view : TestUiClient.testViews()) {
            check.run("the test menu as " + view, () -> TestUiClient.showTestView(view));
            check.pause(5);
            check.picture("f7-effects-" + view);
        }
        check.run("the test menu as nobody chose it again", () -> TestUiClient.showTestView(TestUiClient.testViews().getFirst()));
        closes();
    }

    private void book() {
        check.tap(BookKeys.OPEN_BOOK);
        opens(SorceryBookScreen.class);
        for (int tab = 0; tab < BOOK_TABS; tab++) {
            presses(tab);
            check.picture("book-" + (tab + 1));
        }
        presses(STYLE_TAB);
        for (int view : STYLE_VIEWS) {
            presses(view);
            check.picture("book-style-" + (view - BOOK_TABS + 1));
        }
        closes();
    }

    /** Every point free: two skills drafted, then confirmed. After it he has every skill again, which the moves of the rest of the story need. */
    private void skillTree() {
        check.command("sorcery test tree");
        check.tap(BookKeys.OPEN_BOOK);
        opens(SorceryBookScreen.class);
        presses(BOOK_TABS - 1);
        check.picture("book-tree-free");
        check.run("drafts two skills", () -> onTheScreen(screen -> {
            AbstractButton confirm = screen.children().stream().filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast).skip(BOOK_TABS).findFirst().orElseThrow();
            for (int x : TREE_DRAFT_X) {
                screen.mouseClicked(confirm.getX() + x, confirm.getY() - TREE_FIRST_ROW_UP, 0);
            }
        }));
        check.pause(5);
        check.picture("book-tree-draft");
        presses(BOOK_TABS);
        check.picture("book-tree-confirmed");
        check.run("he has the two skills", () -> {
            if (GAME.player == null || SorceryPlayers.skillTree(GAME.player).nodes().size() != TREE_DRAFT_X.size()) {
                check.problem("a press on Confirm did not give him the two skills he had drafted");
            }
        });
        closes();
        check.command("sorcery test tree");
    }

    /** The Moves page of every style as it is, while the names turn, and with the energy key held. */
    private void movesInTheBook() {
        for (FightingStyle style : FightingStyle.values()) {
            // Before the step Black Flash the bolts are shadows.
            check.command("sorcery stage " + (style == FightingStyle.DIVERGENT ? "mastery" : "black_flash"));
            check.command("sorcery style " + style.commandWord());
            check.pause(SECOND / 2);
            check.tap(BookKeys.OPEN_BOOK);
            opens(SorceryBookScreen.class);
            presses(STYLE_TAB);
            presses(STYLE_VIEWS.getFirst());
            check.picture("moves-" + style.commandWord());
            check.run("holds the energy key in the book", () -> onTheScreen(screen -> press(screen, true)));
            check.pause(8);
            check.picture("moves-" + style.commandWord() + "-turning");
            check.pause(SECOND);
            check.picture("moves-" + style.commandWord() + "-focus");
            check.run("lets go of the energy key in the book", () -> onTheScreen(screen -> press(screen, false)));
            closes();
        }
    }

    private static void onTheScreen(Consumer<Screen> what) {
        if (GAME.screen != null) {
            what.accept(GAME.screen);
        }
    }

    /** As the game tells a screen: there a key mapping is not asked. */
    private static void press(Screen screen, boolean down) {
        InputConstants.Key key = ChargeKey.CHARGE.getKey();
        boolean isOfTheMouse = key.getType() == InputConstants.Type.MOUSE;
        if (isOfTheMouse && down) {
            screen.mouseClicked(0.0, 0.0, key.getValue());
        } else if (isOfTheMouse) {
            screen.mouseReleased(0.0, 0.0, key.getValue());
        } else if (down) {
            screen.keyPressed(key.getValue(), 0, 0);
        } else {
            screen.keyReleased(key.getValue(), 0, 0);
        }
    }

    /** @param right in the hand, @param left in the other one, both as a command names them */
    private record Armed(FightingStyle style, WeaponKind kind, String right, String left) {}

    private static final List<Armed> ARMED = List.of(
        new Armed(FightingStyle.STEP_IN, WeaponKind.SWORD, "minecraft:iron_sword", "minecraft:air"),
        new Armed(FightingStyle.BRACED, WeaponKind.GREATSWORD, "epicfight:iron_greatsword", "minecraft:air"),
        new Armed(FightingStyle.BRACED, WeaponKind.AXE, "minecraft:iron_axe", "minecraft:air"),
        new Armed(FightingStyle.BRACED, WeaponKind.MACE, "minecraft:mace", "minecraft:air"),
        new Armed(FightingStyle.FOLDING, WeaponKind.SPEAR, "epicfight:iron_spear", "minecraft:air"),
        new Armed(FightingStyle.FOLDING, WeaponKind.LONG_BLADE, "epicfight:iron_longsword", "minecraft:air"),
        new Armed(FightingStyle.FOLDING, WeaponKind.TWO_DAGGERS, "epicfight:iron_dagger", "epicfight:iron_dagger"));

    /** The switch that is off in the game: each style strikes the whole series with each of its weapons, and every hit has to meet the enemy. */
    private void weapons() {
        check.command("sorcery test weapons");
        // Battle mode has taken the empty place beside the hotbar. The second place holds the weapon.
        check.tap(GAME.options.keyHotbarSlots[1]);
        for (Armed armed : ARMED) {
            String name = armed.style().commandWord() + "-" + armed.kind().name().toLowerCase(Locale.ROOT).replace('_', '-');
            check.command("sorcery style " + armed.style().commandWord());
            holds(armed.right(), armed.left());
            meets();
            check.until("the weapon of " + name, SECOND, () -> !GAME.player.getMainHandItem().isEmpty());
            check.pictures(name + "-stands");
            int hits = SorceryWeaponHits.of(armed.style(), armed.kind()).orElseThrow().combo().size();
            for (int hit = 1; hit <= hits; hit++) {
                String which = name + "-" + hit;
                check.until("he may strike " + which, 3 * SECOND, () -> EpicFightCapabilities.getCachedLocalPlayerPatch().getEntityState().canBasicAttack());
                check.run("remembers his health", this::remember);
                check.tap(ATTACK);
                check.until("the hit of " + which, 4 * SECOND, this::isStruck);
                check.pictures(which);
            }
            check.pause(2 * SECOND);
        }
        holds("minecraft:air", "minecraft:air");
        check.command("sorcery test weapons");
    }

    private void holds(String right, String left) {
        check.command("item replace entity @s hotbar.1 with " + right);
        check.command("item replace entity @s weapon.offhand with " + left);
    }

    private void opens(Class<? extends Screen> screen) {
        check.until("the screen " + screen.getSimpleName(), 2 * SECOND, () -> screen.isInstance(GAME.screen));
    }

    private void closes() {
        check.run("closes the screen", () -> GAME.setScreen(null));
        check.pause(SECOND / 2);
    }

    /** One of the buttons of the open screen, by its place. */
    private void presses(int place) {
        check.run("presses button " + place, () -> {
            List<AbstractButton> buttons = GAME.screen == null ? List.of() : GAME.screen.children().stream()
                .filter(AbstractButton.class::isInstance).map(AbstractButton.class::cast).toList();
            if (place < buttons.size()) {
                buttons.get(place).onPress();
            } else {
                check.problem("the open screen has no button " + place);
            }
        });
        check.pause(SECOND / 2);
    }
}
