package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.GuardPunish;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.OrdinaryHit;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.skills.Rubble;
import com.sorcery.epicfightsorcery.energy.skills.Outburst;
import com.sorcery.epicfightsorcery.energy.skills.RubbleForm;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SorceryWeaponHits;
import com.sorcery.epicfightsorcery.world.entity.RubbleStone;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * All damage can be set in the config, for each balance profile on its own. These tests
 * change the numbers in the running server and look at the health an enemy without armor loses.
 * <p>
 * Every test sets the numbers, strikes and puts them back within one tick, so no other test ever sees them.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DamageConfigGameTests {

    private DamageConfigGameTests() {
    }

    private static final float HEALTH = 100.0F;
    private static final float CLOSE = 0.002F;

    /** The numbers no single blow shows: a splash, a fall and a wave have to be played ({@link #theFloorTheFallAndTheWaveHaveTheirNumbers}), the second heel and the burst too ({@link StrengthenedGameTests#theHeelOfTheAxeKickFallsTwice}, {@link BrawlerFormGameTests#theFinalBlowBurstsThroughHim}) and the storm for many ({@link TricksterFormGameTests#theStormMeetsEverybodyInFront}), and so has a ram that comes late ({@link StyleHitGameTests#aRamThatComesLateIsWeak}). */
    private static final Set<String> PLAYED = Set.of(DamageKey.LAST_HIT_SPLASH.path(), DamageKey.RAM_LATE.path(), DamageKey.ELBOW_PER_BLOCK.path(),
        DamageKey.ELBOW_MOST.path(), DamageKey.WAVE_OTHERS_SHARE.path(), DamageKey.HEEL_OTHERS_SHARE.path(), DamageKey.BURST_OTHERS_SHARE.path(),
        DamageKey.STORM_OTHERS_SHARE.path());

    // =====================================================================
    // Every blow
    // =====================================================================

    /**
     * Whoever adds a blow gives it a damage number. Every attack clip of the mod is one of the ordinary hits of a style,
     * its counter, or a special; a special cannot be made without a {@link SpecialHit}, and with that comes its number in
     * every profile, its tooltip and its place in the test below. A clip that is none of them would hit with a number
     * nobody can set.
     */
    @GameTest(template = "empty")
    public static void everyAttackClipHasADamageNumber(GameTestHelper helper) {
        Set<ResourceLocation> known = new HashSet<>();
        for (FightingStyle style : FightingStyle.values()) {
            List<StaticAnimation> ordinary = ordinaryClips(style);
            helper.assertTrue(ordinary.size() == OrdinaryHit.values().length,
                style.id() + " has " + ordinary.size() + " ordinary hits, and OrdinaryHit names " + OrdinaryHit.values().length + ": add the new one there");
            ordinary.forEach(clip -> known.add(clip.getRegistryName()));
        }
        // The second half of the ram has DamageKey.RAM_LATE.
        known.add(SorceryStyleHits.RAM_DRAG.registryName());
        // A hit with a weapon has the weapon's damage.
        SorceryWeaponHits.all().forEach(clip -> known.add(clip.registryName()));
        List<String> without = new ArrayList<>();
        Set<ResourceLocation> attacks = AnimationManager.getInstance().getAnimations(clip -> clip.registryName().getNamespace().equals(EpicFightSorcery.MOD_ID)
            && clip.get() instanceof AttackAnimation && !(clip.get() instanceof SpecialAnimation)).keySet();
        // The Punish deals its blow itself and is no attack of Epic Fight.
        Set<ResourceLocation> punishes = Arrays.stream(FightingStyle.values()).map(style -> SorceryDefense.of(style).punish().registryName()).collect(Collectors.toSet());
        List<ResourceLocation> missed = known.stream().filter(id -> !attacks.contains(id) && !punishes.contains(id)).toList();
        helper.assertTrue(missed.isEmpty(), "Epic Fight's list of clips has no attack " + missed + ", so it would miss a new one too");
        attacks.stream().filter(id -> !known.contains(id)).forEach(id -> without.add(id.getPath()));
        helper.assertTrue(without.isEmpty(), "attack clips without a damage number (AGENTS.md, \"A damage number\"): " + without);
        helper.succeed();
    }

    /** The series, the sprint, the air, the counter, the Punish and the Zone behind them: the order of {@link OrdinaryHit}. */
    private static List<StaticAnimation> ordinaryClips(FightingStyle style) {
        List<StaticAnimation> clips = new ArrayList<>();
        for (var clip : SorceryStyleHits.of(style).inEpicFightsOrder()) {
            clips.add(clip.get());
        }
        clips.add(SorceryDefense.of(style).answer().get());
        clips.add(SorceryDefense.of(style).punish().get());
        clips.add(SorceryDefense.of(style).zone().get());
        return clips;
    }

    /**
     * Every damage number of both profiles gets a value no other has. Then each blow is struck once and has to deal
     * exactly what its own numbers say: one that read a neighbour's number, the other profile's, or one fixed in the
     * code would deal something else. The new numbers count at once, and so does the other profile.
     */
    @GameTest(template = "empty")
    public static void everyDamageNumberIsTheDamageOfItsOwnBlow(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_damage", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        Map<String, ModConfigSpec.DoubleValue> numbers = damageNumbers();
        Map<String, Double> before = new LinkedHashMap<>();
        numbers.forEach((key, value) -> before.put(key, value.get()));
        BalanceProfile profileBefore = SorceryConfig.BALANCE.profile();
        List<String> wrong = new ArrayList<>();
        try {
            // First as the config is: the start values deal what the formula says, with no factor of Epic Fight's on top.
            strikeAll(helper, patch, new Book("as it was, ", profileBefore, numbers, new HashSet<>()), wrong);

            // All below 1, the most some of them may be, however many there are.
            double next = 0.3;
            for (ModConfigSpec.DoubleValue value : numbers.values()) {
                value.set(next);
                next += 0.69 / numbers.size();
            }
            for (BalanceProfile profile : BalanceProfile.values()) {
                SorceryConfig.BALANCE.useProfile(profile);
                Book book = new Book(profile.id() + ", ", profile, numbers, new HashSet<>());
                strikeAll(helper, patch, book, wrong);
                Set<String> untouched = new TreeSet<>();
                String section = "profile." + profile.id() + ".";
                numbers.keySet().stream().filter(key -> key.startsWith(section)).map(key -> key.substring(section.length()))
                    .filter(key -> !book.read().contains(key) && !PLAYED.contains(key)).forEach(untouched::add);
                if (!untouched.isEmpty()) {
                    wrong.add(profile.id() + ": no blow uses " + untouched);
                }
            }
        } finally {
            numbers.forEach((key, value) -> value.set(before.get(key)));
            SorceryConfig.BALANCE.useProfile(profileBefore);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            SorceryPlayers.get(player).reset();
        }
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + String.join("; ", wrong.subList(0, Math.min(8, wrong.size()))));
        helper.succeed();
    }

    /** Every value of the config that is a damage, by its key: those of {@link DamageKey} and what a cell of the Focus is worth. */
    private static Map<String, ModConfigSpec.DoubleValue> damageNumbers() {
        Map<String, ModConfigSpec.DoubleValue> numbers = new LinkedHashMap<>();
        for (ModConfigSpec.ConfigValue<?> value : SorceryConfig.all()) {
            String key = SorceryConfig.keyOf(value);
            if (key.startsWith("profile.") && (key.contains(".damage.") || key.endsWith(".secondImpactPunchFactor"))) {
                numbers.put(key, (ModConfigSpec.DoubleValue) value);
            }
        }
        return numbers;
    }

    /** Looks a number of one profile up by its key and remembers that somebody asked. */
    private record Book(String when, BalanceProfile profile, Map<String, ModConfigSpec.DoubleValue> numbers, Set<String> read) {
        float number(String key) {
            read.add(key);
            return numbers.get("profile." + profile.id() + "." + key).get().floatValue();
        }

        /** One plain punch of this style at this step of the ladder: a fist of 1. */
        float punch(FightingStyle style, StyleStep step) {
            return fist(step) * number("damage." + style.id() + ".everyBlow");
        }

        /** The same before the number of the style. */
        float fist(StyleStep step) {
            return (1.0F + number("damage.common.fistDamageBonus")) * number("damage.common.fistDamageMultiplier") * (float) profile.number(ProfileNumber.punchAt(step));
        }
    }

    /** Strikes with everything a Sorcerer has and compares with the formula in {@link DamageKey}. */
    private static void strikeAll(GameTestHelper helper, ServerPlayerPatch patch, Book book, List<String> wrong) {
        ServerPlayer player = patch.getOriginal();
        SorceryData data = SorceryPlayers.get(player);
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            String section = "damage." + style.id() + ".";

            List<StaticAnimation> clips = ordinaryClips(style);
            for (OrdinaryHit hit : OrdinaryHit.values()) {
                StaticAnimation clip = clips.get(hit.ordinal());
                compare(book, style.id() + " " + hit.key(), lostTo(helper, data, mob -> strike(patch, clip, mob)),
                    book.punch(style, data.getStyleStep()) * book.number(section + hit.key()), wrong);
            }

            for (SpecialHit hit : SpecialHit.values()) {
                if (hit.style() == style && !PutAside.is(hit)) {
                    // Which clip it is does not matter: the number goes by the blow. A special of its own each time, or everybody
                    // after the first would be one more in the crowd (SpecialHit.weakensInACrowd).
                    player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
                    float lost = lostTo(helper, data, mob ->
                        SpecialBlows.during(patch, hit, () -> strike(patch, SorcerySpecials.FINAL_BLOW.get(), mob)));
                    compare(book, hit.key(), lost, book.punch(style, data.getStyleStep()) * book.number(section + hit.key()), wrong);
                }
            }

            // One cell is worth as much as the punch of the step.
            for (StyleStep step : StyleStep.values()) {
                data.setStyleStep(step);
                float cell = TestPlayers.cells(player, 1.0F);
                compare(book, style.id() + " second impact at " + step.id(), lostTo(helper, data, mob -> DivergentFist.strike(player, mob, step, cell)),
                    book.fist(step) * book.number("steps.secondImpactPunchFactor") * book.number(section + "secondImpact"), wrong);
            }
        }

        for (RubbleForm form : RubbleForm.values()) {
            RubbleStone stone = SorceryEntities.RUBBLE_STONE.get().create(player.level());
            stone.isTornOutBy(player, form, Blocks.STONE.defaultBlockState());
            compare(book, "the Rubble, " + form.shownName(), lostTo(helper, data, mob -> Rubble.meets(stone, player, mob)),
                book.number(form.damage().path()), wrong);
        }
        compare(book, "the energy of an Outburst", lostTo(helper, data, mob -> Outburst.energyHurts(player, mob)), book.number(DamageKey.OUTBURST_ENERGY.path()), wrong);

        // Loot in the hand is still a fist (FocusCharge.carrierOf), so the same numbers count.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ROTTEN_FLESH));
        AttackAnimation first = SorceryStyleHits.of(data.getFightingStyle()).inEpicFightsOrder()[0].get();
        compare(book, "a punch with loot in the hand", lostTo(helper, data, mob -> strike(patch, first, mob)),
            book.punch(data.getFightingStyle(), data.getStyleStep()) * book.number("damage." + data.getFightingStyle().id() + ".hit1"), wrong);

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        data.setFocus(1.0F);
        compare(book, "a sword with energy", FocusCharge.spendOnHit(player, sword),
            book.number("damage.common.chargedHitDamage") * book.number("damage.common.efficiency"), wrong);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void compare(Book book, String blow, float dealt, float expected, List<String> wrong) {
        if (!(Math.abs(dealt - expected) < CLOSE)) {
            wrong.add(book.when() + blow + " dealt " + dealt + ", the numbers say " + expected);
        }
    }

    /** What an attack clip does when it meets somebody. */
    private static void strike(ServerPlayerPatch patch, StaticAnimation clip, LivingEntity target) {
        AttackAnimation attack = clip instanceof AttackAnimation ? (AttackAnimation) clip : null;
        EpicFightDamageSource blow = attack == null ? ((GuardPunish) clip).blow(patch) : attack.getEpicFightDamageSource(patch, target, attack.phases[0]);
        patch.attack(blow, target, InteractionHand.MAIN_HAND);
    }

    /** A new enemy for every blow: one who lies on the floor takes no second one. No Focus, so that no second impact comes later. */
    private static float lostTo(GameTestHelper helper, SorceryData data, Consumer<Mob> blow) {
        data.setFocus(0.0F);
        Mob mob = bare(helper, EntityType.ZOMBIE, 1.2);
        blow.accept(mob);
        float lost = HEALTH - mob.getHealth();
        mob.discard();
        return lost;
    }

    /** Somebody without armor, with a hundred points of health. */
    private static Mob bare(GameTestHelper helper, EntityType<? extends Mob> type, double ahead) {
        return withoutArmor(SpecialMoveGameTests.put(helper, type, ahead));
    }

    /** Takes a mob's armor off and gives it a hundred points of health, so that what it loses is the damage of the blow. */
    static Mob withoutArmor(Mob mob) {
        mob.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        mob.setHealth(HEALTH);
        return mob;
    }

    // =====================================================================
    // What has to be played
    // =====================================================================

    /** The Powerhouse's blow on the floor and its splash, the elbow drop with its fall, and the wave of a blow with Focus. */
    @GameTest(template = "empty")
    public static void theFloorTheFallAndTheWaveHaveTheirNumbers(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_floor_damage", FightingStyle.BRACED);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        SorceryPlayers.get(player).setFocus(0.0F);
        float punch = SorceryConfig.BALANCE.plainPunch(FightingStyle.BRACED, SorceryPlayers.get(player).getStyleStep());
        List<String> wrong = new ArrayList<>();

        with(Map.of(DamageKey.of(SpecialHit.GROUND_BLOW), 2.0, DamageKey.of(SpecialHit.GROUND_SPLASH), 0.5), () -> {
            Mob under = bare(helper, EntityType.ZOMBIE, 1.4);
            Mob beside = bare(helper, EntityType.HUSK, 2.8);
            SpecialMoveGameTests.play(patch, SpecialMove.GROUND_BLOW, time -> { });
            lost("the blow on the floor", under, 2.0F * punch, wrong);
            lost("its splash", beside, 0.5F * punch, wrong);
        });

        // Eight blocks: 1 + 8 x 0.5 = 5 punches, unless the limit is lower.
        Map<DamageKey, Double> fall = Map.of(DamageKey.of(SpecialHit.ELBOW_DROP), 1.0, DamageKey.of(SpecialHit.ELBOW_SPLASH), 0.25,
            DamageKey.ELBOW_PER_BLOCK, 0.5);
        for (double most : new double[] {50.0, 3.0}) {
            Map<DamageKey, Double> numbers = new LinkedHashMap<>(fall);
            numbers.put(DamageKey.ELBOW_MOST, most);
            with(numbers, () -> {
                Mob under = bare(helper, EntityType.ZOMBIE, 0.7);
                Mob beside = bare(helper, EntityType.HUSK, 2.9);
                dropFromEightBlocks(patch);
                lost("the elbow drop, at most " + most, under, (float) Math.min(most, 5.0) * punch, wrong);
                lost("its splash", beside, 0.25F * punch, wrong);
            });
        }

        SorceryPlayers.get(player).setStyleStep(StyleStep.MASTERY);
        // Every cell the move takes is worth one punch.
        float wave = SpecialCard.of(SpecialMove.GROUND_BLOW).focusCells() * SorceryConfig.divergentTuning().plainPunch().at(StyleStep.MASTERY) * SorceryConfig.BALANCE.numbers().secondImpactPunchFactor()
            * SorceryConfig.BALANCE.damage(DamageKey.secondImpact(FightingStyle.BRACED));
        for (double share : new double[] {0.5, 0.2}) {
            with(Map.of(DamageKey.WAVE_OTHERS_SHARE, share), () -> {
                SorceryPlayers.get(player).setFocus(1.0F);
                Mob near = bare(helper, EntityType.ZOMBIE, 1.4);
                Mob far = bare(helper, EntityType.HUSK, 6.6);
                SpecialMoveGameTests.play(patch, SpecialMove.GROUND_BLOW, time -> { });
                near.discard();
                lost("the wave with a share of " + share, far, (float) share * wave, wrong);
            });
        }

        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void lost(String blow, Mob mob, float expected, List<String> wrong) {
        float lost = HEALTH - mob.getHealth();
        mob.discard();
        if (!(Math.abs(lost - expected) < CLOSE)) {
            wrong.add(blow + " dealt " + lost + ", the numbers say " + expected);
        }
    }

    /** The elbow drop from high up, as in {@code SpecialMoveGameTests.theElbowWaitsForTheFloor}. */
    private static void dropFromEightBlocks(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        double floor = player.getY();
        player.setOnGround(false);
        player.setPos(player.getX(), floor + 8.0, player.getZ());
        patch.preTick();
        SpecialMoves.start(patch, SpecialMove.ELBOW_DROP);
        for (int tick = 0; tick < 30; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
        player.setPos(player.getX(), floor, player.getZ());
        player.setOnGround(true);
        for (int tick = 0; tick < 60; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
    }

    /** Runs something while the profile in use has these damage numbers, and puts the old ones back. */
    static void with(Map<DamageKey, Double> numbers, Runnable run) {
        Map<String, ModConfigSpec.DoubleValue> all = damageNumbers();
        String profile = "profile." + SorceryConfig.BALANCE.profile().id() + ".";
        Map<ModConfigSpec.DoubleValue, Double> before = new LinkedHashMap<>();
        try {
            numbers.forEach((key, number) -> {
                ModConfigSpec.DoubleValue value = all.get(profile + key.path());
                before.put(value, value.get());
                value.set(number);
            });
            run.run();
        } finally {
            before.forEach((value, number) -> value.set(number));
        }
    }
}
