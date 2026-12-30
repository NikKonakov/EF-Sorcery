package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.level.ExplosionKnockbackEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.registry.entries.EpicFightMobEffects;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Cursed Shroud: he sneaks with the skill key on, and for less than a second his energy lies round him. A blast or magic does a quarter of its
 * damage, nothing moves him, and what the shroud kept off becomes Focus. A block stops none of these, so this is the answer to a creeper or a witch.
 * A blow and an arrow go through it: against those he has his guard.
 */
public final class CursedShroud {
    private CursedShroud() {}

    /** With the special key so many ticks after the sneak key he meant the ring or the stance, and the shroud is taken back. */
    private static final int GIVES_WAY_TICKS = 8;

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                look(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(CursedShroud::beforeDamage);
        NeoForge.EVENT_BUS.addListener((LivingKnockBackEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && isOn(player)) {
                event.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener((ExplosionKnockbackEvent event) -> {
            if (event.getAffectedEntity() instanceof ServerPlayer player && isOn(player)) {
                event.setKnockbackVelocity(Vec3.ZERO);
            }
        });
    }

    /** Server, once a tick: did the sneak key just go down? Sneaking first and pressing the skill key later asks for the ring. Public for the GameTests. */
    public static void look(ServerPlayer player) {
        boolean sneaks = player.isShiftKeyDown();
        if (sneaks == player.hasData(SorceryAttachments.SNEAKED)) {
            return;
        }
        if (!sneaks) {
            player.removeData(SorceryAttachments.SNEAKED);
            return;
        }
        player.setData(SorceryAttachments.SNEAKED, true);
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch != null && EnergyRules.comes(EnergySkill.CURSED_SHROUD.has(player), SkillKey.isOn(player), EnergySkill.CURSED_SHROUD.canPay(player))
                && rest(player) == Rest.OVER && SpecialPress.styleInHand(patch).isPresent()) {
            begins(player);
        }
    }

    private static void begins(ServerPlayer player) {
        if (!EnergySkill.CURSED_SHROUD.pay(player)) {
            return;
        }
        long now = player.level().getGameTime();
        int ticks = EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.cursedShroudSeconds.get());
        player.setData(SorceryAttachments.SHROUDED_UNTIL, now + ticks);
        player.setData(SorceryAttachments.SHROUDED_AT, now);
        // Epic Fight gives a blast a stun of its own, past the knockback of the game.
        player.addEffect(new MobEffectInstance(EpicFightMobEffects.STUN_IMMUNITY, ticks, 0, false, false, false));
        SpecialFx.shrouded(player, ticks);
        EnergyVoice.flaresUp(player);
        FightLog.note(player, "Cursed shroud: on for " + NumberText.oneDecimal(NumberText.inSeconds(ticks)) + " s.");
    }

    private static boolean isOn(ServerPlayer player) {
        return player.hasData(SorceryAttachments.SHROUDED_UNTIL) && player.level().getGameTime() < player.getData(SorceryAttachments.SHROUDED_UNTIL);
    }

    /** Server. The special key comes with the sneak key: a shroud that began a moment ago was only the way to it. Its price and its rest come back. */
    public static void givesWay(ServerPlayer player) {
        if (!isOn(player) || player.level().getGameTime() - player.getData(SorceryAttachments.SHROUDED_AT) > GIVES_WAY_TICKS) {
            return;
        }
        player.removeData(SorceryAttachments.SHROUDED_UNTIL);
        endRest(player);
        CursedEnergy.give(player, EnergySkill.CURSED_SHROUD.priceFor(player));
        SpecialFx.shrouded(player, 0);
        FightLog.note(player, "Cursed shroud: gives way to the special key, and its price comes back.");
    }

    private static void beforeDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !isOn(player) || !isABlastOrMagic(event.getSource())) {
            return;
        }
        float whole = event.getAmount();
        float left = whole * SorceryConfig.ENERGY_SKILLS.cursedShroudDamage.get().floatValue();
        event.setAmount(left);
        float cells = EnergyRules.cellsOf(whole - left, SorceryConfig.ENERGY_SKILLS.cursedShroudDamagePerCell.get().floatValue());
        FocusGain.fill(player, cells);
        FightLog.add(player, "The shroud keeps off " + NumberText.oneDecimal(whole - left) + " damage",
            "Of " + NumberText.oneDecimal(whole) + ", " + event.getSource().getMsgId() + ". Focus +" + NumberText.oneDecimal(cells) + " cells.");
    }

    /** What comes over a whole place or through armour, and no raised guard stops. */
    private static boolean isABlastOrMagic(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.WITCH_RESISTANT_TO)
            || source.is(DamageTypeTags.IS_LIGHTNING) || source.is(DamageTypes.DRAGON_BREATH) || source.is(DamageTypes.WITHER));
    }

    /** Server, for {@code combat/cooldown/Cooldown}. */
    public static Rest rest(Player player) {
        return player.hasData(SorceryAttachments.SHROUDED_AT) ? EnergyRules.rest(player.level().getGameTime(), player.getData(SorceryAttachments.SHROUDED_AT),
            EnergyRules.ticks(SorceryConfig.BALANCE.rest(SorceryConfig.ENERGY_SKILLS.cursedShroudRestSeconds.get()))) : Rest.OVER;
    }

    /** Server, for {@code combat/cooldown/Cooldown}. */
    public static void endRest(ServerPlayer player) {
        player.removeData(SorceryAttachments.SHROUDED_AT);
    }

    /** For the test panel ({@link EnergyPanel}). */
    static String panelWords(ServerPlayer player) {
        return isOn(player) ? "round him" : "off";
    }
}
