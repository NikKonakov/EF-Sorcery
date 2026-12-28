package com.sorcery.epicfightsorcery.client.testui;

import com.sorcery.epicfightsorcery.client.ui.UiSign;
import java.util.Map;

/**
 * The signs of the buttons of the test menu that are neither an effect nor a skill with a picture of its own: paths, styles,
 * steps and dummies, the rules of the fight, the camera, the test windows (the author, playing: "there are no icons in the
 * test menu"). Twelve by twelve pixels and in the colours of {@link EffectSigns}, which keeps the signs of the effects and is
 * asked first, so one thing has one sign on every tab.
 * <p>
 * Plain on purpose: a figure, an arrow, a bar. Many of these buttons switch a rule, not a picture, and such a sign says little
 * without its name, so the menu opens with the words beside the signs.
 * <p>
 * The menu's grid asks {@link #of}. A button that has no sign here yet keeps its words in every look.
 */
final class MenuSigns {
    private MenuSigns() {}

    /** The sign of a switch that is on. */
    static final UiSign TEST_MODE = EffectSigns.sign(
        "............",
        ".....nn.....",
        "..nn.nn.nn..",
        ".nn..nn..nn.",
        ".n...nn...n.",
        ".n...nn...n.",
        ".n........n.",
        ".n........n.",
        ".nn......nn.",
        "..nn....nn..",
        "...nnnnnn...",
        "............");

    /** The three looks of the menu itself: a sign beside its words, words alone, signs alone. */
    static final UiSign LOOK_BOTH = EffectSigns.sign(
        "............",
        "............",
        ".vvv........",
        ".vVv.wwwwww.",
        ".vvv........",
        "............",
        "............",
        ".vvv........",
        ".vVv.wwwww..",
        ".vvv........",
        "............",
        "............");

    static final UiSign LOOK_WORDS = EffectSigns.sign(
        "............",
        "............",
        ".wwwwwwwww..",
        "............",
        "............",
        ".wwwwwww....",
        "............",
        "............",
        ".wwwwwwwwww.",
        "............",
        "............",
        "............");

    static final UiSign LOOK_SIGNS = EffectSigns.sign(
        "............",
        ".vvvv..vvvv.",
        ".vVVv..vVVv.",
        ".vVVv..vVVv.",
        ".vvvv..vvvv.",
        "............",
        "............",
        ".vvvv..vvvv.",
        ".vVVv..vVVv.",
        ".vVVv..vVVv.",
        ".vvvv..vvvv.",
        "............");

    /** The two paths: a plain figure, and the same one with cursed energy round it. */
    static final UiSign HUMAN = EffectSigns.sign(
        "....ccc.....",
        "....ccc.....",
        "....ccc.....",
        "...wwwww....",
        "..w.www.w...",
        "..w.www.w...",
        "..c.www.c...",
        "....ggg.....",
        "....g.g.....",
        "....g.g.....",
        "...SS.SS....",
        "............");

    static final UiSign SORCERER = EffectSigns.sign(
        ".v..ccc..v..",
        "....ccc.....",
        "v...ccc...v.",
        "...wwwww....",
        ".vw.www.wv..",
        "..w.www.w...",
        "v.c.www.c.v.",
        "....ggg.....",
        ".v..g.g..v..",
        "....g.g.....",
        "...SS.SS....",
        "............");

    /** The four styles, each by what it does most: the crossed forearms of Base, the Brawler's fist in his color, the wide shoulders of the Powerhouse, the Trickster's high kick. */
    static final UiSign STYLE_BASE = EffectSigns.sign(
        "............",
        ".gg......gg.",
        ".ggg....ggg.",
        "..ggg..ggg..",
        "...gggggg...",
        "....gwwg....",
        "....gwwg....",
        "...gggggg...",
        "..ggg..ggg..",
        ".ccc....ccc.",
        ".cc......cc.",
        "............");

    static final UiSign STYLE_BRAWLER = EffectSigns.sign(
        "............",
        "..rrrrrrrr..",
        ".rrdrdrdrrr.",
        ".rrdrdrdrrr.",
        ".rrrrrrrrrr.",
        ".rrrrrrrrdr.",
        ".rrrrrrrrdr.",
        "..rrrrrrrr..",
        "...rrrrrr...",
        "...dddddd...",
        "...rrrrrr...",
        "............");

    static final UiSign STYLE_POWERHOUSE = EffectSigns.sign(
        "....ccc.....",
        "....ccc.....",
        ".wwwwwwwww..",
        "wwwwwwwwwww.",
        "ww.wwwww.ww.",
        "ww.wwwww.ww.",
        "cc..www..cc.",
        "....www.....",
        "....g.g.....",
        "....g.g.....",
        "...SS.SS....",
        "............");

    static final UiSign STYLE_TRICKSTER = EffectSigns.sign(
        "...ccc......",
        "...ccc....SS",
        "...ccc...gg.",
        "..wwww..gg..",
        ".w.www.gg...",
        ".w.wwwgg....",
        ".c.www......",
        "...gg.......",
        "...gg.......",
        "...gg.......",
        "..SSS.......",
        "............");

    /** The steps of a style as a stair: as many treads are lit as the step counts. */
    static final UiSign STEP_LAG = EffectSigns.sign(
        "............",
        ".........GG.",
        ".........GG.",
        ".......GGGG.",
        ".......GGGG.",
        ".....GGGGGG.",
        ".....GGGGGG.",
        "...GGGGGGGG.",
        "...GGGGGGGG.",
        ".VVGGGGGGGG.",
        ".VVGGGGGGGG.",
        ".VVGGGGGGGG.");

