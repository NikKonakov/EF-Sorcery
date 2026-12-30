package com.sorcery.epicfightsorcery.combat.guard;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Makes the guard visible for testing: {@code /sorcery test guard} answers whether a player can
 * block right now, the test panel has a group about the guard, and every press of the guard key
 * is noted in the fight log's file. Nothing here changes how a block works.
 * <p>
 * The lines about a blocked hit and about who paid for a block are written by {@link CeGuard}
 * into the fight log ({@code dev/fightlog/FightLog}), for a player with debug mode on.
 */
public final class GuardDebug {
    private GuardDebug() {}

    /**
     * What the last blocked hit cost a player, for the test panel. Nothing in the rules reads it.
     * Kept in {@code SorceryAttachments.LAST_BLOCK}.
     *
     * @param cost             the stamina Epic Fight asked for the block
     * @param energyBefore     the cursed energy before the block, as a share of the full bar
     * @param energyAfter      the same after it
     * @param staminaLeftToPay what the stamina bar still paid
     * @param gameTime         the level's game time of the block
     */
    public record LastBlock(float cost, float energyBefore, float energyAfter, float staminaLeftToPay, long gameTime) {}

    /** Called by {@link CeGuard} after a block was paid for. */
    static void blockPaid(ServerPlayer player, float cost, float energyBefore, float energyAfter, float staminaLeftToPay) {
        player.setData(SorceryAttachments.LAST_BLOCK,
            Optional.of(new LastBlock(cost, energyBefore, energyAfter, staminaLeftToPay, player.level().getGameTime())));
    }

    /**
     * How the last hit on the guard was judged ({@link ParryTimer}), for the test panel and for
     * the fight log's line about the same hit. No rule reads it. Kept in
     * {@code SorceryAttachments.LAST_PARRY_CHECK}.
     */
    public record LastParryCheck(ParryTimer.Result result, long gameTime) {}

    /** Called by {@link CeGuardSkill} for every hit it could parry, before the hit is stopped. */
    static void parryChecked(ServerPlayer player, ParryTimer.Result result, long gameTime) {
        player.setData(SorceryAttachments.LAST_PARRY_CHECK, Optional.of(new LastParryCheck(result, gameTime)));
    }

    /** The check of a hit that is being dealt right now; empty when this hit was not checked. */
    static Optional<ParryTimer.Result> parryCheckOfThisHit(ServerPlayer player) {
        long now = player.level().getGameTime();
        return player.getData(SorceryAttachments.LAST_PARRY_CHECK).filter(check -> check.gameTime() == now).map(LastParryCheck::result);
    }

    /** Called once from the mod constructor. */
    public static void init() {
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(GuardDebug::onCastSkill);
        // The guard's own group on the test panel. The panel only reads; nothing here depends on it.
        TestPanelSources.register(GuardDebug::panelRows);
    }

