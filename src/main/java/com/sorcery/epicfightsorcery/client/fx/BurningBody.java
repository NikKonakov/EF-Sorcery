package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.data.EnergyShown;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fist.BlowPause;
import com.sorcery.epicfightsorcery.special.SpecialAnimation;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The whole body of a player burns while a move of his spends cursed energy: small violet tongues at its edge and a line
 * round it. From the start of a special with Focus or of a skill until its last blow is over.
 * <p>
 * While he only holds a key of his energy it burns very faintly, without the line, so that the moment of spending still stands out: violet for the
 * skill key, blue for the Focus that waits in his fists. As with the signs on his arms, nothing burns when his bars are too low for it.
 * <p>
 * When the Focus is called the same fire flares up in blue, large for a blink and then small. In the middle of a special it burns on
 * until the special has grown stronger, and only then it turns violet: so everybody sees both moments.
 * <p>
 * It stays fainter than the fire of the limb that strikes ({@link BurningLimbs}), and most of it stands behind him, so that he, the
 * blow and the enemy stay in sight. From his own eyes nothing of it is drawn.
 */
final class BurningBody implements DrawnEffect {

    private static final double FARTHEST = 48.0;
    private static final double CATCHES = 0.08;
    private static final double GOES_OUT = 0.30;
    /** How strongly it burns while a key is held, beside 1 while energy is spent. */
    private static final double FAINT = 0.50;
    private static final double FAINT_COMES = 0.12;
    private static final double FAINT_GOES = 0.20;
    /** It burns on for so many seconds after the last blow could first meet somebody. */
    private static final float BURNS_AFTER = 0.12F;
    /** The word that a skill begins may come so many seconds before its clip. */
    private static final float WAITS = 0.30F;
    /** Seconds for a skill that happens at once and has no blow of its own. */
    private static final float AT_ONCE = 0.45F;
    private static final double PICTURES_A_SECOND = 20.0;
    /** Seconds in which the blue fire comes, in which it goes, and for which it burns when no special is to grow stronger. */
    private static final double FLARES_UP = 0.05;
    private static final double FLARE_GOES_OUT = 0.18;
    private static final float FLARE = 0.35F;
    /** For so long it is blue in any case, also when the special grows stronger in the same moment. */
    private static final float BLUE_AT_LEAST = 0.12F;
    /** A special that does not grow stronger after all: then the blue fire does not wait any longer. */
    private static final float WAITS_FOR_THE_SPECIAL = 1.0F;
    /** The blue fire beside the violet one, how much larger it begins, and seconds until it has shrunk to that. */
    private static final double BLUE = 0.90;
    private static final double FLARES_BY = 0.80;
    private static final double SHRINKS_IN = 0.26;
    /** A tongue leans away from where its part of the body goes, as fast as it went in this many seconds. */
    private static final double SPEED_OVER = 0.09;
    private static final double LEANS = 0.18;
    private static final double LEANS_AT_MOST = 0.9;
    /** Blocks from the middle of a part to the edge of the body, as it is seen. */
    private static final double TO_THE_EDGE = 0.19;
    /** A part so near to the middle of the picture of him has no side of its own. */
    private static final double IN_THE_MIDDLE = 0.10;
    private static final double RIM = 0.022;
    /** Where in {@link BodyShape#PARTS} the hips are, from which left and right are told. */
    private static final int MIDDLE = 2;

    /**
     * One tongue.
     *
     * @param part of {@link BodyShape#PARTS}
     * @param side of the picture, for a part in the middle of the body: 1 right, -1 left; 0 = it stands on him and not at his edge
     */
    private record Tongue(int part, double along, int side, double size) {}

