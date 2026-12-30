package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.ui.ClientNumber;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.client.ui.UiDial;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import java.util.List;

/**
 * The switches of the effects on the tab "Effects" of the test menu, one for each group, and those of the sounds
 * ({@link SwitchedSounds}). They stand apart from the effects because the menu makes its buttons before the game can load a class that draws.
 */
public final class EffectSwitches {
    private EffectSwitches() {}

    public static final ClientSwitch HITS = ClientSwitch.of("hits", "Hits", "The picture of a blow in the shape and the colour of its style, blue with Focus");
    public static final ClientSwitch FIRE = ClientSwitch.of("fire", "Fire", "Blue fire on the fists while the next blow carries Focus, and on the hand or foot that strikes; a special with Focus has a violet heart. Also what Final Blow drives through the enemy, and the blue line round a Brawler whom no light blow breaks off");
    public static final ClientSwitch AURA = ClientSwitch.of("aura", "Aura", "What cursed energy does round the body: blocks lift off while he takes his stance and run into his fists");
    public static final ClientSwitch AURA_IN_MOVES = ClientSwitch.of("aurause", "Aura in moves", "Blocks lift off round him as he calls the Focus, begins a special with Focus or an Outburst, and run into the limb that strikes; small violet blocks rise from his forearms as a parry fills the Focus. Off, the fire of the Focus is there at once");
    public static final ClientSwitch BODY_FIRE = ClientSwitch.of("bodyfire", "Burning body", "Small violet tongues at the edge of the whole body and a line round it, only while a special with Focus or a skill spends cursed energy");
    public static final ClientSwitch KEY_FIRE = ClientSwitch.of("keyfire", "Burns on a key", "The whole body burns very faintly while the skill key or the energy key is held and there is enough for it: violet for a skill, blue for the Focus");
    public static final ClientSwitch FOCUS_FLARE = ClientSwitch.of("focusflare", "Focus flares", "The whole body flares up in blue as the Focus is called; in the middle of a special it burns on until the special has grown stronger, and only then it turns violet");
    public static final ClientSwitch AFTERIMAGE = ClientSwitch.of("afterimage", "Afterimage", "Where a player vanishes his shape stays for a blink, pale violet, and falls apart into blocks. Only the picture: he vanishes all the same");
    public static final ClientSwitch TORN_MOBS = ClientSwitch.of("tornmobs", "Small mobs torn", "A tiny mob that a closing blow of the Brawler with Focus goes through comes apart in two halves with violet edges, and they fall to pieces. Off, it goes in the game's own puff. Only the picture: the rule is on the tab Fight");
    public static final ClientSwitch WIND_UP = ClientSwitch.of("windup", "Heavy wind-up", "Air is drawn in to the fist or the leg while a heavy special winds up, so that you see where it comes from. With Focus the fire shows it instead");
    public static final ClientSwitch TORN_AIR = ClientSwitch.of("tornair", "Torn air", "The arm or the leg of a special leaves a torn sheet of air along its way, in the shape and colour of the style. With Focus the fire does it instead");
    public static final ClientSwitch RUSH_LINES = ClientSwitch.of("rushlines", "Rush lines", "Speed lines round the body while a special carries it, as long as it is really fast");
    public static final ClientSwitch LEAP_DUST = ClientSwitch.of("leapdust", "Leaps: dust", "Dust where he pushes off for a leaping special, and more with stones where he comes down");
    public static final ClientSwitch FURROW = ClientSwitch.of("furrow", "Ploughed floor", "A groove behind the foot of a slide, and two behind the heels of whoever is driven backwards by Guard Crash");
    public static final ClientSwitch THROWN_WAY = ClientSwitch.of("thrownway", "Thrown body", "Speed lines behind somebody whom a special throws, and dust where he comes down");
    public static final ClientSwitch WALL_STAR = ClientSwitch.of("wallmark", "Hit a wall", "A star of cracks on the wall when somebody is thrown against it and stands stunned. Only the picture: the stun is there all the same");
    public static final ClientSwitch FLOOR_PRESS = ClientSwitch.of("floorpress", "Pressed dust", "A low ring of dust runs over the floor from a blow that breaks it. The broken blocks have their own setting in Epic Fight");
    public static final ClientSwitch PUSHED_AIR = ClientSwitch.of("pushedair", "Pushed air", "Two Hand Push sends broken rings of air ahead of the palms");
    public static final ClientSwitch READY_ANSWER = ClientSwitch.of("answered", "Caught blow", "The moment in which Brace takes a blow or Counter lets it go past, just before the answer");
    public static final ClientSwitch TIMED_HIT = ClientSwitch.of("glass", "Timed hit", "A timed hit has a picture of its own; off, it looks like another blow with Focus. Only the picture: the move itself is on the tab Skills");
    public static final ClientSwitch TIMED_FIRE = ClientSwitch.of("timedfire", "Timed hit: fire", "The blue fire of a timed hit goes through the enemy and out behind him; off, a lock closes round the fist and the glass in it breaks. Counts only while Timed hit is on");
    public static final ClientSwitch DODGE = ClientSwitch.of("dodge", "Perfect dodge", "He stays standing in white where he was, the blow goes through that and it runs back into him. Only the picture: his stamina and his dodge come back all the same");
    public static final ClientSwitch DODGE_SOUND = ClientSwitch.of("dodgesound", "Perfect dodge: sound", "The plates of a perfect dodge are heard: dry ticks as the blow goes through them and a soft knock as they come home. Only the sound: the picture has its own switch");
    public static final ClientSwitch CURSED_MOBS = ClientSwitch.of("curse", "Cursed mobs", "Red blocks that rise from a Cursed mob, and the glow of its eyes");
    public static final ClientSwitch HEART = ClientSwitch.of("heart", "Heartbeat", "At low health the edge of the picture closes in with every beat");
    public static final ClientSwitch COLORS = ClientSwitch.of("fade", "Fading colours", "Near death the world loses its colours, the effects keep theirs");
    public static final ClientSwitch SIDE = ClientSwitch.of("side", "Side of a blow", "A red bow at the side from which he was struck");
    public static final ClientSwitch PUSH = ClientSwitch.of("push", "Push", "The picture goes a little way in with his own heavy blow");
    public static final ClientSwitch ENERGY_EDGE = ClientSwitch.of("edges", "Energy at the edge", "Violet at the edge while cursed energy runs out, blue when the Focus is full");
    public static final ClientSwitch NEW_STEP = ClientSwitch.of("newstep", "New step", "Yellow and green arrows that shoot up when a player reaches a new step");
    public static final ClientSwitch FLASH = ClientSwitch.of("flash", "Black Flash", "Rings, bolts, the streak behind the fist, black clots, the broken ground and the mark on whom it hit. Only the picture: the move itself is on the tab Fight");
    public static final ClientSwitch FLASH_VIEW = ClientSwitch.of("flashview", "Dark picture", "While a Black Flash holds the two they are black figures, and their own picture turns grey and dark; only what is red stays red");
    public static final ClientSwitch FLASH_GAUGE = ClientSwitch.of("bolts", "Ink of the gauge", "The gauge of Black Flash: ink that rises round the special's slot, ink in the corners of your picture for half a second when it is full, and bolts on the fists for everybody");
    public static final ClientSwitch FLASH_SPARKS = ClientSwitch.of("sparks", "Sparks before it", "Just before a Black Flash sparks strike over your whole picture, the last two with a hard picture of outlines. The game's own setting Hide Lightning Flashes takes them away and leaves the dark");
    public static final ClientSwitch FLASH_THROUGH = ClientSwitch.of("flashthrough", "Bolts go through", "Black Flash: a hard star at the touch, then the bolts go straight through the enemy and a part comes back to you. Off, the old bolts to all sides");
    public static final ClientSwitch FLASH_RINGS = ClientSwitch.of("flashrings", "Rings come late", "Black Flash: the rings open shortly before the enemy is thrown, 1.0 s into a freeze of 1.4 s. Off, they open at the touch");
    public static final ClientSwitch FLASH_GROUND = ClientSwitch.of("flashground", "Into the ground", "A Black Flash that throws nobody has no rings, and its bolts run into the ground. Off, it looks like one that throws");
    public static final ClientSwitch FLASH_TRAILS = ClientSwitch.of("flashtrails", "Trail for everyone", "Everybody whom the blow of a Black Flash throws leaves a trail. Off, only the one who was struck by it");
    public static final ClientSwitch FLASH_TORN = ClientSwitch.of("flashtorn", "Torn picture", "Black Flash: the picture round the touch is torn for a quarter of a second. Needs Dark picture; Hide Lightning Flashes takes it away");
    public static final ClientSwitch IMPACT_FRAMES = ClientSwitch.of("impactframes", "Impact frames", "One strong move of each style shows a hard picture in two tones round the touch, for an instant: Flying Kick, Final Blow, Dropkick, Headbutt. Hide Lightning Flashes takes it away");
    public static final ClientNumber SPARKS_COUNT = ClientNumber.of("sparkscount", "Sparks", "How many sparks strike over your picture before a Black Flash. From two on one of them is bright, never more. When they last longer, fewer of them fit",
        new UiDial.Range(1.0, ScreenSpark.MOST, 1.0, 3.0), number -> Integer.toString((int) number));
    public static final ClientNumber SPARKS_BEFORE = ClientNumber.of("sparksbefore", "Begin before it", "How long before the blow the first spark strikes. Earlier than 0.4 s nobody knows whether one will come. When they do not fit into this time they begin earlier; one alone always strikes right before it",
        new UiDial.Range(0.10, 0.40, 0.05, 0.30), number -> NumberText.twoDecimals((float) number) + " s");
    public static final ClientNumber SPARKS_LAST = ClientNumber.of("sparkslast", "Each lasts", "How long each spark and each hard picture of outlines stands, before a Black Flash or at its blow. The same on every screen, fast or slow. At 0.15 s two of them fit before the blow, at 0.10 s three, at 0.05 s five",
        new UiDial.Range(0.05, 0.15, 0.05, 0.15), number -> NumberText.twoDecimals((float) number) + " s");
    public static final ClientSwitch ZONE_WIRE = ClientSwitch.of("zonewire", "Zone wire", "A lightning along the edge of your own picture while the Zone lasts; in the last two seconds it breaks. With One lightning off it is a thin wire");
    public static final ClientSwitch ONE_LIGHTNING = ClientSwitch.of("onelightning", "One lightning", "One black lightning at the edge of your own picture: a closed frame is the Zone, and corners thick with ink for half a second mean that the gauge of Black Flash is full. Off, a thin wire and red bolts out of the corners");
    public static final ClientSwitch ZONE_WINGS = ClientSwitch.of("zonewings", "Zone wings", "The black and red spikes, balls, tails or rings on his body while the Zone lasts, one for each second that is left; a blow tears one away. Which of them: the picture \"The Zone on your body\" at the right edge, with its two arrows. The Zone itself is on the tab Fight");
    /** Off for every player: to compare. So it is not one of {@link #ALL}. */
    public static final ClientSwitch SMALL_OWN_WINGS = ClientSwitch.offUntilAsked("smallwings", "Small own wings", "What the Zone puts on your own back is smaller (rings on the arms are not), so that it hides less of the enemy; other players still see them whole");

