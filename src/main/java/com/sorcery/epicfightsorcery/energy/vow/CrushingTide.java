package com.sorcery.epicfightsorcery.energy.vow;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The Ancient Vow of the Crushing Tide. In water he moves and fights as on land, and on land his blows with Focus go through every guard. He carries the weight
 * of the sea for it: his dodges are shorter, he cannot run with cursed energy, and a heavy special that misses holds him longer.
 */
public final class CrushingTide {
    private CrushingTide() {}

    private static final ResourceLocation WALKS_IN_WATER = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "crushing_tide_walks_in_water");
    /** The attribute goes from 0, the slowness of water, to 1, the speed on land. */
    private static final AttributeModifier AS_ON_LAND = new AttributeModifier(WALKS_IN_WATER, 1.0, AttributeModifier.Operation.ADD_VALUE);

    /** Called by {@link VowDamage#register}. */
    static void register() {
        NeoForge.EVENT_BUS.addListener((MobEffectEvent.Applicable event) -> {
            if (event.getEffectInstance().is(MobEffects.DIG_SLOWDOWN) && event.getEntity() instanceof ServerPlayer player && isKept(player)) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                walksInWater(player);
            }
        });
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_INCOME.registerEvent(CrushingTide::beforeAGuardIsAsked);
    }

    private static boolean isKept(Player player) {
        return AncientVows.keeps(player, AncientVow.CRUSHING_TIDE);
    }

    /** Gives him the speed on land in water while he keeps the vow, and takes it back after. GameTests call it too, because their players do not tick. */
    public static void walksInWater(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.WATER_MOVEMENT_EFFICIENCY);
        boolean kept = isKept(player);
        if (speed == null || speed.hasModifier(WALKS_IN_WATER) == kept) {
            return;
        }
        if (kept) {
            speed.addTransientModifier(AS_ON_LAND);
        } else {
            speed.removeModifier(WALKS_IN_WATER);
        }
    }

    /** Both sides, on a client for its own player. Does the water he is in hinder him in a fight as little as air? */
    public static boolean fightsInWater(Player player) {
        return player.isInWater() && isKept(player);
    }

    /** A blow of his with Focus is about to meet somebody, whose guard has not been asked yet and who has not been stunned yet. */
    private static void beforeAGuardIsAsked(DealDamageEvent.Income event) {
        if (!(event.getEntityPatch().getOriginal() instanceof ServerPlayer player) || !isKept(player) || player.isInWater() || DivergentFist.isStriking()
                || !MeleeHits.isBlowOf(event.getDamageSource(), player) || !FocusCharge.carriesFocus(player)) {
            return;
        }
        LivingEntity target = event.getTarget();
        if (SpecialBlows.isGuardingAgainst(target, player)) {
            if (target instanceof Player guarding && guarding.isBlocking()) {
                guarding.disableShield();
            }
            SpecialEffects.guardGoesDown(target);
            SpecialBlows.blockBroken(player, target);
        }
        HurtableEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(target, HurtableEntityPatch.class);
        if (patch != null && patch.getStunShield() > 0.0F) {
            // Epic Fight lets no blow stagger him whose shield against stuns is above its impact.
            patch.setStunShield(0.0F);
        }
    }

    /** Both sides. How far his dash or dodge goes, as a share of its usual way. */
    public static float dodgeShare(LivingEntityPatch<?> patch) {
        return patch.getOriginal() instanceof Player player && isKept(player) ? SorceryConfig.VOWS.tideDodgeShare.get().floatValue() : 1.0F;
    }

    /** Both sides. Seconds by which a heavy special that met nobody holds him longer. */
    public static float missLonger(LivingEntityPatch<?> patch) {
        return patch.getOriginal() instanceof Player player && isKept(player) ? SorceryConfig.VOWS.tideMissLongerSeconds.get().floatValue() : 0.0F;
    }

    /** Both sides. Whoever carries the sea does not run with cursed energy. */
    public static boolean sealsTheRun(Player player) {
        return isKept(player);
    }
}
