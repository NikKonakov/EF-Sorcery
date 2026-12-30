package com.sorcery.epicfightsorcery.progress.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.Vows;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A player's choice in the tree: what it holds, and that it comes back out of a save. */
class SkillTreeTest {

    @Test
    void aNodeHasAtMostOneVariationAndNoneWithoutIt() {
        SkillTree tree = SkillTree.of(SkillNode.RICOCHET).with(SkillVariation.SCATTER).with(SkillVariation.REDIRECT);
        assertEquals(Optional.of(SkillVariation.REDIRECT), tree.variationOf(SkillNode.RICOCHET));
        assertEquals(1, tree.variations().size());
        assertEquals(Optional.empty(), tree.plain(SkillNode.RICOCHET).variationOf(SkillNode.RICOCHET));
        assertTrue(tree.without(SkillNode.RICOCHET).variations().isEmpty());
        assertTrue(SkillTree.EMPTY.with(SkillVariation.REDIRECT).variations().isEmpty());
        SkillTree both = new SkillTree(Set.of(SkillNode.RICOCHET), Set.of(SkillVariation.SCATTER, SkillVariation.REDIRECT), Vows.NONE, false);
        assertEquals(1, both.variations().size());
    }

    @Test
    void itComesBackOutOfASave() {
        SkillTree tree = new SkillTree(Set.of(SkillNode.RICOCHET, SkillNode.PIERCE), Set.of(SkillVariation.REDIRECT), new Vows(Set.of(AncientVow.STILL_CORE, AncientVow.WEIGHTLESSNESS), Optional.of(AncientVow.STILL_CORE)), true);
        assertEquals(tree, SkillTree.CODEC.parse(JsonOps.INSTANCE, SkillTree.CODEC.encodeStart(JsonOps.INSTANCE, tree).getOrThrow()).getOrThrow());
        assertEquals(SkillTree.EMPTY, SkillTree.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
    }

    @Test
    void anUnknownNodeCostsNothingElse() {
        assertEquals(SkillTree.of(SkillNode.PIERCE),
            SkillTree.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"nodes\": [\"pierce\", \"of_another_version\"]}")).getOrThrow());
    }

    @Test
    void theTreeHasTheShapeOfItsPage() {
        for (SkillNode node : SkillNode.values()) {
            assertTrue(node.tier() >= 1 && node.tier() <= SkillNode.TIERS, node.name());
            assertEquals(Optional.of(node), SkillNode.byId(node.id()));
            // Or a skill would have to be bought before the one it makes stronger.
            assertTrue(node.needs().filter(first -> first.tier() >= node.tier() || first.branch() != node.branch()).isEmpty(), node.name());
        }
        for (TreeBranch branch : TreeBranch.values()) {
            long below = Arrays.stream(SkillNode.values()).filter(node -> node.branch() == branch && node.isBuilt() && node.tier() < PointWell.DEEP_FROM).count();
            assertTrue(below >= 2, branch + ": nobody could reach its deeper tiers");
            for (int tier = 1; tier <= SkillNode.TIERS; tier++) {
                assertTrue(SkillNode.of(branch, tier).size() <= 3, branch + ", tier " + tier + ": the page has room for three");
            }
        }
        assertEquals(List.of(SkillVariation.ARROW_CATCH, SkillVariation.SCATTER, SkillVariation.REDIRECT), SkillNode.RICOCHET.variations());
    }
}
