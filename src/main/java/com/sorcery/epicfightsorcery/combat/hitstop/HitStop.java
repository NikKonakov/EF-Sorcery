package com.sorcery.epicfightsorcery.combat.hitstop;

import static com.sorcery.epicfightsorcery.core.text.NumberText.twoDecimals;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.GuardPunish;
import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.SorcererFist;
import com.sorcery.epicfightsorcery.combat.fist.SprintHit;
import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopPayload.From;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopPayload.Look;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.combat.special.BlackFlash;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SorceryWeaponHits;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * Hit-stop: when a hit lands, the picture of both fighters stands still for a moment, and the
 * heavier the hit, the longer it stands. This class is the
 * server's half: it sees the hit, asks {@link HitStopRules} how long, and tells the clients. The same message tells them what
 * the blow looks like ({@link HitStopPayload.Look}), so that its effect begins with the held picture.
 * <p>
 * <b>Only the picture stops.</b> The game itself runs on: the clips' own clocks, damage, stuns,
 * knockback, the second impact's delay and the moment the next punch can be pressed are what
 * they are without hit-stop. (Two exceptions, and they are not made here: after a heavy special and a Black Flash the clocks of both
 * clips wait as long as the picture, {@code combat/special/HeavyImpact}, and after every other special the attacker is not free
 * before the picture moves again, {@code combat/special/SpecialAnimation}.) The client shows the held pose and then catches up
 * ({@code client/hitstop/HitStopClient}). So nobody can stay frozen, and a hold can never cost a
 * player a hit. Why it is not done with Epic Fight's own pause is in
 * {@code docs/research/hit-stop.md}.
 * <p>
 * The hold begins when the blow has arrived and not at the first touch: the client waits for that picture of the
 * attacker's clip ({@code combat/fist/StruckPicture}).
 */
public final class HitStop {
    private HitStop() {}

    /** What a client does with a hold. Set by the client-only code; on a dedicated server nobody sets it. */
    private static volatile Consumer<HitStopPayload> clientSide = payload -> {};

    /**
     * The last hit-stop of a player, for the test panel. Nothing in the rules reads it. Kept in
     * {@code SorceryAttachments.LAST_HIT_STOP}.
     *
     * @param kind         what kind of hit it was
     * @param charged      the hit spent Focus
     * @param attackerHeld the attacker was held as well as the target
     * @param seconds      how long, 0 when the config switched it off
     * @param from         when it begins
     * @param gameTime     the level's game time of the hit
     */
    public record LastHitStop(HitKind kind, boolean charged, boolean attackerHeld, float seconds, From from, long gameTime) {}

    /** Called once from the mod constructor. */
    public static void init() {
        // The other direction: a mob's blow reached a player. A player's own hits come in through playerHitLanded.
        EpicFightEventHooks.Entity.TAKE_DAMAGE_POST.registerEvent(HitStop::afterDamageTaken);
        // The hit-stop's own group on the test panel. The panel only reads; nothing here depends on it.
        TestPanelSources.register(HitStop::panelRows);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(HitStopPayload.TYPE, HitStopPayload.STREAM_CODEC, HitStop::onPayload);
    }

    /** Runs on the client. It names no client-only class, so a dedicated server can load it. */
    private static void onPayload(HitStopPayload payload, IPayloadContext context) {
        clientSide.accept(payload);
    }

    /** Called once by the client-only code: what to do when the server asks for a hold. */
    public static void onClient(Consumer<HitStopPayload> handler) {
        clientSide = handler;
    }

    // =====================================================================
    // Which hits
    // =====================================================================

