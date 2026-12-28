package com.sorcery.epicfightsorcery.combat.cooldown;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.energy.skills.BorrowedTime;
import com.sorcery.epicfightsorcery.energy.skills.BreakFree;
import com.sorcery.epicfightsorcery.energy.skills.CursedRun;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Everything of a player that has to wait before it comes again, in one list. The switch "No cooldowns", the window "Values" and the
 * icons on the screen all go through it, so whatever stands here is known to each of them (the author: "put them all into one").
 * <p>
 * <b>A part of the mod that gets a rest adds a line here</b>, with the way to read it and the way to end it. How long it is, when it begins and what
 * it forbids stays with that part. {@code CooldownTest} reads the settings and fails when one of them is a rest that nobody has thought of here.
 * <p>
 * Not in it: the short pauses that are a rule of the fight and no rest of a move, such as the time between two tries of a parry.
 */
public enum Cooldown {
    /** Of the specials that have one: the one that waits longest. Each by itself: {@link SpecialCooldowns#of(Player)}. */
    SPECIALS("Specials", false, SpecialCooldowns::longest, SpecialCooldowns::clear),
    DASH("Dash", false, StyleDefense::dashRest, StyleDefense::endDashRest),
    /** The one that comes back next. */
    DODGES("Dodges", false, StyleDefense::dodgeRest, StyleDefense::endDodgeRests),
    /** The Zone out of the block and the Outburst have one rest: after either of them neither comes. */
    OUTBURST("Zone and Outburst", true, StyleDefense::zoneRest, StyleDefense::endZoneRest),
    BREAK_FREE("Break free", true, BreakFree::rest, BreakFree::endRest),
    CURSED_SPRINT("Cursed sprint", true, CursedRun::rest, CursedRun::endRest),
    BORROWED_TIME("Borrowed time", true, BorrowedTime::rest, BorrowedTime::endRest);

    private final String shownName;
    private final boolean told;
    private final Function<Player, Rest> rest;
    private final Consumer<ServerPlayer> ends;

    /**
     * @param told only the server counts it, so {@link Cooldowns} tells the player's own client; false = both sides know it anyway
     * @param rest reads it, on both sides or, when it is told, on the server
     * @param ends makes it ready at once, and lets the client know when it is not told
     */
    Cooldown(String shownName, boolean told, Function<Player, Rest> rest, Consumer<ServerPlayer> ends) {
        this.shownName = shownName;
        this.told = told;
        this.rest = rest;
        this.ends = ends;
    }

    /** For the test panel. */
    public String shownName() {
        return this.shownName;
    }

    boolean isTold() {
        return this.told;
    }

    /**
     * Both sides; on a client only for its own player. From which tick of the game time to which it rests; {@link Rest#OVER}, or one that lies behind, when it is ready.
     * A dash or dodge that still runs has a rest that begins later.
     */
    public Rest of(Player player) {
        return this.told && player.level().isClientSide() ? Cooldowns.told(player).rests().getOrDefault(this, Rest.OVER) : this.rest.apply(player);
    }

    /** Both sides, as above. */
    public boolean isReady(Player player) {
        return this.of(player).isOver(player.level().getGameTime());
    }

    /** Server. It is ready at once. */
    public void end(ServerPlayer player) {
        this.ends.accept(player);
    }
}
