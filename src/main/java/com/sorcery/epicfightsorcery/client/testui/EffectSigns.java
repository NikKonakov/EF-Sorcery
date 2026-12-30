package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.BrawlerColour;
import com.sorcery.epicfightsorcery.client.fx.EffectSwitches;
import com.sorcery.epicfightsorcery.client.ui.UiIcon;
import com.sorcery.epicfightsorcery.client.ui.UiSign;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import java.util.HashMap;
import java.util.Map;

/**
 * The signs of the switches on the tab "Effects" of the test menu, one for each value of {@link EffectSwitches} and under its
 * name (the author: "more icons, not text"). Twelve by twelve pixels, like the signs of the row "Endless" ({@link TestSigns}).
 * The tabs "Skills" and "Fight" show the same sign on the switch of the skill itself: one thing has one sign. {@link MenuSigns} asks
 * {@link #of} for them first, so a switch that has no sign here or there yet simply keeps its words.
 * <p>
 * What is only heard has a note at its lower right. A few say little without their name, such as "Aura in moves" and "Push":
 * the name comes when the mouse rests on a sign.
 */
final class EffectSigns {
    private EffectSigns() {}

    /** One letter is one colour in every sign here. */
    private static final Map<Character, Integer> PALETTE = Map.ofEntries(
        // a dark edge
        Map.entry('k', 0xFF07050D),
        // white
        Map.entry('w', 0xFFE6E0F0),
        // grey
        Map.entry('g', 0xFFA098B4),
        // dark grey
        Map.entry('G', 0xFF5E5670),
        // gold
        Map.entry('y', 0xFFF6CE3C),
        // red
        Map.entry('r', 0xFFE0364A),
        // dark red
        Map.entry('d', 0xFF8A1C2E),
        // violet
        Map.entry('v', 0xFF8A5CF0),
        // light violet
        Map.entry('V', 0xFFC4B0FF),
        // dark violet
        Map.entry('u', 0xFF4A3090),
        // blue
        Map.entry('b', 0xFF2F7BEA),
        // light blue
        Map.entry('B', 0xFF8FD6FF),
        // green
        Map.entry('n', 0xFF5CC86A),
        // stone
        Map.entry('s', 0xFF8C8C96),
        // dark stone
        Map.entry('S', 0xFF56565E),
        // skin
        Map.entry('c', 0xFFD8A070));

    static final UiSign HITS = sign(
        ".....y......",
        ".....y...y..",
        ".y..yy..y...",
        "..yyywyyy...",
        "...ywwwy....",
        "yyywwwwwyyy.",
        "...ywwwy....",
        "..yyywyyy...",
        ".y..yy..y...",
        ".....y...y..",
        ".....y......",
        "............");

    static final UiSign FIRE = sign(
        "......b.....",
        ".....bb.....",
        ".....bBb....",
        "....bBBb.b..",
        ".b..bBBbbb..",
        ".bbbBBwBBb..",
        ".bBBBwwBBb..",
        ".bBBwwwwBb..",
        ".bBBwwwwBb..",
        "..bBBwwBb...",
        "...bbbbb....",
        "............");

    static final UiSign AURA = sign(
        ".v......v...",
        ".....cc.....",
        "..v..cc...v.",
        "....vvvv....",
        ".v.v.vv.v...",
        "...v.vv.v.v.",
        ".....vv.....",
        "..v..vv.....",
        "....v..v..v.",
        "....v..v....",
        ".v.vv..vv...",
        "............");

    static final UiSign AURA_IN_MOVES = sign(
        ".v.......v..",
        "....v.......",
        "..........v.",
        "..v...v.....",
        "........v...",
        "...cccc.....",
        "..cccccc.v..",
        "..cccccc....",
        "..kccckc....",
        "...cccc.....",
        "...cccc.....",
        "............");

    static final UiSign TIMED_HIT = sign(
        "....gggg....",
        ".....gg.....",
        "...gggggg...",
        "..gwwwwwwg..",
        ".gwwwwbwwwg.",
        ".gwwwwbwwwg.",
        ".gwwwwbwwwg.",
        ".gwwwwbbbbg.",
        ".gwwwwwwwwg.",
        ".gwwwwwwwwg.",
        "..gwwwwwwg..",
        "...gggggg...");

    static final UiSign TIMED_FIRE = sign(
        "............",
        "......bbb...",
        "....bbbb....",
        "..ggbccbbbb.",
        "..gbccccb...",
        "bbbcwwwccbbb",
        "bbbcwwwccbbb",
        "..gbccccb...",
        "..ggbccbbbb.",
        "....bbbb....",
        "......bbb...",
        "............");

    static final UiSign DODGE = sign(
        "....www.....",
        "....w.w.....",
        "....www.....",
        "...wwwww....",
        "..w.w.w.w...",
        "..w.w.w.w...",
        "....w.w.....",
        "....www.....",
        "....w.w.....",
        "....w.w.....",
        "...ww.ww....",
        "............");

    static final UiSign DODGE_SOUND = sign(
        "...www......",
        "...w.w......",
        "...www......",
        "..wwwww.....",
        ".w.w.w.w....",
        ".w.w.w.w....",
        "...w.w...www",
        "...www...w.w",
        "...w.w...w..",
        "...w.w...w..",
        "..ww.ww.ww..",
        "........ww..");

    static final UiSign CURSED_MOBS = sign(
        "............",
        ".nnnnnnnnnn.",
        ".nnnnnnnnnn.",
        ".nnnnnnnnnn.",
        ".nrrnnnnrrn.",
        ".nrrnnnnrrn.",
        ".nnnnGGnnnn.",
        ".nnnGGGGnnn.",
        ".nnnGnnGnnn.",
        ".nnnnnnnnnn.",
        "............",
        "............");

    static final UiSign HEART = sign(
        "............",
        "..rr...rr...",
        ".rrrr.rrrr..",
        ".rrrrrrrrr..",
        ".rrrrrrrrr..",
        "wwrrwrrrwww.",
        ".rwwrwrwrr..",
        "..rrrwwrr...",
        "...rrrrr....",
        "....rrr.....",
        ".....r......",
        "............");

    static final UiSign COLORS = sign(
        "............",
        ".nnnnnggggg.",
        ".nnnnnggggg.",
        ".yyyyygwwwg.",
        ".yyyyygwwwg.",
        ".rrrrrGGGGG.",
        ".rrrrrGGGGG.",
        ".bbbbbggggg.",
        ".bbbbbggggg.",
        ".vvvvvGGGGG.",
        ".vvvvvGGGGG.",
        "............");

    static final UiSign SIDE = sign(
        "..r.........",
        ".r..........",
        ".r....cc....",
        "r.....cc....",
        "r....gggg...",
        "r...g.gg.g..",
        "r.....gg....",
        "r.....gg....",
        ".r...g..g...",
        ".r...g..g...",
        "..r.........",
        "............");

