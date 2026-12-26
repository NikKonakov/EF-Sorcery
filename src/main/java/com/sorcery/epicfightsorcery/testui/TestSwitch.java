package com.sorcery.epicfightsorcery.testui;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.EnergySkill;
import com.sorcery.epicfightsorcery.hint.LastWords;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialCharge;
import com.sorcery.epicfightsorcery.special.SpecialCooldowns;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;

/**
 * The switches for testing that the server keeps for a player. Each has a word after
 * {@code /sorcery test} ({@code command/TestCommand}) and a button in the test menu on F7
 * ({@code client/testui/TestTools}), and both take their words from here.
 * <p>
 * <b>A new switch is one value here and one button there</b> (everything in the
 * menu can be typed too). The feature keeps the switch itself, starts with it off, and does not ask this
 * class. The values travel as their place in the list, so a new one goes to the end.
 */
public enum TestSwitch {

    /** The book shows the goal of every step of the style ladder (plan decision 4.8). A normal client is told the next goal only. */
    ALL_GOALS("goals", "Every goal in the book", "The book shows the goal of every step of the style",
        player -> player.getData(SorceryAttachments.SHOW_ALL_STYLE_GOALS), player -> {
            player.setData(SorceryAttachments.SHOW_ALL_STYLE_GOALS, !player.getData(SorceryAttachments.SHOW_ALL_STYLE_GOALS));
            // The book reads the flag from the player data's packet, so send that packet again.
            SorceryPlayers.syncToAll(player);
        }),
    /** Every Cursed mob the player kills says a line. */
    VOICES("voices", "The voice of every Cursed mob", "Every Cursed mob you kill says a line",
        LastWords::isAlways, LastWords::toggleAlways),
    /** The Powerhouse's blows on the floor count as charged, at no price. */
    CHARGED("charged", "The charged blow on the ground", "The Powerhouse's blows on the ground are charged, for free",
        SpecialCharge::isCharged, SpecialCharge::toggleForTest),
    /** The window "Enemy" says what the enemy the player fights does right now, and whether he is stunned ({@link EnemyWatch}). */
    ENEMY_STATUS("enemy", "The enemy window", "A window says whether the enemy you fight is stunned",
        player -> player.getData(SorceryAttachments.ENEMY_STATUS),
        player -> player.setData(SorceryAttachments.ENEMY_STATUS, !player.getData(SorceryAttachments.ENEMY_STATUS))),
    ENDLESS_FOCUS("focus", Endless.Meter.FOCUS, "The Focus is always full. A blow takes energy only with the energy key, as always"),
    ENDLESS_ENERGY("energy", Endless.Meter.ENERGY, "Cursed energy is always full"),
    ENDLESS_STAMINA("stamina", Endless.Meter.STAMINA, "Epic Fight's stamina is always full. A dash and a dodge still have to come back"),
    ENDLESS_HEALTH("health", Endless.Meter.HEALTH, "No blow kills you, and your health is full again at once"),
    /** The specials that prolong a combo can be used again at once. */
    NO_COOLDOWNS("cooldowns", "No cooldowns", "The specials that have a cooldown are ready again at once",
        SpecialCooldowns::isOffForTest, SpecialCooldowns::toggleForTest),
    ENDLESS_FOOD("food", Endless.Meter.FOOD, "You never get hungry. A full stomach also heals you quickly, as always"),
    /** The Rebound, which is off in the game until a player can choose his skills ({@code energy/SkillTrials}). */
    REBOUND("rebound", "The Rebound", "A wall sends back whom your blow threw, for cursed energy. Off in the game until skills can be chosen",
        EnergySkill.REBOUND::isTried, EnergySkill.REBOUND::toggleTrial),
    /** Borrowed time, off in the game for the same reason. */
    BORROWED_TIME("borrowed", "Borrowed time", "A blow that would kill you leaves you a moment to earn your life back. Off in the game until skills can be chosen",
        EnergySkill.BORROWED_TIME::isTried, EnergySkill.BORROWED_TIME::toggleTrial);

    /** The meters that never run out, in the order a player reads them. */
    public static final List<TestSwitch> ENDLESS = List.of(ENDLESS_FOCUS, ENDLESS_ENERGY, ENDLESS_STAMINA, ENDLESS_HEALTH, ENDLESS_FOOD);

    private final String word;
    private final String shownName;
    private final String effect;
    private final Predicate<ServerPlayer> state;
    private final Consumer<ServerPlayer> toggle;

    TestSwitch(String word, String shownName, String effect, Predicate<ServerPlayer> state, Consumer<ServerPlayer> toggle) {
        this.word = word;
        this.shownName = shownName;
        this.effect = effect;
        this.state = state;
        this.toggle = toggle;
    }

    TestSwitch(String word, Endless.Meter meter, String effect) {
        this(word, meter.shownName(), effect, player -> Endless.isOn(player, meter), player -> Endless.toggle(player, meter));
    }

    /** What is typed after {@code /sorcery test}. */
    public String word() {
        return this.word;
    }

    /** What it is, as the start of the sentence "... is on". */
    public String shownName() {
        return this.shownName;
    }

    /** What it does while it is on, in one sentence without a full stop. */
    public String effect() {
        return this.effect;
    }

    public boolean isOn(ServerPlayer player) {
        return this.state.test(player);
    }

    /** Switches it for this player. @return whether it is on now */
    public boolean flip(ServerPlayer player) {
        this.toggle.accept(player);
        return this.isOn(player);
    }

    /** All switches of a player in one number, one bit for each: the client lights its buttons by it. */
    static int allOf(ServerPlayer player) {
        int bits = 0;
        for (TestSwitch each : values()) {
            if (each.isOn(player)) {
                bits |= each.bit();
            }
        }
        return bits;
    }

    /** Whether it is on in what the server sent last. */
    public boolean isOnIn(TestPanel.Snapshot snapshot) {
        return (snapshot.switches() & this.bit()) != 0;
    }

    private int bit() {
        return 1 << this.ordinal();
    }
}
