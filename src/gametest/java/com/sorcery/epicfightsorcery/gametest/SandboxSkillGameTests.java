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
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.skills.CursedPresence;
import com.sorcery.epicfightsorcery.energy.skills.CursedShroud;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.EnergySurge;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The skills of cursed energy that help outside of a fight as much as in it: Energy surge, Cursed presence, Cursed shroud and Cursed sense. The clock
 * stands still within a test, so a press and its release are a quick tap, and two presses are a double tap.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SandboxSkillGameTests {

    private static final double NEAR = 0.001;

    private SandboxSkillGameTests() {
    }

    /** A Sorcerer with a full bar and no Focus who has the skill, holds the skill key and stands on the ground. */
    private static ServerPlayerPatch tries(GameTestHelper helper, EnergySkill skill) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_sandbox", FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        forgets(player);
        patch.toEpicFightMode(false);
        player.setOnGround(true);
        player.setDeltaMovement(Vec3.ZERO);
        player.setShiftKeyDown(false);
        SorceryPlayers.get(player).setCursedEnergy(full());
        SorceryPlayers.get(player).setFocus(0.0F);
        EnergySkillGameTests.tries(player, skill);
        SkillKey.setHeld(player, true);
        return patch;
    }

    private static void forgets(ServerPlayer player) {
        EnergySurge.endRest(player);
        CursedPresence.endRest(player);
        CursedShroud.endRest(player);
        player.removeData(SorceryAttachments.SHROUDED_UNTIL);
        player.removeData(SorceryAttachments.SNEAKED);
        player.removeData(SorceryAttachments.SKILL_KEY_DOWN_AT);
    }

    private static void leave(ServerPlayerPatch patch, EnergySkill... skills) {
        ServerPlayer player = patch.getOriginal();
        FocusCharge.setKeyHeld(player, false);
        SkillKey.setHeld(player, false);
        player.setShiftKeyDown(false);
        player.removeAllEffects();
        forgets(player);
        SorceryPlayers.get(player).setFocus(0.0F);
        for (EnergySkill skill : skills) {
            if (skill.isOnFor(player)) {
                skill.turn(player);
            }
        }
        DefenseGameTests.leave(patch);
    }

    private static float full() {
        return SorceryConfig.ceTuning().capacity();
    }

    private static float energy(ServerPlayerPatch patch) {
        return SorceryPlayers.get(patch.getOriginal()).getCursedEnergy();
    }

    private static float focus(ServerPlayerPatch patch) {
        return SorceryPlayers.get(patch.getOriginal()).getFocus();
    }

    private static void taps(ServerPlayer player) {
        FocusCharge.setKeyHeld(player, true);
        FocusCharge.setKeyHeld(player, false);
    }

    /** What is left of ten damage of this kind when the listeners of the mod have had it. */
    private static float leftOfTen(ServerPlayer player, DamageSource source) {
        DamageContainer blow = new DamageContainer(source, 10.0F);
        CommonHooks.onEntityIncomingDamage(player, blow);
        return blow.getNewDamage();
    }

    /** The energy key tapped with the skill key: energy becomes a cell of Focus. A second tap waits for the rest. */
    @GameTest(template = "empty")
    public static void aTapTurnsEnergyIntoFocus(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.ENERGY_SURGE);
        ServerPlayer player = patch.getOriginal();
        taps(player);
        float paid = full() - energy(patch);
        float filled = focus(patch);
        float cell = FocusCharge.shareOf(player, SorceryConfig.ENERGY_SKILLS.energySurgeCells.get().floatValue());
        taps(player);
        float again = focus(patch) - filled;
        EnergySurge.endRest(player);
        SkillKey.setHeld(player, false);
        taps(player);
        float withoutTheKey = focus(patch) - filled;
        leave(patch, EnergySkill.ENERGY_SURGE);
        helper.assertTrue(Math.abs(paid - EnergySkill.ENERGY_SURGE.price()) < NEAR && Math.abs(filled - cell) < NEAR, "it took " + paid + " and filled " + filled);
        helper.assertTrue(again == 0.0F && withoutTheKey == 0.0F, "while it rests a tap fills " + again + ", without the skill key " + withoutTheKey);
        helper.succeed();
    }

    /** With the variation the tap goes the other way: the whole Focus is gone and comes back as energy. */
    @GameTest(template = "empty")
    public static void theVariationBurnsTheFocusForEnergy(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.ENERGY_SURGE);
        ServerPlayer player = patch.getOriginal();
        EnergySkillGameTests.tries(player, EnergySkill.SURGE_BACK);
        SorceryPlayers.get(player).setCursedEnergy(0.0F);
        taps(player);
        boolean emptyCame = player.hasData(SorceryAttachments.SURGED_AT);
        SorceryPlayers.get(player).setFocus(FocusCharge.shareOf(player, 2.0F));
        taps(player);
        float left = focus(patch);
        float came = energy(patch);
        leave(patch, EnergySkill.SURGE_BACK, EnergySkill.ENERGY_SURGE);
        double awaited = 2.0 * SorceryConfig.ENERGY_SKILLS.surgeBackPoints.get();
        helper.assertTrue(!emptyCame, "without any Focus it came all the same and rests");
        helper.assertTrue(left == 0.0F && Math.abs(came - awaited) < NEAR, "the Focus left is " + left + ", the energy " + came + " in place of " + awaited);
        helper.succeed();
    }

    /** Held in place: weak mobs near him stumble, a tough one does not, and a creeper that hisses falls silent. Nobody is hurt. */
    @GameTest(template = "empty")
    public static void thePresenceDrivesTheWeakBackAndHurtsNobody(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.CURSED_PRESENCE);
        ServerPlayer player = patch.getOriginal();
        Mob weak = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.5);
        Mob tough = DefenseGameTests.toughZombie(helper, 2.0);
        Creeper creeper = (Creeper) SpecialMoveGameTests.put(helper, EntityType.CREEPER, -1.5);
        creeper.setSwellDir(1);
        long hold = Math.round(20.0 * SorceryConfig.ENERGY_SKILLS.cursedPresenceHoldSeconds.get());
        CursedPresence.look(player, hold - 1);
        boolean early = energy(patch) < full();
        CursedPresence.look(player, hold);
        float paid = full() - energy(patch);
        double weakGoes = weak.getDeltaMovement().z;
        double toughGoes = tough.getDeltaMovement().horizontalDistance();
        int fuse = creeper.getSwellDir();
        boolean unhurt = weak.getHealth() == weak.getMaxHealth() && creeper.getHealth() == creeper.getMaxHealth() && tough.getHealth() == tough.getMaxHealth();
        weak.discard();
        tough.discard();
        creeper.discard();
        leave(patch, EnergySkill.CURSED_PRESENCE);
        helper.assertTrue(!early && Math.abs(paid - EnergySkill.CURSED_PRESENCE.price()) < NEAR, "too early " + early + ", it took " + paid);
        helper.assertTrue(weakGoes > 0.0 && toughGoes < 0.05, "the weak one goes back with " + weakGoes + ", the tough one with " + toughGoes);
        helper.assertTrue(fuse < 0 && unhurt, "the direction of the fuse is " + fuse + ", nobody was hurt " + unhurt);
        helper.succeed();
    }

    /** Sneak with the skill key on: blasts and magic do a part and fill the Focus, a plain blow does all of its damage. */
    @GameTest(template = "empty")
    public static void theShroudKeepsOffBlastsAndMagicOnly(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.CURSED_SHROUD);
        ServerPlayer player = patch.getOriginal();
        player.setShiftKeyDown(true);
        CursedShroud.look(player);
        float paid = full() - energy(patch);
        float blast = leftOfTen(player, player.damageSources().explosion(null, null));
        float magic = leftOfTen(player, player.damageSources().magic());
        float filled = focus(patch);
        float blow = leftOfTen(player, player.damageSources().cactus());
        var push = CommonHooks.onLivingKnockBack(player, 0.4F, 1.0, 0.0);
        player.removeData(SorceryAttachments.SHROUDED_UNTIL);
        float after = leftOfTen(player, player.damageSources().magic());
        leave(patch, EnergySkill.CURSED_SHROUD);
        float part = 10.0F * SorceryConfig.ENERGY_SKILLS.cursedShroudDamage.get().floatValue();
        helper.assertTrue(Math.abs(paid - EnergySkill.CURSED_SHROUD.price()) < NEAR, "it took " + paid);
        helper.assertTrue(Math.abs(blast - part) < NEAR && Math.abs(magic - part) < NEAR && blow == 10.0F && after == 10.0F,
            "of ten damage a blast does " + blast + ", magic " + magic + ", a cactus " + blow + ", and magic after the shroud " + after);
        helper.assertTrue(filled > 0.0F && push.isCanceled(), "what it kept off filled " + filled + ", the knockback is cancelled " + push.isCanceled());
        helper.succeed();
    }

    /** The special key right after it: the shroud was only the way there, so its price and its rest come back. */
    @GameTest(template = "empty")
    public static void theShroudGivesWayToTheSpecial(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.CURSED_SHROUD);
        ServerPlayer player = patch.getOriginal();
        player.setShiftKeyDown(true);
        CursedShroud.look(player);
        boolean came = player.hasData(SorceryAttachments.SHROUDED_UNTIL);
        CompoundTag arguments = new CompoundTag();
        arguments.putInt(StyleSpecialSkill.HELD, ChaseRules.Held.SNEAK.ordinal());
        patch.getSkill(SkillSlots.WEAPON_INNATE).requestCasting(patch, arguments);
        boolean gone = !player.hasData(SorceryAttachments.SHROUDED_UNTIL) && !player.hasData(SorceryAttachments.SHROUDED_AT);
        float magic = leftOfTen(player, player.damageSources().magic());
        leave(patch, EnergySkill.CURSED_SHROUD);
        helper.assertTrue(came && gone && magic == 10.0F, "it came " + came + ", it is gone with its rest " + gone + ", ten magic damage does " + magic);
        helper.succeed();
    }

    /** Two taps of the skill key: his game hears who is near and where the nearest Cursed mob is. One tap does nothing. */
    @GameTest(template = "empty")
    public static void twoTapsOfTheSkillKeyShowWhoIsNear(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.CURSED_SENSE);
        ServerPlayer player = patch.getOriginal();
        // The press of the set-up is not to count as the first tap.
        player.removeData(SorceryAttachments.SKILL_KEY_DOWN_AT);
        Mob zombie = DefenseGameTests.toughZombie(helper, 2.0);
        SpecialFxPayload before = SpecialFx.lastSent();
        presses(player);
        boolean afterOne = DefenseGameTests.wasShown(FxMoment.SENSES, before);
        presses(player);
        boolean afterTwo = DefenseGameTests.wasShown(FxMoment.SENSES, before);
        SpecialFxPayload told = SpecialFx.lastSent();
        boolean seen = told != null && told.targets().contains(zombie.getId());
        // Other tests may have a Cursed mob close by, so only what is certain is asked: a place is told when he himself has one within reach.
        boolean isCursed = zombie.getType().is(SorceryTags.CURSED_MOBS);
        boolean led = told != null && told.reach() > 0.0F;
        float paid = full() - energy(patch);
        zombie.discard();
        leave(patch, EnergySkill.CURSED_SENSE);
        helper.assertTrue(!afterOne && afterTwo && seen, "shown after one tap " + afterOne + ", after two " + afterTwo + ", the zombie is among them " + seen);
        helper.assertTrue(!isCursed || led, "the zombie is a Cursed mob and no way was told");
        helper.assertTrue(Math.abs(paid - EnergySkill.CURSED_SENSE.price()) < NEAR, "it took " + paid);
        helper.succeed();
    }

    private static void presses(ServerPlayer player) {
        SkillKey.setHeld(player, false);
        SkillKey.setHeld(player, true);
    }
}
