package com.sorcery.epicfightsorcery.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.sorcery.epicfightsorcery.combat.flash.FlashTries;
import com.sorcery.epicfightsorcery.combat.flash.ZoneView;
import com.sorcery.epicfightsorcery.progress.tree.SkillTree;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.Vows;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * Everything the mod remembers about one player. This is the single store of Sorcery state
 * (roadmap step 1.2); it exists so that no feature keeps its own copy of the path, cursed energy
 * or progress.
 * <p>
 * It lives on the server as a NeoForge data attachment (see {@code SorceryAttachments}). Other
 * code reaches it through {@link SorceryPlayers#get} and changes it with the setters here. The
 * player tick notices what changed and sends the update, so callers never send packets themselves.
 * <p>
 * Two groups of values:
 * <ul>
 *   <li><b>Progress</b> (path, path choice, cursed energy, relic, CE steps, the step on the style
 *       ladder with its counter and combat time, the old technique stage, feats, the book's
 *       "unseen progress" and "awakening unseen" flags) is permanent: it survives death.</li>
 *   <li><b>Meters</b> (Focus, the gauge of Black Flash, Zone) are lost on death, see {@link #clearOnDeath}.</li>
 * </ul>
 * Both groups are saved with the player, so logging out and back in changes nothing.
 * <p>
 * The class has no game logic and almost no Minecraft types, so it can be unit tested without
 * starting the game.
 */
public final class SorceryData {

    /** Game ticks in one minute. Combat time is counted in ticks and shown in minutes. */
    public static final int TICKS_PER_MINUTE = 20 * 60;

    // ---- Progress: kept on death ----
    private SorceryPath path = SorceryPath.HUMAN;
    private boolean pathChosen;
    /**
     * What a Sorcerer's Epic Fight skill slots held before, or null for a Human. It is not
     * Sorcery progress but the player's own property, kept here until they are Human again.
     */
    private HumanSkills humanSkills;
    /**
     * Only in a save from before {@link #humanSkills}: the guard skill, the one
     * thing such a save remembers. Null otherwise, and as soon as {@link #setHumanSkills} was called.
     */
    private ResourceLocation guardBeforeCeGuard;
    private float cursedEnergy;
    private boolean relicEaten;
    private final EnumSet<CeStep> ceSteps = EnumSet.noneOf(CeStep.class);
    private TechniqueStage techniqueStage = TechniqueStage.NONE;
    private final LinkedHashSet<ResourceLocation> feats = new LinkedHashSet<>();
    private final EnumMap<TechniqueStage, Integer> combatTicks = new EnumMap<>(TechniqueStage.class);
    /** Kills made by Divergent Fist's second impact while at the Spark stage. */
    private int techniqueKills;
    /** The fighting style of the bare hands. Chosen once in a while, kept on death like the path. */
    private FightingStyle fightingStyle = FightingStyle.DEFAULT;
    /** True once the player has chosen a style in the book. Until then the step Rhythm calls for it. */
    private boolean styleChosen;
    /** The step on the style ladder. One for all fighting styles. Every Sorcerer starts at Lag. */
    private StyleStep styleStep = StyleStep.LAG;
    /** How much of the next step's goal is done: kills, kills with the specials, clean kills. 0 again after each step. */
    private int styleCount;
    /** Ticks of real combat at each step of the style ladder: the second way to the next step. */
    private final EnumMap<StyleStep, Integer> styleCombatTicks = new EnumMap<>(StyleStep.class);
    /** Kills with each special at Echo, by the special's id: what Rhythm asks for ({@code combat/fist/SpecialKills}). */
    private final Map<String, Integer> specialKills = new LinkedHashMap<>();
    /** At Mastery: how near the first Black Flash is ({@code combat/flash/FlashStep}). */
    private FlashTries flashTries = FlashTries.NONE;
    /** Starts as true: a new player has not looked at the book yet, and the "!" icon tells them it exists. */
    private boolean unseenProgress = true;
    /** True from the awakening until the book is opened: the book then shows once how the path changes. */
    private boolean awakeningUnseen;
    /** What he has chosen on the book's page of the skill tree. */
    private SkillTree skillTree = SkillTree.EMPTY;

    // ---- Meters: cleared on death ----
    private float focus;
    /** The first Focus of a new Sorcerer is a gift that does not drain; true until the Focus first drops. Saved. */
    private boolean focusGift;
    /** A blow of this player has carried energy with the key once, so the line that shows the key is not needed. Saved. */
    private boolean knowsEnergyKey;
    private float flow;
    private int zoneTicksLeft;
    private int zoneChains;

    // ---- Not saved: whether the part only the book reads changed since the last sync ----
    private boolean progressDirty;

    /** A new player: Human, no cursed energy, no progress, empty meters, and a book not looked at yet. */
    public SorceryData() {}

    /**
     * Used only by {@link #CODEC} when a save is loaded. Every value goes through the same
     * clamping as the setters, so a hand-edited save cannot put a meter at 500%.
     */
    private SorceryData(SavedPath savedPath, float cursedEnergy, boolean relicEaten, List<String> ceStepIds,
                        TechniqueStage techniqueStage, List<String> featIds, Map<String, Integer> combatTicksByStageId,
                        SavedBook savedBook, SavedFocus savedFocus, float flow, int zoneTicksLeft, int zoneChains,
                        int techniqueKills, SavedStyle savedStyle) {
        this.path = savedPath.path();
        this.pathChosen = savedPath.chosen();
        this.humanSkills = savedPath.humanSkills().orElse(null);
        // tryParse returns null instead of throwing when the text is not a valid id.
        this.guardBeforeCeGuard = savedPath.guardBefore().map(ResourceLocation::tryParse).orElse(null);
        this.cursedEnergy = atLeastZero(cursedEnergy);
        this.relicEaten = relicEaten;
        for (String id : ceStepIds) {
            // An unknown step name (for example from a newer version of the mod) is skipped.
            CeStep.byId(id).ifPresent(this.ceSteps::add);
        }
        this.techniqueStage = techniqueStage;
        for (String id : featIds) {
            // tryParse returns null instead of throwing when the text is not a valid id.
            ResourceLocation feat = ResourceLocation.tryParse(id);
            if (feat != null) {
                this.feats.add(feat);
            }
        }
        combatTicksByStageId.forEach((id, ticks) -> {
            Optional<TechniqueStage> stage = TechniqueStage.byId(id);
            if (stage.isPresent() && ticks > 0) {
                this.combatTicks.put(stage.get(), ticks);
            }
        });
        this.unseenProgress = savedBook.unseenProgress();
        this.awakeningUnseen = savedBook.awakeningUnseen();
        this.skillTree = savedBook.skillTree();
        // A save written before the meter was renamed holds the value under "buffer", see FOCUS_FIELDS.
        this.focus = fraction(savedFocus.value());
        this.focusGift = savedFocus.gift();
        this.knowsEnergyKey = savedFocus.knowsEnergyKey();
        this.flow = fraction(flow);
        this.zoneTicksLeft = Math.max(0, zoneTicksLeft);
        this.zoneChains = this.zoneTicksLeft > 0 ? Math.max(0, zoneChains) : 0;
        this.techniqueKills = Math.max(0, techniqueKills);
        this.fightingStyle = savedStyle.fightingStyle();
        // A save from before the style ladder has no step: it is worked out from the old stage.
        // So is a step with a name this version does not know.
        this.styleStep = savedStyle.stepId().flatMap(StyleStep::byId).orElseGet(() -> StyleStep.fromOldStage(techniqueStage));
        this.styleChosen = savedStyle.chosen().orElse(false);
        if (savedStyle.chosen().isEmpty() && this.styleStep.isAtLeast(StyleStep.RHYTHM)) {
            // A save from before styles were chosen in the book: the player keeps the
            // style, the first choice is still open, and the book says that it has something new.
            this.unseenProgress = true;
        }
        // At Echo the count is the sum of the kills below; the ladder works it out at its next look. A save from
        // before Dec 26 has the hits of a clean series there, which mean nothing any more.
        this.styleCount = this.styleStep == StyleStep.ECHO ? 0 : Math.max(0, savedStyle.count());
        savedStyle.specialKills().forEach((id, kills) -> {
            if (kills > 0) {
                this.specialKills.put(id, kills);
            }
        });
        this.flashTries = savedStyle.flashTries();
        savedStyle.combatTicksByStepId().forEach((id, ticks) -> {
            Optional<StyleStep> step = StyleStep.byId(id);
            if (step.isPresent() && ticks > 0) {
                this.styleCombatTicks.put(step.get(), ticks);
            }
        });
    }

    // =====================================================================
    // Saving
    // =====================================================================

    private static final Codec<SorceryPath> PATH_CODEC =
        Codec.STRING.xmap(id -> SorceryPath.byId(id).orElse(SorceryPath.HUMAN), SorceryPath::id);

    private static final Codec<TechniqueStage> STAGE_CODEC =
        Codec.STRING.xmap(id -> TechniqueStage.byId(id).orElse(TechniqueStage.NONE), TechniqueStage::id);

    private static final Codec<FightingStyle> STYLE_CODEC =
        Codec.STRING.xmap(id -> FightingStyle.byId(id).orElse(FightingStyle.DEFAULT), FightingStyle::id);

    /**
     * A number that may be missing from the save. "Missing" is {@link Optional#empty}, and an
     * empty value is not written at all. Focus uses it so that a save without the "focus" key
     * can be told apart from a save that holds 0.
     */
    private static final Codec<Optional<Float>> MAYBE_FLOAT = Codec.FLOAT.xmap(Optional::of, value -> value.orElse(0.0F));

    /**
     * Focus as it stands in a save: under {@code "focus"}, or under the old key {@code "buffer"}
     * in a save from before the rename.
     */
    private record SavedFocus(Optional<Float> focus, Optional<Float> savedAsBuffer, boolean gift, boolean knowsEnergyKey) {
        /** The new key wins; with neither key the meter is empty. */
        float value() {
            return focus.or(() -> savedAsBuffer).orElse(0.0F);
        }
    }

    /**
     * The two keys of Focus as one entry of {@link #CODEC}. A "map codec" is a codec for some
     * keys of a map and not for a whole value: used inside a group it reads and writes its keys
     * next to the group's other keys, so the save file looks the same as with two separate
     * lines. They are one entry because a group holds at most 16, and the data has 17 keys.
     * <p>
     * An empty value is not written (it equals the default), which is why {@code "buffer"} is
     * read but never written: the getter in {@link #CODEC} always leaves it empty.
     */
    private static final MapCodec<SavedFocus> FOCUS_FIELDS = RecordCodecBuilder.mapCodec(instance -> instance.group(
        MAYBE_FLOAT.lenientOptionalFieldOf("focus", Optional.empty()).forGetter(SavedFocus::focus),
        MAYBE_FLOAT.lenientOptionalFieldOf("buffer", Optional.<Float>empty()).forGetter(SavedFocus::savedAsBuffer),
        // The two yes or no of the new rules of the Focus stand with it, for the reason given above.
        Codec.BOOL.lenientOptionalFieldOf("focus_gift", false).forGetter(SavedFocus::gift),
        Codec.BOOL.lenientOptionalFieldOf("knows_energy_key", false).forGetter(SavedFocus::knowsEnergyKey)
    ).apply(instance, SavedFocus::new));

    /** The two flags of the book and what was chosen in it as one entry of {@link #CODEC}, for the same reason as {@link #FOCUS_FIELDS}. */
    private record SavedBook(boolean unseenProgress, boolean awakeningUnseen, SkillTree skillTree) {
    }

    private static final MapCodec<SavedBook> BOOK_FIELDS = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.BOOL.lenientOptionalFieldOf("unseen_progress", true).forGetter(SavedBook::unseenProgress),
        Codec.BOOL.lenientOptionalFieldOf("awakening_unseen", false).forGetter(SavedBook::awakeningUnseen),
        // A save from before the tree has none: all points of his step are there to be placed.
        SkillTree.CODEC.lenientOptionalFieldOf("skill_tree", SkillTree.EMPTY).forGetter(SavedBook::skillTree)
    ).apply(instance, SavedBook::new));

    /** A text that may be missing from the save, like {@link #MAYBE_FLOAT}. */
    private static final Codec<Optional<String>> MAYBE_TEXT = Codec.STRING.xmap(Optional::of, value -> value.orElse(""));

    /** A yes or no that may be missing from the save, like {@link #MAYBE_FLOAT}. */
    private static final Codec<Optional<Boolean>> MAYBE_BOOL = Codec.BOOL.xmap(Optional::of, value -> value.orElse(false));

    /**
     * What the save holds about the path: the path, whether it was chosen in the book, and the
     * Epic Fight skills that wait for the player to be Human again.
     *
     * @param guardBefore how a save from before {@code human_skills} remembers one of them
     */
    private record SavedPath(SorceryPath path, boolean chosen, Optional<HumanSkills> humanSkills, Optional<String> guardBefore) {
    }

    /** The four keys of the path as one entry of {@link #CODEC}, for the same reason as {@link #FOCUS_FIELDS}. */
    private static final MapCodec<SavedPath> PATH_FIELDS = RecordCodecBuilder.mapCodec(instance -> instance.group(
        PATH_CODEC.lenientOptionalFieldOf("path", SorceryPath.HUMAN).forGetter(SavedPath::path),
        Codec.BOOL.lenientOptionalFieldOf("path_chosen", false).forGetter(SavedPath::chosen),
        HumanSkills.CODEC.lenientOptionalFieldOf("human_skills").forGetter(SavedPath::humanSkills),
        MAYBE_TEXT.lenientOptionalFieldOf("guard_before_ce_guard", Optional.<String>empty()).forGetter(SavedPath::guardBefore)
    ).apply(instance, SavedPath::new));

    /**
     * What the save holds about the bare-hand style: the fighting style, the step on the style
     * ladder, the counter toward the next step, the combat time at each step, and whether the
     * player has chosen the style in the book.
     *
     * @param stepId empty in a save written before the style ladder existed
     * @param chosen empty in a save written before the book offered the choice
     */
    private record SavedStyle(FightingStyle fightingStyle, Optional<String> stepId, int count,
                              Map<String, Integer> combatTicksByStepId, Optional<Boolean> chosen, Map<String, Integer> specialKills,
                              FlashTries flashTries) {
    }

    private static final Codec<FlashTries> TRIES_CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.INT.lenientOptionalFieldOf("counted", 0).forGetter(FlashTries::counted),
        Codec.FLOAT.lenientOptionalFieldOf("weighed", 0.0F).forGetter(FlashTries::weighed),
        Codec.STRING.lenientOptionalFieldOf("last_blow", "").forGetter(FlashTries::lastBlow),
        Codec.INT.lenientOptionalFieldOf("last_at", 0).forGetter(FlashTries::lastAt)
    ).apply(instance, FlashTries::new));

    /**
     * The keys of the style as one entry of {@link #CODEC}, for the same reason as
     * {@link #FOCUS_FIELDS}: a group holds at most 16 entries.
     */
    private static final MapCodec<SavedStyle> STYLE_FIELDS = RecordCodecBuilder.mapCodec(instance -> instance.group(
        STYLE_CODEC.lenientOptionalFieldOf("fighting_style", FightingStyle.DEFAULT).forGetter(SavedStyle::fightingStyle),
        MAYBE_TEXT.lenientOptionalFieldOf("style_step", Optional.<String>empty()).forGetter(SavedStyle::stepId),
        Codec.INT.lenientOptionalFieldOf("style_count", 0).forGetter(SavedStyle::count),
        Codec.unboundedMap(Codec.STRING, Codec.INT).lenientOptionalFieldOf("style_combat_ticks", Map.of()).forGetter(SavedStyle::combatTicksByStepId),
        MAYBE_BOOL.lenientOptionalFieldOf("style_chosen", Optional.<Boolean>empty()).forGetter(SavedStyle::chosen),
        // New on Dec 26. A save without it has no kills, and its step is kept.
        Codec.unboundedMap(Codec.STRING, Codec.INT).lenientOptionalFieldOf("special_kills", Map.of()).forGetter(SavedStyle::specialKills),
        TRIES_CODEC.lenientOptionalFieldOf("flash_tries", FlashTries.NONE).forGetter(SavedStyle::flashTries)
    ).apply(instance, SavedStyle::new));

    /**
     * How the data is written to and read from the player's save file.
     * <p>
     * Each line names its key once, and that one name is used for both writing and reading. This
     * is what prevents the 2025 bug where cursed energy was saved under one key and loaded from
     * another, so it came back as 0.
     * <p>
     * {@code lenientOptionalFieldOf} means: if the key is missing or holds garbage, use the
     * default instead of failing. NeoForge throws when an attachment fails to load, which would
     * lock a player out of the world, so a broken value falls back to its default here.
     * <p>
     * NeoForge also uses this codec to copy the data to the new player entity on respawn (it
     * writes and re-reads it), so a field that is missing here is lost on death as well as on
     * relog. {@code SorceryDataTest} fails if a field is left out.
     * <p>
     * One key is read but never written: {@code "buffer"}. Focus was called Buffer until
     * December 2026 and was saved under that key. A save that has no {@code "focus"} key yet
     * takes the value from {@code "buffer"}; the next save writes {@code "focus"} only.
     */
    public static final Codec<SorceryData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        PATH_FIELDS.forGetter(data -> new SavedPath(data.path, data.pathChosen, Optional.ofNullable(data.humanSkills),
            Optional.ofNullable(data.guardBeforeCeGuard).map(ResourceLocation::toString))),
        Codec.FLOAT.lenientOptionalFieldOf("cursed_energy", 0.0F).forGetter(data -> data.cursedEnergy),
        Codec.BOOL.lenientOptionalFieldOf("relic_eaten", false).forGetter(data -> data.relicEaten),
        Codec.STRING.listOf().lenientOptionalFieldOf("ce_steps", List.of()).forGetter(SorceryData::ceStepIds),
        STAGE_CODEC.lenientOptionalFieldOf("technique_stage", TechniqueStage.NONE).forGetter(data -> data.techniqueStage),
        Codec.STRING.listOf().lenientOptionalFieldOf("feats", List.of()).forGetter(SorceryData::featIds),
        Codec.unboundedMap(Codec.STRING, Codec.INT).lenientOptionalFieldOf("combat_ticks", Map.of()).forGetter(SorceryData::combatTicksByStageId),
        BOOK_FIELDS.forGetter(data -> new SavedBook(data.unseenProgress, data.awakeningUnseen, data.skillTree)),
        FOCUS_FIELDS.forGetter(data -> new SavedFocus(Optional.of(data.focus), Optional.empty(), data.focusGift, data.knowsEnergyKey)),
        Codec.FLOAT.lenientOptionalFieldOf("flow", 0.0F).forGetter(data -> data.flow),
        Codec.INT.lenientOptionalFieldOf("zone_ticks_left", 0).forGetter(data -> data.zoneTicksLeft),
        Codec.INT.lenientOptionalFieldOf("zone_chains", 0).forGetter(data -> data.zoneChains),
        Codec.INT.lenientOptionalFieldOf("technique_kills", 0).forGetter(data -> data.techniqueKills),
        STYLE_FIELDS.forGetter(data -> new SavedStyle(data.fightingStyle, Optional.of(data.styleStep.id()), data.styleCount,
            data.styleCombatTicksByStepId(), Optional.of(data.styleChosen), new LinkedHashMap<>(data.specialKills), data.flashTries))
    ).apply(instance, SorceryData::new));

    private List<String> ceStepIds() {
        List<String> ids = new ArrayList<>();
        for (CeStep step : ceSteps) {
            ids.add(step.id());
        }
        return ids;
    }

    private List<String> featIds() {
        List<String> ids = new ArrayList<>();
        for (ResourceLocation feat : feats) {
            ids.add(feat.toString());
        }
        return ids;
    }

    private Map<String, Integer> combatTicksByStageId() {
        Map<String, Integer> byId = new LinkedHashMap<>();
        combatTicks.forEach((stage, ticks) -> byId.put(stage.id(), ticks));
        return byId;
    }

    private Map<String, Integer> styleCombatTicksByStepId() {
        Map<String, Integer> byId = new LinkedHashMap<>();
        styleCombatTicks.forEach((step, ticks) -> byId.put(step.id(), ticks));
        return byId;
    }

    // =====================================================================
    // Progress
    // =====================================================================

    public SorceryPath getPath() {
        return path;
    }

    /** Sets the path and nothing else. To make a player a Sorcerer the normal way, use {@link #awaken}. */
    public void setPath(SorceryPath newPath) {
        // A null would be stored without complaint and then break the save of this player.
        path = Objects.requireNonNull(newPath, "newPath");
    }

    public boolean isSorcerer() {
        return path == SorceryPath.SORCERER;
    }

    /**
     * True once the player has used the one-time path choice in the book (step 7.2). Awakening
     * through a relic does not set it; only the book's choice does.
     */
    public boolean hasChosenPath() {
        return pathChosen;
    }

    public void setPathChosen(boolean chosen) {
        if (pathChosen != chosen) {
            pathChosen = chosen;
            progressDirty = true;
        }
    }

    /**
     * What the Epic Fight skill slots of a Sorcerer held before. Empty for a Human, and for a
     * Sorcerer whose slots were not looked at yet. {@code combat/guard/SorcererSkills} is the only
     * code that uses it.
     */
    public Optional<HumanSkills> getHumanSkills() {
        return Optional.ofNullable(humanSkills);
    }

    /** Writes the skills down, or forgets them with {@link Optional#empty}. Clients are not told: only the server uses it. */
    public void setHumanSkills(Optional<HumanSkills> skills) {
        humanSkills = skills.orElse(null);
        guardBeforeCeGuard = null;
    }

    /** The guard skill a save from before {@link #getHumanSkills} remembers. Empty in every other case. */
    public Optional<ResourceLocation> getGuardBeforeCeGuard() {
        return Optional.ofNullable(guardBeforeCeGuard);
    }

    /**
     * Turns the player into an awakened Sorcerer: path Sorcerer plus Reinforcement, the first CE
     * step, which the design gives at awakening. The technique stage is not touched.
     * <p>
     * The awakening (step 5.6), the book's path choice (step 7.2) and {@code /sorcery path
     * sorcerer} all call this, so "awakened" means the same thing everywhere.
     *
     * @return true when the player became a Sorcerer by this call; false for one who was a Sorcerer already.
     *         The three callers give a new Sorcerer the first Focus ({@code FocusCharge.firstFocus})
     */
    public boolean awaken() {
        boolean becomesOne = !isSorcerer();
        if (becomesOne) {
            awakeningUnseen = true;
            progressDirty = true;
        }
        setPath(SorceryPath.SORCERER);
        unlockCeStep(CeStep.REINFORCEMENT);
        return becomesOne;
    }

    /**
     * True when this player's bare hands should use the Divergent Fist moveset. In v0.1 every
     * Sorcerer has Divergent Fist, so this is the same as {@link #isSorcerer}. It is its own
     * method because later versions give Sorcerers different techniques.
     */
    public boolean usesDivergentFist() {
        return isSorcerer();
    }

    /**
     * The fighting style of this player's bare hands. It is kept for a Human too, so a player who
     * becomes a Sorcerer again finds it as it was, but it only does something while
     * {@link #usesDivergentFist} is true.
     */
    public FightingStyle getFightingStyle() {
        return fightingStyle;
    }

    /** Sets the fighting style. */
    public void setFightingStyle(FightingStyle style) {
        fightingStyle = Objects.requireNonNull(style, "style");
    }

    /**
     * True once the player has chosen a fighting style in the book, also when they stayed with the
     * one they had. {@code combat/fist/StyleChoice} is the only game code that sets it.
     */
    public boolean isStyleChosen() {
        return styleChosen;
    }

    public void setStyleChosen(boolean chosen) {
        if (styleChosen != chosen) {
            styleChosen = chosen;
            progressDirty = true;
        }
    }

    // ---- The style ladder ----

    /** The step on the style ladder: how many second impacts one full Focus holds. One for all fighting styles. */
    public StyleStep getStyleStep() {
        return styleStep;
    }

    /**
     * Sets the step. The counter toward the next step starts from zero, because each goal
     * counts only while it is the next one. Going up is something new to read in the book.
     * Below Rhythm no style was chosen yet, so whoever is set back there is called again later.
     */
    public void setStyleStep(StyleStep newStep) {
        Objects.requireNonNull(newStep, "newStep");
        if (styleStep != newStep) {
            if (newStep.ordinal() > styleStep.ordinal()) {
                unseenProgress = true;
            }
            styleStep = newStep;
            styleChosen &= newStep.isAtLeast(StyleStep.RHYTHM);
            styleCount = 0;
            specialKills.clear();
            flashTries = FlashTries.NONE;
            progressDirty = true;
        }
    }

    /**
     * How much of the next step's goal is done. What is counted depends on the step: kills by
     * the second impact, kills with the specials (the sum of {@link #getSpecialKills}, as far as
     * each one counts), clean kills of a Cursed mob.
     * The player's own client is told, so the book can show it grow.
     */
    public int getStyleCount() {
        return styleCount;
    }

    public void setStyleCount(int count) {
        int clamped = Math.max(0, count);
        if (styleCount != clamped) {
            styleCount = clamped;
            progressDirty = true;
        }
    }

    /** Kills with each special at this step, by the special's id. The returned map cannot be changed. */
    public Map<String, Integer> getSpecialKills() {
        return Collections.unmodifiableMap(specialKills);
    }

    /** One more kill with this special. The count of one special never goes back; only a new step clears them all. */
    public void addSpecialKill(String specialId) {
        specialKills.merge(specialId, 1, Integer::sum);
        progressDirty = true;
    }

    /** Forgets the kills with every special: the step's goal starts from zero. */
    public void clearSpecialKills() {
        if (!specialKills.isEmpty()) {
            specialKills.clear();
            progressDirty = true;
        }
    }

    /** At Mastery: how near the first Black Flash is. His own game is not told: it is a secret. */
    public FlashTries getFlashTries() {
        return flashTries;
    }

    public void setFlashTries(FlashTries tries) {
        flashTries = Objects.requireNonNull(tries, "tries");
    }

    /** Ticks of real combat spent at {@code step}. 20 ticks are one second. */
    public int getStyleCombatTicks(StyleStep step) {
        return styleCombatTicks.getOrDefault(step, 0);
    }

    /** The same as {@link #getStyleCombatTicks}, in minutes. */
    public float getStyleCombatMinutes(StyleStep step) {
        return getStyleCombatTicks(step) / (float) TICKS_PER_MINUTE;
    }

    /** Adds combat time to a step of the style ladder. */
    public void addStyleCombatTicks(StyleStep step, int ticks) {
        setStyleCombatTicks(step, getStyleCombatTicks(step) + ticks);
    }

    /**
     * Sets the combat time of a step. The player's own client is told the whole minutes of the
     * step they are on, so it hears of this only when a minute is full.
     */
    public void setStyleCombatTicks(StyleStep step, int ticks) {
        int before = getStyleCombatTicks(step);
        if (ticks > 0) {
            styleCombatTicks.put(step, ticks);
        } else {
            styleCombatTicks.remove(step);
        }
        if (step == styleStep && before / TICKS_PER_MINUTE != Math.max(0, ticks) / TICKS_PER_MINUTE) {
            progressDirty = true;
        }
    }

    /** The cursed energy (CE) the player holds right now. Never negative. */
    public float getCursedEnergy() {
        return cursedEnergy;
    }

    /**
     * Sets the cursed energy. A negative value becomes 0. There is no upper limit here on
     * purpose: the capacity ({@code ceCapacity} of the balance profile) is applied where cursed energy is gained
     * ({@code CeModel.add}), so an admin can still set any amount with {@code /sorcery energy}.
     */
    public void setCursedEnergy(float amount) {
        cursedEnergy = atLeastZero(amount);
    }

    /** True once this player has eaten a Cursed Relic. A relic is useful only once per player. */
    public boolean hasEatenRelic() {
        return relicEaten;
    }

    public void setRelicEaten(boolean eaten) {
        if (relicEaten != eaten) {
            relicEaten = eaten;
            progressDirty = true;
        }
    }

    /** The unlocked CE steps. The returned set cannot be changed; use {@link #unlockCeStep}. */
    public Set<CeStep> getCeSteps() {
        return Collections.unmodifiableSet(ceSteps);
    }

    public boolean hasCeStep(CeStep step) {
        return ceSteps.contains(step);
    }

    /** Unlocks a CE step. Returns true only the first time, so callers can show a toast once. */
    public boolean unlockCeStep(CeStep step) {
        boolean added = ceSteps.add(step);
        if (added) {
            unseenProgress = true;
            progressDirty = true;
        }
        return added;
    }

    public TechniqueStage getTechniqueStage() {
        return techniqueStage;
    }

    public void setTechniqueStage(TechniqueStage newStage) {
        Objects.requireNonNull(newStage, "newStage");
        if (techniqueStage != newStage) {
            if (newStage.ordinal() > techniqueStage.ordinal()) {
                // Going up the ladder is something new to read in the book.
                unseenProgress = true;
                progressDirty = true;
            }
            techniqueStage = newStage;
        }
    }

    /** The feats this player has done, oldest first. The returned set cannot be changed; use {@link #grantFeat}. */
    public Set<ResourceLocation> getFeats() {
        return Collections.unmodifiableSet(feats);
    }

    public boolean hasFeat(ResourceLocation feat) {
        return feats.contains(feat);
    }

    /** Records a feat. Returns true only the first time, so a feat can never be granted twice. */
    public boolean grantFeat(ResourceLocation feat) {
        Objects.requireNonNull(feat, "feat");
        boolean added = feats.add(feat);
        if (added) {
            unseenProgress = true;
            progressDirty = true;
        }
        return added;
    }

    /** Ticks of real combat spent while the technique was at {@code stage}. 20 ticks are one second. */
    public int getCombatTicks(TechniqueStage stage) {
        return combatTicks.getOrDefault(stage, 0);
    }

    /** The same as {@link #getCombatTicks}, in minutes. */
    public float getCombatMinutes(TechniqueStage stage) {
        return getCombatTicks(stage) / (float) TICKS_PER_MINUTE;
    }

    /** Adds combat time to a stage. Clients are not told: combat time is a hidden value. */
    public void addCombatTicks(TechniqueStage stage, int ticks) {
        setCombatTicks(stage, getCombatTicks(stage) + ticks);
    }

    public void setCombatTicks(TechniqueStage stage, int ticks) {
        if (ticks > 0) {
            combatTicks.put(stage, ticks);
        } else {
            combatTicks.remove(stage);
        }
    }

    /**
     * Kills made by Divergent Fist's second impact while the technique was at the Spark stage.
     * Clients are not told: like combat time, it is a hidden value.
     */
    public int getTechniqueKills() {
        return techniqueKills;
    }

    public void setTechniqueKills(int kills) {
        techniqueKills = Math.max(0, kills);
    }

    /**
     * True while the Sorcery book has something the player has not looked at yet. It shows the
     * "!" icon (step 7.4).
     * <p>
     * A new player starts with it set, so the icon and the key next to it show until the book is
     * opened for the first time. That is the mod's hint that the book exists.
     * The data sets it by itself whenever a CE step opens, a feat is granted or the technique
     * stage goes up, so no feature can forget it. Opening the book clears it, see
     * {@link #markBookSeen}.
     */
    public boolean hasUnseenProgress() {
        return unseenProgress;
    }

    /** True from the awakening until the book is opened, which then shows it once. */
    public boolean isAwakeningUnseen() {
        return awakeningUnseen;
    }

    /** What he has chosen in the skill tree. Whether a skill is his is asked of {@code energy/skills/EnergySkill.has}, not here. */
    public SkillTree getSkillTree() {
        return skillTree;
    }

    /** Stores a choice as it is. Whether it is allowed is checked before, in {@code progress/tree/SkillTreeChanges}. */
    public void setSkillTree(SkillTree newTree) {
        Objects.requireNonNull(newTree, "newTree");
        if (!skillTree.equals(newTree)) {
            skillTree = newTree;
            progressDirty = true;
        }
    }

    /** The player has looked at the book: nothing in it is new any more. */
    public void markBookSeen() {
        if (unseenProgress || awakeningUnseen) {
            unseenProgress = false;
            awakeningUnseen = false;
            progressDirty = true;
        }
    }

    // =====================================================================
    // Meters
    // =====================================================================

    /** The charge held for the next hit, from 0 (empty) to 1 (full). */
    public float getFocus() {
        return focus;
    }

    public void setFocus(float value) {
        float next = fraction(value);
        if (next < focus) {
            // The gift is the first full bar. Once any of it is gone, by a blow, a death or a command, it is a Focus like every other.
            focusGift = false;
        }
        focus = next;
    }

    /**
     * The first Focus of a new Sorcerer: full, and it does not drain until it is used.
     * A first fight would show no late hit without it: one zombie does not fill the bar.
     */
    public void giveFirstFocus() {
        focus = 1.0F;
        focusGift = true;
    }

    /** True while the first Focus is still whole. {@code energy/focus/FocusCharge} lets no Focus leak while it is. */
    public boolean hasFocusGift() {
        return focusGift;
    }

    /** True once a blow of this player has carried energy with the key: the line that shows the key is gone for good. */
    public boolean knowsEnergyKey() {
        return knowsEnergyKey;
    }

    public void setKnowsEnergyKey(boolean knows) {
        knowsEnergyKey = knows;
    }

    /**
     * The gauge of Black Flash, from 0 to 1, saved under its first name, Flow. The rules are in {@code combat/flash/FlashGauge}, which
     * also tells the player's own client the value, with the lock of a full gauge.
     */
    public float getFlow() {
        return flow;
    }

    public void setFlow(float value) {
        flow = fraction(value);
    }

    public boolean isInZone() {
        return zoneTicksLeft > 0;
    }

    /** Ticks until the Zone ends, 0 when the player is not in the Zone. */
    public int getZoneTicksLeft() {
        return zoneTicksLeft;
    }

    /** How many Black Flashes were chained in the current Zone. */
    public int getZoneChains() {
        return zoneChains;
    }

    /**
     * Sets the Zone timer and chain count together. {@code ticksLeft} of 0 or less ends the Zone
     * and also resets the chain count.
     */
    public void setZone(int ticksLeft, int chains) {
        zoneTicksLeft = Math.max(0, ticksLeft);
        zoneChains = zoneTicksLeft > 0 ? Math.max(0, chains) : 0;
    }

    /**
     * What death costs: the Focus, the gauge of Black Flash and an active Zone. All progress
     * stays. Called for the new player entity after a respawn.
     */
    public void clearOnDeath() {
        setFocus(0.0F);
        setFlow(0.0F);
        setZone(0, 0);
    }

    // =====================================================================
    // Debug helpers, used by the /sorcery command
    // =====================================================================

    /**
     * Back to a brand new player: Human, nothing unlocked, empty meters. One value stays: the
     * Epic Fight skills from before. The player is Human now, so they are about to be given back,
     * and forgetting them here would lose skills that are not the mod's.
     */
    public void reset() {
        path = SorceryPath.HUMAN;
        pathChosen = false;
        cursedEnergy = 0.0F;
        relicEaten = false;
        ceSteps.clear();
        techniqueStage = TechniqueStage.NONE;
        feats.clear();
        combatTicks.clear();
        techniqueKills = 0;
        fightingStyle = FightingStyle.DEFAULT;
        styleStep = StyleStep.LAG;
        styleChosen = false;
        styleCount = 0;
        specialKills.clear();
        flashTries = FlashTries.NONE;
        styleCombatTicks.clear();
        unseenProgress = true;
        awakeningUnseen = false;
        skillTree = SkillTree.EMPTY;
        focus = 0.0F;
        focusGift = false;
        knowsEnergyKey = false;
        flow = 0.0F;
        zoneTicksLeft = 0;
        zoneChains = 0;
        progressDirty = true;
    }

    /**
     * Gives every field a value that is easy to recognise and different from its default. The
     * save tests use it: fill, relog or die, then look at what is
     * left. When you add a field to this class, set it here too; {@code SorceryDataTest} fails
     * if you forget.
     */
    public void debugFill() {
        awaken();
        setPathChosen(true);
        ResourceLocation parrying = ResourceLocation.fromNamespaceAndPath("epicfight", "parrying");
        setHumanSkills(Optional.of(new HumanSkills(Map.of("guard", parrying), Set.of(ResourceLocation.fromNamespaceAndPath("epicfight", "step")))));
        // Only an old save has it. Set here so that the test of the save sees it come back.
        guardBeforeCeGuard = parrying;
        setCursedEnergy(42.0F);
        setRelicEaten(true);
        unlockCeStep(CeStep.CE_GUARD);
        setTechniqueStage(TechniqueStage.CONTROL);
        grantFeat(ResourceLocation.fromNamespaceAndPath("epicfight_sorcery", "debug_feat"));
        setCombatTicks(TechniqueStage.SPARK, 5 * TICKS_PER_MINUTE);
        setCombatTicks(TechniqueStage.CONTROL, 12 * TICKS_PER_MINUTE);
        setTechniqueKills(3);
        setFightingStyle(FightingStyle.BRACED);
        setStyleStep(StyleStep.RHYTHM);
        setStyleChosen(true);
        setStyleCount(4);
        // After the step: a new step forgets the kills of the one before.
        addSpecialKill("return_blow");
        setFlashTries(new FlashTries(3, 2.5F, "timed hit", 900));
        setStyleCombatTicks(StyleStep.LAG, 7 * TICKS_PER_MINUTE);
        setStyleCombatTicks(StyleStep.RHYTHM, 9 * TICKS_PER_MINUTE);
        // A new player starts with "unseen progress" set, so the recognisable test value is "seen".
        markBookSeen();
        awakeningUnseen = true;
        setSkillTree(SkillTree.ofIds(List.of("pierce", "ricochet"), List.of("redirect"), new Vows(EnumSet.of(AncientVow.STILL_CORE, AncientVow.WEIGHTLESSNESS), Optional.of(AncientVow.WEIGHTLESSNESS)), true));
        setFocus(0.75F);
        focusGift = true;
        knowsEnergyKey = true;
        setFlow(0.5F);
        setZone(100, 2);
    }

    // =====================================================================
    // Sync
    // =====================================================================

    /**
     * True when the progress part of the view (CE steps, feats, relic, path choice, the two flags of
     * the book, the numbers of the style ladder) has changed since the last {@link #clearSyncFlags}.
     * Everything else a client draws needs no mark: the player tick compares it with what was sent
     * last ({@link SyncPlan}).
     */
    public boolean needsProgressSync() {
        return progressDirty;
    }

    /** Called right after the progress part was sent to the player's client. */
    public void clearSyncFlags() {
        progressDirty = false;
    }

    /**
     * What the player's own client is told whenever it changes: the view without the progress part.
     * The values that are not stored here, such as the stance, "in combat" and the skill key, say no; the game adds
     * them ({@link SorceryView#withUnsaved}).
     */
    public SorceryView toUpdate() {
        return new SorceryView(path, techniqueStage, usesDivergentFist(), fightingStyle, styleStep, 0, EnergyShown.NONE, FlashShown.NONE, ZoneView.NONE, false, false, JumpShown.NONE,
            Optional.of(new SorceryView.Own(cursedEnergy, focus, false)), Optional.empty());
    }

    /**
     * The whole view for the player's own client, without the goals of the style ladder. They are
     * numbers of the config, which this class does not know; the game uses the version below.
     * Tests and code that does not show the ladder use this one.
     */
    public SorceryView toView() {
        return toView(0, 0, false, List.of());
    }

    /** {@link #toView(int, int, boolean, List)} for a goal that asks for no kills with specials. */
    public SorceryView toView(int styleGoal, int styleMinutesGoal, boolean showAllStyleGoals) {
        return toView(styleGoal, styleMinutesGoal, showAllStyleGoals, List.of());
    }

    /**
     * The whole view for the player's own client: {@link #toUpdate} with the progress part, which
     * holds CE steps, feats, the book's flags and the numbers of the style ladder. What other
     * players get is {@link SorceryView#forWatchers}.
     *
     * @param styleGoal           what the next step of the style ladder asks for, 0 at the last step
     * @param styleMinutesGoal    how many minutes of real combat at this step also open the next one
     * @param showAllStyleGoals   true lets the book show the words of every goal, for testing
     * @param specials            the specials the next step asks kills with, each with its count; empty when it asks for none
     */
    public SorceryView toView(int styleGoal, int styleMinutesGoal, boolean showAllStyleGoals, List<SorceryView.SpecialCount> specials) {
        // Only the numbers of the next goal travel. What the steps after it ask for has no
        // place in the view, so a client cannot be told by accident.
        SorceryView.Style style = new SorceryView.Style(styleCount, styleGoal,
            getStyleCombatTicks(styleStep) / TICKS_PER_MINUTE, styleMinutesGoal, showAllStyleGoals, styleChosen, specials);
        return toUpdate().withProgress(Optional.of(new SorceryView.Progress(ceSteps, feats, relicEaten, pathChosen, unseenProgress,
            awakeningUnseen, style, skillTree)));
    }

    // =====================================================================
    // Small helpers
    // =====================================================================

    /** Keeps a meter between 0 and 1. NaN ("not a number", for example from 0/0) becomes 0. */
    private static float fraction(float value) {
        if (Float.isNaN(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }

    /** Never negative. NaN and infinity (for example from a division by zero) become 0. */
    private static float atLeastZero(float value) {
        if (!Float.isFinite(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, value);
    }
}
