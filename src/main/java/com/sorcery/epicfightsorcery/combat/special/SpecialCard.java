package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Opening;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * The card of one special: everything a rule, the slot, the book or the test menu has to know about it, in one place. Which key gives it, what it is in a
 * series, when it takes Focus and how much, whether it rests, what protects him, and which other forms it has. Before you ask "is it this move or that
 * one?" somewhere else, look whether its card can say it.
 * <p>
 * What it does not hold: its phases and blows ({@link SpecialMove}), its clips ({@code registry/SpecialClips}), and every number that a player can set
 * ({@code core/config}). When a key may give it is still decided by {@link SpecialRules} and {@link Chasing}; they read the keys here.
 * <p>
 * Plain Java without a Minecraft import, so {@code SpecialCardTest} reads all of them without the game.
 *
 * @param style          whose move it is
 * @param openings       what the special key gives it for, from neutral; empty for one that only follows a hit
 * @param keys           after which hit and with which movement key it comes
 * @param extender       how the series goes on after it; empty for one that ends the series
 * @param onlyNeutral    it never comes while a series can still go on
 * @param focus          until when a press of the energy key counts for it
 * @param focusCells     what it takes from the Focus, in cells, when Focus makes another move of it; 1 for one whose blow only gets the late second impact
 * @param effort         what it costs in stamina while no Focus pays for it
 * @param rests          it has to rest after use
 * @param forearms       the short block at its beginning; {@link Forearms#NONE} for one without
 * @param armored        from the press until its last blow a hit only hurts him. Every other special has that from its push-off on ({@link Protection})
 * @param covers         the parts in which nothing gets at him
 * @param turnsWithFocus with Focus it is another move, not the same one with a late second impact
 */
public record SpecialCard(SpecialMove move, FightingStyle style, Set<Situation> openings, List<Key> keys, Optional<Extender> extender, boolean onlyNeutral,
                          Focus focus, int focusCells, Effort effort, boolean rests, Forearms forearms, boolean armored, List<Cover> covers,
                          boolean turnsWithFocus) {

    /**
     * The hit with which the series goes on after a special that extends it, counted from 1. With 3 it is half a series that is left, with 1 it would begin
     * again from its first hit. One number for all of them, and an {@link Extender} can still be given its own.
     */
    static final int SERIES_GOES_ON_WITH = 3;

    /** What a special takes whose blow only gets the late second impact: the same as a strengthened punch, so the other cells stay. */
    static final int ONE_CELL = 1;

    /** After this hit, with this movement key held. */
    public record Key(Opening hit, Held held) {}

    /**
     * @param withHit       the ordinary hit that comes next, counted from 1
     * @param after         the hits it extends the series after. After the last one nothing is left to go on with
     * @param onlyWithFocus without Focus it ends the series
     */
    public record Extender(int withHit, Set<Opening> after, boolean onlyWithFocus) {}

    /** What it is in a series. */
    public enum Part {
        /** The series goes on after it. */
        EXTENDER,
        /** The series is over with it. */
        ENDER,
        /** It has no place in a series: he stands or walks. */
        NEUTRAL_ONLY
    }

    /**
     * How much of himself he puts into it, which is what it costs in stamina ({@code SpecialConfig.staminaOf}). With Focus it costs none.
     */
    public enum Effort {
        /** A leap, or a move aside with a kick in it. */
        LIGHT("staminaLight", 1.5, "a leap, a sweep"),
        /** A blow out of a series, a stance that answers. */
        MEDIUM("staminaMedium", 2.5, "a blow out of a series, a stance that answers"),
        /** A blow with the whole body behind it: out of a run, from high up, into the floor. */
        HEAVY("staminaHeavy", 3.5, "out of a run, from high up, into the floor"),
        /** The one blow of the Brawler that everything goes into. */
        ULTIMATE("staminaUltimate", 4.0, "the Brawler's Final Blow");

        private final String key;
        private final double usual;
        private final String inWords;

        Effort(String key, double usual, String inWords) {
            this.key = key;
            this.usual = usual;
            this.inWords = inWords;
        }

        /** Its name in the config file. It is in players' files and never changes. */
        public String key() {
            return key;
        }

        public double usual() {
            return usual;
        }

        public String inWords() {
            return inWords;
        }
    }

    /** The ways a special can look and work. Which of them it has: {@link #forms}. */
    public enum Form {
        ORDINARY("ordinary"), WITH_FOCUS("focus"), IN_THE_ZONE("zone"), BLACK_FLASH("flash");

        private final String word;

        Form(String word) {
            this.word = word;
        }

        /** How a command names it ({@link SpecialForms}). */
        public String word() {
            return this.word;
        }
    }

    /** Until when a press of the energy key counts for it ({@link StrengthenedRules.Kind}). */
    public enum Focus {
        /** Slow or fast, as its wind-up is long: a setting decides from where on. */
        BY_ITS_WIND_UP,
        /** Until its blow lands, however long it winds up: it comes in the middle of a series. */
        FAST,
        WITH_A_FOLLOW_UP,
        WAITS
    }

    /** His forearms are up between two moments of its first clip, in seconds: a blow from the front is stopped. */
    public record Forearms(float from, float until) {
        static final Forearms NONE = new Forearms(0.0F, 0.0F);

        boolean areUpAt(float clipSeconds) {
            return clipSeconds >= from && clipSeconds < until;
        }
    }

    /**
     * One part of it in which nothing gets at him. From when, until when and on which condition is said by {@link Untouchable}. The moments are measured
     * from the drawing: another number here does not move the picture.
     *
     * @param form in which form of the move this part comes
     * @param part the blow that is struck in this part; its clip asks with it
     */
    public record Cover(Form form, SpecialHit part, Untouchable when) {}

    // =====================================================================
    // The cards
    // =====================================================================

    /** A new move does not compile without its card. */
    private static SpecialCard write(SpecialMove move) {
        return switch (move) {
            // Base. Return Blow answers behind his forearms; the stance is the second way into it, and he waits for the blow that he answers.
            case TWO_HAND_PUSH -> base(move).effort(Effort.MEDIUM).from(Situation.STANDING).turnsWithFocus(2).done();
            case FLYING_KICK -> base(move).effort(Effort.HEAVY).from(Situation.RUNNING).turnsWithFocus(1).done();
            case AXE_KICK -> base(move).effort(Effort.MEDIUM).from(Situation.AIR, Situation.LONG_FALL).focus(Focus.WITH_A_FOLLOW_UP).turnsWithFocus(2).done();
            // The last hit has kicked the enemy away, and its first step goes after him.
            case RETURN_BLOW -> base(move).effort(Effort.MEDIUM).after(Held.NONE, Opening.COMBO, Opening.LAST).extendsAfter(Opening.COMBO).focus(Focus.FAST).rests().forearms(0.15F, 0.50F)
                .cover(Form.ORDINARY, SpecialHit.RETURN_STRAIGHT, Untouchable.withSomebodyThereFrom(0.500F)).turnsWithFocus(2).done();
            // It rests with Return Blow (SpecialMove.strikesAs).
            case ANSWER_STANCE -> base(move).effort(Effort.MEDIUM).after(Held.SNEAK, Opening.COMBO).focus(Focus.WAITS)
                .cover(Form.ORDINARY, SpecialHit.RETURN_STRAIGHT, Untouchable.withSomebodyThereFrom(0.0F)).turnsWithFocus(2).done();
            // Not after the last hit: whoever that one has kicked away is out of reach.
            case BACK_KICK -> base(move).effort(Effort.LIGHT).toASide(Opening.COMBO).focus(Focus.WITH_A_FOLLOW_UP).turnsWithFocus(2).done();
            case GUARD_CRASH -> base(move).effort(Effort.MEDIUM).forearms(0.40F, 1.85F).done();

            // The Brawler. A slow blow in the middle of a series breaks the series, so Final Blow is for neutral only.
            case FINAL_BLOW -> brawler(move).effort(Effort.ULTIMATE).from(Situation.STANDING).onlyNeutral().armored().turnsWithFocus(4).done();
            // The touch and the kick are one blow, so nothing gets in between.
            case SLIDE -> brawler(move).effort(Effort.HEAVY).from(Situation.RUNNING).cover(Form.ORDINARY, SpecialHit.SLIDE_KICK, Untouchable.ALL_OF_IT)
                .turnsWithFocus(3).done();
            // He slips to that side, and the hook comes back. The enemy stays in reach.
            case LIVER_BLOW -> brawler(move).effort(Effort.MEDIUM).toASide(Opening.COMBO).toASide(Opening.LAST).extendsAfter(Opening.COMBO)
                .focus(Focus.WITH_A_FOLLOW_UP).rests().turnsWithFocus(2).done();
            // The knee opens a guard, so it comes out of a hit that was stopped too: then with every key.
            case KNEE_UP -> brawler(move).effort(Effort.MEDIUM).after(Held.NONE, Opening.COMBO, Opening.BLOCKED).extendsAfter(Opening.COMBO, Opening.BLOCKED)
                .focus(Focus.WITH_A_FOLLOW_UP).rests().turnsWithFocus(2).done();
            case CARTWHEEL_KICK -> brawler(move).effort(Effort.MEDIUM).done();
            // The second part of its answer to a shot comes out behind whoever has fired.
            case COUNTER_BARRAGE -> brawler(move).effort(Effort.MEDIUM).after(Held.SNEAK, Opening.COMBO).focus(Focus.WAITS).rests()
                .cover(Form.ORDINARY, SpecialHit.COUNTER_LAST, Untouchable.ALL_OF_IT)
                .cover(Form.WITH_FOCUS, SpecialHit.COUNTER_SHOT, Untouchable.ALL_OF_IT).turnsWithFocus(3).done();
            case RISING_UPPERCUT -> brawler(move).effort(Effort.MEDIUM).after(Held.NONE, Opening.LAST).focus(Focus.WITH_A_FOLLOW_UP).turnsWithFocus(2).done();
            case AIR_KICK -> brawler(move).effort(Effort.MEDIUM).from(Situation.AIR, Situation.LONG_FALL).focus(Focus.WITH_A_FOLLOW_UP).turnsWithFocus(2).done();

            // The Powerhouse. Between two hits: the shoulder for one enemy, the arm for everybody at one side, and the stand against whoever strikes back.
            case GROUND_BLOW -> powerhouse(move).effort(Effort.HEAVY).from(Situation.STANDING).cover(Form.WITH_FOCUS, SpecialHit.GROUND_BLOW, Untouchable.ALL_OF_IT)
                .turnsWithFocus(3).done();
            // Only when it has broken a block does he run after him.
            case DROPKICK -> powerhouse(move).effort(Effort.HEAVY).from(Situation.RUNNING).cover(Form.ORDINARY, SpecialHit.DROPKICK_CHASE, Untouchable.ALL_OF_IT)
                .turnsWithFocus(2).done();
            // With Focus it becomes the leap onto a head (Strengthened.becomes).
            case AIR_LARIAT -> powerhouse(move).effort(Effort.HEAVY).from(Situation.AIR).turnsWithFocus(3).done();
            case ELBOW_DROP -> powerhouse(move).effort(Effort.HEAVY).from(Situation.LONG_FALL)
                .cover(Form.WITH_FOCUS, SpecialHit.ELBOW_STOMP, Untouchable.UNTIL_THE_NEXT_CLIP)
                .cover(Form.ORDINARY, SpecialHit.ELBOW_DROP, Untouchable.WHEN_THE_PART_BEFORE_HIT).turnsWithFocus(3).done();
            // The author, of the Hammer: "it is in the series".
            case HAMMER -> powerhouse(move).effort(Effort.MEDIUM).after(Held.NONE, Opening.LAST).focus(Focus.FAST).turnsWithFocus(2).done();
            case SHOULDER_SHOVE -> powerhouse(move).effort(Effort.MEDIUM).after(Held.NONE, Opening.COMBO).focus(Focus.FAST).turnsWithFocus(2).done();
            case SIDE_SWEEP -> powerhouse(move).effort(Effort.LIGHT).toASide(Opening.COMBO).extendsAfter(Opening.COMBO).focus(Focus.FAST).rests()
                .turnsWithFocus(2).done();
            case BRACE_ANSWER -> powerhouse(move).effort(Effort.MEDIUM).after(Held.SNEAK, Opening.COMBO).focus(Focus.WAITS).rests()
                .cover(Form.ORDINARY, SpecialHit.BRACE_ANSWER, Untouchable.ALL_OF_IT).turnsWithFocus(2).done();

            // The Trickster: after the enemy, round him, off him. Up and down only follow another leap (ChaseRules).
            case CHASE_START -> leap(move).effort(Effort.HEAVY).from(Situation.RUNNING).focus(Focus.WITH_A_FOLLOW_UP).turnsWithFocus(3).done();
            // With Focus the leaps go on by themselves (LeapsGoOn).
            case CHASE_FORWARD -> leap(move).effort(Effort.LIGHT).after(Held.NONE, Opening.COMBO).focus(Focus.WITH_A_FOLLOW_UP).rests().turnsWithFocus(1).done();
            case CHASE_UP, CHASE_DOWN -> leap(move).effort(Effort.LIGHT).focus(Focus.WITH_A_FOLLOW_UP).done();
            // Out of a run and out of the air it is the same storm of kicks.
            case CHASE_STORM -> leap(move).effort(Effort.LIGHT).after(Held.NONE, Opening.SPRINT, Opening.AIR).focus(Focus.WITH_A_FOLLOW_UP).rests()
                .cover(Form.ORDINARY, SpecialHit.CHASE_STORM_HEEL, Untouchable.AFTER_ITS_FIRST_BLOW).turnsWithFocus(2).done();
            // Whoever hides behind his shield is kicked in the back. Nothing else of the Trickster follows a hit that was stopped.
            case CHASE_ROUND -> leap(move).effort(Effort.LIGHT).toASide(Opening.COMBO).toASide(Opening.LAST).toASide(Opening.BLOCKED).extendsWithFocusAfter(Opening.COMBO)
                .focus(Focus.FAST).rests().turnsWithFocus(2).done();
            case CHASE_OFF -> leap(move).effort(Effort.MEDIUM).after(Held.BACK, Opening.COMBO, Opening.LAST).focus(Focus.WITH_A_FOLLOW_UP)
                .cover(Form.WITH_FOCUS, SpecialHit.CHASE_RUSH, Untouchable.ALL_OF_IT).turnsWithFocus(2).done();
            case CHASE_LOW -> leap(move).effort(Effort.LIGHT).after(Held.SNEAK, Opening.COMBO, Opening.LAST).done();
            // The blow that ends the series.
            case CHASE_HEADBUTT -> leap(move).effort(Effort.MEDIUM).after(Held.NONE, Opening.LAST).focus(Focus.FAST).turnsWithFocus(2).done();
            case CHASE_STOMP -> leap(move).effort(Effort.HEAVY).from(Situation.AIR, Situation.LONG_FALL).turnsWithFocus(3).done();
            // The top that travels, with Focus, goes through a crowd, and what hits him there hurts him.
            case CHASE_TOP -> leap(move).effort(Effort.MEDIUM).from(Situation.STANDING).cover(Form.ORDINARY, SpecialHit.CHASE_TOP, Untouchable.AFTER_ITS_FIRST_BLOW)
                .turnsWithFocus(2).done();
        };
    }

    private static final Map<SpecialMove, SpecialCard> CARDS = new EnumMap<>(SpecialMove.class);

    static {
        for (SpecialMove move : SpecialMove.values()) {
            CARDS.put(move, write(move));
        }
    }

    public static SpecialCard of(SpecialMove move) {
        return CARDS.get(move);
    }

    /** Every card, the ones of moves that are put aside too, in the order of {@link SpecialMove}. */
    public static List<SpecialCard> all() {
        return List.copyOf(CARDS.values());
    }

    // =====================================================================
    // What is read out of it
    // =====================================================================

    /** What it is in a series after this hit. With no hit in question: after any hit. */
    public Part partAfter(Opening hit, boolean withFocus) {
        return onlyNeutral ? Part.NEUTRAL_ONLY : extendsAfter(hit, withFocus) ? Part.EXTENDER : Part.ENDER;
    }

    /** Its kind in one word: an extender is one that can extend the series at all. */
    public Part part() {
        return onlyNeutral ? Part.NEUTRAL_ONLY : extender.isPresent() ? Part.EXTENDER : Part.ENDER;
    }

    boolean extendsAfter(Opening hit, boolean withFocus) {
        return extender.filter(goesOn -> goesOn.after().contains(hit) && (withFocus || !goesOn.onlyWithFocus())).isPresent();
    }

    /** The place in the series of the hit that comes after it, counted from 0 as Epic Fight counts. For one that ends the series: the first. */
    int nextInTheSeries() {
        return extender.map(Extender::withHit).orElse(1) - 1;
    }

    /** Does he stand and wait for the enemy's blow? */
    public boolean waitsForABlow() {
        return focus == Focus.WAITS;
    }

    /** The part of it that this blow is struck in. Asked by its clip when it is registered. */
    public Optional<Untouchable> cover(SpecialHit part) {
        return covers.stream().filter(cover -> cover.part() == part).map(Cover::when).findFirst();
    }

    /** The forms it has, the ordinary one first. For the book and for the test menu, which has a cell for each. */
    public Set<Form> forms() {
        EnumSet<Form> forms = EnumSet.of(Form.ORDINARY);
        if (turnsWithFocus) {
            forms.add(Form.WITH_FOCUS);
        }
        if (inTheZone().isPresent()) {
            forms.add(Form.IN_THE_ZONE);
        }
        if (FlashMove.leadsToOne(move, style)) {
            forms.add(Form.BLACK_FLASH);
        }
        return forms;
    }

    /** What it is in the Zone, when it is another move there. */
    public Optional<ZoneMove> inTheZone() {
        return ZoneMove.inPlaceOf(move);
    }

    // =====================================================================
    // How a card is written
    // =====================================================================

    private static Writer base(SpecialMove move) {
        return new Writer(move, FightingStyle.DIVERGENT);
    }

    private static Writer brawler(SpecialMove move) {
        return new Writer(move, FightingStyle.STEP_IN);
    }

    private static Writer powerhouse(SpecialMove move) {
        return new Writer(move, FightingStyle.BRACED);
    }

    private static Writer leap(SpecialMove move) {
        return new Writer(move, FightingStyle.FOLDING);
    }

    /** Collects the lines of one card, so that a card names only what is not usual. */
    private static final class Writer {
        private final SpecialMove move;
        private final FightingStyle style;
        private final Set<Situation> openings = EnumSet.noneOf(Situation.class);
        private final List<Key> keys = new ArrayList<>();
        private final List<Cover> covers = new ArrayList<>();
        private Optional<Extender> extender = Optional.empty();
        private Focus focus = Focus.BY_ITS_WIND_UP;
        private Forearms forearms = Forearms.NONE;
        private boolean onlyNeutral;
        private Effort effort;
        private boolean rests;
        private boolean armored;
        private boolean turnsWithFocus;
        private int focusCells = ONE_CELL;

        private Writer(SpecialMove move, FightingStyle style) {
            this.move = move;
            this.style = style;
        }

        private Writer from(Situation... situations) {
            openings.addAll(List.of(situations));
            return this;
        }

        private Writer after(Held held, Opening... hits) {
            Arrays.stream(hits).map(hit -> new Key(hit, held)).forEach(keys::add);
            return this;
        }

        private Writer toASide(Opening hit) {
            return after(Held.LEFT, hit).after(Held.RIGHT, hit);
        }

        private Writer extendsAfter(Opening... hits) {
            extender = Optional.of(new Extender(SERIES_GOES_ON_WITH, Set.of(hits), false));
            return this;
        }

        private Writer extendsWithFocusAfter(Opening... hits) {
            extender = Optional.of(new Extender(SERIES_GOES_ON_WITH, Set.of(hits), true));
            return this;
        }

        private Writer focus(Focus when) {
            focus = when;
            return this;
        }

        private Writer forearms(float from, float until) {
            forearms = new Forearms(from, until);
            return this;
        }

        private Writer cover(Form form, SpecialHit part, Untouchable when) {
            covers.add(new Cover(form, part, when));
            return this;
        }

        private Writer onlyNeutral() {
            onlyNeutral = true;
            return this;
        }

        /** Every card says it: there is no usual one. */
        private Writer effort(Effort asked) {
            effort = asked;
            return this;
        }

        private Writer rests() {
            rests = true;
            return this;
        }

        private Writer armored() {
            armored = true;
            return this;
        }

        /** @param cells what the move that Focus makes of it takes */
        private Writer turnsWithFocus(int cells) {
            turnsWithFocus = true;
            focusCells = cells;
            return this;
        }

        private SpecialCard done() {
            return new SpecialCard(move, style, Set.copyOf(openings), List.copyOf(keys), extender, onlyNeutral, focus, focusCells, Objects.requireNonNull(effort), rests,
                forearms, armored, List.copyOf(covers), turnsWithFocus);
        }
    }
}
