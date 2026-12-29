package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.StrengthenedGameTests.leave;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** For the tests of the specials with Focus: somebody ready to pay, on a floor of his own, and those round him. All of them move, and the clock goes on. */
final class FormFight {
    static final float HEALTH = 400.0F;
    static final int TICKS = SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE;
    /** The floor goes so many blocks ahead. */
    static final int LONG = 22;

    final GameTestHelper helper;
    final ServerPlayer player;
    final ServerPlayerPatch patch;
    final List<Mob> mobs = new ArrayList<>();
    final List<List<Float>> losses = new ArrayList<>();
    final List<Boolean> fell = new ArrayList<>();
    final List<Double> rose = new ArrayList<>();
    /** The clip that moves him; null = none does. */
    @Nullable
    private AnimationAccessor<SpecialAnimation> way;
    private SpecialMoveGameTests.Traveller traveller;

    FormFight(GameTestHelper helper, String name, FightingStyle style) {
        this.helper = helper;
        floor(helper, Blocks.STONE);
        this.player = StrengthenedGameTests.ready(helper, name, style);
        this.patch = patchOf(helper, player);
        // Without it the special key gives nothing.
        SpecialSlot.settle(player);
        player.setPos(RUNWAY);
        patch.preTick();
        // The stand-in of this name may have been left in the middle of a swing by the test before, whichever that was.
        for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && !patch.getEntityState().canUseSkill(); tick++) {
            patch.preTick();
        }
        helper.assertTrue(patch.getEntityState().canUseSkill(), name + " is still in another move");
    }

    static void floor(GameTestHelper helper, Block block) {
        BlockPos under = BlockPos.containing(RUNWAY).below();
        for (BlockPos place : BlockPos.betweenClosed(under.offset(-5, 0, -5), under.offset(5, 0, LONG))) {
            helper.getLevel().setBlockAndUpdate(place, block.defaultBlockState());
        }
    }

    /** Somebody who survives everything and goes nowhere by himself, so many blocks ahead and to the player's left. */
    Mob with(EntityType<? extends Mob> type, double ahead, double aside) {
        Mob mob = SpecialMoveGameTests.put(helper, type, 0.0);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        mob.setHealth(HEALTH);
        mob.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.targetSelector.removeAllGoals(goal -> true);
        mob.setPos(RUNWAY.add(aside, 0.0, ahead));
        mob.setOldPosAndRot();
        mob.setOnGround(true);
        mobs.add(mob);
        losses.add(new ArrayList<>());
        fell.add(false);
        rose.add(0.0);
        return mob;
    }

    /** A fight in which nothing began would show nothing: whoever asks that no Focus is taken would be right for the wrong reason. */
    FormFight starts(SpecialMove move) {
        SpecialMoves.start(patch, move);
        helper.assertTrue(SpecialMoves.moveRunning(player).isPresent(), move.id() + " does not begin");
        return this;
    }

    FormFight goesOn(int ticks, IntConsumer eachTick) {
        return goesOn(ticks, eachTick, () -> false);
    }

    /** @param over then it stops */
    FormFight goesOn(int ticks, IntConsumer eachTick, BooleanSupplier over) {
        // Within one test the clock of the world stands still, and stuns and falls count by it.
        ServerLevelData clock = (ServerLevelData) helper.getLevel().getLevelData();
        long now = clock.getGameTime();
        try {
            for (int tick = 1; tick <= ticks && !over.getAsBoolean(); tick++) {
                clock.setGameTime(clock.getGameTime() + 1L);
                ticks();
                eachTick.accept(tick);
            }
        } finally {
            clock.setGameTime(now);
        }
        return this;
    }

    /**
     * The same, and he goes where this clip takes him, as his own client would move him: without it a stand-in stays where he is.
     *
     * @param begins what he does first, once the clip has its way
     */
    FormFight goesAlong(AnimationAccessor<SpecialAnimation> clip, Runnable begins, IntConsumer eachTick) {
        way = clip;
        traveller = new SpecialMoveGameTests.Traveller();
        return SpecialMoveGameTests.withItsWay(clip, () -> {
            begins.run();
            return goesOn(TICKS, eachTick);
        });
    }

    /** One tick for all of them; the clock stands. */
    void ticks() {
        List<Float> before = mobs.stream().map(Mob::getHealth).toList();
        patch.preTick();
        if (way != null && SpecialMoveGameTests.plays(patch, way)) {
            traveller.go(patch, way.get());
        }
        SpecialMoveGameTests.looksWhereHeTurns(patch);
        SpecialMoves.tick(patch);
        for (int one = 0; one < mobs.size(); one++) {
            Mob mob = mobs.get(one);
            if (mob.getHealth() < before.get(one)) {
                losses.get(one).add(before.get(one) - mob.getHealth());
            }
            fell.set(one, fell.get(one) || Stuns.isKnockedDown(mob));
            if (!mob.isRemoved()) {
                DropkickChaseGameTests.tick(mob);
            }
            rose.set(one, Math.max(rose.get(one), mob.getY() - RUNWAY.y));
        }
    }

    float focus() {
        return SorceryPlayers.get(player).getFocus();
    }

    int impacts() {
        return DivergentFist.waiting(player);
    }

    /** The gauge of Black Flash counts, and nothing is in it. */
    FormFight withAnEmptyGauge() {
        SorceryPlayers.get(player).setStyleStep(StyleStep.BLACK_FLASH);
        patch.toEpicFightMode(false);
        FlashGauge.forget(player);
        SorceryPlayers.get(player).setFlow(0.0F);
        return this;
    }

    float gauge() {
        return SorceryPlayers.get(player).getFlow();
    }

    /** So a Black Flash is ready. */
    FormFight withAFullGauge() {
        withAnEmptyGauge();
        SorceryPlayers.get(player).setFlow(1.0F);
        FlashGauge.tick(player);
        FlashGauge.tick(player);
        return this;
    }

    @Override
    public String toString() {
        StringBuilder all = new StringBuilder(String.format(Locale.ROOT, "Focus %.3f, late impacts %d", focus(), impacts()));
        for (int one = 0; one < mobs.size(); one++) {
            all.append(String.format(Locale.ROOT, "; %s lost %s, fell %s, rose %.2f, stands at %s", mobs.get(one).getType().toShortString(), losses.get(one),
                fell.get(one), rose.get(one), mobs.get(one).position().subtract(RUNWAY)));
        }
        return all.toString();
    }

    void isOver(String what, boolean right, List<String> wrong) {
        if (!right) {
            wrong.add(what + ": " + this);
        }
        patch.toVanillaMode(false);
        FlashGauge.forget(player);
        leave(player, mobs.toArray(new Mob[0]));
    }

    static void done(GameTestHelper helper, List<String> wrong) {
        floor(helper, Blocks.AIR);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