    static final UiSign PUSH = sign(
        "gggggggggggg",
        "g..........g",
        "g.w......w.g",
        "g..w....w..g",
        "g...gggg...g",
        "g...g..g...g",
        "g...g..g...g",
        "g...gggg...g",
        "g..w....w..g",
        "g.w......w.g",
        "g..........g",
        "gggggggggggg");

    static final UiSign ENERGY_EDGE = sign(
        "vvvvvvvvvvvv",
        "vvuuuuuuuuvv",
        "vu........uv",
        "vu........uv",
        "vu........uv",
        "vu........uv",
        "vu........uv",
        "vu........uv",
        "vu........uv",
        "vvuuuuuuuuvv",
        "vvvvvvvvvvvv",
        "............");

    static final UiSign NEW_STEP = sign(
        "............",
        "...y....n...",
        "..yyy..nnn..",
        ".yyyyynnnnn.",
        "...y....n...",
        "...y....n...",
        "...y....n...",
        "...y....n...",
        "...y....n...",
        "...y....n...",
        "............",
        "............");

    static final UiSign FLASH = sign(
        ".......rrrr.",
        "......rkkr..",
        ".....rkkr...",
        "....rkkr....",
        "...rkkrrrr..",
        "..rkkkkkkr..",
        "..rrrrkkr...",
        ".....rkkr...",
        "....rkkr....",
        "...rkkr.....",
        "..rkkr......",
        "..rrr.......");

    static final UiSign FLASH_VIEW = sign(
        "dddddddddddd",
        "dddddddddddd",
        "ddkkdddddkkd",
        "ddkkdddddkkd",
        "dkkkkdddkkkk",
        "dkkkkdddkkkk",
        "ddkkdddddkkd",
        "ddkkdddddkkd",
        "dkddkdddkddk",
        "dkddkdddkddk",
        "dddddddddddd",
        "dddddddddddd");

    static final UiSign FLASH_GAUGE = sign(
        "r..........r",
        ".r........r.",
        "..r......r..",
        "............",
        ".gggggggggg.",
        ".grrrrrrkkg.",
        ".grrrrrrkkg.",
        ".gggggggggg.",
        "............",
        "..r......r..",
        ".r........r.",
        "r..........r");

    static final UiSign PICKED = sign(
        ".rrrrrrrrrr.",
        ".rkkkkkkkkr.",
        "..rkkkkkkr..",
        "...rkkkkr...",
        "....rkkr....",
        ".....rr.....",
        "............",
        "....gggg....",
        "....gggg....",
        "....gggg....",
        "..gggggggg..",
        "..gggggggg..");

    static final UiSign ZONE_WINGS = sign(
        "r..........r",
        "rr........rr",
        ".rk......kr.",
        ".rrk.cc.krr.",
        "..rk.cc.kr..",
        "..rrggggrr..",
        "...rkggkr...",
        ".....gg.....",
        ".....gg.....",
        "....g..g....",
        "....g..g....",
        "............");

    static final UiSign SMALL_OWN_WINGS = sign(
        "............",
        "............",
        "............",
        "..r......r..",
        "..rk.cc.kr..",
        "...r.cc.r...",
        "....gggg....",
        ".....gg.....",
        ".....gg.....",
        "....g..g....",
        "....g..g....",
        "............");

    static final UiSign SKILL_KEY = sign(
        "............",
        ".gggggggggg.",
        ".gwwwwwwwwg.",
        ".gwvwwwwvwg.",
        ".gwvwwwvwwg.",
        ".gwvvvvwwwg.",
        ".gwvwwwvwwg.",
        ".gwvwwwwvwg.",
        ".gwwwwwwwwg.",
        ".gGGGGGGGGg.",
        ".gggggggggg.",
        "............");

    static final UiSign OUTBURST = sign(
        "....vvvv....",
        "..vv....vv..",
        ".v........v.",
        ".v...VV...v.",
        "v...V..V...v",
        "v..V.cc.V..v",
        "v..V.cc.V..v",
        "v...V..V...v",
        ".v...VV...v.",
        ".v........v.",
        "..vv....vv..",
        "....vvvv....");

    static final UiSign THORNS = sign(
        ".....V......",
        ".....V....V.",
        ".V...v...V..",
        "..V..v..v...",
        "...v.v.v....",
        "....vvv.....",
        "VVvvvvvvvVV.",
        "....vvv.....",
        "...v.v.v....",
        "..V..v..v...",
        ".V...v...V..",
        ".....V......");

    static final UiSign BREAK_FREE = sign(
        "V..vv..vv..V",
        ".Vv......vV.",
        ".v........v.",
        ".v........v.",
        "............",
        "............",
        "............",
        ".v........v.",
        ".v........v.",
        ".Vv......vV.",
        "V..vv..vv..V",
        "............");

    static final UiSign QUICK_LEGS = sign(
        "............",
        "......vvv...",
        "V.....vvv...",
        "VV....vvv...",
        "......vvv...",
        "VVV...vvv...",
        "......vvv...",
        "VV....vvvvv.",
        "V.....vvvvvv",
        "......vvvvvv",
        "............",
        "............");

    static final UiSign REDIRECT = sign(
        "............",
        "...vvvv.....",
        "..v....v....",
        ".v......v...",
        ".v......v...",
        ".v......v...",
        "........v...",
        "......v.v.v.",
        ".......vvv..",
        "........v...",
        "............",
        "............");

    static final UiSign REBOUND = sign(
        ".........ss.",
        ".........ss.",
        "..v......ss.",
        ".vv......ss.",
        "vvvvvvvv.ss.",
        ".vv....v.ss.",
        "..v....v.ss.",
        ".......v.ss.",
        "..vvvvvv.ss.",
        ".........ss.",
        ".........ss.",
        "............");

