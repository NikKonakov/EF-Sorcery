package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.cemoves.SorcererSkills;
import com.sorcery.epicfightsorcery.client.ui.UiIcon;
import com.sorcery.epicfightsorcery.mixin.client.SkillBookScreenAccessor;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.client.gui.screen.SkillBookScreen;
import yesman.epicfight.skill.Skill;

/**
 * What a Sorcerer sees of the locked guard slot in Epic Fight's two skill screens. What is closed
 * and why is answered by {@link SkillLocks}; this class only shows it, and the server keeps it ({@link SorcererSkills}).
 * <ul>
 *   <li>The skill screen: the guard slot is closed. {@code mixin/client/SkillSlotButtonMixin}
 *       asks {@link SkillLocks#whyClosed} and draws with {@link #drawClosed}.</li>
 *   <li>A skill book of a guard skill (Guard, Parrying, Impact Guard): it can be read, but its
 *       "learn" button is off, so the book is not used up for nothing. A Human can still use it.
 *       The same goes for a book of the dash every Sorcerer is lent, and of a forbidden skill.</li>
 * </ul>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class GuardSkillLock {

    /** Black at 60%, over the skill's icon. */
    private static final int SHADE = 0x99000000;
    private static final int PADLOCK = 0xFFE8E0F0;
    private static final String LENT_KEY = "message.epicfight_sorcery.skill_lent";

    public GuardSkillLock() {
        NeoForge.EVENT_BUS.addListener(GuardSkillLock::onScreenOpened);
    }

    /** Called at the end of the slot's own drawing. A widget that is not active takes no click and no key. */
    public static void drawClosed(GuiGraphics graphics, AbstractWidget slot, Component why) {
        slot.active = false;
        graphics.fill(slot.getX() + 1, slot.getY() + 1, slot.getX() + slot.getWidth() - 1, slot.getY() + slot.getHeight() - 1, SHADE);
        UiIcon.LOCKED.draw(graphics, slot.getX() + (slot.getWidth() - UiIcon.SIZE) / 2, slot.getY() + (slot.getHeight() - UiIcon.SIZE) / 2, PADLOCK);
        // The closed slot opens no page of the skill, so the parry is explained here.
        slot.setTooltip(Tooltip.create(why.copy()
            .append("\n\n").append(Component.translatable("gui.epicfight_sorcery.guard_locked.parry"))));
    }

    private static void onScreenOpened(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof SkillBookScreen screen) || screen.getLearnButton() == null) {
            return;
        }
        Skill skill = ((SkillBookScreenAccessor) screen).sorcery$skill();
        // A book of CE Guard itself exists only by command, and teaches nobody.
        Optional<Component> why = SkillLocks.whyForbidden(skill);
        if (why.isEmpty() && SkillLocks.isSorcerer() && SorcererSkills.isLent(skill)) {
            why = Optional.of(Component.translatable(LENT_KEY));
        }
        why.ifPresent(reason -> {
            screen.getLearnButton().active = false;
            screen.getLearnButton().setTooltip(Tooltip.create(reason));
        });
    }
}
