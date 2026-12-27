package com.sorcery.epicfightsorcery.defense;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;

/**
 * The Brawler's two dodges are for the side (the author, Dec 26: "he has two dodges aside", and Dec 27: "he can dash twice to the side, and it is a
 * side dash, and not always a little forward"). Back, and past an enemy on the slant, he dodges once; a second one with "forward and aside" goes
 * straight aside. With the switch of the test menu off it is as before: both in any direction, and the one aside 0.65 blocks forward too.
 */
public final class SideDodges {
    private SideDodges() {}

    /** Testers with the dodges as before. By their ids, so that a death does not change it. */
    private static final Set<UUID> OFF_FOR_TEST = new HashSet<>();

    /** For {@code testui/TestSwitch}. */
    public static boolean isOffForTest(Player player) {
        return OFF_FOR_TEST.contains(player.getUUID());
    }

    public static void toggleForTest(Player player) {
        if (!OFF_FOR_TEST.remove(player.getUUID())) {
            OFF_FOR_TEST.add(player.getUUID());
        }
    }

    /**
     * May this dodge begin?
     *
     * @param missing dodges that are used up and not back yet
     * @param most    how many he has when none is missing
     */
    static boolean mayDodge(FightingStyle style, DefenseMove move, int missing, int most, boolean asBefore) {
        return missing < (style == FightingStyle.STEP_IN && move == DefenseMove.BACK && !asBefore ? 1 : most);
    }

    /** Where this dodge goes: once one is missing "forward and aside" is no longer past the enemy. */
    static DefenseMove wayOf(FightingStyle style, DefenseMove move, int missing, boolean asBefore) {
        return style == FightingStyle.STEP_IN && missing > 0 && !asBefore ? move.withoutSlant() : move;
    }
}
