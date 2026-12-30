package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.put;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.runway;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Powerhouse's special in the air: the drop after a long fall, the jump onto an enemy and up from him, and the
 * drop with nobody near. Player and enemy both move here. The stand-in goes the way his own client would take him.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AirDropGameTests {
    private AirDropGameTests() {}

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TICKS = 110;
    private static final int LENGTH = 12;
    private static final double ZOMBIE = 1.95;

    /**
     * What came of it.
     *
     * @param clips  the clips he played, in order
     * @param losses what the enemy lost, blow by blow
     * @param feet   the tick in which he lost health for the first time, and
     * @param elbow  for the second time; -1 = never
     * @param top    how high the Powerhouse's feet were at most, in blocks above the floor
     * @param aside  blocks between the two at the last blow, over the floor
     * @param free   ticks between the two blows in which the enemy could act
     * @param freed  the first tick after the first blow in which he could; -1 = never
     * @param struck the tick in which the elbow met the floor
     * @param paid   blocks of a fall that hurt the Powerhouse; -1 = the game was never asked
     * @param focus  what is left of his Focus, and
     * @param impacts how many late second impacts are on their way
     */
    private record Seen(List<String> clips, List<Float> losses, int feet, int elbow, double top, double aside, int free, int freed, int struck,
                        boolean fell, float paid, float focus, int impacts) {

        boolean played(String... names) {
            return clips.equals(List.of(names));
        }
    }

    private static final String LONG = "drop";
    private static final String SHORT = "drop_short";
    private static final String TURNED = "drop_turned";
    private static final String STOMP = "stomp";
    private static final String MISS = "drop_miss";

    private interface Meanwhile {
        void at(int tick, ServerPlayerPatch patch, @Nullable Mob enemy);
    }

    /** Where he is, whom he meets, and what happens meanwhile. */
    private static final class Scene {
        private final double height;
        private final float fallen;
        @Nullable
        private EntityType<? extends Mob> enemy;
        private double ahead;
        private double aside;
        private Meanwhile eachTick = (tick, patch, enemy) -> { };
        /** At Mastery, with a full Focus and the energy key held; and he presses the key in a jump, where he has the lariat. */
        private boolean strengthened;

        /** @param height of his feet above the floor when he presses the key */
        private Scene(double height, float fallen) {
            this.height = height;
            this.fallen = fallen;
        }

        /** Who stands so many blocks in front of him, and so many to his left. */
        private Scene with(EntityType<? extends Mob> enemy, double ahead, double aside) {
            this.enemy = enemy;
            this.ahead = ahead;
            this.aside = aside;
            return this;
        }

        private Scene withFocusOutOfAJump() {
            this.strengthened = true;
            return this;
        }

        private Scene meanwhile(Meanwhile what) {
            this.eachTick = what;
            return this;
        }
    }

    private static Seen play(GameTestHelper helper, Scene scene) {
        ServerPlayer player = scene.strengthened ? StrengthenedGameTests.ready(helper, "sorcery_test_air_drop", FightingStyle.BRACED)
            : sorcerer(helper, "sorcery_test_air_drop", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        // Only now: the stand-in clears the place of mobs when he comes.
        Mob enemy = scene.enemy == null ? null : mob(helper, scene.enemy, scene.ahead, scene.aside);
        player.setPos(RUNWAY.add(0.0, scene.height, 0.0));
        player.setYRot(0.0F);
        patch.setModelYRot(0.0F, false);
        player.setOnGround(false);
        patch.preTick();
        player.fallDistance = scene.fallen;
        float[] paid = {-1.0F};
        Consumer<LivingFallEvent> listens = event -> {
            if (event.getEntity() == player) {
                paid[0] = event.getDistance();
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingFallEvent.class, listens);
        // Within one test the clock of the world stands still, and the hold on the enemy counts by it.
        ServerLevelData clock = (ServerLevelData) helper.getLevel().getLevelData();
        long now = clock.getGameTime();
        List<String> clips = new ArrayList<>();
        List<Float> losses = new ArrayList<>();
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        int feet = -1;
        int elbow = -1;
        int free = 0;
        int freed = -1;
        int struck = -1;
        double top = scene.height;
        double aside = -1.0;
        boolean fell = false;
        try {
            SpecialMoves.start(patch, scene.strengthened ? SpecialMove.AIR_LARIAT : SpecialMove.ELBOW_DROP);
            for (int tick = 1; tick <= TICKS && SpecialMoves.isUnderWay(player); tick++) {
                clock.setGameTime(clock.getGameTime() + 1L);
                float health = enemy == null ? 0.0F : enemy.getHealth();
                patch.preTick();
                // Nameless is the empty clip of Epic Fight, after the last one of his.
                ResourceLocation name = patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName();
                String clip = name == null ? "" : name.getPath().replaceAll("^.*planted_b_air_", "");
                if (name != null && (clips.isEmpty() || !clips.getLast().equals(clip))) {
                    clips.add(clip);
                }
                float time = patch.getAnimator().getPlayerFor(null).getElapsedTime();
                if (patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof SpecialAnimation special) {
                    traveller.go(patch, special);
                    if (struck < 0 && special != SorcerySpecials.ELBOW_STOMP.get() && time >= special.phases[0].preDelay
                            && !patch.getAnimator().getPlayerFor(null).getAnimation().get().isLinkAnimation()) {
                        struck = tick;
                    }
                }
                top = Math.max(top, player.getY() - RUNWAY.y);
                SpecialMoves.tick(patch);
                if (enemy != null && enemy.getHealth() < health) {
                    losses.add(health - enemy.getHealth());
                    feet = losses.size() == 1 ? tick : feet;
                    elbow = losses.size() == 2 ? tick : elbow;
                    aside = enemy.position().subtract(player.position()).horizontalDistance();
                    fell = Stuns.isKnockedDown(enemy);
                } else if (enemy != null && feet >= 0 && enemy.isAlive() && !enemy.isRemoved() && !TrainingDummy.isStunned(enemy)) {
                    free += elbow < 0 ? 1 : 0;
                    freed = freed < 0 ? tick : freed;
                }
                scene.eachTick.at(tick, patch, enemy);
                if (enemy != null && enemy.isAlive() && !enemy.isRemoved()) {
                    DropkickChaseGameTests.tick(enemy);
                }
            }
        } finally {
            NeoForge.EVENT_BUS.unregister(listens);
            // For everybody else no time has passed.
            clock.setGameTime(now);
        }
        if (enemy != null) {
            enemy.discard();
        }
        // To the end of the clip: out of the middle of it the next hit of this stand-in would meet nobody.
        for (int tick = 0; tick < TICKS; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
        float focus = SorceryPlayers.get(player).getFocus();
        int impacts = DivergentFist.waiting(player);
        DivergentFist.forgetAfterDeath(player);
        player.resetFallDistance();
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
        return new Seen(clips, losses, feet, elbow, top, aside, free, freed, struck, fell, paid[0], focus, impacts);
    }

    private static Mob mob(GameTestHelper helper, EntityType<? extends Mob> type, double ahead, double aside) {
        Mob mob = put(helper, type, 0.0);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        mob.setHealth(400.0F);
        mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.targetSelector.removeAllGoals(goal -> true);
        mob.setPos(RUNWAY.add(aside, 0.0, ahead));
        mob.setOnGround(true);
        return mob;
    }

    private static void ceiling(GameTestHelper helper, Block block, int above) {
        BlockPos start = BlockPos.containing(RUNWAY).above(above);
        for (int side = -2; side <= 2; side++) {
            for (int ahead = -2; ahead <= 5; ahead++) {
                helper.getLevel().setBlockAndUpdate(start.offset(side, 0, ahead), block.defaultBlockState());
            }
        }
    }

    private static void done(GameTestHelper helper, List<String> wrong) {
        runway(helper, Blocks.AIR, LENGTH, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void expect(List<String> wrong, String what, Seen seen, boolean asItShouldBe) {
        LOGGER.info("In the air, {}: {}", what, seen);
        if (!asItShouldBe) {
            wrong.add(what + ": " + seen);
        }
    }

    /**
     * Out of a hop, near an enemy: both feet on his head, five and a half blocks up, over, and the elbow comes down on the same
     * enemy, who can do nothing from the first blow to the second. Wherever he stands in front of him, also on a step.
     */
    @GameTest(template = "empty")
    public static void nearAnEnemyHeJumpsOnHimAndComesDownOnHimAgain(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        List<String> wrong = new ArrayList<>();
        for (double ahead : new double[] {0.9, 1.8, 2.8}) {
            Seen seen = play(helper, new Scene(1.0, 0.0F).with(EntityType.HUSK, ahead, 0.0));
            expect(wrong, "a husk " + ahead + " blocks ahead", seen, seen.played(STOMP, TURNED) && seen.losses.size() == 2
                && seen.losses.get(1) > seen.losses.get(0) * 1.8F && seen.feet <= 11 && seen.elbow - seen.feet >= 26 && seen.elbow - seen.feet <= 40
                && Math.abs(seen.top - ZOMBIE - 5.5) < 0.3 && seen.aside < 1.1 && seen.free == 0 && seen.fell && seen.paid <= 0.0F);
        }
        done(helper, wrong);
    }

    /**
     * Out of a jump with Focus the lariat becomes this move, when somebody is there and the air above him is free. The energy goes off right under the
     * elbow: one impact, on its way when he has landed. With nobody to jump on, and with too little room above, it is the lariat.
     */
    @GameTest(template = "empty")
    public static void withFocusHeJumpsOnHimOutOfAJump(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        List<String> wrong = new ArrayList<>();
        Seen seen = play(helper, new Scene(1.0, 0.0F).with(EntityType.HUSK, 1.8, 0.0).withFocusOutOfAJump());
        expect(wrong, "a husk", seen, seen.played(STOMP, TURNED) && seen.losses.size() == 2 && seen.fell && TestPlayers.paid(seen.focus, 3) && seen.impacts == 1);
        Seen nobody = play(helper, new Scene(1.0, 0.0F).withFocusOutOfAJump());
        expect(wrong, "nobody", nobody, nobody.clips.getFirst().startsWith("lariat") && nobody.focus > 0.998F && nobody.impacts == 0);
        try {
            ceiling(helper, Blocks.STONE, 6);
            Seen low = play(helper, new Scene(1.0, 0.0F).with(EntityType.HUSK, 1.5, 0.0).withFocusOutOfAJump());
            expect(wrong, "a ceiling at six blocks", low, low.clips.getFirst().startsWith("lariat"));
        } finally {
            ceiling(helper, Blocks.AIR, 6);
        }
        done(helper, wrong);
    }

    /** The feet never kill, so there is always somebody under the elbow, and that one kills. */
    @GameTest(template = "empty")
    public static void somebodyWeakLivesUntilTheElbow(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        List<String> wrong = new ArrayList<>();
        boolean[] dead = {false};
        Seen seen = play(helper, new Scene(1.0, 0.0F).with(EntityType.HUSK, 1.8, 0.0).meanwhile((tick, patch, enemy) -> {
            if (tick == 1 && enemy != null) {
                enemy.setHealth(1.2F);
            }
            dead[0] |= enemy != null && enemy.isDeadOrDying();
        }));
        expect(wrong, "a weak husk, dead " + dead[0], seen, dead[0] && seen.played(STOMP, TURNED) && seen.losses.size() == 2
            && seen.losses.get(0) < 0.3F && seen.losses.get(1) > 0.99F);
        done(helper, wrong);
    }

    /** With nobody near he drops at once, and all of the little fall is his own. With somebody he cannot jump on he turns to him and strikes. */
    @GameTest(template = "empty")
    public static void withNobodyToJumpOnHeDropsAtOnce(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        List<String> wrong = new ArrayList<>();
        Seen nobody = play(helper, new Scene(1.2, 0.0F));
        expect(wrong, "nobody near", nobody, nobody.played(SHORT, MISS) && nobody.struck <= 11 && nobody.top < 1.4 && Math.abs(nobody.paid - 1.2F) < 0.1F);
        Seen behind = play(helper, new Scene(1.0, 0.0F).with(EntityType.HUSK, -2.4, 0.0));
        expect(wrong, "a husk behind him", behind, behind.played(SHORT, MISS));
        // The boss of a raid has no flinch, and a spider is too low.
        for (EntityType<? extends Mob> type : List.of(EntityType.RAVAGER, EntityType.SPIDER)) {
            Seen seen = play(helper, new Scene(1.0, 0.0F).with(type, type == EntityType.SPIDER ? 1.0 : 1.7, -0.8));
            expect(wrong, type.toShortString(), seen, seen.played(SHORT) && seen.losses.size() == 1 && seen.feet <= 11);
        }
        done(helper, wrong);
    }

    /** After half a second of falling: the elbow at once, harder than out of a hop, and the fall costs him nothing. With nobody hit all of it does. */
    @GameTest(template = "empty")
    public static void afterALongFallHeDropsLikeAStone(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        List<String> wrong = new ArrayList<>();
        Seen hop = play(helper, new Scene(1.0, 0.0F).with(EntityType.SPIDER, 0.9, 0.0));
        Seen hit = play(helper, new Scene(6.0, 5.0F).with(EntityType.SPIDER, 0.9, 0.0));
        expect(wrong, "a long fall onto a spider", hit, hit.played(LONG) && hit.losses.size() == 1 && hop.losses.size() == 1
            && hit.losses.getFirst() > hop.losses.getFirst() * 1.5F && hit.paid <= 0.0F && hit.struck <= 16);
        Seen miss = play(helper, new Scene(6.0, 5.0F));
        expect(wrong, "a long fall onto nobody", miss, miss.played(LONG, MISS) && Math.abs(miss.paid - 11.0F) < 0.1F);
        // An enemy at his feet changes nothing: he falls too fast to jump on him.
        Seen fast = play(helper, new Scene(1.0, 5.0F).with(EntityType.HUSK, 1.5, 0.0));
        expect(wrong, "a long fall past an enemy", fast, fast.clips.getFirst().equals(LONG));
        done(helper, wrong);
    }

    /** Under a low ceiling he goes up as far as there is room, without the somersault; with hardly any he does not jump on the enemy. */
    @GameTest(template = "empty")
    public static void aLowCeilingStopsTheSomersaultOrTheJump(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        List<String> wrong = new ArrayList<>();
        try {
            ceiling(helper, Blocks.STONE, 6);
            Seen low = play(helper, new Scene(1.0, 0.0F).with(EntityType.HUSK, 1.5, 0.0));
            expect(wrong, "a ceiling at six blocks", low, low.played(STOMP, SHORT) && low.losses.size() == 2 && low.free == 0 && low.fell
                && low.top > ZOMBIE + 1.0 && low.top < 4.25);
            ceiling(helper, Blocks.AIR, 6);
            ceiling(helper, Blocks.STONE, 4);
            Seen none = play(helper, new Scene(1.0, 0.0F).with(EntityType.HUSK, 0.9, 0.0));
            expect(wrong, "a ceiling at four blocks", none, none.played(SHORT) && none.losses.size() == 1);
        } finally {
            ceiling(helper, Blocks.AIR, 6);
            ceiling(helper, Blocks.AIR, 4);
        }
        done(helper, wrong);
    }

    /**
     * The enemy is not there any more. Before he has landed on him: he drops. While he is up there: the elbow meets nobody, the enemy
     * has himself back soon after, and the Powerhouse pays only for the height of his own hop.
     */
    @GameTest(template = "empty")
    public static void whoeverIsGoneMeanwhileIsNotHeld(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        List<String> wrong = new ArrayList<>();
        Seen before = play(helper, new Scene(1.0, 0.0F).with(EntityType.HUSK, 2.0, 0.0).meanwhile((tick, patch, enemy) -> {
            if (tick == 4) {
                enemy.discard();
            }
        }));
        expect(wrong, "gone before he lands", before, before.played(STOMP, SHORT, MISS) && before.losses.isEmpty());
        Seen meanwhile = play(helper, new Scene(1.0, 0.0F).with(EntityType.HUSK, 1.8, 0.0).meanwhile((tick, patch, enemy) -> {
            if (tick == 25) {
                enemy.setPos(RUNWAY.add(0.0, 0.0, 9.0));
            }
        }));
        expect(wrong, "taken away while he is up there", meanwhile, meanwhile.played(STOMP, TURNED, MISS) && meanwhile.losses.size() == 1
            && meanwhile.freed > meanwhile.struck && meanwhile.freed <= meanwhile.struck + 14 && Math.abs(meanwhile.paid - 1.0F) < 0.15F);
        done(helper, wrong);
    }

    /** Something stops the Powerhouse in the air: the enemy has himself back a third of a second later. */
    @GameTest(template = "empty")
    public static void whenTodoIsStoppedTheEnemyIsFree(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        int[] freeAfter = {-1};
        boolean[] over = {false};
        play(helper, new Scene(1.0, 0.0F).with(EntityType.HUSK, 1.8, 0.0).meanwhile((tick, patch, enemy) -> {
            if (tick == 24) {
                patch.playAnimationInstantly(Animations.BIPED_HIT_SHORT);
                boolean held = TrainingDummy.isStunned(enemy);
                ServerLevelData clock = (ServerLevelData) helper.getLevel().getLevelData();
                for (int after = 1; held && after < 40 && freeAfter[0] < 0; after++) {
                    clock.setGameTime(clock.getGameTime() + 1L);
                    patch.preTick();
                    SpecialMoves.tick(patch);
                    DropkickChaseGameTests.tick(enemy);
                    freeAfter[0] = TrainingDummy.isStunned(enemy) ? -1 : after;
                }
                over[0] = !SpecialMoves.isUnderWay(patch.getOriginal());
            }
        }));
        LOGGER.info("In the air, stopped: the enemy is free after {} ticks", freeAfter[0]);
        runway(helper, Blocks.AIR, LENGTH, null);
        helper.assertTrue(over[0] && freeAfter[0] > 2 && freeAfter[0] <= 10, "free after " + freeAfter[0] + " ticks, the special over " + over[0]);
        helper.succeed();
    }

    /** When his client says that he is down, the elbow has not struck yet: what the fall costs is asked only after it has. */
    @GameTest(template = "empty")
    public static void theFallWaitsForTheElbow(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        float[] atOnce = {-1.0F};
        Seen seen = play(helper, new Scene(6.0, 5.0F).meanwhile((tick, patch, enemy) -> {
            if (atOnce[0] < 0.0F && patch.getOriginal().onGround()) {
                LivingFallEvent fall = new LivingFallEvent(patch.getOriginal(), 11.0F, 1.0F);
                NeoForge.EVENT_BUS.post(fall);
                atOnce[0] = fall.getDistance();
            }
        }));
        runway(helper, Blocks.AIR, LENGTH, null);
        helper.assertTrue(atOnce[0] == 0.0F && Math.abs(seen.paid - 11.0F) < 0.1F, "at once " + atOnce[0] + ", in the end " + seen);
        helper.succeed();
    }
}
