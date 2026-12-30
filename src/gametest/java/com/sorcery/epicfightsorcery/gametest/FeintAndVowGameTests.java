package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.skills.AfterimageFeint;
import com.sorcery.epicfightsorcery.energy.skills.AirPushes;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.RiskVow;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorcerySkills;
import com.sorcery.epicfightsorcery.world.entity.AfterimageDecoy;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** The skills that trade one thing for another: Afterimage feint, Risk vow with its No-guard vow, and Air master. */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FeintAndVowGameTests {

    private static final double NEAR = 0.001;

    private FeintAndVowGameTests() {
    }

    private static ServerPlayerPatch tries(GameTestHelper helper, EnergySkill skill) {
        ServerPlayerPatch patch = CursedJumpGameTests.jumper(helper, FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        player.setPos(SpecialMoveGameTests.FIELD);
        player.setHealth(player.getMaxHealth());
        AfterimageFeint.endRest(player);
        EnergySkillGameTests.tries(player, skill);
        return patch;
    }

    private static void leave(ServerPlayerPatch patch, EnergySkill skill) {
        ServerPlayer player = patch.getOriginal();
        decoys(player).forEach(AfterimageDecoy::discard);
        AfterimageFeint.endRest(player);
        player.setHealth(player.getMaxHealth());
        player.setPos(SpecialMoveGameTests.FIELD);
        SorceryPlayers.get(player).setFocus(0.0F);
        if (skill.isOnFor(player)) {
            skill.turn(player);
        }
        CursedJumpGameTests.leave(patch);
    }

    private static List<AfterimageDecoy> decoys(ServerPlayer player) {
        return player.level().getEntitiesOfClass(AfterimageDecoy.class, player.getBoundingBox().inflate(8.0), decoy -> decoy.owner() == player);
    }

    private static float energy(ServerPlayerPatch patch) {
        return CursedJumpGameTests.energy(patch.getOriginal());
    }

    /** With the skill key the dodge back leaves an image for its price. Who was after him goes for it, others do not, and at its end they have him back. */
    @GameTest(template = "empty")
    public static void theDodgeBackLeavesAnImageTheyGoFor(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.AFTERIMAGE_FEINT);
        ServerPlayer player = patch.getOriginal();
        Mob after = DefenseGameTests.toughZombie(helper, 2.0);
        Mob calm = DefenseGameTests.toughMob(helper, EntityType.ZOMBIE, 2.0, 2.0);
        after.setTarget(player);
        float before = energy(patch);
        SkillKey.setHeld(player, false);
        patch.playAnimationSynchronized(SorceryDefense.of(FightingStyle.STEP_IN).step(DefenseMove.BACK), 0.0F);
        CursedJumpGameTests.ticks(patch, 2);
        int withoutTheKey = decoys(player).size();
        SkillKey.setHeld(player, true);
        AfterimageFeint.backDodgeBegins(player);
        List<AfterimageDecoy> stand = decoys(player);
        float paid = before - energy(patch);
        boolean goesForIt = stand.size() == 1 && after.getTarget() == stand.getFirst() && calm.getTarget() == null;
        AfterimageFeint.backDodgeBegins(player);
        int whileItRests = decoys(player).size();
        stand.forEach(AfterimageDecoy::goesAway);
        boolean hasHimBack = after.getTarget() == player && decoys(player).isEmpty();
        after.discard();
        calm.discard();
        leave(patch, EnergySkill.AFTERIMAGE_FEINT);
        helper.assertTrue(withoutTheKey == 0, "without the skill key there are " + withoutTheKey + " images");
        helper.assertTrue(goesForIt, "there are " + stand.size() + " images, and not just whoever was after him goes for it");
        helper.assertTrue(Math.abs(paid - EnergySkill.AFTERIMAGE_FEINT.price()) < NEAR, "it took " + paid);
        helper.assertTrue(whileItRests == 1, "while it rests there are " + whileItRests + " images");
        helper.assertTrue(hasHimBack, "when it is gone they do not go for him again");
        helper.succeed();
    }

    /** A blow bursts the image and makes those beside it stagger, unhurt. His own blow does nothing to it. */
    @GameTest(template = "empty")
    public static void whoeverStrikesTheImageStaggers(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.AFTERIMAGE_FEINT);
        ServerPlayer player = patch.getOriginal();
        Mob zombie = DefenseGameTests.toughZombie(helper, 1.5);
        zombie.setTarget(player);
        AfterimageFeint.backDodgeBegins(player);
        AfterimageDecoy decoy = decoys(player).getFirst();
        decoy.hurt(player.damageSources().playerAttack(player), 5.0F);
        boolean standsAfterHisOwn = !decoy.isRemoved();
        float before = energy(patch);
        SpecialFxPayload sent = SpecialFx.lastSent();
        boolean hurt = decoy.hurt(player.damageSources().mobAttack(zombie), 5.0F);
        boolean staggers = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class).getEntityState().hurt();
        boolean unhurt = zombie.getHealth() == zombie.getMaxHealth();
        boolean gone = decoy.isRemoved() && zombie.getTarget() == player;
        boolean shown = !SpecialFx.sentSince(sent).isEmpty();
        float paid = before - energy(patch);
        zombie.discard();
        leave(patch, EnergySkill.AFTERIMAGE_FEINT);
        helper.assertTrue(standsAfterHisOwn, "his own blow bursts it");
        helper.assertTrue(!hurt && gone && shown, "the blow counts as a hit " + hurt + ", the image is gone " + gone + ", and it is seen " + shown);
        helper.assertTrue(staggers && unhurt && paid == 0.0F, "it staggers " + staggers + ", unhurt " + unhurt + ", for " + paid);
        helper.succeed();
    }

    /** Close to death a skill with the skill key costs half and his hands are faster. One that comes by itself keeps its price, and so does everything at full health. */
    @GameTest(template = "empty")
    public static void closeToDeathTheRiskVowPays(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.RISK_VOW);
        ServerPlayer player = patch.getOriginal();
        float whole = EnergySkill.OUTBURST.price();
        float healthy = EnergySkill.OUTBURST.priceFor(player);
        float usual = RiskVow.handsFaster(player);
        player.setHealth(player.getMaxHealth() * SorceryConfig.ENERGY_SKILLS.riskVowHealth.get().floatValue() - 0.5F);
        float low = EnergySkill.OUTBURST.priceFor(player);
        float byItself = EnergySkill.BREAK_FREE.priceFor(player);
        float before = energy(patch);
        boolean pays = EnergySkill.OUTBURST.pay(player);
        float paid = before - energy(patch);
        float faster = RiskVow.handsFaster(player);
        float gains = RiskVow.gains(player);
        // Energy for half a jump at the usual price: at the brink that is a whole one, and it takes all of it.
        SorceryPlayers.get(player).setCursedEnergy(EnergySkill.CURSED_JUMP.priceFor(player));
        CursedJump.charge(player);
        CursedJumpGameTests.ticks(patch, CursedJumpGameTests.fullCharge() + 1);
        CursedJump.letGo(player);
        float leftAfterAJump = energy(patch);
        leave(patch, EnergySkill.RISK_VOW);
        float half = whole * SorceryConfig.ENERGY_SKILLS.riskVowPrice.get().floatValue();
        helper.assertTrue(Math.abs(healthy - whole) < NEAR && usual == 1.0F, "at full health it costs " + healthy + " of " + whole + ", hands x" + usual);
        helper.assertTrue(pays && Math.abs(low - half) < NEAR && Math.abs(paid - half) < NEAR, "close to death it says " + low + " and takes " + paid + " of " + whole);
        helper.assertTrue(Math.abs(byItself - EnergySkill.BREAK_FREE.price()) < NEAR, "Break free costs " + byItself);
        helper.assertTrue(leftAfterAJump < 0.05F, "a cursed jump reckons with the usual price: " + leftAfterAJump + " is left");
        helper.assertTrue(faster > 1.0F && gains == 1.0F, "his hands are x" + faster + ", his gains x" + gains);
        helper.succeed();
    }

    /** With the No-guard vow no guard comes up and his blows give more; the Risk vow itself does not pay then. */
    @GameTest(template = "empty")
    public static void theNoGuardVowTakesTheGuardAndGivesMore(GameTestHelper helper) {
        ServerPlayerPatch patch = tries(helper, EnergySkill.NO_GUARD_VOW);
        ServerPlayer player = patch.getOriginal();
        player.setHealth(1.0F);
        var slot = patch.getSkill(SorcerySkills.CE_GUARD.get());
        boolean guards = slot != null && SorcerySkills.CE_GUARD.get().checkExecuteCondition(slot);
        float gains = RiskVow.gains(player);
        float price = EnergySkill.OUTBURST.priceFor(player);
        EnergySkill.NO_GUARD_VOW.turn(player);
        boolean guardsWithout = slot != null && SorcerySkills.CE_GUARD.get().checkExecuteCondition(slot);
        float gainsWithout = RiskVow.gains(player);
        leave(patch, EnergySkill.NO_GUARD_VOW);
        helper.assertTrue(!guards && guardsWithout, "with the vow he can guard " + guards + ", without it " + guardsWithout);
        helper.assertTrue(Math.abs(gains - SorceryConfig.ENERGY_SKILLS.noGuardVowGain.get()) < NEAR && gainsWithout == 1.0F,
            "his gains are x" + gains + ", without the vow x" + gainsWithout);
        helper.assertTrue(Math.abs(price - EnergySkill.OUTBURST.price()) < NEAR, "the Risk vow pays beside it: " + price);
        helper.succeed();
    }

    /** One push more in every jump, and each goes farther ahead. */
    @GameTest(template = "empty")
    public static void theAirMasterHasAThirdPushAndGoesFarther(GameTestHelper helper) {
        double[] ahead = new double[2];
        int[] pushes = new int[2];
        for (int master = 0; master < 2; master++) {
            ServerPlayerPatch patch = CursedJumpGameTests.jumper(helper, FightingStyle.STEP_IN);
            ServerPlayer player = patch.getOriginal();
            player.setPos(SpecialMoveGameTests.FIELD);
            if (master == 1) {
                EnergySkillGameTests.tries(player, EnergySkill.AIR_MASTER);
            }
            player.jumpFromGround();
            player.setOnGround(false);
            CursedJumpGameTests.ticks(patch, 3);
            while (pushes[master] < 9) {
                player.setDeltaMovement(Vec3.ZERO);
                if (!AirPushes.push(player, new Vec3(0.0, 0.0, 1.0))) {
                    break;
                }
                CursedJumpGameTests.ticks(patch, 7);
                ahead[master] = player.getDeltaMovement().z;
                pushes[master]++;
            }
            leave(patch, EnergySkill.AIR_MASTER);
        }
        helper.assertTrue(pushes[0] == 2 && pushes[1] == 3, "pushes without and with it: " + pushes[0] + " and " + pushes[1]);
        helper.assertTrue(Math.abs(ahead[1] - ahead[0] * SorceryConfig.ENERGY_SKILLS.airMasterFarther.get()) < 0.01, "ahead " + ahead[0] + " and " + ahead[1]);
        helper.succeed();
    }
}