    public static final ClientSwitch PICKED = ClientSwitch.of("picked", "Picked enemy", "A small black triangle with a red edge over the enemy whom the Trickster has picked in the Zone, until the fist lands. Only you see it. Only the picture");

    public static final ClientSwitch SKILL_KEY = ClientSwitch.of("skillkey", "Skill key", "While the skill key is on and the bar holds the price of a skill, violet blocks rise from your own arms in first person. With Limbs at work off, the forearms are violet for everybody");
    public static final ClientSwitch SKILL_LIMBS = ClientSwitch.of("skilllimbs", "Limbs at work", "Violet are only the arms or the legs with which a skill works, and only while it does. Off, both forearms are violet for as long as the skill key is held");
    public static final ClientSwitch BRIGHT_LINE = ClientSwitch.of("brightline", "Bright line", "At the moment in which he spends cursed energy or a special takes the Focus a white line jumps out round the player, and then it is the thin one of the burning body");
    public static final ClientSwitch FOCUS_BODY = ClientSwitch.of("focusbody", "Focus lights him", "The whole player is blue for a blink as a special takes the Focus, so that an enemy sees what comes. Not for an ordinary attack with Focus");
    public static final ClientSwitch OUTBURST = ClientSwitch.of("outburst", "Outburst", "A ring of violet slabs that runs out of the floor to the edge of its reach. Only the picture, like all of this row: the skills themselves are on the tab Skills");
    public static final ClientSwitch THORNS = ClientSwitch.of("thorns", "Thorns", "Violet thorns that shoot out of the guard at whoever struck it, and what its variations show: the blow drawn in, the burst ahead, the rings round slow legs");
    public static final ClientSwitch BREAK_FREE = ClientSwitch.of("breakfree", "Breaking free", "Hoops round the body that burst, and a violet line for as long as no blow stuns him");
    public static final ClientSwitch QUICK_LEGS = ClientSwitch.of("quicklegs", "Cursed dash", "Violet legs in the quick dash, blocks that hang behind them, and prints on the floor");
    public static final ClientSwitch JUMP_LEGS = ClientSwitch.of("jumplegs", "Jump: legs fill", "The legs show the charge of a cursed jump: first only the heels sparkle, then the violet climbs, and both legs burn at a full one. Off, both are violet below the knee from the start");
    public static final ClientSwitch AIR_PUSHES = ClientSwitch.of("airpushes", "Jump: lit soles", "In the air a shoe is lit for each push off it that is left, and a plate of blocks stands under the foot that pushes, which breaks into a ring. Only the picture");
    public static final ClientSwitch JUMP_AIM = ClientSwitch.of("jumpaim", "Jump: at an enemy", "A cursed jump that goes at an enemy has a burning right fist; only you see the line round him and the blocks on the way. Only the picture");
    public static final ClientSwitch REDIRECT = ClientSwitch.of("redirect", "Redirect", "A violet bow that leads the blow into the other enemy, and a chain of blocks over the two while they fight each other");
    public static final ClientSwitch REBOUND = ClientSwitch.of("rebound", "Rebound", "Violet squares on the wall that sends an enemy back, and his tail; the seal in the air of the Phantom wall, and the bands of the Wall crush");
    public static final ClientSwitch BORROWED_TIME = ClientSwitch.of("debt", "Borrowed time", "The ring at the feet that is the clock, and a blade over the enemy for each blow that is owed");
    public static final ClientSwitch WARDING_RING = ClientSwitch.of("ring", "Warding ring", "The violet ring on the ground, and the burst at its edge when it parries. Without the picture it guards all the same");
    public static final ClientSwitch CURSED_SHROUD = ClientSwitch.of("shroud", "Cursed shroud", "The violet hoops that turn round a body while its shroud lasts");
    public static final ClientSwitch CURSED_SENSE = ClientSwitch.of("sense", "Cursed sense", "The violet outlines through walls and the thorn that points to the nearest Cursed mob");
    public static final ClientSwitch SURFACE_STRIDE = ClientSwitch.of("stride", "Surface stride", "The lit shoes while water carries somebody. Without them he runs over it all the same");
    public static final ClientSwitch SOUND_RINGS = ClientSwitch.of("soundrings", "Sound rings", "Blind Sight: the rings of whoever moves near you, through walls, and the violet haze behind them");
    public static final ClientSwitch HEAVY_GROUND = ClientSwitch.of("mire", "Heavy ground", "The dark circles on the ground that creep to the middle while it holds enemies");

