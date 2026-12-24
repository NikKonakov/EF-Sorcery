package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.fist.BlowOutcome;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * One special move of one player on the server, from the key press to its end: which part is
 * playing, whom it has touched or lifted, and whether its Focus is spent. Only
 * {@link SpecialMoves} changes it. It stays after the end, so that the test panel can say what
 * the last special came to.
 * <p>
 * Kept in {@code SorceryAttachments.SPECIAL_CAST}: unsaved and gone after a death or a relog.
 */
public final class SpecialCast {

    /** Which clip of the move is playing. */
    enum Part {
        /** The move's own clip. */
        MOVE,
        /** The slide touched somebody: the kick. */
        KICK,
        /** The hands go out; nobody is held yet. */
        GRAB,
        /** Somebody is in the air. */
        LIFT,
        /** Nobody was there to lift. */
        SMASH,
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
    /** The one enemy this move is about: whom the slide touched, or who is held. */
    @Nullable LivingEntity target;
    /** Guard Crash: who is in front of the forearms and goes along. */
    final List<LivingEntity> carried = new ArrayList<>();
    /** The blow against the floor has happened. */
    boolean slammed;
    boolean focusSpent;
    /** The last leap of Mahito's chase: whoever it hits falls. */
    boolean laysDown;
    /** Mahito goes round the enemy on the left side: a clip of its own, and no mirrored one. */
    boolean toTheLeft;
    /** Where the player stood a tick ago. */
    @Nullable Vec3 lastPlace;
    /** The highest point of a jump or fall during the move. */
    double highest;

    /** Mahito's leap out of a run: the same drawing, but it carries him as far as a dash. */
    boolean outOfARun;

    /** How often it took health. A leap of the chase with none has missed; the test panel shows it too. */
    int hits;
    /** {@link #hits} when this part began. */
    private int hitsBefore;
    /** For the test panel only. */
    float damage;

    SpecialCast(@Nullable SpecialMove move, Part part, double height) {
        this.move = move;
        this.part = part;
        this.highest = height;
    }

    /** The value of a player who has not used a special yet. */
    public static SpecialCast none() {
        return new SpecialCast(null, Part.OVER, 0.0);
    }

    void next(Part next) {
        part = next;
        touched = false;
        blockers.clear();
        hitsBefore = hits;
    }

    /** What the part that is playing has come to. */
    BlowOutcome outcome() {
        return hits > hitsBefore ? BlowOutcome.HIT : blockers.isEmpty() ? BlowOutcome.MISSED : BlowOutcome.BLOCKED;
    }
}
