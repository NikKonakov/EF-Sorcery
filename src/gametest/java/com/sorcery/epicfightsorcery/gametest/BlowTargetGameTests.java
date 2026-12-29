package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.FIELD;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.play;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.put;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** GameTests of the one place that says whom a blow or a skill may meet ({@code combat/rules/BlowTargets}), with real bodies, and of specials that ask there. */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BlowTargetGameTests {
    private BlowTargetGameTests() {}

    /** An enemy or a rival; somebody a blow may hit and none looks for; and whom nothing of his ever touches. */
    private enum Answer { ENEMY, RIVAL, BYSTANDER, SPARED }

    private static Answer answer(ServerPlayer player, LivingEntity other) {
        return BlowTargets.isEnemy(player, other) ? Answer.ENEMY : BlowTargets.isMeant(player, other) ? Answer.RIVAL
            : BlowTargets.mayHurt(player, other) ? Answer.BYSTANDER : Answer.SPARED;
    }

    private static void expect(Answer right, ServerPlayer player, LivingEntity other, String what, List<String> wrong) {
        Answer found = answer(player, other);
        if (found != right) {
            wrong.add(what + " is " + found + " and should be " + right);
        }
    }

    /** One of each kind the game has. Every training dummy is an enemy: the author tries his moves on them. */
    @GameTest(template = "empty")
    public static void eachBodyHasItsAnswer(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_targets", FightingStyle.DIVERGENT);
        List<String> wrong = new ArrayList<>();
        List<Mob> there = new ArrayList<>();
        for (TrainingDummy.Kind kind : TrainingDummy.Kind.values()) {
            for (boolean flies : new boolean[] {false, true}) {
                Mob dummy = TrainingDummy.spawn(helper.getLevel(), FIELD.add(0.0, 0.0, 3.0), 0.0F, kind, flies);
                there.add(dummy);
                expect(Answer.ENEMY, player, dummy, "the dummy " + kind + (flies ? " that flies" : ""), wrong);
                if (!BlowTargets.isMeant(player, dummy) || !BlowTargets.mayHurt(player, dummy) || !BlowTargets.isWorthAChase(patchOf(helper, player), dummy)) {
                    wrong.add("not every question counts the dummy " + kind);
                }
            }
        }
        Mob husk = put(helper, EntityType.HUSK, 3.0);
        Mob villager = put(helper, EntityType.VILLAGER, 3.0);
        Mob cow = put(helper, EntityType.COW, 3.0);
        Mob enderman = put(helper, EntityType.ENDERMAN, 3.0);
        Wolf wolf = put(helper, EntityType.WOLF, 3.0);
        Wolf his = put(helper, EntityType.WOLF, 3.0);
        his.setOwnerUUID(player.getUUID());
        Horse horse = put(helper, EntityType.HORSE, 3.0);
        there.addAll(List.of(husk, villager, cow, enderman, wolf, his, horse));
        expect(Answer.ENEMY, player, husk, "a husk", wrong);
        expect(Answer.BYSTANDER, player, villager, "a villager", wrong);
        expect(Answer.BYSTANDER, player, cow, "a cow", wrong);
        expect(Answer.BYSTANDER, player, enderman, "a calm enderman", wrong);
        enderman.setTarget(player);
        expect(Answer.ENEMY, player, enderman, "an enderman who is after him", wrong);
        expect(Answer.BYSTANDER, player, wolf, "a wild wolf", wrong);
        wolf.setTarget(player);
        expect(Answer.ENEMY, player, wolf, "a wolf who attacks him", wrong);
        expect(Answer.SPARED, player, his, "his own wolf", wrong);
        expect(Answer.BYSTANDER, player, horse, "somebody's horse", wrong);
        horse.setOwnerUUID(player.getUUID());
        expect(Answer.SPARED, player, horse, "his own horse", wrong);
        Scoreboard board = helper.getLevel().getScoreboard();
        PlayerTeam team = board.addPlayerTeam("sorcery_targets");
        board.addPlayerToTeam(player.getScoreboardName(), team);
        board.addPlayerToTeam(husk.getScoreboardName(), team);
        expect(Answer.SPARED, player, husk, "a husk of his team", wrong);
        board.removePlayerTeam(team);
        there.forEach(Mob::discard);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Another player: only where players may fight, not in creative, and a team mate as the team says. Two real players: a stand-in may never hurt one. */
    @GameTest(template = "empty")
    public static void anotherPlayerIsMetWhereTheGameAllowsIt(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        ServerPlayer rival = TestPlayers.join(helper);
        MinecraftServer server = helper.getLevel().getServer();
        boolean before = server.isPvpAllowed();
        List<String> wrong = new ArrayList<>();
        server.setPvpAllowed(false);
        expect(Answer.SPARED, player, rival, "another player in peace", wrong);
        server.setPvpAllowed(true);
        expect(Answer.RIVAL, player, rival, "another player", wrong);
        rival.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
        expect(Answer.SPARED, player, rival, "a player in creative", wrong);
        rival.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        Scoreboard board = helper.getLevel().getScoreboard();
        PlayerTeam team = board.addPlayerTeam("sorcery_mates");
        board.addPlayerToTeam(player.getScoreboardName(), team);
        board.addPlayerToTeam(rival.getScoreboardName(), team);
        team.setAllowFriendlyFire(false);
        expect(Answer.SPARED, player, rival, "a team mate", wrong);
        team.setAllowFriendlyFire(true);
        expect(Answer.RIVAL, player, rival, "a mate of a team that lets its own fight", wrong);
        board.removePlayerTeam(team);
        server.setPvpAllowed(before);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * His own right in front of him: a wolf before a special that looks for whom it strikes, and a husk of his team before one that strikes with the limb.
     * Neither is touched. A wild wolf and any other husk there get the blow.
     */
    @GameTest(template = "empty")
    public static void aSpecialGoesPastHisOwn(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Scoreboard board = helper.getLevel().getScoreboard();
        for (boolean his : new boolean[] {false, true}) {
            ServerPlayer player = sorcerer(helper, "sorcery_his_own", FightingStyle.DIVERGENT);
            ServerPlayerPatch patch = patchOf(helper, player);
            Wolf wolf = put(helper, EntityType.WOLF, 1.2);
            wolf.setNoAi(true);
            if (his) {
                wolf.setOwnerUUID(player.getUUID());
            }
            isStruck(patch, SpecialMove.TWO_HAND_PUSH, wolf, !his, wrong);
            Mob husk = put(helper, EntityType.HUSK, 1.8);
            husk.setNoAi(true);
            PlayerTeam team = board.addPlayerTeam("sorcery_his_own");
            board.addPlayerToTeam(player.getScoreboardName(), team);
            if (his) {
                board.addPlayerToTeam(husk.getScoreboardName(), team);
            }
            isStruck(patch, SpecialMove.RETURN_BLOW, husk, !his, wrong);
            board.removePlayerTeam(team);
            SorceryPlayers.get(player).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void isStruck(ServerPlayerPatch patch, SpecialMove move, Mob mob, boolean should, List<String> wrong) {
        float health = mob.getHealth();
        play(patch, move, time -> { });
        if (mob.getHealth() < health != should) {
            wrong.add(move + ": " + mob.getName().getString() + (should ? " was not hurt" : " was hurt though he is his own"));
        }
        mob.discard();
    }

    /** The spinning top and the side sweep: a cow beside an enemy keeps its health, and alone it gets the blow. */
    @GameTest(template = "empty")
    public static void aBlowAllRoundLeavesACowBesideAnEnemyAlone(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.CHASE_TOP, SpecialMove.SIDE_SWEEP)) {
            for (boolean withAnEnemy : new boolean[] {true, false}) {
                boolean sweep = move == SpecialMove.SIDE_SWEEP;
                ServerPlayer player = sorcerer(helper, "sorcery_beside_a_cow", sweep ? FightingStyle.BRACED : FightingStyle.FOLDING);
                ServerPlayerPatch patch = patchOf(helper, player);
                Mob cow = put(helper, EntityType.COW, 1.3);
                cow.setNoAi(true);
                Mob husk = withAnEnemy ? put(helper, EntityType.HUSK, 0.9) : null;
                if (husk != null) {
                    // To the left of him, which is where the arm goes.
                    husk.setPos(FIELD.x + 1.2, FIELD.y, husk.getZ());
                    husk.setNoAi(true);
                }
                if (sweep) {
                    SpecialMoveGameTests.facesForTheSweep(patch, true);
                    SpecialMoves.start(patch, move, true);
                    for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
                        patch.preTick();
                        SpecialMoves.tick(patch);
                    }
                } else {
                    play(patch, move, time -> { });
                }
                boolean cowHurt = cow.getHealth() < cow.getMaxHealth();
                boolean huskHurt = husk != null && husk.getHealth() < husk.getMaxHealth();
                if (cowHurt == withAnEnemy || huskHurt != withAnEnemy) {
                    wrong.add(move + (withAnEnemy ? " beside an enemy" : " alone") + ": the cow is hurt " + cowHurt + ", the enemy " + huskHurt);
                }
                cow.discard();
                if (husk != null) {
                    husk.discard();
                }
                SorceryPlayers.get(player).reset();
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