    static final UiSign STEP_ECHO = EffectSigns.sign(
        "............",
        ".........GG.",
        ".........GG.",
        ".......GGGG.",
        ".......GGGG.",
        ".....GGGGGG.",
        ".....GGGGGG.",
        "...VVGGGGGG.",
        "...VVGGGGGG.",
        ".vvVVGGGGGG.",
        ".vvVVGGGGGG.",
        ".vvVVGGGGGG.");

    static final UiSign STEP_RHYTHM = EffectSigns.sign(
        "............",
        ".........GG.",
        ".........GG.",
        ".......GGGG.",
        ".......GGGG.",
        ".....VVGGGG.",
        ".....VVGGGG.",
        "...vvVVGGGG.",
        "...vvVVGGGG.",
        ".vvvvVVGGGG.",
        ".vvvvVVGGGG.",
        ".vvvvVVGGGG.");

    static final UiSign STEP_MASTERY = EffectSigns.sign(
        "............",
        ".........GG.",
        ".........GG.",
        ".......VVGG.",
        ".......VVGG.",
        ".....vvVVGG.",
        ".....vvVVGG.",
        "...vvvvVVGG.",
        "...vvvvVVGG.",
        ".vvvvvvVVGG.",
        ".vvvvvvVVGG.",
        ".vvvvvvVVGG.");

    /** The last tread is in the color of Black Flash. Not the sign of the switch "Black Flash" on the tab Fight: that is the rule, this the step. */
    static final UiSign STEP_FLASH = EffectSigns.sign(
        "............",
        ".........rr.",
        ".........rr.",
        ".......vvrr.",
        ".......vvrr.",
        ".....vvvvrr.",
        ".....vvvvrr.",
        "...vvvvvvrr.",
        "...vvvvvvrr.",
        ".vvvvvvvvrr.",
        ".vvvvvvvvrr.",
        ".vvvvvvvvrr.");

    /** The dummies: the same post each time, and beside it what this one does. */
    static final UiSign DUMMY_STANDS = EffectSigns.sign(
        "....ccc.....",
        "....ccc.....",
        "....ccc.....",
        "...yyyyy....",
        "....yyy.....",
        "....yyy.....",
        "....yyy.....",
        ".....S......",
        ".....S......",
        ".....S......",
        "...SSSSS....",
        "............");

    static final UiSign DUMMY_CAN_DIE = EffectSigns.sign(
        "..ccc.......",
        "..ccc..r.r..",
        "..ccc.rrrrr.",
        ".yyyyyrrrrr.",
        "..yyy..rrr..",
        "..yyy...r...",
        "..yyy.......",
        "...S........",
        "...S........",
        "...S........",
        ".SSSSS......",
        "............");

    static final UiSign DUMMY_CURSED = EffectSigns.sign(
        "v...nnn..v..",
        "....rnr.....",
        ".v..nnn.v...",
        "...yyyyy....",
        "....yyy.....",
        "v...yyy...v.",
        "....yyy.....",
        ".v...S...v..",
        ".....S......",
        ".....S......",
        "...SSSSS....",
        "............");

    static final UiSign DUMMY_FLIES = EffectSigns.sign(
        ".ccc........",
        ".ccc...wwww.",
        ".ccc.....ww.",
        "yyyyy...w.w.",
        ".yyy...w..w.",
        ".yyy..w.....",
        ".yyy........",
        "..S.........",
        "..S...g..g..",
        "..S....g..g.",
        "SSSSS.......",
        "............");

    static final UiSign DUMMY_SHOOTS = EffectSigns.sign(
        ".ccc........",
        ".ccc........",
        ".ccc.....w..",
        "yyyyy.wwwww.",
        ".yyy.....w..",
        ".yyy........",
        ".yyy........",
        "..S.........",
        "..S.........",
        "..S.........",
        "SSSSS.......",
        "............");

    static final UiSign DUMMY_REMOVE = EffectSigns.sign(
        ".ccc........",
        ".ccc........",
        ".ccc..r...r.",
        "yyyyy..r.r..",
        ".yyy....r...",
        ".yyy...r.r..",
        ".yyy..r...r.",
        "..S.........",
        "..S.........",
        "..S.........",
        "SSSSS.......",
        "............");

    /** The key, and what it started goes on from it. */
    static final UiSign STARTED_GO_ON = EffectSigns.sign(
        "............",
        "............",
        "ggggg.......",
        "gwwwg...V...",
        "gwvwg....V..",
        "gwwwg.vvvvV.",
        "ggggg....V..",
        "........V...",
        "............",
        "............",
        "............",
        "............");

    /** An enemy at a wall, and the way straight off it. */
    static final UiSign OFF_THE_WALL = EffectSigns.sign(
        ".........sSs",
        ".........sss",
        ".........Sss",
        "..V......sSs",
        ".V.......sss",
        "Vvvvvvvrrsss",
        ".V.....rrSss",
        "..V......sSs",
        ".........sss",
        ".........Sss",
        "............",
        "............");

    /** What the cursed energy does for the legs. Violet is the energy, as on the tab Effects. */
    static final UiSign CURSED_DODGES = EffectSigns.sign(
        "....www.....",
        "....w.w.....",
        "....www.....",
        "..V.wwwww.V.",
        ".V..w.w.w..V",
        "V...w.w.w...",
        ".V....w....V",
        "..V..www..V.",
        ".....w.w....",
        ".....w.w....",
        "....ww.ww...",
        "............");

    static final UiSign CURSED_SPRINT = EffectSigns.sign(
        "............",
        ".V...V......",
        ".vV..vV.....",
        "..vV..vV....",
        "...vV..vV...",
        "....vV..vV..",
        "....vV..vV..",
        "...vV..vV...",
        "..vV..vV....",
        ".vV..vV.....",
        ".V...V......",
        "............");