    static final UiSign WARDING_RING = sign(
        "............",
        "............",
        ".....vv.....",
        ".....ww.....",
        "..vvvwwvvv..",
        ".v...ww...v.",
        "v....ww....v",
        "v..........v",
        ".v........v.",
        "..vvvvvvvv..",
        "............",
        "............");
    static final UiSign CURSED_SHROUD = sign(
        "............",
        "....www.....",
        "...wwwww....",
        "vv..www..vv.",
        "..vvvvvvv...",
        "....www.....",
        "vv.wwwww.vv.",
        "..vvvvvvv...",
        "....w.w.....",
        "vv..w.w..vv.",
        "..vvvvvvv...",
        "............");
    static final UiSign CURSED_SENSE = sign(
        "............",
        "....vvvv....",
        "..vv....vv..",
        ".v...ww...v.",
        "v...wwww...v",
        "v...wwww...v",
        ".v...ww...v.",
        "..vv....vv..",
        "....vvvv....",
        "............",
        "............",
        "............");
    static final UiSign SURFACE_STRIDE = sign(
        "............",
        "......ww....",
        "......ww....",
        "....www.....",
        "...w.www....",
        ".....ww.....",
        "....w..w....",
        "...ww..ww...",
        "............",
        ".vv..vv..vv.",
        "v..vv..vv..v",
        "............");
    static final UiSign WALL_VAULT = sign(
        "vv..........",
        "vv......ww..",
        "vv......ww..",
        "vv....www...",
        "vv...w.www..",
        "vvwww..w....",
        "vv....w.....",
        "vv...w......",
        "vv..........",
        "vv...vvvv...",
        "vv.......v..",
        "vv.......v..");
    static final UiSign SKY_HANG = sign(
        "............",
        "..ww....ww..",
        "..ww....ww..",
        ".wwwwwwwwww.",
        "..ww....ww..",
        "..ww....ww..",
        ".w..w..w..w.",
        "............",
        "..v..v..v...",
        "..v..v..v...",
        ".vvvvvvvvvv.",
        "............");
    static final UiSign HEAVY_GROUND = sign(
        "............",
        ".....ww.....",
        ".....ww.....",
        "....wwww....",
        ".....ww.....",
        "....w..w....",
        "....w..w....",
        "..vvvvvvvv..",
        ".v........v.",
        "v..vvvvvv..v",
        ".v........v.",
        "..vvvvvvvv..");
    static final UiSign LIVING_BOMB = sign(
        "......v.....",
        "..v...v...v.",
        "...v.....v..",
        ".....ww.....",
        ".....ww.....",
        "v..wwwwww..v",
        ".....ww.....",
        "....w..w....",
        "...v.....v..",
        "..v...v...v.",
        "......v.....",
        "............");
    static final UiSign ENERGY_SURGE = sign(
        "............",
        ".....vv.....",
        "....vvvv....",
        "...vvvvvv...",
        ".....vv.....",
        ".....vv.....",
        "............",
        "..wwwwwwww..",
        "..w..w..ww..",
        "..w..w..ww..",
        "..wwwwwwww..",
        "............");
    static final UiSign SURGE_BACK = sign(
        "............",
        "..wwwwwwww..",
        "..w..w..ww..",
        "..w..w..ww..",
        "..wwwwwwww..",
        "............",
        ".....vv.....",
        ".....vv.....",
        "...vvvvvv...",
        "....vvvv....",
        ".....vv.....",
        "............");
    static final UiSign CURSED_PRESENCE = sign(
        "............",
        ".....ww.....",
        ".....ww.....",
        "v..wwwwww..v",
        ".v...ww...v.",
        "v....ww....v",
        ".v..w..w..v.",
        "v...w..w...v",
        "............",
        "..vvvvvvvv..",
        ".v........v.",
        "............");
    static final UiSign BORROWED_TIME = sign(
        "....vvvv....",
        "..vvwwwwvv..",
        ".vwwwvwwwwv.",
        ".vwwwvwwwwv.",
        "vwwwwvwwwwwv",
        "vwwwwvvvvwwv",
        "vwwwwwwwwwwv",
        "vwwwwwwwwwwv",
        ".vwwwwwwwwv.",
        ".vwwwwwwwwv.",
        "..vvwwwwvv..",
        "....vvvv....");

    /** The image stands, and he is gone to the back. */
    static final UiSign FEINT = sign(
        "............",
        "..vv....rr..",
        ".vvvv..rrrr.",
        ".vvvv..rrrr.",
        "..vv....rr..",
        ".vvvv..rrrr.",
        "v.vv.vr.rr.r",
        "..vv....rr..",
        "..vv....rr..",
        ".v..v..r..r.",
        ".v..v..r..r.",
        "............");

    /** Three pushes, one over the other. */
    static final UiSign AIR_MASTER = sign(
        ".....rr.....",
        "....rrrr....",
        "...rr..rr...",
        "............",
        ".....vv.....",
        "....vvvv....",
        "...vv..vv...",
        "............",
        ".....VV.....",
        "....VVVV....",
        "...VV..VV...",
        "............");

    /** A heart with little left in it. */
    static final UiSign RISK_VOW = sign(
        "............",
        "..vv....vv..",
        ".v..v..v..v.",
        "v....vv....v",
        "v..........v",
        "v..........v",
        ".v........v.",
        "..vrrrrrrv..",
        "...vrrrrv...",
        "....vrrv....",
        ".....vv.....",
        "............");

    /** A shield, crossed out. */
    static final UiSign NO_GUARD = sign(
        "r..........r",
        ".rvvvvvvvvr.",
        ".vr......rv.",
        ".v.r....r.v.",
        ".v..r..r..v.",
        ".v...rr...v.",
        ".v...rr...v.",
        "..v.r..r.v..",
        "..vr....rv..",
        "..r.v..v.r..",
        ".r...vv...r.",
        "r..........r");

/** A full core in a quiet ring. */
    static final UiSign STILL_CORE = sign(
        "....vvvv....",
        "..vv....vv..",
        ".v........v.",
        ".v...VV...v.",
        "v...VVVV...v",
        "v..VVVVVV..v",
        "v..VVVVVV..v",
        "v...VVVV...v",
        ".v...VV...v.",
        ".v........v.",
        "..vv....vv..",
        "....vvvv....");

    /** A drop of blood in a flame. */
    static final UiSign ASH_AND_BLOOD = sign(
        ".....V......",
        ".....VV.....",
        "....VVV..V..",
        "..V.VVVV.VV.",
        ".VV.VVVVVVV.",
        ".VVVVVrVVVV.",
        "VVVVVrrVVVVV",
        "VVVVrrrrVVVV",
        "VVVVrrrrVVVV",
        ".VVVrrrrVVV.",
        "..VVVrrVVV..",
        "....VVVV....");

    /** A feather over the ground. */
    static final UiSign WEIGHTLESSNESS = sign(
        ".........VV.",
        ".......VVVv.",
        ".....VVVVv..",
        "....VVVvV...",
        "...VVVvVV...",
        "...VVvVV....",
        "..VVvVV.....",
        "..VvV.......",
        "..v.........",
        ".v..........",
        "............",
        "vvvvvvvvvvvv");

    /** An eye that is closed. */
    static final UiSign BLIND_SIGHT = sign(
        "............",
        "............",
        "............",
        "V..........V",
        "VV........VV",
        ".VVV....VVV.",
        "...VVVVVV...",
        "..v..vv..v..",
        ".v...vv...v.",
        ".....vv.....",
        "............",
        "............");

    /** An hourglass. */
    static final UiSign OVERTIME = sign(
        ".VVVVVVVVVV.",
        "..V......V..",
        "..V.vvvv.V..",
        "...V.vv.V...",
        "....V..V....",
        ".....VV.....",
        ".....VV.....",
        "....V..V....",
        "...V.vv.V...",
        "..V.vvvv.V..",
        "..V......V..",
        ".VVVVVVVVVV.");

    /** A wave that breaks. */
    static final UiSign CRUSHING_TIDE = sign(
        "............",
        "....VVVV....",
        "..VVVvvVV...",
        ".VVvv...VV..",
        ".Vv......V..",
        "VVv...V.VV..",
        "Vv....VVV...",
        "Vv..........",
        "VVv.......vV",
        ".VVvv...vvVV",
        "..VVVVVVVVV.",
        "vvvvvvvvvvvv");

