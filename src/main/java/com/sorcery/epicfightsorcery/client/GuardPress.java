package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Knows whether the guard button was pressed for the block that is about to start, or has only
 * stayed down since an earlier one.
 * <p>
 * Epic Fight asks every tick whether the button is down, not whether it was pressed. After a
 * punch, a stagger or a dash has ended a block, the guard comes up again by itself. CE Guard
 * parries only a block the player pressed for ({@code cemoves/ParryTimer}), so the client tells
 * the server which of the two it is ({@code CeGuardSkill.gatherHoldArguments}).
 * <p>
 * A press made while the guard cannot start yet, for example in the middle of a punch, still
 * counts when the guard comes up: the press is used up by a block, not by time.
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

    /** True when the button was let go since the last block. */
    public static boolean isNew() {
        return isNew;
    }

    private static void onClientTick(ClientTickEvent.Pre event) {
        if (!InputManager.isActionActive(EpicFightInputAction.GUARD)) {
            isNew = true;
        } else if (isNew && isHolding()) {
            // Only now, not when the request is sent: the server may refuse the first request and take the next.
            isNew = false;
        }
    }

    private static boolean isHolding() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayerPatch patch = minecraft.player == null ? null
            : EpicFightCapabilities.getEntityPatch(minecraft.player, LocalPlayerPatch.class);
        return patch != null && patch.isHoldingAny();
    }
}
