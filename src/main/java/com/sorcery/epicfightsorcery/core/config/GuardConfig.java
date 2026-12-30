package com.sorcery.epicfightsorcery.core.config;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * A Sorcerer's guard and parry, the skills closed to him, and his slot beside the hotbar. Sections {@code guard}, {@code skills} and
 * {@code hotbar}.
 * Read a value as {@code SorceryConfig.GUARD.name.get()}, only while a world is running.
 */
public final class GuardConfig {
    // The parry in the first moment of the block.
    public final ModConfigSpec.DoubleValue parryWindowSeconds;
    public final ModConfigSpec.DoubleValue parryRestSeconds;
    public final ModConfigSpec.DoubleValue parryStunSeconds;
    public final ModConfigSpec.DoubleValue parryStaminaRestore;
    public final ModConfigSpec.DoubleValue parryPushBlocks;
    public final ModConfigSpec.BooleanValue parryChargesFocus;
    // Shots from far.
    public final ModConfigSpec.BooleanValue shotsWavedAside;
    public final ModConfigSpec.BooleanValue shotsParryDodges;
    public final ModConfigSpec.DoubleValue shotsParryWindowSeconds;

    // ---- What a Sorcerer may not use of Epic Fight's skills ----
    public final ModConfigSpec.ConfigValue<List<? extends String>> skillsForbidden;
    public final ModConfigSpec.BooleanValue skillsWeaponSkills;

    // ---- hotbar (not in the design doc) ----
    public final ModConfigSpec.BooleanValue hotbarEmptySlot;
    public final ModConfigSpec.BooleanValue hotbarFistsInBattle;

    // ---- cursed energy pays for the block ----
    public final ModConfigSpec.BooleanValue energyPays;
    public final ModConfigSpec.DoubleValue energyPerStamina;

    // ---- CE track feats ----
    public final ModConfigSpec.DoubleValue featHpFraction;

    GuardConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("CE Guard: a Sorcerer's own block and parry with Epic Fight's guard.").push("guard");
        builder.comment("A hit in the first moment of a Sorcerer's block is parried: it costs nothing and the attacker staggers.").push("parry");
        parryWindowSeconds = file.track(builder
            .comment("Seconds after the guard goes up in which a hit is parried. 0.4 is the window of Epic Fight's Parrying skill.",
                "0 switches the parry off. Playtest value.")
            .defineInRange("windowSeconds", 0.4, 0.0, 5.0));
        parryRestSeconds = file.track(builder
            .comment("Seconds that must pass since the guard button was last pressed before pressing it parries again.",
                "A parry ends the wait. This is what stops tapping the button over and over. Playtest value.")
            .defineInRange("restSeconds", 0.8, 0.0, 60.0));
        parryStunSeconds = file.track(builder
            .comment("Seconds a parried melee attacker staggers. 0 = no stagger. Playtest value: first guess.",
                "With the hits of Dec 23 a first punch after a parry lands about 0.45 to 0.65 s after it in three styles,",
                "and 0.75 to 0.85 s after it in the style Powerhouse: there only a well-timed punch still finds the attacker staggering.")
            .defineInRange("stunSeconds", 0.8, 0.0, 60.0));
        parryPushBlocks = file.track(builder
            .comment("Blocks a parried melee attacker is pushed back, a heavier one than a zombie less far. 0 = no push.",
                "Not when the Punish of bare hands follows by itself (style.punish): that attacker stays in reach. Playtest value: first guess.")
            .defineInRange("pushBlocks", 0.5, 0.0, 20.0));
        parryStaminaRestore = file.track(builder
            .comment("Stamina every parry gives back. 0 = none.")
            .defineInRange("staminaRestore", 2.0, 0.0, 100.0));
        parryChargesFocus = file.track(builder
            .comment("A parry of a real opponent's hit fills the Focus by the piece focus.gain.parry. It takes no cursed energy",
                "and gives none. Until Dec 25 it moved cursed energy from the pool into the Focus. false = it fills nothing.")
            .define("chargesFocus", true));
        builder.pop();
        builder.comment("With the skill key on (mouse button 5 by default), cursed energy pays the stamina a blocked blow costs. Stamina pays only what the energy does not cover.").push("energy");
        energyPays = file.track(builder
            .comment("false = stamina pays for every block.")
            .define("pays", true));
        energyPerStamina = file.track(builder
            .comment("The cursed energy that pays for one point of stamina. A plain blow costs about 2 stamina to block, so with 6.5 it takes 13.",
                "The profile multiplies it like the price of a skill (economy.skillPriceFactor).")
            .defineInRange("pointsPerStamina", 6.5, 0.05, 1000.0));
        builder.pop();
        builder.push("shots");
        shotsWavedAside = file.track(builder
            .comment("With bare hands a block stops arrows, tridents, fireballs and the like too, for stamina like a blow. They fly off to the side.",
                "false = only a parry stops them, and they bounce back or break as in Epic Fight.")
            .define("wavedAside", true));
        shotsParryDodges = file.track(builder
            .comment("Base and Brawler parry such a shot with a dodge aside of their own, for no stamina and without a rest.",
                "false = they stay where they are and wave it aside.")
            .define("parryDodges", true));
        shotsParryWindowSeconds = file.track(builder
            .comment("Seconds after the guard goes up in which a shot that arrives is parried. Shorter than guard.parry.windowSeconds, because an arrow is seen coming.",
                "A shot that the Ricochet sends back has the window of a blow. 0 = shots are only blocked. Playtest value: first guess.")
            .defineInRange("parryWindowSeconds", 0.2, 0.0, 5.0));
        builder.pop();
        builder.push("feat");
        featHpFraction = file.track(builder
            .comment("CE Guard feat: survive, while blocking, a hit worth more than this share of your max health.")
            .defineInRange("hpFraction", 0.5, 0.0, 1.0));
        builder.pop();
        builder.pop();

