package com.sorcery.epicfightsorcery.command;

import static com.sorcery.epicfightsorcery.command.CommandAnswers.fail;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.name;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.say;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.targeted;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.tell;
import static com.sorcery.epicfightsorcery.text.NumberText.inSeconds;
import static com.sorcery.epicfightsorcery.text.NumberText.oneDecimal;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.sorcery.epicfightsorcery.dummy.TrainingDummy;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.Husk;

/** The training dummies ({@code dummy/TrainingDummy}): put one in front of the player, or take them away. */
final class DummyCommand {
    private DummyCommand() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return targeted(Commands.literal("dummy"), DummyCommand::endless)
            .then(targeted(Commands.literal("mortal"), (context, target) -> thatDies(context, target, TrainingDummy.Kind.MORTAL)))
            .then(targeted(Commands.literal("cursed"), (context, target) -> thatDies(context, target, TrainingDummy.Kind.CURSED)))
            .then(targeted(Commands.literal("remove"), DummyCommand::remove));
    }

    /** How far around the player {@code remove} looks, in blocks. */
    private static final double REMOVE_RADIUS = 64.0D;

    /**
     * Puts a training dummy in front of the player (see {@code dummy/TrainingDummy}): a husk
     * that stands still, never fights back and never dies. Hits on it are lines of the fight
     * log like any other hit, and it adds how long each stun lasted.
     */
    private static int endless(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        if (target.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            // The dummy is a husk, and on Peaceful the game removes every monster at once.
            return fail(context, "A training dummy cannot stand on Peaceful difficulty: Minecraft removes it at once. "
                + "Use /difficulty easy first.");
        }
        if (TrainingDummy.spawnInFrontOf(target, TrainingDummy.Kind.ENDLESS) == null) {
            tell(context, "No training dummy could be placed in front of " + name(target) + ".");
            return 0;
        }
        say(context, "A training dummy stands in front of " + name(target) + ". It never moves, attacks or dies. "
            + "The fight log on your screen shows every hit on it, and how long each stun lasted (stuns that overlap are "
            + "counted as one, so punch once and wait to measure one). With debug mode on, hits on it count for the steps of the style ladder; "
            + "without it they do not, because it never attacks. For kills use /sorcery debug dummy mortal, or set a step "
            + "with /sorcery stage echo. Remove it with /sorcery debug dummy remove.");
        return 1;
    }

    /** The dummy that can die (the author's request of 2026-12-22): the steps of the style ladder can be earned on it. */
    private static int thatDies(CommandContext<CommandSourceStack> context, ServerPlayer target, TrainingDummy.Kind kind) {
        if (target.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            return fail(context, "A training dummy cannot stand on Peaceful difficulty: Minecraft removes it at once. "
                + "Use /difficulty easy first.");
        }
        Husk dummy = TrainingDummy.spawnInFrontOf(target, kind);
        if (dummy == null) {
            tell(context, "No training dummy could be placed in front of " + name(target) + ".");
            return 0;
        }
        String what = kind == TrainingDummy.Kind.CURSED ? "A Cursed dummy that can die" : "A dummy that can die";
        say(context, what + " stands in front of " + name(target) + ", with " + oneDecimal(dummy.getMaxHealth())
            + " health. It never moves or attacks. Your hit on it starts a real fight with it, so hits and kills on it count "
            + "for the steps of the style ladder"
            + (kind == TrainingDummy.Kind.CURSED ? ", also the clean kill of a Cursed mob that Mastery asks for" : "")
            + "; in creative mode only while debug mode is on. " + oneDecimal(inSeconds(TrainingDummy.RESPAWN_TICKS)) + " seconds after it dies a new one stands at the same place. "
            + "Remove it with /sorcery debug dummy remove.");
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        int removed = TrainingDummy.removeNear(target.serverLevel(), target.position(), REMOVE_RADIUS);
        say(context, removed == 0
            ? "No training dummy within " + (int) REMOVE_RADIUS + " blocks of " + name(target) + "."
            : "Removed " + removed + (removed == 1 ? " training dummy" : " training dummies") + " near " + name(target) + ".");
        return removed;
    }
}
