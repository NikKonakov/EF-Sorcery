package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.rules.HeldStill;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlowRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the impact of a heavy blow ({@code combat/special/HeavyImpact}), with Final Blow and the Trickster's headbutt and stomp. The kick of the slide, the other
 * one, is in {@link SlideGameTests}. The player's way and the ticks of the enemy are played here, one after the other, as in
 * the game. What the held picture, the shudder and the sound are like is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HeavyImpactGameTests {

    /** So many ticks of a flight are told when it was wrong: the impact and the start of the flight. */
    private static final int TICKS_TOLD = 12;

    private HeavyImpactGameTests() {
    }

    /**
     * The blows that are measured: from how far away, and how far and how high the enemy flies. The headbutt jumps after
     * whoever the last hit of the series has pushed away, the stomp less far.
     */
    private enum Blow {
        FINAL_BLOW(FightingStyle.STEP_IN, SpecialMove.FINAL_BLOW, SorcerySpecials.FINAL_BLOW, SpecialHit.FINAL_BLOW, new double[] {0.8, 2.2}, 3.0, 5.0),
        HEADBUTT(FightingStyle.FOLDING, SpecialMove.CHASE_HEADBUTT, SorcerySpecials.CHASE_HEADBUTT, SpecialHit.CHASE_HEADBUTT, new double[] {0.8, 2.5, 4.5}, 4.0, 7.0),
        STOMP(FightingStyle.FOLDING, SpecialMove.CHASE_STOMP, SorcerySpecials.CHASE_STOMP, SpecialHit.CHASE_STOMP, new double[] {0.8, 2.2, 3.5}, 4.0, 7.0);

        private final FightingStyle style;
        private final SpecialMove move;
        private final AnimationAccessor<SpecialAnimation> clip;
        private final SpecialHit hit;
        private final double[] distances;
        private final double least;
        private final double most;

        Blow(FightingStyle style, SpecialMove move, AnimationAccessor<SpecialAnimation> clip, SpecialHit hit, double[] distances, double least, double most) {
            this.style = style;
            this.move = move;
            this.clip = clip;
            this.hit = hit;
            this.distances = distances;
            this.least = least;
            this.most = most;
        }
    }

    /** What becomes of the enemy in one test. */
    private enum Enemy { LIVES, IS_KILLED, WHILE_THE_BLOW_IS_BROKEN_OFF }

    /**
     * Blocks, and ticks counted from the hit.
     *
     * @param inTheImpact how far he was from where he was hit just before he flew
     * @param between     from the player's middle to his, when they were nearest
     * @param fliesAfter  the first tick in which he moved away; -1 = never
     * @param waited      in how many ticks the player's clip only crept on
     * @param went        the first ticks from the hit on: the player's place, the enemy's place, and the enemy's speed
     */
    private record Seen(boolean hit, double inTheImpact, double between, int fliesAfter, double back, double up, int waited, List<String> went) {}

    /** He is held where the blow has met him, and when the impact is over he flies several blocks: alive, dead, near and far. */
    @GameTest(template = "empty")
    public static void theEnemyIsHeldAndThenFlies(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 14, null);
        for (Blow blow : Blow.values()) {
            for (Enemy enemy : Enemy.values()) {
                if (enemy == Enemy.IS_KILLED && blow.hit.drivesDownWhomItKills()) {
                    continue; // theHeadbuttDrivesWhomItKillsIntoTheFloor
                }
                measure(helper, blow, enemy, wrong);
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 14, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void measure(GameTestHelper helper, Blow blow, Enemy enemy, List<String> wrong) {
        int impact = Math.round(SorceryConfig.HIT_STOP.impactSeconds(blow.hit) * 20.0F);
        for (double away : blow.distances) {
            Seen seen = SpecialMoveGameTests.withItsWayIfLifted(blow.clip, () -> blowAt(helper, blow, enemy, away));
            // Broken off he flies at once. Else in the tick after the wait; the attack itself needs up to two before it.
            boolean broken = enemy == Enemy.WHILE_THE_BLOW_IS_BROKEN_OFF;
            boolean atTheRightTime = broken ? seen.fliesAfter() >= 1 && seen.fliesAfter() <= 4
                : seen.fliesAfter() >= impact - 1 && seen.fliesAfter() <= impact + 4;
            boolean waits = broken || seen.waited() >= impact - 1 && seen.waited() <= impact + 2;
            // Whoever dies plays Epic Fight's own death for one tick, and it moves him a little.
            double sways = enemy == Enemy.IS_KILLED ? 0.1 : 0.0;
            boolean stays = seen.inTheImpact() < 0.1 + sways && seen.between() > 0.5 - sways;
            // Whoever it kills flies further (combat/rules/KillingBlow).
            double normal = KillingBlowRules.flies(SorceryConfig.SPECIAL.push(blow.hit), FightingStyleRules.liftSpeed(SorceryConfig.SPECIAL.lift(blow.hit), 0.08), 0.08);
            double dead = KillingBlowRules.blocks(normal, SorceryConfig.STYLE.killingBlowTimes.get().floatValue(), blow.hit.whenItKills());
            double least = enemy == Enemy.IS_KILLED ? dead * 0.8 - 0.3 : blow.least;
            double most = enemy == Enemy.IS_KILLED ? dead * 1.2 + 0.3 : blow.most;
            if (!seen.hit() || !stays || !atTheRightTime || !waits || seen.back() < least || seen.back() > most
                    || seen.up() < 0.2 || seen.up() > 0.55) {
                wrong.add(blow + ", " + enemy + " at " + away + " blocks, an impact of " + impact + " ticks: " + seen);
            }
        }
    }

    private static Seen blowAt(GameTestHelper helper, Blow blow, Enemy kind, double away) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_heavy_impact", blow.style);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        player.setPos(SpecialMoveGameTests.RUNWAY);
        patch.preTick();
        // A husk does not burn in the sun, and this one does not walk.
        Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.0);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        husk.setHealth(kind == Enemy.IS_KILLED ? 1.0F : 400.0F);
        husk.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        husk.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, away));
        husk.setOnGround(true);
        float health = husk.getHealth();
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        Vec3 stood = null;
        int sinceTheHit = 0;
        int fliesAfter = -1;
        int waited = 0;
        double inTheImpact = 0.0;
        double between = Double.POSITIVE_INFINITY;
        double back = 0.0;
        double up = 0.0;
        List<String> went = new ArrayList<>();
        SpecialMoves.start(patch, blow.move);
        for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && !husk.isRemoved(); tick++) {
            Vec3 before = husk.position();
            patch.preTick();
            if (SpecialMoveGameTests.plays(patch, blow.clip)) {
                traveller.go(patch, blow.clip.get());
                float moved = playing.getElapsedTime() - playing.getPrevElapsedTime();
                // A twentieth of a tick or more, or a tick that lies half in the impact. In the struck pose it is a thousandth.
                waited += stood != null && moved > 0.002F && moved < 0.03F ? 1 : 0;
            }
            if (kind == Enemy.WHILE_THE_BLOW_IS_BROKEN_OFF && sinceTheHit == 2) {
                patch.playAnimationInstantly(SorceryStyleHits.of(blow.style).combo().get(0));
            }
            SpecialMoves.tick(patch);
            if (stood == null && husk.getHealth() < health) {
                stood = before;
            }
            tick(husk);
            if (stood != null) {
                sinceTheHit++;
                between = Math.min(between, husk.getZ() - player.getZ());
                if (went.size() < TICKS_TOLD) {
                    went.add(String.format(Locale.ROOT, "%.2f/%.2f/%.2f%s", player.getZ() - SpecialMoveGameTests.RUNWAY.z,
                        husk.getZ() - SpecialMoveGameTests.RUNWAY.z, husk.getDeltaMovement().z, husk.onGround() ? "" : " in the air"));
                }
                back = husk.getZ() - stood.z;
                up = Math.max(up, husk.getY() - stood.y);
                if (fliesAfter < 0 && back > 0.3) {
                    fliesAfter = sinceTheHit;
                } else if (fliesAfter < 0) {
                    inTheImpact = Math.max(inTheImpact, Math.abs(back));
                }
            }
        }
        husk.discard();
        SorceryPlayers.get(player).reset();
        return new Seen(stood != null, inTheImpact, between, fliesAfter, back, up, waited, went);
    }

    /**
     * Whom the headbutt kills it does not throw. He goes down on the spot, and when he hits the floor everybody hostile round him is
     * hurt once, a little, and stands stunned where he is: a husk and a slime. A cow, and a husk further off, feel nothing.
     */
    @GameTest(template = "empty")
    public static void theHeadbuttDrivesWhomItKillsIntoTheFloor(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 14, null);
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_drives_down", FightingStyle.FOLDING);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        player.setPos(SpecialMoveGameTests.RUNWAY);
        patch.preTick();
        Mob dies = stands(helper, EntityType.HUSK, 0.0, 1.0);
        dies.setHealth(1.0F);
        Mob husk = stands(helper, EntityType.HUSK, 1.6, 2.4);
        Mob slime = stands(helper, EntityType.SLIME, -1.6, 2.6);
        Mob cow = stands(helper, EntityType.COW, 1.0, 3.8);
        Mob far = stands(helper, EntityType.HUSK, 0.0, 7.0);
        List<Mob> others = List.of(husk, slime, cow, far);
        List<Vec3> stood = others.stream().map(Mob::position).toList();
        float[] health = {husk.getHealth(), slime.getHealth(), cow.getHealth(), far.getHealth()};
        int[] hurt = new int[4];
        boolean[] stunned = new boolean[4];
        double[] went = new double[4];
        double[] deadWent = {0.0, 0.0};
        boolean[] goesDown = {false, false};
        SpecialMoveGameTests.withItsWay(SorcerySpecials.CHASE_HEADBUTT, () -> {
            SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
            SpecialMoves.start(patch, SpecialMove.CHASE_HEADBUTT);
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
                patch.preTick();
                if (patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof ActionAnimation clip) {
                    traveller.go(patch, clip);
                }
                SpecialMoves.tick(patch);
                goesDown[0] |= SpecialMoveGameTests.plays(patch, SorcerySpecials.CHASE_HEADBUTT_KILL);
                if (!dies.isRemoved()) {
                    LivingEntityPatch<?> his = EpicFightCapabilities.getEntityPatch(dies, LivingEntityPatch.class);
                    goesDown[1] |= SpecialMoveGameTests.plays(his, SorcerySpecials.DRIVEN_INTO_THE_FLOOR);
                    tick(dies);
                    deadWent[0] = Math.max(deadWent[0], Math.abs(dies.getZ() - SpecialMoveGameTests.RUNWAY.z - 1.0));
                    deadWent[1] = Math.max(deadWent[1], dies.getY() - SpecialMoveGameTests.RUNWAY.y);
                }
                for (int one = 0; one < 4; one++) {
                    Mob other = others.get(one);
                    hurt[one] += other.getHealth() < health[one] ? 1 : 0;
                    health[one] = other.getHealth();
                    stunned[one] |= TrainingDummy.isStunned(other) || HeldStill.isHeld(other);
                    tick(other);
                    went[one] = Math.max(went[one], other.position().subtract(stood.get(one)).horizontalDistance());
                }
            }
            return null;
        });
        others.forEach(Mob::discard);
        dies.discard();
        SorceryPlayers.get(player).reset();
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 14, null);
        String seen = "both play their clip " + Arrays.toString(goesDown) + ", the dead one went " + deadWent[0] + " and " + deadWent[1] + " up; husk, slime, cow and the far one: hurt "
            + Arrays.toString(hurt) + " times, stunned " + Arrays.toString(stunned) + ", went " + Arrays.toString(went);
        helper.assertTrue(goesDown[0] && goesDown[1] && deadWent[0] < 0.3 && deadWent[1] < 0.2 && hurt[0] == 1 && hurt[1] == 1 && hurt[2] == 0 && hurt[3] == 0
            && stunned[0] && stunned[1] && !stunned[2] && !stunned[3] && went[0] < 0.3 && went[1] < 0.3, seen);
        helper.succeed();
    }

    private static void tick(Mob mob) {
        EventHooks.fireEntityTickPre(mob);
        mob.tick();
        EventHooks.fireEntityTickPost(mob);
    }

    /** One with health enough who goes nowhere by himself, so many blocks to the left of the player and ahead of him. */
    private static Mob stands(GameTestHelper helper, EntityType<? extends Mob> type, double beside, double ahead) {
        Mob mob = SpecialMoveGameTests.put(helper, type, 0.0);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        mob.setHealth(200.0F);
        mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.setPos(SpecialMoveGameTests.RUNWAY.add(beside, 0.0, ahead));
        mob.setOnGround(true);
        return mob;
    }

    /** A blow that meets nobody waits for nothing: the clip runs from the end of the attack to the struck pose as it was drawn. */
    @GameTest(template = "empty")
    public static void aMissWaitsForNothing(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_heavy_miss", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        int[] looked = {0};
        int[] slow = {0};
        SpecialMoveGameTests.play(patch, SpecialMove.FINAL_BLOW, time -> {
            float moved = playing.getElapsedTime() - playing.getPrevElapsedTime();
            boolean afterTheAttack = SpecialMoveGameTests.plays(patch, SorcerySpecials.FINAL_BLOW) && time > 2.12F && time < 2.50F;
            looked[0] += afterTheAttack ? 1 : 0;
            slow[0] += afterTheAttack && moved < 0.045F ? 1 : 0;
        });
        SorceryPlayers.get(player).reset();
        helper.assertTrue(looked[0] >= 5, "the clip was seen after its attack in only " + looked[0] + " ticks");
        helper.assertTrue(slow[0] == 0, "after a miss the clip was slow in " + slow[0] + " ticks");
        helper.succeed();
    }

    /** The picture is held for the heavy blow's own time, whatever the style's strength. */
    @GameTest(template = "empty")
    public static void theHeavyBlowIsHeldForItsOwnTime(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_heavy_hold", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        patch.toEpicFightMode(false);
        player.setData(SorceryAttachments.LAST_HIT_STOP, Optional.empty());
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
        SpecialMoveGameTests.play(patch, SpecialMove.FINAL_BLOW, time -> { });
        zombie.discard();
        HitStop.LastHitStop held = player.getData(SorceryAttachments.LAST_HIT_STOP).orElse(null);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(held != null && held.kind() == HitKind.HEAVIEST && held.attackerHeld()
            && Math.abs(held.seconds() - SorceryConfig.HIT_STOP.impactSeconds(SpecialHit.FINAL_BLOW)) < 0.001F, "Final Blow is " + held);
        helper.succeed();
    }
}