    public static final ClientSwitch PIERCE = ClientSwitch.of("pierce", "Pierce", "Violet rays out of the enemy he hit into those beside him, and what its variations show: the rings that close round him, the fist that grows");
    public static final ClientSwitch RICOCHET = ClientSwitch.of("ricochet", "Ricochet", "Violet blocks at his palm as a shot turns round there, and the violet tail it flies off with; also the orb of the Arrow catch and the needles of Scatter");
    public static final ClientSwitch RUBBLE = ClientSwitch.of("rubble", "Rubble", "The violet square and the cracks where he tears the stone out, the veins that run through it as he charges it, and its pieces when it breaks. Only the picture: the stone itself is always seen");

    public static final ClientSwitch ON_THE_FLOOR = ClientSwitch.of("onfloor", "Energy on the floor", "Violet blocks where the wave of a Ground Blow with Focus runs, at the edge of the crater that stays, and where Base's second heel will come down");

    public static final ClientSwitch PLAIN_BLOCK = ClientSwitch.of("plainblock", "Plain block", "Grey plates, a hard line round the body and furrows at the heels when bare arms stop a blow, and a few plates at a shot");
    public static final ClientSwitch ENERGY_WALL = ClientSwitch.of("energywall", "Energy wall", "Violet blocks lock into a wall before a guard that the skill key feeds; a blow that the energy pays for knocks some out. Off, such a block looks like a plain one");
    public static final ClientSwitch PLAIN_PARRY = ClientSwitch.of("plainparry", "Plain parry", "A gold star and a gold blade the way the arm leads a parried blow or shot; gold blocks behind a shot he gets out of the way of");

