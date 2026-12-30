package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.flash.FlashImpact;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.flash.ZoneTuning;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.BlackFlash;
import com.sorcery.epicfightsorcery.combat.special.FlashCheck;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialForms;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Black Flash in the game ({@code combat/special/BlackFlash}): with a full gauge the next delivering special with Focus is one, and it does to the
 * enemy what fits that special. The sizes are checked by {@code FlashStrikeTest}; here Epic Fight plays the clips and deals the blows.
 * <p>
 * The whole move runs within one tick of the world, so whatever is counted in ticks is counted by the test itself.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BlackFlashGameTests {
    private BlackFlashGameTests() {}

    private static final int LENGTH = 24;
    /** The enemy stands so far ahead of him at the press. */
    private static final double AHEAD = 1.0;

    /**
     * What came of one special.
     *
     * @param damage     what the enemy lost up to the end of the first tick in which he was hit
     * @param fell       he lay on the floor at some time
     * @param movesAfter ticks from the hit until the enemy began to move; -1 = he never did
     * @param gauge      what was left in the gauge
     * @param marked     the mark hangs on him
     * @param nextBlow   the first hit of the series began by itself, and the attack key goes on with the second
     * @param drawn      what the clients were told to draw, the last thing of each tick
     */
    private record Seen(float damage, boolean fell, int movesAfter, float gauge, boolean marked, boolean nextBlow, Set<FxMoment> drawn) {}

    /** A Sorcerer who has the step Black Flash, in battle mode on a floor of stone, and an enemy in front of him who does nothing. */
    private static ServerPlayerPatch master(GameTestHelper helper, String name, FightingStyle style) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LENGTH, null);
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, name, style);
        SorceryPlayers.get(player).setStyleStep(StyleStep.BLACK_FLASH);
        FlashGauge.forget(player);
        player.setPos(SpecialMoveGameTests.RUNWAY);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        patch.toEpicFightMode(false);
        SkillContainer punches = patch.getSkill(SkillSlots.COMBO_ATTACKS);
        if (!punches.hasSkill()) {
            punches.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
        }
        return patch;
    }

    private static void leave(GameTestHelper helper, ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        patch.toVanillaMode(false);
        DivergentFist.forgetAfterDeath(player);
        SpecialCooldowns.clear(player);
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        FlashGauge.forget(player);
        SorceryPlayers.get(player).reset();
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LENGTH, null);
    }

    /** The gauge is full, the lock has begun a moment ago, and there is Focus for it. The energy key is held in every test. */
    private static void fills(ServerPlayer player) {
        SorceryPlayers.get(player).setFocus(1.0F);
        SorceryPlayers.get(player).setFlow(1.0F);
        FlashGauge.tick(player);
        FlashGauge.tick(player);
    }

    private static Seen strikes(ServerPlayerPatch patch, SpecialMove move, Mob enemy) {
        ServerPlayer player = patch.getOriginal();
        LivingEntityPatch<?> struck = EpicFightCapabilities.getEntityPatch(enemy, LivingEntityPatch.class);
        float before = enemy.getHealth();
        float[] damage = {0.0F};
        int[] since = {-1};
        int[] moves = {-1};
        boolean[] saw = {false, false};
        Set<FxMoment> drawn = EnumSet.noneOf(FxMoment.class);
        SpecialFxPayload[] sent = {SpecialFx.lastSent()};
        SpecialMoveGameTests.play(patch, move, time -> {
            if (SpecialFx.lastSent() != sent[0]) {
                sent[0] = SpecialFx.lastSent();
                drawn.add(sent[0].moment());
            }
            since[0] += since[0] >= 0 || enemy.getHealth() < before ? 1 : 0;
            if (since[0] == 0) {
                damage[0] = before - enemy.getHealth();
                enemy.setDeltaMovement(0.0, 0.0, 0.0);
            } else if (since[0] > 0 && moves[0] < 0 && enemy.getDeltaMovement().horizontalDistance() > 0.05) {
                moves[0] = since[0];
            }
            saw[0] |= struck != null && Stuns.isKnockedDown(enemy);
            saw[1] |= SpecialMoveGameTests.plays(patch, SorceryStyleHits.of(SorceryPlayers.get(player).getFightingStyle()).combo().getFirst())
                && patch.getSkill(SkillSlots.COMBO_ATTACKS).getDataManager().getDataValue(EpicFightSkillDataKeys.COMBO_COUNTER) == 1;
        });
        return new Seen(damage[0], saw[0], moves[0], SorceryPlayers.get(player).getFlow(), enemy.hasEffect(SorceryEffects.BLACK_FLASH_MARK), saw[1], drawn);
    }

    /** The move without a gauge and then as a Black Flash, each at an enemy of his own. */
    private static Seen[] both(GameTestHelper helper, String name, FightingStyle style, SpecialMove move) {
        ServerPlayerPatch patch = master(helper, name, style);
        Mob first = DropkickChaseGameTests.husk(helper, AHEAD);
        Seen plain = strikes(patch, move, first);
        first.discard();
        patch.getOriginal().setPos(SpecialMoveGameTests.RUNWAY);
        patch.getOriginal().setYRot(0.0F);
        patch.setModelYRot(0.0F, false);
        FlashGauge.forget(patch.getOriginal());
        fills(patch.getOriginal());
        Mob second = DropkickChaseGameTests.husk(helper, AHEAD);
        Seen flash = strikes(patch, move, second);
        second.discard();
        leave(helper, patch);
        helper.assertTrue(plain.damage() > 0.0F, "without a full gauge " + move + " met nobody: " + plain);
        helper.assertTrue(!plain.marked() && plain.gauge() < 1.0F, "without a full gauge it was a Black Flash: " + plain);
        helper.assertTrue(flash.gauge() < 0.5F && flash.damage() > plain.damage() * 1.2F, "with a full gauge " + flash + " and without " + plain);
        return new Seen[] {plain, flash};
    }

    private static void waitsForTheFreeze(GameTestHelper helper, Seen flash) {
        int freeze = Math.round(BlackFlash.freezeSeconds() * 20.0F);
        helper.assertTrue(flash.movesAfter() >= freeze - 2 && flash.movesAfter() <= freeze + 5,
            "he moves " + flash.movesAfter() + " ticks after the touch, and the picture stands for " + freeze);
    }

    /** On the tab "Specials" a tester takes the Black Flash from one special: its blow stays ordinary, and the full gauge waits. */
    @GameTest(template = "empty")
    public static void aSpecialWhoseBlackFlashIsSwitchedOffStrikesAsUsual(GameTestHelper helper) {
        ServerPlayerPatch patch = master(helper, "sorcery_test_flash_cell", FightingStyle.STEP_IN);
        SpecialForms.flip(patch.getOriginal(), new SpecialForms.Cell(SpecialMove.FINAL_BLOW, SpecialCard.Form.BLACK_FLASH));
        fills(patch.getOriginal());
        Mob enemy = DropkickChaseGameTests.husk(helper, AHEAD);
        Seen blow = strikes(patch, SpecialMove.FINAL_BLOW, enemy);
        enemy.discard();
        SpecialForms.allBack(patch.getOriginal());
        leave(helper, patch);
        helper.assertTrue(blow.damage() > 0.0F && !blow.marked(), "it is a Black Flash all the same, or met nobody: " + blow);
        helper.succeed();
    }

    /** A move that ends a fight throws him, and the picture of the two stands before he flies. */
    @GameTest(template = "empty")
    public static void theBlackFlashOfAnEnderThrowsHimAfterTheFreeze(GameTestHelper helper) {
        Seen flash = both(helper, "sorcery_test_flash_ender", FightingStyle.STEP_IN, SpecialMove.FINAL_BLOW)[1];
        helper.assertTrue(flash.fell() && flash.marked() && !flash.nextBlow() && flash.drawn().contains(FxMoment.FLASH_THROWS), flash.toString());
        waitsForTheFreeze(helper, flash);
        helper.succeed();
    }

    /**
     * The Zone begins when the picture moves again. The next Black Flash is ready in it after a rest, with no blow between, and adds to it instead
     * of opening a new one.
     */
    @GameTest(template = "empty")
    public static void aBlackFlashOpensTheZoneAndTheNextLengthensIt(GameTestHelper helper) {
        ServerPlayerPatch patch = master(helper, "sorcery_test_flash_zone", FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        ZoneTuning tuning = SorceryConfig.FLASH.zoneTuning();
        fills(player);
        Mob first = DropkickChaseGameTests.husk(helper, AHEAD);
        strikes(patch, SpecialMove.LIVER_BLOW, first);
        first.discard();
        boolean waits = !Zone.isIn(player);
        for (int tick = 0; tick < Math.round(BlackFlash.freezeSeconds() * 20.0F); tick++) {
            Zone.tick(player);
        }
        float opened = SorceryPlayers.get(player).getZoneTicksLeft() / 20.0F;

        player.setPos(SpecialMoveGameTests.RUNWAY);
        player.setYRot(0.0F);
        patch.setModelYRot(0.0F, false);
        SpecialCooldowns.clear(player);
        int rest = Math.round(SorceryConfig.FLASH.gaugeTuning().zoneRestSeconds() * 20.0F);
        for (int tick = 0; tick < rest - 1; tick++) {
            FlashGauge.tick(player);
        }
        boolean restsStill = !FlashGauge.isLockedBeforeThisBlow(player);
        FlashGauge.tick(player);
        long until = FlashGauge.view(player).lockedUntil() - player.level().getGameTime();
        Mob second = DropkickChaseGameTests.husk(helper, AHEAD);
        strikes(patch, SpecialMove.LIVER_BLOW, second);
        second.discard();
        float longer = SorceryPlayers.get(player).getZoneTicksLeft() / 20.0F;
        int flashes = Zone.flashes(player);
        leave(helper, patch);
        helper.assertTrue(waits && Math.abs(opened - tuning.shortSeconds()) < 0.1F, "waited: " + waits + ", then it had " + opened + " s");
        helper.assertTrue(flashes == 2 && Math.abs(longer - opened - tuning.shortSeconds() * tuning.nextShare()) < 0.1F,
            "after Black Flash " + flashes + " it had " + longer + " s, before " + opened);
        helper.assertTrue(restsStill && Math.abs(until / 20.0F - opened) < 0.1F, "rested to the end: " + restsStill + ", and ready for " + until / 20.0F + " s of " + opened);
        helper.succeed();
    }

    /** What comes of it when a move that throws far lands as a Black Flash on this enemy. */
    private static Seen enderAt(GameTestHelper helper, String name, Consumer<Mob> is) {
        ServerPlayerPatch patch = master(helper, name, FightingStyle.STEP_IN);
        fills(patch.getOriginal());
        Mob enemy = DropkickChaseGameTests.husk(helper, AHEAD);
        is.accept(enemy);
        Seen seen = strikes(patch, SpecialMove.FINAL_BLOW, enemy);
        enemy.discard();
        leave(helper, patch);
        return seen;
    }

    /** Whom an ender cannot throw is told to the clients too: the energy goes through a body that nothing moves, and stays in a heavy one, which slides. */
    @GameTest(template = "empty")
    public static void theBlackFlashOfAnEnderAtOneWhoStays(GameTestHelper helper) {
        Set<FxMoment> atTheDummy = enderAt(helper, "sorcery_test_flash_stays", dummy -> dummy.setNoAi(true)).drawn();
        Set<FxMoment> atADyingDummy = enderAt(helper, "sorcery_test_flash_mortal", dummy -> {
            dummy.setNoAi(true);
            dummy.setHealth(1.0F);
        }).drawn();
        Seen heavy = enderAt(helper, "sorcery_test_flash_heavy", golem -> golem.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0));
        Set<FxMoment> atTheGolem = heavy.drawn();
        helper.assertTrue(atTheDummy.contains(FxMoment.FLASH_GOES_THROUGH) && !atTheDummy.contains(FxMoment.FLASH_THROWS), "at a body that nothing moves: " + atTheDummy);
        helper.assertTrue(atADyingDummy.contains(FxMoment.FLASH_GOES_THROUGH) && !atADyingDummy.contains(FxMoment.FLASH_THROWS), "at one that dies of it: " + atADyingDummy);
        helper.assertTrue(atTheGolem.contains(FxMoment.FLASH_STAYS_IN) && !atTheGolem.contains(FxMoment.FLASH_THROWS), "at a heavy one: " + atTheGolem);
        helper.assertTrue(heavy.movesAfter() > 0, "a heavy one does not slide: " + heavy);
        helper.succeed();
    }

    /** A move out of the middle of a series keeps him on his feet and near, and nothing comes without a key. */
    @GameTest(template = "empty")
    public static void theBlackFlashOfAnExtenderKeepsHimOnHisFeet(GameTestHelper helper) {
        Seen flash = both(helper, "sorcery_test_flash_extender", FightingStyle.STEP_IN, SpecialMove.LIVER_BLOW)[1];
        helper.assertTrue(!flash.fell() && flash.marked() && !flash.nextBlow() && flash.drawn().contains(FxMoment.FLASH_MARKS), flash.toString());
        waitsForTheFreeze(helper, flash);
        helper.succeed();
    }

    /** A move that opens a fight leaves him where he stands, and the series begins by itself. */
    @GameTest(template = "empty")
    public static void afterTheBlackFlashOfAStarterTheSeriesBeginsByItself(GameTestHelper helper) {
        Seen[] seen = both(helper, "sorcery_test_flash_starter", FightingStyle.DIVERGENT, SpecialMove.FLYING_KICK);
        helper.assertTrue(!seen[1].fell() && seen[1].marked() && seen[1].nextBlow() && seen[1].drawn().contains(FxMoment.FLASH_BREAKS_GROUND), seen[1].toString());
        helper.assertTrue(!seen[0].nextBlow(), "without a Black Flash the series began by itself too");
        helper.succeed();
    }

    /** Behind the dropkick comes the run and the blow from above, though no block has broken. */
    @GameTest(template = "empty")
    public static void afterTheBlackFlashOfTheDropkickHeRunsAfterHim(GameTestHelper helper) {
        ServerPlayerPatch patch = master(helper, "sorcery_test_flash_dropkick", FightingStyle.BRACED);
        fills(patch.getOriginal());
        Mob husk = DropkickChaseGameTests.husk(helper, AHEAD);
        boolean[] ran = {false};
        boolean[] fell = {false};
        SpecialMoveGameTests.play(patch, SpecialMove.DROPKICK, time -> {
            boolean runs = SpecialMoveGameTests.plays(patch, SorcerySpecials.DROPKICK_CHASE);
            fell[0] |= !ran[0] && !runs && Stuns.isKnockedDown(husk);
            ran[0] |= runs;
        });
        float gauge = SorceryPlayers.get(patch.getOriginal()).getFlow();
        husk.discard();
        leave(helper, patch);
        helper.assertTrue(ran[0] && !fell[0] && gauge < 0.5F, "ran: " + ran[0] + ", fell before: " + fell[0] + ", gauge " + gauge);
        helper.succeed();
    }

    /** After an extender the attack key takes him to the enemy, who has gone out of reach of an ordinary hit. A second press is one again. */
    @GameTest(template = "empty")
    public static void theAttackKeyGoesAfterHim(GameTestHelper helper) {
        ServerPlayerPatch patch = master(helper, "sorcery_test_flash_press", FightingStyle.STEP_IN);
        fills(patch.getOriginal());
        Mob husk = DropkickChaseGameTests.husk(helper, AHEAD);
        SkillContainer punches = patch.getSkill(SkillSlots.COMBO_ATTACKS);
        strikes(patch, SpecialMove.LIVER_BLOW, husk);
        patch.getOriginal().setPos(SpecialMoveGameTests.RUNWAY);
        patch.getOriginal().setYRot(0.0F);
        patch.getOriginal().setOnGround(true);
        husk.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, 3.5));
        punches.requestCasting(patch, new CompoundTag());
        boolean goes = SpecialMoveGameTests.plays(patch, SorceryStyleHits.of(FightingStyle.STEP_IN).sprint());
        husk.discard();
        leave(helper, patch);
        helper.assertTrue(goes, "the attack key did not take him to the enemy");
        helper.succeed();
    }

    /**
     * What the look ahead of one special has come to.
     *
     * @param seen   whom it saw was this enemy
     * @param before ticks from then until the enemy was hit; -1 = he was not
     * @param held   his feet stood between the two
     * @param free   and stand no longer now
     */
    private record Looked(boolean seen, int before, boolean held, boolean free) {}

    private static Looked looks(ServerPlayerPatch patch, SpecialMove move, Mob enemy) {
        ServerPlayer player = patch.getOriginal();
        player.setPos(SpecialMoveGameTests.RUNWAY);
        player.setYRot(0.0F);
        patch.setModelYRot(0.0F, false);
        SpecialCooldowns.clear(player);
        fills(player);
        // He has just been put there, and the game has not let him find the floor yet.
        enemy.setOnGround(true);
        float[] health = {enemy.getHealth()};
        int[] ticks = {-1, -1};
        boolean[] held = {false};
        SpecialMoveGameTests.play(patch, move, time -> {
            ticks[0] += ticks[0] >= 0 || FlashCheck.seenBy(player).filter(seen -> seen == enemy).isPresent() ? 1 : 0;
            // The blows that only lead up to this one hurt him earlier.
            health[0] = ticks[0] <= 0 ? enemy.getHealth() : health[0];
            ticks[1] = ticks[1] < 0 && enemy.getHealth() < health[0] ? ticks[0] : ticks[1];
            held[0] |= FlashCheck.holdsTheFeetOf(enemy) && enemy.getAttribute(Attributes.JUMP_STRENGTH).getValue() == 0.0;
        });
        return new Looked(ticks[0] >= 0, ticks[1], held[0], !FlashCheck.holdsTheFeetOf(enemy) && enemy.getAttribute(Attributes.JUMP_STRENGTH).getValue() > 0.0);
    }

    /** Just before the blow the game sees whoever stands in front of him, with every delivering move that comes from a key alone. Outside the Zone nothing holds the enemy. */
    @GameTest(template = "empty")
    public static void whoeverStandsInFrontIsSeenBeforeTheBlow(GameTestHelper helper) {
        Map<FightingStyle, List<SpecialMove>> moves = Map.of(
            FightingStyle.DIVERGENT, List.of(SpecialMove.RETURN_BLOW, SpecialMove.FLYING_KICK),
            FightingStyle.STEP_IN, List.of(SpecialMove.LIVER_BLOW, SpecialMove.FINAL_BLOW),
            FightingStyle.BRACED, List.of(SpecialMove.HAMMER, SpecialMove.DROPKICK),
            FightingStyle.FOLDING, List.of(SpecialMove.CHASE_HEADBUTT, SpecialMove.CHASE_ROUND));
        List<String> wrong = new ArrayList<>();
        moves.forEach((style, his) -> {
            for (SpecialMove move : his) {
                ServerPlayerPatch patch = master(helper, "sorcery_test_flash_look", style);
                // No clip moves a stand-in, so whom he would go round stands behind him.
                Mob husk = DropkickChaseGameTests.husk(helper, move == SpecialMove.CHASE_ROUND ? -AHEAD : AHEAD);
                Looked looked = looks(patch, move, husk);
                husk.discard();
                leave(helper, patch);
                if (!looked.seen() || looked.held() || looked.before() < 3 || looked.before() > 11) {
                    wrong.add(move + ": " + looked);
                }
            }
        });
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** In the Zone his feet stand until the blow has landed. A golem gives way to nobody, and with the switch off he is seen and not held. */
    @GameTest(template = "empty")
    public static void inTheZoneTheFeetOfTheEnemyStandUntilTheBlow(GameTestHelper helper) {
        List<Looked> looked = new ArrayList<>();
        for (boolean on : new boolean[] {true, false}) {
            ServerPlayerPatch patch = master(helper, "sorcery_test_flash_feet", FightingStyle.STEP_IN);
            entersTheZone(patch.getOriginal());
            if (!on) {
                TestSwitch.FLASH_CHECK.flip(patch.getOriginal());
            }
            Mob husk = DropkickChaseGameTests.husk(helper, AHEAD);
            looked.add(looks(patch, SpecialMove.LIVER_BLOW, husk));
            husk.discard();
            if (!on) {
                TestSwitch.FLASH_CHECK.flip(patch.getOriginal());
            }
            leave(helper, patch);
        }
        ServerPlayerPatch patch = master(helper, "sorcery_test_flash_feet", FightingStyle.STEP_IN);
        entersTheZone(patch.getOriginal());
        Mob golem = SpecialMoveGameTests.put(helper, EntityType.IRON_GOLEM, 0.0);
        golem.setNoAi(true);
        golem.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, AHEAD + 0.4));
        Looked big = looks(patch, SpecialMove.FINAL_BLOW, golem);
        golem.discard();
        leave(helper, patch);
        Looked zombie = looked.getFirst();
        helper.assertTrue(zombie.seen() && zombie.held() && zombie.free() && zombie.before() > 0, "in the Zone: " + zombie);
        helper.assertTrue(looked.getLast().seen() && !looked.getLast().held(), "with the switch off: " + looked.getLast());
        helper.assertTrue(big.seen() && !big.held(), "a golem: " + big);
        helper.succeed();
    }

    private static void entersTheZone(ServerPlayer player) {
        Zone.flashLanded(player, Optional.of(FlashMove.FINAL_BLOW), 0.0F);
        for (int tick = 0; tick < 5 && !Zone.isIn(player); tick++) {
            Zone.tick(player);
        }
    }

    /** With nobody in reach nothing is seen, the special misses, and the gauge is still full. */
    @GameTest(template = "empty")
    public static void withNobodyThereItIsAMissAndTheGaugeStaysFull(GameTestHelper helper) {
        ServerPlayerPatch patch = master(helper, "sorcery_test_flash_nobody", FightingStyle.STEP_IN);
        Mob far = DropkickChaseGameTests.husk(helper, 8.0);
        Looked looked = looks(patch, SpecialMove.FINAL_BLOW, far);
        boolean anybody = FlashCheck.seenBy(patch.getOriginal()).isPresent();
        float gauge = SorceryPlayers.get(patch.getOriginal()).getFlow();
        far.discard();
        leave(helper, patch);
        helper.assertTrue(!looked.seen() && !anybody && looked.before() < 0 && gauge >= 1.0F, looked + ", anybody: " + anybody + ", gauge " + gauge);
        helper.succeed();
    }

    /** While the picture stands nothing else hurts the enemy, and afterwards everything does. */
    @GameTest(template = "empty")
    public static void nothingHurtsHimWhileThePictureStands(GameTestHelper helper) {
        Mob husk = DropkickChaseGameTests.husk(helper, AHEAD);
        husk.setData(SorceryAttachments.FLASH_HOLD, FlashHold.begins(husk, 0.8F));
        boolean held = !husk.hurt(husk.damageSources().generic(), 5.0F) && husk.getHealth() == husk.getMaxHealth();
        husk.setData(SorceryAttachments.FLASH_HOLD, FlashHold.begins(husk, 0.8F).isOverAt(husk.level().getGameTime()));
        boolean free = husk.hurt(husk.damageSources().generic(), 5.0F);
        husk.discard();
        helper.assertTrue(held && free, "held: " + held + ", free afterwards: " + free);
        helper.succeed();
    }

    /**
     * As long as the picture stands he can do nothing after a special: not walk, jump, dodge, strike or block. Then he is free as soon as after any other hit.
     * Also when this side hears of it only after the attack, as a client can: then the wait begins there.
     */
    @GameTest(template = "empty")
    public static void theFighterIsHeldForTheWholePicture(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.LIVER_BLOW, SpecialMove.FINAL_BLOW)) {
            for (boolean late : new boolean[] {false, true}) {
                ServerPlayerPatch patch = master(helper, "sorcery_test_flash_held", FightingStyle.STEP_IN);
                ServerPlayer player = patch.getOriginal();
                fills(player);
                Mob husk = DropkickChaseGameTests.husk(helper, AHEAD);
                SpecialAnimation clip = (SpecialAnimation) SpecialClips.firstOf(move).get();
                float closes = clip.phases[clip.phases.length - 1].contact;
                FlashImpact[] heard = {null};
                // Ticks since the attack was over, the first one in which something is allowed, ticks of the endlag without the picture.
                int[] seen = {0, 0};
                SpecialMoveGameTests.play(patch, move, time -> {
                    FlashImpact there = player.getData(SorceryAttachments.SPECIAL_FLASH_IMPACT);
                    if (!there.isThere() || !SpecialMoveGameTests.plays(patch, SpecialClips.firstOf(move))) {
                        return;
                    }
                    if (late) {
                        heard[0] = heard[0] == null && time > closes + MISSES_THE_IMPACT ? new FlashImpact(there.seconds(), (float) time) : heard[0];
                        player.setData(SorceryAttachments.SPECIAL_FLASH_IMPACT, heard[0] == null ? FlashImpact.NONE : heard[0]);
                        if (heard[0] == null) {
                            // A client hears of the hit itself in the same packet. Until then its clip goes on as after a miss, without the wait of a heavy blow.
                            player.setData(SorceryAttachments.SPECIAL_OUTCOME, BlowOutcome.MISSED);
                        }
                    }
                    if (time < closes) {
                        return;
                    }
                    seen[0]++;
                    EntityState state = patch.getEntityState();
                    if (seen[1] == 0 && (!state.movementLocked() || state.canUseSkill() || state.canBasicAttack())) {
                        seen[1] = seen[0];
                    }
                });
                int picture = Math.round(BlackFlash.freezeSeconds() * 20.0F);
                int endlag = Math.round(clip.clock(patch).withImpact(0.0F).endlag() * 20.0F);
                husk.discard();
                leave(helper, patch);
                // From the touch to the end of the attack the picture stands already.
                int attack = Math.round((closes - clip.phases[clip.phases.length - 1].preDelay) * 20.0F) + 2;
                if (seen[1] < picture - attack || seen[1] > picture + endlag + 4) {
                    wrong.add(move + (late ? ", heard late" : "") + ": free after " + seen[1] + " ticks, the picture has " + picture + " and the endlag " + endlag);
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Seconds in the clip after the attack: more than the wait takes of it. */
    private static final float MISSES_THE_IMPACT = 0.035F;

    /** Ticks that a second impact has left when the picture begins. */
    private static final int LEFT = 10;

    /**
     * The second impact of a blow from before does not fall into the picture of a Black Flash. Its clock stands as long as the picture does; then it
     * comes after the time it had left.
     */
    @GameTest(template = "empty")
    public static void theSecondImpactOfABlowFromBeforeWaitsForThePicture(GameTestHelper helper) {
        ServerPlayerPatch patch = master(helper, "sorcery_test_flash_impact", FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        fills(player);
        Mob husk = DropkickChaseGameTests.husk(helper, AHEAD);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        husk.setHealth(200.0F);
        ServerLevelData clock = (ServerLevelData) helper.getLevel().getLevelData();
        long began = clock.getGameTime();
        // What the world does in one tick: ticks in which the picture held him, ticks since then, impacts in the picture, tick of the impact after it.
        int[] seen = {0, 0, 0, 0};
        Runnable tick = () -> {
            boolean stands = FlashHold.isHeld(husk);
            if (stands && seen[0] == 0) {
                // As if a punch with energy had landed a moment before the special: its impact would come in the middle of the picture.
                DivergentFist.follows(player, husk, 0.5F, LEFT);
                player.setData(SorceryAttachments.LAST_IMPACT, Optional.empty());
            }
            seen[0] += stands ? 1 : 0;
            seen[1] += !stands && seen[0] > 0 ? 1 : 0;
            if (DivergentFist.tickWaiting(player, clock.getGameTime()) > 0) {
                seen[2] += stands ? 1 : 0;
                seen[3] = seen[1];
            }
            clock.setGameTime(clock.getGameTime() + 1L);
        };
        SpecialMoveGameTests.play(patch, SpecialMove.LIVER_BLOW, time -> tick.run());
        // The clip of the special can be over before the picture is.
        for (int more = 0; more < 100 && DivergentFist.waiting(player) > 0; more++) {
            tick.run();
        }
        DivergentFist.Impact impact = player.getData(SorceryAttachments.LAST_IMPACT).map(DivergentFist.LastImpact::impact).orElse(null);
        clock.setGameTime(began);
        husk.discard();
        leave(helper, patch);
        helper.assertTrue(seen[0] > LEFT, "the picture held him for " + seen[0] + " ticks");
        helper.assertTrue(seen[2] == 0 && Math.abs(seen[3] - LEFT) <= 1 && impact != null && impact.landed() && impact.damage() > 0.0F,
            "impacts in the picture: " + seen[2] + ", then one " + seen[3] + " ticks after it, and " + LEFT + " were left: " + impact);
        helper.succeed();
    }

    /** When the gauge locks, a delivering move that still rests is ready, and one that is none goes on waiting. */
    @GameTest(template = "empty")
    public static void aFullGaugeEndsTheRestOfTheMovesThatDeliverIt(GameTestHelper helper) {
        ServerPlayerPatch patch = master(helper, "sorcery_test_flash_rest", FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        SpecialCooldowns.begins(player, SpecialMove.LIVER_BLOW);
        SpecialCooldowns.begins(player, SpecialMove.KNEE_UP);
        boolean rested = !SpecialCooldowns.isReady(player, SpecialMove.LIVER_BLOW) && !SpecialCooldowns.isReady(player, SpecialMove.KNEE_UP);
        fills(player);
        boolean ready = SpecialCooldowns.isReady(player, SpecialMove.LIVER_BLOW);
        boolean other = SpecialCooldowns.isReady(player, SpecialMove.KNEE_UP);
        leave(helper, patch);
        helper.assertTrue(rested && ready && !other && SorceryConfig.FLASH.lockFreesDeliveringMoves.get(),
            "rested before: " + rested + ", Liver Blow ready: " + ready + ", the knee ready: " + other);
        helper.succeed();
    }

    /** With the switch of the test menu off the gauge is empty and stays so, and nothing is a Black Flash. */
    @GameTest(template = "empty")
    public static void switchedOffNothingIsABlackFlash(GameTestHelper helper) {
        ServerPlayerPatch patch = master(helper, "sorcery_test_flash_off", FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        fills(player);
        TestSwitch.BLACK_FLASH.flip(player);
        float emptied = SorceryPlayers.get(player).getFlow();
        SorceryPlayers.get(player).setFlow(1.0F);
        Mob husk = DropkickChaseGameTests.husk(helper, AHEAD);
        Seen seen = strikes(patch, SpecialMove.LIVER_BLOW, husk);
        TestSwitch.BLACK_FLASH.flip(player);
        boolean back = FlashGauge.counts(player);
        husk.discard();
        leave(helper, patch);
        helper.assertTrue(emptied == 0.0F && !seen.marked() && back, "emptied to " + emptied + ", " + seen + ", back on: " + back);
        helper.succeed();
    }
}
