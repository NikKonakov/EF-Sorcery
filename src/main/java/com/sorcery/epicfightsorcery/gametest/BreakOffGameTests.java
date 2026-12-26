package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.cemoves.CeGuardSkill;
import com.sorcery.epicfightsorcery.cemoves.SorcererSkills;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The player breaks the wind-up of Final Blow off himself, with the block key (the author, Dec 26). What the client asks for is played
 * here as in {@link CeGuardGameTests}: the mod's word about the button, then Epic Fight's request.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BreakOffGameTests {
    private BreakOffGameTests() {}

    /**
     * When the block key comes in Final Blow, in ticks after the press of the special. The fist goes after 2 seconds.
     *
     * @param pressed false = the key has only stayed down since before the move
     * @param breaks  does it end the move?
     */
    private record Case(int tick, boolean pressed, boolean breaks) {}

    /** Final Blow takes more than this, the Punish after a parry less. */
    private static final float FINAL_BLOW_TAKES = 6.0F;

    private static final List<Case> CASES = List.of(new Case(0, true, true), new Case(6, true, true), new Case(20, true, true), new Case(34, true, true),
        new Case(37, true, false), new Case(20, false, false));

    /**
     * In time the move is over at once: the guard is up, he can be stunned again, a blow in that very tick is stopped, and the fist of the move
     * does not come later. That stopped blow is a parry, and the Punish that follows it by itself takes about a punch off the zombie: it is
     * not the move. Too late, or with a button that only stayed down, the guard stays down and the blow lands.
     */
    @GameTest(template = "empty")
    public static void theBlockKeyBreaksFinalBlowOff(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Case now : CASES) {
            ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_break_off", FightingStyle.STEP_IN);
            SorcererSkills.settle(player);
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            patch.toEpicFightMode(false);
            patch.setStamina(patch.getMaxStamina());
            Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
            zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            zombie.setHealth(200.0F);
            int[] tick = {0};
            List<String> seen = new ArrayList<>();
            SpecialMoveGameTests.play(patch, SpecialMove.FINAL_BLOW, time -> {
                if (tick[0]++ != now.tick()) {
                    return;
                }
                boolean hyperArmor = !SpecialMoveGameTests.stunsHim(patch);
                CeGuardSkill.announce(player, now.pressed());
                boolean up = patch.getSkill(SkillSlots.GUARD).requestHold(patch, null) && patch.isHoldingAny();
                boolean goesOn = SpecialMoveGameTests.plays(patch, SorcerySpecials.FINAL_BLOW) && SpecialMoves.isUnderWay(player);
                boolean armorAfter = !SpecialMoveGameTests.stunsHim(patch);
                if (!hyperArmor || up != now.breaks() || goesOn == now.breaks() || armorAfter == now.breaks()) {
                    seen.add("hyper armor before " + hyperArmor + ", guard up " + up + ", the move goes on " + goesOn + ", hyper armor after " + armorAfter);
                }
                if (now.breaks()) {
                    float health = player.getHealth();
                    boolean stopped = !patch.tryHurt(player.damageSources().mobAttack(zombie), 3.0F).resultType.dealtDamage();
                    if (!stopped || player.getHealth() < health) {
                        seen.add("a blow in that tick went through his guard");
                    }
                }
            });
            float lost = 200.0F - zombie.getHealth();
            if (now.breaks() ? lost >= FINAL_BLOW_TAKES || !patch.isHoldingAny() : lost < FINAL_BLOW_TAKES) {
                seen.add("the zombie lost " + lost + ", guard up at the end " + patch.isHoldingAny());
            }
            if (!seen.isEmpty()) {
                wrong.add(now + ": " + String.join(", ", seen));
            }
            patch.resetHolding();
            zombie.discard();
            SorceryPlayers.get(player).reset();
            SorcererSkills.settle(player);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
