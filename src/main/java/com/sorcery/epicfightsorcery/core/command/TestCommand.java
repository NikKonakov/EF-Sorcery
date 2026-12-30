package com.sorcery.epicfightsorcery.core.command;

import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.name;
import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.say;
import static com.sorcery.epicfightsorcery.core.command.CommandAnswers.targeted;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.sorcery.epicfightsorcery.combat.guard.GuardDebug;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopSet;
import com.sorcery.epicfightsorcery.combat.special.SpecialForms;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.dev.testui.RunLengths;
import com.sorcery.epicfightsorcery.dev.testui.TestDial;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.dev.testui.TestUi;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /sorcery test}: debug mode, called "test mode" where a player reads it, and the switches for
 * testing. Registered in the development run only. The words of the switches come from {@link TestSwitch}.
 */
final class TestCommand {
    private TestCommand() {}

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> test = Commands.literal("test")
            // No player argument: the windows are on the screen of whoever tests.
            .executes(context -> {
                ServerPlayer player = context.getSource().getPlayerOrException();
                return testMode(context, player, !TestUi.isOn(player));
            })
            .then(Commands.literal("off").executes(context -> testMode(context, context.getSource().getPlayerOrException(), false)))
            .then(targeted(Commands.literal("reset"), TestCommand::reset))
            .then(targeted(Commands.literal("guard"), TestCommand::guard))
            .then(freeze())
            .then(length())
            .then(set())
            .then(form());
        for (TestSwitch each : TestSwitch.values()) {
            test.then(targeted(Commands.literal(each.word()), (context, target) -> flip(context, target, each)));
        }
        return test;
    }

    /** {@code /sorcery test freeze short|medium|long}: how long the picture stands still at a hit. For the world, like every setting. */
    private static LiteralArgumentBuilder<CommandSourceStack> freeze() {
        LiteralArgumentBuilder<CommandSourceStack> freeze = Commands.literal("freeze").executes(context -> {
            say(context, "The freeze at a hit: " + SorceryConfig.HIT_STOP.hitStopSet().map(HitStopSet::word).orElse("numbers of your own") + ".");
            return 1;
        });
        for (HitStopSet set : HitStopSet.values()) {
            freeze.then(Commands.literal(set.word()).executes(context -> {
                SorceryConfig.useHitStopSet(set);
                say(context, "The freeze at a hit is " + set.word() + " now.");
                return 1;
            }));
        }
        return freeze;
    }

    /** {@code /sorcery test length usual|old|short}: how far the dash and the hit out of a run go. For the world, like every setting. */
    private static LiteralArgumentBuilder<CommandSourceStack> length() {
        LiteralArgumentBuilder<CommandSourceStack> length = Commands.literal("length").executes(context -> {
            say(context, "The lengths of the dash and the run hit: " + RunLengths.now().map(RunLengths::word).orElse("numbers of your own") + ".");
            return 1;
        });
        for (RunLengths each : RunLengths.values()) {
            length.then(Commands.literal(each.word()).executes(context -> {
                each.use();
                say(context, switch (each) {
                    case USUAL -> "The dash goes as far as the run hit.";
                    case OLD_DASH -> "The dash is as short as before now.";
                    case BOTH_SHORT -> "The dash and the run hit are both short now.";
                });
                return 1;
            }));
        }
        return length;
    }

    /**
     * {@code /sorcery test set <word> <number>}: a number the tester tunes ({@link TestDial}); {@code usual} in place of the number gives
     * the mod's own back, and {@code set usual} all of them. For the world, like every setting.
     */
    private static LiteralArgumentBuilder<CommandSourceStack> set() {
        LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set").then(Commands.literal(TestDial.USUAL).executes(context -> {
            TestDial.setAllUsual();
            say(context, "Every number of the test menu is as usual.");
            return 1;
        }));
        for (TestDial each : TestDial.values()) {
            set.then(Commands.literal(each.word())
                .then(Commands.literal(TestDial.USUAL).executes(context -> {
                    each.setUsual();
                    say(context, each.shownName() + " is as usual.");
                    return 1;
                }))
                .then(Commands.argument("number", DoubleArgumentType.doubleArg(each.min(), each.max())).executes(context -> {
                    each.set(DoubleArgumentType.getDouble(context, "number"));
                    say(context, each.shownName() + ": " + each.words(each.number(), styleOf(context.getSource())) + ".");
                    return 1;
                })));
        }
        return set;
    }

    /** {@code /sorcery test form <special> ordinary|focus|zone|flash}: takes this form of the special away, or gives it back ({@link SpecialForms}). */
    private static LiteralArgumentBuilder<CommandSourceStack> form() {
        LiteralArgumentBuilder<CommandSourceStack> form = Commands.literal("form");
        // A second literal of the same name joins the first one, so each special is one word with its forms behind it.
        for (SpecialForms.Cell each : SpecialForms.all()) {
            form.then(Commands.literal(each.move().id()).then(targeted(Commands.literal(each.form().word()), (context, target) -> {
                turnsOnWithASwitch(target);
                boolean has = SpecialForms.flip(target, each);
                say(context, FightLogText.moveName(each.move().id()) + ", " + each.form().word() + (has ? ": on for " : ": off for ") + name(target) + ".");
                return 1;
            })));
        }
        return form;
    }

    private static FightingStyle styleOf(CommandSourceStack source) {
        return source.getPlayer() == null ? FightingStyle.DIVERGENT : SorceryPlayers.get(source.getPlayer()).getFightingStyle();
    }

    /** The test windows on the HUD, and no limits on a real fight ({@code dev/testui/TestUi}). Off switches everything for testing off. */
    private static int testMode(CommandContext<CommandSourceStack> context, ServerPlayer target, boolean on) {
        TestUi.setOn(target, on);
        say(context, on ? "Test mode is on. F7 has the test menu." : "Test mode is off, and every test switch with it.");
        return 1;
    }

    /** {@code /sorcery test reset}: every switch as a player has it, and test mode stays. What he switched is kept for his next world otherwise. */
    private static int reset(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        TestUi.resetSwitches(target);
        say(context, "Every test switch is as usual again for " + name(target) + ".");
        return 1;
    }

    private static int flip(CommandContext<CommandSourceStack> context, ServerPlayer target, TestSwitch which) {
        turnsOnWithASwitch(target);
        boolean on = which.flip(target);
        say(context, which.shownName() + (on ? " is on for " : " is off for ") + name(target) + "." + (on ? whyUnseen(target, which) : ""));
        return 1;
    }

    /** A switch does nothing without test mode, and nobody would see why. */
    private static void turnsOnWithASwitch(ServerPlayer target) {
        if (!TestUi.isOn(target)) {
            TestUi.setOn(target, true);
        }
    }

    /** Why a switch that is on does nothing yet, as a second short sentence, or empty. */
    private static String whyUnseen(ServerPlayer target, TestSwitch which) {
        return switch (which) {
            case VOICES -> SorceryConfig.WORLD.hintsEnabled.get() ? "" : " Hints are off in the config, so nobody speaks.";
            case ENDLESS_FOCUS, ENDLESS_ENERGY, NO_COOLDOWNS -> SorceryPlayers.get(target).isSorcerer() ? "" : " It works once a Sorcerer.";
            default -> "";
        };
    }

    /**
     * The guard check: whether the player can block right now and whether CE Guard will pay, line by
     * line. It is a question and no switch, so it is only typed and has no button.
     */
    private static int guard(CommandContext<CommandSourceStack> context, ServerPlayer target) {
        say(context, String.join("\n", GuardDebug.check(target)));
        return 1;
    }
}
