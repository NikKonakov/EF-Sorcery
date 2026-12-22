package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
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
 * Makes the guard visible for testing: {@code /sorcery debug guard} answers whether a player can
 * block right now, and switches on chat lines for every raised guard, every blocked hit and every
 * payment by CE Guard. Nothing here changes how a block works.
 * <p>
 * Who gets the chat lines is kept in memory only. It is forgotten when the server stops, and it
 * is never saved with the player.
 */
public final class GuardDebug {
    private GuardDebug() {}

    /** Players who asked for the chat lines. Commands and game events run on the server thread. */
    private static final Set<UUID> WATCHING = ConcurrentHashMap.newKeySet();

    /**
     * What the last blocked hit cost a player, for the test panel. Nothing in the rules reads it.
     * Kept in {@code SorceryAttachments.LAST_BLOCK}.
     *
     * @param cost             the stamina Epic Fight asked for the block
     * @param bufferBefore     the Buffer before the block, 0 to 1
     * @param bufferAfter      the Buffer after it
     * @param staminaLeftToPay what the stamina bar still paid
     * @param gameTime         the level's game time of the block
     */
    public record LastBlock(float cost, float bufferBefore, float bufferAfter, float staminaLeftToPay, long gameTime) {}

    /** Called by {@link CeGuard} after a block was paid for. */
    static void blockPaid(ServerPlayer player, float cost, float bufferBefore, float bufferAfter, float staminaLeftToPay) {
        player.setData(SorceryAttachments.LAST_BLOCK,
            Optional.of(new LastBlock(cost, bufferBefore, bufferAfter, staminaLeftToPay, player.level().getGameTime())));
    }

    /** Called once from the mod constructor. */
    public static void init() {
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(GuardDebug::onCastSkill);
        // The guard's own group on the test panel. The panel only reads; nothing here depends on it.
        TestPanelSources.register(GuardDebug::panelRows);
    }

    /**
     * The guard's rows on the test panel ({@code testui/TestPanelSources}): the short form of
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
        boolean cePays = data.isSorcerer() && data.hasCeStep(CeStep.CE_GUARD) && data.getBuffer() > 0.0F;
        boolean guardUp = skill != null && patch.isHoldingSkill(skill);
        panel.row("Guard skill", skill == null ? "none" : String.valueOf(skill.getRegistryName()))
            .row("Can block now", canBlock)
            .row("Guard is up", guardUp ? "yes" : "no")
            .row("Next block is paid by", cePays ? "the Buffer (CE Guard)" : "stamina");
        LastBlock block = player.getData(SorceryAttachments.LAST_BLOCK).orElse(null);
        if (block == null) {
            panel.row("Last block", "none yet");
        } else {
            float secondsAgo = Math.max(0L, player.level().getGameTime() - block.gameTime()) / 20.0F;
            // The block's price is in stamina; the Buffer's share of it is what the stamina bar did not pay.
            panel.row("Last block", String.format(Locale.ROOT, "cost %.1f stamina, %.1f s ago", block.cost(), secondsAgo))
                .row("Paid by", String.format(Locale.ROOT, "Buffer %.1f (%d%% -> %d%%), stamina %.1f",
                    block.cost() - block.staminaLeftToPay(), Math.round(block.bufferBefore() * 100.0F),
                    Math.round(block.bufferAfter() * 100.0F), block.staminaLeftToPay()));
        }
        panel.row("Chat line per block", isWatching(player) ? "on" : "off");
    }

    /** Switches the chat lines on or off for a player. */
    public static void setWatching(ServerPlayer player, boolean on) {
        if (on) {
            WATCHING.add(player.getUUID());
        } else {
            WATCHING.remove(player.getUUID());
        }
    }

    /** Sends one line to the player's chat, if the player asked for the lines. */
    static void tell(ServerPlayer player, String text) {
        if (WATCHING.contains(player.getUUID())) {
            player.sendSystemMessage(Component.literal("[Guard] " + text));
        }
    }

    static boolean isWatching(ServerPlayer player) {
        return WATCHING.contains(player.getUUID());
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
            data.isSorcerer(), data.hasCeStep(CeStep.CE_GUARD), data.getBuffer());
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
        ServerPlayer player = patch.getOriginal();
        if (isWatching(player)) {
            tell(player, GuardDebugText.guardKey(event.isSkillExecutable(), event.isStateExecutable()));
        }
    }

    private static boolean isShield(ItemStack stack) {
        return stack.getItem() instanceof ShieldItem;
    }
}
