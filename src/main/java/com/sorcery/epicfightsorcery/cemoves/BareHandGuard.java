package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.animation.InitAnimatorEvent;
import yesman.epicfight.api.event.types.registry.SkillBuilderModificationEvent;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * PLACEHOLDER, to be replaced by the animation owner (Codex, see docs/agent-coordination.md).
 * <p>
 * Lets a Sorcerer hold Epic Fight's guard with bare hands, so that CE Guard (step 6.1) can be
 * used and tested without a weapon. It adds no animation of its own: it points at three clips
 * Epic Fight already has and plays them at run time. Nothing from Epic Fight is copied into this
 * mod. When the Divergent Fist moveset gets its own guard clips, delete this class and its one
 * call in the mod constructor; the clips in a moveset win over this stand-in even before that.
 * <p>
 * Why it is needed (read in Epic Fight 21.17.3, {@code skill/guard/GuardSkill.java}): the guard
 * can be held only when the weapon's moveset has a guard clip, or when the guard skill lists the
 * weapon's category. An empty hand has the category "fist", which no guard skill lists.
 * <p>
 * How it works, in two parts:
 * <ol>
 *   <li>Epic Fight lets other mods change a skill while it is being built
 *       ({@code MODIFY_SKILL_BUILDER}). Every guard skill (guard, parrying, impact guard) gets
 *       the "fist" category with a hit reaction and a guard break reaction. The category is
 *       answered with "no clip" for anyone who is not a bare-handed Sorcerer, and Epic Fight
 *       reads "no clip" as "cannot guard", so Humans stay as they were.</li>
 *   <li>The pose while the guard is held comes from the weapon's moveset. Bare hands have none,
 *       so every player gets Epic Fight's sword guard pose as the default; a weapon with its own
 *       guard pose replaces it.</li>
 * </ol>
 * The clips were made for a sword, so the arms look as if they hold one. That is the price of a
 * stand-in.
 */
public final class BareHandGuard {
    private BareHandGuard() {}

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
        // Played when a hit is blocked.
        guardBuilder.addGuardMotion(CapabilityItem.WeaponCategories.FIST,
            (item, playerPatch) -> mayGuard(item, playerPatch) ? Animations.SWORD_GUARD_HIT : null);
        // Played when the guard breaks.
        guardBuilder.addGuardBreakMotion(CapabilityItem.WeaponCategories.FIST,
            (item, playerPatch) -> mayGuard(item, playerPatch) ? Animations.BIPED_COMMON_NEUTRALIZED : null);
    }

    /**
     * Fires when Epic Fight sets up the animations of an entity. Gives every player a default
     * pose for the "block" motion. The pose is shown only while a guard is held, and Epic Fight
     * asks the functions above before it shows it.
     */
    private static void onInitAnimator(InitAnimatorEvent event) {
        if (event.getEntityPatch() instanceof PlayerPatch<?> && Animations.SWORD_GUARD != null) {
            event.getAnimator().addLivingAnimation(LivingMotions.BLOCK, Animations.SWORD_GUARD);
        }
    }

    private static boolean mayGuard(CapabilityItem item, PlayerPatch<?> playerPatch) {
        Player player = playerPatch.getOriginal();
        // "item.isEmpty()" is true when Epic Fight knows nothing about the held thing: an empty
        // hand, but also bread or a torch. The main hand check tells those apart.
        return CeGuardRules.mayGuardBareHanded(
            SorceryPlayers.isSorcerer(player), item.isEmpty(), player.getMainHandItem().isEmpty());
    }
}
