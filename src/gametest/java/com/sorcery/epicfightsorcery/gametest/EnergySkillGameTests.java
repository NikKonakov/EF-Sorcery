package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.dev.testui.TestUi;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.skills.BorrowedTime;
import com.sorcery.epicfightsorcery.energy.skills.BreakFree;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.JumpAtEnemy;
import com.sorcery.epicfightsorcery.energy.skills.Pierce;
import com.sorcery.epicfightsorcery.energy.skills.Rebound;
import com.sorcery.epicfightsorcery.energy.skills.Rubble;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.energy.skills.SkillKeyPayload;
import com.sorcery.epicfightsorcery.energy.skills.StartedSkills;
import com.sorcery.epicfightsorcery.energy.skills.Thorns;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.world.entity.RubbleStone;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightMobEffects;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The skills of cursed energy that have no place among the tests of the block ({@code energy/}): borrowed time, the Rebound,
 * breaking free and Pierce.
 * The Outburst and the Thorns belong to the raised guard and are tested in {@link DefenseGameTests}; the Rubble has {@link RubbleGameTests}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EnergySkillGameTests {
    private EnergySkillGameTests() {}

    private static final float CLOSE = 0.01F;
    /** The one case of its test in which he does get borrowed time. */
    private static final String GIVES_TIME = "the blow of one who lives, with a full bar";
    private static final String ARROW_GIVES_TIME = "the arrow of one who lives";

    private static float energy(ServerPlayer player) {
        return SorceryPlayers.get(player).getCursedEnergy();
    }

    // =====================================================================
    // Borrowed time
    // =====================================================================

    /** A fighter with this share of a full bar who owes nothing and whose borrowed time has rested. */
    private static ServerPlayerPatch mortal(GameTestHelper helper, float shareOfTheBar) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_borrowed_time", FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        player.removeData(SorceryAttachments.DEBT);
        player.removeData(SorceryAttachments.BORROWED_AT);
        player.setHealth(player.getMaxHealth());
        SorceryPlayers.get(player).setCursedEnergy(shareOfTheBar * SorceryConfig.ceTuning().capacity());
        tries(player, EnergySkill.BORROWED_TIME);
        return patch;
    }

    /** The skill is off in the game until skills can be chosen: this tester tries it, as with the switch of the test menu. */
    static void tries(ServerPlayer player, EnergySkill skill) {
        if (!skill.isOnFor(player)) {
            skill.turn(player);
        }
    }

    private static void rise(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        player.removeData(SorceryAttachments.DEBT);
        player.removeData(SorceryAttachments.BORROWED_AT);
        player.setHealth(player.getMaxHealth());
        DefenseGameTests.leave(patch);
    }

    /**
     * Borrowed time: a blow that would kill leaves him standing with a debt of three blows on the one who
     * struck, and takes nothing from the bar at once. Blows on somebody else do not count. A blow he takes meanwhile does not hurt him
     * and adds one to what he owes; fire adds nothing. The last blow that is owed pays the debt and he keeps two hearts, and so does
     * the creditor's death. Then the skill rests: the next killing blow kills.
     */
    @GameTest(template = "empty")
    public static void aKillingBlowGivesTimeToEarnTheLifeBack(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        int hits = SorceryConfig.ENERGY_SKILLS.borrowedTimeHits.get();
        float keeps = SorceryConfig.ENERGY_SKILLS.borrowedTimeHealth.get().floatValue();
        float full = SorceryConfig.ceTuning().capacity();
        for (boolean byHisDeath : new boolean[] {false, true}) {
            ServerPlayerPatch patch = mortal(helper, 1.0F);
            ServerPlayer player = patch.getOriginal();
            Mob creditor = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
            Mob other = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 2.4);
            boolean borrowed = BorrowedTime.borrows(player, player.damageSources().mobAttack(creditor));
            SpecialFxPayload shown = SpecialFx.lastSent();
            boolean signs = shown != null && shown.moment() == FxMoment.OWES_BLOWS && shown.blow() == hits && shown.strength() == 1.0F && shown.targets().contains(creditor.getId());
            boolean stands = player.getHealth() == 1.0F && energy(player) == full && BorrowedTime.debtOf(player).hitsLeft() == hits
                && BorrowedTime.debtOf(player).creditor() == creditor.getId();
            BorrowedTime.landed(player, other);
            BorrowedTime.creditorDied(player, other);
            boolean othersDoNotCount = BorrowedTime.debtOf(player).hitsLeft() == hits;
            // Through the game's own way of hurting him: the blow of a second enemy, then fire.
            boolean stopped = CommonHooks.onEntityIncomingDamage(player, new DamageContainer(player.damageSources().mobAttack(other), 6.0F));
            boolean aBlowAddsOne = stopped && BorrowedTime.debtOf(player).hitsLeft() == hits + 1 && player.getHealth() == 1.0F && player.isAlive();
            stopped = CommonHooks.onEntityIncomingDamage(player, new DamageContainer(player.damageSources().onFire(), 6.0F));
            boolean fireAddsNothing = stopped && BorrowedTime.debtOf(player).hitsLeft() == hits + 1 && player.getHealth() == 1.0F;
            boolean openUntilTheLast = true;
            if (byHisDeath) {
                BorrowedTime.creditorDied(player, creditor);
            } else {
                for (int hit = 0; hit < hits + 1; hit++) {
                    openUntilTheLast &= BorrowedTime.debtOf(player).runs();
                    BorrowedTime.landed(player, creditor);
                }
            }
            boolean lives = !BorrowedTime.debtOf(player).runs() && player.getHealth() == keeps;
            signs &= SpecialFx.lastSent().moment() == FxMoment.OWES_BLOWS && SpecialFx.lastSent().blow() == 0;
            // The bar is full, and the skill still rests.
            boolean again = BorrowedTime.borrows(player, player.damageSources().mobAttack(creditor));
            if (!borrowed || !signs || !stands || !othersDoNotCount || !aBlowAddsOne || !fireAddsNothing || !openUntilTheLast || !lives || again
                    || BorrowedTime.restLeft(player) <= 0) {
                wrong.add((byHisDeath ? "the creditor dies" : (hits + 1) + " blows") + ": borrowed " + borrowed + ", its signs come and go " + signs + ", stands with 1 health and the bar untouched " + stands
                    + ", blows on others do not count " + othersDoNotCount + ", a blow he took added one and did not hurt " + aBlowAddsOne
                    + ", fire added nothing " + fireAddsNothing + ", open until the last blow " + openUntilTheLast + ", lives with " + player.getHealth()
                    + " of " + keeps + ", a second time at once " + again + ", rests " + BorrowedTime.restLeft(player) + " ticks");
            }
            creditor.discard();
            other.discard();
            rise(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The bar is the clock of the debt: it runs down at one speed for everybody, so half a bar gives half the
     * time of a full one, and nothing fills it meanwhile. With blows still owed when it is empty he dies after all, in the tick it
     * runs out and not before.
     */
    @GameTest(template = "empty")
    public static void theBarIsTheClockOfTheDebt(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float aSecond = EnergySkill.BORROWED_TIME.price();
        for (float bar : new float[] {1.0F, 0.5F}) {
            ServerPlayerPatch patch = mortal(helper, bar);
            ServerPlayer player = patch.getOriginal();
            Mob creditor = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
            boolean borrowed = BorrowedTime.borrows(player, player.damageSources().mobAttack(creditor));
            int ticks = BorrowedTime.ticksLeft(player);
            boolean asLongAsTheBarHolds = ticks == Math.round(bar * SorceryConfig.ceTuning().capacity() / aSecond * 20.0F);
            BorrowedTime.landed(player, creditor);
            BorrowedTime.tick(player);
            float afterATick = energy(player);
            // A hit he lands gives no energy while the clock runs.
            CursedEnergy.hitDealt(player, creditor, 4.0F, 20.0F);
            boolean nothingFillsIt = energy(player) == afterATick && Math.abs(bar * SorceryConfig.ceTuning().capacity() - afterATick - aSecond / 20.0F) < CLOSE;
            for (int tick = 1; tick < ticks - 1; tick++) {
                BorrowedTime.tick(player);
            }
            boolean stillStands = BorrowedTime.debtOf(player).runs() && player.getHealth() == 1.0F;
            BorrowedTime.tick(player);
            BorrowedTime.tick(player);
            boolean dead = !BorrowedTime.debtOf(player).runs() && player.getHealth() == 0.0F;
            if (!borrowed || !asLongAsTheBarHolds || !nothingFillsIt || !stillStands || !dead) {
                wrong.add("bar " + bar + ": borrowed " + borrowed + ", time " + ticks + " ticks is what the bar holds " + asLongAsTheBarHolds
                    + ", a tick took its share and a hit gave nothing " + nothingFillsIt + " (" + afterATick + ", then " + energy(player)
                    + "), a tick before the end he still stands " + stillStands + ", with the bar empty he is dead " + dead);
            }
            creditor.discard();
            rise(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The author, playing: "a slime comes, and my whole screen is full of these signs". A slime hurts by its touch in every tick, and a
     * stopped blow gives no rest. One enemy adds one blow a second and not more, each of two enemies his own; and a real slime that lies
     * on a real player for two seconds adds one or two.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH, timeoutTicks = 200)
    public static void aSlimeAddsOneBlowASecondToTheDebt(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryPlayers.get(player).awaken();
        tries(player, EnergySkill.BORROWED_TIME);
        int seconds = 2;
        int begins = RealEventGameTests.SPAWN_PROTECTION_TICKS;
        AtomicReference<Slime> slime = new AtomicReference<>();
        AtomicInteger owed = new AtomicInteger();
        // All of it is planned before the test runs: the game cannot take that many new steps in the middle of one.
        helper.runAfterDelay(begins, () -> {
            slime.set(helper.spawn(EntityType.SLIME, new BlockPos(1, 1, 1)));
            slime.get().setSize(2, true);
            SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
            helper.assertTrue(BorrowedTime.borrows(player, player.damageSources().mobAttack(slime.get())), "the killing blow gave him no time");
            owed.set(BorrowedTime.debtOf(player).hitsLeft());
        });
        for (int tick = 1; tick <= seconds * 20; tick++) {
            helper.runAfterDelay(begins + tick, () -> {
                slime.get().moveTo(player.getX(), player.getY(), player.getZ());
                // The call the game makes in every tick for whoever he touches.
                slime.get().playerTouch(player);
            });
        }
        helper.runAfterDelay(begins + seconds * 20 + 1, () -> {
            int more = BorrowedTime.debtOf(player).hitsLeft() - owed.get();
            player.removeData(SorceryAttachments.DEBT);
            slime.get().discard();
            helper.assertTrue(more >= 1 && more <= seconds, "in " + seconds + " seconds the slime added " + more + " blows to " + owed);
            helper.succeed();
        });
    }

    /** The creditor is a player: his death pays the debt too, but not a death that his own borrowed time calls off. Both are real players and die by real damage. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH, timeoutTicks = 200)
    public static void aPlayersDeathPaysTheDebtUnlessHeIsSaved(GameTestHelper helper) {
        ServerPlayer debtor = TestPlayers.join(helper);
        ServerPlayer creditor = TestPlayers.join(helper);
        for (ServerPlayer player : List.of(debtor, creditor)) {
            SorceryPlayers.get(player).awaken();
            tries(player, EnergySkill.BORROWED_TIME);
        }
        helper.runAfterDelay(RealEventGameTests.SPAWN_PROTECTION_TICKS, () -> {
            Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));
            for (ServerPlayer player : List.of(debtor, creditor)) {
                SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
            }
            boolean owes = BorrowedTime.borrows(debtor, debtor.damageSources().playerAttack(creditor));
            creditor.hurt(creditor.damageSources().mobAttack(husk), 1000.0F);
            boolean saved = creditor.isAlive() && BorrowedTime.debtOf(creditor).runs();
            boolean stillOwes = BorrowedTime.debtOf(debtor).runs();
            // The damage of /kill, which no skill holds off.
            creditor.hurt(creditor.damageSources().genericKill(), Float.MAX_VALUE);
            boolean died = !creditor.isAlive();
            boolean paid = !BorrowedTime.debtOf(debtor).runs() && debtor.getHealth() > 1.0F;
            debtor.removeData(SorceryAttachments.DEBT);
            husk.discard();
            helper.assertTrue(owes && saved && stillOwes && died && paid, "owes " + owes + ", the creditor was saved " + saved + ", the debt hung on " + stillOwes
                + ", the creditor died " + died + ", the debt was paid " + paid);
            helper.succeed();
        });
    }

    /** Epic Fight makes the source of an arrow's damage itself and asks the arrow for its owner, not the call for the shooter. */
    private static DamageSource arrowOf(Mob shooter) {
        AbstractArrow arrow = EntityType.ARROW.create(shooter.level());
        arrow.setOwner(shooter);
        return shooter.damageSources().arrow(arrow, shooter);
    }

    /** Less than a second of time in the bar, nobody alive behind the blow, a fall, a fireball, an explosion, a Human: the blow kills as ever and nothing runs down. The blow of one who lives and his arrow, with a full bar, do give him time. */
    @GameTest(template = "empty")
    public static void onlyABlowOfSomebodyAliveGivesTime(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        record Case(String what, float bar, boolean human, BiFunction<Mob, Mob, DamageSource> blow) {}
        for (Case one : List.of(
                // Nothing speaks against this one: without it all the others could get no time for a reason of their own.
                new Case(GIVES_TIME, 1.0F, false, (zombie, gone) -> zombie.damageSources().mobAttack(zombie)),
                new Case("half a second of time in the bar", EnergySkill.BORROWED_TIME.price() / SorceryConfig.ceTuning().capacity() / 2.0F, false, (zombie, gone) -> zombie.damageSources().mobAttack(zombie)),
                new Case("the one who struck is dead", 1.0F, false, (zombie, gone) -> zombie.damageSources().mobAttack(gone)),
                new Case("a fall", 1.0F, false, (zombie, gone) -> zombie.damageSources().fall()),
                new Case(ARROW_GIVES_TIME, 1.0F, false, (zombie, gone) -> arrowOf(zombie)),
                new Case("something else he threw", 1.0F, false, (zombie, gone) -> zombie.damageSources().mobProjectile(gone, zombie)),
                new Case("he blew up", 1.0F, false, (zombie, gone) -> zombie.damageSources().explosion(zombie, zombie)),
                new Case("a Human", 1.0F, true, (zombie, gone) -> zombie.damageSources().mobAttack(zombie)))) {
            ServerPlayerPatch patch = mortal(helper, one.bar());
            ServerPlayer player = patch.getOriginal();
            // After him: whoever makes a fighter clears the place first.
            Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
            Mob gone = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 2.4);
            gone.setHealth(0.0F);
            if (one.human()) {
                SorceryPlayers.get(player).setPath(SorceryPath.HUMAN);
            }
            float before = energy(player);
            boolean borrowed = BorrowedTime.borrows(player, one.blow().apply(zombie, gone));
            boolean expected = one.what().equals(GIVES_TIME) || one.what().equals(ARROW_GIVES_TIME);
            if (borrowed != expected || BorrowedTime.debtOf(player).runs() != expected || energy(player) != before) {
                wrong.add(one.what() + ": he got borrowed time " + borrowed + ", energy " + before + " and then " + energy(player));
            }
            zombie.discard();
            gone.discard();
            rise(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // Rebound
    // =====================================================================

    /**
     * Rebound: whom a blow of the player sends flying and a wall stops comes back towards him, bent over, for
     * a fifth of the bar, and once for one throw, also when he stood at the wall already and the wall stops him in his first tick. Who only
     * walks against the wall, who was not struck, an empty bar, and no skill key: nothing happens and nothing is paid. The key counts in the blow or at the wall. The wall is given by hand, so this is the first form of
     * the skill, which asks for no blocks: back the way he came, at once.
     */
    @GameTest(template = "empty")
    public static void aWallSendsAThrownEnemyBack(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.REBOUND.price();
        // He was struck, he flies, the bar is full, the key is on in the blow, the key is on at the wall.
        boolean[][] cases = {{true, true, true, true, true}, {false, true, true, true, true}, {true, false, true, true, true}, {true, true, false, true, true},
            {true, true, true, true, false}, {true, true, true, false, true}, {true, true, true, false, false}};
        for (boolean[] which : cases) {
            boolean bounces = which[0] && which[1] && which[2] && (which[3] || which[4]);
            ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_rebound", FightingStyle.BRACED);
            ServerPlayer player = patch.getOriginal();
            SorceryPlayers.get(player).setCursedEnergy(which[2] ? full : 0.0F);
            tries(player, EnergySkill.REBOUND);
            TestSwitch.REBOUND_OFF_WALL.flip(player);
            Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 2.0);
            SkillKey.setHeld(player, which[3]);
            if (which[0]) {
                Rebound.marks(player, zombie);
            }
            SkillKey.setHeld(player, which[4]);
            // He stands at the wall when he is struck. The push sends him away from the player, at 12 blocks a second or at a walk.
            zombie.setDeltaMovement(new Vec3(0.0, 0.0, which[1] ? 0.6 : 0.08));
            boolean marked = zombie.hasData(SorceryAttachments.THROWN);
            // His next tick: the speed is taken before he moves, then the wall stops him at once.
            if (marked) {
                Rebound.remembersSpeed(zombie);
            }
            zombie.setDeltaMovement(Vec3.ZERO);
            zombie.horizontalCollision = true;
            float before = energy(player);
            SpecialFxPayload shownBefore = SpecialFx.lastSent();
            boolean stopped = marked && Rebound.wallStopped(zombie).map(way -> way.z > 0.99 && Rebound.bounces(player, zombie, way)).orElse(false);
            float paid = before - energy(player);
            boolean comesBack = zombie.getDeltaMovement().z < -0.05;
            boolean shown = DefenseGameTests.wasShown(FxMoment.CAME_BACK, shownBefore);
            // One throw, one bounce: the wall on his way back, and the Shoulder Shove's own look at the wall, do nothing more.
            boolean once = !bounces || Rebound.hasBounced(zombie) && Rebound.wallStopped(zombie).isEmpty()
                && !Rebound.bounces(player, zombie, new Vec3(0.0, 0.0, 1.0)) && Math.abs(before - energy(player) - price) < CLOSE;
            boolean right = once && shown == bounces && (bounces
                ? stopped && Math.abs(paid - price) < CLOSE && comesBack && TrainingDummy.isStunned(zombie)
                : !stopped && paid == 0.0F && !comesBack && !Rebound.hasBounced(zombie));
            if (!right) {
                wrong.add("struck " + which[0] + ", flies " + which[1] + ", bar " + (which[2] ? "full" : "empty") + ", key in the blow " + which[3] + " and at the wall " + which[4] + ": bounced at the wall " + stopped
                    + ", paid " + paid + " of " + price + ", comes back " + comesBack + " (" + zombie.getDeltaMovement()
                    + "), bent over " + TrainingDummy.isStunned(zombie) + ", only once " + once + ", the wall shows it " + shown);
            }
            zombie.discard();
            SkillKey.setHeld(player, false);
            TestSwitch.REBOUND_OFF_WALL.flip(player);
            DefenseGameTests.leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Only what throws marks for the wall: his blow, the energy after it, the cursed jump and the stone. A shot, thorns and the scratch of a Pierce do not. */
    @GameTest(template = "empty")
    public static void onlyWhatThrowsMarksForTheWall(GameTestHelper helper) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_rebound", FightingStyle.BRACED);
        ServerPlayer player = patch.getOriginal();
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        tries(player, EnergySkill.REBOUND);
        Projectile arrow = EntityType.ARROW.create(helper.getLevel());
        Projectile trident = EntityType.TRIDENT.create(helper.getLevel());
        RubbleStone stone = SorceryEntities.RUBBLE_STONE.get().create(helper.getLevel());
        record Case(String what, DamageSource source, boolean throwsHim) {}
        List<String> wrong = new ArrayList<>();
        for (Case one : List.of(
                new Case("a blow", player.damageSources().playerAttack(player), true),
                new Case("the second impact", inHisName(player, DivergentFist.DAMAGE_TYPE), true),
                new Case("the jump at an enemy", JumpAtEnemy.source(player), true),
                new Case("the stone", Rubble.source(stone, player), true),
                new Case("an arrow", player.damageSources().arrow((AbstractArrow) arrow, player), false),
                new Case("a trident", player.damageSources().trident(trident, player), false),
                new Case("thorns of his armor", player.damageSources().thorns(player), false),
                new Case("his skill Thorns", inHisName(player, Thorns.DAMAGE_TYPE), false),
                new Case("the scratch of a Pierce", inHisName(player, Pierce.DAMAGE_TYPE), false))) {
            Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 2.0);
            CommonHooks.onLivingDamagePost(zombie, new DamageContainer(one.source(), 2.0F));
            if (zombie.hasData(SorceryAttachments.THROWN) != one.throwsHim()) {
                wrong.add(one.what() + (one.throwsHim() ? " did not mark him" : " marked him"));
            }
            zombie.discard();
        }
        DefenseGameTests.leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static DamageSource inHisName(ServerPlayer player, ResourceKey<DamageType> type) {
        return new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), player, player);
    }

    /** A way into a wall. @param goes the way he flew @param walls where blocks stand beside him, one block away each @param off where he has to fly then; null = he only grazes it */
    private record AtAWall(String what, Vec3 goes, List<Vec3> walls, @Nullable Vec3 off) {}

    /**
     * Off a wall of real blocks (the author: a stop frame, then "at 90 degrees from the wall", no rebound out of a rebound): he hangs at it for a moment and then flies
     * straight away from it, however he came; out of a corner between its walls. Whoever only grazes it flies on for nothing. The next blow brings no second bounce.
     */
    @GameTest(template = "empty")
    public static void offAWallHeFliesStraightAfterAMoment(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Vec3 ahead = new Vec3(0.0, 0.0, 1.0);
        Vec3 aside = new Vec3(1.0, 0.0, 0.0);
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.REBOUND.price();
        int hangs = Math.round(SorceryConfig.ENERGY_SKILLS.reboundHangSeconds.get().floatValue() * SorceryConfig.HIT_STOP.hitStopTuning().strength() * 20.0F);
        for (AtAWall one : List.of(
                new AtAWall("straight into it", ahead, List.of(ahead), ahead.reverse()),
                new AtAWall("at a slant", new Vec3(0.8, 0.0, 0.6), List.of(ahead), ahead.reverse()),
                new AtAWall("into a corner", new Vec3(0.8, 0.0, 0.6), List.of(ahead, aside), new Vec3(-1.0, 0.0, -1.0).normalize()),
                new AtAWall("along it", new Vec3(0.2, 0.0, 0.98), List.of(aside), null))) {
            ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_rebound", FightingStyle.BRACED);
            ServerPlayer player = patch.getOriginal();
            SorceryPlayers.get(player).setCursedEnergy(full);
            tries(player, EnergySkill.REBOUND);
            SkillKey.setHeld(player, true);
            Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 2.0);
            zombie.setNoAi(true);
            BlockPos stands = zombie.blockPosition();
            double touches = 1.0 - zombie.getBbWidth() / 2.0;
            zombie.setPos(stands.getX() + touches, zombie.getY(), stands.getZ() + touches);
            List<BlockPos> blocks = one.walls().stream().map(way -> stands.offset((int) way.x, 0, (int) way.z)).flatMap(low -> Stream.of(low, low.above())).toList();
            blocks.forEach(block -> helper.getLevel().setBlockAndUpdate(block, Blocks.STONE.defaultBlockState()));
            Rebound.marks(player, zombie);
            boolean met = Rebound.bounces(player, zombie, one.goes());
            float paid = full - energy(player);
            boolean isBent = TrainingDummy.isStunned(zombie);
            boolean still = zombie.getDeltaMovement().equals(Vec3.ZERO);
            boolean hung = true;
            for (int tick = 1; met && tick < hangs; tick++) {
                Rebound.hangsOrRests(zombie);
                hung &= zombie.getDeltaMovement().equals(Vec3.ZERO);
            }
            if (met) {
                Rebound.hangsOrRests(zombie);
            }
            Vec3 goes = zombie.getDeltaMovement().multiply(1.0, 0.0, 1.0);
            // The next blow throws him into the wall again.
            Rebound.marks(player, zombie);
            boolean again = met && Rebound.bounces(player, zombie, one.goes());
            boolean right = one.off() == null ? !met && paid == 0.0F
                : met && Math.abs(paid - price) < CLOSE && isBent && still && hung && goes.length() > 0.1 && goes.normalize().dot(one.off()) > 0.99 && !again
                    && full - energy(player) == paid;
            if (!right) {
                wrong.add(one.what() + ": met " + met + ", paid " + paid + " of " + price + ", bent over " + isBent + ", stands at first " + still + ", hung for " + hangs + " ticks " + hung
                    + ", then goes " + goes + " and not " + one.off() + ", bounced again " + again);
            }
            blocks.forEach(block -> helper.getLevel().setBlockAndUpdate(block, Blocks.AIR.defaultBlockState()));
            zombie.discard();
            SkillKey.setHeld(player, false);
            DefenseGameTests.leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // Breaking free
    // =====================================================================

    /** A fighter in battle mode with this share of a full bar, in the first picture of this clip, whose skill has rested. */
    static ServerPlayerPatch heldBy(GameTestHelper helper, FightingStyle style, float shareOfTheBar, AnimationAccessor<? extends StaticAnimation> clip) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_break_free", style);
        ServerPlayer player = patch.getOriginal();
        patch.toEpicFightMode(false);
        player.removeData(SorceryAttachments.BROKE_FREE_AT);
        player.setOnGround(true);
        player.stopFallFlying();
        SorceryPlayers.get(player).setCursedEnergy(shareOfTheBar * SorceryConfig.ceTuning().capacity());
        patch.playAnimationInstantly(clip);
        patch.preTick();
        return patch;
    }

    private static void leave(ServerPlayerPatch patch) {
        patch.getOriginal().removeData(SorceryAttachments.BROKE_FREE_AT);
        patch.getOriginal().setOnGround(true);
        DefenseGameTests.leave(patch);
    }

    /** Every stun of the list that is long enough lets go for its price: he stands in his own dodge, or kips up, with all his stamina, and steady. */
    @GameTest(template = "empty")
    public static void theDodgeKeyBreaksEveryStun(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float price = EnergySkill.BREAK_FREE.price();
        for (AnimationAccessor<? extends StaticAnimation> stun : List.<AnimationAccessor<? extends StaticAnimation>>of(
                Animations.BIPED_HIT_LONG, Animations.BIPED_COMMON_NEUTRALIZED, Animations.GREATSWORD_GUARD_BREAK, Animations.BIPED_KNOCKDOWN, SorcerySpecials.THROWN,
                SorcerySpecials.THROWN_AFTER, SorcerySpecials.STAGGERED, SorcerySpecials.STAGGERED_NEAR, SorcerySpecials.BOUNCED)) {
            for (FightingStyle style : FightingStyle.values()) {
                ServerPlayerPatch patch = heldBy(helper, style, 1.0F, stun);
                ServerPlayer player = patch.getOriginal();
                float before = energy(player);
                float stamina = patch.getStamina();
                boolean lies = patch.getEntityState().knockDown();
                boolean free = BreakFree.press(player, true, player.getYRot(), 0.0F);
                AnimationAccessor<? extends StaticAnimation> expected = lies ? SorceryBodyClips.KIP_UP : SorceryDefense.of(style).step(DefenseMove.BACK);
                float paid = before - energy(player);
                if (!free || !SpecialMoveGameTests.plays(patch, expected) || Math.abs(paid - price) > CLOSE
                        || patch.getStamina() != stamina || !player.hasEffect(EpicFightMobEffects.STUN_IMMUNITY) || BreakFree.hasRested(player)) {
                    wrong.add(stun.registryName() + ", " + style.id() + ": free " + free + ", plays "
                        + patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName() + ", paid " + paid + " of " + price + ", stamina "
                        + patch.getStamina() + " of " + stamina + ", steady " + player.hasEffect(EpicFightMobEffects.STUN_IMMUNITY)
                        + ", the skill rests " + !BreakFree.hasRested(player));
                }
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The author: it needs a cooldown, "half a minute for example, so that it is no free card out of every situation". After he
     * broke free the next stun holds him and costs nothing, to the last tick of the rest. Then the key breaks a stun again.
     */
    @GameTest(template = "empty")
    public static void afterBreakingFreeTheSkillRests(GameTestHelper helper) {
        ServerPlayerPatch patch = heldBy(helper, FightingStyle.STEP_IN, 1.0F, Animations.BIPED_HIT_LONG);
        ServerPlayer player = patch.getOriginal();
        int rest = Math.round(SorceryConfig.ENERGY_SKILLS.breakFreeRestSeconds.get().floatValue() * 20.0F);
        boolean first = BreakFree.press(player, true, player.getYRot(), 0.0F);
        int restAtOnce = BreakFree.restLeft(player);
        // The next stun, right away.
        patch.playAnimationInstantly(Animations.BIPED_HIT_LONG);
        patch.preTick();
        player.setOnGround(true);
        float before = energy(player);
        boolean second = BreakFree.press(player, true, player.getYRot(), 0.0F);
        boolean secondWasFree = energy(player) == before;
        // The last tick of the rest, and the tick after it.
        long now = player.level().getGameTime();
        player.setData(SorceryAttachments.BROKE_FREE_AT, now - rest + 1);
        boolean lastTick = BreakFree.press(player, true, player.getYRot(), 0.0F);
        player.setData(SorceryAttachments.BROKE_FREE_AT, now - rest);
        boolean after = BreakFree.press(player, true, player.getYRot(), 0.0F);
        leave(patch);
        helper.assertTrue(first && restAtOnce == rest && !second && secondWasFree && !lastTick && after,
            "the first press freed him: " + first + ", then the skill rests " + restAtOnce + " of " + rest + " ticks; a press in the rest freed him: "
                + second + ", and cost nothing: " + secondWasFree + "; in the last tick of the rest: " + lastTick + "; after it: " + after);
        helper.succeed();
    }

    /**
     * As long as the picture of a Black Flash holds him the key does nothing and costs nothing, to its last tick: he would walk out of it
     * while nothing can hurt him. When it moves again the key breaks the stun it has left him in.
     */
    @GameTest(template = "empty")
    public static void nobodyBreaksFreeInThePictureOfABlackFlash(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        // The two a Black Flash gives: thrown, and on his feet.
        for (AnimationAccessor<? extends StaticAnimation> stun : List.<AnimationAccessor<? extends StaticAnimation>>of(SorcerySpecials.THROWN_AFTER,
                SorcerySpecials.STAGGERED_NEAR)) {
            ServerPlayerPatch patch = heldBy(helper, FightingStyle.STEP_IN, 1.0F, stun);
            ServerPlayer player = patch.getOriginal();
            float before = energy(player);
            FlashHold begins = FlashHold.begins(player, 1.0F);
            long now = player.level().getGameTime();
            player.setData(SorceryAttachments.FLASH_HOLD, begins);
            boolean asksAtOnce = BreakFree.canBeBroken(patch);
            boolean atOnce = BreakFree.press(player, true, player.getYRot(), 0.0F);
            player.setData(SorceryAttachments.FLASH_HOLD, begins.isOverAt(now + 1));
            boolean lastTick = BreakFree.press(player, true, player.getYRot(), 0.0F);
            boolean costNothing = energy(player) == before && BreakFree.hasRested(player);
            player.setData(SorceryAttachments.FLASH_HOLD, begins.isOverAt(now));
            boolean after = BreakFree.press(player, true, player.getYRot(), 0.0F);
            boolean paid = energy(player) < before;
            if (asksAtOnce || atOnce || lastTick || !costNothing || !after || !paid) {
                wrong.add(stun.registryName() + ": his own game would ask " + asksAtOnce + ", the press freed him at once " + atOnce + ", in the last tick "
                    + lastTick + ", and cost nothing " + costNothing + "; when the picture moves again " + after + ", and is paid " + paid);
            }
            player.removeData(SorceryAttachments.FLASH_HOLD);
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The two skills that pay by themselves are off in the game until a player can choose his skills, and so is the Redirect, which is kept
     * as an idea: a Sorcerer has none of them, a blow that would kill him gives him no time, and a blow of his marks nobody for the wall. The other skills he asks
     * for with a key are his. A tester has the three for as long as he tries them, and with test mode off he has them no more.
     */
    @GameTest(template = "empty")
    public static void theSkillsAreAsHisTreeSaysUntilTheyAreTried(GameTestHelper helper) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_skill_trials", FightingStyle.values()[0]);
        ServerPlayer player = patch.getOriginal();
        List<String> wrong = new ArrayList<>();
        for (EnergySkill skill : EnergySkill.values()) {
            boolean isOff = skill.isVariation() || Set.of(EnergySkill.REBOUND, EnergySkill.BORROWED_TIME, EnergySkill.RUBBLE_CHUNK, EnergySkill.WARDING_RING,
                EnergySkill.ENERGY_SURGE, EnergySkill.CURSED_PRESENCE, EnergySkill.CURSED_SHROUD, EnergySkill.CURSED_SENSE,
                EnergySkill.SURFACE_STRIDE, EnergySkill.WALL_VAULT, EnergySkill.SKY_HANG, EnergySkill.HEAVY_GROUND, EnergySkill.LIVING_BOMB,
                EnergySkill.AFTERIMAGE_FEINT, EnergySkill.AIR_MASTER, EnergySkill.RISK_VOW).contains(skill);
            if (skill.has(player) == isOff) {
                wrong.add(skill.shownName() + " is " + (isOff ? "his, and he has not chosen it" : "not his"));
            }
        }
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
        Rebound.marks(player, zombie);
        if (zombie.hasData(SorceryAttachments.THROWN) || BorrowedTime.borrows(player, player.damageSources().mobAttack(zombie))) {
            wrong.add("without a trial a blow marked the zombie for the wall, or a killing blow gave time");
        }
        for (TestSwitch each : List.of(TestSwitch.REBOUND, TestSwitch.BORROWED_TIME, TestSwitch.REDIRECT, TestSwitch.STORED_PULSE, TestSwitch.SHOCK_SLOW,
                TestSwitch.CRUSHING_TOUCH, TestSwitch.PHANTOM_REACH, TestSwitch.IMPLOSION, TestSwitch.INSTANT_PULSE, TestSwitch.BLAST_ESCAPE, TestSwitch.PHANTOM_SLIP,
                TestSwitch.PHANTOM_WALL, TestSwitch.WALL_CRUSH, TestSwitch.ANY_BLOOD_PAYS, TestSwitch.DEBTORS_FURY,
                TestSwitch.ARROW_CATCH, TestSwitch.SCATTER, TestSwitch.WARDING_RING,
                TestSwitch.ENERGY_SURGE, TestSwitch.SURGE_BACK, TestSwitch.CURSED_PRESENCE, TestSwitch.CURSED_SHROUD, TestSwitch.CURSED_SENSE,
                TestSwitch.SURFACE_STRIDE, TestSwitch.WALL_VAULT, TestSwitch.SKY_HANG, TestSwitch.HEAVY_GROUND, TestSwitch.LIVING_BOMB,
                TestSwitch.AFTERIMAGE_FEINT, TestSwitch.AIR_MASTER, TestSwitch.RISK_VOW, TestSwitch.NO_GUARD_VOW)) {
            EnergySkill skill = EnergySkill.valueOf(each.name());
            if (!each.flip(player) || !skill.has(player)) {
                wrong.add("the switch of " + skill.shownName() + " did not give it to him");
            }
        }
        for (TestSwitch each : List.of(TestSwitch.OUTBURST, TestSwitch.THORNS, TestSwitch.BREAK_FREE, TestSwitch.QUICK_LEGS, TestSwitch.RICOCHET, TestSwitch.PIERCE, TestSwitch.RUBBLE)) {
            if (each.flip(player) || (each == TestSwitch.QUICK_LEGS ? EnergySkill.CURSED_DASH_FORWARD : EnergySkill.valueOf(each.name())).has(player)) {
                wrong.add("the switch of " + each.shownName() + " did not take it from him");
            }
        }
        // Test mode off: every switch is as usual again.
        TestUi.setOn(player, true);
        TestUi.setOn(player, false);
        if (EnergySkill.REBOUND.has(player) || EnergySkill.BORROWED_TIME.has(player) || EnergySkill.REDIRECT.has(player)) {
            wrong.add("with test mode off he still has a skill he only tried");
        }
        if (!EnergySkill.OUTBURST.has(player) || !EnergySkill.THORNS.has(player) || !EnergySkill.BREAK_FREE.has(player)
                || !EnergySkill.CURSED_DASH_FORWARD.has(player) || !EnergySkill.RICOCHET.has(player) || !EnergySkill.PIERCE.has(player) || !EnergySkill.RUBBLE.has(player)) {
            wrong.add("with test mode off a skill he took away for the test is still gone");
        }
        zombie.discard();
        DefenseGameTests.leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // Pierce
    // =====================================================================

    /**
     * Pierce: a blow of ten scratches the enemy beside its target for two, makes him flinch and costs its share of the bar. The target, a villager, one
     * who stands too far away and one the swing has hit by itself lose nothing. With nobody beside him nothing is paid,
     * and above the most one enemy takes a harder blow does not cost more.
     */
    @GameTest(template = "empty")
    public static void aPiercingBlowScratchesTheEnemiesBeside(GameTestHelper helper) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_pierce", FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        float full = SorceryConfig.ceTuning().capacity();
        SorceryPlayers.get(player).setCursedEnergy(full);
        Mob target = SpecialMoveGameTests.put(helper, EntityType.HUSK, 1.2);
        Mob beside = SpecialMoveGameTests.put(helper, EntityType.HUSK, 2.6);
        Mob hitToo = SpecialMoveGameTests.put(helper, EntityType.HUSK, 2.0);
        Mob villager = SpecialMoveGameTests.put(helper, EntityType.VILLAGER, 2.4);
        Mob far = SpecialMoveGameTests.put(helper, EntityType.HUSK, 6.0);
        SpecialFxPayload shownBefore = SpecialFx.lastSent();
        List<LivingEntity> scratched = Pierce.pierces(player, target, 10.0F, List.of(target, hitToo));
        boolean rays = DefenseGameTests.wasShown(FxMoment.PIERCED, shownBefore) && SpecialFx.lastSent().targets().equals(List.of(target.getId(), beside.getId()));
        shownBefore = SpecialFx.lastSent();
        float lost = beside.getMaxHealth() - beside.getHealth();
        float paid = full - energy(player);
        // Armour of a husk takes a little of any damage, so the loss is measured against the same damage without armour.
        float most = 10.0F * SorceryConfig.ENERGY_SKILLS.pierceShare.get().floatValue();
        boolean onlyHim = scratched.equals(List.of(beside)) && lost > 0.0F && lost <= most + CLOSE && TrainingDummy.isStunned(beside) && !TrainingDummy.isStunned(hitToo);
        boolean theRestIsWell = List.of(target, hitToo, villager, far).stream().allMatch(mob -> mob.getHealth() == mob.getMaxHealth());
        boolean price = Math.abs(paid - 10.0F * EnergySkill.PIERCE.price()) < CLOSE;

        SorceryPlayers.get(player).setCursedEnergy(full);
        boolean nobodyBeside = Pierce.pierces(player, far, 10.0F, List.of(far)).isEmpty() && energy(player) == full && SpecialFx.lastSent() == shownBefore;
        Pierce.pierces(player, target, 1000.0F, List.of(target, hitToo));
        float forTheMost = SorceryConfig.ENERGY_SKILLS.pierceMost.get().floatValue() / SorceryConfig.ENERGY_SKILLS.pierceShare.get().floatValue();
        boolean noDearer = Math.abs(full - energy(player) - forTheMost * EnergySkill.PIERCE.price()) < CLOSE;
        List.of(target, beside, hitToo, villager, far).forEach(Mob::discard);
        DefenseGameTests.leave(patch);
        helper.assertTrue(rays, "no ray to the one beside him was shown");
        helper.assertTrue(onlyHim && theRestIsWell && price && nobodyBeside && noDearer,
            "scratched only the one beside, and he flinches: " + onlyHim + " (" + scratched.size() + " of them, he lost " + lost + "); the others are well: " + theRestIsWell
                + "; paid " + paid + " of " + full + "; nobody beside him costs and shows nothing: " + nobodyBeside + "; a blow above the most costs no more: " + noDearer);
        helper.succeed();
    }

    /** Through Epic Fight's own hit: an ordinary punch with the skill key pierces, also with the key only tapped in it, the same punch without it and a special with it do not. It runs over several ticks, so alone in its batch: every other test clears that field. */
    @GameTest(template = "empty", batch = "pierce")
    public static void onlyAnOrdinaryAttackWithTheSkillKeyPierces(GameTestHelper helper) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_pierce_key", FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        AnimationAccessor<? extends AttackAnimation> punch = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch).get(0);
        swings(helper, patch, punch, Key.UP, plain -> swings(helper, patch, SorcerySpecials.TWO_HAND_PUSH, Key.ON, special ->
            swings(helper, patch, punch, Key.ON, pierced -> swings(helper, patch, punch, Key.TAPPED, tapped -> {
                SkillKey.setHeld(player, false);
                DefenseGameTests.leave(patch);
                helper.assertTrue(plain == 0.0F && special == 0.0F && pierced > 0.0F && tapped > 0.0F, "the one beside lost " + plain + " to a plain punch, " + special
                    + " to a special with the key, " + pierced + " to a punch with the key and " + tapped + " to one in which the key went down and came up");
                helper.succeed();
            }))));
    }

    /** The skill key in a blow. TAPPED: down as it begins, and up again before it lands. */
    private enum Key { UP, ON, TAPPED }

    /** Hits somebody with this clip and tells, four ticks later, what the one beside him has lost. */
    private static void swings(GameTestHelper helper, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> clip, Key key, Consumer<Float> then) {
        ServerPlayer player = patch.getOriginal();
        Mob target = SpecialMoveGameTests.put(helper, EntityType.HUSK, 1.2);
        Mob beside = SpecialMoveGameTests.put(helper, EntityType.HUSK, 2.4);
        target.setNoAi(true);
        beside.setNoAi(true);
        OncePerSwing.swingOver(player);
        SkillKey.setHeld(player, key == Key.ON);
        StartedSkills.forget(player);
        patch.playAnimationInstantly(clip);
        if (key == Key.TAPPED) {
            SkillKey.setHeld(player, true);
            SkillKey.setHeld(player, false);
            StartedSkills.look(player);
        }
        target.hurt(patch.getDamageSource(clip, InteractionHand.MAIN_HAND), 8.0F);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(!target.isRemoved() && !beside.isRemoved(), "another test took the husks away");
            float lost = beside.getMaxHealth() - beside.getHealth();
            target.discard();
            beside.discard();
            then.accept(lost);
        });
    }

    /**
     * The skills have a key of their own (the author: "a second key"). The energy key, which puts the Focus into a blow,
     * brings no skill and takes nothing from the violet bar; the skill key does, while it is held, and its packet reaches the
     * server. No press waits: with the key up again the next move is plain.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void theSkillsHaveAKeyOfTheirOwn(GameTestHelper helper) {
        // A stand-in's connection swallows packets, so this one is a real player.
        ServerPlayer player = TestPlayers.join(helper);
        SorceryPlayers.get(player).awaken();
        // Epic Fight needs a moment until a player who has just joined has a clip.
        helper.runAfterDelay(20, () -> {
            float full = SorceryConfig.ceTuning().capacity();
            SorceryPlayers.get(player).setCursedEnergy(full);
            SkillKey.setHeld(player, false);
            FocusCharge.setKeyHeld(player, true);
            boolean energyKeyAlone = SkillKey.isOn(player) || EnergySkill.OUTBURST.takesWithTheKey(player) || EnergySkill.CURSED_DASH_FORWARD.takesWithTheKey(player);
            float paidWithTheEnergyKey = full - energy(player);
            FocusCharge.setKeyHeld(player, false);
            TestPlayers.letTheEnergyKeyGo(player);

            TestPlayers.sendFromClient(player, new SkillKeyPayload(true));
            boolean down = SkillKey.isOn(player) && !FocusCharge.asksEnergy(player);
            boolean taken = EnergySkill.CURSED_DASH_FORWARD.takesWithTheKey(player);
            float paid = full - energy(player);
            TestPlayers.sendFromClient(player, new SkillKeyPayload(false));
            boolean up = !SkillKey.isOn(player) && !EnergySkill.CURSED_DASH_FORWARD.takesWithTheKey(player);
            helper.assertTrue(!energyKeyAlone && paidWithTheEnergyKey == 0.0F && down && taken
                    && Math.abs(paid - EnergySkill.CURSED_DASH_FORWARD.price()) < CLOSE && up,
                "the energy key alone brought a skill: " + energyKeyAlone + ", and cost " + paidWithTheEnergyKey + "; the skill key's packet turned it on, and not the energy key: "
                    + down + "; the cursed dash came with it: " + taken + " for " + paid + "; with the key up again nothing comes: " + up);
            helper.succeed();
        });
    }

    /** Out of a stun forward with the skill key on: the plain dash of the style, and only the price of breaking free. The cursed dash is not asked on top. */
    @GameTest(template = "empty")
    public static void breakingFreeForwardIsNoQuickDash(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float price = EnergySkill.BREAK_FREE.price();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = heldBy(helper, style, 1.0F, Animations.BIPED_HIT_LONG);
            ServerPlayer player = patch.getOriginal();
            SkillKey.setHeld(player, true);
            float before = energy(player);
            boolean free = BreakFree.press(player, false, player.getYRot(), 0.0F);
            float paid = before - energy(player);
            if (!free || !SpecialMoveGameTests.plays(patch, SorceryDefense.of(style).step(DefenseMove.DASH)) || Math.abs(paid - price) > CLOSE) {
                wrong.add(style.id() + ": free " + free + ", plays " + patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName()
                    + ", paid " + paid + " of " + price);
            }
            SkillKey.setHeld(player, false);
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** No stun, one in its last tick, too little energy, a clip that is no stun of the list, in the air on wings, a Human: nothing happens and nothing is paid. */
    @GameTest(template = "empty")
    public static void whatCannotBeBrokenCostsNothing(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        refuses(helper, wrong, "nothing holds him", 1.0F, Animations.EMPTY_ANIMATION, patch -> { });
        refuses(helper, wrong, "too little energy", 0.29F, Animations.BIPED_HIT_LONG, patch -> { });
        refuses(helper, wrong, "the death of a heavy blow", 1.0F, SorcerySpecials.DIES_THROWN, patch -> { });
        refuses(helper, wrong, "in the air on wings", 1.0F, Animations.BIPED_HIT_LONG, patch -> {
            patch.getOriginal().setOnGround(false);
            patch.getOriginal().startFallFlying();
        });
        refuses(helper, wrong, "a Human", 1.0F, Animations.BIPED_HIT_LONG, patch -> SorceryPlayers.get(patch.getOriginal()).setPath(SorceryPath.HUMAN));
        refuses(helper, wrong, "one tick before its end", 1.0F, Animations.BIPED_HIT_LONG, patch -> {
            for (int tick = 0; tick < 40 && ticksLeft(patch) > 1; tick++) {
                patch.preTick();
            }
            if (ticksLeft(patch) != 1 || !SpecialMoveGameTests.plays(patch, Animations.BIPED_HIT_LONG)) {
                wrong.add("the stun was not in its last tick");
            }
        });
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static int ticksLeft(ServerPlayerPatch patch) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return Math.round((playing.getAnimation().get().getTotalTime() - playing.getElapsedTime()) * 20.0F);
    }

    /** Thrown into the air he breaks free there: his flight ends, he falls no further than from here, and pays the same. With the setting off the air holds him. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void inTheAirHisFlightEnds(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float price = EnergySkill.BREAK_FREE.price();
        try {
            for (boolean allowed : new boolean[] {true, false}) {
                SorceryConfig.ENERGY_SKILLS.breakFreeInTheAir.set(allowed);
                for (AnimationAccessor<? extends StaticAnimation> stun : List.<AnimationAccessor<? extends StaticAnimation>>of(SorcerySpecials.THROWN, Animations.BIPED_KNOCKDOWN)) {
                    ServerPlayerPatch patch = heldBy(helper, FightingStyle.STEP_IN, 1.0F, stun);
                    ServerPlayer player = patch.getOriginal();
                    player.setOnGround(false);
                    player.fallDistance = 5.0F;
                    player.setDeltaMovement(0.5, 0.4, 0.5);
                    float before = energy(player);
                    boolean free = BreakFree.press(player, false, player.getYRot(), 0.0F);
                    // The leg of the picture meets the air after a moment. A push off the air would lift him there and cost energy.
                    for (int tick = 0; tick < 5; tick++) {
                        patch.preTick();
                    }
                    float paid = before - energy(player);
                    boolean right = allowed
                        ? free && SpecialMoveGameTests.plays(patch, SorceryBodyClips.AIR_PUSH_RIGHT) && player.getDeltaMovement().equals(Vec3.ZERO)
                            && player.fallDistance == 0.0F && Math.abs(paid - price) < CLOSE
                        : !free && paid == 0.0F && player.fallDistance == 5.0F;
                    if (!right) {
                        wrong.add(stun.registryName() + ", allowed " + allowed + ": free " + free + ", plays " + patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName()
                            + ", goes " + player.getDeltaMovement() + ", has fallen " + player.fallDistance + ", paid " + paid + " of " + price);
                    }
                    player.resetFallDistance();
                    leave(patch);
                }
            }
        } finally {
            SorceryConfig.ENERGY_SKILLS.breakFreeInTheAir.set(true);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** What his own game asks before it sends the key: 0.4 s of the stun must be left, so that a flinch does not eat a third of the bar. */
    @GameTest(template = "empty")
    public static void aStunNearlyOverIsNotWorthThePrice(GameTestHelper helper) {
        int least = Math.round(SorceryConfig.ENERGY_SKILLS.breakFreeMinStunSeconds.get().floatValue() * 20.0F);
        ServerPlayerPatch patch = heldBy(helper, FightingStyle.STEP_IN, 1.0F, Animations.BIPED_HIT_LONG);
        List<Integer> breakable = new ArrayList<>();
        List<Integer> tooShort = new ArrayList<>();
        for (int tick = 0; tick < 40 && SpecialMoveGameTests.plays(patch, Animations.BIPED_HIT_LONG); tick++) {
            (BreakFree.canBeBroken(patch) ? breakable : tooShort).add(ticksLeft(patch));
            patch.preTick();
        }
        leave(patch);
        helper.assertTrue(!breakable.isEmpty() && breakable.getLast() == least && !tooShort.isEmpty() && tooShort.getFirst() == least - 1,
            "at least " + least + " ticks must be left; he can break it with " + breakable + " left and not with " + tooShort);
        helper.succeed();
    }

    private static void refuses(GameTestHelper helper, List<String> wrong, String what, float shareOfTheBar,
                                AnimationAccessor<? extends StaticAnimation> clip, Consumer<ServerPlayerPatch> first) {
        ServerPlayerPatch patch = heldBy(helper, FightingStyle.STEP_IN, shareOfTheBar, clip);
        ServerPlayer player = patch.getOriginal();
        first.accept(patch);
        float before = energy(player);
        if (BreakFree.press(player, false, 0.0F, 0.0F) || energy(player) != before || !BreakFree.hasRested(player)) {
            wrong.add(what + ": he broke free, or the skill rests: energy " + before + " and then " + energy(player));
        }
        leave(patch);
    }

    /** The kip-up was loaded, protects him until his feet are down, and leaves him free then. */
    @GameTest(template = "empty")
    public static void theKipUpEndsOnTheFeetAndFree(GameTestHelper helper) {
        ServerPlayerPatch patch = heldBy(helper, FightingStyle.BRACED, 1.0F, Animations.BIPED_KNOCKDOWN);
        BreakFree.press(patch.getOriginal(), false, 0.0F, 0.0F);
        int locked = 0;
        for (int tick = 0; tick < 40 && !patch.getEntityState().canUseSkill(); tick++) {
            patch.preTick();
            locked++;
        }
        float at = patch.getAnimator().getPlayerFor(null).getElapsedTime();
        boolean stillTheClip = SpecialMoveGameTests.plays(patch, SorceryBodyClips.KIP_UP);
        float length = SorceryBodyClips.KIP_UP.get().getTotalTime();
        leave(patch);
        helper.assertTrue(length > 0.9F && locked >= 11 && locked <= 16 && stillTheClip,
            "the kip-up is " + length + " s long, he is free after " + locked + " ticks at " + at + " s, still in it: " + stillTheClip);
        helper.succeed();
    }
}
