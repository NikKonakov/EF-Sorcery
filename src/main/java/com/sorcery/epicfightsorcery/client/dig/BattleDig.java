package com.sorcery.epicfightsorcery.client.dig;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.testui.TestPanelHud;
import com.sorcery.epicfightsorcery.command.MenuCommandPayload;
import com.sorcery.epicfightsorcery.command.SorceryCommand;
import com.sorcery.epicfightsorcery.fist.BlowPause;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.MinecraftInputAction;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Whether the left mouse button hits or digs in battle mode when the crosshair is on a block.
 * <p>
 * <b>Always:</b> a Sorcerer's bare hands strike, so that a held button gives the special
 * ({@link #strikesNow}, the author's decision of 2026-12-25).
 * <p>
 * <b>A test switch:</b> with it on, the button breaks the block under the crosshair, whatever is in
 * the hand (the author's request of 2026-12-23). It wins over the rule above.
 * <p>
 * {@code /sorcery test blocks} switches it on, and off when typed again. Like every other word
 * under {@code test} it exists only in the development run. It starts off with every start of
 * the game and is not saved: a switch forgotten from yesterday would turn clicks in today's
 * fight test into digging, and nobody would know why.
 * <p>
 * Epic Fight stands between the click and the block in two places, and this class answers both:
 * <ol>
 *   <li>{@code LocalPlayerPatch.canPlayAttackAnimation()} decides "hit or dig" for every click.
 *       {@code mixin/client/LocalPlayerPatchMixin} asks {@link #digsNow} at the end of it.</li>
 *   <li>For an item of Epic Fight's combat list, a listener in its {@code ControlEngine} cancels
 *       the click itself on every block the item is no faster on than a bare hand, such as stone
 *       for a sword. {@link #letTheDigThrough} takes that back.</li>
 * </ol>
 * From there on it is the plain game's digging: same speed, same packets, same drops. A server
 * sees an ordinary player breaking a block, and Epic Fight's own server side never looks at
 * digging, so nothing is sent and the server needs to know nothing.
 * <p>
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class BattleDig {

    /**
     * The switch. It belongs to this game client, not to a world or a player: it stays on in the
     * next world too, as long as test mode is on there.
     */
    private static boolean on;
    /** Tunes after how many client ticks without test mode the switch goes off: longer than the client waits for it after a respawn or a portal. */
    private static final int WITHOUT_TEST_MODE_TICKS = 60;
    private static int ticksWithoutTestMode;
    /** Client ticks since the player last did something of the fight. Counted only while the switch is on. */
    private static int restTicks;

    public BattleDig() {
        NeoForge.EVENT_BUS.addListener(BattleDig::onClientTick);
        if (!SorceryCommand.debugIsRegistered()) {
            // A built jar: no command, and no listener for a switch nobody can turn on.
            return;
        }
        NeoForge.EVENT_BUS.addListener(BattleDig::registerCommand);
        // LOWEST and "true": after Epic Fight's own listener, and also when that one cancelled the click.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true,
            InputEvent.InteractionKeyMappingTriggered.class, BattleDig::letTheDigThrough);
    }

    /**
     * Whether a click digs right now although Epic Fight chose a hit. Asked by the mixin with
     * every click and every frame, so the switch is looked at first.
     */
    public static boolean digsNow(LocalPlayerPatch patch) {
        if (!on) {
            return false;
        }
        return BattleDigRules.digs(
            patch.isEpicFightMode(),
            EpicFightCameraAPI.getInstance().isLockingOnTarget(),
            isActing(patch) || BattleDigRules.comboCanGoOn(restTicks),
            isOnABreakableBlock(patch.getOriginal()));
    }

    /**
     * Whether a click strikes right now although Epic Fight chose to dig. Asked by the mixin as often
     * as {@link #digsNow}. A tap is then a punch and a held button the special, as in the open air.
     */
    public static boolean strikesNow(LocalPlayerPatch patch) {
        HitResult hit = Minecraft.getInstance().hitResult;
        return BattleDigRules.fistsStrike(
            patch.isEpicFightMode(),
            SpecialMoves.hasBareFists(patch),
            hit != null && hit.getType() == HitResult.Type.BLOCK,
            on);
    }

    private static boolean isActing(LocalPlayerPatch patch) {
        // "Inaction" is Epic Fight's word for "an action clip has the body": hits, dodges, staggers.
        return patch.getEntityState().inaction() || patch.isHoldingAny() || BlowPause.isStandingFree(patch);
    }

    /**
     * Whether the crosshair is on a block this player can break with what they hold.
     * {@code Minecraft.hitResult} is what the plain game digs at; Epic Fight writes the target of
     * its third-person crosshair into the same field, so one question covers every camera.
     */
    private static boolean isOnABreakableBlock(LocalPlayer player) {
        Minecraft minecraft = Minecraft.getInstance();
        MultiPlayerGameMode gameMode = minecraft.gameMode;
        // A look into the air is a BlockHitResult too, of the type MISS.
        if (gameMode == null || !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState block = player.level().getBlockState(pos);
        // The third-person crosshair can point at a block out of the character's own reach.
        return player.canInteractWithBlock(pos, 0.0D)
            // A sword breaks nothing in creative mode. That is the plain game's rule, and the click stays a hit.
            && player.getMainHandItem().getItem().canAttackBlock(block, player.level(), pos, player)
            // Adventure mode.
            && !player.blockActionRestricted(player.level(), pos, gameMode.getPlayerMode());
    }

    /**
     * The game asks before every click and while the button is held on a block. Epic Fight says
     * "no" for a sword on stone; when the switch says "dig", that "no" is taken back. The event does
     * not say who cancelled it, so another client mod's "no" would be taken back too.
     */
    private static void letTheDigThrough(InputEvent.InteractionKeyMappingTriggered event) {
        if (!on || !event.isAttack() || !event.isCanceled()) {
            return;
        }
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (patch != null && digsNow(patch)) {
            event.setCanceled(false);
            event.setSwingHand(true);
        }
    }

    /**
     * Counts the rest since the last action, and ends a dig when the button is let go.
     * <p>
     * The plain game ends a dig itself, but Epic Fight switches that code off while the answer is
     * "hit": a button let go with a mob in front of the block would leave the cracks on it, and
     * the right button dead, until the next look at a block. The same with bare hands, when battle
     * mode begins in the middle of a dig.
     */
    private static void onClientTick(ClientTickEvent.Post event) {
        // Like every switch for testing it goes off with test mode.
        ticksWithoutTestMode = !on || TestPanelHud.isOn() || Minecraft.getInstance().player == null ? 0 : ticksWithoutTestMode + 1;
        if (ticksWithoutTestMode > WITHOUT_TEST_MODE_TICKS) {
            on = false;
        }
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        // Outside battle mode the plain game looks after its digs by itself.
        if (patch == null || !(on || patch.isEpicFightMode())) {
            return;
        }
        if (on) {
            restTicks = isActing(patch) ? 0 : restTicks + 1;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gameMode != null && minecraft.gameMode.isDestroying()
                && !InputManager.isActionActive(MinecraftInputAction.ATTACK_DESTROY)) {
            minecraft.gameMode.stopDestroyBlock();
        }
    }

    /**
     * A client command, because the choice is made on the client. NeoForge tries a typed command
     * here first and sends it to the server when the client does not know it, so every other
     * {@code /sorcery test} word still reaches the server (as in {@code client/SorceryConfigClient}).
     */
    private static void registerCommand(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sorcery")
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("test")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("blocks").executes(context -> toggle(context.getSource())))));
    }

    public static boolean isOn() {
        return on;
    }

    /** Switches it: a button of the test menu on F7, or the command. */
    public static void flip() {
        on = !on;
        if (on && !TestPanelHud.isOn()) {
            // As with the switches of the server: none works without test mode, so it starts it.
            PacketDistributor.sendToServer(new MenuCommandPayload("test"));
        }
        // Nothing of a fight before the switch counts: the very next click may dig.
        restTicks = BattleDigRules.COMBO_TICKS + 1;
    }

    private static int toggle(CommandSourceStack source) {
        flip();
        source.sendSuccess(() -> Component.literal(on
            ? "Breaking blocks in battle mode is on."
            : "Breaking blocks in battle mode is off."), false);
        return 1;
    }
}
