package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.data.HumanSkills;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;

/**
 * Which skill belongs into which of Epic Fight's slots, for a Sorcerer and for a Human: one plain
 * rule for all slots, with no game in it. {@link SorcererSkills} carries it out, and
 * {@link SorcererSlots} says which slots and skills it is about.
 * <p>
 * In short: becoming a Sorcerer writes down what every slot holds; a Sorcerer's slots follow
 * {@link #asSorcerer}; turning Human brings back what was written down ({@link #asHuman}).
 * <p>
 * A set of slots is a map from the slot's name to the skill's id. An empty slot is not in the map.
 */
public final class SkillSlotRules {

    /** How firmly the mod holds a slot of a Sorcerer. */
    public enum Hold {
        /**
         * The slot always holds the mod's skill and the player cannot change it. The skill has to
         * be one that only a Sorcerer can have: finding it in a slot is what {@link #refuses} and
         * {@link #remember} go by.
         */
        LOCKED,
        /** The mod lends its skill while the slot is empty. The player may put another one in. */
        LENT
    }

    /** What the mod does with one slot of a Sorcerer. */
    public record SlotRule(Hold hold, ResourceLocation skill) {}

    private final Map<String, SlotRule> slots;
    private final Set<ResourceLocation> forbidden;

    /**
     * @param slots     the slots the mod has a skill of its own for
     * @param forbidden the skills no Sorcerer may have in any slot
     */
    public SkillSlotRules(Map<String, SlotRule> slots, Set<ResourceLocation> forbidden) {
        this.slots = Map.copyOf(slots);
        this.forbidden = Set.copyOf(forbidden);
    }

    /** The same slots with another list of forbidden skills. */
    public SkillSlotRules withForbidden(Set<ResourceLocation> skills) {
        return new SkillSlotRules(slots, skills);
    }

    // =====================================================================
    // Going from one path to the other
    // =====================================================================

    /**
     * What to write down when a player is found to be a Sorcerer for the first time.
     * <p>
     * A slot that already holds a skill only a Sorcerer has means a save from before the mod wrote
     * all slots down (December 2026). There the mod's skills are left out of the list, because an
     * empty slot is the likeliest thing they replaced. Nothing is marked as lent: the player may
     * have learned such a skill, so it leaves the slot later but stays learned.
     *
     * @param held        what the slots hold now
     * @param fromOldSave what such a save did remember, by slot
     */
    public HumanSkills remember(Map<String, ResourceLocation> held, Map<String, ResourceLocation> fromOldSave) {
        if (!holdsSorcererSkill(held)) {
            return new HumanSkills(held, Set.of());
        }
        Map<String, ResourceLocation> before = new HashMap<>(held);
        // remove(key, value) takes the entry out only when the slot holds exactly this skill.
        slots.forEach((slot, rule) -> before.remove(slot, rule.skill()));
        before.putAll(fromOldSave);
        return new HumanSkills(before, Set.of());
    }

    /** What the slots of a Sorcerer should hold, given what they hold now. */
    public Map<String, ResourceLocation> asSorcerer(Map<String, ResourceLocation> held) {
        Map<String, ResourceLocation> next = new HashMap<>(held);
        next.values().removeIf(forbidden::contains);
        slots.forEach((slot, rule) -> {
            if (rule.hold() == Hold.LOCKED) {
                next.put(slot, rule.skill());
            } else if (!forbids(rule.skill())) {
                next.putIfAbsent(slot, rule.skill());
            }
        });
        return next;
    }

    /**
     * What the slots of a player who has just turned Human should hold.
     * <ul>
     *   <li>A skill from before comes back, if the player still knows it.</li>
     *   <li>Where there was none, the mod's skill goes, and one the player put in stays.</li>
     *   <li>The rule puts no skill into a second slot: Epic Fight finds a slot by its skill.</li>
     * </ul>
     *
     * @param held   what the slots hold now
     * @param before what was written down
     * @param knows  whether a skill is on Epic Fight's list of learned skills
     */
    public Map<String, ResourceLocation> asHuman(Map<String, ResourceLocation> held, HumanSkills before, Predicate<ResourceLocation> knows) {
        Map<String, ResourceLocation> next = new HashMap<>();
        before.equipped().forEach((slot, skill) -> {
            // Lost while being a Sorcerer (a death in a world that takes skills, a command) and only lent since: not his.
            if (knows.test(skill) && !before.lent().contains(skill)) {
                next.put(slot, skill);
            }
        });
        held.forEach((slot, skill) -> {
            if (!next.containsKey(slot) && !next.containsValue(skill) && !isOfTheMod(slot, skill)) {
                next.put(slot, skill);
            }
        });
        return next;
    }

