package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.BrawlerColour;
import com.sorcery.epicfightsorcery.client.ShoulderCamera;
import com.sorcery.epicfightsorcery.client.ShoulderView;
import com.sorcery.epicfightsorcery.client.SpecialSlotIcon;
import com.sorcery.epicfightsorcery.client.StanceEntries;
import com.sorcery.epicfightsorcery.client.StillInTheStance;
import com.sorcery.epicfightsorcery.client.ZoneMusic;
import com.sorcery.epicfightsorcery.client.book.SorceryBookScreen;
import com.sorcery.epicfightsorcery.client.dig.BattleDig;
import com.sorcery.epicfightsorcery.client.fx.EffectSwitches;
import com.sorcery.epicfightsorcery.client.hud.FocusCueSign;
import com.sorcery.epicfightsorcery.client.hud.JumpChargeSign;
import com.sorcery.epicfightsorcery.client.hud.SkillRestsSign;
import com.sorcery.epicfightsorcery.client.hud.ZoneArrows;
import com.sorcery.epicfightsorcery.client.ui.ButtonGrid;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiDial;
import com.sorcery.epicfightsorcery.client.ui.UiIcon;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopSet;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialForms;
import com.sorcery.epicfightsorcery.core.command.MenuCommandPayload;
import com.sorcery.epicfightsorcery.core.command.MenuCommands;
import com.sorcery.epicfightsorcery.core.command.SorceryCommand;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.dev.testui.RunLengths;
import com.sorcery.epicfightsorcery.dev.testui.TestDial;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.Commands;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The window "Test menu" on F7: test mode, the meters that never run out, what a tester sets
 * often, and on the tab "View" the camera over the shoulder and what is shown, as buttons. {@link TestUiClient} declares it.
 * <p>
 * A button stands for a command and its hint names it. A press runs the command without a word in the
 * chat ({@link MenuCommands}): the button lights up, or a red line in the menu says why nothing
 * happened. A new switch of the server is a value of {@link TestSwitch} and one line here; a new one of
 * the client, for something it draws, is a {@link ClientSwitch} and its button in a row here.
 */
final class TestTools {
    private TestTools() {}

    /** Whether the three dummies of the row "Dummy" are made so that they can be thrown. Until the game closes. */
    private static boolean dummiesFly;

    /** Under this name {@link HudPositions} keeps the tab that was open last, as it keeps the look of a part. */
    private static final String TAB = HudSpots.TOOLS + "_tab";

    /** Until then the button "Copy" says that it has copied. */
    private static final long COPIED_MILLIS = 2000L;
    /** Minecraft's own switch of F3 + B, which also works without test mode. Epic Fight draws the boxes of a blow with it. */
    private static final ClientSwitch HIT_BOXES = ClientSwitch.ofTheGame("hitboxes", "Hit boxes", "The boxes of every body and of your blows, as F3 + B shows them",
        () -> Minecraft.getInstance().getEntityRenderDispatcher().shouldRenderHitBoxes(),
        () -> Minecraft.getInstance().getEntityRenderDispatcher().setRenderHitBoxes(!Minecraft.getInstance().getEntityRenderDispatcher().shouldRenderHitBoxes()));
    /** Every fighter on this screen, his body only: the blow and the length of the pause are the same without it. */
    static final ClientSwitch BALANCE = ClientSwitch.of("balance", "Balance", "In the pause after a blow a fighter works to keep his balance");
    /** Two places of the camera this close are the same one: its smallest step is a fifth of a block. */
    private static final double CAMERA_STEP_SAME = 0.01;
    private static long copiedAt = -COPIED_MILLIS;

