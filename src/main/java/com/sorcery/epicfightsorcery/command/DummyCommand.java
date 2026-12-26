package com.sorcery.epicfightsorcery.command;

import static com.sorcery.epicfightsorcery.command.CommandAnswers.fail;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.name;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.say;
import static com.sorcery.epicfightsorcery.command.CommandAnswers.targeted;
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
     * log like any other hit, and it adds how long each stun lasted (stuns that overlap count as one).
     * It never attacks, so without debug mode hits on it do not count for the steps of the style ladder.
     */
    private static int endless(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        if (target.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            // The dummy is a husk, and on Peaceful the game removes every monster at once.
            return fail(context, "No dummy on Peaceful: Minecraft removes it at once. Use /difficulty easy.");
        }
        if (TrainingDummy.spawnInFrontOf(target, TrainingDummy.Kind.ENDLESS) == null) {
            return fail(context, "There is no room for a dummy in front of " + name(target) + ".");
        }
        say(context, "A dummy that never dies stands in front of " + name(target) + ".");
        return 1;
    }

    /** The dummy that can die (the author's request of 2026-12-22): the steps of the style ladder can be earned on it, in creative mode only while debug mode is on. */
    private static int thatDies(CommandContext<CommandSourceStack> context, ServerPlayer target, TrainingDummy.Kind kind) {
        if (target.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            return fail(context, "No dummy on Peaceful: Minecraft removes it at once. Use /difficulty easy.");
        }
        Husk dummy = TrainingDummy.spawnInFrontOf(target, kind);
        if (dummy == null) {
            return fail(context, "There is no room for a dummy in front of " + name(target) + ".");
        }
        say(context, (kind == TrainingDummy.Kind.CURSED ? "A Cursed dummy with " : "A dummy with ") + oneDecimal(dummy.getMaxHealth())
            + " health stands in front of " + name(target) + ". A new one comes " + oneDecimal(inSeconds(TrainingDummy.RESPAWN_TICKS))
            + " s after its death.");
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
