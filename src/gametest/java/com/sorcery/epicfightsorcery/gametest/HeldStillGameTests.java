package com.sorcery.epicfightsorcery.gametest;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.rules.HeldStill;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the hold for whoever Epic Fight does not animate ({@code combat/rules/HeldStill}): the specials with more than one blow against
 * slimes (the author plays against them), every punch against them, and that the hold always ends. The slide has its own in
 * {@link SlideGameTests}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HeldStillGameTests {

    private HeldStillGameTests() {
    }

    private static final Logger LOGGER = LogUtils.getLogger();

    /** So long a hold takes in the tests below, in seconds and in ticks with what is added for safety. */
    private static final float HELD = 0.5F;
    private static final int HELD_AT_MOST = 13;

    /** @param blows how many it has, all of them meant for the same enemy */
    private record Case(FightingStyle style, SpecialMove move, int blows) {}

    /** A slime as light as in the game: its health is its size squared, and Epic Fight weighs by that. */
    private static Slime slime(GameTestHelper helper, int size, double ahead) {
        Slime slime = SpecialMoveGameTests.put(helper, EntityType.SLIME, ahead);
        slime.setSize(size, true);
        slime.setYRot(180.0F);
        slime.setOnGround(true);
        return slime;
    }

    private static void tick(Mob mob) {
        EventHooks.fireEntityTickPre(mob);
        mob.tick();
        EventHooks.fireEntityTickPost(mob);
    }

    private static void floor(GameTestHelper helper, Block block) {
        BlockPos middle = BlockPos.containing(SpecialMoveGameTests.FIELD).below();
        BlockPos.betweenClosed(middle.offset(-4, 0, -4), middle.offset(4, 0, 6)).forEach(place -> helper.getLevel().setBlockAndUpdate(place, block.defaultBlockState()));
    }

    /** All blows of a special meet a slime that hops about by itself, a small one and a middle one, and it dies of the last one alone. */
    @GameTest(template = "empty")
    public static void everyBlowOfASpecialMeetsASlime(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        floor(helper, Blocks.STONE);
        for (Case tried : List.of(new Case(FightingStyle.DIVERGENT, SpecialMove.RETURN_BLOW, 3), new Case(FightingStyle.STEP_IN, SpecialMove.COUNTER_BARRAGE, 19),
                new Case(FightingStyle.BRACED, SpecialMove.BRACE_ANSWER, 1), new Case(FightingStyle.FOLDING, SpecialMove.CHASE_STORM, 8),
                new Case(FightingStyle.FOLDING, SpecialMove.CHASE_TOP, 6))) {
            for (int size : new int[] {1, 2}) {
                ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_slimes", tried.style());
                ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
                player.getAbilities().invulnerable = false;
                Slime slime = slime(helper, size, 1.1);
                float[] health = {slime.getHealth()};
                int[] landed = {0};
                int[] diedOf = {0};
                double[] furthest = {0.0};
                boolean[] struck = {false};
                Vec3 stood = slime.position();
                SpecialMoveGameTests.play(patch, tried.move(), time -> {
                    boolean waits = SpecialMoveGameTests.plays(patch, SorcerySpecials.BRACE) || SorcerySpecials.COUNTER_STANCES.stream()
                        .anyMatch(stance -> SpecialMoveGameTests.plays(patch, stance));
                    if (!struck[0] && waits && time >= 0.5) {
                        struck[0] = true;
                        patch.tryHurt(slime.damageSources().mobAttack(slime), 1.0F);
                    }
                    if (slime.getHealth() < health[0]) {
                        landed[0]++;
                        health[0] = slime.getHealth();
                    }
                    diedOf[0] = diedOf[0] == 0 && slime.isDeadOrDying() ? landed[0] : diedOf[0];
                    // It hops from the first blow on: until then it stands, or it would not be there when the first one comes.
                    if (landed[0] > 0 && !slime.isRemoved()) {
                        tick(slime);
                        furthest[0] = Math.max(furthest[0], slime.isDeadOrDying() ? 0.0 : slime.position().subtract(stood).horizontalDistance());
                    }
                });
                if (landed[0] != tried.blows() || diedOf[0] != tried.blows() && slime.isDeadOrDying()) {
                    wrong.add(tried.move() + " at size " + size + ": " + landed[0] + " of " + tried.blows() + " blows landed, it died of number " + diedOf[0]
                        + ", went " + furthest[0] + " blocks before");
                }
                helper.getLevel().getEntitiesOfClass(Slime.class, new AABB(BlockPos.containing(SpecialMoveGameTests.FIELD)).inflate(60.0)).forEach(Slime::discard);
                player.setData(SorceryAttachments.CHASE, new ChaseState());
                SorceryPlayers.get(player).reset();
            }
        }
        floor(helper, Blocks.AIR);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Held, it does not hop, walk, or fly from a push of somebody else, and in the air it only falls. Then it is free, also when the
     * second blow never comes, and at once when the last one has landed. A chicken is held the same way; a golem, a zombie and a
     * player are not.
     */
    @GameTest(template = "empty")
    public static void theHoldStopsEveryMovementAndAlwaysEnds(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_held_still", FightingStyle.STEP_IN);
        List<String> wrong = new ArrayList<>();
        floor(helper, Blocks.STONE);
        for (EntityType<? extends Mob> type : List.of(EntityType.SLIME, EntityType.CHICKEN)) {
            Mob mob = type == EntityType.SLIME ? slime(helper, 1, 2.0) : SpecialMoveGameTests.put(helper, type, 2.0);
            mob.setPos(mob.position().add(0.0, 0.6, 0.0));
            mob.setDeltaMovement(0.2, 0.4, 0.2);
            HoldStun.halfABlow(player, mob, HELD);
            Vec3 stood = mob.position();
            double aside = 0.0;
            double up = 0.0;
            int held = 0;
            while (HeldStill.isHeld(mob) && held < 100) {
                mob.knockback(1.0, 0.0, 1.0);
                tick(mob);
                held++;
                aside = Math.max(aside, mob.position().subtract(stood).horizontalDistance());
                up = Math.max(up, mob.getY() - stood.y);
            }
            boolean down = mob.onGround();
            mob.knockback(1.0, 0.0, 1.0);
            boolean pushedAgain = mob.getDeltaMovement().horizontalDistance() > 0.1;
            HoldStun.halfABlow(player, mob, HELD);
            boolean heldAgain = HeldStill.isHeld(mob);
            HoldStun.seriesOver(mob);
            if (held < 10 || held > HELD_AT_MOST || aside > 0.05 || up > 0.01 || !down || !pushedAgain || !heldAgain || HeldStill.isHeld(mob)) {
                wrong.add(type.toShortString() + ": held for " + held + " ticks, went " + aside + " aside and " + up + " up, fell down " + down + ", can be pushed after it "
                    + pushedAgain + ", held again " + heldAgain + ", held after the last blow " + HeldStill.isHeld(mob));
            }
            mob.discard();
        }
        for (EntityType<? extends Mob> type : List.of(EntityType.IRON_GOLEM, EntityType.ZOMBIE)) {
            Mob mob = SpecialMoveGameTests.put(helper, type, 2.0);
            HoldStun.halfABlow(player, mob, HELD);
            if (HeldStill.isHeld(mob)) {
                wrong.add("a " + type.toShortString() + " has a hold of his own and got this one");
            }
            mob.discard();
        }
        HoldStun.halfABlow(player, player, HELD);
        if (HeldStill.isHeld(player)) {
            wrong.add("a player was held");
        }
        floor(helper, Blocks.AIR);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Whatever throws, the light ones start at most one and a half times as fast as a zombie, and so they slide as much further. */
    @GameTest(template = "empty")
    public static void nobodyLightFliesOutOfSight(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        // A zombie weighs a little more than the weight that counts, and up to a twentieth of a push may not move it.
        double most = SorceryConfig.STYLE.lightFlyTimes.get() * 1.2;
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_light_throw", style);
            ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
            Vec3 from = player.position();
            Map<String, Consumer<Mob>> throwing = new LinkedHashMap<>();
            throwing.put("a push of two blocks", mob -> SpecialEffects.push(mob, 2.0F, from));
            throwing.put("the last hit", mob -> FightingStyleEffects.finish(mob, new FightingStyleRules.Finisher(0.0F, 2.0F), Stuns::apply, from));
            // Epic Fight pushes away from where the blow came from, and an attack that is played says so itself.
            throwing.put("the hit in the air", mob -> mob.hurt(patch.getDamageSource(SorceryStyleHits.of(style).air(), InteractionHand.MAIN_HAND).setInitialPosition(from), 0.1F));
            throwing.put("the hit out of a run", mob -> mob.hurt(patch.getDamageSource(SorceryStyleHits.of(style).sprint(), InteractionHand.MAIN_HAND).setInitialPosition(from), 0.1F));
            // A hit holds the light ones where they stand. With the hold switched off it throws them.
            throwing.put("the hit in the air that holds nobody", mob -> {
                double shipped = SorceryConfig.DIVERGENT.holdAfterHitSeconds.get();
                try {
                    SorceryConfig.DIVERGENT.holdAfterHitSeconds.set(0.0);
                    throwing.get("the hit in the air").accept(mob);
                } finally {
                    SorceryConfig.DIVERGENT.holdAfterHitSeconds.set(shipped);
                }
            });
            throwing.forEach((what, blow) -> {
                double zombie = speedAfter(SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.0), blow);
                Map<String, Mob> lightOnes = new LinkedHashMap<>();
                lightOnes.put("a slime", slime(helper, 1, 1.0));
                lightOnes.put("a silverfish", SpecialMoveGameTests.put(helper, EntityType.SILVERFISH, 1.0));
                lightOnes.put("a chicken", SpecialMoveGameTests.put(helper, EntityType.CHICKEN, 1.0));
                lightOnes.forEach((who, mob) -> {
                    double speed = speedAfter(mob, blow);
                    LOGGER.info("{}, {}: a zombie starts with {}, {} with {}", style.id(), what, zombie, who, speed);
                    boolean stands = speed == 0.0 && !HeldStill.isHeld(mob);
                    if (zombie <= 0.0 || stands || speed > zombie * most + 0.05) {
                        wrong.add(style.id() + ", " + what + ": a zombie starts with " + zombie + ", " + who + " with " + speed);
                    }
                });
            });
            SorceryPlayers.get(player).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static double speedAfter(Mob mob, Consumer<Mob> blow) {
        mob.setDeltaMovement(Vec3.ZERO);
        blow.accept(mob);
        double speed = mob.getDeltaMovement().horizontalDistance();
        mob.discard();
        return speed;
    }

    /** A blow after which the attack goes on moves a small slime no further than a zombie; Epic Fight would send it twenty times as far. */
    @GameTest(template = "empty")
    public static void aLeapDoesNotSendASmallSlimeOutOfReach(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_light", FightingStyle.FOLDING);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        double[] speeds = new double[2];
        for (int which = 0; which < 2; which++) {
            Mob mob = which == 0 ? SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.0) : slime(helper, 1, 1.0);
            int index = which;
            float before = mob.getHealth();
            SpecialMoveGameTests.play(patch, SpecialMove.CHASE_STORM, time -> {
                if (mob.getHealth() < before && speeds[index] == 0.0) {
                    speeds[index] = mob.getDeltaMovement().horizontalDistance();
                }
            });
            mob.discard();
            player.setData(SorceryAttachments.CHASE, new ChaseState());
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(speeds[0] > 0.0 && Math.abs(speeds[0] - speeds[1]) < 0.02, "the first kick of the storm moves a zombie with " + speeds[0]
            + " and a small slime with " + speeds[1]);
        helper.succeed();
    }

    // =====================================================================
    // Every blow holds them like a zombie
    // =====================================================================

    /** A zombie may be a tick or two off from its own flinch, and the test looks before or after the mob's own tick. */
    private static final int SLACK = 3;
    private static final BlockPos IN_THE_TEST = new BlockPos(1, 1, 2);

    /** Three sizes of slime and a chicken, which stay where they are and die of no punch. */
    private static List<Mob> withoutAFlinch(GameTestHelper helper) {
        List<Mob> mobs = new ArrayList<>();
        for (int size : new int[] {1, 2, 4}) {
            Slime slime = helper.spawn(EntityType.SLIME, IN_THE_TEST);
            slime.setSize(size, true);
            mobs.add(slime);
        }
        mobs.add(helper.spawn(EntityType.CHICKEN, IN_THE_TEST));
        mobs.forEach(HeldStillGameTests::staysAndLives);
        return mobs;
    }

    private static <M extends Mob> M staysAndLives(M mob) {
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        mob.setHealth(200.0F);
        return mob;
    }

    private static String nameOf(Mob mob) {
        return mob instanceof Slime slime ? "a slime of size " + slime.getSize() : "a " + mob.getType().toShortString();
    }

    /** The damage of a real punch, without its swing, as in {@code HoldStunGameTests}. */
    private static void punch(ServerPlayer player, Mob mob, AttackAnimation clip) {
        mob.setHealth(mob.getMaxHealth());
        mob.invulnerableTime = 0;
        mob.hurt(clip.getEpicFightDamageSource(EpicFightCapabilities.getServerPlayerPatch(player), mob, clip.phases[0]), 1.0F);
    }

    /** Writes down in every tick whether a mob is held. */
    private static final class Watch {
        private final List<Boolean> held = new ArrayList<>();

        private Watch(GameTestHelper helper, Mob mob) {
            helper.onEachTick(() -> this.held.add(HeldStill.isHeld(mob) || TrainingDummy.isStunned(mob)));
        }

        private int longest(boolean state) {
            int longest = 0;
            int run = 0;
            for (boolean now : this.held) {
                run = now == state ? run + 1 : 0;
                longest = Math.max(longest, run);
            }
            return longest;
        }

        /** Ticks until he was free for the first time. */
        private int first() {
            int free = this.held.indexOf(false);
            return free < 0 ? this.held.size() : free;
        }
    }

    /** One punch of the series, in every style: a slime of each size and a chicken stand still as long as a zombie flinches. */
    @GameTest(template = "empty")
    public static void aPunchHoldsThemAsLongAsAZombie(GameTestHelper helper) {
        Map<String, Watch> watches = new LinkedHashMap<>();
        Map<String, Watch> zombies = new LinkedHashMap<>();
        List<ServerPlayer> players = new ArrayList<>();
        List<Mob> everybody = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_punch_holds_" + style.id(), style);
            players.add(player);
            AttackAnimation first = SorceryStyleHits.of(style).combo().getFirst().get();
            Mob zombie = staysAndLives(helper.spawn(EntityType.ZOMBIE, IN_THE_TEST));
            everybody.add(zombie);
            punch(player, zombie, first);
            zombies.put(style.id(), new Watch(helper, zombie));
            for (Mob mob : withoutAFlinch(helper)) {
                everybody.add(mob);
                punch(player, mob, first);
                watches.put(style.id() + ", " + nameOf(mob), new Watch(helper, mob));
            }
        }
        helper.runAfterDelay(60, () -> {
            List<String> wrong = new ArrayList<>();
            watches.forEach((who, watch) -> {
                int zombie = zombies.get(who.substring(0, who.indexOf(','))).first();
                if (watch.first() < 5 || Math.abs(watch.first() - zombie) > SLACK) {
                    wrong.add(who + " was held for " + watch.first() + " ticks, the zombie for " + zombie);
                }
            });
            everybody.forEach(Mob::discard);
            players.forEach(player -> SorceryPlayers.get(player).reset());
            helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
            helper.succeed();
        });
    }

    /**
     * Whole series without end, in every style: they are held through the pauses of the first one, never much longer than the limit in a
     * row, and then they have their turn like a zombie.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void seriesWithoutEndLetThemHaveTheirTurn(GameTestHelper helper) {
        int limit = (int) Math.round(SorceryConfig.DIVERGENT.holdMostInARowSeconds.get() * 20.0);
        int turn = (int) Math.round(SorceryConfig.DIVERGENT.holdTurnSeconds.get() * 20.0);
        int between = 8;
        int whole = 2 * (limit + turn);
        Map<String, Watch> watches = new LinkedHashMap<>();
        List<ServerPlayer> players = new ArrayList<>();
        List<Mob> everybody = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_series_holds_" + style.id(), style);
            players.add(player);
            var combo = SorceryStyleHits.of(style).combo();
            for (Mob mob : withoutAFlinch(helper)) {
                everybody.add(mob);
                punch(player, mob, combo.getFirst().get());
                watches.put(style.id() + ", " + nameOf(mob), new Watch(helper, mob));
                for (int hit = 1; hit * between < whole; hit++) {
                    AttackAnimation clip = combo.get(hit % combo.size()).get();
                    helper.runAfterDelay(hit * between, () -> punch(player, mob, clip));
                }
            }
        }
        helper.runAfterDelay(whole, () -> {
            List<String> wrong = new ArrayList<>();
            watches.forEach((who, watch) -> {
                // Free not before the last hit of the first series, three pauses after the first one.
                if (watch.first() < 3 * between - SLACK || watch.longest(true) > limit + 40 || watch.longest(false) < turn - SLACK) {
                    wrong.add(who + ": first free after " + watch.first() + " ticks, held for " + watch.longest(true) + " in a row at most, the limit is "
                        + limit + ", free for " + watch.longest(false) + " in a row, a turn is " + turn);
                }
            });
            everybody.forEach(Mob::discard);
            players.forEach(player -> SorceryPlayers.get(player).reset());
            helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
            helper.succeed();
        });
    }

    /**
     * A crowd of five slimes that hop about by themselves, each punched once: held, none goes anywhere, whatever pushes it, none goes up,
     * and its touch hurts nobody. Then each is free and its touch hurts again. The little ones a held slime splits into are free. The
     * push of a last hit still moves a slime.
     */
    @GameTest(template = "empty")
    public static void aCrowdOfSlimesStandsStillAndHurtsNobody(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_slime_crowd", FightingStyle.STEP_IN);
        AttackAnimation first = SorceryStyleHits.of(FightingStyle.STEP_IN).combo().getFirst().get();
        List<String> wrong = new ArrayList<>();
        floor(helper, Blocks.STONE);
        Mob victim = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 5.0);
        victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        victim.setHealth(200.0F);
        List<Slime> crowd = new ArrayList<>();
        for (int which = 0; which < 5; which++) {
            Slime slime = slime(helper, 2, 1.2);
            // Far enough apart that none shoves another: bodies that overlap push each other, held or not.
            slime.setPos(slime.position().add((which - 2) * 1.8, 0.0, (which % 2) * 2.0));
            slime.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            crowd.add(slime);
        }
        List<Vec3> places = crowd.stream().map(Slime::position).toList();
        for (int tick = 0; tick < 15; tick++) {
            crowd.forEach(HeldStillGameTests::tick);
        }
        // They hop wherever they like, and two that have met would shove each other.
        for (Slime slime : crowd) {
            Vec3 place = places.get(crowd.indexOf(slime));
            slime.setPos(place.x, slime.getY(), place.z);
        }
        for (Slime slime : crowd) {
            punch(player, slime, first);
            Vec3 stood = slime.position();
            boolean heldAtOnce = HeldStill.isHeld(slime);
            double aside = 0.0;
            double up = 0.0;
            int held = 0;
            boolean hurt = false;
            while (HeldStill.isHeld(slime) && held < 100) {
                victim.invulnerableTime = 0;
                hurt |= victim.hurt(slime.damageSources().mobAttack(slime), 1.0F);
                slime.knockback(1.0, 0.0, 1.0);
                tick(slime);
                held++;
                aside = Math.max(aside, slime.position().subtract(stood).horizontalDistance());
                up = Math.max(up, slime.getY() - stood.y);
            }
            victim.invulnerableTime = 0;
            boolean hurtsAgain = victim.hurt(slime.damageSources().mobAttack(slime), 1.0F);
            if (!heldAtOnce || held < 10 || held > 16 + SLACK || aside > 0.05 || up > 0.01 || hurt || !hurtsAgain) {
                wrong.add("slime " + crowd.indexOf(slime) + ": held at once " + heldAtOnce + ", for " + held + " ticks, went " + aside + " aside and " + up
                    + " up, its touch hurt " + hurt + ", and after it " + hurtsAgain);
            }
        }
        Slime splits = crowd.getFirst();
        Vec3 where = splits.position();
        crowd.subList(1, crowd.size()).forEach(Slime::discard);
        punch(player, splits, first);
        boolean held = HeldStill.isHeld(splits);
        splits.setHealth(0.0F);
        splits.remove(Entity.RemovalReason.KILLED);
        List<Slime> little = helper.getLevel().getEntitiesOfClass(Slime.class, new AABB(where, where).inflate(3.0), Slime::isTiny);
        if (!held || little.size() < 2 || little.stream().anyMatch(HeldStill::isHeld)) {
            wrong.add("the slime that splits was held " + held + ", it left " + little.size() + " little ones, held "
                + little.stream().filter(HeldStill::isHeld).count());
        }
        little.forEach(Slime::discard);
        for (FightingStyle style : FightingStyle.values()) {
            if (!SorceryConfig.STYLE.finisher(style).pushes()) {
                continue;
            }
            ServerPlayer other = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_slime_last_hit", style);
            Slime slime = slime(helper, 2, 1.2);
            slime.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            punch(other, slime, SorceryStyleHits.of(style).combo().getLast().get());
            // Made heavy so that the blow does not kill it: it slides a tenth as far as a zombie, and the Brawler's last hit pushes 0.2 blocks.
            // Held, it stood still before the blow, so whatever speed it has away from him is the push.
            Vec3 away = slime.position().subtract(other.position()).normalize();
            if (!(slime.getDeltaMovement().dot(away) > 0.005)) {
                wrong.add(style.id() + ": the last hit moves a slime with " + slime.getDeltaMovement());
            }
            slime.discard();
            SorceryPlayers.get(other).reset();
        }
        victim.discard();
        floor(helper, Blocks.AIR);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