    /** A ring that goes out from a point. */
    static final UiSign SOUND_RINGS = sign(
        "....vvvv....",
        "..vv....vv..",
        ".v..VVVV..v.",
        ".v.V....V.v.",
        "v.V......V.v",
        "v.V..VV..V.v",
        "v.V..VV..V.v",
        "v.V......V.v",
        ".v.V....V.v.",
        ".v..VVVV..v.",
        "..vv....vv..",
        "....vvvv....");

    static final UiSign PIERCE = sign(
        "............",
        "............",
        "....rr......",
        "...rrrr.....",
        "...rrrr...V.",
        "vvvvvvvvvvVV",
        "vvvvvvvvvvVV",
        "...rrrr...V.",
        "...rrrr.....",
        "....rr......",
        "............",
        "............");

    static final UiSign RICOCHET = sign(
        "............",
        ".v.......VVV",
        "..v.......VV",
        "...v.....V.V",
        "....v...V...",
        ".....v.V....",
        "......v.....",
        "ssssssssssss",
        "sSsssSssssSs",
        "............",
        "............",
        "............");

    static final UiSign RUBBLE = sign(
        "............",
        "....ssss....",
        "..sssssSss..",
        ".ssvsssSSss.",
        ".sssvssssSs.",
        ".sssvvsssss.",
        ".sSsssvssSs.",
        ".sSSssvsSSs.",
        "..sSsssvss..",
        "...sSSSss...",
        "............",
        "............");

    static final UiSign ON_THE_FLOOR = sign(
        "............",
        "............",
        "...v........",
        "........v...",
        "..vv...vv...",
        "..vv...vv.v.",
        ".vvvv.vvvvv.",
        "ssssssssssss",
        "sSsssSssssSs",
        "ssssssssSsss",
        "............",
        "............");

    static final UiSign DUST = sign(
        "............",
        "............",
        "....ggg.....",
        "...ggggg.gg.",
        "..ggwwgggggg",
        ".ggwwggggwgg",
        ".ggggggwwggg",
        "..gggggggg..",
        "...gg..ggg..",
        "............",
        "............",
        "............");

    static final UiSign ENERGY_VOICE = sign(
        "....v.......",
        "...vv.......",
        "...vVv......",
        "..vVVv.v....",
        "..vVVvvv....",
        ".vVVwVVv....",
        ".vVwwVV..www",
        ".vVwwwV..w.w",
        ".vVVwwV..w..",
        "..vVVVv..w..",
        "...vvv..ww..",
        "........ww..");

    static final UiSign FOCUS_AGAIN = sign(
        "............",
        "............",
        "bbbbbbbbbb..",
        "bBBBBBBBBb..",
        ".bBBBBBBb...",
        ".bBBBBBBb...",
        "..bBBBB..www",
        "...bbbb..w.w",
        "....bb...w..",
        "..bbbbb..w..",
        "........ww..",
        "........ww..");

    static final UiSign GUARD_GLASS = sign(
        ".gggggggg...",
        ".gwwwgwwg...",
        ".gwwgwwwg...",
        ".gwwwgwwg...",
        ".gwwgwwwg...",
        ".gwgwwwwg...",
        "..gwgww..www",
        "..gwwgw..w.w",
        "...gwgg..w..",
        "....gg...w..",
        "........ww..",
        "........ww..");

    static final UiSign FINAL_CHARGE = sign(
        "............",
        ".......y....",
        ".......y....",
        ".....y.y....",
        ".....y.y....",
        "...y.y.y....",
        "...y.y...www",
        ".y.y.y...w.w",
        ".y.y.y...w..",
        ".y.y.y...w..",
        "........ww..",
        "........ww..");

    static final UiSign FINAL_HEART = sign(
        "............",
        ".rr..rr.....",
        "rrrrrrrr....",
        "rrrrrrrr....",
        "rrrrrrrr....",
        ".rrrrrr.....",
        "..rrrr...www",
        "...rr....w.w",
        ".........w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign HEAVY_HITS = sign(
        "............",
        "....gg...w..",
        "...ggg....w.",
        "gggggg.w..w.",
        "gggggg..w..w",
        "gggggg..w..w",
        "gggggg..w..w",
        "gggggg.w..w.",
        "...ggg....w.",
        "....gg...w..",
        "............",
        "............");

    static final UiSign REFUSED = sign(
        "gggggggg....",
        "gwwwwwwg....",
        "gwr..rwg....",
        "gw.rr.wg....",
        "gw.rr.wg....",
        "gwr..rwg....",
        "gwwwwww..www",
        "ggggggg..w.w",
        ".........w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign FLASH_READY = sign(
        "............",
        "............",
        "gggggggggg..",
        "grrrrrrrrg..",
        "grrrrrrrrg..",
        "gggggggggg..",
        ".........www",
        ".........w.w",
        ".........w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign BODY_FIRE = sign(
        "..v..www..v.",
        ".v...w.w....",
        "..v..www.v..",
        ".v..wwwww.v.",
        "v..w.w.w.w..",
        ".v.w.w.w.wv.",
        "..v..w.w..v.",
        ".v...www.v..",
        "..v..w.w..v.",
        ".v...w.w.v..",
        "..v.ww.ww.v.",
        ".vv.......vv");

    static final UiSign FOCUS_FLARE = sign(
        "....BBBBB...",
        "...B.www.B..",
        "..b..w.w..b.",
        "..B..www..B.",
        ".b..wwwww..b",
        ".B.w.w.w.w.B",
        ".b.w.w.w.w.b",
        ".B...w.w...B",
        "..b..www..b.",
        "..B..w.w..B.",
        "...b.w.w.b..",
        "....ww.ww...");

    static final UiSign AFTERIMAGE = sign(
        "...VVV......",
        "...V.V....V.",
        "...VVV..V...",
        "..VVVVV...V.",
        ".V.V.V.V....",
        ".V.V.V..V.V.",
        "...V.V......",
        "...VVV.V..V.",
        "...V.V......",
        "...V...V.V..",
        "..VV.V......",
        "........V.V.");

    static final UiSign FLASH_SPARKS = sign(
        "..w.........",
        ".wyw....w...",
        "..w....wyw..",
        "........w...",
        "....w.......",
        "...wyw......",
        "....w....w..",
        "........wyw.",
        ".w.......w..",
        "wyw.........",
        ".w....w.....",
        ".....wyw....");

    static final UiSign FLASH_HIT = sign(
        ".....rrrr...",
        "....rkkr....",
        "...rkkr.....",
        "..rkkrrr....",
        ".rkkkkkr....",
        ".rrrkkr.....",
        "...rkkr..www",
        "..rkkr...w.w",
        ".rkkr....w..",
        ".rrr.....w..",
        "........ww..",
        "........ww..");

