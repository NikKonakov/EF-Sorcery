package com.sorcery.epicfightsorcery.progress.tree;

import com.sorcery.epicfightsorcery.combat.cooldown.Cooldown;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.SkillTrials;
import com.sorcery.epicfightsorcery.progress.tree.network.ConfirmTreePayload;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The one door through which a player changes his skill tree. The page of the book is a free draft and only asks {@link #answer}; when he
 * confirms, the server asks the same question again, takes the levels of experience and stores the choice. What it costs and what is
 * allowed is worked out in {@link PointWell}; here are the conditions that need a living player.
 */
public final class SkillTreeChanges {
    private SkillTreeChanges() {}

    /** What stands in the way of a draft. */
    public enum Answer {
        OK,
        /** The draft is what he has. */
        NOTHING_NEW,
        NO_SORCERER,
        /** Nobody changes his skills in the middle of a fight. */
        IN_A_FIGHT,
        /** A skill he gives up still rests: another one in its place would be a way around its cooldown. */
        STILL_RESTING,
        /** It breaks a rule of {@link PointWell}. The page cannot make such a draft, but a client can send one. */
        NOT_ALLOWED,
        TOO_FEW_LEVELS
    }

    /** Call once from the mod's set-up. */
    public static void register() {
        TestPanelSources.register((player, panel) -> {
            if (!SorceryPlayers.isSorcerer(player)) {
                return;
            }
            SkillTree tree = SorceryPlayers.skillTree(player);
            panel.section("Skill tree")
                .row("Points", tree.nodes().size() + " of " + PointWell.points(stepOf(player), SorceryConfig.TREE.tuning()) + " used")
                .row("Skills", words(tree.nodeIds()))
                .row("Variations", words(tree.variationIds()))
                .row("Ancient Vow", tree.vow().isEmpty() ? "none" : tree.vow())
                .row("Next reshuffle", tree.firstReshuffleUsed() ? SorceryConfig.TREE.levelsPerPoint.get() + " levels a point" : "free");
        });
    }

    private static String words(List<String> ids) {
        return ids.isEmpty() ? "none" : String.join(", ", ids).replace('_', ' ');
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToServer(ConfirmTreePayload.TYPE, ConfirmTreePayload.STREAM_CODEC, SkillTreeChanges::onConfirm);
    }

    private static void onConfirm(ConfirmTreePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.isAlive()) {
            confirm(player, payload.draft());
        }
    }

    /** Both sides, on a client only for its own player. May he have this choice now? */
    public static Answer answer(Player player, SkillTree wanted) {
        SkillTree before = SorceryPlayers.skillTree(player);
        PointWell.Change change = PointWell.change(before, wanted, SorceryConfig.TREE.tuning());
        if (change.isNothing()) {
            return Answer.NOTHING_NEW;
        }
        if (!SorceryPlayers.isSorcerer(player)) {
            return Answer.NO_SORCERER;
        }
        if (!isAllowed(player, before, wanted)) {
            return Answer.NOT_ALLOWED;
        }
        if (isInAFight(player)) {
            return Answer.IN_A_FIGHT;
        }
        if (change.removed().stream().anyMatch(node -> isResting(player, node))) {
            return Answer.STILL_RESTING;
        }
        return player.getAbilities().instabuild || player.experienceLevel >= change.levels() ? Answer.OK : Answer.TOO_FEW_LEVELS;
    }

    private static boolean isAllowed(Player player, SkillTree before, SkillTree wanted) {
        return PointWell.isAllowed(before, wanted, stepOf(player), SorceryConfig.TREE.tuning(), EnergySkill::isInUse, EnergySkill::isInUse);
    }

    /** Both sides: the step is part of what everybody who sees a player is told. */
    public static StyleStep stepOf(Player player) {
        return SorceryPlayers.view(player).styleStep();
    }

    private static boolean isInAFight(Player player) {
        return player instanceof ServerPlayer serverPlayer ? CombatTracker.isInCombat(serverPlayer) : SorceryPlayers.view(player).own().filter(SorceryView.Own::inCombat).isPresent();
    }

    /** Server, for testing. Has he every skill there is code for? */
    public static boolean hasTheWhole(ServerPlayer player) {
        return SorceryPlayers.skillTree(player).nodes().containsAll(SkillTree.whole().nodes());
    }

    /** Server, for testing. Gives him every skill whatever his step, or takes all of them away, and then his first reshuffle is free again. */
    public static void turnTheWhole(ServerPlayer player) {
        SorceryPlayers.get(player).setSkillTree(hasTheWhole(player) ? SkillTree.EMPTY : SkillTree.whole());
        for (EnergySkill skill : EnergySkill.values()) {
            SkillTrials.forget(player, skill);
        }
    }

    private static boolean isResting(Player player, SkillNode node) {
        return EnergySkill.of(node).flatMap(Cooldown::of).filter(rest -> !rest.isReady(player)).isPresent();
    }

    /**
     * Server. Takes the draft if it may be, with its price, and says what came of it. Of the draft only the nodes and the variations count:
     * the vow and the mark of the free reshuffle stay what the server knows.
     */
    public static Answer confirm(ServerPlayer player, SkillTree draft) {
        SkillTree before = SorceryPlayers.skillTree(player);
        SkillTree wanted = new SkillTree(draft.nodes(), draft.variations(), before.vow(), before.firstReshuffleUsed());
        Answer answer = answer(player, wanted);
        if (answer != Answer.OK) {
            return answer; // Nothing changes, so the client keeps showing what the server last sent.
        }
        PointWell.Change change = PointWell.change(before, wanted, SorceryConfig.TREE.tuning());
        if (change.levels() > 0 && !player.getAbilities().instabuild) {
            player.giveExperienceLevels(-change.levels());
        }
        SorceryPlayers.get(player).setSkillTree(wanted.withFirstReshuffleUsed(before.firstReshuffleUsed() || change.isReshuffle()));
        EnumSet<SkillNode> decided = EnumSet.noneOf(SkillNode.class);
        decided.addAll(change.removed());
        decided.addAll(change.added());
        decided.stream().map(EnergySkill::of).flatMap(Optional::stream).forEach(skill -> SkillTrials.forget(player, skill));
        Arrays.stream(SkillVariation.values()).filter(variation -> before.has(variation) != wanted.has(variation))
            .map(EnergySkill::of).flatMap(Optional::stream).forEach(skill -> SkillTrials.forget(player, skill));
        return answer;
    }
}
