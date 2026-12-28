package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.special.ZoneBreach;
import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The limbs with which a skill of cursed energy works are violet, and small blocks rise from them: the arms for a skill of the hands, and
 * only for as long as it works. The legs of the cursed dash are {@link QuickLegsLook}, those of a jump that is charged {@link ChargedLegs}. A
 * skill of the whole body, such as breaking free, has none.
 * <p>
 * That the skill key is only held is seen at the faint fire of his body ({@link BurningBody}). From his own eyes that one is not drawn, so
 * there the blocks rise from his forearms as long as the key is on and his bar holds the price of a skill.
 * <p>
 * While the Focus burns on his fists as well, the skin stays blue and only the blocks are violet, so that both can be read.
 */
final class VioletLimbs implements DrawnEffect {

    private static final double FARTHEST = 48.0;
    private static final double COMES = 0.12;
    private static final double GOES = 0.10;
    /** The legs of a jump, until {@link QuickLegsLook} has them: the push lies between the two. */
    private static final double LEGS_GO = 0.25;
    private static final int PICTURES_A_SECOND = 20;
    private static final int BLOCKS_A_LIMB = 5;
    /** So many times a second a block runs from the elbow to the fist. */
    private static final double RUNS = 1.6;
    private static final double BLOCK = 0.055;
    /** From the middle of the limb. */
    private static final double BESIDE = 0.17;
    private static final double SMALLER_IN_FIRST_PERSON = 0.6;
    private static final Set<Limb> LEGS = Set.of(Limb.RIGHT_LEG, Limb.LEFT_LEG);

    /** Whose limbs are violet now, by network id. */
    private static final Map<Integer, VioletLimbs> SEEN = new HashMap<>();

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    private final SkillInUse skill;
    /** With what the skill works; null = with what strikes in his clip. */
    @Nullable private Set<Limb> worksWith;
    private boolean works;
    private final Map<Limb, Double> strengths = new EnumMap<>(Limb.class);
    private float last;

    private VioletLimbs(AbstractClientPlayer player, LivingEntityPatch<?> patch) {
        this.player = player;
        this.patch = patch;
        this.skill = new SkillInUse(patch);
    }

