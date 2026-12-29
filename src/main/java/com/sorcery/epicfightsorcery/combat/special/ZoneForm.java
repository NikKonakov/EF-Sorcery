package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What a style's ordinary special out of a run becomes in the Zone: a stance in which he charges for long, and then one blow that is the next Black Flash and so
 * lengthens the Zone. Which style has which is in {@link ZoneMove}. The same for all of them:
 * <ul>
 *   <li>It asks for no Focus and takes none (the author, playing: "it works when the attack is not strengthened"). With Focus the key gives the strengthened special
 *       that it gives everywhere. So unlike every other special its blow is a Black Flash without Focus too, when the next one is ready.</li>
 *   <li>In the Zone the player can rely on it: the next Black Flash need not be ready yet, it goes on getting ready in the stance. A blow that is none all the same
 *       is an ordinary one. Only when the Zone would be over before the blow the special of outside the Zone comes.</li>
 *   <li>In the stance everything breaks him off, and that is its risk. So the Zone's clock stands meanwhile, but only for a stance that ends in the blow: one that
 *       is broken off has cost its time.</li>
 * </ul>
 */
public abstract class ZoneForm extends StrengthenedForm {

    /** Testers whose Zone runs on in the stance. */
    private static final Testers CLOCK_RUNS_FOR_TEST = new Testers();

    /** Testers without these moves. */
    private static final Testers OFF_FOR_TEST = new Testers();

    /** Blocks since the last tick; less, for so many ticks in a row, and something holds him up. With a slow connection a tick or two bring nothing. */
    private static final double MOVES = 0.05;
    private static final int HELD_UP_TICKS = 4;
    /** So long at most the server waits for his own client, which moves him, to set out. */
    private static final int SETS_OUT_TICKS = 10;

    private final ZoneMove move;
    private final AnimationAccessor<? extends ZoneStanceAnimation> stance;

    /** He stands and charges. */
    boolean stands = true;
    private boolean theZoneWaits;
    private int stoodTicks;
    private int stillTicks;
    private int waysTicks;
    private boolean hasMoved;

    ZoneForm(ZoneMove move, AnimationAccessor<? extends ZoneStanceAnimation> stance) {
        this.move = move;
        this.stance = stance;
    }

    /** The form of this special without Focus, when the Zone makes another move of it now. */
    static Optional<StrengthenedForm> of(ServerPlayerPatch patch, SpecialCast cast) {
        return ZoneMove.inPlaceOf(cast.move).filter(move -> (!move.onlyOutOfARun() || cast.outOfARun) && comes(patch, move)).map(ZoneForm::begin);
    }

    private static StrengthenedForm begin(ZoneMove move) {
        return switch (move) {
            case GLIDE -> new ZoneGlide();
            case SHADOW -> new ZoneShadow();
            case ROLLER -> new ZoneRoller();
            case BREACH -> new ZoneBreach();
        };
    }

    /**
     * Server. Would this special without Focus be another one now? Everywhere in the Zone (the author, playing: "the glide in the Zone does not work", it was the
     * plain slide), but the Trickster needs somebody to pick, and has to run.
     */
    static boolean changes(ServerPlayerPatch patch, SpecialMove special) {
        return !isTheRunOver(patch, special) && ZoneMove.inPlaceOf(special).filter(move -> comes(patch, move)).isPresent();
    }

    /**
     * Server. Does this special become another one only out of a run, and he runs no more? That goes for the long leap with Focus too ({@link LongLeap}).
     * Always false for a special that does not ask for the run.
     */
    static boolean isTheRunOver(ServerPlayerPatch patch, SpecialMove special) {
        return ZoneMove.inPlaceOf(special).filter(ZoneMove::onlyOutOfARun).isPresent() && SpecialPress.situation(patch) != SpecialRules.Situation.RUNNING;
    }

    private static boolean comes(ServerPlayerPatch patch, ZoneMove move) {
        ServerPlayer player = patch.getOriginal();
        return !isOffForTest(player) && !SpecialForms.isOff(player, move.inPlaceOf(), SpecialCard.Form.IN_THE_ZONE)
            && Zone.lastsFor(player, ticks(secondsOfTheZone(move, doesTheClockRunForTest(player)))) && isSomebodyThereFor(patch, move);
    }

    private static boolean isSomebodyThereFor(LivingEntityPatch<?> patch, ZoneMove move) {
        return !move.needsSomebody() || ShadowWay.whom(patch).isPresent();
    }