    /**
     * Called by {@code energy/focus/CursedEnergy} when a hit the player made in battle mode, by hand or with
     * the weapon in hand, has dealt its damage. A
     * blocked hit deals none and never gets here, so a block holds nothing: it has its own recoil.
     * <p>
     * Only Epic Fight's battle mode has a pose to hold. A vanilla punch never gets here.
     *
     * @param charged the hit spent Focus
     */
    public static void playerHitLanded(ServerPlayer player, LivingEntity target, float damage, boolean charged) {
        if (!(damage > 0.0F)) {
            return;
        }
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || !patch.isEpicFightMode()) {
            return;
        }
        // "Real animation": while Epic Fight blends into a clip, this is the clip it blends into.
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        AssetAccessor<? extends StaticAnimation> clip = playing.getRealAnimation();
        if (clip.get() instanceof GuardPunish) {
            play(player, target, HitKind.COMBO, charged);
            return;
        }
        if (!(clip.get() instanceof AttackAnimation attack)) {
            return;
        }
        CapabilityItem weapon = patch.getHoldingItemCapability(patch.getPrimaryHand());
        // The splash of the Powerhouse's last hit is played with that hit's clip, but it is a light one.
        HitKind kind = player.isPassenger() || HitSplash.isStriking() ? HitKind.COMBO : kindOf(clip, weapon.getAutoAttackMotion(patch));
        if (SpecialBlows.laysDown(player)) {
            // The last leap of the Trickster's chase is played with the same clip as the lighter ones.
            kind = HitKind.SPECIAL;
        }
        // One clip can hold several strikes; Epic Fight calls each a "phase". Time 0 while it still blends into the clip.
        float clipTime = playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime();
        int strike = attack.getPhaseOrderByTime(clipTime);
        kind = HitStopRules.ofStrike(kind, strike, attack.phases.length);
        boolean flash = BlackFlash.isLandingOn(player, target);
        if (flash) {
            kind = HitKind.BLACK_FLASH;
        }
        // Epic Fight adds a target to this list after its hit is done, also one that blocked. Empty
        // means: this is the first target of the swing. The attacker is held at most once per swing,
        // or a swing that reaches three mobs one after the other would stutter. A swing that a
        // guarding mob stops first does not hold the attacker at all.
        boolean firstOfSwing = flash || patch.getCurrentlyActuallyHitEntities().isEmpty();
        // Not for Epic Fight's own clips: a sword cuts all the way through its swing.
        From from = clip.registryName().getNamespace().equals(EpicFightSorcery.MOD_ID)
            ? pictureOf(patch, attack, strike) : From.AT_ONCE;
        Optional<FightingStyle> style = SorcererFist.styleOf(weapon);
        if (SpecialBlows.hitOfBlow().filter(SpecialHit::holdsNoPicture).isPresent()) {
            // It is drawn all the same.
            tellClients(player, target, false, 0.0F, false, from, new Look(style, kind, charged, true));
        } else {
            play(player, player, target, new Look(style, kind, charged, false), firstOfSwing, strengthOf(style, clip, kind), from);
        }
    }

    private static From pictureOf(ServerPlayerPatch patch, AttackAnimation attack, int strike) {
        return new From(attack.getId(), Math.round(StruckPicture.of(attack, strike, patch.getArmature()) * 1000.0F));
    }

    /**
     * When the blow he is in arrives, for what comes with its energy: the fist has touched, and the arm may still be on its way. The
     * strike of the clip that has begun last is the one that touched.
     */
    public static From arrives(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null) {
            return From.AT_ONCE;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        AssetAccessor<? extends StaticAnimation> clip = playing.getRealAnimation();
        if (!(clip.get() instanceof AttackAnimation attack) || !clip.registryName().getNamespace().equals(EpicFightSorcery.MOD_ID)) {
            return From.AT_ONCE;
        }
        float clipTime = playing.getAnimation().get().isLinkAnimation() ? 0.0F : playing.getElapsedTime();
        int strike = 0;
        while (strike + 1 < attack.phases.length && attack.phases[strike + 1].preDelay <= clipTime) {
            strike++;
        }
        return pictureOf(patch, attack, strike);
    }

    /** Called by {@code combat/divergent/DivergentFist} when a second impact has landed. */
    public static void secondImpactLanded(ServerPlayer player, LivingEntity target) {
        // The impact comes about a second after its punch. By then the player is in another punch
        // or walking, and holding them would look like a hitch, not like a blow.
        Optional<FightingStyle> style = SorceryPlayers.fightingStyleInUse(player);
        play(player, player, target, new Look(style, HitKind.SECOND_IMPACT, false, false), false, styleStrength(style), From.AT_ONCE);
    }

    /**
     * Called by {@code combat/divergent/DivergentFist} when the energy of a timed hit has landed with the fist. Both
     * stand for a moment, so that the hand feels it was in time. With lag the tap can arrive when he is in his
     * next blow already: then only the target is held, as for a second impact, or that blow's wind-up would hitch.
     * It begins with the picture of the punch itself, not before the arm is there.
     *
     * @param stillInTheBlow he is still in the clip of the blow that was timed
     */
    public static void timedHitLanded(ServerPlayer player, LivingEntity target, boolean stillInTheBlow) {
        Optional<FightingStyle> style = SorceryPlayers.fightingStyleInUse(player);
        play(player, player, target, new Look(style, HitKind.TIMED, false, false), stillInTheBlow, styleStrength(style), stillInTheBlow ? arrives(player) : From.AT_ONCE);
    }

    /**
     * Called by {@code combat/special/BlackFlash} when one came with an ordinary attack. With lag only the target is held, as for a timed hit.
     *
     * @param from when the picture of the two begins
     */
    public static void flashLandedWithTheFist(ServerPlayer player, LivingEntity target, boolean stillInTheBlow, From from) {
        Optional<FightingStyle> style = SorceryPlayers.fightingStyleInUse(player);
        play(player, player, target, new Look(style, HitKind.BLACK_FLASH, false, false), stillInTheBlow, 1.0F, from);
    }

    /**
     * Holds both fighters for a hit of this kind. For features that know what their hit is: a
     * timed hit, a special move.
     */
    public static void play(ServerPlayer player, LivingEntity target, HitKind kind, boolean charged) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        // Asked of the hand that swings: a style belongs to the bare hands, a sword has none.
        Optional<FightingStyle> style = patch == null ? Optional.empty()
            : SorcererFist.styleOf(patch.getHoldingItemCapability(patch.getPrimaryHand()));
        play(player, player, target, new Look(style, kind, charged, false), true, styleStrength(style), From.AT_ONCE);
    }

    /**
     * Called by {@code energy/skills/Rebound} when a wall meets somebody this player threw: he alone is held, the player's next punch would hitch. A wall is no blow, so
     * nothing is drawn with it here.
     *
     * @param base seconds before the settings of the hit-stop
     * @return for how many seconds he is held; 0 when the hit-stop is switched off
     */
    public static float meetsAWall(ServerPlayer player, LivingEntity target, float base) {
        HitStopRules.Tuning tuning = SorceryConfig.HIT_STOP.hitStopTuning();
        float seconds = tuning.enabled() ? base * Math.max(0.0F, tuning.strength()) : 0.0F;
        if (seconds > 0.0F) {
            tellClients(player, target, false, seconds, false, From.AT_ONCE, new Look(Optional.empty(), HitKind.COMBO, false, false));
        }
        return seconds;
    }

    /** Server. A player in battle mode was hurt: if a mob's own blow did it, both are held for a moment. */
    private static void afterDamageTaken(TakeDamageEvent.Post event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch) || !patch.isEpicFightMode()
            || !(event.getDamage() > 0.0F)) {
            return;
        }
        DamageSource source = event.getDamageSource();
        // A blow: the mob itself touched the player. An arrow, a spell, thorns and an explosion are not.
        boolean blow = source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO);
        if (blow && source.getDirectEntity() instanceof LivingEntity mob && source.getEntity() == mob) {
            play(patch.getOriginal(), mob, patch.getOriginal(), new Look(Optional.empty(), HitKind.TAKEN, false, false), true, 1.0F, From.AT_ONCE);
        }
    }

    // =====================================================================
    // How long, and telling the clients
    // =====================================================================

    /** @param reportTo the player whose test panel and fight log show this hit */
    private static void play(ServerPlayer reportTo, LivingEntity attacker, LivingEntity target, Look look,
                             boolean holdAttacker, float styleStrength, From from) {
        HitKind kind = look.kind();
        boolean charged = look.charged();
        float seconds = kind == HitKind.BLACK_FLASH ? BlackFlash.freezeSeconds()
            : HitStopRules.seconds(kind, charged, styleStrength, SorceryConfig.HIT_STOP.hitStopTuning());
        // The impact of a blow with weight is as long as the picture of its kind is held.
        // A Black Flash that comes with an ordinary attack has none: there the clip stands by itself (combat/fist/BlowPause).
        boolean heavy = SpecialBlows.hitOfBlow().filter(hit -> kind == HitKind.BLACK_FLASH || hit.impact() == kind).isPresent();
        reportTo.setData(SorceryAttachments.LAST_HIT_STOP, Optional.of(
            new LastHitStop(kind, charged, holdAttacker, seconds, from, reportTo.level().getGameTime())));
        if (!(seconds > 0.0F) && look.style().isEmpty()) {
            return;
        }
        tellClients(attacker, target, holdAttacker, seconds, heavy, from, look);
        if (seconds > 0.0F) {
            FightLog.note(reportTo, "Hit-stop " + twoDecimals(seconds) + " s: " + kind.words() + (charged ? ", charged" : "")
                + (holdAttacker ? "." : ", only the target is held."));
        }
    }

    private static void tellClients(LivingEntity attacker, LivingEntity target, boolean holdAttacker, float seconds, boolean heavy, From from, Look look) {
        // The blow of a new part carries no energy of its own, but the Focus has gone into it: it is drawn blue and held no longer.
        boolean isPaid = look.kind() != HitKind.BLACK_FLASH && attacker instanceof ServerPlayer player && SpecialBlows.isPaidWithFocus(player);
        Look seen = isPaid ? new Look(look.style(), look.kind(), true, look.oneOfMany()) : look;
        // "Tracking" = the players whose client was told about the target, normally everyone who
        // can see it. "AndSelf" adds the target when the target is a player.
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(target, new HitStopPayload(
            attacker.getId(), holdAttacker, target.getId(), Math.round(seconds * 1000.0F), heavy, from, seen));
    }

    /** Which kind of hit this clip is, by its place in the combo list of the weapon that swings. */
    static HitKind kindOf(AssetAccessor<? extends StaticAnimation> clip,
                          @Nullable List<AnimationAccessor<? extends AttackAnimation>> combo) {
        int place = MeleeHits.placeInCombo(clip, combo);
        if (place >= 0) {
            return HitStopRules.kindOf(place, combo.size());
        }
        if (clip.get() instanceof SpecialAnimation special) {
            return special.hitStopKind();
        }
        if (clip.registryName().equals(SorceryWeaponHits.DAGGERS_BEHIND.registryName())) {
            // The Trickster's two daggers behind the enemy: in the list stands the rush that takes him there.
            return HitKind.LAST;
        }
        if (clip.get() instanceof SprintHit) {
            // In no list: the second half of the Powerhouse's ram, which meets somebody late and weakly.
            return HitKind.COMBO;
        }
        // In no list. A weapon's style can change in the middle of a swing, and the list with it;
        // Epic Fight still knows the clip as a hit of a combo. Anything else is the skill of a weapon: nothing makes its clip
        // wait, so its picture is not held as long as the one of a special.
        return clip.get().isComboAttackAnimation() ? HitKind.COMBO : HitKind.LAST;
    }

    /** The hits of a series may be held longer than everything else the style does. A splash that comes with one is light. */
    private static float strengthOf(Optional<FightingStyle> style, AssetAccessor<? extends StaticAnimation> clip, HitKind kind) {
        return SorceryStyleHits.isGroundHit(clip) && !HitSplash.isStriking() ? style.map(which -> SorceryConfig.seriesHitStopStrength(which, kind)).orElse(1.0F)
            : styleStrength(style);
    }

    /** The style's multiplier on every hold; 1 when no style swings (a weapon, a Human). */
    private static float styleStrength(Optional<FightingStyle> style) {
        return style.map(SorceryConfig.STYLE::hitStopStrength).orElse(1.0F);
    }

    // =====================================================================
    // The test panel
    // =====================================================================

    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        HitStopRules.Tuning tuning = SorceryConfig.HIT_STOP.hitStopTuning();
        String last = "none yet";
        LastHitStop done = player.getData(SorceryAttachments.LAST_HIT_STOP).orElse(null);
        if (done != null) {
            last = twoDecimals(done.seconds()) + " s, " + done.kind().words() + (done.charged() ? ", charged" : "");
        }
        panel.section("Hit-stop")
            .row("Strength", tuning.enabled() ? "x" + twoDecimals(tuning.strength()) : "off")
            .row("Combo / last hit", scale(tuning, HitKind.COMBO) + " / " + scale(tuning, HitKind.LAST))
            .row("Sprint / air", scale(tuning, HitKind.SPRINT) + " / " + scale(tuning, HitKind.AIR))
            .row("Charged adds", twoDecimals(tuning.chargedExtra()) + " s")
            .row("2nd impact / special", scale(tuning, HitKind.SECOND_IMPACT) + " / " + scale(tuning, HitKind.SPECIAL))
            .row("Heavy / heaviest", scale(tuning, HitKind.HEAVY) + " / " + scale(tuning, HitKind.HEAVIEST))
            .row("Last hit-stop", last);
    }

    private static String scale(HitStopRules.Tuning tuning, HitKind kind) {
        return twoDecimals(tuning.seconds().getOrDefault(kind, 0.0F)) + " s";
    }
}
