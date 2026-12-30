package com.sorcery.epicfightsorcery.progress.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The list of nodes says itself which have code. This compares it with the skills, so a new skill cannot be forgotten in the tree or the other way round. */
class SkillNodeTest {
    @Test
    void aNodeIsBuiltWhenASkillAsksForIt() {
        for (SkillNode node : SkillNode.values()) {
            assertEquals(node.isBuilt(), EnergySkill.of(node).isPresent(), node.id());
            assertEquals(node, SkillNode.byId(node.id()).orElseThrow());
        }
    }

    @Test
    void anIdIsThereOnce() {
        assertEquals(SkillNode.values().length, Arrays.stream(SkillNode.values()).map(SkillNode::id).collect(Collectors.toSet()).size());
        assertEquals(SkillVariation.values().length, Arrays.stream(SkillVariation.values()).map(SkillVariation::id).collect(Collectors.toSet()).size());
    }

    /** What a node needs lies in the same branch and not deeper, or nobody could buy the two in order. */
    @Test
    void whatANodeNeedsCanBeBoughtBefore() {
        for (SkillNode node : SkillNode.values()) {
            node.needs().ifPresent(needed -> assertTrue(needed.branch() == node.branch() && needed.tier() < node.tier() && needed.needs().isEmpty(), node.id()));
        }
    }
}
