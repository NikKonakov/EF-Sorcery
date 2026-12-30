package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.energy.vow.BlindSight;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * How a player with the vow of Blind Sight sees the world: whoever moves near him or draws a bow sends out a ring of sound that he sees through walls, and what
 * is farther away than he sees fades into a violet haze. Only on his own screen.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class BlindSightLook {

    private static final int TICKS_BETWEEN_RINGS = 12;
    private static final double RING_LASTS_TICKS = 11.0;
    private static final double RING_FROM = 0.25;
    private static final double RING_TO = 1.15;
    private static final double RING_DEEP = 0.12;
    /** Blocks in one tick from which on somebody is heard: less than a sneaking step, more than a mob that turns on the spot. */
    private static final double HEARD_FROM = 0.02;
    /** The haze is whole at so many times the distance he sees clearly. */
    private static final float HAZE_IS_WHOLE = 1.6F;

    /** Where somebody was heard, and the game time at which. Never more than one round of them. */
    private final List<Ring> rings = new ArrayList<>();

    private record Ring(Vec3 middle, long heardAt) {}

    public BlindSightLook() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> listens());
        NeoForge.EVENT_BUS.addListener(this::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(BlindSightLook::onFog);
        NeoForge.EVENT_BUS.addListener(BlindSightLook::onFogColor);
    }

    private static boolean isBlind() {
        Player player = Minecraft.getInstance().player;
        return player != null && BlindSight.isKept(player) && EffectSwitches.SOUND_RINGS.isOn();
    }

    private void listens() {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.isPaused() || game.level.getGameTime() % TICKS_BETWEEN_RINGS != 0) {
            return;
        }
        rings.clear();
        double hears = isBlind() ? SorceryConfig.VOWS.blindSightHears.get() : 0.0;
        if (hears <= 0.0) {
            return;
        }
        for (LivingEntity heard : game.level.getEntitiesOfClass(LivingEntity.class, game.player.getBoundingBox().inflate(hears), other -> isHeard(game.player, other))) {
            if (heard.distanceToSqr(game.player) <= hears * hears) {
                rings.add(new Ring(heard.getBoundingBox().getCenter(), game.level.getGameTime()));
            }
        }
    }

    private static boolean isHeard(Player player, LivingEntity other) {
        boolean isFoe = other instanceof Enemy || other instanceof Player;
        return isFoe && other != player && other.isAlive() && !other.isSpectator() && !other.isAlliedTo(player) && (moves(other) || other.isUsingItem());
    }

    private static boolean moves(Entity other) {
        return other.position().distanceToSqr(other.xo, other.yo, other.zo) > HEARD_FROM * HEARD_FROM;
    }

    private void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || rings.isEmpty() || !isBlind()) {
            return;
        }
        double now = Minecraft.getInstance().level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        Brush brush = new Brush(buffers.getBuffer(EffectSheet.THROUGH_WALLS), event.getCamera());
        for (Ring ring : rings) {
            // It opens towards the eye, so that it is a ring from wherever he looks.
            Vec3 way = event.getCamera().getPosition().subtract(ring.middle()).normalize();
            brush.energyRing(ring.middle(), way, (now - ring.heardAt()) / RING_LASTS_TICKS, RING_FROM, RING_TO, RING_DEEP);
        }
        buffers.endBatch(EffectSheet.THROUGH_WALLS);
    }

    private static void onFog(ViewportEvent.RenderFog event) {
        if (!isBlind()) {
            return;
        }
        float sees = SorceryConfig.VOWS.blindSightSees.get().floatValue();
        if (event.getFarPlaneDistance() > sees * HAZE_IS_WHOLE) {
            event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), sees));
            event.setFarPlaneDistance(sees * HAZE_IS_WHOLE);
            // NeoForge takes the two distances only from an event that is cancelled.
            event.setCanceled(true);
        }
    }

    /** Violet, as bright as the haze of the hour would be. */
    private static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (isBlind()) {
            float bright = 0.12F + 0.45F * Math.max(event.getRed(), Math.max(event.getGreen(), event.getBlue()));
            event.setRed(0.62F * bright);
            event.setGreen(0.32F * bright);
            event.setBlue(bright);
        }
    }
}
