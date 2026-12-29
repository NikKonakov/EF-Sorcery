package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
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
import yesman.epicfight.skill.SkillContainer;

/**
 * What a Sorcerer sees of the locked slots in Epic Fight's two skill screens. What is closed
 * and why is answered by {@link SkillLocks}; this class only shows it, and the server keeps it ({@link SorcererSkills}).
 * <ul>
 *   <li>The skill screen: the guard slot and the dodge slot are closed. {@code mixin/client/SkillSlotButtonMixin}
 *       asks {@link SkillLocks#whyClosed} and draws with {@link #drawClosed}.</li>
 *   <li>A skill book of a guard skill (Guard, Parrying, Impact Guard) or a dodge (Step, Roll): it can be read, but its
 *       "learn" button is off, so the book is not used up for nothing. A Human can still use it.
 *       The same goes for a book of a skill the mod lends, and of a forbidden skill.</li>
 * </ul>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class GuardSkillLock {

    private static final String LENT_KEY = "message.epicfight_sorcery.skill_lent";

    public GuardSkillLock() {
        NeoForge.EVENT_BUS.addListener(GuardSkillLock::onScreenOpened);
    }

    /**
     * Called at the end of a slot's own drawing. A widget that is not active takes no click and no
     * key. How a closed slot looks is in {@link ClosedSkillView}.
     */
    public static void drawClosed(GuiGraphics graphics, AbstractWidget square, SkillContainer slot, Component why) {
        square.active = false;
        ClosedSkillView.drawSlot(graphics, square, slot);
        square.setTooltip(Tooltip.create(SkillLocks.aboutClosed(slot).<Component>map(about -> why.copy().append("\n\n").append(about)).orElse(why)));
    }

    private static void onScreenOpened(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof SkillBookScreen screen) || screen.getLearnButton() == null) {
            return;
        }
        Skill skill = ((SkillBookScreenAccessor) screen).sorcery$skill();
        // A book of the mod's own skill exists only by command, and teaches nobody.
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
