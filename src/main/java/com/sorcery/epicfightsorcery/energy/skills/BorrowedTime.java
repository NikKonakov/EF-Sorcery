package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Borrowed time: a blow
 * that would kill a Sorcerer does not kill him at once. He stands, he owes so many blows on the one who struck him, and his
 * bar of cursed energy is the clock: while the debt hangs it runs down, at one speed for everybody, and nothing fills it. So
 * whoever kept much energy has much time, and with a tenth of the bar it is several times shorter. If he lands the blows,
 * or kills the one who struck him, he keeps his life with two hearts and what is left in the bar. If the bar runs empty
 * first, he dies of that blow after all. Then the skill rests for a long time.
 * <p>
 * He is not out of reach meanwhile (the author: "nobody runs untouchable into a crowd and comes back alive"): a blow of an
 * enemy does not kill him, but it adds a blow to what he owes. Owed three, took one, owes four. One enemy adds one a second at most.
 * <p>
 * Only a blow by the own hand of somebody who is still alive starts a debt, or his arrow or trident: somebody he can strike back. A fall, lava,
 * a fireball and an explosion kill as ever. The totem of undying goes first, because the game asks it before anybody dies.
 * Leaving the game with a debt open lets it fall due.
 * <p>
 * What is seen of it: a ring of blocks round his feet that goes out with his bar, a blade over the creditor for each blow that is
 * owed ({@code client/fx/DebtSigns}), a line above the hotbar and his bar running down.
 * <p>
 * Two variations change it. With Any Blood Pays the debt has no creditor: whatever killed him in a fight counts, and blows on any enemy pay.
 * With Debtor's Fury the bar runs down faster, and while it runs his blows are harder and he does not tire.
 */
public final class BorrowedTime {
    private BorrowedTime() {}

    private static final String OWES_KEY = "message.epicfight_sorcery.borrowed_time";
    private static final String OWES_ANYBODY_KEY = "message.epicfight_sorcery.borrowed_time_any";
    private static final String PAID_KEY = "message.epicfight_sorcery.borrowed_time_paid";
    /** With this much health he stands while the debt runs. */
    private static final float STANDS_WITH = 1.0F;
    /** The line and the signs are sent anew so often, in ticks: whoever comes near meanwhile sees them too. */
    private static final int SHOWS_EVERY = 10;

    /** True while a debt falls due: the death that follows is final, whatever the config says about price and rest. Server thread only. */
    private static boolean fallingDue;

    /** Call once from the mod's set-up. */
    public static void register() {
        // Before everybody else who hears of a death: for them he has not died.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, BorrowedTime::beforeHeDies);
        // After everybody else: whoever is saved from this death has not died, and his debtor still owes.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, BorrowedTime::afterSomebodyDied);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, BorrowedTime::beforeHeIsHurt);
        NeoForge.EVENT_BUS.addListener(BorrowedTime::afterABlow);
        NeoForge.EVENT_BUS.addListener(BorrowedTime::afterHisTick);
        NeoForge.EVENT_BUS.addListener(BorrowedTime::onLogout);
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(BorrowedTime::beforeHitDealt);
    }

    /** The share of the full bar the debt takes in a second: the price of this skill, or of its variation with the faster clock. A full bar is the longest a debt can hang. */
    private static float aSecond(ServerPlayer player) {
        return clockOf(player).price();
    }

    private static EnergySkill clockOf(ServerPlayer player) {
        return EnergySkill.DEBTORS_FURY.has(player) ? EnergySkill.DEBTORS_FURY : EnergySkill.BORROWED_TIME;
    }

    /** Server: ticks until the bar of this player is empty at the speed of a debt. */
    public static int ticksLeft(ServerPlayer player) {
        return CeModel.ticksUntilEmpty(SorceryPlayers.get(player).getCursedEnergy(), aSecond(player), SorceryConfig.ceTuning());
    }

    /** Server: the debt of this player, or {@link Debt#NONE}. */
    public static Debt debtOf(Player player) {
        return player.hasData(SorceryAttachments.DEBT) ? player.getData(SorceryAttachments.DEBT) : Debt.NONE;
    }

    /** Server: ticks until the skill can save him again. */
    public static int restLeft(Player player) {
        return (int) Math.max(0L, rest(player).until() - player.level().getGameTime());
    }

