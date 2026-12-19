package com.sorcery.epicfightsorcery;

import com.sorcery.epicfightsorcery.command.SorceryCommand;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryDataEvents;
import com.sorcery.epicfightsorcery.network.SorceryPayloads;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryItemPresets;
import com.sorcery.epicfightsorcery.registry.SorceryMovesets;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.skill.SkillCategory;
import yesman.epicfight.skill.SkillSlot;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * Entry point of the Epic Fight: Sorcery addon.
 * <p>
 * Epic Fight is declared as a required, "AFTER"-ordered dependency in
 * neoforge.mods.toml, so by the time this constructor runs its classes
 * are already on the classpath and safe to reference directly.
 */
@Mod(EpicFightSorcery.MOD_ID)
public class EpicFightSorcery {

    public static final String MOD_ID = "epicfight_sorcery";

    public EpicFightSorcery(IEventBus modEventBus, ModContainer modContainer) {
        // Register any custom Epic Fight extensible enums (skill slots,
        // living motions, factions, ...) as soon as possible.
        // Epic Fight keeps one enum class per mod id in each manager; a second registerEnumCls
        // call with the same mod id replaces the first. So all slots stay in SorcerySkillSlots.
        SkillCategory.ENUM_MANAGER.registerEnumCls(MOD_ID, SorcerySkillCategories.class);
        SkillSlot.ENUM_MANAGER.registerEnumCls(MOD_ID, SorcerySkillSlots.class);

        // Player data (roadmap M1): the saved store, its packet, the config file, the events
        // that keep it correct, and the /sorcery command.
        SorceryAttachments.REGISTRY.register(modEventBus);
        modEventBus.addListener(SorceryPayloads::register);
        modContainer.registerConfig(ModConfig.Type.SERVER, SorceryConfig.SPEC);
        SorceryDataEvents.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(SorceryCommand::register);

        // Divergent Fist animations, moveset and weapon preset.
        modEventBus.addListener(SorceryAnimations::registerAnimations);
        SorceryMovesets.REGISTRY.register(modEventBus);
        SorceryItemPresets.REGISTRY.register(modEventBus);

        // TODO: register entity patches (EntityPatchRegistryEvent) and skills
        // on modEventBus as the addon grows. See
        // docs/universal_docs/Starting.en.md in the Epic Fight repository for
        // the exact event hooks.

        //Training Material 1.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(EpicFightSorcery::OnLivingEntityDamaged);
    }

    private static void OnLivingEntityDamaged(DealDamageEvent.Post post) {
        if (post.getEntityPatch().getOriginal() instanceof ServerPlayer p) {
            p.sendSystemMessage(Component.literal("Dealt " + post.getModifiedDamage() + " damage to " + post.getTarget().getName().getString()));
            p.serverLevel().sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1, p.getZ(), 10, 0.5, 0.5, 0.5, 0.1);
        }
    }



}
