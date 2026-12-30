package com.sorcery.epicfightsorcery.combat.guard;

import com.sorcery.epicfightsorcery.client.GuardPress;
import com.sorcery.epicfightsorcery.client.hud.GuardSign;
import com.sorcery.epicfightsorcery.combat.defense.GuardPunish;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Pushes;
import com.sorcery.epicfightsorcery.combat.rules.Stamina;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.energy.skills.Redirect;
import com.sorcery.epicfightsorcery.energy.skills.Ricochet;
import com.sorcery.epicfightsorcery.energy.skills.RiskVow;
import com.sorcery.epicfightsorcery.energy.skills.StartedSkills;
import com.sorcery.epicfightsorcery.energy.vow.BlindSight;
import com.sorcery.epicfightsorcery.energy.vow.Weightlessness;
import com.sorcery.epicfightsorcery.registry.HiddenCreativeTab;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.GuardAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EntityEventListener;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.gui.BattleModeGui;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.particle.HitParticleType;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.skill.guard.ParryingSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.CapabilityItem.Styles;
import yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories;
import yesman.epicfight.world.capabilities.item.WeaponCategory;

/**
 * CE Guard as a skill of its own: the block of every Sorcerer.
 * Held, it is Epic Fight's plain Guard. In its first moment it parries: the hit costs nothing,
 * and a melee attacker staggers and is pushed away. A parry also moves cursed energy into the
 * Focus, and a special move may follow it at once.
 * <p>
 * It extends Epic Fight's Parrying skill for three things: the parry clips of the weapons, the
 * values Epic Fight keeps per skill class (they are found through the parent class), and that
 * other mods which look for "a parrying skill" find one. The parry itself is decided here and not
 * there, for two reasons. The window is a config value, and Epic Fight 21.17.3 reads its own from
 * a data file. And in 21.17.3 a parry does nothing to the attacker; Epic Fight adds a stagger and
 * a push only in its next version.
 * <p>
 * How the two are kept apart: {@code ParryingSkill.guard} does its own parry only when
 * {@link #isHoldingWeaponAvailable} says yes to an "advanced guard", and is the plain guard
 * otherwise. This class always says no to that question, so {@code super.guard} is the plain
 * block, and {@link #guard} looks for a parry before calling it.
 * <p>
 * The rules of the window are in {@link ParryTimer}. Who has this skill, and why it cannot be
 * swapped, is in {@link SorcererSkills}. What cursed energy pays is in {@link CeGuard}, which
 * listens to every guard skill and so to this one too.
 */
