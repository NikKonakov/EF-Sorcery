package com.sorcery.epicfightsorcery.progress.tree;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Another way a skill of the tree can work. It costs no point: whoever has the node switches one of its variations on in place of the
 * skill's usual way, and at most one ({@link SkillTree}). Like a node, a variation without code is shown and cannot be chosen.
 * <p>
 * The id is what a save holds, so a constant is never renamed.
 */
public enum SkillVariation {
    CRUSHING_TOUCH(SkillNode.PIERCE),
    PHANTOM_REACH(SkillNode.PIERCE),
    SNAP_BOLT(SkillNode.CURSED_BOLT),
    BINDING_CHAINS(SkillNode.CURSED_BOLT),
    TETHER_PULL(SkillNode.CURSED_BOLT),
    SHRAPNEL_KICK(SkillNode.RUBBLE),
    RAISED_SLAB(SkillNode.RUBBLE),
    PHANTOM_WALL(SkillNode.REBOUND),
    WALL_CRUSH(SkillNode.REBOUND),
    STORED_PULSE(SkillNode.THORNS),
    SHOCK_SLOW(SkillNode.THORNS),
    BLAST_ESCAPE(SkillNode.BREAK_FREE),
    PHANTOM_SLIP(SkillNode.BREAK_FREE),
    ARROW_CATCH(SkillNode.RICOCHET),
    SCATTER(SkillNode.RICOCHET),
    /** The only one with code so far: {@code energy/skills/Redirect}. */
    REDIRECT(SkillNode.RICOCHET, true),
    IMPLOSION(SkillNode.OUTBURST),
    INSTANT_PULSE(SkillNode.OUTBURST),
    MEND_SURGE(SkillNode.CURSED_MEND),
    MEND_LINGERING(SkillNode.CURSED_MEND),
    MEND_ALLY(SkillNode.CURSED_MEND),
    ANY_BLOOD_PAYS(SkillNode.BORROWED_TIME),
    DEBTORS_FURY(SkillNode.BORROWED_TIME);

    private final SkillNode node;
    private final boolean built;

    SkillVariation(SkillNode node) {
        this(node, false);
    }

    SkillVariation(SkillNode node, boolean built) {
        this.node = node;
        this.built = built;
    }

    /** The lower-case name: in saves, on the wire and in texts, {@code tree.epicfight_sorcery.variation.<id>}. */
    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public static Optional<SkillVariation> byId(String id) {
        return Arrays.stream(values()).filter(variation -> variation.id().equals(id)).findFirst();
    }

    public SkillNode node() {
        return this.node;
    }

    public boolean isBuilt() {
        return this.built;
    }
}