    static final UiSign SOUND_SET = sign(
        ".rrrrrr.....",
        "rr....rr....",
        "......rr....",
        ".....rr.....",
        "...rrr......",
        "..rr........",
        ".rr......www",
        "rrrrrrrr.w.w",
        ".........w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign RINGS_SOUND = sign(
        "...rrrrr....",
        "..r.....r...",
        ".r..kkk..r..",
        "r..k...k..r.",
        "r.k..r..k.r.",
        "r.k.rwr.k.r.",
        "r.k..r..kwww",
        "r..k...k.w.w",
        ".r..kkk..w..",
        "..r......w..",
        "...rrrr.ww..",
        "........ww..");

    static final UiSign THROW_SOUND = sign(
        ".........gg.",
        ".........gg.",
        "......ggggg.",
        "rr...g.gg...",
        "..rr...gg...",
        "....rr.g.g..",
        "rr....g..www",
        "..rrr....w.w",
        ".....r...w..",
        "rrr......w..",
        "...rr...ww..",
        "........ww..");

    static final UiSign ZONE_BEGINS_SOUND = sign(
        "..rr...rr...",
        ".rrrr.rrrr..",
        "rrrrrrrrrrr.",
        "rrrrrrrrrrr.",
        ".rrrrrrrrr..",
        "..rrrrrrr...",
        "...rrrrr.www",
        "....rrr..w.w",
        ".....r...w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign ZONE_ENDS_SOUND = sign(
        "..gg...gg...",
        ".g..g.g..g..",
        "g....g....g.",
        "g.........g.",
        ".g.......g..",
        "..g.....g...",
        "...g...g.www",
        "....g.g..w.w",
        ".....g...w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign FOCUS_GOES_IN_SOUND = sign(
        "b....b....b.",
        ".b...b...b..",
        "..b..b..b...",
        "............",
        "....bwb.....",
        "bbb.www.bbb.",
        "....bwb..www",
        ".........w.w",
        "..b..b...w..",
        ".b...b...w..",
        "b....b..ww..",
        "........ww..");

    static final UiSign FOCUS_LANDS_SOUND = sign(
        ".....b......",
        ".b...b...b..",
        "..b..b..b...",
        "...bbwbb....",
        "....www.....",
        "bbbwwwwwbbb.",
        "....www..www",
        "...bbwb..w.w",
        "..b..b...w..",
        ".b...b...w..",
        ".....b..ww..",
        "........ww..");

    static final UiSign CATCH_SOUND = sign(
        ".gggggg.....",
        ".gwwwwg.....",
        ".gwyywg.....",
        ".gwyywg.....",
        ".gwwwwg.....",
        ".gwwwwg.....",
        "..gwwg...www",
        "..gwwg...w.w",
        "...gg....w..",
        ".........w..",
        ".SS.SS..ww..",
        "........ww..");

    static final UiSign PARRY_SLIP = sign(
        "............",
        ".wwwwww.....",
        ".......w....",
        "..BBBBBB....",
        "........B...",
        ".wwwww......",
        "......w..www",
        "..BBBB...w.w",
        "......B..w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign PLAIN_BLOCK = sign(
        ".SS......ss.",
        ".Ss.....sS..",
        "....kkkk....",
        "...kcccck...",
        "...kcccck.ss",
        "ss.kcccck.sS",
        "sS.kcccck...",
        "...kcccck...",
        "...kcccck...",
        ".ss.kkkk....",
        ".sS......ss.",
        ".........Ss.");

    static final UiSign PLAIN_PARRY = sign(
        ".....y......",
        ".....y......",
        "....yyy.....",
        ".yyyywyyyy..",
        "....yyy.....",
        ".....y......",
        ".....y...y..",
        "........yy..",
        "......yyy...",
        "...yyyy.....",
        ".yyy........",
        "............");

    static final UiSign BURNING_NAMES = sign(
        "....v.......",
        "...vv..v....",
        "..vVv.vv....",
        "..vVVvvVv...",
        ".vVVVVVVv...",
        ".wwwwwwwww..",
        "............",
        ".ggggggg....",
        "............",
        ".ggggg......",
        "............",
        "............");

    static final UiSign BRIGHT_LINE = sign(
        "...wwwww....",
        "...wvvvw....",
        "...wvvvw....",
        "..wwvvvww...",
        ".wvvvvvvvw..",
        ".wvwvvvwvw..",
        ".wwwvvvwww..",
        "...wvvvw....",
        "...wvwvw....",
        "...wvwvw....",
        "..wwvwvww...",
        "..wwwwwww...");

    static final UiSign FOCUS_BODY = sign(
        "....bBb.....",
        "....bBb.....",
        "....bBb.....",
        "...bbBbb....",
        "..b.bBb.b...",
        "..b.bBb.b...",
        "..b.bBb.b...",
        "....bbb.....",
        "....b.b.....",
        "....b.b.....",
        "...bb.bb....",
        "............");

    static final UiSign SKILL_LIMBS = sign(
        "....ggg.....",
        "....ggg.....",
        "....ggg.....",
        "...gggggvvvV",
        "..g.ggg...vV",
        "..g.ggg.....",
        "..g.ggg.....",
        "....ggg.....",
        "....g.g.....",
        "....g.g.....",
        "...gg.gg....",
        "............");

    static final UiSign JUMP_LEGS = sign(
        "............",
        "..ww...ww...",
        "..ww...ww...",
        "..ww...ww...",
        "..Vv...vV...",
        "..vv...vv...",
        "..vv...vv...",
        "..vv...vv...",
        "..vv...vv...",
        ".Vvv...vvV..",
        ".vvv...vvv..",
        "............");

    /** A shoe on a plate of blocks in the air. */
    static final UiSign AIR_PUSHES = sign(
        "............",
        "............",
        ".ww....ww...",
        ".ww....ww...",
        ".ww....ww...",
        ".wwww..wwww.",
        ".wwww..wwww.",
        ".VVVV..VVVV.",
        "............",
        "..v......v..",
        "............",
        "............");

    static final UiSign JUMP_AIM = sign(
        ".......r.r.r",
        "......r.....",
        "..v........r",
        ".vVv..r.....",
        ".vVVv......r",
        "vcccc.r.r.r.",
        "vcccc.......",
        ".cccc.......",
        ".ccc........",
        "............",
        "............",
        "............");

    /** Two halves of a tiny mob, their torn sides violet. */
    static final UiSign TORN_MOBS = sign(
        "............",
        "............",
        ".wwv....vww.",
        ".wwwv..vwww.",
        ".wwv....vww.",
        ".wwwv..vwww.",
        ".wwv....vww.",
        ".wwwv..vwww.",
        "............",
        "..w..v..w...",
        "............",
        "............");

    static final UiSign WIND_UP = sign(
        "............",
        ".w...w...w..",
        "..w..w..w...",
        "...w...w....",
        "......c.....",
        ".ww..ccc.ww.",
        ".....ccc....",
        "......c.....",
        "...w...w....",
        "..w..w..w...",
        ".w...w...w..",
        "............");

