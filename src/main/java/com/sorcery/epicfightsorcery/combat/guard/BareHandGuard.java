package com.sorcery.epicfightsorcery.combat.guard;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.animation.InitAnimatorEvent;
import yesman.epicfight.api.event.types.registry.SkillBuilderModificationEvent;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * Lets a Sorcerer hold Epic Fight's guard with bare hands, and with anything in the hand that is
 * not a weapon: bread, a torch, a block, a pickaxe. So CE Guard (step 6.1) can be used without a
 * weapon, and the block does not stop working because something ended up in the hand.
 * <p>
 * Bare hands show the block of their fighting style: its clips stand in the moveset, and those win
 * over the ones here ({@code registry/SorceryDefense}). An item and a tool have no moveset of the
 * mod's and take the plain style's block from here. The guard break is a clip Epic Fight already
 * has, played at run time, for all of them.
 * <p>
 * Why it is needed (read in Epic Fight 21.17.3, {@code skill/guard/GuardSkill.java}): the guard
 * can be held only when the weapon's moveset has a guard clip, or when the guard skill lists the
 * weapon's category. An empty hand and every item Epic Fight has no weapon data for have the
 * category "fist", which no guard skill lists. Tools have their own categories, also unlisted.
 * <p>
 * How it works, in two parts:
 * <ol>
 *   <li>Epic Fight lets other mods change a skill while it is being built
 *       ({@code MODIFY_SKILL_BUILDER}). Every guard skill (guard, parrying, impact guard) gets
 *       the categories listed in {@code fallbackCategories()} with a hit reaction and a guard break
 *       reaction. A category is answered with "no clip" for anyone who is not a Sorcerer, and
 *       Epic Fight reads "no clip" as "cannot guard", so Humans stay as they were.</li>
 *   <li>The pose while the guard is held comes from the weapon's moveset. An item
 *       has none, so every player gets the plain style's pose as the default; a moveset
 *       with its own guard pose replaces it.</li>
 * </ol>
 * What still cannot guard, on purpose: a dagger (Epic Fight gives daggers no guard), a bow, a
 * crossbow and a trident (the right mouse button is their own attack), and a shield (it blocks
 * the vanilla way; Epic Fight's client does not start the guard skill while one is held).
 * <p>
 * While a Sorcerer can guard, the right mouse button does not use the held item: bread is not
 * eaten, a block is not placed. {@code client/GuardUseBlocker} takes care of that.
 */
public final class BareHandGuard {
    private BareHandGuard() {}

    /**
     * The weapon categories that get the plain style's block. None of them is in the guard lists of Epic
     * Fight's three guard skills, so nothing of Epic Fight's is replaced. "Fist" is an empty hand
     * and every item Epic Fight has no weapon data for.
     * <p>
     * A method and not a constant on purpose: a constant would load Epic Fight's category class
     * from this mod's constructor. Here it is first read while Epic Fight builds its skills.
     */
    static List<CapabilityItem.WeaponCategories> fallbackCategories() {
        return List.of(
            CapabilityItem.WeaponCategories.FIST,
            CapabilityItem.WeaponCategories.NOT_WEAPON,
            CapabilityItem.WeaponCategories.PICKAXE,
            CapabilityItem.WeaponCategories.SHOVEL,
            CapabilityItem.WeaponCategories.HOE);
    }

    /** Whoever holds this blocks with his crossed arms; with any other thing that can guard he blocks with that. */
    public static boolean blocksWithArms(CapabilityItem item) {
        return fallbackCategories().contains(item.getWeaponCategory());
    }

    /**
     * Called once from the mod constructor. Mod constructors run before the game fills its
     * registries, and Epic Fight builds its skills while the registries are filled, so the first
     * listener is in place in time.
     */
    public static void init() {
        EpicFightEventHooks.Registry.MODIFY_SKILL_BUILDER.registerEvent(BareHandGuard::onSkillBuilder);
        EpicFightEventHooks.Animation.INIT_ANIMATOR.registerEvent(BareHandGuard::onInitAnimator);
    }

    /**
     * Fires once for every Epic Fight skill while it is built. Only guard skills are changed.
     * The two functions are asked on the server (may this player guard, which clip to play) and
     * on the client (show the guard pose or not).
     */
    private static void onSkillBuilder(SkillBuilderModificationEvent event) {
        if (!(event.getSkillBuilder() instanceof GuardSkill.Builder guardBuilder)) {
            return;
        }
        for (CapabilityItem.WeaponCategories category : fallbackCategories()) {
            // Played when a hit is blocked.
            guardBuilder.addGuardMotion(category,
                (item, playerPatch) -> mayGuard(playerPatch) ? guardHit() : null);
            // Played when the guard breaks.
            guardBuilder.addGuardBreakMotion(category,
                (item, playerPatch) -> mayGuard(playerPatch) ? guardBreak() : null);
        }
    }

    /**
     * Fires when Epic Fight sets up the animations of an entity. Gives every player a default
     * pose for the "block" motion. The pose is shown only while a guard is held, and Epic Fight
     * asks the functions above before it shows it.
     */
    private static void onInitAnimator(InitAnimatorEvent event) {
        if (event.getEntityPatch() instanceof PlayerPatch<?>) {
            event.getAnimator().addLivingAnimation(LivingMotions.BLOCK, guardPose());
        }
    }

    /** The pose while the guard is held: the plain style's. */
    private static AnimationAccessor<? extends StaticAnimation> guardPose() {
        return SorceryDefense.of(FightingStyle.DEFAULT).guard();
    }

    /** The recoil when a hit is blocked: the plain style's. */
    private static AnimationAccessor<? extends StaticAnimation> guardHit() {
        return SorceryDefense.of(FightingStyle.DEFAULT).recoil();
    }

    /** The stagger when the guard breaks. */
    private static AnimationAccessor<? extends StaticAnimation> guardBreak() {
        return Animations.BIPED_COMMON_NEUTRALIZED;
    }

    /** Asked on the server and on clients; the path of a player is known on both. */
    private static boolean mayGuard(PlayerPatch<?> playerPatch) {
        Player player = playerPatch.getOriginal();
        return SorceryPlayers.isSorcerer(player);
    }
}
