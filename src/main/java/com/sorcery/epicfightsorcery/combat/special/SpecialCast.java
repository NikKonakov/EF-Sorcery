package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.flash.FlashImpact;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;

/**
 * One special move of one player on the server, from the key press to its end: which part is
 * playing, whom it has touched, and whether its Focus is spent. Only
 * {@link SpecialMoves} changes it. It stays after the end, so that the test panel can say what
 * the last special came to.
 * <p>
 * Kept in {@code SorceryAttachments.SPECIAL_CAST}: unsaved and gone after a death or a relog.
 */
public final class SpecialCast {

    /** For {@link #focusComesIn}. */
    static final int NOT_CALLED = -1;

    /** Which clip of the move is playing. */
    enum Part {
        /** The move's own clip. */
        MOVE,
        /** The slide touched somebody: the kick. */
        KICK,
        /** The Powerhouse was braced, or the Brawler in his stance, and somebody has struck at him: the answer. For Base's stance: he has caught the blow ({@link AnswerStance}). */
        ANSWER,
        /** The Trickster has pushed off the enemy with energy, and the long rush carries him back. */
        RUSH,
        /** The Powerhouse's dropkick has broken a block, and he runs after the enemy ({@link RunsAfter}). */
        RUN,
        /** The Powerhouse has jumped up from the enemy, or missed him: the elbow comes down ({@link AirDrop}). */
        DROP,
        /** The Trickster's headbutt has killed: he drives the body into the floor ({@link DrivenDown}). */
        DRIVES_DOWN,
        /** The special has Focus, and this is the part its form has added or put in place of it ({@link StrengthenedForm#clip}). */
        NEW,
        /** It met nobody and has an ending of its own for that. */
        MISSED,
        /** Over, or never begun. */
        OVER
    }

