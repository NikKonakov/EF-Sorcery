package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import java.util.List;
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
 * Lets a Sorcerer hold Epic Fight's guard with bare hands, and with anything in the hand that is
 * not a weapon: bread, a torch, a block, a pickaxe. So CE Guard (step 6.1) can be used without a
 * weapon, and the block does not stop working because something ended up in the hand. It adds no
 * animation of its own: it points at three clips Epic Fight already has and plays them at run
 * time. Nothing from Epic Fight is copied into this mod. When the Divergent Fist moveset gets its
 * own guard clips, the clips in the moveset win over this stand-in; the fallback for plain items
 * and tools then needs a clip of its own, or stays on these.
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
 *   <li>The pose while the guard is held comes from the weapon's moveset. Bare hands have none,
 *       so every player gets Epic Fight's sword guard pose as the default; a weapon with its own
 *       guard pose replaces it.</li>
 * </ol>
 * What still cannot guard, on purpose: a dagger (Epic Fight gives daggers no guard), a bow, a
 * crossbow and a trident (the right mouse button is their own attack), and a shield (it blocks
 * the vanilla way; Epic Fight's client does not start the guard skill while one is held).
 * <p>
 * While the guard is up, the right mouse button still does what the held item does: bread is
 * eaten, a block is placed. Epic Fight decides that with its own setting ("key conflict resolve
 * scope" in its controls screen), the same way as for its weapons.
 * <p>
 * The clips were made for a sword, so the arms look as if they hold one. That is the price of a
 * stand-in.
 */
public final class BareHandGuard {
    private BareHandGuard() {}

    /**
     * The weapon categories that get the stand-in. None of them is in the guard lists of Epic
     * Fight's three guard skills, so nothing of Epic Fight's is replaced. "Fist" is an empty hand
     * and every item Epic Fight has no weapon data for.
     * <p>
     * A method and not a constant on purpose: a constant would load Epic Fight's category class
     * from this mod's constructor. Here it is first read while Epic Fight builds its skills.
     */
    private static List<CapabilityItem.WeaponCategories> fallbackCategories() {
        return List.of(
            CapabilityItem.WeaponCategories.FIST,
            CapabilityItem.WeaponCategories.NOT_WEAPON,
            CapabilityItem.WeaponCategories.PICKAXE,
            CapabilityItem.WeaponCategories.SHOVEL,
            CapabilityItem.WeaponCategories.HOE);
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
                (item, playerPatch) -> mayGuard(playerPatch) ? Animations.SWORD_GUARD_HIT : null);
            // Played when the guard breaks.
            guardBuilder.addGuardBreakMotion(category,
                (item, playerPatch) -> mayGuard(playerPatch) ? Animations.BIPED_COMMON_NEUTRALIZED : null);
        }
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

    /** Asked on the server and on clients; the path of a player is known on both. */
    private static boolean mayGuard(PlayerPatch<?> playerPatch) {
        Player player = playerPatch.getOriginal();
        return SorceryPlayers.isSorcerer(player);
    }
}