    static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            SEEN.clear();
            return;
        }
        for (AbstractClientPlayer player : level.players()) {
            if (showsTheKey(player) || runsBehindHisForearms(player) || lightsTheLegs() && chargesAJump(player)) {
                of(player);
            }
        }
    }

    /** The world is left. */
    static void forgetAll() {
        SEEN.clear();
    }

    /** A skill of the hands works. */
    static void work(@Nullable Entity somebody) {
        works(somebody, Limb.FISTS, false);
    }

    /** A skill works with the hand or the foot that strikes in his clip. @param isStillToStrike its blow is still to come */
    static void strikes(@Nullable Entity somebody, boolean isStillToStrike) {
        works(somebody, null, isStillToStrike);
    }

    private static void works(@Nullable Entity somebody, @Nullable Set<Limb> with, boolean hasBlow) {
        VioletLimbs limbs = EffectSwitches.SKILL_LIMBS.isOn() && somebody instanceof AbstractClientPlayer player ? of(player) : null;
        if (limbs != null) {
            // Of a blow that has landed already it is the limb of that one, also when he strikes on.
            limbs.worksWith = with == null && !hasBlow ? limbs.thatStrike() : with;
            limbs.skill.begins(hasBlow);
        }
    }

    /** The limbs of this player, or null when nothing of him is to be drawn. */
    @Nullable
    private static VioletLimbs of(AbstractClientPlayer player) {
        VioletLimbs seen = SEEN.get(player.getId());
        if (seen != null && seen.player == player) {
            return seen;
        }
        AbstractClientPlayer viewer = Minecraft.getInstance().player;
        LivingEntityPatch<?> patch = viewer == null || player.distanceToSqr(viewer) > FARTHEST * FARTHEST || !DrawnEffects.isThere(player)
            ? null : EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        VioletLimbs limbs = patch == null ? null : new VioletLimbs(player, patch);
        if (limbs == null || !DrawnEffects.start(limbs, 0.0F)) {
            return null;
        }
        SEEN.put(player.getId(), limbs);
        return limbs;
    }

    /** The legs of a jump that is charged; {@link ChargedLegs} has them unless a tester has switched it off. */
    private static boolean lightsTheLegs() {
        return EffectSwitches.SKILL_LIMBS.isOn() && !EffectSwitches.JUMP_LEGS.isOn();
    }

    private static boolean chargesAJump(AbstractClientPlayer player) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        return patch != null && CursedJump.isCharging(patch);
    }

    /** Are his forearms violet because the key is held? */
    private static boolean showsTheKey(AbstractClientPlayer player) {
        return EffectSwitches.SKILL_KEY.isOn() && SorceryPlayers.view(player).skillKey() && (!EffectSwitches.SKILL_LIMBS.isOn() || LimbPlace.isHisOwnView(player));
    }

    /** In the Zone the Base style runs behind them, and they stop what comes from the front: he is to be seen as covered. */
    private static boolean runsBehindHisForearms(AbstractClientPlayer player) {
        LivingEntityPatch<?> patch = EffectSwitches.SKILL_LIMBS.isOn() ? EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class) : null;
        return patch != null && ZoneBreach.isBehindHisForearms(patch);
    }

    private Set<Limb> violetNow(float seconds) {
        Set<Limb> violet = EnumSet.noneOf(Limb.class);
        if (showsTheKey(player) || runsBehindHisForearms(player)) {
            violet.addAll(Limb.FISTS);
        }
        works = skill.goesOn(seconds);
        if (EffectSwitches.SKILL_LIMBS.isOn()) {
            if (CursedJump.isCharging(patch)) {
                violet.addAll(lightsTheLegs() ? LEGS : Set.of());
            } else if (works) {
                violet.addAll(worksWith == null ? thatStrike() : worksWith);
            }
        }
        return violet;
    }

    private Set<Limb> thatStrike() {
        Set<Limb> strike = EnumSet.noneOf(Limb.class);
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (playing.getRealAnimation().get() instanceof AttackAnimation attack) {
            // While he still blends into the clip, it has not begun.
            float time = playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime();
            LimbPlace.thatStrike(attack.getPhaseByTime(time).colliders).stream().map(Limb::of).filter(Limb::isLong).forEach(strike::add);
        }
        return strike;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        boolean there = DrawnEffects.isThere(player);
        Set<Limb> violet = there ? violetNow(seconds) : Set.of();
        boolean keptBack = BurningBody.keepsVioletBack(player);
        if (keptBack) {
            strengths.clear();
        }
        violet.forEach(limb -> strengths.putIfAbsent(limb, 0.0));
        strengths.replaceAll((limb, strength) -> Mth.clamp(strength + (violet.contains(limb) ? passed / COMES : -passed / (LEGS.contains(limb) ? LEGS_GO : GOES)), 0.0, 1.0));
        strengths.entrySet().removeIf(limb -> limb.getValue() <= 0.0 && !violet.contains(limb.getKey()));
        if (!there || strengths.isEmpty() && !works) {
            SEEN.remove(player.getId(), this);
            return false;
        }
        if (!keptBack && !BurningBody.isHidden(player, patch) && !BlackFlashView.hidesEnergy(player, partialTick)) {
            Pose pose = patch.getAnimator().getPose(partialTick);
            strengths.forEach((limb, strength) -> draw(brush, pose, limb, strength, seconds, partialTick));
        }
        return true;
    }

    private void draw(Brush brush, Pose pose, Limb limb, double strength, float seconds, float partialTick) {
        boolean ownEyes = LimbPlace.isHisOwnView(player);
        boolean isArm = Limb.FISTS.contains(limb);
        if (ownEyes && !isArm) {
            return; // His legs are out of his sight.
        }
        boolean focusBurns = isArm && EffectSwitches.FIRE.isOn() && SorceryPlayers.view(player).energy() != EnergyShown.NONE;
        if (!ownEyes && !focusBurns) {
            LimbCoat.draw(brush, patch, pose, limb.lower(), limb.length(), true, (int) (seconds * PICTURES_A_SECOND), strength, partialTick);
        }
        for (int i = 0; i < BLOCKS_A_LIMB; i++) {
            double runs = seconds * RUNS + (double) i / BLOCKS_A_LIMB;
            double way = runs % 1.0;
            double angle = i * 2.4 + 1.1 * (int) runs;
            double size = BLOCK * strength * Math.min(1.0, way * 5.0) * Math.min(1.0, (1.0 - way) * 3.0) * (ownEyes ? SMALLER_IN_FIRST_PERSON : 1.0);
            if (size > 0.006) {
                Vec3 place = LimbPlace.seen(patch, pose, limb.lower(), new Vec3(BESIDE * Math.cos(angle), 0.02 + 0.30 * way, BESIDE * Math.sin(angle)), partialTick);
                brush.block(place.add(0.0, 0.10 * way * way, 0.0), size, new Quaternionf().rotationXYZ(seconds * 5.0F + i, i, 0.0F), EffectColors.CURSED_ENERGY);
            }
        }
    }
}