    /**
     * Keeps a Human within a limit for some slots, such as Epic Fight's for passive skills. What a
     * Sorcerer had put into empty slots goes, last slot first; what comes back from before stays,
     * even if that alone is more.
     *
     * @param counted the slots the limit is about, first to last
     * @param next    the answer of {@link #asHuman}
     */
    public static Map<String, ResourceLocation> atMost(int limit, List<String> counted, Map<String, ResourceLocation> next, HumanSkills before) {
        Map<String, ResourceLocation> kept = new HashMap<>(next);
        for (int i = counted.size() - 1; i >= 0; i--) {
            String slot = counted.get(i);
            if (counted.stream().filter(kept::containsKey).count() > limit && !Objects.equals(kept.get(slot), before.equipped().get(slot))) {
                kept.remove(slot);
            }
        }
        return kept;
    }

    /** The skills that go off the list of learned ones when the player turns Human. */
    public Set<ResourceLocation> forgottenByAHuman(HumanSkills before) {
        Set<ResourceLocation> gone = new HashSet<>(before.lent());
        slots.values().stream().filter(rule -> rule.hold() == Hold.LOCKED).map(SlotRule::skill).forEach(gone::add);
        return gone;
    }

    // =====================================================================
    // Keeping it
    // =====================================================================

    /**
     * True when a change of a locked slot must be refused: it holds the mod's skill and something
     * else, or nothing, is to take its place. The other way round too: the mod's skill does not
     * take the place of another one, or a command would cost a Human theirs.
     * <p>
     * The rule asks what the slot holds and not which path the player is on, because Epic Fight
     * also fills the slots while a save is being read, when the path may not be known yet. An
     * empty slot is open; {@link #asSorcerer} puts it right within a second.
     *
     * @param held the skill in the slot now, null for none
     * @param next the skill that is to go in, null for none. Epic Fight also puts a skill in again to reload it
     */
    public boolean refuses(String slot, @Nullable ResourceLocation held, @Nullable ResourceLocation next) {
        return isLocked(slot) && held != null && isOfTheMod(slot, held) != isOfTheMod(slot, next);
    }

    /** True for a skill no Sorcerer may equip, never for one the mod locks into a slot. The caller knows whether the player is one. */
    public boolean forbids(@Nullable ResourceLocation skill) {
        return skill != null && forbidden.contains(skill) && !isOnlyForSorcerers(skill);
    }

    /** True for a slot whose skill a Sorcerer cannot change. */
    public boolean isLocked(String slot) {
        return slots.containsKey(slot) && slots.get(slot).hold() == Hold.LOCKED;
    }

    /** True for a skill the mod lends to a Sorcerer whose slot is empty. */
    public boolean isLent(ResourceLocation skill) {
        return slots.containsValue(new SlotRule(Hold.LENT, skill));
    }

    /** True for a skill that only a Sorcerer can have. */
    public boolean isOnlyForSorcerers(@Nullable ResourceLocation skill) {
        return skill != null && slots.containsValue(new SlotRule(Hold.LOCKED, skill));
    }

    /** True when a slot holds a skill that only a Sorcerer can have. */
    public boolean holdsSorcererSkill(Map<String, ResourceLocation> held) {
        return held.values().stream().anyMatch(this::isOnlyForSorcerers);
    }

    /** True when this is the skill the mod itself puts into this slot. */
    public boolean isOfTheMod(String slot, @Nullable ResourceLocation skill) {
        return slots.containsKey(slot) && slots.get(slot).skill().equals(skill);
    }
}