    /**
     * What is pressed again and again stands on one tab, the first: what the tester fights with and whom. So none of it is further
     * away than before there were tabs.
     */
    static ButtonGrid grid() {
        // Named before its rows, so that the buttons of the row "Look" can ask which look it has.
        ButtonGrid menu = new ButtonGrid();
        ButtonGrid grid = menu
            .threeViews()
            .signs(MenuSigns::of)
            .tabs(() -> HudPositions.look(TAB), id -> {
                HudPositions.setLook(TAB, id);
                HudPositions.save();
            })
            .row("Test mode", List.of(
                command("On", "The test windows, and every fight counts: in creative and with any mob too", "test", TestPanelHud::isOn)))
            // The same choice as the two arrows of the title bar, which nothing on the menu points to.
            .row("Look", List.of(
                look(menu, ButtonGrid.View.SIGNS_AND_WORDS, "Signs + words", "Every button with its sign beside its words: the look nobody had to choose"),
                look(menu, ButtonGrid.View.WORDS, "Words", "Every button with its words alone"),
                look(menu, ButtonGrid.View.SIGNS, "Signs", "Signs alone: a group stands in one row, and the name comes when the mouse rests on a sign")))
            .tab("set", "Set")
            .row(UiIcon.ENDLESS, List.of(
                named(TestSwitch.ENDLESS_HEALTH).showing(TestSigns.HEALTH),
                named(TestSwitch.ENDLESS_FOOD).showing(TestSigns.FOOD),
                named(TestSwitch.ENDLESS_STAMINA).showing(TestSigns.STAMINA),
                forSorcerers(named(TestSwitch.ENDLESS_FOCUS)).showing(TestSigns.FOCUS),
                forSorcerers(named(TestSwitch.ENDLESS_ENERGY)).showing(TestSigns.ENERGY),
                forSorcerers(named(TestSwitch.NO_COOLDOWNS)).showing(TestSigns.COOLDOWNS)))
            .row("Path", List.of(
                command("Human", "A player without cursed energy", "path human", () -> view().path() == SorceryPath.HUMAN),
                command("Sorcerer", "Cursed energy and its styles", "path sorcerer", () -> view().path() == SorceryPath.SORCERER)))
            .row("Style", List.of(
                style(FightingStyle.DIVERGENT), style(FightingStyle.STEP_IN), style(FightingStyle.BRACED), style(FightingStyle.FOLDING)))
            .row("Step", List.of(step("Lag", StyleStep.LAG), step("Echo", StyleStep.ECHO), step("Rhythm", StyleStep.RHYTHM), step("Mastery", StyleStep.MASTERY),
                step("Black Flash", StyleStep.BLACK_FLASH)))
            .row("Dummy", List.of(
                dummy("Stands", "A dummy that never dies", "dummy"),
                dummy("Can die", "A dummy that dies and comes back: kills on it count", "dummy mortal"),
                dummy("Cursed", "The same as a Cursed mob", "dummy cursed"),
                button("Flies", "The next dummy of these three can be thrown: it flies, falls and lies like an enemy, and is back at its place once nobody has hit it for a while (how long: Config, Dummy comes back). "
                    + "Off: nothing moves a dummy", () -> null, () -> dummiesFly, () -> dummiesFly = !dummiesFly),
                command("Shoots", "A dummy that never dies and shoots arrows straight ahead (how often: Config, Dummy shot pace). It faces you: step aside", "dummy shooter", () -> false),
                command("Remove", "Takes the dummies near you away", "dummy remove", () -> false)))
            .tab("skills", "Skills")
            .row("Skill tree", List.of(
                forSorcerers(serverSwitch("Whole tree", TestSwitch.WHOLE_TREE))))
            .row("Skill key", List.of(
                forSorcerers(serverSwitch("Outburst", TestSwitch.OUTBURST)),
                forSorcerers(serverSwitch("Thorns", TestSwitch.THORNS)),
                forSorcerers(serverSwitch("Redirect", TestSwitch.REDIRECT)),
                forSorcerers(serverSwitch("Ricochet", TestSwitch.RICOCHET)),
                forSorcerers(serverSwitch("Pierce", TestSwitch.PIERCE))))
            .row("Variations", List.of(
                forSorcerers(serverSwitch("Stored pulse", TestSwitch.STORED_PULSE)),
                forSorcerers(serverSwitch("Shock slow", TestSwitch.SHOCK_SLOW)),
                forSorcerers(serverSwitch("Crushing touch", TestSwitch.CRUSHING_TOUCH)),
                forSorcerers(serverSwitch("Phantom reach", TestSwitch.PHANTOM_REACH))))
            .row("", List.of(
                forSorcerers(serverSwitch("Implosion", TestSwitch.IMPLOSION)),
                forSorcerers(serverSwitch("Instant pulse", TestSwitch.INSTANT_PULSE)),
                forSorcerers(serverSwitch("Blast escape", TestSwitch.BLAST_ESCAPE)),
                forSorcerers(serverSwitch("Phantom slip", TestSwitch.PHANTOM_SLIP))))
            .row("", List.of(
                forSorcerers(serverSwitch("Phantom wall", TestSwitch.PHANTOM_WALL)),
                forSorcerers(serverSwitch("Wall crush", TestSwitch.WALL_CRUSH))))
            .row("", List.of(
                forSorcerers(serverSwitch("Any blood", TestSwitch.ANY_BLOOD_PAYS)),
                forSorcerers(serverSwitch("Fury", TestSwitch.DEBTORS_FURY))))
            .row("", List.of(
                forSorcerers(serverSwitch("Arrow catch", TestSwitch.ARROW_CATCH)),
                forSorcerers(serverSwitch("Scatter", TestSwitch.SCATTER))))
            .row("Movement", List.of(
                forSorcerers(serverSwitch("Cursed dash", TestSwitch.QUICK_LEGS)),
                forSorcerers(serverSwitch("Cursed dodges", TestSwitch.QUICK_DODGES)),
                forSorcerers(serverSwitch("Cursed sprint", TestSwitch.CURSED_RUN)),
                forSorcerers(serverSwitch("Cursed jump", TestSwitch.CURSED_JUMP)),
                forSorcerers(serverSwitch("Soft landing", TestSwitch.SOFT_LANDING))))
            .row("", List.of(
                forSorcerers(serverSwitch("Air pushes", TestSwitch.AIR_PUSHES)),
                forSorcerers(serverSwitch("Push stops fall", TestSwitch.PUSH_STOPS_FALL)),
                forSorcerers(serverSwitch("Jump at enemy", TestSwitch.JUMP_AT_ENEMY))))
            .row("Rubble", List.of(
                forSorcerers(serverSwitch("Rubble", TestSwitch.RUBBLE)),
                forSorcerers(serverSwitch("Big chunk", TestSwitch.RUBBLE_CHUNK))))
            .row("Skills", List.of(
                forSorcerers(serverSwitch("Started goes on", TestSwitch.STARTED_GO_ON)),
                forSorcerers(serverSwitch("Timed hit", TestSwitch.TIMED_HIT)),
                forSorcerers(serverSwitch("Break free", TestSwitch.BREAK_FREE)),
                forSorcerers(serverSwitch("Borrowed time", TestSwitch.BORROWED_TIME))))
            .row("", List.of(
                forSorcerers(serverSwitch("Rebound", TestSwitch.REBOUND)),
                forSorcerers(serverSwitch("Off the wall", TestSwitch.REBOUND_OFF_WALL)),
                forSorcerers(serverSwitch("Warding ring", TestSwitch.WARDING_RING))))
            .row("", List.of(
                forSorcerers(serverSwitch("Energy surge", TestSwitch.ENERGY_SURGE)),
                forSorcerers(serverSwitch("Surge back", TestSwitch.SURGE_BACK)),
                forSorcerers(serverSwitch("Cursed presence", TestSwitch.CURSED_PRESENCE))))
            .row("", List.of(
                forSorcerers(serverSwitch("Cursed shroud", TestSwitch.CURSED_SHROUD)),
                forSorcerers(serverSwitch("Cursed sense", TestSwitch.CURSED_SENSE))))
            .row("", List.of(
                forSorcerers(serverSwitch("Surface stride", TestSwitch.SURFACE_STRIDE)),
                forSorcerers(serverSwitch("Wall vault", TestSwitch.WALL_VAULT)),
                forSorcerers(serverSwitch("Sky hang", TestSwitch.SKY_HANG))))
            .row("", List.of(
                forSorcerers(serverSwitch("Heavy ground", TestSwitch.HEAVY_GROUND)),
                forSorcerers(serverSwitch("Living bomb", TestSwitch.LIVING_BOMB)),
                forSorcerers(serverSwitch("Air master", TestSwitch.AIR_MASTER))))
            .row("", List.of(
                forSorcerers(serverSwitch("Feint", TestSwitch.AFTERIMAGE_FEINT)),
                forSorcerers(serverSwitch("Risk vow", TestSwitch.RISK_VOW)),
                forSorcerers(serverSwitch("No guard", TestSwitch.NO_GUARD_VOW))))
            .row("Ancient Vow", List.of(
                forSorcerers(serverSwitch("Still Core", TestSwitch.STILL_CORE)),
                forSorcerers(serverSwitch("Ash and Blood", TestSwitch.ASH_AND_BLOOD)),
                forSorcerers(serverSwitch("Weightless", TestSwitch.WEIGHTLESSNESS))))
            .row("", List.of(
                forSorcerers(serverSwitch("Blind Sight", TestSwitch.BLIND_SIGHT)),
                forSorcerers(serverSwitch("Overtime", TestSwitch.OVERTIME)),
                forSorcerers(serverSwitch("Crushing Tide", TestSwitch.CRUSHING_TIDE))))
            .tab("fight", "Fight")
            .row("Fight", List.of(
                forSorcerers(serverSwitch("Focus specials", TestSwitch.STRENGTHENED)),
                button("Voices", withCommand(TestSwitch.VOICES.effect(), "test " + TestSwitch.VOICES.word()), TestTools::noVoices,
                    () -> isOn(TestSwitch.VOICES), () -> run("test " + TestSwitch.VOICES.word())),
                button("Dig blocks", withCommand("The left button breaks blocks in battle mode", "test blocks"),
                    TestTools::noCommands, BattleDig::isOn, BattleDig::flip)))
            .row("Weapons", List.of(forSorcerers(serverSwitch("Weapon styles", TestSwitch.WEAPON_STYLES))))
            .row("Defense", List.of(
                forSorcerers(serverSwitch("Perfect dodge", TestSwitch.PERFECT_DODGE)),
                forSorcerers(serverSwitch("Answer stance", TestSwitch.ANSWER_STANCE)),
                forSorcerers(serverSwitch("Energy block", TestSwitch.BLOCK_ENERGY)),
                StillInTheStance.SWITCH.button(),
                StanceEntries.SWITCH.button(),
                forSorcerers(serverSwitch("Fight stance", TestSwitch.STANCE_IN_FIGHT)),
                forSorcerers(serverSwitch("Attack zone now", TestSwitch.ZONE_AT_ONCE))))
            .row("Black Flash", List.of(
                forSorcerers(serverSwitch("Black Flash", TestSwitch.BLACK_FLASH)),
                forSorcerers(serverSwitch("Full gauge", TestSwitch.ENDLESS_FLASH)),
                forSorcerers(serverSwitch("Series end", TestSwitch.SERIES_FLASH)),
                forSorcerers(serverSwitch("First flash", TestSwitch.FIRST_FLASH))))
            .row("Zone", List.of(
                forSorcerers(serverSwitch("Zone", TestSwitch.ZONE)),
                forSorcerers(serverSwitch("Zone specials", TestSwitch.ZONE_SPECIALS)),
                forSorcerers(serverSwitch("Zone waits", TestSwitch.ZONE_WAITS)),
                forSorcerers(serverSwitch("Flash check", TestSwitch.FLASH_CHECK)),
                ZoneMusic.SWITCH.button(),
                forSorcerers(serverSwitch("Endless Zone", TestSwitch.ZONE_ENDLESS))))
            .tab("specials", "Specials");
        for (SpecialCard card : SpecialCard.all()) {
            if (!PutAside.is(card.move())) {
                grid.row(FightLogText.moveName(card.move().id()), card.forms().stream().map(form -> form(new SpecialForms.Cell(card.move(), form))).toList());
            }
        }
        grid.tab("config", "Config")
            .row("Profile", List.of(
                profile("Balanced", "Fair beside vanilla Minecraft and Epic Fight: the fist begins weak and grows with the steps", BalanceProfile.BALANCED),
                profile("Canon", "The main character: harder blows, more energy, Focus and stamina, and Black Flashes that come sooner", BalanceProfile.CANON)))
            .row("Freeze", List.of(freeze("Short", HitStopSet.SHORT), freeze("Medium", HitStopSet.MEDIUM), freeze("Long", HitStopSet.LONG)))
            .row("Dash, run hit", List.of(
                lengths("As usual", "The dash goes as far as the hit out of a run: strike, or only come closer", RunLengths.USUAL),
                lengths("Old dash", "The dash as short as before: Base 3 blocks, the Brawler 4, the Trickster 3.6. The hit out of a run goes on further", RunLengths.OLD_DASH),
                lengths("Both short", "The hit out of a run goes only as far as the old dash. The feet slide a little", RunLengths.BOTH_SHORT)));
        for (TestDial each : TestDial.values()) {
            grid.row(dial(each));
        }
        return grid
            .row("All", List.of(
                button("Copy my numbers", "Copies every number you have changed as text: paste it into a message", () -> null,
                    () -> Util.getMillis() - copiedAt < COPIED_MILLIS, TestTools::copy),
                button("Reset all", withCommand("Gives back the usual number of every row here", "test set " + TestDial.USUAL),
                    () -> TestDial.areAllUsual() ? "Everything here is as usual" : noCommands(), () -> false, () -> run("test set " + TestDial.USUAL))))
            .tab("view", "View")
            .row("Camera", List.of(
                button("On", withCommand("Epic Fight's camera over the shoulder, with a crosshair. It is Epic Fight's own setting and counts for every weapon", "test camera"),
                    () -> first(noCommands(), ShoulderCamera.whyNot()), ShoulderCamera::isOn, ShoulderCamera::flip),
                camera("Left", "The camera stands over the left shoulder: for a wall at your right", "left",
                    ShoulderCamera::isLeft, () -> ShoulderCamera.shoulder(true)),
                camera("Right", "The camera stands over the right shoulder: for a wall at your left", "right",
                    () -> !ShoulderCamera.isLeft(), () -> ShoulderCamera.shoulder(false)),
                camera("Body turns", "Your body follows the crosshair, as without this camera. Off: the mouse goes round you, and you turn where you walk", "body",
                    ShoulderCamera::bodyFollows, ShoulderCamera::flipBody)))
            .row("Place", List.of(
                place("Close", "Two blocks behind you: fist and enemy large", "close", ShoulderView.CLOSE),
                place("Shoulder", "Three blocks behind you, a body's width beside your head: the usual place", "shoulder", ShoulderView.SHOULDER),
                place("High", "Farther and higher, for a crowd: whoever stands behind you is in the picture", "high", ShoulderView.HIGH)))
            .row(cameraDial("Behind", "How far behind your head the camera stands", "behind",
                new UiDial.Range(ShoulderView.BEHIND_MIN, ShoulderView.BEHIND_MAX, ShoulderView.BEHIND_STEP, ShoulderView.SHOULDER.behind()),
                ShoulderCamera::behind, ShoulderCamera::behind))
            .row(cameraDial("Beside", "How far beside your head the camera stands, on the side of the shoulder", "beside",
                new UiDial.Range(ShoulderView.BESIDE_STEP, ShoulderView.BESIDE_MAX, ShoulderView.BESIDE_STEP, ShoulderView.SHOULDER.beside()),
                ShoulderCamera::beside, ShoulderCamera::beside))
            .row(cameraDial("Above", "How far above your eyes the camera stands. A low ceiling pulls a high camera in", "above",
                new UiDial.Range(ShoulderView.ABOVE_MIN, ShoulderView.ABOVE_MAX, ShoulderView.ABOVE_STEP, ShoulderView.SHOULDER.above()),
                ShoulderCamera::above, ShoulderCamera::above))
            .row("Shown", List.of(HIT_BOXES.button(), ZoneArrows.SHOWN.button(), FocusCueSign.SHOWN.button(), FocusCueSign.TOO_LITTLE.button(), SpecialSlotIcon.STAMPS.button(), BALANCE.button()))
            .row("", List.of(JumpChargeSign.SHOWN.button(), SkillRestsSign.SHOWN.button()))
            .tab("effects", "Effects")
            .row("All", List.of(
                button("All on", "Every effect and sign of this page is drawn, as a player has it", EffectSwitches.HITS.button().problem(), () -> EffectSwitches.areAll(true), () -> EffectSwitches.switchAll(true)),
                button("All off", "Nothing of this page is drawn: the fight without effects", EffectSwitches.HITS.button().problem(), () -> EffectSwitches.areAll(false), () -> EffectSwitches.switchAll(false))))
            .row("Blows", List.of(EffectSwitches.HITS.button(), EffectSwitches.FIRE.button(), EffectSwitches.TIMED_HIT.button(), EffectSwitches.DODGE.button()))
            .row("", List.of(EffectSwitches.TIMED_FIRE.button(), EffectSwitches.TORN_MOBS.button(), EffectSwitches.FLOOR_PRESS.button(), EffectSwitches.READY_ANSWER.button()))
            .row("Specials", List.of(EffectSwitches.WIND_UP.button(), EffectSwitches.TORN_AIR.button(), EffectSwitches.RUSH_LINES.button(), EffectSwitches.LEAP_DUST.button()))
            .row("", List.of(EffectSwitches.THROWN_WAY.button(), EffectSwitches.WALL_STAR.button(), EffectSwitches.FURROW.button(), EffectSwitches.PUSHED_AIR.button()))
            .row("Energy", List.of(EffectSwitches.AURA.button(), EffectSwitches.AURA_IN_MOVES.button(), EffectSwitches.BODY_FIRE.button(), EffectSwitches.FOCUS_FLARE.button()))
            .row("Spending", List.of(EffectSwitches.BRIGHT_LINE.button(), EffectSwitches.FOCUS_BODY.button(), EffectSwitches.SKILL_LIMBS.button()))
            .row("Jump", List.of(EffectSwitches.JUMP_LEGS.button(), EffectSwitches.AIR_PUSHES.button(), EffectSwitches.JUMP_AIM.button()))
            .row("Skills", List.of(EffectSwitches.SKILL_KEY.button(), EffectSwitches.OUTBURST.button(), EffectSwitches.THORNS.button(), EffectSwitches.BREAK_FREE.button()))
            .row("", List.of(EffectSwitches.QUICK_LEGS.button(), EffectSwitches.REDIRECT.button(), EffectSwitches.REBOUND.button(), EffectSwitches.BORROWED_TIME.button()))
            .row("", List.of(EffectSwitches.PIERCE.button(), EffectSwitches.RICOCHET.button(), EffectSwitches.RUBBLE.button(), EffectSwitches.AFTERIMAGE.button()))
            .row("", List.of(EffectSwitches.WARDING_RING.button(), EffectSwitches.CURSED_SHROUD.button(), EffectSwitches.CURSED_SENSE.button()))
            .row("", List.of(EffectSwitches.SURFACE_STRIDE.button(), EffectSwitches.HEAVY_GROUND.button(), EffectSwitches.SOUND_RINGS.button()))
            .row("Yourself", List.of(EffectSwitches.HEART.button(), EffectSwitches.COLORS.button(), EffectSwitches.SIDE.button(), EffectSwitches.PUSH.button()))
            .row("Black Flash", List.of(EffectSwitches.FLASH.button(), EffectSwitches.FLASH_VIEW.button(), EffectSwitches.FLASH_SPARKS.button(), EffectSwitches.ZONE_WINGS.button()))
            .row("", List.of(EffectSwitches.FLASH_GAUGE.button(), EffectSwitches.ZONE_WIRE.button(), EffectSwitches.PICKED.button()))
            .row("", List.of(EffectSwitches.FLASH_THROUGH.button(), EffectSwitches.FLASH_RINGS.button(), EffectSwitches.FLASH_GROUND.button()))
            .row("", List.of(EffectSwitches.FLASH_TRAILS.button(), EffectSwitches.FLASH_TORN.button(), EffectSwitches.IMPACT_FRAMES.button()))
            .row("", List.of(EffectSwitches.ONE_LIGHTNING.button()))
            .row(EffectSwitches.SPARKS_COUNT.dial())
            .row(EffectSwitches.SPARKS_BEFORE.dial())
            .row(EffectSwitches.SPARKS_LAST.dial())
            .row("Sounds", List.of(EffectSwitches.DODGE_SOUND.button(), EffectSwitches.ENERGY_VOICE.button(), EffectSwitches.FOCUS_AGAIN.button(), EffectSwitches.GUARD_GLASS.button()))
            .row("", List.of(EffectSwitches.FINAL_CHARGE.button(), EffectSwitches.FINAL_HEART.button(), EffectSwitches.HEAVY_HITS.button(), EffectSwitches.REFUSED.button()))
            .row("", List.of(EffectSwitches.FLASH_READY.button(), EffectSwitches.FLASH_HIT.button(), EffectSwitches.CATCH_SOUND.button(), EffectSwitches.PARRY_SLIP.button()))
            .row("", List.of(EffectSwitches.SPECIAL_NOT_READY.button(), EffectSwitches.SPARK_TICK.button(), EffectSwitches.ENERGY_KEY_SOUND.button(), EffectSwitches.JUMP_LOW.button()))
            .row("", List.of(EffectSwitches.SOUND_SET.button(), EffectSwitches.RINGS_SOUND.button(), EffectSwitches.THROW_SOUND.button(), EffectSwitches.ZONE_BEGINS_SOUND.button()))
            .row("", List.of(EffectSwitches.ZONE_ENDS_SOUND.button(), EffectSwitches.FOCUS_GOES_IN_SOUND.button(), EffectSwitches.FOCUS_LANDS_SOUND.button()))
            .row("", List.of(EffectSwitches.SPECIAL_HITS.button(), EffectSwitches.SPECIAL_DEPTH.button(), EffectSwitches.LEG_SWING.button()))
            .row("", List.of(EffectSwitches.COMES_DOWN.button(), EffectSwitches.SPECIAL_VOICE.button()))
            .row("Others", List.of(EffectSwitches.CURSED_MOBS.button(), EffectSwitches.ON_THE_FLOOR.button(), EffectSwitches.PLAIN_BLOCK.button(), EffectSwitches.PLAIN_PARRY.button()))
            .row("", List.of(EffectSwitches.ENERGY_EDGE.button(), EffectSwitches.NEW_STEP.button(), EffectSwitches.DUST.button(), EffectSwitches.SMALL_OWN_WINGS.button()))
            .row("", List.of(EffectSwitches.BURNING_NAMES.button(), BrawlerColour.RED.button(), EffectSwitches.ENERGY_WALL.button(), EffectSwitches.KEY_FIRE.button(),
                EffectSwitches.SPECIAL_FRAMES.button()))
            .tab("more", "More")
            .row("All", List.of(
                button("Reset all", withCommand("Every switch the server keeps is as a player has it: the tabs Skills and Fight, the endless meters and the cooldowns. Otherwise they are kept when you leave the world", "test reset"),
                    () -> TestPanelHud.received().changed().isEmpty() ? "Every switch is as usual" : noCommands(), () -> false, () -> run("test reset"))))
            .row("Windows", List.of(
                window("Values", "Every value the mod keeps about you", HudSpots.PANEL),
                window("Fight log", "The last hits, blocks and stuns", HudSpots.LOG),
                button("Enemy", withCommand(TestSwitch.ENEMY_STATUS.effect(), "test " + TestSwitch.ENEMY_STATUS.word()), TestTools::noCommands,
                    TestTools::seesEnemy, TestTools::enemyWindow)))
            .row("Book", List.of(
                serverSwitch("All goals", TestSwitch.ALL_GOALS),
                button("Lightning", withCommand("Opens the book: one black lightning after the other", "test lightning"),
                    SorceryBookScreen::whyNoCracks, () -> false, SorceryBookScreen::openToSeeCracks)))
            .problem(MenuCommands::problem);
    }