    /** Null only before a player's first special. */
    @Nullable final SpecialMove move;
    Part part;
    /** Somebody was met in this part, whether he took the blow or blocked it. */
    boolean touched;
    /** Who has blocked this part's blow, with a guard or a shield. */
    final List<LivingEntity> blockers = new ArrayList<>();
    /**
     * The one enemy this move is about: whom the slide touched, whom the cartwheel is meant for, who stood right under a blow on the floor, or
     * who struck him while he waited for it.
     */
    @Nullable LivingEntity target;
    /** It has come after that one by itself ({@link SpecialMoves#goesOnAs}): its blows are for nobody else. */
    boolean isForHimAlone;
    /** Guard Crash: who is in front of the forearms and goes along. */
    final List<LivingEntity> carried = new ArrayList<>();
    /** Whom a heavy blow has met: they fly when its impact is over ({@link HeavyImpact}). */
    final List<HeavyImpact.Struck> struck = new ArrayList<>();
    /** The Black Flash this move has delivered; null when it has not. It is known until the next special begins ({@link BlackFlash}). */
    @Nullable BlackFlash.Landed flash;
    /** Is this move the first Black Flash of all, the one that comes by itself? Null as long as it has not been asked: it is asked once. */
    @Nullable Boolean firstFlash;
    /** Whom it has seen in front of him a moment before the blow that would be a Black Flash ({@link FlashCheck}); that blow has come or gone. */
    @Nullable FlashCheck.Seen foreseen;
    boolean foreseenIsOver;
    /** The fight log knows already that the blow has met nobody. */
    boolean missIsNoted;
    /** How the clip that plays waits at the end of its attack because of it. */
    FlashImpact flashImpact = FlashImpact.NONE;
    /** Whom the blows of this move that weaken in a crowd have reached, in that order ({@link SpecialHit#weakensInACrowd}). */
    private final List<Entity> crowd = new ArrayList<>();
    /** Whom only the rule of the last blow has kept alive: that blow kills them ({@link LastBlowKills}). */
    final Set<LivingEntity> spared = new HashSet<>();
    /** A blow that is aimed at nobody has looked who is there; and who gets it though he is no enemy ({@link SpecialAims#kickEverybodyRound}). */
    boolean hasLookedRound;
    @Nullable LivingEntity bystander;
    /** Tiny ones whom the first blow has left half a heart, so that the new part tears them apart ({@link TornApart}). */
    final Set<LivingEntity> torn = new HashSet<>();
    /** That last blow has landed on somebody in this tick; null in every other one. */
    @Nullable SpecialHit lastBlow;
    /** Where the body of whoever the headbutt has killed will hit the floor; null before and after. */
    @Nullable Vec3 drivenAt;
    /** Whom it takes along though it has not touched them: they fly away from the player, and not the way of his fist. */
    final Set<LivingEntity> takenAlong = new HashSet<>();
    /** What is heard of the wind-up and the beginning of the blow in the clip that plays; null before its first tick. */
    @Nullable WindUpSound sound;
    /** The sound of that impact has been played, and that of the first one it threw. */
    boolean weightHeard;
    boolean gustHeard;
    /** Its Focus has been heard to go into it ({@link Strengthened#tick}), and to land with it ({@link LandingSound#focusLands}). */
    boolean focusGoesInHeard;
    boolean focusLandsHeard;
    /** The voice of the Focus that strengthens it has been heard: some of them pay twice. */
    boolean voiceHeard;
    /** Whether he is in the air, for the sound as he comes down. */
    final ComesDown comesDown = new ComesDown();
    /** The blow against the floor has happened. */
    boolean struckFloor;
    /** What this move has left at a place: waves that have left or will leave by themselves, a second blow on its way. They run on through the next special. */
    final List<LeftBehind> waves = new ArrayList<>();
    /** Whom the shoulder has sent away and who may still meet a wall. Like a wave this runs on through the next special. */
    final List<AgainstTheWall> sentAway = new ArrayList<>();
    /**
     * The move began with energy ({@link SpecialCharge#carriesEnergy}), or Focus was pressed while that still counted ({@link Strengthened#tick}).
     * Letting the key go later changes nothing.
     */
    boolean withEnergy;
    /** The key was pressed, and the Focus is there for this move in so many ticks ({@link Strengthened#tick}); {@link #NOT_CALLED} when nothing is on its way. */
    int focusComesIn = NOT_CALLED;
    /** He has called it before the move began ({@link LatePress}). */
    boolean askedInTime;
    /** A leap for which he has called it only after the one before had hit: that costs more too ({@link WhenFocusCounts#isCalledAfterTheHit}). */
    boolean calledAfterTheHit;
    /** A tester has switched {@link WhenFocusCounts} off: then a press before the blow costs more too. */
    boolean everyLatePressCostsMore;
    /** The press in the middle of this leap has gone into its blow, and still says that he goes on ({@link LeapsGoOn}). */
    boolean goesOnToo;
    /** Game time of the press that has been kept for that; {@link StrengthenedRules#NEVER} for none. */
    long keptPress = StrengthenedRules.NEVER;
    /** Game time of the press whose Focus is on its way, or has come: one in the middle of the move. */
    long pressedAt;
    /** The energy key was on in the tick before. */
    boolean keyWasOn;
    /** Game time at which the move began. */
    long beganAt;
    /** Game time of the last press for which the Focus was too low. */
    long refusedPress = -1L;
    /** These are the blows after a caught one: {@link #move} is no stance any more ({@link SpecialMoves#answersWith}). */
    boolean answersACaughtBlow;
    /** Focus was pressed when the blow had landed: it is for what follows, and that is no Black Flash. */
    boolean energyCameAfterTheBlow;
    /** What this move becomes with Focus ({@link Strengthened}); null for one that has no such form. */
    @Nullable StrengthenedForm form;
    boolean focusSpent;
    /** A blow of this special has filled the Focus: a plain special fills like one blow, however many it has. */
    boolean filledFocus;
    /** By how much. Focus pressed late is counted without it, or the blow would pay for its own new part. */
    float focusGained;
    /** The last leap of the Trickster's chase: whoever it hits falls. */
    boolean laysDown;
    /** A tester sees a move out of a run end as before ({@link RunEndings}). Asked once, when it begins. */
    boolean endsAsBefore;
    /** The move is a leap and counts in the chase. */
    boolean inTheChase;
    /** The Trickster goes round the enemy on the left side, or the Powerhouse strikes, the Brawler wheels or Base rolls to the left: a clip of its own, and no mirrored one. */
    boolean toTheLeft;
    /** The Trickster pushes off with energy, and the Focus holds a second share: the flip goes further, a clip of its own, and the rush follows. */
    boolean flipsFar;
    /** Focus was pressed after his foot had left the enemy: the flip stays the short one, and the rush follows all the same. */
    boolean rushesOutOfTheShortFlip;
    /** And the kick had landed by then, so the rush alone is paid, at the price of a late press. */
    boolean rushIsLate;
    /** Whom this leap has met, and for how many ticks the next one could have begun by itself ({@link LeapsGoOn}). */
    @Nullable LivingEntity met;
    int couldGoOnFor;
    /** The Brawler vanishes from a shot with a full gauge: he comes out near whoever shot, and the blow is a hook and a Black Flash. */
    boolean hooksTheShooter;
    /** He has been told that the Focus was too low for this special or for what follows it: once is enough. */
    boolean saidTooLittle;
    /** The flip has come to the picture out of which the rush begins: it does or it does not, once. */
    boolean rushAsked;
    /** Whose block the dropkick has broken, or whom its Black Flash has met: the Powerhouse runs after him out of his roll. Null once that has been decided. */
    @Nullable LivingEntity runsAfter;
    /** That run has begun; the way he was turned then; and from here on he does it, whoever is there: the blow at its end, or the jump onto the enemy. */
    boolean ran;
    float ranTowards;
    boolean committed;
    /** Where he took off for that rush; for the cartwheel and the lariat, where he was when it began. */
    @Nullable Vec3 tookOff;
    /** Where the player stood a tick ago. */
    @Nullable Vec3 lastPlace;
    /** The Powerhouse's special in the air: which way it goes, null for every other move; and whom he turns to at the press. */
    @Nullable AirDropRules.Way air;
    @Nullable LivingEntity turnsTo;
    /** Blocks he rises from the enemy's head, and he has turned over up there. */
    double rise;
    boolean turnedOver;
    /** Who hangs under him until the elbow comes. */
    @Nullable LivingEntity pressed;
    /** The height from which his own fall counts; he is down; and he has paid for it. */
    double fallsFrom;
    boolean isDown;
    boolean fallPaid;