    /** Off for every player: it is Epic Fight's own cloud, to compare. So it is not one of {@link #ALL}. */
    public static final ClientSwitch DUST = ClientSwitch.offUntilAsked("dust", "Dust", "Epic Fight's grey smoke over a floor that cracks widely, as it was before. Off, only stones fly");

    public static final ClientSwitch BURNING_NAMES = ClientSwitch.of("names", "Burning names", "On the Moves page the names of the specials break up and burn while the energy key is held. Off, they only change");
    public static final ClientSwitch SPECIAL_FRAMES = ClientSwitch.of("frames", "Special frames", "The frame round the special's icon says which special a press gives: it burns blue for the strengthened one, and it is bitten in black and red for the Zone special. Off, the frame is the same for all three");

    // Sounds, switched as they are about to be played (SwitchedSounds).
    public static final ClientSwitch ENERGY_VOICE = ClientSwitch.of("voice", "Voice of energy", "Cursed energy is heard where it is spent: at the Thorns, in the quick dash and under its steps, as an Outburst is taken and as it lands, at Pierce, the Ricochet, the Rubble and breaking free, and in the way into the plain style's stance. Off, that stance has the bowl of the Focus and the others are silent. The steps are heard only with the picture \"Cursed dash\" on");
    public static final ClientSwitch FOCUS_AGAIN = ClientSwitch.of("focusagain", "Focus arrives", "The bowl of the Focus is heard once more as the short second impact lands");
    public static final ClientSwitch GUARD_GLASS = ClientSwitch.of("guardglass", "Broken guard", "A guard that breaks is heard to break like thick glass. Off, Epic Fight's own sound for it");
    public static final ClientSwitch FINAL_CHARGE = ClientSwitch.of("charge", "Final Blow: charge", "A rising tone and a breath over the deep hum of Final Blow, so that the charge is heard on small speakers too. The moment of silence before the blow stays");
    public static final ClientSwitch FINAL_HEART = ClientSwitch.of("chargeheart", "Final Blow: heart", "A heart that quickens in the charge of Final Blow");
    public static final ClientSwitch HEAVY_HITS = ClientSwitch.of("heavyhits", "Heavy styles louder", "The ordinary hits of Base and Powerhouse at full loudness. Off, the quieter files");
    public static final ClientSwitch SPECIAL_NOT_READY = ClientSwitch.of("notready", "Special not ready", "Two dull knocks when the special key is pressed and that special still waits for its cooldown");
    public static final ClientSwitch SPARK_TICK = ClientSwitch.of("sparktick", "Sparks: tick", "Each spark before a Black Flash is heard, a little higher than the one before: a torn snap in set 2, a short dry tick in set 1");
    public static final ClientSwitch ENERGY_KEY_SOUND = ClientSwitch.of("keysound", "Energy on and off", "The skill key is heard as it lights the energy on the forearms, a short rise of its voice, and as it puts it out, a short fall");
    public static final ClientSwitch JUMP_LOW = ClientSwitch.of("jumplow", "Jump: bass by charge", "Under the burst of the cursed jump a deep push is heard, louder and lower the fuller the charge. Off, the burst alone, the same for every charge");
    public static final ClientSwitch SPECIAL_HITS = ClientSwitch.of("specialhits", "Specials: own hits", "The strong specials land with a sound of their own: kicks of Brawler and Trickster, fists out of a leap, the forehead, blows into the floor and Guard Crash. Off, they have the hit of their style");
    public static final ClientSwitch SPECIAL_DEPTH = ClientSwitch.of("specialdepth", "Specials: depth", "A deep push under the strong specials that throw nobody: both palms, the axe kick, Guard Crash, the fist of Zone Glide, and the Powerhouse's blows with both hands, his elbow, his shoulder and his answer");
    public static final ClientSwitch LEG_SWING = ClientSwitch.of("legswing", "Kicks: air", "A special that kicks tears the air longer than a fist does as its blow begins. Off, the same air for both");
    public static final ClientSwitch COMES_DOWN = ClientSwitch.of("comesdown", "Specials: landing", "After a leap of a special he is heard as he comes down, on his feet or on his back");
    public static final ClientSwitch SPECIAL_VOICE = ClientSwitch.of("specialvoice", "Specials: Focus", "Set 1: the voice of cursed energy is thrown forward with the blow of a special that the Focus pays for. In set 2 that is \"With Focus: hit\"");
    public static final ClientSwitch REFUSED = ClientSwitch.of("refused", "Refused key", "A quiet dull knock when the energy key goes on and the next blow will carry nothing");
    public static final ClientSwitch CATCH_SOUND = ClientSwitch.of("catchsound", "Answer stance: catch", "A blow that Base's answer stance catches is heard as the knock of the block with the dry grind of his soles. Off, the knock of a block alone");
    public static final ClientSwitch PARRY_SLIP = ClientSwitch.of("parryslip", "Trickster: parry slips", "The Trickster's parry of a shot, or of a blow from far, is heard as air that rushes past him. Off, the ring of a parry");
    public static final ClientSwitch FLASH_HIT = ClientSwitch.of("flashhit", "Black Flash: hit", "A Black Flash that lands is heard: near silence, a crack and one very low blow in set 2; a dry crack and thunder that breaks apart in set 1. Off, only the blow's own sound");
    public static final ClientSwitch FLASH_READY = ClientSwitch.of("flashready", "Full gauge", "The gauge of Black Flash is full: air is drawn in and cut off, then two dry knocks. Off, the game's own heartbeat");
    // The second set (SoundMoment). SPARK_TICK and FLASH_HIT silence their moment in both sets.
    public static final ClientSwitch SOUND_SET = ClientSwitch.of("soundset", "Sounds: set 2", "The second set of sounds, in the manner of the show: for a Black Flash and its sparks, rings and throw, the start and the end of the Zone, and a special with Focus. Off, the first set: the ticks and the thunder, and silence for the others");
    public static final ClientSwitch RINGS_SOUND = ClientSwitch.of("ringssound", "Rings: sound", "Set 2: the rings of a Black Flash are heard as they snap open");
    public static final ClientSwitch THROW_SOUND = ClientSwitch.of("throwsound", "Throw: sound", "Set 2: an enemy whom a Black Flash throws far is heard to tear off");
    public static final ClientSwitch ZONE_BEGINS_SOUND = ClientSwitch.of("zonebegins", "Zone begins: sound", "Set 2: only for you, the world draws back, a heart beats once, and the air is clear");
    public static final ClientSwitch ZONE_ENDS_SOUND = ClientSwitch.of("zoneends", "Zone ends: sound", "Set 2: only for you, the world comes back");
    public static final ClientSwitch FOCUS_GOES_IN_SOUND = ClientSwitch.of("focusgoesin", "Focus goes in: sound", "Set 2: a special is heard to take its Focus. With a Black Flash the Focus stays, so nothing is heard");
    public static final ClientSwitch FOCUS_LANDS_SOUND = ClientSwitch.of("focuslands", "With Focus: hit", "Set 2: the last blow of a special with Focus has one more sound over its own");

