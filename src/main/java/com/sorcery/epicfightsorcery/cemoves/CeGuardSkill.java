package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.client.GuardPress;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.fx.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EntityEventListener;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.particle.HitParticleType;
import yesman.epicfight.registry.entries.EpicFightParticles;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSounds;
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
 * CE Guard as a skill of its own: the block of every Sorcerer (the author's request of Dec 23).
 * Held, it is Epic Fight's plain Guard. In its first moment it parries: the hit costs nothing,
 * and a melee attacker staggers and is pushed away. A parry also moves cursed energy into the
 * Focus, and a special move may follow it at once (his pick of Dec 24).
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
 * swapped, is in {@link SorcererGuardSkill}. What the Focus pays is in {@link CeGuard}, which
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
     * STAND-IN for the parry of bare hands, a plain item or a tool: two of Epic Fight's sword
     * parries, in turn. Played without a sword they read as a parry with the arm: the first
     * swings the right forearm outward, the second brings the left forearm across. The other
     * parry clips Epic Fight has keep both hands on a handle that is not there.
     * <p>
     * What the real clip needs (for the animation owner): it starts from the crossed forearms of
     * the held guard, and within 0.1 s one forearm strikes outward and turns the attack aside,
     * while the other hand stays at the chest; the contact is on the first frames, because the
     * clip starts when the hit lands. Two versions, one for each arm, played in turn. About 0.5 s
     * long, back in the crossed guard at the end, feet in place, facing straight ahead. A
     * {@code GuardAnimation} with a lock time of {@link DashRules#GUARD_RECOIL_LOCK_SECONDS}, so
     * that the player can punch while the attacker still staggers. With the hits of Dec 23 that
     * punch lands 0.45 to 0.65 s after the parry in three styles and 0.75 to 0.85 s after it in
     * Braced, against a stagger of 0.8 s ({@code guard.parry.stunSeconds}): in Braced it is tight.
     */
    private static List<AnimationAccessor<? extends StaticAnimation>> bareHandParry(PlayerPatch<?> patch) {
        return SorceryPlayers.isSorcerer(patch.getOriginal())
            ? List.of(Animations.SWORD_GUARD_ACTIVE_HIT1, Animations.SWORD_GUARD_ACTIVE_HIT3)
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
            ParryTimer.Result result = player.getData(SorceryAttachments.PARRY_TIMER).hit(now, windowTicks());
            GuardDebug.parryChecked(player, result, now);
            if (result.parried()) {
                parry(container, item, patch, event, offender);
                return;
            }
        }
        plainBlock(container, item, patch, event, knockback, impact, advanced);
        // Epic Fight cancels the hit when it was blocked. A guard that broke stops it too, but then the
        // player staggers, and nobody is held for him.
        if (event.isCanceled() && offender instanceof LivingEntity attacker && !patch.getEntityState().hurt()) {
            HoldStun.afterBlock(patch.getOriginal(), attacker);
        }
    }

    /** Epic Fight's own guard. With bare hands, or something that is no weapon in them, the block has a sound of its own. */
    private void plainBlock(SkillContainer container, CapabilityItem item, ServerPlayerPatch patch, TakeDamageEvent.Income event,
                            float knockback, float impact, boolean advanced) {
        Runnable guard = () -> super.guard(container, item, patch, event, knockback, impact, advanced);
        if (!BareHandGuard.fallbackCategories().contains(item.getWeaponCategory())) {
            guard.run();
            return;
        }
        // CeGuard takes the price out of the Focus while the guard runs, so a Focus that shrank has paid.
        SorceryData data = SorceryPlayers.get(patch.getOriginal());
        float before = data.getFocus();
        BlockSound.during(patch.getOriginal(), guard, () -> data.getFocus() < before);
    }

    /** The hit is stopped, the player pays nothing, and an attacker within reach staggers. */
    private void parry(SkillContainer container, CapabilityItem item, ServerPlayerPatch patch, TakeDamageEvent.Income event,
                       Entity offender) {
        ServerPlayer player = patch.getOriginal();
        // Other skills of Epic Fight ask for this flag, for example Revelation.
        event.setParried(true);
        // Each block in a row costs more stamina than the last. A parry starts that count again.
        container.getDataManager().setDataSync(EpicFightSkillDataKeys.PENALTY, 0.0F);

        // Told apart from a block at once: the block's clash is higher here, Epic Fight's "perfect
        // timing" sound of its Technician skill rings with it, and a ring of air bursts between
        // the two. All three are Epic Fight's own, until the mod has its own. The sounds go through
        // the level: the two pitch numbers of Epic Fight's own playSound only set how far the
        // pitch may stray at random, never a higher or lower one.
        player.serverLevel().playSound(null, player, EpicFightSounds.CLASH.get(), player.getSoundSource(), 1.0F, 1.35F);
        player.serverLevel().playSound(null, player, EpicFightSounds.TECHNICIAN.get(), player.getSoundSource(), 1.0F, 1.0F);
        EpicFightParticles.HIT_BLUNT.get().spawnParticleWithArgument(player.serverLevel(), HitParticleType.FRONT_OF_EYES,
            HitParticleType.ZERO, player, offender);
        EpicFightParticles.AIR_BURST.get().spawnParticleWithArgument(player.serverLevel(), player, offender);

        // For an arrow the offender is the arrow, so a shooter far away feels nothing.
        if (offender instanceof LivingEntity attacker) {
            repel(attacker, player);
        }

        AnimationAccessor<? extends StaticAnimation> clip = getGuardMotion(container, patch, item, BlockType.ADVANCED_GUARD);
        if (clip != null) {
            patch.playAnimationSynchronized(clip, 0.0F);
            SpecialMoves.afterParry(player, clip.registryName());
        }
        fillFocus(player, event.getDamageSource().getEntity(), Optional.ofNullable(clip).map(AnimationAccessor::registryName));
        // After the stagger: a few mobs have a reaction of their own to a blocked attack (the
        // Vex, the Ravager), which this call starts and which then stands.
        dealEvent(patch, event, true);
    }

    /**
     * Cursed energy moves from the pool into the Focus, as far as a charged special needs it on the
     * player's step. It is paid like any other charge, so a parry never gives cursed energy; and it
     * is done only for the hit of somebody who can be an opponent, or a mob spawner would charge the
     * Focus for as long as one likes. "Can be" and not "is": the first blow of a fight comes here
     * before the fight is open.
     * <p>
     * How much a parry gives and who pays for it is decided in this method and nowhere else.
     *
     * @param opponent who dealt the hit: for an arrow the archer, not the arrow
     * @param clip     the recoil that plays, for the picture
     */
    private static void fillFocus(ServerPlayer player, @Nullable Entity opponent, Optional<ResourceLocation> clip) {
        if (!SorceryConfig.GUARD_PARRY_CHARGES_FOCUS.get() || opponent == null || !CombatTracker.canBeOpponent(player, opponent)) {
            FightLog.note(player, "This parry does not charge the Focus: switched off, or no real opponent.");
            return;
        }
        SorceryData data = SorceryPlayers.get(player);
        float before = data.getFocus();
        float energyBefore = data.getCursedEnergy();
        float filled = FocusCharge.fillFromPool(player, SpecialMoves.chargedLevel(data.getStyleStep()));
        SpecialFx.focusFilled(player, clip, filled);
        String detail = GuardDebugText.parryFilled(energyBefore, data.getCursedEnergy(),
            SpecialMoves.enough(data.getStyleStep(), data.getFocus()));
        if (filled > 0.0F) {
            FightLog.add(player, FightLogText.parryFilled(before, data.getFocus()), detail);
        } else {
            FightLog.note(player, detail);
        }
    }

    /**
     * The attacker staggers and slides back. The stun comes first, because it stops the attacker
     * where it stands. A target that cannot be stunned (stun immunity, a boss with its stun
     * shield up, a mob without a flinch clip) is only pushed.
     */
    private static void repel(LivingEntity attacker, ServerPlayer player) {
        HurtableEntityPatch<?> attackerPatch = EpicFightCapabilities.getEntityPatch(attacker, HurtableEntityPatch.class);
        if (attackerPatch == null) {
            return; // Epic Fight does not animate this kind of entity.
        }
        if (attackerPatch.getStunShield() <= 0.0F) {
            HoldStun.afterParry(player, attacker, SorceryConfig.GUARD_PARRY_STUN_SECONDS.get().floatValue());
        }
        // Something heavier than a zombie slides less far. Something lighter does not fly further,
        // or the punch after the parry could never reach it.
        float strength = FightingStyleRules.pushStrength(SorceryConfig.GUARD_PARRY_PUSH_BLOCKS.get().floatValue(),
            Math.max(attackerPatch.getWeight(), FightingStyleRules.REFERENCE_WEIGHT));
        if (strength > 0.0F) {
            attackerPatch.knockBackEntity(player.position(), strength);
        }
    }

    static int windowTicks() {
        return ticks(SorceryConfig.GUARD_PARRY_WINDOW_SECONDS);
    }

    static int restTicks() {
        return ticks(SorceryConfig.GUARD_PARRY_REST_SECONDS);
    }

    private static int ticks(ModConfigSpec.DoubleValue seconds) {
        return (int) Math.round(seconds.get() * 20.0);
    }

    // =====================================================================
    // What Epic Fight asks a guard skill
    // =====================================================================

    /** See the class comment: "no" to the advanced guard switches Epic Fight's own parry off. */
    @Override
    public boolean isHoldingWeaponAvailable(PlayerPatch<?> patch, CapabilityItem item, BlockType blockType) {
        return blockType != BlockType.ADVANCED_GUARD && super.isHoldingWeaponAvailable(patch, item, blockType);
    }

    /** The clip of a parry, or of a block for a weapon that has none for a parry. */
    @Nullable
    @Override
    protected AnimationAccessor<? extends StaticAnimation> getGuardMotion(SkillContainer container, PlayerPatch<?> patch,
                                                                         CapabilityItem item, BlockType blockType) {
        AnimationAccessor<? extends StaticAnimation> clip = super.getGuardMotion(container, patch, item, blockType);
        return clip == null && blockType == BlockType.ADVANCED_GUARD
            ? super.getGuardMotion(container, patch, item, BlockType.GUARD)
            : clip;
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
        return NoTab.INSTANCE;
    }

    /** Built on the first question, which comes while the creative tabs are filled. */
    private static final class NoTab {
        private static final CreativeModeTab INSTANCE = CreativeModeTab.builder().build();
    }
}
