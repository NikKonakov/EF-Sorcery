package com.sorcery.epicfightsorcery.testui;

/**
 * What the window "Enemy status" says about one enemy at one moment, as plain data with no Minecraft in it (the author's
 * request of 2026-12-25: is he stunned right now or not?). The server fills it ({@link EnemyWatch}), the packet of the
 * test panel carries it, and {@code client/testui/EnemyStatusHud} draws it.
 *
 * @param name      his name, "" for {@link #NOBODY}
 * @param kind      what he does or suffers now
 * @param ticksLeft while he is helpless: ticks until he can act again
 * @param lastKind  for a moment after he got free: what held him, else {@link Kind#FREE}
 * @param lastTicks how long that lasted, 0 = there is nothing to say any more
 * @param stunProof no stun reaches him now: he is immune, has no flinch, or was held up to the limit and has his turn
 */
public record EnemyState(String name, Kind kind, int ticksLeft, Kind lastKind, int lastTicks,
                         float health, float maxHealth, boolean stunProof) {

    /** The window is switched on, but there is no enemy near. */
    public static final EnemyState NOBODY = new EnemyState("", Kind.FREE, 0, Kind.FREE, 0, 0.0F, 0.0F, false);

    /** The states travel as their place in the list, so a new one goes to the end. */
    public enum Kind {
        FREE("free", false),
        ATTACKING("attacking", false),
        BLOCKING("blocking", false),
        STUNNED("stunned", true),
        KNOCKED_DOWN("knocked_down", true),
        GUARD_BROKEN("guard_broken", true);

        private final String id;
        private final boolean helpless;

        Kind(String id, boolean helpless) {
            this.id = id;
            this.helpless = helpless;
        }

        /** Can he do nothing? */
        public boolean helpless() {
            return this.helpless;
        }

        /** The key of its words in en_us.json. */
        public String langKey() {
            return "ui.epicfight_sorcery.enemy." + this.id;
        }

        /** The key of the words for a moment after it is over; they take the seconds it lasted. */
        public String overLangKey() {
            return this.langKey() + ".over";
        }
    }

    public EnemyState {
        name = TestPanel.clean(name);
    }

    public boolean isSomebody() {
        return !this.name.isEmpty();
    }
}
