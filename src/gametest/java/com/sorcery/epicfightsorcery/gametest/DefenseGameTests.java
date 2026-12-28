package com.sorcery.epicfightsorcery.gametest;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.combat.defense.DefenseNumbers;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState;
import com.sorcery.epicfightsorcery.combat.defense.DefenseStep;
import com.sorcery.epicfightsorcery.combat.defense.DodgesLeft;
import com.sorcery.epicfightsorcery.combat.defense.GuardZone;
import com.sorcery.epicfightsorcery.combat.defense.PerfectDodgeLimit;
import com.sorcery.epicfightsorcery.combat.defense.PerfectDodgeRules;
import com.sorcery.epicfightsorcery.combat.defense.PerfectDodges;
import com.sorcery.epicfightsorcery.combat.defense.SideDodges;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules.Finisher;
import com.sorcery.epicfightsorcery.combat.fist.SprintHit;
import com.sorcery.epicfightsorcery.combat.guard.ParryTimer;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.rules.HeldStill;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.Outburst;
import com.sorcery.epicfightsorcery.energy.skills.QuickLegs;
import com.sorcery.epicfightsorcery.energy.skills.Redirect;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.energy.skills.StartedSkills;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightMobEffects;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSources;

/**
 * GameTests of how the fighting styles defend themselves ({@code combat/defense/StyleDefense}): every style with its own
 * block, parry, answer, dash and dodges, and what these do. The plain rules are in {@code DefenseRulesTest}.
 * <p>
 * What they cannot see: how far a dash goes, because the player's own client moves the player and a stand-in has none,
 * how fast he walks behind his guard, for the same reason, and how all of it looks.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DefenseGameTests {

    private DefenseGameTests() {
    }

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int MORE_TICKS_THAN_ANY_CLIP = 60;
    private static final float TICK = 0.05F;
    /** Health of a mob that is to live through everything. */
    static final float TOUGH = 200.0F;
    /** A crowd: Epic Fight lets nothing hit him for so long after a blocked blow. */
    private static final int TICKS_BETWEEN_BLOWS = 10;

    /** A Sorcerer of this style with bare hands, all slots right, full stamina, nothing behind him. */
    static ServerPlayerPatch fighter(GameTestHelper helper, String name, FightingStyle style) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, name, style);
        TestPlayers.weighsLikeAPlayer(player);
        player.getAbilities().invulnerable = false;
        player.setData(SorceryAttachments.DEFENSE_STATE, new DefenseState());
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.removeAllEffects();
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        patch.resetHolding();
        SorcererSkills.settle(player);
        SpecialSlot.settle(player);
        SkillContainer punch = patch.getSkill(SkillSlots.COMBO_ATTACKS);
        if (punch.getSkill() == null) {
            punch.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
        }
        punch.getDataManager().setData(EpicFightSkillDataKeys.COMBO_COUNTER, 0);
        patch.setStamina(patch.getMaxStamina());
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        patch.preTick();
        return patch;
    }

    static void leave(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        patch.resetHolding();
        player.removeAllEffects();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setData(SorceryAttachments.DEFENSE_STATE, new DefenseState());
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        SorceryPlayers.get(player).reset();
        SorcererSkills.settle(player);
        SpecialSlot.settle(player);
    }

    private static boolean plays(ServerPlayerPatch patch, AnimationAccessor<? extends StaticAnimation> clip) {
        return SpecialMoveGameTests.plays(patch, clip);
    }

    private static String playing(ServerPlayerPatch patch) {
        return String.valueOf(patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName());
    }

    private static boolean isOpen(ServerPlayer player) {
        return player.getData(SorceryAttachments.DEFENSE_STATE).isOpen(player.level().getGameTime());
    }

    /** The dodge key, with what the player's own client sends for this way. */
    private static boolean dodgeKey(ServerPlayerPatch patch, DefenseMove move) {
        return dodgeKey(patch, move == DefenseMove.BACK, switch (move) {
            case SLANT_LEFT -> -45.0F;
            case SLANT_RIGHT -> 45.0F;
            case LEFT -> -90.0F;
            case RIGHT -> 90.0F;
            case DASH, BACK -> 0.0F;
        });
    }

    /** The dodge key with no movement key held. */
    private static boolean dodgeKeyAlone(ServerPlayerPatch patch) {
        return dodgeKey(patch, true, 0.0F, false);
    }

    /** @param way degrees from where he looks, which is always straight ahead in these tests */
    private static boolean dodgeKey(ServerPlayerPatch patch, boolean backward, float way) {
        return dodgeKey(patch, backward, way, true);
    }

    private static boolean dodgeKey(ServerPlayerPatch patch, boolean backward, float way, boolean anyMovementKey) {
        CompoundTag arguments = new CompoundTag();
        arguments.putInt("direction", backward ? 1 : 0);
        arguments.putFloat("yRot", way);
        StyleDodgeSkill.tellTheWay(arguments, anyMovementKey, 0.0F);
        return patch.getSkill(SkillSlots.DODGE).requestCasting(patch, arguments);
    }

    private static boolean punch(ServerPlayerPatch patch) {
        return patch.getSkill(SkillSlots.COMBO_ATTACKS).requestCasting(patch, new CompoundTag());
    }

    static boolean specialKey(ServerPlayerPatch patch) {
        return patch.getSkill(SkillSlots.WEAPON_INNATE).requestCasting(patch, new CompoundTag());
    }

    /** Runs until this clip begins. @return the ticks it took, or -1 when it did not come */
    private static int ticksUntil(ServerPlayerPatch patch, AnimationAccessor<? extends StaticAnimation> clip) {
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP; tick++) {
            if (plays(patch, clip)) {
                return tick;
            }
            patch.preTick();
        }
        return -1;
    }

    /** Presses in every tick, as Epic Fight repeats a press that came early, until a punch begins. */
    private static boolean punchAsSoonAsItMay(ServerPlayerPatch patch) {
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP; tick++) {
            if (punch(patch)) {
                return true;
            }
            patch.preTick();
        }
        return false;
    }

    // =====================================================================
    // Block, parry and answer
    // =====================================================================

    /** What he does once a blow is stopped. */
    private enum Then {
        /** After a block: he lets go of its key and clicks. */
        LETS_GO_AND_CLICKS,
        /** After a parry, at once, with the guard still up. */
        CLICKS,
        PRESSES_THE_SPECIAL_KEY
    }

    /**
     * In every style: a blocked blow plays the style's recoil, a parried one its parry. Out of a block that he lets go of, a click is the first
     * hit of the series. After a parry the Punish comes first, whatever he presses, and then the first hit of the series for a
     * click or the counter for the special key. The punch after the counter is the first of the series, which it has not used up.
     */
    @GameTest(template = "empty")
    public static void everyStyleBlocksParriesAndAnswersItsOwnWay(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            SorceryDefense.Clips own = SorceryDefense.of(style);
            var firstHit = SorceryStyleHits.of(style).combo().get(0);
            for (Then then : Then.values()) {
                boolean parry = then != Then.LETS_GO_AND_CLICKS;
                ServerPlayerPatch patch = fighter(helper, "sorcery_defense_answer", style);
                ServerPlayer player = patch.getOriginal();
                Mob zombie = toughZombie(helper, 1.2);
                String what = style.id() + ", " + then;
                if (!parry) {
                    raiseGuardForAPlainBlock(helper, patch);
                } else {
                    player.removeData(SorceryAttachments.PARRY_TIMER);
                    CeGuardGameTests.raiseGuard(helper, player);
                }
                boolean stopped = !blow(patch, zombie).dealtDamage();
                boolean clip = parry ? own.parries().stream().anyMatch(one -> plays(patch, one)) : plays(patch, own.recoil());
                if (!stopped || !clip || !isOpen(player)) {
                    wrong.add(what + ": stopped " + stopped + ", plays " + playing(patch) + ", answer open " + isOpen(player));
                }
                boolean right;
                String seen;
                if (then == Then.LETS_GO_AND_CLICKS) {
                    patch.getSkill(SkillSlots.GUARD).requestCancel(patch, null);
                    right = punch(patch) && plays(patch, firstHit);
                    seen = "the click is " + playing(patch);
                } else {
                    boolean special = then == Then.PRESSES_THE_SPECIAL_KEY;
                    boolean taken = special ? specialKey(patch) : punch(patch);
                    boolean waits = own.parries().stream().anyMatch(one -> plays(patch, one));
                    int punishes = ticksUntil(patch, own.punish());
                    float health = zombie.getHealth();
                    int follows = ticksUntil(patch, special ? own.answer() : firstHit);
                    boolean pricked = zombie.getHealth() < health;
                    boolean closed = !isOpen(player) && !patch.isHoldingAny();
                    boolean goesOn = true;
                    if (special) {
                        patch.preTick();
                        goesOn = punchAsSoonAsItMay(patch) && plays(patch, firstHit);
                    }
                    right = taken && waits && punishes >= 0 && follows > 0 && pricked && closed && goesOn;
                    seen = "taken " + taken + ", the parry plays on " + waits + ", Punish after " + punishes + " ticks, it lands " + pricked + ", what he pressed after "
                        + follows + " more, closed and guard down " + closed + ", the series after it " + goesOn + ", plays " + playing(patch);
                }
                if (!right) {
                    wrong.add(what + ": " + seen);
                }
                zombie.discard();
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * With the guard up both keys wait for a blow. Before one, the attack key and the special key do nothing, and the guard stays; the same with
     * a press that is older than the blow and with one that comes too late. A blow that has broken the guard opens nothing.
     */
    @GameTest(template = "empty")
    public static void inTheRaisedGuardAKeyNeedsAFreshBlow(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (boolean special : new boolean[] {false, true}) {
                ServerPlayerPatch patch = fighter(helper, "sorcery_defense_fresh", style);
                ServerPlayer player = patch.getOriginal();
                Mob zombie = toughZombie(helper, 1.2);
                var answer = special ? SorceryDefense.of(style).zone() : SorceryDefense.of(style).punish();
                String key = style.id() + (special ? ", special key" : ", attack key");
                raiseGuardForAPlainBlock(helper, patch);
                press(patch, special, 0);
                boolean stays = patch.isHoldingAny() && !SpecialMoves.isUnderWay(player) && zombie.getHealth() == TOUGH;
                blow(patch, zombie);
                press(patch, special, 3);
                boolean oldPress = plays(patch, answer);
                // The world's clock stands still in a test, so the blow is made older instead.
                long now = player.level().getGameTime();
                int open = DefenseState.ticksToAnswerABlock(SorceryConfig.STYLE.blockAnswerSeconds.get().floatValue(), 0);
                blockedEarlier(player, now - open - 1, open);
                press(patch, special, 0);
                boolean late = plays(patch, answer);
                boolean up = patch.isHoldingAny();
                blockedEarlier(player, now - open - 1, open);
                press(patch, special, 3); // Held that long before Epic Fight knew what it is.
                boolean held = plays(patch, answer);
                if (!stays || oldPress || late || !up || !held) {
                    wrong.add(key + ": without a blow the guard stays and nothing comes " + stays + ", older than the blow " + oldPress + ", too late " + late
                        + ", guard up then " + up + ", in time but told late " + held);
                }
                leave(patch);

                patch = fighter(helper, "sorcery_defense_broken", style);
                raiseGuardForAPlainBlock(helper, patch);
                patch.setStamina(0.01F);
                blow(patch, zombie);
                boolean opened = isOpen(patch.getOriginal());
                press(patch, special, 0);
                if (opened || plays(patch, answer)) {
                    wrong.add(key + ", broken guard: answer open " + opened + ", plays " + playing(patch));
                }
                zombie.discard();
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Puts a blow of that time in the place of the last one. */
    private static void blockedEarlier(ServerPlayer player, long at, int open) {
        DefenseState state = player.getData(SorceryAttachments.DEFENSE_STATE);
        state.close();
        state.open(at, open, DefenseState.Opening.BLOCK);
    }

    /** @param ticksAgo what the player's own client says about when the key went down */
    private static void press(ServerPlayerPatch patch, boolean special, int ticksAgo) {
        CompoundTag arguments = new CompoundTag();
        arguments.putInt(StyleDefense.TICKS_AGO, ticksAgo);
        patch.getSkill(special ? SkillSlots.WEAPON_INNATE : SkillSlots.COMBO_ATTACKS).requestCasting(patch, arguments);
    }

    /**
     * What his screen is told of the Zone: it is there after a blocked blow for as long as the config says, and not before one, after a
     * Punish or while it rests. What the player's own client draws no test sees.
     */
    @GameTest(template = "empty")
    public static void hisScreenOffersTheZoneOnlyWhenTheKeyGivesIt(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        int whole = Math.round(SorceryConfig.STYLE.blockAnswerSeconds.get().floatValue() * 20.0F);
        int rest = Math.round(SorceryConfig.STYLE.zoneRestSeconds.get().floatValue() * 20.0F);
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_sign", style);
            ServerPlayer player = patch.getOriginal();
            Mob zombie = toughZombie(helper, 1.2);
            raiseGuardForAPlainBlock(helper, patch);
            int before = StyleDefense.zoneTicksLeft(player);
            blow(patch, zombie);
            int blocked = StyleDefense.zoneTicksLeft(player);
            punch(patch);
            int punished = StyleDefense.zoneTicksLeft(player);
            ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
            patch.setStamina(patch.getMaxStamina());
            blow(patch, zombie);
            specialKey(patch);
            boolean plays = plays(patch, SorceryDefense.of(style).zone());
            int begun = StyleDefense.zoneTicksLeft(player);
            int rests = StyleDefense.zoneRestLeft(player);
            if (before != 0 || blocked != whole || punished != 0 || !plays || begun != 0 || rests != rest) {
                wrong.add(style.id() + ": before the blow " + before + ", after it " + blocked + " of " + whole + ", after the Punish " + punished
                    + ", the key gives it " + plays + ", then " + begun + " and it rests " + rests + " of " + rest);
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The tester's switch "Zone at once" ({@code combat/defense/ZoneAtOnce}): with the guard up the special key gives the Zone with no blow before it, his
     * screen is told that the key is the Zone, and it does not rest. Without the switch the same press gives nothing.
     */
    @GameTest(template = "empty")
    public static void forATesterTheZoneComesOutOfTheBlockWithoutABlow(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_zone_at_once", style);
            ServerPlayer player = patch.getOriginal();
            raiseGuardForAPlainBlock(helper, patch);
            specialKey(patch);
            boolean without = plays(patch, SorceryDefense.of(style).zone());
            int untold = StyleDefense.zoneTicksLeft(player);
            TestSwitch.ZONE_AT_ONCE.flip(player);
            int told = StyleDefense.zoneTicksLeft(player);
            specialKey(patch);
            boolean comes = plays(patch, SorceryDefense.of(style).zone());
            int rests = StyleDefense.zoneRestLeft(player);
            TestSwitch.ZONE_AT_ONCE.flip(player);
            int after = StyleDefense.zoneTicksLeft(player);
            if (without || untold != 0 || told <= 0 || !comes || rests != 0 || after != 0) {
                wrong.add(style.id() + ": without the switch the key gives it " + without + " and his screen is told " + untold + ", with it " + told
                    + ", the key gives it " + comes + ", it rests " + rests + ", and with the switch off again his screen is told " + after);
            }
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** One blow, one answer: after a Punish no Zone. After a Zone the next blow gives no Zone until it has rested, and the guard stays; a Punish it gives all the same. */
    @GameTest(template = "empty")
    public static void oneBlowIsOneAnswerAndTheZoneRests(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_rest", style);
            ServerPlayer player = patch.getOriginal();
            Mob zombie = toughZombie(helper, 1.2);
            var own = SorceryDefense.of(style);
            raiseGuardForAPlainBlock(helper, patch);
            patch.setStamina(patch.getMaxStamina());
            blow(patch, zombie);
            punch(patch);
            specialKey(patch);
            boolean punishOnly = plays(patch, own.punish()) && patch.isHoldingAny();
            ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
            patch.setStamina(patch.getMaxStamina());
            blow(patch, zombie);
            boolean zone = specialKey(patch) && plays(patch, own.zone());
            ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
            raiseGuardForAPlainBlock(helper, patch);
            patch.setStamina(patch.getMaxStamina());
            blow(patch, zombie);
            specialKey(patch);
            boolean rests = !plays(patch, own.zone()) && patch.isHoldingAny();
            punch(patch);
            boolean punish = plays(patch, own.punish());
            player.getData(SorceryAttachments.DEFENSE_STATE).zoneBegins(player.level().getGameTime() - 60, 60);
            ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
            patch.setStamina(patch.getMaxStamina());
            blow(patch, zombie);
            specialKey(patch);
            boolean again = plays(patch, own.zone());
            if (!punishOnly || !zone || !rests || !punish || !again) {
                wrong.add(style.id() + ": after a Punish no Zone " + punishOnly + ", the Zone for the next blow " + zone + ", then it rests and the guard stays " + rests
                    + ", a Punish does not rest " + punish + ", after the rest again " + again);
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Every answer hurts a zombie 1.2 blocks away once and holds him; where the config gives it a stun and a push of its
     * own, these are applied. That a stun lasts as long as it was asked for is in {@code HoldStunGameTests}.
     */
    @GameTest(template = "empty")
    public static void everyAnswerLandsOnce(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_answer_lands", style);
            Mob zombie = toughZombie(helper, 1.2);
            AnimationAccessor<? extends StaticAnimation> answer = SorceryDefense.of(style).answer();
            patch.getOriginal().setData(SorceryAttachments.LAST_FINISHER, Optional.empty());
            patch.playAnimationInstantly(answer);
            int hits = 0;
            double push = 0.0;
            float health = zombie.getHealth();
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, answer); tick++) {
                patch.preTick();
                if (zombie.getHealth() < health) {
                    health = zombie.getHealth();
                    hits++;
                    push = zombie.getDeltaMovement().horizontalDistance();
                }
            }
            Finisher own = SorceryConfig.STYLE.defense(style).answer();
            float asked = patch.getOriginal().getData(SorceryAttachments.LAST_FINISHER)
                .filter(FightingStyleEffects.LastFinisher::stunned).map(FightingStyleEffects.LastFinisher::stunSeconds).orElse(0.0F);
            if (hits != 1 || own.pushes() && push < 0.05 || own.stuns() != asked > 0.0F || asked < own.stunSeconds() - 0.01F || !TrainingDummy.isStunned(zombie)) {
                wrong.add(style.id() + ": " + hits + " hits, slides at " + push + ", held by its own stun for " + asked + " s, stunned " + TrainingDummy.isStunned(zombie));
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Three of them around him, a blow every half second, each a plain block. After the last one he presses the special key
     * at once, with the block key still held: the Zone begins in that very tick, in the middle of the recoil, and lands before the fourth blow would.
     */
    @GameTest(template = "empty")
    public static void outOfABlockInACrowdTheZoneComesFirst(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_crowd", style);
            List<Mob> crowd = List.of(toughZombie(helper, 1.2), toughZombie(helper, 1.4), toughZombie(helper, 1.6));
            raiseGuardForAPlainBlock(helper, patch);
            boolean stopped = true;
            for (Mob zombie : crowd) {
                stopped &= !blow(patch, zombie).dealtDamage() && plays(patch, SorceryDefense.of(style).recoil());
                if (zombie != crowd.getLast()) {
                    ticks(patch, TICKS_BETWEEN_BLOWS);
                }
            }
            boolean begins = specialKey(patch) && plays(patch, SorceryDefense.of(style).zone());
            boolean lowered = !patch.isHoldingAny();
            float health = totalHealth(crowd);
            ticks(patch, TICKS_BETWEEN_BLOWS);
            boolean landed = totalHealth(crowd) < health;
            if (!stopped || !lowered || !begins || !landed) {
                wrong.add(style.id() + ": all three blocked " + stopped + ", guard down " + lowered + ", Zone begins at once " + begins
                    + ", has landed when the next blow comes " + landed + ", plays " + playing(patch));
            }
            crowd.forEach(Mob::discard);
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The Zone hurts everybody close around him once and stuns them, a slime too, and nobody further away. All but the slime slide away from
     * him. Until it lands a blow costs him health and stuns him not; after it he can be stunned again. The series begins with its first hit after it.
     */
    @GameTest(template = "empty")
    public static void theZoneMeetsEverybodyAroundHimAndIsNotBrokenOff(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_zone", style);
            Mob ahead = toughMob(helper, EntityType.ZOMBIE, 0.0, 1.4);
            Mob left = toughMob(helper, EntityType.ZOMBIE, 1.4, 0.1);
            Mob right = toughMob(helper, EntityType.ZOMBIE, -1.4, 0.1);
            Mob slime = toughMob(helper, EntityType.SLIME, 1.0, 1.0);
            Mob behind = toughMob(helper, EntityType.ZOMBIE, 0.0, -1.4);
            Mob far = toughMob(helper, EntityType.ZOMBIE, 0.0, 3.5);
            List<Mob> everybody = List.of(ahead, left, right, slime, behind, far);
            AnimationAccessor<? extends StaticAnimation> zone = SorceryDefense.of(style).zone();
            raiseGuardForAPlainBlock(helper, patch);
            blow(patch, ahead);
            boolean begins = specialKey(patch) && plays(patch, zone);

            boolean firm = true;
            boolean hurts = false;
            int landsAfter = 0;
            while (landsAfter < MORE_TICKS_THAN_ANY_CLIP && ahead.getHealth() == TOUGH) {
                firm &= !SpecialMoveGameTests.stunsHim(patch);
                hurts |= blow(patch, behind).dealtDamage();
                patch.preTick();
                landsAfter++;
            }
            List<Boolean> stunned = everybody.stream().map(mob -> TrainingDummy.isStunned(mob) || HeldStill.isHeld(mob)).toList();
            List<Float> once = everybody.stream().map(mob -> TOUGH - mob.getHealth()).toList();
            boolean away = List.of(ahead, left, right, behind).stream()
                .allMatch(mob -> mob.getDeltaMovement().dot(mob.position().subtract(patch.getOriginal().position())) > 0.05);
            ticks(patch, TICKS_BETWEEN_BLOWS);
            boolean soft = SpecialMoveGameTests.stunsHim(patch);
            List<Float> lost = everybody.stream().map(mob -> TOUGH - mob.getHealth()).toList();
            boolean met = lost.equals(once) && lost.subList(0, 5).stream().allMatch(health -> health > 0.0F) && lost.get(5) == 0.0F;
            boolean series = punchAsSoonAsItMay(patch) && plays(patch, SorceryStyleHits.of(style).combo().get(0));
            if (!begins || landsAfter > 8 || !firm || !hurts || !soft || !met || !away || !stunned.equals(List.of(true, true, true, true, true, false)) || !series) {
                wrong.add(style.id() + ": begins " + begins + ", lands after " + landsAfter + " ticks, not broken off before " + firm + ", but hurt " + hurts
                    + ", can be stunned after it " + soft + "; ahead, left, right, slime, behind, far lost " + lost + ", stunned " + stunned + ", slide away " + away
                    + "; the series begins with its first hit " + series + " and plays " + playing(patch));
            }
            everybody.forEach(Mob::discard);
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * With the skill key on and enough in the bar the Zone is an Outburst: it takes its price once, reaches past the
     * plain Zone's edge, throws whoever it meets on his back and away from him, and rests for its own, longer time. With too little energy,
     * or with the key up, the plain Zone comes and the bar keeps what it has.
     */
    @GameTest(template = "empty")
    public static void withEnergyTheZoneIsAnOutburst(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.OUTBURST.price() * full;
        int plainRest = Math.round(SorceryConfig.STYLE.zoneRestSeconds.get().floatValue() * 20.0F);
        // The key on with a full bar, the key on with an empty bar, the key up with a full bar.
        boolean[][] cases = {{true, true}, {true, false}, {false, true}};
        for (FightingStyle style : FightingStyle.values()) {
            for (boolean[] which : cases) {
                boolean keyOn = which[0];
                boolean outburst = which[0] && which[1];
                ServerPlayerPatch patch = fighter(helper, "sorcery_outburst", style);
                ServerPlayer player = patch.getOriginal();
                Mob near = toughMob(helper, EntityType.ZOMBIE, 0.0, 1.4);
                // Past the edge of the plain Zone, inside that of an Outburst.
                Mob beyond = toughMob(helper, EntityType.ZOMBIE, 0.0, 3.3);
                SorceryPlayers.get(player).setCursedEnergy(which[1] ? full : 0.0F);
                raiseGuardForAPlainBlock(helper, patch);
                blow(patch, near);
                SkillKey.setHeld(player, keyOn);
                float before = SorceryPlayers.get(player).getCursedEnergy();
                boolean begins = specialKey(patch) && plays(patch, SorceryDefense.of(style).zone());
                // Before it lands: the hits of the sweep give energy back.
                float paid = before - SorceryPlayers.get(player).getCursedEnergy();
                int rest = StyleDefense.zoneRestLeft(player);
                int landsAfter = 0;
                boolean down = false;
                SpecialFxPayload shownBefore = SpecialFx.lastSent();
                while (landsAfter < MORE_TICKS_THAN_ANY_CLIP && near.getHealth() == TOUGH) {
                    patch.preTick();
                    landsAfter++;
                }
                down = Stuns.isKnockedDown(near);
                boolean reached = beyond.getHealth() < TOUGH;
                boolean shown = wasShown(FxMoment.OUTBURST, shownBefore) && SpecialFx.lastSent().targets().containsAll(List.of(near.getId(), beyond.getId()));
                boolean away = near.getDeltaMovement().dot(near.position().subtract(player.position())) > 0.05;
                boolean right = begins && landsAfter <= 8 && away && shown == outburst && (outburst
                    ? Math.abs(paid - price) < 0.01F && reached && down && rest > plainRest
                    : paid == 0.0F && !reached && !down && rest <= plainRest);
                if (!right) {
                    wrong.add(style.id() + ", key " + (keyOn ? "on" : "up") + ", bar " + (which[1] ? "full" : "empty") + ": begins " + begins
                        + ", lands after " + landsAfter + " ticks, paid " + paid + " of " + price + ", reaches 3.3 blocks " + reached + ", on his back " + down
                        + ", slides away " + away + ", the ring is shown " + shown + ", rests " + rest + " ticks (plain " + plainRest + ")");
                }
                SkillKey.setHeld(player, false);
                near.discard();
                beyond.discard();
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * An Outburst meets another player he may hurt, as the plain Zone it replaces does, beside an enemy too. With fights between players switched off, and out of
     * its reach, it does not. Two real players: a stand-in may never hurt one.
     */
    @GameTest(template = "empty")
    public static void anOutburstMeetsAnotherPlayer(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        ServerPlayer rival = TestPlayers.join(helper);
        MinecraftServer server = helper.getLevel().getServer();
        boolean before = server.isPvpAllowed();
        // High above the walls the game builds round a test, which would stand between them, and all of it in one chunk, which is loaded.
        ChunkPos chunk = player.chunkPosition();
        player.setPos(chunk.getMinBlockX() + 8.5, player.getY() + 40.0, chunk.getMinBlockZ() + 5.5);
        Vec3 near = player.position().add(0.0, 0.0, 1.2);
        Vec3 beyondTheZone = player.position().add(0.0, 0.0, 3.3);
        server.setPvpAllowed(true);
        rival.setPos(near);
        boolean plain = GuardZone.met(player, 0.0F, false).contains(rival);
        boolean atHand = GuardZone.met(player, 0.0F, true).contains(rival);
        rival.setPos(beyondTheZone);
        boolean plainFar = GuardZone.met(player, 0.0F, false).contains(rival);
        boolean far = GuardZone.met(player, 0.0F, true).contains(rival);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        zombie.setPos(near);
        List<LivingEntity> both = GuardZone.met(player, 0.0F, true);
        boolean besideAnEnemy = both.contains(rival) && both.contains(zombie);
        zombie.discard();
        rival.setPos(player.position().add(0.0, 0.0, Outburst.reach() + 1.0));
        boolean outOfReach = GuardZone.met(player, 0.0F, true).contains(rival);
        rival.setPos(near);
        server.setPvpAllowed(false);
        boolean inPeace = GuardZone.met(player, 0.0F, true).contains(rival);
        server.setPvpAllowed(before);
        helper.assertTrue(plain && atHand && !plainFar && far && besideAnEnemy && !outOfReach && !inPeace, "another player is met: by the Zone " + plain + ", by an Outburst " + atHand
            + "; 3.3 blocks away by the Zone " + plainFar + ", by an Outburst " + far + ", beside an enemy " + besideAnEnemy + "; out of its reach " + outOfReach + ", with fights between players off " + inPeace);
        helper.succeed();
    }

    /** Was every client near told of this moment since then, and of nothing else after it? @param before {@code SpecialFx.lastSent()} at that time */
    static boolean wasShown(FxMoment moment, @Nullable SpecialFxPayload before) {
        SpecialFxPayload now = SpecialFx.lastSent();
        return now != before && now != null && now.moment() == moment;
    }

    /**
     * Thorns: with the skill key on, a blow the guard stops gives a quarter of itself back to whoever struck, for a
     * small price. He is hurt and nothing else: he stands where he stood and does not stagger. With the key up, or with an empty bar,
     * nothing goes back and nothing is paid. A shot gives nothing back to the shooter, and the thorns never take the last health.
     */
    @GameTest(template = "empty")
    public static void theRaisedGuardHasThorns(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.THORNS.price() * full;
        float back = 3.0F * SorceryConfig.ENERGY_SKILLS.thornsShare.get().floatValue();
        // The key up with a full bar, which is the plain block; then the key on with a full bar and with an empty one.
        boolean[][] cases = {{false, true}, {true, true}, {true, false}};
        for (FightingStyle style : FightingStyle.values()) {
            // What a plain block does to whoever struck: he is held for a moment. The thorns must add nothing to it.
            Vec3 plainMotion = null;
            boolean plainStun = false;
            for (boolean[] which : cases) {
                boolean thorns = which[0] && which[1];
                ServerPlayerPatch patch = fighter(helper, "sorcery_thorns", style);
                ServerPlayer player = patch.getOriginal();
                Mob zombie = toughZombie(helper, 1.2);
                // A zombie's own skin is armor, and armor counts against the thorns too.
                zombie.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
                SorceryPlayers.get(player).setCursedEnergy(which[1] ? full : 0.0F);
                raiseGuardForAPlainBlock(helper, patch);
                staminaPaysForBlocks(player);
                SkillKey.setHeld(player, which[0]);
                float before = SorceryPlayers.get(player).getCursedEnergy();
                SpecialFxPayload shownBefore = SpecialFx.lastSent();
                // Epic Fight says "missed" of every blow that was stopped.
                boolean blocked = !blow(patch, zombie).dealtDamage() && CeGuardGameTests.lastVerdict(player) != ParryTimer.Verdict.PARRIED;
                boolean shown = wasShown(FxMoment.THORNS, shownBefore);
                float paid = before - SorceryPlayers.get(player).getCursedEnergy();
                float lost = TOUGH - zombie.getHealth();
                if (plainMotion == null) {
                    plainMotion = zombie.getDeltaMovement();
                    plainStun = TrainingDummy.isStunned(zombie);
                }
                boolean stands = zombie.getDeltaMovement().distanceTo(plainMotion) < 0.001 && TrainingDummy.isStunned(zombie) == plainStun;
                boolean right = blocked && stands && shown == thorns && (thorns
                    ? Math.abs(lost - back) < 0.01F && Math.abs(paid - price) < 0.01F
                    : lost == 0.0F && paid == 0.0F);
                if (!right) {
                    wrong.add(style.id() + ", key " + (which[0] ? "on" : "up") + ", bar " + (which[1] ? "full" : "empty") + ": blocked " + blocked
                        + ", the zombie lost " + lost + " (thorns give " + back + "), paid " + paid + " of " + price + ", stands as after a plain block " + stands + ", they are shown " + shown);
                }
                SkillKey.setHeld(player, false);
                zombie.discard();
                leave(patch);
            }
        }
        // A shot: whoever shot it feels nothing. And who has one point of health left keeps it.
        ServerPlayerPatch patch = fighter(helper, "sorcery_thorns", FightingStyle.values()[0]);
        ServerPlayer player = patch.getOriginal();
        SorceryPlayers.get(player).setCursedEnergy(full);
        Mob shooter = toughMob(helper, EntityType.SKELETON, 0.0, 4.0);
        Projectile arrow = shot(helper, EntityType.ARROW, shooter, player, 2.0);
        raiseGuardForAPlainBlock(helper, patch);
        staminaPaysForBlocks(player);
        SkillKey.setHeld(player, true);
        patch.tryHurt(player.damageSources().arrow((AbstractArrow) arrow, shooter), 3.0F);
        helper.assertTrue(shooter.getHealth() == TOUGH && SorceryPlayers.get(player).getCursedEnergy() == full,
            "a stopped arrow hurt its shooter by " + (TOUGH - shooter.getHealth()) + ", or the thorns were paid for");
        arrow.discard();
        shooter.discard();
        Mob weak = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
        weak.setHealth(1.0F);
        raiseGuardForAPlainBlock(helper, patch);
        blow(patch, weak);
        helper.assertTrue(weak.isAlive() && weak.getHealth() == 1.0F && SorceryPlayers.get(player).getCursedEnergy() == full,
            "the thorns took the last health of a zombie, or were paid for nothing: health " + weak.getHealth());
        SkillKey.setHeld(player, false);
        weak.discard();
        leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The guard stays up, a blow is blocked, a click: the Punish begins at once, lands within a fifth of a second and once, and the
     * guard is still there. A second click for the same blow does nothing. A blow in the middle of it is blocked like any other and
     * does not break it off, and it earns the next one. The series and the Focus are as before.
     */
    @GameTest(template = "empty")
    public static void outOfTheRaisedGuardAPunchIsAPunish(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_punish", style);
            ServerPlayer player = patch.getOriginal();
            Mob zombie = toughZombie(helper, 1.2);
            var punish = SorceryDefense.of(style).punish();
            raiseGuardForAPlainBlock(helper, patch);
            blow(patch, zombie);
            FocusCharge.setKeyHeld(player, true);
            SorceryPlayers.get(player).setFocus(1.0F);
            float stamina = patch.getStamina();
            float health = zombie.getHealth();

            boolean begins = punch(patch) && plays(patch, punish) && patch.isHoldingAny();
            int landsAfter = 0;
            while (landsAfter < MORE_TICKS_THAN_ANY_CLIP && zombie.getHealth() == health) {
                patch.preTick();
                landsAfter++;
            }
            float once = zombie.getHealth();
            boolean free = patch.getStamina() >= stamina && SorceryPlayers.get(player).getFocus() == 1.0F;
            punch(patch);
            boolean goesOn = plays(patch, punish);
            ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
            punch(patch);
            ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
            if (!begins || landsAfter > 4 || !free || !goesOn || !patch.isHoldingAny() || zombie.getHealth() != once) {
                wrong.add(style.id() + ": begins " + begins + ", lands after " + landsAfter + " ticks, costs nothing " + free
                    + ", guard up " + patch.isHoldingAny() + ", lost " + (health - once) + " and then " + (once - zombie.getHealth()));
            }

            blow(patch, zombie);
            punch(patch);
            patch.preTick();
            stamina = patch.getStamina();
            boolean blocked = !blow(patch, zombie).dealtDamage() && patch.getStamina() < stamina && plays(patch, punish);
            ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
            boolean landed = zombie.getHealth() < once;
            boolean next = punch(patch) && plays(patch, punish);
            patch.resetHolding();
            ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
            boolean series = punch(patch) && plays(patch, SorceryStyleHits.of(style).combo().get(0));
            if (!blocked || !landed || !next || !series) {
                wrong.add(style.id() + ", a blow in the middle of it: blocked and no recoil " + blocked + ", still lands " + landed
                    + ", earns the next " + next + ", the series begins with its first hit " + series + " and plays " + playing(patch));
            }
            FocusCharge.setKeyHeld(player, false);
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** What happens between a parry and the Punish that follows it by itself. */
    private enum AfterAParry { NOTHING, HE_IS_FAR, IT_WAS_AN_ARROW, SWITCHED_OFF, HE_ONLY_TAPPED, GUARD_LET_GO, A_CLICK, THE_SPECIAL_KEY, A_DODGE }

    /**
     * A parry plays the Punish by itself, once, and neither of the two pushes the attacker, who stays in reach. The guard stays up if its key is held;
     * whoever only tapped it, or lets go in the middle, gets the Punish all the same. Not at somebody who is not in reach, not after an arrow,
     * not when it is switched off. A click or the special key in the middle of it waits until it has landed, and a dodge before it leaves it out.
     */
    @GameTest(template = "empty")
    public static void aParryPunishesByItself(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (AfterAParry what : AfterAParry.values()) {
                SorceryConfig.STYLE.punishAfterParry.set(what != AfterAParry.SWITCHED_OFF);
                // Whether he may dodge out of a shot depends on the floor beside him, and another test may be using that field.
                SorceryConfig.GUARD.shotsParryDodges.set(what != AfterAParry.IT_WAS_AN_ARROW);
                try {
                    afterAParry(helper, style, what, wrong);
                } finally {
                    SorceryConfig.STYLE.punishAfterParry.set(true);
                    SorceryConfig.GUARD.shotsParryDodges.set(true);
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void afterAParry(GameTestHelper helper, FightingStyle style, AfterAParry what, List<String> wrong) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_auto_punish", style);
        ServerPlayer player = patch.getOriginal();
        Mob zombie = toughZombie(helper, 1.2);
        var punish = SorceryDefense.of(style).punish();
        player.removeData(SorceryAttachments.PARRY_TIMER);
        CeGuardGameTests.raiseGuard(helper, player);
        DamageSource source = player.damageSources().mobAttack(zombie);
        Arrow arrow = null;
        if (what == AfterAParry.IT_WAS_AN_ARROW) {
            // He stands in a field of his own, far from the place of this test, and a guard stops only what comes from in front of him.
            arrow = helper.spawn(EntityType.ARROW, new BlockPos(1, 2, 1));
            arrow.setPos(player.position().add(0.0, 1.0, 1.0));
            source = player.damageSources().arrow(arrow, zombie);
        }
        boolean parried = !patch.tryHurt(source, 3.0F).resultType.dealtDamage() && isOpen(player);
        boolean pushedByTheParry = zombie.getDeltaMovement().horizontalDistance() > 0.05;
        if (what == AfterAParry.HE_IS_FAR) {
            zombie.setPos(zombie.position().add(0.0, 0.0, 4.0));
        }
        if (what == AfterAParry.HE_ONLY_TAPPED) {
            patch.getSkill(SkillSlots.GUARD).requestCancel(patch, null);
        }
        if (what == AfterAParry.A_DODGE) {
            patch.playAnimationSynchronized(SorceryDefense.of(style).step(DefenseMove.LEFT), 0.0F);
        }
        float health = zombie.getHealth();
        boolean began = false;
        boolean guardUp = true;
        int hits = 0;
        boolean pushed = false;
        boolean followed = false;
        var follows = what == AfterAParry.THE_SPECIAL_KEY ? SorceryDefense.of(style).answer() : SorceryStyleHits.of(style).combo().get(0);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP; tick++) {
            patch.preTick();
            if (!began && plays(patch, punish)) {
                began = true;
                guardUp = patch.isHoldingAny();
                if (what == AfterAParry.GUARD_LET_GO) {
                    patch.getSkill(SkillSlots.GUARD).requestCancel(patch, null);
                } else if (what == AfterAParry.A_CLICK) {
                    punch(patch);
                } else if (what == AfterAParry.THE_SPECIAL_KEY) {
                    specialKey(patch);
                }
            }
            if (began && plays(patch, follows)) {
                followed = true;
                hits += zombie.getHealth() < health ? 1 : 0;
                break;
            }
            if (zombie.getHealth() < health) {
                health = zombie.getHealth();
                hits++;
                pushed |= zombie.getDeltaMovement().horizontalDistance() > 0.05;
            }
        }
        boolean right = parried && guardUp != (what == AfterAParry.HE_ONLY_TAPPED) && switch (what) {
            case NOTHING -> began && !pushedByTheParry && hits == 1 && !pushed && patch.isHoldingAny();
            case HE_IS_FAR, IT_WAS_AN_ARROW, SWITCHED_OFF, A_DODGE -> !began && hits == 0;
            case HE_ONLY_TAPPED, GUARD_LET_GO -> began && hits == 1 && !pushed && !patch.isHoldingAny();
            case A_CLICK, THE_SPECIAL_KEY -> followed && hits == 1 && !patch.isHoldingAny();
        };
        if (!right) {
            wrong.add(style.id() + ", " + what + ": parried " + parried + ", began " + began + ", guard up " + guardUp + ", hits " + hits
                + ", pushed by the parry " + pushedByTheParry + ", by the Punish " + pushed + ", then came what he pressed " + followed + ", plays " + playing(patch));
        }
        if (arrow != null) {
            arrow.discard();
        }
        zombie.discard();
        leave(patch);
    }

    /**
     * The same with slimes, which Epic Fight does not animate and the game pushes a block away with every hit. After a parry a small and
     * a middle one stay where they are, 0.3 seconds from the Punish on, and a click finds them there: the first hit of the series lands.
     */
    @GameTest(template = "empty")
    public static void aParriedSlimeWaitsForTheSeries(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (int size : new int[] {1, 2}) {
                for (boolean clicks : new boolean[] {false, true}) {
                    ServerPlayerPatch patch = fighter(helper, "sorcery_defense_slime", style);
                    ServerPlayer player = patch.getOriginal();
                    floor(player, true);
                    Mob slime = touching(helper, player, size);
                    player.removeData(SorceryAttachments.PARRY_TIMER);
                    CeGuardGameTests.raiseGuard(helper, player);
                    boolean parried = !blow(patch, slime).dealtDamage() && isOpen(player);
                    Answered seen = answered(patch, slime, SorceryDefense.of(style).punish(), clicks);
                    int stun = Math.round(SorceryConfig.STYLE.punishParryStunSeconds.get().floatValue() * 20.0F);
                    boolean right = parried && seen.pricked && seen.furthest < 0.1
                        && (clicks ? seen.seriesLands : Math.abs(seen.stoodAfterwards - stun) <= 1);
                    if (!right) {
                        wrong.add(style.id() + ", size " + size + (clicks ? ", he clicks" : "") + ": parried " + parried + ", " + seen + ", plays " + playing(patch));
                    }
                    slime.discard();
                    player.setPos(SpecialMoveGameTests.FIELD);
                    floor(player, false);
                    leave(patch);
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * A plain block takes Folding back by most of a block. A click at the end of that way still finds the attacker with the Punish, and
     * after it the first hit of the series does: a zombie as far away as its fist reaches, and slimes, which touch him.
     */
    @GameTest(template = "empty")
    public static void whoGivesWayStillReachesTheAttacker(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (int size : new int[] {0, 1, 2}) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_gives_way", FightingStyle.FOLDING);
            ServerPlayer player = patch.getOriginal();
            floor(player, true);
            Mob attacker = size == 0 ? toughZombie(helper, 1.1) : touching(helper, player, size);
            raiseGuardForAPlainBlock(helper, patch);
            blow(patch, attacker);
            // His own client moves him, and a stand-in has none: here he slides as the game lets a body slide on stone.
            Vec3 slides = new Vec3(0.0, 0.0, player.getDeltaMovement().z);
            double went = 0.0;
            for (int tick = 0; tick < 4; tick++) {
                player.setPos(player.position().add(slides));
                went -= slides.z;
                slides = slides.scale(0.546);
                patch.preTick();
            }
            player.setDeltaMovement(Vec3.ZERO);
            punch(patch);
            Answered seen = answered(patch, attacker, SorceryDefense.of(FightingStyle.FOLDING).punish(), true);
            LOGGER.info("Folding gave way by {} blocks, attacker {}: {}", went, size == 0 ? "zombie" : "slime of size " + size, seen);
            if (went < 0.5 || !seen.pricked || seen.furthest > 0.1 || !seen.seriesLands) {
                wrong.add((size == 0 ? "zombie" : "slime of size " + size) + ": gave way by " + went + ", " + seen + ", plays " + playing(patch));
            }
            attacker.discard();
            player.setPos(SpecialMoveGameTests.FIELD);
            floor(player, false);
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * What came of a Punish.
     *
     * @param pricked         it hurt him, once
     * @param furthest        how far he went from his place until the series met him, in blocks
     * @param stoodAfterwards for how many ticks after it he was held, for whoever has no stun of Epic Fight's
     * @param seriesLands     the first hit of the series hurt him too
     */
    private record Answered(boolean pricked, double furthest, int stoodAfterwards, boolean seriesLands) {}

    /** Runs a Punish that is on its way to its end, and a slime with it. @param clicks lets go of the guard when it has landed and goes on with the series */
    private static Answered answered(ServerPlayerPatch patch, Mob enemy, AnimationAccessor<? extends StaticAnimation> punish, boolean clicks) {
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        Vec3 stood = enemy.position();
        float health = enemy.getHealth();
        double furthest = 0.0;
        int after = 0;
        boolean pricked = false;
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP; tick++) {
            patch.preTick();
            if (patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof ActionAnimation clip) {
                traveller.go(patch, clip);
            }
            if (enemy.getHealth() < health) {
                health = enemy.getHealth();
                if (pricked || !plays(patch, punish)) {
                    return new Answered(pricked, furthest, after, true);
                }
                pricked = true;
                if (clicks) {
                    patch.getSkill(SkillSlots.GUARD).requestCancel(patch, null);
                    punch(patch);
                }
            }
            // A slime hops about by itself as soon as nothing holds it. A zombie is held by its flinch, and here it does nothing anyway.
            boolean held = HeldStill.isHeld(enemy);
            after += pricked && held ? 1 : 0;
            if (enemy instanceof Slime && (pricked || held)) {
                EventHooks.fireEntityTickPre(enemy);
                enemy.tick();
                EventHooks.fireEntityTickPost(enemy);
            }
            if (clicks || held) {
                furthest = Math.max(furthest, enemy.position().subtract(stood).horizontalDistance());
            }
        }
        return new Answered(pricked, furthest, after, false);
    }

    /** A slime that touches him, as it has to for its blow. */
    private static Mob touching(GameTestHelper helper, ServerPlayer player, int size) {
        Mob slime = toughMob(helper, EntityType.SLIME, 0.0, 1.0);
        ((Slime) slime).setSize(size, false);
        slime.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TOUGH);
        slime.setHealth(TOUGH);
        slime.setPos(player.position().add(0.0, 0.0, (player.getBbWidth() + slime.getBbWidth()) / 2.0));
        slime.setOnGround(true);
        return slime;
    }

    /**
     * A shot from the front, seen a few ticks before it hits: his clip begins and the shot does not hit him. In a block an arm waves it aside for
     * stamina. A parry costs nothing: the plain style and Step-in make their dodge, Braced knocks it away. Folding always gets out of its line.
     * What meets an arm goes off to the side, away from the shooter, and the rest flies on. The next shot is met on the other side.
     */
    @GameTest(template = "empty")
    public static void aShotFromFarIsStoppedInTheWayOfTheStyle(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (boolean parry : new boolean[] {false, true}) {
                ServerPlayerPatch patch = shotAt(helper, style, parry);
                ServerPlayer player = patch.getOriginal();
                boolean dodges = parry && (style == FightingStyle.DIVERGENT || style == FightingStyle.STEP_IN);
                boolean passes = dodges || style == FightingStyle.FOLDING;
                SorceryDefense.Clips clips = SorceryDefense.of(style);
                Mob archer = toughZombie(helper, 6.0);
                float stamina = patch.getStamina();

                Projectile first = shot(helper, EntityType.ARROW, archer, player, 12.0);
                looksOut(player);
                boolean tooEarly = plays(patch, clips.wave(true)) || patch.getStamina() != stamina;
                first.setPos(player.position().add(0.0, 1.2, 5.0));
                Vec3 came = first.getDeltaMovement();
                looksOut(player);
                boolean clip = plays(patch, dodges ? clips.step(DefenseMove.LEFT)
                    : parry && style == FightingStyle.BRACED ? clips.secondWave(true) : clips.wave(true));
                String played = playing(patch);
                float left = patch.getStamina();
                boolean paid = left < stamina;
                boolean guardUp = patch.isHoldingAny();
                boolean stopped = impact(first, player);
                Vec3 goes = first.getDeltaMovement();
                SpecialFxPayload sent = SpecialFx.lastSent();
                boolean shown = sent != null && sent.moment() == FxMoment.SHOT_STOPPED && sent.targets().equals(List.of(first.getId())) && sent.strength() > 0.0F == parry;
                // Yaw 0: his right is where x is smaller, and the shooter where z is greater.
                boolean right = passes ? goes.equals(came) : goes.x < 0.0 && -goes.x > Math.abs(goes.z) && goes.length() < came.length();
                boolean onlyOnce = impact(first, player) && first.getDeltaMovement().equals(goes) && patch.getStamina() == left;

                boolean next = true;
                if (!dodges) {
                    // A parry fills the Focus, and the Focus would pay for the next block.
                    SorceryPlayers.get(player).setFocus(0.0F);
                    Projectile second = shot(helper, EntityType.SNOWBALL, archer, player, 5.0);
                    looksOut(player);
                    next = plays(patch, style == FightingStyle.FOLDING ? clips.secondWave(false) : clips.wave(false))
                        && patch.getStamina() < left && impact(second, player) && second.isAlive();
                    second.discard();
                }
                if (tooEarly || !clip || paid == parry || !guardUp && !dodges || !stopped || !shown || !right || !first.isAlive() || !onlyOnce || !next) {
                    wrong.add(style.id() + (parry ? ", parry" : ", block") + ": too early " + tooEarly + ", clip " + clip + " (" + played + "), paid " + paid
                        + ", guard up " + guardUp + ", stopped " + stopped + ", shown " + shown + ", goes " + goes + ", only once " + onlyOnce + ", the next " + next + " with "
                        + playing(patch));
                }
                first.discard();
                archer.discard();
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Nobody is dodged over an edge or into lava: there he waves the shot aside. And a dodge out of a parry leaves the one of his own free. */
    @GameTest(template = "empty")
    public static void theDodgeOfAParryIsSafeAndFree(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String place : List.of("floor", "edge", "lava")) {
            ServerPlayerPatch patch = shotAt(helper, FightingStyle.STEP_IN, true);
            ServerPlayer player = patch.getOriginal();
            BlockPos beside = player.blockPosition().below();
            for (int to = 1; to <= 3 && !place.equals("floor"); to++) {
                // To his left, away from the first shot.
                player.level().setBlockAndUpdate(beside.east(to), (place.equals("lava") ? Blocks.LAVA : Blocks.AIR).defaultBlockState());
                player.level().setBlockAndUpdate(beside.east(to).below(), (place.equals("lava") ? Blocks.STONE : Blocks.AIR).defaultBlockState());
            }
            Mob archer = toughZombie(helper, 6.0);
            Projectile shot = shot(helper, EntityType.ARROW, archer, player, 5.0);
            looksOut(player);
            SorceryDefense.Clips clips = SorceryDefense.of(FightingStyle.STEP_IN);
            boolean right = place.equals("floor") ? plays(patch, clips.step(DefenseMove.LEFT)) : plays(patch, clips.wave(true));
            if (!right || StyleDodgeSkill.isResting(patch)) {
                wrong.add(place + ": plays " + playing(patch) + ", has to rest " + StyleDodgeSkill.isResting(patch));
            }
            shot.discard();
            archer.discard();
            for (int to = 1; to <= 3; to++) {
                player.level().setBlockAndUpdate(beside.east(to).below(), Blocks.AIR.defaultBlockState());
            }
            floor(player, true);
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** What the block does not stop: a shot from behind, a potion, one without a guard, one at a weapon in the hand, and any with the setting off. */
    @GameTest(template = "empty")
    public static void onlyAGuardOfBareHandsStopsAShotFromTheFront(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String what : List.of("arrow", "large fireball", "trident", "behind", "potion", "no guard", "weapon", "off")) {
            ServerPlayerPatch patch = shotAt(helper, FightingStyle.DIVERGENT, false);
            ServerPlayer player = patch.getOriginal();
            if (what.equals("weapon")) {
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            }
            if (what.equals("no guard")) {
                patch.resetHolding();
            }
            Mob archer = toughZombie(helper, 6.0);
            EntityType<? extends Projectile> type = switch (what) {
                case "large fireball" -> EntityType.FIREBALL;
                case "trident" -> EntityType.TRIDENT;
                case "potion" -> EntityType.POTION;
                default -> EntityType.ARROW;
            };
            Projectile shot = shot(helper, type, archer, player, what.equals("behind") ? -1.0 : 1.0);
            boolean stopped;
            SorceryConfig.GUARD.shotsWavedAside.set(!what.equals("off"));
            try {
                stopped = impact(shot, player);
            } finally {
                SorceryConfig.GUARD.shotsWavedAside.set(true);
            }
            if (stopped != List.of("arrow", "large fireball", "trident").contains(what)) {
                wrong.add(what + ": stopped " + stopped);
            }
            shot.discard();
            archer.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Somebody with his guard up, on a floor wide enough for a dodge. @param parry the next hit is parried, else it is a plain block */
    static ServerPlayerPatch shotAt(GameTestHelper helper, FightingStyle style, boolean parry) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_shot", style);
        ServerPlayer player = patch.getOriginal();
        floor(player, true);
        player.setDeltaMovement(Vec3.ZERO);
        player.removeData(SorceryAttachments.PARRY_TIMER);
        if (parry) {
            CeGuardGameTests.raiseGuard(helper, player);
        } else {
            raiseGuardForAPlainBlock(helper, patch);
        }
        return patch;
    }

    /** @param ahead blocks in front of the player; it flies at him */
    static Projectile shot(GameTestHelper helper, EntityType<? extends Projectile> type, Mob shooter, ServerPlayer player, double ahead) {
        Projectile shot = type.create(helper.getLevel());
        shot.setOwner(shooter);
        shot.setPos(player.position().add(0.0, 1.2, ahead));
        shot.setDeltaMovement(0.0, 0.0, ahead > 0.0 ? -2.0 : 2.0);
        helper.getLevel().addFreshEntity(shot);
        return shot;
    }

    /** One tick of the player's, in which he looks for shots. */
    static void looksOut(ServerPlayer player) {
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
    }

    /** The game's own question before a shot hits. @return true if it does not hit */
    static boolean impact(Projectile shot, ServerPlayer player) {
        return EventHooks.onProjectileImpact(shot, new EntityHitResult(player));
    }

    /** The guard up for so long that a blow is a plain block and no parry. */
    static void raiseGuardForAPlainBlock(GameTestHelper helper, ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        CeGuardGameTests.raiseGuard(helper, player);
        int window = (int) Math.round(SorceryConfig.GUARD.parryWindowSeconds.get() * 20.0);
        player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime() - window, 0, true);
    }

    /** For a test that counts the energy of something else: the block itself takes none ({@code CeGuardGameTests} is about that). */
    static void staminaPaysForBlocks(ServerPlayer player) {
        if (TestSwitch.BLOCK_ENERGY.isOn(player)) {
            TestSwitch.BLOCK_ENERGY.flip(player);
        }
    }

    private static AttackResult.ResultType blow(ServerPlayerPatch patch, Mob zombie) {
        return patch.tryHurt(patch.getOriginal().damageSources().mobAttack(zombie), 3.0F).resultType;
    }

    private static void ticks(ServerPlayerPatch patch, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            patch.preTick();
        }
    }

    private static float totalHealth(List<Mob> crowd) {
        return (float) crowd.stream().mapToDouble(Mob::getHealth).sum();
    }

    /** The same blow on the same guard costs each style its own share of Epic Fight's price. A blow Folding has blocked takes him back. */
    @GameTest(template = "empty")
    public static void everyStylePaysItsOwnPriceForABlock(GameTestHelper helper) {
        float[] paid = new float[FightingStyle.values().length];
        double slides = 0.0;
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_price", style);
            ServerPlayer player = patch.getOriginal();
            player.setDeltaMovement(Vec3.ZERO);
            Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
            raiseGuardForAPlainBlock(helper, patch);
            float before = patch.getStamina();
            patch.tryHurt(player.damageSources().mobAttack(zombie), 3.0F);
            paid[style.ordinal()] = (before - patch.getStamina()) / SorceryConfig.STYLE.defense(style).blockCost();
            if (style == FightingStyle.FOLDING) {
                slides = player.getDeltaMovement().z;
            }
            zombie.discard();
            leave(patch);
        }
        for (float share : paid) {
            helper.assertTrue(share > 0.0F && Math.abs(share - paid[0]) < 0.01F, "without the style's multiplier a block costs " + Arrays.toString(paid));
        }
        helper.assertTrue(slides < -0.05, "a blocked blow moves Folding by " + slides);
        helper.succeed();
    }

    static Mob toughZombie(GameTestHelper helper, double ahead) {
        return toughMob(helper, EntityType.ZOMBIE, 0.0, ahead);
    }

    private static Mob toughMob(GameTestHelper helper, EntityType<? extends Mob> type, double toTheLeft, double ahead) {
        Mob mob = SpecialMoveGameTests.put(helper, type, ahead);
        mob.setPos(mob.position().add(toTheLeft, 0.0, 0.0));
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TOUGH);
        mob.setHealth(TOUGH);
        mob.setDeltaMovement(Vec3.ZERO);
        return mob;
    }

    // =====================================================================
    // Dash and dodges
    // =====================================================================

    /**
     * The one key in six directions and four styles, with nobody there: the style's own clip at the style's own price, protected
     * as long as the config says and not to the end, and free to act before the clip is over.
     */
    @GameTest(template = "empty")
    public static void theDodgeKeyFollowsStyleAndDirection(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            DefenseNumbers numbers = SorceryConfig.STYLE.defense(style);
            for (DefenseMove move : DefenseMove.values()) {
                ServerPlayerPatch patch = fighter(helper, "sorcery_defense_key", style);
                // Without one there is no way for a slant.
                smallFloor(patch.getOriginal(), true);
                String what = style.id() + " " + move;
                AnimationAccessor<DefenseStep> clip = SorceryDefense.of(style).step(move);
                float before = patch.getStamina();
                if (!dodgeKey(patch, move) || !plays(patch, clip)) {
                    wrong.add(what + " plays " + playing(patch));
                    leave(patch);
                    continue;
                }
                float price = patch.getModifiedStaminaConsume(numbers.stamina(move));
                if (Math.abs(before - patch.getStamina() - price) > 0.01F) {
                    wrong.add(what + " cost " + (before - patch.getStamina()) + " and not " + price);
                }
                float until = numbers.protectedSeconds(move);
                // From behind, so that the guard the plain style keeps up in its dash does not matter.
                Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, -1.0);
                DamageSource blow = zombie.damageSources().mobAttack(zombie);
                boolean freed = false;
                for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, clip); tick++) {
                    var playing = patch.getAnimator().getPlayerFor(null);
                    float time = playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime();
                    boolean hurt = patch.tryHurt(blow, 3.0F).resultType.dealtDamage();
                    if (hurt == time < until && Math.abs(time - until) > TICK) {
                        wrong.add(what + " at " + time + " s: " + (hurt ? "hit" : "not hit") + ", protected until " + until);
                        break;
                    }
                    freed |= patch.getEntityState().canBasicAttack();
                    patch.preTick();
                }
                if (!freed) {
                    wrong.add(what + " lets go only when it is over");
                }
                if (isOpen(patch.getOriginal()) != until > 0.0F) {
                    wrong.add(what + ": answer open after blows that missed: " + isOpen(patch.getOriginal()));
                }
                zombie.discard();
                smallFloor(patch.getOriginal(), false);
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * After a dodge of the plain style the legs wait until he has gathered himself, and only the legs: he is free all that
     * time. No dash and no other style waits, and 0 in the config switches it off.
     */
    @GameTest(template = "empty")
    public static void afterADodgeOfThePlainStyleOnlyTheLegsWait(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double before = SorceryConfig.STYLE.divergentDodgeWalksFrom.get();
        for (double walksFrom : new double[] {before, 0.0}) {
            SorceryConfig.STYLE.divergentDodgeWalksFrom.set(walksFrom);
            try {
                for (FightingStyle style : FightingStyle.values()) {
                    for (DefenseMove move : DefenseMove.values()) {
                        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_legs", style);
                        smallFloor(patch.getOriginal(), true);
                        AnimationAccessor<DefenseStep> clip = SorceryDefense.of(style).step(move);
                        dodgeKey(patch, move);
                        int waits = 0;
                        boolean free = true;
                        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, clip); tick++) {
                            if (StyleDefense.holdsTheLegs(patch)) {
                                waits++;
                                var state = patch.getEntityState();
                                free &= state.canBasicAttack() && state.canUseSkill() && !state.inaction() && !state.movementLocked();
                            }
                            patch.preTick();
                        }
                        double meant = style == FightingStyle.DIVERGENT && move.isDodge() ? Math.max(0.0, walksFrom - clip.get().free()) / TICK : 0.0;
                        if (Math.abs(waits - meant) > 1.0 || meant == 0.0 && waits > 0 || !free) {
                            wrong.add(style.id() + " " + move + " with " + walksFrom + ": the legs wait " + waits + " ticks and not " + meant + ", free all the time: " + free);
                        }
                        smallFloor(patch.getOriginal(), false);
                        leave(patch);
                    }
                }
            } finally {
                SorceryConfig.STYLE.divergentDodgeWalksFrom.set(before);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Forward and aside with an enemy ahead: past his shoulder on that side, and at the end the body faces him, wherever he stands
     * by then. The special of that side may follow. With a wall, a hole or somebody in that way it is the dodge aside, and a second dodge of
     * Folding on the slant is his cartwheel.
     */
    @GameTest(template = "empty")
    public static void onTheSlantHeGoesPastTheEnemyAndFacesHim(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            SorceryDefense.Clips own = SorceryDefense.of(style);
            for (DefenseMove move : List.of(DefenseMove.SLANT_LEFT, DefenseMove.SLANT_RIGHT)) {
                String what = style.id() + " " + move;
                ServerPlayerPatch patch = fighter(helper, "sorcery_defense_slant", style);
                ServerPlayer player = patch.getOriginal();
                smallFloor(player, true);
                Vec3 begin = player.position();
                double blocks = SorceryConfig.STYLE.defense(style).blocks(move);
                Vec3 way = SpecialPaths.ahead(patch.getYRot()).scale(blocks).add(StyleDefense.toTheRight(patch.getYRot()).scale(blocks * move.side()));
                Mob zombie = toughZombie(helper, 1.75);
                float yaw = patch.getYRot();
                boolean past = dodgeKey(patch, move) && plays(patch, own.slantTo(move));
                String played = playing(patch);
                boolean side = StyleDefense.sideJustDodgedTo(player) == (move.side() < 0 ? ChaseRules.Held.LEFT : ChaseRules.Held.RIGHT);
                // The farthest, not the last: once he is free the body follows the player's view, which only his own client turns.
                float turned = 0.0F;
                float looksPast = 180.0F;
                for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, own.slantTo(move)); tick++) {
                    if (tick == 4) {
                        player.setPos(begin.add(way));
                        zombie.setPos(zombie.getX(), zombie.getY(), zombie.getZ() + 0.4);
                    }
                    patch.preTick();
                    float now = Mth.wrapDegrees(patch.getYRot() - yaw);
                    if (Math.abs(now) > Math.abs(turned) + 20.0F) {
                        looksPast = Math.abs(Mth.wrapDegrees(TurnRound.yawTo(player.position(), zombie.position()) - patch.getYRot()));
                        turned = now;
                    }
                }
                zombie.discard();
                if (!past || !side || turned * move.side() > -20.0F || looksPast > 5.0F) {
                    wrong.add(what + " plays " + played + ", its side counts " + side + ", turns by " + turned + " and looks past him by " + looksPast);
                }
                player.setPos(begin);
                leave(patch);

                Vec3 end = begin.add(way);
                BlockPos wall = BlockPos.containing(end);
                helper.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
                goesAsideInstead(helper, style, move, "a wall", null).ifPresent(wrong::add);
                helper.getLevel().setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());

                goesAsideInstead(helper, style, move, "somebody", end).ifPresent(wrong::add);

                smallFloor(player, false);
                goesAsideInstead(helper, style, move, "a hole", null).ifPresent(wrong::add);
            }
        }
        ServerPlayerPatch folding = fighter(helper, "sorcery_defense_slant", FightingStyle.FOLDING);
        dodgeKey(folding, DefenseMove.BACK);
        boolean wheel = false;
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && !wheel; tick++) {
            folding.preTick();
            wheel = dodgeKey(folding, DefenseMove.SLANT_LEFT);
        }
        wheel &= plays(folding, SorceryDefense.second(DefenseMove.LEFT));
        leave(folding);
        helper.assertTrue(wheel, "Folding's second dodge on the slant is no cartwheel");
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static Optional<String> goesAsideInstead(GameTestHelper helper, FightingStyle style, DefenseMove slant, String inTheWay, @Nullable Vec3 somebodyAt) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_slant", style);
        Mob somebody = somebodyAt == null ? null : toughZombie(helper, 0.0);
        if (somebody != null) {
            somebody.setPos(somebodyAt);
        }
        boolean aside = dodgeKey(patch, slant) && plays(patch, SorceryDefense.of(style).step(slant.withoutSlant()));
        String played = playing(patch);
        if (somebody != null) {
            somebody.discard();
        }
        leave(patch);
        return aside ? Optional.empty() : Optional.of(style.id() + " " + slant + ", " + inTheWay + " in that way: plays " + played);
    }

    /**
     * Redirect: a parry with the skill key on, beside a second enemy, leads the blow into that one. He is
     * hurt and staggers, the two turn on each other, the price is paid once and the Focus stays as it was. With the key up, with an empty
     * bar or with nobody beside the attacker it is the plain parry: nobody else is hurt, the Redirect takes nothing and the Focus grows. After
     * its time the quarrel is over and both forget each other. One parry is one skill: led away it has no Thorns, and plain, with the key
     * on, it has them with the parry's double share.
     */
    @GameTest(template = "empty")
    public static void aParryWithEnergyLeadsTheBlowIntoTheEnemyBeside(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.REDIRECT.price() * full;
        int lasts = Math.round(SorceryConfig.ENERGY_SKILLS.redirectSeconds.get().floatValue() * 20.0F);
        float thornsPrice = EnergySkill.THORNS.price() * full;
        float thornsBack = 3.0F * SorceryConfig.ENERGY_SKILLS.thornsShare.get().floatValue() * SorceryConfig.ENERGY_SKILLS.thornsParryFactor.get().floatValue();
        // The key, the bar, somebody beside the attacker.
        boolean[][] cases = {{true, true, true}, {false, true, true}, {true, false, true}, {true, true, false}};
        for (FightingStyle style : FightingStyle.values()) {
            for (boolean[] which : cases) {
                boolean led = which[0] && which[1] && which[2];
                ServerPlayerPatch patch = fighter(helper, "sorcery_redirect", style);
                ServerPlayer player = patch.getOriginal();
                EnergySkillGameTests.tries(player, EnergySkill.REDIRECT);
                Mob attacker = toughZombie(helper, 1.2);
                // A zombie's own skin is armor, and armor counts against the thorns too.
                attacker.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
                Mob other = toughMob(helper, EntityType.ZOMBIE, which[2] ? 1.0 : 6.0, 1.2);
                SorceryPlayers.get(player).setCursedEnergy(which[1] ? full : 0.0F);
                SorceryPlayers.get(player).setFocus(0.2F);
                player.removeData(SorceryAttachments.PARRY_TIMER);
                CeGuardGameTests.raiseGuard(helper, player);
                SkillKey.setHeld(player, which[0]);
                float before = SorceryPlayers.get(player).getCursedEnergy();
                SpecialFxPayload shownBefore = SpecialFx.lastSent();
                boolean parried = !patch.tryHurt(player.damageSources().mobAttack(attacker), 3.0F).resultType.dealtDamage()
                    && CeGuardGameTests.lastVerdict(player) == ParryTimer.Verdict.PARRIED;
                boolean shown = wasShown(FxMoment.BLOW_LED_AWAY, shownBefore) && SpecialFx.lastSent().targets().equals(List.of(attacker.getId(), other.getId()));
                float paid = before - SorceryPlayers.get(player).getCursedEnergy();
                float focus = SorceryPlayers.get(player).getFocus();
                float lost = TOUGH - other.getHealth();
                boolean quarrel = attacker.getTarget() == other && other.getTarget() == attacker && Redirect.isQuarrelling(attacker) && Redirect.isQuarrelling(other);
                // A parry that leads the blow away has no Thorns. A plain parry with the key on and energy in the bar has them, with the parry's double share.
                boolean thorny = which[0] && which[1] && !led;
                float pricked = TOUGH - attacker.getHealth();
                boolean thorns = thorny ? Math.abs(pricked - thornsBack) < 0.01F && Math.abs(paid - thornsPrice) < 0.01F : pricked == 0.0F;
                boolean right = parried && thorns && shown == led && (led
                    ? lost > 0.0F && Math.abs(paid - price) < 0.01F && focus == 0.2F && quarrel && TrainingDummy.isStunned(other)
                    : lost == 0.0F && (thorny || paid == 0.0F) && focus > 0.2F && !Redirect.isQuarrelling(attacker) && !Redirect.isQuarrelling(other));
                boolean over = true;
                if (led && quarrel) {
                    for (int tick = 0; tick < lasts; tick++) {
                        // In the tick before the last one they still keep to each other.
                        over &= tick < lasts - 1 || attacker.getTarget() == other;
                        Redirect.quarrelTick(attacker);
                        Redirect.quarrelTick(other);
                    }
                    over &= !Redirect.isQuarrelling(attacker) && !Redirect.isQuarrelling(other) && attacker.getTarget() == null && other.getTarget() == null;
                }
                if (!right || !over) {
                    wrong.add(style.id() + ", key " + (which[0] ? "on" : "up") + ", bar " + (which[1] ? "full" : "empty") + ", somebody beside " + which[2]
                        + ": parried " + parried + ", the other lost " + lost + ", the attacker lost " + pricked + " to the Thorns (" + (thorny ? thornsBack : 0.0F)
                        + "), paid " + paid + " of " + (led ? price : thorny ? thornsPrice : 0.0F) + ", Focus 0.2 and then " + focus
                        + ", the bow is shown " + shown + ", they quarrel " + quarrel + ", and it ends after its time " + over);
                }
                SkillKey.setHeld(player, false);
                attacker.discard();
                other.discard();
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A dodge key pressed a little too early is tried again, and comes with the skill key of the press: the client says so. With "Started skills go on" off the key of the moment counts. */
    @GameTest(template = "empty")
    public static void aDashPressedEarlyKeepsItsSkillKey(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean goesOn : new boolean[] {true, false}) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_quick_legs", FightingStyle.STEP_IN);
            ServerPlayer player = patch.getOriginal();
            SorceryPlayers.get(player).setCursedEnergy(SorceryConfig.ceTuning().capacity());
            SkillKey.setHeld(player, false);
            if (!goesOn) {
                TestSwitch.STARTED_GO_ON.flip(player);
            }
            CompoundTag arguments = new CompoundTag();
            StyleDodgeSkill.tellTheWay(arguments, true, 0.0F);
            StyleDodgeSkill.tellTheSkillKey(arguments, true);
            boolean begins = patch.getSkill(SkillSlots.DODGE).requestCasting(patch, arguments);
            boolean quick = plays(patch, SorceryDefense.quickDash(FightingStyle.STEP_IN));
            if (!goesOn) {
                TestSwitch.STARTED_GO_ON.flip(player);
            }
            StartedSkills.forget(player);
            leave(patch);
            if (!begins || quick != goesOn) {
                wrong.add((goesOn ? "" : "switched off: ") + "begins " + begins + ", quick " + quick);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The cursed dash (the author: "simply a faster dash"): with the skill key on and the price in the bar the dash of every style is
     * the quick one. It takes its price once, goes farther by the config's factor and lets him go sooner. With the key up, or with too
     * little energy, the plain dash comes and the bar keeps what it has.
     */
    @GameTest(template = "empty")
    public static void withEnergyTheDashIsQuick(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.QUICK_LEGS.price() * full;
        // The key on with a full bar, the key on with an empty bar, the key up with a full bar.
        boolean[][] cases = {{true, true}, {true, false}, {false, true}};
        for (FightingStyle style : FightingStyle.values()) {
            double plainBlocks = SorceryConfig.STYLE.defense(style).blocks(DefenseMove.DASH);
            int[] freeAfter = new int[cases.length];
            for (int which = 0; which < cases.length; which++) {
                boolean quick = cases[which][0] && cases[which][1];
                ServerPlayerPatch patch = fighter(helper, "sorcery_quick_legs", style);
                ServerPlayer player = patch.getOriginal();
                SorceryPlayers.get(player).setCursedEnergy(cases[which][1] ? full : 0.0F);
                SkillKey.setHeld(player, cases[which][0]);
                float before = SorceryPlayers.get(player).getCursedEnergy();
                AnimationAccessor<DefenseStep> expected = quick ? SorceryDefense.quickDash(style) : SorceryDefense.of(style).step(DefenseMove.DASH);
                boolean begins = dodgeKey(patch, DefenseMove.DASH) && plays(patch, expected);
                float paid = before - SorceryPlayers.get(player).getCursedEnergy();
                double goes = blocks(SpecialMoveGameTests.placeOf(patch, expected, expected.get().getTotalTime()), DefenseMove.DASH);
                double wanted = plainBlocks * (quick ? QuickLegs.farther() : 1.0F);
                while (freeAfter[which] < MORE_TICKS_THAN_ANY_CLIP && plays(patch, expected)
                        && patch.getAnimator().getPlayerFor(null).getElapsedTime() < expected.get().free()) {
                    patch.preTick();
                    freeAfter[which]++;
                }
                if (!begins || Math.abs(paid - (quick ? price : 0.0F)) > 0.01F || Math.abs(goes - wanted) > 0.05) {
                    wrong.add(style.id() + ", key " + (cases[which][0] ? "on" : "up") + ", bar " + (cases[which][1] ? "full" : "empty") + ": begins " + begins
                        + " (plays " + playing(patch) + "), paid " + paid + " of " + price + ", goes " + goes + " of " + wanted + " blocks");
                }
                SkillKey.setHeld(player, false);
                leave(patch);
            }
            if (freeAfter[0] >= freeAfter[2] || freeAfter[1] != freeAfter[2]) {
                wrong.add(style.id() + ": free after " + freeAfter[0] + " ticks of the quick dash, " + freeAfter[2] + " of the plain one, "
                    + freeAfter[1] + " with too little energy");
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The cursed dash aside: with the skill key on and the price in the bar the dodge to the left or right is the quick one, straight and past an enemy. The same way and at least
     * the same protection as the plain one, and he may punch sooner. The dodge back stays plain, and so does every dodge of whoever has
     * switched the quick ones off.
     */
    @GameTest(template = "empty")
    public static void withEnergyTheDodgeAsideIsOverSoonerAndProtectsAsLong(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float full = SorceryConfig.ceTuning().capacity();
        float price = EnergySkill.QUICK_LEGS.price() * full;
        for (FightingStyle style : FightingStyle.values()) {
            for (DefenseMove move : List.of(DefenseMove.LEFT, DefenseMove.RIGHT)) {
                int[] freeAfter = new int[2];
                int[] missedBlows = new int[2];
                for (int quick = 0; quick < 2; quick++) {
                    AnimationAccessor<DefenseStep> expected = quick == 1 ? SorceryDefense.quickDodge(style, move) : SorceryDefense.of(style).step(move);
                    ServerPlayerPatch patch = withEnergyAndTheKey(helper, style, quick == 1);
                    boolean begins = dodgeKey(patch, move) && plays(patch, expected);
                    float paid = full - SorceryPlayers.get(patch.getOriginal()).getCursedEnergy();
                    double goes = blocks(SpecialMoveGameTests.placeOf(patch, expected, expected.get().getTotalTime()), move);
                    double wanted = SorceryConfig.STYLE.defense(style).blocks(move);
                    if (!begins || Math.abs(paid - (quick == 1 ? price : 0.0F)) > 0.01F || Math.abs(goes - wanted) > 0.05) {
                        wrong.add(style.id() + " " + move + ", quick " + quick + ": begins " + begins + " (plays " + playing(patch) + "), paid " + paid
                            + " of " + price + ", goes " + goes + " of " + wanted + " blocks");
                    }
                    Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, -1.0);
                    DamageSource blow = zombie.damageSources().mobAttack(zombie);
                    boolean free = false;
                    boolean safe = true;
                    for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, expected); tick++) {
                        free |= patch.getEntityState().canBasicAttack();
                        freeAfter[quick] += free ? 0 : 1;
                        safe &= !patch.tryHurt(blow, 3.0F).resultType.dealtDamage();
                        missedBlows[quick] += safe ? 1 : 0;
                        patch.preTick();
                    }
                    zombie.discard();
                    SkillKey.setHeld(patch.getOriginal(), false);
                    leave(patch);
                }
                // A tick less may come out of the rounding.
                if (freeAfter[1] >= freeAfter[0] || missedBlows[1] < missedBlows[0] - 1) {
                    wrong.add(style.id() + " " + move + ": free after " + freeAfter[1] + " ticks, plain " + freeAfter[0] + "; safe for " + missedBlows[1] + ", plain " + missedBlows[0]);
                }
            }
            quickOnTheSlant(helper, style, price, wrong);
            ServerPlayerPatch back = withEnergyAndTheKey(helper, style, true);
            if (!dodgeKey(back, DefenseMove.BACK) || !plays(back, SorceryDefense.of(style).step(DefenseMove.BACK))) {
                wrong.add(style.id() + ": the dodge back plays " + playing(back));
            }
            SkillKey.setHeld(back.getOriginal(), false);
            leave(back);
            if (style == FightingStyle.STEP_IN) {
                // His second one goes straight aside also with "forward and aside", so it is quick too.
                ServerPlayerPatch two = withEnergyAndTheKey(helper, style, true);
                boolean first = dodgeKey(two, DefenseMove.LEFT);
                two.setStamina(two.getMaxStamina());
                two.playAnimationInstantly(Animations.EMPTY_ANIMATION);
                two.preTick();
                if (!first || !dodgeKey(two, DefenseMove.SLANT_RIGHT) || !plays(two, SorceryDefense.quickDodge(style, DefenseMove.RIGHT))) {
                    wrong.add(style.id() + ": the second one, forward and aside, plays " + playing(two));
                }
                SkillKey.setHeld(two.getOriginal(), false);
                leave(two);
            }
            {
                TestSwitch without = TestSwitch.QUICK_DODGES;
                ServerPlayerPatch plain = withEnergyAndTheKey(helper, style, true);
                without.flip(plain.getOriginal());
                boolean isPlain = dodgeKey(plain, DefenseMove.LEFT) && plays(plain, SorceryDefense.of(style).step(DefenseMove.LEFT));
                if (!isPlain || SorceryPlayers.get(plain.getOriginal()).getCursedEnergy() < full) {
                    wrong.add(style.id() + " with the switch " + without + " turned plays " + playing(plain) + " and has "
                        + SorceryPlayers.get(plain.getOriginal()).getCursedEnergy() + " energy");
                }
                without.flip(plain.getOriginal());
                SkillKey.setHeld(plain.getOriginal(), false);
                leave(plain);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Forward and aside with the key: past an enemy and with nobody there it is the quick one of the same way, with something in that way the quick one aside.
     * One price each time. Past an enemy the body has turned to him before he is free.
     */
    private static void quickOnTheSlant(GameTestHelper helper, FightingStyle style, float price, List<String> wrong) {
        for (DefenseMove move : List.of(DefenseMove.SLANT_LEFT, DefenseMove.SLANT_RIGHT)) {
            // With an enemy ahead, with nobody there, and over a hole.
            for (int which = 0; which < 3; which++) {
                ServerPlayerPatch patch = withEnergyAndTheKey(helper, style, true);
                ServerPlayer player = patch.getOriginal();
                smallFloor(player, which < 2);
                Mob zombie = which == 0 ? toughZombie(helper, 1.75) : null;
                AnimationAccessor<DefenseStep> expected = which == 0 ? SorceryDefense.quickSlantTo(style, move)
                    : SorceryDefense.quickDodge(style, which == 1 ? move : move.withoutSlant());
                float yaw = patch.getYRot();
                Vec3 begin = player.position();
                double blocks = SorceryConfig.STYLE.defense(style).blocks(move);
                Vec3 end = begin.add(SpecialPaths.ahead(yaw).scale(blocks)).add(StyleDefense.toTheRight(yaw).scale(blocks * move.side()));
                boolean begins = dodgeKey(patch, move) && plays(patch, expected);
                String played = playing(patch);
                float paid = SorceryConfig.ceTuning().capacity() - SorceryPlayers.get(player).getCursedEnergy();
                boolean free = false;
                float turned = 0.0F;
                for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, expected) && !free; tick++) {
                    patch.preTick();
                    AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
                    if (!playing.getAnimation().get().isLinkAnimation() && playing.getElapsedTime() > 0.02F) {
                        // He has looked for the enemy, and nobody moves a stand-in along his way.
                        player.setPos(end);
                    }
                    free = patch.getEntityState().canBasicAttack();
                    turned = free ? turned : Mth.wrapDegrees(patch.getYRot() - yaw);
                }
                if (!begins || Math.abs(paid - price) > 0.01F || !free || which == 0 && turned * move.side() > -20.0F) {
                    wrong.add(style.id() + " " + move + ", case " + which + ": plays " + played + ", paid " + paid + " of " + price + ", free " + free
                        + ", has turned by " + turned + " before that");
                }
                if (zombie != null) {
                    zombie.discard();
                }
                player.setPos(begin);
                smallFloor(player, false);
                SkillKey.setHeld(player, false);
                leave(patch);
            }
        }
    }

    /** A fighter of this style with a full bar. */
    private static ServerPlayerPatch withEnergyAndTheKey(GameTestHelper helper, FightingStyle style, boolean keyOn) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_quick_dodge", style);
        SorceryPlayers.get(patch.getOriginal()).setCursedEnergy(SorceryConfig.ceTuning().capacity());
        SkillKey.setHeld(patch.getOriginal(), keyOn);
        return patch;
    }

    /**
     * What the author asked for after he had played them: a dash is under way at once, and with somebody near it is as
     * quick and only ends sooner.
     */
    @GameTest(template = "empty")
    public static void aDashIsUnderWayAtOnce(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            AnimationAccessor<DefenseStep> dash = SorceryDefense.of(style).step(DefenseMove.DASH);
            float soon = drawnAhead(dash.get(), 0.15F);
            if (soon < 0.75F) {
                wrong.add(style.id() + ": after 0.15 s the dash has gone " + soon);
            }
            if (style == FightingStyle.BRACED) {
                continue; // He goes through whoever is there.
            }
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_near", style);
            Mob zombie = toughZombie(helper, 1.9);
            float first = SpecialMoveGameTests.wayOf(patch, dash, 0.05F);
            float whole = SpecialMoveGameTests.wayOf(patch, dash, dash.get().getTotalTime());
            zombie.discard();
            leave(patch);
            // He goes as much faster as his dash is longer than its drawing.
            double longer = SorceryConfig.STYLE.defense(style).blocks(DefenseMove.DASH) / DefenseNumbers.drawnDashBlocks(style);
            if (Math.abs(first - drawnAhead(dash.get(), 0.05F) * longer) > 0.02 || whole < 0.7F || whole > 1.0F) {
                wrong.add(style.id() + ", a zombie 1.9 blocks away: " + first + " in the first tick and " + whole + " in all");
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Everybody dodges about as far, and Folding furthest. Every dash and dodge, the second ones too, goes as many
     * blocks as the config says and has nearly all of its way behind it when he is free. The start value is the length it was drawn with,
     * but for the first dash, which goes as far as the hit out of a run.
     */
    @GameTest(template = "empty")
    public static void everyDodgeGoesAsFarAsTheConfigSays(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_far", style);
            for (DefenseMove move : DefenseMove.values()) {
                goesAsFarAs(patch, SorceryDefense.of(style).step(move).get(), SorceryConfig.STYLE.defenseBlocks(style, move), wrong);
                if (move.isSlant()) {
                    // The turn is only in the picture: the way is the same.
                    DefenseStep alone = SorceryDefense.of(style).step(move).get();
                    DefenseStep past = SorceryDefense.of(style).slantTo(move).get();
                    float same = alone.getCoord().getInterpolatedTranslation(alone.getTotalTime()).z - past.getCoord().getInterpolatedTranslation(past.getTotalTime()).z;
                    if (Math.abs(same) > 0.01F || Math.abs(alone.getTotalTime() - past.getTotalTime()) > 0.01F) {
                        wrong.add(style.id() + " " + move + ": past an enemy he goes " + same + " further than alone");
                    }
                }
                if (style == FightingStyle.FOLDING) {
                    goesAsFarAs(patch, SorceryDefense.second(move).get(), SorceryConfig.STYLE.secondDodgeBlocks(move), wrong);
                }
            }
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The author: "there is a choice, either to attack or just to make a small tactical manoeuvre and come closer. So they should have the same distance." In every
     * style the dash goes as far as the ordinary hit out of a run does until its blow is over, with nobody in the way.
     */
    @GameTest(template = "empty")
    public static void theDashGoesAsFarAsTheHitOutOfARun(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_as_far", style);
            AnimationAccessor<DefenseStep> dash = SorceryDefense.of(style).step(DefenseMove.DASH);
            // The run is reckoned at its full speed from the press on, a fifth of a block more than he really goes: hence the room below.
            double dashes = blocks(SpecialMoveGameTests.placeOf(patch, dash, dash.get().getTotalTime()), DefenseMove.DASH);
            if (!(SorceryStyleHits.of(style).sprint().get() instanceof SprintHit hit)) {
                wrong.add(style.id() + " has no charge for its hit out of a run");
            } else if (Math.abs(dashes - hit.blocksOfItsRun(patch)) > 0.25) {
                wrong.add(style.id() + ": the dash goes " + dashes + " blocks, the hit out of a run " + hit.blocksOfItsRun(patch));
            }
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void goesAsFarAs(ServerPlayerPatch patch, DefenseStep clip, ModConfigSpec.DoubleValue setting, List<String> wrong) {
        DefenseMove move = clip.move();
        Vec3f whole = clip.getCoord().getInterpolatedTranslation(clip.getTotalTime());
        double drawn = blocks(whole, move);
        if (move.isSlant() && Math.abs(Math.abs(whole.x) + whole.z) > 0.02) {
            wrong.add(clip.getRegistryName() + " is drawn " + -whole.z + " blocks forward and " + Math.abs(whole.x) + " aside");
        }
        boolean firstDash = move == DefenseMove.DASH && setting == SorceryConfig.STYLE.defenseBlocks(clip.style(), move);
        if (Math.abs(drawn - (firstDash ? DefenseNumbers.drawnDashBlocks(clip.style()) : setting.getDefault())) > 0.02) {
            wrong.add(clip.getRegistryName() + " is drawn " + drawn + " blocks long");
        }
        double before = setting.get();
        try {
            for (double wanted : new double[] {before, 1.0, before * 1.25}) {
                setting.set(wanted);
                double goes = blocks(SpecialMoveGameTests.placeOf(patch, clip.getAccessor(), clip.getTotalTime()), move);
                double whenFree = blocks(SpecialMoveGameTests.placeOf(patch, clip.getAccessor(), clip.free()), move);
                if (Math.abs(goes - wanted) > 0.05 || whenFree < 0.9 * wanted) {
                    wrong.add(clip.getRegistryName() + ", " + wanted + " asked for: he goes " + goes + ", and " + whenFree + " until he is free");
                }
            }
        } finally {
            setting.set(before);
        }
    }

    /**
     * Folding's double dodge: the key pressed again with a direction held, as soon as he is free, gives the
     * second move of that direction, whatever the first was. It costs more, begins with a moment in which he can be hit, and no
     * third one follows. Without a direction, without the stamina and in the other styles there is no second one.
     */
    @GameTest(template = "empty")
    public static void foldingDodgesTwiceInAnyDirection(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (DefenseMove first : DefenseMove.values()) {
            for (DefenseMove second : DefenseMove.values()) {
                ServerPlayerPatch patch = fighter(helper, "sorcery_defense_twice", FightingStyle.FOLDING);
                String what = first + ", then " + second;
                dodgeKey(patch, first);
                float before = patch.getStamina();
                boolean begins = false;
                for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && !begins; tick++) {
                    patch.preTick();
                    begins = dodgeKey(patch, second);
                }
                AnimationAccessor<DefenseStep> clip = SorceryDefense.second(second);
                if (!begins || !plays(patch, clip)) {
                    wrong.add(what + " plays " + playing(patch));
                    leave(patch);
                    continue;
                }
                float price = patch.getModifiedStaminaConsume(1.5F * SorceryConfig.STYLE.defense(FightingStyle.FOLDING).stamina(second));
                if (Math.abs(before - patch.getStamina() - price) > 0.01F) {
                    wrong.add(what + " cost " + (before - patch.getStamina()) + " and not " + price);
                }
                if (clip.get().protectsAt(patch, 0.05F) || !clip.get().protectsAt(patch, 0.2F)) {
                    wrong.add(what + ": protected at 0.05 s " + clip.get().protectsAt(patch, 0.05F) + ", at 0.2 s " + clip.get().protectsAt(patch, 0.2F));
                }
                patch.setStamina(patch.getMaxStamina());
                patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
                patch.preTick();
                if (leftOf(patch) != 0 || dodgeKey(patch, second) || dodgeKey(patch, DefenseMove.DASH)) {
                    wrong.add(what + ", then a third one");
                }
                leave(patch);
            }
        }
        ServerPlayerPatch tired = fighter(helper, "sorcery_defense_twice", FightingStyle.FOLDING);
        dodgeKey(tired, DefenseMove.BACK);
        tired.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        tired.preTick();
        boolean withNoKey = dodgeKeyAlone(tired);
        tired.setStamina(1.0F);
        boolean withoutStamina = dodgeKey(tired, DefenseMove.BACK);
        leave(tired);
        helper.assertTrue(!withNoKey && !withoutStamina, "a second one with no direction held " + withNoKey + ", without the stamina " + withoutStamina);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Whoever presses too late for the second of the pair waits (the author: "there is no limit on his dash
     * forward"). After one dash or dodge neither is let through or paid for, and no mark is left.
     */
    @GameTest(template = "empty")
    public static void foldingWaitsAfterEveryFirstMove(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double before = SorceryConfig.STYLE.foldingSecondWindow.get();
        try {
            // The world's clock stands still in a test. With no such moment every press comes too late.
            SorceryConfig.STYLE.foldingSecondWindow.set(0.0);
            for (DefenseMove first : DefenseMove.values()) {
                ServerPlayerPatch patch = fighter(helper, "sorcery_defense_too_late", FightingStyle.FOLDING);
                boolean begins = dodgeKey(patch, first);
                patch.setStamina(patch.getMaxStamina());
                patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
                patch.preTick();
                boolean dash = dodgeKey(patch, DefenseMove.DASH);
                boolean dodge = dodgeKey(patch, DefenseMove.LEFT);
                if (!begins || dash || dodge || leftOf(patch) != 0 || patch.getStamina() != patch.getMaxStamina()) {
                    wrong.add(first + " begins " + begins + ", then a dash " + dash + ", a dodge " + dodge + ", left " + leftOf(patch)
                        + ", paid " + (patch.getMaxStamina() - patch.getStamina()));
                }
                leave(patch);
            }
        } finally {
            SorceryConfig.STYLE.foldingSecondWindow.set(before);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Step-in has two dodges, the second only aside, and the dash beside them: "forward and aside" then goes straight aside, and back is not let
     * through. The marks of his stamina bar are told how many are left. Both go straight to the side; with the switch of the test menu off
     * back comes second too, and the one aside goes forward as well.
     */
    @GameTest(template = "empty")
    public static void stepInHasTwoDodges(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_two_aside", FightingStyle.STEP_IN);
        // Without a floor there is no way for a slant, and it would be a dodge aside anyway.
        smallFloor(patch.getOriginal(), true);
        List<Integer> left = new ArrayList<>(List.of(leftOf(patch)));
        for (DefenseMove move : List.of(DefenseMove.LEFT, DefenseMove.SLANT_RIGHT, DefenseMove.LEFT, DefenseMove.BACK, DefenseMove.DASH)) {
            patch.setStamina(patch.getMaxStamina());
            patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
            patch.preTick();
            // The world's clock stands still in a test, so none comes back.
            boolean third = left.size() == 3 || left.size() == 4;
            if (dodgeKey(patch, move) == third) {
                wrong.add("number " + left.size() + ", " + move + ": " + (third ? "a third one" : "not let through"));
            }
            if (move == DefenseMove.SLANT_RIGHT && !plays(patch, SorceryDefense.of(FightingStyle.STEP_IN).step(DefenseMove.RIGHT))) {
                wrong.add("forward and aside as the second one plays " + playing(patch));
            }
            left.add(leftOf(patch));
        }
        smallFloor(patch.getOriginal(), false);
        leave(patch);
        for (boolean asBefore : new boolean[] {false, true}) {
            ServerPlayerPatch other = fighter(helper, "sorcery_defense_two_aside", FightingStyle.STEP_IN);
            if (SideDodges.isOffForTest(other.getOriginal()) != asBefore) {
                SideDodges.toggleForTest(other.getOriginal());
            }
            boolean aside = dodgeKey(other, DefenseMove.LEFT);
            boolean drawn = plays(other, asBefore ? SorceryDefense.asideAndAhead(DefenseMove.LEFT) : SorceryDefense.of(FightingStyle.STEP_IN).step(DefenseMove.LEFT));
            other.setStamina(other.getMaxStamina());
            other.playAnimationInstantly(Animations.EMPTY_ANIMATION);
            other.preTick();
            boolean back = dodgeKey(other, DefenseMove.BACK);
            if (SideDodges.isOffForTest(other.getOriginal())) {
                SideDodges.toggleForTest(other.getOriginal());
            }
            leave(other);
            if (!aside || !drawn || back != asBefore) {
                wrong.add("as before " + asBefore + ": aside " + aside + ", its own clip " + drawn + ", then back " + back);
            }
        }
        for (FightingStyle style : FightingStyle.values()) {
            for (DefenseMove move : List.of(DefenseMove.LEFT, DefenseMove.RIGHT)) {
                DefenseStep step = SorceryDefense.of(style).step(move).get();
                float ahead = step.getCoord().getInterpolatedTranslation(step.getTotalTime()).z;
                if (Math.abs(ahead) > 0.03F) {
                    wrong.add(style.id() + " " + move + " takes him " + -ahead + " blocks forward");
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.assertTrue(left.equals(List.of(2, 1, 0, 0, 0, 0)), "dodges left: " + left);
        helper.succeed();
    }

    /**
     * The perfect dodge ({@code combat/defense/PerfectDodges}): a blow that goes past at the last moment gives back the stamina of the move and
     * ends its rest, so the same move is let through again at once. An arrow, a blow that comes late, a second blow past the same dodge
     * and the next dodge with no blow of his own in between give nothing. For Folding every blow he dodges counts. A dash in which blows
     * reach him, that of the plain and the braced style, gives nothing at all.
     */
    @GameTest(template = "empty")
    public static void aDodgeAtTheLastMomentGivesBackWhatItCost(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        PerfectDodgeRules.Tuning tuning = SorceryConfig.PERFECT_DODGE.tuning();
        float late = tuning.lastMomentSeconds() + 0.1F;
        for (FightingStyle style : FightingStyle.values()) {
            for (DefenseMove move : List.of(DefenseMove.LEFT, DefenseMove.DASH)) {
                ServerPlayerPatch patch = fighter(helper, "sorcery_defense_perfect", style);
                ServerPlayer player = patch.getOriginal();
                player.setData(SorceryAttachments.PERFECT_DODGE, new PerfectDodgeLimit());
                String what = style.id() + " " + move;
                DefenseStep step = SorceryDefense.of(style).step(move).get();
                float full = patch.getStamina();
                if (!dodgeKey(patch, move)) {
                    wrong.add(what + " was not let through");
                    leave(patch);
                    continue;
                }
                float paid = full - patch.getStamina();
                if (PerfectDodges.wentPast(patch, step, PerfectDodgeRules.Blow.SHOT, 0.0F)) {
                    wrong.add(what + ": an arrow made it a perfect dodge");
                }
                if (SorceryConfig.STYLE.defense(style).protectedSeconds(move) <= 0.0F) {
                    if (PerfectDodges.wentPast(patch, step, PerfectDodgeRules.Blow.HAND, 0.0F)) {
                        wrong.add(what + " protects from nothing and was a perfect dodge");
                    }
                    leave(patch);
                    continue;
                }
                boolean everyBlowCounts = style == FightingStyle.FOLDING;
                if (!everyBlowCounts && PerfectDodges.wentPast(patch, step, PerfectDodgeRules.Blow.HAND, late)) {
                    wrong.add(what + ": a blow " + late + " s into the move made it a perfect dodge");
                }
                if (Math.abs(patch.getStamina() + paid - full) > 0.01F) {
                    wrong.add(what + ": stamina came back for nothing");
                }
                boolean gaveBack = PerfectDodges.wentPast(patch, step, PerfectDodgeRules.Blow.HAND, everyBlowCounts ? late : 0.1F);
                boolean ownRest = move == DefenseMove.DASH && style != FightingStyle.FOLDING;
                boolean restIsOver = ownRest ? DodgesLeft.dashOf(patch, 0.0F).equals(Optional.of(DodgesLeft.Coming.BACK))
                    : DodgesLeft.of(patch, 0.0F).orElseThrow().allBack();
                if (!gaveBack || paid <= 0.0F || Math.abs(patch.getStamina() - full) > 0.01F || !restIsOver) {
                    wrong.add(what + ": perfect " + gaveBack + ", paid " + paid + ", stamina " + patch.getStamina() + " of " + full + ", rest over " + restIsOver);
                }
                if (PerfectDodges.wentPast(patch, step, PerfectDodgeRules.Blow.HAND, 0.0F)) {
                    wrong.add(what + ": the second blow past the same dodge gave back again");
                }
                patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
                patch.preTick();
                // The world's clock stands still in a test: without the perfect dodge this one would not be let through.
                if (!dodgeKey(patch, move)) {
                    wrong.add(what + ": the same move was not let through after a perfect dodge");
                } else if (PerfectDodges.wentPast(patch, step, PerfectDodgeRules.Blow.HAND, 0.0F)) {
                    wrong.add(what + ": the next one was perfect too, with no blow of his own in between");
                }
                player.setData(SorceryAttachments.PERFECT_DODGE, new PerfectDodgeLimit());
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The way of a real blow: one of battle mode goes past a dodge that has just begun, and what it cost is back and everybody near is told to draw it. The plain damage of a touch gives nothing. */
    @GameTest(template = "empty")
    public static void aBlowOfBattleModeMakesTheDodgePerfect(GameTestHelper helper) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_perfect_blow", FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        player.setData(SorceryAttachments.PERFECT_DODGE, new PerfectDodgeLimit());
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.0);
        DamageSource touch = zombie.damageSources().mobAttack(zombie);
        float full = patch.getStamina();
        boolean begun = dodgeKey(patch, DefenseMove.LEFT);
        float after = patch.getStamina();
        patch.tryHurt(touch, 3.0F);
        float afterTheTouch = patch.getStamina();
        SpecialFxPayload drawnBefore = SpecialFx.lastSent();
        patch.tryHurt(EpicFightDamageSources.fromVanillaDamageSource(touch), 3.0F);
        float afterTheBlow = patch.getStamina();
        SpecialFxPayload drawn = SpecialFx.lastSent();
        boolean isDrawn = drawn != drawnBefore && drawn.moment() == FxMoment.DODGED_IN_TIME && drawn.playerId() == player.getId()
            && drawn.targets().equals(List.of(zombie.getId()));
        zombie.discard();
        player.setData(SorceryAttachments.PERFECT_DODGE, new PerfectDodgeLimit());
        leave(patch);
        helper.assertTrue(begun && after < full && afterTheTouch == after && Math.abs(afterTheBlow - full) < 0.01F && isDrawn,
            "dodge begun " + begun + ", stamina " + full + ", then " + after + ", after a touch " + afterTheTouch + ", after a blow " + afterTheBlow + ", drawn " + isDrawn);
        helper.succeed();
    }

    /** A dodge that cost no stamina gives none: that of the server out of a parried shot nothing at all, that out of a stun only the dodges. */
    @GameTest(template = "empty")
    public static void aDodgeThatCostNothingGivesNoStamina(GameTestHelper helper) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_perfect_free", FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        player.setData(SorceryAttachments.PERFECT_DODGE, new PerfectDodgeLimit());
        AnimationAccessor<DefenseStep> clip = SorceryDefense.of(FightingStyle.DIVERGENT).step(DefenseMove.LEFT);
        patch.setStamina(5.0F);
        patch.playAnimationSynchronized(clip, 0.0F);
        boolean byItself = PerfectDodges.wentPast(patch, clip.get(), PerfectDodgeRules.Blow.HAND, 0.0F);
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        patch.preTick();
        SkillContainer dodge = patch.getSkill(SkillSlots.DODGE);
        dodge.getSkill().executeOnServer(dodge, StyleDodgeSkill.arguments(false, 0.0F, -90.0F));
        boolean outOfAStun = PerfectDodges.wentPast(patch, clip.get(), PerfectDodgeRules.Blow.HAND, 0.0F);
        float stamina = patch.getStamina();
        boolean isBack = DodgesLeft.of(patch, 0.0F).orElseThrow().allBack();
        player.setData(SorceryAttachments.PERFECT_DODGE, new PerfectDodgeLimit());
        leave(patch);
        helper.assertTrue(!byItself && outOfAStun && isBack && Math.abs(stamina - 5.0F) < 0.01F,
            "begun by the server: perfect " + byItself + "; out of a stun: perfect " + outOfAStun + ", dodges back " + isBack + ", stamina 5 became " + stamina);
        helper.succeed();
    }

    /** {@code /sorcery test perfect}: with the switch off a dodge at the last moment gives nothing back, and on it does again. */
    @GameTest(template = "empty")
    public static void theTestSwitchTakesThePerfectDodgeAway(GameTestHelper helper) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_perfect_off", FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        player.setData(SorceryAttachments.PERFECT_DODGE, new PerfectDodgeLimit());
        DefenseStep step = SorceryDefense.of(FightingStyle.DIVERGENT).step(DefenseMove.LEFT).get();
        boolean begun = dodgeKey(patch, DefenseMove.LEFT);
        boolean isOn = TestSwitch.PERFECT_DODGE.flip(player);
        boolean without = PerfectDodges.wentPast(patch, step, PerfectDodgeRules.Blow.HAND, 0.0F);
        boolean isOnAgain = TestSwitch.PERFECT_DODGE.flip(player);
        boolean with = PerfectDodges.wentPast(patch, step, PerfectDodgeRules.Blow.HAND, 0.0F);
        player.setData(SorceryAttachments.PERFECT_DODGE, new PerfectDodgeLimit());
        leave(patch);
        helper.assertTrue(begun && !isOn && !without && isOnAgain && with,
            "dodge begun " + begun + ", on after the first press " + isOn + ", perfect then " + without + ", on after the second " + isOnAgain + ", perfect then " + with);
        helper.succeed();
    }

    /**
     * Every dash has to come back: a second one is not let through and costs nothing, his dodges aside are free of that,
     * and the mark beside his stamina is told. Only Folding has no such mark: his second press here is the second of his pair.
     */
    @GameTest(template = "empty")
    public static void everyDashNeedsARest(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_dash_rest", style);
            boolean rests = style != FightingStyle.FOLDING;
            Optional<DodgesLeft.Coming> fresh = DodgesLeft.dashOf(patch, 0.0F);
            boolean first = dodgeKey(patch, DefenseMove.DASH);
            Optional<DodgesLeft.Coming> used = DodgesLeft.dashOf(patch, 0.0F);
            patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
            patch.preTick();
            float before = patch.getStamina();
            // The world's clock stands still in a test, so it is still the moment of the first dash.
            boolean again = dodgeKey(patch, DefenseMove.DASH);
            if (!first || again == rests || rests && patch.getStamina() != before) {
                wrong.add(style.id() + ": first dash " + first + ", at once again " + again + ", paid " + (before - patch.getStamina()));
            }
            // The rest and what is left of the dash itself: it counts from the end.
            float seconds = SorceryConfig.STYLE.restSeconds(style, DefenseMove.DASH) + SorceryDefense.of(style).step(DefenseMove.DASH).get().free();
            if (!fresh.equals(rests ? Optional.of(DodgesLeft.Coming.BACK) : Optional.empty())
                    || used.isPresent() != rests || rests && (used.get().done() != 0.0F || Math.abs(used.get().seconds() - seconds) > 0.1F)) {
                wrong.add(style.id() + ": the mark is told " + fresh + " and then " + used);
            }
            if (rests && !dodgeKey(patch, DefenseMove.LEFT)) {
                wrong.add("no dodge aside after the dash");
            }
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** In creative mode a dash and a dodge cost nothing, but whoever tries the rests there has them too (the author tests in it). */
    @GameTest(template = "empty")
    public static void inCreativeModeHeRestsToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (DefenseMove move : List.of(DefenseMove.DASH, DefenseMove.BACK)) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_creative", FightingStyle.DIVERGENT);
            patch.getOriginal().gameMode.changeGameModeForPlayer(GameType.CREATIVE);
            boolean first = dodgeKey(patch, move);
            patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
            patch.preTick();
            boolean again = dodgeKey(patch, move);
            patch.getOriginal().gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
            leave(patch);
            if (!first || again) {
                wrong.add(move + " " + first + ", at once again " + again);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static int leftOf(ServerPlayerPatch patch) {
        return DodgesLeft.of(patch, 0.0F).orElseThrow().left();
    }

    /** Blocks in the direction of this move. In a loaded clip "forward" is minus z. */
    private static double blocks(Vec3f way, DefenseMove move) {
        return switch (move) {
            case DASH -> -way.z;
            case BACK -> way.z;
            // As far forward as aside, on the whole; on the way one may run ahead of the other.
            case SLANT_LEFT, SLANT_RIGHT -> (Math.abs(way.x) - way.z) / 2.0;
            case LEFT, RIGHT -> Math.abs(way.x);
        };
    }

    /** Blocks ahead until then, as drawn. In a loaded clip "forward" is minus z. */
    private static float drawnAhead(DefenseStep clip, float until) {
        return -clip.getCoord().getInterpolatedTranslation(until).z;
    }

    /**
     * Step-in's dash cracks as many blocks under the foot that pushes off as the config says, once, and only in the
     * picture: no block changes. Not in the air and not over a hole, and no other dash or dodge of any style cracks the floor
     * (the author: "only when he moves forward").
     */
    @GameTest(template = "empty")
    public static void theFloorCracksUnderStepInWhenHeDashes(GameTestHelper helper) {
        // A joined player, because only a client is told of the cracks.
        ServerPlayer player = TestPlayers.join(helper);
        SorceryPlayers.get(player).awaken();
        List<BlockPos> floor = BlockPos.betweenClosedStream(0, 0, 0, 2, 0, 2).map(BlockPos::immutable).toList();
        floor.forEach(block -> helper.setBlock(block, Blocks.STONE));
        helper.runAfterDelay(20, () -> {
            ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
            AnimationAccessor<DefenseStep> dashOfStepIn = SorceryDefense.of(FightingStyle.STEP_IN).step(DefenseMove.DASH);
            List<SpecialFxPayload> dash = cracksOf(patch, dashOfStepIn, true);
            List<String> others = new ArrayList<>();
            for (FightingStyle style : FightingStyle.values()) {
                for (DefenseMove move : DefenseMove.values()) {
                    if (style != FightingStyle.STEP_IN || move != DefenseMove.DASH) {
                        cracksOf(patch, SorceryDefense.of(style).step(move), true).forEach(crack -> others.add(style.id() + " " + move));
                    }
                    if (style == FightingStyle.FOLDING) {
                        cracksOf(patch, SorceryDefense.second(move), true).forEach(crack -> others.add("the second " + move));
                    }
                }
            }
            cracksOf(patch, SorceryDefense.dashRound(), true).forEach(crack -> others.add("the dash round an enemy"));
            int inTheAir = cracksOf(patch, dashOfStepIn, false).size();
            boolean whole = floor.stream().allMatch(block -> helper.getBlockState(block).is(Blocks.STONE));
            floor.forEach(block -> helper.setBlock(block, Blocks.AIR));
            int overAHole = cracksOf(patch, dashOfStepIn, true).size();

            helper.assertTrue(dash.size() == 1, "in the dash the floor cracks " + dash.size() + " times");
            helper.assertTrue(Math.round(dash.getFirst().reach()) == SorceryConfig.STYLE.stepInDashCrackBlocks.get(),
                "the clients are told of " + dash.getFirst().reach() + " blocks");
            BlockPos under = BlockPos.containing(dash.getFirst().x(), dash.getFirst().y(), dash.getFirst().z());
            helper.assertTrue(floor.stream().map(helper::absolutePos).anyMatch(under::equals), "the crack is at " + under + ", not in the floor");
            helper.assertTrue(others.isEmpty(), "the floor cracks in " + String.join(", ", others) + " too");
            helper.assertTrue(inTheAir == 0 && overAHole == 0, "cracks in the air " + inTheAir + ", over a hole " + overAHole);
            helper.assertTrue(whole, "the crack broke a block");
            helper.succeed();
        });
    }

    /** Plays this move to its end on the spot. What were the clients told about the floor? */
    private static List<SpecialFxPayload> cracksOf(ServerPlayerPatch patch, AnimationAccessor<DefenseStep> clip, boolean onTheFloor) {
        ServerPlayer player = patch.getOriginal();
        TestPlayers.forgetReceived(player);
        player.setOnGround(onTheFloor);
        patch.playAnimationInstantly(clip);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, clip); tick++) {
            patch.preTick();
        }
        return TestPlayers.received(player, SpecialFxPayload.class).stream().filter(sent -> sent.moment() == FxMoment.FLOOR_CRACKED).toList();
    }

    /** Step-in's dodge does not break the series: after the first punch and a dodge comes the second. Plain begins anew. */
    @GameTest(template = "empty")
    public static void onlyStepInKeepsTheSeriesThroughADodge(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : List.of(FightingStyle.STEP_IN, FightingStyle.DIVERGENT)) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_series", style);
            boolean first = punch(patch) && plays(patch, SorceryStyleHits.of(style).combo().get(0));
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && !dodgeKey(patch, DefenseMove.LEFT); tick++) {
                patch.preTick();
            }
            boolean dodged = plays(patch, SorceryDefense.of(style).step(DefenseMove.LEFT));
            punchAsSoonAsItMay(patch);
            int expected = style == FightingStyle.STEP_IN ? 1 : 0;
            if (!first || !dodged || !plays(patch, SorceryStyleHits.of(style).combo().get(expected))) {
                wrong.add(style.id() + ": first punch " + first + ", dodge " + dodged + ", then " + playing(patch));
            }
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Nobody can dodge back again at once, also not Step-in, whose second one is for the side, and nobody pays for the try. The dash is free of that, and so is
     * Folding's second one, which needs a direction.
     */
    @GameTest(template = "empty")
    public static void aHeavyDodgeNeedsARest(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_defense_rest", style);
            float full = patch.getStamina();
            // What the stamina bar of his client marks.
            float marked = StyleDodgeSkill.dodgePrice(patch);
            boolean freshAndResting = StyleDodgeSkill.isResting(patch);
            dodgeKey(patch, DefenseMove.BACK);
            if (Math.abs(full - patch.getStamina() - marked) > 0.01F || freshAndResting
                    || StyleDodgeSkill.isResting(patch) != (style == FightingStyle.DIVERGENT || style == FightingStyle.BRACED)) {
                wrong.add(style.id() + ": the bar marks " + marked + ", the dodge cost " + (full - patch.getStamina())
                    + ", resting before it " + freshAndResting + " and after it " + StyleDodgeSkill.isResting(patch));
            }
            patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
            patch.preTick();
            float before = patch.getStamina();
            // The world's clock stands still in a test, so it is still the moment of the first dodge.
            boolean again = dodgeKeyAlone(patch);
            if (again || patch.getStamina() != before || !dodgeKey(patch, DefenseMove.DASH)) {
                wrong.add(style.id() + ": dodged again " + again + ", paid " + (before - patch.getStamina()));
            }
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // When he may dodge after his own blows
    // =====================================================================

    /** The specials the dodge is tried after: two of each style that he begins on the floor. */
    private static List<SpecialMove> specialsOf(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> List.of(SpecialMove.TWO_HAND_PUSH, SpecialMove.BACK_KICK);
            case STEP_IN -> List.of(SpecialMove.LIVER_BLOW, SpecialMove.RISING_UPPERCUT);
            case BRACED -> List.of(SpecialMove.GROUND_BLOW, SpecialMove.SIDE_SWEEP);
            case FOLDING -> List.of(SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_HEADBUTT);
        };
    }

    /**
     * Strikes once and presses the dodge key in every tick from then on, as Epic Fight repeats a press that came early.
     *
     * @param special null for the first hit of the series
     * @return what was wrong, or nothing
     */
    private static Optional<String> dodgesAfter(GameTestHelper helper, FightingStyle style, @Nullable SpecialMove special, boolean atSomebody, DefenseMove way) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_after", style);
        Mob enemy = !atSomebody ? null : special == null ? SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.8)
            : SpecialMoveGameTests.putBefore(helper, EntityType.HUSK, special, 0.8);
        if (enemy != null) {
            enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            enemy.setHealth(200.0F);
        }
        // There is no floor here, so a slant is the dodge aside.
        AnimationAccessor<DefenseStep> step = SorceryDefense.of(style).step(way.withoutSlant());
        String what = style.id() + ", " + (special == null ? "first hit" : special.id()) + (atSomebody ? " that hit, " : " at nobody, ") + way;
        int struck = -1;
        int free = -1;
        int dodged = -1;
        if (special == null) {
            patch.playAnimationInstantly(SorceryStyleHits.of(style).combo().getFirst());
        } else {
            SpecialMoves.start(patch, special);
        }
        for (int tick = 1; tick < 2 * MORE_TICKS_THAN_ANY_CLIP && dodged < 0; tick++) {
            float health = enemy == null ? 0.0F : enemy.getHealth();
            patch.preTick();
            SpecialMoves.tick(patch);
            struck = enemy != null && enemy.getHealth() < health ? tick : struck;
            free = free < 0 && patch.getEntityState().canUseSkill() ? tick : free;
            dodged = dodgeKey(patch, way) ? tick : -1;
        }
        boolean right = plays(patch, step);
        String playing = playing(patch);
        if (enemy != null) {
            enemy.discard();
        }
        for (int tick = 0; tick < 2 * MORE_TICKS_THAN_ANY_CLIP; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
        leave(patch);
        LOGGER.info("Dodge after {}: {} s after the key, {} s after the blow", what, dodged * TICK, struck < 0 ? "-" : (dodged - struck) * TICK);
        return dodged > 0 && dodged == free && right && atSomebody == struck > 0 ? Optional.empty()
            : Optional.of(what + ": struck in tick " + struck + ", free in " + free + ", dodged in " + dodged + ", plays " + playing);
    }

    /**
     * After a hit, after a special that hit and after one that met nobody: the dodge key begins the dash or dodge of the style in the very
     * tick in which he is free again, whichever way he goes. When that is stands in the log.
     */
    @GameTest(template = "empty")
    public static void aDodgeBeginsAsSoonAsHisBlowLetsHimGo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (DefenseMove way : DefenseMove.values()) {
                dodgesAfter(helper, style, null, true, way).ifPresent(wrong::add);
            }
            for (SpecialMove special : specialsOf(style)) {
                for (boolean atSomebody : new boolean[] {true, false}) {
                    for (DefenseMove way : DefenseMove.values()) {
                        dodgesAfter(helper, style, special, atSomebody, way).ifPresent(wrong::add);
                    }
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** With a weapon in hand the key is Epic Fight's Step, forward and backward, at Epic Fight's price. */
    @GameTest(template = "empty")
    public static void withAWeaponTheKeyIsEpicFightsStep(GameTestHelper helper) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_sword", FightingStyle.FOLDING);
        patch.getOriginal().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        float before = patch.getStamina();
        boolean started = dodgeKey(patch, DefenseMove.LEFT);
        boolean step = plays(patch, Animations.BIPED_STEP_FORWARD);
        String played = playing(patch);
        float paid = before - patch.getStamina();
        float price = patch.getModifiedStaminaConsume(3.0F);
        float marked = StyleDodgeSkill.dodgePrice(patch);
        boolean resting = StyleDodgeSkill.isResting(patch);
        leave(patch);
        helper.assertTrue(started && step, "with a sword the key plays " + played);
        helper.assertTrue(Math.abs(paid - price) < 0.01F, "with a sword the step costs " + paid + " and not " + price);
        helper.assertTrue(marked == price && !resting, "with a sword the stamina bar marks " + marked + ", resting " + resting);
        helper.succeed();
    }

    /** The guard of the plain style stays up in the dash: a blow from the front is stopped and opens the answer, one from behind hits. */
    @GameTest(template = "empty")
    public static void thePlainStyleDashesBehindItsGuard(GameTestHelper helper) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_shield_dash", FightingStyle.DIVERGENT);
        Mob ahead = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
        Mob behind = SpecialMoveGameTests.put(helper, EntityType.HUSK, -1.2);
        dodgeKey(patch, DefenseMove.DASH);
        float stamina = patch.getStamina();
        boolean fromBehind = patch.tryHurt(behind.damageSources().mobAttack(behind), 3.0F).resultType.dealtDamage();
        boolean openTooEarly = isOpen(patch.getOriginal());
        boolean fromAhead = patch.tryHurt(ahead.damageSources().mobAttack(ahead), 3.0F).resultType.dealtDamage();
        boolean open = isOpen(patch.getOriginal());
        boolean free = patch.getStamina() == stamina;
        boolean dashes = plays(patch, SorceryDefense.of(FightingStyle.DIVERGENT).step(DefenseMove.DASH));
        ahead.discard();
        behind.discard();
        leave(patch);
        helper.assertTrue(fromBehind && !openTooEarly, "a blow from behind was stopped in the dash");
        helper.assertTrue(!fromAhead && open && free, "from the front: hit " + fromAhead + ", answer open " + open + ", at no cost " + free);
        helper.assertTrue(dashes, "the blocked blow broke the dash off");
        helper.succeed();
    }

    /** Braced: the recoil of his block shoves the one in front of him and not the one behind, and his dash pushes somebody in its way aside. */
    @GameTest(template = "empty")
    public static void bracedMakesRoom(GameTestHelper helper) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_rock", FightingStyle.BRACED);
        Mob ahead = toughZombie(helper, 1.2);
        Mob behind = toughZombie(helper, -1.2);
        AnimationAccessor<? extends StaticAnimation> recoil = SorceryDefense.of(FightingStyle.BRACED).recoil();
        patch.playAnimationInstantly(recoil);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, recoil); tick++) {
            patch.preTick();
        }
        double shoved = ahead.getDeltaMovement().z;
        double behindMoved = behind.getDeltaMovement().horizontalDistance();
        float lost = 200.0F - ahead.getHealth();
        ahead.discard();
        behind.discard();
        leave(patch);

        patch = fighter(helper, "sorcery_defense_rock", FightingStyle.BRACED);
        Mob inTheWay = toughZombie(helper, 1.0);
        inTheWay.setPos(inTheWay.getX() + 0.3, inTheWay.getY(), inTheWay.getZ());
        AnimationAccessor<DefenseStep> dash = SorceryDefense.of(FightingStyle.BRACED).step(DefenseMove.DASH);
        dodgeKey(patch, DefenseMove.DASH);
        boolean unstoppable = patch.getOriginal().hasEffect(EpicFightMobEffects.STUN_IMMUNITY);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, dash); tick++) {
            patch.preTick();
        }
        Vec3 barged = inTheWay.getDeltaMovement();
        inTheWay.discard();
        leave(patch);
        helper.assertTrue(shoved > 0.05 && behindMoved == 0.0 && lost == 0.0F,
            "the shove: ahead " + shoved + ", behind " + behindMoved + ", health lost " + lost);
        helper.assertTrue(unstoppable, "a blow stops his dash");
        helper.assertTrue(barged.x > 0.05 && Math.abs(barged.z) < 0.02, "the dash pushed him " + barged + " and not aside");
        helper.succeed();
    }

    /**
     * Folding: the first dash goes straight at the enemy and does not turn him. The second one right after a dash or a
     * dodge goes round the enemy, when there is a floor behind him, and the body turns by half a circle, to where the enemy is by then: this
     * one steps half a block aside. It counts as every second one: it costs more and no third one follows. A blow that misses in a dodge opens the leap back at the enemy.
     */
    @GameTest(template = "empty")
    public static void foldingGoesRoundAndComesBack(GameTestHelper helper) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_round", FightingStyle.FOLDING);
        ServerPlayer player = patch.getOriginal();
        floor(player, true);
        Mob zombie = toughZombie(helper, 1.4);
        float yaw = patch.getYRot();
        AnimationAccessor<DefenseStep> plain = SorceryDefense.of(FightingStyle.FOLDING).step(DefenseMove.DASH);
        boolean straightFirst = dodgeKey(patch, DefenseMove.DASH) && plays(patch, plain);
        float turnedByTheFirst = 0.0F;
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, plain); tick++) {
            patch.preTick();
            turnedByTheFirst = Math.max(turnedByTheFirst, Math.abs(Mth.wrapDegrees(patch.getYRot() - yaw)));
        }
        float before = patch.getStamina();
        boolean round = dodgeKey(patch, DefenseMove.DASH) && plays(patch, SorceryDefense.dashRound());
        float paid = before - patch.getStamina();
        float price = patch.getModifiedStaminaConsume(SorceryConfig.STYLE.foldingSecondStamina.get().floatValue()
            * SorceryConfig.STYLE.defense(FightingStyle.FOLDING).stamina(DefenseMove.DASH));
        boolean openAtFirst = !SorceryDefense.dashRound().get().protectsAt(patch, 0.05F) && SorceryDefense.dashRound().get().protectsAt(patch, 0.2F);
        int leftAfterIt = leftOf(patch);
        String played = playing(patch);
        // A stand-in is not moved by his clips: he is put where the way ends.
        Vec3 behind = zombie.position().scale(2.0).subtract(player.position());
        // The farthest, not the last: once he is free the body follows the player's view, which only his own client turns.
        float turned = 0.0F;
        float looksPast = 180.0F;
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, SorceryDefense.dashRound()); tick++) {
            if (tick == 4) {
                player.setPos(behind.x, player.getY(), behind.z);
                zombie.setPos(zombie.getX() + 0.5, zombie.getY(), zombie.getZ());
            }
            patch.preTick();
            float now = Math.abs(Mth.wrapDegrees(patch.getYRot() - yaw));
            if (now > turned + 90.0F) {
                looksPast = Math.abs(Mth.wrapDegrees(TurnRound.yawTo(player.position(), zombie.position()) - patch.getYRot()));
            }
            turned = Math.max(turned, now);
        }
        zombie.discard();
        leave(patch);

        // After a dodge the dash is a second one too.
        patch = fighter(helper, "sorcery_defense_round", FightingStyle.FOLDING);
        Mob afterADodge = toughZombie(helper, 1.4);
        dodgeKey(patch, DefenseMove.LEFT);
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        patch.preTick();
        boolean roundAfterADodge = dodgeKey(patch, DefenseMove.DASH) && plays(patch, SorceryDefense.dashRound());
        String afterADodgePlayed = playing(patch);
        afterADodge.discard();
        leave(patch);

        floor(player, false);

        patch = fighter(helper, "sorcery_defense_round", FightingStyle.FOLDING);
        Mob striker = toughZombie(helper, 0.0);
        striker.setPos(striker.getX() + 1.5, striker.getY(), striker.getZ());
        dodgeKey(patch, DefenseMove.BACK);
        patch.tryHurt(striker.damageSources().mobAttack(striker), 3.0F);
        SpecialMove next = patch.getOriginal().getData(SorceryAttachments.CHASE).next();
        SpecialMoves.start(patch, SpecialMove.CHASE_FORWARD);
        // At +x, which is to the left of somebody who looks along +z.
        float turnedTo = Mth.wrapDegrees(patch.getYRot());
        striker.discard();
        leave(patch);
        helper.assertTrue(straightFirst && turnedByTheFirst < 1.0F, "the first dash at a zombie goes straight: " + straightFirst + ", and turns him by " + turnedByTheFirst);
        helper.assertTrue(round, "with a zombie ahead the second dash plays " + played);
        helper.assertTrue(Math.abs(paid - price) < 0.01F && openAtFirst && leftAfterIt == 0,
            "the dash round him costs " + paid + " and not " + price + ", leaves him open at first " + openAtFirst + ", and " + leftAfterIt + " more");
        helper.assertTrue(roundAfterADodge, "with a zombie ahead the dash after a dodge plays " + afterADodgePlayed);
        helper.assertTrue(turned > 150.0F, "in the dash round him the body turns by " + turned);
        helper.assertTrue(looksPast < 5.0F, "after the dash round him the body looks past him by " + looksPast);
        helper.assertTrue(Math.abs(turnedTo + 90.0F) < 1.0F, "the leap back goes to " + turnedTo + " and not to -90, where the zombie stands");
        helper.assertTrue(next == SpecialMove.CHASE_FORWARD, "after a blow that missed the special key gives " + next);
        helper.succeed();
    }

    /**
     * Folding's dash forward runs through small enemies (the author: "against slimes"). Five slimes in a row are off their feet, unhurt
     * and out of the way, and their touch does not hurt him; they shorten neither dash. A zombie stops the first one as before, also with slimes
     * around him, and a big slime does. The second one goes round the zombie although a slime stands before him. A dodge knocks nobody over.
     */
    @GameTest(template = "empty")
    public static void foldingRunsThroughSmallEnemies(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = fighter(helper, "sorcery_defense_crowd", FightingStyle.FOLDING);
        ServerPlayer player = patch.getOriginal();
        Vec3 start = player.position();
        floor(player, true);
        AnimationAccessor<DefenseStep> dash = SorceryDefense.of(FightingStyle.FOLDING).step(DefenseMove.DASH);
        AnimationAccessor<DefenseStep> again = SorceryDefense.second(DefenseMove.DASH);
        float whole = wayOf(patch, dash);
        float wholeAgain = wayOf(patch, again);

        List<Slime> row = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            row.add(slime(helper, i % 2 == 0 ? 2 : 1, i % 2 == 0 ? 0.2 : -0.2, 0.8 + 0.6 * i));
        }
        if (wayOf(patch, dash) != whole || wayOf(patch, again) != wholeAgain) {
            wrong.add("slimes shorten the dash to " + wayOf(patch, dash) + " and the second one to " + wayOf(patch, again));
        }
        boolean begins = dodgeKey(patch, DefenseMove.DASH);
        // A stand-in is not moved by his clips.
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, dash); tick++) {
            patch.preTick();
            player.setPos(start.add(0.0, 0.0, Math.min(whole, tick * 0.5)));
        }
        for (Slime slime : row) {
            boolean aside = slime.getDeltaMovement().x * (slime.getX() - start.x) > 0.0;
            if (!HeldStill.isHeld(slime) || slime.getHealth() != slime.getMaxHealth() || !aside) {
                wrong.add("slime " + row.indexOf(slime) + ": held " + HeldStill.isHeld(slime) + ", health " + slime.getHealth() + ", slides " + slime.getDeltaMovement());
            }
        }
        float health = player.getHealth();
        Slime last = row.get(4);
        player.setPos(last.position());
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        patch.preTick();
        last.playerTouch(player);
        if (!begins || player.getHealth() != health) {
            wrong.add("begins " + begins + ", a slime he knocked over hurt him by " + (health - player.getHealth()));
        }
        row.forEach(Slime::discard);
        player.setPos(start);
        leave(patch);

        patch = fighter(helper, "sorcery_defense_crowd", FightingStyle.FOLDING);
        Slime before = slime(helper, 1, 0.0, 0.7);
        Slime beside = slime(helper, 2, 1.0, 1.4);
        Mob zombie = toughZombie(helper, 1.4);
        float toTheZombie = wayOf(patch, dash);
        dodgeKey(patch, DefenseMove.LEFT);
        for (int tick = 0; tick < 3; tick++) {
            patch.preTick();
        }
        boolean byADodge = HeldStill.isHeld(before) || HeldStill.isHeld(beside);
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        patch.preTick();
        boolean round = dodgeKey(patch, DefenseMove.DASH) && plays(patch, SorceryDefense.dashRound());
        String played = playing(patch);
        for (int tick = 0; tick < 4; tick++) {
            patch.preTick();
        }
        if (Math.abs(toTheZombie - 0.3F) > 0.05F || byADodge || !round || !HeldStill.isHeld(before)) {
            wrong.add("with a zombie among slimes: the first dash goes " + toTheZombie + ", a dodge knocks over " + byADodge + ", the second dash plays "
                + played + ", the slime before him is held " + HeldStill.isHeld(before));
        }
        if (HoldStun.stunLeft(zombie) > 0) {
            wrong.add("the dash stunned the zombie");
        }
        List.of(before, beside, zombie).forEach(Mob::discard);
        leave(patch);

        Slime big = slime(helper, 4, 0.0, 2.5);
        float toTheBigOne = wayOf(patch, dash);
        big.discard();
        floor(player, false);
        if (Math.abs(toTheBigOne - 1.4F) > 0.05F) {
            wrong.add("a big slime stops him after " + toTheBigOne);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static float wayOf(ServerPlayerPatch patch, AnimationAccessor<DefenseStep> dash) {
        return -SpecialMoveGameTests.placeOf(patch, dash, dash.get().getTotalTime()).z;
    }

    private static Slime slime(GameTestHelper helper, int size, double toTheLeft, double ahead) {
        Slime slime = SpecialMoveGameTests.put(helper, EntityType.SLIME, ahead);
        slime.setSize(size, true);
        slime.setPos(slime.position().add(toTheLeft, 0.0, 0.0));
        slime.setDeltaMovement(Vec3.ZERO);
        return slime;
    }

    private static void floor(ServerPlayer player, boolean floor) {
        floor(player, 3, 4, floor);
    }

    /** As far as a dodge goes. */
    private static void smallFloor(ServerPlayer player, boolean floor) {
        floor(player, 2, 2, floor);
    }

    private static void floor(ServerPlayer player, int aside, int ahead, boolean floor) {
        BlockPos under = player.blockPosition().below();
        for (BlockPos at : BlockPos.betweenClosed(under.offset(-aside, 0, -ahead), under.offset(aside, 0, ahead))) {
            player.level().setBlockAndUpdate(at, (floor ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        }
    }
}