    private static final double AT_THE_EDGE = 0.62;
    private static final double ON_HIM = 0.32;
    private static final List<Tongue> TONGUES = List.of(
        new Tongue(0, 0.40, 0, 0.62 * AT_THE_EDGE), new Tongue(0, 0.26, 1, 0.80 * AT_THE_EDGE), new Tongue(0, 0.26, -1, 0.80 * AT_THE_EDGE),
        new Tongue(3, -0.02, 1, 1.10 * AT_THE_EDGE), new Tongue(4, -0.02, -1, 1.10 * AT_THE_EDGE),
        new Tongue(1, 0.15, 1, AT_THE_EDGE), new Tongue(1, 0.15, -1, AT_THE_EDGE),
        new Tongue(2, 0.08, 1, AT_THE_EDGE), new Tongue(2, 0.08, -1, AT_THE_EDGE),
        new Tongue(3, 0.12, 1, 0.90 * AT_THE_EDGE), new Tongue(4, 0.12, -1, 0.90 * AT_THE_EDGE),
        new Tongue(7, 0.12, 1, 0.95 * AT_THE_EDGE), new Tongue(8, 0.12, -1, 0.95 * AT_THE_EDGE),
        new Tongue(9, 0.12, 1, 0.85 * AT_THE_EDGE), new Tongue(10, 0.12, -1, 0.85 * AT_THE_EDGE),
        new Tongue(1, 0.28, 0, ON_HIM), new Tongue(2, 0.10, 0, ON_HIM), new Tongue(7, 0.05, 0, ON_HIM), new Tongue(8, 0.18, 0, ON_HIM));

    /** Whoever burns now, by network id. */
    private static final Map<Integer, BurningBody> BURNING = new HashMap<>();

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    /** Where each tongue stood a moment ago. */
    private final Vec3[] before = new Vec3[TONGUES.size()];
    private double strength;
    private float last;
    /** A skill was used, and is not yet taken up by a picture. */
    private boolean skill;
    private boolean hasBlow;
    /** When the skill began; below 0 = none. */
    private float skillFrom = -1.0F;
    /** In this special a blow of his has begun: what follows it without one is only its end. */
    private boolean struck;
    private boolean flash;
    /** The Focus was called, and is not yet taken up by a picture. */
    private boolean focus;
    /** When it was called; below 0 = not now. */
    private float focusFrom = -1.0F;
    private float flaredAt;
    private double blue;
    /** How far the faint fire of a held key has come, and which it is. */
    private double faint;
    private boolean faintIsBlue;

    private BurningBody(AbstractClientPlayer player, LivingEntityPatch<?> patch) {
        this.player = player;
        this.patch = patch;
    }

