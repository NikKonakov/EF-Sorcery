package com.sorcery.epicfightsorcery.energy.vow;

import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * The Ancient Vow of Blind Sight. He hears what moves near him, no darkness takes hold of him, he has longer to answer a blow, even one from behind, and his
 * counters hit harder. For that his eyes reach only so far, and he throws nothing. What he hears and how far he sees is drawn by {@code client/fx/BlindSightLook}.
 */
public final class BlindSight {
    private BlindSight() {}

    /** The blows of specials that answer somebody else's blow. */
    private static final Set<SpecialHit> COUNTERS =
        EnumSet.of(SpecialHit.COUNTER_HOOK, SpecialHit.COUNTER_PUNCH, SpecialHit.COUNTER_LAST, SpecialHit.COUNTER_SHOT, SpecialHit.BRACE_ANSWER);

    /** Called by {@link VowDamage#register}. */
    static void register() {
        NeoForge.EVENT_BUS.addListener((MobEffectEvent.Applicable event) -> {
            boolean isDark = event.getEffectInstance().is(MobEffects.BLINDNESS) || event.getEffectInstance().is(MobEffects.DARKNESS);
            if (isDark && event.getEntity() instanceof ServerPlayer player && isKept(player)) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            }
        });
    }

    /** Both sides, on a client for its own player. */
    public static boolean isKept(Player player) {
        return AncientVows.keeps(player, AncientVow.BLIND_SIGHT);
    }

    /** Server. How many times as long he has for a parry and for a perfect dodge. */
    public static float window(Player player) {
        return isKept(player) ? SorceryConfig.VOWS.blindSightWindow.get().floatValue() : 1.0F;
    }

    /** Both sides. A stone he tears out of the ground flies farther than he sees. */
    public static boolean sealsWhatFlies(Player player) {
        return isKept(player);
    }

    /** Server. How many times as hard this blow of his hits: a counter is stronger. */
    static float counterPower(ServerPlayer player, EpicFightDamageSource source) {
        return isKept(player) && isCounter(source) ? SorceryConfig.VOWS.blindSightCounterDamage.get().floatValue() : 1.0F;
    }

    private static boolean isCounter(EpicFightDamageSource source) {
        return SpecialBlows.hitOfBlow().map(COUNTERS::contains).orElseGet(() ->
            source.getAnimation() != null && SorceryDefense.answersABlow(source.getAnimation().registryName()));
    }
}