    static final UiSign TORN_AIR = sign(
        "............",
        "....wwww....",
        "..wwggggww..",
        ".wggw..wggw.",
        ".gw......wg.",
        "wg........c.",
        "w........ccc",
        ".........ccc",
        "..........c.",
        "............",
        "............",
        "............");

    static final UiSign RUSH_LINES = sign(
        "............",
        "wwwww..c....",
        ".......ccc..",
        ".gggg..cc...",
        "......ccc...",
        "wwwwwcccc...",
        "......cc....",
        "..gggcccc...",
        ".....c..cc..",
        "wwww.c...c..",
        "............",
        "............");

    static final UiSign LEAP_DUST = sign(
        "............",
        "......cc....",
        "......cc....",
        ".....cccc...",
        "......cc....",
        ".....c..c...",
        "............",
        ".s........s.",
        "..s..ss..s..",
        "sSs.sSSs.sSs",
        "SSSSSSSSSSSS",
        "............");

    static final UiSign FURROW = sign(
        "............",
        "............",
        ".....cc.....",
        ".....ccc....",
        "......cc....",
        ".s....ccc.s.",
        "sSs..cc.csSs",
        "ssssssssssss",
        "SSkkkkkkkSSS",
        "SSSSSSSSSSSS",
        "SSSSSSSSSSSS",
        "............");

    static final UiSign THROWN_WAY = sign(
        "............",
        ".........cc.",
        "ww......ccc.",
        "..ww...cccc.",
        "....wwcccc..",
        "gg....ccc...",
        "..gg.cc.....",
        "....cc......",
        "............",
        ".s.......s..",
        "sSs.ssssSSss",
        "SSSSSSSSSSSS");

    static final UiSign WALL_STAR = sign(
        "ssssssssssss",
        "sskssskssskS",
        "ssskssksskss",
        "sssskskskSss",
        "skkssskkssss",
        "ssskkkkkkkks",
        "ssskskkkssss",
        "sskssksksSss",
        "skssskssksss",
        "ssssskssskss",
        "sSsssksssssS",
        "ssssssssssss");

    static final UiSign FLOOR_PRESS = sign(
        "............",
        ".....yy.....",
        ".....yy.....",
        "...y.yy.y...",
        "....yyyy....",
        ".....yy.....",
        ".s........s.",
        ".ss......ss.",
        "sSs.s..s.sSs",
        "sSSssSSssSSs",
        "SSSSSSSSSSSS",
        "............");

    static final UiSign PUSHED_AIR = sign(
        "............",
        "......w...w.",
        ".cc....w...w",
        ".ccc...w...w",
        ".....g..w..w",
        ".....g..w..w",
        ".....g..w..w",
        ".....g..w..w",
        ".ccc...w...w",
        ".cc....w...w",
        "......w...w.",
        "............");

    static final UiSign READY_ANSWER = sign(
        "............",
        ".y...yy...y.",
        "..y..yy..y..",
        "...y....y...",
        "....cccc....",
        "yyy.cccc.yyy",
        "yyy.cccc.yyy",
        "....cccc....",
        "...y....y...",
        "..y..yy..y..",
        ".y...yy...y.",
        "............");

    static final UiSign ZONE_WIRE = sign(
        "rrr.rrrr.rrr",
        "r..r....r..r",
        "r..........r",
        ".r.........r",
        "r..........r",
        "r.........r.",
        "r..........r",
        "r..........r",
        ".r.........r",
        "r..r....r..r",
        "rrr.rrrr.rrr",
        "............");

    static final UiSign ONE_LIGHTNING = sign(
        "rrrrrrrrrrrr",
        "rwwr....rwwr",
        "rwr......rwr",
        "rr........rr",
        "r..........r",
        "r..........r",
        "r..........r",
        "r..........r",
        "rr........rr",
        "rwr......rwr",
        "rwwr....rwwr",
        "rrrrrrrrrrrr");

    static final UiSign SPECIAL_NOT_READY = sign(
        "...g........",
        "...g........",
        "..ggg.......",
        "ggggggg.....",
        ".ggggg......",
        "..ggg.......",
        ".gg.gg...www",
        ".g...g...w.w",
        ".........w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign SPARK_TICK = sign(
        ".....r......",
        "....rwr.....",
        ".....r......",
        "..r.........",
        ".rwr........",
        "..r.........",
        "r........www",
        "wr.......w.w",
        ".........w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign ENERGY_KEY_SOUND = sign(
        "...v........",
        "..vv........",
        "..vVv.......",
        ".vVVv.v.....",
        ".vVVvvv.....",
        "vVVwVVv.....",
        "vVwwVVv..www",
        ".vVVVv...w.w",
        "..vvv....w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign JUMP_LOW = sign(
        "...VV.......",
        "..VvvV......",
        ".VvvvvV.....",
        "...vv.......",
        "...vv.......",
        "...vv.......",
        "...vv....www",
        ".........w.w",
        ".uuuuuu..w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign SPECIAL_HITS = sign(
        "r...r...r...",
        ".r..r..r....",
        "..r.w.r.....",
        "...www......",
        "rrwwwwwrr...",
        "...www......",
        "..r.w.r..www",
        ".r..r....w.w",
        "r...r....w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign SPECIAL_DEPTH = sign(
        "...ww.......",
        "...ww.......",
        "...ww.......",
        ".wwwwww.....",
        "..wwww......",
        "...ww.......",
        ".........www",
        "uuuuuuu..w.w",
        ".........w..",
        ".uuuuu...w..",
        "........ww..",
        "..uuu...ww..");

    static final UiSign LEG_SWING = sign(
        "g.......ww..",
        ".g.....ww...",
        "..g...ww....",
        "g..g.ww.....",
        ".g..www.....",
        "..g..ww.....",
        "...g.ww..www",
        ".........w.w",
        ".........w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign COMES_DOWN = sign(
        "....g.......",
        "....g.......",
        "..g.g.g.....",
        "...ggg......",
        "....g.......",
        "............",
        "g........www",
        "wwwwwwww.w.w",
        ".........w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign SPECIAL_VOICE = sign(
        "....v.......",
        "...vv.......",
        "..vVv..ww...",
        ".vVVv.wwww..",
        ".vVVvvwwww..",
        "..vVVvwwww..",
        "...vvv.wwwww",
        ".........w.w",
        ".........w..",
        ".........w..",
        "........ww..",
        "........ww..");

    static final UiSign ENERGY_WALL = sign(
        "............",
        ".vvv.vvv.vvv",
        ".vVv.vVv.vVv",
        "............",
        "vv.vvv.vvv.v",
        "Vv.vVv.vVv.v",
        "............",
        ".vvv.vvv.vvv",
        ".vVv.vVv.vVv",
        "............",
        "............",
        "............");

