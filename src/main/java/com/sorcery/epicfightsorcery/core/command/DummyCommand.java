package com.sorcery.epicfightsorcery.core.command;

import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.fail;
import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.name;
import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.say;
import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.targeted;
import static com.sorcery.epicfightsorcery.core.text.NumberText.inSeconds;
import static com.sorcery.epicfightsorcery.core.text.NumberText.oneDecimal;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.monster.Husk;

/** The training dummies ({@code dev/dummy/TrainingDummy}): put one in front of the player, or take them away. */
final class DummyCommand {
    private DummyCommand() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return targeted(Commands.literal("dummy"), (context, target) -> endless(context, target, false))
            .then(targeted(Commands.literal(FLYING), (context, target) -> endless(context, target, true)))
            .then(targeted(Commands.literal("mortal"), (context, target) -> thatDies(context, target, TrainingDummy.Kind.MORTAL, false))
                .then(targeted(Commands.literal(FLYING), (context, target) -> thatDies(context, target, TrainingDummy.Kind.MORTAL, true))))
            .then(targeted(Commands.literal("cursed"), (context, target) -> thatDies(context, target, TrainingDummy.Kind.CURSED, false))
                .then(targeted(Commands.literal(FLYING), (context, target) -> thatDies(context, target, TrainingDummy.Kind.CURSED, true))))
            .then(targeted(Commands.literal("shooter"), DummyCommand::shooter))
            .then(targeted(Commands.literal("remove"), DummyCommand::remove));
    }

    /** After the kind of a dummy: it can be thrown, and comes back to its place ({@code dev/dummy/TrainingDummy}). */
    private static final String FLYING = "flying";
    private static final String THROWN = " It can be thrown, and is back at its place once nobody has hit it for a while.";

    /** How far around the player {@code remove} looks, in blocks. */
    private static final double REMOVE_RADIUS = 64.0D;

    /**
     * Puts a training dummy in front of the player (see {@code dev/dummy/TrainingDummy}): a husk
     * that stands still, never fights back and never dies. Hits on it are lines of the fight
     * log like any other hit, and it adds how long each stun lasted (stuns that overlap count as one).
     * It never attacks, so without debug mode hits on it do not count for the steps of the style ladder.
     */
    private static int endless(CommandContext<CommandSourceStack> context, ServerPlayer target, boolean flies) {
        if (target.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            // The dummy is a husk, and on Peaceful the game removes every monster at once.
            return fail(context, "No dummy on Peaceful. Use /difficulty easy.");
        }
        if (TrainingDummy.spawnInFrontOf(target, TrainingDummy.Kind.ENDLESS, flies) == null) {
            return fail(context, "There is no room for a dummy in front of " + name(target) + ".");
        }
        say(context, "A dummy that never dies stands in front of " + name(target) + "." + (flies ? THROWN : ""));
        return 1;
    }

    /** The dummy that shoots: it never dies, stands, and an arrow leaves it straight ahead at an even pace. It faces the player, so the arrows come at him. */
    private static int shooter(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        if (target.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            return fail(context, "No dummy on Peaceful. Use /difficulty easy.");
        }
        if (TrainingDummy.spawnInFrontOf(target, TrainingDummy.Kind.SHOOTER) == null) {
            return fail(context, "There is no room for a dummy in front of " + name(target) + ".");
        }
        say(context, "A dummy that shoots straight ahead stands in front of " + name(target) + ". Step aside: its arrows come at you.");
        return 1;
    }

    /** The dummy that can die: the steps of the style ladder can be earned on it, in creative mode only while debug mode is on. */
    private static int thatDies(CommandContext<CommandSourceStack> context, ServerPlayer target, TrainingDummy.Kind kind, boolean flies) {
        if (target.serverLevel().getDifficulty() == Difficulty.PEACEFUL) {
            return fail(context, "No dummy on Peaceful. Use /difficulty easy.");
        }
        Husk dummy = TrainingDummy.spawnInFrontOf(target, kind, flies);
        if (dummy == null) {
            return fail(context, "There is no room for a dummy in front of " + name(target) + ".");
        }
        say(context, (kind == TrainingDummy.Kind.CURSED ? "A Cursed dummy with " : "A dummy with ") + oneDecimal(dummy.getMaxHealth())
            + " health stands in front of " + name(target) + ". A new one comes " + oneDecimal(inSeconds(TrainingDummy.RESPAWN_TICKS))
            + " s after its death." + (flies ? THROWN : ""));
        return 1;
    }

    private static int remove(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        int removed = TrainingDummy.removeNear(target.serverLevel(), target.position(), REMOVE_RADIUS);
        if (removed == 0) {
            return fail(context, "There is no dummy within " + (int) REMOVE_RADIUS + " blocks.");
        }
        say(context, "Removed " + removed + (removed == 1 ? " dummy" : " dummies") + " near " + name(target) + ".");
        return removed;
    }
}
