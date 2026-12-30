package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.client.HeldKeys;
import com.sorcery.epicfightsorcery.client.SpecialSlotIcon;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.energy.skills.CursedShroud;
import com.sorcery.epicfightsorcery.energy.skills.Rubble;
import com.sorcery.epicfightsorcery.energy.skills.WardingRing;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.gui.BattleModeGui;
import yesman.epicfight.skill.SkillCategories;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.weaponinnate.WeaponInnateSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The key for the special moves. Epic Fight gives a weapon one skill of its own ("weapon innate
 * skill") with a key of its own: by default the attack button held down a moment longer. A
 * Sorcerer's bare hands get this skill there, so the specials need no new key (build plan,
 * decision 2.4). {@link SpecialSlot} puts it into the slot.
 * <p>
 * It has no cooldown, and only one of the moves costs stamina ({@link SpecialMoves#start}). What limits it is the time a special takes and, for its
 * energy, the Focus. Which move comes is decided on the server ({@link SpecialMoves#start}). With the skill key on, the Rubble comes from standing
 * in its place ({@link Rubble}).
 */
public class StyleSpecialSkill extends WeaponInnateSkill {

    /** The name under which {@link ChaseRules.Held} travels with the press. */
    public static final String HELD = "held";

    /** Epic Fight's builder, filled in. The resource is "none", the default. */
    public static class Builder extends WeaponInnateSkill.Builder<Builder> {
        public Builder() {
            super(StyleSpecialSkill::new);
            this.setCategory(SkillCategories.WEAPON_INNATE);
        }
    }

    public StyleSpecialSkill(Builder builder) {
        super(builder);
    }

    /**
     * Epic Fight's own version asks the held item for its skill. An empty hand is no item and has
     * none, so the bare hands are asked here. Runs on the client before it sends the key press and
     * again on the server. When the answer is no, Epic Fight keeps the press for 8 ticks and asks
     * again: pressed a little early, the special still comes. In a special the press can be kept longer ({@code client/EarlyPunch}). While the
     * guard is held, and for a moment after a parry, the key belongs to the defence: every press goes to the server, which decides.
     */
    @Override
    public boolean canExecute(SkillContainer container) {
        PlayerPatch<?> executor = container.getExecutor();
        if (StyleDefense.takesTheSpecialKey(executor)) {
            return true;
        }
        // Not sent, the press is kept.
        if (SpecialPress.waitsForTheLanding(executor)) {
            return false;
        }
        // Which key is held only his own client knows here. The server is told with the press: executeOnServer.
        return executor.isLogicalClient()
            ? SpecialRules.isWorthAsking(checkExecuteCondition(container), Chasing.isInASeries(executor)) && SpecialPress.mayFollow(executor, HeldKeys.now())
            : checkExecuteCondition(container) && SpecialPress.mayFollow(executor);
    }

    /** Is there a move for what the player does now, with whichever movement key? The key itself is known only when the press begins. */
    @Override
    public boolean checkExecuteCondition(SkillContainer container) {
        return Arrays.stream(ChaseRules.Held.values()).anyMatch(held -> SpecialPress.moveNow(container.getExecutor(), held).isPresent());
    }

    /** The slot on the screen. Only a client calls it; why Epic Fight's own drawing is not used is said there. */
    @Override
    public void drawOnGui(BattleModeGui gui, SkillContainer container, GuiGraphics guiGraphics, float x, float y, float partialTick) {
        SpecialSlotIcon.draw(container, guiGraphics, (int) x, (int) y, partialTick);
    }

    /** Epic Fight allows no skill in the air; the elbow drop and the Trickster's leap down are two. {@link SpecialRules#situation} has the rest. And none while the last hit of a series costs him time, but the one that follows it; and none while he lands after a leap, but the next leap. */
    @Override
    public boolean isExecutableState(PlayerPatch<?> executor) {
        return !executor.getOriginal().isSpectator() && (executor.getEntityState().canUseSkill() || SpecialPress.endsTheSeries(executor) || SpecialPress.leapsOn(executor));
    }

    /** The player's own client, before it asks itself and the server: which movement key goes with the press. */
    @Override
    public void gatherArguments(SkillContainer container, ControlEngine controlEngine, CompoundTag arguments) {
        arguments.putInt(HELD, HeldKeys.now().ordinal());
    }

    /** The server's word that the special has begun, on the player's own client. */
    @Override
    public void executeOnClient(SkillContainer container, CompoundTag arguments) {
        super.executeOnClient(container, arguments);
        SpecialSlotIcon.begun(container);
    }

    @Override
    public void executeOnServer(SkillContainer container, CompoundTag arguments) {
        if (StyleDefense.takesTheSpecialKey(container.getServerExecutor())) {
            StyleDefense.onTheSpecialKey(container.getServerExecutor(), () -> super.executeOnServer(container, arguments));
            return;
        }
        // A press without the value, as in the GameTests, reads as 0: no movement key.
        ChaseRules.Held held = ChaseRules.Held.read(arguments.getInt(HELD));
        if (held == ChaseRules.Held.SNEAK) {
            CursedShroud.givesWay(container.getServerExecutor().getOriginal());
        }
        if (held == ChaseRules.Held.SNEAK && WardingRing.comes(container.getServerExecutor())) {
            super.executeOnServer(container, arguments);
            WardingRing.begins(container.getServerExecutor());
            return;
        }
        // With the sneak key he asks for the ring or for the stance of his style.
        if (held != ChaseRules.Held.SNEAK && Rubble.comes(container.getServerExecutor())) {
            super.executeOnServer(container, arguments);
            Rubble.begins(container.getServerExecutor());
            return;
        }
        if (!SpecialPress.mayFollow(container.getServerExecutor(), held) || SpecialPress.moveNow(container.getServerExecutor(), held).isEmpty()) {
            return;
        }
        // First Epic Fight's part: it lowers a raised guard and tells the player's client.
        super.executeOnServer(container, arguments);
        SpecialMoves.start(container.getServerExecutor(), held);
    }
}