    static final UiSign KEY_FIRE = sign(
        "....vvv.....",
        ".u..vvv.....",
        "....vvv.....",
        ".u.vvvvv....",
        "..v.vvv.v...",
        "..v.vvv.v...",
        "..v.vvv.v...",
        "....vvgggggg",
        "....v.gwwwwg",
        "....v.gwvvwg",
        "...vv.gwwwwg",
        "......gggggg");

    /** A frame that burns at the left and is bitten at the lower right. */
    static final UiSign SPECIAL_FRAMES = sign(
        "..B...B.....",
        ".BbB.BbB....",
        ".bbbbbbbggg.",
        ".b........g.",
        ".b........g.",
        ".b........g.",
        ".g.......rr.",
        ".g......r...",
        ".g.....r....",
        ".g.....r..k.",
        ".ggggggr.k.r",
        "............");

    static final UiSign RED_BRAWLER = sign(
        "............",
        "..dddddrrr..",
        ".dddrdrdrrr.",
        ".dddrdrdrrr.",
        ".dddddrrrrr.",
        ".dddddrrrdr.",
        ".dddddrrrdr.",
        "..ddddrrrr..",
        "...dddrrr...",
        "...ddddddd..",
        "...dddrrr...",
        "............");

    // Behind the last sign: a sign that is not read yet would be missing on them.
    private static final Map<String, UiSign> ON_EFFECTS = onEffects();
    private static final Map<String, UiSign> ON_SKILLS = onSkills();

    /**
     * The sign of an effect's switch, or of a skill's, by the id of its tab and its words, or null: what {@link MenuSigns#of} asks
     * first. So the rows of {@code TestTools} say nothing about signs, and a new switch gets its sign here.
     */
    static UiSign of(String tab, String words) {
        return switch (tab) {
            case "effects" -> ON_EFFECTS.get(words);
            case "skills", "fight" -> ON_SKILLS.get(words);
            default -> null;
        };
    }

    private static Map<String, UiSign> onEffects() {
        Map<String, UiSign> signs = new HashMap<>();
        signs.put("All on", white(UiIcon.SHOWN));
        signs.put("All off", white(UiIcon.HIDDEN));
        signs.put(EffectSwitches.HITS.shownName(), HITS);
        signs.put(EffectSwitches.FIRE.shownName(), FIRE);
        signs.put(EffectSwitches.AURA.shownName(), AURA);
        signs.put(EffectSwitches.AURA_IN_MOVES.shownName(), AURA_IN_MOVES);
        signs.put(EffectSwitches.TORN_MOBS.shownName(), TORN_MOBS);
        signs.put(EffectSwitches.WIND_UP.shownName(), WIND_UP);
        signs.put(EffectSwitches.TORN_AIR.shownName(), TORN_AIR);
        signs.put(EffectSwitches.RUSH_LINES.shownName(), RUSH_LINES);
        signs.put(EffectSwitches.LEAP_DUST.shownName(), LEAP_DUST);
        signs.put(EffectSwitches.FURROW.shownName(), FURROW);
        signs.put(EffectSwitches.THROWN_WAY.shownName(), THROWN_WAY);
        signs.put(EffectSwitches.WALL_STAR.shownName(), WALL_STAR);
        signs.put(EffectSwitches.FLOOR_PRESS.shownName(), FLOOR_PRESS);
        signs.put(EffectSwitches.PUSHED_AIR.shownName(), PUSHED_AIR);
        signs.put(EffectSwitches.READY_ANSWER.shownName(), READY_ANSWER);
        signs.put(EffectSwitches.TIMED_HIT.shownName(), TIMED_HIT);
        signs.put(EffectSwitches.TIMED_FIRE.shownName(), TIMED_FIRE);
        signs.put(EffectSwitches.DODGE.shownName(), DODGE);
        signs.put(EffectSwitches.DODGE_SOUND.shownName(), DODGE_SOUND);
        signs.put(EffectSwitches.CURSED_MOBS.shownName(), CURSED_MOBS);
        signs.put(EffectSwitches.HEART.shownName(), HEART);
        signs.put(EffectSwitches.COLORS.shownName(), COLORS);
        signs.put(EffectSwitches.SIDE.shownName(), SIDE);
        signs.put(EffectSwitches.PUSH.shownName(), PUSH);
        signs.put(EffectSwitches.ENERGY_EDGE.shownName(), ENERGY_EDGE);
        signs.put(EffectSwitches.NEW_STEP.shownName(), NEW_STEP);
        signs.put(EffectSwitches.FLASH.shownName(), FLASH);
        signs.put(EffectSwitches.FLASH_VIEW.shownName(), FLASH_VIEW);
        signs.put(EffectSwitches.FLASH_GAUGE.shownName(), FLASH_GAUGE);
        signs.put(EffectSwitches.ZONE_WINGS.shownName(), ZONE_WINGS);
        signs.put(EffectSwitches.PICKED.shownName(), PICKED);
        signs.put(EffectSwitches.SMALL_OWN_WINGS.shownName(), SMALL_OWN_WINGS);
        signs.put(EffectSwitches.SKILL_KEY.shownName(), SKILL_KEY);
        signs.put(EffectSwitches.OUTBURST.shownName(), OUTBURST);
        signs.put(EffectSwitches.THORNS.shownName(), THORNS);
        signs.put(EffectSwitches.BREAK_FREE.shownName(), BREAK_FREE);
        signs.put(EffectSwitches.QUICK_LEGS.shownName(), QUICK_LEGS);
        signs.put(EffectSwitches.REDIRECT.shownName(), REDIRECT);
        signs.put(EffectSwitches.REBOUND.shownName(), REBOUND);
        signs.put(EffectSwitches.BORROWED_TIME.shownName(), BORROWED_TIME);
        signs.put(EffectSwitches.WARDING_RING.shownName(), WARDING_RING);
        signs.put(EffectSwitches.CURSED_SHROUD.shownName(), CURSED_SHROUD);
        signs.put(EffectSwitches.CURSED_SENSE.shownName(), CURSED_SENSE);
        signs.put(EffectSwitches.SURFACE_STRIDE.shownName(), SURFACE_STRIDE);
        signs.put(EffectSwitches.HEAVY_GROUND.shownName(), HEAVY_GROUND);
        signs.put(EffectSwitches.PIERCE.shownName(), PIERCE);
        signs.put(EffectSwitches.RICOCHET.shownName(), RICOCHET);
        signs.put(EffectSwitches.RUBBLE.shownName(), RUBBLE);
        signs.put(EffectSwitches.ON_THE_FLOOR.shownName(), ON_THE_FLOOR);
        signs.put(EffectSwitches.DUST.shownName(), DUST);
        signs.put(EffectSwitches.ENERGY_VOICE.shownName(), ENERGY_VOICE);
        signs.put(EffectSwitches.FOCUS_AGAIN.shownName(), FOCUS_AGAIN);
        signs.put(EffectSwitches.GUARD_GLASS.shownName(), GUARD_GLASS);
        signs.put(EffectSwitches.FINAL_CHARGE.shownName(), FINAL_CHARGE);
        signs.put(EffectSwitches.FINAL_HEART.shownName(), FINAL_HEART);
        signs.put(EffectSwitches.HEAVY_HITS.shownName(), HEAVY_HITS);
        signs.put(EffectSwitches.REFUSED.shownName(), REFUSED);
        signs.put(EffectSwitches.FLASH_READY.shownName(), FLASH_READY);
        signs.put(EffectSwitches.BODY_FIRE.shownName(), BODY_FIRE);
        signs.put(EffectSwitches.FOCUS_FLARE.shownName(), FOCUS_FLARE);
        signs.put(EffectSwitches.AFTERIMAGE.shownName(), AFTERIMAGE);
        signs.put(EffectSwitches.FLASH_SPARKS.shownName(), FLASH_SPARKS);
        signs.put(EffectSwitches.FLASH_HIT.shownName(), FLASH_HIT);
        signs.put(EffectSwitches.SOUND_SET.shownName(), SOUND_SET);
        signs.put(EffectSwitches.RINGS_SOUND.shownName(), RINGS_SOUND);
        signs.put(EffectSwitches.THROW_SOUND.shownName(), THROW_SOUND);
        signs.put(EffectSwitches.ZONE_BEGINS_SOUND.shownName(), ZONE_BEGINS_SOUND);
        signs.put(EffectSwitches.ZONE_ENDS_SOUND.shownName(), ZONE_ENDS_SOUND);
        signs.put(EffectSwitches.FOCUS_GOES_IN_SOUND.shownName(), FOCUS_GOES_IN_SOUND);
        signs.put(EffectSwitches.FOCUS_LANDS_SOUND.shownName(), FOCUS_LANDS_SOUND);
        signs.put(EffectSwitches.CATCH_SOUND.shownName(), CATCH_SOUND);
        signs.put(EffectSwitches.PARRY_SLIP.shownName(), PARRY_SLIP);
        signs.put(EffectSwitches.PLAIN_BLOCK.shownName(), PLAIN_BLOCK);
        signs.put(EffectSwitches.PLAIN_PARRY.shownName(), PLAIN_PARRY);
        signs.put(EffectSwitches.BURNING_NAMES.shownName(), BURNING_NAMES);
        signs.put(EffectSwitches.BRIGHT_LINE.shownName(), BRIGHT_LINE);
        signs.put(EffectSwitches.FOCUS_BODY.shownName(), FOCUS_BODY);
        signs.put(EffectSwitches.SKILL_LIMBS.shownName(), SKILL_LIMBS);
        signs.put(EffectSwitches.JUMP_LEGS.shownName(), JUMP_LEGS);
        signs.put(EffectSwitches.AIR_PUSHES.shownName(), AIR_PUSHES);
        signs.put(EffectSwitches.JUMP_AIM.shownName(), JUMP_AIM);
        signs.put(EffectSwitches.ZONE_WIRE.shownName(), ZONE_WIRE);
        signs.put(EffectSwitches.ONE_LIGHTNING.shownName(), ONE_LIGHTNING);
        signs.put(EffectSwitches.SPECIAL_NOT_READY.shownName(), SPECIAL_NOT_READY);
        signs.put(EffectSwitches.SPARK_TICK.shownName(), SPARK_TICK);
        signs.put(EffectSwitches.ENERGY_KEY_SOUND.shownName(), ENERGY_KEY_SOUND);
        signs.put(EffectSwitches.JUMP_LOW.shownName(), JUMP_LOW);
        signs.put(EffectSwitches.SPECIAL_HITS.shownName(), SPECIAL_HITS);
        signs.put(EffectSwitches.SPECIAL_DEPTH.shownName(), SPECIAL_DEPTH);
        signs.put(EffectSwitches.LEG_SWING.shownName(), LEG_SWING);
        signs.put(EffectSwitches.COMES_DOWN.shownName(), COMES_DOWN);
        signs.put(EffectSwitches.SPECIAL_VOICE.shownName(), SPECIAL_VOICE);
        signs.put(EffectSwitches.ENERGY_WALL.shownName(), ENERGY_WALL);
        signs.put(EffectSwitches.KEY_FIRE.shownName(), KEY_FIRE);
        signs.put(BrawlerColour.RED.shownName(), RED_BRAWLER);
        signs.put(EffectSwitches.SPECIAL_FRAMES.shownName(), SPECIAL_FRAMES);
        return signs;
    }