    /** The player's own client, for what the screen says: what a press on the run without Focus is here instead of the usual special. */
    public static Optional<ZoneMove> shown(Player player) {
        SorceryView view = SorceryPlayers.view(player);
        TestPanel.Snapshot switches = player.getData(SorceryAttachments.CLIENT_TEST_PANEL);
        return ZoneMove.of(view.fightingStyle()).filter(move -> !TestSwitch.ZONE_SPECIALS.isChangedIn(switches) && !SpecialForms.isOff(player, move.inPlaceOf(), SpecialCard.Form.IN_THE_ZONE)
            && view.zone().secondsLeft(player.level().getGameTime()) >= secondsOfTheZone(move, TestSwitch.ZONE_WAITS.isChangedIn(switches)));
    }

    /** The same in place of this special, and it would come right now: where it needs somebody, he is there. */
    public static Optional<ZoneMove> shownNow(Player player, SpecialMove special) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        return shown(player).filter(move -> move.inPlaceOf() == special && patch != null && isSomebodyThereFor(patch, move));
    }

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        OFF_FOR_TEST.toggle(player);
    }

    /** The same for the Zone's clock. */
    public static boolean doesTheClockRunForTest(ServerPlayer player) {
        return CLOCK_RUNS_FOR_TEST.has(player);
    }

    public static void toggleClockForTest(ServerPlayer player) {
        CLOCK_RUNS_FOR_TEST.toggle(player);
    }

    /** So much of the Zone it needs from the press on. @param clockRuns the Zone does not wait in the stance */
    private static float secondsOfTheZone(ZoneMove move, boolean clockRuns) {
        Lengths lengths = SorceryConfig.SPECIAL.lengths(move.phases());
        return (clockRuns ? lengths.windUp() : 0.0F) + lengths.attack() + move.untilTheBlow();
    }

    private static int ticks(float seconds) {
        return (int) Math.ceil(seconds * 20.0F - 0.001F);
    }

    /** For the fight log: what comes, and in place of what. */
    abstract String words();

    /** The stance begins in this tick, its clip is chosen and not sent yet. */
    void begins(ServerPlayerPatch patch, SpecialCast cast) {}

    @Override
    final void takesOver(ServerPlayerPatch patch, SpecialCast cast) {
        clip = stance;
        cast.part = SpecialCast.Part.NEW;
        begins(patch, cast);
        theZoneStands(patch.getOriginal());
    }

    private void theZoneStands(ServerPlayer player) {
        theZoneWaits = !doesTheClockRunForTest(player);
        if (theZoneWaits) {
            // The blow or the end of the special lets it go on; a little more than the stance, so that a slow tick does not.
            Zone.waits(player, ticks(SorceryConfig.SPECIAL.lengths(move.phases()).windUp() + 1.0F));
        }
        FightLog.note(player, "In the Zone: " + words() + "." + (theZoneWaits ? " The Zone waits." : ""));
    }

    @Override
    final boolean isABlackFlashWithoutFocus() {
        return true;
    }

    /** Its blow has not come yet. */
    @Override
    final boolean hasHit() {
        return false;
    }

    @Override
    final void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
        if (cast.part != SpecialCast.Part.NEW) {
            return;
        }
        if (stands) {
            stoodTicks++;
        }
        goesOn(patch, cast, time);
    }

    /** Every tick of it. */
    abstract void goesOn(ServerPlayerPatch patch, SpecialCast cast, float time);

    /** On his way, asked once a tick: is he held up by a wall, an edge or something else that does not let him through? */
    final boolean isHeldUp(ServerPlayer player, SpecialCast cast) {
        boolean still = cast.lastPlace != null && player.position().subtract(cast.lastPlace).horizontalDistance() < MOVES;
        hasMoved |= !still;
        // With a slow connection he stands in his stance for a while after the server has let him go.
        stillTicks = still && (hasMoved || ++waysTicks > SETS_OUT_TICKS) ? stillTicks + 1 : 0;
        return stillTicks >= HELD_UP_TICKS;
    }

    /** He has stood: from here on the Zone's clock runs again, and it has cost him nothing. */
    final void hasStood(ServerPlayer player) {
        stands = false;
        if (theZoneWaits) {
            theZoneWaits = false;
            Zone.goesOn(player, 0);
        }
    }

    /** Broken off in the stance: the Zone has waited for nothing. */
    @Override
    final void isOver(ServerPlayer player, SpecialCast cast) {
        if (stands && theZoneWaits && cast.part == SpecialCast.Part.NEW) {
            theZoneWaits = false;
            Zone.goesOn(player, stoodTicks);
            FightLog.note(player, "The stance was broken off: its time is taken from the Zone.");
        }
    }

    /** In the stance it is his risk. From then on nothing stops him. */
    @Override
    final Protection protection(ServerPlayerPatch patch, float time) {
        return stands ? Protection.NONE : Protection.CANNOT_BE_BROKEN_OFF;
    }
}