    private static UiDial dial(TestDial which) {
        String line = "test set " + which.word() + " ";
        return new UiDial(which.shownName(), withCommand(which.effect(), line + "<number>"), TestTools::noCommands,
            new UiDial.Range(which.min(), which.max(), which.step(), which.usual()), which::number, which::isUsual,
            number -> which.words(number, view().fightingStyle()), number -> run(line + number), () -> run(line + TestDial.USUAL));
    }

    /** A button for the shoulder camera: it lights up, and can be pressed, only while that camera is on. */
    private static ButtonGrid.Button camera(String words, String hint, String word, BooleanSupplier lit, Runnable action) {
        return button(words, withCommand(hint, "test camera " + word), TestTools::noCamera, () -> ShoulderCamera.isOn() && lit.getAsBoolean(), action);
    }

    private static ButtonGrid.Button place(String words, String hint, String word, ShoulderView.Place place) {
        return camera(words, hint, word, () -> ShoulderCamera.isAt(place), () -> ShoulderCamera.place(place));
    }

    /** A number of the camera's place, in blocks. Epic Fight keeps it, so nothing goes to the server. */
    private static UiDial cameraDial(String name, String hint, String word, UiDial.Range range, DoubleSupplier number, DoubleConsumer set) {
        return new UiDial(name, withCommand(hint, "test camera " + word + " <blocks>"), TestTools::noCamera, range, number,
            () -> Math.abs(number.getAsDouble() - range.usual()) < CAMERA_STEP_SAME, TestTools::blocks, set, () -> set.accept(range.usual()));
    }

