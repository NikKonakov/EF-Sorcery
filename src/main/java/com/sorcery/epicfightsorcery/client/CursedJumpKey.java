package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.energy.CursedJump;
import com.sorcery.epicfightsorcery.energy.CursedJumpPayload;
import com.sorcery.epicfightsorcery.energy.JumpKeyState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Client-only entry point for the cursed jump ({@code energy/CursedJump}): while the skill key is on, the jump key is held back until it is clear whether it is a tap
 * or a charge ({@link JumpKeyState}), and the server hears of the charge. Without the skill key the jump is the game's own, in the same tick as ever.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class CursedJumpKey {

    private static final JumpKeyState KEY = new JumpKeyState();

    public CursedJumpKey() {
        // Early: whoever has to stand in the picture of a Black Flash does not jump either ({@code LegsInThePause}).
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, CursedJumpKey::onInput);
    }

    private static void onInput(MovementInputUpdateEvent event) {
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (!(event.getEntity() instanceof LocalPlayer player) || patch == null || patch.getOriginal() != player) {
            KEY.reset();
            return;
        }
        Input input = event.getInput();
        // The key itself: while he charges Epic Fight takes the jump out of the input, and that is not a key that came up.
        boolean down = Minecraft.getInstance().options.keyJump.isDown();
        switch (KEY.tick(down, SkillKeyClient.isOn(player), CursedJump.couldBegin(patch))) {
            case AS_PRESSED -> {
            }
            case HOLD_BACK -> input.jumping = false;
            case JUMP -> input.jumping = true;
            case CHARGE -> {
                input.jumping = false;
                PacketDistributor.sendToServer(new CursedJumpPayload(true));
            }
            case LET_GO -> {
                input.jumping = false;
                PacketDistributor.sendToServer(new CursedJumpPayload(false));
            }
        }
    }
}
