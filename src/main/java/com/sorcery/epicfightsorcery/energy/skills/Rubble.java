package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import com.sorcery.epicfightsorcery.world.entity.RubbleStone;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.damagesource.EpicFightDamageTypeTags;
import yesman.epicfight.world.damagesource.StunType;

/**
 * The Rubble: he tears a piece out of the ground, heaves it over his head, charges it with cursed energy and throws it (the author: "very long, a
 * long charge, but it hurts and goes through a block"). It is there to close one gap of the close fighters, the distance, so the Trickster, who has
 * his leaps, does not have it. Whoever it meets stays on his feet, bent over and pushed back a step, long enough to run to him.
 * <p>
 * It comes in place of the special of the special key, from standing, with the skill key on. What keeps it fair is the time: about four seconds in
 * which any blow that hurts him breaks it off; whoever struck him from near then gets the stone on his head. The price goes when the charge begins. A copy flies, the ground keeps its blocks.
 * <p>
 * The moments an effect can hang on: {@link #tearsOut}, {@link #charges}, {@link #throwsIt}, {@link #meets} for each it hits, {@link #breaks}. A client
 * sees the first three at the stone itself ({@link RubbleStone#stage}).
 */
public final class Rubble {
    private Rubble() {}

    /** {@code epicfight_sorcery:rubble}. */
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "rubble"));

    private static final float TICKS_PER_SECOND = 20.0F;
    /** So many blocks ahead of his eyes the place he looks at is searched. */
    private static final double LOOKS = 32.0;
    /** How exactly he has to look at a body to aim at it, in blocks beside it. */
    private static final float LOOKS_BESIDE = 0.3F;
    /** From how high above the floor the stone still breaks it. */
    private static final double BREAKS_THE_FLOOR_FROM = 1.5;

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(Rubble::afterABlow);
    }

    // =====================================================================
    // The form
    // =====================================================================

    /** Which form this player throws: one block, or the big chunk once he has its node of the skill tree. */
    public static RubbleForm formOf(ServerPlayer player) {
        return EnergySkill.RUBBLE_CHUNK.has(player) ? RubbleForm.CHUNK : RubbleForm.BLOCK;
    }

    /** How many times the skill's price this form costs. */
    private static float times(RubbleForm form) {
        return form == RubbleForm.CHUNK ? SorceryConfig.ENERGY_SKILLS.rubbleChunkPriceTimes.get().floatValue() : 1.0F;
    }

    // =====================================================================
    // In his hands
    // =====================================================================

    /** Server. The special key is pressed: does the Rubble come in place of the special? Takes nothing yet. */
    public static boolean comes(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        return EnergyRules.comes(EnergySkill.RUBBLE.has(player), SkillKey.isOn(player), EnergySkill.RUBBLE.canPay(player, times(formOf(player))))
            && SpecialPress.styleInHand(patch).filter(EnergySkill.RUBBLE::suits).isPresent() && SpecialPress.standsFree(patch);
    }

    /** Server. He bends down to the ground. */
    public static void begins(ServerPlayerPatch patch) {
        patch.playAnimationSynchronized(SorceryBodyClips.rubble(formOf(patch.getOriginal())), 0.0F);
        FightLog.note(patch.getOriginal(), "Rubble: he pulls at the ground, " + formOf(patch.getOriginal()).shownName() + ".");
    }

    /** The stone he lifts now, or null. Public for the GameTests. */
    @Nullable
    public static RubbleStone inHisHands(ServerPlayer player) {
        return player.getData(SorceryAttachments.RUBBLE_IN_HIS_HANDS).orElse(null);
    }

    /** Server, asked by the clip. The ground gives: the stone is there. */
    static void tearsOut(ServerPlayerPatch patch, RubbleForm form) {
        ServerPlayer player = patch.getOriginal();
        RubbleStone stone = SorceryEntities.RUBBLE_STONE.get().create(player.level());
        if (stone == null) {
            return;
        }
        BlockPos place = groundAt(player, patch.getYRot(), form);
        BlockState ground = canBeCopied(player.level(), place) ? player.level().getBlockState(place) : Blocks.COBBLESTONE.defaultBlockState();
        stone.isTornOutBy(player, form, ground);
        player.level().addFreshEntity(stone);
        player.setData(SorceryAttachments.RUBBLE_IN_HIS_HANDS, Optional.of(stone));
        dust(player.level(), place, ground);
    }

    /** The block before his feet he tears at; where none can be copied there, the one he stands on. Both sides ask: a client draws where it was. */
    public static BlockPos groundAt(Entity player, float yaw, RubbleForm form) {
        Level level = player.level();
        BlockPos under = player.getOnPos();
        Vec3 place = player.position().add(SpecialPaths.ahead(yaw).scale(form.tornAhead()));
        BlockPos ahead = BlockPos.containing(place.x, under.getY(), place.z);
        return Stream.of(ahead, ahead.below(), under, under.below()).filter(one -> canBeCopied(level, one)).findFirst().orElse(under);
    }

    private static boolean canBeCopied(Level level, BlockPos place) {
        BlockState state = FloorWave.blockAt(level, place);
        return state.getRenderShape() == RenderShape.MODEL && !state.hasBlockEntity() && state.isCollisionShapeFullBlock(level, place);
    }

    /** Server, asked by the clip. The stone lies over his head: he pays, and the cursed energy goes in. Without the price it breaks off. */
    static void charges(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        RubbleStone stone = inHisHands(player);
        if (stone == null || !EnergySkill.RUBBLE.pay(player, times(stone.form()))) {
            breaksOff(patch, "nothing left to pay with");
            return;
        }
        stone.charges();
        EnergyVoice.flaresUp(player);
    }

    /** Server, asked by the clip. It leaves his hands, toward the place he looks at. */
    static void throwsIt(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        RubbleStone stone = inHisHands(player);
        player.removeData(SorceryAttachments.RUBBLE_IN_HIS_HANDS);
        if (stone == null || stone.isRemoved()) {
            return;
        }
        RubbleForm form = stone.form();
        // His body no longer turns, so the throw goes where his body faces, however he has turned his head since.
        float yaw = patch.getYRot();
        Vec3 ahead = SpecialPaths.ahead(yaw);
        Vec3 eyes = player.getEyePosition();
        Vec3 hands = player.position().add(ahead.scale(form.leavesAhead())).add(0.0, form.leavesUp(), 0.0);
        BlockHitResult between = clip(player, eyes, hands);
        if (between.getType() != HitResult.Type.MISS) {
            // A wall or a low ceiling is between: it breaks there.
            stone.setPos(between.getLocation());
            breaks(stone);
            return;
        }
        Vec3 way = looksAt(player, eyes, Vec3.directionFromRotation(player.getXRot(), yaw)).subtract(hands);
        double speed = SorceryConfig.ENERGY_SKILLS.rubbleSpeed.get();
        double steep = Math.toRadians(RubbleRules.steepness(way.dot(ahead), way.y, speed));
        stone.flies(hands, ahead.scale(Math.cos(steep)).add(0.0, Math.sin(steep), 0.0).scale(speed / TICKS_PER_SECOND), yaw);
    }

    /** The middle of the body he looks at, or the place on the block behind it. */
    private static Vec3 looksAt(ServerPlayer player, Vec3 eyes, Vec3 look) {
        Vec3 end = clip(player, eyes, eyes.add(look.scale(LOOKS))).getLocation();
        EntityHitResult body = ProjectileUtil.getEntityHitResult(player.level(), player, eyes, end, new AABB(eyes, end).inflate(1.0),
            other -> other instanceof LivingEntity living && living.isAlive() && BlowTargets.mayHurt(player, living), LOOKS_BESIDE);
        return body == null ? end : body.getEntity().getBoundingBox().getCenter();
    }

    /** Server, asked by the stone in each tick: does he still carry it? */
    public static boolean isInHisHands(RubbleStone stone) {
        ServerPlayer player = stone.thrower();
        return player != null && player.isAlive() && !player.isRemoved() && player.level() == stone.level() && inHisHands(player) == stone
            && formHeLifts(EpicFightCapabilities.getServerPlayerPatch(player)).isPresent();
    }

    /** The form he is lifting now; empty in every other move, and once it has left his hands. */
    private static Optional<RubbleForm> formHeLifts(@Nullable ServerPlayerPatch patch) {
        if (patch == null) {
            return Optional.empty();
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return playing.getRealAnimation().get() instanceof RubbleAnimation clip
            && (playing.getAnimation().get().isLinkAnimation() || playing.getElapsedTime() < clip.form().releases()) ? Optional.of(clip.form()) : Optional.empty();
    }

    /**
     * Server. The big chunk is about to be thrown: from here on a blow still hurts him, but does not break it off, stagger or push him. It begins
     * when the energy goes in, so the violet veins in the stone are the sign of it.
     */
    public static boolean isBeyondStopping(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return formHeLifts(patch).filter(form -> form == RubbleForm.CHUNK && !patch.getAnimator().getPlayerFor(null).getAnimation().get().isLinkAnimation()
            && patch.getAnimator().getPlayerFor(null).getElapsedTime() >= form.releases() - SorceryConfig.ENERGY_SKILLS.rubbleChunkArmorSeconds.get().floatValue()).isPresent();
    }

    /** Server, asked by the stone. The move that carried it is over: it falls to pieces and hurts nobody. */
    public static void crumbles(RubbleStone stone) {
        if (stone.thrower() != null && inHisHands(stone.thrower()) == stone) {
            stone.thrower().removeData(SorceryAttachments.RUBBLE_IN_HIS_HANDS);
        }
        dust(stone.level(), stone.blockPosition(), stone.ground());
        stone.discard();
    }

    /** A blow that hurts him before the throw breaks it off (the big chunk only until {@link #isBeyondStopping}), also one that would not stagger him or that golden hearts take. Fire, poison and a fall do not. */
    private static void afterABlow(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getNewDamage() + event.getReduction(DamageContainer.Reduction.ABSORPTION) > 0.0F
                && event.getSource().getEntity() instanceof Entity attacker && attacker != player) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (isBeyondStopping(player)) {
                FightLog.note(player, "Rubble: a blow does not stop the big chunk any more.");
            } else if (formHeLifts(patch).isPresent()) {
                fallsOn(player, attacker);
                breaksOff(patch, "a blow");
            }
        }
    }

    /**
     * A blow has loosened his hands with the stone in them: it falls on whoever struck him, if he stands near enough. It breaks on him and bends
     * him over, without damage. From farther away, or before the stone is out of the ground, nothing falls.
     */
    private static void fallsOn(ServerPlayer player, Entity attacker) {
        RubbleStone stone = inHisHands(player);
        if (stone == null || !(attacker instanceof LivingEntity enemy) || !enemy.isAlive() || !BlowTargets.mayHurt(player, enemy)
                || enemy.distanceTo(player) > SorceryConfig.ENERGY_SKILLS.rubbleDropReach.get()) {
            return;
        }
        player.removeData(SorceryAttachments.RUBBLE_IN_HIS_HANDS);
        stone.setPos(enemy.position().add(0.0, stone.form().halfHeight(), 0.0));
        breaks(stone);
        Stuns.bendOver(enemy, SorceryConfig.ENERGY_SKILLS.rubbleDropStunSeconds.get().floatValue());
        FightLog.note(player, "Rubble: the stone falls on " + enemy.getName().getString() + ".");
    }

    private static void breaksOff(ServerPlayerPatch patch, String why) {
        ServerPlayer player = patch.getOriginal();
        RubbleStone stone = inHisHands(player);
        player.removeData(SorceryAttachments.RUBBLE_IN_HIS_HANDS);
        if (stone != null) {
            crumbles(stone);
        }
        patch.playAnimationSynchronized(Animations.BIPED_IDLE, 0.0F);
        FightLog.note(player, "Rubble: broken off, " + why + ".");
    }

    // =====================================================================
    // In the air
    // =====================================================================

    /**
     * Server, asked by the stone for each tick of its flight. It breaks at the first body it hurts, or at the first block.
     *
     * @return false when it is broken
     */
    public static boolean fliesOn(RubbleStone stone, Vec3 from, Vec3 to) {
        ServerPlayer player = stone.thrower();
        if (player == null || player.isRemoved() || player.level() != stone.level()) {
            crumbles(stone);
            return false;
        }
        BlockHitResult wall = clip(player, from, to);
        boolean ends = wall.getType() != HitResult.Type.MISS;
        Vec3 end = ends ? wall.getLocation() : to;
        List<LivingEntity> near = inTheWay(stone, player, from, end);
        // It breaks at the first one, and beside him only whom the stone itself touches is hurt too. One after the other: whoever slips through a dodge lets it fly on to the next.
        for (LivingEntity first : near) {
            Vec3 touch = touches(stone, player, first, from, end);
            if (touch != null) {
                stone.setPos(touch);
                List<LivingEntity> hurt = near.stream().filter(other -> other == first || boxOf(stone, other, 0.0).contains(touch))
                    .filter(other -> meets(stone, player, other)).toList();
                if (!hurt.isEmpty()) {
                    FightLog.note(player, "Rubble: the stone meets " + hurt.size() + " after " + Math.round(stone.flown()) + " blocks.");
                    breaks(stone);
                    return false;
                }
            }
        }
        if (ends) {
            stone.setPos(end);
            breaks(stone);
        }
        return !ends;
    }

    /** Whom it touches on this stretch and has not tried before, the first one first; nobody behind a wall. */
    private static List<LivingEntity> inTheWay(RubbleStone stone, ServerPlayer player, Vec3 from, Vec3 to) {
        double wide = stone.form().halfWidth() + widerNow(stone);
        return stone.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(wide), other -> other.isAlive() && BlowTargets.mayHurt(player, other)
                && !stone.hasTried(other) && Optional.ofNullable(touches(stone, player, other, from, to))
                    .filter(touch -> clip(player, touch, other.getBoundingBox().getCenter()).getType() == HitResult.Type.MISS).isPresent())
            .stream().sorted(Comparator.comparingDouble(other -> from.distanceToSqr(touches(stone, player, other, from, to)))).toList();
    }

    /** Where the middle of the stone is when it touches him on this stretch; null when it passes him. */
    @Nullable
    private static Vec3 touches(RubbleStone stone, ServerPlayer player, LivingEntity other, Vec3 from, Vec3 to) {
        // For an enemy it is wider by what a throw from far gives on top. Whoever is no enemy is met by the stone itself alone.
        AABB box = boxOf(stone, other, BlowTargets.isMeant(player, other) ? widerNow(stone) : 0.0);
        return box.contains(from) ? from : box.clip(from, to).orElse(null);
    }

    /** The middle of the stone in this box means that it touches him: his body, wider by the half of the stone and by {@code more}. */
    private static AABB boxOf(RubbleStone stone, LivingEntity other, double more) {
        return other.getBoundingBox().inflate(stone.form().halfWidth() + more, stone.form().halfHeight() + more, stone.form().halfWidth() + more);
    }

    private static double widerNow(RubbleStone stone) {
        return RubbleRules.wider(stone.flown(), SorceryConfig.ENERGY_SKILLS.rubbleWiderAtHand.get(), SorceryConfig.ENERGY_SKILLS.rubbleWiderFar.get(),
            SorceryConfig.ENERGY_SKILLS.rubbleWidestFrom.get());
    }

    /** Server. The stone meets him: damage through a raised guard, a stagger on his feet and a push of a step. Public for the GameTests. @return whether it hurt him */
    public static boolean meets(RubbleStone stone, ServerPlayer player, LivingEntity other) {
        stone.tries(other);
        boolean guarded = SpecialBlows.isGuardingAgainst(other, player);
        if (!Prick.hurts(source(stone, player), other, SorceryConfig.BALANCE.damage(stone.form().damage()))) {
            return false;
        }
        if (guarded) {
            SpecialBlows.blockBroken(player, other);
        }
        if (other.isAlive()) {
            Stuns.bendOver(other, SorceryConfig.ENERGY_SKILLS.rubbleStunSeconds.get().floatValue());
            Vec3 way = stone.getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize();
            SpecialEffects.push(other, SorceryConfig.ENERGY_SKILLS.rubblePushBlocks.get().floatValue(), other.position().subtract(way));
        }
        return true;
    }

    /** The damage of the stone: no blow of his body, and no guard stops it. Public for the GameTests. */
    public static EpicFightDamageSource source(RubbleStone stone, ServerPlayer player) {
        return new EpicFightDamageSource(
            player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE), stone, player, stone.position())
            // The stagger comes from meets, with the length of the settings.
            .setStunType(StunType.NONE)
            .addRuntimeTag(EpicFightDamageTypeTags.GUARD_PUNCTURE)
            // The same for a plain shield, which asks Minecraft's own tag.
            .addRuntimeTag(DamageTypeTags.BYPASSES_SHIELD);
    }

    /** Server. It breaks where it is. Dust of its own blocks and Epic Fight's cracks in a floor close under it; no block changes. */
    private static void breaks(RubbleStone stone) {
        ServerPlayer player = stone.thrower();
        dust(stone.level(), stone.blockPosition(), stone.ground());
        if (stone.form() == RubbleForm.CHUNK) {
            Stream.of(new Vec3(0.5, 0.0, 0.5), new Vec3(-0.5, 0.0, 0.5), new Vec3(0.5, 0.0, -0.5), new Vec3(-0.5, 0.0, -0.5))
                .map(side -> BlockPos.containing(stone.position().add(side))).distinct().filter(place -> !place.equals(stone.blockPosition()))
                .forEach(place -> dust(stone.level(), place, stone.ground()));
        }
        if (player != null) {
            FloorWave.floorUnder(player, stone.position(), BREAKS_THE_FLOOR_FROM).ifPresent(floor -> FloorWave.crack(player, floor, 2.0 * stone.form().halfWidth()));
        }
        stone.discard();
    }

    /** The game's own dust and sound of a broken block. The pieces that lie about and the energy in them are drawn by {@code client/fx/RubbleEnergy}. */
    private static void dust(Level level, BlockPos place, BlockState ground) {
        level.levelEvent(null, LevelEvent.PARTICLES_DESTROY_BLOCK, place, Block.getId(ground));
    }

    private static BlockHitResult clip(ServerPlayer player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        RubbleForm form = formOf(player);
        return form.shownName() + (inHisHands(player) != null ? ": in his hands"
            : !EnergySkill.RUBBLE.canPay(player, times(form)) ? ": too little energy, the plain special comes"
            : SkillKey.isOn(player) ? ": the next special from standing is one" : ": ready; needs the skill key");
    }
}
