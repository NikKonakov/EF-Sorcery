package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.Untouchable;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Arrow;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.StunType;

/**
 * GameTests of the second part of a special, in which nothing gets at him ({@code combat/special/Untouchable}). The slide's kick
 * has its own in {@link SlideGameTests}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class UntouchableGameTests {

    private UntouchableGameTests() {
    }

    /**
     * @param needs blows that have to land before it may begin; 0 = it begins with another clip, or when a block is over
     * @param blows all it has
     * @param from  seconds in the clip before which it may not begin
     * @param heavy its last blow has weight: nothing hurts him either while its picture stands ({@code combat/special/Protection})
     */
    private record Case(FightingStyle style, SpecialMove move, int needs, int blows, double from, boolean heavy) {}

    private static final List<Case> CASES = List.of(new Case(FightingStyle.DIVERGENT, SpecialMove.RETURN_BLOW, 0, 3, 0.5, false),
        new Case(FightingStyle.STEP_IN, SpecialMove.COUNTER_BARRAGE, 0, 19, 0.0, true), new Case(FightingStyle.BRACED, SpecialMove.BRACE_ANSWER, 0, 1, 0.0, false),
        new Case(FightingStyle.FOLDING, SpecialMove.CHASE_STORM, 1, 8, 0.0, false), new Case(FightingStyle.FOLDING, SpecialMove.CHASE_TOP, 1, 6, 0.0, true));

    /** Ticks the picture of a blow with weight stands at most, with room for the rest of its window. */
    static final int PICTURE_AT_MOST = 14;

    /** Do these ticks follow one another without a gap? */
    static boolean inARow(List<Integer> ticks) {
        return ticks.isEmpty() || ticks.getLast() - ticks.getFirst() == ticks.size() - 1;
    }

    /** Would this take his health now? A stand-in cannot be hurt for real, but what is asked before the damage is asked all the same. */
    private static boolean hurts(ServerPlayerPatch patch, DamageSource source) {
        return patch.tryHurt(source, 1.0F).resultType.dealtDamage();
    }

    /** What one play of a move has shown, in ticks. */
    private record Seen(List<Integer> safe, List<Integer> firm, List<Integer> otherwise, int began, int lastBlow, int blows) {}

    private static Seen play(GameTestHelper helper, Case tried, boolean somebodyThere) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_untouchable", tried.style());
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        player.getAbilities().invulnerable = false;
        Mob enemy = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, somebodyThere ? 1.2 : -6.0);
        enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        enemy.setHealth(200.0F);
        List<Integer> safe = new ArrayList<>();
        List<Integer> firm = new ArrayList<>();
        List<Integer> notEvenAFall = new ArrayList<>();
        int[] tick = {0};
        int[] began = {-1};
        int[] blows = {0};
        int[] lastBlow = {-1};
        float[] health = {200.0F};
        boolean[] struck = {false};
        boolean waitsForABlow = tried.move() == SpecialMove.COUNTER_BARRAGE || tried.move() == SpecialMove.BRACE_ANSWER;
        SpecialMoveGameTests.play(patch, tried.move(), time -> {
            if (enemy.getHealth() < health[0]) {
                health[0] = enemy.getHealth();
                blows[0]++;
                lastBlow[0] = blows[0] == tried.blows() ? tick[0] : lastBlow[0];
            }
            if (somebodyThere && waitsForABlow && !struck[0] && time >= 0.6) {
                struck[0] = true;
                patch.tryHurt(enemy.damageSources().mobAttack(enemy), 1.0F);
            }
            boolean answers = SpecialMoveGameTests.plays(patch, SorcerySpecials.COUNTER_ANSWER) || SpecialMoveGameTests.plays(patch, SorcerySpecials.BRACE_ANSWER_STRIKE);
            if (began[0] < 0 && blows[0] >= tried.needs() && (waitsForABlow ? answers : time >= tried.from()) && SpecialMoves.isUnderWay(player)) {
                began[0] = tick[0];
            }
            if (!hurts(patch, player.damageSources().generic())) {
                safe.add(tick[0]);
                if (!hurts(patch, player.damageSources().fall()) || !hurts(patch, player.damageSources().fellOutOfWorld()) || !hurts(patch, player.damageSources().genericKill())) {
                    notEvenAFall.add(tick[0]);
                }
            }
            if (!SpecialMoveGameTests.stunsHim(patch)) {
                firm.add(tick[0]);
            }
            tick[0]++;
        });
        enemy.discard();
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        SorceryPlayers.get(player).reset();
        return new Seen(safe, firm, notEvenAFall, began[0], lastBlow[0], blows[0]);
    }

    /**
     * From the beginning of the second part to its last blow nothing hurts or stuns him, and not one tick before it. After a last blow with
     * weight that goes on while its picture stands, and after every other one he can be hurt at once. Nobody breaks him off from the
     * beginning of his attack until he is free again, but in the wind-up anybody does. A fall and the void still count.
     */
    @GameTest(template = "empty")
    public static void inTheSecondPartNothingGetsAtHim(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Case tried : CASES) {
            Seen seen = play(helper, tried, true);
            List<Integer> meant = new ArrayList<>();
            for (int tick = seen.began(); tick < seen.lastBlow(); tick++) {
                meant.add(tick);
            }
            List<Integer> safe = seen.safe();
            int picture = safe.size() - meant.size();
            boolean safeAsMeant = !meant.isEmpty() && safe.size() >= meant.size() && safe.subList(0, meant.size()).equals(meant) && inARow(safe)
                && (tried.heavy() ? picture >= 1 && picture <= PICTURE_AT_MOST : picture == 0);
            // He stands through all of it and on until he is free, and the first picture of every move is wind-up.
            boolean stands = seen.firm().containsAll(safe) && !seen.firm().contains(0) && seen.firm().getLast() < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE - 1;
            if (seen.blows() != tried.blows() || !safeAsMeant || !stands || !seen.otherwise().isEmpty()) {
                wrong.add(tried.move() + ": " + seen);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The author on the Trickster's special out of standing: a slime did not break it off, and he was hurt while he turned. In the wind-up
     * the blow of a zombie ends it. A slime's touch costs him health and never stuns anybody, so it ends nothing. From the first kick that has
     * landed until the last one has, and as long as that picture stands, neither another enemy nor a slime nor an arrow takes any health; also when
     * whoever was kicked has died of something else meanwhile. A kick that a guard has stopped has not landed: whoever meets nothing but guards can be hurt to the end.
     */
    @GameTest(template = "empty")
    public static void theSpinningTopIsOpenUntilItsFirstKickLands(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_open_top", FightingStyle.FOLDING);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        player.getAbilities().invulnerable = false;
        Mob other = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, -6.0);
        Mob slime = SpecialMoveGameTests.put(helper, EntityType.SLIME, -7.0);
        Mob archer = SpecialMoveGameTests.put(helper, EntityType.SKELETON, -8.0);
        Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
        List<DamageSource> blows = List.of(player.damageSources().mobAttack(other), player.damageSources().mobAttack(slime), player.damageSources().arrow(arrow, archer));

        for (boolean stuns : new boolean[] {true, false}) {
            int[] tick = {0};
            boolean[] hurt = {false};
            boolean[] goesOn = {true};
            SpecialMoveGameTests.play(patch, SpecialMove.CHASE_TOP, time -> {
                if (tick[0]++ == 5) {
                    hurt[0] = hurts(patch, blows.get(stuns ? 0 : 1));
                    // What Epic Fight does after a blow of its own. The touch of a slime is the game's plain damage, and it stuns nobody.
                    if (stuns) {
                        patch.applyStun(StunType.SHORT, 0.5F);
                    }
                    goesOn[0] = SpecialMoveGameTests.plays(patch, SorcerySpecials.CHASE_TOP);
                }
            });
            if (!hurt[0] || goesOn[0] == stuns) {
                wrong.add("struck in the wind-up by " + (stuns ? "a zombie" : "a slime") + ": hurt " + hurt[0] + ", goes on " + goesOn[0]);
            }
        }

        for (Kicked kicked : Kicked.values()) {
            Mob enemy = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
            enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            enemy.setHealth(200.0F);
            if (kicked == Kicked.BLOCKS) {
                SpecialMoveGameTests.blocksEverything(enemy);
            }
            int[] tick = {0};
            int[] landed = {-1};
            List<Integer> open = new ArrayList<>();
            List<Integer> safe = new ArrayList<>();
            SpecialMoveGameTests.play(patch, SpecialMove.CHASE_TOP, time -> {
                if (landed[0] < 0 && enemy.getHealth() < 200.0F) {
                    landed[0] = tick[0];
                    if (kicked == Kicked.DIES_MEANWHILE) {
                        enemy.kill();
                    }
                }
                if (SpecialMoveGameTests.plays(patch, SorcerySpecials.CHASE_TOP)) {
                    long takes = blows.stream().filter(blow -> hurts(patch, blow)).count();
                    if (takes == 0) {
                        safe.add(tick[0]);
                    } else {
                        open.add(tick[0]);
                    }
                    if (takes != 0 && takes != blows.size()) {
                        wrong.add(kicked + ", tick " + tick[0] + ": only " + takes + " of three blows hurt him");
                    }
                }
                tick[0]++;
            });
            enemy.discard();
            // This one stops the last kick too, which would go through a real guard.
            boolean asMeant = kicked == Kicked.BLOCKS ? landed[0] < 0 && safe.isEmpty()
                : landed[0] >= 0 && safe.size() >= 10 && safe.getFirst() == landed[0] && inARow(safe);
            if (!asMeant || open.isEmpty() || open.getFirst() != 0) {
                wrong.add(kicked + ": the first kick lands in tick " + landed[0] + ", nothing hurts him in " + safe + ", and something does in " + open);
            }
        }
        List.of(other, slime, archer).forEach(Mob::discard);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** What becomes of the enemy under the spinning top. */
    private enum Kicked { LIVES, DIES_MEANWHILE, BLOCKS }

    /**
     * With nobody there is no second part: whoever strikes him hurts him all the time. Only while the blow itself is under way nobody
     * breaks him off, and when it has gone past he is open again.
     */
    @GameTest(template = "empty")
    public static void withNobodyThereHeCanAlwaysBeHurt(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Case tried : CASES) {
            Seen seen = play(helper, tried, false);
            List<Integer> firm = seen.firm();
            // The two stances are waited out: no blow, so no attack. The longest attack of the others, the storm of kicks, lasts a second and a half.
            boolean onlyInTheAttack = tried.move() == SpecialMove.COUNTER_BARRAGE || tried.move() == SpecialMove.BRACE_ANSWER ? firm.isEmpty()
                : !firm.isEmpty() && !firm.contains(0) && inARow(firm) && firm.size() <= 40;
            if (!seen.safe().isEmpty() || !onlyInTheAttack) {
                wrong.add(tried.move() + ": " + seen);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The whole table: which clip has a second part, and that no other has one. */
    @GameTest(template = "empty")
    public static void onlyTheClipsWithASecondPartHaveOne(GameTestHelper helper) {
        Map<AnimationAccessor<SpecialAnimation>, Untouchable> table = new LinkedHashMap<>();
        table.put(SorcerySpecials.RETURN_BLOW, Untouchable.withSomebodyThereFrom(0.5F));
        table.put(SorcerySpecials.RETURN_BLOW_AFTER_THE_CATCH, Untouchable.withSomebodyThereFrom(0.0F));
        table.put(SorcerySpecials.SLIDE_KICK, Untouchable.ALL_OF_IT);
        table.put(SorcerySpecials.COUNTER_ANSWER, Untouchable.ALL_OF_IT);
        table.put(SorcerySpecials.COUNTER_LUNGE, Untouchable.ALL_OF_IT);
        table.put(SorcerySpecials.COUNTER_BEHIND_HOOK, Untouchable.ALL_OF_IT);
        table.put(SorcerySpecials.BRACE_ANSWER_STRIKE, Untouchable.ALL_OF_IT);
        table.put(SorcerySpecials.DROPKICK_CHASE, Untouchable.ALL_OF_IT);
        table.put(SorcerySpecials.GROUND_WAVE, Untouchable.ALL_OF_IT);
        table.put(SorcerySpecials.CHASE_RUSH, Untouchable.ALL_OF_IT);
        table.put(SorcerySpecials.ELBOW_STOMP, Untouchable.UNTIL_THE_NEXT_CLIP);
        table.put(SorcerySpecials.ELBOW_DROP, Untouchable.WHEN_THE_PART_BEFORE_HIT);
        table.put(SorcerySpecials.ELBOW_DROP_SHORT, Untouchable.WHEN_THE_PART_BEFORE_HIT);
        table.put(SorcerySpecials.ELBOW_DROP_TURNED, Untouchable.WHEN_THE_PART_BEFORE_HIT);
        table.put(SorcerySpecials.CHASE_STORM, Untouchable.AFTER_ITS_FIRST_BLOW);
        table.put(SorcerySpecials.CHASE_STORM_HOP, Untouchable.AFTER_ITS_FIRST_BLOW);
        table.put(SorcerySpecials.CHASE_TOP, Untouchable.AFTER_ITS_FIRST_BLOW);
        List<String> wrong = new ArrayList<>();
        for (AnimationAccessor<SpecialAnimation> clip : SpecialMoveGameTests.everySpecialClip()) {
            Untouchable has = clip.get().untouchable();
            Untouchable meant = table.remove(clip);
            if (has == null ? meant != null : !has.equals(meant)) {
                wrong.add(clip.registryName() + " has " + has + " and should have " + meant);
            }
            // A clip with several blows for one enemy has a second part. The next one that is added is asked for here.
            // The top that travels goes through a crowd, and what hits him there hurts him. The three blows after the knee took the place of
            // a protection (question 392): nothing breaks them off, but everything hurts him.
            if (clip.get().phases.length > 1 && has == null && clip != SorcerySpecials.CHASE_TOP_TRAVELS && clip != SorcerySpecials.KNEE_BLOWS) {
                wrong.add(clip.registryName() + " has " + clip.get().phases.length + " blows and no second part");
            }
        }
        table.forEach((clip, meant) -> wrong.add(clip.registryName() + " was not looked at"));
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