    private static String blocks(double number) {
        return NumberText.oneDecimal((float) number) + " blocks";
    }

    /** Why a button of the camera's place does nothing, or null. */
    private static String noCamera() {
        return first(noCommands(), ShoulderCamera.whyNoPlace());
    }

    private static String first(String problem, String otherwise) {
        return problem != null ? problem : otherwise;
    }

    private static void copy() {
        Minecraft.getInstance().keyboardHandler.setClipboard(TestDial.changed(view().fightingStyle()));
        copiedAt = Util.getMillis();
    }

    /**
     * Whether F7 shows the menu: to whoever may use it, also while test mode is off, because the menu switches
     * it on. In a world without cheats it is there with test mode, and says why its buttons do nothing.
     */
    static boolean isOffered() {
        return SorceryCommand.debugIsRegistered() && Minecraft.getInstance().player != null && (noCommands() == null || TestPanelHud.isOn());
    }

    private static ButtonGrid.Button button(String words, String hint, Supplier<String> problem, BooleanSupplier lit, Runnable action) {
        return new ButtonGrid.Button(words, hint, problem, lit, action);
    }

    private static String withCommand(String hint, String line) {
        return hint + ".\n/sorcery " + line;
    }

    private static ButtonGrid.Button command(String words, String hint, String line, BooleanSupplier lit) {
        return button(words, withCommand(hint, line), TestTools::noCommands, lit, () -> run(line));
    }

