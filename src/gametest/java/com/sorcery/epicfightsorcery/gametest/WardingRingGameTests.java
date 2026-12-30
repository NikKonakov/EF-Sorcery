package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.StyleSpecialSkill;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.energy.skills.WardingRing;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** The Warding Ring ({@link WardingRing}): when it comes, what it parries, and what it keeps off him. */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WardingRingGameTests {
    private WardingRingGameTests() {}

    private static final int POISON_TICKS = 200;

    /** A Sorcerer with a full bar who has the skill, holds the skill key and stands on the ground. */
    private static ServerPlayerPatch tries(GameTestHelper helper) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_ring", FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        forgets(player);
        patch.toEpicFightMode(false);
        player.setOnGround(true);
        player.setDeltaMovement(Vec3.ZERO);
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        EnergySkillGameTests.tries(player, EnergySkill.WARDING_RING);
        SkillKey.setHeld(player, true);
        return patch;
    }

    private static void forgets(ServerPlayer player) {
        player.removeData(SorceryAttachments.WARDING_RING);
        player.removeData(SorceryAttachments.RING_DRAWN_AT);
    }

    private static void leave(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        SkillKey.setHeld(player, false);
        forgets(player);
        if (EnergySkill.WARDING_RING.isOnFor(player)) {
            EnergySkill.WARDING_RING.turn(player);
        }
        DefenseGameTests.leave(patch);
    }

    /** The special key with the sneak key, the way of a real press. */
    private static void press(ServerPlayerPatch patch) {
        CompoundTag arguments = new CompoundTag();
        arguments.putInt(StyleSpecialSkill.HELD, ChaseRules.Held.SNEAK.ordinal());
        patch.getSkill(SkillSlots.WEAPON_INNATE).requestCasting(patch, arguments);
    }

    private static boolean hasRing(ServerPlayer player) {
        return player.getExistingData(SorceryAttachments.WARDING_RING).flatMap(ring -> ring).isPresent();
    }

    private static boolean hasParried(ServerPlayer player) {
        return player.getExistingData(SorceryAttachments.WARDING_RING).flatMap(ring -> ring).map(WardingRing.Drawn::hasParried).orElse(false);
    }

    /** Sneak and the special key with the skill key: the ring, for its price. A second one waits for the rest. */
    @GameTest(template = "empty")
    public static void theRingComesForItsPriceAndThenRests(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper);
        ServerPlayer player = patch.getOriginal();
        float full = SorceryPlayers.get(player).getCursedEnergy();
        SpecialFxPayload before = SpecialFx.lastSent();
        press(patch);
        boolean came = hasRing(player);
        boolean shown = DefenseGameTests.wasShown(FxMoment.RING_DRAWN, before);
        float paid = (full - SorceryPlayers.get(player).getCursedEnergy()) / SorceryConfig.ceTuning().capacity();
        player.removeData(SorceryAttachments.WARDING_RING);
        boolean again = WardingRing.comes(patch);
        WardingRing.endRest(player);
        boolean rested = WardingRing.comes(patch);
        leave(patch);
        helper.assertTrue(came && shown, "the ring came " + came + " and was shown " + shown);
        helper.assertTrue(Math.abs(paid - SorceryConfig.ENERGY_SKILLS.wardingRingPrice.get()) < 0.001, "it took " + paid + " of the bar");
        helper.assertTrue(!again && rested, "it came while it rested: " + again + ", after the rest: " + rested);
        helper.succeed();
    }

    /** Without the skill key, without the energy, or in the air the key is what it was before. */
    @GameTest(template = "empty")
    public static void withoutTheKeyOrTheEnergyThereIsNoRing(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper);
        ServerPlayer player = patch.getOriginal();
        SkillKey.setHeld(player, false);
        boolean withoutTheKey = WardingRing.comes(patch);
        SkillKey.setHeld(player, true);
        player.setOnGround(false);
        boolean inTheAir = WardingRing.comes(patch);
        player.setOnGround(true);
        SorceryPlayers.get(player).setCursedEnergy(0.1F * SorceryConfig.ceTuning().capacity());
        boolean withTooLittle = WardingRing.comes(patch);
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        boolean withBoth = WardingRing.comes(patch);
        leave(patch);
        helper.assertTrue(!withoutTheKey && !inTheAir && !withTooLittle && withBoth, "it came without the key " + withoutTheKey + ", in the air " + inTheAir
            + ", with too little energy " + withTooLittle + ", with all of it " + withBoth);
        helper.succeed();
    }

    /** With his guard down a blow from behind is parried, fills his Focus and pushes who dealt it; the next one lands. */
    @GameTest(template = "empty")
    public static void theFirstBlowIsParriedFromBehindTheSecondLands(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper);
        ServerPlayer player = patch.getOriginal();
        Mob zombie = DefenseGameTests.toughZombie(helper, -1.2);
        press(patch);
        float focus = SorceryPlayers.get(player).getFocus();
        SpecialFxPayload before = SpecialFx.lastSent();
        AttackResult.ResultType first = DefenseGameTests.blow(patch, zombie);
        boolean spent = hasParried(player);
        boolean shown = DefenseGameTests.wasShown(FxMoment.RING_PARRIES, before);
        float filled = SorceryPlayers.get(player).getFocus() - focus;
        double pushed = zombie.getDeltaMovement().z;
        AttackResult.ResultType second = DefenseGameTests.blow(patch, zombie);
        zombie.discard();
        leave(patch);
        helper.assertTrue(first != AttackResult.ResultType.SUCCESS && spent && shown, "the first blow is " + first + ", the ring has parried " + spent + ", shown " + shown);
        helper.assertTrue(filled > 0.0F && pushed < 0.0, "the parry filled the Focus by " + filled + " and pushed the zombie behind him by " + pushed);
        helper.assertTrue(second == AttackResult.ResultType.SUCCESS, "the second blow is " + second);
        helper.succeed();
    }

    /** Outside the ring, or after its time, it does nothing for him. */
    @GameTest(template = "empty")
    public static void outsideTheRingHeIsAlone(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper);
        ServerPlayer player = patch.getOriginal();
        Mob zombie = DefenseGameTests.toughZombie(helper, 1.2);
        double reach = SorceryConfig.ENERGY_SKILLS.wardingRingReach.get();
        long now = player.level().getGameTime();
        player.setData(SorceryAttachments.WARDING_RING, Optional.of(new WardingRing.Drawn(player.level().dimension(),
            player.position().add(reach + 0.5, 0.0, 0.0), reach, now + 100, false)));
        AttackResult.ResultType outside = DefenseGameTests.blow(patch, zombie);
        boolean kept = hasRing(player) && !hasParried(player);
        player.setData(SorceryAttachments.WARDING_RING, Optional.of(new WardingRing.Drawn(player.level().dimension(), player.position(), reach, now, false)));
        WardingRing.look(player);
        boolean gone = !hasRing(player);
        zombie.discard();
        leave(patch);
        helper.assertTrue(outside == AttackResult.ResultType.SUCCESS && kept, "outside the ring a blow is " + outside + ", and the ring is unused " + kept);
        helper.assertTrue(gone, "the ring lies there after its time");
        helper.succeed();
    }

    /** An arrow into his back ends at the ring and falls away outward; the next one hits. */
    @GameTest(template = "empty")
    public static void aShotFromBehindEndsAtTheRing(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper);
        ServerPlayer player = patch.getOriginal();
        Mob shooter = DefenseGameTests.toughMob(helper, EntityType.SKELETON, 0.0, -2.5);
        press(patch);
        Projectile first = DefenseGameTests.shot(helper, EntityType.ARROW, shooter, player, -1.0);
        boolean stopped = DefenseGameTests.impact(first, player);
        boolean outward = first.getDeltaMovement().z < 0.0 && first.getZ() < player.getZ() - 1.0;
        Projectile second = DefenseGameTests.shot(helper, EntityType.ARROW, shooter, player, -1.0);
        boolean stoppedToo = DefenseGameTests.impact(second, player);
        first.discard();
        second.discard();
        shooter.discard();
        leave(patch);
        helper.assertTrue(stopped && outward, "the first arrow was stopped " + stopped + " and falls away outward " + outward);
        helper.assertTrue(!stoppedToo, "the ring stopped a second arrow");
        helper.succeed();
    }

    /** Drawing it takes poison off him and lets none come while he stands in it, also after its parry. What helps him stays. */
    @GameTest(template = "empty")
    public static void noPoisonStaysOnHimInTheRing(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper);
        ServerPlayer player = patch.getOriginal();
        player.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS));
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, POISON_TICKS));
        boolean poisoned = player.hasEffect(MobEffects.POISON);
        press(patch);
        boolean cleansed = !player.hasEffect(MobEffects.POISON) && player.hasEffect(MobEffects.REGENERATION);
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, POISON_TICKS));
        boolean keptOff = !player.hasEffect(MobEffects.WITHER);
        player.removeData(SorceryAttachments.WARDING_RING);
        player.addEffect(new MobEffectInstance(MobEffects.WITHER, POISON_TICKS));
        boolean without = player.hasEffect(MobEffects.WITHER);
        leave(patch);
        helper.assertTrue(poisoned && cleansed, "he was poisoned " + poisoned + ", and the ring took only that off him " + cleansed);
        helper.assertTrue(keptOff && without, "wither was kept off him in the ring " + keptOff + ", and came without one " + without);
        helper.succeed();
    }
}
