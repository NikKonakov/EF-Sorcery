package com.sorcery.epicfightsorcery.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;

/**
 * What a Sorcerer had in Epic Fight's skill slots while still Human, and what the mod has lent
 * since. It is no Sorcery progress but the player's own property: written down when the player
 * becomes a Sorcerer, and used up when they are Human again ({@code combat/guard/SorcererSkills}).
 *
 * @param equipped the skill in each slot, by the slot's name in Epic Fight's saves, such as
 *                 {@code "dodge"}. A slot that was empty is not in it
 * @param lent     the skills the player did not know before the mod put them into a slot. They
 *                 go off Epic Fight's list of learned skills again; a skill that is not in here
 *                 is the player's own and stays learned
 */
public record HumanSkills(Map<String, ResourceLocation> equipped, Set<ResourceLocation> lent) {

    public HumanSkills {
        equipped = Map.copyOf(equipped);
        lent = Set.copyOf(lent);
    }

    /**
     * Ids are saved as plain text, and one that is no valid id is skipped: a broken entry costs
     * that one skill and does not lock the player out of the world.
     */
    static final Codec<HumanSkills> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.unboundedMap(Codec.STRING, Codec.STRING).lenientOptionalFieldOf("equipped", Map.of()).forGetter(HumanSkills::equippedAsText),
        Codec.STRING.listOf().lenientOptionalFieldOf("lent", List.of()).forGetter(HumanSkills::lentAsText)
    ).apply(instance, HumanSkills::fromText));

    /** The same with one more skill on the list of lent ones. */
    public HumanSkills withLent(ResourceLocation skill) {
        Set<ResourceLocation> more = new HashSet<>(lent);
        more.add(skill);
        return new HumanSkills(equipped, more);
    }

    private static HumanSkills fromText(Map<String, String> equipped, List<String> lent) {
        Map<String, ResourceLocation> skills = new HashMap<>();
        equipped.forEach((slot, text) -> {
            // tryParse returns null instead of throwing when the text is not a valid id.
            ResourceLocation skill = ResourceLocation.tryParse(text);
            if (skill != null) {
                skills.put(slot, skill);
            }
        });
        return new HumanSkills(skills, lent.stream().map(ResourceLocation::tryParse).filter(skill -> skill != null).collect(Collectors.toSet()));
    }

    private Map<String, String> equippedAsText() {
        return equipped.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().toString()));
    }

    private List<String> lentAsText() {
        return lent.stream().map(ResourceLocation::toString).sorted().toList();
    }
}