    static final UiSign CURSED_JUMP = EffectSigns.sign(
        ".....VV.....",
        "....VvvV....",
        "...VvvvvV...",
        "..VvvvvvvV..",
        "....vvvv....",
        "....vvvv....",
        "....vvvv....",
        "....vvvv....",
        "............",
        "..u......u..",
        ".uuuuuuuuuu.",
        "............");

    /** A fall that ends on something soft. */
    static final UiSign SOFT_LANDING = EffectSigns.sign(
        "....wwww....",
        "....wwww....",
        "....wwww....",
        "..wwwwwwww..",
        "...wwwwww...",
        "....wwww....",
        ".....ww.....",
        "............",
        "n..........n",
        "nn........nn",
        ".nnnnnnnnnn.",
        "..nnnnnnnn..");

    /** A shoe on a plate of blocks in the air. */
    static final UiSign AIR_PUSHES = EffectSigns.sign(
        "...ww.....V.",
        "...ww....VVV",
        "...ww.....V.",
        "...ww.....V.",
        "...wwww...V.",
        "...wwwww....",
        "............",
        "..vvvvvvv...",
        "..vVvVvVv...",
        "............",
        "...u..u.u...",
        "....u....u..");

    /** A fall that ends at a plate of energy over the ground. */
    static final UiSign PUSH_STOPS_FALL = EffectSigns.sign(
        ".....gg.....",
        ".....gg.....",
        ".....gg.....",
        "...gggggg...",
        "....gggg....",
        ".....gg.....",
        "............",
        ".VVVVVVVVVV.",
        ".vvvvvvvvvv.",
        "............",
        "............",
        ".SSSSSSSSSS.");

    static final UiSign JUMP_AT_ENEMY = EffectSigns.sign(
        "........rrr.",
        "........rdr.",
        "........rrr.",
        "...VVVVV....",
        ".....vvV....",
        "....vv.V....",
        "...vv..V....",
        "..vv........",
        ".vv.........",
        "vv..........",
        "............",
        "............");

    /** Two by two blocks. */
    static final UiSign BIG_CHUNK = EffectSigns.sign(
        "............",
        ".gsss..gsss.",
        ".ssss..ssss.",
        ".ssss..ssss.",
        ".sssS..sssS.",
        "............",
        "............",
        ".gsss..gsss.",
        ".ssss..ssss.",
        ".ssss..ssss.",
        ".sssS..sssS.",
        "............");

    /** A tiny mob in two halves. */
    static final UiSign TEAR_TINY = EffectSigns.sign(
        "............",
        "............",
        ".nnn...nnn..",
        ".nrnn...nrn.",
        ".nnn...nnnn.",
        ".nnnn...nnn.",
        ".nnn...nnnn.",
        ".nnnn...nnn.",
        "............",
        "............",
        "............",
        "............");

    /** Both fists up and the feet apart. */
    static final UiSign FIGHT_STANCE = EffectSigns.sign(
        "....ccc.....",
        ".cc.ccc.cc..",
        ".ww.ccc.ww..",
        ".wwwwwwwww..",
        "....www.....",
        "....www.....",
        "....www.....",
        "...ww.ww....",
        "..ww...ww...",
        "..ww...ww...",
        ".SSS...SSS..",
        "............");

    /** Three blows, and the way back to the first. */
    static final UiSign SERIES_ANEW = EffectSigns.sign(
        "............",
        "..wwwwwww...",
        ".w.......w..",
        ".w.......w..",
        "www......w..",
        ".w..........",
        "............",
        "yy..yy..yy..",
        "yy..yy..yy..",
        "............",
        "............",
        "............");

    /** A hook, and the 2 beside it. */
    static final UiSign SECOND_HOOK = EffectSigns.sign(
        "............",
        ".......rrrr.",
        ".....rr....r",
        "....rrr....r",
        "ww...rr....r",
        "..w....r...r",
        ".w.........r",
        "w.........r.",
        "www......r..",
        "............",
        "............",
        "............");

    /** A special, the star, with the Focus added to it. */
    static final UiSign FOCUS_SPECIALS = EffectSigns.sign(
        ".........b..",
        "....y...bbb.",
        "....y....b..",
        "...yyy......",
        "yyyyyyyyy...",
        ".yyyyyyy....",
        "..yyyyy.....",
        "..yyyyy.....",
        ".yyy.yyy....",
        ".y.....y....",
        "............",
        "............");

    /** Two leaps, one out of the other. */
    static final UiSign LEAPS_GO_ON = EffectSigns.sign(
        "............",
        "............",
        "............",
        "..VV....VV..",
        ".V..V..V..V.",
        "V....VV....V",
        "v..........v",
        "............",
        "ww...ww...ww",
        "............",
        "............",
        "............");

    /** A clock, and the Focus at its end. */
    static final UiSign LATE_FOCUS = EffectSigns.sign(
        "....wwww....",
        "..ww....ww..",
        ".w...w....w.",
        ".w...w....w.",
        "w....w.....w",
        "w....wwww..w",
        "w..........w",
        "w.......bbbb",
        ".w.....bbBBb",
        ".w.....bBBBb",
        "..ww...bBBBb",
        "....www.bbb.");

    /** A slow move takes the Focus at its start, a quick one until its blow at the right end. */
    static final UiSign BY_THE_MOVE = EffectSigns.sign(
        "............",
        "............",
        ".bbGGGGGGGw.",
        ".bbGGGGGGGw.",
        "............",
        "............",
        "............",
        ".bbbbbw.....",
        ".bbbbbw.....",
        "............",
        "............",
        "............");