    static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            BURNING.clear();
            return;
        }
        for (AbstractClientPlayer player : minecraft.level.players()) {
            if (SorceryPlayers.view(player).energy() == EnergyShown.SPECIAL) {
                of(player, EffectSwitches.BODY_FIRE);
            } else if (isHolding(player)) {
                of(player, EffectSwitches.KEY_FIRE);
            }
        }
    }

    /** Does he hold a key of his energy, with enough of it for what the key is for? */
    private static boolean isHolding(AbstractClientPlayer player) {
        return EffectSwitches.KEY_FIRE.isOn() && (SorceryPlayers.view(player).skillKey() || waitsInHisFists(player));
    }

    private static boolean waitsInHisFists(AbstractClientPlayer player) {
        return SorceryPlayers.view(player).energy() == EnergyShown.NEXT_BLOW;
    }

    /** He has used a skill of cursed energy. @param hasBlow it comes with a blow of his own, and he burns until that is over */
    static void uses(@Nullable Entity somebody, boolean hasBlow) {
        BurningBody body = somebody instanceof AbstractClientPlayer player ? of(player, EffectSwitches.BODY_FIRE) : null;
        if (body != null) {
            body.skill = true;
            body.hasBlow = hasBlow;
        }
    }

    /** He has called the Focus. */
    static void callsTheFocus(@Nullable Entity somebody) {
        BurningBody body = somebody instanceof AbstractClientPlayer player ? of(player, EffectSwitches.FOCUS_FLARE) : null;
        if (body != null && body.focusFrom < 0.0F) {
            body.focus = true;
        }
    }

    /** The fire of this player, a new one if he has none; null when he is not to burn. */
    @Nullable
    private static BurningBody of(AbstractClientPlayer player, ClientSwitch asked) {
        BurningBody burns = BURNING.get(player.getId());
        if (burns != null && burns.player == player) {
            return burns;
        }
        AbstractClientPlayer viewer = Minecraft.getInstance().player;
        if (!asked.isOn() || viewer == null || player.distanceToSqr(viewer) > FARTHEST * FARTHEST || !DrawnEffects.isThere(player)) {
            return null;
        }
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        BurningBody body = patch == null || !BodyShape.isKnown(patch) ? null : new BurningBody(player, patch);
        if (body == null || !DrawnEffects.start(body, 0.0F)) {
            return null;
        }
        BURNING.put(player.getId(), body);
        return body;
    }

    /** The world is left. */
    static void forgetAll() {
        BURNING.clear();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        // A Black Flash has no violet in it, and none comes back after it.
        boolean special = SorceryPlayers.view(player).energy() == EnergyShown.SPECIAL;
        flash = BlackFlashView.isHeldBy(player, partialTick) || flash && special;
        boolean there = DrawnEffects.isThere(player);
        skill &= !flash && EffectSwitches.BODY_FIRE.isOn();
        focus &= !flash && EffectSwitches.FOCUS_FLARE.isOn();
        boolean burns = there && !flash && EffectSwitches.BODY_FIRE.isOn() && (usesASkill(seconds) | (special && isStillToStrike()));
        struck &= special;
        strength = flash ? 0.0 : Mth.clamp(strength + (burns ? passed / CATCHES : -passed / GOES_OUT), 0.0, 1.0);
        boolean flares = there && !flash && EffectSwitches.FOCUS_FLARE.isOn() && isCalled(seconds, special);
        blue = flash ? 0.0 : Mth.clamp(blue + (flares ? passed / FLARES_UP : -passed / FLARE_GOES_OUT), 0.0, 1.0);
        boolean holds = there && !flash && isHolding(player);
        faint = flash ? 0.0 : Mth.clamp(faint + (holds ? passed / FAINT_COMES : -passed / FAINT_GOES), 0.0, 1.0);
        faintIsBlue = holds ? waitsInHisFists(player) : faintIsBlue;
        if (!there || !burns && !flares && !special && !holds && strength <= 0.0 && blue <= 0.0 && faint <= 0.0) {
            BURNING.remove(player.getId(), this);
            return false;
        }
        double focusFire = blue * BLUE * (1.0 + FLARES_BY * Math.max(0.0, 1.0 - (seconds - flaredAt) / SHRINKS_IN));
        double held = faint * FAINT;
        double spent = Math.max(strength, focusFire);
        double fire = Math.max(held, spent);
        // Whoever has vanished is not given away by his fire.
        if (fire > 0.0 && !VanishView.isUnseen(patch) && !BlackFlashView.hidesEnergy(player, partialTick) && !LimbPlace.isHisOwnView(player)) {
            // Where one goes over into the other the larger one is seen: two fires in one place would flicker.
            boolean violet = held > spent ? !faintIsBlue : strength >= focusFire;
            BodyShape body = BodyShape.of(patch, partialTick);
            // The line has to lie over what he wears and so is never thin: a faint one would look like a strong one.
            if (spent > held) {
                body.rim(brush, player, RIM * Math.min(1.3, spent), (violet ? EffectColors.CURSED_ENERGY : EffectColors.FOCUS).at(3));
            }
            if (Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL) {
                tongues(brush, body, seconds, passed, fire, violet);
            }
        } else {
            Arrays.fill(before, null);
        }
        return true;
    }

    /** The Focus was called, and what it is for has not begun yet. */
    private boolean isCalled(float seconds, boolean special) {
        if (focus) {
            focus = false;
            focusFrom = seconds;
            flaredAt = seconds;
        }
        if (focusFrom < 0.0F) {
            return false;
        }
        boolean waits = patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof SpecialAnimation;
        if (seconds - focusFrom >= (special ? BLUE_AT_LEAST : waits ? WAITS_FOR_THE_SPECIAL : FLARE)) {
            focusFrom = -1.0F;
        }
        return focusFrom >= 0.0F;
    }

    /** From the start of a special with Focus, with its run-up or its stance, to the end of its last blow. */
    private boolean isStillToStrike() {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (!(playing.getRealAnimation().get() instanceof AttackAnimation attack)) {
            return !struck;
        }
        struck = true;
        return isBefore(playing, attack);
    }

    /** Is the last blow of this clip not over yet? */
    private static boolean isBefore(AnimationPlayer playing, AttackAnimation attack) {
        // In the struck pose the clip hardly goes on: that is no part of the blow any more.
        float stands = BlowPause.of(attack).map(BlowPause::standsAt).orElse(Float.MAX_VALUE);
        return playing.getAnimation().get().isLinkAnimation() || playing.getElapsedTime() < Math.min(stands, attack.phases[attack.phases.length - 1].contact + BURNS_AFTER);
    }

    private boolean usesASkill(float seconds) {
        if (skill) {
            skill = false;
            skillFrom = seconds;
        }
        if (skillFrom < 0.0F) {
            return false;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        boolean goesOn = !hasBlow ? seconds - skillFrom < AT_ONCE
            : seconds - skillFrom < WAITS || playing.getRealAnimation().get() instanceof AttackAnimation attack && isBefore(playing, attack);
        if (!goesOn) {
            skillFrom = -1.0F;
        }
        return goesOn;
    }

    private void tongues(Brush brush, BodyShape body, float seconds, double passed, double fire, boolean violet) {
        int picture = (int) (seconds * PICTURES_A_SECOND);
        Vec3 right = brush.right();
        Vec3 middle = body.place(MIDDLE, 0.10);
        for (int i = 0; i < TONGUES.size(); i++) {
            Tongue tongue = TONGUES.get(i);
            Vec3 place = body.place(tongue.part(), tongue.along());
            Vec3 was = before[i] == null ? place : before[i];
            Vec3 speed = place.subtract(was).scale(1.0 / SPEED_OVER);
            before[i] = was.lerp(place, 1.0 - Math.exp(-passed / SPEED_OVER));
            boolean onHim = tongue.side() == 0 && tongue.part() != 0;
            if (onHim && (fire <= FAINT || (picture / 3 + i) % 3 == 0)) {
                continue; // Those on him come and go, and a faint fire has none: a fire that is always there would hide his back.
            }
            double height = tongue.size() * fire * (0.75 + 0.4 * Math.sin(seconds * 11.0 + i * 2.1));
            if (height < 0.05) {
                continue;
            }
            double aside = place.subtract(middle).dot(right);
            double side = tongue.side() == 0 ? 0.0 : Math.abs(aside) > IN_THE_MIDDLE ? Math.signum(aside) : tongue.side();
            Vec3 lean = new Vec3(leans(speed.x), leans(speed.y), leans(speed.z));
            Vec3 foot = brush.nearer(place.add(right.scale(side * TO_THE_EDGE)).add(0.0, 0.04, 0.0), onHim ? 0.24 : -0.08);
            brush.flame(i % 2 == 0 ? EffectSheet.lick(violet, (picture / 2 + i * 2) % (EffectSheet.LICK_PICTURES - 1)) : EffectSheet.flame(violet, picture / 2 + i * 2),
                foot, height, height, new Vec3(0.0, 1.0, 0.0).subtract(lean));
        }
    }

    private static double leans(double speed) {
        return Mth.clamp(speed * LEANS, -LEANS_AT_MOST, LEANS_AT_MOST);
    }
}