    /** One of the three dummies, as the button "Flies" says: nailed to its place, or one that can be thrown. */
    private static ButtonGrid.Button dummy(String words, String hint, String line) {
        return button(words, withCommand(hint, line + " [flying]"), TestTools::noCommands, () -> false, () -> run(dummiesFly ? line + " flying" : line));
    }

    private static ButtonGrid.Button serverSwitch(String words, TestSwitch which) {
        return command(words, which.effect(), "test " + which.word(), () -> isOn(which));
    }

    /** A switch whose button shows a sign: the hint begins with its name. */
    private static ButtonGrid.Button named(TestSwitch which) {
        return command(which.shownName(), which.shownName() + "\n" + which.effect(), "test " + which.word(), () -> isOn(which));
    }

    /** One of the three looks of the menu itself: lit while the menu has it, and kept like a choice made with the arrows. */
    private static ButtonGrid.Button look(ButtonGrid menu, ButtonGrid.View view, String words, String hint) {
        return button(words, hint + ". The two arrows in the title of this window do the same", () -> null, () -> menu.view() == view, () -> {
            TestUiClient.showTestView(view.id());
            HudPositions.save();
        });
    }

    private static ButtonGrid.Button step(String words, StyleStep step) {
        return forSorcerers(command(words, "The step " + words + ", its goals from zero", "stage " + step.id(), () -> view().styleStep() == step));
    }