    /** A raised knee and three blows. */
    static final UiSign KNEE_BLOWS = EffectSigns.sign(
        ".cc.........",
        ".ccc........",
        "..cccc...y..",
        "...ccccc....",
        "....ccccc.y.",
        ".....cccc...",
        "....ccc..y..",
        "...ccc......",
        "...cc.......",
        "...cc.......",
        "..ccc.......",
        "............");

    static final UiSign VOICES = EffectSigns.sign(
        "............",
        ".wwwwwwwww..",
        "w.........w.",
        "w.........w.",
        "w.n..n..n.w.",
        "w.........w.",
        "w.........w.",
        ".wwwwwwwww..",
        "...ww.......",
        "..ww........",
        "..w.........",
        "............");

    static final UiSign DIG_BLOCKS = EffectSigns.sign(
        "............",
        "..gggggg....",
        ".gg....ggg..",
        ".g......cgg.",
        ".......cc.g.",
        "......cc..g.",
        ".....cc.....",
        "....cc......",
        "...cc.......",
        "..cc........",
        ".cc.........",
        "............");

    static final UiSign RUN_HIT_AIMS = EffectSigns.sign(
        ".....w......",
        ".....w......",
        "...wwwww....",
        "..w..w..w...",
        "..w.....w...",
        "www..r..www.",
        "..w.....w...",
        "..w..w..w...",
        "...wwwww....",
        ".....w......",
        ".....w......",
        "............");

    /** A long way, measured out below. */
    static final UiSign RAM_FROM_AFAR = EffectSigns.sign(
        "............",
        "............",
        ".......w....",
        ".......ww...",
        "wwwwwwwwww..",
        "wwwwwwwwwww.",
        "wwwwwwwwww..",
        ".......ww...",
        ".......w....",
        "............",
        "g..g..g..g..",
        "............");

    /** He catches himself low after a run. */
    static final UiSign RUN_ENDINGS = EffectSigns.sign(
        "............",
        "............",
        "............",
        "g......ccc..",
        ".g.....ccc..",
        "g..wwwwccc..",
        ".g.wwwww....",
        "g..ww..ww...",
        "...ww...ww..",
        "..SSS...SS..",
        "............",
        "............");

    static final UiSign WEAPON_STYLES = EffectSigns.sign(
        ".........ww.",
        "........www.",
        ".......www..",
        "......www...",
        ".....www....",
        "....www.....",
        ".g.www......",
        ".ggww.......",
        "..ggg.......",
        ".cc.gg......",
        "cc..........",
        "............");

    /** A blow stops at the stance, and the answer goes back. */
    static final UiSign ANSWER_STANCE = EffectSigns.sign(
        ".....r...w..",
        "......r..w..",
        "rrrrrrrr.w..",
        "......r..w..",
        ".....r...w..",
        ".........w..",
        "...y.....w..",
        "..y......w..",
        ".yyyyyyyyw..",
        "..y......w..",
        "...y.....w..",
        "............");

    /** Only to the sides, in the Brawler's color. */
    static final UiSign SIDE_DODGES = EffectSigns.sign(
        "............",
        "............",
        "............",
        "..r......r..",
        ".rr..cc..rr.",
        "rrrr.cc.rrrr",
        ".rr..cc..rr.",
        "..r......r..",
        "............",
        "............",
        "............",
        "............");

    static final UiSign ENERGY_BLOCK = EffectSigns.sign(
        "............",
        ".gggggggggg.",
        ".gvvvvvvvvg.",
        ".gvvVVVVvvg.",
        ".gvvVVVVvvg.",
        ".gvvvvvvvvg.",
        "..gvvvvvvg..",
        "..gvvvvvvg..",
        "...gvvvvg...",
        "....gvvg....",
        ".....gg.....",
        "............");

    /** His feet are fast to the spot. */
    static final UiSign STILL_IN_STANCES = EffectSigns.sign(
        "....www.....",
        "....www.....",
        "....www.....",
        "...wwwww....",
        "..w.www.w...",
        "..w.www.w...",
        "....www.....",
        "....w.w.....",
        "....w.w.....",
        "..yyw.wyy...",
        "..yyyyyyy...",
        "............");

    static final UiSign STANCE_ENTRIES = EffectSigns.sign(
        "......www...",
        "......www...",
        "......www...",
        ".....wwwww..",
        ".y..w.www.w.",
        "..y.w.www.w.",
        "yyyy..www...",
        "..y...w.w...",
        ".y....w.w...",
        ".....ww.ww..",
        "............",
        "............");

    /** The gauge of Black Flash, full to its end. */
    static final UiSign FULL_GAUGE = EffectSigns.sign(
        "............",
        "r..........r",
        ".r........r.",
        "............",
        ".wwwwwwwwww.",
        ".wrrrrrrrrw.",
        ".wrrrrrrrrw.",
        ".wwwwwwwwww.",
        "............",
        ".r........r.",
        "r..........r",
        "............");

    /** The rules of Black Flash: its bolt, and beside it what the rule asks for. */
    static final UiSign NEEDS_FOCUS = EffectSigns.sign(
        "............",
        "............",
        "..rr........",
        ".rr.........",
        "rr.....bbb..",
        "rrrr..bBBBb.",
        "..rr..bBwBb.",
        ".rr...bBBBb.",
        "rr.....bbb..",
        "r...........",
        "............",
        "............");

    static final UiSign SERIES_END = EffectSigns.sign(
        "............",
        "............",
        "..........rr",
        ".........rr.",
        "........rr..",
        "........rrrr",
        "ww.ww.ww..rr",
        "ww.ww.ww.rr.",
        "........rr..",
        "........r...",
        "............",
        "............");