    /** The switches of the skills themselves, under the words their buttons have on the tabs "Skills" and "Fight". */
    private static Map<String, UiSign> onSkills() {
        Map<String, UiSign> signs = new HashMap<>();
        signs.put("Outburst", OUTBURST);
        signs.put("Thorns", THORNS);
        signs.put("Redirect", REDIRECT);
        signs.put("Cursed dash", QUICK_LEGS);
        signs.put("Ricochet", RICOCHET);
        signs.put("Pierce", PIERCE);
        signs.put("Rubble", RUBBLE);
        signs.put("Timed hit", TIMED_HIT);
        signs.put("Break free", BREAK_FREE);
        signs.put("Rebound", REBOUND);
        signs.put("Borrowed time", BORROWED_TIME);
        signs.put("Warding ring", WARDING_RING);
        signs.put("Cursed shroud", CURSED_SHROUD);
        signs.put("Cursed sense", CURSED_SENSE);
        signs.put("Surface stride", SURFACE_STRIDE);
        signs.put("Wall vault", WALL_VAULT);
        signs.put("Sky hang", SKY_HANG);
        signs.put("Heavy ground", HEAVY_GROUND);
        signs.put("Living bomb", LIVING_BOMB);
        signs.put("Feint", FEINT);
        signs.put("Air master", AIR_MASTER);
        signs.put("Risk vow", RISK_VOW);
        signs.put("No guard", NO_GUARD);
        signs.put("Still Core", STILL_CORE);
        signs.put("Ash and Blood", ASH_AND_BLOOD);
        signs.put("Weightless", WEIGHTLESSNESS);
        signs.put("Blind Sight", BLIND_SIGHT);
        signs.put("Overtime", OVERTIME);
        signs.put("Crushing Tide", CRUSHING_TIDE);
        signs.put("Sound rings", SOUND_RINGS);
        signs.put("Energy surge", ENERGY_SURGE);
        signs.put("Surge back", SURGE_BACK);
        signs.put("Cursed presence", CURSED_PRESENCE);
        signs.put("Perfect dodge", DODGE);
        signs.put("Black Flash", FLASH);
        return signs;
    }

    /** A sign of one colour of the interface, as a sign for a button. */
    private static UiSign white(UiIcon icon) {
        return (graphics, x, y) -> icon.draw(graphics, x, y, UiTheme.TEXT);
    }

    /** A sign in the colours every sign of the test menu shares, also those of {@link MenuSigns}. */
    static UiSign sign(String... rows) {
        return UiSign.ofPixels(PALETTE, rows);
    }
}
