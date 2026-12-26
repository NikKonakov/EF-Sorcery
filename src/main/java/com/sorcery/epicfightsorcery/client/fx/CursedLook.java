package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Lets every Cursed mob in sight look cursed ({@link CurseOnMob}). Which mobs that are says the tag
 * {@code epicfight_sorcery:cursed_mobs}, so a new one needs nothing here.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class CursedLook {

    /** Further away than this many blocks nobody would see it. */
    private static final double FARTHEST = 40.0;
    /** At once, so that a horde costs no more than this. */
    private static final int MOST = 20;
    private static final int LOOKS_EVERY_TICKS = 5;

    /** The mobs that have it, by their network ids. */
    private static final Set<Integer> MARKED = new HashSet<>();

    public CursedLook() {
        NeoForge.EVENT_BUS.addListener(CursedLook::onClientTick);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            MARKED.clear();
            return;
        }
        if (level.getGameTime() % LOOKS_EVERY_TICKS != 0 || minecraft.isPaused()) {
            return;
        }
        for (Entity entity : level.entitiesForRendering()) {
            if (MARKED.size() < MOST && entity instanceof LivingEntity mob && looksCursed(mob) && !MARKED.contains(mob.getId())
                && DrawnEffects.start(new CurseOnMob(mob), 0.0F)) {
                MARKED.add(mob.getId());
            }
        }
    }

    static boolean looksCursed(LivingEntity mob) {
        Entity viewer = Minecraft.getInstance().getCameraEntity();
        return EffectSwitches.CURSED_MOBS.isOn() && mob.getType().is(SorceryTags.CURSED_MOBS) && mob.isAlive() && !mob.isRemoved()
            && mob.level() == Minecraft.getInstance().level
            && !mob.isInvisible() && viewer != null && mob.distanceToSqr(viewer) < FARTHEST * FARTHEST;
    }

    /** The effect of this mob is over. */
    static void isOver(LivingEntity mob) {
        MARKED.remove(mob.getId());
    }
}