    static final UiSign FIRST_FLASH = EffectSigns.sign(
        "............",
        "............",
        "..ww.....rr.",
        ".www....rr..",
        "..ww...rr...",
        "..ww...rrrr.",
        "..ww.....rr.",
        "..ww....rr..",
        ".wwww..rr...",
        ".......r....",
        "............",
        "............");

    static final UiSign AT_A_SHOOTER = EffectSigns.sign(
        "............",
        "............",
        "..c.......rr",
        "...c.....rr.",
        "....c...rr..",
        "wwwwcw..rrrr",
        "....c.....rr",
        "...c.....rr.",
        "..c.....rr..",
        "........r...",
        "............",
        "............");

    /** The Zone is the ring; what stands in it is the rule. */
    static final UiSign ZONE = EffectSigns.sign(
        "...rrrrrr...",
        "..rr....rr..",
        ".rr......rr.",
        "rr........rr",
        "r....rr....r",
        "r...rrrr...r",
        "r...rrrr...r",
        "r....rr....r",
        "rr........rr",
        ".rr......rr.",
        "..rr....rr..",
        "...rrrrrr...");

    static final UiSign ZONE_REST = EffectSigns.sign(
        "...rrrrrr...",
        "..rr....rr..",
        ".rr......rr.",
        "rr...w....rr",
        "r....w.....r",
        "r....w.....r",
        "r....www...r",
        "r..........r",
        "rr........rr",
        ".rr......rr.",
        "..rr....rr..",
        "...rrrrrr...");

    static final UiSign ZONE_MOVES = EffectSigns.sign(
        "...rrrrrr...",
        "..rr....rr..",
        ".rr......rr.",
        "rr...ww...rr",
        "r....ww....r",
        "r..wwwwww..r",
        "r..wwwwww..r",
        "r....ww....r",
        "rr...ww...rr",
        ".rr......rr.",
        "..rr....rr..",
        "...rrrrrr...");

    static final UiSign ZONE_GLIDE = EffectSigns.sign(
        "...rrrrrr...",
        "..rr....rr..",
        ".rr......rr.",
        "rr......w.rr",
        "r........w.r",
        "wwwwwwwwwwwr",
        "r........w.r",
        "r.......w..r",
        "rr........rr",
        ".rr......rr.",
        "..rr....rr..",
        "...rrrrrr...");

    /** Two images fade behind the one who arrives. */
    static final UiSign ZONE_SHADOW = EffectSigns.sign(
        "...rrrrrr...",
        "..rr....rr..",
        ".rr......rr.",
        "rr.......wrr",
        "r.....g..w.r",
        "r..g..g.wwwr",
        "r.......w.wr",
        "r..g..g..w.r",
        "rr....g.w.rr",
        ".rr.....wrr.",
        "..rr....rr..",
        "...rrrrrr...");

    static final UiSign ZONE_WAITS = EffectSigns.sign(
        "...rrrrrr...",
        "..rr....rr..",
        ".rr......rr.",
        "rr..w..w..rr",
        "r...w..w...r",
        "r...w..w...r",
        "r...w..w...r",
        "r...w..w...r",
        "rr..w..w..rr",
        ".rr......rr.",
        "..rr....rr..",
        "...rrrrrr...");

    /** The feet stand under the bolt. */
    static final UiSign FLASH_CHECK = EffectSigns.sign(
        ".....rr.....",
        "....rr......",
        "...rrrr.....",
        ".....rr.....",
        "....rr......",
        "............",
        ".ww....ww...",
        ".ww....ww...",
        ".wwww..wwww.",
        ".wwww..wwww.",
        "yyyyyyyyyyy.",
        "............");

    static final UiSign ZONE_MUSIC = EffectSigns.sign(
        "..rrrr......",
        ".rr..rr.....",
        "rr....rr....",
        "r......r....",
        "r......r....",
        "rr....rr....",
        ".rr..rr..www",
        "..rrrr...w.w",
        ".........w..",
        ".........w..",
        "........ww..",
        "........ww..");

    /** The sweep out of the block, to all sides, without the blow before it: the guard in the middle. */
    static final UiSign ZONE_AT_ONCE = EffectSigns.sign(
        ".....y......",
        "....yyy.....",
        "............",
        "............",
        ".y..ggg..y..",
        "yy..ggg..yy.",
        ".y..ggg..y..",
        ".....g......",
        "............",
        "....yyy.....",
        ".....y......",
        "............");

    /** The ring of the Zone with the sign for "without end" in it. */
    static final UiSign ZONE_ENDLESS = EffectSigns.sign(
        "...rrrrrr...",
        "..rr....rr..",
        ".rr......rr.",
        "rr........rr",
        "r...w..w...r",
        "r..w.ww.w..r",
        "r..w.ww.w..r",
        "r...w..w...r",
        "rr........rr",
        ".rr......rr.",
        "..rr....rr..",
        "...rrrrrr...");

    /** The picture stands still, the pause, for as long as the bar below. */
    static final UiSign FREEZE_SHORT = EffectSigns.sign(
        "............",
        ".ww.ww......",
        ".ww.ww......",
        ".ww.ww......",
        ".ww.ww......",
        ".ww.ww......",
        "............",
        "............",
        ".BBB........",
        ".BBB........",
        "............",
        "............");

    static final UiSign FREEZE_MEDIUM = EffectSigns.sign(
        "............",
        ".ww.ww......",
        ".ww.ww......",
        ".ww.ww......",
        ".ww.ww......",
        ".ww.ww......",
        "............",
        "............",
        ".BBBBBB.....",
        ".BBBBBB.....",
        "............",
        "............");

