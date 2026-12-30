package com.sorcery.epicfightsorcery.core.network;

import com.sorcery.epicfightsorcery.combat.cooldown.Cooldowns;
import com.sorcery.epicfightsorcery.combat.defense.PerfectDodges;
import com.sorcery.epicfightsorcery.combat.fist.SprintStartPayload;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.guard.CeGuardSkill;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlot;
import com.sorcery.epicfightsorcery.combat.special.BlackFlash;
import com.sorcery.epicfightsorcery.combat.special.Chasing;
import com.sorcery.epicfightsorcery.combat.special.FlashCheck;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.command.MenuCommands;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.TestUi;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusSignals;
import com.sorcery.epicfightsorcery.energy.skills.BreakFree;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.progress.book.SorceryBook;
import com.sorcery.epicfightsorcery.progress.feat.FeatNetwork;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The one list of the mod's packets. Every packet is registered from {@link #register}, by the
 * class that handles it; no class asks NeoForge for a registrar of its own.
 * {@code PayloadsTest} fails for a packet it does not know and for a second registrar.
 * <p>
 * This class also handles the state packet, which carries what clients know about a player. State
 * that clients must know gets no packet of its own: it becomes a value of {@link SorceryView}. A
 * packet of its own is for a moment, such as a feat that was earned, or for a key of a client. The
 * one exception is {@code combat/special/ChasePayload}, what the special key may follow right now.
 */
public final class SorceryPayloads {
    private SorceryPayloads() {}

    /**
     * The version of the mod's packets, the only such number in the mod. A client and a server
     * with different versions refuse to connect instead of misreading each other, so raise it
     * when a packet is added or its layout changes, and when an enum that a packet sends gains,
     * loses or reorders a value (enums travel as their place in the list).
     */
    private static final String PROTOCOL_VERSION = "77";

    /** Listener for the mod event bus. */
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        // From the server to a client (playToClient).
        registrar.playToClient(SorceryStatePayload.TYPE, SorceryStatePayload.STREAM_CODEC, SorceryPayloads::handleState);
        FeatNetwork.register(registrar);         // "you earned this feat", which shows the toast
        HitStop.registerPayloads(registrar);     // a blow has landed: hold the picture of both, and how it is drawn
        Chasing.registerPayloads(registrar);     // what the special key gives now: after a hit, a parry or a block
        Cooldowns.registerPayloads(registrar);   // which of this player's skills rest, and from when until when
        SpecialCooldowns.registerPayloads(registrar); // which specials of this player have to wait, and for how long
        PerfectDodges.registerPayloads(registrar); // this player's dodge was a perfect one: what came back
        SpecialMoves.registerPayloads(registrar); // has this player's special hit, or was it blocked; and back: the block key broke it off
        FlashCheck.registerPayloads(registrar);  // this blow is about to be a Black Flash
        BlackFlash.registerPayloads(registrar);  // a Black Flash has landed on this one
        SprintStartPayload.registerPayloads(registrar); // where in its clip the next hit out of a sprint begins
        SpecialFx.registerPayloads(registrar);   // what a move has just done, mostly with cursed energy, to be drawn
        FocusSignals.registerPayloads(registrar); // to the player's own game: the key is on, the mix runs, a gain came
        TestUi.registerPayloads(registrar);      // the rows of the test panel, in debug mode
        FightLog.registerPayloads(registrar);    // one line of the fight log, in debug mode
        MenuCommands.registerPayloads(registrar); // a button of the test menu was pressed; and back: why nothing happened

        // From a client to the server (playToServer).
        FocusCharge.registerPayloads(registrar); // the energy key went down or came up
        CeGuardSkill.registerPayloads(registrar); // was the guard button pressed for this block
        SkillKey.registerPayloads(registrar);    // the skill key, the key of the skills of cursed energy, went down or came up
        CursedJump.registerPayloads(registrar);  // the jump key is held with the skill key, or was let go
        BreakFree.registerPayloads(registrar);   // the dodge key was pressed in a stun
        Zone.registerPayloads(registrar);        // what the player wants his Zone to look like on his body
        SorceryBook.registerPayloads(registrar); // the book was opened, a path or a style was confirmed
        AncientVows.registerPayloads(registrar); // another Ancient Vow in the slot

        // In both directions (playBidirectional).
        EmptySlot.registerPayloads(registrar);   // the empty hotbar slot was chosen or left
    }

    /**
     * Runs on the client, on the main thread (NeoForge's default for handlers), when the server
     * sends a player's state. It stores the view on that player's client entity.
     * <p>
     * This method uses no client-only class: {@code context.player()} is the local player, and
     * every entity has a level. That keeps it safe to load on a dedicated server, where it is
     * registered but never called.
     */
    private static void handleState(SorceryStatePayload payload, IPayloadContext context) {
        Player localPlayer = context.player();
        Entity entity = localPlayer.getId() == payload.entityId()
            ? localPlayer
            : localPlayer.level().getEntity(payload.entityId());
        if (entity instanceof Player target) {
            SorceryView previous = target.getData(SorceryAttachments.CLIENT_VIEW);
            target.setData(SorceryAttachments.CLIENT_VIEW, payload.view().keepProgressFrom(previous));
        }
    }
}