    /**
     * The guard's rows on the test panel ({@code dev/testui/TestPanelSources}): the short form of
     * {@link #check}, for a glance while fighting. The chat check stays the place for the reasons.
     */
    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        panel.section("Guard");
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch == null) {
            panel.row("Guard", "Epic Fight is not ready for this player yet");
            return;
        }
        SorceryData data = SorceryPlayers.get(player);
        SkillContainer container = patch.getSkill(SkillSlots.GUARD);
        Skill skill = container == null ? null : container.getSkill();
        boolean handProblem = isShield(player.getMainHandItem()) || isShield(player.getOffhandItem())
            || (skill instanceof GuardSkill guard
                && !guard.isHoldingWeaponAvailable(patch, patch.getPrimaryItemCapability(), GuardSkill.BlockType.GUARD));
        String canBlock;
        if (!patch.isEpicFightMode()) {
            canBlock = "no: battle mode is off";
        } else if (skill == null) {
            canBlock = "no: no Guard skill";
        } else if (handProblem) {
            canBlock = "no: not with what is in the hands";
        } else {
            canBlock = "yes";
        }
        boolean guardUp = skill != null && patch.isHoldingSkill(skill);
        panel.row("Guard skill", skill == null ? "none" : String.valueOf(skill.getRegistryName()))
            .row("Can block now", canBlock)
            .row("Guard is up", guardUp ? "yes" : "no")
            .row("Next block is paid by", CeGuard.energyPays(player) ? "cursed energy, then stamina" : "stamina");
        if (skill instanceof CeGuardSkill) {
            parryRows(player, panel, guardUp);
        }
        LastBlock block = player.getData(SorceryAttachments.LAST_BLOCK).orElse(null);
        if (block == null) {
            panel.row("Last block", "none yet");
        } else {
            float secondsAgo = Math.max(0L, player.level().getGameTime() - block.gameTime()) / 20.0F;
            // The block's price is in stamina; the energy's share of it is what the stamina bar did not pay.
            panel.row("Last block", String.format(Locale.ROOT, "cost %.1f stamina, %.1f s ago", block.cost(), secondsAgo))
                .row("Paid by", String.format(Locale.ROOT, "energy %.1f (%s -> %s), stamina %.1f",
                    block.cost() - block.staminaLeftToPay(), TestPanel.percent(block.energyBefore()),
                    TestPanel.percent(block.energyAfter()), block.staminaLeftToPay()));
        }
    }

    /** The parry: what it would do now, how the last hit was judged, and the config values it uses. */
    private static void parryRows(ServerPlayer player, TestPanel.Builder panel, boolean guardUp) {
        long now = player.level().getGameTime();
        int window = CeGuardSkill.windowTicks(player);
        ParryTimer timer = player.getData(SorceryAttachments.PARRY_TIMER);
        panel.fightRow("Parry", GuardDebugText.parryNow(timer.look(now, window), guardUp, window, timer.restLeft(now, CeGuardSkill.restTicks())));
        LastParryCheck last = player.getData(SorceryAttachments.LAST_PARRY_CHECK).orElse(null);
        panel.row("Last hit on the guard", last == null ? "none yet" : GuardDebugText.parryCheck(last.result()));
        panel.row("Parry values", String.format(Locale.ROOT, "window %.2f s, for shots %.2f s, wait %.2f s, stagger %.2f s, push %.1f blocks, fills the Focus: %s",
            SorceryConfig.BALANCE.timingWindow(SorceryConfig.GUARD.parryWindowSeconds.get()), SorceryConfig.BALANCE.timingWindow(SorceryConfig.GUARD.shotsParryWindowSeconds.get()), SorceryConfig.GUARD.parryRestSeconds.get(),
            SorceryConfig.GUARD.parryStunSeconds.get(), SorceryConfig.GUARD.parryPushBlocks.get(),
            SorceryConfig.GUARD.parryChargesFocus.get() ? "yes" : "no"));
    }

    /**
     * Reads what a block needs from the running game and returns the check as lines of text.
     * Battle mode is what the server last heard from the player's client.
     */
    public static List<String> check(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        String name = player.getGameProfile().getName();
        ItemStack mainHand = player.getMainHandItem();
        String held = mainHand.isEmpty() ? "nothing" : mainHand.getHoverName().getString();

        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch == null) {
            return List.of("Guard check for " + name, "[NO] Epic Fight has no data for this player yet. Try again in a moment.");
        }

        SkillContainer container = patch.getSkill(SkillSlots.GUARD);
        Skill skill = container == null ? null : container.getSkill();
        String skillId = skill == null ? null : String.valueOf(skill.getRegistryName());

        String handProblem = null;
        if (isShield(mainHand) || isShield(player.getOffhandItem())) {
            // Epic Fight's client does not start the guard skill while a shield is held.
            handProblem = "A shield blocks the vanilla way; Epic Fight's guard and CE Guard stay out of it. Put the shield away.";
        } else if (skill instanceof GuardSkill guard
                && !guard.isHoldingWeaponAvailable(patch, patch.getPrimaryItemCapability(), GuardSkill.BlockType.GUARD)) {
            handProblem = SorceryPlayers.isSorcerer(player)
                ? "Epic Fight gives this weapon no guard (dagger, bow, crossbow, trident). Empty the hand or take a sword."
                : "A Human needs a weapon that can guard, such as a sword.";
        }

        return GuardDebugText.checklist(name, patch.isEpicFightMode(), skillId, held, handProblem,
            data.isSorcerer(), SkillKey.isOn(player), CursedEnergy.shareLeft(player));
    }

    /**
     * Epic Fight fires this on the server when a client asks to start a skill, after it has
     * checked the weapon and the player's state. For a guard this is the press of the guard key.
     * A press the client itself refused (no skill, not in battle mode) never reaches the server.
     */
    private static void onCastSkill(SkillCastEvent event) {
        if (!(event.getPlayerPatch() instanceof ServerPlayerPatch patch)
                || !(event.getSkillContainer().getSkill() instanceof GuardSkill)) {
            return;
        }
        // File only: a line for every press of the guard key would push the hits off the screen.
        FightLog.note(patch.getOriginal(), GuardDebugText.guardKey(event.isSkillExecutable(), event.isStateExecutable()));
    }

    private static boolean isShield(ItemStack stack) {
        return stack.getItem() instanceof ShieldItem;
    }
}
