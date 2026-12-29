package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the hit boxes that go down to the floor ({@code combat/rules/LowReach}; small things are hard to hit in third person): every
 * ordinary hit and every special of the four movesets, without a look down. A new clip is in the table by itself.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LowMobGameTests {
    private LowMobGameTests() {}

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TICKS = SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE;
    private static final int RUNWAY_BLOCKS = 14;
    /** In the tick after this one somebody strikes at whoever waits for a blow. */
    private static final int STRUCK_AT = 10;
    /** From the edge of one body to the edge of the other. */
    private static final double RIGHT_IN_FRONT = 0.2;
    private static final double HALF_A_PLAYER = 0.3;
    /** The Base style's hit in the air met a zombie two blocks away: so far it is from him to the near side of that body. */
    private static final double REACHED_BEFORE = 1.7;
    /** From him to the slime under the table: nearer than the edge of the table, so that he looks in under it. */
    private static final double UNDER_THE_TABLE = 0.6;
    /** Into the air he goes so high; a jump is 1.25. */
    private static final double IN_A_JUMP = 1.0;
    /** The specials whose place is in the air. The elbow drop has rules of its own there ({@code AirDropGameTests}). */
    private static final Set<SpecialMove> IN_THE_AIR = Set.of(SpecialMove.AXE_KICK, SpecialMove.AIR_KICK, SpecialMove.AIR_LARIAT, SpecialMove.CHASE_STOMP);
    /**
     * Not asked. Nobody low can be gone round, so the key gives another move. The two leaps up and down are drawn for somebody who hangs in the air, and need
     * energy. The elbow drop: see above.
     */
    private static final Set<SpecialMove> LEFT_OUT = Set.of(SpecialMove.CHASE_ROUND, SpecialMove.CHASE_UP, SpecialMove.CHASE_DOWN, SpecialMove.ELBOW_DROP);

    private enum Low {
        SMALL_SLIME(EntityType.SLIME), SILVERFISH(EntityType.SILVERFISH), SPIDER(EntityType.SPIDER), BABY_ZOMBIE(EntityType.ZOMBIE);

        private final EntityType<? extends Mob> type;

        Low(EntityType<? extends Mob> type) {
            this.type = type;
        }

        private Mob put(GameTestHelper helper, Vec3 place) {
            Mob mob = LowMobGameTests.put(helper, type, place);
            if (mob instanceof Slime slime) {
                slime.setSize(1, true);
            }
            if (this == BABY_ZOMBIE) {
                mob.setBaby(true);
            }
            return tough(mob);
        }
    }

    /** One blow, from the press on. @param begins plays it */
    private record Move(String name, FightingStyle style, boolean inTheAir, boolean waitsForABlow, Consumer<ServerPlayerPatch> begins) {}

    private static Move ofAHit(FightingStyle style, String name, boolean inTheAir, AnimationAccessor<? extends AttackAnimation> clip) {
        return new Move(style.id() + " " + name, style, inTheAir, false, patch -> patch.playAnimationSynchronized(clip, 0.0F));
    }

    private static List<Move> moves() {
        List<Move> moves = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            var hits = SorceryStyleHits.of(style);
            for (int hit = 0; hit < hits.combo().size(); hit++) {
                moves.add(ofAHit(style, "hit " + (hit + 1), false, hits.combo().get(hit)));
            }
            moves.add(ofAHit(style, "out of a run", false, hits.sprint()));
            moves.add(ofAHit(style, "in the air", true, hits.air()));
        }
        for (SpecialMove move : SpecialMove.values()) {
            if (!PutAside.is(move) && !LEFT_OUT.contains(move)) {
                moves.add(new Move(move.id(), SpecialMoveGameTests.styleOf(move), IN_THE_AIR.contains(move), SpecialCooldown.waitsForABlow(move),
                    patch -> SpecialMoves.start(patch, move)));
            }
        }
        return moves;
    }

    private static Mob put(GameTestHelper helper, EntityType<? extends Mob> type, Vec3 place) {
        Mob mob = SpecialMoveGameTests.put(helper, type, 0.0);
        mob.setPos(place);
        mob.setNoAi(true);
        return mob;
    }

    private static Mob tough(Mob mob) {
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        mob.setHealth(400.0F);
        return mob;
    }

    /** Plays the move until it hurts the mob, or to its end. He looks straight ahead. */
    private static boolean meets(ServerPlayerPatch patch, Move move, Mob mob) {
        ServerPlayer player = patch.getOriginal();
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SpecialCooldowns.clear(player);
        player.moveTo(RUNWAY.x, RUNWAY.y + (move.inTheAir ? IN_A_JUMP : 0.0), RUNWAY.z, 0.0F, 0.0F);
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(!move.inTheAir);
        player.resetFallDistance();
        patch.setModelYRot(0.0F, false);
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        patch.preTick();
        move.begins.accept(patch);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        for (int tick = 0; tick < TICKS && mob.getHealth() >= mob.getMaxHealth(); tick++) {
            patch.preTick();
            if (patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof ActionAnimation clip) {
                traveller.go(patch, clip);
            }
            if (move.waitsForABlow && tick == STRUCK_AT) {
                SpecialMoveGameTests.isStopped(patch, mob);
            }
            SpecialMoves.tick(patch);
        }
        boolean met = mob.getHealth() < mob.getMaxHealth();
        mob.discard();
        return met;
    }

    private static void leave(ServerPlayer player) {
        DivergentFist.forgetAfterDeath(player);
        SpecialCooldowns.clear(player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        player.moveTo(SpecialMoveGameTests.FIELD.x, SpecialMoveGameTests.FIELD.y, SpecialMoveGameTests.FIELD.z, 0.0F, 0.0F);
        SorceryPlayers.get(player).reset();
    }

    /** Every blow meets a small slime, a silverfish, a spider and a baby zombie, right in front of him and at half the way at which it still meets a zombie. */
    @GameTest(template = "empty")
    public static void everyBlowMeetsWhoeverIsLow(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, RUNWAY_BLOCKS, null);
        for (Move move : moves()) {
            ServerPlayer player = sorcerer(helper, "sorcery_test_low", move.style);
            ServerPlayerPatch patch = patchOf(helper, player);
            double reach = 0.0;
            for (double ahead = 8.0; reach == 0.0 && ahead >= 1.0; ahead -= 1.0) {
                reach = meets(patch, move, tough(put(helper, EntityType.ZOMBIE, RUNWAY.add(0.0, 0.0, ahead)))) ? ahead : 0.0;
            }
            LOGGER.info("{} meets a zombie up to {} blocks away", move.name, reach);
            if (reach == 0.0) {
                wrong.add(move.name + " meets no zombie at all");
            }
            for (Low low : Low.values()) {
                for (boolean near : new boolean[] {true, false}) {
                    Mob mob = low.put(helper, RUNWAY);
                    double touching = HALF_A_PLAYER + mob.getBbWidth() / 2.0 + RIGHT_IN_FRONT;
                    double ahead = near ? touching : Math.max(touching, reach / 2.0);
                    mob.setPos(RUNWAY.add(0.0, 0.0, ahead));
                    if (!meets(patch, move, mob)) {
                        wrong.add(move.name + " over a " + low + " " + ahead + " ahead");
                    }
                }
            }
            leave(player);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, RUNWAY_BLOCKS, null);
        helper.assertTrue(wrong.isEmpty(), "missed: " + String.join("; ", wrong));
        helper.succeed();
    }

    /** The Base style's hit in the air goes far down, and all the same it meets whoever stands far ahead. */
    @GameTest(template = "empty")
    public static void theHitDownOutOfTheAirReachesAsFarAsItDid(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, RUNWAY_BLOCKS, null);
        ServerPlayer player = sorcerer(helper, "sorcery_test_air_reach", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = patchOf(helper, player);
        Move hit = ofAHit(FightingStyle.DIVERGENT, "in the air", true, SorceryStyleHits.of(FightingStyle.DIVERGENT).air());
        List<String> wrong = new ArrayList<>();
        // One after the other: somebody who waits for his turn at the place of the player would take the blow.
        for (Supplier<Mob> each : List.<Supplier<Mob>>of(() -> tough(put(helper, EntityType.ZOMBIE, RUNWAY)), () -> Low.BABY_ZOMBIE.put(helper, RUNWAY),
                () -> Low.SPIDER.put(helper, RUNWAY))) {
            Mob mob = each.get();
            String who = (mob.isBaby() ? "a small " : "a ") + mob.getType().toShortString();
            mob.setPos(RUNWAY.add(0.0, 0.0, REACHED_BEFORE + mob.getBbWidth() / 2.0));
            if (!meets(patch, hit, mob)) {
                wrong.add(who);
            }
        }
        leave(player);
        SpecialMoveGameTests.runway(helper, Blocks.AIR, RUNWAY_BLOCKS, null);
        helper.assertTrue(wrong.isEmpty(), "missed " + REACHED_BEFORE + " blocks from the body: " + String.join(", ", wrong));
        helper.succeed();
    }

    /** Down to his own floor, not over an edge and not through a block. The bodies are what they were afterwards. */
    @GameTest(template = "empty")
    public static void aBlowEndsAtTheFloorAndAtABlock(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_low_floor", FightingStyle.STEP_IN);
        ServerPlayerPatch patch = patchOf(helper, player);
        Move jab = ofAHit(FightingStyle.STEP_IN, "hit 1", false, SorceryStyleHits.of(FightingStyle.STEP_IN).combo().getFirst());
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 0, null);
        Vec3 place = RUNWAY.add(0.0, 0.0, 1.0);
        BlockPos under = BlockPos.containing(place).below();
        setTo(helper, under, Blocks.STONE);
        Mob counted = Low.SMALL_SLIME.put(helper, place);
        double height = counted.getBoundingBox().getYsize();
        boolean onTheFloor = meets(patch, jab, counted);
        double after = counted.getBoundingBox().getYsize();
        setTo(helper, under, Blocks.AIR);
        setTo(helper, under.below(), Blocks.STONE);
        boolean belowTheEdge = meets(patch, jab, Low.SMALL_SLIME.put(helper, place.subtract(0.0, 1.0, 0.0)));
        setTo(helper, under.below(), Blocks.AIR);
        leave(player);
        // Under a low table, and so near that he sees it: only the board over the slime keeps the fist off.
        ServerPlayer base = sorcerer(helper, "sorcery_test_low_table", FightingStyle.DIVERGENT);
        ServerPlayerPatch hisPatch = patchOf(helper, base);
        Move first = ofAHit(FightingStyle.DIVERGENT, "hit 1", false, SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().getFirst());
        Vec3 near = RUNWAY.add(0.0, 0.0, UNDER_THE_TABLE);
        boolean withoutATable = meets(hisPatch, first, Low.SMALL_SLIME.put(helper, near));
        setTo(helper, BlockPos.containing(near), Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        boolean underATable = meets(hisPatch, first, Low.SMALL_SLIME.put(helper, near));
        setTo(helper, BlockPos.containing(near), Blocks.AIR);
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 0, null);
        leave(base);
        helper.assertTrue(onTheFloor && withoutATable && !underATable && !belowTheEdge && height == after,
            "on the floor " + onTheFloor + ", without a table " + withoutATable + ", under it " + underATable + ", below the edge " + belowTheEdge + ", its body was " + height + " high and is " + after);
        helper.succeed();
    }

    private static void setTo(GameTestHelper helper, BlockPos place, Block block) {
        setTo(helper, place, block.defaultBlockState());
    }

    private static void setTo(GameTestHelper helper, BlockPos place, BlockState state) {
        helper.getLevel().setBlockAndUpdate(place, state);
    }
}
