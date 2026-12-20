package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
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
 * PLACEHOLDER, to be replaced by the animation owner (Codex, see docs/agent-coordination.md).
 * <p>
 * Lets a Sorcerer hold Epic Fight's guard with bare hands, and with anything in the hand that is
 * not a weapon: bread, a torch, a block, a pickaxe. So CE Guard (step 6.1) can be used without a
 * weapon, and the block does not stop working because something ended up in the hand. The pose
 * and the recoil are this mod's TEMPORARY cross guard clips (see the end of this comment); the
 * guard break is a clip Epic Fight already has, played at run time. Nothing from Epic Fight is
 * copied into this mod. When the Divergent Fist moveset gets its own guard clips, the clips in
 * the moveset win over this stand-in; the fallback for plain items and tools then needs a clip
 * of its own, or stays on these.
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
 *       so every player gets the stand-in pose as the default; a weapon with its own
 *       guard pose replaces it.</li>
 * </ol>
 * What still cannot guard, on purpose: a dagger (Epic Fight gives daggers no guard), a bow, a
 * crossbow and a trident (the right mouse button is their own attack), and a shield (it blocks
 * the vanilla way; Epic Fight's client does not start the guard skill while one is held).
 * <p>
 * While a Sorcerer can guard, the right mouse button does not use the held item: bread is not
 * eaten, a block is not placed. {@code client/GuardUseBlocker} takes care of that.
 * <p>
 * <b>What the real clips must look like (the author, Dec 20):</b> the guard is held with both
 * forearms crossed in an X in front of the body, not with one arm. His reference is Itadori's
 * cross guard in the fight with Choso (season 2); the clips must be original work. Three clips
 * are needed, and each has one method below where its accessor goes:
 * <ul>
 *   <li>{@link #guardPose()}: the held pose, looping. Like Epic Fight's guard poses it has to
 *       play on the composite layer with high priority and move only the upper body (see
 *       Epic Fight's {@code biped/skill/data/guard_sword.json}), so the legs keep walking.
 *       Suggested id {@code biped/skill/divergent_fist_guard}.</li>
 *   <li>{@link #guardHit()}: the short recoil when a hit is blocked, a {@code GuardAnimation}.
 *       Suggested id {@code biped/skill/divergent_fist_guard_hit}.</li>
 *   <li>{@link #guardBreak()}: the stagger when the guard breaks, a {@code LongHitAnimation}.
 *       Suggested id {@code biped/skill/divergent_fist_guard_break}. Epic Fight's common one
 *       can stay if no own clip is made.</li>
 * </ul>
 * <b>Until then: the temporary cross (the author asked for it on Dec 20).</b> No guard that
 * Epic Fight ships has crossed forearms: its greatsword guard was tried and the hands only meet
 * in front of the face. So the pose and the recoil are two clips of this mod,
 * {@code biped/skill/cross_guard_temp} and {@code biped/skill/cross_guard_temp_hit}. They are a
 * static pose and a four-key recoil computed from a pose table by
 * {@code tools/cross-guard/make_cross_guard.py}, not hand-made animation: change the table,
 * run the script, and the two files are written again. The guard break still plays Epic Fight's
 * common stagger. The animation owner's clips replace all of this through the three methods at
 * the bottom of the class; the two clip files, their data file, their two lines in
 * {@code registry/SorceryAnimations} and the script are then deleted.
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
        AnimationAccessor<? extends StaticAnimation> pose = guardPose();
        if (event.getEntityPatch() instanceof PlayerPatch<?> && pose != null) {
            event.getAnimator().addLivingAnimation(LivingMotions.BLOCK, pose);
        }
    }

    // The three clips of the stand-in. To put the real clips in, change these three lines.

    /** The pose while the guard is held: the temporary cross. */
    private static AnimationAccessor<? extends StaticAnimation> guardPose() {
        return SorceryAnimations.TEMP_CROSS_GUARD;
    }

    /** The recoil when a hit is blocked: the temporary cross, pushed back. */
    private static AnimationAccessor<? extends StaticAnimation> guardHit() {
        return SorceryAnimations.TEMP_CROSS_GUARD_HIT;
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
