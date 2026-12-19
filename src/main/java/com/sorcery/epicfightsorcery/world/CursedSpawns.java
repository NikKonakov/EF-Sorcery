package com.sorcery.epicfightsorcery.world;

import com.sorcery.epicfightsorcery.config.SorceryWorldConfig;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Natural spawning of Cursed mobs: now and then a vanilla hostile mob that
 * is about to spawn is swapped for its cursed twin.
 * <p>
 * Cursed mobs have no spawn rules of their own. Riding on vanilla spawns
 * means they appear exactly where and when their twins would, and the only
 * numbers to balance are two chances in the config.
 * <p>
 * The higher "structures" chance is used for mobs from a monster spawner
 * (that covers dungeons, which are not structures in vanilla's data) and for
 * mobs that spawn inside a structure from the {@code cursed_grounds} tag.
 */
public final class CursedSpawns {

    private CursedSpawns() {
    }

    /** NeoForge fires this on the server just before a mob's spawn set-up runs. */
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        Mob vanillaMob = event.getEntity();
        EntityType<? extends Mob> cursedType = cursedTwinOf(vanillaMob.getType());
        if (cursedType == null) {
            return;
        }

        // During world generation the level is not a ServerLevel, and looking
        // up structures or adding entities there can freeze chunk loading.
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        MobSpawnType spawnType = event.getSpawnType();
        boolean fromSpawner = spawnType == MobSpawnType.SPAWNER;
        if (spawnType != MobSpawnType.NATURAL && !fromSpawner) {
            // Spawn eggs, commands, reinforcements and so on stay vanilla.
            return;
        }

        double chanceWorld = SorceryWorldConfig.CURSED_CHANCE_WORLD.get();
        double chanceStructures = SorceryWorldConfig.CURSED_CHANCE_STRUCTURES.get();

        // One roll decides. If it fails even the higher chance, stop here and
        // skip the structure lookup; this runs for every zombie that spawns.
        double roll = vanillaMob.getRandom().nextDouble();
        if (roll >= Math.max(chanceWorld, chanceStructures)) {
            return;
        }

        BlockPos position = BlockPos.containing(event.getX(), event.getY(), event.getZ());
        boolean onCursedGround = fromSpawner
                || level.structureManager().getStructureWithPieceAt(position, SorceryTags.CURSED_GROUNDS).isValid();
        if (roll >= (onCursedGround ? chanceStructures : chanceWorld)) {
            return;
        }

        Mob cursedMob = cursedType.create(level);
        if (cursedMob == null) {
            return;
        }
        cursedMob.moveTo(event.getX(), event.getY(), event.getZ(), vanillaMob.getYRot(), vanillaMob.getXRot());
        // Runs the twin's own spawn set-up (equipment, the curse). It fires
        // this event again for the Cursed mob, which has no twin, so it ends
        // at the first check above.
        EventHooks.finalizeMobSpawn(cursedMob, level, event.getDifficulty(), spawnType, null);
        level.addFreshEntityWithPassengers(cursedMob);

        // Two different switches: the first keeps the vanilla mob out of the
        // world, the second skips its now pointless spawn set-up.
        event.setSpawnCancelled(true);
        event.setCanceled(true);
    }

    /** The cursed variant of a vanilla mob type, or null if it has none. */
    @Nullable
    private static EntityType<? extends Mob> cursedTwinOf(EntityType<?> vanillaType) {
        if (vanillaType == EntityType.ZOMBIE) {
            return SorceryEntities.CURSED_ZOMBIE.get();
        }
        if (vanillaType == EntityType.HUSK) {
            return SorceryEntities.CURSED_HUSK.get();
        }
        if (vanillaType == EntityType.SKELETON) {
            return SorceryEntities.CURSED_SKELETON.get();
        }
        if (vanillaType == EntityType.SPIDER) {
            return SorceryEntities.CURSED_SPIDER.get();
        }
        return null;
    }
}