        builder.comment("Epic Fight skills a Sorcerer cannot use. A Human has them all, and gets back what was equipped before.").push("skills");
        skillsForbidden = file.track(builder
            .comment("Skills a Sorcerer cannot equip, by their ids. The first three get around stamina, which is what limits a Sorcerer's defence.",
                "Emergency Escape dodges out of a stun for nothing: a Sorcerer gets out of a stun with cursed energy only (energySkills.breakFree).",
                "Demolition Leap and Phantom Ascent answer to the jump key, as the cursed jump and the pushes off the air do. Revelation takes the key of the specials.",
                "Meteor Slam is closed with them: a Sorcerer has moves of his own for all four.",
                "Hyper Vitality pays for a weapon's skill that has no charge. A Sorcerer's specials never have one: it would sound and flash at each of them.",
                "Technician gives the stamina of a dodge back, which a Sorcerer gets from a perfect dodge already.",
                "One that was equipped before the Sorcerer path comes back with the Human path. An empty list forbids none.")
            .defineListAllowEmpty("forbidden", List.of("epicfight:forbidden_strength", "epicfight:stamina_pillager", "epicfight:adrenaline_fiend", "epicfight:emergency_escape",
                    "epicfight:demolition_leap", "epicfight:phantom_ascent", "epicfight:revelation", "epicfight:meteor_slam", "epicfight:hypervitality",
                    "epicfight:technician"),
                () -> "epicfight:forbidden_strength", ConfigFile::isResourceLocation));
        skillsWeaponSkills = file.track(builder
            .comment("May a Sorcerer use the special skill of the weapon in the hand? false = no. The weapon's ordinary hits work either way.",
                "Switched on, a weapon that is in the hand already has to be taken into the hand anew.")
            .define("weaponSkills", false));
        builder.pop();

        builder.comment("The hotbar of a Sorcerer.").push("hotbar");
        hotbarEmptySlot = file.track(builder
            .comment("true = a Sorcerer has an empty slot right of the ninth. It never holds an item, so the hands stay bare whatever he picks up.",
                "Reached with the mouse wheel or the key 0. Switch it off if another mod changes the hotbar and the two do not get along.")
            .define("emptySlot", true));
        hotbarFistsInBattle = file.track(builder
            .comment("true = when a Sorcerer enters battle mode, the hand goes to the empty slot by itself, and back when battle mode ends.",
                "Before the step Rhythm it leaves a weapon too. From Rhythm on a weapon stays in the hand, an axe as well; a pickaxe, a shovel and a hoe are tools,",
                "unless Epic Fight's settings list them as combat items.",
                "Needs emptySlot.")
            .define("fistsInBattle", true));
        builder.pop();
    }
}
