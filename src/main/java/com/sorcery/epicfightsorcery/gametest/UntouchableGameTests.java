package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.special.ChaseState;
import com.sorcery.epicfightsorcery.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.Untouchable;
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
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the second part of a special, in which nothing gets at him ({@code special/Untouchable}; the author, Dec 26). The slide's kick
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
     * @param heavy its last blow has weight: nothing hurts him either while its picture stands ({@code special/Protection})
     */
    private record Case(FightingStyle style, SpecialMove move, int needs, int blows, double from, boolean heavy) {}

    private static final List<Case> CASES = List.of(new Case(FightingStyle.DIVERGENT, SpecialMove.RETURN_BLOW, 0, 3, 0.5, false),
        new Case(FightingStyle.STEP_IN, SpecialMove.COUNTER_BARRAGE, 0, 19, 0.0, true), new Case(FightingStyle.BRACED, SpecialMove.BRACE_ANSWER, 0, 1, 0.0, false),
        new Case(FightingStyle.FOLDING, SpecialMove.CHASE_STORM, 1, 8, 0.0, false), new Case(FightingStyle.FOLDING, SpecialMove.CHASE_TOP, 1, 6, 0.0, true));

    /** Ticks the picture of a blow with weight stands at most, with room for the rest of its window. */
    private static final int PICTURE_AT_MOST = 14;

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
     * With nobody there is no second part: whoever strikes him hurts him all the time. Only while the blow itself is under way nobody
     * breaks him off, and when it has gone past he is open again.
     */
    @GameTest(template = "empty")
    public static void withNobodyThereHeCanAlwaysBeHurt(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Case tried : CASES) {
            Seen seen = play(helper, tried, false);
            List<Integer> firm = seen.firm();
            // The longest attack of these, the storm of kicks, lasts a second and a half.
            boolean onlyInTheAttack = firm.isEmpty() || !firm.contains(0) && inARow(firm) && firm.size() <= 40;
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
        table.put(SorcerySpecials.SLIDE_KICK, Untouchable.ALL_OF_IT);
        table.put(SorcerySpecials.COUNTER_ANSWER, Untouchable.ALL_OF_IT);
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
            if (clip.get().phases.length > 1 && has == null) {
                wrong.add(clip.registryName() + " has " + clip.get().phases.length + " blows and no second part");
            }
        }
        table.forEach((clip, meant) -> wrong.add(clip.registryName() + " was not looked at"));
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
