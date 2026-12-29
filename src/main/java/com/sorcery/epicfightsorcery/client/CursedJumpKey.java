package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import com.sorcery.epicfightsorcery.energy.skills.CursedJumpPayload;
import com.sorcery.epicfightsorcery.energy.skills.JumpKeyState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * Client-only entry point for the cursed jump ({@code energy/skills/CursedJump}): when both keys go down, the jump key is held back until it is clear whether it is a tap
 * or a charge ({@link JumpKeyState}), and the server hears of the charge. In the air a press is a push off it ({@code energy/skills/AirPushes}). A jump key that goes down alone on the ground is the game's own, in the same tick as ever.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class CursedJumpKey {

    private static final JumpKeyState KEY = new JumpKeyState();
    /** Ticks until the server has told this client that he may push himself off the air in this jump. */
    private static final int THE_SERVER_ANSWERS = 10;
    private static int sinceHisJump = THE_SERVER_ANSWERS;

    public CursedJumpKey() {
        // Early: whoever has to stand in the picture of a Black Flash does not jump either ({@code LegsInThePause}).
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, CursedJumpKey::onInput);
        NeoForge.EVENT_BUS.addListener((LivingEvent.LivingJumpEvent event) -> {
            if (event.getEntity() instanceof LocalPlayer) {
                sinceHisJump = 0;
            }
        });
    }

    private static void onInput(MovementInputUpdateEvent event) {
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (!(event.getEntity() instanceof LocalPlayer player) || patch == null || patch.getOriginal() != player) {
            KEY.reset();
            sinceHisJump = THE_SERVER_ANSWERS;
            return;
        }
        sinceHisJump = Math.min(sinceHisJump + 1, THE_SERVER_ANSWERS);
        Input input = event.getInput();
        // The key itself: while he charges Epic Fight takes the jump out of the input, and that is not a key that came up.
        boolean down = Minecraft.getInstance().options.keyJump.isDown();
        boolean skill = SkillKeyClient.isOn(player);
        switch (KEY.tick(down, skill, CursedJump.couldBegin(patch) && !CursedJump.isAtAnEdge(player), CursedJump.couldPush(patch, skill, sinceHisJump < THE_SERVER_ANSWERS))) {
            case AS_PRESSED -> {
            }
            case HOLD_BACK -> input.jumping = false;
            case JUMP -> input.jumping = true;
            case CHARGE -> {
                input.jumping = false;
                PacketDistributor.sendToServer(new CursedJumpPayload(CursedJumpPayload.Keys.HELD));
            }
            case LET_GO -> {
                input.jumping = false;
                PacketDistributor.sendToServer(new CursedJumpPayload(CursedJumpPayload.Keys.LET_GO));
            }
            case PUSH -> {
                input.jumping = false;
                sinceHisJump = THE_SERVER_ANSWERS;
                // He steers by the camera, which need not look where his body does.
                Vec3 way = new Vec3(input.leftImpulse, 0.0, input.forwardImpulse).yRot((float) Math.toRadians(-EpicFightCameraAPI.getInstance().getForwardYRot()));
                PacketDistributor.sendToServer(new CursedJumpPayload(CursedJumpPayload.Keys.IN_THE_AIR, (float) way.x, (float) way.z));
            }
        }
    }
}
