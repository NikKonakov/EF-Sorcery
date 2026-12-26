package com.sorcery.epicfightsorcery;

import com.sorcery.epicfightsorcery.book.SorceryBook;
import com.sorcery.epicfightsorcery.cemoves.BareHandGuard;
import com.sorcery.epicfightsorcery.cemoves.CeGuard;
import com.sorcery.epicfightsorcery.cemoves.GuardDebug;
import com.sorcery.epicfightsorcery.cemoves.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.combat.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.defense.StyleDefense;
import com.sorcery.epicfightsorcery.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.fist.HitSplash;
import com.sorcery.epicfightsorcery.fist.SorcererFist;
import com.sorcery.epicfightsorcery.hitstop.HitStop;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.registry.SorceryFightingStyles;
import com.sorcery.epicfightsorcery.registry.SorceryItemPresets;
import com.sorcery.epicfightsorcery.registry.SorceryLivingMotions;
import com.sorcery.epicfightsorcery.registry.SorceryMovesets;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.sound.CrowdSound;
import com.sorcery.epicfightsorcery.sound.LaterSound;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialSlot;
import com.sorcery.epicfightsorcery.testui.TestUi;
import com.sorcery.epicfightsorcery.world.SorceryWorld;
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

        // The test UI (the author's request of Dec 21): debug mode and the panel with the mod's values.
        // It only reads; no rule of the mod depends on it.
        TestUi.init();

        // The mod's own sounds (the author's picks of Dec 25). Before the clips, which name them.
        SorcerySounds.REGISTRY.register(modEventBus);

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
        // An enemy is held in a stun while the answer to him runs (the author's request of Dec 24).
        Stuns.init();
        HoldStun.init();
        // Todo's last ground hit cracks the floor (the author's wish of Dec 24).
        HitSplash.init();
        OncePerSwing.init();
        // The special moves of the four styles (build plan block 3): one skill in
        // Epic Fight's slot for a weapon's skill, so on Epic Fight's own key.
        SpecialMoves.init();
        SpecialSlot.init();
        // Hit-stop (the author's request of Dec 23): a hit holds the picture of both fighters for a
        // moment, longer for a heavier hit. It changes only what is seen, no rule of a fight.
        HitStop.init();
        // A blow that meets several enemies is heard once in full (the author's yes of Dec 26).
        CrowdSound.init();
        LaterSound.init();

        // Milestone M5: Cursed Relic, Cursed mobs and the awakening.
        SorceryWorld.init(modEventBus);

        // Milestone M7: the Sorcery book. Only its row on the test panel; its packets are in SorceryPayloads.
        SorceryBook.init();

        // Milestone M6: CE Guard (step 6.1), the Focus pays the stamina of an Epic Fight block.
        CeGuard.init();
        // A Sorcerer can hold Epic Fight's guard with bare hands or a plain item. The bare hands show the block of
        // their fighting style, a plain item that of the plain style.
        BareHandGuard.init();
        // Each fighting style defends itself in its own way: block, answer, dash and dodge (the author's pick of Dec 24).
        StyleDefense.init();
        // CE Guard as a skill of its own, with a parry in the first moment of the block. A Sorcerer
        // always has it in Epic Fight's guard slot and cannot swap it; a Human never has it.
        SorcerySkills.REGISTRY.register(modEventBus);
        // A Sorcerer's guard slot and dodge slot hold the mod's own skills. A player who is Human again has
        // the skills from before.
        SorcererSkills.init();
        // Test help: the guard check of /sorcery test guard, and what the test panel and the fight log say about blocks.
        GuardDebug.init();

        // TODO: register entity patches (EntityPatchRegistryEvent)
        // on modEventBus as the addon grows. See
        // docs/universal_docs/Starting.en.md in the Epic Fight repository for
        // the exact event hooks.
    }
}
