package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/** No light blow breaks this player off now: a blue line goes round him and small flames run over him, for the Focus that pays for it. */
final class SteadyLook implements DrawnEffect {

    private static final double RIM = 0.026;
    private static final double COMES = 0.08;
    private static final double GOES = 0.12;
    private static final double FLAME_EVERY = 0.1;
    private static final double FLAME_LASTS = 0.35;
    private static final double FLAME_SIZE = 0.38;

    /** Whoever is steady now, by network id. */
    private static final Map<Integer, SteadyLook> SEEN = new HashMap<>();

    private final LivingEntity body;
    private final LivingEntityPatch<?> patch;
    private float now;
    private float ends;

    private SteadyLook(LivingEntity body, LivingEntityPatch<?> patch) {
        this.body = body;
        this.patch = patch;
    }

    /** From now on for so many ticks; asked again, the later end counts. 0 = it is over. */
    static void on(@Nullable Entity player, int ticks) {
        if (!(player instanceof LivingEntity body) || !EffectSwitches.FIRE.isOn()) {
            return;
        }
        SteadyLook look = SEEN.get(body.getId());
        if (ticks <= 0) {
            if (look != null) {
                look.ends = Math.min(look.ends, look.now + (float) GOES);
            }
            return;
        }
        if (look == null || look.body != body) {
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(body, LivingEntityPatch.class);
            if (patch == null || !BodyShape.isKnown(patch)) {
                return;
            }
            look = new SteadyLook(body, patch);
            if (!DrawnEffects.start(look, 0.0F)) {
                return;
            }
            SEEN.put(body.getId(), look);
        }
        look.ends = Math.max(look.ends, look.now + ticks / 20.0F);
    }

    /** The world is left. */
    static void forgetAll() {
        SEEN.clear();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        now = seconds;
        if (body.isRemoved() || body.level() != Minecraft.getInstance().level || seconds >= ends || !EffectSwitches.FIRE.isOn()) {
            SEEN.remove(body.getId(), this);
            return false;
        }
        if (LimbPlace.isHisOwnView(body) || VanishView.isUnseen(patch) || BlackFlashView.hidesEnergy(body, partialTick)) {
            return true;
        }
        double strength = Math.min(1.0, seconds / COMES) * Mth.clamp((ends - seconds) / GOES, 0.0, 1.0);
        BodyShape.of(patch, partialTick).rim(brush, body, RIM * strength, EffectColors.FOCUS.at(2));
        Vec3 feet = body.getPosition(partialTick);
        for (int which = Math.max(0, (int) ((seconds - FLAME_LASTS) / FLAME_EVERY) + 1); which * FLAME_EVERY <= seconds; which++) {
            double born = which * FLAME_EVERY;
            double age = (seconds - born) / FLAME_LASTS;
            if (age < 1.0) {
                Vec3 place = feet.add(0.30 * Math.cos(born * 9.0), body.getBbHeight() * (0.45 + 0.3 * Math.sin(born * 5.0)) + 0.25 * age, 0.30 * Math.sin(born * 9.0));
                brush.standing(EffectSheet.lick(false, (int) (age * EffectSheet.LICK_PICTURES)), place, FLAME_SIZE * (1.0 - 0.4 * age) * strength, new Vec3(0.0, 1.0, 0.0));
            }
        }
        return true;
    }
}
