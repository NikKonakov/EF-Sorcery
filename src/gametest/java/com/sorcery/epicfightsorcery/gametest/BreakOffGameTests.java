package com.sorcery.epicfightsorcery.gametest;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.guard.CeGuardSkill;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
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
import org.slf4j.Logger;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.StunType;

/**
 * The player breaks the wind-up of Final Blow off himself, with the block key. What the client asks for is played
 * here: the word that the button was pressed, and then Epic Fight's request for the guard as long as it is down.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BreakOffGameTests {
    private BreakOffGameTests() {}

    /** Final Blow takes more than this, the Punish after a parry less. */
    private static final float FINAL_BLOW_TAKES = 6.0F;
    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();

    /** When the block key comes in Final Blow, in ticks after the press of the special. The fist goes after 2 seconds. @param breaks does it end the move? */
    private record Case(int tick, boolean breaks) {}

    private static final List<Case> CASES = List.of(new Case(0, true), new Case(6, true), new Case(20, true), new Case(34, true), new Case(37, false));

    private static ServerPlayerPatch brawler(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_break_off", FightingStyle.STEP_IN);
        SorcererSkills.settle(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        patch.toEpicFightMode(false);
        patch.setStamina(patch.getMaxStamina());
        return patch;
    }

    private static Mob zombie(GameTestHelper helper) {
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        zombie.setHealth(200.0F);
        return zombie;
    }

    private static void leave(ServerPlayerPatch patch) {
        patch.resetHolding();
        SorceryPlayers.get(patch.getOriginal()).reset();
        SorcererSkills.settle(patch.getOriginal());
    }

    /** What the client does with a button that is still down: it asks for the guard in every tick, and says that the button was not pressed for it. */
    private static boolean asksForTheGuard(ServerPlayerPatch patch) {
        CeGuardSkill.announce(patch.getOriginal(), false);
        return patch.getSkill(SkillSlots.GUARD).requestHold(patch, null) && patch.isHoldingAny();
    }

    /**
     * In time the move is over and its fist never comes, but he is open as long as the setting says: no guard, no dodge, no blow, no special. Then the
     * guard comes up, because the button is still down, and it blocks and does not parry. Too late, the guard stays down and the blow lands.
     */
    @GameTest(template = "empty")
    public static void theBlockKeyBreaksFinalBlowOffAtAPrice(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Case now : CASES) {
            ServerPlayerPatch patch = brawler(helper);
            ServerPlayer player = patch.getOriginal();
            Mob zombie = zombie(helper);
            int[] tick = {0};
            int[] up = {-1};
            List<String> seen = new ArrayList<>();
            SpecialMoveGameTests.play(patch, SpecialMove.FINAL_BLOW, time -> {
                int since = tick[0]++ - now.tick();
                if (since == 0) {
                    boolean armorBefore = !SpecialMoveGameTests.stunsHim(patch);
                    SpecialMoves.feints(patch);
                    boolean goesOn = SpecialMoveGameTests.plays(patch, SorcerySpecials.FINAL_BLOW) && SpecialMoves.isUnderWay(player);
                    boolean armorAfter = !SpecialMoveGameTests.stunsHim(patch);
                    if (!armorBefore || goesOn == now.breaks() || armorAfter == now.breaks()) {
                        seen.add("hyper armor before " + armorBefore + ", the move goes on " + goesOn + ", hyper armor after " + armorAfter);
                    }
                }
                if (since >= 0 && up[0] < 0 && (now.breaks() || since == 0)) {
                    var state = patch.getEntityState();
                    if (asksForTheGuard(patch)) {
                        up[0] = since;
                    } else if (now.breaks() && (state.canUseSkill() || state.canBasicAttack())) {
                        seen.add("no guard after " + since + " ticks, but he can strike or dodge");
                    }
                }
                if (since > 0 && up[0] == since) {
                    float health = zombie.getHealth();
                    boolean stopped = !patch.tryHurt(player.damageSources().mobAttack(zombie), 3.0F).resultType.dealtDamage();
                    if (!stopped || zombie.getHealth() < health || SpecialMoveGameTests.plays(patch, SorceryDefense.of(FightingStyle.STEP_IN).parries().getFirst())
                            || SpecialMoveGameTests.plays(patch, SorceryDefense.of(FightingStyle.STEP_IN).parries().getLast())) {
                        seen.add("the guard after it: stops a blow " + stopped + ", the zombie loses " + (health - zombie.getHealth()) + ", or it parries");
                    }
                }
            });
            float lost = 200.0F - zombie.getHealth();
            int open = Math.round(SorceryConfig.SPECIAL.finalBlowFeintSeconds.get().floatValue() * 20.0F);
            LOGGER.info("Final Blow broken off after {} ticks: guard up {} ticks later, the zombie lost {}", now.tick(), up[0], lost);
            if (now.breaks() ? lost > 0.0F || up[0] < open - 1 || up[0] > open + 2 : lost < FINAL_BLOW_TAKES || up[0] >= 0) {
                seen.add("the zombie lost " + lost + ", guard up after " + up[0] + " ticks");
            }
            if (!seen.isEmpty()) {
                wrong.add(now + ": " + String.join(", ", seen));
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Whoever sees it through strikes him while he is open: the blow takes his health and staggers him, and no guard comes in between. */
    @GameTest(template = "empty")
    public static void whoeverSeesTheFeintCanPunishIt(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (int later : new int[] {0, 3, 6}) {
            ServerPlayerPatch patch = brawler(helper);
            ServerPlayer player = patch.getOriginal();
            Mob zombie = zombie(helper);
            int[] tick = {0};
            int[] tried = {0};
            SpecialMoveGameTests.play(patch, SpecialMove.FINAL_BLOW, time -> {
                int since = tick[0]++ - 20;
                if (since == 0) {
                    SpecialMoves.feints(patch);
                }
                if (since == later) {
                    tried[0]++;
                    boolean guard = asksForTheGuard(patch);
                    boolean hurt = patch.tryHurt(player.damageSources().mobAttack(zombie), 3.0F).resultType.dealtDamage();
                    patch.applyStun(StunType.SHORT, 0.5F);
                    if (guard || !hurt || !patch.getEntityState().hurt() || SpecialMoveGameTests.plays(patch, SorcerySpecials.FINAL_BLOW_FEINT)) {
                        wrong.add(later + " ticks after it: guard " + guard + ", the blow lands " + hurt + ", he staggers " + patch.getEntityState().hurt());
                    }
                }
            });
            if (tried[0] != 1) {
                wrong.add(later + " ticks after it: nobody struck at him");
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