    static final UiSign FREEZE_LONG = EffectSigns.sign(
        "............",
        ".ww.ww......",
        ".ww.ww......",
        ".ww.ww......",
        ".ww.ww......",
        ".ww.ww......",
        "............",
        "............",
        ".BBBBBBBBBB.",
        ".BBBBBBBBBB.",
        "............",
        "............");

    /** Two ways: the dash above, the hit out of a run below. */
    static final UiSign LENGTHS_USUAL = EffectSigns.sign(
        "............",
        "............",
        ".........w..",
        ".wwwwwwwwww.",
        ".........w..",
        "............",
        "............",
        ".........y..",
        ".yyyyyyyyyy.",
        ".........y..",
        "............",
        "............");

    static final UiSign LENGTHS_OLD_DASH = EffectSigns.sign(
        "............",
        "............",
        "....w.......",
        ".wwwww......",
        "....w.......",
        "............",
        "............",
        ".........y..",
        ".yyyyyyyyyy.",
        ".........y..",
        "............",
        "............");

    static final UiSign LENGTHS_SHORT = EffectSigns.sign(
        "............",
        "............",
        "....w.......",
        ".wwwww......",
        "....w.......",
        "............",
        "............",
        "....y.......",
        ".yyyyy......",
        "....y.......",
        "............",
        "............");

    /** Two sheets. */
    static final UiSign COPY = EffectSigns.sign(
        "............",
        "...wwwwww...",
        "...w....w...",
        ".wwwwww.w...",
        ".w....w.w...",
        ".w.gg.w.w...",
        ".w....w.w...",
        ".w.gg.www...",
        ".w....w.....",
        ".wwwwww.....",
        "............",
        "............");

    /** Back to the start. On two tabs, for the numbers and for the switches. */
    static final UiSign RESET_NUMBERS = EffectSigns.sign(
        "............",
        "...wwwww.w..",
        "..w.....ww..",
        ".w....wwww..",
        ".w..........",
        ".w..........",
        ".w........w.",
        ".w........w.",
        "..w......w..",
        "...wwwwww...",
        "............",
        "............");

    /** A camera. */
    static final UiSign CAMERA = EffectSigns.sign(
        "............",
        "............",
        "..ww........",
        ".wwwwwww..w.",
        ".wwwwwww.ww.",
        ".ww.wwwwwww.",
        ".ww.wwwwwww.",
        ".wwwwwww.ww.",
        ".wwwwwww..w.",
        "............",
        "............",
        "............");

    /** Head and shoulders from behind, and the camera at one of them. */
    static final UiSign CAMERA_LEFT = EffectSigns.sign(
        "............",
        ".....ccc....",
        "....ccccc...",
        "....ccccc...",
        ".....ccc....",
        "...ggggggg..",
        "..ggggggggg.",
        "..ggggggggg.",
        "............",
        "BB..........",
        "BB..........",
        "............");

    static final UiSign CAMERA_RIGHT = EffectSigns.sign(
        "............",
        ".....ccc....",
        "....ccccc...",
        "....ccccc...",
        ".....ccc....",
        "...ggggggg..",
        "..ggggggggg.",
        "..ggggggggg.",
        "............",
        "..........BB",
        "..........BB",
        "............");

    /** The body follows the turn. */
    static final UiSign BODY_TURNS = EffectSigns.sign(
        "....www.....",
        "....www.....",
        "...wwwww....",
        "..w.www.w...",
        "....www.....",
        "....w.w.....",
        "....w.w.....",
        "............",
        "y.......yyy.",
        "y........y..",
        ".yyyyyyyy...",
        "............");

    /** Where the camera stands behind him. */
    static final UiSign PLACE_CLOSE = EffectSigns.sign(
        "............",
        "............",
        "............",
        "............",
        "....BB..www.",
        "....BB..www.",
        ".......wwwww",
        "........www.",
        "........www.",
        "........w.w.",
        "........w.w.",
        "............");

    static final UiSign PLACE_SHOULDER = EffectSigns.sign(
        "............",
        "............",
        "............",
        "............",
        ".BB.....www.",
        ".BB.....www.",
        ".......wwwww",
        "........www.",
        "........www.",
        "........w.w.",
        "........w.w.",
        "............");

    static final UiSign PLACE_HIGH = EffectSigns.sign(
        "BB..........",
        "BB..........",
        "............",
        "............",
        "........www.",
        "........www.",
        ".......wwwww",
        "........www.",
        "........www.",
        "........w.w.",
        "........w.w.",
        "............");

    /** What the row "Shown" draws: each as it looks on the screen, made small. */
    static final UiSign HIT_BOXES = EffectSigns.sign(
        "ww.ww.ww.ww.",
        "w.........w.",
        "....www.....",
        "w...www...w.",
        "w..wwwww..w.",
        "....www.....",
        "w...www...w.",
        "w...w.w...w.",
        "....w.w.....",
        "w.........w.",
        "ww.ww.ww.ww.",
        "............");

    static final UiSign ZONE_SIGN = EffectSigns.sign(
        ".....y......",
        "....yyy.....",
        "............",
        ".....w......",
        ".y...w...y..",
        "yy.wwwww.yy.",
        ".y...w...y..",
        ".....w......",
        "............",
        "....yyy.....",
        ".....y......",
        "............");

    static final UiSign ENERGY_RING = EffectSigns.sign(
        "...bbbbb....",
        "..b.....b...",
        ".b...w...b..",
        "b....w....b.",
        "b....w....b.",
        "b.wwwwwww.b.",
        "b....w....b.",
        "b....w....b.",
        ".b...w...b..",
        "..b.....b...",
        "...bbbbb....",
        "............");