    /** One form of a special: lit while he has it. */
    private static ButtonGrid.Button form(SpecialForms.Cell cell) {
        String words = switch (cell.form()) {
            case ORDINARY -> "Ordinary";
            case WITH_FOCUS -> "Focus";
            case IN_THE_ZONE -> "Zone";
            case BLACK_FLASH -> "Black Flash";
        };
        String hint = switch (cell.form()) {
            case ORDINARY -> "Off: the key gives nothing where this special would come, with Focus or without";
            case WITH_FOCUS -> "What it becomes with Focus. Off: it stays as it is, with the late second impact";
            case IN_THE_ZONE -> "The other move that it is in the Zone. Off: the special of everywhere";
            case BLACK_FLASH -> "Off: a full gauge waits for another special";
        };
        return forSorcerers(command(words, hint, "test " + cell.word(), () -> TestPanelHud.isOn() && !TestPanelHud.received().formsOff().contains(cell.word())));
    }

    private static ButtonGrid.Button freeze(String words, HitStopSet set) {
        return command(words, "How long the picture stands still at a hit. Works from the next hit on", "test freeze " + set.word(),
            () -> SorceryConfig.HIT_STOP.hitStopSet().filter(set::equals).isPresent());
    }

    /** The balance profile is one for the whole world, so the button is lit for every tester, whoever pressed it. */
    private static ButtonGrid.Button profile(String words, String hint, BalanceProfile which) {
        return command(words, hint + ". For everyone in this world, from the next hit on", "config profile " + which.id(),
            () -> SorceryConfig.BALANCE.profile() == which);
    }

