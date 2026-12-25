package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.cemoves.SkillSlotRules.Hold;
import com.sorcery.epicfightsorcery.cemoves.SkillSlotRules.SlotRule;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillSlot;
import yesman.epicfight.skill.SkillSlots;

/**
 * The one list of what the mod does with Epic Fight's skill slots while a player is a Sorcerer.
 * How it is done is in {@link SkillSlotRules} and {@link SorcererSkills}; a change of the list
 * needs no change there.
 * <ul>
 *   <li><b>To lock another slot</b>, give it {@link Hold#LOCKED} and a skill of the mod's own, and
 *       the reason a player reads in {@code client/SkillLocks} and {@code SorcererSkills#refuses}.</li>
 *   <li><b>To forbid a skill of Epic Fight's</b>, such as a passive one, put its id into the
 *       config value {@code skills.forbidden}. It is taken out of the slot, refused in it, and
 *       comes back with the Human path.</li>
 * </ul>
 * The slot of a weapon's skill is not here: it follows what is in the hand
 * ({@code special/SpecialSlot}) and is no choice of the player's.
 */
public final class SorcererSlots {
    private SorcererSlots() {}

    /**
     * The guard slot always holds CE Guard (the author's request of Dec 23). An empty dodge slot
     * gets Epic Fight's Step, its short dash (his request of Dec 22): a Sorcerer who blocks a crowd
     * is held in place again and again, and a dodge is the way out, because Epic Fight lets one
     * start during the recoil of a blocked hit. It costs Epic Fight's 3 of 15 stamina, and
     * {@code client/DashOutOfGuard} gives it its direction out of a block. What is forbidden comes
     * from the config, see {@link #inUse}.
     */
    private static final SkillSlotRules RULES = new SkillSlotRules(Map.of(
        nameOf(SkillSlots.GUARD), new SlotRule(Hold.LOCKED, SorcerySkills.CE_GUARD.getId()),
        nameOf(SkillSlots.DODGE), new SlotRule(Hold.LENT, EpicFightSkills.STEP.getId())
    ), Set.of());

    /** The rules made for one value of the config, so that they are not put together for every question. */
    private record Made(List<? extends String> forbidden, SkillSlotRules rules) {}

    private static volatile Made made = new Made(List.of(), RULES);

    /**
     * The rules in force right now, on the server and on clients: NeoForge sends a server's config
     * to its players. Outside a world there is no config and nothing is forbidden; Epic Fight may
     * ask for its list of skills there.
     */
    public static SkillSlotRules inUse() {
        if (!SorceryConfig.SPEC.isLoaded()) {
            return RULES;
        }
        List<? extends String> forbidden = SorceryConfig.SKILLS_FORBIDDEN.get();
        Made last = made;
        if (!last.forbidden().equals(forbidden)) {
            last = new Made(List.copyOf(forbidden), RULES.withForbidden(forbidden.stream().map(ResourceLocation::parse).collect(Collectors.toSet())));
            made = last;
        }
        return last.rules();
    }

    /** The name Epic Fight saves a slot under. */
    static String nameOf(SkillSlot slot) {
        return slot.toString().toLowerCase(Locale.ROOT);
    }
}
