package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.rules.Pushes;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.List;
import java.util.function.IntToDoubleFunction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Guard Crash: whoever the crossed forearms meet is run over. He is kept in front of them for a
 * few steps and then thrown ahead. Server only.
 * <p>
 * He is moved, not teleported, so a wall stops him, and only away from the player, never back
 * towards him. Somebody who cannot be stunned is not carried; he is pushed once, like by any blow.
 */
final class Ramming {
    private Ramming() {}

    /** Blocks from the player's middle to the enemy's: the forearms reach 0.99, and half a body is behind that. */
    private static final double AHEAD = 1.2;
    /**
     * The player's own screen is ahead of the server and shows a moved mob a little late, so the
     * enemy is kept this many of the player's last steps further ahead. Worked out, not measured.
     */
    private static final double LEAD_TICKS = 2.0;
    private static final double MOST_LEAD = 1.2;
    /** Nobody falls this far behind in one tick: something teleported one of the two, and nobody is dragged after him. */
    private static final double LOST = 6.0;

    /** One tick of the way together. */
    static void carry(ServerPlayerPatch patch, SpecialCast cast) {
        keepAhead(patch, cast, place -> AHEAD);
    }

    /**
     * The same for a heap of them ({@link ZoneRoller}).
     *
     * @param blocks from the player's middle to that of the one with this place among those he takes along, counted from 0
     */
    static void keepAhead(ServerPlayerPatch patch, SpecialCast cast, IntToDoubleFunction blocks) {
        Vec3 ahead = SpecialPaths.ahead(patch.getYRot());
        Vec3 step = cast.lastPlace == null ? Vec3.ZERO : patch.getOriginal().position().subtract(cast.lastPlace);
        double lead = Mth.clamp((step.x * ahead.x + step.z * ahead.z) * LEAD_TICKS, 0.0, MOST_LEAD);
        for (int place = 0; place < cast.carried.size(); place++) {
            LivingEntity enemy = cast.carried.get(place);
            if (!enemy.isAlive() || enemy.level() != patch.getOriginal().level()) {
                continue;
            }
            Vec3 to = enemy.position().subtract(patch.getOriginal().position());
            double missing = blocks.applyAsDouble(place) + lead - (to.x * ahead.x + to.z * ahead.z);
            if (missing > 0.0 && missing < LOST) {
                enemy.move(MoverType.SELF, ahead.scale(missing));
                // Tells the players around in this tick; the game would wait up to three.
                enemy.hasImpulse = true;
            }
        }
    }

    /** Somebody has blocked the ram: he keeps his feet and his guard, but the running mass shoves him back. */
    static void pushBack(ServerPlayerPatch patch, List<LivingEntity> blockers) {
        for (LivingEntity blocker : blockers) {
            HurtableEntityPatch<?> blockerPatch = EpicFightCapabilities.getEntityPatch(blocker, HurtableEntityPatch.class);
            if (blockerPatch != null) {
                push(blockerPatch, patch.getOriginal().position());
            }
        }
    }

    private static void push(HurtableEntityPatch<?> patch, Vec3 from) {
        float strength = Pushes.strength(patch, SorceryConfig.SPECIAL.push(SpecialHit.CRASH_RAM));
        if (strength > 0.0F) {
            patch.knockBackEntity(from, strength);
        }
    }

    /** The forearms open: everybody who was carried flies ahead, further than the player still runs. */
    static void throwAhead(ServerPlayerPatch patch, SpecialCast cast) {
        // From behind the player, so that they fly nearly straight ahead and not to the sides.
        Vec3 from = patch.getOriginal().position().subtract(SpecialPaths.ahead(patch.getYRot()).scale(2.0));
        for (LivingEntity enemy : cast.carried) {
            HurtableEntityPatch<?> enemyPatch = EpicFightCapabilities.getEntityPatch(enemy, HurtableEntityPatch.class);
            if (enemyPatch == null || !enemy.isAlive() || enemy.level() != patch.getOriginal().level()) {
                continue;
            }
            Stuns.apply(enemy, SpecialHit.CRASH_RAM.stunSeconds());
            push(enemyPatch, from);
            SpecialTraces.tearsOff(patch.getOriginal(), enemy, 0.0F);
        }
        cast.carried.clear();
    }
}
