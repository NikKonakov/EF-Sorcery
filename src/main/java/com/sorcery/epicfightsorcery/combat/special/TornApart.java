package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Tiny mobs and the Brawler's two closing specials with Focus, the uppercut with its kick and the Final Blow with its burst. The first blow alone would
 * kill them, and the new part, which needs somebody to meet, would never come. So it leaves them half a heart, and the last blow tears them apart (the author: "in
 * place of the attack being lost it tears the target"). It counts how much health such a mob can have, and not what is left of it: a wounded zombie is none.
 * <p>
 * In a crowd that would still be a special spent on small fry. The burst goes on to those behind by itself; the uppercut passes the tiny ones on its way,
 * tears them, and lifts the enemy behind them ({@link SpecialAims#strikeUpwards}).
 * <p>
 * Whoever is kept so dies in any case: when the new part does not come after all, he is torn as the special ends. Server only.
 */
public final class TornApart {
    private TornApart() {}

    /** More than the armor of anybody so small can take away. */
    private static final float KILLS = 100.0F;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    private static final Testers OFF_FOR_TEST = new Testers();

    /** For {@code dev/testui/TestSwitch}: tiny mobs die of the first blow, as before. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        OFF_FOR_TEST.toggle(player);
    }

    static boolean isTiny(LivingEntity target) {
        return !(target instanceof Player) && !target.getType().is(Tags.EntityTypes.BOSSES) && target.getMaxHealth() <= SorceryConfig.STRENGTHENED.tornUpToHealth.get();
    }

    /**
     * Is he tiny, and does this special have a new part that may tear him? Also when the Focus is still on its way and may come after the blow
     * ({@link StrengthenedForm#waitsAfterTheBlow}).
     */
    static boolean mayTear(ServerPlayer player, SpecialCast cast, LivingEntity target) {
        StrengthenedForm form = cast.form;
        return form != null && cast.part == SpecialCast.Part.MOVE && isTiny(target) && form.wantsToTear(cast, target) && !isOffForTest(player)
            && !Strengthened.leavesItToTheBlackFlash(player, cast)
            && (form.carriesTheEnergy() || !form.on && form.waitsAfterTheBlow() && cast.focusComesIn != SpecialCast.NOT_CALLED)
            // What he had at the press may have run out since: then no new part comes.
            && (cast.focusSpent || StrengthenedForm.price(player, cast) > 0.0F);
    }

    /** The blow is about to take his health: is he to be there for the new part? */
    static boolean keeps(ServerPlayer player, SpecialCast cast, LivingEntity target) {
        ServerPlayerPatch patch = mayTear(player, cast, target) ? EpicFightCapabilities.getServerPlayerPatch(player) : null;
        return patch != null && !cast.form.isUselessOn(patch, cast, target);
    }

    /** The tiny enemies between him and the one the blow goes to. A chicken that only stands there is left alone. */
    static List<LivingEntity> onTheWayTo(ServerPlayer player, float yaw, SpecialPaths.Ahead enemy) {
        List<LivingEntity> found = new ArrayList<>();
        Optional<SpecialPaths.Ahead> next;
        do {
            next = SpecialPaths.whoIsAhead(player, yaw, enemy.blocks(), other -> isTiny(other) && BlowTargets.isEnemy(player, other) && !found.contains(other) && player.hasLineOfSight(other))
                .filter(one -> one.blocks() < enemy.blocks());
            next.ifPresent(one -> found.add(one.who()));
        } while (next.isPresent());
        return found;
    }

    /** Once a tick, after the blows of this tick: whoever was kept for the last one and has died is torn now. */
    static void tick(ServerPlayerPatch patch, SpecialCast cast) {
        for (LivingEntity one : List.copyOf(cast.torn)) {
            if (one.isDeadOrDying() || one.isRemoved()) {
                cast.torn.remove(one);
                tears(patch.getOriginal(), one, wayOf(cast, SpecialPaths.ahead(TurnRound.facesThen(patch))), isByTheFoot(cast));
            }
        }
    }

    /** The special ends here. The blow that was to tear him has not come, or has met nobody, and the first one would have killed him. */
    static void finishes(ServerPlayer player, SpecialCast cast) {
        List<LivingEntity> left = List.copyOf(cast.torn);
        cast.torn.clear();
        left.forEach(one -> tears(player, one, wayOf(cast, SpecialPaths.ahead(player.getYRot())), isByTheFoot(cast)));
    }

    /** The one who was to tear him is dead or somewhere else, and he may not live on at half a heart. */
    static void diesAlone(LivingEntity target) {
        if (target.isAlive()) {
            target.kill();
        }
    }

    /** The leg of the kick goes round from his right to his left, the fist of the uppercut up and on; every other blow goes ahead. */
    private static Vec3 wayOf(SpecialCast cast, Vec3 ahead) {
        return switch (cast.move) {
            case AIR_KICK -> UP.cross(ahead).add(ahead.scale(0.25)).add(UP.scale(0.2)).normalize();
            case RISING_UPPERCUT -> ahead.scale(0.65).add(UP.scale(0.75)).normalize();
            case null, default -> ahead;
        };
    }

    private static boolean isByTheFoot(SpecialCast cast) {
        return cast.move == SpecialMove.AIR_KICK;
    }

    /**
     * He dies of it if he is not dead yet, and nothing of his body is left lying. What he drops has fallen by then, and a slime falls into its small ones here.
     *
     * @param way  the way of the blow, one block long: the pieces go there
     * @param foot the foot has met him, and not the fist
     */
    static void tears(ServerPlayer player, LivingEntity target, Vec3 way, boolean foot) {
        if (target.isRemoved()) {
            return;
        }
        if (target.level() != player.level()) {
            diesAlone(target);
            return;
        }
        if (target.isAlive()) {
            DivergentFist.energyLands(player, target, KILLS);
        }
        if (!target.isDeadOrDying()) {
            return; // Something has saved him.
        }
        // He is still in the world here, with his model.
        SpecialFx.tornApart(player, target, way, foot);
        FightLog.note(player, "The blow tears " + target.getName().getString() + " apart.");
        target.remove(Entity.RemovalReason.KILLED);
    }
}
