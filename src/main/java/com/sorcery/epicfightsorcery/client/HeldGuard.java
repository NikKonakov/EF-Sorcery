package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlot;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.skill.guard.GuardSkill;

/**
 * The block key and another key at the same time, on the player's own client. Asked by {@code mixin/client/ControlEngineMixin}.
 * <p>
 * Epic Fight has one place for "this key is held" and "this key came too early", and that has three faults for whoever
 * blocks a crowd (the author: "I cannot get out of the block and strike back"):
 * <ul>
 *   <li>A key that is refused in the block takes that place, and in the same tick Epic Fight clears it. The press is lost.</li>
 *   <li>With it goes the note that the block key is held. Then nobody sees any more that it is let go, and the guard stays up
 *       until a blow or a punch of his own ends it. The same after a click the server refuses.</li>
 *   <li>Let go and clicked in one tick, the click is worked off first and still counts as one out of the block.</li>
 * </ul>
 * So here the guard has its key back whenever it is up without one, a key pressed too early is kept beside it, and letting go comes
 * before everything else in the tick. The attack key and the special key alone are not kept: in the block they are the answer to a blow
 * that has met it, and a press from before that blow is none ({@code combat/defense/StyleDefense}). Client's main thread only.
 */
public final class HeldGuard {
    private HeldGuard() {}

    /** As long as Epic Fight keeps a key that came too early. */
    private static final int KEEPS_TICKS = 8;

    /** A key pressed too early while the guard was up. */
    public record Early(SkillSlot slot, KeyMapping key, int ticksLeft) {}

    @Nullable
    private static Early early;

    /**
     * Before Epic Fight looks at its keys, once a tick.
     *
     * @param hasItsKey does Epic Fight still know that a key is held?
     * @return a key that was pressed too early in the block and now belongs to Epic Fight, because the guard is down; else null
     */
    @Nullable
    public static Early beforeTheKeys(ControlEngine engine, LocalPlayerPatch patch, boolean hasItsKey) {
        if (!patch.isEpicFightMode()) {
            // Else the key would be there again the next time battle mode begins, and a move would come by itself.
            forget();
            return null;
        }
        if (Minecraft.getInstance().isPaused()) {
            return null;
        }
        if (patch.getHoldingSkill() instanceof GuardSkill guard) {
            SkillContainer container = patch.getSkill(guard);
            if (InputManager.isActionActive(EpicFightInputAction.GUARD)) {
                if (!hasItsKey) {
                    engine.setHoldingKey(container.getSlot(), guard.getKeyMapping());
                }
                tryAgain(engine, patch);
                return null;
            }
            // What Epic Fight does itself at the end of this tick.
            patch.resetHolding();
            guard.cancelOnClient(container, null);
            container.sendCancelRequest(patch, engine);
        }
        Early waiting = early;
        early = null;
        // A blow that got through has ended the block, and what he wanted before it.
        return waiting == null || patch.getEntityState().hurt() ? null : waiting;
    }

    /** Nobody wants the key any more: battle mode or the world is left ({@link KeyDownTime}). */
    static void forget() {
        early = null;
    }

    private static void tryAgain(ControlEngine engine, LocalPlayerPatch patch) {
        if (early == null) {
            return;
        }
        if (patch.getSkill(early.slot()).sendCastRequest(patch, engine).isExecutable()) {
            early = null;
            engine.lockHotkeys();
        } else {
            early = early.ticksLeft() > 1 ? new Early(early.slot(), early.key(), early.ticksLeft() - 1) : null;
        }
    }

    /** Epic Fight is about to note a key that came too early. True: it is noted here, because the guard is up. */
    public static boolean keeps(@Nullable LocalPlayerPatch patch, SkillSlot slot, KeyMapping key) {
        if (patch == null || !(patch.getHoldingSkill() instanceof GuardSkill)) {
            return false;
        }
        if (slot != SkillSlots.COMBO_ATTACKS && slot != SkillSlots.WEAPON_INNATE || StyleDodgeSkill.styleOf(patch).isEmpty()) {
            early = new Early(slot, key, KEEPS_TICKS);
            EarlyDodge.isNoted(patch, slot);
        }
        return true;
    }

    public static boolean waitsWith(SkillSlot slot) {
        return early != null && early.slot() == slot;
    }
}
