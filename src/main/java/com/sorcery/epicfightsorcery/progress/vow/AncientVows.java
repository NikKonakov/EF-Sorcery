package com.sorcery.epicfightsorcery.progress.vow;

import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.progress.tree.SkillTree;
import com.sorcery.epicfightsorcery.progress.vow.network.ChooseVowPayload;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The one door to the Ancient Vows of a living player: whether he keeps one, how he finds one, and how he puts another into his slot. A vow has no moment of its
 * own. Whoever works out a number asks the class of the vow in {@code energy/vow/} for its factor, and that class asks {@link #keeps} here.
 */
public final class AncientVows {
    private AncientVows() {}

    /** What stands in the way of another vow in the slot. */
    public enum Answer {
        OK,
        /** It is the one he keeps. */
        NOTHING_NEW,
        NO_SORCERER,
        NOT_FOUND,
        /** Whoever runs the server has switched it off. */
        SWITCHED_OFF,
        IN_A_FIGHT,
        TOO_FEW_LEVELS
    }

    /** Call once from the mod's set-up. */
    public static void register() {
        VowDeeds.register();
        TestPanelSources.register((player, panel) -> {
            Vows vows = of(player);
            if (!vows.found().isEmpty()) {
                panel.section("Ancient Vows")
                    .row("Found", String.join(", ", vows.foundIds()).replace('_', ' '))
                    .row("Kept", vows.kept().map(vow -> vow.id().replace('_', ' ') + (keeps(player, vow) ? "" : " (switched off)")).orElse("none"));
            }
        });
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToServer(ChooseVowPayload.TYPE, ChooseVowPayload.STREAM_CODEC, AncientVows::onChoice);
    }

    private static void onChoice(ChooseVowPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player && player.isAlive()) {
            choose(player, payload.vow());
        }
    }

    /** Both sides, on a client only for its own player. */
    public static Vows of(Player player) {
        return SorceryPlayers.skillTree(player).vows();
    }

    /** Both sides, on a client only for its own player. Does this vow count for him now? */
    public static boolean keeps(Player player, AncientVow vow) {
        return SorceryPlayers.isSorcerer(player) && of(player).keeps(vow) && SorceryConfig.VOWS.isOn(vow);
    }

    /** Both sides, on a client only for its own player. May he have this in his slot now? */
    public static Answer answer(Player player, Optional<AncientVow> wanted) {
        Vows now = of(player);
        if (now.kept().equals(wanted)) {
            return Answer.NOTHING_NEW;
        }
        if (!SorceryPlayers.isSorcerer(player)) {
            return Answer.NO_SORCERER;
        }
        if (wanted.isPresent() && !now.found().contains(wanted.get())) {
            return Answer.NOT_FOUND;
        }
        if (wanted.isPresent() && !SorceryConfig.VOWS.isOn(wanted.get())) {
            return Answer.SWITCHED_OFF;
        }
        if (CombatTracker.isInAFight(player)) {
            return Answer.IN_A_FIGHT;
        }
        return player.getAbilities().instabuild || player.experienceLevel >= levelsFor(wanted) ? Answer.OK : Answer.TOO_FEW_LEVELS;
    }

    /** Both sides. Giving a vow up is free; taking one costs, also the one he gave up a moment ago. */
    public static int levelsFor(Optional<AncientVow> wanted) {
        return wanted.isPresent() ? SorceryConfig.VOWS.switchLevels.get() : 0;
    }

    /** Server. Puts this vow into his slot, or none, if it may be, and takes the price. */
    public static Answer choose(ServerPlayer player, Optional<AncientVow> wanted) {
        Answer answer = answer(player, wanted);
        if (answer == Answer.OK) {
            if (!player.getAbilities().instabuild) {
                player.giveExperienceLevels(-levelsFor(wanted));
            }
            set(player, of(player).withKept(wanted));
        }
        return answer;
    }

    /** Server. He has read its scroll. False when he knew it, and for a Human, who cannot read it. */
    public static boolean finds(ServerPlayer player, AncientVow vow) {
        Vows before = of(player);
        if (!SorceryPlayers.isSorcerer(player) || before.found().contains(vow)) {
            return false;
        }
        set(player, before.withFound(vow));
        return true;
    }

    /** Server, for testing: the vow is his and in his slot at once, or his slot is empty again. */
    public static void turnForTest(ServerPlayer player, AncientVow vow) {
        Vows now = of(player);
        set(player, now.keeps(vow) ? now.withKept(Optional.empty()) : now.withFound(vow).withKept(Optional.of(vow)));
    }

    private static void set(ServerPlayer player, Vows vows) {
        SkillTree tree = SorceryPlayers.skillTree(player);
        SorceryPlayers.get(player).setSkillTree(tree.withVows(vows));
    }
}