    /** Every one of them, for the two buttons that switch all at once. */
    private static final List<ClientSwitch> ALL = List.of(HITS, FIRE, AURA, AURA_IN_MOVES, BODY_FIRE, KEY_FIRE, FOCUS_FLARE, AFTERIMAGE, TORN_MOBS, WIND_UP, TORN_AIR, RUSH_LINES, LEAP_DUST, FURROW, THROWN_WAY, WALL_STAR, FLOOR_PRESS, PUSHED_AIR, READY_ANSWER, TIMED_HIT, TIMED_FIRE, DODGE, DODGE_SOUND, ENERGY_VOICE, FOCUS_AGAIN, GUARD_GLASS, FINAL_CHARGE, FINAL_HEART, HEAVY_HITS, REFUSED, SPECIAL_NOT_READY, SPARK_TICK, ENERGY_KEY_SOUND, JUMP_LOW, SPECIAL_HITS, SPECIAL_DEPTH, LEG_SWING, COMES_DOWN, SPECIAL_VOICE, FLASH_READY, FLASH_HIT, CATCH_SOUND, PARRY_SLIP, SOUND_SET, RINGS_SOUND, THROW_SOUND, ZONE_BEGINS_SOUND, ZONE_ENDS_SOUND, FOCUS_GOES_IN_SOUND, FOCUS_LANDS_SOUND, CURSED_MOBS, HEART, COLORS, SIDE, PUSH, ENERGY_EDGE, NEW_STEP, FLASH, FLASH_VIEW, FLASH_SPARKS, FLASH_THROUGH, FLASH_RINGS, FLASH_GROUND, FLASH_TRAILS, FLASH_TORN, IMPACT_FRAMES, FLASH_GAUGE, ZONE_WIRE, ONE_LIGHTNING, ZONE_WINGS, PICKED, SKILL_KEY, SKILL_LIMBS, BRIGHT_LINE, FOCUS_BODY, OUTBURST, THORNS, BREAK_FREE, QUICK_LEGS, JUMP_LEGS, AIR_PUSHES, JUMP_AIM, REDIRECT, REBOUND, BORROWED_TIME, WARDING_RING, CURSED_SHROUD, CURSED_SENSE, SURFACE_STRIDE, HEAVY_GROUND, SOUND_RINGS, PIERCE, RICOCHET, RUBBLE, ON_THE_FLOOR, PLAIN_BLOCK, ENERGY_WALL, PLAIN_PARRY, BURNING_NAMES, SPECIAL_FRAMES);

    /** Whether all of them are on, or all of them off. */
    public static boolean areAll(boolean on) {
        return ALL.stream().allMatch(effect -> effect.isOn() == on);
    }

    public static void switchAll(boolean on) {
        ALL.stream().filter(effect -> effect.isOn() != on).forEach(ClientSwitch::flip);
    }
}