    static final UiSign TOO_LITTLE_FOCUS = EffectSigns.sign(
        "............",
        ".........yy.",
        ".........yy.",
        ".........yy.",
        "gggggggg.yy.",
        "gbb....g.yy.",
        "gbb....g....",
        "gggggggg.yy.",
        ".........yy.",
        "............",
        "............",
        "............");

    static final UiSign FLASH_MOVES = EffectSigns.sign(
        "............",
        "............",
        "wwwwww....rr",
        ".........rr.",
        "........rr..",
        "wwwww...rrrr",
        "..........rr",
        ".........rr.",
        "wwwwww..rr..",
        "........r...",
        "............",
        "............");

    static final UiSign BALANCE = EffectSigns.sign(
        "............",
        ".....ww.....",
        ".....ww.....",
        "wwwwwwwwwwww",
        ".w...ww...w.",
        "www..ww..www",
        ".....ww.....",
        ".....ww.....",
        ".....ww.....",
        "...wwwwww...",
        "............",
        "............");

    static final UiSign JUMP_CHARGE = EffectSigns.sign(
        "............",
        ".gggg....w..",
        ".g..g...www.",
        ".g..g..wwwww",
        ".g..g....w..",
        ".gvvg....w..",
        ".gvvg....w..",
        ".gvvg....w..",
        ".gvvg....w..",
        ".gvvg.......",
        ".gggg.......",
        "............");

    static final UiSign SKILL_RESTS = EffectSigns.sign(
        "............",
        "............",
        ".......w....",
        "............",
        "vvv.vvv.GGG.",
        "vVv.vVv.GGG.",
        "vvv.vvv.GGG.",
        "............",
        "............",
        "............",
        "............",
        "............");

    static final UiSign RESET_SWITCHES = EffectSigns.sign(
        "............",
        "...wwwww.w..",
        "..w.....ww..",
        ".w....wwww..",
        ".w..........",
        ".w..........",
        ".w........w.",
        ".w........w.",
        "..w......w..",
        "...wwwwww...",
        "............",
        "............");

    /** The test windows: a window with what stands in it. */
    static final UiSign WINDOW_VALUES = EffectSigns.sign(
        "............",
        "wwwwwwwwwww.",
        "wGGGGGGGGGw.",
        "w.........w.",
        "w.gg.gggg.w.",
        "w.........w.",
        "w.gg.ggg..w.",
        "w.........w.",
        "w.gg.gggg.w.",
        "w.........w.",
        "wwwwwwwwwww.",
        "............");

    static final UiSign WINDOW_LOG = EffectSigns.sign(
        "............",
        "wwwwwwwwwww.",
        "wGGGGGGGGGw.",
        "w.........w.",
        "w.y.ggggg.w.",
        "w.........w.",
        "w.r.ggg...w.",
        "w.........w.",
        "w.y.gggg..w.",
        "w.........w.",
        "wwwwwwwwwww.",
        "............");

    static final UiSign WINDOW_ENEMY = EffectSigns.sign(
        "............",
        "wwwwwwwwwww.",
        "wGGGGGGGGGw.",
        "w.........w.",
        "w..rr.rr..w.",
        "w..rr.rr..w.",
        "w.........w.",
        "w..rrrrr..w.",
        "w.........w.",
        "w.........w.",
        "wwwwwwwwwww.",
        "............");

    /** The book with a tick, and with the bolt. */
    static final UiSign ALL_GOALS = EffectSigns.sign(
        "............",
        "gwwwwwww....",
        "gw.....w....",
        "gw.....w....",
        "gw.....w....",
        "gw.....w...n",
        "gw.....w..nn",
        "gw....nw.nn.",
        "gwwwwwnnnn..",
        "gggggggnn...",
        "............",
        "............");

    static final UiSign BOOK_LIGHTNING = EffectSigns.sign(
        "............",
        "gwwwwwww....",
        "gw.....w....",
        "gw.....w.rr.",
        "gw.....wrr..",
        "gw.....rr...",
        "gw.....rrrr.",
        "gw.....w.rr.",
        "gwwwwwwwrr..",
        "gggggggrr...",
        ".......r....",
        "............");

    /** The rows over the tabs, which stand on every one, by the words of the button. */
    private static final Map<String, UiSign> ALWAYS = Map.ofEntries(
        Map.entry("On", TEST_MODE),
        Map.entry("Signs + words", LOOK_BOTH),
        Map.entry("Words", LOOK_WORDS),
        Map.entry("Signs", LOOK_SIGNS));

    /** The tab "Set", by the words of the button. */
    private static final Map<String, UiSign> ON_SET = Map.ofEntries(
        Map.entry("Human", HUMAN),
        Map.entry("Sorcerer", SORCERER),
        Map.entry("Base", STYLE_BASE),
        Map.entry("Brawler", STYLE_BRAWLER),
        Map.entry("Powerhouse", STYLE_POWERHOUSE),
        Map.entry("Trickster", STYLE_TRICKSTER),
        Map.entry("Lag", STEP_LAG),
        Map.entry("Echo", STEP_ECHO),
        Map.entry("Rhythm", STEP_RHYTHM),
        Map.entry("Mastery", STEP_MASTERY),
        Map.entry("Black Flash", STEP_FLASH),
        Map.entry("Stands", DUMMY_STANDS),
        Map.entry("Can die", DUMMY_CAN_DIE),
        Map.entry("Cursed", DUMMY_CURSED),
        Map.entry("Flies", DUMMY_FLIES),
        Map.entry("Shoots", DUMMY_SHOOTS),
        Map.entry("Remove", DUMMY_REMOVE));

