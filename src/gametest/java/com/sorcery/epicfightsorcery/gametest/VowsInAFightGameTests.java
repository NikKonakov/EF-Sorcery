package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.AncientVowGameTests.done;
import static com.sorcery.epicfightsorcery.gametest.AncientVowGameTests.expect;
import static com.sorcery.epicfightsorcery.gametest.AncientVowGameTests.fights;
import static com.sorcery.epicfightsorcery.gametest.AncientVowGameTests.hurts;
import static com.sorcery.epicfightsorcery.gametest.AncientVowGameTests.leave;
import static com.sorcery.epicfightsorcery.gametest.AncientVowGameTests.near;
import static com.sorcery.epicfightsorcery.gametest.AncientVowGameTests.sorcerer;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.guard.ParryTimer.Verdict;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.vow.CrushingTide;
import com.sorcery.epicfightsorcery.energy.vow.Overtime;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** The three Ancient Vows that change how somebody fights: Blind Sight, Overtime and the Crushing Tide. How a vow is found and kept is in {@link AncientVowGameTests}. */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VowsInAFightGameTests {
    private VowsInAFightGameTests() {}

    private static final int TICKS_PER_SECOND = 20;

    /** What a blow with this clip takes from somebody who only stands there. */
    private static float blow(GameTestHelper helper, ServerPlayerPatch patch, AnimationAccessor<? extends StaticAnimation> clip) {
        Mob zombie = DefenseGameTests.toughZombie(helper, 1.5);
        float before = zombie.getHealth();
        zombie.hurt(patch.getDamageSource(clip, InteractionHand.MAIN_HAND), 8.0F);
        float taken = before - zombie.getHealth();
        zombie.discard();
        return taken;
    }

    private static boolean takes(ServerPlayer player, Holder<MobEffect> effect) {
        player.addEffect(new MobEffectInstance(effect, 200));
        boolean has = player.hasEffect(effect);
        player.removeEffect(effect);
        return has;
    }

    /** Somebody strikes at his raised guard. @param heldFor ticks since he raised it */
    private static boolean isHurt(GameTestHelper helper, ServerPlayerPatch patch, double ahead, int heldFor) {
        ServerPlayer player = patch.getOriginal();
        Mob zombie = DefenseGameTests.toughZombie(helper, ahead);
        DefenseGameTests.staminaPaysForBlocks(player);
        player.removeData(SorceryAttachments.PARRY_TIMER);
        patch.setStamina(patch.getMaxStamina());
        CeGuardGameTests.raiseGuard(helper, player);
        player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime() - heldFor, 0, true);
        boolean hurt = DefenseGameTests.blow(patch, zombie).dealtDamage();
        patch.resetHolding();
        zombie.discard();
        return hurt;
    }

    /** Blind Sight: no darkness, a longer parry, also of what comes from behind, harder counters, and no stone to throw. */
    @GameTest(template = "empty")
    public static void whoeverHearsTheBlowParriesItFromBehind(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = sorcerer(helper);
        ServerPlayer player = patch.getOriginal();
        AnimationAccessor<? extends StaticAnimation> counter = SorceryDefense.of(FightingStyle.STEP_IN).answer();
        int window = (int) Math.round(SorceryConfig.BALANCE.timingWindow(SorceryConfig.GUARD.parryWindowSeconds.get()) * TICKS_PER_SECOND);
        EnergySkillGameTests.tries(player, EnergySkill.RUBBLE);
        float plain = blow(helper, patch, Animations.FIST_AUTO1);
        float answer = blow(helper, patch, counter);
        expect(wrong, "darkness without the vow", true, takes(player, MobEffects.DARKNESS) && takes(player, MobEffects.BLINDNESS));
        expect(wrong, "a stone without the vow", true, EnergySkill.RUBBLE.has(player));
        expect(wrong, "hurt by a blow from behind without the vow", true, isHurt(helper, patch, -1.2, 0));
        isHurt(helper, patch, 1.2, window);
        expect(wrong, "a late block without the vow is a parry", false, CeGuardGameTests.lastVerdict(player) == Verdict.PARRIED);

        AncientVows.turnForTest(player, AncientVow.BLIND_SIGHT);
        expect(wrong, "darkness", false, takes(player, MobEffects.DARKNESS) || takes(player, MobEffects.BLINDNESS));
        expect(wrong, "another effect", true, takes(player, MobEffects.WEAKNESS));
        expect(wrong, "a stone", false, EnergySkill.RUBBLE.has(player));
        near(wrong, "a plain blow", plain, blow(helper, patch, Animations.FIST_AUTO1));
        float harder = blow(helper, patch, counter);
        expect(wrong, "a counter (" + answer + ", " + harder + ")", true, Math.abs(harder - answer * SorceryConfig.VOWS.blindSightCounterDamage.get()) < 0.05 * answer);
        expect(wrong, "hurt by one he parries", false, isHurt(helper, patch, -1.2, 0));
        expect(wrong, "hurt by one he only blocks", true, isHurt(helper, patch, -1.2, 100));
        isHurt(helper, patch, 1.2, window);
        expect(wrong, "a late block with the vow is a parry", true, CeGuardGameTests.lastVerdict(player) == Verdict.PARRIED);
        if (EnergySkill.RUBBLE.isOnFor(player)) {
            EnergySkillGameTests.tries(player, EnergySkill.RUBBLE);
        }
        leave(patch);
        done(helper, wrong);
    }

    private static void fightsFor(ServerPlayer player, double seconds, int opponents) {
        for (int tick = 0; tick < Math.round(seconds * TICKS_PER_SECOND); tick++) {
            Overtime.fights(player, true, opponents);
        }
    }

    /** Overtime: weak at the start, strong against one alone or late, and skills are dearer among three. */
    @GameTest(template = "empty")
    public static void aLongFightFreesHisStrength(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = sorcerer(helper);
        ServerPlayer player = patch.getOriginal();
        double sealed = SorceryConfig.VOWS.overtimeSealedPower.get();
        double open = SorceryConfig.VOWS.overtimePower.get();
        double sealedFor = SorceryConfig.VOWS.overtimeSealedSeconds.get();
        double lateFrom = SorceryConfig.VOWS.overtimeLateSeconds.get();
        float usual = blow(helper, patch, Animations.FIST_AUTO1);
        AncientVows.turnForTest(player, AncientVow.OVERTIME);

        double[] due = {sealed, open, 1.0, open};
        String[] when = {"at the start", "after the start against one", "after the start against two", "late against two"};
        for (int part = 0; part < due.length; part++) {
            if (part == 1) {
                fightsFor(player, sealedFor, 1);
            } else if (part == 2) {
                Overtime.fights(player, false, 0);
                fightsFor(player, sealedFor, 2);
            } else if (part == 3) {
                fightsFor(player, lateFrom - sealedFor, 2);
            }
            float now = blow(helper, patch, Animations.FIST_AUTO1);
            expect(wrong, "a blow " + when[part] + " (" + usual + ", " + now + ")", true, Math.abs(now - usual * due[part]) < 0.05 * usual);
            Mob zombie = DefenseGameTests.toughZombie(helper, 2.0);
            near(wrong, "a skill " + when[part], 10.0 * due[part], hurts(player, zombie, 10.0F));
            zombie.discard();
            near(wrong, "the gauge " + when[part], Math.max(1.0, due[part]), Overtime.overtimeOnly(player));
        }

        float price = EnergySkill.OUTBURST.price();
        int crowd = SorceryConfig.VOWS.overtimeCrowd.get();
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        for (int enemy = 1; enemy <= crowd; enemy++) {
            fights(player);
            near(wrong, "the price among " + enemy, enemy < crowd ? price : price * SorceryConfig.VOWS.overtimeCrowdPrice.get(), EnergySkill.OUTBURST.priceFor(player));
        }
        FlashGauge.forget(player);
        leave(patch);
        done(helper, wrong);
    }

    /** How far the dodge back carries him, as Epic Fight is told when the clip begins. */
    private static double dodges(ServerPlayerPatch patch) {
        var step = SorceryDefense.of(FightingStyle.STEP_IN).step(DefenseMove.BACK).get();
        TransformSheet way = new TransformSheet();
        step.getProperty(ActionAnimationProperty.COORD_SET_BEGIN).orElseThrow().set(step, patch, way);
        return Math.abs(way.getInterpolatedTranslation(step.getTotalTime()).z);
    }

    private static float missLasts(ServerPlayerPatch patch) {
        return SorcerySpecials.FINAL_BLOW.get().clock(patch).endlag();
    }

    private static boolean holdsHisShield(GameTestHelper helper, ServerPlayerPatch patch, float focus) {
        ServerPlayer player = patch.getOriginal();
        SorceryPlayers.get(player).setFocus(focus);
        // A second press in the same tick would take the first one back.
        player.removeData(SorceryAttachments.ENERGY_KEY);
        FocusCharge.setKeyHeld(player, true);
        Mob zombie = ChaseGameTests.zombieBehindAShield(helper);
        zombie.hurt(patch.getDamageSource(Animations.FIST_AUTO1, InteractionHand.MAIN_HAND), 8.0F);
        boolean holds = zombie.isBlocking();
        zombie.discard();
        FocusCharge.setKeyHeld(player, false);
        DivergentFist.forgetAfterDeath(player);
        return holds;
    }

    /** The Crushing Tide: on land a blow with Focus opens a guard; dodges are shorter, a heavy miss is longer, and there is no run. */
    @GameTest(template = "empty")
    public static void theWeightOfTheSeaBreaksAGuard(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = sorcerer(helper);
        ServerPlayer player = patch.getOriginal();
        EnergySkillGameTests.tries(player, EnergySkill.CURSED_SPRINT);
        double way = dodges(patch);
        float miss = missLasts(patch);
        expect(wrong, "the run without the vow", true, EnergySkill.CURSED_SPRINT.has(player));
        expect(wrong, "a shield against Focus without the vow", true, holdsHisShield(helper, patch, 1.0F));
        expect(wrong, "tired hands without the vow", true, takes(player, MobEffects.DIG_SLOWDOWN));

        AncientVows.turnForTest(player, AncientVow.CRUSHING_TIDE);
        near(wrong, "a dodge", way * SorceryConfig.VOWS.tideDodgeShare.get(), dodges(patch));
        near(wrong, "a heavy special that met nobody", miss + SorceryConfig.VOWS.tideMissLongerSeconds.get(), missLasts(patch));
        expect(wrong, "the run", false, EnergySkill.CURSED_SPRINT.has(player));
        expect(wrong, "a shield against Focus", false, holdsHisShield(helper, patch, 1.0F));
        expect(wrong, "a shield without Focus", true, holdsHisShield(helper, patch, 0.0F));
        expect(wrong, "tired hands", false, takes(player, MobEffects.DIG_SLOWDOWN));
        if (EnergySkill.CURSED_SPRINT.isOnFor(player)) {
            EnergySkillGameTests.tries(player, EnergySkill.CURSED_SPRINT);
        }
        leave(patch);
        done(helper, wrong);
    }

    /** In water he has the speed, the specials and the dodges of the land, and only as long as he keeps the vow. */
    @GameTest(template = "empty")
    public static void whoeverCarriesTheSeaFightsInIt(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = sorcerer(helper);
        ServerPlayer player = patch.getOriginal();
        BlockPos feet = player.blockPosition();
        player.level().setBlockAndUpdate(feet, Blocks.WATER.defaultBlockState());
        player.level().setBlockAndUpdate(feet.above(), Blocks.WATER.defaultBlockState());
        player.baseTick();
        expect(wrong, "he is in water", true, player.isInWater());
        double[] speed = new double[3];
        for (int vow = 0; vow < 3; vow++) {
            if (vow > 0) {
                AncientVows.turnForTest(player, AncientVow.CRUSHING_TIDE);
            }
            boolean kept = vow == 1;
            player.setOnGround(false);
            CrushingTide.walksInWater(player);
            speed[vow] = player.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);
            expect(wrong, "a special in water, vow " + kept, kept, SpecialPress.moveNow(patch).isPresent());
            // Epic Fight dodges off a floor only, so on that of the sea.
            player.setOnGround(true);
            expect(wrong, "a dodge in water, vow " + kept, kept, patch.getSkill(SkillSlots.DODGE).getSkill().isExecutableState(patch));
        }
        expect(wrong, "speed in water", List.of(0.0, 1.0, 0.0), List.of(speed[0], speed[1], speed[2]));
        player.level().setBlockAndUpdate(feet.above(), Blocks.AIR.defaultBlockState());
        player.level().setBlockAndUpdate(feet, Blocks.AIR.defaultBlockState());
        player.baseTick();
        leave(patch);
        done(helper, wrong);
    }
}
