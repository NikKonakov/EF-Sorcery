package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Server. The headbutt after the last hit of the Trickster's series has killed (the author: "in place of throwing him out he drives him into the
 * ground and makes a splash"). The body goes down on the spot when the impact is over, and as it hits the floor the floor breaks and everybody
 * hostile round it staggers for a moment. Whoever survives the headbutt is thrown as before.
 */
public final class DrivenDown {
    private DrivenDown() {}

    /** Seconds for which the splash stuns. */
    private static final float STUNS = 0.5F;
    /** Blocks behind the place where he stood: there his back comes down. */
    private static final double BEHIND_HIM = 0.75;

    /** The impact is over. A mob without a human's body has no clip for it and dies, or splits, where it stands. */
    static void begins(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
        target.setDeltaMovement(Vec3.ZERO);
        target.hurtMarked = true;
        // Whoever was broken off in the middle of the headbutt drives nobody down, and of two only the first is asked.
        if (cast.part != SpecialCast.Part.MOVE || SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast)) < 0.0F) {
            return;
        }
        cast.drivenAt = target.position().add(SpecialPaths.ahead(patch.getYRot()).scale(BEHIND_HIM));
        cast.part = SpecialCast.Part.DRIVES_DOWN;
        // It begins in the picture he is in.
        patch.playAnimationInstantly(SorcerySpecials.CHASE_HEADBUTT_KILL);
    }

    /** The moment of that clip at which the body hits the floor. */
    public static void meetsTheFloor(ServerPlayerPatch patch) {
        SpecialCast cast = SpecialMoves.castOf(patch.getOriginal());
        if (cast.part == SpecialCast.Part.NEW) {
            Strengthened.strikes(patch, cast); // With Focus: the one he drives down lives.
            return;
        }
        if (cast.part != SpecialCast.Part.DRIVES_DOWN || cast.drivenAt == null) {
            return;
        }
        Vec3 middle = cast.drivenAt;
        cast.drivenAt = null;
        SpecialAnimation headbutt = SorcerySpecials.CHASE_HEADBUTT.get();
        HitSplash.splash(patch, headbutt, headbutt.phases[0], middle, SorceryConfig.SPECIAL.headbuttBrokenCrack.get(), FightingStyle.FOLDING, other -> true, DrivenDown::staggers);
    }

    private static void staggers(LivingEntity other) {
        if (!Stuns.apply(other, STUNS)) {
            HoldStun.waitsForTheThrow(other, STUNS);
        }
        // Nobody is pushed out of the circle, not even by the game's own push of a hit.
        other.setDeltaMovement(0.0, other.getDeltaMovement().y, 0.0);
        other.hurtMarked = true;
    }
}
