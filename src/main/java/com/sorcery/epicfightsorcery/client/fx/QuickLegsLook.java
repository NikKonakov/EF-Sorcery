package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.combat.defense.DefenseStep;
import com.sorcery.epicfightsorcery.energy.skills.CursedRun;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** The cursed dash and its dodge aside, the cursed sprint and the cursed jump: his legs are violet, blocks stay hanging behind both ankles and his hips, and every step leaves a print that burns out and is heard. */
public final class QuickLegsLook implements DrawnEffect {

    /** The message may come before the clip or the speed: so long it is waited for them. */
    private static final float WAITS = 0.25F;
    private static final double COAT_COMES = 0.08;
    private static final double COAT_GOES = 0.30;
    /** In a jump the legs burn only as he leaps up: after that a lit shoe says that a push off the air is left ({@link LitSoles}). */
    private static final double LEGS_OF_A_JUMP = 0.45;
    private static final int PICTURES_A_SECOND = 20;
    private static final double CRACKS_LAST = 0.8;
    private static final double CRACKS_WIDE = 0.93;
    /** A jump that ends in no ground, such as over the void or in creative flight, leaves no trail for longer. */
    private static final float LONGEST_JUMP = 5.0F;
    /** Blocks from one print to the next, and how long one is seen. */
    private static final double STRIDE = 1.15;
    /** The cursed sprint is long: with a print every second step it does not crackle. */
    private static final double RUN_STRIDE = 2.3;
    private static final double PRINT_LASTS = 0.5;
    private static final double PRINT = 0.14;
    /** Where the hips are, in blocks over his feet. */
    private static final double HIPS = 0.6;

    /** Whether the trail behind the player at this computer goes on. Only the check of the game asks. */
    private static boolean trailGoesOn;
    /** Who has a trail now, by network id. */
    private static final Set<Integer> TRAILING = new HashSet<>();

    private record Print(Vec3 place, Scatter thrown, float seconds) {}

    private final LivingEntity player;
    private final LivingEntityPatch<?> patch;
    private final RandomSource random;
    private final boolean jumps;
    private final Wake right = new Wake(0.10);
    private final Wake left = new Wake(0.10);
    private final Wake hips = new Wake(0.05);
    private final Scatter pushedOff;
    private final Vec3 from;
    private final List<Print> prints = new ArrayList<>();
    private boolean dashes;
    /** When his dash was over, or no time as yet. */
    private float over = Float.MAX_VALUE;
    /** Of the violet on his legs, 0 to 1. */
    private double strength;
    private float last;
    private int steps;
    private Vec3 lastPrint;
    private double stride = STRIDE;

    /** @param jumps his legs carry him up, until he is on the ground again */
    static void at(@Nullable Entity player, boolean jumps, int seed) {
        LivingEntityPatch<?> patch = player == null || !EffectSwitches.QUICK_LEGS.isOn() ? null : EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        if (patch != null) {
            DrawnEffects.start(new QuickLegsLook(patch, jumps, RandomSource.create(seed)), 0.0F);
        }
    }

    /** For the check of the game. */
    public static boolean isTrailSeen() {
        return trailGoesOn;
    }

    static boolean isTrailing(Entity player) {
        return TRAILING.contains(player.getId());
    }

    /** The world is left. */
    static void forgetAll() {
        TRAILING.clear();
    }

