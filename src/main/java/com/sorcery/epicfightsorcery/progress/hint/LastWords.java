package com.sorcery.epicfightsorcery.progress.hint;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * A hint at what may come one day: now and then a dying Cursed mob says one short line, shown above
 * the hotbar to the player who killed it. It changes nothing in the game.
 * <p>
 * How often, and which line, is decided by {@link LastWordsState}. {@code hints.enabled} in the
 * config switches it off together with the book's black lightning ({@code client/book/CrackView}).
 */
public final class LastWords {

    /** A dim crimson, like the aura of a Cursed mob but light enough to read at night. */
    private static final Style VOICE = Style.EMPTY.withColor(0xC8566E).withItalic(true);

    private LastWords() {
    }

    /** Called once from {@code world/spawn/SorceryWorld}. */
    public static void register(IEventBus gameBus) {
        // LOWEST = after every other mod's listeners: a death that another mod cancels never comes here.
        gameBus.addListener(EventPriority.LOWEST, LastWords::onDeath);
        gameBus.addListener(LastWords::onPlayerTick);
        TestPanelSources.register(LastWords::panelRows);
    }

    private static void onDeath(LivingDeathEvent event) {
        if (!SorceryConfig.WORLD.hintsEnabled.get()
                || !event.getEntity().getType().is(SorceryTags.CURSED_MOBS)
                // getEntity() is whoever caused the damage: the archer, not the arrow.
                || !(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        RandomSource random = player.getRandom();
        state(player).killed(SorceryConfig.WORLD.hintsLastWordsChance.get(), random.nextDouble(), random.nextInt(1000));
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            int line = state(player).tick(DivergentFist.waiting(player) > 0);
            if (line > 0) {
                // "true" puts the line above the hotbar instead of into the chat.
                player.displayClientMessage(Component.translatable(key(line)).withStyle(VOICE), true);
            }
        }
    }

    /** For example "hint.epicfight_sorcery.last_words.1". */
    static String key(int line) {
        return "hint.epicfight_sorcery.last_words." + line;
    }

    /** Whether every Cursed mob this player kills speaks, for testing. */
    public static boolean isAlways(ServerPlayer player) {
        return state(player).always();
    }

    /** {@code /sorcery test voices}: every Cursed mob this player kills speaks. @return whether it is on now */
    public static boolean toggleAlways(ServerPlayer player) {
        LastWordsState state = state(player);
        state.setAlways(!state.always());
        return state.always();
    }

    /** For the game test: true from the death of a mob that speaks until its line is said. */
    public static boolean aboutToSpeak(ServerPlayer player) {
        return state(player).aboutToSpeak();
    }

    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        LastWordsState state = state(player);
        String next;
        if (!SorceryConfig.WORLD.hintsEnabled.get()) {
            next = "never: hints are off in the config";
        } else if (state.always()) {
            next = "every time (test voices)";
        } else if (state.restLeft() > 0) {
            next = "not for " + (state.restLeft() + 19) / 20 + " s";
        } else {
            next = "chance " + TestPanel.percent(SorceryConfig.WORLD.hintsLastWordsChance.get().floatValue());
        }
        panel.section("Hints").row("Next Cursed mob speaks", next);
    }

    private static LastWordsState state(ServerPlayer player) {
        return player.getData(SorceryAttachments.LAST_WORDS);
    }
}