public final class CeGuardSkill extends ParryingSkill {

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToServer(GuardPressPayload.TYPE, GuardPressPayload.STREAM_CODEC, CeGuardSkill::onGuardPress);
    }

    public CeGuardSkill(GuardSkill.Builder builder) {
        super(builder);
    }

    /** The No-guard vow takes it from him. Epic Fight asks this before it raises the guard, and draws the icon grey by it. */
    @Override
    public boolean checkExecuteCondition(SkillContainer container) {
        return super.checkExecuteCondition(container) && !RiskVow.hasNoGuard(container.getExecutor().getOriginal());
    }

    /**
     * Epic Fight's plain guard for every weapon, plus the clips of a parry. The functions are
     * asked while the game runs, so no clip is touched here. {@link BareHandGuard} adds the bare
     * hands and the plain items for the block, as it does for every guard skill.
     * <p>
     * A weapon with no parry clip in this list still parries; it shows the recoil of a normal
     * block ({@link #getGuardMotion}).
     */
    public static GuardSkill.Builder createBuilder() {
        GuardSkill.Builder builder = GuardSkill.createGuardBuilder(CeGuardSkill::new)
            // The same four as Epic Fight's Parrying.
            .addAdvancedGuardMotion(WeaponCategories.SWORD, (item, patch) -> item.getStyle(patch) == Styles.ONE_HAND
                ? List.of(Animations.SWORD_GUARD_ACTIVE_HIT1, Animations.SWORD_GUARD_ACTIVE_HIT2)
                : List.of(Animations.SWORD_GUARD_ACTIVE_HIT2, Animations.SWORD_GUARD_ACTIVE_HIT3))
            .addAdvancedGuardMotion(WeaponCategories.LONGSWORD, (item, patch) -> twoHanded())
            .addAdvancedGuardMotion(WeaponCategories.UCHIGATANA, (item, patch) ->
                List.of(Animations.SWORD_GUARD_ACTIVE_HIT1, Animations.SWORD_GUARD_ACTIVE_HIT2))
            .addAdvancedGuardMotion(WeaponCategories.TACHI, (item, patch) -> twoHanded())
            // Weapons Epic Fight's Parrying leaves out; the nearest clip for how they are held.
            .addAdvancedGuardMotion(WeaponCategories.AXE, (item, patch) ->
                List.of(Animations.SWORD_GUARD_ACTIVE_HIT1, Animations.SWORD_GUARD_ACTIVE_HIT2))
            .addAdvancedGuardMotion(WeaponCategories.GREATSWORD, (item, patch) -> twoHanded());
        for (WeaponCategory category : BareHandGuard.fallbackCategories()) {
            builder.addAdvancedGuardMotion(category, (item, patch) -> bareHandParry(patch));
        }
        return builder;
    }

    private static List<AnimationAccessor<? extends StaticAnimation>> twoHanded() {
        return List.of(Animations.LONGSWORD_GUARD_ACTIVE_HIT1, Animations.LONGSWORD_GUARD_ACTIVE_HIT2);
    }

    /**
     * The parry with a plain item or a tool in hand: the plain style's, one arm and the other in turn. Bare hands have
     * those of their own style in the moveset, which wins over this.
     */
    private static List<AnimationAccessor<? extends StaticAnimation>> bareHandParry(PlayerPatch<?> patch) {
        return SorceryPlayers.isSorcerer(patch.getOriginal())
            ? List.copyOf(SorceryDefense.of(FightingStyle.DEFAULT).parries())
            : null;
    }

    // =====================================================================
    // The parry
    // =====================================================================

    /**
     * Runs on the client when it is about to ask the server to raise the guard. The client says
     * first whether the button was pressed for it. The server cannot see that: Epic Fight's
     * client also asks when the button only stayed down, after a punch, a stagger or a dash has
     * ended the block.
     * <p>
     * The word travels in a packet of the mod's own: for a skill that is held, Epic Fight hands
     * over no arguments here ({@code arguments} is null). The packet leaves at once, and Epic
     * Fight's request only at the end of the client's tick, so the server hears them in this order.
     * <p>
     * The client class in the signature is why this file stands in ALLOWED_CLIENT_USES of
     * tools/ci/check_repo.py.
     */
    @Override
    public void gatherHoldArguments(SkillContainer container, ControlEngine controlEngine, @Nullable CompoundTag arguments) {
        GuardPress.tellServer();
    }

    private static void onGuardPress(GuardPressPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            announce(player, payload.newPress());
        }
    }

    /** What the client said about the block it is about to ask for. Public for the GameTests, which have no client. */
    public static void announce(ServerPlayer player, boolean newPress) {
        player.getData(SorceryAttachments.PARRY_TIMER).announce(newPress);
    }

    /** The server has accepted the block and the guard goes up: the moment the window is counted from. */
    @Override
    public void startHolding(SkillContainer container) {
        super.startHolding(container);
        container.runOnServer(patch -> {
            ServerPlayer player = patch.getOriginal();
            player.getData(SorceryAttachments.PARRY_TIMER).raisedAsAnnounced(player.level().getGameTime(), restTicks());
            // Of the blows this guard stops, the first fills the Focus.
            FocusGain.guardRaised(player);
            StartedSkills.guardGoesUp(player);
        });
    }

    /**
     * Epic Fight calls this for every hit from the front while the guard is up. A hit that breaks
     * through every guard (tag {@code epicfight:guard_puncture}) never gets here.
     */
    @Override
    public void guard(SkillContainer container, CapabilityItem item, ServerPlayerPatch patch, TakeDamageEvent.Income event,
                      float knockback, float impact, boolean advanced) {
        DamageSource source = event.getDamageSource();
        Entity offender = getOffender(source);
        // "true" also accepts arrows and other projectiles, which a plain block lets through.
        if (offender != null && isBlockableSource(source, true)) {
            ServerPlayer player = patch.getOriginal();
            long now = player.level().getGameTime();
            ParryTimer timer = player.getData(SorceryAttachments.PARRY_TIMER);
            ParryTimer.Result result = ShotAside.isMet(offender) ? ShotAside.hitsTheGuard(timer, now)
                : timer.hit(now, offender instanceof Projectile ? shotWindowTicks(player) : windowTicks(player));
            GuardDebug.parryChecked(player, result, now);
            if (result.parried()) {
                parry(container, item, patch, event, offender);
                return;
            }
        }
        // A shot does not push him.
        plainBlock(container, item, patch, event, ShotAside.isMet(offender) ? 0.0F : knockback, impact * Weightlessness.guardCost(patch.getOriginal()), advanced);
        // Epic Fight cancels the hit when it was blocked. A guard that broke stops it too, but then the
        // player staggers, and nobody is held for him.
        if (event.isCanceled() && offender instanceof LivingEntity attacker && !patch.getEntityState().hurt()) {
            HoldStun.afterBlock(patch.getOriginal(), attacker);
        }
    }

    /**
     * Epic Fight's own guard. With bare hands, or something that is no weapon in them, the block has a sound and a picture of its own; Epic
     * Fight's flash is kept back meanwhile ({@code mixin/GuardSkillMixin}) and shown only when the guard breaks.
     */
    private void plainBlock(SkillContainer container, CapabilityItem item, ServerPlayerPatch patch, TakeDamageEvent.Income event,
                            float knockback, float impact, boolean advanced) {
        boolean[] broke = {false};
        Runnable guard = () -> broke[0] = BlockSound.mayBreak(patch.getOriginal(), () -> super.guard(container, item, patch, event, knockback, impact, advanced));
        if (!BareHandGuard.blocksWithArms(item)) {
            guard.run();
            losesEnergy(patch.getOriginal(), broke[0]);
            return;
        }
        // CeGuard takes the price out of the energy while the guard runs, so energy that shrank has paid.
        SorceryData data = SorceryPlayers.get(patch.getOriginal());
        float before = data.getCursedEnergy();
        BooleanSupplier energyPaid = () -> data.getCursedEnergy() < before;
        BlockSound.during(patch.getOriginal(), guard, energyPaid);
        losesEnergy(patch.getOriginal(), broke[0]);
        Entity offender = getOffender(event.getDamageSource());
        if (offender != null && event.isCanceled()) {
            if (broke[0]) {
                ShotAside.guardBroke();
                EpicFightParticles.HIT_BLUNT.get().spawnParticleWithArgument(patch.getOriginal().serverLevel(), HitParticleType.FRONT_OF_EYES, HitParticleType.ZERO,
                    patch.getOriginal(), offender);
            } else if (!(offender instanceof Projectile)) {
                SpecialFx.blowBlocked(patch.getOriginal(), offender, energyPaid.getAsBoolean());
            }
        }
    }

    /** What a broken guard costs a Sorcerer beside the stagger, in a balance profile that says so. On borrowed time the bar is his clock, and nothing is taken. */
    private static void losesEnergy(ServerPlayer player, boolean broke) {
        float share = broke && SorceryPlayers.isSorcerer(player) && !CursedEnergy.isRunningDown(player) ? SorceryConfig.BALANCE.number(ProfileNumber.GUARD_BREAK_LOSS) : 0.0F;
        if (share > 0.0F) {
            CursedEnergy.take(player, CeModel.shareOf(share, SorceryConfig.ceTuning()));
        }
    }

    /**
     * The hit is stopped, the player pays nothing, and an attacker within reach staggers. What comes from far is stopped in the way of his style
     * ({@link StyleDefense#stopsFromFar}).
     */
    private void parry(SkillContainer container, CapabilityItem item, ServerPlayerPatch patch, TakeDamageEvent.Income event,
                       Entity offender) {
        ServerPlayer player = patch.getOriginal();
        // Other skills of Epic Fight ask for this flag, for example Revelation.
        event.setParried(true);
        // Each block in a row costs more stamina than the last. A parry starts that count again.
        container.getDataManager().setDataSync(EpicFightSkillDataKeys.PENALTY, 0.0F);
        Stamina.give(player, SorceryConfig.GUARD.parryStaminaRestore.get().floatValue());

        // For an arrow the offender is the arrow, so a shooter far away feels nothing.
        boolean punishes = StyleDefense.parryPunishes(patch, offender);
        // With the skill key on the blow goes into the enemy beside him: asked before he staggers, while the blow is still his.
        boolean led = offender instanceof LivingEntity striker && Redirect.leads(player, striker);
        if (offender instanceof LivingEntity attacker) {
            repel(attacker, player, punishes ? 0.0F : SorceryConfig.GUARD.parryPushBlocks.get().floatValue());
        }

        // And a shot back to the shooter.
        Optional<AnimationAccessor<GuardAnimation>> sendsBack = offender instanceof Projectile shot && ShotAside.isMet(shot) ? Ricochet.takes(patch, shot) : Optional.empty();

        AnimationAccessor<? extends StaticAnimation> clip = sendsBack.isPresent() ? sendsBack.get() : StyleDefense.stopsFromFar(patch, offender, true).orElse(null);
        // From far the Trickster's clip takes him out of the line of a blow. Near an enemy every style meets it with a forearm, and a shot
        // that comes as far as this ends at his guard.
        boolean slipsPast = offender instanceof LivingEntity && clip != null && StyleDefense.getsOutOfTheLine(patch);
        if (clip == null) {
            clip = getGuardMotion(container, patch, item, BlockType.ADVANCED_GUARD);
        }
        if (!ShotAside.isMet(offender)) {
            ParrySign.ofABlow(player, offender, slipsPast, led);
        }
        if (clip != null) {
            patch.playAnimationSynchronized(clip, 0.0F);
        }
        if (led) {
            // The blow is used up on the enemy beside him, so nothing of it is left for the Focus.
            FightLog.note(player, "This parry led the blow away with cursed energy: it does not fill the Focus.");
        } else {
            fillFocus(player, event.getDamageSource().getEntity(), Optional.ofNullable(clip).map(AnimationAccessor::registryName));
        }
        // After the stagger: a few mobs have a reaction of their own to a blocked attack (the
        // Vex, the Ravager), which this call starts and which then stands.
        dealEvent(patch, event, true);
    }

    /**
     * A parry is good fighting and fills the Focus by a piece of the bar ({@code energy/focus/FocusGain}): more after a
     * blow of his own, less for somebody who only defends. It takes no cursed energy and gives none. Who counts
     * as an opponent is decided there.
     *
     * @param opponent who dealt the hit: for an arrow the archer, not the arrow
     * @param clip     the recoil that plays, for the picture
     */
    private static void fillFocus(ServerPlayer player, @Nullable Entity opponent, Optional<ResourceLocation> clip) {
        if (!SorceryConfig.GUARD.parryChargesFocus.get()) {
            FightLog.note(player, "This parry does not fill the Focus: switched off.");
            return;
        }
        float before = SorceryPlayers.get(player).getFocus();
        float filled = FocusGain.parried(player, opponent);
        SpecialFx.focusFilled(player, clip, filled);
        if (filled > 0.0F) {
            FightLog.add(player, FightLogText.parryFilled(before, SorceryPlayers.get(player).getFocus()), "");
        }
    }

    /**
     * Server. Something parried for him while his guard was down ({@code energy/skills/WardingRing}): he gets what a parry of his own gives.
     *
     * @param opponent who dealt it: for an arrow the archer, not the arrow
     * @param near     who struck him by hand, and staggers for it; null for a shot
     */
    public static void parriedForHim(ServerPlayer player, @Nullable Entity opponent, @Nullable LivingEntity near) {
        if (near != null) {
            repel(near, player, SorceryConfig.GUARD.parryPushBlocks.get().floatValue());
        } else {
            ParrySign.rings(player);
        }
        fillFocus(player, opponent, Optional.empty());
    }

    /**
     * The attacker staggers and slides back. The stun comes first, because it stops the attacker
     * where it stands. A target that cannot be stunned (stun immunity, a boss with its stun
     * shield up, a mob without a flinch clip) is only pushed.
     *
     * @param pushBlocks 0 when the Punish follows by itself: then he stays in reach
     */
    private static void repel(LivingEntity attacker, ServerPlayer player, float pushBlocks) {
        HurtableEntityPatch<?> attackerPatch = EpicFightCapabilities.getEntityPatch(attacker, HurtableEntityPatch.class);
        if (attackerPatch == null) {
            return; // Epic Fight does not animate this kind of entity.
        }
        if (attackerPatch.getStunShield() <= 0.0F) {
            HoldStun.afterParry(player, attacker, SorceryConfig.GUARD.parryStunSeconds.get().floatValue());
        }
        // Something heavier than a zombie slides less far. Something lighter does not fly further,
        // or the punch after the parry could never reach it.
        float strength = Pushes.strengthNear(attackerPatch, pushBlocks);
        if (strength > 0.0F) {
            attackerPatch.knockBackEntity(player.position(), strength);
        }
    }

    static int windowTicks(Player player) {
        return ticks(SorceryConfig.BALANCE.timingWindow(SorceryConfig.GUARD.parryWindowSeconds.get()) * BlindSight.window(player));
    }

    /** The window for what comes from far. One that the Ricochet sends back has {@link #windowTicks}. */
    static int shotWindowTicks(Player player) {
        return ticks(SorceryConfig.BALANCE.timingWindow(SorceryConfig.GUARD.shotsParryWindowSeconds.get()) * BlindSight.window(player));
    }

    /**
     * Server. Would a blow from behind be parried now? Only for the vow of Blind Sight: whoever hears a blow coming needs not see it. A plain block holds what is
     * in front of him and nothing else, whatever the vow. {@code mixin/GuardSkillMixin} asks, because Epic Fight leaves the guard before any event.
     */
    public static boolean parriesFromBehind(Player player) {
        return BlindSight.isKept(player) && player.getData(SorceryAttachments.PARRY_TIMER).look(player.level().getGameTime(), windowTicks(player)).parried();
    }

    static int restTicks() {
        return ticks(SorceryConfig.GUARD.parryRestSeconds.get());
    }

    private static int ticks(double seconds) {
        return (int) Math.round(seconds * 20.0);
    }

    // =====================================================================
    // What Epic Fight asks a guard skill
    // =====================================================================

    /** See the class comment: "no" to the advanced guard switches Epic Fight's own parry off. */
    @Override
    public boolean isHoldingWeaponAvailable(PlayerPatch<?> patch, CapabilityItem item, BlockType blockType) {
        return blockType != BlockType.ADVANCED_GUARD && super.isHoldingWeaponAvailable(patch, item, blockType);
    }

    /** Epic Fight's plain guard lets shots through. Bare hands stop those that {@link ShotAside} sees coming. */
    @Override
    protected boolean isBlockableSource(DamageSource source, boolean advanced) {
        return super.isBlockableSource(source, advanced || ShotAside.isMet(source.getDirectEntity()));
    }

    /**
     * The clip of a parry, or of a block for a weapon that has none for a parry. A blocked shot is waved aside. None for a block in the middle of a Punish: the blow is
     * stopped and paid for, and the fist goes on.
     */
    @Nullable
    @Override
    protected AnimationAccessor<? extends StaticAnimation> getGuardMotion(SkillContainer container, PlayerPatch<?> patch,
                                                                         CapabilityItem item, BlockType blockType) {
        if (blockType == BlockType.GUARD && GuardPunish.playedBy(patch).isPresent()) {
            return null;
        }
        Optional<AnimationAccessor<? extends StaticAnimation>> wave = blockType == BlockType.GUARD ? ShotAside.blockedNow(patch) : Optional.empty();
        if (wave.isPresent()) {
            return wave.get();
        }
        AnimationAccessor<? extends StaticAnimation> clip = super.getGuardMotion(container, patch, item, blockType);
        return clip == null && blockType == BlockType.ADVANCED_GUARD
            ? super.getGuardMotion(container, patch, item, BlockType.GUARD)
            : clip;
    }

    /** Both on the screen, so only a client calls them. */
    @Override
    public boolean shouldDraw(SkillContainer container) {
        return GuardSign.isSeen(container, isBreaking(container));
    }

    @Override
    public void drawOnGui(BattleModeGui gui, SkillContainer container, GuiGraphics graphics, float x, float y, float partialTick) {
        GuardSign.draw(container, graphics, (int) x, (int) y);
    }

    /** The clip with which a broken guard throws him back plays, or he blends into it. */
    private boolean isBreaking(SkillContainer container) {
        PlayerPatch<?> patch = container.getExecutor();
        AnimationAccessor<? extends StaticAnimation> clip = getGuardMotion(container, patch, patch.getPrimaryItemCapability(), BlockType.GUARD_BREAK);
        return clip != null && clip.registryName().equals(patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName());
    }

    /**
     * Epic Fight's Parrying starts to use the held item when it is put into the slot. This skill
     * is put in by itself, perhaps while bread is in the hand, so the use is stopped again.
     */
    @Override
    public void onInitiate(SkillContainer container, EntityEventListener listener) {
        boolean wasUsingItem = container.getExecutor().getOriginal().isUsingItem();
        super.onInitiate(container, listener);
        container.runOnServer(patch -> {
            if (!wasUsingItem) {
                patch.getOriginal().stopUsingItem();
            }
        });
    }

    /** Nothing has to be learned first: the skill comes with the path. */
    @Nullable
    @Override
    public Skill getPriorSkill() {
        return null;
    }

    /** The icons on the skill's page: everything it can block with, and so parry with. */
    @Override
    public Set<WeaponCategory> getAvailableWeaponCategories() {
        return this.guardMotions.keySet();
    }

    /**
     * Epic Fight fills its creative tab with a skill book for every skill that names no tab. This
     * one names a tab that is never shown, so there is no book of a skill nobody can learn.
     */
    @Override
    public CreativeModeTab getCreativeTab() {
        return HiddenCreativeTab.get();
    }
}