    private static ButtonGrid.Button lengths(String words, String hint, RunLengths which) {
        return command(words, hint, "test length " + which.word(), () -> RunLengths.now().filter(which::equals).isPresent());
    }

    private static ButtonGrid.Button style(FightingStyle style) {
        return forSorcerers(command(style.shownName(), "The fighting style of your bare hands", "style " + style.commandWord(),
            () -> view().fightingStyle() == style));
    }

    /** The same button, which a Human cannot press, because for them it would light up and do nothing. What is on can be switched off. */
    private static ButtonGrid.Button forSorcerers(ButtonGrid.Button button) {
        return button(button.words(), button.hint(), () -> {
            String problem = button.problem().get();
            return problem != null || view().isSorcerer() || button.lit().getAsBoolean() ? problem
                : "Only for a Sorcerer: Set, Path, Sorcerer";
        }, () -> button.lit().getAsBoolean(), button.action());
    }

    /** A window that is there in test mode, until it is closed with its own X or here. */
    private static ButtonGrid.Button window(String words, String hint, String id) {
        BooleanSupplier seen = () -> TestPanelHud.isOn() && !HudPositions.isHidden(id);
        return button(words, hint, TestTools::noCommands, seen, () -> {
            HudPositions.setHidden(id, seen.getAsBoolean());
            HudPositions.save();
            TestPanelHud.askFor();
        });
    }