    /** The Trickster's leap out of a run: the same drawing, but it carries him as far as a dash. */
    boolean outOfARun;
    /** The Trickster stands on the floor when his storm of kicks begins: a clip of its own, in which he hops up to the first kick. */
    boolean hopsUp;
    /**
     * Another clip of the same move. Somebody is near: Base pushes with one step in place of three, and out of a run he gathers in place of running. Or
     * Return Blow goes on out of the caught blow of his stance. With Focus also the drawing for whom the Trickster has chosen ({@link TricksterForms}).
     */
    @Nullable AnimationAccessor<SpecialAnimation> near;
    /** The cartwheel in the middle of a series: the enemy staggers beside him, and this ordinary hit comes next ({@link FollowUps#extendsTheSeries}). */
    boolean extendsTheSeries;
    /** It began where a special may go on with the series. */
    boolean mayExtend;
    /** Counted from 0; the first one ({@link SeriesAnew}). */
    int nextOfTheSeries;
    /** Whom the sweep in the middle of a series leaves within reach of that hit; everybody else flies off. Null for every other move. */
    @Nullable LivingEntity staysInReach;
    /** Which stance the Brawler waits in: 0 is the usual one, the others come rarely ({@link CounterRules#stance}). */
    int stance;
    /** Seconds at the beginning of the clip that were not played, because an enemy is near or he is in the air. */
    float leavesOut;

    /** How often it took health. A leap of the chase with none has missed; the test panel shows it too. */
    int hits;
    /** Game time of the first blow that took health; {@link StrengthenedRules#NEVER} before. */
    long landedAt = StrengthenedRules.NEVER;
    /** {@link #hits} when this part began. */
    private int hitsBefore;
    /** The last blow of the clip of this part has landed. */
    boolean lastBlowDone;
    /** Somebody stood in front of him when the part began in which nothing gets at him ({@link Untouchable.Once#SOMEBODY_IS_THERE}). */
    boolean somebodyThere;
    /** For the test panel only. */
    float damage;

    SpecialCast(@Nullable SpecialMove move, Part part) {
        this.move = move;
        this.part = part;
    }

    /** The value of a player who has not used a special yet. */
    public static SpecialCast none() {
        return new SpecialCast(null, Part.OVER);
    }

    void next(Part next) {
        part = next;
        touched = false;
        blockers.clear();
        hitsBefore = hits;
        lastBlowDone = false;
        flashImpact = FlashImpact.NONE;
    }

    Untouchable.State forUntouchable() {
        return new Untouchable.State(hits - hitsBefore, hitsBefore, lastBlowDone, somebodyThere);
    }

    /** Has this move reached somebody else before him? */
    boolean isOneMore(Entity target) {
        if (!crowd.contains(target)) {
            crowd.add(target);
        }
        return crowd.get(0) != target;
    }

    /**
     * What the part that is playing has come to. A new part may count as a hit from its first picture on ({@link StrengthenedForm#hasHit}).
     */
    BlowOutcome outcome() {
        if (part == Part.NEW && form.hasHit()) {
            return BlowOutcome.HIT;
        }
        return hits > hitsBefore ? BlowOutcome.HIT : blockers.isEmpty() ? BlowOutcome.MISSED : BlowOutcome.BLOCKED;
    }
}
