package com.sorcery.epicfightsorcery;

import com.sorcery.epicfightsorcery.book.SorceryBook;
import com.sorcery.epicfightsorcery.cemoves.BareHandGuard;
import com.sorcery.epicfightsorcery.cemoves.CeGuard;
import com.sorcery.epicfightsorcery.cemoves.GuardDebug;
import com.sorcery.epicfightsorcery.cemoves.SorcererGuardSkill;
import com.sorcery.epicfightsorcery.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.fist.SorcererFist;
import com.sorcery.epicfightsorcery.stance.StanceSync;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.registry.SorceryFightingStyles;
import com.sorcery.epicfightsorcery.registry.SorceryItemPresets;
import com.sorcery.epicfightsorcery.registry.SorceryMovesets;
import com.sorcery.epicfightsorcery.testui.TestUi;
import com.sorcery.epicfightsorcery.world.SorceryWorld;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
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

        // Milestone M1: saved player data, its sync, the config file and the /sorcery command.
        // Keep this first: the book and the world code below read and change the player data.
        SorceryPlayerDataSetup.init(modEventBus, modContainer);

        // Milestone M2: fight rules and cursed energy.
        SorceryFightSetup.init();

        // The test UI (the author's request of Dec 21): debug mode and the panel with the mod's values.
        // It only reads; no rule of the mod depends on it.
        TestUi.init();

        // Divergent Fist animations, moveset and weapon preset.
        modEventBus.addListener(SorceryAnimations::registerAnimations);
        SorceryMovesets.REGISTRY.register(modEventBus);
        SorceryItemPresets.REGISTRY.register(modEventBus);

        // Milestone M3, step 3.1: a Sorcerer's empty main hand uses the Divergent Fist moveset.
        // The swap itself is the mixin mixin/LivingEntityPatchMixin; this is its helper.
        SorcererFist.init();
        // The bare-hand fighting styles (the author's request of Dec 20): one moveset and preset per
        // style, and the three numbers a style changes.
        SorceryFightingStyles.MOVESETS.register(modEventBus);
        SorceryFightingStyles.PRESETS.register(modEventBus);
        FightingStyleEffects.init();

        // Milestone M5: Cursed Relic, Cursed mobs and the awakening.
        SorceryWorld.init(modEventBus);

        // Milestone M7: the Sorcery book's two packets and the server-side path choice.
        SorceryBook.init(modEventBus);

        // Milestone M6: CE Guard (step 6.1), the Focus pays the stamina of an Epic Fight block.
        CeGuard.init();
        // PLACEHOLDER until the Divergent Fist moveset has its own guard clips: a Sorcerer can
        // hold Epic Fight's guard with bare hands or a plain item, shown with Epic Fight's greatsword guard clips.
        BareHandGuard.init();
        // A Sorcerer is given Epic Fight's Guard skill when the guard slot is empty.
        SorcererGuardSkill.init();
        // Test help: /sorcery debug guard switches on chat lines for guards, blocks and payments.
        GuardDebug.init();
        // STAND-IN: clients are told who is taking the battle-mode stance of M2, so they can draw the pose.
        StanceSync.init(modEventBus);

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