    /** The tab "Skills": what {@link EffectSigns} has no sign for, by the words of the button. */
    private static final Map<String, UiSign> ON_SKILLS = Map.ofEntries(
        Map.entry("Started goes on", STARTED_GO_ON),
        Map.entry("Off the wall", OFF_THE_WALL),
        Map.entry("Cursed dodges", CURSED_DODGES),
        Map.entry("Cursed sprint", CURSED_SPRINT),
        Map.entry("Cursed jump", CURSED_JUMP),
        Map.entry("Soft landing", SOFT_LANDING),
        Map.entry("Air pushes", AIR_PUSHES),
        Map.entry("Push stops fall", PUSH_STOPS_FALL),
        Map.entry("Jump at enemy", JUMP_AT_ENEMY),
        Map.entry("Big chunk", BIG_CHUNK));

    /** The tab "Fight": its rules, by the words of the button. */
    private static final Map<String, UiSign> ON_FIGHT = Map.ofEntries(
        Map.entry("Tear tiny", TEAR_TINY),
        Map.entry("Fight stance", FIGHT_STANCE),
        Map.entry("Series anew", SERIES_ANEW),
        Map.entry("Second hook", SECOND_HOOK),
        Map.entry("Focus specials", FOCUS_SPECIALS),
        Map.entry("Leaps go on", LEAPS_GO_ON),
        Map.entry("Late Focus", LATE_FOCUS),
        Map.entry("By the move", BY_THE_MOVE),
        Map.entry("Knee blows", KNEE_BLOWS),
        Map.entry("Voices", VOICES),
        Map.entry("Dig blocks", DIG_BLOCKS),
        Map.entry("Run hit aims", RUN_HIT_AIMS),
        Map.entry("Ram from afar", RAM_FROM_AFAR),
        Map.entry("Run endings", RUN_ENDINGS),
        Map.entry("Weapon styles", WEAPON_STYLES),
        Map.entry("Answer stance", ANSWER_STANCE),
        Map.entry("Side dodges", SIDE_DODGES),
        Map.entry("Energy block", ENERGY_BLOCK),
        Map.entry("Still in stances", STILL_IN_STANCES),
        Map.entry("Stance entries", STANCE_ENTRIES),
        Map.entry("Full gauge", FULL_GAUGE),
        Map.entry("Needs Focus", NEEDS_FOCUS),
        Map.entry("Series end", SERIES_END),
        Map.entry("First flash", FIRST_FLASH),
        Map.entry("At a shooter", AT_A_SHOOTER),
        Map.entry("Zone", ZONE),
        Map.entry("Zone rest", ZONE_REST),
        Map.entry("New moves", ZONE_MOVES),
        Map.entry("Zone glide", ZONE_GLIDE),
        Map.entry("Zone shadow", ZONE_SHADOW),
        Map.entry("Zone waits", ZONE_WAITS),
        Map.entry("Flash check", FLASH_CHECK),
        Map.entry("Zone music", ZONE_MUSIC),
        Map.entry("Attack zone now", ZONE_AT_ONCE),
        Map.entry("Endless Zone", ZONE_ENDLESS));

    /** The tab "Config", by the words of the button. */
    private static final Map<String, UiSign> ON_CONFIG = Map.ofEntries(
        Map.entry("Short", FREEZE_SHORT),
        Map.entry("Medium", FREEZE_MEDIUM),
        Map.entry("Long", FREEZE_LONG),
        Map.entry("As usual", LENGTHS_USUAL),
        Map.entry("Old dash", LENGTHS_OLD_DASH),
        Map.entry("Both short", LENGTHS_SHORT),
        Map.entry("Copy my numbers", COPY),
        Map.entry("Reset all", RESET_NUMBERS));

    /** The tab "View", by the words of the button. */
    private static final Map<String, UiSign> ON_VIEW = Map.ofEntries(
        Map.entry("On", CAMERA),
        Map.entry("Left", CAMERA_LEFT),
        Map.entry("Right", CAMERA_RIGHT),
        Map.entry("Body turns", BODY_TURNS),
        Map.entry("Close", PLACE_CLOSE),
        Map.entry("Shoulder", PLACE_SHOULDER),
        Map.entry("High", PLACE_HIGH),
        Map.entry("Hit boxes", HIT_BOXES),
        Map.entry("Zone sign", ZONE_SIGN),
        Map.entry("Energy ring", ENERGY_RING),
        Map.entry("Too little Focus", TOO_LITTLE_FOCUS),
        Map.entry("Flash moves", FLASH_MOVES),
        Map.entry("Balance", BALANCE),
        Map.entry("Jump charge", JUMP_CHARGE),
        Map.entry("Skill rests", SKILL_RESTS));

    /** The tab "More", by the words of the button. */
    private static final Map<String, UiSign> ON_MORE = Map.ofEntries(
        Map.entry("Reset all", RESET_SWITCHES),
        Map.entry("Values", WINDOW_VALUES),
        Map.entry("Fight log", WINDOW_LOG),
        Map.entry("Enemy", WINDOW_ENEMY),
        Map.entry("All goals", ALL_GOALS),
        Map.entry("Lightning", BOOK_LIGHTNING));

    /**
     * The sign of a button of the test menu, by the id of its tab and its words, or null for one that keeps its words: what
     * {@code ButtonGrid.signs} asks. A row over the tabs has no tab, the empty id.
     */
    static UiSign of(String tab, String words) {
        UiSign sign = EffectSigns.of(tab, words);
        if (sign != null) {
            return sign;
        }
        return switch (tab) {
            case "" -> ALWAYS.get(words);
            case "set" -> ON_SET.get(words);
            case "skills" -> ON_SKILLS.get(words);
            case "fight" -> ON_FIGHT.get(words);
            case "config" -> ON_CONFIG.get(words);
            case "view" -> ON_VIEW.get(words);
            case "more" -> ON_MORE.get(words);
            default -> null;
        };
    }
}
