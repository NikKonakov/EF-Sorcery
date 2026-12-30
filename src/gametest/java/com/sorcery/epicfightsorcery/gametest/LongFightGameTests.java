package com.sorcery.epicfightsorcery.gametest;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.rules.HeldStill;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;
import java.util.TreeSet;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of a long fight, one for each style. A real survival player presses the keys of the mod at random while mobs attack him. Nobody knows what
 * comes out, and nothing in particular is asked for, only what must hold whatever he does: his meters stay in their limits, he and his enemies can always
 * move again after a while, and when it is over nothing of it is left on him.
 * <p>
 * The other tests play short scenes that somebody thought of. This one is for those nobody did.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LongFightGameTests {
    private LongFightGameTests() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Four minutes of the game; the check plays them as fast as it can. */
    private static final int FIGHT_TICKS = 4800;
    /** Afterwards he does nothing for so long. Longer than the Zone and every rest last. */
    private static final int REST_TICKS = 900;
    /** Before it he stands ready for so long, and what he is like then is what he has to be like again. */
    private static final int BEFORE_TICKS = 100;
    /** Until the world out there is loaded: that takes real time, and in a second thousands of ticks go by. */
    private static final int WAKING_TICKS = 20000;
    private static final int ALL_TICKS = WAKING_TICKS + BEFORE_TICKS + FIGHT_TICKS + REST_TICKS + 100;
    /**
     * Nobody lies, reels or waits for the end of a move longer than this without a moment in between. For the player it counts from the last blow that met him: two
     * golems that take turns hold him for as long as they like, and that is the fight and not a lock that forgets to open.
     */
    private static final int LONGEST_LOCK = 200;
    private static final int LONGEST_STUN = 300;
    /** The stun of a golem's blow is over by then. */
    private static final int OF_ANOTHERS_BLOW = 60;
    private static final int ENEMIES = 3;
    /**
     * So often he sets out for a Black Flash: until he is in the Zone, or for half of that time, his gauge and his Focus stay full, he keeps the energy key down and
     * he takes the special that can be one as soon as a key gives it. With keys at random alone he would hardly ever have one. Before his first Zone he does not give up.
     */
    private static final int BLACK_FLASH_EVERY = 1200;
    private static final double CLOSE = 1.5;
    private static final double TOO_FAR = 14.0;
    /** So far from the room of the test. */
    private static final double ASIDE = 24.0;
    private static final double ENOUGH_HEALTH = 200.0;
    private static final float A_LITTLE = 0.001F;

    @GameTest(template = "empty", batch = "sorcery_long_fight_base", timeoutTicks = ALL_TICKS)
    public static void aLongFightLeavesNothingBehindBase(GameTestHelper helper) {
        new Fight(helper, FightingStyle.DIVERGENT).begins();
    }

    @GameTest(template = "empty", batch = "sorcery_long_fight_brawler", timeoutTicks = ALL_TICKS)
    public static void aLongFightLeavesNothingBehindBrawler(GameTestHelper helper) {
        new Fight(helper, FightingStyle.STEP_IN).begins();
    }

    @GameTest(template = "empty", batch = "sorcery_long_fight_powerhouse", timeoutTicks = ALL_TICKS)
    public static void aLongFightLeavesNothingBehindPowerhouse(GameTestHelper helper) {
        new Fight(helper, FightingStyle.BRACED).begins();
    }

    @GameTest(template = "empty", batch = "sorcery_long_fight_trickster", timeoutTicks = ALL_TICKS)
    public static void aLongFightLeavesNothingBehindTrickster(GameTestHelper helper) {
        new Fight(helper, FightingStyle.FOLDING).begins();
    }

    private static final class Fight {
        private final GameTestHelper helper;
        private final FightingStyle style;
        private final ServerPlayer player;
        private final Vec3 middle;
        /** The same keys in every run. What the enemies do differs all the same. */
        private final Random random;
        private final List<Mob> enemies = new ArrayList<>();
        private final Map<Mob, Integer> stunnedSince = new HashMap<>();
        private final Deque<String> lastKeys = new ArrayDeque<>();
        private final Map<String, Integer> moves = new TreeMap<>();
        private Map<String, Double> before = Map.of();
        private String moveBefore = "";
        private int tick;
        private int lockedFor;
        private int hurtBefore;
        private int longestLock;
        private String longestLockIn = "";
        private int longestStun;
        private int guardUntil;
        private int focusUntil;
        private int runsUntil;
        private int airUntil;
        private int skillUntil;
        private boolean wantsABlackFlash;
        private int zones;
        private int timesItCouldBeOne;
        private boolean wasInTheZone;
        private float energyBefore;
        private int timesEnergyWent;
        private boolean isOver;

        Fight(GameTestHelper helper, FightingStyle style) {
            this.helper = helper;
            this.style = style;
            this.random = new Random(style.ordinal() + 1L);
            this.player = TestPlayers.join(helper);
            this.middle = onTheFloor(helper, player.position().subtract(ASIDE, 0.0, ASIDE));
            player.teleportTo(middle.x, middle.y, middle.z);
            // The player of a test keeps nothing awake round him.
            keepsAwake(true);
            SorceryData data = SorceryPlayers.get(player);
            data.awaken();
            data.setFightingStyle(style);
            data.setStyleStep(StyleStep.BLACK_FLASH);
            data.unlockCeStep(CeStep.CE_GUARD);
            data.unlockCeStep(CeStep.BLACK_FLASH);
            data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
            TestPlayers.letTheEnergyKeyGo(player);
            // What only happens with the Focus still on its way, or in a leap nobody asked for, is what this is for.
            TestPlayers.asShipped(player);
            player.setOnGround(true);
            // A golem and a vindicator in the same tick kill whoever has twenty.
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(ENOUGH_HEALTH);
        }

        /** In the open: the room of a test has walls nobody sees, and it hangs over the floor. Only a client lets its player fall. */
        private static Vec3 onTheFloor(GameTestHelper helper, Vec3 from) {
            BlockPos under = BlockPos.containing(from).below();
            while (helper.getLevel().getBlockState(under).isAir()) {
                under = under.below();
            }
            return new Vec3(from.x, under.getY() + 1.0, from.z);
        }

        void begins() {
            helper.onEachTick(this::ticks);
        }

        private ServerPlayerPatch patch() {
            return EpicFightCapabilities.getServerPlayerPatch(player);
        }

        private void ticks() {
            if (isOver || tick == 0 && !isTheWorldAwake()) {
                return;
            }
            tick++;
            if (tick == 1) {
                patch().toEpicFightMode(true);
                SpecialSlot.settle(player);
            } else if (tick == BEFORE_TICKS) {
                before = attributes(player);
            } else if (tick > BEFORE_TICKS && tick <= BEFORE_TICKS + FIGHT_TICKS) {
                // First, or a press in his first free tick hides that he was free.
                staysInItsLimits();
                fights();
            } else if (tick == BEFORE_TICKS + FIGHT_TICKS + 1) {
                rests();
            } else if (tick == BEFORE_TICKS + FIGHT_TICKS + REST_TICKS) {
                nothingIsLeft();
            }
        }

        private void keepsAwake(boolean awake) {
            ChunkPos.rangeClosed(new ChunkPos(BlockPos.containing(middle.add(-TOO_FAR, 0.0, -TOO_FAR))), new ChunkPos(BlockPos.containing(middle.add(TOO_FAR, 0.0, TOO_FAR))))
                .forEach(chunk -> helper.getLevel().setChunkForced(chunk.x, chunk.z, awake));
        }

        /** The check plays ticks faster than the game loads the world round the player, and out there nobody moves until it has. */
        private boolean isTheWorldAwake() {
            return BlockPos.betweenClosedStream(BlockPos.containing(middle.add(-TOO_FAR, 0.0, -TOO_FAR)), BlockPos.containing(middle.add(TOO_FAR, 0.0, TOO_FAR)))
                .allMatch(helper.getLevel()::isPositionEntityTicking);
        }

        private void fights() {
            enemies.removeIf(enemy -> {
                boolean gone = !enemy.isAlive() || enemy.position().distanceTo(middle) > TOO_FAR;
                if (gone) {
                    enemy.discard();
                    stunnedSince.remove(enemy);
                }
                return gone;
            });
            if (enemies.size() < ENEMIES && random.nextInt(20) == 0) {
                enemies.add(comes());
            }
            if (player.position().distanceTo(middle) > TOO_FAR / 2.0) {
                player.teleportTo(middle.x, middle.y, middle.z);
            }
            // He must see the end of it; what a blow costs him is for other tests.
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(20);
            int sinceHeSetOut = (tick - BEFORE_TICKS) % BLACK_FLASH_EVERY;
            wantsABlackFlash = (wantsABlackFlash || sinceHeSetOut == 1) && (sinceHeSetOut < BLACK_FLASH_EVERY / 2 || zones == 0) && !wasInTheZone;
            if (wantsABlackFlash) {
                SorceryData data = SorceryPlayers.get(player);
                data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
                data.setFocus(1.0F);
                if (!FlashGauge.isLockedBeforeThisBlow(player)) {
                    data.setFlow(1.0F);
                }
            }
            enemies.stream().findFirst().ifPresent(enemy -> player.lookAt(EntityAnchorArgument.Anchor.EYES, enemy.getEyePosition()));
            presses(patch());
        }

        private Mob comes() {
            List<EntityType<? extends Mob>> kinds = List.of(EntityType.HUSK, EntityType.HUSK, EntityType.SPIDER, EntityType.SLIME, EntityType.VINDICATOR, EntityType.PILLAGER,
                EntityType.IRON_GOLEM);
            Mob enemy = kinds.get(random.nextInt(kinds.size())).create(helper.getLevel());
            double way = random.nextDouble() * Math.PI * 2.0;
            enemy.setPos(middle.add(Math.cos(way) * 4.0, 0.0, Math.sin(way) * 4.0));
            enemy.setPersistenceRequired();
            helper.getLevel().addFreshEntity(enemy);
            enemy.setTarget(player);
            return enemy;
        }

        /** Only a client carries a player to whom he runs or leaps at, so here the enemy comes to him. */
        private void standsBeforeHim(Mob enemy) {
            Vec3 before = player.position().add(player.getForward().multiply(1.0, 0.0, 1.0).normalize().scale(CLOSE));
            enemy.teleportTo(before.x, middle.y, before.z);
            enemy.setTarget(player);
        }

        private void presses(ServerPlayerPatch patch) {
            if (wantsABlackFlash) {
                if (focusUntil <= tick) {
                    pressed("Focus, and holds it");
                    FocusCharge.setKeyHeld(player, false);
                    FocusCharge.setKeyHeld(player, true);
                    focusUntil = tick + 40;
                }
            } else if (focusUntil == tick) {
                FocusCharge.setKeyHeld(player, false);
            } else if (focusUntil < tick && random.nextInt(15) == 0) {
                pressed("Focus");
                FocusCharge.setKeyHeld(player, true);
                focusUntil = tick + 1 + random.nextInt(20);
            }
            if (skillUntil == tick) {
                SkillKey.setHeld(player, false);
            } else if (skillUntil < tick && random.nextInt(60) == 0) {
                pressed("skill key");
                SkillKey.setHeld(player, true);
                skillUntil = tick + 1 + random.nextInt(30);
            }
            if (guardUntil == tick) {
                patch.resetHolding();
            } else if (guardUntil < tick && random.nextInt(50) == 0 && patch.getSkill(SkillSlots.GUARD).requestHold(patch, new CompoundTag())) {
                pressed("block");
                guardUntil = tick + 2 + random.nextInt(25);
            }
            if (runsUntil == tick) {
                player.setSprinting(false);
            } else if (runsUntil < tick && random.nextInt(60) == 0) {
                pressed("run");
                player.setSprinting(true);
                runsUntil = tick + 5 + random.nextInt(30);
            }
            // Only a client moves a player, so he hangs where he is and is told that there is no floor under him.
            if (airUntil < tick && random.nextInt(80) == 0) {
                pressed("jump");
                airUntil = tick + 5 + random.nextInt(10);
            }
            player.setOnGround(airUntil <= tick);
            if (random.nextInt(5) == 0) {
                asks(patch.getSkill(SkillSlots.COMBO_ATTACKS), patch, new CompoundTag(), "attack");
            }
            // Most of his specials follow a hit that has landed, or he would never see what a series opens.
            boolean hasJustHit = enemies.stream().anyMatch(enemy -> enemy.hurtTime > 0 && enemy.getLastHurtByMob() == player);
            Optional<ChaseRules.Held> forABlackFlash = wantsABlackFlash ? keyForABlackFlash(patch) : Optional.empty();
            if (random.nextInt(forABlackFlash.isPresent() ? 2 : hasJustHit ? 6 : 40) == 0) {
                ChaseRules.Held held = forABlackFlash.orElse(ChaseRules.Held.values()[random.nextInt(ChaseRules.Held.values().length)]);
                if (ChaseGameTests.press(patch, held)) {
                    pressed("special " + held);
                }
            }
            if (random.nextInt(40) == 0) {
                asks(patch.getSkill(SkillSlots.DODGE), patch, StyleDodgeSkill.arguments(random.nextBoolean(), player.getYRot(), 90.0F * (random.nextInt(3) - 1)), "dodge");
            }
        }

        /** The movement key with which the special would now be one that can be a Black Flash, or that goes over into one. */
        private Optional<ChaseRules.Held> keyForABlackFlash(ServerPlayerPatch patch) {
            return Arrays.stream(ChaseRules.Held.values()).filter(held -> SpecialPress.moveNow(patch, held).filter(move -> FlashMove.leadsToOne(move, style)).isPresent()).findFirst();
        }

        private void asks(SkillContainer skill, ServerPlayerPatch patch, CompoundTag arguments, String what) {
            if (skill.requestCasting(patch, arguments)) {
                pressed(what);
            }
        }

        private void pressed(String key) {
            lastKeys.addLast(tick + " " + key);
            if (lastKeys.size() > 15) {
                lastKeys.removeFirst();
            }
        }

        private void staysInItsLimits() {
            ServerPlayerPatch patch = patch();
            SorceryData data = SorceryPlayers.get(player);
            is(player.isAlive(), "he is dead");
            is(isWithin(data.getCursedEnergy(), SorceryConfig.ceTuning().capacity()), "energy " + data.getCursedEnergy());
            is(isWithin(data.getFocus(), 1.0F), "Focus " + data.getFocus());
            is(isWithin(data.getFlow(), 1.0F), "gauge " + data.getFlow());
            is(isWithin(patch.getStamina(), patch.getMaxStamina()), "stamina " + patch.getStamina());

            boolean isInTheZone = data.getZoneTicksLeft() > 0;
            zones += isInTheZone && !wasInTheZone ? 1 : 0;
            wasInTheZone = isInTheZone;
            timesEnergyWent += data.getCursedEnergy() < energyBefore - A_LITTLE ? 1 : 0;
            energyBefore = data.getCursedEnergy();

            String move = SpecialMoves.moveRunning(player).map(now -> now.id()).orElse("");
            if (!move.isEmpty() && !move.equals(moveBefore)) {
                moves.merge(move, 1, Integer::sum);
                timesItCouldBeOne += FlashGauge.isLockedBeforeThisBlow(player) && SpecialMoves.moveRunning(player).filter(now -> FlashMove.canDeliver(now, style)).isPresent() ? 1 : 0;
                if (wantsABlackFlash) {
                    enemies.stream().findFirst().ifPresent(this::standsBeforeHim);
                }
            }
            moveBefore = move;

            EntityState state = patch.getEntityState();
            boolean isHitAnew = player.hurtTime > hurtBefore;
            hurtBefore = player.hurtTime;
            lockedFor = isHitAnew || state.canBasicAttack() || state.canUseSkill() || patch.isHoldingAny() ? 0 : lockedFor + 1;
            if (lockedFor > longestLock) {
                longestLock = lockedFor;
                longestLockIn = move + " " + patch.getAnimator().getPlayerFor(null).getAnimation().registryName();
            }
            is(lockedFor <= LONGEST_LOCK, "he can do nothing for " + lockedFor + " ticks, in " + longestLockIn);
            for (Mob enemy : enemies) {
                // In his own ticks.
                int since = stunnedSince.computeIfAbsent(enemy, one -> one.tickCount);
                int stunned = enemy.tickCount - since;
                if (!TrainingDummy.isStunned(enemy) && !HeldStill.isHeld(enemy)) {
                    stunnedSince.remove(enemy);
                    stunned = 0;
                }
                longestStun = Math.max(longestStun, stunned);
                is(stunned <= LONGEST_STUN, "a " + enemy.getType().toShortString() + " can do nothing for " + stunned + " ticks, in " + clipOf(enemy));
            }
        }

        private static String clipOf(Mob enemy) {
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(enemy, LivingEntityPatch.class);
            return patch == null ? "none" : String.valueOf(patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName());
        }

        /** An iron golem goes on hitting husks and pillagers when the player has long stopped, and reeling from that is nothing he left behind. */
        private boolean wasJustHitByAnother(Mob enemy) {
            LivingEntity by = enemy.getLastHurtByMob();
            return by != null && by != player && enemy.tickCount - enemy.getLastHurtByMobTimestamp() <= OF_ANOTHERS_BLOW;
        }

        private static boolean isWithin(float value, float most) {
            return value >= 0.0F && value <= most + A_LITTLE;
        }

        /** All keys are up, and nobody attacks him any more. */
        private void rests() {
            FocusCharge.setKeyHeld(player, false);
            SkillKey.setHeld(player, false);
            if (SkillKey.isOn(player)) {
                // With the switch a second press puts it out.
                SkillKey.setHeld(player, true);
                SkillKey.setHeld(player, false);
            }
            patch().resetHolding();
            player.setSprinting(false);
            player.setOnGround(true);
            player.gameMode.changeGameModeForPlayer(GameType.CREATIVE);
            enemies.forEach(enemy -> enemy.setTarget(null));
            LOGGER.info("Long fight, {}: longest without a free moment {} ticks in {}, longest stun of an enemy {}, Zones {} of {} chances, energy went {} times, specials {}", style.id(),
                longestLock, longestLockIn, longestStun, zones, timesItCouldBeOne, timesEnergyWent, moves);
        }

        private void nothingIsLeft() {
            ServerPlayerPatch patch = patch();
            is(SpecialMoves.moveRunning(player).isEmpty(), "a special still runs: " + SpecialMoves.moveRunning(player));
            EntityState state = patch.getEntityState();
            is(state.canBasicAttack() && state.canUseSkill() && !state.movementLocked() && !state.turningLocked(), "he is still not free, in "
                + patch.getAnimator().getPlayerFor(null).getAnimation().registryName());
            is(DivergentFist.waiting(player) == 0, "late impacts wait: " + DivergentFist.waiting(player));
            is(!FocusCharge.asksEnergy(player), "the energy key still counts");
            is(!player.isNoGravity() && !player.noPhysics && !player.isInvisible() && !player.isInvulnerable(), "no gravity " + player.isNoGravity() + ", goes through walls "
                + player.noPhysics + ", unseen " + player.isInvisible() + ", cannot be hurt " + player.isInvulnerable());
            Map<String, Double> after = attributes(player);
            List<String> differ = new ArrayList<>();
            for (String name : new TreeSet<>(before.keySet())) {
                if (Math.abs(before.get(name) - after.getOrDefault(name, Double.NaN)) > A_LITTLE || !after.containsKey(name)) {
                    differ.add(String.format(Locale.ROOT, "%s was %.4f and is %.4f", name, before.get(name), after.get(name)));
                }
            }
            is(differ.isEmpty(), "left on him: " + differ);
            for (Mob enemy : enemies) {
                boolean stunned = TrainingDummy.isStunned(enemy) && !wasJustHitByAnother(enemy);
                is(!enemy.isAlive() || !stunned && !HeldStill.isHeld(enemy) && !enemy.isNoGravity() && !enemy.noPhysics && !enemy.isNoAi(),
                    "a " + enemy.getType().toShortString() + " is not free again: stunned " + stunned + " in " + clipOf(enemy) + ", held still " + HeldStill.isHeld(enemy)
                        + ", no gravity " + enemy.isNoGravity() + ", goes through walls " + enemy.noPhysics + ", no thoughts " + enemy.isNoAi() + ", last hurt by " + enemy.getLastHurtByMob());
            }
            ends();
            // Else it has tested nothing.
            helper.assertTrue(moves.size() > 3, "too few specials came: " + moves);
            helper.assertTrue(zones > 0, "no Black Flash has opened the Zone, though he set out for one " + FIGHT_TICKS / BLACK_FLASH_EVERY + " times and began " + timesItCouldBeOne + " moves that can be one: " + moves);
            helper.succeed();
        }

        /** Those a game mode changes stay out. */
        private static Map<String, Double> attributes(LivingEntity one) {
            Map<String, Double> all = new HashMap<>();
            for (Holder.Reference<Attribute> attribute : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
                String name = attribute.key().location().toString();
                if (one.getAttributes().hasAttribute(attribute) && !name.contains("interaction_range") && !name.contains("creative_flight")) {
                    all.put(name, one.getAttributeValue(attribute));
                }
            }
            return all;
        }

        private void is(boolean right, String wrong) {
            if (!right) {
                ends();
                helper.fail(style.id() + ", tick " + tick + ": " + wrong + ". The last keys: " + lastKeys);
            }
        }

        private void ends() {
            isOver = true;
            keepsAwake(false);
            TestPlayers.ordinaryPlay(player);
            enemies.forEach(Mob::discard);
        }
    }
}
