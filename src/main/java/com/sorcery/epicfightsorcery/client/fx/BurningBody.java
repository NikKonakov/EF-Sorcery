package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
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
 * The moment of spending itself is a bright line round him, and his whole body is blue when a special takes the Focus ({@link SpendingFlash}).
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
    private static final double LEGS_COME = 0.25;
    private static final double LEGS_GO = 0.06;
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
    /** The bright line: how much wider than the thin one it begins, and the white in it, which begins and ends narrower. */
    private static final double BRIGHT_WIDER = 0.040;
    private static final double WHITE_RIM = 0.012;
    private static final double WHITE_WIDER = 0.026;
    /** From here down the bright line is as thin as the one that stays. */
    private static final double HARDLY_BRIGHT = 0.05;
    /** How much of him the blue covers at most. His face and his clothes are still to be guessed. */
    private static final double COVERS = 0.82;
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
    /** Whoever is near enough to be drawn, and for how many ticks. What he was doing when he came into view has not begun now. */
    private static final Map<Integer, Integer> IN_SIGHT = new HashMap<>();
    /** The debt of borrowed time is told again after fewer ticks than this. */
    private static final int KNOWN_AFTER = 30;
    /** A Focus that waits goes to the special he is in only after so many seconds of it: until then the server may not have said yet that the special takes none. */
    private static final float IS_SURELY_FOR_IT = 0.10F;

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    /** Where each tongue stood a moment ago. */
    private final Vec3[] before = new Vec3[TONGUES.size()];
    private double strength;
    /** How much of the fire is on his legs, 0 to 1. */
    private double legs = 1.0;
    private float last;
    private final SkillInUse skill;
    private final SpendingFlash spending = new SpendingFlash();
    /** A skill was paid for, and no picture has shown it yet. */
    private boolean pays;
    /** In the last picture: had a special grown stronger, and had it taken the Focus? */
    private boolean isStronger;
    private boolean tookTheFocus;
    /** The Focus was still on its way to the special when his body became blue. */
    private boolean isOnItsWay;
    /** The clip of the special he is in, and since when. */
    @Nullable private Object specialClip;
    private float specialFrom;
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
        this.skill = new SkillInUse(patch);
    }

    static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            forgetAll();
            return;
        }
        IN_SIGHT.keySet().removeIf(id -> minecraft.level.getEntity(id) == null);
        for (AbstractClientPlayer player : minecraft.level.players()) {
            boolean comesIntoView = player.distanceToSqr(minecraft.player) > FARTHEST * FARTHEST ? IN_SIGHT.remove(player.getId()) == null
                : IN_SIGHT.merge(player.getId(), 1, Integer::sum) == 1;
            if (SorceryPlayers.view(player).energy() == EnergyShown.SPECIAL) {
                BurningBody body = of(player, EffectSwitches.BODY_FIRE, EffectSwitches.BRIGHT_LINE, EffectSwitches.FOCUS_BODY);
                if (body != null && comesIntoView) {
                    body.isStronger = true;
                    body.tookTheFocus = true;
                }
            } else if (isHolding(player) || mayTakeTheFocus(player)) {
                of(player, EffectSwitches.KEY_FIRE, EffectSwitches.BRIGHT_LINE, EffectSwitches.FOCUS_BODY);
            }
        }
    }

    /** Does he hold a key of his energy, with enough of it for what the key is for? */
    private static boolean isHolding(AbstractClientPlayer player) {
        return EffectSwitches.KEY_FIRE.isOn() && (SorceryPlayers.view(player).skillKey() || waitsInHisFists(player));
    }

    /** The Focus waits, and a special that takes it is to be seen. */
    private static boolean mayTakeTheFocus(AbstractClientPlayer player) {
        return (EffectSwitches.BRIGHT_LINE.isOn() || EffectSwitches.FOCUS_BODY.isOn()) && waitsInHisFists(player);
    }

    private static boolean waitsInHisFists(AbstractClientPlayer player) {
        return SorceryPlayers.view(player).energy() == EnergyShown.NEXT_BLOW;
    }

    /** He has used a skill of cursed energy. @param hasBlow it comes with a blow of his own, and he burns until that is over */
    static void uses(@Nullable Entity somebody, boolean hasBlow) {
        BurningBody body = somebody instanceof AbstractClientPlayer player ? of(player, EffectSwitches.BODY_FIRE, EffectSwitches.BRIGHT_LINE) : null;
        if (body != null) {
            body.skill.begins(hasBlow);
            // The charge of a cursed jump costs nothing yet: he pays as he leaves the ground.
            body.pays |= !(hasBlow && CursedJump.isCharging(body.patch));
        }
    }

    /** The skill he has paid for still works. */
    static void isStillUsing(@Nullable Entity somebody) {
        BurningBody body = somebody == null ? null : BURNING.get(somebody.getId());
        if (body != null && body.player == somebody) {
            body.skill.begins(false);
        }
    }

    /** Has this one been in view for a while, so that what this client hears of him now is new? */
    static boolean isKnown(Entity somebody) {
        return IN_SIGHT.getOrDefault(somebody.getId(), 0) > KNOWN_AFTER;
    }

    /** Nothing violet may be on him now: his Focus is to be seen first, or there was a Black Flash in this special. */
    static boolean keepsVioletBack(Entity somebody) {
        BurningBody body = BURNING.get(somebody.getId());
        return body != null && body.player == somebody && (body.flash || body.spending.isBlueFirst(body.last));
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
    private static BurningBody of(AbstractClientPlayer player, ClientSwitch... forOneOf) {
        BurningBody burns = BURNING.get(player.getId());
        if (burns != null && burns.player == player) {
            return burns;
        }
        AbstractClientPlayer viewer = Minecraft.getInstance().player;
        if (Arrays.stream(forOneOf).noneMatch(ClientSwitch::isOn) || viewer == null || player.distanceToSqr(viewer) > FARTHEST * FARTHEST || !DrawnEffects.isThere(player)) {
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
        IN_SIGHT.clear();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        if (VanishView.isUnseen(patch)) {
            spending.waits(seconds, passed);
        }
        // A Black Flash has no violet in it, and none comes back after it.
        boolean special = SorceryPlayers.view(player).energy() == EnergyShown.SPECIAL;
        boolean inASpecial = isInASpecial(seconds);
        flash = BlackFlashView.isHeldBy(player, partialTick) || flash && (special || inASpecial);
        boolean there = DrawnEffects.isThere(player);
        if (flash) {
            skill.forgetsANewOne();
            pays = false;
            spending.stops();
        }
        focus &= !flash && EffectSwitches.FOCUS_FLARE.isOn();
        boolean strongerNow = special && isStillToStrike();
        boolean spends = there && !flash && (skill.goesOn(seconds) | strongerNow);
        struck &= special;
        boolean waits = there && !flash && mayTakeTheFocus(player);
        if (there && !flash) {
            spending(seconds, special, strongerNow, waits && inASpecial);
        }
        boolean burns = spends && EffectSwitches.BODY_FIRE.isOn() && !(special && spending.isBlueFirst(seconds));
        strength = flash ? 0.0 : Mth.clamp(strength + (burns ? passed / CATCHES : -passed / GOES_OUT), 0.0, 1.0);
        boolean flares = there && !flash && EffectSwitches.FOCUS_FLARE.isOn() && (isCalled(seconds, special) | spending.isBlueFirst(seconds));
        blue = flash ? 0.0 : Mth.clamp(blue + (flares ? passed / FLARES_UP : -passed / FLARE_GOES_OUT), 0.0, 1.0);
        boolean holds = there && !flash && isHolding(player);
        faint = flash ? 0.0 : Mth.clamp(faint + (holds ? passed / FAINT_COMES : -passed / FAINT_GOES), 0.0, 1.0);
        faintIsBlue = holds ? waitsInHisFists(player) : faintIsBlue;
        if (!there || !burns && !flares && !special && !flash && !holds && !waits && spending.isOver(seconds) && strength <= 0.0 && blue <= 0.0 && faint <= 0.0) {
            BURNING.remove(player.getId(), this);
            isSeen(false, false);
            return false;
        }
        double focusFire = blue * BLUE * (1.0 + FLARES_BY * Math.max(0.0, 1.0 - (seconds - flaredAt) / SHRINKS_IN));
        double held = faint * FAINT;
        double spent = Math.max(strength, focusFire);
        double fire = Math.max(held, spent);
        // Whoever has vanished is not given away by his fire.
        if ((fire > 0.0 || !spending.isOver(seconds)) && !isHidden(player, patch) && !BlackFlashView.hidesEnergy(player, partialTick) && !LimbPlace.isHisOwnView(player)) {
            // Where one goes over into the other the larger one is seen: two fires in one place would flicker.
            boolean violet = held > spent ? !faintIsBlue : strength >= focusFire;
            BodyShape body = BodyShape.of(patch, partialTick);
            boolean isBright = shines(brush, body, seconds);
            // The line has to lie over what he wears and so is never thin: a faint one would look like a strong one.
            if (spent > held && !isBright) {
                body.rim(brush, player, RIM * Math.min(1.3, spent), (violet ? EffectColors.CURSED_ENERGY : EffectColors.FOCUS).at(3));
            }
            if (Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL) {
                tongues(brush, body, seconds, passed, fire, violet);
            }
        } else {
            Arrays.fill(before, null);
            isSeen(false, false);
        }
        return true;
    }

    /** Whoever has vanished or is invisible is given away by nothing that is drawn on him. */
    static boolean isHidden(AbstractClientPlayer player, LivingEntityPatch<?> patch) {
        return VanishView.isUnseen(patch) || player.isInvisible() && player != Minecraft.getInstance().player;
    }

    /**
     * Is this the moment in which he spends something?
     *
     * @param tookIt      a special of his has taken the Focus
     * @param strongerNow it has, and its last blow is still to come
     * @param waits       the Focus waits while he is in a special
     */
    private void spending(float seconds, boolean tookIt, boolean strongerNow, boolean waits) {
        boolean isComing = waits && !tookTheFocus && seconds - specialFrom >= IS_SURELY_FOR_IT && isBeforeItsLastBlow();
        if ((tookIt || isComing) && !tookTheFocus && (EffectSwitches.FOCUS_BODY.isOn() || EffectSwitches.BRIGHT_LINE.isOn())) {
            spending.takesTheFocus(seconds);
        }
        // One that is on its way arrives, even when the blow is over by then: that is not a second Focus.
        isOnItsWay = !tookIt && waits && (isComing || isOnItsWay);
        tookTheFocus = tookIt || isOnItsWay;
        if (strongerNow && !isStronger) {
            spending.growsStronger(seconds);
        } else if (pays) {
            spending.spends(seconds);
        }
        isStronger = strongerNow;
        pays = false;
    }

    private boolean isInASpecial(float seconds) {
        Object clip = patch.getAnimator().getPlayerFor(null).getRealAnimation().get();
        Object now = clip instanceof SpecialAnimation ? clip : null;
        if (now != specialClip) {
            specialClip = now;
            specialFrom = seconds;
        }
        return now != null;
    }

    /** The Focus that waits goes to the special he is in only as long as its last blow is still to come. After that it is for his next one. */
    private boolean isBeforeItsLastBlow() {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        return playing.getRealAnimation().get() instanceof SpecialAnimation clip && SkillInUse.isBefore(playing, clip);
    }

    /** The bright line and the blue body of this picture. @return whether the bright line takes the place of the thin one */
    private boolean shines(Brush brush, BodyShape body, float seconds) {
        double covers = EffectSwitches.FOCUS_BODY.isOn() ? spending.body(seconds) : 0.0;
        if (covers > 0.0) {
            body.cover(brush, player, EffectColors.FOCUS, spending.isFull(seconds) ? 1 : 0, COVERS * covers);
        }
        double violet = EffectSwitches.BRIGHT_LINE.isOn() ? spending.violetLine(seconds) : 0.0;
        double bright = EffectSwitches.BRIGHT_LINE.isOn() ? Math.max(violet, spending.blueLine(seconds)) : 0.0;
        boolean isBright = bright > HARDLY_BRIGHT;
        if (isBright) {
            body.rim(brush, player, RIM + BRIGHT_WIDER * bright, (violet > 0.0 ? EffectColors.CURSED_ENERGY : EffectColors.FOCUS).at(2));
            body.rim(brush, player, WHITE_RIM + WHITE_WIDER * bright, EffectColors.WHITE.at(4));
        }
        isSeen(isBright, covers > 0.0);
        return isBright;
    }

    private void isSeen(boolean line, boolean blue) {
        if (player == Minecraft.getInstance().player) {
            SpendingFlash.isSeen(line, blue);
        }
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
        return SkillInUse.isBefore(playing, attack);
    }

    private void tongues(Brush brush, BodyShape body, float seconds, double passed, double fire, boolean violet) {
        int picture = (int) (seconds * PICTURES_A_SECOND);
        Vec3 right = brush.right();
        Vec3 middle = body.place(MIDDLE, 0.10);
        // His legs say how far a jump is charged, or which pushes off the air are left. A fire on them would say more than is true.
        legs = Mth.clamp(legs + (ChargedLegs.areSeen(player) || LitSoles.areSeen(player) ? -passed / LEGS_GO : passed / LEGS_COME), 0.0, 1.0);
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
            double height = tongue.size() * fire * (BodyShape.PARTS.get(tongue.part()).isOfALeg() ? legs : 1.0) * (0.75 + 0.4 * Math.sin(seconds * 11.0 + i * 2.1));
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
