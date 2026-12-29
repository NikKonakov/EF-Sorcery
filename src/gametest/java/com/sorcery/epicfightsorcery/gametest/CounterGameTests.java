package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.combat.special.SpecialProtection;
import com.sorcery.epicfightsorcery.combat.special.StanceAnimation;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the Brawler's Counter Barrage ({@code combat/special/Counter}): he waits in a stance, and whoever strikes at him from close by gets
 * a hook, seventeen punches and a last blow. How it looks and how he travels is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CounterGameTests {

    private CounterGameTests() {
    }

    /** Hook, seventeen punches, last blow. */
    private static final int BLOWS = 19;
    /** Seconds in the stance: before it listens, while it does, and when it is over. */
    private static final float TOO_EARLY = 0.05F;
    private static final float LISTENS = 0.60F;
    private static final float TOO_LATE = 1.40F;

    private static ServerPlayerPatch itadori(GameTestHelper helper, String name) {
        return whoCanBeHurt(helper, name, FightingStyle.STEP_IN);
    }

    static ServerPlayerPatch whoCanBeHurt(GameTestHelper helper, String name, FightingStyle style) {
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, SpecialMoveGameTests.sorcerer(helper, name, style));
        // A stand-in cannot be hurt for real, but what is asked before the damage is asked all the same.
        patch.getOriginal().getAbilities().invulnerable = false;
        return patch;
    }

    static void leave(ServerPlayerPatch patch) {
        SorceryPlayers.get(patch.getOriginal()).reset();
    }

    static Mob tough(GameTestHelper helper, double ahead) {
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, ahead);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        zombie.setHealth(200.0F);
        return zombie;
    }

    static void tick(ServerPlayerPatch patch) {
        patch.preTick();
        SpecialMoves.tick(patch);
    }

    static float timeIn(ServerPlayerPatch patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime();
    }

    /** He goes into the stance and has waited in it for so long. */
    private static void waits(ServerPlayerPatch patch, float until) {
        waits(patch, SpecialMove.COUNTER_BARRAGE, until);
    }

    static void waits(ServerPlayerPatch patch, SpecialMove stance, float until) {
        patch.preTick();
        SpecialMoves.start(patch, stance);
        for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && timeIn(patch) < until; tick++) {
            tick(patch);
        }
    }

    static boolean hits(ServerPlayerPatch patch, DamageSource blow) {
        return patch.tryHurt(blow, 3.0F).resultType.dealtDamage();
    }

    static boolean hits(ServerPlayerPatch patch, Mob attacker) {
        return hits(patch, attacker.damageSources().mobAttack(attacker));
    }

    private static boolean answers(ServerPlayerPatch patch) {
        return SpecialMoveGameTests.plays(patch, SorcerySpecials.COUNTER_ANSWER);
    }

    /** The blow does nothing, all nineteen of his arrive, the enemy keeps his feet until the last one, and that one lays him down. */
    @GameTest(template = "empty")
    public static void whoeverStrikesAtTheStanceGetsTheWholeAnswer(GameTestHelper helper) {
        ServerPlayerPatch patch = itadori(helper, "sorcery_test_counter");
        Mob zombie = tough(helper, 1.2);
        waits(patch, LISTENS);
        boolean hurt = hits(patch, zombie);
        boolean answered = answers(patch);
        int blows = 0;
        int fellAfter = 0;
        float health = zombie.getHealth();
        for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && answers(patch); tick++) {
            tick(patch);
            if (zombie.getHealth() < health) {
                health = zombie.getHealth();
                blows++;
            }
            if (fellAfter == 0 && Stuns.isKnockedDown(zombie)) {
                fellAfter = blows;
            }
        }
        zombie.discard();
        leave(patch);
        helper.assertTrue(!hurt && answered, "the blow hit him: " + hurt + ", he answers: " + answered);
        helper.assertTrue(blows == BLOWS && fellAfter == BLOWS, blows + " blows landed, he fell after " + fellAfter);
        helper.succeed();
    }

    /**
     * The small punches meet everybody right in front of him, and the last blow throws them all. The hook is for the one who struck. Two
     * stand beside that one: the healthy one gets every punch for a share and falls with him, the weak one dies of the last blow and flies to his own side.
     * Nobody touches the one behind him and the cow.
     */
    @GameTest(template = "empty")
    public static void theAnswerMeetsEverybodyInFrontOfHim(GameTestHelper helper) {
        ServerPlayerPatch patch = itadori(helper, "sorcery_test_counter_wide");
        ServerPlayer player = patch.getOriginal();
        Mob first = tough(helper, 1.2);
        Mob healthy = tough(helper, 1.0);
        healthy.setPos(healthy.position().add(0.9, 0.0, 0.0));
        Mob weak = tough(helper, 1.0);
        weak.setPos(weak.position().add(-0.9, 0.0, 0.0));
        weak.setHealth(3.0F);
        Mob behind = tough(helper, -1.2);
        Mob cow = SpecialMoveGameTests.put(helper, EntityType.COW, 0.9);
        cow.setPos(cow.position().add(-0.6, 0.0, 0.0));
        float cowsHealth = cow.getHealth();
        Vec3 stood = weak.position();
        waits(patch, LISTENS);
        hits(patch, first);
        int blows = 0;
        float ofTheHook = 0.0F;
        float health = healthy.getHealth();
        int weakDiedAfter = 0;
        for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && answers(patch); tick++) {
            tick(patch);
            if (healthy.getHealth() < health) {
                health = healthy.getHealth();
                blows++;
            }
            if (blows == 0) {
                ofTheHook = 200.0F - first.getHealth();
            }
            if (weakDiedAfter == 0 && !weak.isAlive()) {
                weakDiedAfter = blows;
            }
        }
        float share = (200.0F - health) / (200.0F - first.getHealth() - ofTheHook);
        boolean fell = Stuns.isKnockedDown(healthy) && Stuns.isKnockedDown(first);
        double flewAside = stood.x - player.getX();
        double way = weak.getDeltaMovement().x * Math.signum(flewAside);
        boolean spared = behind.getHealth() == 200.0F && cow.getHealth() == cowsHealth;
        List.of(first, healthy, weak, behind, cow).forEach(Mob::discard);
        leave(patch);
        helper.assertTrue(ofTheHook > 0.0F && blows == BLOWS - 1 && Math.abs(share - SorceryConfig.SPECIAL.crowdShare()) < 0.06F && fell,
            "the one beside got " + blows + " blows, " + share + " of what the first one got, after a hook of " + ofTheHook + "; both fell: " + fell);
        helper.assertTrue(weakDiedAfter == BLOWS - 1 && way > 0.0, "the weak one died after blow " + weakDiedAfter + " and flew " + way + " to his side");
        helper.assertTrue(spared, "the one behind or the cow was hit");
        helper.succeed();
    }

    /**
     * Only the last blow kills: somebody weak lives through the eighteen before it, and all of them land. The last one
     * kills him through any armor, and nobody who has health left for more. Broken off, he lives.
     */
    @GameTest(template = "empty")
    public static void onlyTheLastBlowOfTheAnswerKills(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String who : List.of("weak", "in armor", "with absorption", "tough in armor", "broken off")) {
            ServerPlayerPatch patch = itadori(helper, "sorcery_test_counter_kills");
            Mob zombie = tough(helper, 1.2);
            if (!who.startsWith("tough")) {
                zombie.setHealth(1.5F);
            }
            if (who.contains("armor")) {
                zombie.getAttribute(Attributes.ARMOR).setBaseValue(30.0);
                zombie.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(20.0);
            }
            if (who.equals("with absorption")) {
                zombie.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(1.0);
                zombie.setAbsorptionAmount(1.0F);
            }
            waits(patch, LISTENS);
            hits(patch, zombie);
            int blows = 0;
            int diedOf = 0;
            float least = Float.MAX_VALUE;
            float left = zombie.getHealth() + zombie.getAbsorptionAmount();
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && answers(patch); tick++) {
                tick(patch);
                float now = zombie.getHealth() + zombie.getAbsorptionAmount();
                if (now < left) {
                    left = now;
                    blows++;
                }
                if (zombie.isAlive()) {
                    least = Math.min(least, now);
                } else if (diedOf == 0) {
                    diedOf = blows;
                }
                if (who.equals("broken off") && blows == 10) {
                    patch.playAnimationInstantly(Animations.BIPED_HIT_SHORT);
                    tick(patch);
                }
            }
            boolean right = switch (who) {
                case "tough in armor" -> blows == BLOWS && diedOf == 0;
                case "broken off" -> blows == 10 && diedOf == 0;
                default -> blows == BLOWS && diedOf == BLOWS;
            };
            if (!right || least < 0.99F) {
                wrong.add(who + ": " + blows + " blows landed, he died of number " + diedOf + " and had " + least + " left before");
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** From behind, from further away, an arrow, and before or after the stance listens: all of that hits him, and no answer comes. */
    @GameTest(template = "empty")
    public static void everythingElseHitsHim(GameTestHelper helper) {
        ServerPlayerPatch patch = itadori(helper, "sorcery_test_counter_hit");
        List<String> wrong = new ArrayList<>();
        Mob near = tough(helper, 1.2);
        Mob behind = tough(helper, -1.2);
        Mob far = tough(helper, 3.6);
        Arrow arrow = EntityType.ARROW.create(helper.getLevel());
        helper.assertTrue(arrow != null, "no arrow could be made");
        record Case(String what, float at, DamageSource blow) {}
        for (Case one : List.of(new Case("from behind", LISTENS, behind.damageSources().mobAttack(behind)),
                new Case("from 3.6 blocks away", LISTENS, far.damageSources().mobAttack(far)),
                new Case("an arrow", LISTENS, near.damageSources().arrow(arrow, near)),
                new Case("too early", TOO_EARLY, near.damageSources().mobAttack(near)),
                new Case("too late", TOO_LATE, near.damageSources().mobAttack(near)))) {
            waits(patch, one.at());
            boolean hurt = hits(patch, one.blow());
            if (!hurt || answers(patch)) {
                wrong.add(one.what() + ": hit " + hurt + ", he answers " + answers(patch));
            }
        }
        near.discard();
        behind.discard();
        far.discard();
        leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** From the slip to the last blow a second enemy does nothing to him; after it he can be hit like anybody. */
    @GameTest(template = "empty")
    public static void aSecondEnemyDoesNothingToHimInTheAnswer(GameTestHelper helper) {
        ServerPlayerPatch patch = itadori(helper, "sorcery_test_counter_crowd");
        Mob first = tough(helper, 1.2);
        Mob second = tough(helper, 1.6);
        waits(patch, LISTENS);
        hits(patch, first);
        tick(patch);
        tick(patch);
        float early = timeIn(patch);
        boolean inTheSlip = hits(patch, second);
        while (answers(patch) && timeIn(patch) < 1.0F) {
            tick(patch);
        }
        boolean later = hits(patch, second);
        while (answers(patch) && !Stuns.isKnockedDown(first)) {
            tick(patch);
        }
        // The last blow of the answer is a heavy one: while its picture stands nothing hurts him (combat/special/Protection). He hears of the
        // hit a tick after it.
        tick(patch);
        for (int picture = 0; picture < UntouchableGameTests.PICTURE_AT_MOST && SpecialProtection.isUntouchable(patch.getOriginal()); picture++) {
            tick(patch);
        }
        boolean afterwards = hits(patch, second);
        first.discard();
        second.discard();
        leave(patch);
        helper.assertTrue(!inTheSlip, "a second blow at " + early + " s hit him");
        helper.assertTrue(!later, "a blow in the middle of his punches hit him");
        helper.assertTrue(afterwards, "after the last blow he still cannot be hit");
        helper.succeed();
    }

    /** Nobody strikes: he hurts nobody, and he is free only when the stance is over. */
    @GameTest(template = "empty")
    public static void aStanceNobodyStrikesAtOnlyCostsTime(GameTestHelper helper) {
        ServerPlayerPatch patch = itadori(helper, "sorcery_test_counter_alone");
        Mob zombie = tough(helper, 1.2);
        waits(patch, TOO_LATE);
        boolean freeTooEarly = patch.getEntityState().canBasicAttack() || patch.getEntityState().canUseSkill();
        for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
            tick(patch);
        }
        boolean free = patch.getEntityState().canBasicAttack();
        boolean over = SpecialMoves.moveRunning(patch.getOriginal()).isEmpty();
        float health = zombie.getHealth();
        zombie.discard();
        leave(patch);
        helper.assertTrue(!freeTooEarly && free && over, "free too early " + freeTooEarly + ", free in the end " + free + ", over " + over);
        helper.assertTrue(health == 200.0F, "the stance alone took " + (200.0F - health));
        helper.succeed();
    }

    /** They differ in the picture only. */
    @GameTest(template = "empty")
    public static void everyStanceListensInTheSameMoments(GameTestHelper helper) {
        StanceAnimation usual = SorcerySpecials.COUNTER_STANCES.getFirst().get();
        List<String> wrong = new ArrayList<>();
        for (AnimationAccessor<StanceAnimation> accessor : SorcerySpecials.COUNTER_STANCES) {
            StanceAnimation stance = accessor.get();
            if (Math.abs(stance.getTotalTime() - usual.getTotalTime()) > 0.001F || stance.listensAt(TOO_EARLY) || !stance.listensAt(LISTENS)
                    || stance.listensAt(TOO_LATE)) {
                wrong.add(accessor.registryName() + " is " + stance.getTotalTime() + " s long");
            }
        }
        helper.assertTrue(wrong.isEmpty() && SorcerySpecials.COUNTER_STANCES.size() > 1, String.join("; ", wrong));
        helper.succeed();
    }

    /** After a hit of the series "sneak" gives the stance; with "back" as without a key it is the knee, and after the last hit the uppercut. */
    @GameTest(template = "empty")
    public static void sneakAfterAHitGivesTheStance(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        List<AnimationAccessor<? extends AttackAnimation>> series = new ArrayList<>(SorceryStyleHits.of(FightingStyle.STEP_IN).combo());
        for (AnimationAccessor<? extends AttackAnimation> hit : series) {
            ServerPlayerPatch patch = itadori(helper, "sorcery_test_counter_key");
            Mob zombie = tough(helper, 0.9);
            patch.preTick();
            patch.playAnimationInstantly(hit);
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && zombie.getHealth() == 200.0F; tick++) {
                tick(patch);
            }
            boolean last = hit == series.getLast();
            SpecialMove expected = last ? SpecialMove.RISING_UPPERCUT : SpecialMove.COUNTER_BARRAGE;
            SpecialMove sneaking = SpecialPress.moveNow(patch, ChaseRules.Held.SNEAK).orElse(null);
            SpecialMove withBack = SpecialPress.moveNow(patch, ChaseRules.Held.BACK).orElse(null);
            SpecialMove alone = SpecialPress.moveNow(patch).orElse(null);
            if (sneaking != expected || withBack != alone || alone != (last ? SpecialMove.RISING_UPPERCUT : SpecialMove.KNEE_UP)) {
                wrong.add(hit.registryName().getPath() + ": sneaking " + sneaking + ", with back " + withBack + ", without " + alone);
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
