package com.sorcery.epicfightsorcery;

import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.SorcererFist;
import com.sorcery.epicfightsorcery.combat.guard.BareHandGuard;
import com.sorcery.epicfightsorcery.combat.guard.CeGuard;
import com.sorcery.epicfightsorcery.combat.guard.GuardDebug;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.rules.Stamina;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.dev.testui.TestUi;
import com.sorcery.epicfightsorcery.effects.sound.CrowdSound;
import com.sorcery.epicfightsorcery.effects.sound.LaterSound;
import com.sorcery.epicfightsorcery.progress.book.SorceryBook;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorceryFightingStyles;
import com.sorcery.epicfightsorcery.registry.SorceryItemPresets;
import com.sorcery.epicfightsorcery.registry.SorceryLivingMotions;
import com.sorcery.epicfightsorcery.registry.SorceryMovesets;
import com.sorcery.epicfightsorcery.registry.SorceryParticles;
import com.sorcery.epicfightsorcery.registry.SorcerySkillCategories;
import com.sorcery.epicfightsorcery.registry.SorcerySkillSlots;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.world.spawn.SorceryWorld;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.skill.SkillCategory;
import yesman.epicfight.skill.SkillSlot;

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
        // The same holds for the living motions in SorceryLivingMotions.
        SkillCategory.ENUM_MANAGER.registerEnumCls(MOD_ID, SorcerySkillCategories.class);
        SkillSlot.ENUM_MANAGER.registerEnumCls(MOD_ID, SorcerySkillSlots.class);
        LivingMotion.ENUM_MANAGER.registerEnumCls(MOD_ID, SorceryLivingMotions.class);

        // Milestone M1: saved player data, its sync, the config file and the /sorcery command.
        // Keep this first: the book and the world code below read and change the player data.
        SorceryPlayerDataSetup.init(modEventBus, modContainer);

        // Milestone M2: fight rules and cursed energy.
        SorceryFightSetup.init();

        // The test UI: debug mode and the panel with the mod's values.
        // It only reads; no rule of the mod depends on it.
        TestUi.init();

        // What a blow asks Epic Fight to show. Before the clips, which name it.
        SorceryParticles.REGISTRY.register(modEventBus);

        // The mod's own sounds. Before the clips, which name them.
        SorcerySounds.REGISTRY.register(modEventBus);

        // What hangs on somebody for a time: the mark of a Black Flash.
        SorceryEffects.REGISTRY.register(modEventBus);

        // Divergent Fist animations, moveset and weapon preset.
        modEventBus.addListener(SorceryAnimations::registerAnimations);
        SorceryMovesets.REGISTRY.register(modEventBus);
        SorceryItemPresets.REGISTRY.register(modEventBus);

        // Milestone M3, step 3.1: a Sorcerer's empty main hand uses the Divergent Fist moveset.
        // The swap itself is the mixin mixin/LivingEntityPatchMixin; this is its helper.
        SorcererFist.init();
        // The bare-hand fighting styles: one moveset and preset per
        // style, and the three numbers a style changes.
        SorceryFightingStyles.MOVESETS.register(modEventBus);
        SorceryFightingStyles.PRESETS.register(modEventBus);
        FightingStyleEffects.init();
        // An enemy is held in a stun while the answer to him runs.
        Stuns.init();
        Stamina.init();
        HoldStun.init();
        // The Powerhouse's last ground hit cracks the floor.
        HitSplash.init();
        OncePerSwing.init();
        // The special moves of the four styles (build plan block 3): one skill in
        // Epic Fight's slot for a weapon's skill, so on Epic Fight's own key.
        SpecialMoves.init();
        SpecialSlot.init();
        // Hit-stop: a hit holds the picture of both fighters for a
        // moment, longer for a heavier hit. It changes only what is seen, no rule of a fight.
        HitStop.init();
        // A blow that meets several enemies is heard once in full.
        CrowdSound.init();
        LaterSound.init();

        // Milestone M5: Cursed Relic, Cursed mobs and the awakening.
        SorceryWorld.init(modEventBus);

        // Milestone M7: the Sorcery book. Only its row on the test panel; its packets are in SorceryPayloads.
        SorceryBook.init();

        // Milestone M6: CE Guard (step 6.1), cursed energy pays the stamina of an Epic Fight block.
        CeGuard.init();
        // A Sorcerer can hold Epic Fight's guard with bare hands or a plain item. The bare hands show the block of
        // their fighting style, a plain item that of the plain style.
        BareHandGuard.init();
        // Each fighting style defends itself in its own way: block, answer, dash and dodge.
        StyleDefense.init();
        // CE Guard as a skill of its own, with a parry in the first moment of the block. A Sorcerer
        // always has it in Epic Fight's guard slot and cannot swap it; a Human never has it.
        SorcerySkills.REGISTRY.register(modEventBus);
        // A Sorcerer's guard slot and dodge slot hold the mod's own skills. A player who is Human again has
        // the skills from before.
        SorcererSkills.init();
        // Test help: the guard check of /sorcery test guard, and what the test panel and the fight log say about blocks.
        GuardDebug.init();
    }
}
