package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HuskRenderer;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.registry.RegisterPatchedRenderersEvent;
import yesman.epicfight.api.client.model.Meshes;
import yesman.epicfight.client.renderer.patched.entity.PHumanoidRenderer;
import yesman.epicfight.client.renderer.patched.entity.PSpiderRenderer;

/**
 * Client-only entry point that tells the game how to draw the Cursed mobs.
 * <p>
 * {@code dist = Dist.CLIENT} makes NeoForge load this class on a game client
 * only. A dedicated server never loads it, which matters because the
 * renderer classes used here do not exist on a server.
 * <p>
 * Every Cursed mob needs two renderers: the vanilla one, and Epic Fight's
 * "patched" one that draws the mob with Epic Fight's animated model. Both
 * reuse the look of the vanilla mob; the curse on it is drawn by {@code client/fx/CursedLook}.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public class CursedMobsClient {

    public CursedMobsClient(IEventBus modEventBus) {
        modEventBus.addListener(CursedMobsClient::registerVanillaRenderers);
        // Epic Fight's own event system, not NeoForge's. It fires while Epic
        // Fight builds its renderers, after the vanilla ones exist.
        EpicFightClientEventHooks.Registry.ADD_PATCHED_ENTITY.registerEvent(CursedMobsClient::registerPatchedRenderers);
    }

    private static void registerVanillaRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SorceryEntities.CURSED_ZOMBIE.get(), ZombieRenderer::new);
        event.registerEntityRenderer(SorceryEntities.CURSED_HUSK.get(), HuskRenderer::new);
        event.registerEntityRenderer(SorceryEntities.CURSED_SKELETON.get(), SkeletonRenderer::new);
        event.registerEntityRenderer(SorceryEntities.CURSED_SPIDER.get(), SpiderRenderer::new);
    }

    private static void registerPatchedRenderers(RegisterPatchedRenderersEvent.AddEntity event) {
        EntityRendererProvider.Context context = event.getContext();

        // The same lines Epic Fight uses for the vanilla mobs (RenderEngine).
        // initLayerLast copies the vanilla renderer's layers, such as armor.
        event.addPatchedEntityRenderer(SorceryEntities.CURSED_ZOMBIE.get(), entityType ->
                new PHumanoidRenderer<>(Meshes.BIPED_OLD_TEX, context, entityType).initLayerLast(context, entityType));
        event.addPatchedEntityRenderer(SorceryEntities.CURSED_HUSK.get(), entityType ->
                new PHumanoidRenderer<>(Meshes.BIPED_OLD_TEX, context, entityType).initLayerLast(context, entityType));
        event.addPatchedEntityRenderer(SorceryEntities.CURSED_SKELETON.get(), entityType ->
                new PHumanoidRenderer<>(Meshes.SKELETON, context, entityType).initLayerLast(context, entityType));
        event.addPatchedEntityRenderer(SorceryEntities.CURSED_SPIDER.get(), entityType ->
                new PSpiderRenderer(context, entityType).initLayerLast(context, entityType));
    }
}
