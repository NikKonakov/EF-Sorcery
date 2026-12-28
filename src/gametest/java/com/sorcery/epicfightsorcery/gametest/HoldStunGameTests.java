package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.rules.WhipAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the hold ({@code combat/rules/HoldStun}): real mobs on the real server, watched tick by tick.
 * {@code HoldRulesTest} proves the rules themselves; here it is Epic Fight's stun that is counted, because
 * a stun of 0.8 seconds that lasted 0.15 went unnoticed until these tests asked how long.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HoldStunGameTests {
    private HoldStunGameTests() {}

    /** How far a counted stun may be off, in ticks: the test may look before or after the mob's own tick. */
    private static final int SLACK = 2;

    /** Writes down in every tick whether a mob is stunned. */
    private static final class Watch {
        private final List<Boolean> stunned = new ArrayList<>();

        private Watch(GameTestHelper helper, Mob mob) {
            helper.onEachTick(() -> this.stunned.add(TrainingDummy.isStunned(mob)));
        }

        private int longest(boolean state) {
            int longest = 0;
            int run = 0;
            for (boolean now : this.stunned) {
                run = now == state ? run + 1 : 0;
                longest = Math.max(longest, run);
            }
            return longest;
        }

        /** Ticks until he was free for the first time. */
        private int first() {
            int free = this.stunned.indexOf(false);
            return free < 0 ? this.stunned.size() : free;
        }
    }

    /** A Sorcerer in Braced, the style with the slowest hits, looking along +z at a mob that stays where it is. */
    private static ServerPlayer sorcerer(GameTestHelper helper, String name) {
        ServerPlayer player = TestPlayers.standIn(helper, name);
        SorceryPlayers.get(player).awaken();
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.BRACED);
        Vec3 place = helper.absoluteVec(new Vec3(1.5, 1.0, 0.5));
        player.moveTo(place.x, place.y, place.z, 0.0F, 0.0F);
        return player;
    }

    private static <M extends Mob> M still(GameTestHelper helper, EntityType<M> type) {
        M mob = helper.spawn(type, new BlockPos(1, 1, 2));
        mob.setNoAi(true);
        mob.setNoGravity(true);
        return mob;
    }

    private static ServerPlayerPatch patchOf(ServerPlayer player) {
        return EpicFightCapabilities.getServerPlayerPatch(player);
    }

    private static AnimationAccessor<ComboAttackAnimation> hit(int index) {
        return SorceryStyleHits.of(FightingStyle.BRACED).combo().get(index);
    }

    /** The damage of a real punch, without its swing. */
    private static void punch(ServerPlayer player, Mob mob, int index) {
        punch(player, mob, hit(index).get());
    }

    private static void punch(ServerPlayer player, Mob mob, AttackAnimation clip) {
        mob.setHealth(mob.getMaxHealth());
        mob.invulnerableTime = 0;
        // The clip's own damage, which carries the kind of stun drawn into it. The patch's getDamageSource does not.
        mob.hurt(clip.getEpicFightDamageSource(patchOf(player), mob, clip.phases[0]), 1.0F);
    }

    private static int ticks(ModConfigSpec.DoubleValue seconds) {
        return (int) Math.round(seconds.get() * 20.0);
    }

    private static void about(GameTestHelper helper, String what, int ticks, int expected) {
        helper.assertTrue(Math.abs(ticks - expected) <= SLACK, what + " for " + ticks + " ticks, expected " + expected);
    }

    private static void done(GameTestHelper helper, ServerPlayer player, Mob... mobs) {
        for (Mob mob : mobs) {
            mob.discard();
        }
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /** A stun lasts the seconds it was asked for. Epic Fight loses them on the way, and Stuns puts them back. */
    @GameTest(template = "empty")
    public static void aStunLastsAsLongAsAsked(GameTestHelper helper) {
        Mob zombie = still(helper, EntityType.ZOMBIE);
        Mob spider = still(helper, EntityType.CAVE_SPIDER);
        helper.assertTrue(Stuns.apply(zombie, 0.8F) && Stuns.apply(spider, 1.0F), "a zombie or a spider could not be stunned");
        Watch ofZombie = new Watch(helper, zombie);
        Watch ofSpider = new Watch(helper, spider);
        helper.runAfterDelay(40, () -> {
            about(helper, "0.8 s: the zombie was stunned", ofZombie.first(), 16);
            about(helper, "1.0 s: the spider was stunned", ofSpider.first(), 20);
            zombie.discard();
            spider.discard();
            helper.succeed();
        });
    }

    /** So does one in which his body goes the way of the blow: the clip is over sooner, and then he stays in it. A short one cuts it short. */
    @GameTest(template = "empty")
    public static void aWhipLastsAsLongAsAsked(GameTestHelper helper) {
        AnimationAccessor<WhipAnimation> whip = SorceryStyleHits.whipOf(hit(0)).orElseThrow();
        Mob zombie = still(helper, EntityType.ZOMBIE);
        Mob husk = still(helper, EntityType.HUSK);
        Mob spider = still(helper, EntityType.CAVE_SPIDER);
        helper.assertTrue(Stuns.whip(zombie, 1.2F, whip) && Stuns.whip(husk, 0.4F, whip) && Stuns.whip(spider, 0.8F, whip), "somebody could not be stunned");
        helper.assertTrue(plays(zombie, whip) && !plays(spider, whip), "the zombie does not whip round, or the spider does");
        Watch ofZombie = new Watch(helper, zombie);
        Watch ofHusk = new Watch(helper, husk);
        Watch ofSpider = new Watch(helper, spider);
        helper.runAfterDelay(40, () -> {
            about(helper, "1.2 s: the zombie was stunned", ofZombie.first(), 24);
            about(helper, "0.4 s: the husk was stunned", ofHusk.first(), 8);
            about(helper, "0.8 s: the spider was stunned", ofSpider.first(), 16);
            zombie.discard();
            husk.discard();
            spider.discard();
            helper.succeed();
        });
    }

    private static float timeOf(Mob mob) {
        return EpicFightCapabilities.getEntityPatch(mob, LivingEntityPatch.class).getAnimator().getPlayerFor(null).getElapsedTime();
    }

    private static boolean plays(Mob mob, AnimationAccessor<WhipAnimation> whip) {
        // Whoever has done with his clip plays an empty one, which has no name.
        return whip.registryName().equals(EpicFightCapabilities.getEntityPatch(mob, LivingEntityPatch.class).getAnimator().getPlayerFor(null)
            .getRealAnimation().registryName());
    }

    /** The next hit of the series keeps him stunned until it lands. The picture of the one before goes on and does not begin anew. */
    @GameTest(template = "empty")
    public static void theNextHitLetsTheWhipGoOn(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_whip");
        Mob zombie = still(helper, EntityType.ZOMBIE);
        AnimationAccessor<WhipAnimation> whip = SorceryStyleHits.whipOf(hit(0)).orElseThrow();
        punch(player, zombie, 0);
        helper.assertTrue(plays(zombie, whip), "the hook does not take his body with it");
        Watch watch = new Watch(helper, zombie);
        int begins = 10;
        int contact = HoldStun.ticksToContact(patchOf(player), hit(1).get());
        float[] seen = {0.0F};
        helper.runAfterDelay(begins, () -> patchOf(player).playAnimationSynchronized(hit(1), 0.0F));
        helper.runAfterDelay(begins + 5, () -> seen[0] = plays(zombie, whip) ? timeOf(zombie) : -1.0F);
        // Out of reach of the hit itself, or he would whip round the other way. Upward: four blocks on may be a chunk without ticks, and there no stun ends.
        helper.runAfterDelay(begins + 1, () -> zombie.setPos(zombie.position().add(0.0, 4.0, 0.0)));
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(seen[0] > 0.4F, "five ticks into the next hit he is " + seen[0] + " s in the clip");
            about(helper, "with the next hit on its way he was held", watch.first(), begins + contact + SLACK);
            done(helper, player, zombie);
        });
    }

    /** Nobody answers: the mob whose blow was blocked is free again after the time of the config. */
    @GameTest(template = "empty")
    public static void aBlockHoldsForAMomentAndLetsGo(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_block");
        Mob zombie = still(helper, EntityType.ZOMBIE);
        HoldStun.afterBlock(player, zombie);
        Watch watch = new Watch(helper, zombie);
        helper.runAfterDelay(40, () -> {
            about(helper, "after a block the zombie was held", watch.first(), ticks(SorceryConfig.DIVERGENT.holdAfterBlockSeconds));
            helper.assertTrue(watch.longest(false) > 20, "the zombie was held again although nobody attacked");
            done(helper, player, zombie);
        });
    }

    /**
     * The answer begins late in the hold: he stays held until it would land. It never lands, as if it had been
     * broken off, and a second one after it does not hold him either: he is free on time.
     */
    @GameTest(template = "empty")
    public static void anAnswerHoldsHimUntilItLandsAlsoWhenItIsBrokenOff(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_answer");
        ServerPlayerPatch patch = patchOf(player);
        Mob zombie = still(helper, EntityType.ZOMBIE);
        int block = ticks(SorceryConfig.DIVERGENT.holdAfterBlockSeconds);
        int begins = Math.max(1, block - 4);
        int contact = HoldStun.ticksToContact(patch, hit(0).get());
        HoldStun.afterBlock(player, zombie);
        Watch watch = new Watch(helper, zombie);
        helper.runAfterDelay(begins, () -> patch.playAnimationSynchronized(hit(0), 0.0F));
        helper.runAfterDelay(begins + 5, () -> patch.playAnimationSynchronized(hit(1), 0.0F));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(contact > 4 && watch.first() > block + SLACK,
                "the answer lands after " + contact + " ticks, but he was held for only " + watch.first() + " in all");
            about(helper, "with an answer on its way the zombie was held", watch.first(), begins + contact + SLACK);
            helper.assertTrue(watch.longest(false) > 15, "the zombie did not get free");
            done(helper, player, zombie);
        });
    }

    /** A short stun from something else, such as the second impact, lands while an answer is on its way: it does not cut the hold. */
    @GameTest(template = "empty")
    public static void aShorterStunDoesNotCutTheHold(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_not_cut");
        Mob zombie = still(helper, EntityType.ZOMBIE);
        HoldStun.afterParry(player, zombie, 1.5F);
        Watch watch = new Watch(helper, zombie);
        helper.runAfterDelay(10, () -> Stuns.apply(zombie, 0.3F));
        helper.runAfterDelay(45, () -> {
            about(helper, "with a short stun in the middle the zombie was held", watch.first(), 30);
            done(helper, player, zombie);
        });
    }

    /** First hits for ever, as fast as nobody can: he is held no longer than the limit and then has his whole turn. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void punchesWithoutEndLetHimHaveHisTurn(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_endless");
        Mob zombie = still(helper, EntityType.ZOMBIE);
        int limit = ticks(SorceryConfig.DIVERGENT.holdMostInARowSeconds);
        int turn = ticks(SorceryConfig.DIVERGENT.holdTurnSeconds);
        int whole = 2 * (limit + turn);
        punch(player, zombie, 0);
        Watch watch = new Watch(helper, zombie);
        for (int tick = 5; tick < whole; tick += 5) {
            helper.runAfterDelay(tick, () -> punch(player, zombie, 0));
        }
        helper.runAfterDelay(whole, () -> {
            about(helper, "punched without end the zombie was held", watch.longest(true), limit);
            helper.assertTrue(watch.longest(false) >= turn - SLACK,
                "his turn was " + watch.longest(false) + " ticks, expected " + turn);
            done(helper, player, zombie);
        });
    }

    /**
     * The same with energy in the fists: every hit brings its second impact, which stuns too. Three enemies at once:
     * hits without a break, hits with the whole pause after each, and two players on one.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void secondImpactsDoNotTakeHisTurn(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_impacts");
        ServerPlayer other = sorcerer(helper, "sorcery_hold_impacts_other");
        Mob withoutBreak = still(helper, EntityType.ZOMBIE);
        Mob withPauses = still(helper, EntityType.ZOMBIE);
        Mob ofTwo = still(helper, EntityType.ZOMBIE);
        Watch[] watches = {new Watch(helper, withoutBreak), new Watch(helper, withPauses), new Watch(helper, ofTwo)};
        int limit = ticks(SorceryConfig.DIVERGENT.holdMostInARowSeconds);
        int turn = ticks(SorceryConfig.DIVERGENT.holdTurnSeconds);
        int whole = limit + turn + 60;
        series(helper, player, withoutBreak, 1, 8, whole);
        series(helper, player, withPauses, 1, 16, whole);
        series(helper, player, ofTwo, 1, 8, whole);
        series(helper, other, ofTwo, 5, 8, whole);
        helper.runAfterDelay(whole, () -> {
            String[] names = {"without a break", "with pauses", "of two players"};
            for (int index = 0; index < names.length; index++) {
                helper.assertTrue(watches[index].longest(true) > 10, "hits " + names[index] + " did not hold him at all");
                helper.assertTrue(watches[index].longest(false) >= turn - SLACK, "hits " + names[index] + " with impacts: free for only "
                    + watches[index].longest(false) + " ticks in a row, expected " + turn);
            }
            SorceryPlayers.get(other).reset();
            done(helper, player, withoutBreak, withPauses, ofTwo);
        });
    }

    /** Whole series one after the other, and half a second after each hit its second impact. */
    private static void series(GameTestHelper helper, ServerPlayer player, Mob mob, int first, int between, int until) {
        for (int hit = 0; first + hit * between + 10 < until; hit++) {
            int index = hit % 4;
            helper.runAfterDelay(first + hit * between, () -> punch(player, mob, index));
            helper.runAfterDelay(first + hit * between + 10, () -> {
                mob.setHealth(mob.getMaxHealth());
                DivergentFist.strike(player, mob, StyleStep.MASTERY, 0.25F);
            });
        }
    }

    /**
     * After the last hit of a series, and its own longer stun, the next punch does not hold him. His own blow
     * ends that: when it is blocked, he is held at once.
     */
    @GameTest(template = "empty")
    public static void afterTheLastHitItIsHisTurnUntilHisBlowComes(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_last_hit");
        Mob zombie = still(helper, EntityType.ZOMBIE);
        int stun = Math.round(SorceryConfig.STYLE.finisher(FightingStyle.BRACED).stunSeconds() * 20.0F);
        punch(player, zombie, 3);
        Watch watch = new Watch(helper, zombie);
        helper.runAfterDelay(stun + 6, () -> {
            about(helper, "the last hit stunned the zombie", watch.first(), stun);
            punch(player, zombie, 0);
            helper.assertFalse(TrainingDummy.isStunned(zombie), "a punch held him in his turn");
            HoldStun.afterBlock(player, zombie);
            helper.assertTrue(TrainingDummy.isStunned(zombie), "his blocked blow did not end his turn");
            done(helper, player, zombie);
        });
    }

    /**
     * The pause after every hit is the same, so no hit lets him go earlier than the others: neither the last one of
     * Step-in, whose own stun is short, nor Folding's hit in the air, whose pause begins only with the landing.
     */
    @GameTest(template = "empty")
    public static void everyHitHoldsHimThroughThePause(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_pause");
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.STEP_IN);
        Mob first = still(helper, EntityType.ZOMBIE);
        punch(player, first, SorceryStyleHits.of(FightingStyle.STEP_IN).combo().get(3).get());
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.FOLDING);
        Mob second = still(helper, EntityType.ZOMBIE);
        punch(player, second, SorceryStyleHits.of(FightingStyle.FOLDING).air().get());
        Watch ofLastHit = new Watch(helper, first);
        Watch ofAirHit = new Watch(helper, second);
        int pause = ticks(SorceryConfig.DIVERGENT.holdAfterHitSeconds);
        helper.runAfterDelay(40, () -> {
            about(helper, "Step-in's last hit held the zombie", ofLastHit.first(), pause);
            about(helper, "Folding's hit in the air held the zombie", ofAirHit.first(), pause + 4);
            done(helper, player, first, second);
        });
    }

    /** The player ends the series with a special, begun late in the pause after the last hit. It never lands: then it is his turn. */
    @GameTest(template = "empty", timeoutTicks = 150)
    public static void aSpecialOutOfTheLastPauseHoldsHimUntilItLands(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_last_special");
        ServerPlayerPatch patch = patchOf(player);
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.STEP_IN);
        Mob zombie = still(helper, EntityType.ZOMBIE);
        punch(player, zombie, SorceryStyleHits.of(FightingStyle.STEP_IN).combo().get(3).get());
        Watch watch = new Watch(helper, zombie);
        int begins = ticks(SorceryConfig.DIVERGENT.holdAfterHitSeconds) - 4;
        int contact = HoldStun.ticksToContact(patch, SorcerySpecials.FINAL_BLOW.get());
        helper.runAfterDelay(begins, () -> patch.playAnimationSynchronized(SorcerySpecials.FINAL_BLOW, 0.0F));
        helper.runAfterDelay(begins + contact + 30, () -> {
            about(helper, "with a special on its way the zombie was held", watch.first(), begins + contact + SLACK);
            helper.assertTrue(watch.longest(false) > 15, "the zombie did not get free");
            done(helper, player, zombie);
        });
    }

    /** He breaks that special off with the block key: then nobody is held for a blow that never comes, or a wind-up and a block would hold him for free. */
    @GameTest(template = "empty", timeoutTicks = 150)
    public static void aSpecialBrokenOffHoldsHimNoLonger(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_broken_off");
        ServerPlayerPatch patch = patchOf(player);
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.STEP_IN);
        SorcererSkills.settle(player);
        patch.toEpicFightMode(false);
        Mob zombie = still(helper, EntityType.ZOMBIE);
        punch(player, zombie, SorceryStyleHits.of(FightingStyle.STEP_IN).combo().get(3).get());
        Watch watch = new Watch(helper, zombie);
        int begins = ticks(SorceryConfig.DIVERGENT.holdAfterHitSeconds) - 4;
        boolean[] up = {false};
        helper.runAfterDelay(begins, () -> patch.playAnimationSynchronized(SorcerySpecials.FINAL_BLOW, 0.0F));
        helper.runAfterDelay(begins + 15, () -> {
            SpecialMoves.feints(patch);
            up[0] = SpecialMoves.isPlaying(patch, SorcerySpecials.FINAL_BLOW_FEINT.registryName().toString());
        });
        helper.runAfterDelay(begins + 45, () -> {
            helper.assertTrue(up[0], "the block key did not break it off");
            about(helper, "with the special broken off the zombie was held", watch.first(), begins + 15 + 6);
            done(helper, player, zombie);
            SorcererSkills.settle(player);
        });
    }

    /**
     * The hit out of a sprint threw a mob on its back, where no ordinary hit lands, and "the combo cannot go
     * on". In every style it stuns him on his feet for the seconds of the style's setting, the first hit of the series, begun
     * as soon as the player may strike again, finds him still stunned and hurts him, and left alone he is free by himself.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void aSprintHitStunsHimOnHisFeetAndTheSeriesGoesOn(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_sprint_stun");
        // No energy in these blows: a second impact a second later would stun him once more, and that is not asked here.
        TestPlayers.letTheEnergyKeyGo(player);
        SorceryPlayers.get(player).setFocus(0.0F);
        List<String> wrong = new ArrayList<>();
        List<Mob> zombies = new ArrayList<>();
        List<FightingStyle> styles = List.of(FightingStyle.values());
        int free = ticks(SorceryConfig.STYLE.sprintNextHitSeconds);
        // Every step is asked for here, before the test runs. A step that asks for another one while it runs changes the
        // game's list of steps under its feet, and the test server falls over.
        for (int index = 0; index < styles.size(); index++) {
            FightingStyle style = styles.get(index);
            long begins = 1 + (long) index * TICKS_FOR_A_STYLE;
            long alone = begins + TICKS_FOR_A_STYLE / 2;
            SorceryPlayers.get(player).setFightingStyle(style);
            AttackAnimation sprint = SorceryStyleHits.of(style).sprint().get();
            AnimationAccessor<ComboAttackAnimation> first = SorceryStyleHits.of(style).combo().getFirst();
            int lands = free + HoldStun.ticksToContact(patchOf(player), first.get());
            int stun = ticks(SorceryConfig.STYLE.sprintOf(style).stun());
            Mob followed = still(helper, EntityType.ZOMBIE);
            Mob leftAlone = still(helper, EntityType.ZOMBIE);
            Watch watch = new Watch(helper, leftAlone);
            zombies.add(followed);
            zombies.add(leftAlone);

            // The series follows: he begins its first hit as soon as he may strike again.
            helper.runAfterDelay(begins, () -> {
                SorceryPlayers.get(player).setFightingStyle(style);
                punch(player, followed, sprint);
                if (followed.getHealth() >= followed.getMaxHealth() || Stuns.isKnockedDown(followed) || !TrainingDummy.isStunned(followed)) {
                    wrong.add(style.id() + ": the hit out of a sprint hurt him " + (followed.getHealth() < followed.getMaxHealth())
                        + ", threw him down " + Stuns.isKnockedDown(followed) + ", stunned him " + TrainingDummy.isStunned(followed));
                }
            });
            helper.runAfterDelay(begins + free, () -> patchOf(player).playAnimationSynchronized(first, 0.0F));
            helper.runAfterDelay(begins + lands, () -> {
                boolean stunned = TrainingDummy.isStunned(followed);
                boolean lies = Stuns.isKnockedDown(followed);
                punch(player, followed, first.get());
                boolean hurt = followed.getHealth() < followed.getMaxHealth();
                if (!stunned || lies || !hurt) {
                    wrong.add(style.id() + ": the first hit of the series, " + lands + " ticks after the hit out of a sprint, found him stunned "
                        + stunned + ", on the floor " + lies + ", and hurt him " + hurt);
                }
            });
            // Left alone he is free by himself, after the seconds of the setting.
            int[] looksBefore = {0};
            helper.runAfterDelay(alone, () -> {
                SorceryPlayers.get(player).setFightingStyle(style);
                punch(player, leftAlone, sprint);
                looksBefore[0] = watch.stunned.size();
            });
            helper.runAfterDelay(alone + stun + 3L * SLACK, () -> {
                int lasted = watch.stunned.subList(looksBefore[0], watch.stunned.size()).indexOf(false);
                if (lasted < 0 || Math.abs(lasted - stun) > SLACK) {
                    wrong.add(style.id() + ": left alone after the hit out of a sprint he was stunned for " + lasted + " ticks (-1 = still), expected " + stun);
                }
            });
        }
        helper.runAfterDelay(1 + (long) styles.size() * TICKS_FOR_A_STYLE, () -> {
            zombies.forEach(Mob::discard);
            SorceryPlayers.get(player).reset();
            helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
            helper.succeed();
        });
    }

    /** Ticks of the test above for one style: the first half for the series, the second for the zombie that is left alone. */
    private static final int TICKS_FOR_A_STYLE = 80;

    /**
     * The author, from the game: after a parry he had the time for a whole Final Blow, and "to be passive pays more than to be
     * active". After the Punish of a parry the enemy is free in the wind-up of every special, however soon it begins; the first hit of the
     * series and the counter still hold him until they land.
     */
    @GameTest(template = "empty", timeoutTicks = 4 * 5 * TICKS_FOR_AN_ATTACK + 40)
    public static void afterAParryOnlyTheSeriesAndTheCounterHoldHim(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_defence");
        ServerPlayerPatch patch = patchOf(player);
        List<String> wrong = new ArrayList<>();
        List<Mob> zombies = new ArrayList<>();
        int stun = ticks(SorceryConfig.STYLE.punishParryStunSeconds);
        long at = 1;
        for (FightingStyle style : FightingStyle.values()) {
            var defence = SorceryDefense.of(style);
            for (AnimationAccessor<? extends AttackAnimation> attack : List.of(SorceryStyleHits.of(style).combo().getFirst(), defence.answer(),
                    SorceryStyleHits.of(style).sprint(), SorcerySpecials.FINAL_BLOW, SorcerySpecials.GROUND_BLOW)) {
                // No zombie: the last one waits for half a minute, and in the sun that would burn.
                Mob zombie = still(helper, EntityType.HUSK);
                zombies.add(zombie);
                Watch watch = new Watch(helper, zombie);
                int[] looksBefore = {0};
                helper.runAfterDelay(at, () -> {
                    SorceryPlayers.get(player).setFightingStyle(style);
                    HoldStun.afterParry(player, zombie, SorceryConfig.GUARD.parryStunSeconds.get().floatValue());
                    // The Punish that follows by itself comes a moment later in the game, and here it is its blow alone.
                    DefenseState state = player.getData(SorceryAttachments.DEFENSE_STATE);
                    state.parried(OptionalInt.of(zombie.getId()));
                    state.punishesByItself();
                    zombie.invulnerableTime = 0;
                    zombie.hurt(defence.punish().get().blow(patch), 1.0F);
                    patch.playAnimationSynchronized(attack, 0.0F);
                    looksBefore[0] = watch.stunned.size();
                });
                helper.runAfterDelay(at + TICKS_FOR_AN_ATTACK - 1, () -> {
                    int held = watch.stunned.subList(looksBefore[0], watch.stunned.size()).indexOf(false);
                    int lands = HoldStun.ticksToContact(patch, attack.get());
                    boolean goesOn = attack.get() instanceof ComboAttackAnimation;
                    int expected = goesOn ? Math.max(stun, lands + SLACK) : stun;
                    if (held < 0 || Math.abs(held - expected) > SLACK || !goesOn && held >= lands) {
                        wrong.add(style.id() + ", " + attack.registryName().getPath() + ": it lands after " + lands + " ticks, and he was held for "
                            + held + " (-1 = still), expected " + expected);
                    }
                });
                at += TICKS_FOR_AN_ATTACK;
            }
        }
        helper.runAfterDelay(at, () -> {
            zombies.forEach(Mob::discard);
            SorceryPlayers.get(player).reset();
            helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
            helper.succeed();
        });
    }

    /** Ticks of the test above for one attack: longer than any first hit takes to land. */
    private static final int TICKS_FOR_AN_ATTACK = 32;

    /** A golem has no flinch and a player is never held: nothing happens to them, and nothing breaks. */
    @GameTest(template = "empty")
    public static void nobodyIsHeldWhoCannotOrShallNotBe(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_hold_nobody");
        ServerPlayer other = TestPlayers.standIn(helper, "sorcery_hold_other_player");
        other.moveTo(player.getX(), player.getY(), player.getZ() + 1.0, 180.0F, 0.0F);
        Mob golem = still(helper, EntityType.IRON_GOLEM);
        HoldStun.afterBlock(player, golem);
        HoldStun.afterBlock(player, other);
        helper.assertFalse(TrainingDummy.isStunned(golem), "a golem was held");
        helper.assertFalse(TrainingDummy.isStunned(other), "a player was held after a block");
        SorceryPlayers.get(other).reset();
        done(helper, player, golem);
    }
}
