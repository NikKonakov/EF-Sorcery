package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.skills.BorrowedTime;
import com.sorcery.epicfightsorcery.energy.skills.BreakFree;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.Implosion;
import com.sorcery.epicfightsorcery.energy.skills.PhantomReach;
import com.sorcery.epicfightsorcery.energy.skills.Rebound;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.energy.skills.StartedSkills;
import com.sorcery.epicfightsorcery.energy.skills.StoredPulse;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * The variations of the skills: another form in place of the skill as it is. Each test gives the player the variation as the test menu does, so that
 * what it costs in the tree does not matter here ({@code SkillTreeGameTests} is about that).
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VariationGameTests {
    private VariationGameTests() {}

    private static final float CLOSE = 0.01F;
    private static final float BLOW = 3.0F;
    /** As much as a whole suit of diamond. */
    private static final double HEAVY_ARMOR = 20.0;
    private static final int MORE_TICKS_THAN_ANY_CLIP = 80;

    private static float energy(ServerPlayer player) {
        return SorceryPlayers.get(player).getCursedEnergy();
    }

    private static float price(EnergySkill skill) {
        return skill.price() * SorceryConfig.ceTuning().capacity();
    }

    /** A fighter with a full bar who tries this variation and holds the skill key. */
    private static ServerPlayerPatch tries(GameTestHelper helper, TestSwitch variation) {
        return tries(helper, variation, FightingStyle.values()[0]);
    }

    private static ServerPlayerPatch tries(GameTestHelper helper, TestSwitch variation, FightingStyle style) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_variations", style);
        ServerPlayer player = patch.getOriginal();
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        player.removeData(SorceryAttachments.STORED_PULSE);
        if (!variation.isOn(player)) {
            helper.assertTrue(variation.flip(player), "the switch did not give him " + variation.shownName());
        }
        SkillKey.setHeld(player, true);
        return patch;
    }

    private static void leave(ServerPlayerPatch patch, TestSwitch variation) {
        ServerPlayer player = patch.getOriginal();
        SkillKey.setHeld(player, false);
        if (variation.isOn(player)) {
            variation.flip(player);
        }
        DefenseGameTests.leave(patch);
    }

    private static Mob withoutArmor(Mob mob) {
        mob.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        return mob;
    }

    /** What a tough zombie has lost. Takes it out of the world. */
    private static float lostBy(Mob mob) {
        mob.discard();
        return mob.getMaxHealth() - mob.getHealth();
    }

    private static void struck(ServerPlayerPatch patch, Mob by) {
        patch.tryHurt(patch.getOriginal().damageSources().mobAttack(by), BLOW);
    }

    // =====================================================================
    // Stored pulse
    // =====================================================================

    /**
     * Two blows at the guard hurt nobody and are kept, each for the price. As the guard comes down both burst out at once at whoever stands ahead,
     * not at whoever stands behind.
     */
    @GameTest(template = "empty")
    public static void theGuardKeepsTheBlowsAndGivesThemBackAsItComesDown(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, TestSwitch.STORED_PULSE);
        ServerPlayer player = patch.getOriginal();
        Mob ahead = withoutArmor(DefenseGameTests.toughZombie(helper, 1.2));
        Mob behind = withoutArmor(DefenseGameTests.toughZombie(helper, -1.5));
        DefenseGameTests.raiseGuardForAPlainBlock(helper, patch);
        DefenseGameTests.staminaPaysForBlocks(player);
        float before = energy(player);
        SpecialFxPayload shownBefore = SpecialFx.lastSent();
        struck(patch, ahead);
        boolean drawn = DefenseGameTests.wasShown(FxMoment.BLOW_KEPT, shownBefore);
        struck(patch, ahead);
        StoredPulse.look(player);
        float held = StoredPulse.held(player);
        float paid = before - energy(player);
        boolean hurtNobody = ahead.getHealth() == ahead.getMaxHealth();

        shownBefore = SpecialFx.lastSent();
        patch.resetHolding();
        StoredPulse.look(player);
        boolean burst = DefenseGameTests.wasShown(FxMoment.PULSE_BURSTS, shownBefore);
        float left = StoredPulse.held(player);
        float aheadLost = lostBy(ahead);
        float behindLost = lostBy(behind);
        leave(patch, TestSwitch.STORED_PULSE);

        float meant = 2.0F * BLOW * SorceryConfig.ENERGY_SKILLS.storedPulseShare.get().floatValue();
        helper.assertTrue(drawn && hurtNobody && Math.abs(held - meant) < CLOSE && Math.abs(paid - 2.0F * price(EnergySkill.STORED_PULSE)) < CLOSE,
            "with the guard up: shown " + drawn + ", nobody hurt " + hurtNobody + ", it holds " + held + " of " + meant + ", paid " + paid);
        helper.assertTrue(burst && left == 0.0F && Math.abs(aheadLost - meant) < CLOSE && behindLost == 0.0F,
            "as it came down: shown " + burst + ", still held " + left + ", the one ahead lost " + aheadLost + " of " + meant + ", the one behind " + behindLost);
        helper.succeed();
    }

    /** A stun takes what the guard held, and nobody is hurt by it. */
    @GameTest(template = "empty")
    public static void whoIsStunnedInTheGuardLosesTheStoredPulse(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, TestSwitch.STORED_PULSE);
        ServerPlayer player = patch.getOriginal();
        Mob zombie = withoutArmor(DefenseGameTests.toughZombie(helper, 1.2));
        DefenseGameTests.raiseGuardForAPlainBlock(helper, patch);
        struck(patch, zombie);
        boolean held = StoredPulse.held(player) > 0.0F;
        patch.playAnimationInstantly(Animations.BIPED_HIT_LONG);
        patch.preTick();
        boolean stunned = patch.getEntityState().hurt();
        StoredPulse.look(player);
        float left = StoredPulse.held(player);
        float lost = lostBy(zombie);
        leave(patch, TestSwitch.STORED_PULSE);
        helper.assertTrue(held && stunned && left == 0.0F && lost == 0.0F,
            "it held something " + held + ", he was stunned " + stunned + ", it holds " + left + " after it, the zombie lost " + lost);
        helper.succeed();
    }

    // =====================================================================
    // Shock slow
    // =====================================================================

    /** Whoever strikes the guard is not hurt. He walks slower, and he strikes slower although a zombie has no attack speed of its own. */
    @GameTest(template = "empty")
    public static void whoStrikesTheGuardIsSlowed(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, TestSwitch.SHOCK_SLOW);
        ServerPlayer player = patch.getOriginal();
        Mob zombie = DefenseGameTests.toughZombie(helper, 1.2);
        LivingEntityPatch<?> his = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
        DefenseGameTests.raiseGuardForAPlainBlock(helper, patch);
        DefenseGameTests.staminaPaysForBlocks(player);
        double walked = zombie.getAttributeValue(Attributes.MOVEMENT_SPEED);
        float strikes = his.getAttackSpeed(InteractionHand.MAIN_HAND);
        float before = energy(player);
        SpecialFxPayload shownBefore = SpecialFx.lastSent();
        struck(patch, zombie);
        boolean shown = DefenseGameTests.wasShown(FxMoment.IS_SLOWED, shownBefore);
        float paid = before - energy(player);
        double walks = zombie.getAttributeValue(Attributes.MOVEMENT_SPEED) / walked;
        double strikesNow = his.getAttackSpeed(InteractionHand.MAIN_HAND) / strikes;
        zombie.removeEffect(SorceryEffects.SHOCK_SLOW);
        double after = his.getAttackSpeed(InteractionHand.MAIN_HAND) / strikes;
        float lost = lostBy(zombie);
        leave(patch, TestSwitch.SHOCK_SLOW);
        double meant = 1.0 - SorceryConfig.ENERGY_SKILLS.shockSlowShare.get();
        helper.assertTrue(shown && lost == 0.0F && Math.abs(paid - price(EnergySkill.SHOCK_SLOW)) < CLOSE
                && Math.abs(walks - meant) < CLOSE && Math.abs(strikesNow - meant) < CLOSE && Math.abs(after - 1.0) < CLOSE,
            "shown " + shown + ", the zombie lost " + lost + ", paid " + paid + ", he walks at " + walks + " and strikes at " + strikesNow
                + " of " + meant + ", without the mark at " + after);
        helper.succeed();
    }

    // =====================================================================
    // Crushing touch
    // =====================================================================

    /** The blow goes past a part of the armor, for one price in a swing. The one beside is not scratched, as he would be by the Pierce. */
    @GameTest(template = "empty")
    public static void aCrushingBlowGoesPastArmor(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, TestSwitch.CRUSHING_TOUCH);
        ServerPlayer player = patch.getOriginal();
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.values()[0]).combo().get(0);
        SkillKey.setHeld(player, false);
        TestSwitch.CRUSHING_TOUCH.flip(player);
        TestSwitch.PIERCE.flip(player);
        float bare = lostInArmor(helper, patch, hit, 0.0);
        float plain = lostInArmor(helper, patch, hit, HEAVY_ARMOR);
        TestSwitch.PIERCE.flip(player);
        TestSwitch.CRUSHING_TOUCH.flip(player);
        SkillKey.setHeld(player, true);
        float givenBack = givenBackForEachHealth(helper, patch, hit);
        float before = energy(player);
        float crushed = lostInArmor(helper, patch, hit, HEAVY_ARMOR);
        float paid = before - energy(player) + crushed * givenBack;
        leave(patch, TestSwitch.CRUSHING_TOUCH);
        double share = SorceryConfig.ENERGY_SKILLS.crushingTouchArmorIgnored.get();
        helper.assertTrue(bare > plain + 0.1F && Math.abs(crushed - (plain + (bare - plain) * share)) < 0.03F,
            "without armor a blow took " + bare + ", in heavy armor " + plain + ", a crushing one in heavy armor " + crushed);
        helper.assertTrue(Math.abs(paid - price(EnergySkill.CRUSHING_TOUCH)) < CLOSE, "the crushing blow cost " + paid);
        helper.succeed();
    }

    /** How much energy a point of damage gives back to whoever strikes: what a test has to add to know the price that was paid. */
    private static float givenBackForEachHealth(GameTestHelper helper, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        ServerPlayer player = patch.getOriginal();
        boolean held = SkillKey.isOn(player);
        SkillKey.setHeld(player, false);
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity() / 2.0F);
        float before = energy(player);
        Mob zombie = DefenseGameTests.toughZombie(helper, 1.0);
        swing(patch, hit);
        float given = (energy(player) - before) / lostBy(zombie);
        SkillKey.setHeld(player, held);
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        return given;
    }

    private static float lostInArmor(GameTestHelper helper, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit, double armor) {
        Mob zombie = DefenseGameTests.toughZombie(helper, 1.0);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(armor);
        swing(patch, hit);
        return lostBy(zombie);
    }

    /** The guard of another player loses more of its stamina to the blow. */
    @GameTest(template = "empty")
    public static void aCrushingBlowWearsAGuardDown(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, TestSwitch.CRUSHING_TOUCH);
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.values()[0]).combo().get(0);
        SkillKey.setHeld(patch.getOriginal(), false);
        StartedSkills.forget(patch.getOriginal());
        float plain = staminaOfAGuard(helper, patch, hit);
        SkillKey.setHeld(patch.getOriginal(), true);
        float crushed = staminaOfAGuard(helper, patch, hit);
        leave(patch, TestSwitch.CRUSHING_TOUCH);
        double times = SorceryConfig.ENERGY_SKILLS.crushingTouchGuardTimes.get();
        helper.assertTrue(plain > 0.0F && Math.abs(crushed - plain * times) < 0.05F,
            "a plain blow cost the guard " + plain + ", a crushing one " + crushed + " and not " + times + " times as much");
        helper.succeed();
    }

    private static float staminaOfAGuard(GameTestHelper helper, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        ServerPlayerPatch other = DefenseGameTests.fighter(helper, "sorcery_guards_himself", FightingStyle.values()[0]);
        ServerPlayer guarding = other.getOriginal();
        DefenseGameTests.raiseGuardForAPlainBlock(helper, other);
        DefenseGameTests.staminaPaysForBlocks(guarding);
        Vec3 place = SpecialMoveGameTests.FIELD.add(0.0, 0.0, 1.0);
        guarding.moveTo(place.x, place.y, place.z, 180.0F, 0.0F);
        guarding.setYBodyRot(180.0F);
        // Epic Fight asks the head which way a guard looks.
        guarding.setYHeadRot(180.0F);
        Vec3 field = SpecialMoveGameTests.FIELD;
        patch.getOriginal().moveTo(field.x, field.y, field.z, 0.0F, 0.0F);
        float before = other.getStamina();
        var blow = patch.getDamageSource(hit, InteractionHand.MAIN_HAND);
        patch.playAnimationInstantly(hit);
        OncePerSwing.swingOver(patch.getOriginal());
        StartedSkills.look(patch.getOriginal());
        // A stand-in is proof against everything a world does to him, so what Epic Fight asks before a blow is asked here.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_INCOME.postWithListener(new DealDamageEvent.Income(patch, guarding, blow, BLOW), patch.getEventListener());
        other.tryHurt(blow, BLOW);
        float paid = before - other.getStamina();
        DefenseGameTests.leave(other);
        return paid;
    }

    // =====================================================================
    // Phantom reach
    // =====================================================================

    /** Only the nearest enemy straight ahead counts, and only when the fist would not get to him and the energy does. */
    @GameTest(template = "empty")
    public static void theFistOfEnergyLooksStraightAhead(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, TestSwitch.PHANTOM_REACH);
        ServerPlayer player = patch.getOriginal();
        boolean[] seen = new boolean[4];
        double[][] places = {{0.0, 3.5}, {0.0, 1.5}, {0.0, 5.5}, {1.5, 3.5}};
        for (int which = 0; which < places.length; which++) {
            Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, places[which][1]);
            husk.setPos(husk.position().add(places[which][0], 0.0, 0.0));
            seen[which] = PhantomReach.ahead(player, 0.0F).filter(met -> met == husk).isPresent();
            husk.discard();
        }
        Mob near = SpecialMoveGameTests.put(helper, EntityType.HUSK, 1.5);
        Mob far = SpecialMoveGameTests.put(helper, EntityType.HUSK, 3.5);
        boolean pastSomebody = PhantomReach.ahead(player, 0.0F).isPresent();
        near.discard();
        far.discard();
        leave(patch, TestSwitch.PHANTOM_REACH);
        helper.assertTrue(seen[0] && !seen[1] && !seen[2] && !seen[3] && !pastSomebody,
            "met out of reach of the fist " + seen[0] + ", within it " + seen[1] + ", too far away " + seen[2] + ", aside " + seen[3] + ", past somebody near " + pastSomebody);
        helper.succeed();
    }

    /** A blow into the air meets the enemy three blocks ahead, once and for one price. Without the skill key it meets nobody. */
    @GameTest(template = "empty")
    public static void aBlowIntoTheAirMeetsTheEnemyAhead(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, TestSwitch.PHANTOM_REACH);
        ServerPlayer player = patch.getOriginal();
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.values()[0]).combo().get(0);
        float givenBack = givenBackForEachHealth(helper, patch, hit);
        float before = energy(player);
        Mob zombie = DefenseGameTests.toughZombie(helper, 3.5);
        SpecialFxPayload shownBefore = SpecialFx.lastSent();
        swing(patch, hit);
        SpecialFxPayload shown = SpecialFx.lastSent();
        float lost = lostBy(zombie);
        float paid = before - energy(player) + lost * givenBack;

        SkillKey.setHeld(player, false);
        Mob another = DefenseGameTests.toughZombie(helper, 3.5);
        swing(patch, hit);
        float lostWithoutTheKey = lostBy(another);
        leave(patch, TestSwitch.PHANTOM_REACH);
        helper.assertTrue(lost > 0.0F && shown != shownBefore && Math.abs(paid - price(EnergySkill.PHANTOM_REACH)) < CLOSE && lostWithoutTheKey == 0.0F,
            "the zombie lost " + lost + " for " + paid + ", something was shown " + (shown != shownBefore) + "; without the key it lost " + lostWithoutTheKey);
        helper.succeed();
    }

    /** No ordinary hit of a style meets by itself whom the energy would reach for: nobody pays for what his fist does anyway. */
    @GameTest(template = "empty")
    public static void theFistReachesNoFartherThanTheEnergyBegins(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, TestSwitch.PHANTOM_REACH);
        SkillKey.setHeld(patch.getOriginal(), false);
        List<String> reaches = new ArrayList<>();
        double longest = 0.0;
        for (FightingStyle style : FightingStyle.values()) {
            for (AnimationAccessor<? extends AttackAnimation> hit : SorceryStyleHits.of(style).inEpicFightsOrder()) {
                double farthest = 0.0;
                for (double gap = 3.0; gap > 0.3 && farthest == 0.0; gap -= 0.1) {
                    Mob zombie = DefenseGameTests.toughZombie(helper, gap + 0.6);
                    swing(patch, hit);
                    if (lostBy(zombie) > 0.0F) {
                        farthest = gap;
                    }
                }
                reaches.add(hit.registryName().getPath() + " " + Math.round(farthest * 10.0) / 10.0);
                longest = Math.max(longest, farthest);
            }
        }
        leave(patch, TestSwitch.PHANTOM_REACH);
        helper.assertTrue(longest > 0.5 && longest <= PhantomReach.FIST_REACHES + 0.001, "blocks between the bodies: " + reaches);
        helper.succeed();
    }

    /** Plays a hit from start to end at whoever stands there. No stand-in is moved by his clip. */
    private static void swing(ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        ServerPlayer player = patch.getOriginal();
        Vec3 field = SpecialMoveGameTests.FIELD;
        player.moveTo(field.x, field.y, field.z, 0.0F, 0.0F);
        OncePerSwing.swingOver(player);
        StartedSkills.forget(player);
        // Epic Fight remembers where the player was a tick ago and looks for targets along the way from there.
        patch.preTick();
        AnimationPlayer playing = patch.getServerAnimator().animationPlayer;
        patch.playAnimationInstantly(hit);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && hit.registryName().equals(playing.getRealAnimation().registryName()); tick++) {
            patch.preTick();
            // The world's clock stands still inside a test.
            OncePerSwing.aTickPasses(player);
        }
    }

    // =====================================================================
    // Implosion
    // =====================================================================

    /**
     * It lands like an Outburst and takes its own price, but everybody it meets goes to the heap ahead of him, from wherever he stands, and is stunned on
     * his feet. Whoever is behind the heap comes nearer, whoever is beside it goes ahead.
     */
    @GameTest(template = "empty")
    public static void anImplosionPullsEverybodyIntoOneHeap(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = tries(helper, TestSwitch.IMPLOSION, style);
            ServerPlayer player = patch.getOriginal();
            Mob beyond = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 0.0, 3.3);
            Mob beside = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 2.0, 0.0);
            // The key comes after the blow, or the thorns in the guard would hurt whoever struck it.
            SkillKey.setHeld(player, false);
            DefenseGameTests.raiseGuardForAPlainBlock(helper, patch);
            DefenseGameTests.blow(patch, beyond);
            SkillKey.setHeld(player, true);
            float before = energy(player);
            boolean begins = DefenseGameTests.specialKey(patch) && SpecialMoveGameTests.plays(patch, SorceryDefense.of(style).zone());
            float paid = before - energy(player);
            SpecialFxPayload shownBefore = SpecialFx.lastSent();
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && beyond.getHealth() == beyond.getMaxHealth(); tick++) {
                patch.preTick();
            }
            boolean shown = DefenseGameTests.wasShown(FxMoment.PULLED_TOGETHER, shownBefore);
            Vec3 heap = Implosion.heap(player);
            for (Mob met : List.of(beyond, beside)) {
                boolean pulled = met.getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize().dot(heap.subtract(met.position()).multiply(1.0, 0.0, 1.0).normalize()) > 0.95;
                boolean stunned = EpicFightCapabilities.getEntityPatch(met, LivingEntityPatch.class).getEntityState().hurt();
                boolean stands = !Stuns.isKnockedDown(met);
                if (!pulled || !stunned || !stands || met.getHealth() == met.getMaxHealth()) {
                    wrong.add(style.id() + ", " + (met == beyond ? "beyond" : "beside") + ": goes to the heap " + pulled + ", stunned " + stunned + ", stands " + stands
                        + ", moves " + met.getDeltaMovement() + ", has " + met.getHealth());
                }
            }
            if (!begins || !shown || Math.abs(paid - price(EnergySkill.IMPLOSION)) > CLOSE) {
                wrong.add(style.id() + ": begins " + begins + ", shown " + shown + ", paid " + paid);
            }
            beyond.discard();
            beside.discard();
            leave(patch, TestSwitch.IMPLOSION);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // Instant pulse
    // =====================================================================

    /**
     * Out of a guard that has stopped nothing the special key gives it, and his screen is told so before. It rests for its own time. Without the skill
     * key, without energy and without the variation such a guard gives no Zone, as ever.
     */
    @GameTest(template = "empty")
    public static void theInstantPulseWaitsForNoBlow(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        FightingStyle style = FightingStyle.values()[0];
        for (String which : List.of("ready", "the key is up", "no energy", "a plain Outburst")) {
            boolean ready = which.equals("ready");
            TestSwitch variation = which.equals("a plain Outburst") ? TestSwitch.OUTBURST : TestSwitch.INSTANT_PULSE;
            ServerPlayerPatch patch = tries(helper, variation, style);
            ServerPlayer player = patch.getOriginal();
            Mob inReach = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 0.0, 2.6);
            SkillKey.setHeld(player, !which.equals("the key is up"));
            SorceryPlayers.get(player).setCursedEnergy(which.equals("no energy") ? 0.0F : full);
            DefenseGameTests.raiseGuardForAPlainBlock(helper, patch);
            boolean offered = StyleDefense.zoneTicksLeft(player) > 0;
            float before = energy(player);
            DefenseGameTests.specialKey(patch);
            boolean begins = SpecialMoveGameTests.plays(patch, SorceryDefense.of(style).zone());
            float paid = before - energy(player);
            int rest = StyleDefense.zoneRestLeft(player);
            for (int tick = 0; begins && tick < MORE_TICKS_THAN_ANY_CLIP && inReach.getHealth() == inReach.getMaxHealth(); tick++) {
                patch.preTick();
            }
            boolean lands = inReach.getHealth() < inReach.getMaxHealth();
            float price = ready ? price(EnergySkill.INSTANT_PULSE) : 0.0F;
            int ownRest = ready ? Math.round(SorceryConfig.ENERGY_SKILLS.instantPulseRestSeconds.get().floatValue() * 20.0F) : 0;
            if (offered != ready || begins != ready || lands != ready || Math.abs(paid - price) > CLOSE || rest != ownRest) {
                wrong.add(which + ": offered " + offered + ", begins " + begins + ", lands " + lands + ", paid " + paid + " of " + price + ", rests " + rest + " of " + ownRest);
            }
            if (ready) {
                // The rest holds without a blow too. The sweep has to be over first: nobody guards in it.
                for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP; tick++) {
                    patch.preTick();
                }
                DefenseGameTests.raiseGuardForAPlainBlock(helper, patch);
                if (StyleDefense.zoneTicksLeft(player) > 0) {
                    wrong.add("it is offered again before it has rested");
                }
            }
            inReach.discard();
            leave(patch, variation);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // Blast escape and Phantom slip
    // =====================================================================

    /** The stun lets go, and whoever stands round him slides away from him unhurt. Whoever is out of the wave's reach stays. Its rest is its own. */
    @GameTest(template = "empty")
    public static void theBlastEscapeMakesRoom(GameTestHelper helper) {
        ServerPlayerPatch patch = held(helper, TestSwitch.BLAST_ESCAPE);
        ServerPlayer player = patch.getOriginal();
        Mob ahead = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 0.0, 1.5);
        Mob beside = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 1.5, 0.0);
        Mob far = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 0.0, 5.0);
        Vec3 stood = player.position();
        float before = energy(player);
        boolean free = BreakFree.press(player, true, player.getYRot(), 0.0F);
        float paid = before - energy(player);
        int rest = BreakFree.restLeft(player);
        boolean aheadGoes = ahead.getDeltaMovement().dot(ahead.position().subtract(stood)) > 0.05;
        boolean besideGoes = beside.getDeltaMovement().dot(beside.position().subtract(stood)) > 0.05;
        boolean farStays = far.getDeltaMovement().horizontalDistance() < CLOSE;
        float hurt = lostBy(ahead) + lostBy(beside) + lostBy(far);
        leaveFree(patch, TestSwitch.BLAST_ESCAPE);
        helper.assertTrue(free && aheadGoes && besideGoes && farStays && hurt == 0.0F && Math.abs(paid - price(EnergySkill.BLAST_ESCAPE)) < CLOSE
                && rest == Math.round(SorceryConfig.ENERGY_SKILLS.blastEscapeRestSeconds.get().floatValue() * 20.0F),
            "free " + free + ", ahead goes " + aheadGoes + ", beside goes " + besideGoes + ", far stays " + farStays + ", they lost " + hurt + ", paid " + paid + ", rests " + rest);
        helper.succeed();
    }

    /** The stun lets go, and for a moment nobody pushes him and he pushes nobody. Before it, and when it is over, bodies are in his way as ever. */
    @GameTest(template = "empty")
    public static void inThePhantomSlipHeGoesThroughBodies(GameTestHelper helper) {
        ServerPlayerPatch patch = held(helper, TestSwitch.PHANTOM_SLIP);
        ServerPlayer player = patch.getOriginal();
        Mob inHim = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 0.0, 0.3);
        boolean before = player.isPushable();
        SpecialFxPayload shownBefore = SpecialFx.lastSent();
        boolean free = BreakFree.press(player, true, player.getYRot(), 0.0F);
        boolean shown = DefenseGameTests.wasShown(FxMoment.SLIPS_AWAY, shownBefore);
        MobEffectInstance effect = player.getEffect(SorceryEffects.PHANTOM_SLIP);
        int lasts = effect == null ? 0 : effect.getDuration();
        boolean in = player.isPushable();
        player.removeEffect(SorceryEffects.PHANTOM_SLIP);
        boolean after = player.isPushable();
        inHim.discard();
        leaveFree(patch, TestSwitch.PHANTOM_SLIP);
        helper.assertTrue(before && free && shown && lasts == Math.round(SorceryConfig.ENERGY_SKILLS.phantomSlipSeconds.get().floatValue() * 20.0F) && !in && after,
            "in the way before " + before + ", free " + free + ", an image is shown " + shown + ", lasts " + lasts + " ticks, in the way meanwhile " + in + ", after it " + after);
        helper.succeed();
    }

    /** Somebody who tries a variation of Rebound, and Rebound with it. */
    private static ServerPlayerPatch throwsWith(GameTestHelper helper, TestSwitch variation) {
        ServerPlayerPatch patch = tries(helper, variation);
        EnergySkillGameTests.tries(patch.getOriginal(), EnergySkill.REBOUND);
        return patch;
    }

    /** No wall far and wide: the seal does not stand at once, then it sends him back the way he came, once, for a price of its own. Without the variation he flies on. */
    @GameTest(template = "empty")
    public static void inTheOpenASealSendsAThrownEnemyBack(GameTestHelper helper) {
        ServerPlayerPatch patch = throwsWith(helper, TestSwitch.PHANTOM_WALL);
        ServerPlayer player = patch.getOriginal();
        Mob zombie = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 0.0, 2.0);
        zombie.setNoAi(true);
        float full = energy(player);
        Rebound.marks(player, zombie, BLOW);
        int after = Math.round(SorceryConfig.ENERGY_SKILLS.phantomWallAfterSeconds.get().floatValue() * 20.0F);
        int stands = 0;
        Optional<Vec3> goes = Optional.empty();
        for (int tick = 1; tick <= 10 && goes.isEmpty(); tick++) {
            zombie.setDeltaMovement(0.0, 0.0, 0.6);
            Rebound.remembersSpeed(zombie);
            helper.assertTrue(Rebound.wallStopped(zombie).isEmpty(), "a wall where there is none");
            goes = Rebound.hasFlown(zombie);
            stands = tick;
        }
        Vec3 way = goes.orElse(Vec3.ZERO);
        SpecialFxPayload shownBefore = SpecialFx.lastSent();
        boolean met = Rebound.meetsTheSeal(player, zombie, way);
        boolean shown = DefenseGameTests.wasShown(FxMoment.SEAL_THROWS_BACK, shownBefore);
        float paid = full - energy(player);
        boolean isBent = TrainingDummy.isStunned(zombie);
        boolean hangs = zombie.getDeltaMovement().equals(Vec3.ZERO);
        for (int tick = 0; tick < 10 && zombie.getDeltaMovement().horizontalDistance() == 0.0; tick++) {
            Rebound.hangsOrRests(zombie);
        }
        boolean comesBack = zombie.getDeltaMovement().z < -0.1;
        Rebound.marks(player, zombie, BLOW);
        boolean again = Rebound.meetsTheSeal(player, zombie, way);
        zombie.discard();
        // Without the variation there is no seal.
        TestSwitch.PHANTOM_WALL.flip(player);
        Mob other = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 0.0, 2.0);
        Rebound.marks(player, other, BLOW);
        boolean without = Rebound.meetsTheSeal(player, other, way);
        other.discard();
        leave(patch, TestSwitch.PHANTOM_WALL);
        helper.assertTrue(stands == after && way.z > 0.99 && met && shown && Math.abs(paid - price(EnergySkill.PHANTOM_WALL)) < CLOSE && isBent && hangs && comesBack && !again && !without,
            "stands after " + stands + " ticks of " + after + ", way " + way + ", met " + met + ", shown " + shown + ", paid " + paid + ", bent over " + isBent + ", hangs " + hangs
                + ", comes back " + comesBack + ", again " + again + ", without the variation " + without);
        helper.succeed();
    }

    /** A real wall holds him for the whole stun, does what the hardest blow of the throw did once more, through armor, and then lets him drop where he is. */
    @GameTest(template = "empty")
    public static void aWallHoldsAndHurtsWhomTheWallCrushMeets(GameTestHelper helper) {
        ServerPlayerPatch patch = throwsWith(helper, TestSwitch.WALL_CRUSH);
        ServerPlayer player = patch.getOriginal();
        float full = energy(player);
        Mob zombie = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 0.0, 2.0);
        zombie.setNoAi(true);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(HEAVY_ARMOR);
        BlockPos stands = zombie.blockPosition();
        zombie.setPos(stands.getX() + 0.5, zombie.getY(), stands.getZ() + 1.0 - zombie.getBbWidth() / 2.0);
        List<BlockPos> wall = List.of(stands.south(), stands.south().above());
        wall.forEach(block -> helper.getLevel().setBlockAndUpdate(block, Blocks.STONE.defaultBlockState()));
        Rebound.marks(player, zombie, BLOW);
        Rebound.marks(player, zombie, 1.0F);
        SpecialFxPayload shownBefore = SpecialFx.lastSent();
        boolean met = Rebound.bounces(player, zombie, new Vec3(0.0, 0.0, 1.0));
        boolean shown = DefenseGameTests.wasShown(FxMoment.PINNED_TO_WALL, shownBefore);
        float paid = full - energy(player);
        boolean isBent = TrainingDummy.isStunned(zombie);
        int least = Math.round(SorceryConfig.ENERGY_SKILLS.wallCrushStunSeconds.get().floatValue() * 20.0F);
        boolean isHeld = true;
        for (int tick = 0; tick < least; tick++) {
            zombie.setDeltaMovement(0.0, 0.0, -0.3);
            Rebound.hangsOrRests(zombie);
            isHeld &= zombie.getDeltaMovement().equals(Vec3.ZERO);
        }
        // The stop frame comes on top. After it nothing holds him, and nothing has pushed him either.
        for (int tick = 0; tick < 10; tick++) {
            Rebound.hangsOrRests(zombie);
        }
        boolean drops = zombie.getDeltaMovement().horizontalDistance() == 0.0;
        zombie.setDeltaMovement(0.0, 0.0, -0.3);
        Rebound.hangsOrRests(zombie);
        boolean isFree = zombie.getDeltaMovement().z < 0.0;
        wall.forEach(block -> helper.getLevel().setBlockAndUpdate(block, Blocks.AIR.defaultBlockState()));
        float lost = lostBy(zombie);
        leave(patch, TestSwitch.WALL_CRUSH);
        helper.assertTrue(met && shown && Math.abs(paid - price(EnergySkill.WALL_CRUSH)) < CLOSE && isBent && isHeld && drops && isFree && Math.abs(lost - BLOW) < CLOSE,
            "met " + met + ", shown " + shown + ", paid " + paid + ", bent over " + isBent + ", held " + isHeld + ", drops " + drops + ", free after it " + isFree + ", lost " + lost + " of " + BLOW);
        helper.succeed();
    }

    /** Somebody about to die who tries a variation of Borrowed Time, and Borrowed Time with it. */
    private static ServerPlayerPatch dies(GameTestHelper helper, TestSwitch variation) {
        ServerPlayerPatch patch = tries(helper, variation);
        ServerPlayer player = patch.getOriginal();
        EnergySkillGameTests.tries(player, EnergySkill.BORROWED_TIME);
        SkillKey.setHeld(player, false);
        player.removeData(SorceryAttachments.DEBT);
        player.removeData(SorceryAttachments.BORROWED_AT);
        return patch;
    }

    private static void lives(ServerPlayerPatch patch, TestSwitch variation) {
        ServerPlayer player = patch.getOriginal();
        player.removeData(SorceryAttachments.DEBT);
        player.removeData(SorceryAttachments.BORROWED_AT);
        player.setHealth(player.getMaxHealth());
        leave(patch, variation);
    }

    /** A blast, a spell and an enemy's blow give him time, a fall and the void do not. Five blows on two enemies pay, one on a sheep does not count, and no death pays. */
    @GameTest(template = "empty")
    public static void anyBloodPaysTheDebtOfAnyDeath(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = dies(helper, TestSwitch.ANY_BLOOD_PAYS);
        ServerPlayer player = patch.getOriginal();
        Mob one = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, -1.0, 1.5);
        Mob two = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 1.0, 1.5);
        Mob sheep = DefenseGameTests.toughMob(helper, EntityType.SHEEP, 0.0, 2.5);
        DamageSources from = player.damageSources();
        Map<DamageSource, Boolean> deaths = new LinkedHashMap<>();
        deaths.put(from.explosion(null, null), true);
        deaths.put(from.magic(), true);
        deaths.put(from.mobAttack(one), true);
        deaths.put(from.fall(), false);
        deaths.put(from.genericKill(), false);
        deaths.forEach((death, saves) -> {
            player.removeData(SorceryAttachments.DEBT);
            player.removeData(SorceryAttachments.BORROWED_AT);
            if (BorrowedTime.borrows(player, death) != saves) {
                wrong.add(death.getMsgId() + " should give time: " + saves);
            }
        });
        player.removeData(SorceryAttachments.DEBT);
        player.removeData(SorceryAttachments.BORROWED_AT);
        BorrowedTime.borrows(player, from.explosion(null, null));
        int owed = BorrowedTime.debtOf(player).hitsLeft();
        BorrowedTime.landed(player, sheep);
        BorrowedTime.creditorDied(player, one);
        boolean nothingPaid = BorrowedTime.debtOf(player).hitsLeft() == owed;
        for (int blow = 1; blow < owed; blow++) {
            BorrowedTime.landed(player, blow % 2 == 0 ? one : two);
        }
        boolean stillOwes = BorrowedTime.debtOf(player).hitsLeft() == 1;
        BorrowedTime.landed(player, one);
        boolean paid = !BorrowedTime.debtOf(player).runs() && player.isAlive();
        List.of(one, two, sheep).forEach(Mob::discard);
        lives(patch, TestSwitch.ANY_BLOOD_PAYS);
        if (owed != SorceryConfig.ENERGY_SKILLS.anyBloodHits.get() || !nothingPaid || !stillOwes || !paid) {
            wrong.add("owed " + owed + ", a sheep and a death pay nothing " + nothingPaid + ", owes the last blow " + stillOwes + ", paid " + paid);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** While he owes: the bar holds half as long, he never tires, and his own blows are harder. Before it they are what they were. */
    @GameTest(template = "empty")
    public static void theDebtorsFuryRunsFasterAndStrikesHarder(GameTestHelper helper) {
        ServerPlayerPatch patch = dies(helper, TestSwitch.DEBTORS_FURY);
        ServerPlayer player = patch.getOriginal();
        Mob creditor = withoutArmor(DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 0.0, 1.2));
        float before = damageOfABlow(patch, creditor);
        boolean borrowed = BorrowedTime.borrows(player, player.damageSources().mobAttack(creditor));
        int ticks = BorrowedTime.ticksLeft(player);
        patch.setStamina(0.0F);
        BorrowedTime.tick(player);
        boolean isFresh = patch.getStamina() == patch.getMaxStamina();
        float whileHeOwes = damageOfABlow(patch, creditor);
        creditor.discard();
        lives(patch, TestSwitch.DEBTORS_FURY);
        helper.assertTrue(borrowed && ticks == Math.round(20.0F / EnergySkill.DEBTORS_FURY.price()) && isFresh
                && before > 0.0F && Math.abs(whileHeOwes - before * SorceryConfig.ENERGY_SKILLS.debtorsFuryDamage.get().floatValue()) < CLOSE,
            "borrowed " + borrowed + ", time " + ticks + " ticks, fresh " + isFresh + ", a blow did " + before + ", then " + whileHeOwes);
        helper.succeed();
    }

    /** What Epic Fight makes of a blow of his fist that is worth {@link #BLOW}, before it meets anybody. */
    private static float damageOfABlow(ServerPlayerPatch patch, Mob target) {
        EpicFightDamageSource blow = patch.getDamageSource(SorceryStyleHits.of(FightingStyle.values()[0]).combo().get(0), InteractionHand.MAIN_HAND);
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.postWithListener(new DealDamageEvent.Pre(patch, target, blow, BLOW), patch.getEventListener());
        return blow.calculateDamageAgainst(patch.getOriginal(), target, BLOW);
    }

    /** Somebody who tries this variation and is held by a long stun. */
    private static ServerPlayerPatch held(GameTestHelper helper, TestSwitch variation) {
        ServerPlayerPatch patch = EnergySkillGameTests.heldBy(helper, FightingStyle.values()[0], 1.0F, Animations.BIPED_HIT_LONG);
        ServerPlayer player = patch.getOriginal();
        if (!variation.isOn(player)) {
            helper.assertTrue(variation.flip(player), "the switch did not give him " + variation.shownName());
        }
        return patch;
    }

    private static void leaveFree(ServerPlayerPatch patch, TestSwitch variation) {
        patch.getOriginal().removeData(SorceryAttachments.BROKE_FREE_AT);
        patch.getOriginal().setOnGround(true);
        leave(patch, variation);
    }
}
