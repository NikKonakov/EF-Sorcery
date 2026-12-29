package com.sorcery.epicfightsorcery.progress.tree;

import java.util.Locale;

/** The three branches of the skill tree. A player may put all points into one of them or mix ({@link PointWell}). */
public enum TreeBranch {
    /** Attack and what throws, breaks and strikes from afar. */
    ATTACK,
    /** Defense, deception and healing. */
    DEFENSE,
    /** Movement and the flow of energy. */
    MOBILITY;

    /** For texts: {@code tree.epicfight_sorcery.branch.<id>}. */
    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
