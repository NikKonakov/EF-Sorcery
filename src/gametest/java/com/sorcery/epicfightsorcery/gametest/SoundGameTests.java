package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.combat.defense.DefenseStep;
import com.sorcery.epicfightsorcery.combat.defense.GuardZone;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialProtection;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.effects.sound.BlowSounds;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightSounds;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.StunType;

/**
 * GameTests of the mod's own sounds: that the right one is sent at the right moment. They listen to NeoForge's
 * event for every sound the server sends. How a sound sounds is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "soundgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class SoundGameTests {
    /** Folding's cartwheel lasts 0.88 seconds. */
    private static final int TICKS_OF_THE_LONGEST_DODGE = 24;

    private SoundGameTests() {
    }

    /** The sounds the server sends while {@code moment} runs, after every other listener has had its say. */
    private static List<SoundEvent> heard(Runnable moment) {
        List<SoundEvent> sounds = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> ear = event -> {
            if (event.getSound() != null) {
                sounds.add(event.getSound().value());
            }
        };
        // "false" = not for a cancelled event: a sound that is held back is not heard.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, PlayLevelSoundEvent.AtPosition.class, ear);
        try {
            moment.run();
        } finally {
            NeoForge.EVENT_BUS.unregister(ear);
        }
        return sounds;
    }

    private static void assertHeard(GameTestHelper helper, List<SoundEvent> sounds, Supplier<SoundEvent> wanted, String moment) {
        helper.assertTrue(sounds.contains(wanted.get()), moment + " did not sound like " + wanted.get().getLocation() + " but like "
            + sounds.stream().map(SoundEvent::getLocation).toList());
    }

    private static void assertNotHeard(GameTestHelper helper, List<SoundEvent> sounds, Supplier<SoundEvent> unwanted, String moment) {
        helper.assertTrue(!sounds.contains(unwanted.get()), moment + " sounded like " + unwanted.get().getLocation());
    }

    private static void assertHit(GameTestHelper helper, AnimationAccessor<? extends AttackAnimation> hit, Supplier<SoundEvent> lands,
                                  Supplier<SoundEvent> swings) {
        AttackAnimation.Phase phase = hit.get().phases[0];
        helper.assertTrue(phase.getProperty(AttackPhaseProperty.HIT_SOUND).orElse(null) == lands.get(),
            hit.registryName() + " does not land with " + lands.get().getLocation());
        helper.assertTrue(phase.getProperty(AttackPhaseProperty.SWING_SOUND).orElse(null) == swings.get(),
            hit.registryName() + " does not swing with " + swings.get().getLocation());
    }

    /** The light styles have one set and the heavy ones another, and the last hit of a series is the heavier one of its set. */
    @GameTest(template = "empty")
    public static void everyStyleHasItsSetOfSounds(GameTestHelper helper) {
        for (FightingStyle style : FightingStyle.values()) {
            boolean quick = style == FightingStyle.STEP_IN || style == FightingStyle.FOLDING;
            Supplier<SoundEvent> light = quick ? SorcerySounds.HIT_QUICK_LIGHT : SorcerySounds.HIT_MASSIVE_LIGHT;
            Supplier<SoundEvent> heavy = quick ? SorcerySounds.HIT_QUICK_HEAVY : SorcerySounds.HIT_MASSIVE_HEAVY;
            Supplier<SoundEvent> lightSwing = quick ? SorcerySounds.SWING_QUICK_LIGHT : SorcerySounds.SWING_MASSIVE_LIGHT;
            Supplier<SoundEvent> heavySwing = quick ? SorcerySounds.SWING_QUICK_HEAVY : SorcerySounds.SWING_MASSIVE_HEAVY;
            SorceryStyleHits.Hits hits = SorceryStyleHits.of(style);
            int last = hits.combo().size() - 1;
            for (int hit = 0; hit <= last; hit++) {
                assertHit(helper, hits.combo().get(hit), hit == last ? heavy : light, hit == last ? heavySwing : lightSwing);
            }
            assertHit(helper, hits.air(), heavy, heavySwing);
            assertHit(helper, hits.sprint(), heavy, heavySwing);
        }
        helper.succeed();
    }

    /** Bare forearms sound like bone. A sword keeps the clash of Epic Fight. */
    @GameTest(template = "empty")
    public static void aBlockSoundsLikeWhatStopsTheBlow(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_block");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        SorcererSkills.settle(player);
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));

        List<SoundEvent> plain = blocked(helper, player, patch, zombie);
        assertHeard(helper, plain, SorcerySounds.BLOCK_PLAIN, "a plain block");
        assertNotHeard(helper, plain, EpicFightSounds.CLASH, "a plain block");

        // With the skill key cursed energy pays, and that is heard. With an empty bar stamina pays, and it is the plain sound again.
        SkillKey.setHeld(player, true);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        List<SoundEvent> withEnergy = blocked(helper, player, patch, zombie);
        assertHeard(helper, withEnergy, SorcerySounds.BLOCK_CHARGED, "a block that energy pays for");
        assertNotHeard(helper, withEnergy, SorcerySounds.BLOCK_PLAIN, "a block that energy pays for");
        data.setCursedEnergy(0.0F);
        List<SoundEvent> without = blocked(helper, player, patch, zombie);
        assertHeard(helper, without, SorcerySounds.BLOCK_PLAIN, "a block with the skill key and no energy");
        assertNotHeard(helper, without, SorcerySounds.BLOCK_CHARGED, "a block with the skill key and no energy");
        SkillKey.setHeld(player, false);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        assertHeard(helper, blocked(helper, player, patch, zombie), EpicFightSounds.CLASH, "a block with a sword");

        patch.resetHolding();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        zombie.discard();
        data.reset();
        SorcererSkills.settle(player);
        helper.succeed();
    }

    /** One blow against a guard that is up for so long that it does not parry any more. */
    private static List<SoundEvent> blocked(GameTestHelper helper, ServerPlayer player, ServerPlayerPatch patch, Zombie zombie) {
        patch.setStamina(patch.getMaxStamina());
        CeGuardGameTests.raiseGuard(helper, player);
        player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime() - 100, 0, true);
        return heard(() -> patch.tryHurt(player.damageSources().mobAttack(zombie), 3.0F));
    }

    /** A parry rings, for a blow and more softly for a shot, and is never mixed up with the sound of a block. */
    @GameTest(template = "empty")
    public static void aParryHasItsOwnSound(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_parry");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        SorcererSkills.settle(player);
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        Arrow arrow = helper.spawn(EntityType.ARROW, new BlockPos(1, 2, 1));

        List<SoundEvent> blow = parried(helper, player, patch, player.damageSources().mobAttack(zombie));
        assertHeard(helper, blow, SorcerySounds.PARRY_HIT, "a parry");
        assertNotHeard(helper, blow, SorcerySounds.BLOCK_PLAIN, "a parry");
        assertNotHeard(helper, blow, EpicFightSounds.CLASH, "a parry");
        List<SoundEvent> shot = parried(helper, player, patch, player.damageSources().arrow(arrow, zombie));
        assertHeard(helper, shot, SorcerySounds.PARRY_SHOT, "a parried shot");
        assertNotHeard(helper, shot, SorcerySounds.PARRY_HIT, "a parried shot");

        patch.resetHolding();
        arrow.discard();
        zombie.discard();
        data.reset();
        SorcererSkills.settle(player);
        helper.succeed();
    }

    /**
     * The Trickster gets out of the line of what comes from far, and nothing meets his arm: that parry is heard as air that rushes past, with
     * no ring. An enemy within his reach he still meets with a forearm, and that rings. Base steps aside from a parried shot, and his rings too.
     */
    @GameTest(template = "empty")
    public static void theTrickstersParryFromFarDoesNotRing(GameTestHelper helper) {
        for (FightingStyle style : List.of(FightingStyle.FOLDING, FightingStyle.DIVERGENT)) {
            ServerPlayerPatch patch = DefenseGameTests.shotAt(helper, style, true);
            ServerPlayer player = patch.getOriginal();
            Mob archer = DefenseGameTests.toughZombie(helper, 6.0);
            Projectile arrow = DefenseGameTests.shot(helper, EntityType.ARROW, archer, player, 5.0);
            // He sees it come, and then it is there.
            List<SoundEvent> shot = heard(() -> {
                DefenseGameTests.looksOut(player);
                DefenseGameTests.impact(arrow, player);
            });
            boolean slips = style == FightingStyle.FOLDING;
            String who = (slips ? "the Trickster's" : "Base's") + " parried shot";
            assertHeard(helper, shot, slips ? SorcerySounds.PARRY_SLIP_SHOT : SorcerySounds.PARRY_SHOT, who);
            assertNotHeard(helper, shot, slips ? SorcerySounds.PARRY_SHOT : SorcerySounds.PARRY_SLIP_SHOT, who);
            assertNotHeard(helper, shot, SorcerySounds.DODGE_PERFECT, who);
            arrow.discard();
            archer.discard();
            DefenseGameTests.leave(patch);
        }

        ServerPlayerPatch patch = DefenseGameTests.shotAt(helper, FightingStyle.FOLDING, true);
        ServerPlayer player = patch.getOriginal();
        Mob far = DefenseGameTests.toughZombie(helper, 6.0);
        List<SoundEvent> fromFar = parried(helper, player, patch, player.damageSources().mobAttack(far));
        assertHeard(helper, fromFar, SorcerySounds.PARRY_SLIP, "the Trickster's parry of a blow from far");
        assertNotHeard(helper, fromFar, SorcerySounds.PARRY_HIT, "the Trickster's parry of a blow from far");
        far.discard();
        Mob near = DefenseGameTests.toughZombie(helper, 2.0);
        List<SoundEvent> close = parried(helper, player, patch, player.damageSources().mobAttack(near));
        assertHeard(helper, close, SorcerySounds.PARRY_HIT, "the Trickster's parry of an enemy within his reach");
        assertNotHeard(helper, close, SorcerySounds.PARRY_SLIP, "the Trickster's parry of an enemy within his reach");
        near.discard();
        DefenseGameTests.leave(patch);
        helper.succeed();
    }

    /** One blow or shot against a guard that has just gone up. */
    private static List<SoundEvent> parried(GameTestHelper helper, ServerPlayer player, ServerPlayerPatch patch, DamageSource source) {
        CeGuardGameTests.raiseGuard(helper, player);
        player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime(), 0, true);
        return heard(() -> patch.tryHurt(source, 3.0F));
    }

    /** One drum for the three cells of a heavy special, a middle one for two, a short burst for the one cell of a punch. */
    @GameTest(template = "empty")
    public static void aSecondImpactSoundsLikeItsEnergy(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_sound_impact");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        assertImpact(helper, player, StyleStep.LAG, 1.0F / 2.0F, SorcerySounds.SECOND_IMPACT_PART);
        assertImpact(helper, player, StyleStep.ECHO, 1.0F / 4.0F, SorcerySounds.SECOND_IMPACT_PART);
        assertImpact(helper, player, StyleStep.MASTERY, 2.0F / 6.0F, SorcerySounds.SECOND_IMPACT_HALF);
        assertImpact(helper, player, StyleStep.MASTERY, 3.0F / 6.0F, SorcerySounds.SECOND_IMPACT_WHOLE);
        assertImpact(helper, player, StyleStep.MASTERY, 4.0F / 6.0F, SorcerySounds.SECOND_IMPACT_WHOLE);
        // The short one has the bowl of the Focus with it, the long ones are known without.
        assertImpact(helper, player, StyleStep.MASTERY, 1.0F / 6.0F, SorcerySounds.SECOND_IMPACT_FOCUS);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        assertNotHeard(helper, heard(() -> DivergentFist.strike(player, zombie, StyleStep.LAG, 1.0F)), SorcerySounds.SECOND_IMPACT_FOCUS, "the second impact of a whole Focus");
        zombie.discard();
        data.reset();
        helper.succeed();
    }

    private static void assertImpact(GameTestHelper helper, ServerPlayer player, StyleStep step, float energy, Supplier<SoundEvent> wanted) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        assertHeard(helper, heard(() -> DivergentFist.strike(player, zombie, step, energy)), wanted, "the second impact of " + step.id());
        zombie.discard();
    }

    /** The Powerhouse's clap and the Trickster's neck are heard in their stance, and not when a blow has broken it off before. */
    @GameTest(template = "empty")
    public static void theWayIntoTheStanceIsHeard(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_sound_entry");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();
        player.setHealth(player.getMaxHealth());

        for (FightingStyle style : List.of(FightingStyle.BRACED, FightingStyle.FOLDING, FightingStyle.DIVERGENT)) {
            Supplier<SoundEvent> wanted = switch (style) {
                case BRACED -> SorcerySounds.ZONE_CLAP;
                case FOLDING -> () -> SoundEvents.BONE_BLOCK_HIT;
                // Cursed energy bursts out of the plain style: its voice, not the bowl of the Focus.
                default -> SorcerySounds.ENERGY_VOICE_STANCE;
            };
            data.setFightingStyle(style);
            data.setFocus(0.0F);
            patch.playAnimationInstantly(Animations.BIPED_IDLE);
            patch.preTick();
            helper.assertTrue(FocusCharge.beginStance(player), style.id() + " takes no stance, so there is no way into it to hear");
            int ticks = FightRulesGameTests.stanceTicks(style, 1.0F);
            Runnable stance = () -> {
                for (int tick = 0; tick < ticks; tick++) {
                    FocusCharge.tickStance(player);
                }
            };
            assertHeard(helper, heard(stance), wanted, "the way into the stance of " + style.id());

            data.setFocus(0.0F);
            helper.assertTrue(FocusCharge.beginStance(player), style.id() + " takes no second stance for the blow to break off");
            patch.playAnimationInstantly(SorceryStyleHits.of(style).combo().getFirst());
            patch.preTick();
            assertNotHeard(helper, heard(stance), wanted, "a way into the stance that a blow of " + style.id() + " broke off");
        }

        data.reset();
        helper.succeed();
    }

    /** The drum begins with the stance, and "ready" is heard only when the stance is complete. */
    @GameTest(template = "empty")
    public static void theStanceHasItsDrum(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_sound_stance");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        player.setHealth(player.getMaxHealth());
        int ticks = FightRulesGameTests.stanceTicks(data.getFightingStyle(), 1.0F);

        assertHeard(helper, heard(() -> FocusCharge.beginStance(player)), SorcerySounds.BATTLE_MODE_ENTER, "the stance");
        List<SoundEvent> complete = heard(() -> {
            for (int tick = 0; tick < ticks; tick++) {
                FocusCharge.tickStance(player);
            }
        });
        assertHeard(helper, complete, SorcerySounds.BATTLE_MODE_READY, "the end of the stance");

        data.setFocus(0.0F);
        FocusCharge.beginStance(player);
        player.setHealth(player.getHealth() - 4.0F);
        assertNotHeard(helper, heard(() -> FocusCharge.tickStance(player)), SorcerySounds.BATTLE_MODE_READY, "a broken stance");

        player.setHealth(player.getMaxHealth());
        data.reset();
        helper.succeed();
    }

    /**
     * The Step of a Sorcerer has the mod's sound, and the dash round behind the enemy the swift one. A Human's Step has
     * only Epic Fight's own.
     */
    @GameTest(template = "empty")
    public static void aSorcerersDashIsHeard(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_dash");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        assertNotHeard(helper, heard(() -> patch.playAnimationSynchronized(Animations.BIPED_STEP_FORWARD, 0.0F)),
            SorcerySounds.DASH_STEP, "a Human's dash");
        SorceryPlayers.get(player).awaken();
        assertHeard(helper, heard(() -> patch.playAnimationSynchronized(Animations.BIPED_STEP_FORWARD, 0.0F)),
            SorcerySounds.DASH_STEP, "a Sorcerer's Step");
        List<SoundEvent> round = heard(() -> patch.playAnimationSynchronized(SorceryDefense.dashRound(), 0.0F));
        assertHeard(helper, round, SorcerySounds.DASH_SWIFT, "Folding's dash round the enemy");
        assertNotHeard(helper, round, SorcerySounds.DASH_STEP, "Folding's dash round the enemy");
        // Epic Fight's empty clip has no name, and must not stop the server.
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /** Every dash and dodge of every style, played to its end: he pushes himself off, and then he lands, each heard once. */
    @GameTest(template = "empty")
    public static void theFeetAreHeardInEveryDashAndDodge(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_feet");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        SorceryPlayers.get(player).awaken();
        for (FightingStyle style : FightingStyle.values()) {
            boolean quick = style == FightingStyle.STEP_IN || style == FightingStyle.FOLDING;
            SoundEvent push = (quick ? SorcerySounds.DODGE_QUICK_PUSH : SorcerySounds.DODGE_MASSIVE_PUSH).get();
            SoundEvent land = (quick ? SorcerySounds.DODGE_QUICK_LAND : SorcerySounds.DODGE_MASSIVE_LAND).get();
            List<AnimationAccessor<DefenseStep>> steps = Stream.of(DefenseMove.values())
                .flatMap(move -> style == FightingStyle.FOLDING ? Stream.of(SorceryDefense.of(style).step(move), SorceryDefense.second(move))
                    : move.isSlant() ? Stream.of(SorceryDefense.of(style).step(move), SorceryDefense.of(style).slantTo(move))
                    : Stream.of(SorceryDefense.of(style).step(move))).toList();
            for (AnimationAccessor<DefenseStep> step : steps) {
                List<SoundEvent> feet = heard(() -> {
                    patch.playAnimationSynchronized(step, 0.0F);
                    for (int tick = 0; tick < TICKS_OF_THE_LONGEST_DODGE; tick++) {
                        patch.preTick();
                    }
                }).stream().filter(sound -> sound.getLocation().getPath().startsWith("dodge.")).toList();
                helper.assertTrue(feet.equals(List.of(push, land)),
                    step.registryName() + " sounds like " + feet.stream().map(SoundEvent::getLocation).toList());
            }
        }
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /**
     * The Zone with nobody around: Step-in's fist is heard in the floor, which cracks, and Braced's clap, each once and at the moment it
     * lands, with no swing before it. The two that turn round swing. An enemy adds only a light hit to a shock.
     */
    @GameTest(template = "empty")
    public static void aZoneThatIsOneShockIsHeardOnce(GameTestHelper helper) {
        for (int x = 0; x <= 2; x++) {
            for (int z = 0; z <= 2; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_zone");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        Vec3 middle = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        player.moveTo(middle.x, middle.y, middle.z);
        player.setOnGround(true);
        SorceryPlayers.get(player).awaken();
        for (FightingStyle style : FightingStyle.values()) {
            SorceryPlayers.get(player).setFightingStyle(style);
            AnimationAccessor<GuardZone> zone = SorceryDefense.of(style).zone();
            List<SoundEvent> wanted = switch (style) {
                case STEP_IN -> List.of(SorcerySounds.ZONE_FLOOR.get(), SorcerySounds.FLOOR_CRACK_SMALL.get());
                case BRACED -> List.of(SorcerySounds.ZONE_CLAP.get());
                case DIVERGENT -> List.of(SorcerySounds.SWING_MASSIVE_HEAVY.get());
                case FOLDING -> List.of(SorcerySounds.SWING_QUICK_HEAVY.get());
            };
            boolean shock = style == FightingStyle.STEP_IN || style == FightingStyle.BRACED;
            helper.assertTrue(zone.get().phases[0].getProperty(AttackPhaseProperty.HIT_SOUND).orElse(null)
                == BlowSounds.hit(style, shock ? HitKind.COMBO : HitKind.LAST), zone.registryName() + " lands with another hit");
            List<SoundEvent> sounds = heard(() -> {
                patch.playAnimationSynchronized(zone, 0.0F);
                for (int tick = 0; tick < TICKS_OF_THE_LONGEST_DODGE; tick++) {
                    patch.preTick();
                }
            });
            List<SoundEvent> own = sounds.stream().filter(sound -> Stream.of("zone.", "swing.", "floor.", "hit.")
                .anyMatch(sound.getLocation().getPath()::startsWith)).toList();
            helper.assertTrue(own.size() == wanted.size() && own.containsAll(wanted),
                zone.registryName() + " sounds like " + own.stream().map(SoundEvent::getLocation).toList());
        }
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /** The key goes down, comes up again unless it is held, and the player's tick after it. */
    private static List<SoundEvent> pressed(ServerPlayer player, boolean held) {
        return heard(() -> {
            FocusCharge.setKeyHeld(player, true);
            if (!held) {
                FocusCharge.setKeyHeld(player, false);
            }
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        });
    }

    /** The key is up, nothing waits, and a tick has noticed it. */
    private static void keyIsOff(ServerPlayer player) {
        TestPlayers.letTheEnergyKeyGo(player);
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
    }

    /** The bowl of the energy key says one thing: the next blow has just been given energy. */
    @GameTest(template = "empty")
    public static void theEnergyKeyIsHeardWhenItGoesOn(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_key");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        patch.toEpicFightMode(false);
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        keyIsOff(player);
        assertNotHeard(helper, pressed(player, false), SorcerySounds.FOCUS_ON, "a Human's press");

        data.awaken();
        data.setFocus(1.0F);
        keyIsOff(player);
        SpecialFxPayload shownBefore = SpecialFx.lastSent();
        List<SoundEvent> press = pressed(player, false);
        helper.assertTrue(press.stream().filter(sound -> sound == SorcerySounds.FOCUS_ON.get()).count() == 1,
            "a press was not heard once but as " + press.stream().map(SoundEvent::getLocation).toList());
        helper.assertTrue(DefenseGameTests.wasShown(FxMoment.FOCUS_CALLED, shownBefore), "the press that was heard was not shown");
        shownBefore = SpecialFx.lastSent();
        assertNotHeard(helper, pressed(player, false), SorcerySounds.FOCUS_ON, "a press that takes the energy back");
        helper.assertTrue(SpecialFx.lastSent() == shownBefore, "a press that takes the energy back was shown");

        // Held: heard when the key goes down, and not again from tick to tick.
        assertHeard(helper, pressed(player, true), SorcerySounds.FOCUS_ON, "a key that is held");
        assertNotHeard(helper, pressed(player, true), SorcerySounds.FOCUS_ON, "a key that stays down");
        FocusCharge.setKeyHeld(player, false);

        // That press still waits, and in the middle of a blow a second one does not take it back: nothing changes.
        patch.playAnimationInstantly(SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().get(0));
        helper.assertTrue(OncePerSwing.isSwinging(player), "the blow did not begin");
        assertNotHeard(helper, pressed(player, false), SorcerySounds.FOCUS_ON, "a second press in the middle of a blow");
        helper.assertTrue(FocusCharge.asksEnergy(player), "a second press in the middle of a blow took the energy back");
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);

        keyIsOff(player);
        data.setFocus(0.05F);
        assertNotHeard(helper, pressed(player, false), SorcerySounds.FOCUS_ON, "a press with too little Focus");

        keyIsOff(player);
        data.reset();
        SorcererSkills.settle(player);
        helper.succeed();
    }

    private static long times(List<SoundEvent> sounds, Supplier<SoundEvent> wanted) {
        return sounds.stream().filter(sound -> sound == wanted.get()).count();
    }

    /** Both moments of the Focus in one special, as "it goes in, it lands". */
    private static String focusIn(List<SoundEvent> sounds) {
        return times(sounds, SorcerySounds.SET2_FOCUS_GOES_IN) + ", " + times(sounds, SorcerySounds.SET2_FOCUS_LANDS);
    }

    /** With Focus a special is heard to take it, once, and its last blow is heard to land, once, however many blows and people there are. */
    @GameTest(template = "empty")
    public static void aSpecialWithFocusIsHeardToTakeItAndToLand(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.AXE_KICK, SpecialMove.RETURN_BLOW, SpecialMove.TWO_HAND_PUSH)) {
            for (String focus : List.of("none", "from the start", "called in the middle", "and nobody there")) {
                ServerPlayer player = StrengthenedGameTests.ready(helper, "sorcery_sound_focus", FightingStyle.DIVERGENT);
                if (focus.equals("none") || focus.equals("called in the middle")) {
                    TestPlayers.letTheEnergyKeyGo(player);
                    FocusCharge.setKeyHeld(player, false);
                }
                Mob[] mobs = focus.equals("and nobody there") ? new Mob[0]
                    : new Mob[] {StrengthenedGameTests.tough(helper, EntityType.HUSK, 1.2, 0.0), StrengthenedGameTests.tough(helper, EntityType.HUSK, 1.2, 0.8)};
                int[] tick = {0};
                List<SoundEvent> sounds = heard(() -> SpecialMoveGameTests.play(SpecialMoveGameTests.patchOf(helper, player), move, time -> {
                    if (++tick[0] == 2 && focus.equals("called in the middle")) {
                        FocusCharge.setKeyHeld(player, true);
                    }
                }));
                String wanted = switch (focus) {
                    case "none" -> "0, 0";
                    case "and nobody there" -> "1, 0";
                    default -> "1, 1";
                };
                if (!focusIn(sounds).equals(wanted)) {
                    wrong.add(move.id() + ", Focus " + focus + ": " + focusIn(sounds) + " and not " + wanted);
                } else if (wanted.equals("1, 1") && sounds.indexOf(SorcerySounds.SET2_FOCUS_GOES_IN.get()) > sounds.indexOf(SorcerySounds.SET2_FOCUS_LANDS.get())) {
                    wrong.add(move.id() + ", Focus " + focus + ": it landed before the Focus was in it");
                }
                StrengthenedGameTests.leave(player, mobs);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The Focus stays for the next special, so nothing is heard of it: a Black Flash has its own sound, once. */
    @GameTest(template = "empty")
    public static void aBlackFlashIsHeardOnceAndWithoutTheFocus(GameTestHelper helper) {
        ServerPlayer player = StrengthenedGameTests.ready(helper, "sorcery_sound_flash", FightingStyle.STEP_IN);
        SorceryPlayers.get(player).setStyleStep(StyleStep.BLACK_FLASH);
        FlashGauge.forget(player);
        SorceryPlayers.get(player).setFlow(1.0F);
        FlashGauge.tick(player);
        FlashGauge.tick(player);
        Mob husk = StrengthenedGameTests.tough(helper, EntityType.HUSK, 1.0, 0.0);
        List<SoundEvent> sounds = heard(() -> SpecialMoveGameTests.play(SpecialMoveGameTests.patchOf(helper, player), SpecialMove.FINAL_BLOW, time -> { }));
        FlashGauge.forget(player);
        StrengthenedGameTests.leave(player, husk);
        helper.assertTrue(times(sounds, SorcerySounds.FLASH_HIT) == 1, "it was heard " + times(sounds, SorcerySounds.FLASH_HIT) + " times");
        helper.assertTrue(focusIn(sounds).equals("0, 0"), "the Focus was heard: " + focusIn(sounds));
        helper.succeed();
    }

    /** An attack out of a run is heard when he sets off. */
    @GameTest(template = "empty")
    public static void anAttackOutOfARunIsHeardFromItsBeginning(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_rush");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        SorceryPlayers.get(player).awaken();
        for (FightingStyle style : FightingStyle.values()) {
            SorceryPlayers.get(player).setFightingStyle(style);
            assertHeard(helper, heard(() -> patch.playAnimationSynchronized(SorceryStyleHits.of(style).sprint(), 0.0F)),
                SorcerySounds.SWING_RUSH, "the attack out of a run of " + style.id());
        }
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /** Braced's fist into the belly and his arm to the side have sounds of their own; his other specials share theirs. */
    @GameTest(template = "empty")
    public static void twoOfBracedsSpecialsHaveTheirOwnSound(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_belly");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        SorceryPlayers.get(player).awaken();
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.BRACED);
        assertLandsWith(helper, patch, SorcerySpecials.BRACE_ANSWER_STRIKE.get(), SorcerySounds.HIT_MASSIVE_BODY);
        for (AnimationAccessor<SpecialAnimation> sweep : List.of(SorcerySpecials.SIDE_SWEEP_RIGHT, SorcerySpecials.SIDE_SWEEP_LEFT)) {
            assertLandsWith(helper, patch, sweep.get(), SorcerySounds.HIT_MASSIVE_SWEEP);
            boolean ownSwing = sweep.get().phases[0].getProperty(AttackPhaseProperty.SWING_SOUND)
                .filter(sound -> sound == SorcerySounds.SWING_MASSIVE_SWEEP.get()).isPresent();
            helper.assertTrue(ownSwing, sweep.registryName() + " has another swing");
        }
        assertLandsWith(helper, patch, SorcerySpecials.SHOULDER_SHOVE.get(), SorcerySounds.HIT_MASSIVE_SPECIAL);
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /** The Brawler's two specials inside a series leave the enemy standing, but they sound like specials and not like one more punch. */
    @GameTest(template = "empty")
    public static void theBrawlersShortSpecialsSoundLikeSpecials(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_brawler");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        SorceryPlayers.get(player).awaken();
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.STEP_IN);
        for (SpecialMove move : List.of(SpecialMove.LIVER_BLOW, SpecialMove.KNEE_UP)) {
            assertLandsWith(helper, patch, (SpecialAnimation) SpecialClips.firstOf(move).get(), SorcerySounds.HIT_QUICK_SPECIAL);
        }
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /** A special of every style, and the only two sounds of its wind-up and blow. @param armored nothing breaks it off from the press on */
    private record Heard(FightingStyle style, SpecialMove move, Supplier<SoundEvent> windsUp, Supplier<SoundEvent> strikes, boolean armored) {}

    private static final List<Heard> WIND_UPS = List.of(
        new Heard(FightingStyle.DIVERGENT, SpecialMove.BACK_KICK, SorcerySounds.WINDUP_LONG, SorcerySounds.SWING_LEG_HEAVY, false),
        new Heard(FightingStyle.STEP_IN, SpecialMove.LIVER_BLOW, SorcerySounds.WINDUP_SHORT, SorcerySounds.SWING_BLOW_LIGHT, false),
        new Heard(FightingStyle.STEP_IN, SpecialMove.FINAL_BLOW, SorcerySounds.WINDUP_FINAL, SorcerySounds.SWING_BLOW_HEAVY, true),
        new Heard(FightingStyle.BRACED, SpecialMove.HAMMER, SorcerySounds.WINDUP_SHORT, SorcerySounds.SWING_BLOW_HEAVY, false),
        new Heard(FightingStyle.BRACED, SpecialMove.SIDE_SWEEP, SorcerySounds.WINDUP_LONG, SorcerySounds.SWING_MASSIVE_SWEEP, false),
        new Heard(FightingStyle.FOLDING, SpecialMove.CHASE_HEADBUTT, SorcerySounds.WINDUP_LONG, SorcerySounds.SWING_BLOW_HEAVY, false));

    /**
     * What one hears is true: the wind-up only while he can be broken off, the blow in the very tick in which he can't any more, each once,
     * and no other swing with the hit. A blow that breaks him off in the wind-up leaves the second one out.
     */
    @GameTest(template = "empty")
    public static void aSpecialIsHeardToWindUpAndThenToStrike(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Heard now : WIND_UPS) {
            for (boolean brokenOff : new boolean[] {false, true}) {
                if (brokenOff && now.armored()) {
                    continue;
                }
                ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_sound_wind_up", now.style());
                ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
                List<SoundEvent> swings = new ArrayList<>();
                List<SoundEvent> overTheHum = new ArrayList<>();
                List<String> seen = new ArrayList<>();
                // They go along with him, so the server sends them for the entity and not for a place. What lies over the hum of
                // Final Blow begins with it and is no blow.
                Consumer<PlayLevelSoundEvent.AtEntity> ear = event -> {
                    if (event.getSound() != null && event.getEntity() == player) {
                        (BlowSounds.overTheHum().contains(event.getSound().value()) ? overTheHum : swings).add(event.getSound().value());
                    }
                };
                boolean[] before = {false};
                int[] known = {0};
                NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, PlayLevelSoundEvent.AtEntity.class, ear);
                List<SoundEvent> others;
                try {
                    others = heard(() -> SpecialMoveGameTests.play(patch, now.move(), time -> {
                        boolean firm = SpecialProtection.cannotBeBrokenOff(player);
                        for (; known[0] < swings.size(); known[0]++) {
                            boolean blow = known[0] > 0;
                            if (blow ? !firm || before[0] != now.armored() : firm != now.armored()) {
                                seen.add(swings.get(known[0]).getLocation() + ": cannot be broken off " + firm + ", a tick before " + before[0]);
                            }
                            if (brokenOff) {
                                patch.applyStun(StunType.SHORT, 0.5F);
                            }
                        }
                        before[0] = firm;
                    }));
                } finally {
                    NeoForge.EVENT_BUS.unregister(ear);
                }
                List<SoundEvent> wanted = brokenOff ? List.of(now.windsUp().get()) : List.of(now.windsUp().get(), now.strikes().get());
                boolean swingsAgain = others.stream().anyMatch(sound -> sound.getLocation().getPath().startsWith("swing."));
                if (!overTheHum.equals(now.move() == SpecialMove.FINAL_BLOW ? BlowSounds.overTheHum() : List.of())) {
                    wrong.add(now.move().id() + ": over its wind-up " + overTheHum.stream().map(SoundEvent::getLocation).toList());
                }
                if (!swings.equals(wanted) || !seen.isEmpty() || swingsAgain) {
                    wrong.add(now.move().id() + (brokenOff ? ", broken off" : "") + ": " + swings.stream().map(SoundEvent::getLocation).toList()
                        + ", another swing " + swingsAgain + " " + seen);
                }
                patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
                SorceryPlayers.get(player).reset();
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The kicks and Final Blow have hits of their own, so that what hurts more also sounds stronger. */
    @GameTest(template = "empty")
    public static void heavyKicksAndFinalBlowHaveTheirOwnHits(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_kicks");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        SorceryPlayers.get(player).awaken();
        for (SpecialMove move : List.of(SpecialMove.FLYING_KICK, SpecialMove.BACK_KICK, SpecialMove.DROPKICK)) {
            assertLandsWith(helper, patch, (SpecialAnimation) SpecialClips.firstOf(move).get(), SorcerySounds.HIT_MASSIVE_KICK);
        }
        for (SpecialMove move : List.of(SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_UP, SpecialMove.CHASE_DOWN, SpecialMove.CHASE_ROUND, SpecialMove.CHASE_OFF)) {
            assertLandsWith(helper, patch, (SpecialAnimation) SpecialClips.firstOf(move).get(), SorcerySounds.HIT_QUICK_KICK);
        }
        assertLandsWith(helper, patch, SorcerySpecials.FINAL_BLOW.get(), SorcerySounds.HIT_FINAL);
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /** A heavy special has a depth under its hit and a gust when the enemy flies, each once. Final Blow has the depth in its own hit, a short hook neither. */
    @GameTest(template = "empty")
    public static void aHeavySpecialIsHeardToWeighAndToThrow(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.BACK_KICK, SpecialMove.FINAL_BLOW, SpecialMove.LIVER_BLOW)) {
            ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_sound_weight",
                move == SpecialMove.BACK_KICK ? FightingStyle.DIVERGENT : FightingStyle.STEP_IN);
            ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
            Zombie zombie = SpecialMoveGameTests.putBefore(helper, EntityType.ZOMBIE, move, 1.2);
            zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            zombie.setHealth(200.0F);
            List<SoundEvent> sounds = heard(() -> SpecialMoveGameTests.play(patch, move, time -> {}));
            long weights = sounds.stream().filter(sound -> sound == SorcerySounds.IMPACT_WEIGHT.get()).count();
            long gusts = sounds.stream().filter(sound -> sound == SorcerySounds.IMPACT_THROWN.get()).count();
            if (zombie.getHealth() == 200.0F || weights != (move == SpecialMove.BACK_KICK ? 1 : 0) || gusts != (move == SpecialMove.LIVER_BLOW ? 0 : 1)) {
                wrong.add(move.id() + ": the zombie lost " + (200.0F - zombie.getHealth()) + ", weight " + weights + " times, gust " + gusts + " times");
            }
            zombie.discard();
            SorceryPlayers.get(player).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The strong specials of all styles land with what meets the enemy: a sole, a leaping fist, a forehead, a blow into the floor. */
    @GameTest(template = "empty")
    public static void aStrongSpecialLandsWithItsOwnContact(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_contact");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        SorceryPlayers.get(player).awaken();
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.STEP_IN);
        assertLandsWith(helper, patch, SorcerySpecials.SLIDE_KICK.get(), SorcerySounds.HIT_QUICK_SOLE);
        assertLandsWith(helper, patch, SorcerySpecials.AIR_KICK.get(), SorcerySounds.HIT_QUICK_SOLE);
        assertLandsWith(helper, patch, SorcerySpecials.ZONE_BLOW.get(), SorcerySounds.HIT_QUICK_SMASH);
        assertLandsWith(helper, patch, SorcerySpecials.RISING_UPPERCUT.get(), SorcerySounds.HIT_QUICK_SMASH);
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.FOLDING);
        assertLandsWith(helper, patch, SorcerySpecials.CHASE_STOMP.get(), SorcerySounds.HIT_QUICK_SOLE);
        assertLandsWith(helper, patch, SorcerySpecials.CHASE_RUSH.get(), SorcerySounds.HIT_QUICK_SMASH);
        assertLandsWith(helper, patch, SorcerySpecials.CHASE_HEADBUTT.get(), SorcerySounds.HIT_QUICK_BONE);
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.DIVERGENT);
        assertLandsWith(helper, patch, SorcerySpecials.GUARD_CRASH.get(), SorcerySounds.HIT_MASSIVE_RAM);
        assertLandsWith(helper, patch, SorcerySpecials.AXE_KICK.get(), SorcerySounds.HIT_MASSIVE_SMASH);
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.BRACED);
        for (AnimationAccessor<SpecialAnimation> down : List.of(SorcerySpecials.GROUND_BLOW, SorcerySpecials.HAMMER, SorcerySpecials.ELBOW_DROP, SorcerySpecials.DROPKICK_CHASE)) {
            assertLandsWith(helper, patch, down.get(), SorcerySounds.HIT_MASSIVE_SMASH);
        }
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /** A strong special that throws nobody by itself has the short push under it, once for a whole crowd, and not the long weight of a throw. */
    @GameTest(template = "empty")
    public static void aStrongSpecialThatThrowsNobodyIsDeepOnce(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.TWO_HAND_PUSH, SpecialMove.GROUND_BLOW, SpecialMove.HAMMER)) {
            FormFight fight = new FormFight(helper, "sorcery_sound_depth", SpecialMoveGameTests.styleOf(move));
            fight.with(EntityType.HUSK, 1.2, 0.2);
            fight.with(EntityType.HUSK, 1.2, -0.4);
            SorceryPlayers.get(fight.player).setFocus(0.0F);
            List<SoundEvent> sounds = heard(() -> fight.starts(move).goesOn(60, tick -> { }));
            long deep = times(sounds, SorcerySounds.IMPACT_DEPTH);
            long weight = times(sounds, SorcerySounds.IMPACT_WEIGHT);
            fight.isOver(move.id() + ": depth " + deep + " times, weight " + weight + " times",
                deep == 1 && weight == 0 && fight.losses.stream().noneMatch(List::isEmpty), wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** The Focus that makes a special the strengthened one is heard going in, once, also in one that pays for each of its three blows; and never without Focus. */
    @GameTest(template = "empty")
    public static void theFocusInASpecialIsHeardOnce(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.TWO_HAND_PUSH, SpecialMove.AXE_KICK, SpecialMove.RETURN_BLOW, SpecialMove.BACK_KICK, SpecialMove.FINAL_BLOW, SpecialMove.KNEE_UP, SpecialMove.LIVER_BLOW, SpecialMove.HAMMER,
            SpecialMove.SIDE_SWEEP, SpecialMove.GROUND_BLOW)) {
            for (float focus : new float[] {1.0F, 0.0F}) {
                FormFight fight = new FormFight(helper, "sorcery_sound_voice", SpecialMoveGameTests.styleOf(move));
                fight.with(EntityType.HUSK, 1.1, 0.0);
                fight.with(EntityType.HUSK, 1.3, 0.7);
                SorceryPlayers.get(fight.player).setFocus(focus);
                List<SoundEvent> sounds = heard(() -> fight.starts(move).goesOn(60, tick -> { }));
                long voice = times(sounds, SorcerySounds.ENERGY_VOICE_STRIKE);
                fight.isOver(move.id() + " with " + focus + " of Focus: its voice " + voice + " times", voice == (focus > 0.0F ? 1 : 0), wrong);
            }
        }
        FormFight.done(helper, wrong);
    }

    /** After a leap he is heard as he comes down, on his feet or on his back, once. A blow that breaks the floor is a landing already, and who never leaves it lands nowhere. */
    @GameTest(template = "empty")
    public static void whoeverLeapsIsHeardAsHeComesDown(GameTestHelper helper) {
        record Lands(SpecialMove move, List<Supplier<SoundEvent>> with) {}
        List<String> wrong = new ArrayList<>();
        for (Lands one : List.of(
            new Lands(SpecialMove.FLYING_KICK, List.of(SorcerySounds.LAND_MASSIVE)),
            new Lands(SpecialMove.DROPKICK, List.of(SorcerySounds.LAND_BODY)),
            new Lands(SpecialMove.GROUND_BLOW, List.of()),
            new Lands(SpecialMove.TWO_HAND_PUSH, List.of()),
            new Lands(SpecialMove.LIVER_BLOW, List.of()))) {
            FormFight fight = new FormFight(helper, "sorcery_sound_landing", SpecialMoveGameTests.styleOf(one.move()));
            fight.with(EntityType.HUSK, 1.2, 0.0);
            SorceryPlayers.get(fight.player).setFocus(0.0F);
            List<ResourceLocation> landings = heard(() -> fight.starts(one.move()).goesOn(80, tick -> { })).stream()
                .map(SoundEvent::getLocation).filter(sound -> sound.getPath().startsWith("land.")).toList();
            fight.isOver(one.move().id() + " comes down with " + landings,
                landings.equals(one.with().stream().map(sound -> sound.get().getLocation()).toList()), wrong);
        }
        // With his head down in the somersault he is no body on the floor: he comes down once, after it.
        FormFight storm = new FormFight(helper, "sorcery_sound_landing", FightingStyle.FOLDING);
        storm.with(EntityType.HUSK, 1.2, 0.0);
        SorceryPlayers.get(storm.player).setFocus(0.0F);
        List<ResourceLocation> landings = heard(() -> storm.goesAlong(SorcerySpecials.CHASE_STORM_HOP, () -> storm.starts(SpecialMove.CHASE_STORM), tick -> { })).stream()
            .map(SoundEvent::getLocation).filter(sound -> sound.getPath().startsWith("land.")).toList();
        storm.isOver("the storm of kicks comes down with " + landings, landings.equals(List.of(SorcerySounds.LAND_QUICK.get().getLocation())), wrong);
        FormFight.done(helper, wrong);
    }

    private static void assertLandsWith(GameTestHelper helper, ServerPlayerPatch patch, SpecialAnimation special, Supplier<SoundEvent> wanted) {
        SoundEvent sound = special.getHitSound(patch, special.phases[0]);
        helper.assertTrue(sound == wanted.get(), special.getAccessor().registryName() + " lands with " + sound.getLocation());
    }

    /** Seven enemies and one blow: a full hit, and four tones after it, each lower. The next blow cuts off what is left. */
    @GameTest(template = "empty")
    public static void aBlowIntoACrowdGoesDownInTones(GameTestHelper helper) {
        // Far from every test, so that no blow of another one is heard here.
        Vec3 here = new Vec3(20000.5, 100.0, 20000.5);
        Vec3 elsewhere = here.add(100.0, 0.0, 0.0);
        List<String> crowd = listen(helper, here, 50.0);
        List<String> other = listen(helper, elsewhere, 1.0);
        for (int enemy = 0; enemy < 7; enemy++) {
            playHit(helper, here.add(enemy, 0.0, 0.0), 1.0F);
        }
        playHit(helper, elsewhere, 1.0F);
        play(helper, SorcerySounds.IMPACT_WEIGHT, elsewhere, 1.0F);
        helper.assertTrue(other.equals(List.of(heard(0, 1.0F, 1.0F), heard(0, 1.0F, 1.0F))),
            "another fight and the weight are heard as " + other);
        List<String> whole = new ArrayList<>();
        for (int enemy = 0; enemy < CROWD_TONES.size(); enemy++) {
            whole.add(tone(enemy, 0));
        }
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(crowd.equals(whole), "seven enemies are heard as " + crowd + ", expected " + whole);
            crowd.clear();
            playHit(helper, here, 1.0F);
            playHit(helper, here, 1.0F);
            playHit(helper, here, 1.0F);
        });
        // The second tone of that blow would be heard one tick later.
        helper.runAfterDelay(18, () -> playHit(helper, here, 1.0F));
        helper.runAfterDelay(30, () -> {
            List<String> wanted = List.of(tone(0, 15), tone(1, 15), tone(0, 18));
            helper.assertTrue(crowd.equals(wanted), "a blow and the next one are heard as " + crowd + ", expected " + wanted);
            helper.succeed();
        });
    }

    /** The arm to the side meets one enemy after the other: still one blow. Other hits three ticks apart are two blows. */
    @GameTest(template = "empty")
    public static void anArmThatSweepsAlongIsOneBlow(GameTestHelper helper) {
        // Far from every test, as above, and from that one.
        Vec3 arm = new Vec3(20000.5, 100.0, 20200.5);
        Vec3 fist = arm.add(0.0, 0.0, 100.0);
        List<String> swept = listen(helper, arm, 5.0);
        List<String> struck = listen(helper, fist, 5.0);
        Runnable both = () -> {
            play(helper, SorcerySounds.HIT_MASSIVE_SWEEP, arm, 1.0F);
            playHit(helper, fist, 1.0F);
        };
        both.run();
        // Two objects: the game keeps one time for each Runnable, so the same one given twice only runs at the later time.
        helper.runAfterDelay(3, () -> both.run());
        helper.runAfterDelay(20, () -> both.run());
        helper.runAfterDelay(21, () -> {
            // The second enemy is met when his tone is already due, so it is heard at once.
            List<String> wanted = List.of(heard(0, 1.0F, 1.0F), heard(3, 0.6F, CROWD_TONES.get(1)), heard(20, 1.0F, 1.0F));
            helper.assertTrue(swept.equals(wanted), "the arm is heard as " + swept + ", expected " + wanted);
            List<String> blows = List.of(tone(0, 0), tone(0, 3), tone(0, 20));
            helper.assertTrue(struck.equals(blows), "the fist is heard as " + struck + ", expected " + blows);
            helper.succeed();
        });
    }

    /** Cracks in the floor sound like stone, a wide one lower, and not like Epic Fight's slam; without a floor there is nothing. */
    @GameTest(template = "empty")
    public static void theFloorCracksWithItsOwnSound(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_floor");
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
        Vec3 floor = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
        List<SoundEvent> heard = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> ear = event -> {
            if (event.getPosition().closerThan(floor, 0.1)) {
                heard.add(event.getSound().value());
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, PlayLevelSoundEvent.AtPosition.class, ear);
        try {
            helper.assertTrue(FloorWave.crack(player, floor, 1.4) && FloorWave.crack(player, floor, 3.0), "the stone does not crack");
            FloorWave.crack(player, floor.add(0.0, 3.0, 0.0), 3.0);
        } finally {
            NeoForge.EVENT_BUS.unregister(ear);
        }
        helper.assertTrue(heard.equals(List.of(SorcerySounds.FLOOR_CRACK_SMALL.get(), SorcerySounds.FLOOR_CRACK_BIG.get())), "heard " + heard);
        helper.succeed();
    }

    /**
     * In battle mode with bare hands the step belongs to the clip, and each client plays it: the server sends none. In the ordinary
     * mode, and with a weapon, it sends the game's own.
     */
    @GameTest(template = "empty")
    public static void theGamesStepIsSilentWhereTheClipTreads(GameTestHelper helper) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, "sorcery_sound_step");
        SorceryPlayers.get(player).awaken();
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        for (int x = 0; x <= 2; x++) {
            helper.setBlock(new BlockPos(x, 1, 1), Blocks.STONE);
        }
        patch.toEpicFightMode(false);
        // The style's clips reach Epic Fight with the hands it finds in a tick.
        patch.modifyLivingMotionByCurrentItem(false);
        SoundEvent step = Blocks.STONE.defaultBlockState().getSoundType(player.level(), BlockPos.ZERO, player).getStepSound();
        List<SoundEvent> styleWalk = walk(helper, player);
        helper.assertTrue(!styleWalk.contains(step), "in battle mode the server sends the game's own step too");
        patch.toVanillaMode(false);
        helper.assertTrue(walk(helper, player).contains(step), "in the ordinary mode nobody hears him walk");
        patch.toEpicFightMode(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        patch.modifyLivingMotionByCurrentItem(false);
        helper.assertTrue(walk(helper, player).contains(step), "with a sword nobody hears him walk");
        helper.succeed();
    }

    /** Four blocks to and fro on the stone. The game treads once in one and two thirds of a block. */
    private static List<SoundEvent> walk(GameTestHelper helper, ServerPlayer player) {
        Vec3 begin = helper.absoluteVec(new Vec3(0.8, 2.0, 1.5));
        player.moveTo(begin.x, begin.y, begin.z);
        player.setOnGround(true);
        return heard(() -> {
            for (int stride = 0; stride < 20; stride++) {
                player.move(MoverType.SELF, new Vec3(stride % 10 < 5 ? 0.2 : -0.2, -0.05, 0.0));
            }
        });
    }

    private static void playHit(GameTestHelper helper, Vec3 at, float pitch) {
        play(helper, SorcerySounds.HIT_MASSIVE_SPECIAL, at, pitch);
    }

    private static void play(GameTestHelper helper, Supplier<SoundEvent> sound, Vec3 at, float pitch) {
        helper.getLevel().playSound(null, at.x, at.y, at.z, sound.get(), SoundSource.HOSTILE, 1.0F, pitch);
    }

    /**
     * The pitch of each enemy of one blow: in full, then 3, 5, 8 and 10 half tones lower. Written out and not asked of {@code CrowdSound}, which is what is
     * looked at. The two ticks from one to the next and the 0.6 of the volume are its other numbers.
     */
    private static final List<Float> CROWD_TONES = List.of(1.0F, 0.841F, 0.749F, 0.63F, 0.561F);

    /** How the enemy with this number is heard, when the blow landed so many ticks after the test began. */
    private static String tone(int enemy, int landed) {
        return heard(landed + enemy * 2L, enemy == 0 ? 1.0F : 0.6F, CROWD_TONES.get(enemy));
    }

    private static String heard(long tick, float volume, float pitch) {
        return String.format(Locale.ROOT, "%d: %.2f at %.2f", tick, volume, pitch);
    }

    /** Every sound sent near this place from now on, with its tick. Stays for the rest of the run: the place belongs to one test. */
    private static List<String> listen(GameTestHelper helper, Vec3 place, double blocks) {
        long begin = helper.getLevel().getGameTime();
        List<String> sounds = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> ear = event -> {
            if (event.getPosition().closerThan(place, blocks)) {
                sounds.add(heard(event.getLevel().getGameTime() - begin, event.getNewVolume(), event.getNewPitch()));
            }
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, PlayLevelSoundEvent.AtPosition.class, ear);
        return sounds;
    }
}
