package com.sorcery.epicfightsorcery.book;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * A stand-in for the saved player data of roadmap step 1.2.
 * <p>
 * It keeps each player's book state in the server's memory, so it survives
 * death but is lost when the world closes. That is enough to try the book in
 * game. Replace it through {@link SorceryBook#setSource} once step 1.2 lands,
 * then delete this class and {@link BookCommands}.
 */
public final class StandInBookDataSource implements BookDataSource {

    /**
     * The v0.1 feats from the design doc (sections 5 and 7), named after what
     * each one unlocks. Stand-in ids: step 2.3 (feat framework) owns the real
     * feat registry.
     */
    private static final List<String> FEAT_IDS = List.of(
            "ce_guard", "ce_rush", "black_flash",
            "spark", "control", "mastery", "maximum"
    );

    private final Map<UUID, BookState> states = new HashMap<>();

    @Override
    public BookState read(ServerPlayer player) {
        return this.states.computeIfAbsent(player.getUUID(), uuid -> newPlayerState());
    }

    @Override
    public void choosePath(ServerPlayer player, SorceryPath path) {
        BookState old = this.read(player);
        Set<CeStep> steps = EnumSet.noneOf(CeStep.class);
        steps.addAll(old.ceSteps());
        if (path == SorceryPath.SORCERER) {
            // Starting as Sorcerer: awakened, so Reinforcement is open (design doc section 3).
            steps.add(CeStep.REINFORCEMENT);
        }
        this.states.put(player.getUUID(),
                new BookState(path, true, steps, old.stage(), old.feats(), old.hasNew()));
    }

    @Override
    public void setHasNew(ServerPlayer player, boolean hasNew) {
        this.states.put(player.getUUID(), this.read(player).withHasNew(hasNew));
    }

    /** Forgets everyone. Called when the server stops, so a new world starts clean. */
    public void clear() {
        this.states.clear();
    }

    /** Test helper: back to a brand-new player who has not chosen a path. */
    public void reset(ServerPlayer player) {
        this.states.put(player.getUUID(), newPlayerState());
    }

    /**
     * Test helper: a Sorcerer part-way through v0.1, so every tab has
     * something to show. Two CE steps open, stage Spark, three feats done.
     */
    public void fillDemo(ServerPlayer player) {
        Set<String> doneFeats = Set.of("ce_guard", "spark", "black_flash");
        List<BookFeat> feats = new ArrayList<>();
        for (String id : FEAT_IDS) {
            feats.add(new BookFeat(featId(id), doneFeats.contains(id)));
        }
        this.states.put(player.getUUID(), new BookState(
                SorceryPath.SORCERER,
                true,
                EnumSet.of(CeStep.REINFORCEMENT, CeStep.CE_GUARD, CeStep.BLACK_FLASH),
                TechniqueStage.SPARK,
                feats,
                true));
    }

    private static BookState newPlayerState() {
        List<BookFeat> feats = new ArrayList<>();
        for (String id : FEAT_IDS) {
            feats.add(new BookFeat(featId(id), false));
        }
        return new BookState(SorceryPath.HUMAN, false, Set.of(), TechniqueStage.NONE, feats, false);
    }

    private static ResourceLocation featId(String path) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, path);
    }
}
