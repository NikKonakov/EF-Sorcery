package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import java.util.Set;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.entity.ModifyPlayerLivingMotionEvent;

/**
 * He keeps the drawn body of the cursed jump until he is down again. Epic Fight decides every tick what a player does and plays its own clip for that as soon as
 * it changes; in the air it asks only for the movement keys and the speed downwards, so it had him run there with a key held, and fall as from a roof. While the
 * jump's clip plays, this class says that he does something of his own. Water, a ladder, wings and a mount are left alone, and a blow or a block has its own clip.
 * <p>
 * Client only: it is drawn and nothing else, for every player this client sees.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class CursedJumpPose {

    /** What Epic Fight takes a jump for. */
    private static final Set<LivingMotion> ON_FEET = Set.of(LivingMotions.IDLE, LivingMotions.WALK, LivingMotions.RUN, LivingMotions.SNEAK, LivingMotions.KNEEL, LivingMotions.FALL);
    /** Before the others who change the motion: an idle scene or the stance does not belong into the air either. */
    private static final int FIRST = 100;

    public CursedJumpPose() {
        EpicFightClientEventHooks.Entity.MODIFY_PLAYER_LIVING_MOTION_BASE.registerEvent(CursedJumpPose::onBaseMotion, FIRST);
    }

    /** Fires for every player this client draws, whenever Epic Fight has picked the motion. */
    private static void onBaseMotion(ModifyPlayerLivingMotionEvent.BaseLayer event) {
        if (ON_FEET.contains(event.getMotion()) && CursedJump.keepsItsPose(event.getPlayerPatch())) {
            event.setMotion(LivingMotions.INACTION);
        }
    }
}
