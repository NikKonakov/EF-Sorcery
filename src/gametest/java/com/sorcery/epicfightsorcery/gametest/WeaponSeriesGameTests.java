package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.weapon.HeldKind;
import com.sorcery.epicfightsorcery.combat.weapon.StyleWithWeapon;
import com.sorcery.epicfightsorcery.combat.weapon.WeaponKind;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryWeaponHits;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightItems;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * GameTests of the fighting styles with a weapon: who fights in the series of his style, and when the Trickster gets behind an enemy.
 * They ask Epic Fight itself, so they fail when {@code mixin/WeaponCapabilityMixin} is not woven in. How it looks is the author's check.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "weaponseriesgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class WeaponSeriesGameTests {
    private WeaponSeriesGameTests() {}

    /** The fourth hit of the two daggers, counted from 0. */
    private static final int RUSH = 3;

    /** What he holds, what it counts as, and the style that has a series of its own with it; null: none has. */
    private record Held(Item right, Item left, WeaponKind kind, @Nullable FightingStyle style) {}

    /** Every kind of weapon with the style it belongs to, as roadmap question 383 has it. The Brawler's single dagger has no series yet. */
    private static List<Held> weapons() {
        return List.of(
            new Held(Items.IRON_SWORD, Items.AIR, WeaponKind.SWORD, FightingStyle.STEP_IN),
            new Held(EpicFightItems.IRON_DAGGER.get(), Items.AIR, WeaponKind.DAGGER, null),
            new Held(EpicFightItems.IRON_DAGGER.get(), EpicFightItems.IRON_DAGGER.get(), WeaponKind.TWO_DAGGERS, FightingStyle.FOLDING),
            new Held(EpicFightItems.IRON_LONGSWORD.get(), Items.AIR, WeaponKind.LONG_BLADE, FightingStyle.FOLDING),
            new Held(EpicFightItems.IRON_TACHI.get(), Items.AIR, WeaponKind.LONG_BLADE, FightingStyle.FOLDING),
            new Held(EpicFightItems.IRON_GREATSWORD.get(), Items.AIR, WeaponKind.GREATSWORD, FightingStyle.BRACED),
            new Held(Items.IRON_AXE, Items.AIR, WeaponKind.AXE, FightingStyle.BRACED),
            new Held(Items.MACE, Items.AIR, WeaponKind.MACE, FightingStyle.BRACED),
            new Held(EpicFightItems.IRON_SPEAR.get(), Items.AIR, WeaponKind.SPEAR, FightingStyle.FOLDING),
            new Held(Items.TRIDENT, Items.AIR, WeaponKind.SPEAR, FightingStyle.FOLDING));
    }

    private static ServerPlayerPatch sorcerer(GameTestHelper helper, String name) {
        ServerPlayer player = TestPlayers.standIn(helper, name);
        SorceryPlayers.get(player).awaken();
        if (!StyleWithWeapon.isOnForTest(player)) {
            StyleWithWeapon.toggleForTest(player);
        }
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        return patch;
    }

    private static void takes(ServerPlayerPatch patch, Item right, Item left) {
        patch.getOriginal().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(right));
        patch.getOriginal().setItemInHand(InteractionHand.OFF_HAND, new ItemStack(left));
    }

    /** Is what Epic Fight would play the series of this style, with the weapon's own two last hits behind it? */
    private static boolean fightsInHisSeries(ServerPlayerPatch patch, FightingStyle style, WeaponKind kind) {
        SorceryWeaponHits.Series own = SorceryWeaponHits.of(style, kind).orElse(null);
        CapabilityItem weapon = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND);
        List<AnimationAccessor<? extends AttackAnimation>> hits = weapon.getAutoAttackMotion(patch);
        return own != null && hits.size() == own.combo().size() + 2 && hits.subList(0, own.combo().size()).equals(own.combo())
            && own.stance().equals(weapon.getLivingMotionModifier(patch, InteractionHand.MAIN_HAND).get(LivingMotions.IDLE));
    }

    /** Is all that Epic Fight would play with this weapon its own? */
    private static boolean fightsAsEpicFightHasIt(ServerPlayerPatch patch) {
        CapabilityItem weapon = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND);
        AssetAccessor<?> idle = weapon.getLivingMotionModifier(patch, InteractionHand.MAIN_HAND).get(LivingMotions.IDLE);
        return weapon.getAutoAttackMotion(patch).stream().noneMatch(hit -> isOurs(hit.registryName())) && (idle == null || !isOurs(idle.registryName()));
    }

    private static boolean isOurs(ResourceLocation clip) {
        return clip.getNamespace().equals(EpicFightSorcery.MOD_ID);
    }

    /** Every weapon in the hand of every style, and of a Human. */
    @GameTest(template = "empty")
    public static void aStyleHasItsSeriesOnlyWithAWeaponItKnows(GameTestHelper helper) {
        ServerPlayerPatch patch = sorcerer(helper, "sorcery_test_own_weapons");
        SorceryData data = SorceryPlayers.get(patch.getOriginal());
        List<String> wrong = new ArrayList<>();
        for (Held held : weapons()) {
            takes(patch, held.right(), held.left());
            if (HeldKind.of(patch).filter(held.kind()::equals).isEmpty()) {
                wrong.add(held + " is taken for " + HeldKind.of(patch));
            }
            for (FightingStyle style : FightingStyle.values()) {
                data.setFightingStyle(style);
                boolean wanted = style == held.style();
                if (!(wanted ? fightsInHisSeries(patch, style, held.kind()) : fightsAsEpicFightHasIt(patch))) {
                    wrong.add(style.id() + " with " + held + ": his own series should be " + wanted);
                }
            }
        }
        data.reset();
        takes(patch, Items.IRON_AXE, Items.AIR);
        if (!fightsAsEpicFightHasIt(patch)) {
            wrong.add("a Human fights in the series of a style");
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The author has not taken it yet: nobody has the switch of the test menu on by himself, and without it nothing is changed. */
    @GameTest(template = "empty")
    public static void withoutTheSwitchEveryWeaponIsEpicFights(GameTestHelper helper) {
        helper.assertFalse(StyleWithWeapon.isOnForTest(TestPlayers.standIn(helper, "sorcery_test_weapons_untouched")), "the weapon styles are on although nobody asked for them");
        ServerPlayerPatch patch = sorcerer(helper, "sorcery_test_weapons_off");
        SorceryData data = SorceryPlayers.get(patch.getOriginal());
        data.setFightingStyle(FightingStyle.BRACED);
        takes(patch, Items.IRON_AXE, Items.AIR);
        helper.assertTrue(fightsInHisSeries(patch, FightingStyle.BRACED, WeaponKind.AXE), "the switch does not bring the series");
        StyleWithWeapon.toggleForTest(patch.getOriginal());
        helper.assertTrue(fightsAsEpicFightHasIt(patch), "the axe has the series of the style with the switch off");
        // Epic Fight counts on from the weapon he had before, past the series of a shorter one, and that stays its affair.
        List<AnimationAccessor<? extends AttackAnimation>> hits = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
        int past = hits.size() - 2;
        patch.toEpicFightMode(false);
        patch.playAnimationInstantly(Animations.BIPED_IDLE);
        patch.preTick();
        String plays = clicks(helper, patch, past);
        helper.assertTrue(plays.equals(hits.get(past).registryName().toString()), "with the switch off the count is begun anew: " + plays);
        data.reset();
        helper.succeed();
    }

    /** His axe and his mace need the left hand, and so does the Brawler's sword; a greatsword hides what is in it. */
    @GameTest(template = "empty")
    public static void withAShieldOrATorchHisAxeIsAForeignWeapon(GameTestHelper helper) {
        ServerPlayerPatch patch = sorcerer(helper, "sorcery_test_left_hand");
        SorceryData data = SorceryPlayers.get(patch.getOriginal());
        data.setFightingStyle(FightingStyle.BRACED);
        for (Item left : List.of(Items.SHIELD, Items.TORCH)) {
            for (Item right : List.of(Items.IRON_AXE, Items.MACE)) {
                takes(patch, right, left);
                helper.assertTrue(HeldKind.of(patch).isEmpty() && fightsAsEpicFightHasIt(patch),
                    right + " with " + left + " in the left hand counts as " + HeldKind.of(patch));
            }
            takes(patch, EpicFightItems.IRON_GREATSWORD.get(), left);
            helper.assertTrue(fightsInHisSeries(patch, FightingStyle.BRACED, WeaponKind.GREATSWORD), "a greatsword with " + left + " is no greatsword any more");
        }
        data.setFightingStyle(FightingStyle.STEP_IN);
        takes(patch, Items.IRON_SWORD, Items.IRON_SWORD);
        helper.assertTrue(HeldKind.of(patch).isEmpty() && fightsAsEpicFightHasIt(patch), "two swords count as " + HeldKind.of(patch));
        data.reset();
        helper.succeed();
    }

    /** He comes out with his back to where the player looks: the blow must not follow the view and go past the enemy. */
    @GameTest(template = "empty")
    public static void theBlowBehindTheEnemyDoesNotFollowTheView(GameTestHelper helper) {
        ServerPlayerPatch patch = sorcerer(helper, "sorcery_test_blow_behind");
        AttackAnimation blow = SorceryWeaponHits.DAGGERS_BEHIND.get();
        helper.assertTrue(blow.phases[0].contact > 0.0F, "the blow meets him before it has begun, so there is no way to look at");
        for (float second = 0.0F; second < blow.phases[0].contact; second += 0.05F) {
            helper.assertTrue(blow.getState(patch, second).turningLocked(), "at " + second + " s the body turns to where he looks");
        }
        helper.succeed();
    }

    /** The strikes of a clip lie one after the other in it, and he stands before it is over. */
    @GameTest(template = "empty")
    public static void everyHitWithAWeaponFitsIntoItsClip(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Held held : weapons()) {
            if (held.style() == null) {
                continue;
            }
            List<AnimationAccessor<ComboAttackAnimation>> hits = SorceryWeaponHits.of(held.style(), held.kind()).orElseThrow().combo();
            helper.assertFalse(hits.isEmpty(), held + " has a series without a hit");
            hits.forEach(hit -> look(hit, wrong));
        }
        look(SorceryWeaponHits.DAGGERS_BEHIND, wrong);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void look(AnimationAccessor<ComboAttackAnimation> hit, List<String> wrong) {
        if (hit == SorceryWeaponHits.DAGGERS_RUSH) {
            return;
        }
        float before = 0.0F;
        for (AttackAnimation.Phase strike : hit.get().phases) {
            if (!(before < strike.preDelay && strike.preDelay < strike.contact && strike.contact <= strike.recovery && strike.recovery < hit.get().getTotalTime())) {
                wrong.add(hit.registryName() + ": a strike from " + strike.preDelay + " to " + strike.contact + " s in " + hit.get().getTotalTime() + " s");
            }
            before = strike.contact;
        }
    }

    /** After a kick into the air the series begins anew; after one that landed he rushes. */
    @GameTest(template = "empty")
    public static void theTricksterRushesOnlyAfterAKickThatLanded(GameTestHelper helper) {
        ServerPlayerPatch patch = sorcerer(helper, "sorcery_test_rush_behind");
        ServerPlayer player = patch.getOriginal();
        SorceryData data = SorceryPlayers.get(player);
        data.setFightingStyle(FightingStyle.FOLDING);
        takes(patch, EpicFightItems.IRON_DAGGER.get(), EpicFightItems.IRON_DAGGER.get());
        List<AnimationAccessor<ComboAttackAnimation>> combo = SorceryWeaponHits.of(FightingStyle.FOLDING, WeaponKind.TWO_DAGGERS).orElseThrow().combo();
        Husk husk = EntityType.HUSK.create(helper.getLevel());
        husk.moveTo(player.position());
        for (boolean landed : List.of(false, true)) {
            patch.toEpicFightMode(false);
            patch.playAnimationInstantly(Animations.BIPED_IDLE);
            patch.preTick();
            patch.removeHurtEntities();
            patch.setLastAttackSuccess(landed);
            if (landed) {
                patch.getCurrentlyActuallyHitEntities().add(husk);
            }
            String plays = clicks(helper, patch, RUSH);
            String wanted = combo.get(landed ? RUSH : 0).registryName().toString();
            helper.assertTrue(plays.equals(wanted), "the kick landed: " + landed + ", then a click gives " + plays + " and not " + wanted);
        }
        patch.removeHurtEntities();
        data.reset();
        helper.succeed();
    }

    /** One click on the ground, with so many hits of the series behind him. @return the clip that Epic Fight plays for it */
    private static String clicks(GameTestHelper helper, ServerPlayerPatch patch, int behindHim) {
        patch.getOriginal().setOnGround(true);
        patch.getOriginal().setSprinting(false);
        SkillContainer punches = patch.getSkill(SkillSlots.COMBO_ATTACKS);
        if (punches.getSkill() == null) {
            punches.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
        }
        punches.getDataManager().setData(EpicFightSkillDataKeys.COMBO_COUNTER, behindHim);
        helper.assertTrue(punches.requestCasting(patch, new CompoundTag()), "he does not strike at all");
        return String.valueOf(patch.getServerAnimator().animationPlayer.getRealAnimation().registryName());
    }
}
