package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.stance.EntryShow;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryEntries;
import java.util.Map;
import java.util.WeakHashMap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.client.animation.ClientAnimator;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.entity.ModifyPlayerLivingMotionEvent;
import yesman.epicfight.client.world.capabilites.entitypatch.player.AbstractClientPlayerPatch;

/**
 * Shows how a Sorcerer gets ready when he enters battle mode with bare hands ({@link SorceryEntries}).
 * <p>
 * The server says that he takes the stance and which of his style's entries it drew ({@code SorceryView.entry}), so
 * everybody who sees him sees the same one. Epic Fight picks two motions a tick, one for the whole body and one that
 * lies over it; this class names the entry as the second, once per stance ({@link EntryShow}).
 * <p>
 * <b>Everything he does breaks it off,</b> and it does not come back in the same stance: a blow, a special, a dodge, a
 * stun, a jump and crouching are other motions of the body, a block, food and a swing of the hand are other motions
 * over it. The server ends the stance when he is hit. A step does not: the legs walk and the upper half goes on, to
 * the end of the clip, also when he stands still again. So the legs change over once, in the blend of every step.
 * <p>
 * With a weapon in the hand there is no such clip, and {@link SorcererStance} shows the stance alone.
 * <p>
 * Client only: it is drawn and nothing else. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class EntryIntoStance {

    /** One entry per player this client draws; it goes with the player. */
    private static final Map<AbstractClientPlayerPatch<?>, EntryShow> SHOWS = new WeakHashMap<>();

    public EntryIntoStance() {
        EpicFightClientEventHooks.Entity.MODIFY_PLAYER_LIVING_MOTION_BASE.registerEvent(EntryIntoStance::onBaseMotion);
        EpicFightClientEventHooks.Entity.MODIFY_PLAYER_LIVING_MOTION_COMPOSITE.registerEvent(EntryIntoStance::onMotionOver);
    }

    /** Fires for every player this client draws, also in the middle of a blow, when the second event does not. */
    private static void onBaseMotion(ModifyPlayerLivingMotionEvent.BaseLayer event) {
        AbstractClientPlayerPatch<?> patch = event.getPlayerPatch();
        LivingMotion motion = event.getMotion();
        // "Confront" is the stance with a weapon in the hand.
        boolean onFeet = motion == LivingMotions.IDLE || motion == LivingMotions.WALK || motion == LivingMotions.RUN || motion == LivingMotions.CONFRONT;
        EntryShow show = SHOWS.computeIfAbsent(patch, player -> new EntryShow());
        show.look(SorceryPlayers.view(patch.getOriginal()).entry(), onFeet, motion == LivingMotions.WALK || motion == LivingMotions.RUN);
        if (motion == LivingMotions.IDLE && show.leavesHimHisLegs()) {
            event.setMotion(SorceryEntries.AFTER_A_STEP);
        }
    }

    /** Fires right after it: the motion that lies over the body. When nothing does, it is the body's own. */
    private static void onMotionOver(ModifyPlayerLivingMotionEvent.CompositeLayer event) {
        AbstractClientPlayerPatch<?> patch = event.getPlayerPatch();
        EntryShow show = SHOWS.get(patch);
        if (show == null || show.isOver()) {
            return;
        }
        ClientAnimator animator = patch.getClientAnimator();
        LivingMotion entry = SorceryEntries.motionOf(show.number());
        AssetAccessor<? extends StaticAnimation> clip = animator.getCompositeLivingMotion(entry);
        if (clip == null) {
            return; // A weapon in the hand, or the news of the style's clips is still on its way.
        }
        boolean handsAreFree = event.getMotion() == patch.currentLivingMotion;
        // While Epic Fight blends into the clip, the clip counts as the real one already. At its end the layer goes out by itself.
        boolean plays = clip.equals(animator.getCompositeLayer(clip.get().getPriority()).animationPlayer.getRealAnimation());
        if (show.goesOn(handsAreFree, plays)) {
            event.setMotion(entry);
        }
    }
}
