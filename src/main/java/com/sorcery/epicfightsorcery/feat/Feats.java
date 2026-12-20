package com.sorcery.epicfightsorcery.feat;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;

/**
 * The feat registry (roadmap step 2.3): every feat of v0.1, in the order the book shows them.
 * <p>
 * It is a plain list, not a NeoForge registry: v0.1 has seven feats and all of them are the
 * mod's own. Code names a feat by its constant ({@code Feats.CE_GUARD}); the command and saved
 * data name it by id.
 * <p>
 * To give a player a feat, call {@link FeatGrants#earn} from the place that notices the moment.
 * This class only knows the list and what a feat opens.
 */
public final class Feats {
    private Feats() {}

    // The cursed energy track (design doc section 5). Reinforcement has no feat: it comes with awakening.
    public static final Feat CE_GUARD = opensStep("ce_guard", CeStep.CE_GUARD);
    public static final Feat CE_RUSH = opensStep("ce_rush", CeStep.CE_RUSH);
    public static final Feat BLACK_FLASH = opensStep("black_flash", CeStep.BLACK_FLASH);

    // The technique ladder (design doc section 7).
    public static final Feat SPARK = opensStage("spark", TechniqueStage.SPARK);
    public static final Feat CONTROL = opensStage("control", TechniqueStage.CONTROL);
    public static final Feat MASTERY = opensStage("mastery", TechniqueStage.MASTERY);
    public static final Feat MAXIMUM = opensStage("maximum", TechniqueStage.MAXIMUM);

    /** Every feat, in the order of the book's Feats tab. */
    public static final List<Feat> ALL = List.of(CE_GUARD, CE_RUSH, BLACK_FLASH, SPARK, CONTROL, MASTERY, MAXIMUM);

    private static final Map<ResourceLocation, Feat> BY_ID = byId(ALL);

    /** Finds a feat by its id. Empty when no feat has that id. */
    public static Optional<Feat> byId(ResourceLocation id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    /** The ids of all feats, in book order. */
    public static List<ResourceLocation> ids() {
        List<ResourceLocation> ids = new ArrayList<>();
        for (Feat feat : ALL) {
            ids.add(feat.id());
        }
        return ids;
    }

    /**
     * Writes a feat into a player's data: records it and opens what it opens.
     * <p>
     * A feat is recorded once, so the answer is true only the first time. What the feat opens is
     * applied every time: if the feat was recorded earlier without its step (the command of
     * step 1.4 could do that), the step opens now. A technique stage only ever goes up.
     * <p>
     * This is the data half of a grant and has no Minecraft in it besides the id.
     * {@link FeatGrants} adds the rules and the toast.
     *
     * @return true when the player did not have the feat before
     */
    public static boolean award(SorceryData data, Feat feat) {
        boolean isNew = data.grantFeat(feat.id());
        feat.ceStep().ifPresent(data::unlockCeStep);
        feat.stage().ifPresent(stage -> {
            if (!data.getTechniqueStage().isAtLeast(stage)) {
                data.setTechniqueStage(stage);
            }
        });
        return isNew;
    }

    private static Feat opensStep(String path, CeStep step) {
        return new Feat(id(path), Optional.of(step), Optional.empty());
    }

    private static Feat opensStage(String path, TechniqueStage stage) {
        return new Feat(id(path), Optional.empty(), Optional.of(stage));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, path);
    }

    private static Map<ResourceLocation, Feat> byId(List<Feat> feats) {
        Map<ResourceLocation, Feat> map = new LinkedHashMap<>();
        for (Feat feat : feats) {
            if (map.put(feat.id(), feat) != null) {
                // Two feats with one id would silently share a single saved entry.
                throw new IllegalStateException("Two feats share the id " + feat.id());
            }
        }
        return map;
    }
}
