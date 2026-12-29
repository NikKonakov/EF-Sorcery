package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.guard.CeGuardSkill;
import com.sorcery.epicfightsorcery.combat.guard.GuardPressPayload;
import com.sorcery.epicfightsorcery.combat.special.FeintPayload;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Knows whether the guard button was pressed for the block that is about to start, or has only
 * stayed down since an earlier one.
 * <p>
 * Epic Fight asks every tick whether the button is down, not whether it was pressed. After a
 * punch, a stagger or a dash has ended a block, the guard comes up again by itself. CE Guard
 * parries only a block the player pressed for ({@code combat/guard/ParryTimer}), so the client tells
 * the server which of the two it is ({@code CeGuardSkill.gatherHoldArguments}).
 * <p>
 * A press made while the guard cannot start yet, for example in the middle of a punch, still
 * counts when the guard comes up: the press is used up by a block, not by time. Or by a feint: in the wind-up of
 * Final Blow it breaks the move off ({@code combat/special/SpecialMoves.feints}).
 * <p>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class GuardPress {

    /** True from the moment the button is seen up until a block has started. */
    private static boolean isNew = true;

    public GuardPress() {
        NeoForge.EVENT_BUS.addListener(GuardPress::onClientTick);
    }

    /** Called when Epic Fight is about to ask the server for the block. */
    public static void tellServer() {
        PacketDistributor.sendToServer(new GuardPressPayload(isNew));
    }

    /** Was the button pressed for the next block, or has it only stayed down since an earlier one? */
    public static boolean isNew() {
        return isNew;
    }

    private static void onClientTick(ClientTickEvent.Pre event) {
        // Outside a world, and while a screen is open, nothing blocks and Epic Fight's keys are not to be asked.
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().screen != null) {
            isNew = true;
        } else if (!InputManager.isActionActive(EpicFightInputAction.GUARD)) {
            isNew = true;
        } else if (isNew && isBlocking()) {
            // Only now, not when the request is sent: the server may refuse the first request and take the next.
            isNew = false;
        } else if (isNew && windsUpForAFeint()) {
            // This press breaks the wind-up off and is used up by it: the guard that comes up afterwards, because the button is still down, parries nothing.
            isNew = false;
            PacketDistributor.sendToServer(new FeintPayload());
            // Another press of the special key may be kept for later. After the feint it would begin the same move again.
            ControlEngine.getInstance().releaseAllServedKeys();
        }
    }

    @Nullable
    private static LocalPlayerPatch patch() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == null ? null : EpicFightCapabilities.getEntityPatch(minecraft.player, LocalPlayerPatch.class);
    }

    private static boolean windsUpForAFeint() {
        LocalPlayerPatch patch = patch();
        return patch != null && patch.isEpicFightMode() && SpecialMoves.givesWayToTheGuard(patch);
    }

    private static boolean isBlocking() {
        LocalPlayerPatch patch = patch();
        // Not "holds any skill": a charged weapon skill is held too, and it uses up no press.
        return patch != null && patch.getHoldingSkill() instanceof CeGuardSkill;
    }
}
