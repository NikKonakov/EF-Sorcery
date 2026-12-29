package com.sorcery.epicfightsorcery.progress.tree;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Every node of the skill tree: one skill of cursed energy that costs one point of the well. The list is the matrix of
 * {@code docs/topics/pages/progression.md}, section 3. What a node opens stands in {@code energy/skills/EnergySkill}, which names
 * its node; this class knows only the shape of the tree, so that its rules ({@link PointWell}) can be tested without the game.
 * <p>
 * A node whose skill has no code yet is in the list too, so that a player sees what will come, but it cannot be bought: a point
 * spent on it would do nothing. Whoever builds that skill makes its node {@code BUILT}; {@code SkillNodeTest} compares the two.
 * <p>
 * The id is what a save holds, so a constant is never renamed.
 */
public enum SkillNode {
    // Attack
    PIERCE(TreeBranch.ATTACK, 1, State.BUILT),
    JUMP_AT_ENEMY(TreeBranch.ATTACK, 2, State.BUILT),
    LIVING_BOMB(TreeBranch.ATTACK, 2, State.PLANNED),
    CURSED_BOLT(TreeBranch.ATTACK, 3, State.PLANNED),
    RUBBLE(TreeBranch.ATTACK, 3, State.BUILT),
    HEAVY_GROUND(TreeBranch.ATTACK, 3, State.PLANNED),
    RUBBLE_CHUNK(TreeBranch.ATTACK, 4, State.BUILT, RUBBLE),
    SKY_HANG(TreeBranch.ATTACK, 4, State.PLANNED),
    REBOUND(TreeBranch.ATTACK, 5, State.BUILT),
    // Defense
    THORNS(TreeBranch.DEFENSE, 1, State.BUILT),
    BREAK_FREE(TreeBranch.DEFENSE, 1, State.BUILT),
    RICOCHET(TreeBranch.DEFENSE, 2, State.BUILT),
    CURSED_SHROUD(TreeBranch.DEFENSE, 2, State.PLANNED),
    CURSED_PRESENCE(TreeBranch.DEFENSE, 2, State.PLANNED),
    OUTBURST(TreeBranch.DEFENSE, 3, State.BUILT),
    WARDING_RING(TreeBranch.DEFENSE, 3, State.PLANNED),
    AFTERIMAGE_FEINT(TreeBranch.DEFENSE, 3, State.PLANNED),
    CURSED_MEND(TreeBranch.DEFENSE, 4, State.PLANNED),
    BORROWED_TIME(TreeBranch.DEFENSE, 5, State.BUILT),
    // Mobility
    CURSED_SPRINT(TreeBranch.MOBILITY, 1, State.BUILT),
    CURSED_SENSE(TreeBranch.MOBILITY, 1, State.PLANNED),
    CURSED_DASH_FORWARD(TreeBranch.MOBILITY, 2, State.BUILT),
    SURFACE_STRIDE(TreeBranch.MOBILITY, 2, State.PLANNED),
    WALL_VAULT(TreeBranch.MOBILITY, 2, State.PLANNED),
    CURSED_SIDE_DODGES(TreeBranch.MOBILITY, 3, State.BUILT),
    AIR_PUSHES(TreeBranch.MOBILITY, 3, State.BUILT),
    ENERGY_SURGE(TreeBranch.MOBILITY, 3, State.PLANNED),
    AIR_MASTER(TreeBranch.MOBILITY, 4, State.PLANNED, AIR_PUSHES),
    RISK_VOW(TreeBranch.MOBILITY, 4, State.PLANNED);

    /** Is there a skill behind the node already? */
    private enum State { BUILT, PLANNED }

    /** The highest tier of the tree: one for each step of the style ladder. */
    public static final int TIERS = 5;

    private final TreeBranch branch;
    private final int tier;
    private final State state;
    /** The node this one is a stronger form of; null for nearly all. */
    private final SkillNode needs;

    SkillNode(TreeBranch branch, int tier, State state) {
        this(branch, tier, state, null);
    }

    SkillNode(TreeBranch branch, int tier, State state, SkillNode needs) {
        this.branch = branch;
        this.tier = tier;
        this.state = state;
        this.needs = needs;
    }

    /** The lower-case name: in saves, on the wire and in texts, {@code tree.epicfight_sorcery.node.<id>}. */
    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    public static Optional<SkillNode> byId(String id) {
        return Arrays.stream(values()).filter(node -> node.id().equals(id)).findFirst();
    }

    public TreeBranch branch() {
        return this.branch;
    }

    /** 1 to {@link #TIERS}: the step of the style ladder from which it can be bought. */
    public int tier() {
        return this.tier;
    }

    /** False for a skill that has no code yet. Such a node is shown and cannot be bought. */
    public boolean isBuilt() {
        return this.state == State.BUILT;
    }

    /** The node that has to be there first, because this one makes it stronger. */
    public Optional<SkillNode> needs() {
        return Optional.ofNullable(this.needs);
    }

    /** The nodes of one tier in one branch, in their order: one cell of the page. */
    public static List<SkillNode> of(TreeBranch branch, int tier) {
        return Arrays.stream(values()).filter(node -> node.branch == branch && node.tier == tier).toList();
    }

    /** The other ways this skill can work, one of which a player can switch on. Empty for a skill with one way only. */
    public List<SkillVariation> variations() {
        return Arrays.stream(SkillVariation.values()).filter(variation -> variation.node() == this).toList();
    }
}
