package com.sorcery.epicfightsorcery.client;

import javax.annotation.Nullable;
import net.minecraft.client.player.LocalPlayer;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.SkillSlot;
import yesman.epicfight.skill.SkillSlots;

/**
 * A dash or dodge that was pressed a little too early: Epic Fight tries it again for a moment, and it comes with the skill key as it was at the press
 * ({@code energy/skills/StartedSkills}). Noted by {@code mixin/client/ControlEngineMixin} and, in the block, by {@link HeldGuard}, on the client's main thread only.
 */
public final class EarlyDodge {
    private EarlyDodge() {}

    /** Epic Fight or the guard keeps a dodge for later. */
    private static boolean waits;
    @Nullable
    private static LocalPlayer presser;

    /** A key that came too early is kept. A dodge that waits already is the same one, handed from the guard to Epic Fight. */
    public static void isNoted(@Nullable LocalPlayerPatch patch, SkillSlot slot) {
        if (patch != null && slot == SkillSlots.DODGE && !waits) {
            waits = true;
            presser = SkillKeyClient.isOn(patch.getOriginal()) ? patch.getOriginal() : null;
        }
    }

    /** Once a tick before the keys. @param waitsStill false: it has come, or its time is over */
    public static void look(boolean waitsStill) {
        if (!waitsStill) {
            waits = false;
            presser = null;
        }
    }

    /** The world is left ({@link KeyDownTime}): nobody of it is kept. */
    static void forget() {
        look(false);
    }

    /** Was the dodge that is asked for now pressed with the skill key on? */
    static boolean hadTheSkillKey(LocalPlayer player) {
        return SkillKeyClient.isOn(player) || presser == player;
    }
}
