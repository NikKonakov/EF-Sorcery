package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Whom a Black Flash hit carries it: black clots with a red glow sit on his body and small bolts run over it. So everybody sees who
 * is slower and hits softer, and for how long.
 */
final class BlackFlashMark implements DrawnEffect {

    /** The longest wait from the blow until the server says how long he is marked, in ticks. */
    private static final int UNTIL_THE_SERVER_SAYS = 60;

    private static final double COMES = 0.1;
    private static final double GOES = 0.5;
    private static final int CLOTS = 9;
    /** After the first seconds it is thinner: the fight goes on and he has to be seen. */
    private static final double FULL_FOR = 3.0;
    private static final double THINNER = 0.7;

    /** The marks that are seen now, by the network id of whoever carries one. */
    private static final Map<Integer, BlackFlashMark> SEEN = new HashMap<>();
    /** What the server has said of somebody whose blow is not seen yet: with an ordinary attack it says so at the touch, and the arm comes after it. */
    private static final Map<Integer, Integer> SAID = new HashMap<>();

    private final LivingEntity body;
    private float ends;
    /** Its end is only a guess until the server names one. */
    private boolean guessed = true;
    private float now;

    private BlackFlashMark(LivingEntity body) {
        this.body = body;
    }

    /** From now on for so many ticks. When he carries one, the later end counts. */
    static void on(@Nullable LivingEntity body, int ticks) {
        if (body == null || !EffectSwitches.FLASH.isOn()) {
            return;
        }
        BlackFlashMark mark = SEEN.get(body.getId());
        if (mark == null && FlashHold.isHeld(body)) {
            SAID.put(body.getId(), ticks);
            return;
        }
        start(body, ticks);
    }

    private static void start(LivingEntity body, int ticks) {
        BlackFlashMark mark = SEEN.get(body.getId());
        if (mark == null || mark.body != body) {
            mark = new BlackFlashMark(body);
            if (!DrawnEffects.start(mark, 0.0F)) {
                return;
            }
            SEEN.put(body.getId(), mark);
        }
        float end = mark.now + ticks / 20.0F;
        mark.ends = mark.guessed ? end : Math.max(mark.ends, end);
        mark.guessed = false;
    }

    /** The blow has landed; how long he is marked the server says when he is let go. */
    static void begins(@Nullable LivingEntity body) {
        if (body == null || !EffectSwitches.FLASH.isOn()) {
            return;
        }
        Integer said = SAID.remove(body.getId());
        if (said != null) {
            start(body, said);
        } else if (SEEN.get(body.getId()) == null) {
            start(body, UNTIL_THE_SERVER_SAYS);
            BlackFlashMark mark = SEEN.get(body.getId());
            if (mark != null) {
                mark.guessed = true;
            }
        }
    }

    static void forgetAll() {
        SEEN.clear();
        SAID.clear();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        now = seconds;
        if (body.isRemoved() || body.level() != Minecraft.getInstance().level || seconds >= ends || !EffectSwitches.FLASH.isOn()) {
            SEEN.remove(body.getId(), this);
            return false;
        }
        if (body.isInvisible() || LimbPlace.isHisOwnView(body)) {
            return true;
        }
        double strength = Math.min(1.0, seconds / COMES) * Mth.clamp((ends - seconds) / GOES, 0.0, 1.0) * Mth.lerp(Mth.clamp((seconds - FULL_FOR) / GOES, 0.0, 1.0), 1.0, THINNER);
        List<Vec3> places = Lightning.placesOn(body, partialTick);
        for (int i = 0; i < CLOTS; i++) {
            clot(brush, places.get(i % places.size()), i, seconds, strength);
        }
        Lightning.overTheBody(brush, places, strength > 0.8 ? 2 : 1, 0.05 * strength, Lightning.now(seconds, body.getId()));
        return true;
    }

    /** A black block on the skin with a red one behind it, and a small one that rises from it again and again. */
    private void clot(Brush brush, Vec3 joint, int which, float seconds, double strength) {
        RandomSource random = RandomSource.create(which * 7919L + body.getId());
        random.nextFloat();
        double size = (0.10 + 0.07 * random.nextDouble()) * strength * (1.0 + 0.18 * Math.sin(seconds * 8.0 + which * 2.0));
        Vec3 place = joint.add(Lightning.anywhere(random).multiply(0.17, 0.12, 0.17));
        Quaternionf turned = new Quaternionf().rotationXYZ(which, which * 2.0F, seconds * (which % 2 == 0 ? 0.6F : -0.6F));
        Lightning.clot(brush, place, size, turned);
        double risen = (seconds * 2.2 + which * 0.37) % 1.0;
        brush.block(place.add(0.0, 0.10 + 0.75 * risen, 0.0), 0.075 * (1.0 - risen) * strength, new Quaternionf().rotationXYZ((float) risen * 5.0F, which, (float) risen * 3.0F), EffectColors.BLACK_FLASH);
    }
}