    /** Server, for {@code combat/cooldown/Cooldown}. It runs from the blow that would have killed him, so while he owes too. */
    public static Rest rest(Player player) {
        return player.hasData(SorceryAttachments.BORROWED_AT) ? EnergyRules.rest(player.level().getGameTime(), player.getData(SorceryAttachments.BORROWED_AT),
            EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.borrowedTimeRestSeconds.get())) : Rest.OVER;
    }

    /** Server, for {@code combat/cooldown/Cooldown}. What he owes he still owes. */
    public static void endRest(ServerPlayer player) {
        player.removeData(SorceryAttachments.BORROWED_AT);
    }

    private static void beforeHeDies(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && borrows(player, event.getSource())) {
            event.setCanceled(true);
        }
    }

    /** Whoever dies, a mob or a player, may be somebody's creditor. A death that was called off does not come here. */
    private static void afterSomebodyDied(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            for (Player player : event.getEntity().level().players()) {
                if (player instanceof ServerPlayer debtor) {
                    creditorDied(debtor, event.getEntity());
                }
            }
        }
    }

    /** A blow of his own hand, or an arrow or a trident of his: an archer can be reached before the bar is empty. */
    private static boolean isHisOwn(DamageSource blow, LivingEntity creditor) {
        return blow.getDirectEntity() == creditor
            || SorceryConfig.ENERGY_SKILLS.borrowedTimeShots.get() && blow.getDirectEntity() instanceof AbstractArrow;
    }

    /** With Any Blood Pays: whatever an enemy or a spell did, whether or not somebody is there to pay. A fall, hunger and the void are nobody's blood. */
    private static boolean isOfAFight(DamageSource blow) {
        return blow.getEntity() instanceof LivingEntity || blow.is(DamageTypeTags.IS_EXPLOSION) || blow.is(DamageTypeTags.IS_PROJECTILE) || blow.is(Tags.DamageTypes.IS_MAGIC);
    }

    /**
     * Server. This blow is about to kill him: does he get borrowed time? If so he stands, the debt hangs and his bar begins
     * to run down. Nothing is taken at once, but the bar has to hold a second of that time: with less the blow kills as ever,
     * and the skill does not go to rest for nothing.
     */
    public static boolean borrows(ServerPlayer player, DamageSource blow) {
        if (fallingDue || !EnergySkill.BORROWED_TIME.has(player) || debtOf(player).runs() || restLeft(player) > 0
                || !clockOf(player).canPay(player)) {
            return false;
        }
        LivingEntity creditor = blow.getEntity() instanceof LivingEntity striker && striker != player && striker.isAlive() ? striker : null;
        long now = player.level().getGameTime();
        Debt debt;
        if (EnergySkill.ANY_BLOOD_PAYS.has(player)) {
            // What ignores every protection, such as the void and /kill, still kills.
            if (!isOfAFight(blow) || blow.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                return false;
            }
            debt = Debt.ofAnybody(creditor == null ? Debt.NOBODY : creditor.getId(), SorceryConfig.ENERGY_SKILLS.anyBloodHits.get(), now);
        } else {
            // Whoever blew up is gone, so an explosion has no creditor.
            if (creditor == null || !isHisOwn(blow, creditor) || blow.is(DamageTypeTags.IS_EXPLOSION)) {
                return false;
            }
            debt = Debt.of(creditor.getId(), SorceryConfig.ENERGY_SKILLS.borrowedTimeHits.get(), now);
        }
        player.setData(SorceryAttachments.DEBT, debt);
        player.setData(SorceryAttachments.BORROWED_AT, player.level().getGameTime());
        player.setHealth(STANDS_WITH);
        shows(player);
        FightLog.note(player, "Borrowed time: " + debt.hitsLeft() + " blows on " + (debt.anybody() ? "any enemy" : creditor.getName().getString()) + " before the bar is empty, in "
            + NumberText.oneDecimal(NumberText.inSeconds(ticksLeft(player))) + " s, or he dies.");
        return true;
    }

    /**
     * While the debt hangs no blow kills him: he is as good as dead already, and his health stays where it is. But every
     * blow of an enemy, by hand or shot, adds one to what he owes, though not more than one a second for each of them. Fire, a fall and the like add nothing. What ignores every
     * protection still kills.
     */
    private static void beforeHeIsHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && debtOf(player).runs()
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
            struck(player, event.getSource());
        }
    }

    /** Server. Something struck him while he owes. If somebody alive is behind it, one blow more is owed, unless he has added one just before. */
    public static void struck(ServerPlayer player, DamageSource blow) {
        Debt debt = debtOf(player);
        if (!debt.runs() || !(blow.getEntity() instanceof LivingEntity striker) || striker == player) {
            return;
        }
        Debt after = debt.struck(striker.getId(), player.level().getGameTime(), EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.borrowedTimeSameEnemySeconds.get()));
        if (after == debt) {
            return;
        }
        player.setData(SorceryAttachments.DEBT, after);
        shows(player);
        FightLog.note(player, "Borrowed time: " + striker.getName().getString() + " struck him, " + debtOf(player).hitsLeft() + " blows owed now.");
    }

    private static void afterABlow(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && MeleeHits.isBlowOf(event.getSource(), player)) {
            landed(player, event.getEntity());
        }
    }

    /** Server. A blow of his own hand has hurt this one. If it is the creditor, or anybody's blood pays and this is an enemy, one blow less is owed. */
    public static void landed(ServerPlayer player, LivingEntity target) {
        Debt debt = debtOf(player);
        Debt after = !debt.anybody() || BlowTargets.isMeant(player, target) ? debt.hit(target.getId()) : debt;
        if (after == debt) {
            return;
        }
        if (!after.runs()) {
            paid(player);
        } else {
            player.setData(SorceryAttachments.DEBT, after);
            shows(player);
        }
    }

    /** Server. Somebody died. If he was the creditor of this player, the debt is paid: he took the life back. When anybody's blood pays, only blows do. */
    public static void creditorDied(ServerPlayer player, LivingEntity dead) {
        if (debtOf(player).runs() && !debtOf(player).anybody() && dead.getId() == debtOf(player).creditor()) {
            paid(player);
        }
    }

    private static void paid(ServerPlayer player) {
        SpecialFx.owesBlows(player, player, 0, 0.0F, 0);
        player.removeData(SorceryAttachments.DEBT);
        player.setHealth(Math.max(player.getHealth(), Math.min(player.getMaxHealth(), SorceryConfig.ENERGY_SKILLS.borrowedTimeHealth.get().floatValue())));
        player.displayClientMessage(Component.translatable(PAID_KEY), true);
        FightLog.note(player, "Borrowed time: the debt is paid, he lives. " + NumberText.oneDecimal(SorceryPlayers.get(player).getCursedEnergy()) + " CE left.");
    }

    private static void afterHisTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(SorceryAttachments.DEBT)) {
            tick(player);
        }
    }

    /** Server. One tick of a player who owes his life: the bar runs down, and when it is empty the debt falls due. */
    public static void tick(ServerPlayer player) {
        Debt debt = debtOf(player);
        if (!debt.runs()) {
            player.removeData(SorceryAttachments.DEBT);
            return;
        }
        if (!player.isAlive() || CursedEnergy.runDown(player, aSecond(player)) <= 0.0F) {
            fallsDue(player);
            return;
        }
        if (EnergySkill.DEBTORS_FURY.has(player)) {
            ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
            if (patch != null) {
                patch.setStamina(patch.getMaxStamina());
            }
        }
        if (player.tickCount % SHOWS_EVERY == 0) {
            shows(player);
        }
    }

    /** With Debtor's Fury his own blows are harder while he owes. */
    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player && debtOf(player).runs() && EnergySkill.DEBTORS_FURY.has(player)
                && MeleeHits.isBlowOf(event.getDamageSource(), player)) {
            event.getDamageSource().attachDamageModifier(ValueModifier.multiplier(SorceryConfig.ENERGY_SKILLS.debtorsFuryDamage.get().floatValue()));
        }
    }

    /** The bar is empty, or he left the game: he dies of the blow that should have killed him, and the game says by whose hand. */
    private static void fallsDue(ServerPlayer player) {
        Entity creditor = player.level().getEntity(debtOf(player).creditor());
        player.removeData(SorceryAttachments.DEBT);
        if (!player.isAlive()) {
            return;
        }
        FightLog.note(player, "Borrowed time: the bar is empty, the debt falls due.");
        DamageSource blow = creditor instanceof Player other ? player.damageSources().playerAttack(other)
            : creditor instanceof LivingEntity mob ? player.damageSources().mobAttack(mob) : player.damageSources().generic();
        fallingDue = true;
        try {
            player.setHealth(0.0F);
            player.die(blow);
        } finally {
            fallingDue = false;
        }
    }

    /** Whoever leaves the game with a debt open would keep the life he has not earned. */
    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && debtOf(player).runs()) {
            fallsDue(player);
        }
    }

    /** The signs of the debt as it stands now, and the line above the hotbar for whoever looks out of his own eyes. */
    private static void shows(ServerPlayer player) {
        Debt debt = debtOf(player);
        LivingEntity creditor = player.level().getEntity(debt.creditor()) instanceof LivingEntity there ? there : null;
        // In another world, or after a blast, the clock still runs, with nobody to stand under the signs but himself.
        showsSigns(player, creditor == null ? player : creditor);
        // No numbers above the hotbar (AGENTS.md): how many blows and how long is on the test panel and in the fight log.
        if (debt.anybody()) {
            player.displayClientMessage(Component.translatable(OWES_ANYBODY_KEY), true);
        } else if (creditor != null) {
            player.displayClientMessage(Component.translatable(OWES_KEY, creditor.getName()), true);
        }
    }

    /** @param creditor himself when the one he owes is not in this world */
    private static void showsSigns(ServerPlayer player, LivingEntity creditor) {
        SpecialFx.owesBlows(player, creditor, debtOf(player).hitsLeft(),
            Math.min(1.0F, SorceryPlayers.get(player).getCursedEnergy() / SorceryConfig.ceTuning().capacity()), ticksLeft(player));
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        Debt debt = debtOf(player);
        int rest = restLeft(player);
        return debt.runs() ? debt.hitsLeft() + " blows owed, the bar is empty in " + NumberText.oneDecimal(NumberText.inSeconds(ticksLeft(player))) + " s"
            : rest > 0 ? "rests " + NumberText.oneDecimal(NumberText.inSeconds(rest)) + " s more"
            : clockOf(player).canPay(player)
                ? "ready: a blow that kills gives him " + NumberText.oneDecimal(NumberText.inSeconds(ticksLeft(player))) + " s"
                : "needs a second of time in the bar";
    }
}