    private static boolean seesEnemy() {
        return isOn(TestSwitch.ENEMY_STATUS) && !HudPositions.isHidden(HudSpots.ENEMY);
    }

    private static void enemyWindow() {
        boolean closed = HudPositions.isHidden(HudSpots.ENEMY);
        // Closed with its own X earlier: a button that lights up and shows nothing would look broken.
        HudPositions.setHidden(HudSpots.ENEMY, false);
        HudPositions.save();
        if (!closed || !isOn(TestSwitch.ENEMY_STATUS)) {
            run("test " + TestSwitch.ENEMY_STATUS.word());
        }
    }

    private static boolean isOn(TestSwitch which) {
        return which.isOnIn(TestPanelHud.received());
    }

    /** Why the buttons do nothing in this world, or null when they work: the same right as for the commands. */
    static String noCommands() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.hasPermissions(Commands.LEVEL_GAMEMASTERS) ? null : "Needs a world with cheats on";
    }

    private static String noVoices() {
        return SorceryConfig.WORLD.hintsEnabled.get() ? noCommands() : "Hints are off in the config (hints.enabled), so nobody says a line";
    }

    private static void run(String line) {
        PacketDistributor.sendToServer(new MenuCommandPayload(line));
    }

    private static SorceryView view() {
        return SorceryPlayers.view(Minecraft.getInstance().player);
    }
}