    private QuickLegsLook(LivingEntityPatch<?> patch, boolean jumps, RandomSource random) {
        this.player = patch.getOriginal();
        this.patch = patch;
        this.random = random;
        this.jumps = jumps;
        this.from = player.position().add(0.0, 0.02, 0.0);
        this.lastPrint = from;
        Vec3 back = Vec3.directionFromRotation(0.0F, player.getYRot() + 180.0F);
        this.pushedOff = Scatter.of(from.add(0.0, 0.1, 0.0), from.y, back.add(0.0, 0.8, 0.0).normalize(), 14, 5.0, 0.10, 0.6, EffectColors.CURSED_ENERGY, random);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (!DrawnEffects.isThere(player)) {
            TRAILING.remove(player.getId());
            return false;
        }
        boolean inADash = patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof DefenseStep step && step.isQuick();
        if (CursedRun.isRunning(player)) {
            inADash = true;
            stride = RUN_STRIDE;
        }
        // Not by the clip of the jump: a blow in the air puts its own in the place of that one, and his legs still carry him.
        inADash |= jumps && seconds < LONGEST_JUMP && (!player.onGround() || seconds < WAITS) && !player.isInWater() && !player.isPassenger();
        dashes |= inADash;
        if (over == Float.MAX_VALUE && (dashes ? !inADash : seconds > WAITS)) {
            over = seconds;
            TRAILING.remove(player.getId());
        }
        boolean unseen = VanishView.isUnseen(patch);
        if (unseen) {
            // In a dodge aside nobody sees him for a blink, and nothing is to show the way he goes. Only his image stays where he was.
            right.breaksOff();
            left.breaksOff();
            hips.breaksOff();
            lastPrint = player.getPosition(partialTick);
        } else if (over == Float.MAX_VALUE && dashes) {
            TRAILING.add(player.getId());
            goesOn(seconds, partialTick);
        }
        if (player == Minecraft.getInstance().player) {
            trailGoesOn = over == Float.MAX_VALUE && dashes && !unseen;
        }
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        // Also when he runs off an edge in the sprint.
        boolean areDark = seconds >= LEGS_OF_A_JUMP && (jumps && EffectSwitches.AIR_PUSHES.isOn() || LitSoles.areSeen(player));
        strength = Mth.clamp(strength + (over == Float.MAX_VALUE && !areDark ? passed / COAT_COMES : -passed / COAT_GOES), 0.0, 1.0);
        // From his own eyes all of it lies behind him and under him.
        if (strength > 0.0 && !LimbPlace.isHisOwnView(player) && !unseen && !BurningBody.keepsVioletBack(player) && !BlackFlashView.hidesEnergy(player, partialTick)) {
            Pose pose = patch.getAnimator().getPose(partialTick);
            for (Limb leg : new Limb[] {Limb.RIGHT_LEG, Limb.LEFT_LEG}) {
                LimbCoat.draw(brush, patch, pose, leg.lower(), leg.length(), true, (int) (seconds * PICTURES_A_SECOND), strength, partialTick);
            }
        }
        if (seconds < CRACKS_LAST) {
            brush.onTheFloor(EffectSheet.cracks(seconds < 0.25), from, EffectSheet.CRACKS_BLOCKS * CRACKS_WIDE * Math.min(1.0, (CRACKS_LAST - seconds) / 0.2));
        }
        boolean goesOn = over == Float.MAX_VALUE || strength > 0.0 || seconds < CRACKS_LAST;
        goesOn |= right.draw(brush, seconds);
        goesOn |= left.draw(brush, seconds);
        goesOn |= hips.draw(brush, seconds);
        goesOn |= pushedOff.draw(brush, seconds);
        for (Print print : prints) {
            goesOn |= draw(brush, print, seconds);
        }
        return goesOn;
    }

    private void goesOn(float seconds, float partialTick) {
        Pose pose = patch.getAnimator().getPose(partialTick);
        Vec3 feet = player.getPosition(partialTick);
        right.goesOn(LimbPlace.end(patch, pose, Limb.RIGHT_LEG.lower(), partialTick), seconds);
        left.goesOn(LimbPlace.end(patch, pose, Limb.LEFT_LEG.lower(), partialTick), seconds);
        hips.goesOn(feet.add(0.0, HIPS, 0.0), seconds);
        // From print to print, so that a run may turn.
        Vec3 gone = feet.subtract(lastPrint).multiply(1.0, 0.0, 1.0);
        if (gone.length() >= stride && player.onGround()) {
            steps++;
            lastPrint = feet;
            Vec3 way = gone.normalize();
            Vec3 place = feet.add(way.cross(new Vec3(0.0, 1.0, 0.0)).scale(steps % 2 == 0 ? 0.12 : -0.12)).add(0.0, 0.02, 0.0);
            // Each print is heard: a short breath of the energy's voice, at the foot. Its switch is asked by SwitchedSounds.
            player.level().playLocalSound(place.x, place.y, place.z, SorcerySounds.ENERGY_VOICE_PUFF.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
            prints.add(new Print(place, Scatter.of(place.add(0.0, 0.05, 0.0), place.y, way.reverse().add(0.0, 0.7, 0.0).normalize(), 5, 3.2, 0.07, 0.5, EffectColors.CURSED_ENERGY, random), seconds));
        }
    }

    /** Four flat blocks where the foot was; they go out from the edge. */
    private static boolean draw(Brush brush, Print print, float seconds) {
        double age = (seconds - print.seconds()) / PRINT_LASTS;
        boolean flies = print.thrown().draw(brush, seconds - print.seconds());
        if (age < 1.0) {
            for (int i = 0; i < 4; i++) {
                Vec3 beside = new Vec3((i % 2 - 0.5) * PRINT, 0.0, (i / 2 - 0.5) * PRINT * 1.6);
                double size = PRINT * (1.0 - age) * (i % 3 == 0 ? 1.1 : 0.85);
                brush.block(print.place().add(beside), size, 0.03, new Quaternionf(), EffectColors.CURSED_ENERGY::at, LightTexture.FULL_BRIGHT);
            }
        }
        return flies || age < 1.0;
    }
}
